package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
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
import com.example.data.model.CategoryItem
import com.example.data.model.StoreLocation
import com.example.data.model.User
import com.example.ui.theme.*

@Composable
fun SettingsModal(
    currentPrinterIp: String,
    currentCardReaderIp: String,
    currentTaxRate: Double,
    currentLateFee: Double,
    categoriesList: List<CategoryItem> = emptyList(),
    usersList: List<User> = emptyList(),
    storesList: List<StoreLocation> = emptyList(),
    currentUserRole: String = "Admin",
    onAddCategory: (String, String) -> Unit = { _, _ -> },
    onDeleteCategory: (String) -> Unit = {},
    onSaveUser: (User) -> Unit = {},
    onToggleUserActive: (String, Boolean) -> Unit = { _, _ -> },
    onDeleteUser: (String) -> Unit = {},
    onSaveStore: (StoreLocation) -> Unit = {},
    onDeleteStore: (StoreLocation) -> Unit = {},
    onDismiss: () -> Unit,
    onSaveSettings: (String, String, Double, Double) -> Unit
) {
    val canManageUsers = currentUserRole.equals("Admin", ignoreCase = true) || currentUserRole.equals("Manager", ignoreCase = true)
    var activeTab by remember { mutableStateOf(0) } // 0: Hardware & Config, 1: User Access Panel

    var printerIp by remember { mutableStateOf(currentPrinterIp) }
    var cardReaderIp by remember { mutableStateOf(currentCardReaderIp) }
    var taxRate by remember { mutableStateOf(currentTaxRate.toString()) }
    var lateFee by remember { mutableStateOf(currentLateFee.toString()) }
    var newCategoryName by remember { mutableStateOf("") }

    // Create / Edit User State
    var showUserDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<User?>(null) }
    var inputFullName by remember { mutableStateOf("") }
    var inputUsername by remember { mutableStateOf("") }
    var inputRole by remember { mutableStateOf("Cashier") } // Admin, Cashier, Staff
    var inputStore by remember { mutableStateOf("1 Church Street, Weybridge, KT13 8BY") }
    var inputPin by remember { mutableStateOf("1234") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkRightPaneBg,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "ELBE POS Back-End & Management",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )

                // Tab Switcher Row
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TabPill(
                        title = "Hardware & POS Rules",
                        icon = Icons.Default.Settings,
                        isSelected = activeTab == 0,
                        onClick = { activeTab = 0 },
                        testTag = "tab_hardware_config"
                    )
                    TabPill(
                        title = "User Access & Permissions (${usersList.size})",
                        icon = Icons.Default.Security,
                        isSelected = activeTab == 1,
                        onClick = { activeTab = 1 },
                        testTag = "tab_user_access"
                    )
                }
            }
        },
        text = {
            Box(modifier = Modifier.fillMaxWidth().heightIn(min = 360.dp, max = 460.dp)) {
                if (activeTab == 0) {
                    // TAB 0: Hardware Endpoints & POS Rules
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Hardware Integration Endpoints",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )

                        OutlinedTextField(
                            value = printerIp,
                            onValueChange = { printerIp = it },
                            label = { Text("Thermal Receipt Printer IP / Port", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = cardReaderIp,
                            onValueChange = { cardReaderIp = it },
                            label = { Text("Verifone EMV Payment Terminal IP", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Tax Rates, Timezone & Rental Policy Rules",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary,
                            modifier = Modifier.padding(top = 4.dp)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = taxRate,
                                onValueChange = { taxRate = it },
                                label = { Text("Tax Rate (%)", color = TextGrayMuted) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                                    focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = lateFee,
                                onValueChange = { lateFee = it },
                                label = { Text("Late Fee (£/day)", color = TextGrayMuted) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                                    focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            OutlinedTextField(
                                value = "London (GMT/BST)",
                                onValueChange = { },
                                readOnly = true,
                                label = { Text("POS System Timezone", color = TextGrayMuted) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                                    focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                                ),
                                modifier = Modifier.weight(1.2f).testTag("system_timezone_input")
                            )
                        }
                    }
                } else {
                    // TAB 1: User Access & Role-Based Security Panel
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "STORE STAFF & ROLE-BASED ACCESS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary
                            )

                            if (canManageUsers) {
                                Button(
                                    onClick = {
                                        editingUser = null
                                        inputFullName = ""
                                        inputUsername = ""
                                        inputRole = "Cashier"
                                        inputStore = "1 Church Street, Weybridge, KT13 8BY"
                                        inputPin = "1234"
                                        showUserDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("create_user_button")
                                ) {
                                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("CREATE NEW USER", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Surface(
                                    color = StatusRed.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "READ-ONLY ACCESS (CASHIER)",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = StatusRed,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(usersList, key = { it.id }) { user ->
                                Card(
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(containerColor = DarkHeaderBg),
                                    modifier = Modifier.fillMaxWidth().testTag("user_item_${user.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp).fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(user.fullName, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                                Surface(
                                                    color = if (user.role == "Admin") GoldPrimary.copy(alpha = 0.2f) else StatusBlue.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        user.role.uppercase(),
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (user.role == "Admin") GoldPrimary else StatusBlue,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            val displayPin = if (canManageUsers) user.pin else "••••"
                                            Text("@${user.username} • Store: ${user.storeLocation} • PIN: $displayPin", fontSize = 10.sp, color = TextGrayMuted)
                                        }

                                        if (canManageUsers) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // Activate / Deactivate Toggle
                                                IconButton(
                                                    onClick = { onToggleUserActive(user.id, !user.isActive) },
                                                    modifier = Modifier.size(28.dp).testTag("toggle_active_${user.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = if (user.isActive) Icons.Default.CheckCircle else Icons.Default.Block,
                                                        contentDescription = "Toggle Active Status",
                                                        tint = if (user.isActive) StatusGreen else StatusRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                // Edit Button
                                                IconButton(
                                                    onClick = {
                                                        editingUser = user
                                                        inputFullName = user.fullName
                                                        inputUsername = user.username
                                                        inputRole = user.role
                                                        inputStore = user.storeLocation
                                                        inputPin = user.pin
                                                        showUserDialog = true
                                                    },
                                                    modifier = Modifier.size(28.dp).testTag("edit_user_${user.id}")
                                                ) {
                                                    Icon(Icons.Default.Edit, contentDescription = "Edit User", tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                                }

                                                // Delete Button
                                                IconButton(
                                                    onClick = { onDeleteUser(user.id) },
                                                    modifier = Modifier.size(28.dp).testTag("delete_user_${user.id}")
                                                ) {
                                                    Icon(Icons.Default.Delete, contentDescription = "Delete User", tint = StatusRed, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Active",
                                                tint = StatusGreen,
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
        },
        confirmButton = {
            if (activeTab == 0) {
                Button(
                    onClick = {
                        onSaveSettings(
                            printerIp,
                            cardReaderIp,
                            taxRate.toDoubleOrNull() ?: 20.0,
                            lateFee.toDoubleOrNull() ?: 25.0
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("save_settings_button")
                ) {
                    Text("Save Settings", fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = TextWhite),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text("Close User Access Panel", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextGrayMuted)
            }
        }
    )

    // User Create / Edit Dialog
    if (showUserDialog) {
        AlertDialog(
            onDismissRequest = { showUserDialog = false },
            containerColor = DarkHeaderBg,
            title = {
                val currentEditUser = editingUser
                Text(
                    text = if (currentEditUser == null) "Create New User Account" else "Edit User Account: ${currentEditUser.fullName}",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = inputFullName,
                        onValueChange = { inputFullName = it },
                        label = { Text("Full Name (e.g. Elbek)", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("user_input_fullname"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = inputUsername,
                        onValueChange = { inputUsername = it },
                        label = { Text("Username (e.g. elbek)", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("user_input_username"),
                        singleLine = true
                    )

                    // Role Selection Row
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Role Permission Level:", fontSize = 11.sp, color = TextGrayMuted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Admin", "Cashier", "Staff").forEach { role ->
                                val isSel = inputRole == role
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSel) GoldPrimary else DarkRightPaneBg)
                                        .clickable { inputRole = role }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("user_role_$role")
                                ) {
                                    Text(role, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (isSel) GoldOnPrimary else TextWhite)
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = inputStore,
                        onValueChange = { inputStore = it },
                        label = { Text("Assigned Store Location", color = TextGrayMuted) },
                        placeholder = { Text("e.g. ELBE Weybridge Store, Kingston, Savile Row") },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("user_input_store"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = inputPin,
                        onValueChange = { inputPin = it },
                        label = { Text("4-Digit Security PIN Code", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary),
                        modifier = Modifier.fillMaxWidth().testTag("user_input_pin"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputFullName.isNotBlank() && inputUsername.isNotBlank()) {
                            val currentEditUser = editingUser
                            val newUser = User(
                                id = currentEditUser?.id ?: "usr_${System.currentTimeMillis() % 100000}",
                                username = inputUsername.trim().lowercase(),
                                pin = inputPin.ifBlank { "1234" },
                                fullName = inputFullName.trim().uppercase(),
                                role = inputRole,
                                storeLocation = inputStore.ifBlank { "ELBE Weybridge Store" },
                                isActive = currentEditUser?.isActive ?: true
                            )
                            onSaveUser(newUser)
                        }
                        showUserDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    modifier = Modifier.testTag("submit_user_button")
                ) {
                    Text("SAVE USER ACCOUNT", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUserDialog = false }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }
}

@Composable
private fun TabPill(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isSelected) GoldPrimary else DarkHeaderBg)
            .border(1.dp, if (isSelected) GoldPrimary else TextGrayMuted, RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = if (isSelected) GoldOnPrimary else TextGrayLight, modifier = Modifier.size(14.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) GoldOnPrimary else TextGrayLight
            )
        }
    }
}
