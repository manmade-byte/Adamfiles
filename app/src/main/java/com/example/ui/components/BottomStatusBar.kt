package com.example.ui.components

import android.app.DatePickerDialog
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun BottomStatusBar(
    printerStatus: com.example.bluetooth.PrinterConnectionStatus = com.example.bluetooth.PrinterConnectionStatus.Disconnected,
    onOpenPrinterModal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var timeOffsetMs by remember { mutableStateOf(0L) }
    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showToast by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf("Time & Date Updated!") }

    // UK Time Zone (Europe/London GMT/BST)
    val ukTimeZone = remember { TimeZone.getTimeZone("Europe/London") }
    val timeFormat = remember {
        SimpleDateFormat("HH:mm:ss", Locale.UK).apply {
            timeZone = ukTimeZone
        }
    }
    val dateFormat = remember {
        SimpleDateFormat("dd MMM yyyy", Locale.UK).apply {
            timeZone = ukTimeZone
        }
    }

    // Live clock ticker in UK Time
    LaunchedEffect(timeOffsetMs) {
        while (true) {
            val now = Date(System.currentTimeMillis() + timeOffsetMs)
            currentTime = timeFormat.format(now)
            currentDate = dateFormat.format(now)
            kotlinx.coroutines.delay(1000)
        }
    }

    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .background(DarkFooterBg)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Left: Connected dot | Printer icon | Card Reader icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(StatusGreen)
                    )
                    Text(
                        text = "Connected",
                        color = TextGrayLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .clickable(enabled = onOpenPrinterModal != null) { onOpenPrinterModal?.invoke() }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .testTag("status_bar_printer_btn")
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(
                                when (printerStatus) {
                                    is com.example.bluetooth.PrinterConnectionStatus.Connected -> StatusGreen
                                    is com.example.bluetooth.PrinterConnectionStatus.Connecting,
                                    is com.example.bluetooth.PrinterConnectionStatus.Scanning -> GoldPrimary
                                    is com.example.bluetooth.PrinterConnectionStatus.Error -> StatusRed
                                    else -> Color.Gray
                                }
                            )
                    )
                    Icon(
                        imageVector = Icons.Default.Print,
                        contentDescription = "Bluetooth Printer Status",
                        tint = when (printerStatus) {
                            is com.example.bluetooth.PrinterConnectionStatus.Connected -> StatusGreen
                            else -> TextGrayLight
                        },
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = when (printerStatus) {
                            is com.example.bluetooth.PrinterConnectionStatus.Connected -> when (printerStatus.transport) {
                                com.example.bluetooth.PrinterTransport.WIFI_DIRECT -> "Wi-Fi Direct: Connected (${printerStatus.deviceName})"
                                com.example.bluetooth.PrinterTransport.WIFI_LAN -> "Wi-Fi LAN: Connected (${printerStatus.deviceName})"
                                else -> "BT Printer: Connected (${printerStatus.deviceName})"
                            }
                            is com.example.bluetooth.PrinterConnectionStatus.Connecting -> "Printer: Connecting (${printerStatus.deviceName})..."
                            is com.example.bluetooth.PrinterConnectionStatus.Scanning -> "Printer: Scanning..."
                            is com.example.bluetooth.PrinterConnectionStatus.Error -> "Printer: Error"
                            else -> "Printer: Disconnected (BT / Wi-Fi Direct)"
                        },
                        color = when (printerStatus) {
                            is com.example.bluetooth.PrinterConnectionStatus.Connected -> StatusGreen
                            else -> TextGrayLight
                        },
                        fontSize = 11.sp,
                        fontWeight = if (printerStatus is com.example.bluetooth.PrinterConnectionStatus.Connected) FontWeight.Bold else FontWeight.Normal
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CreditCard,
                        contentDescription = "Card Reader",
                        tint = TextGrayLight,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Card Reader",
                        color = TextGrayLight,
                        fontSize = 11.sp
                    )
                }
            }

            // Right: Version
            Text(
                text = "Software Version: ELBE POS v2.2.0",
                color = TextGrayMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal
            )
        }

        // Floating Toast Feedback
        AnimatedVisibility(
            visible = showToast,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 4.dp)
        ) {
            Surface(
                color = StatusGreen,
                contentColor = Color.White,
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(12.dp))
                    Text(toastMessage, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    // Time & Date Update Modal
    if (showUpdateDialog) {
        var customDateInput by remember { mutableStateOf(currentDate) }
        var customTimeInput by remember { mutableStateOf(currentTime) }

        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            containerColor = DarkHeaderBg,
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.EditCalendar, contentDescription = null, tint = GoldPrimary)
                    Text("Update System Date & Time", color = TextWhite, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Current POS Terminal Time: $currentTime\nDate: $currentDate",
                        color = TextGrayLight,
                        fontSize = 12.sp
                    )

                    HorizontalDivider(color = TextGrayMuted.copy(alpha = 0.3f))

                    Text("PRESET QUICK UPDATES", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldPrimary, letterSpacing = 1.sp)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                timeOffsetMs = 0L
                                val now = Date()
                                currentTime = timeFormat.format(now)
                                currentDate = dateFormat.format(now)
                                customTimeInput = currentTime
                                customDateInput = currentDate
                                toastMessage = "Synced to Real Time!"
                                showToast = true
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                            modifier = Modifier.weight(1f).testTag("sync_realtime_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("NOW (REAL TIME)", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                timeOffsetMs += 86400000L // +24 hours
                                val now = Date(System.currentTimeMillis() + timeOffsetMs)
                                currentTime = timeFormat.format(now)
                                currentDate = dateFormat.format(now)
                                customTimeInput = currentTime
                                customDateInput = currentDate
                                toastMessage = "Advanced +1 Day!"
                                showToast = true
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextWhite),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TextGrayMuted),
                            modifier = Modifier.weight(1f).testTag("add_1_day_btn")
                        ) {
                            Text("+1 DAY", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Text("MANUAL CUSTOM DATE & TIME", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = GoldPrimary, letterSpacing = 1.sp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customDateInput,
                            onValueChange = { customDateInput = it },
                            label = { Text("Date (e.g. 01 Aug 2026)", color = TextGrayMuted) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                                focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                            ),
                            modifier = Modifier.weight(1f).testTag("input_custom_date"),
                            singleLine = true
                        )

                        Button(
                            onClick = {
                                val cal = Calendar.getInstance(ukTimeZone)
                                try {
                                    val parsed = SimpleDateFormat("dd MMM yyyy", Locale.UK).apply { timeZone = ukTimeZone }.parse(customDateInput)
                                    if (parsed != null) cal.time = parsed
                                } catch (e: Exception) {}

                                DatePickerDialog(
                                    context,
                                    { _, year, month, dayOfMonth ->
                                        val selectedCal = Calendar.getInstance(ukTimeZone)
                                        selectedCal.set(year, month, dayOfMonth)
                                        val newDateStr = SimpleDateFormat("dd MMM yyyy", Locale.UK).apply { timeZone = ukTimeZone }.format(selectedCal.time)
                                        customDateInput = newDateStr
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            modifier = Modifier.testTag("open_calendar_picker_btn")
                        ) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Pick Date from Calendar", modifier = Modifier.size(18.dp))
                        }
                    }

                    OutlinedTextField(
                        value = customTimeInput,
                        onValueChange = { customTimeInput = it },
                        label = { Text("Time (e.g. 14:30:00)", color = TextGrayMuted) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextWhite, unfocusedTextColor = TextWhite,
                            focusedBorderColor = GoldPrimary, unfocusedBorderColor = TextGrayMuted
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("input_custom_time"),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        try {
                            val parseFormat = SimpleDateFormat("dd MMM yyyy HH:mm:ss", Locale.getDefault())
                            val parsedDate = parseFormat.parse("$customDateInput $customTimeInput")
                            if (parsedDate != null) {
                                timeOffsetMs = parsedDate.time - System.currentTimeMillis()
                                currentTime = customTimeInput
                                currentDate = customDateInput
                                toastMessage = "Date & Time Updated!"
                                showToast = true
                            }
                        } catch (e: Exception) {
                            toastMessage = "Refreshed Terminal Clock!"
                            showToast = true
                        }
                        showUpdateDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("apply_time_date_btn")
                ) {
                    Text("APPLY UPDATE", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) {
                    Text("CANCEL", color = TextGrayMuted)
                }
            }
        )
    }

    LaunchedEffect(showToast) {
        if (showToast) {
            kotlinx.coroutines.delay(2500)
            showToast = false
        }
    }
}
