package com.example.ui.dialogs

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bluetooth.BluetoothPrinterManager
import com.example.bluetooth.PrinterConnectionStatus
import com.example.bluetooth.PrinterTransport
import com.example.ui.theme.*
import com.example.wireless.WifiDirectManager
import com.example.wireless.WifiDirectStatus

@Composable
fun WifiDirectPrinterTab(
    context: Context,
    wifiDirectManager: WifiDirectManager,
    printerManager: BluetoothPrinterManager,
    currentPrinterStatus: PrinterConnectionStatus,
    modifier: Modifier = Modifier
) {
    val p2pStatus by wifiDirectManager.connectionStatus.collectAsStateWithLifecycle()
    val p2pPeers by wifiDirectManager.discoveredPeers.collectAsStateWithLifecycle()
    val nsdPrinters by wifiDirectManager.wirelessPrinters.collectAsStateWithLifecycle()
    val isWifiP2pEnabled by wifiDirectManager.isWifiP2pEnabled.collectAsStateWithLifecycle()
    val isP2pSupported by wifiDirectManager.isP2pSupported.collectAsStateWithLifecycle()
    val thisDeviceName by wifiDirectManager.thisDeviceName.collectAsStateWithLifecycle()

    var hasWifiPerms by remember { mutableStateOf(wifiDirectManager.hasPermissions(context)) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val wifiPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasWifiPerms = results.values.all { it }
        if (hasWifiPerms) {
            pendingAction?.invoke()
        }
        pendingAction = null
    }

    fun runWithWifiPermission(action: () -> Unit) {
        if (wifiDirectManager.hasPermissions(context)) {
            hasWifiPerms = true
            action()
        } else {
            pendingAction = action
            wifiPermLauncher.launch(wifiDirectManager.requiredPermissions())
        }
    }

    val connectedP2p = p2pStatus as? WifiDirectStatus.Connected
    var targetIpInput by remember(connectedP2p?.targetPrinterIp, connectedP2p?.groupOwnerIp) {
        mutableStateOf(
            connectedP2p?.targetPrinterIp
                ?: connectedP2p?.groupOwnerIp
                ?: "192.168.49.1"
        )
    }
    var targetPortInput by remember(connectedP2p?.targetPrinterPort) {
        mutableStateOf((connectedP2p?.targetPrinterPort ?: 9100).toString())
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Wi-Fi Direct Status Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(
                containerColor = when (p2pStatus) {
                    is WifiDirectStatus.Connected -> StatusGreen.copy(alpha = 0.12f)
                    is WifiDirectStatus.Connecting,
                    is WifiDirectStatus.Discovering -> GoldPrimary.copy(alpha = 0.12f)
                    is WifiDirectStatus.Error -> StatusRed.copy(alpha = 0.12f)
                    else -> LightContentBg
                }
            ),
            border = BorderStroke(
                1.dp,
                when (p2pStatus) {
                    is WifiDirectStatus.Connected -> StatusGreen
                    is WifiDirectStatus.Connecting,
                    is WifiDirectStatus.Discovering -> GoldPrimary
                    is WifiDirectStatus.Error -> StatusRed
                    else -> LightCardBorder
                }
            )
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(
                                    when (p2pStatus) {
                                        is WifiDirectStatus.Connected -> StatusGreen
                                        is WifiDirectStatus.Connecting,
                                        is WifiDirectStatus.Discovering -> GoldPrimary
                                        is WifiDirectStatus.Error -> StatusRed
                                        else -> if (isWifiP2pEnabled) Color(0xFF0284C7) else Color.Gray
                                    }
                                )
                        )
                        Column {
                            Text(
                                text = when (val st = p2pStatus) {
                                    is WifiDirectStatus.Connected -> "WI-FI DIRECT CONNECTED: ${st.deviceName}"
                                    is WifiDirectStatus.Connecting -> "CONNECTING P2P: ${st.deviceName}..."
                                    is WifiDirectStatus.Discovering -> "DISCOVERING WI-FI DIRECT PEERS..."
                                    is WifiDirectStatus.Error -> "WI-FI DIRECT NOTICE"
                                    else -> "WI-FI DIRECT: ${if (!isP2pSupported) "UNSUPPORTED" else if (isWifiP2pEnabled) "READY ($thisDeviceName)" else "IDLE (TAP SCAN)"}"
                                },
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDarkPrimary
                            )

                            val subtitleText = when (val st = p2pStatus) {
                                is WifiDirectStatus.Connected -> {
                                    val roleText = if (st.isGroupOwner) "Group Owner (Host)" else "P2P Client"
                                    val ipText = st.targetPrinterIp ?: st.groupOwnerIp ?: "Awaiting printer IP"
                                    "$roleText • Endpoint: $ipText:${st.targetPrinterPort}"
                                }
                                is WifiDirectStatus.Error -> st.message
                                else -> "Peer-to-peer wireless printing without a router (IEEE 802.11 P2P)"
                            }
                            Text(
                                text = subtitleText,
                                fontSize = 10.sp,
                                color = if (p2pStatus is WifiDirectStatus.Error) StatusRed else TextDarkSecondary
                            )
                        }
                    }

                    if (p2pStatus is WifiDirectStatus.Connected) {
                        OutlinedButton(
                            onClick = { wifiDirectManager.disconnect(context) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("wifi_direct_disconnect_btn")
                        ) {
                            Text("DISCONNECT P2P", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Group credentials when hosting a Wi-Fi Direct Group (useful for printers joining via WPA2)
                if (connectedP2p != null && (!connectedP2p.networkName.isNullOrBlank() || !connectedP2p.groupPassphrase.isNullOrBlank())) {
                    Surface(
                        color = DarkHeaderBg,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "P2P SSID: ${connectedP2p.networkName ?: "DIRECT-ELBE"}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = GoldPrimary
                            )
                            if (!connectedP2p.groupPassphrase.isNullOrBlank()) {
                                Text(
                                    text = "Passphrase: ${connectedP2p.groupPassphrase}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextWhite
                                )
                            }
                        }
                    }
                }

                // Primary Wi-Fi Direct Actions Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            runWithWifiPermission {
                                wifiDirectManager.discoverPeers(context)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("wifi_direct_scan_btn")
                    ) {
                        Icon(Icons.Default.WifiFind, contentDescription = "Scan Wi-Fi Direct", modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasWifiPerms) "Scan Wi-Fi Direct" else "Grant Perm & Scan",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            runWithWifiPermission {
                                wifiDirectManager.createGroup(context)
                            }
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = TextDarkPrimary),
                        border = BorderStroke(1.dp, GoldPrimary),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("wifi_direct_create_group_btn")
                    ) {
                        Icon(Icons.Default.WifiTethering, contentDescription = "Host Wi-Fi Direct Group", tint = GoldPrimary, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Host Group", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Discovered Wi-Fi Direct Peers
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "WI-FI DIRECT PEERS (${p2pPeers.size})",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextDarkSecondary
            )
            if (nsdPrinters.isNotEmpty()) {
                Text(
                    text = "${nsdPrinters.size} Wireless Service(s) Found",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = StatusGreen
                )
            }
        }

        if (p2pPeers.isEmpty() && nsdPrinters.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(82.dp)
                    .background(LightContentBg, RoundedCornerShape(8.dp))
                    .border(1.dp, LightCardBorder, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Wifi, contentDescription = null, tint = TextDarkSecondary, modifier = Modifier.size(20.dp))
                    Text("No nearby Wi-Fi Direct peers detected yet.", fontSize = 11.sp, color = TextDarkSecondary, fontWeight = FontWeight.Medium)
                    Text("Turn on Wi-Fi Direct on your printer/device and tap 'Scan Wi-Fi Direct'.", fontSize = 9.5.sp, color = TextDarkSecondary)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 120.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(p2pPeers, key = { "p2p_${it.deviceAddress}" }) { peer ->
                    val isPeerConnected = connectedP2p?.deviceAddress == peer.deviceAddress ||
                        peer.status == android.net.wifi.p2p.WifiP2pDevice.CONNECTED
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isPeerConnected) {
                                runWithWifiPermission {
                                    wifiDirectManager.connectToPeer(context, peer)
                                }
                            }
                            .testTag("wifi_direct_peer_${peer.deviceAddress}"),
                        shape = RoundedCornerShape(6.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isPeerConnected) SelectedCategoryBg else LightContentBg
                        ),
                        border = BorderStroke(1.dp, if (isPeerConnected) SelectedCategoryBorder else LightCardBorder)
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    Icons.Default.Wifi,
                                    contentDescription = null,
                                    tint = if (isPeerConnected) StatusGreen else GoldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = peer.deviceName,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDarkPrimary
                                    )
                                    Text(
                                        text = "${peer.deviceAddress} • ${peer.statusLabel()}${if (peer.isGroupOwner) " • GO" else ""}",
                                        fontSize = 9.sp,
                                        color = TextDarkSecondary
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    runWithWifiPermission {
                                        wifiDirectManager.connectToPeer(context, peer)
                                    }
                                },
                                enabled = !isPeerConnected,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isPeerConnected) StatusGreen else GoldPrimary,
                                    contentColor = if (isPeerConnected) TextWhite else GoldOnPrimary
                                ),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("wifi_direct_connect_peer_${peer.deviceAddress}")
                            ) {
                                Text(if (isPeerConnected) "CONNECTED" else "CONNECT", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                items(nsdPrinters, key = { "nsd_${it.hostAddress}_${it.port}" }) { nsd ->
                    val isBound = currentPrinterStatus is PrinterConnectionStatus.Connected &&
                        currentPrinterStatus.deviceAddress == "${nsd.hostAddress}:${nsd.port}"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nsd_printer_item_${nsd.hostAddress}"),
                        shape = RoundedCornerShape(6.dp),
                        colors = CardDefaults.cardColors(containerColor = if (isBound) SelectedCategoryBg else LightContentBg),
                        border = BorderStroke(1.dp, if (isBound) SelectedCategoryBorder else LightCardBorder)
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
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Print, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(nsd.serviceName, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextDarkPrimary)
                                    Text("${nsd.hostAddress}:${nsd.port} (${nsd.serviceType})", fontSize = 9.sp, color = TextDarkSecondary)
                                }
                            }

                            Button(
                                onClick = {
                                    targetIpInput = nsd.hostAddress
                                    targetPortInput = nsd.port.toString()
                                    wifiDirectManager.bindTargetPrinterEndpoint(nsd.hostAddress, nsd.port, nsd.serviceName)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isBound) StatusGreen else DarkHeaderBg,
                                    contentColor = TextWhite
                                ),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(28.dp)
                                    .testTag("nsd_printer_connect_${nsd.hostAddress}")
                            ) {
                                Text(if (isBound) "ACTIVE" else "USE PRINTER", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Wireless Print Socket Endpoint (Auto-filled from Wi-Fi Direct Group Owner or editable for client printers)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = LightContentBg),
            border = BorderStroke(1.dp, LightCardBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WIRELESS / WI-FI DIRECT SOCKET ENDPOINT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDarkSecondary
                    )
                    if (currentPrinterStatus is PrinterConnectionStatus.Connected &&
                        (currentPrinterStatus.transport == PrinterTransport.WIFI_DIRECT ||
                            currentPrinterStatus.transport == PrinterTransport.WIFI_LAN)
                    ) {
                        Text(
                            text = "● Ready (${currentPrinterStatus.deviceAddress})",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = StatusGreen
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = targetIpInput,
                        onValueChange = { targetIpInput = it },
                        label = { Text("Peer / Printer IP", fontSize = 9.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextDarkPrimary,
                            unfocusedTextColor = TextDarkPrimary,
                            focusedBorderColor = GoldPrimary
                        ),
                        modifier = Modifier
                            .weight(1.7f)
                            .testTag("wifi_direct_ip_input")
                    )

                    OutlinedTextField(
                        value = targetPortInput,
                        onValueChange = { targetPortInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Port", fontSize = 9.sp) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextDarkPrimary,
                            unfocusedTextColor = TextDarkPrimary,
                            focusedBorderColor = GoldPrimary
                        ),
                        modifier = Modifier
                            .weight(0.8f)
                            .testTag("wifi_direct_port_input")
                    )

                    Button(
                        onClick = {
                            val port = targetPortInput.toIntOrNull() ?: 9100
                            if (connectedP2p != null) {
                                wifiDirectManager.bindTargetPrinterEndpoint(targetIpInput, port, connectedP2p.deviceName)
                            } else {
                                printerManager.connectToNetworkPrinter(context, targetIpInput, port)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = TextWhite),
                        shape = RoundedCornerShape(6.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("wifi_direct_bind_ip_btn")
                    ) {
                        Text(
                            text = if (connectedP2p != null) "LINK P2P IP" else "CONNECT",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
