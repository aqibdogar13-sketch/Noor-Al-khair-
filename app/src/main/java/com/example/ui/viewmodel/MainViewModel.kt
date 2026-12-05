package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.NoorDatabase
import com.example.data.prefs.AppPreferences
import com.example.data.prefs.DEFAULT_API_BASE_URL
import com.example.data.prefs.StoredSettings
import com.example.data.repository.AuthException
import com.example.data.repository.NoorRepository
import com.example.localization.AppLanguage
import com.example.model.AdminSummary
import com.example.model.Branch
import com.example.model.ConnectionMode
import com.example.model.CreateOrderInput
import com.example.model.OrderStatus
import com.example.model.ParcelOrder
import com.example.model.UserProfile
import com.example.model.UserRole
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface ServerHealthState {
    data object Idle : ServerHealthState
    data object Checking : ServerHealthState
    data object Healthy : ServerHealthState
    data class Unreachable(val reason: String) : ServerHealthState
}

enum class FeedbackType {
    SUCCESS,
    ERROR
}

enum class FeedbackCode {
    FILL_REQUIRED,
    INVALID_CREDENTIALS,
    EMAIL_EXISTS,
    BOOKING_CREATED,
    DRIVER_ASSIGNED,
    STATUS_UPDATED,
    OTP_VERIFIED,
    OTP_INVALID,
    GENERIC_ERROR,
    SETTINGS_SAVED,
    SANDBOX_RESET
}

data class UiFeedback(
    val type: FeedbackType,
    val code: FeedbackCode,
    val detail: String? = null
)

