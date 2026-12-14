package com.example.data.local

import androidx.room.*
import com.example.data.model.BookingOrder
import com.example.data.model.CategoryItem
import com.example.data.model.Customer
import com.example.data.model.InventoryItem
import com.example.data.model.ServiceItem
import com.example.data.model.StoreLocation
import com.example.data.model.User
import kotlinx.coroutines.flow.Flow

@Dao
interface PosDao {
    @Query("SELECT * FROM inventory_items")
    fun getAllInventoryItems(): Flow<List<InventoryItem>>

    @Query("SELECT COUNT(*) FROM inventory_items")
    suspend fun getInventoryCount(): Int

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun getCategoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryItems(items: List<InventoryItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryItem(item: InventoryItem)

    @Delete
    suspend fun deleteInventoryItem(item: InventoryItem)

    @Query("DELETE FROM inventory_items WHERE id = :id")
    suspend fun deleteInventoryItemById(id: String)

    @Query("DELETE FROM inventory_items WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))")
    suspend fun deleteInventoryItemByName(name: String)

    @Query("DELETE FROM inventory_items WHERE id NOT IN (SELECT MIN(id) FROM inventory_items GROUP BY LOWER(TRIM(name)))")
    suspend fun deleteDuplicateInventoryItems()

    @Query("DELETE FROM inventory_items")
    suspend fun clearAllInventoryItems()

    @Query("UPDATE inventory_items SET retailPrice = :retailPrice, hirePrice = :hirePrice WHERE LOWER(TRIM(category)) IN ('suits', 'suit hire', 'tuxedos', 'tailor made suits') OR LOWER(name) LIKE '%suit%' OR LOWER(name) LIKE '%tuxedo%'")
    suspend fun updateAllSuitPrices(retailPrice: Double = 489.0, hirePrice: Double = 149.0)

    @Query("DELETE FROM inventory_items WHERE LOWER(category) = 'household'")
    suspend fun clearHouseholdItems()

    @Query("DELETE FROM inventory_items WHERE LOWER(category) = 'suits' OR LOWER(category) = 'suit'")
    suspend fun clearSuitItems()

    @Query("DELETE FROM inventory_items WHERE LOWER(category) = 'tuxedos' OR LOWER(category) = 'tuxedo'")
    suspend fun clearTuxedoItems()

    @Query("DELETE FROM inventory_items WHERE LOWER(category) = 'suit hire' OR LOWER(category) = 'rental suits' OR LOWER(tags) LIKE '%suit hire%'")
    suspend fun clearSuitHireItems()

    @Query("DELETE FROM inventory_items WHERE LOWER(category) = 'shoes' OR LOWER(category) = 'footwear'")
    suspend fun clearShoeItems()

    @Query("SELECT COUNT(*) FROM inventory_items WHERE LOWER(category) = 'tuxedos'")
    suspend fun getTuxedoCount(): Int

    @Query("SELECT COUNT(*) FROM inventory_items WHERE LOWER(category) = 'shoes'")
    suspend fun getShoesCount(): Int

    @Query("SELECT COUNT(*) FROM inventory_items WHERE LOWER(category) = 'accessories'")
    suspend fun getAccessoriesCount(): Int

    @Query("SELECT COUNT(*) FROM inventory_items WHERE LOWER(category) = 'household'")
    suspend fun getHouseholdCount(): Int

    @Query("UPDATE inventory_items SET stockLevel = :newStock WHERE id = :id")
    suspend fun updateStockLevel(id: String, newStock: Int)

    @Query("SELECT * FROM inventory_items")
    suspend fun getInventoryItemsList(): List<InventoryItem>

    @Query("""
        UPDATE inventory_items 
        SET stockLevel = CASE WHEN stockLevel - :quantity < 0 THEN 0 ELSE stockLevel - :quantity END 
        WHERE id = :itemId OR LOWER(TRIM(name)) = LOWER(TRIM(:name))
    """)
    suspend fun deductStockForItem(itemId: String, name: String, quantity: Int = 1)

    @Query("""
        UPDATE inventory_items 
        SET stockLevel = stockLevel + :quantity 
        WHERE id = :itemId OR LOWER(TRIM(name)) = LOWER(TRIM(:name))
    """)
    suspend fun restoreStockForItem(itemId: String, name: String, quantity: Int = 1)

    @Query("UPDATE inventory_items SET customImageUri = :imageUri WHERE id = :id")
    suspend fun updateItemImageUri(id: String, imageUri: String)

    @Query("SELECT * FROM customers")
    fun getAllCustomers(): Flow<List<Customer>>

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun getCustomerCount(): Int

    @Query("SELECT * FROM customers WHERE (:currentTime - lastPurchaseTimestamp) >= :thresholdMillis AND winBackSent = 0")
    fun getInactiveCustomers(currentTime: Long, thresholdMillis: Long): Flow<List<Customer>>

    @Query("UPDATE customers SET winBackSent = :winBackSent, lastEmailSentTimestamp = :timestamp WHERE id = :id")
    suspend fun updateWinBackStatus(id: String, winBackSent: Boolean, timestamp: Long)

    @Query("UPDATE customers SET lastPurchaseTimestamp = :timestamp, lastPurchaseDate = :dateStr, winBackSent = 0, loyaltyPoints = loyaltyPoints + :pointsEarned WHERE id = :id")
    suspend fun recordCustomerPurchase(id: String, timestamp: Long, dateStr: String, pointsEarned: Int)

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: String): Customer?

