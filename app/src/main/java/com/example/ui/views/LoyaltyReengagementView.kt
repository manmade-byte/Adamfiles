package com.example.ui.views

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.Customer
import com.example.data.service.EmailReengagementService
import com.example.ui.components.ElbeSearchBar
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun LoyaltyReengagementView(
    customersList: List<Customer>,
    inactivityThresholdDays: Int,
    isSendingEmail: Boolean,
    statusMessage: String?,
    onThresholdChange: (Int) -> Unit,
    onSendWinBackEmail: (Customer) -> Unit,
    onSendAllWinBackEmails: () -> Unit,
    onOpenEmailPreview: (Customer) -> Unit,
    onClearStatusMessage: () -> Unit,
    onDeleteCustomer: (Customer) -> Unit = {},
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf("INACTIVE") } // "ALL", "INACTIVE", "SENT", "ACTIVE"
    var previewCustomer by remember { mutableStateOf<Customer?>(null) }
    var customerToDelete by remember { mutableStateOf<Customer?>(null) }

    val thresholdOptions = listOf(14, 30, 45, 60, 90)

    val now = remember { System.currentTimeMillis() }
    val dayMillis = 24L * 60 * 60 * 1000

    val inactiveCustomers = customersList.filter { cust ->
        val daysSincePurchase = ((now - cust.lastPurchaseTimestamp) / dayMillis).toInt().coerceAtLeast(0)
        daysSincePurchase >= inactivityThresholdDays && !cust.winBackSent
    }

    val winBackSentCustomers = customersList.filter { it.winBackSent }

    val displayedCustomers = customersList.filter { cust ->
        val daysSincePurchase = ((now - cust.lastPurchaseTimestamp) / dayMillis).toInt().coerceAtLeast(0)
        val matchesSearch = searchQuery.isBlank() ||
                cust.name.contains(searchQuery, ignoreCase = true) ||
                cust.email.contains(searchQuery, ignoreCase = true) ||
                cust.phone.contains(searchQuery, ignoreCase = true)

        val matchesFilter = when (filterTab) {
            "INACTIVE" -> daysSincePurchase >= inactivityThresholdDays && !cust.winBackSent
            "SENT" -> cust.winBackSent
            "ACTIVE" -> daysSincePurchase < inactivityThresholdDays
            else -> true
        }

        matchesSearch && matchesFilter
    }

    val totalPointsSum = customersList.sumOf { it.loyaltyPoints }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Notification Banner if Status Message exists
        if (statusMessage != null) {
            Surface(
                color = if (statusMessage.contains("failed", ignoreCase = true) || statusMessage.contains("error", ignoreCase = true)) Color(0xFFFFEBEE) else Color(0xFFE8F5E9),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (statusMessage.contains("failed", ignoreCase = true)) Color(0xFFEF9A9A) else Color(0xFF81C784)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (statusMessage.contains("failed", ignoreCase = true)) Icons.Default.Warning else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (statusMessage.contains("failed", ignoreCase = true)) Color(0xFFC62828) else Color(0xFF2E7D32),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = statusMessage,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (statusMessage.contains("failed", ignoreCase = true)) Color(0xFFC62828) else Color(0xFF2E7D32)
                        )
                    }
                    IconButton(onClick = onClearStatusMessage, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Top Metrics Cards Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Metric 1: Total VIP Members
            Surface(
                color = LightCardBg,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(GoldPrimary.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Group, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("VIP Club Members", fontSize = 10.sp, color = TextDarkSecondary)
                        Text("${customersList.size} Enrolled", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                    }
                }
            }

            // Metric 2: Inactive / At-Risk Clients
            Surface(
                color = LightCardBg,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (inactiveCustomers.isNotEmpty()) Color(0xFFFF8A80) else LightCardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color(0xFFFF5252).copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = Color(0xFFFF5252), modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("Inactive Clients (≥$inactivityThresholdDays D)", fontSize = 10.sp, color = TextDarkSecondary)
                        Text("${inactiveCustomers.size} Need Win-Back", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD32F2F))
                    }
                }
            }

            // Metric 3: Win-Back Campaigns Dispatched
            Surface(
                color = LightCardBg,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color(0xFF4CAF50).copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("Win-Back Sent", fontSize = 10.sp, color = TextDarkSecondary)
                        Text("${winBackSentCustomers.size} Dispatched", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                    }
                }
            }

            // Metric 4: Total Unspent Rewards
            Surface(
                color = DarkHeaderBg,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(GoldPrimary.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("Total Unspent Rewards", fontSize = 10.sp, color = TextGrayMuted)
                        Text("$totalPointsSum PTS", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                    }
                }
            }
        }

        // Inactivity Threshold Controls & Batch Actions Bar
        Surface(
            color = LightCardBg,
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Threshold selector
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Inactivity Threshold:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )

                    thresholdOptions.forEach { days ->
                        val isSelected = inactivityThresholdDays == days
                        FilterChip(
                            selected = isSelected,
                            onClick = { onThresholdChange(days) },
                            label = { Text("${days} Days", fontSize = 11.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GoldPrimary,
                                selectedLabelColor = DarkSidebarBg,
                                containerColor = LightContentBg,
                                labelColor = TextDarkPrimary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = if (isSelected) GoldPrimary else LightCardBorder,
                                selectedBorderColor = GoldPrimary
                            ),
                            shape = RoundedCornerShape(6.dp),
                            modifier = Modifier.height(32.dp).testTag("threshold_option_${days}_days")
                        )
                    }
                }

                // Right: Automated Batch Send Button
                Button(
                    onClick = onSendAllWinBackEmails,
                    enabled = !isSendingEmail && inactiveCustomers.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkHeaderBg,
                        contentColor = GoldPrimary
                    ),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                    modifier = Modifier.testTag("send_all_winback_btn")
                ) {
                    if (isSendingEmail) {
                        CircularProgressIndicator(color = GoldPrimary, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sending Win-Backs...", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp), tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Trigger Auto Win-Back (${inactiveCustomers.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Filter Tabs & Search Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Segmented Filter Tabs
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "INACTIVE" to "At-Risk / Inactive (${inactiveCustomers.size})",
                    "ALL" to "All Members (${customersList.size})",
                    "SENT" to "Win-Back Sent (${winBackSentCustomers.size})",
                    "ACTIVE" to "Active Clients"
                ).forEach { (key, label) ->
                    val isSelected = filterTab == key
                    Button(
                        onClick = { filterTab = key },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) DarkHeaderBg else LightCardBg,
                            contentColor = if (isSelected) GoldPrimary else TextDarkSecondary
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) GoldPrimary else LightCardBorder
                        ),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Search Bar - using ElbeSearchBar to ensure no letters are cut off
            ElbeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search by name, email, or phone...",
                modifier = Modifier.width(340.dp),
                testTag = "loyalty_search_input"
            )
        }

        // Customer Loyalty Table
        Surface(
            color = LightCardBg,
            shape = RoundedCornerShape(10.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Table Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkHeaderBg)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("CLIENT / RECIPIENT", modifier = Modifier.weight(1.7f), color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("CONTACT / EMAIL", modifier = Modifier.weight(1.7f), color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("LAST PURCHASE", modifier = Modifier.weight(1.2f), color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("REWARD POINTS", modifier = Modifier.weight(1.2f), color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("WIN-BACK STATUS", modifier = Modifier.weight(1.3f), color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("ACTIONS", modifier = Modifier.weight(1.9f), color = GoldPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End)
                }

                if (displayedCustomers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.CheckCircleOutline, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(48.dp))
                            Text("No customers found in this view", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                            Text(
                                "Try adjusting your inactivity threshold or search terms above.",
                                fontSize = 12.sp,
                                color = TextDarkSecondary
                            )
                        }
                    }
                } else {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(displayedCustomers, key = { it.id }) { customer ->
                            val daysSinceLast = ((now - customer.lastPurchaseTimestamp) / dayMillis).toInt().coerceAtLeast(0)
                            val isInactive = daysSinceLast >= inactivityThresholdDays && !customer.winBackSent

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(androidx.compose.foundation.BorderStroke(0.5.dp, LightCardBorder))
                                    .background(if (isInactive) Color(0xFFFFF8E1).copy(alpha = 0.5f) else Color.Transparent)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // 1. Client Name & VIP Tier
                                Column(modifier = Modifier.weight(1.7f)) {
                                    Text(
                                        text = customer.name,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDarkPrimary
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Surface(
                                            color = when (customer.loyaltyTier) {
                                                "Platinum VIP" -> Color(0xFF37474F)
                                                "Gold VIP" -> GoldPrimary
                                                else -> Color(0xFFB0BEC5)
                                            },
                                            shape = RoundedCornerShape(3.dp)
                                        ) {
                                            Text(
                                                text = customer.loyaltyTier.uppercase(),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (customer.loyaltyTier == "Gold VIP") DarkSidebarBg else Color.White,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                        Text(
                                            text = "ID: ${customer.id.take(8)}",
                                            fontSize = 10.sp,
                                            color = TextDarkSecondary
                                        )
                                    }
                                }

                                // 2. Contact / Email
                                Column(modifier = Modifier.weight(1.7f)) {
                                    Text(
                                        text = if (customer.email.isNotBlank()) customer.email else "No email recorded",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (customer.email.isNotBlank()) TextDarkPrimary else Color.Red
                                    )
                                    Text(
                                        text = if (customer.phone.isNotBlank()) customer.phone else "No phone",
                                        fontSize = 11.sp,
                                        color = TextDarkSecondary
                                    )
                                }

                                // 3. Last Purchase & Lapsed Days
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Text(
                                        text = "$daysSinceLast days ago",
                                        fontSize = 12.sp,
                                        fontWeight = if (isInactive) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isInactive) Color(0xFFC62828) else TextDarkPrimary
                                    )
                                    Text(
                                        text = if (customer.lastPurchaseTimestamp > 0) SimpleDateFormat("dd MMM yyyy", Locale.UK).format(Date(customer.lastPurchaseTimestamp)) else "Never",
                                        fontSize = 10.sp,
                                        color = TextDarkSecondary
                                    )
                                }

                                // 4. Reward Points Available
                                Column(modifier = Modifier.weight(1.2f)) {
                                    Surface(
                                        color = GoldPrimary.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "${customer.loyaltyPoints} PTS",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF8A6D1C),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                // 5. Win-Back Status
                                Column(modifier = Modifier.weight(1.3f)) {
                                    if (customer.winBackSent) {
                                        Surface(
                                            color = Color(0xFFE8F5E9),
                                            shape = RoundedCornerShape(4.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF81C784))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(12.dp))
                                                Text("Win-Back Sent", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2E7D32))
                                            }
                                        }
                                    } else if (isInactive) {
                                        Surface(
                                            color = Color(0xFFFFEBEE),
                                            shape = RoundedCornerShape(4.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF9A9A))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFFC62828), modifier = Modifier.size(12.dp))
                                                Text("Pending Re-engage", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                                            }
                                        }
                                    } else {
                                        Text("Active Guest", fontSize = 11.sp, color = TextDarkSecondary)
                                    }
                                }

                                // 6. Actions (Preview, Send Email, Trash Icon)
                                Row(
                                    modifier = Modifier.weight(1.9f),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Preview Email Template Button
                                    IconButton(
                                        onClick = { previewCustomer = customer },
                                        modifier = Modifier.size(30.dp).testTag("preview_email_${customer.id}")
                                    ) {
                                        Icon(Icons.Default.Visibility, contentDescription = "Preview Email", tint = TextDarkSecondary, modifier = Modifier.size(18.dp))
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    // Trigger Individual Win-Back Email Button
                                    Button(
                                        onClick = { onSendWinBackEmail(customer) },
                                        enabled = !isSendingEmail && customer.email.isNotBlank(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (customer.winBackSent) LightContentBg else GoldPrimary,
                                            contentColor = if (customer.winBackSent) TextDarkPrimary else DarkSidebarBg
                                        ),
                                        border = if (customer.winBackSent) androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder) else null,
                                        shape = RoundedCornerShape(4.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .height(30.dp)
                                            .testTag("send_email_btn_${customer.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (customer.winBackSent) Icons.Default.Replay else Icons.Default.Send,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (customer.winBackSent) "Resend" else "Send Email",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(4.dp))

                                    // Trash ICON besides the send email button
                                    IconButton(
                                        onClick = { customerToDelete = customer },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .testTag("delete_customer_${customer.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete customer",
                                            tint = Color(0xFFEF5350),
                                            modifier = Modifier.size(18.dp)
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

    // Modal: Personalized VIP Re-engagement Email Preview Dialog
    if (previewCustomer != null) {
        val cust = previewCustomer!!
        val plainText = EmailReengagementService.generateEmailPlainText(cust)

        Dialog(onDismissRequest = { previewCustomer = null }) {
            Surface(
                color = DarkSidebarBg,
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.85f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp)
                ) {
                    // Modal Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(GoldPrimary.copy(alpha = 0.15f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Email, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(20.dp))
                            }
                            Column {
                                Text("VIP Re-engagement Email Preview", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                Text("Personalized Win-Back Campaign for ${cust.name}", fontSize = 11.sp, color = TextGrayMuted)
                            }
                        }
                        IconButton(onClick = { previewCustomer = null }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Email Header Meta Card
                    Surface(
                        color = DarkHeaderBg,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF333333)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row {
                                Text("TO: ", fontWeight = FontWeight.Bold, color = GoldPrimary, fontSize = 11.sp)
                                Text("${cust.name} <${cust.email}>", color = Color.White, fontSize = 11.sp)
                            }
                            Row {
                                Text("FROM: ", fontWeight = FontWeight.Bold, color = GoldPrimary, fontSize = 11.sp)
                                Text("${EmailReengagementService.SENDER_NAME} <${EmailReengagementService.SENDER_EMAIL}>", color = TextGrayMuted, fontSize = 11.sp)
                            }
                            Row {
                                Text("SUBJECT: ", fontWeight = FontWeight.Bold, color = GoldPrimary, fontSize = 11.sp)
                                Text(EmailReengagementService.EMAIL_SUBJECT, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Email Content Container
                    Surface(
                        color = Color(0xFF1E1E1E),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "ELBE MENSWEAR WEYBRIDGE",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary,
                                letterSpacing = 2.sp
                            )
                            Text(
                                text = "Bespoke Tailoring • Tuxedos • Luxury Formalwear",
                                fontSize = 10.sp,
                                color = TextGrayMuted,
                                letterSpacing = 1.sp
                            )

                            HorizontalDivider(color = Color(0xFF333333))

                            Text(
                                text = "Dear ${cust.name},",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            Text(
                                text = "We noticed it's been a while since your last visit to our Weybridge boutique. As an esteemed client, we want to ensure you don't miss out on your accumulated bespoke loyalty rewards!",
                                fontSize = 12.sp,
                                color = Color(0xFFCCCCCC),
                                lineHeight = 18.sp
                            )

                            // Loyalty Points Highlight Box
                            Surface(
                                color = Color(0xFF2A220F),
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "${cust.loyaltyPoints} PTS",
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GoldPrimary
                                    )
                                    Text(
                                        text = "Available Loyalty Balance (${cust.loyaltyTier})",
                                        fontSize = 10.sp,
                                        color = Color(0xFFE0E0E0),
                                        letterSpacing = 1.sp
                                    )
                                }
                            }

                            Text(
                                text = "Redeem your points against your next suit rental, bespoke tailoring consultation, or dry cleaning service.",
                                fontSize = 11.sp,
                                color = Color(0xFFBBBBBB)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Modal Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Trash button inside preview modal beside Send Email
                        IconButton(
                            onClick = {
                                customerToDelete = cust
                                previewCustomer = null
                            },
                            modifier = Modifier.testTag("preview_delete_btn_${cust.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete customer",
                                tint = Color(0xFFEF5350),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { previewCustomer = null },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF555555)),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text("Close Preview", fontSize = 12.sp)
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Button(
                                onClick = {
                                    onSendWinBackEmail(cust)
                                    previewCustomer = null
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GoldPrimary,
                                    contentColor = DarkSidebarBg
                                ),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Send Email to ${cust.name}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Confirmation Dialog for Deleting a Customer
    if (customerToDelete != null) {
        val target = customerToDelete!!
        AlertDialog(
            onDismissRequest = { customerToDelete = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Delete Customer",
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary,
                        fontSize = 17.sp
                    )
                }
            },
            text = {
                Text(
                    text = "Are you sure you want to remove ${target.name} from customer and loyalty re-engagement records? This action cannot be undone.",
                    color = TextDarkSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer(target)
                        customerToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Delete Customer", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { customerToDelete = null },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Cancel", fontSize = 12.sp)
                }
            },
            containerColor = LightCardBg
        )
    }
}
