package com.example.ui.dialogs

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.BookingOrder
import com.example.data.model.CartItem
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun A2ReceiptDialog(
    order: BookingOrder,
    cartItems: List<CartItem>,
    printerIp: String,
    printerStatus: com.example.bluetooth.PrinterConnectionStatus = com.example.bluetooth.PrinterConnectionStatus.Disconnected,
    onDismiss: () -> Unit,
    onPrint: () -> Unit,
    onWirelessSystemPrint: ((includeTermsPage: Boolean) -> Unit)? = null,
    onProceedToPayment: (() -> Unit)? = null
) {
    var outputFormat by remember { mutableStateOf("A4_DOCKET") } // "A4_DOCKET", "A2", "80MM", "58MM"
    var viewPageMode by remember { mutableStateOf("BOTH") } // "BOTH", "FRONT", "BACK"

    val isDraftPreview = order.id.startsWith("DRAFT") || order.paymentBreakdownJson.contains("Draft", ignoreCase = true) || order.paymentBreakdownJson.contains("Pending", ignoreCase = true)

    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        animateIn = true
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AnimatedVisibility(
            visible = animateIn,
            enter = fadeIn(animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)) +
                    scaleIn(initialScale = 0.94f, animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing)) +
                    slideInVertically(initialOffsetY = { it / 25 }, animationSpec = tween(durationMillis = 450, easing = FastOutSlowInEasing))
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.92f)
                    .testTag("a2_receipt_dialog"),
                shape = RoundedCornerShape(12.dp),
                color = DarkRightPaneBg
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Order Docket & Thermal Print Layout",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                            if (isDraftPreview) {
                                Surface(
                                    color = StatusYellow.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(4.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusYellow)
                                ) {
                                    Text(
                                        text = "PRE-PURCHASE PREVIEW",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusYellow,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = "ELBE Menswear Docket #${order.id} • Conditions of Hire Formatted",
                            fontSize = 12.sp,
                            color = TextGrayMuted
                        )
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextWhite)
                    }
                }

                // Pre-Purchase Informational Banner
                if (isDraftPreview) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF2D2310))
                            .border(1.dp, GoldPrimary, RoundedCornerShape(8.dp))
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("PRE-PURCHASE DOCKET PREVIEW", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    Text("Reviewing order specifications, deposits & terms prior to completing transaction.", fontSize = 10.sp, color = TextWhite)
                                }
                            }

                            if (onProceedToPayment != null) {
                                Button(
                                    onClick = {
                                        onDismiss()
                                        onProceedToPayment()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.testTag("pay_from_receipt_preview_banner")
                                ) {
                                    Text("PROCEED TO PAYMENT (£${String.format("%.2f", order.totalCost)})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Controls: Output Format Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkHeaderBg)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(GoldPrimary)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                when (outputFormat) {
                                    "80MM" -> "80MM THERMAL RECEIPT"
                                    "58MM" -> "58MM THERMAL RECEIPT"
                                    else -> "A4 SPROCKET DOCKET"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FormatChip("A4 Sprocket Docket", isSelected = outputFormat == "A4_DOCKET", onClick = { outputFormat = "A4_DOCKET" })
                        FormatChip("80mm Thermal", isSelected = outputFormat == "80MM", onClick = { outputFormat = "80MM" })
                        FormatChip("58mm Thermal", isSelected = outputFormat == "58MM", onClick = { outputFormat = "58MM" })
                    }
                }

                // Sub-Bar for A4 Duplex Page Selection (Front Docket & Back T&C)
                if (outputFormat == "A4_DOCKET") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(DarkRightPaneCard)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.MenuBook, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Text("A4 Docket Page View:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FormatChip("Both Pages (Front & Back T&C)", isSelected = viewPageMode == "BOTH", onClick = { viewPageMode = "BOTH" })
                            FormatChip("Page 1: Front Docket", isSelected = viewPageMode == "FRONT", onClick = { viewPageMode = "FRONT" })
                            FormatChip("Page 2: Back Terms & Conditions", isSelected = viewPageMode == "BACK", onClick = { viewPageMode = "BACK" })
                        }
                    }
                }

                // Printable Docket Body Preview Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFFF9F9FB))
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (outputFormat == "A4_DOCKET") {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            if (viewPageMode == "BOTH" || viewPageMode == "FRONT") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PAGE 1 OF 2 — FRONT SIDE (ORDER & ITEM SUMMARY)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF64748B)
                                        )
                                        Surface(
                                            color = GoldPrimary,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "FRONT PAGE",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldOnPrimary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    A4DocketReceiptSheet(order = order, cartItems = cartItems)
                                }
                            }

                            if (viewPageMode == "BOTH" || viewPageMode == "BACK") {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "PAGE 2 OF 2 — REVERSE SIDE (SUIT HIRE TERMS AND CONDITIONS)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF64748B)
                                        )
                                        Surface(
                                            color = StatusBlue,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "BACK PAGE (TERMS & CONDITIONS)",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    A4DocketBackPageSheet(order = order, cartItems = cartItems)
                                }
                            }
                        }
                    } else {
                        // Thermal Receipt Mode
                        ThermalReceiptContent(order = order, cartItems = cartItems, is80mm = outputFormat == "80MM")
                    }
                }

                // Bottom Action Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val statusDisplay = when (printerStatus) {
                        is com.example.bluetooth.PrinterConnectionStatus.Connected -> when (printerStatus.transport) {
                            com.example.bluetooth.PrinterTransport.WIFI_DIRECT -> "Wi-Fi Direct Online: ${printerStatus.deviceName} (${printerStatus.deviceAddress})"
                            com.example.bluetooth.PrinterTransport.WIFI_LAN -> "Wi-Fi Printer Online: ${printerStatus.deviceName}"
                            else -> "Bluetooth Printer Online: ${printerStatus.deviceName}"
                        }
                        else -> "Wireless Print Ready (PDF / Wi-Fi Direct IP: $printerIp)"
                    }
                    Text(
                        text = statusDisplay,
                        fontSize = 12.sp,
                        color = if (printerStatus is com.example.bluetooth.PrinterConnectionStatus.Connected) StatusGreen else GoldPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite)
                        ) {
                            Text("Close Preview")
                        }

                        if (onWirelessSystemPrint != null) {
                            OutlinedButton(
                                onClick = { onWirelessSystemPrint(outputFormat == "A4_DOCKET") },
                                border = BorderStroke(1.dp, GoldPrimary),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                                modifier = Modifier.testTag("a2_wireless_pdf_print_btn")
                            ) {
                                Icon(Icons.Default.Wifi, contentDescription = "Wireless Print", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Wireless PDF Print", fontWeight = FontWeight.Bold)
                            }
                        }

                        Button(
                            onClick = {
                                if (outputFormat == "A4_DOCKET" &&
                                    printerStatus !is com.example.bluetooth.PrinterConnectionStatus.Connected &&
                                    onWirelessSystemPrint != null
                                ) {
                                    onWirelessSystemPrint(true)
                                } else {
                                    onPrint()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                            modifier = Modifier.testTag("print_docket_button")
                        ) {
                            Icon(Icons.Default.Print, contentDescription = "Print")
                            Spacer(modifier = Modifier.width(6.dp))
                            val printBtnLabel = if (outputFormat == "A4_DOCKET") {
                                when (viewPageMode) {
                                    "BOTH" -> "Print Both Pages (Front & Back T&C)"
                                    "FRONT" -> "Print Page 1 (Front Docket)"
                                    "BACK" -> "Print Page 2 (Back T&C)"
                                    else -> "Print A4 Docket Sheet"
                                }
                            } else {
                                "Print Thermal Receipt ($outputFormat Format)"
                            }
                            Text(printBtnLabel, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
}

@Composable
fun FormatChip(title: String, isSelected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (isSelected) GoldPrimary else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = if (isSelected) GoldOnPrimary else TextWhite
        )
    }
}

@Composable
fun A2FrontPageContent(order: BookingOrder, cartItems: List<CartItem>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(1.dp, Color(0xFF1E293B))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Banner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E293B))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ELBE MENSWEAR • FINE TAILORING & SUIT HIRE", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                Text("${order.storeLocation.ifEmpty { "ELBE WEYBRIDGE" }} • TEL: 01932781900", fontSize = 9.sp, color = Color.White)
                Text("SERVED BY CASHIER: ${order.cashierName.ifEmpty { "STAFF / MANAGER" }}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(GoldPrimary)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("FRONT PAGE (1 OF 2) DOCKET #: ${order.id}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldOnPrimary)
            }
        }

        val statusText = if (order.id.startsWith("DRAFT") || order.paymentBreakdownJson.contains("Draft", ignoreCase = true)) "PRE-PURCHASE DRAFT PREVIEW" else "CONFIRMED ORDER"
        Text("CUSTOMER HIRE & GARMENT SPECIFICATIONS • STATUS: $statusText", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)

        // Customer & Schedule Boxes
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color.Gray)
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("CUSTOMER INFORMATION", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    Text("Customer Name: ${order.customerName}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text("Party Role / Occasion: ${order.eventName}", fontSize = 10.sp, color = Color.Black)
                    Text("Telephone / Mobile: ${order.customerPhone}", fontSize = 10.sp, color = Color.Black)
                    Text("Email: ${order.customerEmail}", fontSize = 10.sp, color = Color.Black)
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, Color.Gray)
                    .padding(10.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("SCHEDULED HIRE & EVENT DATES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    Text("Occasion Date: ${order.dateRange}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                    Text("Collection Date: ${order.pickupDate} (1 Day Prior)", fontSize = 10.sp, color = Color.Black)
                    Text("Return Date: ${order.returnDate} (Within 3 Days)", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Red)
                }
            }
        }

        // Garment Table
        Text("GARMENT & SIZING SPECIFICATIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.Gray)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE2E8F0))
                    .padding(6.dp)
            ) {
                Text("Suit / Item Description", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f), color = Color.Black)
                Text("Selected Size", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = Color.Black)
                Text("Hire Price", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = Color.Black)
            }

            cartItems.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(6.dp)
                ) {
                    Text(item.name, fontSize = 10.sp, modifier = Modifier.weight(2f), color = Color.Black)
                    Text(item.selectedSize, fontSize = 10.sp, modifier = Modifier.weight(1f), color = Color.Black)
                    Text("£${item.hirePrice.toInt()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), color = Color.Black)
                }
                Divider(color = Color.LightGray)
            }
        }

        // Financial Breakdown
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Store Branch: ${order.storeLocation.ifEmpty { "ELBE Weybridge" }}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                Text("Active Cashier: ${order.cashierName.ifEmpty { "EMMA B. (Senior Stylist)" }}", fontSize = 10.sp, color = Color.DarkGray)
                val netSub = if (order.subtotalNet > 0) order.subtotalNet else (order.totalCost - order.vatAmount - order.bookingFee)
                val vatAmt = if (order.vatAmount > 0) order.vatAmount else (netSub * (order.vatRate / 100.0))
                Text("Subtotal (Excl. VAT): £${String.format("%.2f", netSub)}", fontSize = 10.sp, color = Color.Black)
                Text("Booking Fee: £${String.format("%.2f", order.bookingFee)}", fontSize = 10.sp, color = Color.Black)
                Text("VAT (${order.vatRate.toInt()}% Line Item): £${String.format("%.2f", vatAmt)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                Text("Security Deposit Held: £${String.format("%.2f", order.securityDeposit)}", fontSize = 10.sp, color = Color.Black)
                Text("Payment Breakdown: ${order.paymentBreakdownJson.ifEmpty { "Card / Electronic POS" }}", fontSize = 9.sp, color = Color.DarkGray)
            }

            Box(
                modifier = Modifier
                    .border(1.dp, Color(0xFF1E293B))
                    .padding(8.dp)
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text("TOTAL AMOUNT PAID", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                    Text("£${String.format("%.2f", order.totalCost + order.securityDeposit)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                    Text("BALANCE DUE: £0.00", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
                }
            }
        }

        // Official Stamp & Digital Signature Box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.Gray)
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("CUSTOMER AUTHORIZATION & AGREEMENT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                Text("By accepting garments, customer confirms receipt of items in pristine condition and agrees to reverse conditions.", fontSize = 8.sp, color = Color.DarkGray)
            }

            Box(
                modifier = Modifier
                    .border(2.dp, Color(0xFF1E293B), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Verified, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ELBE MENSWEAR • MAYFAIR OFFICIAL DOCKET", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                }
            }
        }
    }
}