    @Query("SELECT * FROM customers WHERE name LIKE '%' || :query || '%' OR phone LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%'")
    fun searchCustomers(query: String): Flow<List<Customer>>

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

    @Query("DELETE FROM customers WHERE name = :name")
    suspend fun deleteCustomerByName(name: String)

    @Query("DELETE FROM customers WHERE name IN (:names)")
    suspend fun deleteCustomersByNames(names: List<String>)

    @Query("DELETE FROM customers")
    suspend fun clearAllCustomers()

    @Query("SELECT * FROM booking_orders ORDER BY createdAtTimestamp DESC")
    fun getAllBookingOrders(): Flow<List<BookingOrder>>

    @Query("SELECT COUNT(*) FROM booking_orders")
    suspend fun getBookingOrderCount(): Int

    @Query("SELECT * FROM booking_orders WHERE id = :id LIMIT 1")
    suspend fun getBookingOrderById(id: String): BookingOrder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookingOrder(order: BookingOrder)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookingOrders(orders: List<BookingOrder>)

    @Query("DELETE FROM booking_orders")
    suspend fun clearAllOrders()

    @Query("UPDATE booking_orders SET isReturned = :returned, hireStatus = :status WHERE id = :id")
    suspend fun updateOrderStatus(id: String, returned: Boolean, status: String)

    @Query("UPDATE booking_orders SET isPickedUp = :isPickedUp, pickupStatus = :pickupStatus WHERE id = :id")
    suspend fun updateOrderPickupStatus(id: String, isPickedUp: Boolean, pickupStatus: String)

    @Query("UPDATE customers SET status = :status, hasUnreturnedSuit = :hasUnreturnedSuit WHERE id = :id")
    suspend fun updateCustomerStatus(id: String, status: String, hasUnreturnedSuit: Boolean)

    @Query("UPDATE booking_orders SET hireStatus = :hireStatus, paymentBreakdownJson = :paymentBreakdownJson WHERE id = :id")
    suspend fun updateOrderRefund(id: String, hireStatus: String, paymentBreakdownJson: String)

    @Query("SELECT * FROM categories ORDER BY displayOrder ASC")
    fun getAllCategories(): Flow<List<CategoryItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<CategoryItem>)

    @Query("DELETE FROM categories WHERE id = :id OR LOWER(TRIM(name)) = LOWER(TRIM(:name))")
    suspend fun deleteCategoryByIdAndName(id: String, name: String)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteCategoryById(id: String)

    @Query("DELETE FROM inventory_items WHERE LOWER(TRIM(category)) = LOWER(TRIM(:categoryName))")
    suspend fun deleteInventoryItemsByCategory(categoryName: String)

    @Query("SELECT COUNT(*) FROM service_items WHERE category = 'DRY_CLEANING'")
    suspend fun getDryCleaningCount(): Int

    @Query("SELECT COUNT(*) FROM service_items WHERE category = 'ALTERATION'")
    suspend fun getAlterationsCount(): Int

    @Query("SELECT COUNT(*) FROM service_items WHERE category = 'HOUSEHOLD'")
    suspend fun getHouseholdServicesCount(): Int

    @Query("SELECT * FROM service_items")
    fun getAllServiceItems(): Flow<List<ServiceItem>>

    @Query("UPDATE service_items SET subcategory = :newSubcategory WHERE category = :category AND LOWER(subcategory) = LOWER(:oldSubcategory)")
    suspend fun updateServiceSubcategory(category: String, oldSubcategory: String, newSubcategory: String)

    @Query("UPDATE inventory_items SET subcategory = :newSubcategory WHERE LOWER(category) = LOWER(:category) AND LOWER(subcategory) = LOWER(:oldSubcategory)")
    suspend fun updateInventorySubcategory(category: String, oldSubcategory: String, newSubcategory: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceItems(items: List<ServiceItem>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertServiceItem(item: ServiceItem)

    @Query("UPDATE service_items SET price = :newPrice WHERE id = :id")
    suspend fun updateServicePrice(id: String, newPrice: Double)

    @Query("DELETE FROM service_items WHERE id = :id")
    suspend fun deleteServiceItemById(id: String)

    @Query("DELETE FROM service_items")
    suspend fun clearAllServiceItems()

    // User Access & Management
    @Query("SELECT COUNT(*) FROM users")
    suspend fun getUserCount(): Int

    @Query("SELECT * FROM users ORDER BY username ASC")
    fun getAllUsers(): Flow<List<User>>

    @Query("SELECT * FROM users ORDER BY username ASC")
    suspend fun getAllUsersList(): List<User>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUser(user: User)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUsers(users: List<User>)

    @Update
    suspend fun updateUser(user: User)

    @Query("UPDATE users SET isActive = :isActive WHERE id = :id")
    suspend fun setUserActiveStatus(id: String, isActive: Boolean)

    @Query("DELETE FROM users WHERE id = :id")
    suspend fun deleteUserById(id: String)

    @Query("DELETE FROM users")
    suspend fun clearAllUsers()

    // Store Locations
    @Query("SELECT COUNT(*) FROM store_locations")
    suspend fun getStoreCount(): Int

    @Query("SELECT * FROM store_locations WHERE isActive = 1 ORDER BY name ASC")
    fun getAllStoreLocations(): Flow<List<StoreLocation>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoreLocation(store: StoreLocation)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStoreLocations(stores: List<StoreLocation>)

    @Delete
    suspend fun deleteStoreLocation(store: StoreLocation)
}