data class MainUiState(
    val isInitializing: Boolean = true,
    val currentUser: UserProfile? = null,
    val settings: StoredSettings = StoredSettings(),
    val orders: List<ParcelOrder> = emptyList(),
    val branches: List<Branch> = emptyList(),
    val drivers: List<UserProfile> = emptyList(),
    val adminSummary: AdminSummary = AdminSummary(0, 0, 0, 0, 0, 0, 0.0),
    val selectedStatusFilter: OrderStatus? = null,
    val searchQuery: String = "",
    val isBusy: Boolean = false,
    val serverHealth: ServerHealthState = ServerHealthState.Idle,
    val feedback: UiFeedback? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val dao = NoorDatabase.getInstance(application).noorDao()
    private val repository = NoorRepository(dao, prefs)

    private val currentUserFlow = MutableStateFlow<UserProfile?>(null)
    private val isInitializingFlow = MutableStateFlow(true)
    private val selectedFilterFlow = MutableStateFlow<OrderStatus?>(null)
    private val searchQueryFlow = MutableStateFlow("")
    private val isBusyFlow = MutableStateFlow(false)
    private val serverHealthFlow = MutableStateFlow<ServerHealthState>(ServerHealthState.Idle)
    private val feedbackFlow = MutableStateFlow<UiFeedback?>(null)

    private val settingsFlow: StateFlow<StoredSettings> = prefs.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = StoredSettings()
    )

    private val ordersFlow: Flow<List<ParcelOrder>> = combine(
        currentUserFlow,
        settingsFlow
    ) { user, settings ->
        user to settings.connectionMode
    }.flatMapLatest { (user, mode) ->
        if (user == null) flowOf(emptyList()) else repository.observeOrdersForUser(user, mode)
    }

    private val branchesFlow: Flow<List<Branch>> = settingsFlow.flatMapLatest { settings ->
        repository.observeBranches(settings.connectionMode)
    }

    private val driversFlow: Flow<List<UserProfile>> = settingsFlow.flatMapLatest { settings ->
        repository.observeDrivers(settings.connectionMode)
    }

    private val baseDataFlow = combine(
        isInitializingFlow,
        currentUserFlow,
        settingsFlow,
        ordersFlow,
        branchesFlow
    ) { init, user, settings, orders, branches ->
        BaseDataTuple(init, user, settings, orders, branches)
    }

    private val filterDataFlow = combine(
        driversFlow,
        selectedFilterFlow,
        searchQueryFlow,
        isBusyFlow,
        serverHealthFlow,
        feedbackFlow
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        FilterDataTuple(
            drivers = values[0] as List<UserProfile>,
            filter = values[1] as OrderStatus?,
            query = values[2] as String,
            busy = values[3] as Boolean,
            health = values[4] as ServerHealthState,
            feedback = values[5] as UiFeedback?
        )
    }

    val uiState: StateFlow<MainUiState> = combine(baseDataFlow, filterDataFlow) { base, extra ->
        val summary = repository.computeAdminSummary(base.orders, extra.drivers)
        val filteredOrders = base.orders.filter { order ->
            val matchesStatus = extra.filter == null || order.status == extra.filter
            val q = extra.query.trim()
            val matchesQuery = q.isEmpty() ||
                order.trackingNumber.contains(q, ignoreCase = true) ||
                order.recipientName.contains(q, ignoreCase = true) ||
                order.emirate.contains(q, ignoreCase = true) ||
                order.customerName.contains(q, ignoreCase = true)
            matchesStatus && matchesQuery
        }
        MainUiState(
            isInitializing = base.initializing,
            currentUser = base.user,
            settings = base.settings,
            orders = filteredOrders,
            branches = base.branches,
            drivers = extra.drivers,
            adminSummary = summary,
            selectedStatusFilter = extra.filter,
            searchQuery = extra.query,
            isBusy = extra.busy,
            serverHealth = extra.health,
            feedback = extra.feedback
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.initialize()
            val restored = repository.restoreSession()
            currentUserFlow.value = restored?.user
            isInitializingFlow.value = false
        }
    }

    fun observeOrderDetail(orderId: String): StateFlow<ParcelOrder?> {
        return settingsFlow.flatMapLatest { settings ->
            repository.observeOrderDetail(orderId, settings.connectionMode)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (settingsFlow.value.language == AppLanguage.EN) {
                AppLanguage.AR
            } else {
                AppLanguage.EN
            }
            prefs.setLanguage(next)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun setConnectionMode(mode: ConnectionMode) {
        viewModelScope.launch {
            prefs.setConnectionMode(mode)
            serverHealthFlow.value = ServerHealthState.Idle
            val user = currentUserFlow.value
            if (user != null && mode == ConnectionMode.REMOTE_API) {
                repository.refreshRemoteData(user)
            }
        }
    }

    fun saveApiBaseUrl(url: String) {
        viewModelScope.launch {
            prefs.setApiBaseUrl(url.ifBlank { DEFAULT_API_BASE_URL })
            serverHealthFlow.value = ServerHealthState.Idle
            feedbackFlow.value = UiFeedback(FeedbackType.SUCCESS, FeedbackCode.SETTINGS_SAVED)
        }
    }

    fun checkServerHealth(url: String) {
        viewModelScope.launch {
            serverHealthFlow.value = ServerHealthState.Checking
            val result = repository.checkServerHealth(url)
            serverHealthFlow.value = result.fold(
                onSuccess = { ServerHealthState.Healthy },
                onFailure = { ServerHealthState.Unreachable(it.message ?: "Error") }
            )
        }
    }

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.FILL_REQUIRED)
            return
        }
        viewModelScope.launch {
            isBusyFlow.value = true
            val result = repository.login(email, password)
            isBusyFlow.value = false
            result.fold(
                onSuccess = { session ->
                    currentUserFlow.value = session.user
                    selectedFilterFlow.value = null
                    searchQueryFlow.value = ""
                    feedbackFlow.value = null
                },
                onFailure = { err ->
                    val code = if (err is AuthException && err.code == "INVALID_CREDENTIALS") {
                        FeedbackCode.INVALID_CREDENTIALS
                    } else {
                        FeedbackCode.GENERIC_ERROR
                    }
                    feedbackFlow.value = UiFeedback(FeedbackType.ERROR, code, err.message)
                }
            )
        }
    }

    fun quickDemoSignIn(role: UserRole) {
        val email = when (role) {
            UserRole.ADMIN -> "admin@nooralkhair.test"
            UserRole.DRIVER -> "driver@nooralkhair.test"
            UserRole.CUSTOMER -> "customer@nooralkhair.test"
        }
        login(email, "ChangeMe123!")
    }

    fun register(
        name: String,
        email: String,
        password: String,
        phone: String,
        role: UserRole
    ) {
        if (name.isBlank() || email.isBlank() || password.isBlank() || phone.isBlank()) {
            feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.FILL_REQUIRED)
            return
        }
        viewModelScope.launch {
            isBusyFlow.value = true
            val result = repository.register(name, email, password, phone, role)
            isBusyFlow.value = false
            result.fold(
                onSuccess = { session ->
                    currentUserFlow.value = session.user
                    selectedFilterFlow.value = null
                    feedbackFlow.value = null
                },
                onFailure = { err ->
                    val code = if (err is AuthException && err.code == "EMAIL_EXISTS") {
                        FeedbackCode.EMAIL_EXISTS
                    } else {
                        FeedbackCode.GENERIC_ERROR
                    }
                    feedbackFlow.value = UiFeedback(FeedbackType.ERROR, code, err.message)
                }
            )
        }
    }

    fun logout() {
        viewModelScope.launch {
            repository.logout()
            currentUserFlow.value = null
            selectedFilterFlow.value = null
            searchQueryFlow.value = ""
        }
    }

    fun setStatusFilter(status: OrderStatus?) {
        selectedFilterFlow.value = status
    }

    fun setSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun refreshOrders() {
        val user = currentUserFlow.value ?: return
        viewModelScope.launch {
            isBusyFlow.value = true
            repository.refreshRemoteData(user)
            isBusyFlow.value = false
        }
    }

    fun createOrder(input: CreateOrderInput, onCreated: (String) -> Unit) {
        val user = currentUserFlow.value ?: return
        if (
            input.pickupAddress.isBlank() ||
            input.recipientName.isBlank() ||
            input.recipientPhone.isBlank() ||
            input.deliveryAddress.isBlank() ||
            input.parcelDescription.isBlank()
        ) {
            feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.FILL_REQUIRED)
            return
        }
        viewModelScope.launch {
            isBusyFlow.value = true
            val result = repository.createOrder(user, input)
            isBusyFlow.value = false
            result.fold(
                onSuccess = { created ->
                    feedbackFlow.value = UiFeedback(FeedbackType.SUCCESS, FeedbackCode.BOOKING_CREATED)
                    onCreated(created.id)
                },
                onFailure = {
                    feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.GENERIC_ERROR, it.message)
                }
            )
        }
    }

    fun assignDriver(orderId: String, driverId: String) {
        val user = currentUserFlow.value ?: return
        viewModelScope.launch {
            isBusyFlow.value = true
            val result = repository.assignDriver(user, orderId, driverId)
            isBusyFlow.value = false
            result.fold(
                onSuccess = {
                    feedbackFlow.value = UiFeedback(FeedbackType.SUCCESS, FeedbackCode.DRIVER_ASSIGNED)
                },
                onFailure = {
                    feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.GENERIC_ERROR, it.message)
                }
            )
        }
    }

    fun updateOrderStatus(orderId: String, newStatus: OrderStatus) {
        val user = currentUserFlow.value ?: return
        viewModelScope.launch {
            isBusyFlow.value = true
            val result = repository.updateOrderStatus(user, orderId, newStatus)
            isBusyFlow.value = false
            result.fold(
                onSuccess = {
                    feedbackFlow.value = UiFeedback(FeedbackType.SUCCESS, FeedbackCode.STATUS_UPDATED)
                },
                onFailure = {
                    feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.GENERIC_ERROR, it.message)
                }
            )
        }
    }

    fun verifyDeliveryOtp(orderId: String, otp: String) {
        val user = currentUserFlow.value ?: return
        if (otp.isBlank()) {
            feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.OTP_INVALID)
            return
        }
        viewModelScope.launch {
            isBusyFlow.value = true
            val result = repository.verifyDeliveryOtp(user, orderId, otp)
            isBusyFlow.value = false
            result.fold(
                onSuccess = {
                    feedbackFlow.value = UiFeedback(FeedbackType.SUCCESS, FeedbackCode.OTP_VERIFIED)
                },
                onFailure = {
                    feedbackFlow.value = UiFeedback(FeedbackType.ERROR, FeedbackCode.OTP_INVALID)
                }
            )
        }
    }

    fun resetSandboxData() {
        viewModelScope.launch {
            isBusyFlow.value = true
            repository.logout()
            repository.resetSandboxData()
            currentUserFlow.value = null
            isBusyFlow.value = false
            feedbackFlow.value = UiFeedback(FeedbackType.SUCCESS, FeedbackCode.SANDBOX_RESET)
        }
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    private data class BaseDataTuple(
        val initializing: Boolean,
        val user: UserProfile?,
        val settings: StoredSettings,
        val orders: List<ParcelOrder>,
        val branches: List<Branch>
    )

    private data class FilterDataTuple(
        val drivers: List<UserProfile>,
        val filter: OrderStatus?,
        val query: String,
        val busy: Boolean,
        val health: ServerHealthState,
        val feedback: UiFeedback?
    )
}
