package com.example.ui.views

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingOrder
import com.example.data.model.InventoryItem
import com.example.data.model.getEffectiveColor
import com.example.ui.components.AppImage
import com.example.ui.components.ElbeSearchBar
import com.example.ui.components.SuitColorBadge
import com.example.ui.theme.*
import org.json.JSONArray

@Composable
fun TailorMadeSuitsView(
    inventoryList: List<InventoryItem>,
    ordersList: List<BookingOrder>,
    onAddToCart: (item: InventoryItem, initialType: String) -> Unit,
    onViewReceipt: (order: BookingOrder) -> Unit,
    onUpdateOrderProgress: (orderId: String, newFittingStatus: String, newPickupStatus: String) -> Unit,
    onSettleBalance: (order: BookingOrder) -> Unit,
    onAddProduct: (item: InventoryItem) -> Unit = {},
    onDeleteProduct: (itemId: String) -> Unit = {},
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    var selectedMainTab by remember { mutableStateOf("FLOOR_SUITS") } // "FLOOR_SUITS" or "TAILOR_ORDERS"
    var selectedSizeFilter by remember { mutableStateOf("ALL") }
    var selectedStyleFilter by remember { mutableStateOf("ALL") }
    var styleCategories by remember { mutableStateOf(listOf("Two Piece", "Three Piece", "Double Breasted", "Overcoats", "Check", "Plain", "Tweed", "Tuxedos")) }
    var showEditStylesModal by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    // Add / Edit Item Dialog State
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }

    var formName by remember { mutableStateOf("") }
    var formSubcategory by remember { mutableStateOf("") }
    var formAvailableSizes by remember { mutableStateOf("") }
    var formHirePrice by remember { mutableStateOf("") }
    var formRetailPrice by remember { mutableStateOf("") }
    var formStockLevel by remember { mutableStateOf("") }
    var formSku by remember { mutableStateOf("") }
    var formCategory by remember { mutableStateOf("Suits") }
    var formCustomImageUri by remember { mutableStateOf<String?>(null) }

    val context = androidx.compose.ui.platform.LocalContext.current
    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            val savedPath = com.example.util.ImageUtils.saveImageToInternalStorage(context, it)
            formCustomImageUri = savedPath ?: it.toString()
        }
    }

    fun openAddDialog() {
        editingItem = null
        formName = ""
        formSubcategory = "Three Piece Suits"
        formAvailableSizes = "38R, 40R, 42R, 44R, 46R"
        formHirePrice = "149.00"
        formRetailPrice = "489.00"
        formStockLevel = "10"
        formSku = "SUIT-TAILOR-${System.currentTimeMillis().toString().takeLast(4)}"
        formCategory = "Suits"
        formCustomImageUri = null
        showAddEditDialog = true
    }

    fun openEditDialog(item: InventoryItem) {
        editingItem = item
        formName = item.name
        formSubcategory = item.subcategory
        formAvailableSizes = item.availableSizes
        formHirePrice = String.format("%.2f", item.hirePrice)
        formRetailPrice = String.format("%.2f", item.retailPrice)
        formStockLevel = item.stockLevel.toString()
        formSku = item.sku
        formCategory = item.category
        formCustomImageUri = item.customImageUri
        showAddEditDialog = true
    }

    // Filter Shop Floor Suits Available for Tailor Made Orders
    val suitInventory = remember(inventoryList, selectedSizeFilter, selectedStyleFilter, searchQuery) {
        inventoryList.filter { item ->
            val isSuitCategory = item.category.equals("Suits", ignoreCase = true) ||
                    item.category.equals("Tailor Made Suits", ignoreCase = true) ||
                    item.category.equals("Tuxedos", ignoreCase = true) ||
                    item.category.equals("Suit Hire", ignoreCase = true)

            val matchesSize = selectedSizeFilter == "ALL" || item.availableSizes.contains(selectedSizeFilter, ignoreCase = true)
            val matchesStyle = selectedStyleFilter == "ALL" || item.subcategory.contains(selectedStyleFilter, ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() || 
                    item.name.contains(searchQuery, ignoreCase = true) || 
                    item.sku.contains(searchQuery, ignoreCase = true) ||
                    item.subcategory.contains(searchQuery, ignoreCase = true)

            isSuitCategory && matchesSize && matchesStyle && matchesSearch
        }
    }

    // Filter Tailor Made Orders
    val tailorOrders = remember(ordersList, searchQuery) {
        ordersList.filter { order ->
            val isTailor = order.orderType.equals("Tailor Made", ignoreCase = true) ||
                    order.hireStatus.contains("Tailor Made", ignoreCase = true) ||
                    order.fittingStatus.contains("Tailor", ignoreCase = true)
            val matchesSearch = searchQuery.isBlank() ||
                    order.customerName.contains(searchQuery, ignoreCase = true) ||
                    order.id.contains(searchQuery, ignoreCase = true)
            isTailor && matchesSearch
        }
    }

    // Key Tailoring Metrics
    val totalFloorSuitsCount = suitInventory.size
    val activeTailorOrdersCount = tailorOrders.size
    val inAlterationsCount = tailorOrders.count { it.fittingStatus.contains("Progress", ignoreCase = true) || it.pickupStatus.contains("Workshop", ignoreCase = true) }
    val awaitingPickupCount = tailorOrders.count { (it.totalCost - it.amountPaid) > 0.05 || it.pickupStatus.contains("Fitting", ignoreCase = true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Banner
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Default.Checkroom,
                        contentDescription = "Tailor Made Suits",
                        tint = GoldPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = "TAILOR MADE SUITS",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary,
                        letterSpacing = 0.5.sp
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Add Item Action Button (Manager only)
                if (!isCashier) {
                    Button(
                        onClick = { openAddDialog() },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_add_tailor_item")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ADD TAILOR SUIT / ITEM", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // View Segmented Switcher
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, LightCardBorder, RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val isFloor = selectedMainTab == "FLOOR_SUITS"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isFloor) DarkHeaderBg else Color.Transparent)
                            .clickable { selectedMainTab = "FLOOR_SUITS" }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("tab_shop_floor_suits")
                    ) {
                        Text(
                            text = "SHOP FLOOR SUITS (${suitInventory.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isFloor) GoldPrimary else TextDarkSecondary
                        )
                    }

                    val isOrders = selectedMainTab == "TAILOR_ORDERS"
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isOrders) DarkHeaderBg else Color.Transparent)
                            .clickable { selectedMainTab = "TAILOR_ORDERS" }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("tab_tailor_orders")
                    ) {
                        Text(
                            text = "TAILOR ORDERS (${tailorOrders.size})",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOrders) GoldPrimary else TextDarkSecondary
                        )
                    }
                }
            }
        }

        // Metrics Summary Bar (Light Cards with Soft Borders)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MetricStatCard(
                title = "SHOP FLOOR SUITS",
                value = "$totalFloorSuitsCount",
                subtitle = "Ready for Tailoring",
                icon = Icons.Default.Checkroom,
                accentColor = GoldPrimary,
                modifier = Modifier.weight(1f)
            )
            MetricStatCard(
                title = "ACTIVE ORDERS",
                value = "$activeTailorOrdersCount",
                subtitle = "Grooms & Bespoke",
                icon = Icons.Default.Groups,
                accentColor = Color(0xFFD97706),
                modifier = Modifier.weight(1f)
            )
            MetricStatCard(
                title = "IN ALTERATION",
                value = "$inAlterationsCount",
                subtitle = "Workshop Fitting",
                icon = Icons.Default.ContentCut,
                accentColor = Color(0xFF2563EB),
                modifier = Modifier.weight(1f)
            )
            MetricStatCard(
                title = "PENDING PICKUP (50%)",
                value = "$awaitingPickupCount",
                subtitle = "Final Look & Balance",
                icon = Icons.Default.AccountBalanceWallet,
                accentColor = Color(0xFF059669),
                modifier = Modifier.weight(1f)
            )
        }

        // Controls & Filter Bar (White Background with Light Border)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(1.dp, LightCardBorder, RoundedCornerShape(8.dp))
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Search Input
            ElbeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search suits, customer names, SKUs...",
                modifier = Modifier.weight(1.2f),
                testTag = "tailor_search_input",
                backgroundColor = LightContentBg,
                textColor = TextDarkPrimary,
                placeholderColor = TextDarkSecondary,
                borderColor = LightCardBorder
            )

            if (selectedMainTab == "FLOOR_SUITS") {
                // Size Filter Chips
                Text("Size:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                val sizes = listOf("ALL", "38R", "40R", "42R", "44R", "46R")
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(sizes) { size ->
                        val isSel = selectedSizeFilter == size
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedSizeFilter = size },
                            label = { Text(size, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkHeaderBg,
                                selectedLabelColor = GoldPrimary,
                                containerColor = LightContentBg,
                                labelColor = TextDarkSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = if (isSel) GoldPrimary else LightCardBorder
                            )
                        )
                    }
                }

                // Style Filter Chips
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Style:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                    IconButton(
                        onClick = { showEditStylesModal = true },
                        modifier = Modifier.size(24.dp).testTag("btn_edit_style_categories")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Style Categories",
                            tint = GoldPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                val styles = listOf("ALL") + styleCategories
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(styles) { style ->
                        val isSel = selectedStyleFilter == style
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedStyleFilter = style },
                            label = { Text(style, fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DarkHeaderBg,
                                selectedLabelColor = GoldPrimary,
                                containerColor = LightContentBg,
                                labelColor = TextDarkSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSel,
                                borderColor = if (isSel) GoldPrimary else LightCardBorder
                            )
                        )
                    }
                }
            }
        }

        // Main Tab View Content
        if (selectedMainTab == "FLOOR_SUITS") {
            if (suitInventory.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, LightCardBorder, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Checkroom, contentDescription = null, tint = TextDarkSecondary, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Tailor-Made Suits found matching criteria", fontSize = 13.sp, color = TextDarkSecondary)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(suitInventory, key = { it.id }) { suit ->
                        TailorSuitCard(
                            suit = suit,
                            onOrderTailorMade = {
                                onAddToCart(suit, "Tailor Made")
                            },
                            onEditSuit = if (isCashier) null else { { openEditDialog(suit) } }
                        )
                    }
                }
            }
        } else {
            // TAILOR ORDERS TAB
            if (tailorOrders.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, LightCardBorder, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.ContentCut, contentDescription = null, tint = TextDarkSecondary, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No Active Tailor-Made Orders found", fontSize = 13.sp, color = TextDarkSecondary)
                        Text("Select a suit from Shop Floor Suits to start a tailor-made order with 50% deposit", fontSize = 11.sp, color = GoldPrimary)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    tailorOrders.forEach { order ->
                        TailorMadeOrderCard(
                            order = order,
                            onViewReceipt = { onViewReceipt(order) },
                            onUpdateProgress = { newFitting, newPickup ->
                                onUpdateOrderProgress(order.id, newFitting, newPickup)
                            },
                            onSettleBalance = { onSettleBalance(order) },
                            userRole = userRole
                        )
                    }
                }
            }
        }
    }

    // Add / Edit Tailor Suit Item Dialog
    if (showAddEditDialog) {
        AlertDialog(
            onDismissRequest = { showAddEditDialog = false },
            containerColor = Color.White,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (editingItem != null) "EDIT TAILOR SUIT / ITEM" else "ADD TAILOR SUIT / ITEM",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary,
                        letterSpacing = 0.5.sp
                    )
                    IconButton(onClick = { showAddEditDialog = false }) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextDarkSecondary)
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = formName,
                        onValueChange = { formName = it },
                        label = { Text("Item / Suit Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("tailor_form_name")
                    )

                    // Style / Subcategory
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Style / Subcategory:", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                        OutlinedTextField(
                            value = formSubcategory,
                            onValueChange = { formSubcategory = it },
                            placeholder = { Text("e.g. Three Piece Suits, Velvet Tuxedos...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("tailor_form_subcategory")
                        )
                    }

                    // Available Sizes
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Available Sizes (comma separated):", fontSize = 11.sp, color = TextDarkSecondary)
                        OutlinedTextField(
                            value = formAvailableSizes,
                            onValueChange = { formAvailableSizes = it },
                            placeholder = { Text("38R, 40R, 42R, 44R, 46R") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("tailor_form_sizes")
                        )

                        // Quick size tags adders
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("36S", "38R", "40R", "42L", "44R", "46L", "48R").forEach { sz ->
                                FilterChip(
                                    selected = formAvailableSizes.contains(sz),
                                    onClick = {
                                        val currentList = formAvailableSizes.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toMutableList()
                                        if (currentList.contains(sz)) {
                                            currentList.remove(sz)
                                        } else {
                                            currentList.add(sz)
                                        }
                                        formAvailableSizes = currentList.joinToString(", ")
                                    },
                                    label = { Text("+ $sz", fontSize = 9.sp) }
                                )
                            }
                        }
                    }

                    // Category & SKU Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Category:", fontSize = 11.sp, color = TextDarkSecondary)
                            OutlinedTextField(
                                value = formCategory,
                                onValueChange = { formCategory = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tailor_form_category")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("SKU Code:", fontSize = 11.sp, color = TextDarkSecondary)
                            OutlinedTextField(
                                value = formSku,
                                onValueChange = { formSku = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tailor_form_sku")
                            )
                        }
                    }

                    // Prices & Stock Row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hire Price (£):", fontSize = 11.sp, color = TextDarkSecondary)
                            OutlinedTextField(
                                value = formHirePrice,
                                onValueChange = { formHirePrice = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tailor_form_hire_price")
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Retail/Tailor (£):", fontSize = 11.sp, color = TextDarkSecondary)
                            OutlinedTextField(
                                value = formRetailPrice,
                                onValueChange = { formRetailPrice = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tailor_form_retail_price")
                            )
                        }
                        Column(modifier = Modifier.weight(0.8f)) {
                            Text("Stock Level:", fontSize = 11.sp, color = TextDarkSecondary)
                            OutlinedTextField(
                                value = formStockLevel,
                                onValueChange = { formStockLevel = it },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("tailor_form_stock")
                            )
                        }
                    }

                    // Image Upload Picker Button
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = LightContentBg, contentColor = TextDarkPrimary),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Pick Custom Image", fontSize = 10.sp)
                        }
                        if (!formCustomImageUri.isNullOrEmpty()) {
                            Text("Image Attached ✓", fontSize = 10.sp, color = StatusGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (formName.isNotBlank()) {
                            val newItem = InventoryItem(
                                id = editingItem?.id ?: "tailor_${System.currentTimeMillis()}",
                                name = formName,
                                category = formCategory.ifBlank { "Suits" },
                                subcategory = formSubcategory.ifBlank { "Three Piece Suits" },
                                hirePrice = formHirePrice.toDoubleOrNull() ?: 149.0,
                                retailPrice = formRetailPrice.toDoubleOrNull() ?: 489.0,
                                stockLevel = formStockLevel.toIntOrNull() ?: 10,
                                imageResName = editingItem?.imageResName ?: "img_suit_ink_blue_1785379104461",
                                customImageUri = formCustomImageUri ?: editingItem?.customImageUri,
                                availableSizes = formAvailableSizes.ifBlank { "38R, 40R, 42R, 44R, 46R" },
                                sku = formSku.ifBlank { "SUIT-${System.currentTimeMillis().toString().takeLast(4)}" },
                                status = editingItem?.status ?: "AVAILABLE",
                                isFeaturedPackage = editingItem?.isFeaturedPackage ?: false,
                                isAccessory = editingItem?.isAccessory ?: false
                            )
                            onAddProduct(newItem)
                            showAddEditDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary)
                ) {
                    Text(if (editingItem != null) "Update Item" else "Save New Item", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (editingItem != null) {
                        TextButton(
                            onClick = {
                                onDeleteProduct(editingItem!!.id)
                                showAddEditDialog = false
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = StatusRed)
                        ) {
                            Text("Delete", fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = { showAddEditDialog = false }) {
                        Text("Cancel", color = TextDarkSecondary)
                    }
                }
            }
        )
    }

    if (showEditStylesModal) {
        var newCategoryInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showEditStylesModal = false },
            containerColor = Color.White,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    Text("Edit Style Categories", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Add or modify suit style categories for the shop floor filter.", fontSize = 11.sp, color = TextDarkSecondary)

                    // Input box to add new category
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newCategoryInput,
                            onValueChange = { newCategoryInput = it },
                            placeholder = { Text("New style (e.g. Dinner Suits)", fontSize = 11.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("input_new_style_category")
                        )

                        Button(
                            onClick = {
                                val trimmed = newCategoryInput.trim()
                                if (trimmed.isNotBlank() && !styleCategories.contains(trimmed)) {
                                    styleCategories = styleCategories + trimmed
                                    newCategoryInput = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Add", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Existing categories list
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        styleCategories.forEachIndexed { index, cat ->
                            Surface(
                                color = LightContentBg,
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, LightCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = cat, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDarkPrimary)

                                    IconButton(
                                        onClick = {
                                            styleCategories = styleCategories.filterIndexed { i, _ -> i != index }
                                            if (selectedStyleFilter == cat) selectedStyleFilter = "ALL"
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = StatusRed, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showEditStylesModal = false },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary)
                ) {
                    Text("Done", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun MetricStatCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, LightCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }

            Column {
                Text(text = title, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary, letterSpacing = 0.5.sp)
                Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                Text(text = subtitle, fontSize = 9.sp, color = accentColor, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun TailorSuitCard(
    suit: InventoryItem,
    onOrderTailorMade: () -> Unit,
    onEditSuit: (() -> Unit)? = null
) {
    val tailorFullPrice = if (suit.retailPrice > 0) suit.retailPrice else 489.00
    val depositAmount = tailorFullPrice * 0.50

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tailor_suit_card_${suit.id}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, LightCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(LightContentBg),
                contentAlignment = Alignment.Center
            ) {
                AppImage(
                    imagePathOrRes = suit.customImageUri ?: suit.imageResName,
                    contentDescription = suit.name,
                    modifier = Modifier.fillMaxSize()
                )

                // Subcategory Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1E293B))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = suit.subcategory.uppercase(),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                }

                // Edit Button Icon Badge
                if (onEditSuit != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary)
                            .clickable { onEditSuit.invoke() }
                            .padding(6.dp)
                            .testTag("btn_edit_suit_${suit.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Item",
                            tint = GoldOnPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }

                // SKU Badge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1E293B).copy(alpha = 0.85f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = suit.sku,
                        fontSize = 8.sp,
                        color = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = suit.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                val colorVal = suit.getEffectiveColor()
                if (colorVal.isNotBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    SuitColorBadge(
                        colorName = colorVal,
                        badgeBg = LightContentBg,
                        textColor = TextDarkPrimary
                    )
                }
                if (onEditSuit != null) {
                    IconButton(onClick = onEditSuit, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit", tint = GoldPrimary, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "FULL TAILOR PRICE", fontSize = 8.sp, color = TextDarkSecondary)
                    Text(text = "£${String.format("%.2f", tailorFullPrice)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "50% DEPOSIT", fontSize = 8.sp, color = TextDarkSecondary)
                    Text(text = "£${String.format("%.2f", depositAmount)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD97706))
                }
            }

            // Sizes Available
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Sizes:", fontSize = 9.sp, color = TextDarkSecondary)
                Text(
                    text = suit.availableSizes,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onOrderTailorMade,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(vertical = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("btn_order_tailor_made_${suit.id}")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Default.ContentCut, contentDescription = null, tint = GoldOnPrimary, modifier = Modifier.size(14.dp))
                    Text(
                        text = "ORDER TAILOR MADE (50% DEPOSIT)",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldOnPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun TailorMadeOrderCard(
    order: BookingOrder,
    onViewReceipt: () -> Unit,
    onUpdateProgress: (newFittingStatus: String, newPickupStatus: String) -> Unit,
    onSettleBalance: () -> Unit,
    userRole: String = "Admin"
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    val remainingBalance = (order.totalCost - order.amountPaid).coerceAtLeast(0.0)
    val isFullyPaid = remainingBalance <= 0.05

    // Parse items to display custom alteration notes if available
    val parsedItems = remember(order.itemsJson) {
        try {
            val arr = JSONArray(order.itemsJson)
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name", "Tailor Made Suit")
                val size = obj.optString("selectedSize", "")
                list.add("$name ($size)")
            }
            list
        } catch (e: Exception) {
            listOf("Tailor Made Suit")
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tailor_order_card_${order.id}"),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (!isFullyPaid) Color(0xFFF59E0B).copy(alpha = 0.6f) else LightCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header Info Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFFFEF3C7))
                            .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(text = "TAILOR MADE DOCKET", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                    }
                    Text(text = order.id, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    IconButton(onClick = onViewReceipt, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = "Receipt", tint = GoldPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }

            Divider(color = LightCardBorder)

            // Customer & Event Context
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = "CUSTOMER & FITTING PROFILE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                    Text(text = order.customerName, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                    Text(text = "Phone: ${order.customerPhone.ifEmpty { "N/A" }} • Email: ${order.customerEmail.ifEmpty { "N/A" }}", fontSize = 10.sp, color = TextDarkSecondary)
                    Text(text = "Occasion / Event: ${order.eventName.ifEmpty { "Groom Wedding Suit" }}", fontSize = 10.sp, color = GoldPrimary, fontWeight = FontWeight.SemiBold)
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(text = "FINANCIAL SUMMARY", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                    Text(text = "Total Price: £${String.format("%.2f", order.totalCost)}", fontSize = 11.sp, color = TextDarkPrimary)
                    Text(text = "Paid Today: £${String.format("%.2f", order.amountPaid)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                    if (!isFullyPaid) {
                        Text(
                            text = "50% BALANCE DUE: £${String.format("%.2f", remainingBalance)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFD97706)
                        )
                    } else {
                        Text(text = "BALANCE: £0.00 (PAID IN FULL)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                    }
                }
            }

            // Garments & Alteration Details
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(LightContentBg)
                    .border(1.dp, LightCardBorder, RoundedCornerShape(6.dp))
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = "SUIT GARMENT & ALTERATION MEASUREMENTS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                    parsedItems.forEach { itemDesc ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(12.dp))
                            Text(text = itemDesc, fontSize = 11.sp, color = TextDarkPrimary)
                        }
                    }
                }
            }

            // Alteration Progress Visual Stepper
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "ALTERATION WORKFLOW PROGRESS", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val steps = listOf(
                        "1. Deposit Paid & Measured",
                        "2. In Workshop Alterations",
                        "3. Final Look Ready",
                        "4. Settle Balance & Pickup"
                    )

                    val currentStepIndex = when {
                        isFullyPaid || order.pickupStatus.contains("Picked Up", ignoreCase = true) -> 3
                        order.fittingStatus.contains("Ready", ignoreCase = true) || order.pickupStatus.contains("Fitting", ignoreCase = true) -> 2
                        order.fittingStatus.contains("Progress", ignoreCase = true) || order.pickupStatus.contains("Workshop", ignoreCase = true) -> 1
                        else -> 0
                    }

                    steps.forEachIndexed { idx, stepName ->
                        val isDone = idx <= currentStepIndex
                        val isCurrent = idx == currentStepIndex

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) (if (isCurrent) Color(0xFFF59E0B) else Color(0xFF10B981)) else Color(0xFFE2E8F0)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isDone) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                } else {
                                    Text("${idx + 1}", fontSize = 10.sp, color = TextDarkSecondary)
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stepName,
                                fontSize = 8.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isDone) TextDarkPrimary else TextDarkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Action Buttons Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Advance Progress Step Button (Manager only for editing completed order status)
                if (isCashier) {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ALTERATION STAGE (MGR)", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                        }
                    }
                } else {
                    Button(
                        onClick = {
                            val (nextFitting, nextPickup) = when {
                                order.fittingStatus.contains("Ready", ignoreCase = true) -> Pair("Completed & Picked Up", "Picked Up & Fully Paid")
                                order.fittingStatus.contains("Progress", ignoreCase = true) -> Pair("Final Look Ready", "Fitting Checked & Ready for Pickup")
                                else -> Pair("Tailoring & Alterations In Progress", "In Workshop")
                            }
                            onUpdateProgress(nextFitting, nextPickup)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = TextDarkPrimary),
                        border = BorderStroke(1.dp, GoldPrimary),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "ADVANCE ALTERATION STAGE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary
                        )
                    }
                }

                // Settle Balance Button
                if (!isFullyPaid) {
                    Button(
                        onClick = onSettleBalance,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D), contentColor = Color.White),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Payment, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = "SETTLE 50% BALANCE (£${String.format("%.2f", remainingBalance)})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