@Composable
fun A2BackPageContent(order: BookingOrder) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .border(1.dp, Color(0xFF1E293B))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF1E293B))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ELBE MENSWEAR • FINE TAILORING & SUIT HIRE", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(GoldPrimary)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("BACK PAGE (2 OF 2) CONDITIONS OF HIRE | DOCKET #: ${order.id}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldOnPrimary)
            }
        }

        // Yellow Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFFEF08A))
                .border(1.dp, Color(0xFFCA8A04))
                .padding(8.dp)
        ) {
            Text(
                text = "OFFICIAL CONDITIONS OF HIRE & BUSINESS LEGAL TERMS • ELBE MENSWEAR UK",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF854D0E),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 8 Grid Conditions
        val conditions = listOf(
            "1. GOODS RESPONSIBILITY & REPLACEMENT VALUE" to "The Hirer assumes total financial responsibility for all garments and accessories from the moment of collection until physical handover to ELBE Menswear staff. If any item is lost, damaged beyond repair, or destroyed, the Hirer shall be charged the full retail replacement value as defined in store records.",
            "2. COURIER & POSTAL RETURNS POLICY" to "All rental garments must be returned directly to the issuing ELBE store by the stipulated return date. If returning via courier, tracking information must be provided prior to 12:00 PM on the due date. Shipping delays caused by third-party couriers do not exempt the Hirer from late return charges.",
            "3. OVERDUE LATE CHARGES & PENALTIES" to "Failure to return garments on or before the specified return date will incur an immediate daily penalty fee of £25.00 per suit per day. If items are unreturned after 7 consecutive days, the Hirer agrees to forfeit the full security deposit and authorize full retail replacement charges.",
            "4. CANCELLATION & REFUND REGULATIONS" to "Cancellations made more than 14 business days prior to the collection date are eligible for a full refund minus a £20.00 administrative fee. Cancellations within 14 days forfeit the initial booking fee. No refunds are granted after garments have been collected or dispatched.",
            "5. MANDATORY FITTING & REPORTING PROTOCOL" to "It is the Hirer's sole responsibility to try on all garments upon pickup or within 24 hours of delivery. Any fitting discrepancies, missing items, or defects must be reported immediately to ELBE Menswear before the event date to facilitate express alterations.",
            "6. SECURITY DEPOSITS & DAMAGE DEDUCTIONS" to "A mandatory security deposit is pre-authorized prior to collection. Minor accidental stains that can be removed through standard dry cleaning will not incur charges. Severe burns, tears, altered seams, or permanent liquid stains will result in deposit deductions.",
            "7. CARE, CLEANING & PRESSING" to "Do NOT attempt to wash, iron, dry clean, or alter any hired garments. All items undergo specialist professional dry cleaning and steam pressing by ELBE Menswear upon return. Self-cleaning or ironing damages fabric and incurs replacement fees.",
            "8. JURISDICTION & GOVERNING LAW" to "This agreement is governed strictly in accordance with the laws of England & Wales. Any legal proceedings or disputes arising from this suit hire contract shall be subject to the exclusive jurisdiction of the Courts of England & Wales."
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            conditions.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (title, desc) ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(1.dp, Color.LightGray)
                                .background(Color(0xFFF8FAFC))
                                .padding(8.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(title, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                Text(desc, fontSize = 8.sp, color = Color.DarkGray, lineHeight = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        // Footer Verified Seal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Document Reference: REF-ELBE-2026-A2 • Issued by ELBE Weybridge Headquarters", fontSize = 8.sp, color = Color.Gray)
            Text("ELBE MENSWEAR WEYBRIDGE STORE VERIFIED DOCKET COPY", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
        }
    }
}

@Composable
fun ThermalReceiptContent(order: BookingOrder, cartItems: List<CartItem>, is80mm: Boolean) {
    val itemsToDisplay = remember(cartItems, order.itemsJson) {
        if (cartItems.isNotEmpty()) {
            cartItems
        } else if (order.itemsJson.isNotEmpty() && order.itemsJson != "[]") {
            try {
                val list = mutableListOf<CartItem>()
                val arr = org.json.JSONArray(order.itemsJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        CartItem(
                            itemId = obj.optString("itemId", "item_$i"),
                            name = obj.optString("name", "Item ${i + 1}"),
                            hirePrice = obj.optDouble("hirePrice", 0.0),
                            selectedSize = obj.optString("selectedSize", "Standard"),
                            imageResName = obj.optString("imageResName", ""),
                            itemType = obj.optString("itemType", "Hire")
                        )
                    )
                }
                list
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(if (is80mm) 8.dp else 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_elbe_logo_1785584783639),
            contentDescription = "ELBE Menswear Logo",
            modifier = Modifier
                .height(48.dp)
                .fillMaxWidth(0.75f),
            contentScale = ContentScale.Fit
        )
        Text("ELBE MENSWEAR - WEYBRIDGE", fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = Color.Black)
        Text("ELBE Weybridge Store", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        Text("Tel: 01932 781900", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        Text("--------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black)
        Text("RECEIPT / HIRE DOCKET #: ${order.id}", fontSize = 11.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = Color.Black)
        Text("Customer: ${order.customerName}", fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        if (order.customerPhone.isNotBlank()) {
            Text("Tel: ${order.customerPhone}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        }
        if (order.customerAddress.isNotBlank()) {
            Text("Address: ${order.customerAddress}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        }
        Text("Event: ${order.eventName}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        Text("Dates: ${order.dateRange}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        if (order.pickupDate.isNotBlank()) {
            Text("Collection Date: ${order.pickupDate}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        }
        if (order.returnDate.isNotBlank()) {
            Text("Return Date: ${order.returnDate}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
        }
        Text("--------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black)

        if (itemsToDisplay.isEmpty()) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text("NO ITEMS ADDED / EMPTY CART", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.Black)
            }
        } else {
            itemsToDisplay.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val sizeText = if (item.selectedSize.isNotBlank()) " (${item.selectedSize})" else ""
                    Text("${item.name}$sizeText", fontSize = 10.sp, fontFamily = FontFamily.Monospace, modifier = Modifier.weight(1f), color = Color.Black)
                    Text("£${String.format("%.2f", item.hirePrice)}", fontSize = 10.sp, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
        }

        val displayTotalCost = if (itemsToDisplay.isEmpty()) 0.0 else order.totalCost
        Text("--------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TOTAL PAID:", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = Color.Black)
            Text("£${String.format("%.2f", displayTotalCost)}", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = Color.Black)
        }
        Text("--------------------------------", fontFamily = FontFamily.Monospace, color = Color.Black)
        Text("Thank you for choosing ELBE Menswear", fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = Color.Black)
    }
}

@Composable
fun A4DocketReceiptSheet(
    order: BookingOrder,
    cartItems: List<CartItem>
) {
    val ukTimeZone = TimeZone.getTimeZone("Europe/London")
    val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.UK).apply { timeZone = ukTimeZone }
    val timeFormat = SimpleDateFormat("HH:mm", Locale.UK).apply { timeZone = ukTimeZone }
    val now = Date()

    val formattedDate = try {
        if (order.createdAtTimestamp > 0) dateFormat.format(Date(order.createdAtTimestamp)) else dateFormat.format(now)
    } catch (e: Exception) {
        dateFormat.format(now)
    }

    val formattedTime = try {
        if (order.createdAtTimestamp > 0) timeFormat.format(Date(order.createdAtTimestamp)) else timeFormat.format(now)
    } catch (e: Exception) {
        timeFormat.format(now)
    }

    val receiptNo = if (order.id.contains("-")) {
        order.id.split("-").last().padStart(6, '0')
    } else {
        order.id.filter { it.isDigit() }.takeLast(6).ifEmpty { "004561" }.padStart(6, '0')
    }

    val parsedOrderItems = remember(order.itemsJson) {
        if (order.itemsJson.isNotEmpty() && order.itemsJson != "[]") {
            try {
                val list = mutableListOf<CartItem>()
                val arr = org.json.JSONArray(order.itemsJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        CartItem(
                            itemId = obj.optString("itemId", "item_$i"),
                            name = obj.optString("name", "Item ${i + 1}"),
                            hirePrice = obj.optDouble("hirePrice", 0.0),
                            selectedSize = obj.optString("selectedSize", "Standard"),
                            imageResName = obj.optString("imageResName", ""),
                            itemType = obj.optString("itemType", "Hire")
                        )
                    )
                }
                list
            } catch (e: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }
    }

    val itemsList = when {
        cartItems.isNotEmpty() -> cartItems
        parsedOrderItems.isNotEmpty() -> parsedOrderItems
        else -> emptyList()
    }

    val totalCost = if (itemsList.isEmpty()) 0.0 else order.totalCost
    val vatAmount = if (order.vatAmount > 0 && itemsList.isNotEmpty()) order.vatAmount else if (totalCost > 0) (totalCost * 0.20 / 1.20) else 0.0
    val subTotal = if (totalCost > 0) totalCost - vatAmount else 0.0

    val paymentMethodText = when {
        order.paymentBreakdownJson.contains("Card", ignoreCase = true) -> "CREDIT CARD"
        order.paymentBreakdownJson.contains("Cash", ignoreCase = true) -> "CASH"
        order.paymentBreakdownJson.contains("Draft", ignoreCase = true) -> "DRAFT / PENDING"
        else -> "CREDIT CARD"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("a4_docket_receipt_paper"),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 650.dp)
        ) {
            ContinuousPaperSprocketMargin()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(Color.White)
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Large Prominent Luxury Header Logo
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_elbe_logo_1785584783639),
                        contentDescription = "ELBE Menswear Business Logo",
                        modifier = Modifier
                            .height(110.dp)
                            .fillMaxWidth(0.85f),
                        contentScale = ContentScale.Fit
                    )

                    Text(
                        text = "ELBE Weybridge  •  Tel: 01932 781900",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = FontFamily.SansSerif,
                        color = Color(0xFF475569)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Divider(modifier = Modifier.weight(1f), color = Color(0xFFCBD5E1), thickness = 1.dp)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFB45309))
                        )
                        Divider(modifier = Modifier.weight(1f), color = Color(0xFFCBD5E1), thickness = 1.dp)
                    }
                }

                val isTailorMade = order.orderType.equals("Tailor Made", ignoreCase = true) || 
                        order.hireStatus.contains("Tailor Made", ignoreCase = true) ||
                        itemsList.any { it.itemType.equals("Tailor Made", ignoreCase = true) }

                val remainingBalance = (totalCost - order.amountPaid).coerceAtLeast(0.0)

                // 1. Customer & Order Header Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CUSTOMER & ORDER HEADER",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = Color(0xFF0F172A)
                            )
                            if (isTailorMade) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFFB45309))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("TAILOR-MADE", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }
                        }
                        HorizontalDivider(color = Color(0xFFCBD5E1), thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(text = "Customer Name: ${order.customerName}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text(
                                    text = "Address: ${order.customerAddress.ifEmpty { "ELBE Weybridge" }}",
                                    fontSize = 9.5.sp,
                                    color = Color(0xFF334155)
                                )
                                Text(text = "Tel: ${order.customerPhone.ifEmpty { "01932 781900" }}", fontSize = 9.5.sp, color = Color(0xFF334155))
                                if (order.customerEmail.isNotBlank()) {
                                    Text(text = "Email: ${order.customerEmail}", fontSize = 9.5.sp, color = Color(0xFF334155))
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(text = "Docket No.: #$receiptNo", fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, color = Color(0xFF0F172A))
                                Text(text = "Reference Name: ${order.eventName.ifEmpty { if (isTailorMade) "Tailor Made Suit Fitting" else "Suit Hire Booking" }}", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB45309))
                                Text(text = "Status: ${order.hireStatus.ifEmpty { "CONFIRMED / ACTIVE" }.uppercase()}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
                            }
                        }
                    }
                }

                // 2. Key Dates & Order Summary Box
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "KEY DATES & ORDER SUMMARY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp,
                            color = Color(0xFF0F172A)
                        )
                        HorizontalDivider(color = Color(0xFFCBD5E1), thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(text = "Occasion Date: ${order.dateRange.ifEmpty { "N/A" }}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text(text = "Collection Date: ${order.pickupDate.ifEmpty { "1 Day Prior to Event" }}", fontSize = 9.5.sp, color = Color(0xFF334155))
                                Text(text = "Return Date: ${order.returnDate.ifEmpty { "Within 3 Days Post Event" }}", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB91C1C))
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(text = "Salesperson: ${order.cashierName.ifEmpty { "EMMA B." }.uppercase()}", fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF334155))
                                Text(text = "Print Date: $formattedDate $formattedTime", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF475569))
                                Text(text = "Order Date: $formattedDate", fontSize = 9.5.sp, fontFamily = FontFamily.Monospace, color = Color(0xFF475569))
                            }
                        }
                    }
                }

                // 3. Items Description Table (Row: Qty | Item | Description / Color | Code)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                ) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F172A))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Qty", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.5f), color = Color.White)
                        Text(text = "Item", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f), color = Color.White)
                        Text(text = "Description / Color", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(2f), color = Color.White)
                        Text(text = "Code / Price", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f), color = Color.White)
                    }

                    if (itemsList.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(horizontal = 10.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "NO ITEMS ADDED / EMPTY CART",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B)
                            )
                        }
                    } else {
                        itemsList.forEachIndexed { idx, item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(if (idx % 2 == 0) Color.White else Color(0xFFF8FAFC))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "1", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.5f), color = Color.Black)
                                Column(modifier = Modifier.weight(2f)) {
                                    Text(
                                        text = item.name.uppercase(),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "Category: ${item.itemType.uppercase()}",
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFB45309)
                                    )
                                }
                                Text(
                                    text = "${item.itemType} • Size: ${item.selectedSize.ifEmpty { "Standard" }}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(2f),
                                    color = Color(0xFF334155)
                                )
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(
                                        text = "ELB-${item.itemId.takeLast(6).uppercase()}",
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF475569)
                                    )
                                    Text(
                                        text = "£${String.format("%.2f", item.hirePrice)}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.Black
                                    )
                                }
                            }
                            if (idx < itemsList.size - 1) {
                                HorizontalDivider(color = Color(0xFFE2E8F0))
                            }
                        }
                    }
                }

                // 4. Payment Details & 5. Business Info Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Payment Details Box
                    Box(
                        modifier = Modifier
                            .weight(1.2f)
                            .border(1.dp, if (remainingBalance > 0) Color(0xFFB45309) else Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                            .background(if (remainingBalance > 0) Color(0xFFFFFBEB) else Color(0xFFF8FAFC))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "PAYMENT DETAILS",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            HorizontalDivider(color = Color(0xFFE2E8F0))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Total Order:", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                Text(text = "£${String.format("%.2f", totalCost)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Paid to Date:", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
                                Text(text = "£${String.format("%.2f", order.amountPaid)}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(text = "Balance to Pay:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = if (remainingBalance > 0) Color(0xFFB91C1C) else Color(0xFF166534))
                                Text(
                                    text = if (remainingBalance > 0) "£${String.format("%.2f", remainingBalance)}" else "£0.00 (PAID IN FULL)",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (remainingBalance > 0) Color(0xFFB91C1C) else Color(0xFF166534)
                                )
                            }
                        }
                    }

                    // Business Info Box
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                            .background(Color(0xFFF8FAFC))
                            .padding(10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "BUSINESS INFO",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            HorizontalDivider(color = Color(0xFFE2E8F0))
                            Text(text = "Company: ELBE MENSWEAR", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text(text = "Head Office: Weybridge", fontSize = 9.sp, color = Color(0xFF334155))
                            Text(text = "TEL: 01932 781900 | WWW.ELBE.UK", fontSize = 9.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // OUR STORES SECTION
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(10.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "OUR STORES",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "elbe.uk",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                        HorizontalDivider(color = Color(0xFFE2E8F0))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Store 1: Weybridge
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(text = "ELBE WEYBRIDGE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                Text(text = "1 Church Street, Weybridge, KT13 8BY", fontSize = 8.sp, color = Color(0xFF475569), lineHeight = 10.sp)
                                Text(text = "01932848121", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                            }
                            // Store 2: Kingston
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(text = "ELBE KINGSTON", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                Text(text = "29 Eden Walk, Kingston, KT1 1BJ", fontSize = 8.sp, color = Color(0xFF475569), lineHeight = 10.sp)
                                Text(text = "02085461234", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                            }
                            // Store 3: Mayfair
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(text = "ELBE MAYFAIR", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                Text(text = "14 Mayfair High St, London, W1J 8AQ", fontSize = 8.sp, color = Color(0xFF475569), lineHeight = 10.sp)
                                Text(text = "02074931234", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                val isTailorMadeSheet = order.orderType.contains("Tailor", ignoreCase = true) ||
                                         cartItems.any { it.itemType.contains("Tailor", ignoreCase = true) || it.name.contains("Tailor", ignoreCase = true) } ||
                                         order.itemsJson.contains("Tailor", ignoreCase = true) ||
                                         order.eventName.contains("Tailor", ignoreCase = true) ||
                                         order.fittingStatus.contains("Tailor", ignoreCase = true)

                // CONDITIONS OF HIRE / TAILORING SECTION SUMMARY
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                        .background(Color(0xFFF8FAFC))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Verified,
                                contentDescription = null,
                                tint = Color(0xFF1E293B),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "SUIT HIRE TERMS & CONDITIONS ENCLOSED",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.SansSerif,
                                color = Color(0xFF1E293B)
                            )
                        }
                        Surface(color = Color(0xFF1E293B), shape = RoundedCornerShape(3.dp)) {
                            Text(
                                text = "SEE REVERSE (PAGE 2)",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFE2E8F0))

                    Text(
                        text = "1. Customer assumes full responsibility to check all goods upon pickup, and keep items undamaged.",
                        fontSize = 8.sp,
                        color = Color(0xFF334155),
                        lineHeight = 11.5.sp
                    )

                    Text(
                        text = "2. Full 14-Section Suit Hire Terms & Conditions including Cancellation Policy, Care & Responsibility, Damage Waiver, Exchange Policy, and Fitting Schedule are printed in full on Page 2 (Reverse Side).",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFFB45309),
                        lineHeight = 11.5.sp
                    )
                }
            }

            ContinuousPaperSprocketMargin()
        }
    }
}

