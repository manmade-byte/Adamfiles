package com.example.data.service

import android.util.Log
import com.example.data.local.PosDao
import com.example.data.model.BookingOrder
import com.example.data.model.CartItem
import com.example.data.model.CategoryItem
import com.example.data.model.Customer
import com.example.data.model.InventoryItem
import com.example.data.repository.PosRepository
import com.example.util.DateUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class SyncState {
    IDLE,
    SYNCING,
    OFFLINE_READY,
    ERROR
}

data class SyncStatus(
    val state: SyncState = SyncState.IDLE,
    val lastSyncTimestamp: Long = 0L,
    val cachedProductsCount: Int = 0,
    val cachedCategoriesCount: Int = 0,
    val cachedOrdersCount: Int = 0,
    val cachedCustomersCount: Int = 0,
    val isOfflineAccessible: Boolean = false,
    val statusMessage: String = "Initializing Room offline cache..."
)

class LocalInventorySyncService(
    private val posDao: PosDao,
    private val repository: PosRepository,
    private val sessionManager: com.example.util.SessionPersistenceManager? = null
) {
    private val tag = "LocalInventorySync"

    private val _syncStatus = MutableStateFlow(SyncStatus())
    val syncStatus: StateFlow<SyncStatus> = _syncStatus.asStateFlow()

    suspend fun performFullSync(forceRefresh: Boolean = false): SyncStatus = withContext(Dispatchers.IO) {
        try {
            _syncStatus.value = _syncStatus.value.copy(
                state = SyncState.SYNCING,
                statusMessage = "Synchronizing local Room database cache..."
            )

            // 1. Synchronize Product Catalog & Inventory Cache
            // The local Room database is the persistent single source of truth.
            // Only seed official inventory on first initialization (when count == 0) or on explicit forceRefresh.
            val currentProductCount = posDao.getInventoryCount()
            if (currentProductCount == 0 || forceRefresh) {
                repository.syncOfficialInventory(sessionManager)
            }

            // 2. Synchronize Categories Cache (seed only if empty to preserve user-created categories)
            if (posDao.getCategoryCount() == 0) {
                val seedCategories = listOf(
                    CategoryItem("cat_suits", "Suits", "Full suits, jackets, overcoats, and 3-piece sets", displayOrder = 1),
                    CategoryItem("cat_tuxedos", "Tuxedos", "Evening wear, black tie, velvet, and white dinner suits", displayOrder = 2),
                    CategoryItem("cat_suit_hire", "Suit Hire", "Premium tweed, check, morning wear, and pure wool flannel lounge suit hires", displayOrder = 3),
                    CategoryItem("cat_shirts", "Shirts", "Premium 100% cotton dress shirts, muscle fit & formal shirts", displayOrder = 4),
                    CategoryItem("cat_shoes", "Shoes", "Sergio Duletti luxury trainers, formal Oxfords, loafers, and boots", displayOrder = 5),
                    CategoryItem("cat_accessories", "Accessories", "Ties, bow ties, Harris Tweed bags, cufflinks, and top hats", displayOrder = 6),
                    CategoryItem("cat_royal_ascot", "Royal Ascot & Morning Wear", "Formal tailcoats and ascot dress", displayOrder = 7),
                    CategoryItem("cat_household", "Household", "Curtains, drapes, bedding, tablecloths, and soft furnishings", displayOrder = 8)
                )
                posDao.insertCategories(seedCategories)
            }

            // 3. Synchronize Initial Data (Services, Users, Customers)
            repository.seedInitialDataIfEmpty(sessionManager)
            if (posDao.getHouseholdServicesCount() == 0) {
                posDao.insertServiceItems(PosRepository.householdSeedItems)
            }

            // 4. Verify Persistent Offline Cache Integrity (Zero mock orders, clean baseline)
            val verifiedProducts = posDao.getInventoryCount()
            val verifiedCategories = posDao.getCategoryCount()
            val verifiedOrders = posDao.getBookingOrderCount()
            val verifiedCustomers = posDao.getCustomerCount()

            val updatedStatus = SyncStatus(
                state = SyncState.OFFLINE_READY,
                lastSyncTimestamp = System.currentTimeMillis(),
                cachedProductsCount = verifiedProducts,
                cachedCategoriesCount = verifiedCategories,
                cachedOrdersCount = verifiedOrders,
                cachedCustomersCount = verifiedCustomers,
                isOfflineAccessible = verifiedProducts > 0,
                statusMessage = "Offline Ready: $verifiedProducts products, $verifiedOrders orders cached in Room"
            )

            _syncStatus.value = updatedStatus
            Log.d(tag, "Local Room sync completed successfully: $updatedStatus")
            updatedStatus
        } catch (e: Exception) {
            Log.e(tag, "Local Room sync failed", e)
            val errorStatus = SyncStatus(
                state = SyncState.ERROR,
                lastSyncTimestamp = System.currentTimeMillis(),
                cachedProductsCount = posDao.getInventoryCount(),
                cachedCategoriesCount = posDao.getCategoryCount(),
                cachedOrdersCount = posDao.getBookingOrderCount(),
                cachedCustomersCount = posDao.getCustomerCount(),
                isOfflineAccessible = true,
                statusMessage = "Sync error: ${e.localizedMessage ?: "Unknown error"}. Using local cache."
            )
            _syncStatus.value = errorStatus
            errorStatus
        }
    }


    suspend fun cacheInventoryItem(item: InventoryItem) = withContext(Dispatchers.IO) {
        posDao.insertInventoryItem(item)
        refreshCacheCounts()
    }

    suspend fun cacheOrder(order: BookingOrder) = withContext(Dispatchers.IO) {
        posDao.insertBookingOrder(order)
        refreshCacheCounts()
    }

    suspend fun cacheOrders(orders: List<BookingOrder>) = withContext(Dispatchers.IO) {
        posDao.insertBookingOrders(orders)
        refreshCacheCounts()
    }

    suspend fun verifyOfflineCacheIntegrity(): SyncStatus = withContext(Dispatchers.IO) {
        val productCount = posDao.getInventoryCount()
        val categoryCount = posDao.getCategoryCount()
        val orderCount = posDao.getBookingOrderCount()
        val customerCount = posDao.getCustomerCount()

        val verified = SyncStatus(
            state = if (productCount > 0) SyncState.OFFLINE_READY else SyncState.IDLE,
            lastSyncTimestamp = System.currentTimeMillis(),
            cachedProductsCount = productCount,
            cachedCategoriesCount = categoryCount,
            cachedOrdersCount = orderCount,
            cachedCustomersCount = customerCount,
            isOfflineAccessible = productCount > 0,
            statusMessage = if (productCount > 0) {
                "Offline Cache Verified: $productCount catalog products & $orderCount orders cached in Room"
            } else {
                "Cache empty. Run sync to cache catalog."
            }
        )
        _syncStatus.value = verified
        verified
    }

    private suspend fun refreshCacheCounts() {
        val pCount = posDao.getInventoryCount()
        val cCount = posDao.getCategoryCount()
        val oCount = posDao.getBookingOrderCount()
        val custCount = posDao.getCustomerCount()

        _syncStatus.value = _syncStatus.value.copy(
            cachedProductsCount = pCount,
            cachedCategoriesCount = cCount,
            cachedOrdersCount = oCount,
            cachedCustomersCount = custCount,
            isOfflineAccessible = pCount > 0
        )
    }
}
