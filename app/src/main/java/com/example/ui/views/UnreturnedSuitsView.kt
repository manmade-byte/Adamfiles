package com.example.ui.views

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingOrder
import com.example.ui.components.AppImage
import com.example.ui.components.ElbeSearchBar
import com.example.ui.theme.*
import com.example.util.DateUtils
import org.json.JSONArray

@Composable
fun UnreturnedSuitsView(
    ordersList: List<BookingOrder>,
    onUpdateOrderStatus: (String, Boolean, String) -> Unit,
    onUpdateOrderPickupStatus: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onPrintReceipt: (BookingOrder) -> Unit,
    onNavigateToSuitHire: () -> Unit,
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    // Filters: ALL, SCHEDULED_PICKUP, OVERDUE, DUE_TODAY, ON_LOAN
    var filterStatus by remember { mutableStateOf("ALL") }
    var sortOldestFirst by remember { mutableStateOf(true) } // Chronological transaction date/time
    var orderToConfirmReturn by remember { mutableStateOf<BookingOrder?>(null) }
    var orderToConfirmPickup by remember { mutableStateOf<BookingOrder?>(null) }

    // Filter to all unreturned rental suits including scheduled for pickup
    val unreturnedOrders = remember(ordersList) {
        ordersList.filter { order ->
            !order.isReturned &&
            (order.orderType.equals("Hire", ignoreCase = true) ||
             order.hireStatus.contains("Hire", ignoreCase = true) ||
             order.hireStatus.contains("Pickup", ignoreCase = true) ||
             order.hireStatus.contains("Overdue", ignoreCase = true) ||
             order.pickupStatus.contains("Pending", ignoreCase = true) ||
             !order.orderType.equals("Purchased", ignoreCase = true))
        }
    }

    // Metric counts
    val scheduledPickupCount = remember(unreturnedOrders) {
        unreturnedOrders.count {
            !it.isPickedUp ||
            it.pickupStatus.contains("Pending", ignoreCase = true) ||
            it.hireStatus.contains("Pickup", ignoreCase = true)
        }
    }

    val onLoanCount = remember(unreturnedOrders) {
        unreturnedOrders.count {
            it.isPickedUp && !it.hireStatus.contains("Overdue", ignoreCase = true) && !DateUtils.isDatePast(it.returnDate)
        }
    }

    val overdueCount = remember(unreturnedOrders) {
        unreturnedOrders.count {
            it.isPickedUp && (it.hireStatus.contains("Overdue", ignoreCase = true) || DateUtils.isDatePast(it.returnDate))
        }
    }

    val dueTodayCount = remember(unreturnedOrders) {
        unreturnedOrders.count {
            it.isPickedUp && DateUtils.isDateToday(it.returnDate)
        }
    }

    val totalDepositsHeld = remember(unreturnedOrders) {
        unreturnedOrders.sumOf { it.securityDeposit }
    }

    // Filtered & Chronologically Sorted List by transaction date/time
    val displayedOrders = remember(unreturnedOrders, searchQuery, filterStatus, sortOldestFirst) {
        var list = unreturnedOrders

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            list = list.filter {
                it.customerName.lowercase().contains(q) ||
                it.customerPhone.contains(q) ||
                it.id.lowercase().contains(q) ||
                it.eventName.lowercase().contains(q) ||
                it.itemsJson.lowercase().contains(q)
            }
        }

        list = when (filterStatus) {
            "SCHEDULED_PICKUP" -> list.filter {
                !it.isPickedUp ||
                it.pickupStatus.contains("Pending", ignoreCase = true) ||
                it.hireStatus.contains("Pickup", ignoreCase = true)
            }
            "OVERDUE" -> list.filter {
                it.isPickedUp && (it.hireStatus.contains("Overdue", ignoreCase = true) || DateUtils.isDatePast(it.returnDate))
            }
            "DUE_TODAY" -> list.filter {
                it.isPickedUp && DateUtils.isDateToday(it.returnDate)
            }
            "ON_LOAN" -> list.filter {
                it.isPickedUp && !it.hireStatus.contains("Overdue", ignoreCase = true) && !DateUtils.isDatePast(it.returnDate)
            }
            else -> list
        }

        // Chronological sorting by transaction date and time
        if (sortOldestFirst) {
            list.sortedBy { it.createdAtTimestamp }
        } else {
            list.sortedByDescending { it.createdAtTimestamp }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Header Banner
        Surface(
            color = DarkHeaderBg,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = "UNRETURNED & SCHEDULED PICK UP",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite,
                            letterSpacing = 1.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Synced chronological tracking of all suits scheduled for customer pickup and active hired garments on loan",
                        fontSize = 12.sp,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }

        // Summary Statistics Cards (Visually Prominent)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Total Active
            MetricCard(
                title = "TOTAL TRACKED",
                value = "${unreturnedOrders.size} Suits",
                subtitle = "Pickups & On-Loan",
                icon = Icons.Default.Checkroom,
                containerColor = Color.White,
                accentColor = Color(0xFF1E293B),
                modifier = Modifier.weight(1f),
                onClick = { filterStatus = "ALL" }
            )

            // Scheduled Pickups (NEW)
            MetricCard(
                title = "SCHEDULED PICKUPS",
                value = "$scheduledPickupCount Pickups",
                subtitle = if (scheduledPickupCount > 0) "Awaiting collection" else "Zero pending",
                icon = Icons.Default.LocalShipping,
                containerColor = if (scheduledPickupCount > 0) Color(0xFFEFF6FF) else Color.White,
                accentColor = if (scheduledPickupCount > 0) Color(0xFF2563EB) else Color(0xFF64748B),
                borderColor = if (scheduledPickupCount > 0) Color(0xFF3B82F6) else LightCardBorder,
                modifier = Modifier.weight(1f),
                onClick = { filterStatus = "SCHEDULED_PICKUP" }
            )

            // Active On Loan
            MetricCard(
                title = "ACTIVE ON LOAN",
                value = "$onLoanCount Out",
                subtitle = "With customer on schedule",
                icon = Icons.Default.CheckCircle,
                containerColor = Color.White,
                accentColor = Color(0xFF059669),
                modifier = Modifier.weight(1f),
                onClick = { filterStatus = "ON_LOAN" }
            )

            // Overdue indicator
            MetricCard(
                title = "OVERDUE SUITS",
                value = "$overdueCount Overdue",
                subtitle = if (overdueCount > 0) "Immediate action required" else "Zero late returns",
                icon = Icons.Default.Warning,
                containerColor = if (overdueCount > 0) Color(0xFFFEF2F2) else Color.White,
                accentColor = if (overdueCount > 0) Color(0xFFDC2626) else Color(0xFF64748B),
                borderColor = if (overdueCount > 0) Color(0xFFEF4444) else LightCardBorder,
                modifier = Modifier.weight(1f),
                onClick = { filterStatus = "OVERDUE" }
            )

            // Due Today
            MetricCard(
                title = "DUE TODAY",
                value = "$dueTodayCount Returning",
                subtitle = "Scheduled return today",
                icon = Icons.Default.Schedule,
                containerColor = if (dueTodayCount > 0) Color(0xFFFFFBEB) else Color.White,
                accentColor = if (dueTodayCount > 0) Color(0xFFD97706) else Color(0xFF64748B),
                borderColor = if (dueTodayCount > 0) Color(0xFFF59E0B) else LightCardBorder,
                modifier = Modifier.weight(1f),
                onClick = { filterStatus = "DUE_TODAY" }
            )

            // Total Deposits Held
            MetricCard(
                title = "DEPOSITS HELD",
                value = "£${String.format("%.2f", totalDepositsHeld)}",
                subtitle = "Security bonds on account",
                icon = Icons.Default.Shield,
                containerColor = Color.White,
                accentColor = GoldPrimary,
                modifier = Modifier.weight(1f)
            )
        }

        // Search Bar and Quick Filter Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ElbeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search by customer name, phone, order #DOC, event, or garment...",
                modifier = Modifier.weight(1f),
                testTag = "unreturned_suits_search_bar"
            )

            // Quick Filter Chips
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterTabChip(
                    label = "All (${unreturnedOrders.size})",
                    isSelected = filterStatus == "ALL",
                    onClick = { filterStatus = "ALL" }
                )
                FilterTabChip(
                    label = "Scheduled Pickups ($scheduledPickupCount)",
                    isSelected = filterStatus == "SCHEDULED_PICKUP",
                    badgeColor = Color(0xFF2563EB),
                    onClick = { filterStatus = "SCHEDULED_PICKUP" }
                )
                FilterTabChip(
                    label = "Overdue ($overdueCount)",
                    isSelected = filterStatus == "OVERDUE",
                    badgeColor = Color(0xFFDC2626),
                    onClick = { filterStatus = "OVERDUE" }
                )
                FilterTabChip(
                    label = "Due Today ($dueTodayCount)",
                    isSelected = filterStatus == "DUE_TODAY",
                    badgeColor = Color(0xFFD97706),
                    onClick = { filterStatus = "DUE_TODAY" }
                )
                FilterTabChip(
                    label = "On Loan ($onLoanCount)",
                    isSelected = filterStatus == "ON_LOAN",
                    badgeColor = Color(0xFF059669),
                    onClick = { filterStatus = "ON_LOAN" }
                )
            }
        }

        // Main List (Chronologically Sorted by Transaction Date & Time)
        if (displayedOrders.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1F5F9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (unreturnedOrders.isEmpty()) "No Outstanding Suits or Pickups!" else "No matching suits found",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                    Text(
                        text = if (unreturnedOrders.isEmpty())
                            "All rental suits are returned and all scheduled pickups have been completed."
                        else
                            "Try clearing your search query or switching filters to see all outstanding suits.",
                        fontSize = 13.sp,
                        color = TextDarkSecondary
                    )

                    if (searchQuery.isNotEmpty() || filterStatus != "ALL") {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                searchQuery = ""
                                filterStatus = "ALL"
                            }
                        ) {
                            Text("Reset Filters")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(displayedOrders, key = { it.id }) { order ->
                    UnreturnedSuitCard(
                        order = order,
                        onMarkReturned = { orderToConfirmReturn = order },
                        onMarkPickedUp = { orderToConfirmPickup = order },
                        onPrintReceipt = { onPrintReceipt(order) },
                        onCallCustomer = { phone ->
                            try {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                context.startActivity(intent)
                            } catch (e: Exception) {
                                Toast.makeText(context, "Contact: $phone", Toast.LENGTH_SHORT).show()
                            }
                        },
                        userRole = userRole
                    )
                }
            }
        }
    }

    // Confirmation Modal for Marking Suit as Picked Up
    orderToConfirmPickup?.let { order ->
        AlertDialog(
            onDismissRequest = { orderToConfirmPickup = null },
            containerColor = DarkRightPaneBg,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color(0xFF3B82F6))
                    Text(
                        text = "Confirm Suit Pickup: ${order.id}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Customer: ${order.customerName}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "Garments: ${parseGarmentNames(order.itemsJson)}",
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1)
                    )
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Return Due Date: ${order.returnDate}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = "Transaction Date & Time: ${DateUtils.formatTransactionDateTime(order.createdAtTimestamp)}",
                                fontSize = 11.5.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = "Marking this suit as Picked Up transitions the order status to Active On-Loan.",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrderPickupStatus(order.id, true, "Picked Up")
                        onUpdateOrderStatus(order.id, false, "Active Hired")
                        Toast.makeText(context, "Order #${order.id} marked as Picked Up. Now Active On-Loan.", Toast.LENGTH_SHORT).show()
                        orderToConfirmPickup = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB), contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_pickup_submit_btn")
                ) {
                    Text("Confirm Customer Pickup", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToConfirmPickup = null }) {
                    Text("Cancel", color = Color(0xFF94A3B8))
                }
            }
        )
    }

    // Confirmation Modal for Marking Suit as Returned
    orderToConfirmReturn?.let { order ->
        AlertDialog(
            onDismissRequest = { orderToConfirmReturn = null },
            containerColor = DarkRightPaneBg,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981))
                    Text(
                        text = "Confirm Suit Return: ${order.id}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Customer: ${order.customerName}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Text(
                        text = "Garments: ${parseGarmentNames(order.itemsJson)}",
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1)
                    )
                    Surface(
                        color = Color(0xFF1E293B),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Security Deposit to Release: £${String.format("%.2f", order.securityDeposit)}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )
                            Text(
                                text = "Original Transaction: ${DateUtils.formatTransactionDateTime(order.createdAtTimestamp)}",
                                fontSize = 11.5.sp,
                                color = Color(0xFF94A3B8)
                            )
                            Text(
                                text = "Marking this order as returned will remove it from the Unreturned Suits tracker and release the security deposit.",
                                fontSize = 11.sp,
                                color = Color(0xFF94A3B8)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateOrderStatus(order.id, true, "Returned")
                        Toast.makeText(context, "Order #${order.id} marked as Returned. Deposit released.", Toast.LENGTH_SHORT).show()
                        orderToConfirmReturn = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF15803D), contentColor = Color.White),
                    modifier = Modifier.testTag("confirm_return_submit_btn")
                ) {
                    Text("Confirm Return & Release Deposit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { orderToConfirmReturn = null }) {
                    Text("Cancel", color = Color(0xFF94A3B8))
                }
            }
        )
    }
}

