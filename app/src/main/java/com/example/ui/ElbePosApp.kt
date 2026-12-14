package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bluetooth.PaperWidth
import com.example.bluetooth.PrinterConnectionStatus
import com.example.ui.components.*
import com.example.ui.dialogs.*
import com.example.ui.theme.*
import com.example.ui.views.*

@Composable
fun ElbePosApp(
    viewModel: PosViewModel
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val printerStatus by viewModel.bluetoothPrinterManager.connectionStatus.collectAsStateWithLifecycle()
    val discoveredDevices by viewModel.bluetoothPrinterManager.discoveredDevices.collectAsStateWithLifecycle()
    val paperWidth by viewModel.bluetoothPrinterManager.paperWidth.collectAsStateWithLifecycle()
    val autoPrintOnPayment by viewModel.bluetoothPrinterManager.autoPrintOnPayment.collectAsStateWithLifecycle()

    // Startup runtime permission prompt for Manifest.permission.BLUETOOTH_CONNECT
    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.BLUETOOTH_CONNECT] ?: true
        if (granted) {
            viewModel.bluetoothPrinterManager.startScan(context)
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val hasConnect = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
            if (!hasConnect) {
                btPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN
                    )
                )
            } else {
                viewModel.bluetoothPrinterManager.startScan(context)
            }
        } else {
            viewModel.bluetoothPrinterManager.startScan(context)
        }
    }

    if (!state.isLoggedIn) {
        // Luxury Authentication Screen (Dark Glassmorphic, Gold Accents, Role Security)
        LuxuryLoginScreen(
            usersList = state.usersList,
            storesList = state.storesList,
            onLoginSuccess = { user, selectedStore ->
                viewModel.login(user, selectedStore)
            }
        )
        return
    }

    Scaffold(
        topBar = {
            TopHeaderBar(
                storeLocation = state.storeLocation,
                staffName = state.activeCashierName,
                printerStatus = printerStatus,
                onOpenStoreManager = { viewModel.toggleStoreModal(true) },
                onOpenSettings = { viewModel.toggleSettingsModal(true) },
                onOpenBluetoothPrinter = { viewModel.openBluetoothPrinterModal() },
                onOpenBarcodeScanner = { viewModel.toggleBarcodeScannerModal(true) },
                onLogout = { viewModel.logout() }
            )
        },
        bottomBar = {
            BottomStatusBar(
                printerStatus = printerStatus,
                onOpenPrinterModal = { viewModel.openBluetoothPrinterModal() }
            )
        },
        containerColor = DarkHeaderBg
    ) { innerPadding ->
        val unreturnedOrders = remember(state.bookingOrdersList) {
            state.bookingOrdersList.filter { order ->
                !order.isReturned &&
                (order.orderType.equals("Hire", ignoreCase = true) ||
                 order.hireStatus.contains("Hire", ignoreCase = true) ||
                 order.hireStatus.contains("Overdue", ignoreCase = true) ||
                 !order.orderType.equals("Purchased", ignoreCase = true))
            }
        }
        val overdueOrdersCount = remember(unreturnedOrders) {
            unreturnedOrders.count {
                it.hireStatus.contains("Overdue", ignoreCase = true) || com.example.util.DateUtils.isDatePast(it.returnDate)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Left Sidebar Navigation (UNRETURNED SUITS is very first tab item before HOME)
            SidebarNavigation(
                selectedTab = state.activeNavTab,
                onTabSelected = { viewModel.selectNavTab(it) },
                unreturnedCount = unreturnedOrders.size,
                overdueCount = overdueOrdersCount
            )

            // Center View based on Active Navigation Tab
            Box(modifier = Modifier.weight(1f)) {
                when (state.activeNavTab) {
                    "UNRETURNED", "UNRETURNED SUITS" -> {
                        com.example.ui.views.UnreturnedSuitsView(
                            ordersList = state.bookingOrdersList,
                            onUpdateOrderStatus = { id, returned, status ->
                                viewModel.updateOrderStatus(id, returned, status)
                            },
                            onUpdateOrderPickupStatus = { id, pickedUp, status ->
                                viewModel.updateOrderPickupStatus(id, pickedUp, status)
                            },
                            onPrintReceipt = { order ->
                                viewModel.openReceiptForOrder(order)
                            },
                            onNavigateToSuitHire = {
                                viewModel.selectNavTab("SUIT HIRE")
                            },
                            userRole = state.currentUser?.role ?: "Admin"
                        )
                    }
                    "HOME" -> {
                        HomeCatalogView(
                            inventoryItems = state.inventoryList,
                            categoriesList = state.categoriesList,
                            bookingOrdersList = state.bookingOrdersList,
                            syncStatus = state.syncStatus,
                            onAddToCart = { item, _ -> viewModel.openTypeSelectionModalForItem(item) },
                            onNavigateToSuitHire = { viewModel.selectNavTab("UNRETURNED") },
                            onUpdateOrderStatus = if (state.currentUser?.role.equals("Cashier", ignoreCase = true)) null else { id, returned, status -> viewModel.updateOrderStatus(id, returned, status) }
                        )
                    }
                    "RETAIL SALES" -> {
                        RetailSalesView(
                            inventoryList = state.inventoryList,
                            categoriesList = state.categoriesList,
                            onAddToCart = { item, _ -> viewModel.openTypeSelectionModalForItem(item) }
                        )
                    }
                    "SUIT HIRE", "RENTALS" -> {
                        RentalsView(
                            inventoryList = state.inventoryList,
                            orders = state.bookingOrdersList,
                            onAddToCart = { item, initialType ->
                                viewModel.addToCartWithType(
                                    item = item,
                                    selectedSize = item.availableSizes.split(",").firstOrNull()?.trim() ?: "40R",
                                    itemType = initialType,
                                    priceToUse = if (initialType == "Hire") item.hirePrice else item.retailPrice
                                )
                            },
                            onOpenTypeSelectionModal = { item ->
                                viewModel.openTypeSelectionModalForItem(item)
                            },
                            onUpdateOrderStatus = { orderId, isReturned, status ->
                                viewModel.updateOrderStatus(orderId, isReturned, status)
                            },
                            onViewReceipt = { order ->
                                viewModel.openReceiptForOrder(order)
                            },
                            userRole = state.currentUser?.role ?: "Admin"
                        )
                    }
                    "TAILOR MADE SUITS" -> {
                        TailorMadeSuitsView(
                            inventoryList = state.inventoryList,
                            ordersList = state.bookingOrdersList,
                            onAddToCart = { item, _ -> viewModel.openTypeSelectionModalForItem(item) },
                            onViewReceipt = { order -> viewModel.openReceiptForOrder(order) },
                            onUpdateOrderProgress = { orderId, fitting, pickup ->
                                viewModel.updateTailorOrderProgress(orderId, fitting, pickup)
                            },
                            onSettleBalance = { order ->
                                viewModel.settleTailorOrderPickupBalance(order)
                            },
                            onAddProduct = { item -> viewModel.addProduct(item) },
                            onDeleteProduct = { id -> viewModel.deleteProduct(id) },
                            userRole = state.currentUser?.role ?: "Admin"
                        )
                    }
                    "REPAIRS & ALTERATIONS" -> {
                        RepairsAndAlterationsView(
                            serviceItems = state.serviceItemsList,
                            onAddServiceToCart = { service -> viewModel.addServiceToCart(service) },
                            onUpdateServicePrice = { id, newPrice -> viewModel.updateServicePrice(id, newPrice) },
                            onAddNewService = { service -> viewModel.addServiceItem(service) },
                            onDeleteServiceItem = { id -> viewModel.deleteServiceItem(id) },
                            onRenameSubcategory = { oldName, newName -> viewModel.renameSubcategory("ALTERATION", oldName, newName) }
                        )
                    }
                    "DRY CLEANING" -> {
                        DryCleaningView(
                            serviceItems = state.serviceItemsList,
                            onAddServiceToCart = { service -> viewModel.addServiceToCart(service) },
                            onUpdateServicePrice = { id, newPrice -> viewModel.updateServicePrice(id, newPrice) },
                            onAddNewService = { service -> viewModel.addServiceItem(service) },
                            onDeleteServiceItem = { id -> viewModel.deleteServiceItem(id) },
                            onRenameSubcategory = { oldName, newName -> viewModel.renameSubcategory("DRY_CLEANING", oldName, newName) }
                        )
                    }
                    "HOUSEHOLD" -> {
                        com.example.ui.views.HouseholdView(
                            serviceItems = state.serviceItemsList,
                            onAddServiceToCart = { service -> viewModel.addServiceToCart(service) },
                            onUpdateServicePrice = { id, newPrice -> viewModel.updateServicePrice(id, newPrice) },
                            onAddNewService = { service -> viewModel.addServiceItem(service) },
                            onDeleteServiceItem = { id -> viewModel.deleteServiceItem(id) },
                            onRenameSubcategory = { oldName, newName -> viewModel.renameSubcategory("HOUSEHOLD", oldName, newName) }
                        )
                    }
                    "CUSTOMERS" -> {
                        CustomersView(
                            customersList = state.customersList,
                            selectedCustomer = state.selectedCustomerForView,
                            bookingOrdersList = state.bookingOrdersList,
                            onSelectCustomer = { customer -> viewModel.selectCustomerForView(customer) },
                            onEditCustomer = { customer -> viewModel.updateCustomer(customer) },
                            onAddCustomer = { customer -> viewModel.addCustomer(customer) },
                            onDeleteCustomer = { customer -> viewModel.deleteCustomer(customer) },
                            onPrintReceipt = { order -> viewModel.openReceiptForOrder(order) },
                            onProcessRefund = { orderId, amount, reason, method ->
                                viewModel.processRefund(orderId, amount, reason, method)
                                val order = state.bookingOrdersList.find { it.id == orderId }
                                if (order != null) {
                                    viewModel.bluetoothPrinterManager.printRefundReceipt(
                                        context = context,
                                        order = order,
                                        refundAmount = amount,
                                        refundReason = reason,
                                        refundMethod = method,
                                        cashierName = state.currentUser?.fullName ?: "Manager",
                                        storeLocation = "ELBE WEYBRIDGE"
                                    )
                                }
                            },
                            onUpdatePickupStatus = { orderId, isPicked, status ->
                                viewModel.updateOrderPickupStatus(orderId, isPicked, status)
                            },
                            onSyncLoyalty = { customer -> viewModel.syncCustomerLoyalty(customer) },
                            userRole = state.currentUser?.role ?: "Admin"
                        )
                    }
                    "LOYALTY RE-ENGAGEMENT" -> {
                        com.example.ui.views.LoyaltyReengagementView(
                            customersList = state.customersList,
                            inactivityThresholdDays = state.inactivityThresholdDays,
                            isSendingEmail = state.isSendingWinBackEmail,
                            statusMessage = state.reengagementStatusMessage,
                            onThresholdChange = { days -> viewModel.setInactivityThreshold(days) },
                            onSendWinBackEmail = { cust -> viewModel.sendWinBackEmail(cust) },
                            onSendAllWinBackEmails = { viewModel.sendAllInactiveWinBackEmails() },
                            onOpenEmailPreview = { cust -> viewModel.openEmailPreview(cust) },
                            onClearStatusMessage = { viewModel.clearReengagementStatus() },
                            onDeleteCustomer = { cust -> viewModel.deleteCustomer(cust) },
                            userRole = state.currentUser?.role ?: "Admin"
                        )
                    }
                    "ORDER HISTORY" -> {
                        com.example.ui.views.OrderHistoryView(
                            ordersList = state.bookingOrdersList,
                            onPrintReceipt = { order -> viewModel.openReceiptForOrder(order) },
                            onProcessRefund = { orderId, amount, reason, method ->
                                viewModel.processRefund(orderId, amount, reason, method)
                                val order = state.bookingOrdersList.find { it.id == orderId }
                                if (order != null) {
                                    viewModel.bluetoothPrinterManager.printRefundReceipt(
                                        context = context,
                                        order = order,
                                        refundAmount = amount,
                                        refundReason = reason,
                                        refundMethod = method,
                                        cashierName = state.currentUser?.fullName ?: "Manager",
                                        storeLocation = "ELBE WEYBRIDGE"
                                    )
                                }
                            },
                            onUpdatePickupStatus = { orderId, isPicked, status ->
                                viewModel.updateOrderPickupStatus(orderId, isPicked, status)
                            },
                            onUpdateOrderStatus = { orderId, isReturned, status ->
                                viewModel.updateOrderStatus(orderId, isReturned, status)
                            },
                            onVerifyManagerPin = { pin -> viewModel.verifyManagerPin(pin) },
                            userRole = state.currentUser?.role ?: "Admin"
                        )
                    }
                    "INVENTORY" -> {
                        InventoryView(
                            inventoryList = state.inventoryList,
                            categoriesList = state.categoriesList,
                            onAddProduct = { item -> viewModel.addProduct(item) },
                            onUpdateStock = { id, stock -> viewModel.updateStockLevel(id, stock) },
                            onDeleteProduct = { id -> viewModel.deleteProduct(id) },
                            onAddCategory = { name, desc -> viewModel.addCategory(name, desc) },
                            onDeleteCategory = { id -> viewModel.deleteCategory(id) },
                            onUpdateItemImage = { id, imageUri -> viewModel.updateItemImage(id, imageUri) },
                            onRenameSubcategory = { cat, oldSub, newSub -> viewModel.renameSubcategory(cat, oldSub, newSub) },
                            onSaveProduct = { item -> viewModel.addProduct(item) },
                            userRole = state.currentUser?.role ?: "Admin"
                        )
                    }
                    "REPORTS" -> {
                        ReportsView(
                            orders = state.bookingOrdersList,
                            onClearReportData = { viewModel.clearAllOrderData() },
                            onExportPdfReport = { viewModel.toggleMonthlyReportPdfDialog(true) },
                            userRole = state.currentUser?.role ?: "Admin",
                            currentStoreLocation = state.storeLocation
                        )
                    }
                    else -> {
                        HomeCatalogView(
                            inventoryItems = state.inventoryList,
                            categoriesList = state.categoriesList,
                            bookingOrdersList = state.bookingOrdersList,
                            syncStatus = state.syncStatus,
                            onAddToCart = { item, _ -> viewModel.openTypeSelectionModalForItem(item) },
                            onNavigateToSuitHire = { viewModel.selectNavTab("SUIT HIRE") },
                            onUpdateOrderStatus = if (state.currentUser?.role.equals("Cashier", ignoreCase = true)) null else { id, returned, status -> viewModel.updateOrderStatus(id, returned, status) }
                        )
                    }
                }
            }

            // Right Booking Summary Pane
            BookingSummaryPane(
                eventName = state.eventName,
                dateRange = state.dateRange,
                collectionDate = state.collectionDate,
                returnDate = state.returnDate,
                storeLocation = state.storeLocation,
                customer = state.customer,
                cartItems = state.cartItems,
                bookingFee = state.bookingFee,
                securityDeposit = state.securityDeposit,
                onSecurityDepositChange = { viewModel.updateSecurityDeposit(it) },
                vatRate = state.defaultTaxRate,
                vatAmount = state.vatAmount,
                onVatRateChange = { viewModel.updateVatRate(it) },
                discountAmount = state.discountAmount,
                discountPercent = state.discountPercent,
                discountValue = state.discountValue,
                onDiscountAmountChange = { viewModel.setDiscountAmount(it) },
                onDiscountPercentChange = { viewModel.setDiscountPercent(it) },
                totalHireCost = state.totalHireItemsCost,
                totalCost = state.totalBookingCost,
                fittingStatus = state.fittingStatus,
                hireStatus = state.hireStatus,
                onRemoveCartItem = { viewModel.removeFromCart(it) },
                onUpdateCartItemPrice = { index, newPrice -> viewModel.updateCartItemPrice(index, newPrice) },
                onUpdateCartItemSize = { index, newSize -> viewModel.updateCartItemSize(index, newSize) },
                onClearCart = { viewModel.clearCart() },
                onEditBookingDetails = { viewModel.toggleEditBookingModal(true) },
                onEditCustomer = { viewModel.toggleEditCustomerModal(true) },
                onProceedToPayment = { viewModel.togglePaymentModal(true) },
                onPreviewReceipt = { viewModel.openDraftReceiptPreview() },
                userRole = state.currentUser?.role ?: "Admin"
            )
        }
    }

    // Modal Dialogs

    // Item Type Selection Pop-up Modal (Retail vs Hire)
    if (state.selectedItemForTypeModal != null) {
        ItemTypeSelectionModal(
            item = state.selectedItemForTypeModal!!,
            onDismiss = { viewModel.dismissTypeSelectionModal() },
            onConfirmAddToCart = { item, itemType, selectedSize, chosenPrice ->
                viewModel.addToCartWithType(item, selectedSize, itemType, chosenPrice)
            }
        )
    }

    if (state.showPaymentModal) {
        PaymentModal(
            totalCost = state.totalBookingCost,
            customerName = state.customer.name,
            customer = state.customer,
            eventName = state.eventName,
            dateRange = state.dateRange,
            collectionDate = state.collectionDate,
            returnDate = state.returnDate,
            onDismiss = { viewModel.togglePaymentModal(false) },
            onConfirmPayment = { splits -> viewModel.completePaymentWithSplits(splits) },
            onPreviewReceipt = { viewModel.openDraftReceiptPreview() }
        )
    }

    if (state.showEditBookingModal) {
        EditBookingModal(
            currentEvent = state.eventName,
            currentDates = state.dateRange,
            currentCollectionDate = state.collectionDate,
            currentReturnDate = state.returnDate,
            currentLocation = state.storeLocation,
            onDismiss = { viewModel.toggleEditBookingModal(false) },
            onSave = { event, dates, collectionDate, returnDate, location ->
                viewModel.updateBookingDetails(event, dates, collectionDate, returnDate, location)
                viewModel.toggleEditBookingModal(false)
            }
        )
    }

    if (state.showEditCustomerModal) {
        EditCustomerModal(
            customer = state.customer,
            onDismiss = { viewModel.toggleEditCustomerModal(false) },
            onSave = { updated ->
                viewModel.updateCustomerProfile(updated)
                viewModel.toggleEditCustomerModal(false)
            }
        )
    }

    if (state.showSettingsModal) {
        SettingsModal(
            currentPrinterIp = state.printerIp,
            currentCardReaderIp = state.cardReaderIp,
            currentTaxRate = state.defaultTaxRate,
            currentLateFee = state.lateFeePerDay,
            categoriesList = state.categoriesList,
            usersList = state.usersList,
            storesList = state.storesList,
            currentUserRole = state.currentUser?.role ?: "Cashier",
            onAddCategory = { name, desc -> viewModel.addCategory(name, desc) },
            onDeleteCategory = { id -> viewModel.deleteCategory(id) },
            onSaveUser = { user -> viewModel.saveUser(user) },
            onToggleUserActive = { id, active -> viewModel.toggleUserActiveStatus(id, active) },
            onDeleteUser = { id -> viewModel.deleteUser(id) },
            onSaveStore = { store -> viewModel.saveStoreLocation(store) },
            onDeleteStore = { store -> viewModel.deleteStoreLocation(store) },
            onDismiss = { viewModel.toggleSettingsModal(false) },
            onSaveSettings = { printer, cardReader, tax, fee ->
                viewModel.updateSettings(printer, cardReader, tax, fee)
                viewModel.toggleSettingsModal(false)
            }
        )
    }

    if (state.showStoreModal) {
        StoreManagementModal(
            currentStoreLocation = state.storeLocation,
            storesList = state.storesList,
            onSelectStore = { storeName ->
                viewModel.selectStoreLocation(storeName)
                viewModel.toggleStoreModal(false)
            },
            onSaveStore = { store -> viewModel.saveStoreLocation(store) },
            onDeleteStore = { store -> viewModel.deleteStoreLocation(store) },
            onDismiss = { viewModel.toggleStoreModal(false) }
        )
    }


    if (state.showReceiptDialog && state.selectedReceiptOrder != null) {
        A2ReceiptDialog(
            order = state.selectedReceiptOrder!!,
            cartItems = state.cartItems,
            printerIp = state.printerIp,
            printerStatus = printerStatus,
            onDismiss = { viewModel.toggleReceiptDialog(false) },
            onPrint = {
                viewModel.bluetoothPrinterManager.printOrderReceipt(
                    context,
                    state.selectedReceiptOrder!!,
                    state.activeCashierName,
                    state.storeLocation
                )
                viewModel.toggleReceiptDialog(false)
            },
            onWirelessSystemPrint = { includeTermsPage ->
                com.example.wireless.WirelessPrintHelper.printOrderViaAndroidPrintService(
                    context = context,
                    order = state.selectedReceiptOrder!!,
                    cartItems = state.cartItems,
                    storeLocation = state.storeLocation,
                    cashierName = state.activeCashierName,
                    includeTermsPage = includeTermsPage
                )
            },
            onProceedToPayment = { viewModel.proceedToPaymentFromPreview() }
        )
    }

    if (state.showBluetoothPrinterModal) {
        BluetoothPrinterDialog(
            printerManager = viewModel.bluetoothPrinterManager,
            currentStatus = printerStatus,
            discoveredDevices = discoveredDevices,
            wifiDirectManager = viewModel.wifiDirectManager,
            activeOrderToPrint = state.selectedReceiptOrder,
            cashierName = state.activeCashierName,
            storeLocation = state.storeLocation,
            onDismiss = { viewModel.closeBluetoothPrinterModal() }
        )
    }

    if (state.showMonthlyReportPdfDialog) {
        MonthlyReportPdfDialog(
            orders = state.bookingOrdersList,
            storeLocation = state.storeLocation,
            onDismiss = { viewModel.toggleMonthlyReportPdfDialog(false) }
        )
    }

    if (state.showBarcodeScannerModal) {
        com.example.ui.dialogs.BarcodeScannerModal(
            inventoryList = state.inventoryList,
            ordersList = state.bookingOrdersList,
            onScanAndAdd = { barcode -> viewModel.scanAndAddToCart(barcode) },
            onScanReturnSuit = { barcode -> viewModel.scanAndReturnSuit(barcode) },
            onDismiss = { viewModel.toggleBarcodeScannerModal(false) }
        )
    }

    // High Priority Authentication Red Flag Alert Modal (Triggered on login & startup when overdue suits exist)
    if (state.showAuthRedFlagModal) {
        val overdueOrders = remember(state.bookingOrdersList) {
            state.bookingOrdersList.filter { order ->
                !order.isReturned &&
                (order.orderType.equals("Hire", ignoreCase = true) || order.hireStatus.contains("Hire", ignoreCase = true) || !order.orderType.equals("Purchased", ignoreCase = true)) &&
                (order.hireStatus.contains("Overdue", ignoreCase = true) || com.example.util.DateUtils.isDatePast(order.returnDate))
            }
        }
        if (overdueOrders.isNotEmpty()) {
            RedFlagAuthAlertModal(
                overdueOrders = overdueOrders,
                onDismiss = { viewModel.dismissAuthRedFlagModal() },
                onNavigateToSuitHire = {
                    viewModel.dismissAuthRedFlagModal()
                    viewModel.selectNavTab("UNRETURNED")
                },
                onQuickReturn = { orderId ->
                    viewModel.updateOrderStatus(orderId, true, "Returned")
                }
            )
        }
    }
}
