package com.example.ui.views

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CategoryItem
import com.example.data.model.InventoryItem
import com.example.ui.components.AppImage
import com.example.ui.components.ElbeSearchBar
import com.example.ui.theme.*

@Composable
fun RetailSalesView(
    inventoryList: List<InventoryItem>,
    categoriesList: List<CategoryItem> = emptyList(),
    onAddToCart: (InventoryItem, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") }
    var detailItem by remember { mutableStateOf<InventoryItem?>(null) }

    val activeCategories = if (categoriesList.isNotEmpty()) {
        categoriesList.map { it.name }.distinct()
    } else {
        inventoryList.map { it.category }.distinct()
    }

    val filteredItems = inventoryList.filter { item ->
        val matchesSearch = item.name.contains(searchQuery, ignoreCase = true) ||
                item.sku.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true) ||
                item.subcategory.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true) ||
                item.tags.contains(searchQuery, ignoreCase = true)

        val matchesFilter = when (selectedFilter) {
            "ALL" -> true
            "BEST_SELLER" -> item.isBestSeller
            "MOST_HIRED" -> item.isMostHired
            else -> item.category.equals(selectedFilter, ignoreCase = true) ||
                    item.subcategory.contains(selectedFilter, ignoreCase = true) ||
                    (selectedFilter.equals("Suits", ignoreCase = true) && item.category.contains("Suit", ignoreCase = true) && !item.category.equals("Shoes", ignoreCase = true) && !item.category.equals("Accessories", ignoreCase = true) && !item.category.equals("Shirts", ignoreCase = true)) ||
                    (selectedFilter.equals("Shoes", ignoreCase = true) && (item.category.equals("Shoes", ignoreCase = true) || item.category.contains("Shoe", ignoreCase = true))) ||
                    (selectedFilter.equals("Accessories", ignoreCase = true) && (item.isAccessory || item.category.equals("Accessories", ignoreCase = true) || item.category.contains("Accessory", ignoreCase = true))) ||
                    (selectedFilter.equals("Shirts", ignoreCase = true) && (item.category.equals("Shirts", ignoreCase = true) || item.subcategory.contains("Shirt", ignoreCase = true) || item.tags.contains("shirt", ignoreCase = true)))
        }

        matchesSearch && matchesFilter
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Retail Header
        Column {
            Text(
                text = "ELBE MENSWEAR • RETAIL CATALOG",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = GoldPrimary,
                letterSpacing = 1.sp
            )
            Text(
                text = "Retail Sales & Garment Catalog",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextDarkPrimary
            )
        }

        // Contextual Integrated Search Bar - using ElbeSearchBar to ensure no letters are cut off
        ElbeSearchBar(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search retail catalog by product name, style, SKU, or tag (e.g. tweed, lacuzzo)...",
            modifier = Modifier.fillMaxWidth(),
            testTag = "retail_search_bar"
        )

        // Filter Chips / Highlights with "Accessories" placed directly beside "Shoes"
        val filterOptions = remember(activeCategories) {
            val baseOrder = listOf(
                "ALL" to "All Products",
                "Suits" to "Suits",
                "Tuxedos" to "Tuxedos",
                "Shirts" to "Shirts",
                "Shoes" to "Shoes",
                "Accessories" to "Accessories"
            )
            val baseKeys = baseOrder.map { it.first.lowercase() }.toSet()
            val extraCategories = activeCategories
                .filterNot { cat -> baseKeys.contains(cat.lowercase()) }
                .map { it to it }

            val highlights = listOf(
                "BEST_SELLER" to "Best Sellers",
                "MOST_HIRED" to "Most Hired Suits"
            )

            baseOrder + extraCategories + highlights
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        ) {
            filterOptions.forEach { (code, label) ->
                val isSel = selectedFilter == code
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (isSel) DarkHeaderBg else LightCardBg)
                        .border(1.dp, if (isSel) GoldPrimary else LightCardBorder, RoundedCornerShape(6.dp))
                        .clickable { selectedFilter = code }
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

        // Direct Browsable Product Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filteredItems) { item ->
                Card(
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { detailItem = item }
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().height(125.dp)) {
                            AppImage(
                                imagePathOrRes = item.customImageUri ?: item.imageResName,
                                contentDescription = item.name,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp)),
                                contentScale = ContentScale.Crop
                            )

                            // Badges for Best Seller & Most Hired (Top-Left)
                            Column(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (item.isBestSeller) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(GoldPrimary)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Star, contentDescription = null, tint = GoldOnPrimary, modifier = Modifier.size(10.dp))
                                            Spacer(modifier = Modifier.width(2.dp))
                                            Text("BEST SELLER", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = GoldOnPrimary)
                                        }
                                    }
                                }
                                if (item.isMostHired) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(DarkHeaderBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text("MOST HIRED", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    }
                                }
                            }

                            // Sale Badge (Top-Right)
                            if (item.isOnSale || item.originalPrice > item.retailPrice) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(6.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE53935))
                                        .padding(horizontal = 7.dp, vertical = 2.5.dp)
                                ) {
                                    Text(
                                        text = "Sale",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        Text(
                            text = item.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary,
                            maxLines = 2,
                            lineHeight = 17.sp
                        )

                        Text(
                            text = "SKU: ${item.sku} • Stock: ${item.stockLevel} units",
                            fontSize = 10.sp,
                            color = TextDarkSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = if (item.isOnSale) "Sale Price" else "Retail Price",
                                    fontSize = 9.sp,
                                    color = TextDarkSecondary
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val currentPriceStr = if (item.retailPrice % 1.0 == 0.0) "£${item.retailPrice.toInt()}" else String.format(java.util.Locale.UK, "£%.2f", item.retailPrice)
                                    Text(
                                        text = currentPriceStr,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.isOnSale) Color(0xFFD32F2F) else TextDarkPrimary
                                    )
                                    if (item.isOnSale && item.originalPrice > item.retailPrice) {
                                        val origPriceStr = if (item.originalPrice % 1.0 == 0.0) "£${item.originalPrice.toInt()}" else String.format(java.util.Locale.UK, "£%.2f", item.originalPrice)
                                        Text(
                                            text = origPriceStr,
                                            fontSize = 11.sp,
                                            color = TextDarkSecondary,
                                            textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { onAddToCart(item, "40R") },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add to Sale", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Product Details Modal Dialog
        detailItem?.let { product ->
            AlertDialog(
                onDismissRequest = { detailItem = null },
                containerColor = DarkHeaderBg,
                shape = RoundedCornerShape(12.dp),
                title = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRODUCT DETAILS",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            letterSpacing = 1.sp
                        )
                        IconButton(onClick = { detailItem = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextGrayMuted)
                        }
                    }
                },
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.White)
                        ) {
                            AppImage(
                                imagePathOrRes = product.customImageUri ?: product.imageResName,
                                contentDescription = product.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                            if (product.isOnSale || product.originalPrice > product.retailPrice) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFFE53935))
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text("Sale", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }

                        Text(
                            text = product.name,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        // Pricing Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val priceStr = if (product.retailPrice % 1.0 == 0.0) "£${product.retailPrice.toInt()}" else String.format(java.util.Locale.UK, "£%.2f", product.retailPrice)
                            Text(
                                text = priceStr,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            if (product.isOnSale && product.originalPrice > product.retailPrice) {
                                val origStr = if (product.originalPrice % 1.0 == 0.0) "£${product.originalPrice.toInt()}" else String.format(java.util.Locale.UK, "£%.2f", product.originalPrice)
                                Text(
                                    text = origStr,
                                    fontSize = 14.sp,
                                    color = TextGrayMuted,
                                    textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                                )
                                Surface(
                                    color = Color(0xFFE53935).copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "SAVE £${String.format(java.util.Locale.UK, "%.2f", product.originalPrice - product.retailPrice)}",
                                        color = Color(0xFFFF8A80),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Product Description
                        if (product.description.isNotBlank()) {
                            Surface(
                                color = Color(0xFF1E293B),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("DESCRIPTION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text(product.description, fontSize = 12.sp, color = Color(0xFFCBD5E1), lineHeight = 16.sp)
                                }
                            }
                        }

                        // Specification Details
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CATEGORY", fontSize = 9.sp, color = TextGrayMuted)
                                Text("${product.category} • ${product.subcategory}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("SKU CODE", fontSize = 9.sp, color = TextGrayMuted)
                                Text(product.sku, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SIZES AVAILABLE", fontSize = 9.sp, color = TextGrayMuted)
                                Text(product.availableSizes, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("STOCK LEVEL", fontSize = 9.sp, color = TextGrayMuted)
                                Text("${product.stockLevel} units in boutique", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = StatusGreen)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = detailItem
                            detailItem = null
                            if (target != null) {
                                onAddToCart(target, "15.5")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add to Sale", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    OutlinedButton(
                        onClick = { detailItem = null },
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextGrayMuted)
                    ) {
                        Text("Close", fontSize = 12.sp)
                    }
                }
            )
        }
    }
}