@Composable
fun A4DocketBackPageSheet(
    order: BookingOrder,
    cartItems: List<CartItem> = emptyList()
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("a4_docket_back_page_sheet"),
        shape = RoundedCornerShape(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 650.dp)
        ) {
            ContinuousPaperSprocketMargin()

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Title Banner for Terms & Conditions
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0F172A))
                        .padding(vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "SUIT HIRE TERMS AND CONDITIONS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = 0.8.sp
                    )
                }

                // 1. Rental Period
                TermsSectionHeader("1. Rental Period")
                TermsText("Standard rental period is 3 days including the event day. Extended rentals available upon request with additional charges.")

                // 2. Confirming Your Order Details
                TermsSectionHeader("2. Confirming Your Order Details")
                TermsText("To ensure absolute precision, please take a moment to review your enclosed order summary. Pay close attention to dates, names, and all suit details, including styles and colours. Should you spot any discrepancies, contact us immediately to all our local stores so we can make it right.")

                // 3. Fitting Experience and Collection
                TermsSectionHeader("3. Fitting Experience and Collection")
                TermsText("Fittings are recommended and can be scheduled during business hours. All fittings are conducted by private appointment to provide you with our team's undivided attention. To ensure a focused and efficient experience for everyone, we recommend a maximum of three members of your party trying on suits during a single appointment. We encourage you to book your fittings well in advance to secure your preferred times.\n\nSuits must be collected 1-2 days before your event.")

                ImportantCalloutBox(
                    title = "Important:",
                    text = "Before you collect your suit, we kindly ask that you inspect it thoroughly. Please note that we cannot take responsibility for any sizing, colour, or style issues once you leave our store.",
                    bulletPoints = listOf(
                        "Keep suits in protective garment bags when not worn",
                        "Avoid smoking, eating, or drinking while wearing the suit",
                        "Report any damage immediately",
                        "Do not attempt to clean or alter the garment"
                    )
                )

                // 4. Care and Responsibility
                TermsSectionHeader("4. Care and Responsibility")
                TermsText("You are responsible for the care and condition of the hired suit during the rental period:")

                ImportantCalloutBox(
                    title = "Important:",
                    text = "All suits are dry cleaned between rentals. Please inspect your hire upon collection and report any issues immediately.",
                    bulletPoints = emptyList()
                )

                // 5. Suit Collection and Returns
                TermsSectionHeader("5. Suit Collection and Returns")
                TermsText("We understand that logistics can be challenging near your event date. We offer flexible and convenient collection and return options from our boutique. Full details regarding your specific collection and return schedule will be communicated to you closer to the time.")

                // 6. Damage and Loss
                TermsSectionHeader("6. Damage and Loss")
                TermsText("For complete peace of mind, we offer an optional Damage Waiver. For a single fee of £10.99 per person, each outfit is covered for up to £600 worth of accidental damage. Accidents happen, and this protects you from potentially costly replacement fees (for context, a single suit jacket can cost over £350 to replace). Please call us if you wish to add this to your order or confirm if it is already included.")

                // 7. Cancellation Policy
                TermsSectionHeader("7. Cancellation Policy")

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFCBD5E1), RoundedCornerShape(4.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E293B))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Notice Period", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                        Text("Refund Amount", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1.2f))
                    }
                    HorizontalDivider(color = Color(0xFFCBD5E1))
                    CancellationRow("More than 7 days", "Full refund (minus a £25 booking fee)", isEven = true)
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    CancellationRow("3 to 7 days", "50% refund", isEven = false)
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    CancellationRow("Less than 3 days", "No refund", isEven = true)
                    HorizontalDivider(color = Color(0xFFE2E8F0))
                    CancellationRow("Same day of hire or after", "No refund for any reason", isEven = false)
                }

                TermsText("No refund issues for any reason on the same day of hire or after it. Please check or change your hired suit before you collect.")

                ImportantCalloutBox(
                    title = "Important:",
                    text = "No refund will be given once alterations have been completed, for any reason. Please ensure you are entirely satisfied with all measurements and specifications before any alterations commence.",
                    bulletPoints = emptyList()
                )

                // 8. Liability
                TermsSectionHeader("8. Liability")
                TermsText("Our liability is limited to the rental fee paid. We are not responsible for any consequential damages or losses arising from the hire of our garments.")

                // 9. Colour Discrepancy
                TermsSectionHeader("9. Colour Discrepancy")
                TermsText("Please note that the ex-hire suits may have slight colour variations. Additionally, there might be some stains, minor damage, or other small issues that can be addressed or replaced. We kindly ask you to inspect the suits thoroughly before you collect them.")

                // 10. Purchase Opportunity
                TermsSectionHeader("10. Purchase Opportunity")
                TermsText("There is an opportunity to purchase the ex-hire suits at a reduced price. If you are interested, please consult with a team member for further information.")

                // 11. Payment Confirmation
                TermsSectionHeader("11. Payment Confirmation")
                TermsText("Your payment we took it as a signature that you are happy with the order and strictly no refund once you leave the shop.")

                // 12. Item Condition & Inspection
                TermsSectionHeader("12. Item Condition & Inspection")
                TermsText("All rental items undergo a thorough inspection prior to dispatch. As our inventory consists of high-quality hire garments and items, slight wear and tear—including minor fading, subtle fabric blemishes, or negligible flaws—may occur and are considered normal characteristics of rental stock.")

                // 13. Inspection Upon Receipt & Exchange Policy
                TermsSectionHeader("13. Inspection Upon Receipt & Exchange Policy")
                TermsText("If the condition of any hired item does not meet your expectations upon receipt, you may request an exchange under the following conditions:")
                Column(
                    modifier = Modifier.padding(start = 4.dp, top = 1.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Text("• ", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))) { append("Notice Period: ") }
                                append("Exchange requests must be submitted at least three (3) days prior to your scheduled event date.")
                            },
                            fontSize = 8.sp,
                            color = Color(0xFF334155),
                            lineHeight = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Text("• ", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))) { append("Availability: ") }
                                append("Exchanges are subject to current inventory availability.")
                            },
                            fontSize = 8.sp,
                            color = Color(0xFF334155),
                            lineHeight = 11.sp
                        )
                    }
                    Row(verticalAlignment = Alignment.Top) {
                        Text("• ", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Text(
                            buildAnnotatedString {
                                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))) { append("Difference in Value: ") }
                                append("If exchanging for an item of higher value, the customer is responsible for paying the price difference. If exchanging for an item of lower value, store credit may be issued in accordance with our general refund policy.")
                            },
                            fontSize = 8.sp,
                            color = Color(0xFF334155),
                            lineHeight = 11.sp
                        )
                    }
                }

                // 14. Retail Purchase Alternative
                TermsSectionHeader("14. Retail Purchase Alternative")
                TermsText("Should you prefer brand-new items rather than hired inventory, you may elect to purchase replacement items directly from our retail store, subject to stock availability and standard retail pricing.")

                HorizontalDivider(color = Color(0xFFE2E8F0), modifier = Modifier.padding(vertical = 3.dp))

                // Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "ELBE WEYBRIDGE  •  ELBE KINGSTON  •  ELBE MAYFAIR",
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = "Official Customer Copy • Suit Hire Terms & Conditions Enclosed",
                            fontSize = 7.5.sp,
                            color = Color(0xFF64748B)
                        )
                    }

                    Text(
                        text = "elbe.uk",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFB45309)
                    )
                }
            }

            ContinuousPaperSprocketMargin()
        }
    }
}

