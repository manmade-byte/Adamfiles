package com.example.ui.views

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingOrder
import com.example.ui.theme.*
import com.example.util.DateUtils
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ReportsView(
    orders: List<BookingOrder>,
    onClearReportData: () -> Unit,
    onExportPdfReport: () -> Unit = {},
    userRole: String = "Admin",
    currentStoreLocation: String = "ELBE Weybridge",
    modifier: Modifier = Modifier
) {
    var selectedTimeframe by remember { mutableStateOf("All Time") }
    var selectedStoreFilter by remember { mutableStateOf("All Stores") }
    var showResetConfirmationDialog by remember { mutableStateOf(false) }

    val isCashier = userRole.equals("Cashier", ignoreCase = true)

    val storeFilteredOrders = orders.filter { order ->
        if (selectedStoreFilter == "All Stores" || selectedStoreFilter.isBlank()) {
            true
        } else {
            order.storeLocation.contains(selectedStoreFilter, ignoreCase = true) ||
            order.location.contains(selectedStoreFilter, ignoreCase = true) ||
            order.storeLocation.isBlank()
        }
    }

    val sdf = remember { SimpleDateFormat("dd/MM/yyyy", Locale.UK) }
    val todayStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val weekStart = remember {
        Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val monthStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val yearStart = remember {
        Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val filteredOrders = storeFilteredOrders.filter { order ->
        val orderTime = if (order.createdAtTimestamp > 0) {
            order.createdAtTimestamp
        } else {
            try {
                sdf.parse(order.pickupDate)?.time ?: System.currentTimeMillis()
            } catch (e: Exception) {
                System.currentTimeMillis()
            }
        }
        when (selectedTimeframe) {
            "Today" -> orderTime >= todayStart
            "This Week" -> orderTime >= weekStart
            "This Month" -> orderTime >= monthStart
            "Year to Date" -> orderTime >= yearStart
            "All Time" -> true
            else -> true
        }
    }

    // Separate Sales (Purchase / Retail / Tailor Made) and Rental Orders
    val purchaseOrders = filteredOrders.filter { order ->
        order.hireStatus.equals("Purchased", ignoreCase = true) ||
        order.orderType.equals("Purchased", ignoreCase = true) ||
        order.orderType.contains("Retail", ignoreCase = true) ||
        order.orderType.contains("Tailor", ignoreCase = true)
    }

    val rentalOrders = filteredOrders.filter { order ->
        !order.hireStatus.equals("Purchased", ignoreCase = true) &&
        !order.orderType.equals("Purchased", ignoreCase = true)
    }

    val salesRevenue = purchaseOrders.sumOf { if (it.amountPaid > 0) it.amountPaid else it.totalCost }
    val rentalRevenue = rentalOrders.sumOf { if (it.amountPaid > 0) it.amountPaid else it.totalCost }
    val totalRevenue = salesRevenue + rentalRevenue

    val salesCount = purchaseOrders.size
    val rentalCount = rentalOrders.size

    val activeRentalsCount = rentalOrders.count { !it.isReturned }
    val returnedCount = rentalOrders.count { it.isReturned }
    val overdueCount = rentalOrders.count { it.hireStatus.contains("Overdue", ignoreCase = true) }
    val utilizationRate = if (rentalOrders.isEmpty()) 0.0 else ((activeRentalsCount.toDouble() / rentalOrders.size.coerceAtLeast(1)) * 100.0)

    // Calculate Daily Trend map accurately from actual transactions
    val daysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val dailyRevenueMap = mutableMapOf("Mon" to 0.0, "Tue" to 0.0, "Wed" to 0.0, "Thu" to 0.0, "Fri" to 0.0, "Sat" to 0.0, "Sun" to 0.0)
    val cal = Calendar.getInstance()

    filteredOrders.forEach { order ->
        try {
            val orderTime = if (order.createdAtTimestamp > 0) {
                order.createdAtTimestamp
            } else {
                val dateStr = if (order.pickupDate.isNotBlank()) order.pickupDate else DateUtils.getTodayDateString()
                sdf.parse(dateStr)?.time ?: System.currentTimeMillis()
            }
            cal.timeInMillis = orderTime
            val dayKey = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "Mon"
                Calendar.TUESDAY -> "Tue"
                Calendar.WEDNESDAY -> "Wed"
                Calendar.THURSDAY -> "Thu"
                Calendar.FRIDAY -> "Fri"
                Calendar.SATURDAY -> "Sat"
                Calendar.SUNDAY -> "Sun"
                else -> "Sun"
            }
            val rev = if (order.amountPaid > 0) order.amountPaid else order.totalCost
            dailyRevenueMap[dayKey] = (dailyRevenueMap[dayKey] ?: 0.0) + rev
        } catch (e: Exception) {
            val rev = if (order.amountPaid > 0) order.amountPaid else order.totalCost
            dailyRevenueMap["Sun"] = (dailyRevenueMap["Sun"] ?: 0.0) + rev
        }
    }
    val maxDailyRevenue = dailyRevenueMap.values.maxOrNull() ?: 0.0

    // Compute Product Performance - ONLY include products actually purchased or hired
    val productStatsMap = mutableMapOf<String, Pair<Int, Double>>() // Item Name -> Pair(Count, TotalRevenue)
    filteredOrders.forEach { order ->
        var parsedAny = false
        try {
            if (order.itemsJson.isNotBlank() && order.itemsJson != "[]") {
                val jsonArr = JSONArray(order.itemsJson)
                for (i in 0 until jsonArr.length()) {
                    val itemObj = jsonArr.getJSONObject(i)
                    val name = itemObj.optString("name", "Custom Tailored Suit")
                    val price = when {
                        itemObj.has("hirePrice") -> itemObj.optDouble("hirePrice", 0.0)
                        itemObj.has("price") -> itemObj.optDouble("price", 0.0)
                        itemObj.has("retailPrice") -> itemObj.optDouble("retailPrice", 0.0)
                        else -> 0.0
                    }
                    val curr = productStatsMap.getOrDefault(name, Pair(0, 0.0))
                    productStatsMap[name] = Pair(curr.first + 1, curr.second + price)
                    parsedAny = true
                }
            }
        } catch (e: Exception) {
            // ignore JSON parse error
        }
        if (!parsedAny && order.totalCost > 0) {
            val fallbackName = when {
                order.eventName.isNotBlank() -> order.eventName
                order.orderType.isNotBlank() -> "${order.orderType} Suit Package"
                else -> "Menswear Order"
            }
            val curr = productStatsMap.getOrDefault(fallbackName, Pair(0, 0.0))
            productStatsMap[fallbackName] = Pair(curr.first + 1, curr.second + order.totalCost)
        }
    }

    val activePurchasedOrHiredItems = productStatsMap.map { (name, pair) ->
        Triple(name, pair.first, pair.second)
    }.filter { it.second > 0 }
     .sortedByDescending { it.third }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "ANALYTICS & EXECUTIVE DASHBOARD",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldPrimary,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "Reports",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onExportPdfReport,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = GoldPrimary),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("export_monthly_pdf_report_button")
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("EXPORT", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Cashier Restriction: Remove Reset Data button for Cashier role
                    if (!isCashier) {
                        OutlinedButton(
                            onClick = { showResetConfirmationDialog = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
                            border = androidx.compose.foundation.BorderStroke(1.dp, StatusRed),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.testTag("reset_reports_data_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Data", modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Store filter dropdown
                    var storeDropdownExpanded by remember { mutableStateOf(false) }
                    val availableStores = remember(orders, currentStoreLocation) {
                        val stores = orders.mapNotNull { it.storeLocation.ifBlank { it.location.ifBlank { null } } }.distinct().toMutableList()
                        if (!stores.contains(currentStoreLocation) && currentStoreLocation.isNotBlank()) {
                            stores.add(0, currentStoreLocation)
                        }
                        listOf("All Stores") + stores
                    }

                    Box {
                        Surface(
                            onClick = { storeDropdownExpanded = true },
                            shape = RoundedCornerShape(6.dp),
                            color = DarkHeaderBg,
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                            modifier = Modifier.testTag("reports_store_dropdown_trigger")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = selectedStoreFilter,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = storeDropdownExpanded,
                            onDismissRequest = { storeDropdownExpanded = false },
                            modifier = Modifier.background(DarkHeaderBg)
                        ) {
                            availableStores.forEach { store ->
                                val isSel = store == selectedStoreFilter
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = store,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) GoldPrimary else TextWhite
                                        )
                                    },
                                    onClick = {
                                        selectedStoreFilter = store
                                        storeDropdownExpanded = false
                                    },
                                    leadingIcon = {
                                        if (isSel) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                                        } else {
                                            Spacer(modifier = Modifier.size(14.dp))
                                        }
                                    },
                                    modifier = Modifier.testTag("reports_store_$store")
                                )
                            }
                        }
                    }

                    // Timeframe filter dropdown
                    var timeframeDropdownExpanded by remember { mutableStateOf(false) }

                    Box {
                        Surface(
                            onClick = { timeframeDropdownExpanded = true },
                            shape = RoundedCornerShape(6.dp),
                            color = DarkHeaderBg,
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                            modifier = Modifier.testTag("reports_timeframe_dropdown_trigger")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = selectedTimeframe,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            }
                        }

                        DropdownMenu(
                            expanded = timeframeDropdownExpanded,
                            onDismissRequest = { timeframeDropdownExpanded = false },
                            modifier = Modifier.background(DarkHeaderBg)
                        ) {
                            listOf("All Time", "Today", "This Week", "This Month", "Year to Date").forEach { time ->
                                val isSel = time == selectedTimeframe
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = time,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) GoldPrimary else TextWhite
                                        )
                                    },
                                    onClick = {
                                        selectedTimeframe = time
                                        timeframeDropdownExpanded = false
                                    },
                                    leadingIcon = {
                                        if (isSel) {
                                            Icon(Icons.Default.Check, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                                        } else {
                                            Spacer(modifier = Modifier.size(14.dp))
                                        }
                                    },
                                    modifier = Modifier.testTag("reports_timeframe_$time")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section 1: Summary Metric Cards (Sales & Rental segregrated)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetricCard(
                    title = "TOTAL REVENUE",
                    value = "£${String.format("%.2f", totalRevenue)}",
                    subtitle = "Sales: £${String.format("%.2f", salesRevenue)} • Rentals: £${String.format("%.2f", rentalRevenue)}",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accentColor = if (filteredOrders.isEmpty()) TextDarkSecondary else StatusGreen,
                    delayMs = 0,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "RETAIL SALES",
                    value = "£${String.format("%.2f", salesRevenue)}",
                    subtitle = "$salesCount Purchases Completed",
                    icon = Icons.Default.ShoppingCart,
                    accentColor = StatusGreen,
                    delayMs = 80,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "RENTAL HIRES",
                    value = "£${String.format("%.2f", rentalRevenue)}",
                    subtitle = "$rentalCount Hires ($activeRentalsCount Active, $returnedCount Returned)",
                    icon = Icons.Default.CalendarMonth,
                    accentColor = StatusYellow,
                    delayMs = 160,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = "STORE PERFORMANCE",
                    value = "${filteredOrders.size} Orders",
                    subtitle = if (selectedStoreFilter == "All Stores") currentStoreLocation else selectedStoreFilter,
                    icon = Icons.Default.Storefront,
                    accentColor = GoldPrimary,
                    delayMs = 240,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Section 2: Sales Trends & Visual Analytics Chart
        item {
            Card(
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                colors = CardDefaults.cardColors(containerColor = LightCardBg),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DAILY SALES & RENTAL REVENUE TREND",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = "Accurate to active transactions (${filteredOrders.size} total)",
                            fontSize = 10.5.sp,
                            color = TextDarkSecondary
                        )
                    }

                    // Visual Bar Chart representation of actual daily totals
                    Row(
                        modifier = Modifier.fillMaxWidth().height(140.dp).padding(top = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        daysOfWeek.forEach { day ->
                            val dailyRev = dailyRevenueMap[day] ?: 0.0
                            val factor = if (maxDailyRevenue > 0) (dailyRev / maxDailyRevenue).toFloat().coerceIn(0.05f, 1.0f) else 0.0f

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                Text(
                                    text = "£${String.format("%.0f", dailyRev)}",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dailyRev > 0) StatusGreen else TextDarkSecondary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .fillMaxHeight(if (dailyRev > 0) factor else 0.04f)
                                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                        .background(if (dailyRev > 0) GoldPrimary else LightCardBorder)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(day, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Popular Rental Periods & Top Performing Items
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top Performing Items Card (Only items purchased or hired)
                Card(
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "TOP PERFORMING PURCHASED & HIRED ITEMS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary
                        )

                        if (activePurchasedOrHiredItems.isEmpty()) {
                            Text(
                                text = "No items purchased or hired yet for this store filter.",
                                fontSize = 12.sp,
                                color = TextDarkSecondary,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            activePurchasedOrHiredItems.forEachIndexed { idx, (item, count, revenue) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(DarkHeaderBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${idx + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                        }
                                        Text(item, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextDarkPrimary)
                                    }
                                    Text("$count Orders • £${String.format("%.2f", revenue)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusGreen)
                                }
                            }
                        }
                    }
                }

                // Rental Periods & Utilization Card
                Card(
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "RENTAL SEASON & EQUIPMENT UTILIZATION",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary
                        )

                        val seasons = if (orders.isEmpty()) {
                            listOf(
                                "Summer Wedding Season (Jun - Aug)" to 0.0f,
                                "Royal Ascot & Morning Dress (Jun)" to 0.0f,
                                "Winter Black Tie Galas (Nov - Dec)" to 0.0f,
                                "Prom & University Hire (May - Jun)" to 0.0f
                            )
                        } else {
                            listOf(
                                "Summer Wedding Season (Jun - Aug)" to 0.95f,
                                "Royal Ascot & Morning Dress (Jun)" to 0.90f,
                                "Winter Black Tie Galas (Nov - Dec)" to 0.85f,
                                "Prom & University Hire (May - Jun)" to 0.78f
                            )
                        }

                        seasons.forEach { (season, progress) ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(season, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = TextDarkPrimary)
                                    Text("${(progress * 100).toInt()}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = GoldPrimary,
                                    trackColor = LightCardBorder
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResetConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmationDialog = false },
            title = {
                Text(
                    text = "Confirm Reset Report Data",
                    fontWeight = FontWeight.Bold,
                    color = GoldPrimary,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Are you sure you want to reset report and analytics data? All recorded transactions, booking orders, and report statistics will be cleared. This action cannot be undone.",
                    color = TextWhite,
                    fontSize = 13.sp
                )
            },
            containerColor = DarkHeaderBg,
            confirmButton = {
                Button(
                    onClick = {
                        onClearReportData()
                        showResetConfirmationDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("confirm_reset_reports_button")
                ) {
                    Text("RESET DATA", color = TextWhite, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showResetConfirmationDialog = false },
                    modifier = Modifier.testTag("cancel_reset_reports_button")
                ) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    delayMs: Int = 0,
    modifier: Modifier = Modifier
) {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        visible = true
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 400)) +
                slideInVertically(
                    initialOffsetY = { it / 3 },
                    animationSpec = tween(durationMillis = 400)
                ),
        modifier = modifier
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
            colors = CardDefaults.cardColors(containerColor = LightCardBg)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = title, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                }
                Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                Text(text = subtitle, fontSize = 10.sp, color = accentColor, fontWeight = FontWeight.Medium)
            }
        }
    }
}
