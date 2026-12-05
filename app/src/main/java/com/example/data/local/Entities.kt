package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val password: String,
    val phone: String,
    val role: String,
    val vehicleInfo: String? = null,
    val branchId: String? = null
)

@Entity(tableName = "branches")
data class BranchEntity(
    @PrimaryKey val id: String,
    val code: String,
    val nameEn: String,
    val nameAr: String,
    val emirateEn: String,
    val emirateAr: String,
    val address: String
)

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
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
    val status: String,
    val deliveryOtp: String?,
    val createdAtMillis: Long,
    val updatedAtMillis: Long
)

@Entity(tableName = "order_events")
data class OrderEventEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val status: String,
    val noteEn: String,
    val noteAr: String,
    val actorName: String,
    val timestampMillis: Long
)
