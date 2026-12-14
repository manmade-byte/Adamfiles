package com.example.data.local.dao

import androidx.room.*
import com.example.data.model.Customer
import com.example.data.model.CustomerWithRentalContracts
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for managing customer profiles,
 * bespoke tailoring measurements, fitting notes, and loyalty rewards.
 */
@Dao
interface CustomerDao {

    @Query("SELECT * FROM customers ORDER BY name ASC")
    fun getAllCustomers(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: String): Customer?

    @Query("""
        SELECT * FROM customers 
        WHERE name LIKE '%' || :query || '%' 
           OR phone LIKE '%' || :query || '%' 
           OR email LIKE '%' || :query || '%' 
           OR address LIKE '%' || :query || '%'
        ORDER BY name ASC
    """)
    fun searchCustomers(query: String): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE hasUnreturnedSuit = 1 ORDER BY name ASC")
    fun getCustomersWithUnreturnedSuits(): Flow<List<Customer>>

    @Query("SELECT * FROM customers WHERE (:currentTime - lastPurchaseTimestamp) >= :thresholdMillis AND winBackSent = 0")
    fun getInactiveCustomers(currentTime: Long, thresholdMillis: Long): Flow<List<Customer>>

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun getCustomerCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: Customer)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<Customer>)

    @Update
    suspend fun updateCustomer(customer: Customer)

    @Delete
    suspend fun deleteCustomer(customer: Customer)

    @Query("DELETE FROM customers WHERE id = :id")
    suspend fun deleteCustomerById(id: String)

    @Query("DELETE FROM customers WHERE id IN (:ids)")
    suspend fun deleteCustomersByIds(ids: List<String>)

    @Query("DELETE FROM customers WHERE name IN (:names)")
    suspend fun deleteCustomersByNames(names: List<String>)

    @Query("""
        UPDATE customers 
        SET chestSize = :chest, 
            waistSize = :waist, 
            sleeveLength = :sleeve, 
            insideLeg = :leg, 
            collarSize = :collar, 
            shoeSize = :shoe, 
            fittingNotes = :notes 
        WHERE id = :id
    """)
    suspend fun updateMeasurements(
        id: String,
        chest: String,
        waist: String,
        sleeve: String,
        leg: String,
        collar: String,
        shoe: String,
        notes: String
    )

    @Query("UPDATE customers SET loyaltyPoints = :points, loyaltyTier = :tier, lastLoyaltySync = :syncDate WHERE id = :id")
    suspend fun updateLoyalty(id: String, points: Int, tier: String, syncDate: String)

    @Query("UPDATE customers SET status = :status, hasUnreturnedSuit = :hasUnreturnedSuit WHERE id = :id")
    suspend fun updateCustomerStatus(id: String, status: String, hasUnreturnedSuit: Boolean)

    @Query("UPDATE customers SET winBackSent = :winBackSent, lastEmailSentTimestamp = :timestamp WHERE id = :id")
    suspend fun updateWinBackStatus(id: String, winBackSent: Boolean, timestamp: Long)

    @Query("UPDATE customers SET lastPurchaseTimestamp = :timestamp, lastPurchaseDate = :dateStr, winBackSent = 0, loyaltyPoints = loyaltyPoints + :pointsEarned WHERE id = :id")
    suspend fun recordCustomerPurchase(id: String, timestamp: Long, dateStr: String, pointsEarned: Int)

    @Transaction
    @Query("SELECT * FROM customers WHERE id = :customerId LIMIT 1")
    fun getCustomerWithRentalContracts(customerId: String): Flow<CustomerWithRentalContracts?>

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()
}
