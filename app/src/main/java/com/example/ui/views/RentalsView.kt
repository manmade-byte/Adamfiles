package com.example.ui.views

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingOrder
import com.example.data.model.InventoryItem
import com.example.ui.components.AppImage
import com.example.ui.components.ElbeSearchBar
import com.example.ui.theme.*

@Composable
fun RentalsView(
    orders: List<BookingOrder> = emptyList(),
    inventoryList: List<InventoryItem> = emptyList(),
    onAddToCart: (InventoryItem, String) -> Unit = { _, _ -> },
    onOpenTypeSelectionModal: (InventoryItem) -> Unit = {},
    onUpdateOrderStatus: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onViewReceipt: (BookingOrder) -> Unit = {},
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    val context = LocalContext.current
    var activeSubTab by remember { mutableStateOf("COLLECTION") } // "COLLECTION" or "PIPELINE"
    var filterStatus by remember { mutableStateOf("ALL") } // "ALL", "ACTIVE", "OVERDUE", "RETURNED"
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubcategoryFilter by remember { mutableStateOf("ALL") }

    // Filter Suit Hire inventory items (the 22 Suit Hire products)
    val suitHireInventory = remember(inventoryList) {
        inventoryList.filter { item ->
            item.category.equals("Suit Hire", ignoreCase = true) ||
            item.tags.contains("suit hire", ignoreCase = true) ||
            item.tags.contains("rentals", ignoreCase = true) ||
            item.sku.startsWith("HIRE-", ignoreCase = true)
        }
    }

    // Subcategories for filter chips
    val subcategories = remember(suitHireInventory) {
        listOf("ALL") + suitHireInventory.map { it.subcategory }.filter { it.isNotBlank() }.distinct()
    }

    // Filtered Suit Hire items by search and subcategory
    val filteredSuitHireItems = remember(suitHireInventory, searchQuery, selectedSubcategoryFilter) {
        suitHireInventory.filter { item ->
            val matchesSearch = searchQuery.isBlank() ||
                    item.name.contains(searchQuery, ignoreCase = true) ||
                    item.sku.contains(searchQuery, ignoreCase = true) ||
                    item.color.contains(searchQuery, ignoreCase = true) ||
                    item.description.contains(searchQuery, ignoreCase = true) ||
                    item.subcategory.contains(searchQuery, ignoreCase = true)

            val matchesSubcategory = selectedSubcategoryFilter == "ALL" ||
                    item.subcategory.equals(selectedSubcategoryFilter, ignoreCase = true)

            matchesSearch && matchesSubcategory
        }
    }

    // Filter out purely purchased/retail orders from the Rentals pipeline
    val hireOnlyOrders = orders.filter { order ->
        val isPurchasedOrder = order.hireStatus.equals("Purchased", ignoreCase = true) ||
                order.orderType.equals("Purchased", ignoreCase = true) ||
                (order.itemsJson.contains("\"itemType\":\"Retail\"") && !order.itemsJson.contains("\"itemType\":\"Hire\""))
        !isPurchasedOrder
    }

    val activeHiredCount = hireOnlyOrders.count { !it.isReturned && !it.hireStatus.contains("Overdue", ignoreCase = true) }
    val overdueCount = hireOnlyOrders.count { it.hireStatus.contains("Overdue", ignoreCase = true) }
    val returnedCount = hireOnlyOrders.count { it.isReturned }
    val totalVolume = hireOnlyOrders.size

    val filteredOrders = hireOnlyOrders.filter { order ->
        when (filterStatus) {
            "ACTIVE" -> !order.isReturned && !order.hireStatus.contains("Overdue", ignoreCase = true)
            "OVERDUE" -> order.hireStatus.contains("Overdue", ignoreCase = true)
            "RETURNED" -> order.isReturned
            else -> true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "ELBE SUIT HIRE & FORMAL RENTALS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    letterSpacing = 1.sp
                )
                Text(
                    text = if (activeSubTab == "COLLECTION") "Suit Hire Collection (${suitHireInventory.size} Suits)" else "Suit Hire Pipeline & Returns",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary
                )
            }

            // Sub-Tab Switcher: "COLLECTION" vs "PIPELINE"
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE8E8E8))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                RentalTabButton(
                    title = "Suit Hire Collection (${suitHireInventory.size})",
                    icon = Icons.Default.Checkroom,
                    isSelected = activeSubTab == "COLLECTION",
                    onClick = { activeSubTab = "COLLECTION" }
                )
                RentalTabButton(
                    title = "Hire Orders & Pipeline ($totalVolume)",
                    icon = Icons.Default.ReceiptLong,
                    isSelected = activeSubTab == "PIPELINE",
                    onClick = { activeSubTab = "PIPELINE" }
                )
            }
        }

        if (activeSubTab == "COLLECTION") {
            // ==========================================
            // SUB-TAB 1: SUIT HIRE COLLECTION (22 Suits)
            // ==========================================

            // Filter & Search Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Search Field - using ElbeSearchBar to ensure no letters are cut off
                ElbeSearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = "Search by name, style, color, SKU (e.g. Appleton, Morning, Tweed, Flannel)...",
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "rentals_search_bar"
                )
            }

            // Subcategory Filter Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                subcategories.forEach { subcat ->
                    val isSelected = selectedSubcategoryFilter == subcat
                    val label = if (subcat == "ALL") "All Suit Hire (${suitHireInventory.size})" else subcat
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) DarkHeaderBg else LightCardBg)
                            .border(1.dp, if (isSelected) GoldPrimary else LightCardBorder, RoundedCornerShape(6.dp))
                            .clickable { selectedSubcategoryFilter = subcat }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) TextWhite else TextDarkPrimary
                        )
                    }
                }
            }

            // Grid of Suit Hire Items
            if (filteredSuitHireItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = TextGrayMuted, modifier = Modifier.size(48.dp))
                        Text("No suit hire products matched your search.", fontSize = 14.sp, color = TextDarkSecondary)
                        OutlinedButton(onClick = { searchQuery = ""; selectedSubcategoryFilter = "ALL" }) {
                            Text("Reset Filters")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 250.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(filteredSuitHireItems, key = { it.id }) { item ->
                        SuitHireItemCard(
                            item = item,
                            onHireNow = {
                                onAddToCart(item, "Hire")
                                Toast.makeText(context, "Added ${item.name} to Hire Docket (£${String.format(java.util.Locale.UK, "%.2f", item.hirePrice)})", Toast.LENGTH_SHORT).show()
                            },
                            onSelectSize = {
                                onOpenTypeSelectionModal(item)
                            }
                        )
                    }
                }
            }
        } else {
            // ==========================================
            // SUB-TAB 2: HIRE ORDERS & PIPELINE
            // ==========================================

            // Dashboard Metric Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "ACTIVE HIRED SUITS",
                    value = "$activeHiredCount Orders",
                    subtitle = "Currently out with customers",
                    icon = Icons.Default.CheckCircle,
                    accentColor = StatusGreen,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "OVERDUE RETURNS",
                    value = "$overdueCount Orders",
                    subtitle = "Action & late fees required",
                    icon = Icons.Default.Warning,
                    accentColor = StatusRed,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "RETURNED & CLEANED",
                    value = "$returnedCount Suits",
                    subtitle = "Back in inventory stock",
                    icon = Icons.Default.AssignmentTurnedIn,
                    accentColor = GoldPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "TOTAL PIPELINE",
                    value = "$totalVolume Total",
                    subtitle = "Real-time sync active",
                    icon = Icons.Default.Sync,
                    accentColor = DarkHeaderBg,
                    modifier = Modifier.weight(1f)
                )
            }

            // Filter Pills for Orders
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                val pills = listOf(
                    "ALL" to "All Rental Orders ($totalVolume)",
                    "ACTIVE" to "Active Hired ($activeHiredCount)",
                    "OVERDUE" to "Overdue Returns ($overdueCount)",
                    "RETURNED" to "Returned & Closed ($returnedCount)"
                )

                pills.forEach { (code, label) ->
                    val isSel = filterStatus == code
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) DarkHeaderBg else LightCardBg)
                            .border(1.dp, if (isSel) GoldPrimary else LightCardBorder, RoundedCornerShape(6.dp))
                            .clickable { filterStatus = code }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSel) TextWhite else TextDarkPrimary
                        )
                    }
                }
            }

            // Orders Table List
            if (filteredOrders.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = TextGrayMuted, modifier = Modifier.size(48.dp))
                        Text("No orders found for the selected status.", fontSize = 14.sp, color = TextDarkSecondary)
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    items(filteredOrders, key = { it.id }) { order ->
                        Card(
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                            colors = CardDefaults.cardColors(containerColor = LightCardBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = order.id,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDarkPrimary
                                        )

                                        val statusBg = if (order.isReturned) StatusGreen else if (order.hireStatus.contains("Overdue", ignoreCase = true)) StatusRed else GoldPrimary
                                        val statusFg = if (order.isReturned || order.hireStatus.contains("Overdue", ignoreCase = true)) Color.White else GoldOnPrimary

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(statusBg)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = if (order.isReturned) "RETURNED" else order.hireStatus.uppercase(),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = statusFg
                                            )
                                        }

                                        if (order.isPickedUp || order.pickupStatus.contains("Picked", ignoreCase = true)) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(StatusGreen)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "PICKED UP ✓",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(DarkHeaderBg)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "PENDING PICKUP",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldPrimary
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Total Hire: £${order.totalCost.toInt()}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDarkPrimary
                                    )
                                }

                                HorizontalDivider(color = LightCardBorder, thickness = 1.dp)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text("CUSTOMER & OCCASION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                                        Text(order.customerName, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                                        Text("${order.customerPhone} • ${order.eventName}", fontSize = 11.sp, color = TextDarkSecondary)
                                    }

                                    Column {
                                        Text("SCHEDULED DATES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                                        Text("Pickup: ${order.pickupDate}", fontSize = 11.sp, color = TextDarkPrimary)
                                        Text("Return: ${order.returnDate}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (order.hireStatus.contains("Overdue", ignoreCase = true)) StatusRed else TextDarkPrimary)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = { onViewReceipt(order) },
                                        colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = GoldPrimary),
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) {
                                        Icon(Icons.Default.Receipt, contentDescription = "A2 Docket", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("View A2 Hire Docket", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }

                                    if (!order.isReturned) {
                                        if (!isCashier) {
                                            Button(
                                                onClick = { onUpdateOrderStatus(order.id, true, "Returned & Cleaned") },
                                                colors = ButtonDefaults.buttonColors(containerColor = StatusGreen, contentColor = Color.White),
                                                shape = RoundedCornerShape(6.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Mark Returned", modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Mark Garments Returned", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Surface(
                                                color = GoldPrimary.copy(alpha = 0.15f),
                                                shape = RoundedCornerShape(6.dp),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                                            ) {
                                                Text(
                                                    text = "Active Hired (Locked)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldPrimary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
    }
}

@Composable
private fun RentalTabButton(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) DarkHeaderBg else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) GoldPrimary else TextDarkSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) TextWhite else TextDarkPrimary
            )
        }
    }
}

@Composable
private fun SuitHireItemCard(
    item: InventoryItem,
    onHireNow: () -> Unit,
    onSelectSize: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
        colors = CardDefaults.cardColors(containerColor = LightCardBg),
        modifier = modifier
            .fillMaxWidth()
            .testTag("suit_hire_card_${item.sku.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Suit Image & Badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                AppImage(
                    imagePathOrRes = item.customImageUri ?: item.imageResName,
                    contentDescription = item.name,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(6.dp)),
                    contentScale = ContentScale.Crop
                )

                // Subcategory Pill (Top Left)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(DarkHeaderBg.copy(alpha = 0.92f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.subcategory,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                }

                // SKU Badge (Top Right)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.sku,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
            }

            // Title
            Text(
                text = item.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDarkPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp,
                modifier = Modifier.heightIn(min = 32.dp)
            )

            // Color & Sizes Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Color: ${item.color.ifBlank { "Classic" }}",
                    fontSize = 10.sp,
                    color = TextDarkSecondary
                )
                Text(
                    text = "Sizes: 36R–46R",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextDarkSecondary
                )
            }

            // Real-Time Stock Status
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
                    fontWeight = FontWeight.Bold,
                    color = stockColor
                )
                Text(
                    text = "Boutique Rental",
                    fontSize = 9.sp,
                    color = TextDarkSecondary
                )
            }

            // Price Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "HIRE PRICE",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkSecondary,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "£${String.format(java.util.Locale.UK, "%.2f", item.hirePrice)}",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = GoldPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "RETAIL VAL",
                        fontSize = 8.sp,
                        color = TextDarkSecondary
                    )
                    Text(
                        text = "£${String.format(java.util.Locale.UK, "%.2f", item.retailPrice)}",
                        fontSize = 11.sp,
                        color = TextDarkSecondary
                    )
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Secondary: Select Size / Details
                OutlinedButton(
                    onClick = onSelectSize,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.weight(1f).height(32.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = TextDarkPrimary)
                ) {
                    Text("Sizes", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }

                // Primary: Direct Hire / Add to Cart
                Button(
                    onClick = onHireNow,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.weight(1.5f).height(32.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Hire Suit", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
