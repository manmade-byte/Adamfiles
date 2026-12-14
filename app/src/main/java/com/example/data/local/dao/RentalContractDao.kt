package com.example.data.local.dao

import androidx.room.*
import com.example.data.model.BookingOrder
import com.example.data.model.RentalContractWithCustomer
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for managing menswear hire/rental contracts,
 * bookings, returns, fitting schedules, and security deposits.
 */
@Dao
interface RentalContractDao {

    @Query("SELECT * FROM booking_orders ORDER BY createdAtTimestamp DESC")
    fun getAllContracts(): Flow<List<BookingOrder>>

    @Query("SELECT * FROM booking_orders WHERE id = :id LIMIT 1")
    suspend fun getContractById(id: String): BookingOrder?

    @Query("SELECT * FROM booking_orders WHERE customerId = :customerId ORDER BY createdAtTimestamp DESC")
    fun getContractsByCustomerId(customerId: String): Flow<List<BookingOrder>>

    @Query("SELECT * FROM booking_orders WHERE isReturned = 0 AND orderType = 'Hire' ORDER BY returnDate ASC")
    fun getActiveRentals(): Flow<List<BookingOrder>>

    @Query("""
        SELECT * FROM booking_orders 
        WHERE isReturned = 0 
          AND orderType = 'Hire' 
          AND (hireStatus LIKE '%Overdue%' OR returnDate < :currentDate)
        ORDER BY returnDate ASC
    """)
    fun getOverdueRentals(currentDate: String): Flow<List<BookingOrder>>

    @Query("SELECT * FROM booking_orders WHERE isPickedUp = 0 AND pickupDate = :date ORDER BY customerName ASC")
    fun getPendingPickupsByDate(date: String): Flow<List<BookingOrder>>

    @Query("SELECT COUNT(*) FROM booking_orders")
    suspend fun getContractCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContract(contract: BookingOrder)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContracts(contracts: List<BookingOrder>)

    @Update
    suspend fun updateContract(contract: BookingOrder)

    @Delete
    suspend fun deleteContract(contract: BookingOrder)

    @Query("DELETE FROM booking_orders WHERE id = :id")
    suspend fun deleteContractById(id: String)

    @Query("UPDATE booking_orders SET isReturned = :returned, hireStatus = :status WHERE id = :id")
    suspend fun updateReturnStatus(id: String, returned: Boolean, status: String)

    @Query("UPDATE booking_orders SET isPickedUp = :isPickedUp, pickupStatus = :pickupStatus WHERE id = :id")
    suspend fun updatePickupStatus(id: String, isPickedUp: Boolean, pickupStatus: String)

    @Query("UPDATE booking_orders SET hireStatus = :hireStatus, paymentBreakdownJson = :paymentBreakdownJson WHERE id = :id")
    suspend fun updateRefund(id: String, hireStatus: String, paymentBreakdownJson: String)

    @Transaction
    @Query("SELECT * FROM booking_orders WHERE id = :contractId LIMIT 1")
    fun getContractWithCustomer(contractId: String): Flow<RentalContractWithCustomer?>

    @Query("DELETE FROM booking_orders")
    suspend fun clearAllContracts()
}
