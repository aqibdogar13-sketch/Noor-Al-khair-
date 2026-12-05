package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface NoorDao {

    @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
    suspend fun getUserByEmail(email: String): UserEntity?

    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    suspend fun getUserById(id: String): UserEntity?

    @Query("SELECT * FROM users WHERE role = 'driver' ORDER BY name ASC")
    fun observeDrivers(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users WHERE role = 'driver' ORDER BY name ASC")
    suspend fun getDrivers(): List<UserEntity>

    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<UserEntity>)

    @Query("SELECT * FROM branches ORDER BY code ASC")
    fun observeBranches(): Flow<List<BranchEntity>>

    @Query("SELECT * FROM branches ORDER BY code ASC")
    suspend fun getBranches(): List<BranchEntity>

    @Query("SELECT * FROM branches WHERE id = :id LIMIT 1")
    suspend fun getBranchById(id: String): BranchEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBranches(branches: List<BranchEntity>)

    @Query("SELECT * FROM orders ORDER BY updatedAtMillis DESC")
    fun observeAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE customerId = :customerId ORDER BY updatedAtMillis DESC")
    fun observeOrdersByCustomer(customerId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE driverId = :driverId ORDER BY updatedAtMillis DESC")
    fun observeOrdersByDriver(driverId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders ORDER BY updatedAtMillis DESC")
    suspend fun getAllOrders(): List<OrderEntity>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    fun observeOrderById(orderId: String): Flow<OrderEntity?>

    @Query("SELECT * FROM orders WHERE id = :orderId LIMIT 1")
    suspend fun getOrderById(orderId: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrders(orders: List<OrderEntity>)

    @Update
    suspend fun updateOrder(order: OrderEntity)

    @Query("SELECT * FROM order_events WHERE orderId = :orderId ORDER BY timestampMillis DESC")
    fun observeEventsForOrder(orderId: String): Flow<List<OrderEventEntity>>

    @Query("SELECT * FROM order_events WHERE orderId = :orderId ORDER BY timestampMillis DESC")
    suspend fun getEventsForOrder(orderId: String): List<OrderEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: OrderEventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<OrderEventEntity>)

    @Query("DELETE FROM order_events")
    suspend fun clearEvents()

    @Query("DELETE FROM orders")
    suspend fun clearOrders()

    @Query("DELETE FROM branches")
    suspend fun clearBranches()

    @Query("DELETE FROM users")
    suspend fun clearUsers()
}
