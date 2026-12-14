package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*

import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.runtime.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TopHeaderBar(
    storeLocation: String,
    staffName: String,
    userRole: String = "Admin",
    printerStatus: com.example.bluetooth.PrinterConnectionStatus = com.example.bluetooth.PrinterConnectionStatus.Disconnected,
    onOpenStoreManager: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onOpenBluetoothPrinter: (() -> Unit)? = null,
    onOpenBarcodeScanner: (() -> Unit)? = null,
    onLogout: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isCashier = userRole.equals("Cashier", ignoreCase = true)
    var currentTime by remember { mutableStateOf("") }
    var currentDate by remember { mutableStateOf("") }

    val ukTimeZone = remember { TimeZone.getTimeZone("Europe/London") }
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.UK).apply { timeZone = ukTimeZone } }
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy", Locale.UK).apply { timeZone = ukTimeZone } }

    LaunchedEffect(Unit) {
        while (true) {
            val now = Date()
            currentTime = timeFormat.format(now)
            currentDate = dateFormat.format(now)
            kotlinx.coroutines.delay(1000)
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .background(DarkHeaderBg)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left branding: Live Time & Date | STORE: KINGSTON | STAFF: EMMA B.
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(GoldPrimary.copy(alpha = 0.15f))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
                    .testTag("top_header_time_date_display"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccessTime,
                    contentDescription = "System Time & Date",
                    tint = GoldPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (currentTime.isNotBlank()) "$currentTime • $currentDate" else "Loading time...",
                    color = TextWhite,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(24.dp)
                    .background(Color.White.copy(alpha = 0.2f))
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Clickable Store Location Badge
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(GoldPrimary.copy(alpha = 0.15f))
                        .border(1.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .clickable(enabled = !isCashier) { onOpenStoreManager?.invoke() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .testTag("top_bar_store_selector"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = "Switch Store Location",
                        tint = GoldPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "STORE: $storeLocation",
                        color = TextWhite,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Text(
                    text = "STAFF: $staffName",
                    color = TextGrayLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Right actions: Bell (0), Avatar, Settings, Logout
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Notification Bell
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { }
                    .padding(6.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = TextGrayLight,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = " (0)",
                        color = TextGrayLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // User Avatar, Name & Role Badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_icon_1785379090978),
                    contentDescription = "Staff Avatar",
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                )
                Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                    Text(
                        text = staffName,
                        color = TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(GoldPrimary.copy(alpha = 0.2f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = userRole.uppercase(),
                            color = GoldPrimary,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Bluetooth Printer Button
            if (onOpenBluetoothPrinter != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenBluetoothPrinter() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("top_bar_bt_printer_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    if (printerStatus is com.example.bluetooth.PrinterConnectionStatus.Connected) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(StatusGreen)
                        )
                    }

                    val connectedStatus = printerStatus as? com.example.bluetooth.PrinterConnectionStatus.Connected
                    val isWireless = connectedStatus?.transport == com.example.bluetooth.PrinterTransport.WIFI_DIRECT ||
                        connectedStatus?.transport == com.example.bluetooth.PrinterTransport.WIFI_LAN
                    Icon(
                        imageVector = if (isWireless) Icons.Default.Wifi else Icons.Default.Bluetooth,
                        contentDescription = "POS Printer",
                        tint = if (connectedStatus != null) StatusGreen else GoldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = when (connectedStatus?.transport) {
                            com.example.bluetooth.PrinterTransport.WIFI_DIRECT -> "Wi-Fi Direct (Online)"
                            com.example.bluetooth.PrinterTransport.WIFI_LAN -> "Wi-Fi Printer (Online)"
                            com.example.bluetooth.PrinterTransport.OFFICE_IPP -> "A4 Printer (Online)"
                            com.example.bluetooth.PrinterTransport.BLUETOOTH_SPP,
                            com.example.bluetooth.PrinterTransport.BLUETOOTH_BLE -> "POS Printer (Online)"
                            null -> "POS Printer"
                        },
                        color = if (connectedStatus != null) StatusGreen else TextWhite,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Settings Button (Managerial Action - Hidden for Cashier)
            if (!isCashier) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenSettings() }
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("settings_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = TextGrayLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Settings",
                        color = TextGrayLight,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Logout / Lock Terminal Button
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onLogout?.invoke() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .testTag("logout_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = "Lock Terminal",
                    tint = TextGrayLight,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Lock Terminal",
                    color = TextGrayLight,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
