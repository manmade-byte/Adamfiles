package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.InventoryItem
import com.example.ui.theme.*

data class CategoryCardData(
    val name: String,
    val imageRes: Int
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainInventoryView(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    selectedSubcategory: String,
    onSelectSubcategory: (String) -> Unit,
    inventoryItems: List<InventoryItem>,
    onAddToCart: (InventoryItem, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var isCategoryDropdownExpanded by remember { mutableStateOf(false) }

    val categories = listOf(
        CategoryCardData("Rental Suits", R.drawable.img_suit_ink_blue_1785379104461),
        CategoryCardData("Morning Suits", R.drawable.img_suit_navy_morning_1785379130946),
        CategoryCardData("Tuxedos", R.drawable.img_tuxedo_black_1785379117518),
        CategoryCardData("Lounge Suits", R.drawable.img_suit_ink_blue_1785379104461),
        CategoryCardData("Prom Hire", R.drawable.img_tuxedo_black_1785379117518),
        CategoryCardData("Royal Ascot", R.drawable.img_suit_navy_morning_1785379130946)
    )

    val subcategories = listOf(
        CategoryCardData("Jackets", R.drawable.img_suit_navy_morning_1785379130946),
        CategoryCardData("Trousers", R.drawable.img_suit_ink_blue_1785379104461),
        CategoryCardData("Waistcoats", R.drawable.img_suit_navy_morning_1785379130946),
        CategoryCardData("Shirts", R.drawable.img_shirt_elbe_white_muscle_fit),
        CategoryCardData("Shoes", R.drawable.img_shoes_sergio_duletti_rudy),
        CategoryCardData("Accessories", R.drawable.img_accessories_set_1785379147263)
    )

    val featuredPackages = inventoryItems.filter { it.isFeaturedPackage }
    val accessories = inventoryItems.filter { it.isAccessory }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Header Row: AVAILABLE STOCK | NEW EVENT + Gemini AI Assistant Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "AVAILABLE STOCK",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                    Text(
                        text = " | ",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Light,
                        color = TextDarkSecondary
                    )
                    Text(
                        text = "NEW EVENT",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextDarkSecondary
                    )
                }
            }
        }

        // 2. Search & Dropdown Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Search Field - using ElbeSearchBar to ensure no letters are cut off
                ElbeSearchBar(
                    query = searchQuery,
                    onQueryChange = onSearchQueryChange,
                    placeholder = "Search stock by name, event type, or SKU",
                    modifier = Modifier.weight(1f),
                    testTag = "search_stock_field"
                )

                // Dropdown Category Filter
                Box {
                    Row(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(LightCardBg)
                            .border(1.dp, LightCardBorder, RoundedCornerShape(8.dp))
                            .clickable { isCategoryDropdownExpanded = true }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = selectedCategory,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDarkPrimary
                        )
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Category Dropdown",
                            tint = TextDarkSecondary
                        )
                    }

                    DropdownMenu(
                        expanded = isCategoryDropdownExpanded,
                        onDismissRequest = { isCategoryDropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Categories") },
                            onClick = {
                                onSelectCategory("All Categories")
                                isCategoryDropdownExpanded = false
                            }
                        )
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.name) },
                                onClick = {
                                    onSelectCategory(cat.name)
                                    isCategoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. CATEGORIES Header & Horizontal Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CATEGORIES",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary,
                    letterSpacing = 1.sp
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(categories) { cat ->
                        val isSelected = cat.name == selectedCategory
                        val borderClr = if (isSelected) SelectedCategoryBorder else LightCardBorder
                        val bgClr = if (isSelected) SelectedCategoryBg else LightCardBg

                        Card(
                            modifier = Modifier
                                .width(120.dp)
                                .height(85.dp)
                                .clickable { onSelectCategory(cat.name) },
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, borderClr),
                            colors = CardDefaults.cardColors(containerColor = bgClr)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Image(
                                    painter = painterResource(id = cat.imageRes),
                                    contentDescription = cat.name,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = cat.name,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = TextDarkPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. RENTALS BY PIECE Header & Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "RENTALS BY PIECE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary,
                    letterSpacing = 1.sp
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(subcategories) { sub ->
                        val isSelected = sub.name == selectedSubcategory
                        val borderClr = if (isSelected) SelectedCategoryBorder else LightCardBorder
                        val bgClr = if (isSelected) SelectedCategoryBg else LightCardBg

                        Card(
                            modifier = Modifier
                                .width(105.dp)
                                .height(80.dp)
                                .clickable { onSelectSubcategory(sub.name) },
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, borderClr),
                            colors = CardDefaults.cardColors(containerColor = bgClr)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Image(
                                    painter = painterResource(id = sub.imageRes),
                                    contentDescription = sub.name,
                                    modifier = Modifier
                                        .height(44.dp)
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Text(
                                    text = sub.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextDarkPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. FEATURED HIRE PACKAGES Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "FEATURED HIRE PACKAGES",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary,
                    letterSpacing = 1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    featuredPackages.forEach { pkg ->
                        FeaturedPackageCard(
                            item = pkg,
                            onAddToCart = onAddToCart,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 6. ACCESSORIES Section
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "ACCESSORIES",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary,
                    letterSpacing = 1.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    accessories.forEach { acc ->
                        AccessoryCard(
                            item = acc,
                            onAddToCart = onAddToCart,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeaturedPackageCard(
    item: InventoryItem,
    onAddToCart: (InventoryItem, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSize by remember { mutableStateOf("40R") }
    val sizes = item.availableSizes.split(",").map { it.trim() }

    val imageResId = when (item.id) {
        "pkg_1" -> R.drawable.img_suit_ink_blue_1785379104461
        "pkg_2" -> R.drawable.img_tuxedo_black_1785379117518
        "pkg_3" -> R.drawable.img_suit_navy_morning_1785379130946
        else -> R.drawable.img_suit_ink_blue_1785379104461
    }

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
        colors = CardDefaults.cardColors(containerColor = LightCardBg)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = imageResId),
                contentDescription = item.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop
            )

            Column {
                Text(
                    text = item.name,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary
                )
                Text(
                    text = "Hire £${item.hirePrice.toInt()}/event",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextDarkSecondary
                )
            }

            // Size buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                sizes.forEach { size ->
                    val isSel = size == selectedSize
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isSel) DarkHeaderBg else LightContentBg)
                            .border(1.dp, if (isSel) DarkHeaderBg else LightCardBorder, RoundedCornerShape(4.dp))
                            .clickable { selectedSize = size }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = size,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isSel) TextWhite else TextDarkPrimary
                        )
                    }
                }
            }

            // Select item button inside black rectangle
            Button(
                onClick = { onAddToCart(item, selectedSize) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .testTag("add_to_booking_${item.id}"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkHeaderBg,
                    contentColor = TextWhite
                ),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Select",
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Select",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun AccessoryCard(
    item: InventoryItem,
    onAddToCart: (InventoryItem, String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
        colors = CardDefaults.cardColors(containerColor = LightCardBg)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_accessories_set_1785379147263),
                contentDescription = item.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp)
                    .clip(RoundedCornerShape(6.dp)),
                contentScale = ContentScale.Crop
            )

            Text(
                text = item.name,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = TextDarkPrimary
            )
            Text(
                text = "Hire £${item.hirePrice.toInt()}/event",
                fontSize = 11.sp,
                color = TextDarkSecondary
            )

            Button(
                onClick = { onAddToCart(item, "One Size") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkHeaderBg,
                    contentColor = TextWhite
                ),
                shape = RoundedCornerShape(4.dp),
                contentPadding = PaddingValues(vertical = 0.dp)
            ) {
                Text(
                    text = "Select",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
