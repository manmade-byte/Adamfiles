package com.example.wireless

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.NetworkInfo
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WpsInfo
import android.net.wifi.p2p.WifiP2pConfig
import android.net.wifi.p2p.WifiP2pDevice
import android.net.wifi.p2p.WifiP2pGroup
import android.net.wifi.p2p.WifiP2pInfo
import android.net.wifi.p2p.WifiP2pManager
import android.os.Build
import android.os.Looper
import android.widget.Toast
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class WifiDirectPeer(
    val deviceName: String,
    val deviceAddress: String,
    val status: Int,
    val primaryDeviceType: String = "",
    val isGroupOwner: Boolean = false
) {
    fun statusLabel(): String = when (status) {
        WifiP2pDevice.CONNECTED -> "Connected"
        WifiP2pDevice.INVITED -> "Invited"
        WifiP2pDevice.FAILED -> "Failed"
        WifiP2pDevice.AVAILABLE -> "Available"
        WifiP2pDevice.UNAVAILABLE -> "Unavailable"
        else -> "Unknown"
    }
}

data class DiscoveredWirelessPrinter(
    val serviceName: String,
    val hostAddress: String,
    val port: Int,
    val serviceType: String
)

sealed class WifiDirectStatus {
    object Idle : WifiDirectStatus()
    object Discovering : WifiDirectStatus()
    data class Connecting(val deviceName: String) : WifiDirectStatus()
    data class Connected(
        val deviceName: String,
        val deviceAddress: String,
        val groupOwnerIp: String?,
        val isGroupOwner: Boolean,
        val targetPrinterIp: String?,
        val targetPrinterPort: Int = 9100,
        val networkName: String? = null,
        val groupPassphrase: String? = null
    ) : WifiDirectStatus()
    data class Error(val message: String) : WifiDirectStatus()
}

/**
 * Manages real Android Wi-Fi Direct (P2P) peer discovery, group formation,
 * NSD wireless printer resolution (_pdl-datastream._tcp / _ipp._tcp),
 * and hands off connected printer endpoints to the ePOS printing pipeline.
 */
