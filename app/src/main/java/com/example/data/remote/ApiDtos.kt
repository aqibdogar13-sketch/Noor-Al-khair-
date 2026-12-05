package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class HealthDto(
    val ok: Boolean? = null,
    val status: String? = null,
    val service: String? = null
)

@JsonClass(generateAdapter = true)
data class LoginRequestDto(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RegisterRequestDto(
    val name: String,
    val email: String,
    val password: String,
    val phone: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    val token: String? = null,
    val user: UserDto? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val role: String? = null,
    @Json(name = "vehicle_info") val vehicleInfo: String? = null,
    @Json(name = "branch_id") val branchId: String? = null,
    @Json(name = "active_orders") val activeOrders: Int? = null
)

@JsonClass(generateAdapter = true)
data class BranchDto(
    val id: String? = null,
    val code: String? = null,
    val name: String? = null,
    @Json(name = "name_en") val nameEn: String? = null,
    @Json(name = "name_ar") val nameAr: String? = null,
    val emirate: String? = null,
    val address: String? = null
)

@JsonClass(generateAdapter = true)
data class BranchesResponseDto(
    val branches: List<BranchDto>? = null
)

@JsonClass(generateAdapter = true)
data class DriversResponseDto(
    val drivers: List<UserDto>? = null
)

@JsonClass(generateAdapter = true)
data class CreateOrderRequestDto(
    @Json(name = "branch_id") val branchId: String,
    @Json(name = "pickup_address") val pickupAddress: String,
    @Json(name = "recipient_name") val recipientName: String,
    @Json(name = "recipient_phone") val recipientPhone: String,
    @Json(name = "delivery_address") val deliveryAddress: String,
    val emirate: String,
    @Json(name = "parcel_description") val parcelDescription: String,
    @Json(name = "weight_kg") val weightKg: Double,
    @Json(name = "cod_amount") val codAmount: Double,
    val notes: String? = null
)

@JsonClass(generateAdapter = true)
data class AssignDriverRequestDto(
    @Json(name = "driver_id") val driverId: String
)

@JsonClass(generateAdapter = true)
data class UpdateStatusRequestDto(
    val status: String
)

@JsonClass(generateAdapter = true)
data class VerifyDeliveryRequestDto(
    val otp: String
)

@JsonClass(generateAdapter = true)
data class OrderDto(
    val id: String? = null,
    @Json(name = "tracking_number") val trackingNumber: String? = null,
    @Json(name = "customer_id") val customerId: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "customer_phone") val customerPhone: String? = null,
    @Json(name = "driver_id") val driverId: String? = null,
    @Json(name = "driver_name") val driverName: String? = null,
    @Json(name = "driver_phone") val driverPhone: String? = null,
    @Json(name = "branch_id") val branchId: String? = null,
    @Json(name = "branch_name") val branchName: String? = null,
    @Json(name = "pickup_address") val pickupAddress: String? = null,
    @Json(name = "recipient_name") val recipientName: String? = null,
    @Json(name = "recipient_phone") val recipientPhone: String? = null,
    @Json(name = "delivery_address") val deliveryAddress: String? = null,
    val emirate: String? = null,
    @Json(name = "parcel_description") val parcelDescription: String? = null,
    @Json(name = "weight_kg") val weightKg: Double? = null,
    @Json(name = "cod_amount") val codAmount: Double? = null,
    val notes: String? = null,
    val status: String? = null,
    @Json(name = "delivery_otp") val deliveryOtp: String? = null,
    val otp: String? = null
)

@JsonClass(generateAdapter = true)
data class OrdersResponseDto(
    val orders: List<OrderDto>? = null
)

@JsonClass(generateAdapter = true)
data class OrderEnvelopeDto(
    val order: OrderDto? = null,
    @Json(name = "demo_otp") val demoOtp: String? = null,
    val otp: String? = null,
    val message: String? = null
)

@JsonClass(generateAdapter = true)
data class AdminSummaryDto(
    @Json(name = "total_orders") val totalOrders: Int? = null,
    @Json(name = "pending_orders") val pendingOrders: Int? = null,
    @Json(name = "assigned_orders") val assignedOrders: Int? = null,
    @Json(name = "in_transit_orders") val inTransitOrders: Int? = null,
    @Json(name = "delivered_orders") val deliveredOrders: Int? = null,
    @Json(name = "active_drivers") val activeDrivers: Int? = null,
    @Json(name = "total_cod") val totalCod: Double? = null
)
