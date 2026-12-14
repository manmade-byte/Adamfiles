package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Receipt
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
import androidx.compose.ui.window.Dialog
import com.example.data.model.Customer
import com.example.data.model.PaymentSplitItem
import com.example.ui.theme.*

import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentModal(
    totalCost: Double,
    customerName: String,
    customer: Customer? = null,
    eventName: String = "Groom Party: Wilson Wedding",
    dateRange: String = DateUtils.getDefaultDateRangeString(),
    collectionDate: String = DateUtils.getTodayDateString(),
    returnDate: String = DateUtils.getDefaultReturnDateString(),
    onDismiss: () -> Unit,
    onConfirmPayment: (List<PaymentSplitItem>) -> Unit,
    onPreviewReceipt: () -> Unit = {}
) {
    var splitList by remember { mutableStateOf<List<PaymentSplitItem>>(emptyList()) }
    var customSplitAmount by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf("EMV Card") }
    var methodDropdownExpanded by remember { mutableStateOf(false) }

    val paymentMethodOptions = listOf(
        "EMV Card",
        "Cash",
        "Gift Voucher",
        "BACS Transfer",
        "Cheque",
        "Store Credit"
    )

    val totalPaidSoFar = splitList.sumOf { it.amount }
    val remainingBalance = (totalCost - totalPaidSoFar).coerceAtLeast(0.0)

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = DarkRightPaneBg),
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .padding(4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Checkout & Payment Terminal",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextWhite
                        )
                        Text(
                            text = "Customer: $customerName",
                            fontSize = 11.sp,
                            color = TextGrayMuted
                        )
                    }

                    OutlinedButton(
                        onClick = onPreviewReceipt,
                        shape = RoundedCornerShape(6.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("payment_modal_preview_receipt")
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Preview Docket", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Compact Customer Profile & Booking Info
                Card(
                    shape = RoundedCornerShape(6.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkHeaderBg),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val custName = customer?.name ?: customerName
                        val custTel = customer?.phone?.ifEmpty { "07946 091242" } ?: "07946 091242"
                        val custEmail = customer?.email?.ifEmpty { "david.wilson@mayfair.co.uk" } ?: "david.wilson@mayfair.co.uk"

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Customer: $custName ($custTel)", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = TextWhite)
                            Text(custEmail, fontSize = 10.sp, color = TextGrayLight)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Event: $eventName", fontSize = 10.sp, color = TextGrayMuted)
                            Text("Collection: $collectionDate  |  Return: $returnDate", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldPrimary)
                        }
                    }
                }

                // Balance Summary Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(6.dp),
                        colors = CardDefaults.cardColors(containerColor = DarkHeaderBg),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text("TOTAL ORDER DUE", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextGrayMuted)
                            Text("£${String.format("%.2f", totalCost)}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (remainingBalance == 0.0) StatusGreen.copy(alpha = 0.2f) else DarkHeaderBg
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = "REMAINING DUE",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingBalance == 0.0) StatusGreen else GoldPrimary
                            )
                            Text(
                                text = "£${String.format("%.2f", remainingBalance)}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (remainingBalance == 0.0) StatusGreen else GoldPrimary
                            )
                        }
                    }
                }

                Text(
                    text = "Payment Method & Split Configuration:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextGrayLight
                )

                // Payment Method Dropdown & Amount Entry Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Payment Method Dropdown
                    ExposedDropdownMenuBox(
                        expanded = methodDropdownExpanded,
                        onExpandedChange = { methodDropdownExpanded = !methodDropdownExpanded },
                        modifier = Modifier.weight(1.4f)
                    ) {
                        OutlinedTextField(
                            value = selectedMethod,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Method", fontSize = 11.sp, color = GoldPrimary) },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextWhite),
                            trailingIcon = {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = GoldPrimary)
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite,
                                unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary,
                                unfocusedBorderColor = TextGrayMuted
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .menuAnchor()
                                .height(58.dp)
                                .fillMaxWidth()
                        )

                        ExposedDropdownMenu(
                            expanded = methodDropdownExpanded,
                            onDismissRequest = { methodDropdownExpanded = false },
                            modifier = Modifier.background(DarkHeaderBg)
                        ) {
                            paymentMethodOptions.forEach { method ->
                                DropdownMenuItem(
                                    text = { Text(method, color = TextWhite, fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                    onClick = {
                                        selectedMethod = method
                                        methodDropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Amount Input Field
                    OutlinedTextField(
                        value = customSplitAmount,
                        onValueChange = { customSplitAmount = it },
                        label = { Text("Amount (£)", fontSize = 11.sp, color = GoldPrimary) },
                        placeholder = { Text(String.format("%.2f", remainingBalance), fontSize = 13.sp, color = TextGrayMuted) },
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextWhite),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite,
                            unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary,
                            unfocusedBorderColor = TextGrayMuted
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(58.dp)
                    )

                    // Add Split Button
                    Button(
                        onClick = {
                            val amt = customSplitAmount.toDoubleOrNull() ?: remainingBalance
                            if (amt > 0) {
                                splitList = splitList + PaymentSplitItem(selectedMethod, amt)
                                customSplitAmount = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(58.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Split", modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+ Split", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // List of added payment splits
                if (splitList.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 100.dp)
                    ) {
                        splitList.forEachIndexed { idx, split ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(DarkHeaderBg)
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Payment, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(12.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(split.method, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextWhite)
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("£${String.format("%.2f", split.amount)}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = StatusGreen)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    IconButton(
                                        onClick = { splitList = splitList.filterIndexed { i, _ -> i != idx } },
                                        modifier = Modifier.size(20.dp)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove", tint = StatusRed, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Action Buttons Footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("CANCEL", color = TextGrayMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            val finalSplits = if (splitList.isEmpty()) {
                                listOf(PaymentSplitItem(selectedMethod, totalCost))
                            } else splitList
                            onConfirmPayment(finalSplits)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("confirm_payment_button")
                    ) {
                        Text(
                            text = if (splitList.isEmpty()) "PAY FULL £${String.format("%.2f", totalCost)}" else "COMPLETE PAYMENT",
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}
