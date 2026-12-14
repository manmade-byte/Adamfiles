package com.example.ui.dialogs

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.BookingOrder
import com.example.data.model.InventoryItem
import com.example.ui.ReturnScanResult
import com.example.ui.theme.*

@Composable
fun BarcodeScannerModal(
    inventoryList: List<InventoryItem>,
    ordersList: List<BookingOrder> = emptyList(),
    initialMode: String = "CHECKOUT", // "CHECKOUT", "RETURN", "AUTOFILL"
    onScanAndAdd: (String) -> InventoryItem?,
    onScanReturnSuit: ((String) -> ReturnScanResult)? = null,
    onScanAutoFill: ((String) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var scannerMode by remember { mutableStateOf(initialMode) } // CHECKOUT, RETURN, AUTOFILL
    var barcodeInput by remember { mutableStateOf("") }
    var scannedItem by remember { mutableStateOf<InventoryItem?>(null) }
    var scanMessage by remember { mutableStateOf<String?>(null) }
    var isErrorOrWarning by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }

    // Laser Animation for Camera Viewfinder
    val infiniteTransition = rememberInfiniteTransition(label = "laser_animation")
    val laserYOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 180f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    fun handleScanSubmit(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return

        when (scannerMode) {
            "RETURN" -> {
                if (onScanReturnSuit != null) {
                    val res = onScanReturnSuit(clean)
                    scanMessage = res.message
                    scannedItem = res.item
                    isErrorOrWarning = !res.success
                } else {
                    scanMessage = "Return scanner function not provided"
                    isErrorOrWarning = true
                }
            }
            "AUTOFILL" -> {
                val found = inventoryList.find { it.sku.equals(clean, true) || it.id.equals(clean, true) }
                if (onScanAutoFill != null) {
                    onScanAutoFill(clean)
                }
                if (found != null) {
                    scannedItem = found
                    scanMessage = "Auto-filled fields for product '${found.name}'"
                    isErrorOrWarning = false
                } else {
                    scannedItem = null
                    scanMessage = "Auto-filled new SKU code '$clean' into form"
                    isErrorOrWarning = false
                }
            }
            else -> { // CHECKOUT
                val item = onScanAndAdd(clean)
                if (item != null) {
                    scannedItem = item
                    scanMessage = "Added ${item.name} to checkout cart!"
                    isErrorOrWarning = false
                } else {
                    scannedItem = null
                    scanMessage = "No item found for '$clean'"
                    isErrorOrWarning = true
                }
            }
        }
        barcodeInput = ""
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .width(660.dp)
                .wrapContentHeight()
                .padding(16.dp)
                .testTag("barcode_scanner_modal"),
            shape = RoundedCornerShape(16.dp),
            color = DarkSidebarBg,
            border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldPrimary),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = GoldPrimary.copy(alpha = 0.2f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, GoldPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.QrCodeScanner,
                                contentDescription = "Scanner",
                                tint = GoldPrimary,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(22.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "CAMERA BARCODE SCANNER",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = when (scannerMode) {
                                    "RETURN" -> "Scan Suit Barcode to Process Return & Update Stock (+1)"
                                    "AUTOFILL" -> "Scan Barcode to Auto-Fill Product Metadata"
                                    else -> "Instant Rental & Purchase In-Store Checkout"
                                },
                                fontSize = 11.sp,
                                color = TextGrayMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_barcode_modal_btn")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = TextGrayMuted)
                    }
                }

                // MODE TOGGLE SELECTOR
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DarkHeaderBg, RoundedCornerShape(8.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val modes = listOf(
                        "CHECKOUT" to "🛒 Checkout Cart",
                        "RETURN" to "🔄 Return Suit Mode",
                        "AUTOFILL" to "📦 Product Auto-Fill"
                    )

                    modes.forEach { (modeKey, modeTitle) ->
                        val isSelected = scannerMode == modeKey
                        Button(
                            onClick = {
                                scannerMode = modeKey
                                scanMessage = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) GoldPrimary else Color.Transparent,
                                contentColor = if (isSelected) GoldOnPrimary else TextGrayMuted
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("scanner_mode_$modeKey")
                        ) {
                            Text(modeTitle, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                HorizontalDivider(color = DarkRightPaneCard)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Left Column: Camera Viewfinder with Live Laser Reticle
                    Column(
                        modifier = Modifier
                            .weight(1.1f)
                            .background(Color(0xFF090D16), RoundedCornerShape(12.dp))
                            .border(1.dp, GoldPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Camera Controls Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = StatusGreen
                                ) {
                                    Box(modifier = Modifier.size(8.dp))
                                }
                                Text(
                                    text = "LIVE CAMERA 1",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = StatusGreen
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                IconButton(
                                    onClick = { flashEnabled = !flashEnabled },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = if (flashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                                        contentDescription = "Flash Toggle",
                                        tint = if (flashEnabled) GoldPrimary else TextGrayMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        // Camera Viewfinder Box with Live Camera Feed & Bounding Frame
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF030712))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            CameraPreviewView(
                                flashEnabled = flashEnabled,
                                modifier = Modifier.fillMaxSize()
                            )

                            // Target Bounding Box
                            Box(
                                modifier = Modifier
                                    .size(160.dp, 120.dp)
                                    .border(2.dp, GoldPrimary, RoundedCornerShape(8.dp))
                                    .background(GoldPrimary.copy(alpha = 0.05f))
                            ) {
                                // Red Laser Scan Line moving up/down
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(2.dp)
                                        .offset(y = laserYOffset.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(Color.Transparent, StatusRed, Color.Red, StatusRed, Color.Transparent)
                                            )
                                        )
                                )
                            }

                            Text(
                                text = "ALIGN BARCODE WITHIN FRAME",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                            )
                        }

                        Text(
                            text = "Supports 1D Barcodes, EAN-13, SKU Tags & QR Codes",
                            fontSize = 10.sp,
                            color = TextGrayMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Right Column: Manual Barcode / SKU Entry & Quick Item List
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when (scannerMode) {
                                "RETURN" -> "Scan / Type Barcode to Process Return"
                                "AUTOFILL" -> "Scan / Type Barcode for Auto-Fill"
                                else -> "Manual SKU or Barcode Input"
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = barcodeInput,
                                onValueChange = {
                                    barcodeInput = it
                                    scanMessage = null
                                },
                                placeholder = { Text("e.g. SUIT-001, TUX-004", fontSize = 11.sp, color = TextGrayMuted) },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("barcode_input_field"),
                                textStyle = LocalTextStyle.current.copy(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedContainerColor = DarkHeaderBg,
                                    unfocusedContainerColor = DarkHeaderBg,
                                    focusedBorderColor = GoldPrimary,
                                    unfocusedBorderColor = DarkRightPaneCard
                                ),
                                shape = RoundedCornerShape(8.dp)
                            )

                            Button(
                                onClick = { handleScanSubmit(barcodeInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldOnPrimary),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("scan_barcode_submit_btn")
                            ) {
                                Text("SCAN", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (scanMessage != null) {
                            Surface(
                                color = if (!isErrorOrWarning) StatusGreen.copy(alpha = 0.2f) else StatusRed.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(6.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, if (!isErrorOrWarning) StatusGreen else StatusRed)
                            ) {
                                Text(
                                    text = scanMessage!!,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isErrorOrWarning) StatusGreen else StatusRed,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Text(
                            text = "Sample Barcodes / SKU Items (Tap to Scan):",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextGrayMuted
                        )

                        Surface(
                            color = DarkHeaderBg,
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, DarkRightPaneCard),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(125.dp)
                        ) {
                            LazyColumn(
                                modifier = Modifier.padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(inventoryList.take(15)) { inv ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(DarkSidebarBg)
                                            .clickable {
                                                handleScanSubmit(inv.sku.ifBlank { inv.id })
                                            }
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                            .testTag("sample_sku_${inv.sku}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = inv.name,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = "SKU: ${inv.sku} • Stock: ${inv.stockLevel}",
                                                fontSize = 9.sp,
                                                color = GoldPrimary
                                            )
                                        }

                                        Icon(
                                            imageVector = when (scannerMode) {
                                                "RETURN" -> Icons.Default.AssignmentReturn
                                                "AUTOFILL" -> Icons.Default.EditNote
                                                else -> Icons.Default.AddShoppingCart
                                            },
                                            contentDescription = "Action",
                                            tint = GoldPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Footer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = DarkHeaderBg, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("done_barcode_modal_btn")
                    ) {
                        Text("DONE / FINISH SCANNING", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CameraPreviewView(
    flashEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.CAMERA
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(android.Manifest.permission.CAMERA)
        }
    }

    if (hasCameraPermission) {
        AndroidView(
            factory = { ctx ->
                val previewView = PreviewView(ctx)
                val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                cameraProviderFuture.addListener({
                    try {
                        val cameraProvider = cameraProviderFuture.get()
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }
                        val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                        cameraProvider.unbindAll()
                        val camera = cameraProvider.bindToLifecycle(
                            lifecycleOwner,
                            cameraSelector,
                            preview
                        )
                        camera.cameraControl.enableTorch(flashEnabled)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }, ContextCompat.getMainExecutor(ctx))
                previewView
            },
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Color(0xFF0F172A)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Camera Permission Required for Scanner Feed",
                color = TextGrayMuted,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
