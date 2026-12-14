package com.example.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingOrder
import com.example.ui.components.ElbeSearchBar
import com.example.ui.theme.*
import org.json.JSONArray

@Composable
fun OrderHistoryView(
    ordersList: List<BookingOrder>,
    onPrintReceipt: (BookingOrder) -> Unit,
    onProcessRefund: (orderId: String, amount: Double, reason: String, method: String) -> Unit,
    onUpdatePickupStatus: (orderId: String, isPickedUp: Boolean, pickupStatus: String) -> Unit,
    onUpdateOrderStatus: (orderId: String, isReturned: Boolean, status: String) -> Unit,
    onVerifyManagerPin: (String) -> Boolean = { true },
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTab by remember { mutableStateOf("ALL") } // ALL, HIRED, TAILOR_MADE, PURCHASED, UNRETURNED

    // Refund Dialog State
    var refundingOrder by remember { mutableStateOf<BookingOrder?>(null) }
    var refundAmountInput by remember { mutableStateOf("") }
    var refundReasonInput by remember { mutableStateOf("Customer Return / Cancellation") }
    var refundMethodInput by remember { mutableStateOf("Original Card") }
    var showManagerAuthForRefund by remember { mutableStateOf(false) }

    val filteredOrders = ordersList.filter { order ->
        val matchesSearch = searchQuery.isBlank() ||
                order.id.contains(searchQuery, ignoreCase = true) ||
                order.customerName.contains(searchQuery, ignoreCase = true) ||
                order.customerPhone.contains(searchQuery, ignoreCase = true)

        val matchesTab = when (selectedFilterTab) {
            "HIRED" -> order.orderType.equals("Hire", ignoreCase = true) || order.hireStatus.contains("Hire", ignoreCase = true)
            "TAILOR_MADE" -> order.orderType.equals("Tailor Made", ignoreCase = true) || order.hireStatus.contains("Tailor", ignoreCase = true)
            "PURCHASED" -> order.orderType.equals("Purchased", ignoreCase = true) || order.hireStatus.equals("Purchased", ignoreCase = true)
            "UNRETURNED" -> !order.isReturned && !order.orderType.equals("Purchased", ignoreCase = true)
            else -> true
        }
        matchesSearch && matchesTab
    }

    // KPI Metrics
    val totalOrdersCount = ordersList.size
    val totalRevenue = ordersList.sumOf { it.amountPaid }
    val activeHiredCount = ordersList.count { !it.isReturned && (it.orderType.equals("Hire", ignoreCase = true) || it.hireStatus.contains("Hire", ignoreCase = true)) }
    val unreturnedCount = ordersList.count { !it.isReturned && !it.orderType.equals("Purchased", ignoreCase = true) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KPI Summary Header Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            KpiMetricCard(
                title = "Total Orders",
                value = "$totalOrdersCount",
                icon = Icons.Default.ReceiptLong,
                color = DarkSidebarBg,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = "Total Collected",
                value = "£${"%.2f".format(totalRevenue)}",
                icon = Icons.Default.Payments,
                color = GoldPrimary,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = "Active Hired Suits",
                value = "$activeHiredCount",
                icon = Icons.Default.CalendarMonth,
                color = StatusBlue,
                modifier = Modifier.weight(1f)
            )
            KpiMetricCard(
                title = "Unreturned Suits",
                value = "$unreturnedCount",
                icon = Icons.Default.Warning,
                color = if (unreturnedCount > 0) StatusRed else StatusGreen,
                modifier = Modifier.weight(1f)
            )
        }

        // Search & Filter Toolbar Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.cardColors(containerColor = LightCardBg),
            border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ORDER & PURCHASE TRANSACTION HISTORY",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )

                    ElbeSearchBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Search Order ID, Customer, Phone...",
                        modifier = Modifier.width(320.dp),
                        testTag = "search_orders_input"
                    )
                }

                // Filter Tabs Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChipTile("ALL", "All Orders", selectedFilterTab) { selectedFilterTab = it }
                    FilterChipTile("HIRED", "Hired / Rental Suits", selectedFilterTab) { selectedFilterTab = it }
                    FilterChipTile("TAILOR_MADE", "Tailor Made Suits", selectedFilterTab) { selectedFilterTab = it }
                    FilterChipTile("PURCHASED", "Retail Purchases", selectedFilterTab) { selectedFilterTab = it }
                    FilterChipTile("UNRETURNED", "🚩 Unreturned Flagged", selectedFilterTab) { selectedFilterTab = it }
                }
            }
        }

        // Orders List
        if (filteredOrders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LightCardBg)
                    .border(1.dp, LightCardBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No orders found matching the criteria.",
                    fontSize = 13.sp,
                    color = TextDarkSecondary
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    OrderHistoryCard(
                        order = order,
                        isCashier = isCashier,
                        onPrintReceipt = { onPrintReceipt(order) },
                        onRefundClick = {
                            refundingOrder = order
                            refundAmountInput = order.amountPaid.toString()
                        },
                        onUpdatePickupStatus = onUpdatePickupStatus,
                        onUpdateOrderStatus = onUpdateOrderStatus
                    )
                }
            }
        }
    }

    // Process Refund Dialog
    if (refundingOrder != null) {
        AlertDialog(
            onDismissRequest = { refundingOrder = null },
            title = { Text("Process Order Refund (${refundingOrder!!.id})", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Customer: ${refundingOrder!!.customerName}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    Text("Original Paid: £${"%.2f".format(refundingOrder!!.amountPaid)}", fontSize = 12.sp, color = TextDarkSecondary)

                    OutlinedTextField(
                        value = refundAmountInput,
                        onValueChange = { refundAmountInput = it },
                        label = { Text("Refund Amount (£)") },
                        modifier = Modifier.fillMaxWidth().testTag("refund_amount_input"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = refundReasonInput,
                        onValueChange = { refundReasonInput = it },
                        label = { Text("Reason for Refund") },
                        modifier = Modifier.fillMaxWidth().testTag("refund_reason_input"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = refundAmountInput.toDoubleOrNull() ?: 0.0
                        if (amount <= 0.0) return@Button

                        if (isCashier) {
                            showManagerAuthForRefund = true
                        } else {
                            onProcessRefund(refundingOrder!!.id, amount, refundReasonInput, refundMethodInput)
                            refundingOrder = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed, contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_process_refund_button")
                ) {
                    Text(if (isCashier) "REQUEST MANAGER APPROVAL" else "CONFIRM REFUND", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { refundingOrder = null }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }

    if (showManagerAuthForRefund && refundingOrder != null) {
        val amount = refundAmountInput.toDoubleOrNull() ?: 0.0
        com.example.ui.dialogs.ManagerAuthModal(
            actionTitle = "Manager Refund Authorization",
            actionDescription = "Issuing refunds requires manager authorization. Please have a manager enter their PIN to authorize a £${String.format(java.util.Locale.UK, "%.2f", amount)} refund for Order #${refundingOrder!!.id}.",
            onDismiss = { showManagerAuthForRefund = false },
            onAuthorize = { pin -> onVerifyManagerPin(pin) },
            onSuccess = {
                onProcessRefund(refundingOrder!!.id, amount, refundReasonInput, refundMethodInput)
                refundingOrder = null
                showManagerAuthForRefund = false
            }
        )
    }
}

@Composable
private fun KpiMetricCard(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = LightCardBg),
        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.15f)
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = color, modifier = Modifier.padding(8.dp).size(20.dp))
            }
            Column {
                Text(text = title, fontSize = 10.sp, color = TextDarkSecondary, fontWeight = FontWeight.SemiBold)
                Text(text = value, fontSize = 15.sp, color = TextDarkPrimary, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FilterChipTile(
    id: String,
    label: String,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    val isSelected = id == selectedId
    Surface(
        color = if (isSelected) DarkSidebarBg else LightContentBg,
        shape = RoundedCornerShape(6.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, if (isSelected) GoldPrimary else LightCardBorder),
        modifier = Modifier
            .clickable { onSelect(id) }
            .testTag("filter_chip_$id")
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) GoldPrimary else TextDarkSecondary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun OrderHistoryCard(
    order: BookingOrder,
    isCashier: Boolean,
    onPrintReceipt: () -> Unit,
    onRefundClick: () -> Unit,
    onUpdatePickupStatus: (String, Boolean, String) -> Unit,
    onUpdateOrderStatus: (String, Boolean, String) -> Unit
) {
    val isFlaggedUnreturned = !order.isReturned && !order.orderType.equals("Purchased", ignoreCase = true)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_history_card_${order.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = LightCardBg),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isFlaggedUnreturned) StatusRed.copy(alpha = 0.8f) else LightCardBorder
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Text(text = order.id, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)

                    Surface(
                        color = when {
                            order.hireStatus.contains("Refund", ignoreCase = true) -> StatusRed.copy(alpha = 0.15f)
                            order.isReturned || order.orderType.equals("Purchased", ignoreCase = true) -> StatusGreen.copy(alpha = 0.15f)
                            else -> GoldPrimary.copy(alpha = 0.2f)
                        },
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = order.hireStatus.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                order.hireStatus.contains("Refund", ignoreCase = true) -> StatusRed
                                order.isReturned || order.orderType.equals("Purchased", ignoreCase = true) -> StatusGreen
                                else -> GoldGradientEnd
                            },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (!order.orderType.equals("Purchased", ignoreCase = true)) {
                        Surface(
                            color = if (order.isPickedUp) StatusGreen.copy(alpha = 0.15f) else StatusYellow.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (order.isPickedUp) "PICKED UP ✓" else "PENDING PICKUP",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (order.isPickedUp) StatusGreen else StatusYellow,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (isFlaggedUnreturned) {
                        Surface(color = StatusRed, shape = RoundedCornerShape(4.dp)) {
                            Text(
                                text = "🚩 UNRETURNED SUIT",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "Paid: £${"%.2f".format(order.amountPaid)} / Total: £${"%.2f".format(order.totalCost)}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldGradientEnd
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(text = "Customer: ${order.customerName} (${order.customerPhone})", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDarkPrimary)
                    Text(text = "Store: ${order.storeLocation} • Cashier: ${order.cashierName}", fontSize = 10.sp, color = TextDarkSecondary)
                    Text(text = "Dates: ${order.dateRange} • Pickup: ${order.pickupDate} • Return: ${order.returnDate}", fontSize = 10.sp, color = TextDarkSecondary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onPrintReceipt,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSidebarBg, contentColor = GoldPrimary),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("print_receipt_${order.id}")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = "Receipt", modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("RECEIPT", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    if (!order.orderType.equals("Purchased", ignoreCase = true)) {
                        if (!isCashier) {
                            Button(
                                onClick = {
                                    val nextPicked = !order.isPickedUp
                                    onUpdatePickupStatus(order.id, nextPicked, if (nextPicked) "Picked Up" else "Pending Pickup")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (order.isPickedUp) StatusGreen else DarkSidebarBg,
                                    contentColor = if (order.isPickedUp) Color.White else GoldPrimary
                                ),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("toggle_pickup_${order.id}")
                            ) {
                                Text(if (order.isPickedUp) "PICKED UP ✓" else "MARK PICKED UP", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    onUpdateOrderStatus(order.id, !order.isReturned, if (!order.isReturned) "Returned & Checked" else "Active Hired")
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (order.isReturned) StatusGreen else GoldPrimary,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("toggle_return_${order.id}")
                            ) {
                                Text(if (order.isReturned) "RETURNED ✓" else "MARK RETURNED", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Surface(
                                color = if (order.isPickedUp) StatusGreen.copy(alpha = 0.15f) else DarkSidebarBg,
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (order.isPickedUp) StatusGreen.copy(alpha = 0.5f) else TextGrayMuted.copy(alpha = 0.4f)),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (order.isPickedUp) "PICKED UP ✓" else "AWAITING PICKUP 🔒",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (order.isPickedUp) StatusGreen else TextDarkSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }

                            Surface(
                                color = if (order.isReturned) StatusGreen.copy(alpha = 0.15f) else GoldPrimary.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (order.isReturned) StatusGreen.copy(alpha = 0.5f) else GoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.padding(vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (order.isReturned) "RETURNED ✓" else "ACTIVE HIRED 🔒",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (order.isReturned) StatusGreen else GoldPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Refund action is accessible to Cashiers but strictly gated by Manager Authorization
                    OutlinedButton(
                        onClick = onRefundClick,
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, StatusRed),
                        modifier = Modifier.testTag("refund_button_${order.id}")
                    ) {
                        Text(if (isCashier) "REFUND (AUTH)" else "REFUND", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = StatusRed)
                    }
                }
            }

            // Cart Items Summary
            val itemsSummary = try {
                val jsonArray = JSONArray(order.itemsJson)
                val list = mutableListOf<String>()
                for (i in 0 until jsonArray.length()) {
                    val obj = jsonArray.getJSONObject(i)
                    list.add("${obj.optString("name")} (${obj.optString("selectedSize")})")
                }
                list.joinToString(", ")
            } catch (e: Exception) {
                "Itemized details available on receipt"
            }

            Surface(
                color = LightContentBg,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "📦 Items: $itemsSummary",
                    fontSize = 11.sp,
                    color = TextDarkSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}
