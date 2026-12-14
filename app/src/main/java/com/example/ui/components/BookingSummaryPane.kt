package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Receipt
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CartItem
import com.example.data.model.Customer
import com.example.ui.theme.*

import androidx.compose.ui.text.style.TextOverflow
import com.example.util.DateUtils

@Composable
fun BookingSummaryPane(
    eventName: String,
    dateRange: String,
    collectionDate: String = DateUtils.getTodayDateString(),
    returnDate: String = DateUtils.getDefaultReturnDateString(),
    storeLocation: String,
    customer: Customer,
    cartItems: List<CartItem>,
    bookingFee: Double,
    securityDeposit: Double,
    onSecurityDepositChange: (Double) -> Unit,
    vatRate: Double = 20.0,
    vatAmount: Double = 0.0,
    onVatRateChange: (Double) -> Unit = {},
    discountAmount: Double = 0.0,
    discountPercent: Double = 0.0,
    discountValue: Double = 0.0,
    onDiscountAmountChange: (Double) -> Unit = {},
    onDiscountPercentChange: (Double) -> Unit = {},
    totalHireCost: Double,
    totalCost: Double,
    fittingStatus: String,
    hireStatus: String,
    onRemoveCartItem: (Int) -> Unit,
    onUpdateCartItemPrice: (Int, Double) -> Unit = { _, _ -> },
    onUpdateCartItemSize: (Int, String) -> Unit = { _, _ -> },
    onClearCart: () -> Unit = {},
    onEditBookingDetails: () -> Unit,
    onEditCustomer: () -> Unit,
    onProceedToPayment: () -> Unit,
    onPreviewReceipt: () -> Unit = {},
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    var editingPriceIndex by remember { mutableStateOf<Int?>(null) }
    var priceInputText by remember { mutableStateOf("") }
    var editingSizeIndex by remember { mutableStateOf<Int?>(null) }
    var sizeInputText by remember { mutableStateOf("") }
    var showNewTransactionPrompt by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .width(320.dp)
            .fillMaxHeight()
            .background(DarkRightPaneBg)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Title: CURRENT BOOKING with Clear Customer & Booking Action
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CURRENT BOOKING",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite,
                        letterSpacing = 1.sp
                    )

                    IconButton(
                        onClick = { showNewTransactionPrompt = true },
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("clear_booking_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "New Transaction Prompt",
                            tint = StatusRed
                        )
                    }
                }
            }

            // 1. BOOKING DETAILS & CUSTOMER PROFILE
            item {
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkRightPaneCard),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // SECTION 1: CUSTOMER PROFILE
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CUSTOMER PROFILE",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "(Edit Profile)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusBlue,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { onEditCustomer() }
                                    .padding(vertical = 2.dp)
                                    .testTag("edit_customer_profile")
                            )
                        }

                        // Structured Customer Fields: Name, Contact Number, Address, Email
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Name:", fontSize = 11.sp, color = TextGrayMuted)
                            Text(customer.name.ifBlank { "Not Specified" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Contact Number:", fontSize = 11.sp, color = TextGrayMuted)
                            Text(customer.phone.ifBlank { "Not Specified" }, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextWhite)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Address:", fontSize = 11.sp, color = TextGrayMuted)
                            Text(
                                text = customer.address.ifBlank { "Not Specified" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextWhite,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Email:", fontSize = 11.sp, color = TextGrayMuted)
                            Text(
                                text = customer.email.ifBlank { "Not Specified" },
                                fontSize = 10.5.sp,
                                color = TextGrayLight,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp)
                            )
                        }



                        HorizontalDivider(color = TextGrayMuted.copy(alpha = 0.25f), thickness = 1.dp, modifier = Modifier.padding(vertical = 2.dp))

                        // SECTION 2: BOOKING & EVENT DATES
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "BOOKING & EVENT DATES",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary,
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "(Edit Dates)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusBlue,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable { onEditBookingDetails() }
                                    .padding(vertical = 2.dp)
                                    .testTag("edit_booking_details")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Occasion / Event:", fontSize = 11.sp, color = TextGrayMuted)
                            Text(
                                text = eventName.ifBlank { "Not Specified" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextWhite,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Event Date Range:", fontSize = 11.sp, color = TextGrayMuted)
                            Text(
                                text = dateRange.ifBlank { "Not Specified" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextWhite,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Collection Date:", fontSize = 11.sp, color = TextGrayMuted)
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Collection",
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(collectionDate.ifBlank { "Not Specified" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Return Date:", fontSize = 11.sp, color = TextGrayMuted)
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Return",
                                    tint = StatusRed,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(returnDate.ifBlank { "Not Specified" }, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusRed)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Store Branch:", fontSize = 11.sp, color = TextGrayMuted)
                            Text("ELBE Weybridge Store", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = TextWhite)
                        }
                    }
                }
            }

            // 3. ITEMS ADDED
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ITEMS ADDED (${cartItems.size})",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextGrayMuted,
                        letterSpacing = 0.5.sp
                    )

                    if (cartItems.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Red.copy(alpha = 0.15f))
                                .border(1.dp, Color.Red.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                                .clickable { showNewTransactionPrompt = true }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("clear_booking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Clear Booking",
                                tint = Color.Red,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Clear Booking",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Red
                            )
                        }
                    }
                }
            }

            itemsIndexed(cartItems) { index, item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkRightPaneCard, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AppImage(
                            imagePathOrRes = item.customImageUri ?: item.imageResName,
                            contentDescription = item.name,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = item.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )

                                val isRetail = item.itemType.equals("Retail", ignoreCase = true)
                                Surface(
                                    color = if (isRetail) StatusGreen.copy(alpha = 0.2f) else GoldPrimary.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(3.dp)
                                ) {
                                    Text(
                                        text = if (isRetail) "RETAIL" else "HIRE",
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isRetail) StatusGreen else GoldPrimary,
                                        modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "£${String.format("%.2f", item.hirePrice)}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldPrimary
                                )
                                Text(
                                    text = "•",
                                    fontSize = 8.sp,
                                    color = TextGrayMuted
                                )
                                Text(
                                    text = "Size: ${item.selectedSize}",
                                    fontSize = 9.5.sp,
                                    color = TextGrayLight,
                                    modifier = Modifier
                                        .clickable {
                                            editingSizeIndex = index
                                            sizeInputText = item.selectedSize
                                        }
                                        .testTag("edit_size_btn_$index")
                                )
                                Text(
                                    text = "✎",
                                    fontSize = 9.sp,
                                    color = StatusBlue,
                                    modifier = Modifier
                                        .clickable {
                                            editingSizeIndex = index
                                            sizeInputText = item.selectedSize
                                        }
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (!isCashier) {
                            IconButton(
                                onClick = {
                                    editingPriceIndex = index
                                    priceInputText = String.format("%.2f", item.hirePrice)
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("edit_price_cart_item_$index")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Alter price for ${item.name}",
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { onRemoveCartItem(index) },
                            modifier = Modifier
                                .size(24.dp)
                                .testTag("delete_cart_item_$index")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Remove item ${item.name}",
                                tint = StatusRed,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Total Items:",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextGrayLight
                    )
                    Text(
                        text = "£${String.format("%.2f", totalHireCost)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
            }

            // 4. BOOKING FEE & DEPOSIT
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "BOOKING FEE & DEPOSIT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextGrayMuted,
                        letterSpacing = 0.5.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Booking Fee:", fontSize = 11.sp, color = TextGrayLight)
                        Text(
                            text = "£${String.format("%.2f", bookingFee)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = "VAT Tax Rate:", fontSize = 11.sp, color = TextGrayLight)
                            BasicTextField(
                                value = vatRate.toInt().toString(),
                                onValueChange = { input: String ->
                                    val newValue = input.toDoubleOrNull() ?: 0.0
                                    onVatRateChange(newValue)
                                },
                                modifier = Modifier
                                    .width(42.dp)
                                    .background(DarkHeaderBg, RoundedCornerShape(4.dp))
                                    .border(1.dp, GoldPrimary, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("vat_rate_input"),
                                textStyle = LocalTextStyle.current.copy(
                                    color = GoldPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                            Text(text = "%", fontSize = 11.sp, color = GoldPrimary, fontWeight = FontWeight.Bold)
                        }

                        Text(
                            text = "£${String.format("%.2f", vatAmount)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                    }

                    // Discount Box Row (Auto Calculated) - Price overrides blocked for Cashiers
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = "Discount Box:", fontSize = 11.sp, color = TextGrayLight)
                            if (!isCashier) {
                                BasicTextField(
                                    value = if (discountPercent > 0) discountPercent.toInt().toString() else discountAmount.toInt().toString(),
                                    onValueChange = { input: String ->
                                        val newValue = input.toDoubleOrNull() ?: 0.0
                                        onDiscountAmountChange(newValue)
                                    },
                                    modifier = Modifier
                                        .width(50.dp)
                                        .background(DarkHeaderBg, RoundedCornerShape(4.dp))
                                        .border(1.dp, StatusGreen, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                        .testTag("discount_box_input"),
                                    textStyle = LocalTextStyle.current.copy(
                                        color = StatusGreen,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )
                                Text(
                                    text = "£",
                                    fontSize = 11.sp,
                                    color = StatusGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Surface(
                                    color = DarkHeaderBg,
                                    shape = RoundedCornerShape(4.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, TextGrayMuted.copy(alpha = 0.4f)),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                    ) {
                                        Icon(Icons.Default.Lock, contentDescription = "Price overrides locked for Cashier", tint = TextGrayMuted, modifier = Modifier.size(10.dp))
                                        Text(
                                            text = if (discountValue > 0) "£${String.format(java.util.Locale.UK, "%.2f", discountValue)}" else "£0 (Locked)",
                                            fontSize = 10.sp,
                                            color = TextGrayMuted,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "- £${String.format(java.util.Locale.UK, "%.2f", discountValue)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusGreen
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Security Deposit (Refundable):", fontSize = 11.sp, color = TextGrayLight)
                        if (!isCashier) {
                            BasicTextField(
                                value = securityDeposit.toInt().toString(),
                                onValueChange = { input: String ->
                                    val newValue = input.toDoubleOrNull() ?: 0.0
                                    onSecurityDepositChange(newValue)
                                },
                                modifier = Modifier
                                    .width(55.dp)
                                    .background(DarkHeaderBg, RoundedCornerShape(4.dp))
                                    .border(1.dp, TextGrayMuted, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("security_deposit_input"),
                                textStyle = LocalTextStyle.current.copy(
                                    color = TextWhite,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true
                            )
                        } else {
                            Text(
                                text = "£${securityDeposit.toInt()}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                        }
                    }
                }
            }

            // 5. TOTAL BOOKING COST
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "TOTAL BOOKING COST",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextGrayMuted,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "Total: £${String.format("%.2f", totalCost)}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                    Text(
                        text = "(Deposit and Hire Fee Paid Today)",
                        fontSize = 9.sp,
                        color = TextGrayMuted
                    )
                }
            }
        }

        // 6. ACTIONS & STATUSES
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            // Gold Metallic PROCEED TO PAYMENT Button
            val goldBrush = Brush.horizontalGradient(
                colors = listOf(GoldGradientStart, GoldPrimary, GoldGradientEnd)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(goldBrush)
                    .clickable { onProceedToPayment() }
                    .testTag("proceed_to_payment_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CreditCard,
                        contentDescription = "Pay",
                        tint = GoldOnPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "PROCEED TO PAYMENT",
                        color = GoldOnPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            // STATUSES
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Fitting Status: ", fontSize = 10.sp, color = TextGrayMuted)
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(StatusYellow)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = fittingStatus, fontSize = 10.sp, color = TextWhite)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "Hire Status: ", fontSize = 10.sp, color = TextGrayMuted)
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(StatusBlue)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = hireStatus, fontSize = 10.sp, color = TextWhite)
                }
            }
        }
    }

    // Price Alteration Dialog
    if (editingPriceIndex != null && editingPriceIndex!! in cartItems.indices) {
        val itemToEdit = cartItems[editingPriceIndex!!]
        AlertDialog(
            onDismissRequest = { editingPriceIndex = null },
            title = {
                Text(
                    text = "Alter Item Price",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Item: ${itemToEdit.name} (${itemToEdit.selectedSize})",
                        fontSize = 12.sp,
                        color = TextDarkSecondary
                    )
                    OutlinedTextField(
                        value = priceInputText,
                        onValueChange = { priceInputText = it },
                        label = { Text("Custom Price (£)") },
                        leadingIcon = { Text("£", fontWeight = FontWeight.Bold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("alter_price_input_field")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = priceInputText.toDoubleOrNull()
                        if (parsed != null && parsed >= 0.0) {
                            onUpdateCartItemPrice(editingPriceIndex!!, parsed)
                        }
                        editingPriceIndex = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("confirm_alter_price_btn")
                ) {
                    Text("SAVE ALTERED PRICE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPriceIndex = null }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }

    if (editingSizeIndex != null && editingSizeIndex!! in cartItems.indices) {
        val itemToEdit = cartItems[editingSizeIndex!!]
        AlertDialog(
            onDismissRequest = { editingSizeIndex = null },
            title = {
                Text(
                    text = "Edit Garment Size",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Garment: ${itemToEdit.name}",
                        fontSize = 12.sp,
                        color = TextDarkSecondary
                    )
                    OutlinedTextField(
                        value = sizeInputText,
                        onValueChange = { sizeInputText = it },
                        label = { Text("Garment Size (e.g., 38R, 40L, 16.5)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_size_input_field")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (sizeInputText.isNotBlank()) {
                            onUpdateCartItemSize(editingSizeIndex!!, sizeInputText.trim())
                        }
                        editingSizeIndex = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("confirm_edit_size_btn")
                ) {
                    Text("SAVE SIZE", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSizeIndex = null }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }

    if (showNewTransactionPrompt) {
        AlertDialog(
            onDismissRequest = { showNewTransactionPrompt = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = "New Transaction",
                        tint = GoldPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Create New Transaction?",
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary,
                        fontSize = 16.sp
                    )
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to clear the current transaction and create a new one? Any unsaved cart items, discounts, customer selections, and booking dates will be reset.",
                    color = TextWhite,
                    fontSize = 13.sp
                )
            },
            containerColor = DarkHeaderBg,
            confirmButton = {
                Button(
                    onClick = {
                        showNewTransactionPrompt = false
                        onClearCart()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkHeaderBg),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("confirm_new_transaction_button")
                ) {
                    Text("CREATE NEW TRANSACTION", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewTransactionPrompt = false }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }
}
