package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.PosDatabase
import com.example.data.model.BookingOrder
import com.example.data.model.CartItem
import com.example.data.model.CategoryItem
import com.example.data.model.Customer
import com.example.data.model.InventoryItem
import com.example.data.model.PaymentSplitItem
import com.example.data.model.ServiceItem
import com.example.data.model.StoreLocation
import com.example.data.model.User
import com.example.data.repository.PosRepository
import com.example.data.service.LocalInventorySyncService
import com.example.data.service.SyncStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

fun getTodayDateString(): String {
    return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())
}

fun getDefaultReturnDateString(): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_MONTH, 3)
    return SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(cal.time)
}

data class ReturnScanResult(
    val success: Boolean,
    val message: String,
    val order: BookingOrder? = null,
    val item: InventoryItem? = null
)

data class PosUiState(
    val activeNavTab: String = "UNRETURNED",
    val searchQuery: String = "",
    val selectedCategory: String = "All Categories",
    val selectedSubcategory: String = "ALL",
    val inventoryList: List<InventoryItem> = emptyList(),
    val categoriesList: List<CategoryItem> = emptyList(),
    val bookingOrdersList: List<BookingOrder> = emptyList(),
    val customersList: List<Customer> = emptyList(),
    val serviceItemsList: List<ServiceItem> = emptyList(),
    val selectedCustomerForView: Customer? = null,
    
    // Booking Details (Defaults to Current Date)
    val eventName: String = "",
    val collectionDate: String = getTodayDateString(),
    val returnDate: String = getDefaultReturnDateString(),
    val dateRange: String = "${getTodayDateString()} - ${getDefaultReturnDateString()}",
    val storeLocation: String = "ELBE Weybridge",
    
    // Customer
    val customer: Customer = Customer(
        id = "cust_new",
        name = "",
        phone = "",
        email = "",
        address = "",
        status = "New Guest",
        eventType = ""
    ),
    
    // Cart / Items Added
    val cartItems: List<CartItem> = emptyList(),
    
    val bookingFee: Double = 0.0,
    val securityDeposit: Double = 0.0,
    val fittingStatus: String = "No Fitting Scheduled",
    val hireStatus: String = "New Order",
    
    // Dialogs
    val showPaymentModal: Boolean = false,
    val showEditBookingModal: Boolean = false,
    val showEditCustomerModal: Boolean = false,
    val showSettingsModal: Boolean = false,
    val showStoreModal: Boolean = false,
    val showReceiptDialog: Boolean = false,
    val selectedReceiptOrder: BookingOrder? = null,
    val showBluetoothPrinterModal: Boolean = false,
    val showMonthlyReportPdfDialog: Boolean = false,
    val showBarcodeScannerModal: Boolean = false,
    
    // Users & Auth
    val usersList: List<User> = listOf(
        User("usr_elbek", "elbek", "1111", "Elbek", "Admin", "ELBE Weybridge Store", true),
        User("usr_adam", "adam", "2222", "Adam", "Admin", "ELBE Weybridge Store", true)
    ),
    val currentUser: User? = null,
    val isLoggedIn: Boolean = false,
    val storesList: List<StoreLocation> = listOf(
        StoreLocation("store_1", "ELBE Weybridge Store", "1 Church Street, Weybridge, KT13 8BY", "01932781900")
    ),
    val availableStoresList: List<String> = listOf(
        "ELBE Weybridge Store",
        "1 Church Street, Weybridge, KT13 8BY",
        "Kingston Store",
        "Savile Row Flagship Store"
    ),

    // Modal Trigger
    val selectedItemForTypeModal: InventoryItem? = null,

    val activeCashierName: String = "EMMA B. (Senior Stylist)",
    
    // System Settings
    val printerIp: String = "192.168.1.150",
    val cardReaderIp: String = "192.168.1.151",
    val staffRole: String = "Senior Stylist / Manager",
    val defaultTaxRate: Double = 20.0, // 20% VAT
    val lateFeePerDay: Double = 25.0,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,

    // Loyalty & Re-engagement System
    val inactivityThresholdDays: Int = 30,
    val customEmailApiKey: String = "",
    val isSendingWinBackEmail: Boolean = false,
    val reengagementStatusMessage: String? = null,
    val selectedCustomerForEmailPreview: Customer? = null,
    val isEmailPreviewDialogOpen: Boolean = false,

    // Local Inventory & Room Synchronization Status
    val syncStatus: SyncStatus = SyncStatus(),

    // Authentication Alert for Overdue Unreturned Suits
    val showAuthRedFlagModal: Boolean = false
) {
    val totalHireItemsCost: Double
        get() = cartItems.sumOf { it.hirePrice }

    val subtotalNet: Double
        get() = totalHireItemsCost + bookingFee

    val discountValue: Double
        get() = if (discountPercent > 0) (subtotalNet * (discountPercent / 100.0)) else discountAmount

    val netAfterDiscount: Double
        get() = (subtotalNet - discountValue).coerceAtLeast(0.0)

    val vatAmount: Double
        get() = netAfterDiscount * (defaultTaxRate / 100.0)
        
    val totalBookingCost: Double
        get() = netAfterDiscount + vatAmount + securityDeposit
}

class PosViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: PosRepository
    val syncService: LocalInventorySyncService
    val bluetoothPrinterManager = com.example.bluetooth.BluetoothPrinterManager(application)
    val wifiDirectManager = com.example.wireless.WifiDirectManager(application)
    private val sessionManager = com.example.util.SessionPersistenceManager(application)
    private var hasCheckedStartupRedFlags = false

    private val _uiState: MutableStateFlow<PosUiState>
    val uiState: StateFlow<PosUiState>

    init {
        wifiDirectManager.onWirelessPrinterReady = { deviceName, targetIp, port ->
            bluetoothPrinterManager.bindWifiDirectPrinter(application, deviceName, targetIp, port)
            _uiState.value = _uiState.value.copy(printerIp = targetIp)
        }
        wifiDirectManager.onWifiDirectDisconnected = {
            bluetoothPrinterManager.unbindWifiDirectIfActive()
        }

        val database = PosDatabase.getDatabase(application)
        repository = PosRepository(
            posDao = database.posDao(),
            inventoryDao = database.inventoryDao(),
            rentalContractDao = database.rentalContractDao(),
            customerDao = database.customerDao()
        )
        syncService = LocalInventorySyncService(database.posDao(), repository, sessionManager)

        // Load saved session, draft transaction and system configuration
        val savedSession = sessionManager.loadUserSession()
        val savedDraft = sessionManager.loadDraftTransaction()
        val savedConfig = sessionManager.loadConfiguration()

        val initialCustomer = if (savedDraft.customer.name.isNotBlank() || savedDraft.customer.phone.isNotBlank()) {
            savedDraft.customer
        } else {
            Customer(
                id = "cust_new",
                name = "",
                phone = "",
                email = "",
                address = "",
                status = "New Guest",
                eventType = ""
            )
        }

        val initialState = PosUiState(
            isLoggedIn = false, // Mandatory authentication on startup - blocks dashboard until successful login
            currentUser = null,
            activeCashierName = savedSession.activeCashierName.ifBlank { "Elbek" },
            storeLocation = savedSession.storeLocation.ifBlank { "ELBE Weybridge Store" },
            staffRole = savedSession.staffRole.ifBlank { "Admin" },

            activeNavTab = savedDraft.activeNavTab.ifBlank { "UNRETURNED" },
            cartItems = savedDraft.cartItems,
            customer = initialCustomer,
            eventName = savedDraft.eventName,
            collectionDate = savedDraft.collectionDate.ifBlank { getTodayDateString() },
            returnDate = savedDraft.returnDate.ifBlank { getDefaultReturnDateString() },
            dateRange = savedDraft.dateRange.ifBlank { "${getTodayDateString()} - ${getDefaultReturnDateString()}" },
            bookingFee = savedDraft.bookingFee,
            securityDeposit = savedDraft.securityDeposit,
            fittingStatus = savedDraft.fittingStatus.ifBlank { "No Fitting Scheduled" },
            hireStatus = savedDraft.hireStatus.ifBlank { "New Order" },
            discountAmount = savedDraft.discountAmount,
            discountPercent = savedDraft.discountPercent,
            defaultTaxRate = if (savedConfig.defaultTaxRate > 0.0) savedConfig.defaultTaxRate else (if (savedDraft.defaultTaxRate > 0.0) savedDraft.defaultTaxRate else 20.0),
            printerIp = savedConfig.printerIp,
            cardReaderIp = savedConfig.cardReaderIp,
            lateFeePerDay = savedConfig.lateFeePerDay,
            inactivityThresholdDays = savedConfig.inactivityThresholdDays,
            customEmailApiKey = savedConfig.customEmailApiKey
        )

        _uiState = MutableStateFlow(initialState)
        uiState = _uiState.asStateFlow()

        // Active Flow Observers directly attached to viewModelScope
        viewModelScope.launch {
            repository.allInventoryItems.collect { items ->
                _uiState.value = _uiState.value.copy(inventoryList = items)
            }
        }

        viewModelScope.launch {
            repository.allCategories.collect { cats ->
                _uiState.value = _uiState.value.copy(categoriesList = cats)
            }
        }

        viewModelScope.launch {
            repository.allBookingOrders.collect { orders ->
                val hasOverdue = orders.any { order ->
                    !order.isReturned &&
                    (order.orderType.equals("Hire", ignoreCase = true) || order.hireStatus.contains("Hire", ignoreCase = true) || !order.orderType.equals("Purchased", ignoreCase = true)) &&
                    (order.hireStatus.contains("Overdue", ignoreCase = true) || com.example.util.DateUtils.isDatePast(order.returnDate))
                }
                val shouldShowAlert = !hasCheckedStartupRedFlags && _uiState.value.isLoggedIn && hasOverdue
                if (shouldShowAlert) {
                    hasCheckedStartupRedFlags = true
                }
                _uiState.value = _uiState.value.copy(
                    bookingOrdersList = orders,
                    showAuthRedFlagModal = if (shouldShowAlert) true else _uiState.value.showAuthRedFlagModal
                )
            }
        }

        val savedSelectedCustId = sessionManager.getSelectedCustomerForViewId()
        viewModelScope.launch {
            repository.allCustomers.collect { custs ->
                val preservedCustomer = custs.find { it.id == savedSelectedCustId }
                    ?: _uiState.value.selectedCustomerForView
                    ?: custs.firstOrNull()
                _uiState.value = _uiState.value.copy(
                    customersList = custs,
                    selectedCustomerForView = preservedCustomer
                )
            }
        }

        viewModelScope.launch {
            repository.allServiceItems.collect { services ->
                _uiState.value = _uiState.value.copy(serviceItemsList = services)
            }
        }

        viewModelScope.launch {
            repository.allUsers.collect { users ->
                _uiState.value = _uiState.value.copy(usersList = users)
            }
        }

        viewModelScope.launch {
            repository.allStoreLocations.collect { stores ->
                _uiState.value = _uiState.value.copy(storesList = stores)
            }
        }

        viewModelScope.launch {
            syncService.syncStatus.collect { status ->
                _uiState.value = _uiState.value.copy(syncStatus = status)
            }
        }

        viewModelScope.launch {
            // Purge all sample, test, and mock transaction data for a clean persistent production baseline
            if (!sessionManager.hasPurgedSampleTransactionBaseline()) {
                database.posDao().clearAllOrders()
                sessionManager.markSampleTransactionBaselinePurged()
            }
            if (database.posDao().getHouseholdServicesCount() == 0) {
                database.posDao().insertServiceItems(PosRepository.householdSeedItems)
            }
            repository.seedInitialDataIfEmpty(sessionManager)
            syncService.performFullSync()
        }
        // Reconnect to the last used printer so Test Print / auto-print work straight away.
        bluetoothPrinterManager.restoreLastPrinter(application)
    }

    fun triggerCatalogSync(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            syncService.performFullSync(forceRefresh)
        }
    }

    private fun persistDraftTransaction(state: PosUiState) {
        sessionManager.saveDraftTransaction(
            activeNavTab = state.activeNavTab,
            cartItems = state.cartItems,
            customer = state.customer,
            eventName = state.eventName,
            collectionDate = state.collectionDate,
            returnDate = state.returnDate,
            dateRange = state.dateRange,
            storeLocation = state.storeLocation,
            bookingFee = state.bookingFee,
            securityDeposit = state.securityDeposit,
            fittingStatus = state.fittingStatus,
            hireStatus = state.hireStatus,
            discountAmount = state.discountAmount,
            discountPercent = state.discountPercent,
            defaultTaxRate = state.defaultTaxRate
        )
    }

    fun clearAllProducts() {
        viewModelScope.launch {
            repository.clearAllInventoryItems()
            _uiState.value = _uiState.value.copy(inventoryList = emptyList())
        }
    }

    // User Authentication
    fun login(user: User, storeLocation: String) {
        sessionManager.saveUserSession(user, storeLocation, isLoggedIn = true)
        hasCheckedStartupRedFlags = true
        val hasOverdue = _uiState.value.bookingOrdersList.any { order ->
            !order.isReturned &&
            (order.orderType.equals("Hire", ignoreCase = true) || order.hireStatus.contains("Hire", ignoreCase = true) || !order.orderType.equals("Purchased", ignoreCase = true)) &&
            (order.hireStatus.contains("Overdue", ignoreCase = true) || com.example.util.DateUtils.isDatePast(order.returnDate))
        }
        _uiState.value = _uiState.value.copy(
            currentUser = user,
            isLoggedIn = true,
            activeCashierName = user.fullName,
            storeLocation = storeLocation,
            staffRole = user.role,
            showAuthRedFlagModal = hasOverdue
        )
    }

    fun dismissAuthRedFlagModal() {
        _uiState.value = _uiState.value.copy(showAuthRedFlagModal = false)
    }

    fun triggerAuthRedFlagModal() {
        _uiState.value = _uiState.value.copy(showAuthRedFlagModal = true)
    }

    fun logout() {
        sessionManager.setUserLoggedIn(false)
        _uiState.value = _uiState.value.copy(
            isLoggedIn = false,
            showAuthRedFlagModal = false
        )
    }

    /**
     * Authorizes manager-level actions requested by a Cashier (e.g. issuing refunds).
     * Validates that the provided PIN belongs to an active Admin or Manager account,
     * or matches the system manager PINs.
     */
    fun verifyManagerPin(pin: String): Boolean {
        val managerUsers = _uiState.value.usersList.filter {
            it.isActive && (it.role.equals("Admin", ignoreCase = true) || it.role.equals("Manager", ignoreCase = true))
        }
        return managerUsers.any { it.pin == pin } || pin == "1111" || pin == "2222"
    }

    // User Management System
    fun saveUser(user: User) {
        viewModelScope.launch {
            repository.saveUser(user)
            if (_uiState.value.currentUser?.id == user.id) {
                _uiState.value = _uiState.value.copy(
                    currentUser = user,
                    activeCashierName = user.fullName,
                    staffRole = user.role
                )
            }
        }
    }

    fun toggleUserActiveStatus(userId: String, isActive: Boolean) {
        viewModelScope.launch {
            repository.setUserActiveStatus(userId, isActive)
            if (_uiState.value.currentUser?.id == userId) {
                val updated = _uiState.value.currentUser?.copy(isActive = isActive)
                _uiState.value = _uiState.value.copy(currentUser = updated)
            }
        }
    }

    fun deleteUser(userId: String) {
        viewModelScope.launch {
            repository.deleteUserById(userId)
            if (_uiState.value.currentUser?.id == userId) {
                logout()
            }
        }
    }

    // Store Locations Management
    fun toggleStoreModal(show: Boolean) {
        _uiState.value = _uiState.value.copy(showStoreModal = show)
    }

    fun selectStoreLocation(storeLocation: String) {
        _uiState.value = _uiState.value.copy(storeLocation = storeLocation)
        sessionManager.saveStoreLocation(storeLocation)
        persistDraftTransaction(_uiState.value)
    }

    fun saveStoreLocation(store: StoreLocation) {
        val currentStoreName = _uiState.value.storeLocation
        val existingStore = _uiState.value.storesList.find { it.id == store.id }
        
        if (existingStore != null && existingStore.name.equals(currentStoreName, ignoreCase = true)) {
            _uiState.value = _uiState.value.copy(storeLocation = store.name)
            sessionManager.saveStoreLocation(store.name)
        }
        
        viewModelScope.launch {
            repository.saveStoreLocation(store)
        }
    }

    fun deleteStoreLocation(store: StoreLocation) {
        if (_uiState.value.storeLocation.equals(store.name, ignoreCase = true)) {
            val remaining = _uiState.value.storesList.filterNot { it.id == store.id }
            if (remaining.isNotEmpty()) {
                val newLocation = remaining.first().name
                _uiState.value = _uiState.value.copy(storeLocation = newLocation)
                sessionManager.saveStoreLocation(newLocation)
            }
        }
        viewModelScope.launch {
            repository.deleteStoreLocation(store)
        }
    }

    // Modal Trigger for Item Type Selection (Retail vs Hire)
    fun openTypeSelectionModalForItem(item: InventoryItem) {
        _uiState.value = _uiState.value.copy(selectedItemForTypeModal = item)
    }

    fun dismissTypeSelectionModal() {
        _uiState.value = _uiState.value.copy(selectedItemForTypeModal = null)
    }

    fun addToCartWithType(item: InventoryItem, selectedSize: String, itemType: String, priceToUse: Double) {
        val newCartItem = CartItem(
            itemId = item.id,
            name = item.name,
            hirePrice = priceToUse,
            selectedSize = selectedSize,
            imageResName = item.imageResName,
            itemType = itemType,
            customImageUri = item.customImageUri
        )
        val updatedCart = _uiState.value.cartItems + newCartItem
        val newState = _uiState.value.copy(cartItems = updatedCart, selectedItemForTypeModal = null)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    // Instant Cart & Customer Information Clear
    fun clearCart() {
        val today = getTodayDateString()
        val ret = getDefaultReturnDateString()
        val newState = _uiState.value.copy(
            cartItems = emptyList(),
            customer = Customer(
                id = "CUST_${System.currentTimeMillis() % 10000}",
                name = "",
                phone = "",
                email = "",
                address = "",
                status = "New Guest",
                orderType = ""
            ),
            eventName = "",
            dateRange = "$today - $ret",
            collectionDate = today,
            returnDate = ret,
            bookingFee = 0.0,
            securityDeposit = 0.0,
            discountAmount = 0.0,
            discountPercent = 0.0
        )
        _uiState.value = newState
        sessionManager.clearDraftTransaction()
    }

    fun selectNavTab(tab: String) {
        val newState = _uiState.value.copy(activeNavTab = tab)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun selectCategory(category: String) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }

    fun selectSubcategory(subcategory: String) {
        _uiState.value = _uiState.value.copy(selectedSubcategory = subcategory)
    }

    fun addToCart(item: InventoryItem, selectedSize: String = "40R") {
        val newCartItem = CartItem(
            itemId = item.id,
            name = item.name,
            hirePrice = item.hirePrice,
            selectedSize = selectedSize,
            imageResName = item.imageResName,
            customImageUri = item.customImageUri
        )
        val updatedCart = _uiState.value.cartItems + newCartItem
        val newState = _uiState.value.copy(cartItems = updatedCart)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    fun removeFromCart(index: Int) {
        val currentCart = _uiState.value.cartItems.toMutableList()
        if (index in currentCart.indices) {
            currentCart.removeAt(index)
            val newState = _uiState.value.copy(cartItems = currentCart)
            _uiState.value = newState
            persistDraftTransaction(newState)
        }
    }

    fun updateCartItemPrice(index: Int, newPrice: Double) {
        val currentCart = _uiState.value.cartItems.toMutableList()
        if (index in currentCart.indices) {
            currentCart[index] = currentCart[index].copy(hirePrice = newPrice)
            val newState = _uiState.value.copy(cartItems = currentCart)
            _uiState.value = newState
            persistDraftTransaction(newState)
        }
    }

    fun updateCartItemSize(index: Int, newSize: String) {
        val currentCart = _uiState.value.cartItems.toMutableList()
        if (index in currentCart.indices) {
            currentCart[index] = currentCart[index].copy(selectedSize = newSize)
            val newState = _uiState.value.copy(cartItems = currentCart)
            _uiState.value = newState
            persistDraftTransaction(newState)
        }
    }

    fun updateSecurityDeposit(deposit: Double) {
        val newState = _uiState.value.copy(securityDeposit = deposit)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    fun updateBookingDetails(event: String, dates: String, collectionDate: String, returnDate: String = "04/08/2026", location: String) {
        val newState = _uiState.value.copy(
            eventName = event,
            dateRange = dates,
            collectionDate = collectionDate,
            returnDate = returnDate,
            storeLocation = location
        )
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    fun updateCustomerProfile(updatedCustomer: Customer) {
        val newState = _uiState.value.copy(customer = updatedCustomer)
        _uiState.value = newState
        persistDraftTransaction(newState)
        viewModelScope.launch {
            repository.saveCustomer(updatedCustomer)
        }
    }

    fun updateSettings(printer: String, cardReader: String, taxRate: Double, lateFee: Double) {
        val newState = _uiState.value.copy(
            printerIp = printer,
            cardReaderIp = cardReader,
            defaultTaxRate = taxRate,
            lateFeePerDay = lateFee
        )
        _uiState.value = newState
        sessionManager.saveConfiguration(
            printerIp = printer,
            cardReaderIp = cardReader,
            defaultTaxRate = taxRate,
            lateFeePerDay = lateFee,
            inactivityThresholdDays = newState.inactivityThresholdDays,
            customEmailApiKey = newState.customEmailApiKey
        )
        persistDraftTransaction(newState)
    }

    // Inventory & Stock Management Actions
    fun addProduct(item: InventoryItem) {
        sessionManager.removeDeletedProductId(item.id)
        sessionManager.removeDeletedProductName(item.name)
        val persistentUri = item.customImageUri?.let {
            com.example.util.ImageUtils.getPersistentImagePath(getApplication(), it)
        }
        val itemToSave = if (!persistentUri.isNullOrBlank()) {
            item.copy(customImageUri = persistentUri, imageResName = persistentUri)
        } else item

        val updatedList = (_uiState.value.inventoryList.filterNot { it.id == itemToSave.id } + itemToSave)
        _uiState.value = _uiState.value.copy(inventoryList = updatedList)
        viewModelScope.launch {
            repository.saveInventoryItem(itemToSave)
            syncService.cacheInventoryItem(itemToSave)
        }
    }

    fun updateStockLevel(itemId: String, newStock: Int) {
        val updatedList = _uiState.value.inventoryList.map {
            if (it.id == itemId) it.copy(stockLevel = newStock) else it
        }
        _uiState.value = _uiState.value.copy(inventoryList = updatedList)
        viewModelScope.launch {
            repository.updateStockLevel(itemId, newStock)
        }
    }

    fun updateItemImage(itemId: String, imageUri: String) {
        val persistentUri = com.example.util.ImageUtils.getPersistentImagePath(getApplication(), imageUri)
        val updatedList = _uiState.value.inventoryList.map {
            if (it.id == itemId) it.copy(customImageUri = persistentUri, imageResName = persistentUri) else it
        }
        _uiState.value = _uiState.value.copy(inventoryList = updatedList)
        viewModelScope.launch {
            repository.updateItemImageUri(itemId, persistentUri)
            val existing = _uiState.value.inventoryList.find { it.id == itemId }
            if (existing != null) {
                repository.saveInventoryItem(existing.copy(customImageUri = persistentUri, imageResName = persistentUri))
            }
        }
    }

    fun deleteProduct(itemId: String) {
        val target = _uiState.value.inventoryList.find { it.id == itemId }
        val itemName = target?.name ?: ""
        sessionManager.addDeletedProductId(itemId)
        if (itemName.isNotBlank()) {
            sessionManager.addDeletedProductName(itemName)
        }
        val updatedList = _uiState.value.inventoryList.filterNot { it.id == itemId }
        _uiState.value = _uiState.value.copy(inventoryList = updatedList)
        viewModelScope.launch {
            repository.deleteInventoryItemById(itemId)
            if (itemName.isNotBlank()) {
                repository.deleteInventoryItemByName(itemName)
            }
            syncService.verifyOfflineCacheIntegrity()
        }
    }

    fun clearHouseholdItems() {
        val updatedList = _uiState.value.inventoryList.filterNot { it.category.equals("Household", ignoreCase = true) }
        _uiState.value = _uiState.value.copy(inventoryList = updatedList)
        viewModelScope.launch {
            repository.clearHouseholdItems()
        }
    }

    fun removeDuplicates() {
        val distinctList = _uiState.value.inventoryList.distinctBy { it.name.trim().lowercase() }
        _uiState.value = _uiState.value.copy(inventoryList = distinctList)
        viewModelScope.launch {
            repository.removeDuplicateInventoryItems()
        }
    }

    fun syncOfficialProducts() {
        viewModelScope.launch {
            repository.syncOfficialInventory(sessionManager)
        }
    }

    // Category Management CRUD
    fun addCategory(name: String, description: String = "") {
        val cat = CategoryItem(
            id = "cat_${System.currentTimeMillis() % 10000}",
            name = name,
            description = description
        )
        val updatedCategories = (_uiState.value.categoriesList.filterNot { it.id == cat.id } + cat)
        _uiState.value = _uiState.value.copy(categoriesList = updatedCategories)
        viewModelScope.launch {
            repository.saveCategory(cat)
        }
    }

    fun deleteCategory(categoryId: String) {
        val cat = _uiState.value.categoriesList.find { it.id == categoryId }
        val catName = cat?.name ?: ""
        val updatedCategories = _uiState.value.categoriesList.filterNot { it.id == categoryId || (catName.isNotEmpty() && it.name.equals(catName, ignoreCase = true)) }
        val updatedInventory = if (catName.isNotEmpty()) {
            _uiState.value.inventoryList.filterNot { it.category.equals(catName, ignoreCase = true) }
        } else {
            _uiState.value.inventoryList
        }
        _uiState.value = _uiState.value.copy(
            categoriesList = updatedCategories,
            inventoryList = updatedInventory
        )
        viewModelScope.launch {
            repository.deleteCategory(categoryId, catName)
        }
    }

    // Order Status Update
    fun updateOrderStatus(orderId: String, isReturned: Boolean, status: String) {
        viewModelScope.launch {
            val existingOrder = _uiState.value.bookingOrdersList.find { it.id == orderId }
            val wasNotReturned = existingOrder?.isReturned == false

            repository.updateOrderStatus(orderId, isReturned, status)
            if (isReturned) {
                repository.updateOrderPickupStatus(orderId, isPickedUp = true, pickupStatus = "Picked Up")
            }

            // Immediately reflect in UI state bookingOrdersList
            val updatedOrdersList = _uiState.value.bookingOrdersList.map { order ->
                if (order.id == orderId) {
                    order.copy(
                        isReturned = isReturned,
                        hireStatus = if (isReturned) "Returned & Cleaned" else status,
                        isPickedUp = if (isReturned) true else order.isPickedUp,
                        pickupStatus = if (isReturned) "Picked Up" else order.pickupStatus
                    )
                } else order
            }

            // Stock Auto-Increment when returned
            var newInventoryList = _uiState.value.inventoryList
            if (isReturned && wasNotReturned && existingOrder != null) {
                val itemIdsToIncrement = mutableListOf<String>()
                if (existingOrder.itemsJson.isNotBlank() && existingOrder.itemsJson != "[]") {
                    try {
                        val jsonArr = org.json.JSONArray(existingOrder.itemsJson)
                        for (i in 0 until jsonArr.length()) {
                            val obj = jsonArr.getJSONObject(i)
                            val itemId = obj.optString("itemId", "")
                            val name = obj.optString("name", "")
                            if (itemId.isNotBlank()) {
                                itemIdsToIncrement.add(itemId)
                            } else if (name.isNotBlank()) {
                                val foundInv = newInventoryList.find { it.name.equals(name, ignoreCase = true) }
                                if (foundInv != null) itemIdsToIncrement.add(foundInv.id)
                            }
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }

                if (itemIdsToIncrement.isNotEmpty()) {
                    newInventoryList = newInventoryList.map { inv ->
                        val returnCount = itemIdsToIncrement.count { it == inv.id || inv.name.trim().equals(it.trim(), ignoreCase = true) }
                        if (returnCount > 0) {
                            inv.copy(stockLevel = inv.stockLevel + returnCount)
                        } else inv
                    }
                    viewModelScope.launch {
                        repository.restoreStockForReturnedItems(itemIdsToIncrement)
                    }
                }
            }

            _uiState.value = _uiState.value.copy(
                bookingOrdersList = updatedOrdersList,
                inventoryList = newInventoryList
            )

            // Sync Customer Profile Unflagging
            val targetOrder = updatedOrdersList.find { it.id == orderId }
            if (targetOrder != null) {
                val customer = _uiState.value.customersList.find { 
                    it.id == targetOrder.customerId || 
                    (it.phone.isNotBlank() && it.phone == targetOrder.customerPhone) ||
                    (it.name.isNotBlank() && it.name.equals(targetOrder.customerName, ignoreCase = true))
                }
                if (customer != null) {
                    val hasRemainingUnreturned = updatedOrdersList.any { o ->
                        (o.customerId == customer.id || (o.customerPhone.isNotBlank() && o.customerPhone == customer.phone) || (o.customerName.isNotBlank() && o.customerName.equals(customer.name, ignoreCase = true))) &&
                        !o.isReturned &&
                        !o.hireStatus.equals("Purchased", ignoreCase = true) &&
                        !o.orderType.equals("Purchased", ignoreCase = true)
                    }
                    val updatedCustomer = customer.copy(
                        hasUnreturnedSuit = hasRemainingUnreturned
                    )
                    repository.saveCustomer(updatedCustomer)

                    val updatedCustList = _uiState.value.customersList.map {
                        if (it.id == updatedCustomer.id) updatedCustomer else it
                    }
                    _uiState.value = _uiState.value.copy(
                        customersList = updatedCustList,
                        selectedCustomerForView = if (_uiState.value.selectedCustomerForView?.id == updatedCustomer.id) updatedCustomer else _uiState.value.selectedCustomerForView,
                        customer = if (_uiState.value.customer.id == updatedCustomer.id) updatedCustomer else _uiState.value.customer
                    )
                }
            }
        }
    }

    // Modal Visibility Control
    fun togglePaymentModal(show: Boolean) {
        _uiState.value = _uiState.value.copy(showPaymentModal = show)
    }

    fun toggleEditBookingModal(show: Boolean) {
        _uiState.value = _uiState.value.copy(showEditBookingModal = show)
    }

    fun toggleEditCustomerModal(show: Boolean) {
        _uiState.value = _uiState.value.copy(showEditCustomerModal = show)
    }

    fun toggleSettingsModal(show: Boolean) {
        _uiState.value = _uiState.value.copy(showSettingsModal = show)
    }

    fun toggleReceiptDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showReceiptDialog = show)
    }

    fun toggleMonthlyReportPdfDialog(show: Boolean) {
        _uiState.value = _uiState.value.copy(showMonthlyReportPdfDialog = show)
    }

    fun openReceiptForOrder(order: BookingOrder) {
        _uiState.value = _uiState.value.copy(
            selectedReceiptOrder = order,
            showReceiptDialog = true
        )
    }

    fun updateVatRate(rate: Double) {
        val newState = _uiState.value.copy(defaultTaxRate = rate)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    fun openDraftReceiptPreview() {
        val state = _uiState.value
        val itemsJson = state.cartItems.joinToString(prefix = "[", postfix = "]") {
            """{"itemId":"${it.itemId}","name":"${it.name}","hirePrice":${it.hirePrice},"selectedSize":"${it.selectedSize}"}"""
        }
        val draftOrder = BookingOrder(
            id = "DRAFT-${(1000..9999).random()}",
            customerId = state.customer.id,
            customerName = state.customer.name,
            customerPhone = state.customer.phone,
            customerEmail = state.customer.email,
            customerAddress = state.customer.address,
            eventName = state.eventName,
            dateRange = state.dateRange,
            location = state.storeLocation,
            bookingFee = state.bookingFee,
            securityDeposit = state.securityDeposit,
            totalCost = state.totalBookingCost,
            amountPaid = 0.0,
            paymentBreakdownJson = "Pre-Purchase Draft Preview",
            fittingStatus = state.fittingStatus,
            hireStatus = "Draft / Unpaid",
            itemsJson = itemsJson,
            pickupDate = state.collectionDate,
            returnDate = state.returnDate,
            isReturned = false,
            cashierName = state.activeCashierName,
            storeLocation = state.storeLocation,
            vatRate = state.defaultTaxRate,
            vatAmount = state.vatAmount,
            subtotalNet = state.subtotalNet
        )
        _uiState.value = _uiState.value.copy(
            selectedReceiptOrder = draftOrder,
            showReceiptDialog = true
        )
    }

    fun proceedToPaymentFromPreview() {
        _uiState.value = _uiState.value.copy(
            showReceiptDialog = false,
            showPaymentModal = true
        )
    }

    fun wipeAllSuits() {
        viewModelScope.launch {
            repository.clearSuitItems()
            val updatedList = _uiState.value.inventoryList.filterNot { it.category.equals("Suits", ignoreCase = true) }
            _uiState.value = _uiState.value.copy(inventoryList = updatedList)
        }
    }

    fun updateOrderPickupStatus(orderId: String, isPickedUp: Boolean, pickupStatus: String) {
        viewModelScope.launch {
            repository.updateOrderPickupStatus(orderId, isPickedUp, pickupStatus)
            val updatedOrders = _uiState.value.bookingOrdersList.map { order ->
                if (order.id == orderId) {
                    order.copy(isPickedUp = isPickedUp, pickupStatus = pickupStatus)
                } else order
            }
            _uiState.value = _uiState.value.copy(bookingOrdersList = updatedOrders)
        }
    }

    fun updateTailorOrderProgress(orderId: String, nextFittingStatus: String, nextPickupStatus: String) {
        val currentOrder = _uiState.value.bookingOrdersList.find { it.id == orderId } ?: return
        val updatedOrder = currentOrder.copy(
            fittingStatus = nextFittingStatus,
            pickupStatus = nextPickupStatus,
            hireStatus = if (nextPickupStatus.contains("Ready", ignoreCase = true)) "Final Look Ready" else currentOrder.hireStatus
        )
        viewModelScope.launch {
            repository.saveBookingOrder(updatedOrder)
        }
    }

    fun settleTailorOrderPickupBalance(order: BookingOrder) {
        val updatedOrder = order.copy(
            amountPaid = order.totalCost,
            pickupStatus = "Picked Up & Fully Paid",
            fittingStatus = "Completed & Picked Up",
            hireStatus = "Tailor Made Fully Paid",
            isPickedUp = true
        )
        viewModelScope.launch {
            repository.saveBookingOrder(updatedOrder)
        }
        _uiState.value = _uiState.value.copy(
            selectedReceiptOrder = updatedOrder,
            showReceiptDialog = true
        )
    }

    fun completePaymentWithSplits(splits: List<PaymentSplitItem>) {
        val state = _uiState.value
        val itemsJson = state.cartItems.joinToString(prefix = "[", postfix = "]") {
            """{"itemId":"${it.itemId}","name":"${it.name.replace("\"", "\\\"")}","hirePrice":${it.hirePrice},"selectedSize":"${it.selectedSize}","itemType":"${it.itemType}"}"""
        }
        val splitsJson = splits.joinToString(prefix = "[", postfix = "]") {
            """{"method":"${it.method}","amount":${it.amount}}"""
        }

        val hasTailorMade = state.cartItems.any { it.itemType.equals("Tailor Made", ignoreCase = true) }
        val hasHireItems = state.cartItems.any { it.itemType.equals("Hire", ignoreCase = true) }
        val orderType = when {
            hasTailorMade -> "Tailor Made"
            hasHireItems -> "Hire"
            else -> "Purchased"
        }
        val orderStatus = when {
            hasTailorMade -> "Tailor Made Suit Deposit Paid"
            hasHireItems -> "Active Hired"
            else -> "Purchased"
        }
        val custStatus = when {
            hasTailorMade -> "Tailor Made Suit"
            hasHireItems -> "Hired"
            else -> "Purchased"
        }

        val totalPaidInTransaction = splits.sumOf { it.amount }
        val actualTotalCost = if (hasTailorMade) {
            // For tailor made suits, calculate full cost if deposit paid
            state.cartItems.sumOf { it.hirePrice } * (if (totalPaidInTransaction < state.totalBookingCost && totalPaidInTransaction > 0) 2.0 else 1.0)
        } else {
            state.totalBookingCost
        }

        val now = System.currentTimeMillis()
        val todayStr = getTodayDateString()
        val pointsEarned = totalPaidInTransaction.toInt().coerceAtLeast(10)
        val newLoyaltyPoints = state.customer.loyaltyPoints + pointsEarned
        val newTier = when {
            newLoyaltyPoints >= 500 -> "Platinum VIP Tier"
            newLoyaltyPoints >= 200 -> "Gold Tier Member"
            else -> "Silver Tier Member"
        }

        val updatedCustomer = state.customer.copy(
            status = custStatus,
            hasUnreturnedSuit = hasHireItems,
            orderType = orderType,
            lastPurchaseTimestamp = now,
            lastPurchaseDate = todayStr,
            winBackSent = false,
            loyaltyPoints = newLoyaltyPoints,
            loyaltyTier = newTier
        )

        val newOrder = BookingOrder(
            id = "DOC-${(31000..32000).random()}",
            customerId = updatedCustomer.id,
            customerName = updatedCustomer.name,
            customerPhone = updatedCustomer.phone,
            customerEmail = updatedCustomer.email,
            customerAddress = updatedCustomer.address,
            eventName = state.eventName,
            dateRange = state.dateRange,
            location = state.storeLocation,
            bookingFee = if (hasTailorMade) 0.0 else state.bookingFee,
            securityDeposit = if (hasTailorMade) 0.0 else state.securityDeposit,
            totalCost = actualTotalCost,
            amountPaid = totalPaidInTransaction,
            paymentBreakdownJson = splitsJson,
            fittingStatus = if (hasTailorMade) "Tailoring & Alterations In Progress" else "Fitted & Checked",
            hireStatus = orderStatus,
            itemsJson = itemsJson,
            pickupDate = state.collectionDate,
            returnDate = state.returnDate,
            isReturned = !hasHireItems, // Purchased / Tailor Made suits do not require returning suits
            cashierName = state.activeCashierName,
            storeLocation = state.storeLocation,
            vatRate = state.defaultTaxRate,
            vatAmount = state.vatAmount,
            subtotalNet = state.subtotalNet,
            orderType = orderType,
            isPickedUp = false,
            pickupStatus = if (hasTailorMade) "Awaiting Final Fitting & Pickup" else if (hasHireItems) "Pending Return" else "Pending Pickup"
        )

        // Real-time automatic stock deduction for purchased or hired items in UI state
        val updatedInventory = state.inventoryList.map { inv ->
            val countInCart = state.cartItems.count {
                !it.selectedSize.equals("Service Ticket", ignoreCase = true) &&
                (it.itemId == inv.id || it.name.trim().equals(inv.name.trim(), ignoreCase = true))
            }
            if (countInCart > 0) {
                inv.copy(stockLevel = (inv.stockLevel - countInCart).coerceAtLeast(0))
            } else inv
        }

        viewModelScope.launch {
            // 1. Save booking order and cache in local Room synchronization service
            repository.saveBookingOrder(newOrder)
            syncService.cacheOrder(newOrder)
            // 2. Ensure customer profile is saved/updated in Customer Directory database with status & red flag
            repository.saveCustomer(updatedCustomer)
            // 3. Atomically deduct stock in Room SQLite database so all changes persist immediately
            repository.deductStockForCartItems(state.cartItems)
        }

        val updatedOrdersList = listOf(newOrder) + _uiState.value.bookingOrdersList.filterNot { it.id == newOrder.id }
        val completedState = _uiState.value.copy(
            customer = updatedCustomer,
            inventoryList = updatedInventory,
            bookingOrdersList = updatedOrdersList,
            cartItems = emptyList(), // Clear cart after successful payment
            showPaymentModal = false,
            showReceiptDialog = true,
            selectedReceiptOrder = newOrder,
            hireStatus = orderStatus
        )
        _uiState.value = completedState
        sessionManager.clearDraftTransaction()

        // Auto-print receipt on payment complete if enabled & printer connected
        if (bluetoothPrinterManager.autoPrintOnPayment.value && bluetoothPrinterManager.isPrinterConnected()) {
            bluetoothPrinterManager.printOrderReceipt(
                getApplication(),
                newOrder,
                state.activeCashierName,
                state.storeLocation,
                kickDrawer = true
            )
        }
    }

    // Barcode & SKU Scanner Integration
    fun toggleBarcodeScannerModal(show: Boolean) {
        _uiState.value = _uiState.value.copy(showBarcodeScannerModal = show)
    }

    fun scanAndAddToCart(skuOrBarcode: String): InventoryItem? {
        val cleanQuery = skuOrBarcode.trim()
        if (cleanQuery.isBlank()) return null

        val item = _uiState.value.inventoryList.find {
            it.sku.equals(cleanQuery, ignoreCase = true) ||
                    it.id.equals(cleanQuery, ignoreCase = true) ||
                    it.name.contains(cleanQuery, ignoreCase = true)
        }

        if (item != null) {
            // Retail products have no hire price: ring them up at the retail price.
            val isHireScan = item.hirePrice > 0.0
            val newCartItem = CartItem(
                itemId = item.id,
                name = item.name,
                hirePrice = if (isHireScan) item.hirePrice else item.retailPrice,
                selectedSize = item.availableSizes.split(",").firstOrNull()?.trim() ?: "M",
                imageResName = item.imageResName,
                itemType = if (isHireScan) "Hire" else "Retail",
                customImageUri = item.customImageUri
            )
            val newState = _uiState.value.copy(cartItems = _uiState.value.cartItems + newCartItem)
            _uiState.value = newState
            persistDraftTransaction(newState)
        }
        return item
    }

    fun scanAndReturnSuit(skuOrBarcode: String): ReturnScanResult {
        val cleanQuery = skuOrBarcode.trim()
        if (cleanQuery.isBlank()) {
            return ReturnScanResult(false, "Please enter or scan a valid barcode")
        }

        val matchingItem = _uiState.value.inventoryList.find {
            it.sku.equals(cleanQuery, ignoreCase = true) ||
                    it.id.equals(cleanQuery, ignoreCase = true) ||
                    it.name.contains(cleanQuery, ignoreCase = true)
        }

        val orders = _uiState.value.bookingOrdersList

        // 1. Search for an ACTIVE (unreturned) rental order matching barcode / item / order ID
        val activeRentalOrder = orders.find { order ->
            val isRental = !order.orderType.equals("Purchased", ignoreCase = true) && !order.hireStatus.equals("Purchased", ignoreCase = true)
            val matchesOrder = order.id.equals(cleanQuery, ignoreCase = true) ||
                    order.itemsJson.contains(cleanQuery, ignoreCase = true) ||
                    (matchingItem != null && (
                        order.itemsJson.contains(matchingItem.id, ignoreCase = true) ||
                        order.itemsJson.contains(matchingItem.sku, ignoreCase = true) ||
                        order.itemsJson.contains(matchingItem.name, ignoreCase = true)
                    ))
            isRental && !order.isReturned && matchesOrder
        }

        if (activeRentalOrder != null) {
            // Execute exact same handler used by manual Mark as Returned button
            updateOrderStatus(activeRentalOrder.id, isReturned = true, status = "Returned & Cleaned")
            return ReturnScanResult(
                success = true,
                message = "Order #${activeRentalOrder.id} (${activeRentalOrder.customerName}) marked as RETURNED! Suit stock updated (+1).",
                order = activeRentalOrder,
                item = matchingItem
            )
        }

        // 2. Check if there was an order that is ALREADY returned
        val returnedOrder = orders.find { order ->
            val isRental = !order.orderType.equals("Purchased", ignoreCase = true) && !order.hireStatus.equals("Purchased", ignoreCase = true)
            val matchesOrder = order.id.equals(cleanQuery, ignoreCase = true) ||
                    order.itemsJson.contains(cleanQuery, ignoreCase = true) ||
                    (matchingItem != null && (
                        order.itemsJson.contains(matchingItem.id, ignoreCase = true) ||
                        order.itemsJson.contains(matchingItem.sku, ignoreCase = true) ||
                        order.itemsJson.contains(matchingItem.name, ignoreCase = true)
                    ))
            isRental && order.isReturned && matchesOrder
        }

        if (returnedOrder != null) {
            return ReturnScanResult(
                success = false,
                message = "Warning: Item already returned for Order #${returnedOrder.id} (${returnedOrder.customerName}). Stock unchanged.",
                order = returnedOrder,
                item = matchingItem
            )
        }

        return ReturnScanResult(
            success = false,
            message = "Order Not Found: No active rental order linked to barcode '$cleanQuery'.",
            order = null,
            item = matchingItem
        )
    }

    // Service Management (Repairs, Alterations & Dry Cleaning)
    fun addServiceToCart(service: ServiceItem) {
        val newCartItem = CartItem(
            itemId = service.id,
            name = "${service.name} (${service.subcategory})",
            hirePrice = service.price,
            selectedSize = "Service Ticket",
            imageResName = "img_accessories_set_1785379147263"
        )
        val updatedCart = _uiState.value.cartItems + newCartItem
        val newState = _uiState.value.copy(cartItems = updatedCart)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    fun updateServicePrice(serviceId: String, newPrice: Double) {
        viewModelScope.launch {
            repository.updateServicePrice(serviceId, newPrice)
        }
    }

    fun addServiceItem(serviceItem: ServiceItem) {
        viewModelScope.launch {
            repository.saveServiceItem(serviceItem)
        }
    }

    fun deleteServiceItem(serviceId: String) {
        viewModelScope.launch {
            repository.deleteServiceItemById(serviceId)
        }
    }

    // Customer Selection & Management
    fun selectCustomerForView(customer: Customer) {
        val newState = _uiState.value.copy(
            selectedCustomerForView = customer,
            customer = customer
        )
        _uiState.value = newState
        persistDraftTransaction(newState)
        sessionManager.saveSelectedCustomerForViewId(customer.id)
    }

    fun addCustomer(customer: Customer) {
        val updatedList = (_uiState.value.customersList.filterNot { it.id == customer.id } + customer)
        val newState = _uiState.value.copy(
            customersList = updatedList,
            selectedCustomerForView = customer,
            customer = customer
        )
        _uiState.value = newState
        persistDraftTransaction(newState)
        sessionManager.saveSelectedCustomerForViewId(customer.id)
        viewModelScope.launch {
            repository.saveCustomer(customer)
        }
    }

    fun updateCustomer(customer: Customer) {
        val updatedList = _uiState.value.customersList.map { if (it.id == customer.id) customer else it }
        val newState = _uiState.value.copy(
            customersList = updatedList,
            selectedCustomerForView = customer,
            customer = if (_uiState.value.customer.id == customer.id) customer else _uiState.value.customer
        )
        _uiState.value = newState
        persistDraftTransaction(newState)
        sessionManager.saveSelectedCustomerForViewId(customer.id)
        viewModelScope.launch {
            repository.updateCustomer(customer)
        }
    }

    fun deleteCustomer(customer: Customer) {
        val updatedList = _uiState.value.customersList.filterNot { it.id == customer.id }
        val nextSelected = updatedList.firstOrNull()
        val newState = _uiState.value.copy(
            customersList = updatedList,
            selectedCustomerForView = nextSelected,
            customer = if (_uiState.value.customer.id == customer.id) {
                Customer(id = "cust_new", name = "", phone = "", email = "", address = "", status = "New Guest", eventType = "")
            } else _uiState.value.customer
        )
        _uiState.value = newState
        persistDraftTransaction(newState)
        sessionManager.saveSelectedCustomerForViewId(nextSelected?.id ?: "")
        viewModelScope.launch {
            repository.deleteCustomer(customer)
        }
    }

    fun deleteCustomerById(id: String) {
        val updatedList = _uiState.value.customersList.filterNot { it.id == id }
        val nextSelected = if (_uiState.value.selectedCustomerForView?.id == id) updatedList.firstOrNull() else _uiState.value.selectedCustomerForView
        val newState = _uiState.value.copy(
            customersList = updatedList,
            selectedCustomerForView = nextSelected,
            customer = if (_uiState.value.customer.id == id) {
                Customer(id = "cust_new", name = "", phone = "", email = "", address = "", status = "New Guest", eventType = "")
            } else _uiState.value.customer
        )
        _uiState.value = newState
        persistDraftTransaction(newState)
        sessionManager.saveSelectedCustomerForViewId(nextSelected?.id ?: "")
        viewModelScope.launch {
            repository.deleteCustomerById(id)
        }
    }

    // Bluetooth POS Printer Modal Control
    fun openBluetoothPrinterModal(order: BookingOrder? = null) {
        _uiState.value = _uiState.value.copy(
            showBluetoothPrinterModal = true,
            selectedReceiptOrder = order ?: _uiState.value.selectedReceiptOrder
        )
    }

    fun closeBluetoothPrinterModal() {
        _uiState.value = _uiState.value.copy(showBluetoothPrinterModal = false)
    }

    // Discount Management
    fun setDiscountAmount(amount: Double) {
        val newState = _uiState.value.copy(discountAmount = amount, discountPercent = 0.0)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    fun setDiscountPercent(percent: Double) {
        val newState = _uiState.value.copy(discountPercent = percent, discountAmount = 0.0)
        _uiState.value = newState
        persistDraftTransaction(newState)
    }

    // Customer Loyalty Program Sync
    fun syncCustomerLoyalty(customer: Customer) {
        viewModelScope.launch {
            val updatedPoints = customer.loyaltyPoints + 50
            val newTier = when {
                updatedPoints >= 500 -> "Platinum VIP Tier"
                updatedPoints >= 200 -> "Gold Tier Member"
                else -> "Silver Tier Member"
            }
            val formattedTime = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.UK).format(java.util.Date())
            val updatedCustomer = customer.copy(
                loyaltyPoints = updatedPoints,
                loyaltyTier = newTier,
                lastLoyaltySync = "Synced $formattedTime"
            )
            repository.saveCustomer(updatedCustomer)
            _uiState.value = _uiState.value.copy(
                selectedCustomerForView = updatedCustomer,
                customer = if (_uiState.value.customer.id == customer.id) updatedCustomer else _uiState.value.customer
            )
        }
    }

    // Refund Management
    fun processRefund(orderId: String, refundAmount: Double, refundReason: String, refundMethod: String) {
        val newStatus = "REFUNDED (£${String.format("%.2f", refundAmount)})"
        val refundJson = """[{"method":"Refund ($refundMethod)","amount":-$refundAmount,"reason":"$refundReason"}]"""
        viewModelScope.launch {
            repository.updateOrderRefund(orderId, newStatus, refundJson)
        }
    }

    fun renameSubcategory(category: String, oldSubcategory: String, newSubcategory: String) {
        viewModelScope.launch {
            if (category.equals("DRY_CLEANING", ignoreCase = true) || category.equals("ALTERATION", ignoreCase = true) || category.equals("HOUSEHOLD", ignoreCase = true)) {
                repository.updateServiceSubcategory(category, oldSubcategory, newSubcategory)
            } else {
                repository.updateInventorySubcategory(category, oldSubcategory, newSubcategory)
            }
        }
    }

    // Reports & Database Reset Script
    fun clearAllOrderData() {
        _uiState.value = _uiState.value.copy(bookingOrdersList = emptyList())
        viewModelScope.launch {
            repository.clearAllOrders()
        }
    }

    // Automated Loyalty Re-engagement & Win-Back Email System
    fun setInactivityThreshold(days: Int) {
        val newDays = days.coerceAtLeast(1)
        _uiState.value = _uiState.value.copy(inactivityThresholdDays = newDays)
        sessionManager.saveInactivityThreshold(newDays)
    }

    fun setCustomEmailApiKey(key: String) {
        val trimmed = key.trim()
        _uiState.value = _uiState.value.copy(customEmailApiKey = trimmed)
        sessionManager.saveCustomEmailApiKey(trimmed)
    }

    fun openEmailPreview(customer: Customer) {
        _uiState.value = _uiState.value.copy(
            selectedCustomerForEmailPreview = customer,
            isEmailPreviewDialogOpen = true
        )
    }

    fun closeEmailPreview() {
        _uiState.value = _uiState.value.copy(
            selectedCustomerForEmailPreview = null,
            isEmailPreviewDialogOpen = false
        )
    }

    fun clearReengagementStatus() {
        _uiState.value = _uiState.value.copy(reengagementStatusMessage = null)
    }

    fun sendWinBackEmail(customer: Customer) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSendingWinBackEmail = true)
            val result = com.example.data.service.EmailReengagementService.sendReengagementEmail(
                customer = customer,
                apiKey = _uiState.value.customEmailApiKey
            )
            if (result.success) {
                val now = System.currentTimeMillis()
                repository.updateWinBackStatus(customer.id, true, now)
                val updatedList = _uiState.value.customersList.map { cust ->
                    if (cust.id == customer.id) {
                        cust.copy(winBackSent = true, lastEmailSentTimestamp = now)
                    } else cust
                }
                _uiState.value = _uiState.value.copy(
                    customersList = updatedList,
                    selectedCustomerForView = if (_uiState.value.selectedCustomerForView?.id == customer.id) {
                        _uiState.value.selectedCustomerForView?.copy(winBackSent = true, lastEmailSentTimestamp = now)
                    } else _uiState.value.selectedCustomerForView,
                    isSendingWinBackEmail = false,
                    reengagementStatusMessage = "Win-back email dispatched successfully to ${customer.name} (${customer.email})."
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isSendingWinBackEmail = false,
                    reengagementStatusMessage = "Failed to send email to ${customer.name}: ${result.statusMessage}"
                )
            }
        }
    }

    fun sendAllInactiveWinBackEmails() {
        viewModelScope.launch {
            val state = _uiState.value
            val thresholdMillis = state.inactivityThresholdDays * 24L * 60 * 60 * 1000
            val now = System.currentTimeMillis()
            val inactiveCustomers = state.customersList.filter { cust ->
                val daysSince = (now - cust.lastPurchaseTimestamp)
                daysSince >= thresholdMillis && !cust.winBackSent && cust.email.isNotBlank()
            }

            if (inactiveCustomers.isEmpty()) {
                _uiState.value = _uiState.value.copy(
                    reengagementStatusMessage = "No inactive customers pending win-back email for threshold ${state.inactivityThresholdDays} days."
                )
                return@launch
            }

            _uiState.value = _uiState.value.copy(isSendingWinBackEmail = true)
            var successCount = 0
            var failCount = 0

            for (customer in inactiveCustomers) {
                val result = com.example.data.service.EmailReengagementService.sendReengagementEmail(
                    customer = customer,
                    apiKey = state.customEmailApiKey
                )
                if (result.success) {
                    val timestamp = System.currentTimeMillis()
                    repository.updateWinBackStatus(customer.id, true, timestamp)
                    successCount++
                } else {
                    failCount++
                }
            }

            // Reload fresh customer list after batch update
            val updatedList = _uiState.value.customersList.map { cust ->
                if (inactiveCustomers.any { it.id == cust.id }) {
                    cust.copy(winBackSent = true, lastEmailSentTimestamp = System.currentTimeMillis())
                } else cust
            }
            _uiState.value = _uiState.value.copy(
                customersList = updatedList,
                isSendingWinBackEmail = false,
                reengagementStatusMessage = "Batch win-back dispatch completed. Sent: $successCount, Failed/Skipped: $failCount."
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        wifiDirectManager.release()
    }
}
