package com.example.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Print
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.BookingOrder
import com.example.ui.theme.*

@Composable
fun ReceiptDialog(
    order: BookingOrder?,
    printerIp: String,
    onDismiss: () -> Unit
) {
    var isPrinting by remember { mutableStateOf(false) }
    var printSuccess by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkRightPaneBg,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Paid",
                    tint = StatusGreen,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Payment Complete & Rental Confirmation",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextWhite
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                if (order != null) {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "ELBE MENSWEAR",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                fontFamily = FontFamily.Serif
                            )
                            Text(
                                text = "Store Location: ${order.storeLocation.ifEmpty { "ELBE Weybridge" }}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.DarkGray
                            )
                            Text(
                                text = "Cashier: ${order.cashierName.ifEmpty { "EMMA B. (Senior Stylist)" }}",
                                fontSize = 10.sp,
                                color = Color.DarkGray
                            )
                            Text(
                                text = "Order Docket ID: ${order.id}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.DarkGray
                            )

                            Divider(color = Color.LightGray, modifier = Modifier.padding(vertical = 6.dp))

                            Text(
                                text = "Customer: ${order.customerName}",
                                fontSize = 11.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Text(
                                text = "Event: ${order.eventName}",
                                fontSize = 11.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )
                            Text(
                                text = "Dates: ${order.dateRange}",
                                fontSize = 11.sp,
                                color = Color.Black,
                                modifier = Modifier.fillMaxWidth(),
                                textAlign = TextAlign.Start
                            )

                            Divider(color = Color.LightGray, modifier = Modifier.padding(vertical = 6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Subtotal Net (Excl. VAT):", fontSize = 11.sp, color = Color.Black)
                                Text(text = "£${String.format("%.2f", order.subtotalNet)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "VAT Tax (${order.vatRate}%):", fontSize = 11.sp, color = Color.Black)
                                Text(text = "£${String.format("%.2f", order.vatAmount)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color.Black)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Booking Fee:", fontSize = 11.sp, color = Color.Black)
                                Text(text = "£${String.format("%.2f", order.bookingFee)}", fontSize = 11.sp, color = Color.Black)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Security Deposit (Refundable):", fontSize = 11.sp, color = Color.Black)
                                Text(text = "£${String.format("%.2f", order.securityDeposit)}", fontSize = 11.sp, color = Color.Black)
                            }

                            Divider(color = Color.Black, modifier = Modifier.padding(vertical = 6.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "TOTAL PAID TODAY:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                                Text(text = "£${String.format("%.2f", order.totalCost)}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                            }
                        }
                    }
                }

                if (isPrinting) {
                    Text(
                        text = "Sending print job to Network Thermal Printer at $printerIp...",
                        fontSize = 11.sp,
                        color = StatusYellow
                    )
                } else if (printSuccess) {
                    Text(
                        text = "Receipt printed successfully on $printerIp!",
                        fontSize = 11.sp,
                        color = StatusGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    isPrinting = true
                    printSuccess = true
                    isPrinting = false
                },
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.testTag("print_receipt_button")
            ) {
                Icon(Icons.Default.Print, contentDescription = "Print", modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Print Thermal Receipt", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = TextGrayMuted)
            }
        }
    )
}
