package com.example.data.local.dao

import androidx.room.*
import com.example.data.model.InventoryItem
import kotlinx.coroutines.flow.Flow

/**
 * Room Data Access Object (DAO) for managing menswear inventory:
 * Suits, Tuxedos, Overcoats, Footwear, and Formal Accessories.
 */
@Dao
interface InventoryDao {

    @Query("SELECT * FROM inventory_items ORDER BY name ASC")
    fun getAllInventoryItems(): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE id = :id LIMIT 1")
    suspend fun getItemById(id: String): InventoryItem?

    @Query("SELECT * FROM inventory_items WHERE sku = :sku LIMIT 1")
    suspend fun getItemBySku(sku: String): InventoryItem?

    @Query("SELECT * FROM inventory_items WHERE LOWER(category) = LOWER(:category) ORDER BY name ASC")
    fun getItemsByCategory(category: String): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE LOWER(subcategory) = LOWER(:subcategory) ORDER BY name ASC")
    fun getItemsBySubcategory(subcategory: String): Flow<List<InventoryItem>>

    @Query("""
        SELECT * FROM inventory_items 
        WHERE name LIKE '%' || :query || '%' 
           OR sku LIKE '%' || :query || '%' 
           OR tags LIKE '%' || :query || '%' 
           OR subcategory LIKE '%' || :query || '%'
        ORDER BY name ASC
    """)
    fun searchInventory(query: String): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE stockLevel <= :threshold ORDER BY stockLevel ASC")
    fun getLowStockItems(threshold: Int = 3): Flow<List<InventoryItem>>

    @Query("SELECT * FROM inventory_items WHERE LOWER(category) IN ('suits', 'tuxedos', 'suit hire', 'rental suits') AND stockLevel > 0")
    fun getAvailableRentalSuits(): Flow<List<InventoryItem>>

    @Query("SELECT COUNT(*) FROM inventory_items")
    suspend fun getInventoryCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryItem(item: InventoryItem)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInventoryItems(items: List<InventoryItem>)

    @Update
    suspend fun updateInventoryItem(item: InventoryItem)

    @Delete
    suspend fun deleteInventoryItem(item: InventoryItem)

    @Query("DELETE FROM inventory_items WHERE id = :id")
    suspend fun deleteInventoryItemById(id: String)

    @Query("DELETE FROM inventory_items WHERE LOWER(TRIM(name)) = LOWER(TRIM(:name))")
    suspend fun deleteInventoryItemByName(name: String)

    @Query("UPDATE inventory_items SET stockLevel = :newStock WHERE id = :id")
    suspend fun updateStockLevel(id: String, newStock: Int)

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

    @Query("UPDATE inventory_items SET hirePrice = :hirePrice, retailPrice = :retailPrice WHERE id = :id")
    suspend fun updatePricing(id: String, hirePrice: Double, retailPrice: Double)

    @Query("UPDATE inventory_items SET customImageUri = :imageUri WHERE id = :id")
    suspend fun updateItemImageUri(id: String, imageUri: String)

    @Query("DELETE FROM inventory_items")
    suspend fun clearAllInventory()
}