class WifiDirectManager(private val context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val wifiP2pManager: WifiP2pManager? by lazy {
        try {
            appContext.getSystemService(Context.WIFI_P2P_SERVICE) as? WifiP2pManager
        } catch (e: Exception) {
            null
        }
    }

    private var channel: WifiP2pManager.Channel? = null
    private var receiverRegistered = false
    private var lastSelectedPeer: WifiDirectPeer? = null

    private val nsdManager: NsdManager? by lazy {
        try {
            appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
        } catch (e: Exception) {
            null
        }
    }
    private val activeNsdListeners = mutableListOf<NsdManager.DiscoveryListener>()

    private val _isP2pSupported = MutableStateFlow(true)
    val isP2pSupported: StateFlow<Boolean> = _isP2pSupported.asStateFlow()

    private val _isWifiP2pEnabled = MutableStateFlow(false)
    val isWifiP2pEnabled: StateFlow<Boolean> = _isWifiP2pEnabled.asStateFlow()

    private val _thisDeviceName = MutableStateFlow("ELBE ePOS Terminal")
    val thisDeviceName: StateFlow<String> = _thisDeviceName.asStateFlow()

    private val _connectionStatus = MutableStateFlow<WifiDirectStatus>(WifiDirectStatus.Idle)
    val connectionStatus: StateFlow<WifiDirectStatus> = _connectionStatus.asStateFlow()

    private val _discoveredPeers = MutableStateFlow<List<WifiDirectPeer>>(emptyList())
    val discoveredPeers: StateFlow<List<WifiDirectPeer>> = _discoveredPeers.asStateFlow()

    private val _wirelessPrinters = MutableStateFlow<List<DiscoveredWirelessPrinter>>(emptyList())
    val wirelessPrinters: StateFlow<List<DiscoveredWirelessPrinter>> = _wirelessPrinters.asStateFlow()

    // Callback invoked automatically when Wi-Fi Direct establishes a printable endpoint
    var onWirelessPrinterReady: ((deviceName: String, targetIp: String, port: Int) -> Unit)? = null
    var onWifiDirectDisconnected: (() -> Unit)? = null

    private val peerListListener = WifiP2pManager.PeerListListener { peerList ->
        val peers = peerList.deviceList.map { device ->
            WifiDirectPeer(
                deviceName = device.deviceName.ifBlank { "Wi-Fi Direct Device" },
                deviceAddress = device.deviceAddress ?: "",
                status = device.status,
                primaryDeviceType = device.primaryDeviceType ?: "",
                isGroupOwner = device.isGroupOwner
            )
        }
        _discoveredPeers.value = peers
        if (_connectionStatus.value is WifiDirectStatus.Discovering && peers.isNotEmpty()) {
            _connectionStatus.value = WifiDirectStatus.Idle
        }
    }

    @SuppressLint("MissingPermission")
    private val connectionInfoListener = WifiP2pManager.ConnectionInfoListener { info: WifiP2pInfo? ->
        if (info == null || !info.groupFormed) return@ConnectionInfoListener

        val groupOwnerIp = info.groupOwnerAddress?.hostAddress
        val peerName = lastSelectedPeer?.deviceName ?: "Wi-Fi Direct Printer"
        val peerAddress = lastSelectedPeer?.deviceAddress ?: (groupOwnerIp ?: "Wi-Fi P2P")

        // If the remote printer is the Group Owner, its IP is groupOwnerIp.
        // If this ePOS device is the Group Owner, try NSD discovery / known printer IP.
        val resolvedTargetIp = if (!info.isGroupOwner) {
            groupOwnerIp
        } else {
            _wirelessPrinters.value.firstOrNull()?.hostAddress
        }

        val currentPort = (_connectionStatus.value as? WifiDirectStatus.Connected)?.targetPrinterPort ?: 9100

        _connectionStatus.value = WifiDirectStatus.Connected(
            deviceName = peerName,
            deviceAddress = peerAddress,
            groupOwnerIp = groupOwnerIp,
            isGroupOwner = info.isGroupOwner,
            targetPrinterIp = resolvedTargetIp,
            targetPrinterPort = currentPort
        )

        if (!resolvedTargetIp.isNullOrBlank()) {
            onWirelessPrinterReady?.invoke(peerName, resolvedTargetIp, currentPort)
        }

        // Request group info for SSID, passphrase, and connected client list
        try {
            val mgr = wifiP2pManager
            val ch = channel
            if (mgr != null && ch != null && hasPermissions(appContext)) {
                mgr.requestGroupInfo(ch) { group: WifiP2pGroup? ->
                    if (group != null) {
                        val clientPeer = group.clientList?.firstOrNull()
                        val updatedName = when {
                            !group.isGroupOwner && !group.owner?.deviceName.isNullOrBlank() -> group.owner.deviceName
                            clientPeer != null && clientPeer.deviceName.isNotBlank() -> clientPeer.deviceName
                            else -> peerName
                        }
                        val updatedAddr = when {
                            !group.isGroupOwner && !group.owner?.deviceAddress.isNullOrBlank() -> group.owner.deviceAddress
                            clientPeer != null && !clientPeer.deviceAddress.isNullOrBlank() -> clientPeer.deviceAddress
                            else -> peerAddress
                        }
                        val existing = _connectionStatus.value as? WifiDirectStatus.Connected
                        if (existing != null) {
                            _connectionStatus.value = existing.copy(
                                deviceName = updatedName,
                                deviceAddress = updatedAddr,
                                networkName = group.networkName,
                                groupPassphrase = group.passphrase
                            )
                            val targetIp = existing.targetPrinterIp
                            if (!targetIp.isNullOrBlank()) {
                                onWirelessPrinterReady?.invoke(updatedName, targetIp, existing.targetPrinterPort)
                            }
                        }
                    }
                }
            }
        } catch (_: SecurityException) {
            // Permission handled
        }

        // Also scan NSD services over the P2P interface to locate IPP/RAW printer ports automatically
        startNsdDiscovery()
    }

    private val p2pBroadcastReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission")
        override fun onReceive(ctx: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val mgr = wifiP2pManager ?: return
            val ch = channel ?: return

            when (action) {
                WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION -> {
                    val state = intent.getIntExtra(WifiP2pManager.EXTRA_WIFI_STATE, -1)
                    _isWifiP2pEnabled.value = (state == WifiP2pManager.WIFI_P2P_STATE_ENABLED)
                    if (state != WifiP2pManager.WIFI_P2P_STATE_ENABLED &&
                        _connectionStatus.value is WifiDirectStatus.Discovering
                    ) {
                        _connectionStatus.value = WifiDirectStatus.Error("Wi-Fi Direct is disabled. Enable Wi-Fi to use wireless P2P.")
                    }
                }

                WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION -> {
                    if (hasPermissions(appContext)) {
                        try {
                            mgr.requestPeers(ch, peerListListener)
                        } catch (_: SecurityException) {
                        }
                    }
                }

                WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION -> {
                    val networkInfo: NetworkInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO, NetworkInfo::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_NETWORK_INFO)
                    }

                    val p2pInfo: WifiP2pInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_WIFI_P2P_INFO, WifiP2pInfo::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_WIFI_P2P_INFO)
                    }

                    if (p2pInfo?.groupFormed == true || networkInfo?.isConnected == true) {
                        try {
                            mgr.requestConnectionInfo(ch, connectionInfoListener)
                        } catch (_: SecurityException) {
                        }
                    } else if (_connectionStatus.value is WifiDirectStatus.Connected) {
                        _connectionStatus.value = WifiDirectStatus.Idle
                        onWifiDirectDisconnected?.invoke()
                    }
                }

                WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION -> {
                    val device: WifiP2pDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_WIFI_P2P_DEVICE, WifiP2pDevice::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(WifiP2pManager.EXTRA_WIFI_P2P_DEVICE)
                    }
                    if (device != null && !device.deviceName.isNullOrBlank()) {
                        _thisDeviceName.value = device.deviceName
                    }
                }
            }
        }
    }

    init {
        initializeP2p()
    }

    @SuppressLint("MissingPermission")
    private fun initializeP2p() {
        val mgr = wifiP2pManager
        if (mgr == null) {
            _isP2pSupported.value = false
            return
        }

        try {
            channel = mgr.initialize(appContext, Looper.getMainLooper()) {
                // Channel disconnected; will re-init on next action
                channel = null
            }

            if (!receiverRegistered) {
                val filter = IntentFilter().apply {
                    addAction(WifiP2pManager.WIFI_P2P_STATE_CHANGED_ACTION)
                    addAction(WifiP2pManager.WIFI_P2P_PEERS_CHANGED_ACTION)
                    addAction(WifiP2pManager.WIFI_P2P_CONNECTION_CHANGED_ACTION)
                    addAction(WifiP2pManager.WIFI_P2P_THIS_DEVICE_CHANGED_ACTION)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    appContext.registerReceiver(p2pBroadcastReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    appContext.registerReceiver(p2pBroadcastReceiver, filter)
                }
                receiverRegistered = true
            }

            // Android 10+ sticky broadcast replacement: query current connection & device info on init
            val ch = channel
            if (ch != null && hasPermissions(appContext)) {
                try {
                    mgr.requestConnectionInfo(ch, connectionInfoListener)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        mgr.requestDeviceInfo(ch) { device ->
                            if (device != null && !device.deviceName.isNullOrBlank()) {
                                _thisDeviceName.value = device.deviceName
                            }
                        }
                    }
                } catch (_: SecurityException) {
                }
            }
        } catch (e: Exception) {
            _isP2pSupported.value = false
        }
    }

    fun hasPermissions(ctx: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun requiredPermissions(): Array<String> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    @SuppressLint("MissingPermission")
    fun discoverPeers(uiContext: Context) {
        if (!hasPermissions(uiContext)) {
            _connectionStatus.value = WifiDirectStatus.Error("Nearby Wi-Fi / Location permission is required for Wi-Fi Direct.")
            return
        }

        val mgr = wifiP2pManager
        if (mgr == null) {
            _isP2pSupported.value = false
            _connectionStatus.value = WifiDirectStatus.Error("Wi-Fi Direct (P2P) hardware is unavailable on this device.")
            return
        }
        if (channel == null) {
            channel = mgr.initialize(appContext, Looper.getMainLooper(), null)
        }
        val ch = channel ?: run {
            _connectionStatus.value = WifiDirectStatus.Error("Unable to initialize Wi-Fi Direct channel.")
            return
        }

        _connectionStatus.value = WifiDirectStatus.Discovering
        startNsdDiscovery()

        try {
            mgr.discoverPeers(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    try {
                        mgr.requestPeers(ch, peerListListener)
                    } catch (_: SecurityException) {
                    }
                }

                override fun onFailure(reason: Int) {
                    val msg = when (reason) {
                        WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct is not supported on this hardware."
                        WifiP2pManager.BUSY -> "Wi-Fi Direct is busy. Please wait a moment and try again."
                        else -> "Wi-Fi Direct discovery failed (code $reason). Ensure Wi-Fi & Location are turned on."
                    }
                    _connectionStatus.value = WifiDirectStatus.Error(msg)
                }
            })
        } catch (se: SecurityException) {
            _connectionStatus.value = WifiDirectStatus.Error("Missing Wi-Fi Direct permission.")
        }
    }

    @SuppressLint("MissingPermission")
    fun connectToPeer(uiContext: Context, peer: WifiDirectPeer) {
        if (!hasPermissions(uiContext)) {
            _connectionStatus.value = WifiDirectStatus.Error("Wi-Fi Direct permission is required to connect.")
            return
        }
        val mgr = wifiP2pManager ?: return
        val ch = channel ?: return

        lastSelectedPeer = peer
        _connectionStatus.value = WifiDirectStatus.Connecting(peer.deviceName)

        val config = WifiP2pConfig().apply {
            deviceAddress = peer.deviceAddress
            wps.setup = WpsInfo.PBC
            groupOwnerIntent = 0 // Prefer printer/peer as Group Owner when supported so its IP is immediately known
        }

        try {
            mgr.connect(ch, config, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    Toast.makeText(
                        uiContext,
                        "Wi-Fi Direct invitation sent to ${peer.deviceName}...",
                        Toast.LENGTH_SHORT
                    ).show()
                    try {
                        mgr.requestConnectionInfo(ch, connectionInfoListener)
                    } catch (_: SecurityException) {
                    }
                }

                override fun onFailure(reason: Int) {
                    val msg = when (reason) {
                        WifiP2pManager.P2P_UNSUPPORTED -> "Wi-Fi Direct is unsupported on this device."
                        WifiP2pManager.BUSY -> "Wi-Fi Direct framework busy; cancel pending connection and retry."
                        else -> "Failed to connect to ${peer.deviceName} (error $reason)."
                    }
                    _connectionStatus.value = WifiDirectStatus.Error(msg)
                }
            })
        } catch (se: SecurityException) {
            _connectionStatus.value = WifiDirectStatus.Error("Missing Wi-Fi Direct permission.")
        }
    }

    @SuppressLint("MissingPermission")
    fun createGroup(uiContext: Context) {
        if (!hasPermissions(uiContext)) {
            _connectionStatus.value = WifiDirectStatus.Error("Wi-Fi Direct permission required to create a group.")
            return
        }
        val mgr = wifiP2pManager ?: return
        val ch = channel ?: return

        _connectionStatus.value = WifiDirectStatus.Connecting("Wi-Fi Direct Group")
        try {
            mgr.createGroup(ch, object : WifiP2pManager.ActionListener {
                override fun onSuccess() {
                    Toast.makeText(uiContext, "Wi-Fi Direct Group ready for printers to join", Toast.LENGTH_SHORT).show()
                    try {
                        mgr.requestConnectionInfo(ch, connectionInfoListener)
                    } catch (_: SecurityException) {
                    }
                }

                override fun onFailure(reason: Int) {
                    _connectionStatus.value = WifiDirectStatus.Error("Failed to create Wi-Fi Direct group (code $reason).")
                }
            })
        } catch (se: SecurityException) {
            _connectionStatus.value = WifiDirectStatus.Error("Missing Wi-Fi Direct permission.")
        }
    }

    @SuppressLint("MissingPermission")
    fun disconnect(uiContext: Context? = null) {
        val mgr = wifiP2pManager
        val ch = channel
        if (mgr != null && ch != null) {
            try {
                mgr.cancelConnect(ch, null)
                mgr.removeGroup(ch, object : WifiP2pManager.ActionListener {
                    override fun onSuccess() {
                        scope.launch {
                            withContext(Dispatchers.Main) {
                                uiContext?.let {
                                    Toast.makeText(it, "Wi-Fi Direct disconnected", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }

                    override fun onFailure(reason: Int) {
                        // Already idle or group not present
                    }
                })
            } catch (_: Exception) {
            }
        }
        stopNsdDiscovery()
        lastSelectedPeer = null
        _connectionStatus.value = WifiDirectStatus.Idle
        onWifiDirectDisconnected?.invoke()
    }

    /**
     * Updates or binds the printable wireless IP/port for an active Wi-Fi Direct connection
     * (useful when this tablet is Group Owner and the printer joined as a client on 192.168.49.x).
     */
    fun bindTargetPrinterEndpoint(ipAddress: String, port: Int = 9100, printerName: String? = null) {
        val cleanIp = ipAddress.trim()
        if (cleanIp.isBlank()) return

        val current = _connectionStatus.value
        if (current is WifiDirectStatus.Connected) {
            val resolvedName = printerName?.ifBlank { current.deviceName } ?: current.deviceName
            _connectionStatus.value = current.copy(
                deviceName = resolvedName,
                targetPrinterIp = cleanIp,
                targetPrinterPort = port
            )
            onWirelessPrinterReady?.invoke(resolvedName, cleanIp, port)
        } else {
            val resolvedName = printerName?.ifBlank { "Wireless Printer ($cleanIp)" } ?: "Wireless Printer ($cleanIp)"
            _connectionStatus.value = WifiDirectStatus.Connected(
                deviceName = resolvedName,
                deviceAddress = cleanIp,
                groupOwnerIp = cleanIp,
                isGroupOwner = false,
                targetPrinterIp = cleanIp,
                targetPrinterPort = port
            )
            onWirelessPrinterReady?.invoke(resolvedName, cleanIp, port)
        }
    }

    /**
     * Starts real NSD (DNS-SD / Bonjour) discovery for network & Wi-Fi Direct printers
     * advertising RAW ESC/POS (_pdl-datastream._tcp), IPP (_ipp._tcp), or LPD (_printer._tcp).
     */
    fun startNsdDiscovery() {
        val mgr = nsdManager ?: return
        stopNsdDiscovery()

        val serviceTypes = listOf(
            "_pdl-datastream._tcp.",
            "_ipp._tcp.",
            "_printer._tcp."
        )

        serviceTypes.forEach { sType ->
            try {
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(regType: String) {}
                    override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                        try {
                            @Suppress("DEPRECATION")
                            mgr.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                                override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) {}
                                override fun onServiceResolved(resolved: NsdServiceInfo) {
                                    @Suppress("DEPRECATION")
                                    val hostIp = resolved.host?.hostAddress ?: return
                                    val port = if (resolved.port > 0) resolved.port else 9100
                                    val item = DiscoveredWirelessPrinter(
                                        serviceName = resolved.serviceName.ifBlank { "Wireless Printer" },
                                        hostAddress = hostIp,
                                        port = port,
                                        serviceType = resolved.serviceType ?: sType
                                    )
                                    val current = _wirelessPrinters.value.toMutableList()
                                    if (current.none { it.hostAddress == item.hostAddress && it.port == item.port }) {
                                        current.add(item)
                                        _wirelessPrinters.value = current
                                    }

                                    // If we are Group Owner in Wi-Fi Direct without a client IP yet, auto-bind this resolved printer
                                    val p2pState = _connectionStatus.value
                                    if (p2pState is WifiDirectStatus.Connected && p2pState.targetPrinterIp.isNullOrBlank()) {
                                        bindTargetPrinterEndpoint(item.hostAddress, item.port, item.serviceName)
                                    }
                                }
                            })
                        } catch (_: Exception) {
                        }
                    }

                    override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                        _wirelessPrinters.value = _wirelessPrinters.value.filterNot {
                            it.serviceName == serviceInfo.serviceName
                        }
                    }

                    override fun onDiscoveryStopped(serviceType: String) {}
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                        try {
                            mgr.stopServiceDiscovery(this)
                        } catch (_: Exception) {
                        }
                    }

                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
                }
                mgr.discoverServices(sType, NsdManager.PROTOCOL_DNS_SD, listener)
                activeNsdListeners.add(listener)
            } catch (_: Exception) {
            }
        }
    }

    fun stopNsdDiscovery() {
        val mgr = nsdManager ?: return
        activeNsdListeners.forEach { listener ->
            try {
                mgr.stopServiceDiscovery(listener)
            } catch (_: Exception) {
            }
        }
        activeNsdListeners.clear()
    }

    fun release() {
        stopNsdDiscovery()
        if (receiverRegistered) {
            try {
                appContext.unregisterReceiver(p2pBroadcastReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
    }
}
