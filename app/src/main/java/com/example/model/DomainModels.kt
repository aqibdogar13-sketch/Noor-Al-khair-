package com.example.model

enum class UserRole(val apiValue: String) {
    CUSTOMER("customer"),
    DRIVER("driver"),
    ADMIN("admin");

    companion object {
        fun fromApi(raw: String?): UserRole {
            return when (raw?.trim()?.lowercase()) {
                "driver" -> DRIVER
                "admin", "dispatcher" -> ADMIN
                else -> CUSTOMER
            }
        }
    }
}

enum class OrderStatus(val apiValue: String) {
    PENDING("PENDING"),
    ASSIGNED("ASSIGNED"),
    PICKED_UP("PICKED_UP"),
    OUT_FOR_DELIVERY("OUT_FOR_DELIVERY"),
    DELIVERED("DELIVERED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromApi(raw: String?): OrderStatus {
            return entries.firstOrNull { it.apiValue.equals(raw?.trim(), ignoreCase = true) }
                ?: PENDING
        }
    }
}

enum class ConnectionMode {
    LOCAL_SANDBOX,
    REMOTE_API
}

data class UserProfile(
    val id: String,
    val name: String,
    val email: String,
    val phone: String,
    val role: UserRole,
    val vehicleInfo: String? = null,
    val branchId: String? = null,
    val activeOrdersCount: Int = 0
)

data class Branch(
    val id: String,
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val emirateEn: String,
    val emirateAr: String,
    val address: String
)

data class OrderTimelineEvent(
    val id: String,
    val orderId: String,
    val status: OrderStatus,
    val noteEn: String,
    val noteAr: String,
    val actorName: String,
    val timestampMillis: Long
)

data class ParcelOrder(
    val id: String,
    val trackingNumber: String,
    val customerId: String,
    val customerName: String,
    val customerPhone: String,
    val driverId: String?,
    val driverName: String?,
    val driverPhone: String?,
    val branchId: String,
    val branchNameEn: String,
    val branchNameAr: String,
    val pickupAddress: String,
    val recipientName: String,
    val recipientPhone: String,
    val deliveryAddress: String,
    val emirate: String,
    val parcelDescription: String,
    val weightKg: Double,
    val codAmountAed: Double,
    val notes: String,
    val status: OrderStatus,
    val deliveryOtp: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long,
    val events: List<OrderTimelineEvent> = emptyList()
)

data class AdminSummary(
    val totalOrders: Int,
    val pendingOrders: Int,
    val assignedOrders: Int,
    val inTransitOrders: Int,
    val deliveredOrders: Int,
    val activeDrivers: Int,
    val totalCodAed: Double
)

data class CreateOrderInput(
    val branchId: String,
    val pickupAddress: String,
    val recipientName: String,
    val recipientPhone: String,
    val deliveryAddress: String,
    val emirate: String,
    val parcelDescription: String,
    val weightKg: Double,
    val codAmountAed: Double,
    val notes: String
)

data class AuthSession(
    val user: UserProfile,
    val token: String
)