@Composable
private fun TermsSectionHeader(title: String) {
    Text(
        text = title,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        fontFamily = FontFamily.SansSerif,
        color = Color(0xFF0F172A),
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun TermsText(text: String) {
    Text(
        text = text,
        fontSize = 8.5.sp,
        color = Color(0xFF334155),
        lineHeight = 12.sp,
        fontFamily = FontFamily.SansSerif
    )
}

@Composable
private fun ImportantCalloutBox(
    title: String,
    text: String,
    bulletPoints: List<String>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFFFFBEB))
            .border(1.dp, Color(0xFFF59E0B), RoundedCornerShape(4.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = "Important",
                tint = Color(0xFFB45309),
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFB45309)
            )
        }
        Text(
            text = text,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF78350F),
            lineHeight = 12.sp
        )
        if (bulletPoints.isNotEmpty()) {
            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(start = 4.dp, top = 2.dp)
            ) {
                bulletPoints.forEach { point ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text("• ", fontSize = 8.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                        Text(point, fontSize = 8.5.sp, color = Color(0xFF78350F), lineHeight = 11.5.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun CancellationRow(
    noticePeriod: String,
    refundAmount: String,
    isEven: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isEven) Color(0xFFF8FAFC) else Color.White)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Text(
            text = noticePeriod,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF0F172A),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = refundAmount,
            fontSize = 8.5.sp,
            color = Color(0xFF334155),
            modifier = Modifier.weight(1.2f)
        )
    }
}

@Composable
fun ContinuousPaperSprocketMargin() {
    Column(
        modifier = Modifier
            .width(22.dp)
            .fillMaxHeight()
            .background(Color(0xFFF1F5F9))
            .padding(vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        repeat(14) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF334155))
            )
        }
    }
}

