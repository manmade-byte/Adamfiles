package com.example.wireless

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.example.data.model.BookingOrder
import com.example.data.model.CartItem
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Draws the ELBE docket (front page) and the Conditions of Hire (terms page).
 * Shared by the Android print screen, the direct Wi-Fi (HP / AirPrint) printer
 * and the Bluetooth picture printer (Phomemo), so every printer shows the same layout.
 * Coordinates are A4 points (595 x 842).
 */
object DocketRenderer {
    const val A4_POINTS_W = 595
    const val A4_POINTS_H = 842

    /** Renders one A4 page to a white bitmap [widthPx] wide. page 0 = docket, 1 = terms. */
    fun renderPage(
        page: Int,
        widthPx: Int,
        order: BookingOrder,
        cartItems: List<CartItem>,
        storeLocation: String,
        cashierName: String
    ): Bitmap {
        val scale = widthPx / A4_POINTS_W.toFloat()
        val heightPx = (A4_POINTS_H * scale).toInt()
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        canvas.scale(scale, scale)
        if (page == 0) {
            drawFrontDocketPage(canvas, A4_POINTS_W, A4_POINTS_H, order, cartItems, storeLocation, cashierName)
        } else {
            drawTermsBackPage(canvas, A4_POINTS_W, A4_POINTS_H, order)
        }
        return bmp
    }

    /** True when the order contains hired garments, so the Conditions of Hire page is relevant. */
    fun orderHasHireItems(order: BookingOrder, cartItems: List<CartItem>): Boolean {
        if (cartItems.any { it.itemType.equals("Hire", ignoreCase = true) }) return true
        if (order.orderType.contains("hire", ignoreCase = true)) return true
        return order.itemsJson.contains("\"itemType\":\"Hire\"", ignoreCase = true)
    }

    /** A sample docket used by every Test Print button. */
    fun buildTestOrder(storeLocation: String, cashierName: String, printerLabel: String): BookingOrder {
        val today = SimpleDateFormat("dd MMM yyyy", Locale.UK).format(Date())
        return BookingOrder(
            id = "TEST-${System.currentTimeMillis().toString().takeLast(4)}",
            customerId = "test",
            customerName = "Printer Test",
            customerPhone = "01932 781900",
            customerEmail = "",
            eventName = "Test print on $printerLabel",
            dateRange = today,
            location = storeLocation,
            pickupDate = today,
            returnDate = today,
            storeLocation = storeLocation,
            totalCost = 74.95,
            subtotalNet = 62.46,
            vatAmount = 12.49,
            vatRate = 20.0,
            securityDeposit = 0.0,
            cashierName = cashierName,
            orderType = "Retail",
            hireStatus = "Test Print",
            itemsJson = """[{"name":"Elbe Menswear Formal Shirt - White (TEST)","selectedSize":"15.5","hirePrice":74.95}]"""
        )
    }

    fun drawFrontDocketPage(canvas: android.graphics.Canvas, width: Int, height: Int, order: BookingOrder, cartItems: List<CartItem>, storeLocation: String, cashierName: String) {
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

    fun drawTermsBackPage(canvas: android.graphics.Canvas, width: Int, height: Int, order: BookingOrder) {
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

    fun resolveItems(order: BookingOrder, cartItems: List<CartItem>): List<Triple<String, String, Double>> {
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
