package com.example.ui.views

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BookingOrder
import com.example.data.model.InventoryItem
import com.example.data.service.SyncStatus
import com.example.ui.components.AppImage
import com.example.ui.components.ElbeSearchBar
import com.example.ui.theme.*
import com.example.util.DateUtils
import org.json.JSONArray

data class SubcategoryCard(
    val title: String,
    val categoryGroup: String,
    val defaultImageRes: Int
)

fun extractItemsSummary(itemsJson: String): String {
    return try {
        val array = JSONArray(itemsJson)
        val names = mutableListOf<String>()
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val name = obj.optString("name", "")
            val size = obj.optString("selectedSize", "")
            if (name.isNotBlank()) {
                if (size.isNotBlank() && !size.equals("Service Ticket", ignoreCase = true)) {
                    names.add("$name ($size)")
                } else {
                    names.add(name)
                }
            }
        }
        if (names.isNotEmpty()) names.joinToString(", ") else "Tailored Suit Hire Item"
    } catch (e: Exception) {
        "Hired Suit / Tuxedo"
    }
}

@Composable
fun OverdueSuitReturnNotificationBanner(
    overdueOrders: List<BookingOrder>,
    pendingTodayOrders: List<BookingOrder>,
    onNavigateToSuitHire: () -> Unit,
    onQuickReturn: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var isExpanded by remember { mutableStateOf(true) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("overdue_suit_return_banner"),
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF2A0606),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFDC2626)),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFFDC2626)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Urgent Overdue Alert",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "HIGH-PRIORITY ALERT • ACTION REQUIRED",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFF6B6B),
                                letterSpacing = 1.sp
                            )
                            Surface(
                                color = Color(0xFFDC2626),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = if (overdueOrders.isNotEmpty()) "${overdueOrders.size} OVERDUE" else "${pendingTodayOrders.size} DUE TODAY",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (overdueOrders.size == 1) {
                                "Customer Hired Suit Flagged Overdue for Return"
                            } else if (overdueOrders.size > 1) {
                                "${overdueOrders.size} Customer Hired Suits Flagged Overdue for Return"
                            } else {
                                "${pendingTodayOrders.size} Customer Hired Suits Due for Return Today"
                            },
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onNavigateToSuitHire,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFDC2626),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("btn_view_overdue_suit_hire")
                    ) {
                        Text(
                            text = "OPEN SUIT HIRE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = { isExpanded = !isExpanded },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                            tint = Color(0xFFFFB4B4)
                        )
                    }
                }
            }

            if (isExpanded) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF5A1414), thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    overdueOrders.forEach { order ->
                        val daysOverdue = DateUtils.getDaysOverdue(order.returnDate).coerceAtLeast(1)
                        val itemsSummary = extractItemsSummary(order.itemsJson)

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF380808),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF8B1E1E)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = Color(0xFFEF4444),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "$daysOverdue DAYS OVERDUE",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Text(
                                            text = order.customerName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )

                                        Text(
                                            text = "•  Order #${order.id}",
                                            fontSize = 12.sp,
                                            color = Color(0xFFFFA8A8)
                                        )

                                        if (order.customerPhone.isNotBlank()) {
                                            Text(
                                                text = "•  📞 ${order.customerPhone}",
                                                fontSize = 12.sp,
                                                color = Color(0xFFE2E8F0)
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Hired Garment:",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFFFFB4B4)
                                        )
                                        Text(
                                            text = itemsSummary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        Text(
                                            text = "Return Due: ${order.returnDate}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFFFC0C0)
                                        )
                                        Text(
                                            text = "Branch: ${order.storeLocation}",
                                            fontSize = 11.sp,
                                            color = Color(0xFFCBD5E1)
                                        )
                                        Text(
                                            text = "Deposit Held: £${"%.2f".format(order.securityDeposit)}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = GoldPrimary
                                        )
                                    }
                                }

                                if (onQuickReturn != null) {
                                    Spacer(modifier = Modifier.width(12.dp))
                                    OutlinedButton(
                                        onClick = { onQuickReturn(order.id) },
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = Color(0xFF4ADE80)
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF22C55E)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "RECEIVE RETURN",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    pendingTodayOrders.forEach { order ->
                        val itemsSummary = extractItemsSummary(order.itemsJson)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFF281E08),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB45309)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = Color(0xFFF59E0B),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "DUE TODAY",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.Black,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        Text(
                                            text = order.customerName,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )

                                        Text(
                                            text = "•  Order #${order.id}",
                                            fontSize = 12.sp,
                                            color = Color(0xFFFDE68A)
                                        )
                                    }

                                    Text(
                                        text = "Hired: $itemsSummary • Due today at ${order.storeLocation}",
                                        fontSize = 12.sp,
                                        color = Color(0xFFFEF3C7)
                                    )
                                }

                                if (onQuickReturn != null) {
                                    OutlinedButton(
                                        onClick = { onQuickReturn(order.id) },
                                        shape = RoundedCornerShape(6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = Color(0xFFFDE047)
                                        ),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEAB308)),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.defaultMinSize(minHeight = 44.dp)
                                    ) {
                                        Text(
                                            text = "CHECK IN",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeCatalogView(
    inventoryItems: List<InventoryItem>,
    categoriesList: List<com.example.data.model.CategoryItem> = emptyList(),
    bookingOrdersList: List<BookingOrder> = emptyList(),
    syncStatus: SyncStatus? = null,
    onAddToCart: (InventoryItem, String) -> Unit,
    onNavigateToSuitHire: () -> Unit = {},
    onUpdateOrderStatus: ((orderId: String, isReturned: Boolean, status: String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedSubcategoryCard by remember { mutableStateOf<SubcategoryCard?>(null) }
    var selectedCategoryTab by rememberSaveable { mutableStateOf("ALL") }
    var homeSearchQuery by rememberSaveable { mutableStateOf("") }
    var accessorySearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedAccessorySubcategory by rememberSaveable { mutableStateOf("ALL") }

    val allAccessoryProducts = remember(inventoryItems) {
        inventoryItems.filter { item ->
            item.isAccessory || item.category.equals("Accessories", ignoreCase = true) || item.category.contains("Accessory", ignoreCase = true)
        }
    }

    val suitSubcategories = remember(inventoryItems) {
        val defaults = listOf(
            "Two Piece Suits" to R.drawable.img_suit_ink_blue_1785379104461,
            "Three Piece Suits" to R.drawable.img_suit_ink_blue_3pc_1785946867414,
            "Overcoats" to R.drawable.img_overcoat_double_black_1785946941512,
            "Double Breasted Suits" to R.drawable.img_suit_navy_db_1785945029475,
            "Check Suits" to R.drawable.img_suit_blue_grid_3pc_1785946882632,
            "Plain Suits" to R.drawable.img_suit_anthracite_pinstripe_1785946759385,
            "Tweed Suits" to R.drawable.img_suit_forest_3pc_1785946911901,
            "Masonic Suits" to R.drawable.img_suit_navy_morning_1785379130946
        )
        val invSubcats = inventoryItems
            .filter { it.category.equals("Suits", ignoreCase = true) || it.category.contains("Suit", ignoreCase = true) }
            .map { it.subcategory }
            .filter { it.isNotBlank() }
            .distinct()
        val list = mutableListOf<SubcategoryCard>()
        val seen = mutableSetOf<String>()
        for (sub in invSubcats) {
            val defMatch = defaults.firstOrNull { it.first.equals(sub, ignoreCase = true) }
            list.add(SubcategoryCard(sub, "Suits", defMatch?.second ?: R.drawable.img_suit_ink_blue_1785379104461))
            seen.add(sub.lowercase())
        }
        for ((title, res) in defaults) {
            if (!seen.contains(title.lowercase())) {
                val hasItems = inventoryItems.any { it.category.contains("Suit", ignoreCase = true) && it.subcategory.equals(title, ignoreCase = true) }
                if (hasItems || invSubcats.isEmpty()) {
                    list.add(SubcategoryCard(title, "Suits", res))
                    seen.add(title.lowercase())
                }
            }
        }
        if (list.isEmpty()) defaults.map { SubcategoryCard(it.first, "Suits", it.second) } else list
    }

    val tuxedoSubcategories = remember(inventoryItems) {
        val defaults = listOf(
            "Velvet Tuxedos" to R.drawable.img_tuxedo_black_1785379117518,
            "Dinner Suits" to R.drawable.img_tuxedo_black_1785379117518,
            "White Tuxedos" to R.drawable.img_white_tuxedo_luxury_1793443436722,
            "Black Tie" to R.drawable.img_tuxedo_black_1785379117518
        )
        val invSubcats = inventoryItems
            .filter { it.category.equals("Tuxedos", ignoreCase = true) || it.category.contains("Tuxedo", ignoreCase = true) || it.category.contains("Dinner", ignoreCase = true) }
            .map { it.subcategory }
            .filter { it.isNotBlank() }
            .distinct()
        val list = mutableListOf<SubcategoryCard>()
        val seen = mutableSetOf<String>()
        for (sub in invSubcats) {
            val defMatch = defaults.firstOrNull { it.first.equals(sub, ignoreCase = true) }
            list.add(SubcategoryCard(sub, "Tuxedos", defMatch?.second ?: R.drawable.img_tuxedo_black_1785379117518))
            seen.add(sub.lowercase())
        }
        for ((title, res) in defaults) {
            if (!seen.contains(title.lowercase())) {
                val hasItems = inventoryItems.any { (it.category.contains("Tuxedo", ignoreCase = true) || it.category.contains("Dinner", ignoreCase = true)) && it.subcategory.equals(title, ignoreCase = true) }
                if (hasItems || invSubcats.isEmpty()) {
                    list.add(SubcategoryCard(title, "Tuxedos", res))
                    seen.add(title.lowercase())
                }
            }
        }
        if (list.isEmpty()) defaults.map { SubcategoryCard(it.first, "Tuxedos", it.second) } else list
    }

    val shoeSubcategories = remember(inventoryItems) {
        val defaults = listOf(
            "Trainers" to R.drawable.img_shoes_sergio_duletti_rudy,
            "Casual Shoes" to R.drawable.img_shoes_sergio_duletti_rudy,
            "Boots" to R.drawable.img_shoes_leather_boots_1793443468427,
            "Lacuzzo Shoes" to R.drawable.img_shoes_oxford_brogues_1793443453582,
            "Oxford Shoes" to R.drawable.img_shoes_oxford_brogues_1793443453582,
            "Derby Shoes" to R.drawable.img_shoes_oxford_brogues_1793443453582,
            "Loafers" to R.drawable.img_shoes_oxford_brogues_1793443453582
        )
        val invSubcats = inventoryItems
            .filter { it.category.equals("Shoes", ignoreCase = true) || it.category.contains("Shoe", ignoreCase = true) }
            .map { it.subcategory }
            .filter { it.isNotBlank() }
            .distinct()
        val list = mutableListOf<SubcategoryCard>()
        val seen = mutableSetOf<String>()
        for (sub in invSubcats) {
            val defMatch = defaults.firstOrNull { it.first.equals(sub, ignoreCase = true) }
            list.add(SubcategoryCard(sub, "Shoes", defMatch?.second ?: R.drawable.img_shoes_sergio_duletti_rudy))
            seen.add(sub.lowercase())
        }
        for ((title, res) in defaults) {
            if (!seen.contains(title.lowercase())) {
                val hasItems = inventoryItems.any { it.category.contains("Shoe", ignoreCase = true) && it.subcategory.equals(title, ignoreCase = true) }
                if (hasItems || invSubcats.isEmpty()) {
                    list.add(SubcategoryCard(title, "Shoes", res))
                    seen.add(title.lowercase())
                }
            }
        }
        if (list.isEmpty()) defaults.map { SubcategoryCard(it.first, "Shoes", it.second) } else list
    }

    val accessorySubcategories = remember(inventoryItems) {
        val defaults = listOf(
            "All Accessories" to R.drawable.img_accessories_set_1785379147263,
            "Harris Tweed Bags" to R.drawable.img_harris_tweed_bag_1793443481377,
            "Bags" to R.drawable.img_harris_tweed_bag_1793443481377,
            "Premium Leather Bags" to R.drawable.img_harris_tweed_bag_1793443481377,
            "Bow Ties" to R.drawable.img_accessories_set_1785379147263,
            "Wallets" to R.drawable.img_accessories_set_1785379147263,
            "Belts" to R.drawable.img_accessories_set_1785379147263,
            "Caps" to R.drawable.img_accessories_set_1785379147263,
            "Gloves" to R.drawable.img_accessories_set_1785379147263,
            "Armbands" to R.drawable.img_accessories_set_1785379147263,
            "Ties & Pocket Squares" to R.drawable.img_accessories_set_1785379147263,
            "Braces" to R.drawable.img_accessories_set_1785379147263,
            "Top Hats" to R.drawable.img_suit_navy_morning_1785379130946,
            "Cufflinks & Tie Clips" to R.drawable.img_accessories_set_1785379147263
        )
        val invSubcats = inventoryItems
            .filter { it.isAccessory || it.category.equals("Accessories", ignoreCase = true) || it.category.contains("Accessory", ignoreCase = true) }
            .map { it.subcategory }
            .filter { it.isNotBlank() }
            .distinct()
        val list = mutableListOf<SubcategoryCard>()
        val seen = mutableSetOf<String>()
        // Always include "All Accessories"
        list.add(SubcategoryCard("All Accessories", "Accessories", R.drawable.img_accessories_set_1785379147263))
        seen.add("all accessories")

        for (sub in invSubcats) {
            if (!seen.contains(sub.lowercase())) {
                val defMatch = defaults.firstOrNull { it.first.equals(sub, ignoreCase = true) }
                list.add(SubcategoryCard(sub, "Accessories", defMatch?.second ?: R.drawable.img_accessories_set_1785379147263))
                seen.add(sub.lowercase())
            }
        }
        for ((title, res) in defaults) {
            if (!seen.contains(title.lowercase())) {
                val hasItems = inventoryItems.any { (it.isAccessory || it.category.contains("Accessory", ignoreCase = true)) && it.subcategory.equals(title, ignoreCase = true) }
                if (hasItems || invSubcats.isEmpty()) {
                    list.add(SubcategoryCard(title, "Accessories", res))
                    seen.add(title.lowercase())
                }
            }
        }
        list
    }

    val shirtSubcategories = remember(inventoryItems) {
        val defaults = listOf(
            "Dress Shirts" to R.drawable.img_shirt_elbe_white_muscle_fit,
            "Muscle Fit Shirts" to R.drawable.img_shirt_elbe_white_muscle_fit,
            "Formal & Dinner Shirts" to R.drawable.img_shirt_elbe_white_muscle_fit
        )
        val invSubcats = inventoryItems
            .filter { it.category.equals("Shirts", ignoreCase = true) || it.category.contains("Shirt", ignoreCase = true) }
            .map { it.subcategory }
            .filter { it.isNotBlank() }
            .distinct()
        val list = mutableListOf<SubcategoryCard>()
        val seen = mutableSetOf<String>()
        for (sub in invSubcats) {
            val defMatch = defaults.firstOrNull { it.first.equals(sub, ignoreCase = true) }
            list.add(SubcategoryCard(sub, "Shirts", defMatch?.second ?: R.drawable.img_shirt_elbe_white_muscle_fit))
            seen.add(sub.lowercase())
        }
        for ((title, res) in defaults) {
            if (!seen.contains(title.lowercase())) {
                val hasItems = inventoryItems.any { it.category.contains("Shirt", ignoreCase = true) && it.subcategory.equals(title, ignoreCase = true) }
                if (hasItems || invSubcats.isEmpty()) {
                    list.add(SubcategoryCard(title, "Shirts", res))
                    seen.add(title.lowercase())
                }
            }
        }
        if (list.isEmpty()) defaults.map { SubcategoryCard(it.first, "Shirts", it.second) } else list
    }

    // Dynamically synchronize category and subcategory thumbnails with the featured product images from inventory
    val dynamicCategoryImages: Map<String, Any> = remember(inventoryItems) {
        val map = mutableMapOf<String, Any>()

        fun syncCategoryThumbnail(categoryGroup: String, subcatTitle: String, fallback: Int): Any {
            val matchingItems = inventoryItems.filter { item ->
                val groupMatch = when (categoryGroup.lowercase()) {
                    "suits" -> item.category.equals("Suits", ignoreCase = true) || item.category.contains("Suit", ignoreCase = true)
                    "tuxedos" -> item.category.equals("Tuxedos", ignoreCase = true) || item.category.contains("Tuxedo", ignoreCase = true) || item.category.contains("Dinner", ignoreCase = true)
                    "shoes" -> item.category.equals("Shoes", ignoreCase = true) || item.category.contains("Shoe", ignoreCase = true)
                    "accessories" -> item.isAccessory || item.category.equals("Accessories", ignoreCase = true) || item.category.contains("Accessory", ignoreCase = true)
                    "shirts" -> item.category.equals("Shirts", ignoreCase = true) || item.category.contains("Shirt", ignoreCase = true)
                    else -> item.category.equals(categoryGroup, ignoreCase = true)
                }

                val subMatch = when {
                    subcatTitle.startsWith("All", ignoreCase = true) -> true
                    item.subcategory.equals(subcatTitle, ignoreCase = true) -> true
                    item.subcategory.contains(subcatTitle, ignoreCase = true) -> true
                    subcatTitle.contains(item.subcategory, ignoreCase = true) -> true
                    item.name.contains(subcatTitle, ignoreCase = true) -> true
                    item.tags.contains(subcatTitle, ignoreCase = true) -> true
                    else -> false
                }
                groupMatch && subMatch
            }

            // Priority 1: User customized image uploaded in inventory
            val customUploadedItem = matchingItems.firstOrNull { it.customImageUri?.isNotBlank() == true }
            if (customUploadedItem != null && customUploadedItem.customImageUri != null) {
                return customUploadedItem.customImageUri!!
            }

            // Priority 2: Featured package or best seller product image from inventory
            val featuredItem = matchingItems.firstOrNull { it.isFeaturedPackage || it.isBestSeller }
            if (featuredItem != null && featuredItem.imageResName.isNotBlank()) {
                val resId = context.resources.getIdentifier(featuredItem.imageResName, "drawable", context.packageName)
                if (resId != 0 && (resId != R.drawable.img_accessories_set_1785379147263 || categoryGroup.equals("accessories", ignoreCase = true))) {
                    return featuredItem.imageResName
                }
            }

            // Priority 3: First valid product image from inventory for this subcategory
            for (item in matchingItems) {
                if (item.imageResName.isNotBlank()) {
                    val resId = context.resources.getIdentifier(item.imageResName, "drawable", context.packageName)
                    if (resId != 0 && (resId != R.drawable.img_accessories_set_1785379147263 || categoryGroup.equals("accessories", ignoreCase = true))) {
                        return item.imageResName
                    }
                }
            }

            return fallback
        }

        // Suits
        map["Two Piece Suits"] = syncCategoryThumbnail("Suits", "Two Piece Suits", R.drawable.img_suit_ink_blue_1785379104461)
        map["Three Piece Suits"] = syncCategoryThumbnail("Suits", "Three Piece Suits", R.drawable.img_suit_ink_blue_3pc_1785946867414)
        map["Overcoats"] = syncCategoryThumbnail("Suits", "Overcoats", R.drawable.img_overcoat_double_black_1785946941512)
        map["Double Breasted Suits"] = syncCategoryThumbnail("Suits", "Double Breasted Suits", R.drawable.img_suit_navy_db_1785945029475)
        map["Check Suits"] = syncCategoryThumbnail("Suits", "Check Suits", R.drawable.img_suit_blue_grid_3pc_1785946882632)
        map["Plain Suits"] = syncCategoryThumbnail("Suits", "Plain Suits", R.drawable.img_suit_anthracite_pinstripe_1785946759385)
        map["Tweed Suits"] = syncCategoryThumbnail("Suits", "Tweed Suits", R.drawable.img_suit_forest_3pc_1785946911901)
        map["Masonic Suits"] = syncCategoryThumbnail("Suits", "Masonic Suits", R.drawable.img_suit_navy_morning_1785379130946)

        // Tuxedos & Evening Wear
        map["Velvet Tuxedos"] = syncCategoryThumbnail("Tuxedos", "Velvet Tuxedos", R.drawable.img_tuxedo_black_1785379117518)
        map["Dinner Suits"] = syncCategoryThumbnail("Tuxedos", "Dinner Suits", R.drawable.img_tuxedo_black_1785379117518)
        map["White Tuxedos"] = syncCategoryThumbnail("Tuxedos", "White Tuxedos", R.drawable.img_white_tuxedo_luxury_1793443436722)
        map["Black Tie"] = syncCategoryThumbnail("Tuxedos", "Black Tie", R.drawable.img_tuxedo_black_1785379117518)

        // Shoes & Footwear
        map["Trainers"] = syncCategoryThumbnail("Shoes", "Trainers", R.drawable.img_shoes_sergio_duletti_rudy)
        map["Casual Shoes"] = syncCategoryThumbnail("Shoes", "Casual Shoes", R.drawable.img_shoes_sergio_duletti_rudy)
        map["Boots"] = syncCategoryThumbnail("Shoes", "Boots", R.drawable.img_shoes_leather_boots_1793443468427)
        map["Lacuzzo Shoes"] = syncCategoryThumbnail("Shoes", "Lacuzzo Shoes", R.drawable.img_shoes_oxford_brogues_1793443453582)
        map["Oxford Shoes"] = syncCategoryThumbnail("Shoes", "Oxford Shoes", R.drawable.img_shoes_oxford_brogues_1793443453582)
        map["Derby Shoes"] = syncCategoryThumbnail("Shoes", "Derby Shoes", R.drawable.img_shoes_oxford_brogues_1793443453582)
        map["Loafers"] = syncCategoryThumbnail("Shoes", "Loafers", R.drawable.img_shoes_oxford_brogues_1793443453582)

        // Accessories
        map["All Accessories"] = syncCategoryThumbnail("Accessories", "All Accessories", R.drawable.img_accessories_set_1785379147263)
        map["Harris Tweed Bags"] = syncCategoryThumbnail("Accessories", "Harris Tweed Bags", R.drawable.img_harris_tweed_bag_1793443481377)
        map["Bags"] = syncCategoryThumbnail("Accessories", "Bags", R.drawable.img_harris_tweed_bag_1793443481377)
        map["Premium Leather Bags"] = syncCategoryThumbnail("Accessories", "Premium Leather Bags", R.drawable.img_harris_tweed_bag_1793443481377)
        map["Bow Ties"] = syncCategoryThumbnail("Accessories", "Bow Ties", R.drawable.img_accessories_set_1785379147263)
        map["Wallets"] = syncCategoryThumbnail("Accessories", "Wallets", R.drawable.img_accessories_set_1785379147263)
        map["Belts"] = syncCategoryThumbnail("Accessories", "Belts", R.drawable.img_accessories_set_1785379147263)
        map["Caps"] = syncCategoryThumbnail("Accessories", "Caps", R.drawable.img_accessories_set_1785379147263)
        map["Gloves"] = syncCategoryThumbnail("Accessories", "Gloves", R.drawable.img_accessories_set_1785379147263)
        map["Armbands"] = syncCategoryThumbnail("Accessories", "Armbands", R.drawable.img_accessories_set_1785379147263)
        map["Ties & Pocket Squares"] = syncCategoryThumbnail("Accessories", "Ties & Pocket Squares", R.drawable.img_accessories_set_1785379147263)
        map["Braces"] = syncCategoryThumbnail("Accessories", "Braces", R.drawable.img_accessories_set_1785379147263)
        map["Top Hats"] = syncCategoryThumbnail("Accessories", "Top Hats", R.drawable.img_suit_navy_morning_1785379130946)
        map["Cufflinks & Tie Clips"] = syncCategoryThumbnail("Accessories", "Cufflinks & Tie Clips", R.drawable.img_accessories_set_1785379147263)

        // Dynamically index any newly created or renamed subcategory from inventory
        inventoryItems.forEach { item ->
            if (item.subcategory.isNotBlank() && !map.containsKey(item.subcategory)) {
                val fallbackRes = when (item.category.lowercase()) {
                    "suits" -> R.drawable.img_suit_ink_blue_1785379104461
                    "tuxedos" -> R.drawable.img_tuxedo_black_1785379117518
                    "shoes" -> R.drawable.img_shoes_sergio_duletti_rudy
                    "shirts" -> R.drawable.img_shirt_elbe_white_muscle_fit
                    else -> R.drawable.img_accessories_set_1785379147263
                }
                map[item.subcategory] = syncCategoryThumbnail(item.category, item.subcategory, fallbackRes)
            }
        }

        map
    }

    val overdueReturns = remember(bookingOrdersList) {
        bookingOrdersList.filter { order ->
            !order.isReturned &&
            (order.orderType.equals("Hire", ignoreCase = true) || order.hireStatus.contains("Hire", ignoreCase = true) || !order.orderType.equals("Purchased", ignoreCase = true)) &&
            (order.hireStatus.contains("Overdue", ignoreCase = true) || DateUtils.isDatePast(order.returnDate))
        }
    }

    val pendingTodayReturns = remember(bookingOrdersList) {
        bookingOrdersList.filter { order ->
            !order.isReturned &&
            (order.orderType.equals("Hire", ignoreCase = true) || order.hireStatus.contains("Hire", ignoreCase = true)) &&
            !order.hireStatus.contains("Overdue", ignoreCase = true) &&
            !DateUtils.isDatePast(order.returnDate) &&
            DateUtils.isDateToday(order.returnDate)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // High-Priority Alert Banner for Overdue or Pending Suit Returns
        if (overdueReturns.isNotEmpty() || pendingTodayReturns.isNotEmpty()) {
            item {
                OverdueSuitReturnNotificationBanner(
                    overdueOrders = overdueReturns,
                    pendingTodayOrders = pendingTodayReturns,
                    onNavigateToSuitHire = onNavigateToSuitHire,
                    onQuickReturn = if (onUpdateOrderStatus != null) { orderId ->
                        onUpdateOrderStatus(orderId, true, "Returned")
                    } else null
                )
            }
        }

        // Top Banner
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ELBE MENSWEAR • FINE TAILORING",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Categorized Product Catalog",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                }
            }
        }

        // Category Filter Chips
        item {
            val categories = listOf("ALL", "SUITS", "TUXEDOS", "SHIRTS", "SHOES", "ACCESSORIES")
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
            ) {
                items(categories) { cat ->
                    val isSelected = selectedCategoryTab == cat
                    val label = when (cat) {
                        "ALL" -> "All Catalog"
                        "ACCESSORIES" -> if (allAccessoryProducts.isNotEmpty()) "Accessories (${allAccessoryProducts.size})" else "Accessories"
                        else -> cat.lowercase().replaceFirstChar { it.uppercase() }
                    }
                    Surface(
                        color = if (isSelected) DarkHeaderBg else LightCardBg,
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) GoldPrimary else LightCardBorder
                        ),
                        modifier = Modifier
                            .clickable { selectedCategoryTab = cat }
                            .testTag("home_cat_tab_$cat")
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) GoldPrimary else TextDarkPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Global Search Bar for Home Catalog - using ElbeSearchBar to ensure no letters are cut off
        item {
            ElbeSearchBar(
                query = homeSearchQuery,
                onQueryChange = { homeSearchQuery = it },
                placeholder = "Search catalog by product name, style, shoe, accessory, or SKU...",
                modifier = Modifier.fillMaxWidth(),
                testTag = "home_catalog_search_bar"
            )
        }

        // Clean Live Search Results when staff searches catalog
        if (homeSearchQuery.isNotBlank()) {
            val q = homeSearchQuery.trim()
            val categoryFilteredItems = if (selectedCategoryTab == "ALL") {
                inventoryItems
            } else {
                inventoryItems.filter { item ->
                    when (selectedCategoryTab) {
                        "SUITS" -> item.category.equals("Suits", ignoreCase = true) || item.category.contains("Suit", ignoreCase = true)
                        "TUXEDOS" -> item.category.equals("Tuxedos", ignoreCase = true) || item.category.contains("Tuxedo", ignoreCase = true) || item.category.contains("Dinner", ignoreCase = true)
                        "SHIRTS" -> item.category.equals("Shirts", ignoreCase = true) || item.category.contains("Shirt", ignoreCase = true)
                        "SHOES" -> item.category.equals("Shoes", ignoreCase = true) || item.category.contains("Shoe", ignoreCase = true)
                        "ACCESSORIES" -> item.isAccessory || item.category.equals("Accessories", ignoreCase = true) || item.category.contains("Accessory", ignoreCase = true)
                        else -> item.category.equals(selectedCategoryTab, ignoreCase = true)
                    }
                }
            }
            val matchingItems = categoryFilteredItems.filter { item ->
                item.name.contains(q, ignoreCase = true) ||
                item.sku.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.subcategory.contains(q, ignoreCase = true) ||
                item.color.contains(q, ignoreCase = true) ||
                item.tags.contains(q, ignoreCase = true) ||
                item.description.contains(q, ignoreCase = true)
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SEARCH RESULTS FOR \"${q.uppercase()}\"",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary,
                            letterSpacing = 1.sp
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val scopeLabel = if (selectedCategoryTab != "ALL") "in $selectedCategoryTab" else "across full menswear catalog"
                            Text(
                                text = "${matchingItems.size} products found $scopeLabel",
                                fontSize = 12.sp,
                                color = TextDarkSecondary
                            )
                            if (selectedCategoryTab != "ALL") {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Show All Categories",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldPrimary,
                                    modifier = Modifier.clickable { selectedCategoryTab = "ALL" }
                                )
                            }
                        }
                    }

                    TextButton(
                        onClick = { homeSearchQuery = "" },
                        colors = ButtonDefaults.textButtonColors(contentColor = GoldPrimary)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clear Search", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (matchingItems.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        color = Color.White,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = TextDarkSecondary, modifier = Modifier.size(36.dp))
                            Text(
                                text = "No items found matching \"$homeSearchQuery\"${if (selectedCategoryTab != "ALL") " in $selectedCategoryTab" else ""}",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDarkPrimary
                            )
                            Text(
                                text = "Try searching by keyword, or tap a quick category shortcut below:",
                                fontSize = 12.sp,
                                color = TextDarkSecondary
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                listOf("Suits", "Tuxedos", "Shoes", "Cufflinks", "Ties", "Trainers").forEach { term ->
                                    Surface(
                                        color = LightCardBg,
                                        shape = RoundedCornerShape(16.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                        modifier = Modifier.clickable { homeSearchQuery = term }
                                    ) {
                                        Text(
                                            text = term,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = TextDarkPrimary,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val chunkedResults = matchingItems.chunked(4)
                items(chunkedResults) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        for (item in rowItems) {
                            Box(modifier = Modifier.weight(1f)) {
                                AccessoryProductCard(
                                    item = item,
                                    onAddToCart = onAddToCart
                                )
                            }
                        }
                        for (i in 0 until (4 - rowItems.size)) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            val hasCategory = { name: String ->
            if (name.equals("Accessories", ignoreCase = true)) {
                allAccessoryProducts.isNotEmpty() || categoriesList.any { it.name.equals(name, ignoreCase = true) }
            } else if (categoriesList.isEmpty()) {
                inventoryItems.any { it.category.equals(name, ignoreCase = true) }
            } else {
                categoriesList.any { it.name.equals(name, ignoreCase = true) }
            }
        }

        // DEDICATED ACCESSORIES CATEGORY VIEW (when ACCESSORIES tab selected)
        if (selectedCategoryTab == "ACCESSORIES") {
            item {
                CategorySectionBlock(
                    title = "ACCESSORIES",
                    subtitle = "Ties, Bow Ties, Harris Tweed Bags, Cufflinks, Belts & Top Hats",
                    items = accessorySubcategories,
                    customImages = dynamicCategoryImages,
                    onCardClick = { selectedSubcategoryCard = it }
                )
            }
        }

        // Section 1: SUITS
        if ((selectedCategoryTab == "ALL" || selectedCategoryTab == "SUITS") && hasCategory("Suits")) {
            item {
                CategorySectionBlock(
                    title = "SUITS",
                    subtitle = "Two Piece, Three Piece, Tweed, Double Breasted & Masonic",
                    items = suitSubcategories,
                    customImages = dynamicCategoryImages,
                    onCardClick = { selectedSubcategoryCard = it }
                )
            }
        }

        // Section 2: TUXEDOS
        if ((selectedCategoryTab == "ALL" || selectedCategoryTab == "TUXEDOS") && hasCategory("Tuxedos")) {
            item {
                CategorySectionBlock(
                    title = "TUXEDOS & EVENING WEAR",
                    subtitle = "Velvet Tuxedos, Dinner Suits, White Tuxedos & Black Tie",
                    items = tuxedoSubcategories,
                    customImages = dynamicCategoryImages,
                    onCardClick = { selectedSubcategoryCard = it }
                )
            }
        }

        // Section 3: SHIRTS
        if ((selectedCategoryTab == "ALL" || selectedCategoryTab == "SHIRTS") && hasCategory("Shirts")) {
            item {
                CategorySectionBlock(
                    title = "SHIRTS & LUXURY TOPS",
                    subtitle = "100% Cotton Dress Shirts, Muscle Fit & Black Tie Evening Shirts",
                    items = shirtSubcategories,
                    customImages = dynamicCategoryImages,
                    onCardClick = { selectedSubcategoryCard = it }
                )
            }
        }

        // Section 4: SHOES
        if ((selectedCategoryTab == "ALL" || selectedCategoryTab == "SHOES") && hasCategory("Shoes")) {
            item {
                CategorySectionBlock(
                    title = "SHOES & FOOTWEAR",
                    subtitle = "Sergio Duletti Rudy Trainers, Lacuzzo Italian Patent, Oxfords, Loafers & Boots",
                    items = shoeSubcategories,
                    customImages = dynamicCategoryImages,
                    onCardClick = { selectedSubcategoryCard = it }
                )
            }
        }

        // Section 5: ACCESSORIES CATEGORY (Placed directly under SHOES & FOOTWEAR)
        if (selectedCategoryTab == "ALL" && (hasCategory("Accessories") || allAccessoryProducts.isNotEmpty())) {
            item {
                CategorySectionBlock(
                    title = "ACCESSORIES",
                    subtitle = "Ties, Bow Ties, Harris Tweed Bags, Cufflinks, Belts & Top Hats",
                    items = accessorySubcategories,
                    customImages = dynamicCategoryImages,
                    onCardClick = { selectedSubcategoryCard = it }
                )
            }
        }

        // Section 6+: Dynamic Categories synchronized with Inventory & Database
        val standardCategoryNames = setOf("Suits", "Tuxedos", "Shirts", "Shoes", "Accessories")
        val dynamicCategories = if (categoriesList.isNotEmpty()) {
            categoriesList.map { it.name }.distinct().filterNot { cat -> standardCategoryNames.any { it.equals(cat, ignoreCase = true) } }
        } else {
            inventoryItems.map { it.category }.distinct().filterNot { cat -> standardCategoryNames.any { it.equals(cat, ignoreCase = true) } }
        }

        dynamicCategories.forEach { dynCat ->
            if (selectedCategoryTab == "ALL" || selectedCategoryTab.equals(dynCat, ignoreCase = true)) {
                val catItems = inventoryItems.filter { it.category.equals(dynCat, ignoreCase = true) }
                val dynSubcats = catItems.map { it.subcategory }.distinct().ifEmpty { listOf("General $dynCat") }
                val subCards = dynSubcats.map { subcat ->
                    SubcategoryCard(
                        title = subcat,
                        categoryGroup = dynCat,
                        defaultImageRes = if (dynCat.contains("suit", ignoreCase = true) || dynCat.contains("hire", ignoreCase = true))
                            R.drawable.img_suit_forest_3pc_1785946911901
                        else
                            R.drawable.img_accessories_set_1785379147263
                    )
                }

                item {
                    CategorySectionBlock(
                        title = dynCat.uppercase(),
                        subtitle = "Dynamic Inventory & Custom Category: $dynCat",
                        items = subCards,
                        customImages = dynamicCategoryImages,
                        onCardClick = { selectedSubcategoryCard = it }
                    )
                }
            }
        }
        }
    }

    // Modal when user clicks a Subcategory Card to view products inside it
    if (selectedSubcategoryCard != null) {
        val card = selectedSubcategoryCard!!
        val title = card.title
        val categoryGroup = card.categoryGroup

        val filtered = inventoryItems.filter { item ->
            val matchesCategoryGroup = when (categoryGroup.lowercase()) {
                "shoes" -> item.category.equals("Shoes", ignoreCase = true) || item.category.contains("Shoe", ignoreCase = true)
                "accessories" -> item.isAccessory || item.category.equals("Accessories", ignoreCase = true) || item.category.contains("Accessory", ignoreCase = true)
                "suits" -> item.category.equals("Suits", ignoreCase = true) || item.category.contains("Suit", ignoreCase = true)
                "tuxedos" -> item.category.equals("Tuxedos", ignoreCase = true) || item.category.contains("Tuxedo", ignoreCase = true) || item.category.contains("Dinner", ignoreCase = true)
                "household" -> item.category.equals("Household", ignoreCase = true)
                else -> item.category.equals(categoryGroup, ignoreCase = true)
            }

            val isAllInGroup = title.startsWith("All", ignoreCase = true) || title.equals(categoryGroup, ignoreCase = true)
            val matchesSubcategory = if (isAllInGroup) {
                true
            } else {
                item.subcategory.contains(title, ignoreCase = true) ||
                        title.contains(item.subcategory, ignoreCase = true) ||
                        item.name.contains(title, ignoreCase = true) ||
                        item.tags.contains(title, ignoreCase = true)
            }

            matchesCategoryGroup && matchesSubcategory
        }.ifEmpty {
            // Strict Fallback: ONLY return items from the SAME category group!
            inventoryItems.filter { item ->
                when (categoryGroup.lowercase()) {
                    "shoes" -> item.category.equals("Shoes", ignoreCase = true) || item.category.contains("Shoe", ignoreCase = true)
                    "accessories" -> item.isAccessory || item.category.equals("Accessories", ignoreCase = true) || item.category.contains("Accessory", ignoreCase = true)
                    "suits" -> item.category.equals("Suits", ignoreCase = true) || item.category.contains("Suit", ignoreCase = true)
                    "tuxedos" -> item.category.equals("Tuxedos", ignoreCase = true) || item.category.contains("Tuxedo", ignoreCase = true) || item.category.contains("Dinner", ignoreCase = true)
                    "household" -> item.category.equals("Household", ignoreCase = true)
                    else -> item.category.equals(categoryGroup, ignoreCase = true)
                }
            }
        }

        var dialogSearchQuery by remember { mutableStateOf("") }
        val displayItems = filtered.filter { item ->
            dialogSearchQuery.isBlank() ||
                item.name.contains(dialogSearchQuery, ignoreCase = true) ||
                item.sku.contains(dialogSearchQuery, ignoreCase = true) ||
                item.subcategory.contains(dialogSearchQuery, ignoreCase = true)
        }

        AlertDialog(
            onDismissRequest = { selectedSubcategoryCard = null },
            containerColor = LightCardBg,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Products: $title",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                    IconButton(onClick = { selectedSubcategoryCard = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextDarkSecondary)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 450.dp, max = 560.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Showing ${filtered.size} items in $title (Hire or Purchase):",
                        fontSize = 12.sp,
                        color = TextDarkSecondary
                    )

                    // Search Bar within dialog
                    ElbeSearchBar(
                        query = dialogSearchQuery,
                        onQueryChange = { dialogSearchQuery = it },
                        placeholder = "Filter items in $title...",
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "dialog_filter_search_bar"
                    )

                    if (displayItems.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    "No products matched your search",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDarkPrimary
                                )
                                Text(
                                    "Try clearing or adjusting your search filter above.",
                                    fontSize = 12.sp,
                                    color = TextDarkSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(displayItems) { item ->
                                Card(
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                    colors = CardDefaults.cardColors(containerColor = Color.White)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AppImage(
                                            imagePathOrRes = item.customImageUri ?: item.imageResName,
                                            contentDescription = item.name,
                                            modifier = Modifier.fillMaxWidth().height(90.dp).clip(RoundedCornerShape(6.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(
                                            text = item.name,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDarkPrimary,
                                            maxLines = 1
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            val hireText = if (item.hirePrice % 1.0 == 0.0) "Hire £${item.hirePrice.toInt()}" else String.format(java.util.Locale.UK, "Hire £%.2f", item.hirePrice)
                                            val retailText = if (item.retailPrice % 1.0 == 0.0) "Retail £${item.retailPrice.toInt()}" else String.format(java.util.Locale.UK, "Retail £%.2f", item.retailPrice)
                                            Text(hireText, fontSize = 11.sp, color = TextDarkSecondary)
                                            Text(retailText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusGreen)
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val stockText = if (item.stockLevel > 0) "Stock: ${item.stockLevel} units" else "Out of Stock"
                                            val stockColor = if (item.stockLevel > 3) StatusGreen else if (item.stockLevel > 0) Color(0xFFD97706) else StatusRed
                                            Text(
                                                text = stockText,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = stockColor
                                            )
                                            Text(
                                                text = "SKU: ${item.sku}",
                                                fontSize = 9.sp,
                                                color = TextDarkSecondary
                                            )
                                        }
                                        Button(
                                            onClick = {
                                                val defaultSize = item.availableSizes.split(",").firstOrNull()?.trim()?.ifEmpty { null } ?: "Standard"
                                                onAddToCart(item, defaultSize)
                                                selectedSubcategoryCard = null
                                            },
                                            modifier = Modifier.fillMaxWidth().height(30.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add to Order", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun CategorySectionBlock(
    title: String,
    subtitle: String,
    items: List<SubcategoryCard>,
    customImages: Map<String, Any> = emptyMap(),
    onCardClick: (SubcategoryCard) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = TextDarkSecondary
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.heightIn(max = 240.dp)
        ) {
            items(items) { item ->
                val dynamicImg = customImages[item.title] ?: item.defaultImageRes
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clickable { onCardClick(item) },
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        AppImage(
                            imageModel = dynamicImg,
                            contentDescription = item.title,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        // Dark gradient overlay
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                    )
                                )
                        )

                        // Title Label at bottom
                        Text(
                            text = item.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AccessoryProductCard(
    item: InventoryItem,
    onAddToCart: (InventoryItem, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppImage(
                imagePathOrRes = item.customImageUri ?: item.imageResName,
                contentDescription = item.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(95.dp)
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop
            )
            Text(
                text = item.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDarkPrimary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                lineHeight = 15.sp,
                modifier = Modifier.heightIn(min = 30.dp)
            )
            Text(
                text = item.subcategory.ifBlank { "Accessories" },
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = GoldPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val hireText = if (item.hirePrice % 1.0 == 0.0) "Hire £${item.hirePrice.toInt()}" else String.format(java.util.Locale.UK, "Hire £%.2f", item.hirePrice)
                val retailText = if (item.retailPrice % 1.0 == 0.0) "Retail £${item.retailPrice.toInt()}" else String.format(java.util.Locale.UK, "Retail £%.2f", item.retailPrice)
                Text(hireText, fontSize = 10.sp, color = TextDarkSecondary)
                Text(retailText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusGreen)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val stockText = if (item.stockLevel > 0) "Stock: ${item.stockLevel} units" else "Out of Stock"
                val stockColor = if (item.stockLevel > 3) StatusGreen else if (item.stockLevel > 0) Color(0xFFD97706) else StatusRed
                Text(
                    text = stockText,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = stockColor
                )
                Text(
                    text = item.sku,
                    fontSize = 9.sp,
                    color = TextDarkSecondary
                )
            }
            Button(
                onClick = {
                    val defaultSize = item.availableSizes.split(",").firstOrNull()?.trim()?.ifEmpty { null } ?: "One Size"
                    onAddToCart(item, defaultSize)
                },
                modifier = Modifier.fillMaxWidth().height(32.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg),
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add to Order", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
