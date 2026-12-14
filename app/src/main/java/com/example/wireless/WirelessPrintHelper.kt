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

    private fun drawFrontDocketPage(canvas: android.graphics.Canvas, width: Int, height: Int) {
        val margin = 36f
        var y = 48f

        val headerBgPaint = Paint().apply { color = Color.rgb(30, 41, 59) }
        val goldPaint = Paint().apply {
            color = Color.rgb(180, 134, 34)
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val titleWhitePaint = Paint().apply {
            color = Color.WHITE
            textSize = 11f
            isAntiAlias = true
        }
        val headingPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10.5f
            isAntiAlias = true
        }
        val boldBodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        // Top Header Band
        canvas.drawRect(margin, y - 24f, width - margin, y + 36f, headerBgPaint)
        canvas.drawText("ELBE MENSWEAR • FINE TAILORING & SUIT HIRE", margin + 12f, y, goldPaint)
        canvas.drawText(
            "${order.storeLocation.ifBlank { storeLocation }}  •  DOCKET #${order.id}",
            margin + 12f,
            y + 20f,
            titleWhitePaint
        )
        y += 60f

        val timestamp = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.UK).format(Date())
        canvas.drawText("Printed: $timestamp   |   Cashier: ${order.cashierName.ifBlank { cashierName }}", margin, y, bodyPaint)
        y += 22f
        canvas.drawLine(margin, y, width - margin, y, linePaint)
        y += 20f

        // Customer & Schedule
        canvas.drawText("CUSTOMER & EVENT DETAILS", margin, y, headingPaint)
        y += 18f
        canvas.drawText("Customer: ${order.customerName.ifBlank { "Walk-In Guest" }}", margin, y, boldBodyPaint)
        y += 15f
        if (order.customerPhone.isNotBlank()) {
            canvas.drawText("Phone: ${order.customerPhone}", margin, y, bodyPaint)
            y += 15f
        }
        if (order.customerEmail.isNotBlank()) {
            canvas.drawText("Email: ${order.customerEmail}", margin, y, bodyPaint)
            y += 15f
        }
        if (order.eventName.isNotBlank()) {
            canvas.drawText("Occasion / Event: ${order.eventName}", margin, y, bodyPaint)
            y += 15f
        }
        if (order.dateRange.isNotBlank()) {
            canvas.drawText("Hire Dates: ${order.dateRange}  |  Return Due: ${order.returnDate}", margin, y, bodyPaint)
            y += 15f
        }

        y += 10f
        canvas.drawLine(margin, y, width - margin, y, linePaint)
        y += 20f

        // Garments Table Header
        canvas.drawText("GARMENTS & ITEMS", margin, y, headingPaint)
        y += 18f
        canvas.drawText("Item Description", margin, y, boldBodyPaint)
        canvas.drawText("Size", width * 0.62f, y, boldBodyPaint)
        canvas.drawText("Price", width - margin - 60f, y, boldBodyPaint)
        y += 8f
        canvas.drawLine(margin, y, width - margin, y, linePaint)
        y += 16f

        val resolvedItems = resolveItems(order, cartItems)
        if (resolvedItems.isEmpty()) {
            canvas.drawText("Order / Booking Items", margin, y, bodyPaint)
            canvas.drawText("£${String.format(Locale.UK, "%.2f", order.totalCost)}", width - margin - 60f, y, boldBodyPaint)
            y += 18f
        } else {
            resolvedItems.forEach { (name, size, price) ->
                if (y < height - 150f) {
                    canvas.drawText(name.take(42), margin, y, bodyPaint)
                    canvas.drawText(size.take(14), width * 0.62f, y, bodyPaint)
                    canvas.drawText("£${String.format(Locale.UK, "%.2f", price)}", width - margin - 60f, y, boldBodyPaint)
                    y += 18f
                }
            }
        }

        y += 10f
        canvas.drawLine(margin, y, width - margin, y, linePaint)
        y += 22f

        // Financial Summary
        val netSub = if (order.subtotalNet > 0) order.subtotalNet else (order.totalCost - order.vatAmount - order.bookingFee)
        val vatAmt = if (order.vatAmount > 0) order.vatAmount else (netSub * (order.vatRate / 100.0))

        canvas.drawText("Net Subtotal: £${String.format(Locale.UK, "%.2f", netSub)}", margin, y, bodyPaint)
        y += 16f
        canvas.drawText("VAT (${order.vatRate.toInt()}%): £${String.format(Locale.UK, "%.2f", vatAmt)}", margin, y, bodyPaint)
        y += 16f
        if (order.bookingFee > 0) {
            canvas.drawText("Booking Fee: £${String.format(Locale.UK, "%.2f", order.bookingFee)}", margin, y, bodyPaint)
            y += 16f
        }
        if (order.securityDeposit > 0) {
            canvas.drawText("Security Deposit Held: £${String.format(Locale.UK, "%.2f", order.securityDeposit)}", margin, y, bodyPaint)
            y += 16f
        }
        y += 6f
        canvas.drawText("TOTAL PAID: £${String.format(Locale.UK, "%.2f", order.totalCost)}", margin, y, headingPaint)
        y += 18f
        canvas.drawText("Order Status: ${order.hireStatus.uppercase()}", margin, y, boldBodyPaint)

        // Footer
        canvas.drawText(
            "ELBE Menswear • Weybridge • Tel: 01932 781900 • Thank you for your custom",
            margin,
            height - 32f,
            bodyPaint
        )
    }

    private fun drawTermsBackPage(canvas: android.graphics.Canvas, width: Int, height: Int) {
        val margin = 36f
        var y = 48f

        val headingPaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 9.5f
            isAntiAlias = true
        }

        canvas.drawText("ELBE MENSWEAR — OFFICIAL CONDITIONS OF HIRE (DOCKET #${order.id})", margin, y, headingPaint)
        y += 28f

        val terms = listOf(
            "1. GOODS RESPONSIBILITY" to "The Hirer assumes full financial responsibility for all garments from collection until physical return.",
            "2. RETURNS POLICY" to "All hired garments must be returned directly to the issuing ELBE Weybridge store by the stipulated return date.",
            "3. OVERDUE CHARGES" to "Late returns incur daily penalty fees per suit. After 7 overdue days, replacement charges may apply.",
            "4. CANCELLATIONS" to "Cancellations within 14 business days forfeit the booking fee. No refunds are issued once garments are collected.",
            "5. FITTING PROTOCOL" to "Please inspect and try on all garments on collection or within 24 hours and report any issues before the event.",
            "6. CARE & CLEANING" to "Do NOT wash, iron, dry clean, or alter hired garments. Specialist cleaning is included by ELBE Menswear."
        )

        terms.forEach { (title, desc) ->
            canvas.drawText(title, margin, y, titlePaint)
            y += 14f
            canvas.drawText(desc, margin, y, bodyPaint)
            y += 24f
        }
    }

    private fun resolveItems(order: BookingOrder, cartItems: List<CartItem>): List<Triple<String, String, Double>> {
        if (cartItems.isNotEmpty()) {
            return cartItems.map { Triple(it.name, it.selectedSize, it.hirePrice) }
        }
        if (order.itemsJson.isNotBlank() && order.itemsJson != "[]") {
            return try {
                val arr = JSONArray(order.itemsJson)
                val list = mutableListOf<Triple<String, String, Double>>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        Triple(
                            obj.optString("name", "Garment"),
                            obj.optString("selectedSize", "Standard"),
                            obj.optDouble("hirePrice", 0.0)
                        )
                    )
                }
                list
            } catch (_: Exception) {
                emptyList()
            }
        }
        return emptyList()
    }
}
