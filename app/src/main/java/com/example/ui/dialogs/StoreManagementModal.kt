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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Store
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
import com.example.data.model.StoreLocation
import com.example.ui.theme.*

@Composable
fun StoreManagementModal(
    currentStoreLocation: String,
    storesList: List<StoreLocation>,
    onSelectStore: (String) -> Unit,
    onSaveStore: (StoreLocation) -> Unit,
    onDeleteStore: (StoreLocation) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddEditDialog by remember { mutableStateOf(false) }
    var editingStore by remember { mutableStateOf<StoreLocation?>(null) }
    var inputStoreName by remember { mutableStateOf("") }
    var inputStoreAddress by remember { mutableStateOf("") }
    var inputStorePhone by remember { mutableStateOf("") }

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
                        imageVector = Icons.Default.Store,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Text(
                        text = "Store",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextWhite
                    )
                }

                Button(
                    onClick = {
                        editingStore = null
                        inputStoreName = ""
                        inputStoreAddress = ""
                        inputStorePhone = ""
                        showAddEditDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("add_new_store_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("ADD STORE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 280.dp, max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Active Terminal Header Badge
                Card(
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = GoldPrimary.copy(alpha = 0.15f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .padding(12.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "ACTIVE TERMINAL LOCATION",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = GoldPrimary,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = currentStoreLocation,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextWhite
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Active Store",
                            tint = GoldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                Text(
                    text = "REGISTERED BRANCHES & STORES (${storesList.size})",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextGrayMuted,
                    letterSpacing = 0.8.sp
                )

                if (storesList.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No store locations found. Add one above.",
                            color = TextGrayMuted,
                            fontSize = 12.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        items(storesList, key = { it.id }) { store ->
                            val isActiveStore = store.name.equals(currentStoreLocation, ignoreCase = true)

                            Card(
                                shape = RoundedCornerShape(8.dp),
                                colors = CardDefaults.cardColors(containerColor = DarkHeaderBg),
                                border = if (isActiveStore) androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary) else null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("store_item_${store.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(12.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = store.name,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextWhite
                                            )
                                            if (isActiveStore) {
                                                Surface(
                                                    color = GoldPrimary.copy(alpha = 0.2f),
                                                    shape = RoundedCornerShape(4.dp)
                                                ) {
                                                    Text(
                                                        text = "ACTIVE",
                                                        fontSize = 8.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = GoldPrimary,
                                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (store.address.isNotBlank()) {
                                            Text(
                                                text = store.address,
                                                fontSize = 10.sp,
                                                color = TextGrayMuted
                                            )
                                        }
                                        if (store.phone.isNotBlank()) {
                                            Text(
                                                text = "Tel: ${store.phone}",
                                                fontSize = 9.sp,
                                                color = TextGrayMuted
                                            )
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (!isActiveStore) {
                                            OutlinedButton(
                                                onClick = {
                                                    onSelectStore(store.name)
                                                },
                                                shape = RoundedCornerShape(6.dp),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.testTag("select_store_${store.id}")
                                            ) {
                                                Text("SELECT", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        // Edit Button
                                        IconButton(
                                            onClick = {
                                                editingStore = store
                                                inputStoreName = store.name
                                                inputStoreAddress = store.address
                                                inputStorePhone = store.phone
                                                showAddEditDialog = true
                                            },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("edit_store_${store.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Edit Store Name",
                                                tint = GoldPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        // Delete Button
                                        IconButton(
                                            onClick = { onDeleteStore(store) },
                                            modifier = Modifier
                                                .size(32.dp)
                                                .testTag("delete_store_${store.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "Delete Store",
                                                tint = StatusRed,
                                                modifier = Modifier.size(16.dp)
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
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("close_store_manager_btn")
            ) {
                Text("DONE", fontWeight = FontWeight.Bold)
            }
        }
    )

    // Inner Add / Edit Store Dialog
    if (showAddEditDialog) {
        AlertDialog(
            onDismissRequest = { showAddEditDialog = false },
            containerColor = DarkHeaderBg,
            title = {
                val currentEditing = editingStore
                Text(
                    text = if (currentEditing == null) "Add New Store Location" else "Update Store Name & Details",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = inputStoreName,
                        onValueChange = { inputStoreName = it },
                        label = { Text("Store Name / Title", color = TextGrayMuted) },
                        placeholder = { Text("e.g. ELBE Weybridge Store") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_store_name"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = inputStoreAddress,
                        onValueChange = { inputStoreAddress = it },
                        label = { Text("Full Address", color = TextGrayMuted) },
                        placeholder = { Text("e.g. 1 Church Street, Weybridge, KT13 8BY") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_store_address"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = inputStorePhone,
                        onValueChange = { inputStorePhone = it },
                        label = { Text("Contact Telephone", color = TextGrayMuted) },
                        placeholder = { Text("e.g. +44 20 7946 0912") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_store_phone"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (inputStoreName.isNotBlank()) {
                            val currentEditing = editingStore
                            val oldStoreName = currentEditing?.name
                            val updatedStore = StoreLocation(
                                id = currentEditing?.id ?: "store_${System.currentTimeMillis() % 100000}",
                                name = inputStoreName.trim(),
                                address = inputStoreAddress.trim().ifBlank { inputStoreName.trim() },
                                phone = inputStorePhone.trim(),
                                isActive = currentEditing?.isActive ?: true
                            )
                            onSaveStore(updatedStore)

                            // If this store was currently active or selected, update current active store location
                            if (oldStoreName != null && oldStoreName.equals(currentStoreLocation, ignoreCase = true)) {
                                onSelectStore(updatedStore.name)
                            } else if (currentEditing == null && storesList.isEmpty()) {
                                onSelectStore(updatedStore.name)
                            }
                        }
                        showAddEditDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("save_store_button")
                ) {
                    Text("SAVE STORE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddEditDialog = false }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }
}
