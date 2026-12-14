package com.example.ui.dialogs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Customer
import com.example.ui.theme.*

@Composable
fun EditCustomerModal(
    customer: Customer,
    onDismiss: () -> Unit,
    onSave: (Customer) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(customer.name) }
    var phone by rememberSaveable { mutableStateOf(customer.phone) }
    var email by rememberSaveable { mutableStateOf(customer.email) }
    var address by rememberSaveable { mutableStateOf(customer.address) }
    var eventType by rememberSaveable { mutableStateOf(customer.eventType) }
    var chest by rememberSaveable { mutableStateOf(customer.chestSize) }
    var waist by rememberSaveable { mutableStateOf(customer.waistSize) }
    var sleeve by rememberSaveable { mutableStateOf(customer.sleeveLength) }
    var leg by rememberSaveable { mutableStateOf(customer.insideLeg) }
    var collar by rememberSaveable { mutableStateOf(customer.collarSize) }
    var shoe by rememberSaveable { mutableStateOf(customer.shoeSize) }
    var fittingNotes by rememberSaveable { mutableStateOf(customer.fittingNotes) }
    var preferences by rememberSaveable { mutableStateOf(customer.personalPreferences) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkRightPaneBg,
        title = {
            Text(
                text = "Customer Profile & Measurements",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextWhite
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name", color = TextGrayMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_modal_name")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.weight(1f).testTag("edit_modal_phone")
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.weight(1f).testTag("edit_modal_email")
                    )
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address", color = TextGrayMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_modal_address")
                )

                OutlinedTextField(
                    value = eventType,
                    onValueChange = { eventType = it },
                    label = { Text("Occasion / Event Context", color = TextGrayMuted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("edit_modal_event")
                )

                Text("Tailoring Specs & Sizes", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = chest, onValueChange = { chest = it }, label = { Text("Chest", color = TextGrayMuted, fontSize = 10.sp) }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = waist, onValueChange = { waist = it }, label = { Text("Waist", color = TextGrayMuted, fontSize = 10.sp) }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = sleeve, onValueChange = { sleeve = it }, label = { Text("Sleeve", color = TextGrayMuted, fontSize = 10.sp) }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted), modifier = Modifier.weight(1f), singleLine = true)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = leg, onValueChange = { leg = it }, label = { Text("Leg", color = TextGrayMuted, fontSize = 10.sp) }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = collar, onValueChange = { collar = it }, label = { Text("Collar", color = TextGrayMuted, fontSize = 10.sp) }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted), modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = shoe, onValueChange = { shoe = it }, label = { Text("Shoe", color = TextGrayMuted, fontSize = 10.sp) }, colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextWhite, unfocusedTextColor = TextWhite, focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted), modifier = Modifier.weight(1f), singleLine = true)
                }

                OutlinedTextField(
                    value = fittingNotes,
                    onValueChange = { fittingNotes = it },
                    label = { Text("Fitting & Alteration Notes", color = TextGrayMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                    ),
                    modifier = Modifier.fillMaxWidth().height(70.dp),
                    maxLines = 2
                )

                OutlinedTextField(
                    value = preferences,
                    onValueChange = { preferences = it },
                    label = { Text("Personal Preferences", color = TextGrayMuted) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                        focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                    ),
                    modifier = Modifier.fillMaxWidth().height(70.dp),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        customer.copy(
                            name = name,
                            phone = phone,
                            email = email,
                            address = address,
                            eventType = eventType,
                            chestSize = chest,
                            waistSize = waist,
                            sleeveLength = sleeve,
                            insideLeg = leg,
                            collarSize = collar,
                            shoeSize = shoe,
                            fittingNotes = fittingNotes,
                            personalPreferences = preferences
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("save_customer_profile_button")
            ) {
                Text("Save Profile", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextGrayMuted)
            }
        }
    )
}

