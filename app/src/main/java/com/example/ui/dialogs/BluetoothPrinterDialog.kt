package com.example.ui.dialogs

import android.Manifest
import android.content.Context
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bluetooth.BluetoothPrinterDevice
import com.example.bluetooth.BluetoothPrinterManager
import com.example.bluetooth.PaperWidth
import com.example.bluetooth.PrinterConnectionStatus
import com.example.bluetooth.PrinterTransport
import com.example.data.model.BookingOrder
import com.example.ui.theme.*
import com.example.wireless.WifiDirectManager
import com.example.wireless.WirelessPrintHelper

@Composable
fun BluetoothPrinterDialog(
    printerManager: BluetoothPrinterManager,
    currentStatus: PrinterConnectionStatus,
    discoveredDevices: List<BluetoothPrinterDevice>,
    wifiDirectManager: WifiDirectManager? = null,
    activeOrderToPrint: BookingOrder? = null,
    cashierName: String = "EMMA B.",
    storeLocation: String = "ELBE Weybridge Store",
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedPrinterTab by remember { mutableStateOf(0) } // 0 = Bluetooth, 1 = Wi-Fi Direct & Wireless
    var permissionGranted by remember { mutableStateOf(printerManager.hasPermissions(context)) }

    val currentPaperWidth by printerManager.paperWidth.collectAsState()
    val autoPrintEnabled by printerManager.autoPrintOnPayment.collectAsState()

    // Launcher for Android 12+ Bluetooth permissions
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        permissionGranted = permissions.values.all { it }
        if (permissionGranted) {
            printerManager.connectDefaultOrFirstAvailable(context)
        }
    }

    val requestPermissionsAndConnect = {
        if (!permissionGranted) {
            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN
                )
            } else {
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.BLUETOOTH,
                    Manifest.permission.BLUETOOTH_ADMIN
                )
            }
            permissionLauncher.launch(perms)
        } else {
            printerManager.connectDefaultOrFirstAvailable(context)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.width(540.dp),
        shape = RoundedCornerShape(12.dp),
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
                        if (selectedPrinterTab == 1) Icons.Default.Wifi else Icons.Default.Bluetooth,
                        contentDescription = "Wireless & Bluetooth POS Printer",
                        tint = GoldPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = "Wireless & Bluetooth POS Printer",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDarkPrimary
                        )
                        Text(
                            text = "Wi-Fi Direct (P2P), Wireless TCP/Print Service, Bluetooth SPP & BLE",
                            fontSize = 11.sp,
                            color = TextDarkSecondary
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_bt_dialog_btn")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextDarkSecondary)
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Transport Mode Selector (Bluetooth vs Wi-Fi Direct & Wireless)
                if (wifiDirectManager != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(DarkHeaderBg)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Button(
                            onClick = { selectedPrinterTab = 0 },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedPrinterTab == 0) GoldPrimary else Color.Transparent,
                                contentColor = if (selectedPrinterTab == 0) GoldOnPrimary else TextWhite
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("tab_bt_printer")
                        ) {
                            Icon(Icons.Default.Bluetooth, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bluetooth (SPP / BLE)", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }

                        Button(
                            onClick = { selectedPrinterTab = 1 },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedPrinterTab == 1) GoldPrimary else Color.Transparent,
                                contentColor = if (selectedPrinterTab == 1) GoldOnPrimary else TextWhite
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("tab_wifi_direct_printer")
                        ) {
                            Icon(Icons.Default.Wifi, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Wi-Fi Direct & Wireless", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                if (selectedPrinterTab == 1 && wifiDirectManager != null) {
                    WifiDirectPrinterTab(
                        context = context,
                        wifiDirectManager = wifiDirectManager,
                        printerManager = printerManager,
                        currentPrinterStatus = currentStatus
                    )
                } else {
                // Connection Status Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when (currentStatus) {
                            is PrinterConnectionStatus.Connected -> StatusGreen.copy(alpha = 0.12f)
                            is PrinterConnectionStatus.Connecting -> GoldPrimary.copy(alpha = 0.12f)
                            is PrinterConnectionStatus.Error -> StatusRed.copy(alpha = 0.12f)
                            else -> LightContentBg
                        }
                    ),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        when (currentStatus) {
                            is PrinterConnectionStatus.Connected -> StatusGreen
                            is PrinterConnectionStatus.Connecting -> GoldPrimary
                            is PrinterConnectionStatus.Error -> StatusRed
                            else -> LightCardBorder
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when (currentStatus) {
                                            is PrinterConnectionStatus.Connected -> StatusGreen
                                            is PrinterConnectionStatus.Connecting -> GoldPrimary
                                            is PrinterConnectionStatus.Scanning -> GoldPrimary
                                            is PrinterConnectionStatus.Error -> StatusRed
                                            else -> Color.Gray
                                        }
                                    )
                            )

                            Column {
                                Text(
                                    text = when (currentStatus) {
                                        is PrinterConnectionStatus.Connected -> "CONNECTED: ${currentStatus.deviceName}"
                                        is PrinterConnectionStatus.Connecting -> "CONNECTING to ${currentStatus.deviceName}..."
                                        is PrinterConnectionStatus.Scanning -> "SCANNING FOR PRINTERS..."
                                        is PrinterConnectionStatus.Error -> "STATUS: ERROR"
                                        else -> "STATUS: DISCONNECTED"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDarkPrimary
                                )

                                if (currentStatus is PrinterConnectionStatus.Connected) {
                                    val transportLabel = when (currentStatus.transport) {
                                        PrinterTransport.WIFI_DIRECT -> "Wi-Fi Direct"
                                        PrinterTransport.WIFI_LAN -> "Wi-Fi LAN"
                                        PrinterTransport.OFFICE_IPP -> "Wi-Fi A4 printer"
                                        PrinterTransport.BLUETOOTH_BLE -> "BLE GATT"
                                        PrinterTransport.BLUETOOTH_SPP -> "Bluetooth SPP"
                                    }
                                    Text(
                                        text = "$transportLabel (${currentStatus.deviceAddress}) • ${if (currentPaperWidth == PaperWidth.WIDTH_58MM) "58mm (32 cols)" else "80mm (48 cols)"}",
                                        fontSize = 10.sp,
                                        color = TextDarkSecondary
                                    )
                                } else if (currentStatus is PrinterConnectionStatus.Error) {
                                    Text(
                                        text = currentStatus.message,
                                        fontSize = 10.sp,
                                        color = StatusRed
                                    )
                                } else {
                                    Text(
                                        text = "SPP UUID 00001101 / GATT 000018f0 • Tap Connect to link",
                                        fontSize = 10.sp,
                                        color = TextDarkSecondary
                                    )
                                }
                            }
                        }

                        if (currentStatus is PrinterConnectionStatus.Connected) {
                            OutlinedButton(
                                onClick = { printerManager.disconnect() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier.testTag("bt_disconnect_btn")
                            ) {
                                Text("DISCONNECT", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Button(
                                onClick = requestPermissionsAndConnect,
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("connect_bluetooth_printer_btn")
                            ) {
                                Icon(Icons.Default.BluetoothConnected, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Connect Bluetooth Printer", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Scan & Available Devices Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DISCOVERED BLUETOOTH PRINTERS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkSecondary
                    )

                    Button(
                        onClick = {
                            if (!permissionGranted) {
                                val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    arrayOf(
                                        Manifest.permission.BLUETOOTH_SCAN,
                                        Manifest.permission.BLUETOOTH_CONNECT
                                    )
                                } else {
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.BLUETOOTH,
                                        Manifest.permission.BLUETOOTH_ADMIN
                                    )
                                }
                                permissionLauncher.launch(perms)
                            } else {
                                printerManager.startScan(context)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkSidebarBg, contentColor = TextWhite),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("bt_scan_printers_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan", modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (permissionGranted) "SCAN" else "GRANT PERMS & SCAN", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Printers List
                if (discoveredDevices.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .background(LightContentBg, RoundedCornerShape(8.dp))
                            .border(1.dp, LightCardBorder, RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.PrintDisabled, contentDescription = null, tint = TextDarkSecondary, modifier = Modifier.size(24.dp))
                            Text("No Bluetooth printers found yet.", fontSize = 11.sp, color = TextDarkSecondary)
                            Text("Tap 'Connect Bluetooth Printer' or 'SCAN' to search for thermal terminals.", fontSize = 10.sp, color = TextDarkSecondary)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 140.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(discoveredDevices, key = { it.address }) { dev ->
                            val isThisConnected = currentStatus is PrinterConnectionStatus.Connected && currentStatus.deviceAddress == dev.address

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (!isThisConnected) {
                                            printerManager.connectToDevice(context, dev)
                                        }
                                    }
                                    .testTag("bt_device_item_${dev.address}"),
                                shape = RoundedCornerShape(6.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isThisConnected) SelectedCategoryBg else LightContentBg
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isThisConnected) SelectedCategoryBorder else LightCardBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Print,
                                            contentDescription = null,
                                            tint = if (isThisConnected) GoldPrimary else TextDarkSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )

                                        Column {
                                            Text(
                                                text = dev.name,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDarkPrimary
                                            )
                                            Text(
                                                text = "MAC: ${dev.address} ${if (dev.isPaired) "• Paired" else ""}",
                                                fontSize = 9.sp,
                                                color = TextDarkSecondary
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!dev.isPaired) {
                                            OutlinedButton(
                                                onClick = { printerManager.pairDevice(context, dev) },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldPrimary),
                                                border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                                                shape = RoundedCornerShape(4.dp),
                                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                                modifier = Modifier.height(26.dp).testTag("pair_dev_btn_${dev.address}")
                                            ) {
                                                Text("PAIR", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        Button(
                                            onClick = { printerManager.connectToDevice(context, dev) },
                                            enabled = !isThisConnected,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isThisConnected) StatusGreen else GoldPrimary,
                                                contentColor = if (isThisConnected) TextWhite else GoldOnPrimary
                                            ),
                                            shape = RoundedCornerShape(4.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.height(26.dp).testTag("connect_dev_btn_${dev.address}")
                                        ) {
                                            Text(
                                                text = if (isThisConnected) "CONNECTED" else "CONNECT",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Optional Network LAN Section
                var showLanSection by remember { mutableStateOf(false) }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLanSection = !showLanSection }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (showLanSection) "▼ Hide Wi-Fi Printer" else "► Wi-Fi Printer (HP / office printer): connect by IP address",
                        fontSize = 10.sp,
                        color = TextDarkSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                    if (showLanSection) {
                        var networkIpInput by remember { mutableStateOf(printerManager.lastNetworkAddress() ?: "192.168.0.193") }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = networkIpInput,
                                onValueChange = { networkIpInput = it },
                                label = { Text("Printer IP address", fontSize = 9.sp) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = TextDarkPrimary,
                                    unfocusedTextColor = TextDarkPrimary,
                                    focusedBorderColor = GoldPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("network_printer_ip_input"),
                                singleLine = true
                            )

                            Button(
                                onClick = { printerManager.connectToNetworkPrinter(context, networkIpInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = TextWhite),
                                shape = RoundedCornerShape(6.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("connect_network_printer_btn")
                            ) {
                                Text("CONNECT", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Shared Paper Width & Checkout Auto-Print Configuration Card (Applies to Bluetooth & Wi-Fi Direct)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = CardDefaults.cardColors(containerColor = LightContentBg),
                    border = androidx.compose.foundation.BorderStroke(1.dp, LightCardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "PAPER ROLL WIDTH",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDarkSecondary
                                )
                                Text(
                                    text = if (currentPaperWidth == PaperWidth.WIDTH_58MM) "58mm standard (32 characters per line)" else "80mm wide (48 characters per line)",
                                    fontSize = 10.sp,
                                    color = TextDarkSecondary
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(DarkHeaderBg)
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                val is58 = currentPaperWidth == PaperWidth.WIDTH_58MM
                                Button(
                                    onClick = { printerManager.setPaperWidth(PaperWidth.WIDTH_58MM, context) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (is58) GoldPrimary else Color.Transparent,
                                        contentColor = if (is58) GoldOnPrimary else TextWhite
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(28.dp).testTag("paper_width_58mm_btn")
                                ) {
                                    Text("58mm", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }

                                Button(
                                    onClick = { printerManager.setPaperWidth(PaperWidth.WIDTH_80MM, context) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (!is58) GoldPrimary else Color.Transparent,
                                        contentColor = if (!is58) GoldOnPrimary else TextWhite
                                    ),
                                    shape = RoundedCornerShape(4.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(28.dp).testTag("paper_width_80mm_btn")
                                ) {
                                    Text("80mm", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        HorizontalDivider(color = LightCardBorder, thickness = 0.5.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-print on payment complete",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDarkPrimary
                                )
                                Text(
                                    text = "Automatically stream ESC/POS receipt & kick drawer on checkout",
                                    fontSize = 10.sp,
                                    color = TextDarkSecondary
                                )
                            }

                            Switch(
                                checked = autoPrintEnabled,
                                onCheckedChange = { enabled ->
                                    printerManager.setAutoPrintOnPayment(enabled, context)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = GoldOnPrimary,
                                    checkedTrackColor = GoldPrimary,
                                    uncheckedThumbColor = Color.Gray,
                                    uncheckedTrackColor = DarkSidebarBg
                                ),
                                modifier = Modifier.testTag("auto_print_toggle")
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // ANDROID SYSTEM WIRELESS PRINT (Works with any Wi-Fi Direct / Mopria / OS Print Service)
                OutlinedButton(
                    onClick = {
                        if (activeOrderToPrint != null) {
                            WirelessPrintHelper.printOrderViaAndroidPrintService(
                                context = context,
                                order = activeOrderToPrint,
                                cartItems = emptyList(),
                                storeLocation = storeLocation,
                                cashierName = cashierName
                            )
                        } else {
                            val label = when (currentStatus) {
                                is PrinterConnectionStatus.Connected -> "${currentStatus.deviceName} (${currentStatus.transport.name})"
                                else -> "Android Wireless Print Service"
                            }
                            WirelessPrintHelper.printTestPageViaAndroidPrintService(
                                context = context,
                                storeLocation = storeLocation,
                                cashierName = cashierName,
                                wifiDirectStatusLabel = label
                            )
                        }
                    },
                    border = androidx.compose.foundation.BorderStroke(1.dp, DarkHeaderBg),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("wifi_direct_system_print_btn")
                ) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = DarkHeaderBg, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Wireless PDF Print", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkHeaderBg)
                }

                // TEST PRINT BUTTON (Outputs sample receipt layout with cash drawer kick ESC p and paper cut GS V 66 0)
                Button(
                    onClick = {
                        printerManager.sendTestPrint(
                            context = context,
                            cashierName = cashierName,
                            storeLocation = storeLocation
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkHeaderBg,
                        contentColor = GoldPrimary
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.testTag("test_print_btn")
                ) {
                    Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Test Print", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                // PRINT ACTIVE DOCKET / RECEIPT IF AN ORDER IS LOADED
                if (activeOrderToPrint != null) {
                    Button(
                        onClick = { printerManager.printOrderReceipt(context, activeOrderToPrint, cashierName, storeLocation, kickDrawer = true) },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.testTag("bt_print_active_receipt_btn")
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Print Docket #${activeOrderToPrint.id}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("dismiss_bt_dialog_btn")
            ) {
                Text("DONE", color = TextDarkSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
