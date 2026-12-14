package com.example.wireless

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.widget.Toast
import com.example.data.model.BookingOrder
import com.example.data.model.CartItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.FileOutputStream
import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles real wireless printing over:
 * 1. Direct TCP/IP RAW Socket (Port 9100) for Wi-Fi Direct & LAN ESC/POS thermal printers
 * 2. Android System Print Framework (PrintManager + PrintedPdfDocument) for Wi-Fi Direct / Mopria wireless printers
 */
object WirelessPrintHelper {

    /**
     * Streams ESC/POS command bytes over a TCP socket (e.g. Wi-Fi Direct peer IP or LAN IP on port 9100)
     * in controlled chunks to prevent printer receive-buffer overflow.
     */
    suspend fun sendEscPosOverTcp(
        ipAddress: String,
        port: Int = 9100,
        bytes: ByteArray,
        chunkSize: Int = 64,
        connectTimeoutMs: Int = 4500
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanIp = ipAddress.trim()
        if (cleanIp.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Target printer IP address is empty"))
        }

        var socket: Socket? = null
        try {
            socket = Socket()
            socket.connect(InetSocketAddress(cleanIp, port), connectTimeoutMs)
            val out = socket.getOutputStream()
            val chunks = bytes.toList().chunked(chunkSize.coerceIn(20, 256))
            for (chunk in chunks) {
                out.write(chunk.toByteArray())
                out.flush()
                delay(12)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                socket?.close()
            } catch (_: IOException) {
            }
        }
    }

    /**
     * Checks whether a TCP wireless printer endpoint is reachable on [ipAddress]:[port].
     */
    suspend fun testTcpEndpointReachable(
        ipAddress: String,
        port: Int = 9100,
        timeoutMs: Int = 3000
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var socket: Socket? = null
        try {
            socket = Socket()
            socket.connect(InetSocketAddress(ipAddress.trim(), port), timeoutMs)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            try {
                socket?.close()
            } catch (_: IOException) {
            }
        }
    }

    /**
     * Launches Android's native Wireless Print Framework (supports Wi-Fi Direct printers,
     * Mopria, and installed Print Services) with a crisp PDF receipt / A4 docket.
     */
    fun printOrderViaAndroidPrintService(
        context: Context,
        order: BookingOrder,
        cartItems: List<CartItem>,
        storeLocation: String,
        cashierName: String,
        includeTermsPage: Boolean = true
    ) {
        val activity = findActivity(context)
        val hostContext = activity ?: context
        val printManager = hostContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Android Print Service is not available on this device.", Toast.LENGTH_SHORT).show()
            return
        }

        val jobName = "ELBE_POS_Docket_${order.id}"
        val adapter = ElbeOrderPrintDocumentAdapter(
            context = hostContext,
            order = order,
            cartItems = cartItems,
            storeLocation = storeLocation,
            cashierName = cashierName,
            includeTermsPage = includeTermsPage
        )
        printManager.print(jobName, adapter, PrintAttributes.Builder().build())
    }

    /**
     * Launches Android's native Wireless Print Framework for a diagnostic wireless test print page.
     */
    fun printTestPageViaAndroidPrintService(
        context: Context,
        storeLocation: String,
        cashierName: String,
        wifiDirectStatusLabel: String
    ) {
        val activity = findActivity(context)
        val hostContext = activity ?: context
        val printManager = hostContext.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Android Print Service is not available on this device.", Toast.LENGTH_SHORT).show()
            return
        }

        val testOrder = BookingOrder(
            id = "TEST-${System.currentTimeMillis().toString().takeLast(4)}",
            customerId = "test",
            customerName = "Wireless Print Diagnostic",
            customerPhone = "01932 781900",
            customerEmail = "weybridge@elbemenswear.co.uk",
            eventName = "Wi-Fi Direct / Wireless Test ($wifiDirectStatusLabel)",
            dateRange = SimpleDateFormat("dd MMM yyyy", Locale.UK).format(Date()),
            location = storeLocation,
            pickupDate = SimpleDateFormat("dd MMM yyyy", Locale.UK).format(Date()),
            returnDate = SimpleDateFormat("dd MMM yyyy", Locale.UK).format(Date()),
            storeLocation = storeLocation,
            totalCost = 149.00,
            subtotalNet = 124.17,
            vatAmount = 24.83,
            vatRate = 20.0,
            securityDeposit = 50.00,
            cashierName = cashierName,
            orderType = "Wireless Test",
            hireStatus = "Test Print",
            itemsJson = """[{"name":"Ink Blue 3P Suit (Wireless Test)","selectedSize":"40R","hirePrice":149.00}]"""
        )

        printOrderViaAndroidPrintService(
            context = hostContext,
            order = testOrder,
            cartItems = emptyList(),
            storeLocation = storeLocation,
            cashierName = cashierName,
            includeTermsPage = false
        )
    }

    private fun findActivity(context: Context): Activity? {
        var ctx: Context? = context
        while (ctx is ContextWrapper) {
            if (ctx is Activity) return ctx
            ctx = ctx.baseContext
        }
        return null
    }
}

private class ElbeOrderPrintDocumentAdapter(
    private val context: Context,
    private val order: BookingOrder,
    private val cartItems: List<CartItem>,
    private val storeLocation: String,
    private val cashierName: String,
    private val includeTermsPage: Boolean
) : PrintDocumentAdapter() {

    private var pdfDocument: PrintedPdfDocument? = null
    private val totalPages = if (includeTermsPage) 2 else 1

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?
    ) {
        pdfDocument = PrintedPdfDocument(context, newAttributes)

        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }

        val info = PrintDocumentInfo.Builder("ELBE_Docket_${order.id}.pdf")
            .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
            .setPageCount(totalPages)
            .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback
    ) {
        val doc = pdfDocument ?: run {
            callback.onWriteFailed("PDF document not initialized")
            return
        }

        try {
            if (containsPage(pages, 0)) {
                val page1 = doc.startPage(0)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    doc.close()
                    pdfDocument = null
                    return
                }
                drawFrontDocketPage(page1.canvas, page1.info.pageWidth, page1.info.pageHeight)
                doc.finishPage(page1)
            }

            if (includeTermsPage && containsPage(pages, 1)) {
                val page2 = doc.startPage(1)
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    doc.close()
                    pdfDocument = null
                    return
                }
                drawTermsBackPage(page2.canvas, page2.info.pageWidth, page2.info.pageHeight)
                doc.finishPage(page2)
            }

            doc.writeTo(FileOutputStream(destination.fileDescriptor))
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: Exception) {
            callback.onWriteFailed(e.localizedMessage ?: "Failed to render wireless print document")
        } finally {
            doc.close()
            pdfDocument = null
        }
    }

    private fun containsPage(ranges: Array<out PageRange>?, pageIndex: Int): Boolean {
        if (ranges == null || ranges.isEmpty()) return true
        return ranges.any { range ->
            range == PageRange.ALL_PAGES || (pageIndex >= range.start && pageIndex <= range.end)
        }
    }

    private fun drawFrontDocketPage(canvas: android.graphics.Canvas, width: Int, height: Int) =
        DocketRenderer.drawFrontDocketPage(canvas, width, height, order, cartItems, storeLocation, cashierName)

    private fun drawTermsBackPage(canvas: android.graphics.Canvas, width: Int, height: Int) =
        DocketRenderer.drawTermsBackPage(canvas, width, height, order)
}