@Composable
private fun UnreturnedSuitCard(
    order: BookingOrder,
    onMarkReturned: () -> Unit,
    onMarkPickedUp: () -> Unit,
    onPrintReceipt: () -> Unit,
    onCallCustomer: (String) -> Unit,
    userRole: String = "Admin"
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    val isScheduledPickup = !order.isPickedUp ||
            order.pickupStatus.contains("Pending", ignoreCase = true) ||
            order.hireStatus.contains("Pickup", ignoreCase = true)

    val isOverdue = !isScheduledPickup && (order.hireStatus.contains("Overdue", ignoreCase = true) || DateUtils.isDatePast(order.returnDate))
    val isDueToday = !isScheduledPickup && DateUtils.isDateToday(order.returnDate)
    val daysOverdue = DateUtils.getDaysOverdue(order.returnDate)
    val daysRemaining = DateUtils.getDaysRemaining(order.returnDate)
    val garments = remember(order.itemsJson) { parseCartItems(order.itemsJson) }

    val statusBorderColor = when {
        isScheduledPickup -> Color(0xFF2563EB)
        isOverdue -> Color(0xFFEF4444)
        isDueToday -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }

    val bannerBgColor = when {
        isScheduledPickup -> Color(0xFFEFF6FF)
        isOverdue -> Color(0xFFFEF2F2)
        isDueToday -> Color(0xFFFFFBEB)
        else -> Color(0xFFF0FDF4)
    }

    val bannerTextColor = when {
        isScheduledPickup -> Color(0xFF1D4ED8)
        isOverdue -> Color(0xFFDC2626)
        isDueToday -> Color(0xFFD97706)
        else -> Color(0xFF059669)
    }

    Card(
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, statusBorderColor),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("unreturned_suit_card_${order.id}")
    ) {
        Column {
            // Prominent Status Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerBgColor)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            isScheduledPickup -> Icons.Default.LocalShipping
                            isOverdue -> Icons.Default.Warning
                            isDueToday -> Icons.Default.Schedule
                            else -> Icons.Default.CheckCircle
                        },
                        contentDescription = null,
                        tint = bannerTextColor,
                        modifier = Modifier.size(18.dp)
                    )

                    Text(
                        text = when {
                            isScheduledPickup -> "SCHEDULED FOR PICKUP • ${DateUtils.getPickupTimelineText(order.pickupDate)} (Collection: ${order.pickupDate})"
                            isOverdue -> "OVERDUE RETURN • $daysOverdue DAYS PAST DUE (Scheduled: ${order.returnDate})"
                            isDueToday -> "RETURN DUE TODAY • Scheduled Return: Today (${order.returnDate})"
                            else -> "ACTIVE ON LOAN • Return Due: ${order.returnDate} ($daysRemaining days remaining)"
                        },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = bannerTextColor
                    )
                }

                // Synced Chronological Transaction Timestamp Tag
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = "Transaction Time",
                        tint = TextDarkSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tx: ${DateUtils.formatTimestamp(order.createdAtTimestamp)}",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDarkSecondary
                    )
                }
            }

            // Order Content Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Synced Transaction Audit Bar (Accurate Date & Time Sync)
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = "Synced Transaction Time",
                                tint = GoldPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Synced Transaction: ${DateUtils.formatTransactionDateTime(order.createdAtTimestamp)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDarkPrimary
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Terminal Staff: ${order.cashierName}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextDarkSecondary
                            )
                            Text(
                                text = "•",
                                fontSize = 11.sp,
                                color = TextDarkSecondary
                            )
                            Text(
                                text = order.storeLocation,
                                fontSize = 11.sp,
                                color = TextDarkSecondary
                            )
                        }
                    }
                }

                // Customer Row & Order Number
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
                            text = order.customerName,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary
                        )

                        Surface(
                            color = if (isScheduledPickup) Color(0xFFEFF6FF) else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(4.dp),
                            border = if (isScheduledPickup) androidx.compose.foundation.BorderStroke(0.5.dp, Color(0xFF93C5FD)) else null
                        ) {
                            Text(
                                text = if (isScheduledPickup) "Pickup: ${order.pickupDate}" else order.eventName.ifBlank { "Formal Rental" },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isScheduledPickup) Color(0xFF1D4ED8) else TextDarkSecondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        if (isScheduledPickup) {
                            Surface(
                                color = Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "Awaiting Pickup",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = "#${order.id}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary
                    )
                }

                // Customer Contact & Location Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (order.customerPhone.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.clickable { onCallCustomer(order.customerPhone) }
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = "Phone", tint = GoldPrimary, modifier = Modifier.size(14.dp))
                            Text(order.customerPhone, fontSize = 12.sp, color = TextDarkPrimary, fontWeight = FontWeight.Medium)
                        }
                    }

                    if (order.customerEmail.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Email, contentDescription = "Email", tint = TextDarkSecondary, modifier = Modifier.size(14.dp))
                            Text(order.customerEmail, fontSize = 12.sp, color = TextDarkSecondary)
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Store, contentDescription = "Store", tint = TextDarkSecondary, modifier = Modifier.size(14.dp))
                        Text(order.storeLocation, fontSize = 12.sp, color = TextDarkSecondary)
                    }
                }

                // Hired Garments Items List
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF8FAFC), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isScheduledPickup) "SUITS SCHEDULED FOR PICKUP (${garments.size}):" else "HIRED GARMENTS ON LOAN (${garments.size}):",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isScheduledPickup) Color(0xFF1D4ED8) else TextDarkSecondary,
                        letterSpacing = 0.5.sp
                    )

                    garments.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                AppImage(
                                    imagePathOrRes = item.customImageUri ?: item.imageResName,
                                    contentDescription = item.name,
                                    modifier = Modifier
                                        .size(40.dp)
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
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Surface(
                                            color = Color.White,
                                            shape = RoundedCornerShape(3.dp),
                                            border = androidx.compose.foundation.BorderStroke(0.5.dp, LightCardBorder)
                                        ) {
                                            Text(
                                                text = "Size: ${item.selectedSize}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = TextDarkPrimary,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = "Hire Fee: £${String.format("%.2f", item.hirePrice)}",
                                            fontSize = 11.sp,
                                            color = TextDarkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Dates & Financial Security Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Scheduled Pickup:", fontSize = 11.5.sp, color = TextDarkSecondary)
                            Text(
                                text = order.pickupDate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isScheduledPickup) Color(0xFF1D4ED8) else TextDarkPrimary
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Scheduled Return:", fontSize = 11.5.sp, color = TextDarkSecondary)
                            Text(
                                text = order.returnDate,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isOverdue) Color(0xFFDC2626) else TextDarkPrimary
                            )
                        }
                    }

                    // Security Deposit Held
                    Surface(
                        color = GoldPrimary.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(13.dp))
                            Text(
                                text = "Security Deposit: £${String.format("%.2f", order.securityDeposit)}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDarkPrimary
                            )
                        }
                    }
                }

                Divider(color = LightCardBorder)

                // Action Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onPrintReceipt,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = "Receipt", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("View Receipt", fontSize = 11.5.sp)
                    }

                    if (order.customerPhone.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onCallCustomer(order.customerPhone) },
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Icon(Icons.Default.Phone, contentDescription = "Call", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Call Customer", fontSize = 11.5.sp)
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // If order is scheduled for pickup: Show "Mark as Picked Up" button or locked badge
                    if (isScheduledPickup) {
                        if (isCashier) {
                            Surface(
                                color = Color(0xFFF1F5F9),
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(13.dp))
                                    Text("Pickup (Mgr Only)", fontSize = 11.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        } else {
                            Button(
                                onClick = onMarkPickedUp,
                                shape = RoundedCornerShape(6.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF2563EB),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("mark_picked_up_btn_${order.id}")
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = "Pickup", modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mark as Picked Up", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Return Button or locked badge for Cashiers
                    if (isCashier) {
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(6.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(13.dp))
                                Text("Return (Mgr Only)", fontSize = 11.5.sp, color = Color(0xFF64748B), fontWeight = FontWeight.SemiBold)
                            }
                        }
                    } else {
                        Button(
                            onClick = onMarkReturned,
                            shape = RoundedCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF15803D),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("mark_returned_btn_${order.id}")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Return", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Suit Returned", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color,
    accentColor: Color,
    borderColor: Color = LightCardBorder,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDarkSecondary,
                    letterSpacing = 0.5.sp
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Text(
                text = value,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )

            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = TextDarkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FilterTabChip(
    label: String,
    isSelected: Boolean,
    badgeColor: Color? = null,
    onClick: () -> Unit
) {
    Surface(
        color = if (isSelected) DarkHeaderBg else Color.White,
        shape = RoundedCornerShape(20.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isSelected) GoldPrimary else LightCardBorder
        ),
        modifier = Modifier
            .clickable { onClick() }
            .testTag("filter_chip_$label")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (badgeColor != null) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) GoldPrimary else TextDarkPrimary
            )
        }
    }
}

