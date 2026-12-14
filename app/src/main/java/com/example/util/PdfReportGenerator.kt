package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Environment
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.model.BookingOrder
import com.example.data.model.CartItem
import org.json.JSONArray
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    /**
     * Generates a multi-page A4 Docket consistent Monthly Booking and Sales Report PDF
     * for Accountant Auditing & Inventory Tracking.
     */
    fun generateMonthlyReportPdf(
        context: Context,
        monthYear: String,
        orders: List<BookingOrder>,
        storeLocation: String = "ELBE Weybridge"
    ): File? {
        return try {
            val pdfDocument = PdfDocument()

            // Standard High-Res A4 Canvas dimensions (150 DPI: 1240 x 1754 px)
            val pageWidth = 1240
            val pageHeight = 1754

            // Calculations for metrics
            val totalRevenue = orders.sumOf { it.totalCost }
            val vatTotal = orders.sumOf { if (it.vatAmount > 0) it.vatAmount else it.totalCost * 0.20 / 1.20 }
            val netTotal = totalRevenue - vatTotal
            val bookingFeesTotal = orders.sumOf { it.bookingFee }
            val depositsTotal = orders.sumOf { it.securityDeposit }
            val activeRentals = orders.count { !it.isReturned }
            val returnedCount = orders.count { it.isReturned }
            val overdueCount = orders.count { it.hireStatus.contains("Overdue", ignoreCase = true) }
            val totalOrdersCount = orders.size

            // Paint Setup
            val darkNavyColor = Color.parseColor("#1E293B")
            val goldColor = Color.parseColor("#D4AF37")
            val textDarkColor = Color.parseColor("#0F172A")
            val textMutedColor = Color.parseColor("#64748B")
            val borderColor = Color.parseColor("#CBD5E1")
            val tableHeaderBg = Color.parseColor("#1E293B")
            val tableAltRowBg = Color.parseColor("#F8FAFC")
            val cardBgColor = Color.parseColor("#F1F5F9")
            val greenColor = Color.parseColor("#15803D")
            val redColor = Color.parseColor("#B91C1C")

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = borderColor
                strokeWidth = 2f
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

            var pageNum = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            fun drawHeader(c: Canvas, pNum: Int) {
                // Header Top Dark Banner
                fillPaint.color = darkNavyColor
                c.drawRect(40f, 40f, pageWidth - 40f, 180f, fillPaint)

                // Gold Accent Bar
                fillPaint.color = goldColor
                c.drawRect(40f, 180f, pageWidth - 40f, 186f, fillPaint)

                // Header Branding Text
                textPaint.color = goldColor
                textPaint.textSize = 28f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                c.drawText("ELBE MENSWEAR • FINE TAILORING & SUIT HIRE", 60f, 85f, textPaint)

                textPaint.color = Color.WHITE
                textPaint.textSize = 18f
                textPaint.typeface = Typeface.DEFAULT
                c.drawText("STORE LOCATION: ${storeLocation.uppercase()} • TEL: 01932 781900 • 14 MAYFAIR HIGH ST", 60f, 120f, textPaint)

                textPaint.color = goldColor
                textPaint.textSize = 16f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                c.drawText("MONTHLY AUDIT REPORT • PERIOD: ${monthYear.uppercase()}", 60f, 155f, textPaint)

                // Right Badge
                val badgeRect = RectF(pageWidth - 360f, 65f, pageWidth - 60f, 155f)
                fillPaint.color = goldColor
                c.drawRoundRect(badgeRect, 8f, 8f, fillPaint)

                textPaint.color = darkNavyColor
                textPaint.textSize = 20f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                c.drawText("ACCOUNTANT AUDIT DOCKET", pageWidth - 345f, 102f, textPaint)
                textPaint.textSize = 16f
                c.drawText("PAGE $pNum • CONFIDENTIAL", pageWidth - 345f, 135f, textPaint)
            }

            drawHeader(canvas, pageNum)

            var currentY = 220f

            // Report Title Block
            textPaint.color = textDarkColor
            textPaint.textSize = 24f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("MONTHLY BOOKING & SALES AUDIT STATEMENT", 40f, currentY, textPaint)

            currentY += 28f
            textPaint.color = textMutedColor
            textPaint.textSize = 16f
            textPaint.typeface = Typeface.DEFAULT
            val nowFormatted = SimpleDateFormat("dd MMMM yyyy, HH:mm", Locale.UK).format(Date())
            canvas.drawText("Generated on: $nowFormatted • Audit ID: AUD-${monthYear.replace(" ", "")}-${System.currentTimeMillis() % 10000}", 40f, currentY, textPaint)

            currentY += 25f

            // Section 1: Executive Summary Metrics Cards (2x2 Grid)
            val cardWidth = (pageWidth - 100f) / 2f
            val cardHeight = 150f

            // Card 1: Revenue Audit
            var rect = RectF(40f, currentY, 40f + cardWidth, currentY + cardHeight)
            fillPaint.color = cardBgColor
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            strokePaint.color = borderColor
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)

            fillPaint.color = darkNavyColor
            canvas.drawRect(40f, currentY, 40f + cardWidth, currentY + 36f, fillPaint)
            textPaint.color = goldColor
            textPaint.textSize = 16f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("1. FINANCIAL & REVENUE AUDIT", 55f, currentY + 24f, textPaint)

            textPaint.color = textDarkColor
            textPaint.textSize = 26f
            canvas.drawText("Gross Total: £${String.format(Locale.UK, "%.2f", totalRevenue)}", 55f, currentY + 70f, textPaint)

            textPaint.textSize = 15f
            textPaint.color = textMutedColor
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Net Subtotal (Excl. VAT): £${String.format(Locale.UK, "%.2f", netTotal)}", 55f, currentY + 98f, textPaint)
            canvas.drawText("VAT (20%): £${String.format(Locale.UK, "%.2f", vatTotal)}  •  Booking Fees: £${String.format(Locale.UK, "%.2f", bookingFeesTotal)}", 55f, currentY + 124f, textPaint)

            // Card 2: Inventory & Fleet Audit
            rect = RectF(60f + cardWidth, currentY, pageWidth - 40f, currentY + cardHeight)
            fillPaint.color = cardBgColor
            canvas.drawRoundRect(rect, 10f, 10f, fillPaint)
            canvas.drawRoundRect(rect, 10f, 10f, strokePaint)

            fillPaint.color = darkNavyColor
            canvas.drawRect(60f + cardWidth, currentY, pageWidth - 40f, currentY + 36f, fillPaint)
            textPaint.color = goldColor
            textPaint.textSize = 16f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("2. SUIT FLEET & RENTAL VOLUME", 75f + cardWidth, currentY + 24f, textPaint)

            textPaint.color = textDarkColor
            textPaint.textSize = 26f
            canvas.drawText("Total Orders: $totalOrdersCount Bookings", 75f + cardWidth, currentY + 70f, textPaint)

            textPaint.textSize = 15f
            textPaint.color = textMutedColor
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("Active Hires Out: $activeRentals  •  Returned: $returnedCount", 75f + cardWidth, currentY + 98f, textPaint)
            val utilRate = if (totalOrdersCount > 0) (activeRentals.toDouble() / totalOrdersCount) * 100 else 0.0
            canvas.drawText("Overdue Orders: $overdueCount  •  Fleet Utilization: ${String.format(Locale.UK, "%.1f", utilRate)}%", 75f + cardWidth, currentY + 124f, textPaint)

            currentY += cardHeight + 30f

            // Section 2: Detailed Transaction Ledger Table
            textPaint.color = textDarkColor
            textPaint.textSize = 20f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("3. ITEMIZED TRANSACTION & INVENTORY AUDIT LEDGER", 40f, currentY, textPaint)

            currentY += 15f

            // Table Columns Setup
            val colX = floatArrayOf(40f, 140f, 280f, 520f, 740f, 960f, 1080f, pageWidth - 40f)
            val headers = arrayOf("Date", "Docket #", "Customer Name", "Event / Occasion", "Garment / Items", "Type", "Total (£)", "Status")

            fun drawTableHeader(c: Canvas, y: Float) {
                fillPaint.color = tableHeaderBg
                c.drawRect(40f, y, pageWidth - 40f, y + 40f, fillPaint)

                textPaint.color = Color.WHITE
                textPaint.textSize = 15f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

                for (i in headers.indices) {
                    val x = colX[i] + 8f
                    c.drawText(headers[i], x, y + 26f, textPaint)
                }
            }

            drawTableHeader(canvas, currentY)
            currentY += 40f

            val rowHeight = 45f
            val maxRowY = pageHeight - 250f // Leave room for footer/signatures on page or next page

            if (orders.isEmpty()) {
                fillPaint.color = Color.WHITE
                canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + rowHeight, fillPaint)
                textPaint.color = textMutedColor
                textPaint.textSize = 16f
                textPaint.typeface = Typeface.DEFAULT
                canvas.drawText("No transactions recorded for this audit period. Data set is empty.", 60f, currentY + 28f, textPaint)
                currentY += rowHeight
            } else {
                for (idx in orders.indices) {
                    val order = orders[idx]

                    // Check if page break needed
                    if (currentY + rowHeight > maxRowY) {
                        pdfDocument.finishPage(page)
                        pageNum++
                        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                        page = pdfDocument.startPage(pageInfo)
                        canvas = page.canvas

                        drawHeader(canvas, pageNum)
                        currentY = 220f

                        textPaint.color = textDarkColor
                        textPaint.textSize = 20f
                        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                        canvas.drawText("3. ITEMIZED TRANSACTION AUDIT LEDGER (CONTINUED)", 40f, currentY, textPaint)
                        currentY += 20f

                        drawTableHeader(canvas, currentY)
                        currentY += 40f
                    }

                    // Alternating Row Color
                    fillPaint.color = if (idx % 2 == 0) tableAltRowBg else Color.WHITE
                    canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + rowHeight, fillPaint)

                    strokePaint.color = borderColor
                    canvas.drawLine(40f, currentY + rowHeight, pageWidth - 40f, currentY + rowHeight, strokePaint)

                    // Data values
                    val dateStr = if (order.pickupDate.isNotBlank()) order.pickupDate else DateUtils.getTodayDateString()
                    val docketStr = "#${order.id}"
                    val custName = if (order.customerName.length > 18) order.customerName.take(16) + ".." else order.customerName.ifBlank { "Guest" }
                    val eventStr = if (order.eventName.length > 20) order.eventName.take(18) + ".." else order.eventName.ifBlank { "General Hire" }

                    val cartList = parseCartItems(order.itemsJson)
                    val itemsSummary = if (cartList.isNotEmpty()) {
                        cartList.joinToString(", ") { "${it.name} (${it.selectedSize})" }
                    } else "Formalwear Outfit"
                    val truncatedItems = if (itemsSummary.length > 22) itemsSummary.take(20) + ".." else itemsSummary

                    val orderTypeStr = order.orderType.ifBlank { "Hire" }
                    val totalStr = "£${String.format(Locale.UK, "%.2f", order.totalCost)}"
                    val statusStr = if (order.isReturned) "Returned" else order.hireStatus.ifBlank { "Active" }

                    textPaint.textSize = 14f
                    textPaint.typeface = Typeface.DEFAULT

                    // Date
                    textPaint.color = textDarkColor
                    canvas.drawText(dateStr, colX[0] + 6f, currentY + 28f, textPaint)

                    // Docket
                    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    canvas.drawText(docketStr, colX[1] + 6f, currentY + 28f, textPaint)

                    // Customer Name
                    textPaint.typeface = Typeface.DEFAULT
                    canvas.drawText(custName, colX[2] + 6f, currentY + 28f, textPaint)

                    // Event
                    canvas.drawText(eventStr, colX[3] + 6f, currentY + 28f, textPaint)

                    // Items
                    textPaint.color = textMutedColor
                    canvas.drawText(truncatedItems, colX[4] + 6f, currentY + 28f, textPaint)

                    // Type
                    textPaint.color = textDarkColor
                    canvas.drawText(orderTypeStr, colX[5] + 6f, currentY + 28f, textPaint)

                    // Total (£)
                    textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    canvas.drawText(totalStr, colX[6] + 6f, currentY + 28f, textPaint)

                    // Status
                    textPaint.color = when {
                        statusStr.contains("Returned", ignoreCase = true) -> greenColor
                        statusStr.contains("Overdue", ignoreCase = true) -> redColor
                        else -> darkNavyColor
                    }
                    canvas.drawText(statusStr, colX[7] + 6f, currentY + 28f, textPaint)

                    currentY += rowHeight
                }
            }

            currentY += 30f

            // Check if space for Accountant Verification Sign-Off box
            if (currentY + 220f > pageHeight - 60f) {
                pdfDocument.finishPage(page)
                pageNum++
                pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                page = pdfDocument.startPage(pageInfo)
                canvas = page.canvas

                drawHeader(canvas, pageNum)
                currentY = 220f
            }

            // Section 4: Accountant Verification & Auditor Sign-Off Block
            val signBoxRect = RectF(40f, currentY, pageWidth - 40f, currentY + 210f)
            fillPaint.color = Color.parseColor("#F8FAFC")
            canvas.drawRoundRect(signBoxRect, 10f, 10f, fillPaint)
            strokePaint.color = darkNavyColor
            strokePaint.strokeWidth = 3f
            canvas.drawRoundRect(signBoxRect, 10f, 10f, strokePaint)

            fillPaint.color = darkNavyColor
            canvas.drawRect(40f, currentY, pageWidth - 40f, currentY + 36f, fillPaint)

            textPaint.color = goldColor
            textPaint.textSize = 16f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("4. ACCOUNTANT & INVENTORY AUDITOR CERTIFICATION & SIGN-OFF", 55f, currentY + 24f, textPaint)

            textPaint.color = textDarkColor
            textPaint.textSize = 14f
            textPaint.typeface = Typeface.DEFAULT
            val certText = "I hereby certify that this monthly booking and sales audit report accurately represents all POS transactions, VAT records, booking fee deposits, and suit fleet inventory logs for $storeLocation for the period $monthYear."
            canvas.drawText(certText, 55f, currentY + 62f, textPaint)

            // Signature Line 1: Store Manager / Senior Stylist
            canvas.drawLine(70f, currentY + 155f, 530f, currentY + 155f, strokePaint)
            textPaint.color = textMutedColor
            textPaint.textSize = 13f
            canvas.drawText("PREPARED BY (STORE MANAGER / STYLIST)", 70f, currentY + 175f, textPaint)
            textPaint.color = textDarkColor
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("Signature: Emma B. (Senior Stylist)", 70f, currentY + 145f, textPaint)

            // Signature Line 2: Accountant / Inventory Auditor
            canvas.drawLine(650f, currentY + 155f, 1170f, currentY + 155f, strokePaint)
            textPaint.color = textMutedColor
            textPaint.textSize = 13f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("VERIFIED BY (INVENTORY AUDITOR / ACCOUNTANT)", 650f, currentY + 175f, textPaint)
            textPaint.color = textDarkColor
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("Signature & Date: ______________________", 650f, currentY + 145f, textPaint)

            // Footer bar at bottom of page
            val footerY = pageHeight - 50f
            fillPaint.color = darkNavyColor
            canvas.drawRect(40f, footerY, pageWidth - 40f, footerY + 30f, fillPaint)

            textPaint.color = Color.WHITE
            textPaint.textSize = 13f
            textPaint.typeface = Typeface.DEFAULT
            canvas.drawText("ELBE MENSWEAR WEYBRIDGE • OFFICIAL AUDIT & ACCOUNTING DOCKET • CONFIDENTIAL", 60f, footerY + 20f, textPaint)

            pdfDocument.finishPage(page)

            // Save PDF File
            val outputDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS) ?: context.cacheDir
            if (!outputDir.exists()) outputDir.mkdirs()

            val fileName = "ELBE_Monthly_Report_${monthYear.replace(" ", "_")}.pdf"
            val file = File(outputDir, fileName)

            FileOutputStream(file).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()

            file
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Parses JSON array of cart items into CartItem list
     */
    private fun parseCartItems(json: String): List<CartItem> {
        if (json.isBlank() || json == "[]") return emptyList()
        val list = mutableListOf<CartItem>()
        try {
            val array = JSONArray(json)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(
                    CartItem(
                        itemId = obj.optString("itemId", "item_$i"),
                        name = obj.optString("name", "Garment"),
                        hirePrice = obj.optDouble("hirePrice", 0.0),
                        selectedSize = obj.optString("selectedSize", "M"),
                        imageResName = obj.optString("imageResName", ""),
                        itemType = obj.optString("itemType", "Hire")
                    )
                )
            }
        } catch (e: Exception) {
            // fallback if json parsing error
        }
        return list
    }

    /**
     * Opens the generated PDF file using external PDF viewer or system intent
     */
    fun openPdfFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(context, "PDF saved to Documents: ${file.name}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Opens Android share sheet with the generated PDF file
     */
    fun sharePdfFile(context: Context, file: File) {
        try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "ELBE Menswear Monthly Audit Report PDF (${file.name})")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share Monthly Report PDF")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open share menu: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
        }
    }
}
