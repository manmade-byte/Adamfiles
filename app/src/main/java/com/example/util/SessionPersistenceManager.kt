package com.example.util

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.data.model.User
import org.json.JSONArray
import org.json.JSONObject

data class UserSessionData(
    val isLoggedIn: Boolean,
    val user: User?,
    val storeLocation: String,
    val activeCashierName: String,
    val staffRole: String
)

data class DraftTransactionData(
    val activeNavTab: String,
    val cartItems: List<CartItem>,
    val customer: Customer,
    val eventName: String,
    val collectionDate: String,
    val returnDate: String,
    val dateRange: String,
    val storeLocation: String,
    val bookingFee: Double,
    val securityDeposit: Double,
    val fittingStatus: String,
    val hireStatus: String,
    val discountAmount: Double,
    val discountPercent: Double,
    val defaultTaxRate: Double
)

class SessionPersistenceManager(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("elbe_pos_session_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_IS_LOGGED_IN = "key_is_logged_in"
        private const val KEY_USER_JSON = "key_user_json"
        private const val KEY_STORE_LOCATION = "key_store_location"
        private const val KEY_ACTIVE_CASHIER = "key_active_cashier"
        private const val KEY_STAFF_ROLE = "key_staff_role"

        // Draft Transaction Keys
        private const val KEY_ACTIVE_NAV_TAB = "key_active_nav_tab"
        private const val KEY_CART_ITEMS_JSON = "key_cart_items_json"
        private const val KEY_CUSTOMER_JSON = "key_customer_json"
        private const val KEY_EVENT_NAME = "key_event_name"
        private const val KEY_COLLECTION_DATE = "key_collection_date"
        private const val KEY_RETURN_DATE = "key_return_date"
        private const val KEY_DATE_RANGE = "key_date_range"
        private const val KEY_TX_STORE_LOCATION = "key_tx_store_location"
        private const val KEY_BOOKING_FEE = "key_booking_fee"
        private const val KEY_SECURITY_DEPOSIT = "key_security_deposit"
        private const val KEY_FITTING_STATUS = "key_fitting_status"
        private const val KEY_HIRE_STATUS = "key_hire_status"
        private const val KEY_DISCOUNT_AMOUNT = "key_discount_amount"
        private const val KEY_DISCOUNT_PERCENT = "key_discount_percent"
        private const val KEY_DEFAULT_TAX_RATE = "key_default_tax_rate"

        // System Configuration Keys
        private const val KEY_PRINTER_IP = "key_printer_ip"
        private const val KEY_CARD_READER_IP = "key_card_reader_ip"
        private const val KEY_SYSTEM_TAX_RATE = "key_system_tax_rate"
        private const val KEY_LATE_FEE_PER_DAY = "key_late_fee_per_day"
        private const val KEY_INACTIVITY_THRESHOLD_DAYS = "key_inactivity_threshold_days"
        private const val KEY_CUSTOM_EMAIL_API_KEY = "key_custom_email_api_key"

        // Bluetooth Printer Preferences
        private const val KEY_PRINTER_PAPER_WIDTH = "key_printer_paper_width"
        private const val KEY_AUTO_PRINT_ON_PAYMENT = "key_auto_print_on_payment"
        private const val KEY_SELECTED_CUSTOMER_ID = "key_selected_customer_id"

        // One-time products wipe migration flag & clean baseline flag
        private const val KEY_PRODUCTS_PURGED_V1 = "key_products_purged_fresh_start_v1"
        private const val KEY_REQUESTED_PRODUCTS_SYNCED = "key_requested_products_synced_v2"
        private const val KEY_SAMPLE_TX_PURGED_PROD = "key_sample_tx_purged_prod_v2"
        private const val KEY_DELETED_PRODUCT_IDS = "key_deleted_product_ids_v1"
        private const val KEY_DELETED_PRODUCT_NAMES = "key_deleted_product_names_v1"
    }

    // --- Deleted Products Persistence (ensures deleted products stay deleted) ---
    fun getDeletedProductIds(): Set<String> =
        prefs.getStringSet(KEY_DELETED_PRODUCT_IDS, emptySet()) ?: emptySet()

    fun addDeletedProductId(id: String) {
        val current = getDeletedProductIds().toMutableSet()
        current.add(id)
        prefs.edit().putStringSet(KEY_DELETED_PRODUCT_IDS, current).apply()
    }

    fun removeDeletedProductId(id: String) {
        val current = getDeletedProductIds().toMutableSet()
        if (current.remove(id)) {
            prefs.edit().putStringSet(KEY_DELETED_PRODUCT_IDS, current).apply()
        }
    }

    fun getDeletedProductNames(): Set<String> =
        prefs.getStringSet(KEY_DELETED_PRODUCT_NAMES, emptySet()) ?: emptySet()

    fun addDeletedProductName(name: String) {
        val clean = name.trim().lowercase()
        if (clean.isNotBlank()) {
            val current = getDeletedProductNames().toMutableSet()
            current.add(clean)
            prefs.edit().putStringSet(KEY_DELETED_PRODUCT_NAMES, current).apply()
        }
    }

    fun removeDeletedProductName(name: String) {
        val clean = name.trim().lowercase()
        val current = getDeletedProductNames().toMutableSet()
        if (current.remove(clean)) {
            prefs.edit().putStringSet(KEY_DELETED_PRODUCT_NAMES, current).apply()
        }
    }

    // --- Bluetooth Printer Preferences ---
    fun getPaperWidth(): String = prefs.getString(KEY_PRINTER_PAPER_WIDTH, "80mm") ?: "80mm"

    fun setPaperWidth(width: String) {
        prefs.edit().putString(KEY_PRINTER_PAPER_WIDTH, width).apply()
    }

    fun getAutoPrintOnPayment(): Boolean = prefs.getBoolean(KEY_AUTO_PRINT_ON_PAYMENT, true)

    fun setAutoPrintOnPayment(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_PRINT_ON_PAYMENT, enabled).apply()
    }

    // --- Customer Selection Persistence ---
    fun saveSelectedCustomerForViewId(id: String) {
        prefs.edit().putString(KEY_SELECTED_CUSTOMER_ID, id).apply()
    }

    fun getSelectedCustomerForViewId(): String =
        prefs.getString(KEY_SELECTED_CUSTOMER_ID, "") ?: ""

    // --- Production Baseline Purge Flag ---
    fun hasPurgedSampleTransactionBaseline(): Boolean = prefs.getBoolean(KEY_SAMPLE_TX_PURGED_PROD, false)

    fun markSampleTransactionBaselinePurged() {
        prefs.edit().putBoolean(KEY_SAMPLE_TX_PURGED_PROD, true).apply()
    }

    fun hasPurgedInitialProducts(): Boolean = prefs.getBoolean(KEY_PRODUCTS_PURGED_V1, false)

    fun markInitialProductsPurged() {
        prefs.edit().putBoolean(KEY_PRODUCTS_PURGED_V1, true).apply()
    }

    fun hasSyncedRequestedProducts(): Boolean = prefs.getBoolean(KEY_REQUESTED_PRODUCTS_SYNCED, false)

    fun markRequestedProductsSynced() {
        prefs.edit().putBoolean(KEY_REQUESTED_PRODUCTS_SYNCED, true).apply()
    }

    // --- System Configuration Persistence ---
    data class AppConfigData(
        val printerIp: String = "192.168.1.150",
        val cardReaderIp: String = "192.168.1.151",
        val defaultTaxRate: Double = 20.0,
        val lateFeePerDay: Double = 25.0,
        val inactivityThresholdDays: Int = 30,
        val customEmailApiKey: String = ""
    )

    fun saveConfiguration(
        printerIp: String,
        cardReaderIp: String,
        defaultTaxRate: Double,
        lateFeePerDay: Double,
        inactivityThresholdDays: Int,
        customEmailApiKey: String
    ) {
        prefs.edit()
            .putString(KEY_PRINTER_IP, printerIp)
            .putString(KEY_CARD_READER_IP, cardReaderIp)
            .putFloat(KEY_SYSTEM_TAX_RATE, defaultTaxRate.toFloat())
            .putFloat(KEY_LATE_FEE_PER_DAY, lateFeePerDay.toFloat())
            .putInt(KEY_INACTIVITY_THRESHOLD_DAYS, inactivityThresholdDays)
            .putString(KEY_CUSTOM_EMAIL_API_KEY, customEmailApiKey)
            .apply()
    }

    fun saveInactivityThreshold(days: Int) {
        prefs.edit().putInt(KEY_INACTIVITY_THRESHOLD_DAYS, days).apply()
    }

    fun saveCustomEmailApiKey(key: String) {
        prefs.edit().putString(KEY_CUSTOM_EMAIL_API_KEY, key).apply()
    }

    fun saveStoreLocation(storeLocation: String) {
        prefs.edit().putString(KEY_STORE_LOCATION, storeLocation).apply()
    }

    fun loadConfiguration(): AppConfigData {
        return AppConfigData(
            printerIp = prefs.getString(KEY_PRINTER_IP, "192.168.1.150") ?: "192.168.1.150",
            cardReaderIp = prefs.getString(KEY_CARD_READER_IP, "192.168.1.151") ?: "192.168.1.151",
            defaultTaxRate = prefs.getFloat(KEY_SYSTEM_TAX_RATE, 20.0f).toDouble(),
            lateFeePerDay = prefs.getFloat(KEY_LATE_FEE_PER_DAY, 25.0f).toDouble(),
            inactivityThresholdDays = prefs.getInt(KEY_INACTIVITY_THRESHOLD_DAYS, 30),
            customEmailApiKey = prefs.getString(KEY_CUSTOM_EMAIL_API_KEY, "") ?: ""
        )
    }

    // --- Authentication Session ---
    fun saveUserSession(user: User, storeLocation: String, isLoggedIn: Boolean = true) {
        val userJson = JSONObject().apply {
            put("id", user.id)
            put("username", user.username)
            put("pin", user.pin)
            put("fullName", user.fullName)
            put("role", user.role)
            put("storeLocation", user.storeLocation)
            put("isActive", user.isActive)
        }.toString()

        prefs.edit()
            .putBoolean(KEY_IS_LOGGED_IN, isLoggedIn)
            .putString(KEY_USER_JSON, userJson)
            .putString(KEY_STORE_LOCATION, storeLocation)
            .putString(KEY_ACTIVE_CASHIER, user.fullName)
            .putString(KEY_STAFF_ROLE, user.role)
            .apply()
    }

    fun setUserLoggedIn(isLoggedIn: Boolean) {
        prefs.edit().putBoolean(KEY_IS_LOGGED_IN, isLoggedIn).apply()
    }

    fun loadUserSession(): UserSessionData {
        // Startup flow: authentication is mandatory on launch. Access to dashboard is blocked until user logs in.
        val isLoggedIn = false
        val storeLocation = prefs.getString(KEY_STORE_LOCATION, "ELBE Weybridge Store") ?: "ELBE Weybridge Store"
        val activeCashier = prefs.getString(KEY_ACTIVE_CASHIER, "Elbek") ?: "Elbek"
        val staffRole = prefs.getString(KEY_STAFF_ROLE, "Admin") ?: "Admin"
        val userJson = prefs.getString(KEY_USER_JSON, null)

        val user = if (!userJson.isNullOrBlank()) {
            try {
                val obj = JSONObject(userJson)
                User(
                    id = obj.optString("id", "usr_elbek"),
                    username = obj.optString("username", "elbek"),
                    pin = obj.optString("pin", "1111"),
                    fullName = obj.optString("fullName", activeCashier),
                    role = obj.optString("role", staffRole),
                    storeLocation = obj.optString("storeLocation", storeLocation),
                    isActive = obj.optBoolean("isActive", true)
                )
            } catch (e: Exception) {
                User("usr_elbek", "elbek", "1111", "Elbek", "Admin", "ELBE Weybridge Store", true)
            }
        } else {
            // Default admin user if none saved yet
            User("usr_elbek", "elbek", "1111", "Elbek", "Admin", "ELBE Weybridge Store", true)
        }

        return UserSessionData(
            isLoggedIn = isLoggedIn,
            user = user,
            storeLocation = storeLocation,
            activeCashierName = activeCashier,
            staffRole = staffRole
        )
    }

    // --- Draft Transaction Persistence ---
    fun saveDraftTransaction(
        activeNavTab: String,
        cartItems: List<CartItem>,
        customer: Customer,
        eventName: String,
        collectionDate: String,
        returnDate: String,
        dateRange: String,
        storeLocation: String,
        bookingFee: Double,
        securityDeposit: Double,
        fittingStatus: String,
        hireStatus: String,
        discountAmount: Double,
        discountPercent: Double,
        defaultTaxRate: Double
    ) {
        val cartJsonArray = JSONArray()
        cartItems.forEach { item ->
            val obj = JSONObject().apply {
                put("itemId", item.itemId)
                put("name", item.name)
                put("hirePrice", item.hirePrice)
                put("selectedSize", item.selectedSize)
                put("imageResName", item.imageResName)
                put("itemType", item.itemType)
                put("customImageUri", item.customImageUri ?: "")
            }
            cartJsonArray.put(obj)
        }

        val custJsonObj = JSONObject().apply {
            put("id", customer.id)
            put("name", customer.name)
            put("phone", customer.phone)
            put("email", customer.email)
            put("address", customer.address)
            put("eventType", customer.eventType)
            put("chestSize", customer.chestSize)
            put("waistSize", customer.waistSize)
            put("loyaltyPoints", customer.loyaltyPoints)
            put("loyaltyTier", customer.loyaltyTier)
            put("status", customer.status)
            put("orderType", customer.orderType)
            put("hasUnreturnedSuit", customer.hasUnreturnedSuit)
            put("lastPurchaseTimestamp", customer.lastPurchaseTimestamp)
            put("lastPurchaseDate", customer.lastPurchaseDate)
            put("winBackSent", customer.winBackSent)
            put("lastEmailSentTimestamp", customer.lastEmailSentTimestamp)
            put("lastLoyaltySync", customer.lastLoyaltySync)
        }

        prefs.edit()
            .putString(KEY_ACTIVE_NAV_TAB, activeNavTab)
            .putString(KEY_CART_ITEMS_JSON, cartJsonArray.toString())
            .putString(KEY_CUSTOMER_JSON, custJsonObj.toString())
            .putString(KEY_EVENT_NAME, eventName)
            .putString(KEY_COLLECTION_DATE, collectionDate)
            .putString(KEY_RETURN_DATE, returnDate)
            .putString(KEY_DATE_RANGE, dateRange)
            .putString(KEY_TX_STORE_LOCATION, storeLocation)
            .putFloat(KEY_BOOKING_FEE, bookingFee.toFloat())
            .putFloat(KEY_SECURITY_DEPOSIT, securityDeposit.toFloat())
            .putString(KEY_FITTING_STATUS, fittingStatus)
            .putString(KEY_HIRE_STATUS, hireStatus)
            .putFloat(KEY_DISCOUNT_AMOUNT, discountAmount.toFloat())
            .putFloat(KEY_DISCOUNT_PERCENT, discountPercent.toFloat())
            .putFloat(KEY_DEFAULT_TAX_RATE, defaultTaxRate.toFloat())
            .apply()
    }

    fun loadDraftTransaction(): DraftTransactionData {
        val activeNavTab = prefs.getString(KEY_ACTIVE_NAV_TAB, "UNRETURNED") ?: "UNRETURNED"
        val cartJsonStr = prefs.getString(KEY_CART_ITEMS_JSON, null)
        val custJsonStr = prefs.getString(KEY_CUSTOMER_JSON, null)
        val eventName = prefs.getString(KEY_EVENT_NAME, "") ?: ""
        val collectionDate = prefs.getString(KEY_COLLECTION_DATE, "") ?: ""
        val returnDate = prefs.getString(KEY_RETURN_DATE, "") ?: ""
        val dateRange = prefs.getString(KEY_DATE_RANGE, "") ?: ""
        val storeLocation = prefs.getString(KEY_TX_STORE_LOCATION, "ELBE Weybridge") ?: "ELBE Weybridge"
        val bookingFee = prefs.getFloat(KEY_BOOKING_FEE, 0f).toDouble()
        val securityDeposit = prefs.getFloat(KEY_SECURITY_DEPOSIT, 0f).toDouble()
        val fittingStatus = prefs.getString(KEY_FITTING_STATUS, "No Fitting Scheduled") ?: "No Fitting Scheduled"
        val hireStatus = prefs.getString(KEY_HIRE_STATUS, "New Order") ?: "New Order"
        val discountAmount = prefs.getFloat(KEY_DISCOUNT_AMOUNT, 0f).toDouble()
        val discountPercent = prefs.getFloat(KEY_DISCOUNT_PERCENT, 0f).toDouble()
        val defaultTaxRate = prefs.getFloat(KEY_DEFAULT_TAX_RATE, 20f).toDouble()

        val cartItems = mutableListOf<CartItem>()
        if (!cartJsonStr.isNullOrBlank()) {
            try {
                val array = JSONArray(cartJsonStr)
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val customUri = obj.optString("customImageUri", "")
                    cartItems.add(
                        CartItem(
                            itemId = obj.optString("itemId", ""),
                            name = obj.optString("name", ""),
                            hirePrice = obj.optDouble("hirePrice", 0.0),
                            selectedSize = obj.optString("selectedSize", "40R"),
                            imageResName = obj.optString("imageResName", "img_accessories_set_1785379147263"),
                            itemType = obj.optString("itemType", "Hire"),
                            customImageUri = if (customUri.isBlank()) null else customUri
                        )
                    )
                }
            } catch (e: Exception) {
                // Ignore parse errors, return empty list
            }
        }

        val customer = if (!custJsonStr.isNullOrBlank()) {
            try {
                val obj = JSONObject(custJsonStr)
                Customer(
                    id = obj.optString("id", "cust_new"),
                    name = obj.optString("name", ""),
                    phone = obj.optString("phone", ""),
                    email = obj.optString("email", ""),
                    address = obj.optString("address", ""),
                    eventType = obj.optString("eventType", ""),
                    chestSize = obj.optString("chestSize", "40R"),
                    waistSize = obj.optString("waistSize", "34R"),
                    loyaltyPoints = obj.optInt("loyaltyPoints", 0),
                    loyaltyTier = obj.optString("loyaltyTier", "Silver Tier Member"),
                    status = obj.optString("status", "New Guest"),
                    orderType = obj.optString("orderType", ""),
                    hasUnreturnedSuit = obj.optBoolean("hasUnreturnedSuit", false),
                    lastPurchaseTimestamp = obj.optLong("lastPurchaseTimestamp", System.currentTimeMillis()),
                    lastPurchaseDate = obj.optString("lastPurchaseDate", ""),
                    winBackSent = obj.optBoolean("winBackSent", false),
                    lastEmailSentTimestamp = obj.optLong("lastEmailSentTimestamp", 0L),
                    lastLoyaltySync = obj.optString("lastLoyaltySync", "")
                )
            } catch (e: Exception) {
                Customer(id = "cust_new", name = "", phone = "", email = "", address = "", status = "New Guest", eventType = "")
            }
        } else {
            Customer(id = "cust_new", name = "", phone = "", email = "", address = "", status = "New Guest", eventType = "")
        }

        return DraftTransactionData(
            activeNavTab = activeNavTab,
            cartItems = cartItems,
            customer = customer,
            eventName = eventName,
            collectionDate = collectionDate,
            returnDate = returnDate,
            dateRange = dateRange,
            storeLocation = storeLocation,
            bookingFee = bookingFee,
            securityDeposit = securityDeposit,
            fittingStatus = fittingStatus,
            hireStatus = hireStatus,
            discountAmount = discountAmount,
            discountPercent = discountPercent,
            defaultTaxRate = defaultTaxRate
        )
    }

    fun clearDraftTransaction() {
        prefs.edit()
            .remove(KEY_CART_ITEMS_JSON)
            .remove(KEY_CUSTOMER_JSON)
            .remove(KEY_EVENT_NAME)
            .remove(KEY_COLLECTION_DATE)
            .remove(KEY_RETURN_DATE)
            .remove(KEY_DATE_RANGE)
            .remove(KEY_BOOKING_FEE)
            .remove(KEY_SECURITY_DEPOSIT)
            .remove(KEY_FITTING_STATUS)
            .remove(KEY_HIRE_STATUS)
            .remove(KEY_DISCOUNT_AMOUNT)
            .remove(KEY_DISCOUNT_PERCENT)
            .apply()
    }
}
