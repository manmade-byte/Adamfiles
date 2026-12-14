package com.example.ui.views

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import android.widget.Toast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CategoryItem
import com.example.data.model.InventoryItem
import com.example.data.model.getEffectiveColor
import com.example.ui.components.AppImage
import com.example.ui.components.ElbeSearchBar
import com.example.ui.components.SuitColorBadge
import com.example.ui.theme.*
import java.util.Locale

@Composable
fun InventoryView(
    inventoryList: List<InventoryItem>,
    categoriesList: List<CategoryItem>,
    onAddProduct: (InventoryItem) -> Unit,
    onUpdateStock: (String, Int) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onAddCategory: (String, String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onUpdateItemImage: (String, String) -> Unit = { _, _ -> },
    onRenameSubcategory: (category: String, oldSubcategory: String, newSubcategory: String) -> Unit = { _, _, _ -> },
    onSaveProduct: (InventoryItem) -> Unit = onAddProduct,
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    var activeSubTab by remember { mutableStateOf("STOCK") } // "STOCK" or "CATEGORIES"
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategoryFilter by remember { mutableStateOf("ALL") }
    var showAddProductDialog by remember { mutableStateOf(false) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showLogIncomingStockDialog by remember { mutableStateOf(false) }
    var showWipeSuitsConfirmation by remember { mutableStateOf(false) }

    // Subcategory Management State
    var subcategoryToEdit by remember { mutableStateOf<Pair<String, String>?>(null) } // Pair(category, oldSubcategory)
    var editSubcategoryNameInput by remember { mutableStateOf("") }
    var expandedCategories by remember { mutableStateOf(setOf("Shoes", "Suits", "Accessories", "Tuxedos")) }

    // Product Editing State for Existing Item
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }
    var editName by remember { mutableStateOf("") }
    var editSku by remember { mutableStateOf("") }
    var editHirePrice by remember { mutableStateOf("") }
    var editRetailPrice by remember { mutableStateOf("") }
    var editStockLevel by remember { mutableStateOf("") }
    var editColor by remember { mutableStateOf("") }
    var editCategory by remember { mutableStateOf("Suits") }
    var editSubcategory by remember { mutableStateOf("Three Piece Suits") }
    var editAvailableSizes by remember { mutableStateOf("") }
    var editImageUriInput by remember { mutableStateOf("") }

    var editCategoryDropdownExpanded by remember { mutableStateOf(false) }
    var editSubcategoryDropdownExpanded by remember { mutableStateOf(false) }
    var editColorDropdownExpanded by remember { mutableStateOf(false) }

    val existingItemImagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            val savedPath = com.example.util.ImageUtils.saveImageToInternalStorage(context, it)
            editImageUriInput = savedPath ?: it.toString()
        }
    }

    // Add Product Form State
    var newProductName by remember { mutableStateOf("") }
    var newSku by remember { mutableStateOf("") }
    var newHirePrice by remember { mutableStateOf("") }
    var newRetailPrice by remember { mutableStateOf("") }
    var newStockLevel by remember { mutableStateOf("") }
    var newColor by remember { mutableStateOf("") }
    var newCategory by remember { mutableStateOf("Suits") }
    var newSubcategory by remember { mutableStateOf("Three Piece Suits") }
    var selectedImageUri by remember { mutableStateOf<String?>(null) }

    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var subcategoryDropdownExpanded by remember { mutableStateOf(false) }
    var colorDropdownExpanded by remember { mutableStateOf(false) }

    var selectedItemForDetail by remember { mutableStateOf<InventoryItem?>(null) }
    var itemToDelete by remember { mutableStateOf<InventoryItem?>(null) }
    var categoryToDelete by remember { mutableStateOf<CategoryItem?>(null) }

    var showScannerModalForAutoFill by remember { mutableStateOf(false) }
    var autoFillScanInput by remember { mutableStateOf("") }
    var autoFillBanner by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        uri?.let {
            val savedPath = com.example.util.ImageUtils.saveImageToInternalStorage(context, it)
            selectedImageUri = savedPath ?: it.toString()
        }
    }

    val availableCategories = if (categoriesList.isNotEmpty()) {
        categoriesList.map { it.name }.distinct()
    } else {
        listOf("Suits", "Tuxedos", "Suit Hire", "Shoes", "Accessories", "Household")
    }

    val subcategoriesMap = mapOf(
        "Suits" to listOf("Two Piece Suits", "Three Piece Suits", "Overcoats", "Double Breasted Suits", "Check Suits", "Plain Suits", "Tweed Suits", "Masonic Suits", "Miscellaneous"),
        "Tuxedos" to listOf("Velvet Tuxedos", "Dinner Suits", "White Tuxedos", "Black Tie", "Miscellaneous"),
        "Suit Hire" to listOf("Tweed Suits", "Morning Suits", "Flannel Lounge Suits", "Check Suits", "Classic Suits", "Miscellaneous"),
        "Shoes" to listOf("Trainers", "Boots", "Casual Shoes", "Lacuzzo Shoes", "Oxford Shoes", "Derby Shoes", "Loafers", "Miscellaneous"),
        "Accessories" to listOf("Bow Ties", "Wallets", "Harris Tweed Bags", "Bags", "Premium Leather Bags", "Belts", "Caps", "Gloves", "Armbands", "Ties & Pocket Squares", "Braces", "Top Hats", "Cufflinks & Tie Clips", "Miscellaneous"),
        "Household" to listOf("Curtains & Drapes", "Bedding & Linen", "Tablecloths & Napkins", "Cushion Covers", "Rugs & Tapestries", "Miscellaneous")
    )
    val currentSubcategories = remember(newCategory, categoriesList, inventoryList) {
        val mapped = subcategoriesMap[newCategory]
        if (!mapped.isNullOrEmpty()) {
            mapped
        } else {
            val fromInv = inventoryList.filter { it.category.equals(newCategory, ignoreCase = true) }.map { it.subcategory }
            (fromInv + listOf("General $newCategory", "Standard $newCategory", "Miscellaneous")).distinct()
        }
    }

    val currentEditSubcategories = remember(editCategory, categoriesList, inventoryList) {
        val mapped = subcategoriesMap[editCategory]
        if (!mapped.isNullOrEmpty()) {
            mapped
        } else {
            val fromInv = inventoryList.filter { it.category.equals(editCategory, ignoreCase = true) }.map { it.subcategory }
            (fromInv + listOf("General $editCategory", "Standard $editCategory", "Miscellaneous")).distinct()
        }
    }

    // Add Category Form State
    var newCatName by remember { mutableStateOf("") }
    var newCatDesc by remember { mutableStateOf("") }

    val distinctCategories = remember(inventoryList) {
        listOf("ALL") + inventoryList.map { it.category }.distinct().filter { it.isNotBlank() }
    }

    val filteredList = inventoryList.filter { item ->
        val matchesCategory = selectedCategoryFilter == "ALL" || item.category.equals(selectedCategoryFilter, ignoreCase = true)
        val matchesQuery = searchQuery.isBlank() ||
                item.name.contains(searchQuery, ignoreCase = true) ||
                item.sku.contains(searchQuery, ignoreCase = true) ||
                item.subcategory.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header & Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "INVENTORY & STOCK CONTROL",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Stock Level & Category Manager",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!isCashier) {
                    Button(
                        onClick = { showAddProductDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = TextWhite),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("add_product_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Product", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add New Product", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Button(
                        onClick = { showLogIncomingStockDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen, contentColor = Color.White),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("cashier_log_incoming_stock_btn")
                    ) {
                        Icon(Icons.Default.AddBox, contentDescription = "Log Incoming Stock", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Incoming Stock", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Navigation Tabs: Stock Management | Category Management (Manager Only)
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            TabButton(
                title = if (isCashier) "Stock Levels & Receiving (${inventoryList.size} items)" else "Stock Management (${inventoryList.size} items)",
                icon = Icons.Default.Inventory2,
                isSelected = activeSubTab == "STOCK",
                onClick = { activeSubTab = "STOCK" }
            )
            if (!isCashier) {
                TabButton(
                    title = "Category Management (${categoriesList.size} categories)",
                    icon = Icons.Default.Category,
                    isSelected = activeSubTab == "CATEGORIES",
                    onClick = { activeSubTab = "CATEGORIES" }
                )
            }
        }

        if (activeSubTab == "STOCK") {
            // Search Bar - using ElbeSearchBar to ensure no letters are cut off
            ElbeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Filter stock by name, SKU, or category...",
                modifier = Modifier.fillMaxWidth(),
                testTag = "inventory_search_bar"
            )

            // Category Filter Chips
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(distinctCategories) { cat ->
                    val isSelected = selectedCategoryFilter.equals(cat, ignoreCase = true)
                    val count = if (cat == "ALL") inventoryList.size else inventoryList.count { it.category.equals(cat, ignoreCase = true) }
                    val label = if (cat == "ALL") "All Categories ($count)" else "$cat ($count)"
                    Surface(
                        color = if (isSelected) DarkHeaderBg else LightCardBg,
                        shape = RoundedCornerShape(20.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) GoldPrimary else LightCardBorder
                        ),
                        modifier = Modifier
                            .clickable { selectedCategoryFilter = cat }
                            .testTag("filter_category_${cat.lowercase()}")
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) GoldPrimary else TextDarkPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Stock Table List
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                if (filteredList.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = LightCardBg),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .background(GoldPrimary.copy(alpha = 0.12f), RoundedCornerShape(30.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Inventory2,
                                        contentDescription = "Empty Inventory",
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                                Text(
                                    text = if (searchQuery.isNotBlank() || selectedCategoryFilter != "ALL")
                                        "No matching products found"
                                    else
                                        "All Products Cleared • Inventory is Fresh & Empty",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDarkPrimary
                                )
                                Text(
                                    text = if (searchQuery.isNotBlank() || selectedCategoryFilter != "ALL")
                                        "Try adjusting your search query or category filter."
                                    else
                                        "You can now start fresh. Click below to add your customized products accurately one by one.",
                                    fontSize = 13.sp,
                                    color = TextDarkSecondary,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Button(
                                    onClick = { showAddProductDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = TextWhite),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.testTag("empty_state_add_product_button")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("ADD PRODUCT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                } else {
                    items(filteredList) { item ->
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                        colors = CardDefaults.cardColors(containerColor = LightCardBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp).fillMaxWidth(),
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
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable {
                                            editingItem = item
                                            editName = item.name
                                            editSku = item.sku
                                            editHirePrice = String.format(Locale.UK, "%.2f", item.hirePrice)
                                            editRetailPrice = String.format(Locale.UK, "%.2f", item.retailPrice)
                                            editStockLevel = item.stockLevel.toString()
                                            editColor = item.getEffectiveColor()
                                            editCategory = item.category
                                            editSubcategory = item.subcategory
                                            editAvailableSizes = item.availableSizes
                                            editImageUriInput = item.customImageUri ?: item.imageResName
                                        }
                                ) {
                                    AppImage(
                                        imagePathOrRes = item.customImageUri ?: item.imageResName,
                                        contentDescription = item.name,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .background(DarkHeaderBg.copy(alpha = 0.85f), RoundedCornerShape(topStart = 4.dp))
                                            .padding(2.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Edit,
                                            contentDescription = "Edit Product",
                                            tint = GoldPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedItemForDetail = item }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(text = item.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                                        if (item.isOnSale || item.originalPrice > item.retailPrice) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color(0xFFE53935))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("SALE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            }
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(text = "SKU: ${item.sku}", fontSize = 11.sp, color = TextDarkSecondary)
                                        Text(text = "Cat: ${item.category} / ${item.subcategory}", fontSize = 11.sp, color = TextDarkSecondary)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                        val hireStr = if (item.hirePrice % 1.0 == 0.0) "£${item.hirePrice.toInt()}" else String.format(Locale.UK, "£%.2f", item.hirePrice)
                                        val retailStr = if (item.retailPrice % 1.0 == 0.0) "£${item.retailPrice.toInt()}" else String.format(Locale.UK, "£%.2f", item.retailPrice)
                                        Text(text = "Hire: $hireStr", fontSize = 11.sp, color = StatusGreen, fontWeight = FontWeight.SemiBold)
                                        Text(text = "Retail: $retailStr", fontSize = 11.sp, color = if (item.isOnSale) Color(0xFFD32F2F) else TextDarkPrimary, fontWeight = FontWeight.SemiBold)
                                        if (item.isOnSale && item.originalPrice > item.retailPrice) {
                                            val origStr = if (item.originalPrice % 1.0 == 0.0) "£${item.originalPrice.toInt()}" else String.format(Locale.UK, "£%.2f", item.originalPrice)
                                            Text(text = origStr, fontSize = 10.sp, color = TextDarkSecondary, textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough)
                                        }
                                    }
                                }
                            }

                            // Stock adjustment controls & actions
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!isCashier) {
                                    OutlinedButton(
                                        onClick = {
                                            editingItem = item
                                            editName = item.name
                                            editSku = item.sku
                                            editHirePrice = String.format(Locale.UK, "%.2f", item.hirePrice)
                                            editRetailPrice = String.format(Locale.UK, "%.2f", item.retailPrice)
                                            editStockLevel = item.stockLevel.toString()
                                            editColor = item.getEffectiveColor()
                                            editCategory = item.category
                                            editSubcategory = item.subcategory
                                            editAvailableSizes = item.availableSizes
                                            editImageUriInput = item.customImageUri ?: item.imageResName
                                        },
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkHeaderBg),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                                        modifier = Modifier.height(32.dp).testTag("edit_product_${item.id}")
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("EDIT", fontSize = 11.sp, color = TextDarkPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text(
                                    text = "Stock:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDarkSecondary
                                )

                                if (!isCashier) {
                                    IconButton(
                                        onClick = { if (item.stockLevel > 0) onUpdateStock(item.id, item.stockLevel - 1) },
                                        modifier = Modifier.size(28.dp).background(DarkHeaderBg, RoundedCornerShape(4.dp)).testTag("decrease_stock_${item.id}")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Manual Stock Reduction", tint = TextWhite, modifier = Modifier.size(14.dp))
                                    }
                                }

                                Text(
                                    text = "${item.stockLevel}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.stockLevel < 5) StatusRed else TextDarkPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )

                                IconButton(
                                    onClick = { onUpdateStock(item.id, item.stockLevel + 1) },
                                    modifier = Modifier.size(28.dp).background(DarkHeaderBg, RoundedCornerShape(4.dp)).testTag("log_incoming_stock_${item.id}")
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Log Incoming Stock (+)", tint = TextWhite, modifier = Modifier.size(14.dp))
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                if (!isCashier) {
                                    IconButton(onClick = { itemToDelete = item }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = StatusRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        } else {
            // CATEGORY MANAGEMENT
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                // Add New Category Card
                Card(
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("CREATE NEW CATEGORY", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = newCatName,
                                onValueChange = { newCatName = it },
                                placeholder = { Text("Category Name (e.g. Waistcoats)", fontSize = 12.sp, color = TextDarkSecondary) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = newCatDesc,
                                onValueChange = { newCatDesc = it },
                                placeholder = { Text("Description (Optional)", fontSize = 12.sp, color = TextDarkSecondary) },
                                modifier = Modifier.weight(1f).height(48.dp),
                                singleLine = true
                            )
                            Button(
                                onClick = {
                                    if (newCatName.isNotBlank()) {
                                        onAddCategory(newCatName.trim(), newCatDesc.trim().ifEmpty { "Active Category" })
                                        newCatName = ""
                                        newCatDesc = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(48.dp).testTag("add_category_submit_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add")
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Category", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Existing Categories, Subcategories & Products Management Accordion
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(categoriesList) { cat ->
                        val isExpanded = expandedCategories.contains(cat.name)
                        val catItems = inventoryList.filter {
                            it.category.equals(cat.name, ignoreCase = true) ||
                            (cat.name.equals("Shoes", ignoreCase = true) && it.category.contains("Shoe", ignoreCase = true)) ||
                            (cat.name.equals("Suits", ignoreCase = true) && it.category.contains("Suit", ignoreCase = true)) ||
                            (cat.name.equals("Tuxedos", ignoreCase = true) && (it.category.contains("Tuxedo", ignoreCase = true) || it.category.contains("Dinner", ignoreCase = true))) ||
                            (cat.name.equals("Accessories", ignoreCase = true) && (it.isAccessory || it.category.contains("Accessory", ignoreCase = true))) ||
                            (cat.name.equals("Shirts", ignoreCase = true) && it.category.contains("Shirt", ignoreCase = true))
                        }

                        // Determine distinct subcategories from products or standard defaults
                        val subcategoryGroups = catItems.groupBy { it.subcategory.ifBlank { "General ${cat.name}" } }
                        val allSubcats = subcategoryGroups.keys.toList()

                        Card(
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, if (isExpanded) GoldPrimary.copy(alpha = 0.7f) else LightCardBorder),
                            colors = CardDefaults.cardColors(containerColor = LightCardBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                // Category Header
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            expandedCategories = if (isExpanded) {
                                                expandedCategories - cat.name
                                            } else {
                                                expandedCategories + cat.name
                                            }
                                        },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                            contentDescription = "Toggle",
                                            tint = GoldPrimary
                                        )
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = cat.name.uppercase(),
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TextDarkPrimary
                                                )
                                                Surface(
                                                    color = GoldPrimary.copy(alpha = 0.15f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "${catItems.size} Products • ${allSubcats.size} Subcategories",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextDarkPrimary,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = cat.description.ifEmpty { "Active Menswear Product Category" },
                                                fontSize = 12.sp,
                                                color = TextDarkSecondary
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = {
                                                newCategory = cat.name
                                                newSubcategory = allSubcats.firstOrNull() ?: ""
                                                showAddProductDialog = true
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = DarkHeaderBg,
                                                contentColor = Color.White
                                            ),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(32.dp)
                                        ) {
                                            Icon(Icons.Default.Add, contentDescription = "Add Product", modifier = Modifier.size(12.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Add Product", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        if (!isCashier) {
                                            IconButton(
                                                onClick = { categoryToDelete = cat },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete Category", tint = StatusRed, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }

                                // Expanded Subcategories & Products
                                if (isExpanded) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Divider(color = LightCardBorder)
                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (allSubcats.isEmpty()) {
                                        Text(
                                            text = "No subcategories or products found in ${cat.name}. Use '+ Add Product' to create items in this category.",
                                            fontSize = 12.sp,
                                            color = TextDarkSecondary,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            allSubcats.forEach { subcatName ->
                                                val productsInSubcat = subcategoryGroups[subcatName] ?: emptyList()

                                                Surface(
                                                    color = Color.White,
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                        // Subcategory Bar with Edit Button
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Default.Category,
                                                                    contentDescription = null,
                                                                    tint = GoldPrimary,
                                                                    modifier = Modifier.size(18.dp)
                                                                )
                                                                Text(
                                                                    text = subcatName,
                                                                    fontSize = 14.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = TextDarkPrimary
                                                                )
                                                                Surface(
                                                                    color = Color(0xFFF1F5F9),
                                                                    shape = RoundedCornerShape(4.dp)
                                                                ) {
                                                                    Text(
                                                                        text = "${productsInSubcat.size} items",
                                                                        fontSize = 10.sp,
                                                                        fontWeight = FontWeight.SemiBold,
                                                                        color = TextDarkSecondary,
                                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                    )
                                                                }
                                                            }

                                                            Row(
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                            ) {
                                                                // Edit Subcategory Button
                                                                OutlinedButton(
                                                                    onClick = {
                                                                        subcategoryToEdit = Pair(cat.name, subcatName)
                                                                        editSubcategoryNameInput = subcatName
                                                                    },
                                                                    shape = RoundedCornerShape(6.dp),
                                                                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                                                                    colors = ButtonDefaults.outlinedButtonColors(
                                                                        contentColor = GoldPrimary
                                                                    ),
                                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                                                    modifier = Modifier.height(30.dp).testTag("edit_subcat_btn_${subcatName.replace(' ', '_')}")
                                                                ) {
                                                                    Icon(Icons.Default.Edit, contentDescription = "Edit Subcategory", modifier = Modifier.size(12.dp))
                                                                    Spacer(modifier = Modifier.width(4.dp))
                                                                    Text("Edit Subcategory", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                                }
                                                            }
                                                        }

                                                        // Products List under this Subcategory
                                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            productsInSubcat.forEach { prod ->
                                                                Row(
                                                                    modifier = Modifier
                                                                        .fillMaxWidth()
                                                                        .background(Color(0xFFF8FAFC), RoundedCornerShape(6.dp))
                                                                        .padding(8.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                                ) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                                        modifier = Modifier.weight(1f)
                                                                    ) {
                                                                        AppImage(
                                                                            imagePathOrRes = prod.customImageUri ?: prod.imageResName,
                                                                            contentDescription = prod.name,
                                                                            modifier = Modifier
                                                                                .size(36.dp)
                                                                                .clip(RoundedCornerShape(4.dp)),
                                                                            contentScale = ContentScale.Crop
                                                                        )
                                                                        Column {
                                                                            Text(
                                                                                text = prod.name,
                                                                                fontSize = 12.sp,
                                                                                fontWeight = FontWeight.Bold,
                                                                                color = TextDarkPrimary
                                                                            )
                                                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                                Text("SKU: ${prod.sku}", fontSize = 10.sp, color = TextDarkSecondary)
                                                                                Text("Retail: £${String.format("%.2f", prod.retailPrice)}", fontSize = 10.sp, color = StatusGreen, fontWeight = FontWeight.SemiBold)
                                                                                Text("Stock: ${prod.stockLevel}", fontSize = 10.sp, color = TextDarkSecondary)
                                                                            }
                                                                        }
                                                                    }

                                                                    // Edit Product Button
                                                                    IconButton(
                                                                        onClick = {
                                                                            editingItem = prod
                                                                            editName = prod.name
                                                                            editSku = prod.sku
                                                                            editHirePrice = prod.hirePrice.toString()
                                                                            editRetailPrice = prod.retailPrice.toString()
                                                                            editStockLevel = prod.stockLevel.toString()
                                                                            editColor = prod.color
                                                                            editCategory = prod.category
                                                                            editSubcategory = prod.subcategory
                                                                            editAvailableSizes = prod.availableSizes
                                                                            editImageUriInput = prod.customImageUri ?: ""
                                                                        },
                                                                        modifier = Modifier.size(30.dp).testTag("edit_product_btn_${prod.id}")
                                                                    ) {
                                                                        Icon(Icons.Default.Edit, contentDescription = "Edit Product", tint = DarkHeaderBg, modifier = Modifier.size(16.dp))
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
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Form: Add New Product
    if (showAddProductDialog) {
        AlertDialog(
            onDismissRequest = { showAddProductDialog = false },
            containerColor = DarkRightPaneBg,
            title = {
                Text(text = "Add New Product to Inventory", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextWhite)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    // Quick Barcode Auto-Fill Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = autoFillScanInput,
                            onValueChange = {
                                autoFillScanInput = it
                                autoFillBanner = null
                            },
                            placeholder = { Text("Scan / Type barcode to auto-fill...", fontSize = 11.sp, color = TextGrayMuted) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("autofill_barcode_input")
                        )
                        Button(
                            onClick = {
                                if (autoFillScanInput.isNotBlank()) {
                                    val clean = autoFillScanInput.trim()
                                    val found = inventoryList.find { it.sku.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true) }
                                    if (found != null) {
                                        newProductName = found.name
                                        newSku = found.sku
                                        newHirePrice = found.hirePrice.toString()
                                        newRetailPrice = found.retailPrice.toString()
                                        newStockLevel = found.stockLevel.toString()
                                        newColor = found.color
                                        newCategory = found.category
                                        newSubcategory = found.subcategory
                                        autoFillBanner = "✓ Auto-filled fields from product '${found.name}'"
                                    } else {
                                        newSku = clean
                                        autoFillBanner = "✓ Auto-filled SKU Code with scanned barcode '$clean'"
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text("Auto-Fill", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = { showScannerModalForAutoFill = true }
                        ) {
                            Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Camera", tint = GoldPrimary)
                        }
                    }

                    if (autoFillBanner != null) {
                        Surface(
                            color = StatusGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, StatusGreen)
                        ) {
                            Text(autoFillBanner!!, fontSize = 11.sp, color = StatusGreen, fontWeight = FontWeight.Bold, modifier = Modifier.padding(6.dp))
                        }
                    }

                    OutlinedTextField(
                        value = newProductName, onValueChange = { newProductName = it },
                        label = { Text("Product Name", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("product_name_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newSku, onValueChange = { newSku = it },
                            label = { Text("SKU Code", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newStockLevel, onValueChange = { newStockLevel = it },
                            label = { Text("Default Stock Level", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newHirePrice, onValueChange = { newHirePrice = it },
                            label = { Text("Hire Price (£)", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newRetailPrice, onValueChange = { newRetailPrice = it },
                            label = { Text("Retail Sale Price (£)", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Product Color Input
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newColor,
                            onValueChange = { newColor = it },
                            label = { Text("Product Color (e.g., Navy, Black, Royal Blue)", color = TextGrayMuted) },
                            trailingIcon = {
                                IconButton(onClick = { colorDropdownExpanded = !colorDropdownExpanded }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand Colors", tint = GoldPrimary)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                            modifier = Modifier.fillMaxWidth().testTag("product_color_input")
                        )
                        DropdownMenu(
                            expanded = colorDropdownExpanded,
                            onDismissRequest = { colorDropdownExpanded = false }
                        ) {
                            listOf("Black", "Navy", "Royal Blue", "Ink Blue", "Airforce Blue", "Anthracite", "Charcoal", "Grey", "Beige", "Tan", "Burgundy", "Green", "Teal", "White").forEach { col ->
                                DropdownMenuItem(
                                    text = { Text(col) },
                                    onClick = {
                                        newColor = col
                                        colorDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Dynamic Dropdowns: Category and Subcategory
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Main Category Dropdown
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = newCategory,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Category", color = TextGrayMuted) },
                                trailingIcon = {
                                    IconButton(onClick = { categoryDropdownExpanded = !categoryDropdownExpanded }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand Category", tint = GoldPrimary)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                                modifier = Modifier.fillMaxWidth().testTag("category_dropdown")
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { categoryDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = categoryDropdownExpanded,
                                onDismissRequest = { categoryDropdownExpanded = false }
                            ) {
                                availableCategories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            newCategory = cat
                                            // Auto-update subcategory to first available in new category
                                            val subList = subcategoriesMap[cat] ?: inventoryList.filter { it.category.equals(cat, ignoreCase = true) }.map { it.subcategory }
                                            newSubcategory = subList.firstOrNull() ?: "General"
                                            categoryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Subcategory Dropdown / Input
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = newSubcategory,
                                onValueChange = { newSubcategory = it },
                                label = { Text("Subcategory", color = TextGrayMuted) },
                                trailingIcon = {
                                    IconButton(onClick = { subcategoryDropdownExpanded = !subcategoryDropdownExpanded }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand Subcategory", tint = GoldPrimary)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                                modifier = Modifier.fillMaxWidth().testTag("subcategory_dropdown")
                            )
                            DropdownMenu(
                                expanded = subcategoryDropdownExpanded,
                                onDismissRequest = { subcategoryDropdownExpanded = false }
                            ) {
                                currentSubcategories.forEach { subcat ->
                                    DropdownMenuItem(
                                        text = { Text(subcat) },
                                        onClick = {
                                            newSubcategory = subcat
                                            subcategoryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Device Image Upload Button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = GoldPrimary),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("upload_image_button")
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = "Upload", modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (selectedImageUri != null) "Change Product Image" else "Upload Image from Device", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        if (selectedImageUri != null) {
                            Text("Image Attached ✓", fontSize = 11.sp, color = StatusGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val hire = newHirePrice.toDoubleOrNull() ?: 95.0
                        val retail = newRetailPrice.toDoubleOrNull() ?: (hire * 2.5)
                        val stock = newStockLevel.toIntOrNull() ?: 10
                        val imgUriStr = selectedImageUri?.toString()
                        val timeMs = System.currentTimeMillis()
                        val cat = newCategory.trim().ifEmpty { "Suits" }
                        val subcat = newSubcategory.trim().ifEmpty { "Three Piece Suits" }
                        val isAcc = cat.equals("Accessories", ignoreCase = true)
                        val sizes = if (cat.equals("Shoes", ignoreCase = true)) "UK 7, 8, 9, 10, 11, 12"
                                    else if (isAcc) "One Size"
                                    else "38R, 40R, 42R, 44R, 46R"
                        val defaultImg = when {
                            cat.equals("Shoes", ignoreCase = true) -> "img_sergio_duletti_rudy_trainer_1793443465132"
                            isAcc -> "img_accessories_set_1785379147263"
                            cat.equals("Tuxedos", ignoreCase = true) -> "img_velvet_tuxedo_black_1785379116744"
                            else -> "img_suit_ink_blue_1785379104461"
                        }
                        val newItem = InventoryItem(
                            id = "item_$timeMs",
                            name = newProductName.trim().ifEmpty { "New Custom Item" },
                            category = cat,
                            subcategory = subcat,
                            hirePrice = hire,
                            retailPrice = retail,
                            stockLevel = stock,
                            imageResName = imgUriStr ?: defaultImg,
                            customImageUri = imgUriStr,
                            availableSizes = sizes,
                            sku = newSku.trim().ifEmpty { "SKU-CUSTOM-${timeMs % 10000}" },
                            color = newColor.trim().ifEmpty { "Navy" },
                            isAccessory = isAcc,
                            tags = "${cat.lowercase()}, ${subcat.lowercase()}, ${newColor.trim().lowercase()}"
                        )
                        onAddProduct(newItem)
                        Toast.makeText(context, "Product '${newItem.name}' added to inventory", Toast.LENGTH_SHORT).show()
                        newProductName = ""
                        newSku = ""
                        newHirePrice = ""
                        newRetailPrice = ""
                        newStockLevel = ""
                        newColor = ""
                        selectedImageUri = null
                        showAddProductDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary)
                ) {
                    Text("Save Product", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProductDialog = false }) {
                    Text("Cancel", color = TextGrayMuted)
                }
            }
        )
    }

    // Modal Form: Add Category
    if (showAddCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            containerColor = DarkRightPaneBg,
            title = { Text("Add Product Category", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = newCatName, onValueChange = { newCatName = it },
                        label = { Text("Category Name", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newCatDesc, onValueChange = { newCatDesc = it },
                        label = { Text("Description", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newCatName.isNotBlank()) {
                            onAddCategory(newCatName, newCatDesc)
                        }
                        showAddCategoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary)
                ) {
                    Text("Save Category", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCategoryDialog = false }) {
                    Text("Cancel", color = TextGrayMuted)
                }
            }
        )
    }

    // Modal Form: Full Edit Product Dialog for Existing Item
    editingItem?.let { targetItem ->
        AlertDialog(
            onDismissRequest = { editingItem = null },
            containerColor = DarkRightPaneBg,
            title = {
                Text(
                    text = "Edit Product: ${targetItem.name}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                    // Image Preview Card and Picker
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.5.dp, GoldPrimary, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AppImage(
                                imagePathOrRes = editImageUriInput.ifBlank { targetItem.customImageUri ?: targetItem.imageResName },
                                contentDescription = targetItem.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = { existingItemImagePickerLauncher.launch("image/*") },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_product_upload_image_btn")
                            ) {
                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("CHANGE IMAGE", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }

                            if (editImageUriInput.isNotBlank() && editImageUriInput != (targetItem.customImageUri ?: targetItem.imageResName)) {
                                Text("New Image Attached ✓", fontSize = 10.sp, color = StatusGreen, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Product Name
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text("Product Name", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = Color(0xFF334155)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_product_name_input")
                    )

                    // SKU Code and Stock Level
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editSku,
                            onValueChange = { editSku = it },
                            label = { Text("SKU Code", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = Color(0xFF334155)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_product_sku_input")
                        )
                        OutlinedTextField(
                            value = editStockLevel,
                            onValueChange = { editStockLevel = it },
                            label = { Text("Stock Level", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = Color(0xFF334155)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_product_stock_input")
                        )
                    }

                    // Hire Price and Retail Price
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = editHirePrice,
                            onValueChange = { editHirePrice = it },
                            label = { Text("Hire Price (£)", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = Color(0xFF334155)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_product_hire_price_input")
                        )
                        OutlinedTextField(
                            value = editRetailPrice,
                            onValueChange = { editRetailPrice = it },
                            label = { Text("Retail Sale Price (£)", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = Color(0xFF334155)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_product_retail_price_input")
                        )
                    }

                    // Product Color Dropdown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = editColor,
                            onValueChange = { editColor = it },
                            label = { Text("Color (e.g., Navy, Black, Royal Blue)", color = TextGrayMuted) },
                            trailingIcon = {
                                IconButton(onClick = { editColorDropdownExpanded = !editColorDropdownExpanded }) {
                                    Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand Colors", tint = GoldPrimary)
                                }
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = Color(0xFF334155)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("edit_product_color_input")
                        )
                        DropdownMenu(
                            expanded = editColorDropdownExpanded,
                            onDismissRequest = { editColorDropdownExpanded = false }
                        ) {
                            listOf("Black", "Navy", "Royal Blue", "Ink Blue", "Airforce Blue", "Anthracite", "Charcoal", "Grey", "Beige", "Tan", "Burgundy", "Green", "Teal", "White").forEach { col ->
                                DropdownMenuItem(
                                    text = { Text(col) },
                                    onClick = {
                                        editColor = col
                                        editColorDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Category & Subcategory Dropdowns
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Category Dropdown
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = editCategory,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Category", color = TextGrayMuted) },
                                trailingIcon = {
                                    IconButton(onClick = { editCategoryDropdownExpanded = !editCategoryDropdownExpanded }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand Category", tint = GoldPrimary)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = Color(0xFF334155)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_category_dropdown")
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { editCategoryDropdownExpanded = true }
                            )
                            DropdownMenu(
                                expanded = editCategoryDropdownExpanded,
                                onDismissRequest = { editCategoryDropdownExpanded = false }
                            ) {
                                availableCategories.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text(cat) },
                                        onClick = {
                                            editCategory = cat
                                            val subList = subcategoriesMap[cat] ?: inventoryList.filter { it.category.equals(cat, ignoreCase = true) }.map { it.subcategory }
                                            editSubcategory = subList.firstOrNull() ?: "General"
                                            editCategoryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Subcategory Dropdown
                        Box(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = editSubcategory,
                                onValueChange = { editSubcategory = it },
                                label = { Text("Subcategory", color = TextGrayMuted) },
                                trailingIcon = {
                                    IconButton(onClick = { editSubcategoryDropdownExpanded = !editSubcategoryDropdownExpanded }) {
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = "Expand Subcategory", tint = GoldPrimary)
                                    }
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite,
                                    unfocusedTextColor = TextWhite,
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = Color(0xFF334155)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("edit_subcategory_dropdown")
                            )
                            DropdownMenu(
                                expanded = editSubcategoryDropdownExpanded,
                                onDismissRequest = { editSubcategoryDropdownExpanded = false }
                            ) {
                                currentEditSubcategories.forEach { subcat ->
                                    DropdownMenuItem(
                                        text = { Text(subcat) },
                                        onClick = {
                                            editSubcategory = subcat
                                            editSubcategoryDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Available Sizes
                    OutlinedTextField(
                        value = editAvailableSizes,
                        onValueChange = { editAvailableSizes = it },
                        label = { Text("Available Sizes (e.g., 38R, 40R, 42R)", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = Color(0xFF334155)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_product_sizes_input")
                    )

                    // Optional Manual Image URL / URI
                    OutlinedTextField(
                        value = editImageUriInput,
                        onValueChange = { editImageUriInput = it },
                        label = { Text("Image File Path / Web URL / Resource", color = TextGrayMuted) },
                        placeholder = { Text("content://... or https://...", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = Color(0xFF334155)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_product_image_uri_input"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val hire = editHirePrice.toDoubleOrNull() ?: targetItem.hirePrice
                        val retail = editRetailPrice.toDoubleOrNull() ?: targetItem.retailPrice
                        val stock = editStockLevel.toIntOrNull() ?: targetItem.stockLevel
                        val rawUri = editImageUriInput.trim().ifEmpty { targetItem.customImageUri ?: targetItem.imageResName }
                        val finalUri = com.example.util.ImageUtils.getPersistentImagePath(context, rawUri)
                        val cat = editCategory.trim().ifEmpty { targetItem.category }
                        val isAcc = cat.equals("Accessories", ignoreCase = true)

                        val updatedItem = targetItem.copy(
                            name = editName.trim().ifEmpty { targetItem.name },
                            sku = editSku.trim().ifEmpty { targetItem.sku },
                            category = cat,
                            subcategory = editSubcategory.trim().ifEmpty { targetItem.subcategory },
                            hirePrice = hire,
                            retailPrice = retail,
                            stockLevel = stock,
                            color = editColor.trim().ifEmpty { targetItem.color },
                            availableSizes = editAvailableSizes.trim().ifEmpty { targetItem.availableSizes },
                            customImageUri = finalUri,
                            isAccessory = isAcc,
                            status = if (stock > 0) "AVAILABLE" else "OUT_OF_STOCK"
                        )
                        onAddProduct(updatedItem)
                        onUpdateItemImage(targetItem.id, finalUri)
                        Toast.makeText(context, "Product '${updatedItem.name}' updated", Toast.LENGTH_SHORT).show()
                        editingItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("save_edited_product_btn")
                ) {
                    Text("SAVE PRODUCT CHANGES", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }

    if (showLogIncomingStockDialog) {
        var selectedItemForIncoming by remember { mutableStateOf(inventoryList.firstOrNull()) }
        var incomingQtyText by remember { mutableStateOf("5") }
        var itemDropdownExpanded by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showLogIncomingStockDialog = false },
            containerColor = DarkRightPaneBg,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AddBox, contentDescription = null, tint = StatusGreen)
                    Text("Log Incoming Stock Shipment", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Record incoming stock received at store. This updates the available on-hand stock counts.",
                        fontSize = 11.sp,
                        color = TextGrayLight
                    )

                    // Select Product
                    Text("Select Product:", fontSize = 11.sp, color = TextGrayMuted, fontWeight = FontWeight.SemiBold)
                    Box {
                        Surface(
                            color = DarkHeaderBg,
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { itemDropdownExpanded = true }
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = selectedItemForIncoming?.name ?: "Select an item",
                                    fontSize = 12.sp,
                                    color = TextWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GoldPrimary)
                            }
                        }

                        DropdownMenu(
                            expanded = itemDropdownExpanded,
                            onDismissRequest = { itemDropdownExpanded = false },
                            modifier = Modifier
                                .background(DarkHeaderBg)
                                .heightIn(max = 280.dp)
                        ) {
                            inventoryList.forEach { invItem ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(invItem.name, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                            Text("${invItem.category} • SKU: ${invItem.sku} • Current Stock: ${invItem.stockLevel}", fontSize = 10.sp, color = TextGrayMuted)
                                        }
                                    },
                                    onClick = {
                                        selectedItemForIncoming = invItem
                                        itemDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    if (selectedItemForIncoming != null) {
                        Text(
                            text = "Current Stock Level: ${selectedItemForIncoming!!.stockLevel} units",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusGreen
                        )
                    }

                    OutlinedTextField(
                        value = incomingQtyText,
                        onValueChange = { if (it.all { ch -> ch.isDigit() }) incomingQtyText = it },
                        label = { Text("Incoming Quantity Received", color = TextGrayMuted) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = StatusGreen,
                            unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("incoming_qty_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = incomingQtyText.toIntOrNull() ?: 0
                        if (qty > 0 && selectedItemForIncoming != null) {
                            val newStock = selectedItemForIncoming!!.stockLevel + qty
                            onUpdateStock(selectedItemForIncoming!!.id, newStock)
                            Toast.makeText(context, "Logged +$qty units for '${selectedItemForIncoming!!.name}' (New Stock: $newStock)", Toast.LENGTH_SHORT).show()
                            showLogIncomingStockDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusGreen, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_log_incoming_stock_btn")
                ) {
                    Text("LOG INCOMING STOCK", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogIncomingStockDialog = false }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }

    if (selectedItemForDetail != null) {
        com.example.ui.dialogs.ItemTypeSelectionModal(
            item = selectedItemForDetail!!,
            onDismiss = { selectedItemForDetail = null },
            onConfirmAddToCart = { item, selectedType, selectedSize, price ->
                selectedItemForDetail = null
            }
        )
    }

    if (itemToDelete != null) {
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = {
                Text(
                    text = "Confirm Delete Item",
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete \"${itemToDelete?.name}\" (SKU: ${itemToDelete?.sku}) from the inventory? This action cannot be undone.",
                    color = TextWhite,
                    fontSize = 13.sp
                )
            },
            containerColor = DarkHeaderBg,
            confirmButton = {
                Button(
                    onClick = {
                        itemToDelete?.let {
                            onDeleteProduct(it.id)
                            Toast.makeText(context, "Product '${it.name}' deleted", Toast.LENGTH_SHORT).show()
                        }
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("confirm_delete_product_btn")
                ) {
                    Text("DELETE PRODUCT", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }

    if (categoryToDelete != null) {
        AlertDialog(
            onDismissRequest = { categoryToDelete = null },
            title = {
                Text(
                    text = "Confirm Delete Category",
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to delete category \"${categoryToDelete?.name}\"? This action cannot be undone.",
                    color = TextWhite,
                    fontSize = 13.sp
                )
            },
            containerColor = DarkHeaderBg,
            confirmButton = {
                Button(
                    onClick = {
                        categoryToDelete?.let { onDeleteCategory(it.id) }
                        categoryToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("confirm_delete_category_btn")
                ) {
                    Text("DELETE CATEGORY", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { categoryToDelete = null }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }

    if (showScannerModalForAutoFill) {
        com.example.ui.dialogs.BarcodeScannerModal(
            inventoryList = inventoryList,
            initialMode = "AUTOFILL",
            onScanAndAdd = { _ -> null },
            onScanAutoFill = { code ->
                val clean = code.trim()
                val found = inventoryList.find { it.sku.equals(clean, ignoreCase = true) || it.id.equals(clean, ignoreCase = true) }
                if (found != null) {
                    newProductName = found.name
                    newSku = found.sku
                    newHirePrice = found.hirePrice.toString()
                    newRetailPrice = found.retailPrice.toString()
                    newStockLevel = found.stockLevel.toString()
                    newColor = found.color
                    newCategory = found.category
                    newSubcategory = found.subcategory
                    autoFillBanner = "✓ Auto-filled fields from product '${found.name}'"
                } else {
                    newSku = clean
                    autoFillBanner = "✓ Auto-filled SKU Code with scanned barcode '$clean'"
                }
                showAddProductDialog = true
                showScannerModalForAutoFill = false
            },
            onDismiss = { showScannerModalForAutoFill = false }
        )
    }

    // Modal Form: Edit Subcategory Dialog
    subcategoryToEdit?.let { (catName, oldSubcat) ->
        AlertDialog(
            onDismissRequest = { subcategoryToEdit = null },
            containerColor = DarkRightPaneBg,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    Text(
                        text = "Edit Subcategory: $oldSubcat",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Category: $catName",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = "Renaming '$oldSubcat' will update all associated menswear items in Room database and instantly synchronize with the Home Tab catalog cards in real time.",
                                fontSize = 11.sp,
                                color = Color(0xFFCBD5E1),
                                lineHeight = 15.sp
                            )
                        }
                    }

                    OutlinedTextField(
                        value = editSubcategoryNameInput,
                        onValueChange = { editSubcategoryNameInput = it },
                        label = { Text("Subcategory Name", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_subcategory_text_field")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newSub = editSubcategoryNameInput.trim()
                        if (newSub.isNotBlank() && !newSub.equals(oldSubcat, ignoreCase = true)) {
                            onRenameSubcategory(catName, oldSubcat, newSub)
                            Toast.makeText(context, "Subcategory updated to '$newSub' and synced to Home tab", Toast.LENGTH_SHORT).show()
                        }
                        subcategoryToEdit = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("save_subcategory_dialog_btn")
                ) {
                    Text("Save & Sync to Home", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { subcategoryToEdit = null }) {
                    Text("Cancel", color = TextGrayMuted)
                }
            }
        )
    }
}

@Composable
fun TabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) DarkHeaderBg else LightCardBg)
            .border(1.dp, if (isSelected) GoldPrimary else LightCardBorder, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (isSelected) GoldPrimary else TextDarkSecondary, modifier = Modifier.size(16.dp))
        Text(text = title, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, color = if (isSelected) TextWhite else TextDarkPrimary)
    }
}
