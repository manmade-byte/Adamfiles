package com.example.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ServiceItem
import com.example.ui.components.ElbeSearchBar
import com.example.ui.components.SubcategoryDropdownSelector
import com.example.ui.theme.*

@Composable
fun DryCleaningView(
    serviceItems: List<ServiceItem>,
    onAddServiceToCart: (ServiceItem) -> Unit,
    onUpdateServicePrice: (String, Double) -> Unit,
    onAddNewService: (ServiceItem) -> Unit,
    onDeleteServiceItem: (String) -> Unit = {},
    onRenameSubcategory: (oldName: String, newName: String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubcategory by remember { mutableStateOf("ALL") }
    var isEposGridMode by remember { mutableStateOf(true) } // Default to EPOS Touch Register Grid

    // Subcategory rename state
    var subcategoryToRename by remember { mutableStateOf<String?>(null) }
    var renameInput by remember { mutableStateOf("") }

    // Price editing dialog
    var editingService by remember { mutableStateOf<ServiceItem?>(null) }
    var editPriceInput by remember { mutableStateOf("") }

    // New service creation dialog
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var newServiceName by remember { mutableStateOf("") }
    var newServiceSubcategory by remember { mutableStateOf("Suits") }
    var subcatDropdownExpanded by remember { mutableStateOf(false) }
    var newServicePrice by remember { mutableStateOf("") }
    var newServiceDays by remember { mutableStateOf("2") }
    var newServiceDesc by remember { mutableStateOf("") }

    // Dialog state for adding new category
    var customCategories by remember { mutableStateOf(listOf<String>()) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryNameInput by remember { mutableStateOf("") }

    val dryCleaningServices = serviceItems.filter { it.category == "DRY_CLEANING" }
    
    val defaultSubcategories = listOf("Suits", "Jackets", "Shirts", "Outerwear", "Specialist", "Express", "Household", "Miscellaneous")
    val subcategoryOptions = remember(customCategories, dryCleaningServices) {
        val fromServices = dryCleaningServices.map { it.subcategory }.filter { it.isNotBlank() }
        (defaultSubcategories + customCategories + fromServices).distinct()
    }
    val subcategories = listOf("ALL") + subcategoryOptions

    val filteredServices = dryCleaningServices.filter { service ->
        val matchesSubcat = selectedSubcategory == "ALL" || service.subcategory.equals(selectedSubcategory, ignoreCase = true)
        val matchesSearch = searchQuery.isEmpty() || service.name.contains(searchQuery, ignoreCase = true) || service.description.contains(searchQuery, ignoreCase = true)
        matchesSubcat && matchesSearch
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp)
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        imageVector = Icons.Default.LocalLaundryService,
                        contentDescription = "Dry Cleaning",
                        tint = GoldGradientEnd,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Dry Cleaning & Valet Services",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                // Toggle Grid Mode
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = isEposGridMode,
                        onClick = { isEposGridMode = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("EPOS Register", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    SegmentedButton(
                        selected = !isEposGridMode,
                        onClick = { isEposGridMode = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Icon(Icons.Default.ViewList, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Detailed Cards", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Button(
                    onClick = { showAddServiceDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("add_dry_cleaning_service_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Service", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("ADD DRY CLEANING SERVICE", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Search & Subcategory Filters
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ElbeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search dry cleaning or valet service...",
                modifier = Modifier.weight(1f),
                testTag = "search_dry_cleaning_input"
            )

            SubcategoryDropdownSelector(
                subcategories = subcategories,
                selectedSubcategory = selectedSubcategory,
                onSubcategorySelected = { selectedSubcategory = it },
                onRenameSubcategoryRequest = { subCat ->
                    subcategoryToRename = subCat
                    renameInput = subCat
                },
                onAddNewSubcategoryRequest = {
                    showAddCategoryDialog = true
                }
            )
        }

        // Grid of Dry Cleaning Services
        if (filteredServices.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(LightCardBg)
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.LocalLaundryService, contentDescription = null, tint = TextGrayMuted, modifier = Modifier.size(48.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No Dry Cleaning Services Found", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                    Text("Try adjusting search or click 'ADD DRY CLEANING SERVICE'.", fontSize = 12.sp, color = TextDarkSecondary)
                }
            }
        } else if (isEposGridMode) {
            // EPOS TOUCH REGISTER PANEL (Pink / Mauve background matching touch register in image)
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFC48A96), // Dusty Rose / Mauve EPOS Terminal bezel background
                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFFA56976))
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5), // 5 columns as in the terminal photo
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredServices, key = { it.id }) { service ->
                        Surface(
                            onClick = { onAddServiceToCart(service) },
                            shape = RoundedCornerShape(4.dp),
                            color = Color(0xFFDCA7B1), // Mauve / Dusty Rose button color
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFB37582)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .height(72.dp)
                                .testTag("epos_dc_button_${service.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = service.name.uppercase(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF2C151B),
                                    lineHeight = 13.sp,
                                    modifier = Modifier.align(Alignment.Center)
                                )

                                Text(
                                    text = "£${service.price.toInt()}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF3D1C24),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .background(Color(0xFFE8C2C9), RoundedCornerShape(2.dp))
                                        .padding(horizontal = 3.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredServices, key = { it.id }) { service ->
                    DryCleaningCard(
                        service = service,
                        onAddToCart = { onAddServiceToCart(service) },
                        onEditPrice = {
                            editingService = service
                            editPriceInput = service.price.toString()
                        },
                        onDelete = { onDeleteServiceItem(service.id) }
                    )
                }
            }
        }
    }

    // Edit Price Dialog
    if (editingService != null) {
        val s = editingService!!
        AlertDialog(
            onDismissRequest = { editingService = null },
            title = { Text("Edit Price: ${s.name}", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter new service price (£):", fontSize = 12.sp, color = TextDarkSecondary)
                    OutlinedTextField(
                        value = editPriceInput,
                        onValueChange = { editPriceInput = it },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_dry_clean_price_input"),
                        singleLine = true,
                        leadingIcon = { Text("£", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp)) }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val newPrice = editPriceInput.toDoubleOrNull()
                        if (newPrice != null && newPrice >= 0.0) {
                            onUpdateServicePrice(s.id, newPrice)
                        }
                        editingService = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("save_dry_clean_price_button")
                ) {
                    Text("SAVE NEW PRICE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingService = null }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }

    // Add New Service Dialog
    if (showAddServiceDialog) {
        AlertDialog(
            onDismissRequest = { showAddServiceDialog = false },
            title = { Text("Add New Dry Cleaning Service", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newServiceName,
                        onValueChange = { newServiceName = it },
                        label = { Text("Service Title") },
                        placeholder = { Text("e.g. Tweed Overcoat Deep Clean") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = newServiceSubcategory,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Subcategory") },
                            trailingIcon = {
                                IconButton(onClick = { subcatDropdownExpanded = !subcatDropdownExpanded }) {
                                    Icon(
                                        imageVector = if (subcatDropdownExpanded) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown,
                                        contentDescription = "Select Subcategory"
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { subcatDropdownExpanded = true }
                                .testTag("dry_clean_subcategory_dropdown"),
                            singleLine = true
                        )

                        DropdownMenu(
                            expanded = subcatDropdownExpanded,
                            onDismissRequest = { subcatDropdownExpanded = false },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            subcategoryOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option) },
                                    onClick = {
                                        newServiceSubcategory = option
                                        subcatDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newServicePrice,
                            onValueChange = { newServicePrice = it },
                            label = { Text("Price (£)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = newServiceDays,
                            onValueChange = { newServiceDays = it },
                            label = { Text("Turnaround (Days)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = newServiceDesc,
                        onValueChange = { newServiceDesc = it },
                        label = { Text("Description & Care Instructions") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val price = newServicePrice.toDoubleOrNull() ?: 20.0
                        val days = newServiceDays.toIntOrNull() ?: 2
                        if (newServiceName.isNotBlank()) {
                            val newItem = ServiceItem(
                                id = "dc_${System.currentTimeMillis() % 100000}",
                                name = newServiceName.trim(),
                                category = "DRY_CLEANING",
                                subcategory = newServiceSubcategory.ifBlank { "Suits" },
                                price = price,
                                turnAroundDays = days,
                                description = newServiceDesc.ifBlank { "Eco-solvent dry clean and steam finish." }
                            )
                            onAddNewService(newItem)
                        }
                        showAddServiceDialog = false
                        newServiceName = ""
                        newServicePrice = ""
                        newServiceDesc = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("submit_new_dry_clean_service_button")
                ) {
                    Text("ADD SERVICE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddServiceDialog = false }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }

    if (subcategoryToRename != null) {
        AlertDialog(
            onDismissRequest = { subcategoryToRename = null },
            title = { Text("Rename Subcategory", fontWeight = FontWeight.Bold, color = TextDarkPrimary) },
            text = {
                Column {
                    Text("Enter new name for subcategory '${subcategoryToRename}':", fontSize = 13.sp, color = TextDarkSecondary)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = renameInput,
                        onValueChange = { renameInput = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("rename_subcategory_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val old = subcategoryToRename ?: ""
                        if (renameInput.isNotBlank() && renameInput != old) {
                            onRenameSubcategory(old, renameInput.trim())
                            if (selectedSubcategory.equals(old, ignoreCase = true)) {
                                selectedSubcategory = renameInput.trim()
                            }
                        }
                        subcategoryToRename = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("save_rename_subcategory_button")
                ) {
                    Text("SAVE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { subcategoryToRename = null }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }
}

@Composable
private fun DryCleaningCard(
    service: ServiceItem,
    onAddToCart: () -> Unit,
    onEditPrice: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dry_clean_card_${service.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = LightCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = StatusBlue.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = service.subcategory.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusBlue,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Schedule, contentDescription = null, tint = TextDarkSecondary, modifier = Modifier.size(12.dp))
                        Text("${service.turnAroundDays} Days", fontSize = 10.sp, color = TextDarkSecondary)
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(22.dp).testTag("delete_dry_clean_item_${service.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Service",
                                tint = StatusRed,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = service.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = service.description,
                    fontSize = 11.sp,
                    color = TextDarkSecondary,
                    minLines = 2,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Price & Actions Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Editable Price
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(LightContentBg)
                        .clickable { onEditPrice() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("edit_dry_clean_price_trigger_${service.id}")
                ) {
                    Text(
                        text = "£${String.format("%.2f", service.price)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit Price",
                        tint = GoldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Button(
                    onClick = onAddToCart,
                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("add_dry_clean_to_cart_${service.id}")
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADD TO VALET TICKET", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