private data class ParsedSuitItem(
    val name: String,
    val selectedSize: String,
    val hirePrice: Double,
    val imageResName: String,
    val customImageUri: String?
)

private fun parseCartItems(itemsJson: String): List<ParsedSuitItem> {
    return try {
        val list = mutableListOf<ParsedSuitItem>()
        val array = JSONArray(itemsJson)
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val name = obj.optString("name", "Bespoke Suit")
            val size = obj.optString("selectedSize", "40R")
            val price = obj.optDouble("hirePrice", 149.0)
            val img = obj.optString("imageResName", "img_suit_ink_blue_1785379104461")
            val custom = obj.optString("customImageUri", "")
            list.add(
                ParsedSuitItem(
                    name = name,
                    selectedSize = size,
                    hirePrice = price,
                    imageResName = img,
                    customImageUri = if (custom.isBlank()) null else custom
                )
            )
        }
        if (list.isEmpty()) {
            listOf(ParsedSuitItem("Tailored Menswear Suit", "40R", 149.0, "img_suit_ink_blue_1785379104461", null))
        } else {
            list
        }
    } catch (e: Exception) {
        listOf(ParsedSuitItem("Tailored Menswear Suit", "40R", 149.0, "img_suit_ink_blue_1785379104461", null))
    }
}

private fun parseGarmentNames(itemsJson: String): String {
    val items = parseCartItems(itemsJson)
    return items.joinToString(", ") { "${it.name} (${it.selectedSize})" }
}
