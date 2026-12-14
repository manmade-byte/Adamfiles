package com.example.ui.views

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.example.data.model.BookingOrder
import com.example.data.model.Customer
import com.example.ui.components.ElbeSearchBar
import com.example.ui.theme.*

@Composable
fun CustomersView(
    customersList: List<Customer>,
    selectedCustomer: Customer?,
    bookingOrdersList: List<BookingOrder>,
    onSelectCustomer: (Customer) -> Unit,
    onEditCustomer: (Customer) -> Unit,
    onAddCustomer: (Customer) -> Unit,
    onDeleteCustomer: ((Customer) -> Unit)? = null,
    onPrintReceipt: ((BookingOrder) -> Unit)? = null,
    onProcessRefund: ((orderId: String, amount: Double, reason: String, method: String) -> Unit)? = null,
    onUpdatePickupStatus: ((orderId: String, isPickedUp: Boolean, pickupStatus: String) -> Unit)? = null,
    onSyncLoyalty: (Customer) -> Unit = {},
    userRole: String = "Admin",
    modifier: Modifier = Modifier
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val detailScrollState = rememberScrollState()

    // Dialog state for adding a customer
    var showAddCustomerDialog by rememberSaveable { mutableStateOf(false) }
    var newName by rememberSaveable { mutableStateOf("") }
    var newPhone by rememberSaveable { mutableStateOf("") }
    var newEmail by rememberSaveable { mutableStateOf("") }
    var newAddress by rememberSaveable { mutableStateOf("1 Church Street, Weybridge, KT13 8BY") }
    var newEventType by rememberSaveable { mutableStateOf("Groom / Wedding Party") }
    var newChest by rememberSaveable { mutableStateOf("40R") }
    var newWaist by rememberSaveable { mutableStateOf("34R") }
    var newSleeve by rememberSaveable { mutableStateOf("33") }
    var newLeg by rememberSaveable { mutableStateOf("32R") }
    var newCollar by rememberSaveable { mutableStateOf("15.5") }
    var newShoe by rememberSaveable { mutableStateOf("10") }
    var newFittingNotes by rememberSaveable { mutableStateOf("") }
    var newPreferences by rememberSaveable { mutableStateOf("") }

    // Dialog state for editing active customer
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var deletingCustomer by remember { mutableStateOf<Customer?>(null) }

    val filteredCustomers = customersList.filter { cust ->
        searchQuery.isEmpty() ||
                cust.name.contains(searchQuery, ignoreCase = true) ||
                cust.phone.contains(searchQuery, ignoreCase = true) ||
                cust.email.contains(searchQuery, ignoreCase = true)
    }

    val activeCustomer = selectedCustomer ?: filteredCustomers.firstOrNull()
    val activeCustomerOrders = if (activeCustomer != null) {
        bookingOrdersList.filter { order ->
            order.customerId == activeCustomer.id ||
                    order.customerName.contains(activeCustomer.name, ignoreCase = true) ||
                    (order.customerEmail.isNotBlank() && order.customerEmail.equals(activeCustomer.email, ignoreCase = true))
        }
    } else emptyList()

    Row(
        modifier = modifier
            .fillMaxSize()
            .background(LightContentBg)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Left Directory Pane (Width 320.dp)
        Column(
            modifier = Modifier
                .width(320.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(LightCardBg)
                .border(1.dp, LightCardBorder, RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Customer Directory",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkPrimary
                    )
                    Text(
                        text = "${customersList.size} Active Client Profiles",
                        fontSize = 10.sp,
                        color = TextDarkSecondary
                    )
                }

                IconButton(
                    onClick = { showAddCustomerDialog = true },
                    modifier = Modifier.testTag("add_customer_header_btn")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Customer", tint = GoldPrimary)
                }
            }

            ElbeSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search client name, phone, email...",
                modifier = Modifier.fillMaxWidth(),
                testTag = "search_customers_input"
            )

            if (filteredCustomers.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No clients found matching search", fontSize = 12.sp, color = TextDarkSecondary)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredCustomers, key = { it.id }) { cust ->
                        val isSelected = activeCustomer?.id == cust.id
                        val custOrders = bookingOrdersList.filter { o ->
                            o.customerId == cust.id || o.customerName.contains(cust.name, ignoreCase = true)
                        }
                        val hasUnreturned = if (custOrders.isNotEmpty()) {
                            custOrders.any { !it.isReturned && !it.hireStatus.equals("Purchased", ignoreCase = true) && !it.orderType.equals("Purchased", ignoreCase = true) }
                        } else cust.hasUnreturnedSuit

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCustomer(cust) }
                                .testTag("customer_item_${cust.id}"),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isSelected) SelectedCategoryBg else LightContentBg
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (hasUnreturned) StatusRed else if (isSelected) SelectedCategoryBorder else LightCardBorder
                            )
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = if (hasUnreturned) StatusRed else if (isSelected) GoldPrimary else DarkSidebarBg
                                        ) {
                                            Text(
                                                text = cust.name.take(2).uppercase(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }

                                        Column {
                                            Text(
                                                text = cust.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDarkPrimary
                                            )
                                            Text(
                                                text = cust.phone,
                                                fontSize = 11.sp,
                                                color = TextDarkSecondary
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(
                                            color = GoldPrimary.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = cust.status.uppercase(),
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldGradientEnd,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                            )
                                        }

                                        if (!isCashier) {
                                            IconButton(
                                                onClick = { deletingCustomer = cust },
                                                modifier = Modifier.size(22.dp).testTag("quick_delete_cust_${cust.id}")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = "Delete Profile",
                                                    tint = StatusRed.copy(alpha = 0.8f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasUnreturned) {
                                    Surface(
                                        color = StatusRed,
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "🚩 RED FLAG: UNRETURNED SUIT",
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Right Customer Information & Spec Sheet Details Pane (Slide Up and Down)
        if (activeCustomer != null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .verticalScroll(detailScrollState)
                    .padding(end = 4.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Header Profile & Identity Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val activeHasUnreturnedSuit = if (activeCustomerOrders.isNotEmpty()) {
                            activeCustomerOrders.any { !it.isReturned && !it.hireStatus.equals("Purchased", ignoreCase = true) && !it.orderType.equals("Purchased", ignoreCase = true) }
                        } else activeCustomer.hasUnreturnedSuit

                        if (activeHasUnreturnedSuit) {
                            Surface(
                                color = StatusRed,
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = "Alert", tint = Color.White, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "🚩 RED FLAG WARNING: ACTIVE UNRETURNED HIRED SUIT ON FILE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Profile Title Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = DarkSidebarBg,
                                    border = androidx.compose.foundation.BorderStroke(2.dp, GoldPrimary)
                                ) {
                                    Box(
                                        modifier = Modifier.size(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = activeCustomer.name.take(2).uppercase(),
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GoldPrimary
                                        )
                                    }
                                }

                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = activeCustomer.name,
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDarkPrimary
                                        )
                                        Surface(
                                            color = GoldPrimary.copy(alpha = 0.15f),
                                            shape = RoundedCornerShape(4.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = activeCustomer.status.uppercase(),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = GoldGradientEnd,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }

                                        // Edit Profile Button
                                        Surface(
                                            color = DarkSidebarBg,
                                            shape = RoundedCornerShape(6.dp),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                                            modifier = Modifier
                                                .clickable { editingCustomer = activeCustomer }
                                                .testTag("edit_customer_profile_btn")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = "Edit Profile",
                                                    tint = GoldPrimary,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = "Edit Profile",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = GoldPrimary
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Client ID: ${activeCustomer.id} • Store: ELBE Weybridge Boutique",
                                        fontSize = 11.sp,
                                        color = TextDarkSecondary
                                    )
                                }
                            }
                        }

                        // Detailed Contact & Location Grid
                        Surface(
                            color = LightContentBg,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Phone, contentDescription = null, tint = GoldGradientEnd, modifier = Modifier.size(16.dp))
                                        Text(text = "Phone: ${activeCustomer.phone}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDarkPrimary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Email, contentDescription = null, tint = GoldGradientEnd, modifier = Modifier.size(16.dp))
                                        Text(text = "Email: ${activeCustomer.email}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDarkPrimary)
                                    }
                                }
                                HorizontalDivider(color = LightCardBorder.copy(alpha = 0.5f), thickness = 0.5.dp)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = GoldGradientEnd, modifier = Modifier.size(16.dp))
                                        Text(text = "Address: ${activeCustomer.address}", fontSize = 11.sp, color = TextDarkSecondary)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Default.Event, contentDescription = null, tint = GoldGradientEnd, modifier = Modifier.size(16.dp))
                                        Text(text = "Event: ${activeCustomer.eventType}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GoldGradientEnd)
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Interactive Tailoring & Measurement Specs Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ContentCut, contentDescription = "Tailoring", tint = GoldGradientEnd, modifier = Modifier.size(20.dp))
                            Text(
                                text = "Bespoke Tailoring & Measurement Specs",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDarkPrimary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MeasurementChip(label = "Chest Size", value = activeCustomer.chestSize, modifier = Modifier.weight(1f))
                            MeasurementChip(label = "Waist Size", value = activeCustomer.waistSize, modifier = Modifier.weight(1f))
                            MeasurementChip(label = "Sleeve Length", value = activeCustomer.sleeveLength, modifier = Modifier.weight(1f))
                            MeasurementChip(label = "Inside Leg", value = activeCustomer.insideLeg, modifier = Modifier.weight(1f))
                            MeasurementChip(label = "Collar Size", value = activeCustomer.collarSize, modifier = Modifier.weight(1f))
                            MeasurementChip(label = "Shoe Size", value = activeCustomer.shoeSize, modifier = Modifier.weight(1f))
                        }

                        if (activeCustomer.fittingNotes.isNotBlank() || activeCustomer.personalPreferences.isNotBlank()) {
                            Surface(
                                color = LightContentBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (activeCustomer.fittingNotes.isNotBlank()) {
                                        Text(text = "✂️ Fitting Notes: ${activeCustomer.fittingNotes}", fontSize = 11.sp, color = TextDarkPrimary)
                                    }
                                    if (activeCustomer.personalPreferences.isNotBlank()) {
                                        Text(text = "⭐ Personal Preferences: ${activeCustomer.personalPreferences}", fontSize = 11.sp, color = TextDarkPrimary, fontWeight = FontWeight.Medium)
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Loyalty Program & Lifetime Statistics Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.CardMembership, contentDescription = "Loyalty", tint = GoldPrimary, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Client Loyalty & Account Summary",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDarkPrimary
                                )
                            }

                            Button(
                                onClick = { onSyncLoyalty(activeCustomer) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = DarkSidebarBg),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("sync_loyalty_btn")
                            ) {
                                Icon(Icons.Default.Sync, contentDescription = "Sync", modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("SYNC REWARDS", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                color = DarkHeaderBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Loyalty Tier", fontSize = 10.sp, color = TextGrayMuted)
                                    Text(activeCustomer.loyaltyTier, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                                }
                            }

                            Surface(
                                color = DarkHeaderBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Reward Points", fontSize = 10.sp, color = TextGrayMuted)
                                    Text("${activeCustomer.loyaltyPoints} PTS", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            }

                            Surface(
                                color = LightContentBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Last Purchase Date", fontSize = 10.sp, color = TextDarkSecondary)
                                    Text(activeCustomer.lastPurchaseDate, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                                }
                            }

                            Surface(
                                color = LightContentBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Total Orders", fontSize = 10.sp, color = TextDarkSecondary)
                                    Text("${activeCustomerOrders.size} Orders", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                                }
                            }
                        }
                    }
                }

                // 4. Customer Booking & Transaction History Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = LightCardBg),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = "Orders", tint = GoldGradientEnd, modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Customer Booking & Order History (${activeCustomerOrders.size})",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDarkPrimary
                                )
                            }
                        }

                        if (activeCustomerOrders.isEmpty()) {
                            Surface(
                                color = LightContentBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Inventory2, contentDescription = null, tint = TextDarkSecondary, modifier = Modifier.size(32.dp))
                                        Text("No past booking or sales orders found for this client.", fontSize = 12.sp, color = TextDarkSecondary)
                                    }
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                activeCustomerOrders.forEach { order ->
                                    Surface(
                                        color = LightContentBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder),
                                        modifier = Modifier.fillMaxWidth()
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
                                                Column {
                                                    Text(
                                                        text = "Order #${order.id}",
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextDarkPrimary
                                                    )
                                                    Text(
                                                        text = "${order.pickupDate} • ${order.orderType} Order",
                                                        fontSize = 11.sp,
                                                        color = TextDarkSecondary
                                                    )
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    // Status Badges
                                                    if (order.isReturned || order.hireStatus.equals("Purchased", ignoreCase = true)) {
                                                        Surface(
                                                            color = Color(0xFFE8F5E9),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text(
                                                                text = if (order.isReturned) "RETURNED" else "COMPLETED",
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = Color(0xFF2E7D32),
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    } else {
                                                        Surface(
                                                            color = Color(0xFFFFEBEE),
                                                            shape = RoundedCornerShape(4.dp)
                                                        ) {
                                                            Text(
                                                                text = order.hireStatus.uppercase(),
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = StatusRed,
                                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }

                                                    Text(
                                                        text = "£${String.format("%.2f", order.totalCost)}",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TextDarkPrimary
                                                    )

                                                    if (onPrintReceipt != null) {
                                                        IconButton(
                                                            onClick = { onPrintReceipt(order) },
                                                            modifier = Modifier.size(28.dp).testTag("print_receipt_btn_${order.id}")
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Print,
                                                                contentDescription = "Print Receipt",
                                                                tint = GoldGradientEnd,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }

                                            // Return & Pickup Details
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "Event: ${order.eventName.ifBlank { "Formal Event" }} • Pickup: ${order.pickupDate} • Due Return: ${order.returnDate}",
                                                    fontSize = 10.sp,
                                                    color = TextDarkSecondary
                                                )
                                                Text(
                                                    text = "Stylist: ${order.cashierName}",
                                                    fontSize = 10.sp,
                                                    color = TextDarkSecondary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        } else {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                contentAlignment = Alignment.Center
            ) {
                Text("Select a client from directory to view full profile details", fontSize = 14.sp, color = TextDarkSecondary)
            }
        }
    }

    // Add Customer Dialog
    if (showAddCustomerDialog) {
        AlertDialog(
            onDismissRequest = { showAddCustomerDialog = false },
            title = { Text("Add New Customer Profile", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth().testTag("add_cust_name_input"), singleLine = true) }
                    item { OutlinedTextField(value = newPhone, onValueChange = { newPhone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth().testTag("add_cust_phone_input"), singleLine = true) }
                    item { OutlinedTextField(value = newEmail, onValueChange = { newEmail = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth().testTag("add_cust_email_input"), singleLine = true) }
                    item { OutlinedTextField(value = newAddress, onValueChange = { newAddress = it }, label = { Text("Store/Client Address") }, modifier = Modifier.fillMaxWidth().testTag("add_cust_address_input"), singleLine = true) }
                    item { OutlinedTextField(value = newEventType, onValueChange = { newEventType = it }, label = { Text("Event / Party Details") }, modifier = Modifier.fillMaxWidth().testTag("add_cust_event_input"), singleLine = true) }

                    item {
                        Text("Tailoring Specs", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = newChest, onValueChange = { newChest = it }, label = { Text("Chest") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = newWaist, onValueChange = { newWaist = it }, label = { Text("Waist") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = newSleeve, onValueChange = { newSleeve = it }, label = { Text("Sleeve") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = newLeg, onValueChange = { newLeg = it }, label = { Text("Leg") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = newCollar, onValueChange = { newCollar = it }, label = { Text("Collar") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = newShoe, onValueChange = { newShoe = it }, label = { Text("Shoe") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }

                    item { OutlinedTextField(value = newFittingNotes, onValueChange = { newFittingNotes = it }, label = { Text("Tailoring Notes") }, modifier = Modifier.fillMaxWidth(), maxLines = 2) }
                    item { OutlinedTextField(value = newPreferences, onValueChange = { newPreferences = it }, label = { Text("Personal Preferences") }, modifier = Modifier.fillMaxWidth(), maxLines = 2) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank()) {
                            val c = Customer(
                                id = "cust_${System.currentTimeMillis() % 100000}",
                                name = newName.trim(),
                                phone = newPhone.ifBlank { "07000 000000" },
                                email = newEmail.ifBlank { "client@elbe.co.uk" },
                                address = newAddress,
                                eventType = newEventType.ifBlank { "General Purchase" },
                                chestSize = newChest,
                                waistSize = newWaist,
                                sleeveLength = newSleeve,
                                insideLeg = newLeg,
                                collarSize = newCollar,
                                shoeSize = newShoe,
                                fittingNotes = newFittingNotes,
                                personalPreferences = newPreferences
                            )
                            onAddCustomer(c)
                        }
                        showAddCustomerDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("submit_add_customer_btn")
                ) {
                    Text("SAVE CLIENT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddCustomerDialog = false }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }

    // Edit Customer Dialog
    if (editingCustomer != null) {
        val cust = editingCustomer!!
        var eName by remember { mutableStateOf(cust.name) }
        var ePhone by remember { mutableStateOf(cust.phone) }
        var eEmail by remember { mutableStateOf(cust.email) }
        var eAddress by remember { mutableStateOf(cust.address) }
        var eEventType by remember { mutableStateOf(cust.eventType) }
        var eChest by remember { mutableStateOf(cust.chestSize) }
        var eWaist by remember { mutableStateOf(cust.waistSize) }
        var eSleeve by remember { mutableStateOf(cust.sleeveLength) }
        var eLeg by remember { mutableStateOf(cust.insideLeg) }
        var eCollar by remember { mutableStateOf(cust.collarSize) }
        var eShoe by remember { mutableStateOf(cust.shoeSize) }
        var eFittingNotes by remember { mutableStateOf(cust.fittingNotes) }
        var ePreferences by remember { mutableStateOf(cust.personalPreferences) }

        AlertDialog(
            onDismissRequest = { editingCustomer = null },
            title = { Text("Edit Client Profile", fontSize = 16.sp, fontWeight = FontWeight.Bold) },
            text = {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item { OutlinedTextField(value = eName, onValueChange = { eName = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth().testTag("edit_cust_name_input"), singleLine = true) }
                    item { OutlinedTextField(value = ePhone, onValueChange = { ePhone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth().testTag("edit_cust_phone_input"), singleLine = true) }
                    item { OutlinedTextField(value = eEmail, onValueChange = { eEmail = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
                    item { OutlinedTextField(value = eAddress, onValueChange = { eAddress = it }, label = { Text("Address") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }
                    item { OutlinedTextField(value = eEventType, onValueChange = { eEventType = it }, label = { Text("Event Details") }, modifier = Modifier.fillMaxWidth(), singleLine = true) }

                    item {
                        Text("Tailoring Specs", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextDarkSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = eChest, onValueChange = { eChest = it }, label = { Text("Chest") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = eWaist, onValueChange = { eWaist = it }, label = { Text("Waist") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = eSleeve, onValueChange = { eSleeve = it }, label = { Text("Sleeve") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = eLeg, onValueChange = { eLeg = it }, label = { Text("Leg") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = eCollar, onValueChange = { eCollar = it }, label = { Text("Collar") }, modifier = Modifier.weight(1f), singleLine = true)
                            OutlinedTextField(value = eShoe, onValueChange = { eShoe = it }, label = { Text("Shoe") }, modifier = Modifier.weight(1f), singleLine = true)
                        }
                    }

                    item { OutlinedTextField(value = eFittingNotes, onValueChange = { eFittingNotes = it }, label = { Text("Fitting Notes") }, modifier = Modifier.fillMaxWidth(), maxLines = 2) }
                    item { OutlinedTextField(value = ePreferences, onValueChange = { ePreferences = it }, label = { Text("Preferences") }, modifier = Modifier.fillMaxWidth(), maxLines = 2) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = cust.copy(
                            name = eName.trim(),
                            phone = ePhone.trim(),
                            email = eEmail.trim(),
                            address = eAddress.trim(),
                            eventType = eEventType.trim(),
                            chestSize = eChest.trim(),
                            waistSize = eWaist.trim(),
                            sleeveLength = eSleeve.trim(),
                            insideLeg = eLeg.trim(),
                            collarSize = eCollar.trim(),
                            shoeSize = eShoe.trim(),
                            fittingNotes = eFittingNotes.trim(),
                            personalPreferences = ePreferences.trim()
                        )
                        onEditCustomer(updated)
                        editingCustomer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("submit_edit_customer_btn")
                ) {
                    Text("SAVE CHANGES", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCustomer = null }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }

    // Delete Customer Dialog
    if (deletingCustomer != null) {
        AlertDialog(
            onDismissRequest = { deletingCustomer = null },
            title = { Text("Delete Customer Profile", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete profile '${deletingCustomer!!.name}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteCustomer?.invoke(deletingCustomer!!)
                        deletingCustomer = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed, contentColor = Color.White)
                ) {
                    Text("DELETE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCustomer = null }) {
                    Text("CANCEL", color = TextDarkSecondary)
                }
            }
        )
    }
}

@Composable
private fun MeasurementChip(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = LightContentBg,
        shape = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, fontSize = 9.sp, color = TextDarkSecondary, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value.ifBlank { "N/A" }, fontSize = 12.sp, color = TextDarkPrimary, fontWeight = FontWeight.Bold)
        }
    }
}

