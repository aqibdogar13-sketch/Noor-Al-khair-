package com.example.data.repository

import com.example.data.local.BranchEntity
import com.example.data.local.DatabaseSeeder
import com.example.data.local.NoorDao
import com.example.data.local.OrderEntity
import com.example.data.local.OrderEventEntity
import com.example.data.local.UserEntity
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.StoredSettings
import com.example.data.remote.AssignDriverRequestDto
import com.example.data.remote.BranchDto
import com.example.data.remote.CreateOrderRequestDto
import com.example.data.remote.LoginRequestDto
import com.example.data.remote.NetworkClient
import com.example.data.remote.NoorApiService
import com.example.data.remote.OrderDto
import com.example.data.remote.RegisterRequestDto
import com.example.data.remote.UpdateStatusRequestDto
import com.example.data.remote.UserDto
import com.example.data.remote.VerifyDeliveryRequestDto
import com.example.model.AdminSummary
import com.example.model.AuthSession
import com.example.model.Branch
import com.example.model.ConnectionMode
import com.example.model.CreateOrderInput
import com.example.model.OrderStatus
import com.example.model.OrderTimelineEvent
import com.example.model.ParcelOrder
import com.example.model.UserProfile
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import java.util.UUID
import kotlin.random.Random

class NoorRepository(
    private val dao: NoorDao,
    private val prefs: AppPreferences
) {
    private val remoteOrdersFlow = MutableStateFlow<List<ParcelOrder>>(emptyList())
    private val remoteBranchesFlow = MutableStateFlow<List<Branch>>(emptyList())
    private val remoteDriversFlow = MutableStateFlow<List<UserProfile>>(emptyList())
    private val remoteUserFlow = MutableStateFlow<UserProfile?>(null)

    @Volatile
    private var cachedToken: String? = null

    suspend fun initialize() {
        DatabaseSeeder.seedIfEmpty(dao)
        val settings = prefs.settingsFlow.first()
        cachedToken = settings.authToken
    }

    suspend fun resetSandboxData() {
        DatabaseSeeder.resetAndSeed(dao)
    }

    private suspend fun getSettings(): StoredSettings = prefs.settingsFlow.first()

    private fun apiFor(settings: StoredSettings): NoorApiService {
        return NetworkClient.createService(settings.apiBaseUrl) { cachedToken ?: settings.authToken }
    }

    suspend fun checkServerHealth(baseUrl: String): Result<Boolean> {
        return runCatching {
            val api = NetworkClient.createService(AppPreferences.normalizeUrl(baseUrl)) { null }
            val resp = api.health()
            if (resp.isSuccessful) {
                true
            } else {
                throw IllegalStateException("HTTP ${resp.code()}")
            }
        }
    }

    suspend fun restoreSession(): AuthSession? {
        val settings = getSettings()
        val userId = settings.currentUserId ?: return null
        val token = settings.authToken ?: return null
        cachedToken = token
        return if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
            val entity = dao.getUserById(userId) ?: return null
            AuthSession(user = entity.toDomain(), token = token)
        } else {
            val cachedUser = remoteUserFlow.value
            if (cachedUser != null) {
                AuthSession(cachedUser, token)
            } else {
                null
            }
        }
    }

    suspend fun login(email: String, password: String): Result<AuthSession> {
        val settings = getSettings()
        return if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
            runCatching {
                val user = dao.getUserByEmail(email.trim())
                    ?: throw AuthException("INVALID_CREDENTIALS")
                if (user.password != password) {
                    throw AuthException("INVALID_CREDENTIALS")
                }
                val token = "local-jwt-${user.id}"
                cachedToken = token
                prefs.saveSession(user.id, token)
                AuthSession(user.toDomain(), token)
            }
        } else {
            runCatching {
                val resp = apiFor(settings).login(LoginRequestDto(email.trim(), password))
                if (!resp.isSuccessful) {
                    throw IllegalStateException(resp.message().ifBlank { "HTTP ${resp.code()}" })
                }
                val body = resp.body() ?: throw IllegalStateException("Empty response")
                val token = body.token ?: throw IllegalStateException("Missing auth token")
                val user = body.user?.toDomain() ?: throw IllegalStateException("Missing user profile")
                cachedToken = token
                remoteUserFlow.value = user
                prefs.saveSession(user.id, token)
                refreshRemoteData(user)
                AuthSession(user, token)
            }
        }
    }

    suspend fun register(
        name: String,
        email: String,
        password: String,
        phone: String,
        role: UserRole
    ): Result<AuthSession> {
        val settings = getSettings()
        return if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
            runCatching {
                val existing = dao.getUserByEmail(email.trim())
                if (existing != null) {
                    throw AuthException("EMAIL_EXISTS")
                }
                val newUser = UserEntity(
                    id = "usr_${UUID.randomUUID().toString().take(8)}",
                    name = name.trim(),
                    email = email.trim(),
                    password = password,
                    phone = phone.trim(),
                    role = role.apiValue,
                    vehicleInfo = if (role == UserRole.DRIVER) "Van • UAE Courier Fleet" else null,
                    branchId = "br_dxb"
                )
                dao.insertUser(newUser)
                val token = "local-jwt-${newUser.id}"
                cachedToken = token
                prefs.saveSession(newUser.id, token)
                AuthSession(newUser.toDomain(), token)
            }
        } else {
            runCatching {
                val resp = apiFor(settings).register(
                    RegisterRequestDto(
                        name = name.trim(),
                        email = email.trim(),
                        password = password,
                        phone = phone.trim(),
                        role = role.apiValue
                    )
                )
                if (!resp.isSuccessful) {
                    throw IllegalStateException(resp.message().ifBlank { "HTTP ${resp.code()}" })
                }
                val body = resp.body() ?: throw IllegalStateException("Empty response")
                val token = body.token ?: throw IllegalStateException("Missing token")
                val user = body.user?.toDomain() ?: throw IllegalStateException("Missing user")
                cachedToken = token
                remoteUserFlow.value = user
                prefs.saveSession(user.id, token)
                refreshRemoteData(user)
                AuthSession(user, token)
            }
        }
    }

    suspend fun logout() {
        cachedToken = null
        remoteUserFlow.value = null
        remoteOrdersFlow.value = emptyList()
        prefs.clearSession()
    }

    fun observeBranches(mode: ConnectionMode): Flow<List<Branch>> {
        return if (mode == ConnectionMode.LOCAL_SANDBOX) {
            dao.observeBranches().combine(flowOf(Unit)) { list, _ ->
                list.map { it.toDomain() }
            }
        } else {
            remoteBranchesFlow
        }
    }

    fun observeDrivers(mode: ConnectionMode): Flow<List<UserProfile>> {
        return if (mode == ConnectionMode.LOCAL_SANDBOX) {
            combine(dao.observeDrivers(), dao.observeAllOrders()) { drivers, orders ->
                drivers.map { drv ->
                    val active = orders.count {
                        it.driverId == drv.id &&
                            it.status != OrderStatus.DELIVERED.apiValue &&
                            it.status != OrderStatus.CANCELLED.apiValue
                    }
                    drv.toDomain(activeOrdersCount = active)
                }
            }
        } else {
            remoteDriversFlow
        }
    }

    fun observeOrdersForUser(user: UserProfile, mode: ConnectionMode): Flow<List<ParcelOrder>> {
        if (mode == ConnectionMode.REMOTE_API) {
            return remoteOrdersFlow
        }
        val source = when (user.role) {
            UserRole.CUSTOMER -> dao.observeOrdersByCustomer(user.id)
            UserRole.DRIVER -> dao.observeOrdersByDriver(user.id)
            UserRole.ADMIN -> dao.observeAllOrders()
        }
        return source.combine(flowOf(Unit)) { list, _ ->
            list.map { it.toDomain() }
        }
    }

    fun observeOrderDetail(orderId: String, mode: ConnectionMode): Flow<ParcelOrder?> {
        return if (mode == ConnectionMode.LOCAL_SANDBOX) {
            combine(
                dao.observeOrderById(orderId),
                dao.observeEventsForOrder(orderId)
            ) { order, events ->
                order?.toDomain(events.map { it.toDomain() })
            }
        } else {
            remoteOrdersFlow.combine(flowOf(orderId)) { list, id ->
                list.firstOrNull { it.id == id }
            }
        }
    }

    suspend fun refreshRemoteData(user: UserProfile): Result<Unit> {
        val settings = getSettings()
        if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) return Result.success(Unit)
        return runCatching {
            val api = apiFor(settings)
            val ordersResp = api.getOrders()
            if (ordersResp.isSuccessful) {
                remoteOrdersFlow.value = ordersResp.body()?.orders.orEmpty().map { it.toDomain() }
            }
            val branchesResp = api.getBranches()
            if (branchesResp.isSuccessful) {
                remoteBranchesFlow.value = branchesResp.body()?.branches.orEmpty().map { it.toDomain() }
            }
            if (user.role == UserRole.ADMIN) {
                val driversResp = api.getDrivers()
                if (driversResp.isSuccessful) {
                    remoteDriversFlow.value = driversResp.body()?.drivers.orEmpty().map { it.toDomain() }
                }
            }
        }
    }

    suspend fun createOrder(user: UserProfile, input: CreateOrderInput): Result<ParcelOrder> {
        val settings = getSettings()
        return if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
            runCatching {
                val branch = dao.getBranchById(input.branchId) ?: dao.getBranches().first()
                val now = System.currentTimeMillis()
                val orderNum = 1005 + Random.nextInt(100, 8999)
                val orderId = "ord_${UUID.randomUUID().toString().take(8)}"
                val prefix = branch.code.substringBefore("-")
                val entity = OrderEntity(
                    id = orderId,
                    trackingNumber = "NAK-$prefix-$orderNum",
                    customerId = user.id,
                    customerName = user.name,
                    customerPhone = user.phone,
                    driverId = null,
                    driverName = null,
                    driverPhone = null,
                    branchId = branch.id,
                    branchNameEn = branch.nameEn,
                    branchNameAr = branch.nameAr,
                    pickupAddress = input.pickupAddress.trim(),
                    recipientName = input.recipientName.trim(),
                    recipientPhone = input.recipientPhone.trim(),
                    deliveryAddress = input.deliveryAddress.trim(),
                    emirate = input.emirate.trim(),
                    parcelDescription = input.parcelDescription.trim(),
                    weightKg = input.weightKg,
                    codAmountAed = input.codAmountAed,
                    notes = input.notes.trim(),
                    status = OrderStatus.PENDING.apiValue,
                    deliveryOtp = null,
                    createdAtMillis = now,
                    updatedAtMillis = now
                )
                dao.insertOrder(entity)
                dao.insertEvent(
                    OrderEventEntity(
                        id = UUID.randomUUID().toString(),
                        orderId = orderId,
                        status = OrderStatus.PENDING.apiValue,
                        noteEn = "Parcel order booked via Noor Al Khair Android",
                        noteAr = "تم حجز طلب الشحنة عبر تطبيق نور الخير",
                        actorName = user.name,
                        timestampMillis = now
                    )
                )
                entity.toDomain()
            }
        } else {
            runCatching {
                val resp = apiFor(settings).createOrder(
                    CreateOrderRequestDto(
                        branchId = input.branchId,
                        pickupAddress = input.pickupAddress.trim(),
                        recipientName = input.recipientName.trim(),
                        recipientPhone = input.recipientPhone.trim(),
                        deliveryAddress = input.deliveryAddress.trim(),
                        emirate = input.emirate.trim(),
                        parcelDescription = input.parcelDescription.trim(),
                        weightKg = input.weightKg,
                        codAmount = input.codAmountAed,
                        notes = input.notes.trim().ifBlank { null }
                    )
                )
                if (!resp.isSuccessful) {
                    throw IllegalStateException("HTTP ${resp.code()}")
                }
                val created = resp.body()?.order?.toDomain()
                    ?: throw IllegalStateException("Empty order response")
                refreshRemoteData(user)
                created
            }
        }
    }

    suspend fun assignDriver(
        actor: UserProfile,
        orderId: String,
        driverId: String
    ): Result<ParcelOrder> {
        val settings = getSettings()
        return if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
            runCatching {
                val order = dao.getOrderById(orderId) ?: throw IllegalStateException("Order not found")
                val driver = dao.getUserById(driverId) ?: throw IllegalStateException("Driver not found")
                val now = System.currentTimeMillis()
                val updated = order.copy(
                    driverId = driver.id,
                    driverName = driver.name,
                    driverPhone = driver.phone,
                    status = OrderStatus.ASSIGNED.apiValue,
                    updatedAtMillis = now
                )
                dao.updateOrder(updated)
                dao.insertEvent(
                    OrderEventEntity(
                        id = UUID.randomUUID().toString(),
                        orderId = orderId,
                        status = OrderStatus.ASSIGNED.apiValue,
                        noteEn = "Assigned to courier ${driver.name}",
                        noteAr = "تم التعيين للسائق ${driver.name}",
                        actorName = actor.name,
                        timestampMillis = now
                    )
                )
                updated.toDomain()
            }
        } else {
            runCatching {
                val resp = apiFor(settings).assignDriver(orderId, AssignDriverRequestDto(driverId))
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code()}")
                val updated = resp.body()?.order?.toDomain()
                    ?: throw IllegalStateException("Empty response")
                refreshRemoteData(actor)
                updated
            }
        }
    }

    suspend fun updateOrderStatus(
        actor: UserProfile,
        orderId: String,
        newStatus: OrderStatus
    ): Result<ParcelOrder> {
        val settings = getSettings()
        return if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
            runCatching {
                val order = dao.getOrderById(orderId) ?: throw IllegalStateException("Order not found")
                val now = System.currentTimeMillis()
                val generatedOtp = if (newStatus == OrderStatus.OUT_FOR_DELIVERY) {
                    order.deliveryOtp ?: Random.nextInt(100000, 999999).toString()
                } else {
                    order.deliveryOtp
                }
                val updated = order.copy(
                    status = newStatus.apiValue,
                    deliveryOtp = generatedOtp,
                    updatedAtMillis = now
                )
                dao.updateOrder(updated)
                val (noteEn, noteAr) = when (newStatus) {
                    OrderStatus.PICKED_UP -> "Parcel collected by courier" to "تم استلام الطرد بواسطة السائق"
                    OrderStatus.OUT_FOR_DELIVERY -> "Out for delivery — demo OTP $generatedOtp generated" to "خرج للتوصيل — تم توليد رمز التحقق $generatedOtp"
                    OrderStatus.CANCELLED -> "Shipment cancelled" to "تم إلغاء الشحنة"
                    OrderStatus.DELIVERED -> "Shipment marked delivered" to "تم تسليم الشحنة"
                    else -> "Status updated to ${newStatus.apiValue}" to "تم تحديث الحالة إلى ${newStatus.apiValue}"
                }
                dao.insertEvent(
                    OrderEventEntity(
                        id = UUID.randomUUID().toString(),
                        orderId = orderId,
                        status = newStatus.apiValue,
                        noteEn = noteEn,
                        noteAr = noteAr,
                        actorName = actor.name,
                        timestampMillis = now
                    )
                )
                updated.toDomain()
            }
        } else {
            runCatching {
                val resp = apiFor(settings).updateOrderStatus(
                    orderId,
                    UpdateStatusRequestDto(newStatus.apiValue)
                )
                if (!resp.isSuccessful) throw IllegalStateException("HTTP ${resp.code()}")
                val envelope = resp.body()
                val otp = envelope?.demoOtp ?: envelope?.otp ?: envelope?.order?.deliveryOtp
                val order = envelope?.order?.copy(deliveryOtp = otp)?.toDomain()
                    ?: throw IllegalStateException("Empty response")
                refreshRemoteData(actor)
                order
            }
        }
    }

    suspend fun verifyDeliveryOtp(
        actor: UserProfile,
        orderId: String,
        enteredOtp: String
    ): Result<ParcelOrder> {
        val settings = getSettings()
        return if (settings.connectionMode == ConnectionMode.LOCAL_SANDBOX) {
            runCatching {
                val order = dao.getOrderById(orderId) ?: throw IllegalStateException("Order not found")
                val expected = order.deliveryOtp
                if (expected.isNullOrBlank() || enteredOtp.trim() != expected) {
                    throw AuthException("INVALID_OTP")
                }
                val now = System.currentTimeMillis()
                val updated = order.copy(
                    status = OrderStatus.DELIVERED.apiValue,
                    updatedAtMillis = now
                )
                dao.updateOrder(updated)
                dao.insertEvent(
                    OrderEventEntity(
                        id = UUID.randomUUID().toString(),
                        orderId = orderId,
                        status = OrderStatus.DELIVERED.apiValue,
                        noteEn = "Delivery OTP verified — parcel handed to recipient",
                        noteAr = "تم التحقق من رمز التسليم بنجاح وتسليم الطرد",
                        actorName = actor.name,
                        timestampMillis = now
                    )
                )
                updated.toDomain()
            }
        } else {
            runCatching {
                val resp = apiFor(settings).verifyDelivery(
                    orderId,
                    VerifyDeliveryRequestDto(enteredOtp.trim())
                )
                if (!resp.isSuccessful) throw AuthException("INVALID_OTP")
                val updated = resp.body()?.order?.toDomain()
                    ?: throw IllegalStateException("Empty response")
                refreshRemoteData(actor)
                updated
            }
        }
    }

    fun computeAdminSummary(orders: List<ParcelOrder>, drivers: List<UserProfile>): AdminSummary {
        return AdminSummary(
            totalOrders = orders.size,
            pendingOrders = orders.count { it.status == OrderStatus.PENDING },
            assignedOrders = orders.count { it.status == OrderStatus.ASSIGNED },
            inTransitOrders = orders.count {
                it.status == OrderStatus.PICKED_UP || it.status == OrderStatus.OUT_FOR_DELIVERY
            },
            deliveredOrders = orders.count { it.status == OrderStatus.DELIVERED },
            activeDrivers = drivers.size,
            totalCodAed = orders.filter { it.status != OrderStatus.CANCELLED }.sumOf { it.codAmountAed }
        )
    }

    private fun UserEntity.toDomain(activeOrdersCount: Int = 0) = UserProfile(
        id = id,
        name = name,
        email = email,
        phone = phone,
        role = UserRole.fromApi(role),
        vehicleInfo = vehicleInfo,
        branchId = branchId,
        activeOrdersCount = activeOrdersCount
    )

    private fun BranchEntity.toDomain() = Branch(
        id = id,
        code = code,
        nameEn = nameEn,
        nameAr = nameAr,
        emirateEn = emirateEn,
        emirateAr = emirateAr,
        address = address
    )

    private fun OrderEntity.toDomain(events: List<OrderTimelineEvent> = emptyList()) = ParcelOrder(
        id = id,
        trackingNumber = trackingNumber,
        customerId = customerId,
        customerName = customerName,
        customerPhone = customerPhone,
        driverId = driverId,
        driverName = driverName,
        driverPhone = driverPhone,
        branchId = branchId,
        branchNameEn = branchNameEn,
        branchNameAr = branchNameAr,
        pickupAddress = pickupAddress,
        recipientName = recipientName,
        recipientPhone = recipientPhone,
        deliveryAddress = deliveryAddress,
        emirate = emirate,
        parcelDescription = parcelDescription,
        weightKg = weightKg,
        codAmountAed = codAmountAed,
        notes = notes,
        status = OrderStatus.fromApi(status),
        deliveryOtp = deliveryOtp,
        createdAtMillis = createdAtMillis,
        updatedAtMillis = updatedAtMillis,
        events = events
    )

    private fun OrderEventEntity.toDomain() = OrderTimelineEvent(
        id = id,
        orderId = orderId,
        status = OrderStatus.fromApi(status),
        noteEn = noteEn,
        noteAr = noteAr,
        actorName = actorName,
        timestampMillis = timestampMillis
    )

    private fun UserDto.toDomain() = UserProfile(
        id = id.orEmpty(),
        name = name.orEmpty(),
        email = email.orEmpty(),
        phone = phone.orEmpty(),
        role = UserRole.fromApi(role),
        vehicleInfo = vehicleInfo,
        branchId = branchId,
        activeOrdersCount = activeOrders ?: 0
    )

    private fun BranchDto.toDomain() = Branch(
        id = id.orEmpty(),
        code = code ?: "UAE",
        nameEn = nameEn ?: name ?: "UAE Hub",
        nameAr = nameAr ?: name ?: "مركز الإمارات",
        emirateEn = emirate ?: "UAE",
        emirateAr = emirate ?: "الإمارات",
        address = address.orEmpty()
    )

    private fun OrderDto.toDomain(): ParcelOrder {
        val now = System.currentTimeMillis()
        return ParcelOrder(
            id = id.orEmpty(),
            trackingNumber = trackingNumber ?: id ?: "NAK-UAE",
            customerId = customerId.orEmpty(),
            customerName = customerName ?: "Customer",
            customerPhone = customerPhone.orEmpty(),
            driverId = driverId,
            driverName = driverName,
            driverPhone = driverPhone,
            branchId = branchId.orEmpty(),
            branchNameEn = branchName ?: "UAE Hub",
            branchNameAr = branchName ?: "مركز الإمارات",
            pickupAddress = pickupAddress.orEmpty(),
            recipientName = recipientName.orEmpty(),
            recipientPhone = recipientPhone.orEmpty(),
            deliveryAddress = deliveryAddress.orEmpty(),
            emirate = emirate ?: "Dubai",
            parcelDescription = parcelDescription ?: "Parcel",
            weightKg = weightKg ?: 1.0,
            codAmountAed = codAmount ?: 0.0,
            notes = notes.orEmpty(),
            status = OrderStatus.fromApi(status),
            deliveryOtp = deliveryOtp ?: otp,
            createdAtMillis = now,
            updatedAtMillis = now
        )
    }
}

class AuthException(val code: String) : Exception(code)
