package com.example.ui.dialogs

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.InventoryItem
import com.example.data.model.getEffectiveColor
import com.example.ui.components.AppImage
import com.example.ui.components.SuitColorBadge
import com.example.ui.components.getSuitColorSwatch
import com.example.ui.theme.*

/**
 * Determines if a product is an Accessory (e.g. ties, cufflinks, pocket squares, belts, wallets, bags, braces, hats).
 * Garment measurements must NEVER be shown for accessories.
 */
fun isAccessoryProduct(item: InventoryItem): Boolean {
    if (item.isAccessory) return true
    if (item.id.startsWith("acc_", ignoreCase = true)) return true

    val cat = item.category.lowercase().trim()
    val sub = item.subcategory.lowercase().trim()
    val name = item.name.lowercase().trim()
    val tags = item.tags.lowercase().trim()

    if (cat.contains("accessor") || cat == "accessories") return true
    if (tags.split(",").any { it.trim().equals("accessory", ignoreCase = true) }) return true

    val accessorySubcats = listOf(
        "bow ties", "ties & pocket squares", "cufflinks & tie clips", "wallets",
        "belts", "top hats", "caps", "gloves", "armbands", "braces", "bags",
        "harris tweed bags", "premium leather bags", "cufflinks", "ties",
        "pocket squares", "accessories", "hats"
    )
    if (accessorySubcats.any { sub.contains(it) || it.contains(sub) }) {
        return true
    }

    val isSuitOrTux = cat.contains("suit") || cat.contains("tuxedo") ||
            sub.contains("suit") || sub.contains("tuxedo") ||
            name.contains("suit") || name.contains("tuxedo")
    if (!isSuitOrTux) {
        val accessoryKeywords = listOf(
            "tie", "cufflink", "pocket square", "belt", "braces", "wallet",
            "backpack", "handkerchief", "card holder", "flat cap", "top hat",
            "armband", "scarf", "umbrella", "cummerbund"
        )
        if (accessoryKeywords.any { name.contains(it) }) {
            return true
        }
    }

    return false
}

/**
 * Checks whether the product is strictly footwear (Shoes, Boots, Loafers, Trainers, Oxfords, etc.).
 */
fun isShoesProduct(item: InventoryItem): Boolean {
    val cat = item.category.lowercase().trim()
    val sub = item.subcategory.lowercase().trim()
    val name = item.name.lowercase().trim()
    val tags = item.tags.lowercase().trim()
    val combined = "$cat $sub $name $tags"
    val isSuitOrTux = combined.contains("suit") || combined.contains("tuxedo")
    val hasShoeKeyword = combined.contains("shoe") || combined.contains("boot") ||
            combined.contains("loafer") || combined.contains("trainer") ||
            combined.contains("oxford") || combined.contains("derby") ||
            combined.contains("footwear") || combined.contains("brogue")
    return hasShoeKeyword && !isSuitOrTux
}

/**
 * Form logic: Garment measurements are hidden by default unless the selected product
 * is a Suit, Tuxedo, Hire item, or Shoes.
 * Crucially, measurements never show when an Accessory product is selected.
 */
fun shouldShowGarmentMeasurements(item: InventoryItem, selectedType: String): Boolean {
    // CRITICAL: Ensure measurements never show when an Accessory product is selected
    if (isAccessoryProduct(item)) {
        return false
    }

    val cat = item.category.lowercase().trim()
    val sub = item.subcategory.lowercase().trim()
    val name = item.name.lowercase().trim()
    val tags = item.tags.lowercase().trim()
    val combined = "$cat $sub $name $tags"

    // 1. Suit
    val isSuit = combined.contains("suit")

    // 2. Tuxedo
    val isTuxedo = combined.contains("tuxedo") || combined.contains("black tie") ||
            combined.contains("dinner")

    // 3. Hire item (either order category is Hire OR catalog product is for Hire/Rental)
    val isHireItem = selectedType.equals("Hire", ignoreCase = true) ||
            combined.contains("hire") || combined.contains("rental")

    // 4. Shoes
    val isShoes = combined.contains("shoe") || combined.contains("boot") ||
            combined.contains("loafer") || combined.contains("trainer") ||
            combined.contains("oxford") || combined.contains("derby") ||
            combined.contains("footwear") || combined.contains("brogue")

    return isSuit || isTuxedo || isHireItem || isShoes
}

