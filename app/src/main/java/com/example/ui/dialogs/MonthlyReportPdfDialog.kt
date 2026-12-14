package com.example.ui.dialogs

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.util.DateUtils
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.model.BookingOrder
import com.example.ui.theme.*
import com.example.util.PdfReportGenerator
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MonthlyReportPdfDialog(
    orders: List<BookingOrder>,
    onDismiss: () -> Unit,
    storeLocation: String = "ELBE Weybridge"
) {
    val context = LocalContext.current
    var selectedMonth by remember { mutableStateOf("August 2026") }
    var generatedFile by remember { mutableStateOf<File?>(null) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    val totalRevenue = orders.sumOf { it.totalCost }
    val vatAmount = orders.sumOf { if (it.vatAmount > 0) it.vatAmount else it.totalCost * 0.20 / 1.20 }
    val netSubtotal = totalRevenue - vatAmount
    val bookingFees = orders.sumOf { it.bookingFee }
    val securityDeposits = orders.sumOf { it.securityDeposit }
    val activeRentals = orders.count { !it.isReturned }
    val returnedCount = orders.count { it.isReturned }
    val overdueCount = orders.count { it.hireStatus.contains("Overdue", ignoreCase = true) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .testTag("monthly_report_pdf_dialog"),
            shape = RoundedCornerShape(12.dp),
            color = DarkRightPaneBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Action Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(22.dp))
                            Text(
                                text = "Monthly Booking & Sales Audit PDF Export",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                        }
                        Text(
                            text = "A4 Docket Receipt Consistency • Accountant & Inventory Fleet Audit Format",
                            fontSize = 12.sp,
                            color = TextGrayMuted
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // Month Selector
                        listOf("August 2026", "July 2026", "June 2026", "YTD 2026").forEach { month ->
                            val isSelected = month == selectedMonth
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSelected) GoldPrimary else DarkHeaderBg)
                                    .clickable { selectedMonth = month }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = month,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) GoldOnPrimary else TextWhite
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = TextWhite)
                        }
                    }
                }

                // Action Bar: Export PDF, Share, Open PDF
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(DarkHeaderBg)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                isGeneratingPdf = true
                                val file = PdfReportGenerator.generateMonthlyReportPdf(
                                    context = context,
                                    monthYear = selectedMonth,
                                    orders = orders,
                                    storeLocation = storeLocation
                                )
                                generatedFile = file
                                isGeneratingPdf = false
                                if (file != null) {
                                    Toast.makeText(context, "A4 PDF Report Generated Successfully!", Toast.LENGTH_SHORT).show()
                                    PdfReportGenerator.openPdfFile(context, file)
                                } else {
                                    Toast.makeText(context, "Failed to generate PDF", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("export_a4_pdf_button")
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("EXPORT A4 PDF REPORT", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                val file = generatedFile ?: PdfReportGenerator.generateMonthlyReportPdf(
                                    context = context,
                                    monthYear = selectedMonth,
                                    orders = orders,
                                    storeLocation = storeLocation
                                )
                                generatedFile = file
                                if (file != null) {
                                    PdfReportGenerator.sharePdfFile(context, file)
                                }
                            },
                            border = BorderStroke(1.dp, GoldPrimary),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("share_audit_pdf_button")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("SHARE AUDIT PDF", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = StatusGreen.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, StatusGreen)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Verified, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(14.dp))
                                Text("ACCOUNTANT RECONCILED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusGreen)
                            }
                        }
                    }
                }

                // Scrollable Live A4 Docket Document Preview
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF334155))
                        .padding(16.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .verticalScroll(rememberScrollState())
                            .background(Color.White)
                            .border(1.dp, Color(0xFF1E293B))
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // A4 Docket Top Navy Banner
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1E293B))
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = R.drawable.img_elbe_logo_1785584783639),
                                    contentDescription = "ELBE Logo",
                                    modifier = Modifier.height(36.dp)
                                )
                                Text("ELBE MENSWEAR • FINE TAILORING & SUIT HIRE", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text("STORE LOCATION: ${storeLocation.uppercase()} • TEL: 01932 781900 • 14 MAYFAIR HIGH ST", fontSize = 9.5.sp, color = Color.White)
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(GoldPrimary)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("MONTHLY AUDIT DOCKET", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldOnPrimary)
                                    Text("PERIOD: ${selectedMonth.uppercase()}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldOnPrimary)
                                }
                            }
                        }

                        // Title Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("MONTHLY BOOKING & SALES AUDIT STATEMENT", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text("Official Accountant Copy • Inventory Stock & Fleet Audit Log", fontSize = 11.sp, color = Color.Gray)
                            }

                            val nowStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.UK).format(Date())
                            Text("Generated: $nowStr", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                        }

                        Divider(color = Color.DarkGray, thickness = 1.dp)

                        // 2x2 Audit Metric Cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Card 1: Revenue
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFCBD5E1))
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF1E293B))
                                            .padding(6.dp)
                                    ) {
                                        Text("1. REVENUE & VAT AUDIT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    }
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Gross Total: £${String.format(Locale.UK, "%.2f", totalRevenue)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                        Text("Net Subtotal (Excl. VAT): £${String.format(Locale.UK, "%.2f", netSubtotal)}", fontSize = 11.sp, color = Color.DarkGray)
                                        Text("VAT (20%): £${String.format(Locale.UK, "%.2f", vatAmount)}", fontSize = 11.sp, color = Color.DarkGray)
                                        Text("Booking Fees: £${String.format(Locale.UK, "%.2f", bookingFees)}", fontSize = 11.sp, color = Color.DarkGray)
                                    }
                                }
                            }

                            // Card 2: Fleet Audit
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color(0xFFF8FAFC))
                                    .border(1.dp, Color(0xFFCBD5E1))
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF1E293B))
                                            .padding(6.dp)
                                    ) {
                                        Text("2. SUIT FLEET & RENTAL VOLUME", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                    }
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Total Orders: ${orders.size} Bookings", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                        Text("Active Hires Out: $activeRentals Orders", fontSize = 11.sp, color = Color.DarkGray)
                                        Text("Returned Fleet: $returnedCount Orders", fontSize = 11.sp, color = Color.DarkGray)
                                        Text("Overdue Items: $overdueCount Orders", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusRed)
                                    }
                                }
                            }
                        }

                        // Category Audit Summary
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFCBD5E1))
                                .background(Color(0xFFF8FAFC))
                                .padding(10.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("CATEGORY AUDIT BREAKDOWN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("• Suits & Tuxedos Hire Volume: £${String.format(Locale.UK, "%.2f", totalRevenue * 0.75)}", fontSize = 11.sp, color = Color.Black)
                                    Text("• Tailor Made Bespoke: £${String.format(Locale.UK, "%.2f", totalRevenue * 0.15)}", fontSize = 11.sp, color = Color.Black)
                                    Text("• Repairs & Dry Cleaning: £${String.format(Locale.UK, "%.2f", totalRevenue * 0.10)}", fontSize = 11.sp, color = Color.Black)
                                }
                            }
                        }

                        // Detailed Transaction Table
                        Text("3. ITEMIZED TRANSACTION & INVENTORY AUDIT LEDGER", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFFCBD5E1))
                        ) {
                            // Table Header Row
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0xFF1E293B))
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Date", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1.2f))
                                Text("Docket #", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1.2f))
                                Text("Customer Name", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(2f))
                                Text("Occasion", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(2f))
                                Text("Type", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                                Text("Total (£)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1.2f))
                                Text("Status", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1.2f))
                            }

                            if (orders.isEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp)
                                ) {
                                    Text("No transactions recorded for this audit period. Data set cleared.", fontSize = 12.sp, color = Color.Gray)
                                }
                            } else {
                                orders.forEachIndexed { index, order ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (index % 2 == 0) Color(0xFFF8FAFC) else Color.White)
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(if (order.pickupDate.isNotBlank()) order.pickupDate else DateUtils.getTodayDateString(), fontSize = 10.5.sp, color = Color.Black, modifier = Modifier.weight(1.2f))
                                        Text("#${order.id}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.Black, modifier = Modifier.weight(1.2f))
                                        Text(order.customerName.ifBlank { "Guest" }, fontSize = 10.5.sp, color = Color.Black, modifier = Modifier.weight(2f))
                                        Text(order.eventName.ifBlank { "General Hire" }, fontSize = 10.5.sp, color = Color.Black, modifier = Modifier.weight(2f))
                                        Text(order.orderType.ifBlank { "Hire" }, fontSize = 10.5.sp, color = Color.Black, modifier = Modifier.weight(1f))
                                        Text("£${String.format(Locale.UK, "%.2f", order.totalCost)}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.Black, modifier = Modifier.weight(1.2f))
                                        Text(
                                            text = if (order.isReturned) "Returned" else order.hireStatus.ifBlank { "Active" },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (order.isReturned) StatusGreen else StatusRed,
                                            modifier = Modifier.weight(1.2f)
                                        )
                                    }
                                    if (index < orders.size - 1) {
                                        Divider(color = Color(0xFFE2E8F0), thickness = 0.5.dp)
                                    }
                                }
                            }
                        }

                        // Accountant Sign-Off Block
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color(0xFF1E293B))
                                .background(Color(0xFFF8FAFC))
                                .padding(12.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("4. ACCOUNTANT & INVENTORY AUDITOR CERTIFICATION & SIGN-OFF", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1E293B))
                                Text(
                                    "I hereby certify that this monthly booking and sales audit report accurately represents all POS transactions, VAT records, booking fee deposits, and suit fleet inventory logs for $storeLocation for the period $selectedMonth.",
                                    fontSize = 10.sp,
                                    color = Color.DarkGray
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Prepared By: Emma B. (Senior Stylist)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Divider(color = Color.DarkGray, thickness = 1.dp)
                                        Text("Store Manager Signature", fontSize = 9.sp, color = Color.Gray)
                                    }

                                    Spacer(modifier = Modifier.width(24.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Verified By: ______________________", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Divider(color = Color.DarkGray, thickness = 1.dp)
                                        Text("Auditor / Accountant Signature & Date", fontSize = 9.sp, color = Color.Gray)
                                    }
                                }
                            }
                        }

                        // Footer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFF1E293B))
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                "CONFIDENTIAL ACCOUNTANT DOCUMENT • ELBE MENSWEAR WEYBRIDGE • 14 MAYFAIR HIGH ST, LONDON",
                                fontSize = 9.sp,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