@Composable
fun ItemTypeSelectionModal(
    item: InventoryItem,
    onDismiss: () -> Unit,
    onConfirmAddToCart: (item: InventoryItem, selectedType: String, selectedSize: String, price: Double) -> Unit
) {
    val isAccessory = remember(item) { isAccessoryProduct(item) }
    val isShoesOnly = remember(item) { isShoesProduct(item) }
    var selectedType by remember(item) { mutableStateOf(if (isAccessory || item.hirePrice <= 0.0) "Retail" else "Hire") } // "Retail", "Hire", or "Tailor Made"
    val showMeasurements = remember(item, selectedType) { shouldShowGarmentMeasurements(item, selectedType) }

    var tailorDepositType by remember { mutableStateOf("50_DEPOSIT") } // "50_DEPOSIT" or "FULL_PAYMENT"
    var alterationNotes by remember { mutableStateOf("Chest 40R, Sleeve -1 in, Trousers hemmed 32L, Waist taken in") }
    
    // Garment Size Dropdown Options & States
    val chestOptions = remember { listOf("36R", "38R", "40R", "42R", "44R", "46R", "48R", "N/A") }
    val waistOptions = remember { listOf("28R", "30R", "32R", "34R", "36R", "38R", "40R", "N/A") }
    val sleeveOptions = remember { listOf("31", "32", "33", "34", "35", "36", "N/A") }
    val legOptions = remember { listOf("30S", "31R", "32R", "33L", "34L", "N/A") }
    val collarOptions = remember { listOf("14.5", "15.0", "15.5", "16.0", "16.5", "17.0", "N/A") }
    val shoeOptions = remember { listOf("7", "8", "9", "10", "11", "12", "N/A") }

    var selectedChest by remember { mutableStateOf("40R") }
    var selectedWaist by remember { mutableStateOf("34R") }
    var selectedSleeve by remember { mutableStateOf("33") }
    var selectedLeg by remember { mutableStateOf("32R") }
    var selectedCollar by remember { mutableStateOf("15.5") }
    var selectedShoe by remember { mutableStateOf("10") }

    val colorOptions = remember { listOf("Black", "Navy", "Royal Blue", "Ink Blue", "Airforce Blue", "Anthracite", "Charcoal", "Grey", "Beige", "Tan", "Burgundy", "Green", "Teal", "White") }
    var selectedColor by remember(item) { mutableStateOf(item.getEffectiveColor().ifBlank { "Navy" }) }
    var colorDropdownExpanded by remember { mutableStateOf(false) }

    // Parse available sizes or provide standard defaults
    val sizesList = remember(item) {
        val parsed = item.availableSizes.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (parsed.isNotEmpty()) parsed else if (isAccessory) listOf("One Size") else listOf("38R", "40R", "42R", "44R")
    }
    var selectedSize by remember(item) { mutableStateOf(sizesList.firstOrNull() ?: if (isAccessory) "One Size" else "40R") }

    val fullTailorPrice = if (item.retailPrice > 0) item.retailPrice else 450.00
    val currentPrice = when (selectedType) {
        "Retail" -> item.retailPrice
        "Tailor Made" -> if (tailorDepositType == "50_DEPOSIT") (fullTailorPrice * 0.5) else fullTailorPrice
        else -> item.hirePrice
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkRightPaneBg,
        title = {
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
                        imageVector = Icons.Default.Style,
                        contentDescription = "Item Type",
                        tint = GoldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "ITEM TYPE SELECTION",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite,
                        letterSpacing = 1.sp
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(24.dp).testTag("close_item_type_modal")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextGrayMuted)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Item Header Preview Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkHeaderBg)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AppImage(
                        imagePathOrRes = item.customImageUri ?: item.imageResName,
                        contentDescription = item.name,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.name,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(
                            text = "${item.category} • SKU: ${item.sku}",
                            fontSize = 11.sp,
                            color = TextGrayMuted
                        )
                        Text(
                            text = "Stock Level: ${item.stockLevel} units available",
                            fontSize = 10.sp,
                            color = StatusGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (item.description.isNotBlank()) {
                    Surface(
                        color = DarkHeaderBg,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("DESCRIPTION & SPECIFICATION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                if (item.isOnSale) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(Color(0xFFE53935))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text("SALE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                            Text(text = item.description, fontSize = 11.sp, color = Color(0xFFCBD5E1), lineHeight = 15.sp)
                            if (item.isOnSale && item.originalPrice > item.retailPrice) {
                                Text(
                                    text = "Special Offer: £${String.format(java.util.Locale.UK, "%.2f", item.retailPrice)} (Was £${String.format(java.util.Locale.UK, "%.2f", item.originalPrice)} - Save £${String.format(java.util.Locale.UK, "%.2f", item.originalPrice - item.retailPrice)})",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldPrimary
                                )
                            }
                        }
                    }
                }

                // Choose Order Category: Retail, Hire, or Tailor Made Suit
                Text(
                    text = "SELECT ORDER CATEGORY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    letterSpacing = 0.5.sp
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Retail Option Card
                    val isRetail = selectedType == "Retail"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isRetail) DarkRightPaneCard else DarkHeaderBg)
                            .border(
                                width = if (isRetail) 2.dp else 1.dp,
                                color = if (isRetail) StatusGreen else TextGrayMuted,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedType = "Retail" }
                            .padding(10.dp)
                            .testTag("select_type_retail")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingBag,
                                    contentDescription = "Retail",
                                    tint = if (isRetail) StatusGreen else TextGrayMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                if (isRetail) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = StatusGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "RETAIL SALE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "Outright buy",
                                fontSize = 9.sp,
                                color = TextGrayMuted
                            )
                            Text(
                                text = "£${String.format("%.2f", item.retailPrice)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = StatusGreen
                            )
                        }
                    }

                    // Hire / Rental Option Card
                    val isHire = selectedType == "Hire"
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isHire) DarkRightPaneCard else DarkHeaderBg)
                            .border(
                                width = if (isHire) 2.dp else 1.dp,
                                color = if (isHire) GoldPrimary else TextGrayMuted,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedType = "Hire" }
                            .padding(10.dp)
                            .testTag("select_type_hire")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Style,
                                    contentDescription = "Hire",
                                    tint = if (isHire) GoldPrimary else TextGrayMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                                if (isHire) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Selected",
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                            Text(
                                text = "EVENT HIRE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            Text(
                                text = "Rental hire",
                                fontSize = 9.sp,
                                color = TextGrayMuted
                            )
                            Text(
                                text = "£${String.format("%.2f", item.hirePrice)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                        }
                    }

                    // Tailor Made Suit Option Card (Available for suits/garments, not accessories)
                    if (!isAccessory) {
                        val isTailorMade = selectedType == "Tailor Made"
                        val tailorPrice = if (item.retailPrice > 0) item.retailPrice else 450.00
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isTailorMade) DarkRightPaneCard else DarkHeaderBg)
                                .border(
                                    width = if (isTailorMade) 2.dp else 1.dp,
                                    color = if (isTailorMade) StatusYellow else TextGrayMuted,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedType = "Tailor Made" }
                                .padding(10.dp)
                                .testTag("select_type_tailor_made")
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Style,
                                        contentDescription = "Tailor Made Suit",
                                        tint = if (isTailorMade) StatusYellow else TextGrayMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    if (isTailorMade) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = StatusYellow,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "TAILOR MADE",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Text(
                                    text = "Custom & Alterations",
                                    fontSize = 9.sp,
                                    color = TextGrayMuted
                                )
                                Text(
                                    text = "£${String.format(java.util.Locale.UK, "%.2f", tailorPrice)}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusYellow
                                )
                            }
                        }
                    }
                }

                // If Tailor Made Suit is selected, show 50% deposit option & alteration notes input
                if (!isAccessory && selectedType == "Tailor Made") {
                    val fullPrice = if (item.retailPrice > 0) item.retailPrice else 450.00
                    val depositAmount = fullPrice * 0.50

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkHeaderBg)
                            .border(1.dp, StatusYellow.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "TAILOR MADE PAYMENT & ALTERATIONS STRUCTURE",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusYellow,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 50% Deposit Option
                            val is50 = tailorDepositType == "50_DEPOSIT"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (is50) StatusYellow.copy(alpha = 0.2f) else DarkRightPaneBg)
                                    .border(1.dp, if (is50) StatusYellow else TextGrayMuted, RoundedCornerShape(6.dp))
                                    .clickable { tailorDepositType = "50_DEPOSIT" }
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text("50% DEPOSIT UPFRONT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                    Text("Pay £${String.format(java.util.Locale.UK, "%.2f", depositAmount)} today", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusYellow)
                                    Text("£${String.format(java.util.Locale.UK, "%.2f", depositAmount)} balance on final pickup", fontSize = 9.sp, color = TextGrayMuted)
                                }
                            }

                            // Full Payment Option
                            val isFull = tailorDepositType == "FULL_PAYMENT"
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isFull) StatusGreen.copy(alpha = 0.2f) else DarkRightPaneBg)
                                    .border(1.dp, if (isFull) StatusGreen else TextGrayMuted, RoundedCornerShape(6.dp))
                                    .clickable { tailorDepositType = "FULL_PAYMENT" }
                                    .padding(8.dp)
                            ) {
                                Column {
                                    Text("100% FULL PAYMENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                    Text("Pay £${String.format(java.util.Locale.UK, "%.2f", fullPrice)} today", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusGreen)
                                    Text("Fully paid in advance", fontSize = 9.sp, color = TextGrayMuted)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = alterationNotes,
                            onValueChange = { alterationNotes = it },
                            label = { Text("Custom Measurement & Alteration Notes", fontSize = 10.sp, color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = StatusYellow,
                                unfocusedBorderColor = TextGrayMuted
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("tailor_alteration_notes_input")
                        )
                    }
                }

                // Garment Measurement Sizes or Standard Options Section
                if (showMeasurements) {
                    if (isShoesOnly) {
                        Text(
                            text = "FOOTWEAR SIZING & COLOR",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GarmentDropdownField("Shoe Size", selectedShoe, shoeOptions, { selectedShoe = it }, Modifier.weight(1f))
                            GarmentDropdownField("Color", selectedColor, colorOptions, { selectedColor = it }, Modifier.weight(1f))
                        }
                    } else {
                        Text(
                            text = "GARMENT MEASUREMENT SIZES",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            letterSpacing = 0.5.sp
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GarmentDropdownField("Color", selectedColor, colorOptions, { selectedColor = it }, Modifier.weight(1f))
                            GarmentDropdownField("Chest", selectedChest, chestOptions, { selectedChest = it }, Modifier.weight(1f))
                            GarmentDropdownField("Waist", selectedWaist, waistOptions, { selectedWaist = it }, Modifier.weight(1f))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GarmentDropdownField("Sleeve", selectedSleeve, sleeveOptions, { selectedSleeve = it }, Modifier.weight(1f))
                            GarmentDropdownField("Leg", selectedLeg, legOptions, { selectedLeg = it }, Modifier.weight(1f))
                            GarmentDropdownField("Collar", selectedCollar, collarOptions, { selectedCollar = it }, Modifier.weight(1f))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GarmentDropdownField("Shoes", selectedShoe, shoeOptions, { selectedShoe = it }, Modifier.weight(1f))
                            Spacer(modifier = Modifier.weight(2f))
                        }
                    }
                } else {
                    // Measurements Hidden: Accessories & Non-Tailored Products
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkHeaderBg)
                            .border(1.dp, GoldPrimary.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isAccessory) "ACCESSORY SPECIFICATIONS" else "STANDARD PRODUCT SIZING",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary,
                                letterSpacing = 0.5.sp
                            )
                            Surface(
                                color = StatusGreen.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(4.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, StatusGreen.copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = if (isAccessory) "No Measurements Required" else "Standard Sizing",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = StatusGreen,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (sizesList.size > 1) {
                            Text("Select Size / Variant:", fontSize = 10.sp, color = TextGrayMuted)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(sizesList) { sizeOpt ->
                                    val isSelected = selectedSize == sizeOpt
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) GoldPrimary else DarkRightPaneBg)
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) GoldPrimary else TextGrayMuted.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .clickable { selectedSize = sizeOpt }
                                            .padding(horizontal = 14.dp, vertical = 8.dp)
                                            .testTag("size_option_$sizeOpt")
                                    ) {
                                        Text(
                                            text = sizeOpt,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) GoldOnPrimary else TextWhite
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Size: ${sizesList.firstOrNull() ?: item.availableSizes.ifBlank { "One Size" }}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextWhite
                                )
                                Text(
                                    text = "• Universal Standard Fit",
                                    fontSize = 10.sp,
                                    color = TextGrayMuted
                                )
                            }
                        }

                        if (item.getEffectiveColor().isNotBlank() && item.getEffectiveColor() != "Classic") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Color Variant:", fontSize = 10.sp, color = TextGrayMuted)
                                SuitColorBadge(item.getEffectiveColor())
                            }
                        }
                    }
                }

            }
        },
        confirmButton = {
            val goldBrush = Brush.horizontalGradient(
                colors = listOf(GoldGradientStart, GoldPrimary, GoldGradientEnd)
            )

            Button(
                onClick = {
                    val finalSize = if (showMeasurements) {
                        if (isShoesOnly) {
                            "Shoe Size: UK $selectedShoe, Color: $selectedColor"
                        } else {
                            val measurementSummary = "Color:$selectedColor, Chest:$selectedChest, Waist:$selectedWaist, Sleeve:$selectedSleeve, Leg:$selectedLeg, Collar:$selectedCollar, Shoe:$selectedShoe"
                            if (selectedType == "Tailor Made" && alterationNotes.isNotBlank()) {
                                "($measurementSummary) • $alterationNotes"
                            } else {
                                "($measurementSummary)"
                            }
                        }
                    } else {
                        if (sizesList.isNotEmpty()) selectedSize else item.availableSizes.ifBlank { "One Size" }
                    }
                    onConfirmAddToCart(item, selectedType, finalSize, currentPrice)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(goldBrush)
                    .testTag("confirm_add_to_cart_type_btn"),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent)
            ) {
                Text(
                    text = "ADD TO BOOKING CART (£${String.format(java.util.Locale.UK, "%.2f", currentPrice)})",
                    color = GoldOnPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 0.5.sp
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel", color = TextGrayMuted)
            }
        }
    )
}

@Composable
private fun GarmentDropdownField(
    label: String,
    selectedValue: String,
    options: List<String>,
    onOptionSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column {
            Text(
                text = label.uppercase(),
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = TextGrayMuted
            )
            Spacer(modifier = Modifier.height(2.dp))
            Surface(
                color = DarkHeaderBg,
                shape = RoundedCornerShape(6.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
                    .testTag("garment_dropdown_$label")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        if (label.equals("Color", ignoreCase = true)) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(getSuitColorSwatch(selectedValue))
                                    .border(0.5.dp, TextWhite, CircleShape)
                            )
                        }
                        Text(
                            text = selectedValue,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Expand $label",
                        tint = GoldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(DarkHeaderBg)
                .heightIn(max = 240.dp)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (label.equals("Color", ignoreCase = true)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(getSuitColorSwatch(opt))
                                        .border(0.5.dp, TextWhite, CircleShape)
                                )
                            }
                            Text(
                                text = opt,
                                fontSize = 11.sp,
                                color = if (opt == selectedValue) GoldPrimary else TextWhite,
                                fontWeight = if (opt == selectedValue) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    },
                    onClick = {
                        onOptionSelected(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

