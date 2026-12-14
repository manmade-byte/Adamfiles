package com.example.bluetooth

import com.example.data.model.BookingOrder
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Alignment(val value: Byte) {
    LEFT(0x00),
    CENTER(0x01),
    RIGHT(0x02)
}

enum class FontSize(val value: Byte) {
    NORMAL(0x00),
    DOUBLE_HEIGHT(0x01),
    DOUBLE_WIDTH(0x10),
    DOUBLE_BOTH(0x11)
}

enum class PaperWidth(val charsPerLine: Int, val itemColWidth: Int, val qtyColWidth: Int, val priceColWidth: Int, val label: String) {
    WIDTH_58MM(32, 18, 4, 10, "58mm (32 Col)"),
    WIDTH_80MM(48, 28, 6, 14, "80mm (48 Col)")
}

/**
 * Robust ESC/POS Command Generator for 58mm and 80mm Thermal Receipt Printers.
 * Generates standards-compliant ESC/POS byte streams for mobile POS receipt printing.
 */
class EscPosCommandGenerator(
    private val paperWidth: PaperWidth = PaperWidth.WIDTH_80MM,
    private val charset: Charset = Charsets.ISO_8859_1
) {
    private val buffer = ByteArrayOutputStream()

    // --- Standard ESC/POS Command Constants ---
    val CMD_INIT = byteArrayOf(0x1B, 0x40) // ESC @
    val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00) // ESC a 0
    val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01) // ESC a 1
    val CMD_ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02) // ESC a 2
    val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01) // ESC E 1
    val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00) // ESC E 0
    val CMD_CUT_PAPER = byteArrayOf(0x1D, 0x56, 0x42, 0x00) // GS V 66 0 (Cut paper with feed)
    val CMD_KICK_DRAWER = byteArrayOf(0x1B, 0x70, 0x00, 0x19, 0xFA.toByte()) // ESC p 0 25 250

    init {
        initialize()
    }

    fun initialize(): EscPosCommandGenerator {
        buffer.write(CMD_INIT)
        return this
    }

    fun setAlignment(alignment: Alignment): EscPosCommandGenerator {
        buffer.write(byteArrayOf(0x1B, 0x61, alignment.value))
        return this
    }

    fun setFontSize(size: FontSize): EscPosCommandGenerator {
        buffer.write(byteArrayOf(0x1D, 0x21, size.value))
        return this
    }

    fun setBold(enabled: Boolean): EscPosCommandGenerator {
        buffer.write(if (enabled) CMD_BOLD_ON else CMD_BOLD_OFF)
        return this
    }

    fun text(text: String): EscPosCommandGenerator {
        buffer.write(text.toByteArray(charset))
        return this
    }

    fun textLine(line: String): EscPosCommandGenerator {
        buffer.write(line.toByteArray(charset))
        buffer.write(0x0A) // LF
        return this
    }

    fun emptyLine(): EscPosCommandGenerator {
        buffer.write(0x0A)
        return this
    }

    fun feedLines(count: Int = 1): EscPosCommandGenerator {
        val safeCount = count.coerceIn(1, 255)
        buffer.write(byteArrayOf(0x1B, 0x64, safeCount.toByte()))
        return this
    }

    fun divider(char: Char = '-'): EscPosCommandGenerator {
        val line = char.toString().repeat(paperWidth.charsPerLine)
        textLine(line)
        return this
    }

    fun doubleDivider(): EscPosCommandGenerator {
        return divider('=')
    }

    /**
     * Prints a two-column row with left label and right value aligned to the ends.
     */
    fun twoColumnRow(
        left: String,
        right: String,
        isBold: Boolean = false,
        size: FontSize = FontSize.NORMAL
    ): EscPosCommandGenerator {
        setBold(isBold)
        setFontSize(size)
        setAlignment(Alignment.LEFT)

        val totalWidth = if (size == FontSize.DOUBLE_WIDTH || size == FontSize.DOUBLE_BOTH) {
            paperWidth.charsPerLine / 2
        } else {
            paperWidth.charsPerLine
        }

        val maxLeft = (totalWidth - right.length - 1).coerceAtLeast(1)
        val trimmedLeft = if (left.length > maxLeft) left.take(maxLeft - 1) + "…" else left
        val spacesCount = (totalWidth - trimmedLeft.length - right.length).coerceAtLeast(1)
        val formatted = trimmedLeft + " ".repeat(spacesCount) + right
        textLine(formatted)

        if (isBold) setBold(false)
        if (size != FontSize.NORMAL) setFontSize(FontSize.NORMAL)
        return this
    }

    /**
     * Prints a 3-column table row (Item, Qty, Price) with line-wrapping support
     * for 58mm (32 chars) and 80mm (48 chars).
     */
    fun threeColumnRow(
        item: String,
        qty: String,
        price: String
    ): EscPosCommandGenerator {
        val itemColWidth = paperWidth.itemColWidth
        val qtyColWidth = paperWidth.qtyColWidth
        val priceColWidth = paperWidth.priceColWidth

        // Wrap item description across multiple lines if needed
        val itemLines = wrapText(item, itemColWidth)

        for (i in itemLines.indices) {
            val itemPart = itemLines[i].padEnd(itemColWidth)
            val qtyPart = if (i == 0) qty.padStart(qtyColWidth) else " ".repeat(qtyColWidth)
            val pricePart = if (i == 0) price.padStart(priceColWidth) else " ".repeat(priceColWidth)
            textLine("$itemPart $qtyPart $pricePart")
        }
        return this
    }

    /**
     * Helper to wrap text into lines of at most maxChars.
     */
    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = StringBuilder()

        for (word in words) {
            if (currentLine.isEmpty()) {
                if (word.length > maxChars) {
                    var remaining = word
                    while (remaining.length > maxChars) {
                        lines.add(remaining.take(maxChars))
                        remaining = remaining.substring(maxChars)
                    }
                    currentLine.append(remaining)
                } else {
                    currentLine.append(word)
                }
            } else if (currentLine.length + 1 + word.length <= maxChars) {
                currentLine.append(" ").append(word)
            } else {
                lines.add(currentLine.toString())
                currentLine = StringBuilder()
                if (word.length > maxChars) {
                    var remaining = word
                    while (remaining.length > maxChars) {
                        lines.add(remaining.take(maxChars))
                        remaining = remaining.substring(maxChars)
                    }
                    currentLine.append(remaining)
                } else {
                    currentLine.append(word)
                }
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine.toString())
        }
        return lines.ifEmpty { listOf(text) }
    }

    fun cutPaper(): EscPosCommandGenerator {
        feedLines(3)
        buffer.write(CMD_CUT_PAPER)
        return this
    }

    fun kickCashDrawer(): EscPosCommandGenerator {
        buffer.write(CMD_KICK_DRAWER)
        return this
    }

    fun toByteArray(): ByteArray = buffer.toByteArray()

    // ==========================================
    // Pre-built Receipt Templates
    // ==========================================

    companion object {

        /**
         * Builds a diagnostic Test Print receipt verifying:
         * - Alignment (Left, Center, Right)
         * - Font Sizing (Normal, Double-Height, Double-Width)
         * - Bold Emphasis
         * - 58mm vs 80mm column formatting
         * - Drawer Kick command
         * - Feed lines and Paper Cut command
         */
        fun buildSampleTestReceipt(
            paperWidth: PaperWidth,
            cashierName: String,
            storeLocation: String,
            deviceName: String
        ): ByteArray {
            val gen = EscPosCommandGenerator(paperWidth)
            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.UK).format(Date())

            // Pulse cash drawer
            gen.kickCashDrawer()

            // Header - Center & Double Both
            gen.setAlignment(Alignment.CENTER)
            gen.setBold(true)
            gen.setFontSize(FontSize.DOUBLE_BOTH)
            gen.textLine("ELBE POS")

            gen.setFontSize(FontSize.NORMAL)
            gen.textLine("PREMIUM TAILORING & FORMALWEAR")
            gen.textLine("BLUETOOTH THERMAL PRINTER TEST")
            gen.setBold(false)
            gen.doubleDivider()

            // Device & Hardware Info - Left Align
            gen.setAlignment(Alignment.LEFT)
            gen.twoColumnRow("Status:", "ONLINE & CONNECTED", isBold = true)
            gen.twoColumnRow("Target Terminal:", deviceName.take(20))
            gen.twoColumnRow("Paper Format:", "${paperWidth.charsPerLine} Columns (${paperWidth.label})")
            gen.twoColumnRow("Store Location:", storeLocation.take(20))
            gen.twoColumnRow("Cashier:", cashierName)
            gen.twoColumnRow("Timestamp:", dateStr)
            gen.divider()

            // Typography Test Section
            gen.setAlignment(Alignment.CENTER)
            gen.setBold(true)
            gen.textLine("--- TYPOGRAPHY & FONT TEST ---")
            gen.setBold(false)

            gen.setAlignment(Alignment.LEFT)
            gen.textLine("Standard Font Size (Normal)")
            gen.setBold(true)
            gen.textLine("Bold Text Formatting: ENABLED")
            gen.setBold(false)

            gen.setFontSize(FontSize.DOUBLE_HEIGHT)
            gen.textLine("Double-Height Font")
            gen.setFontSize(FontSize.DOUBLE_WIDTH)
            gen.textLine("Double-Width Font")
            gen.setFontSize(FontSize.NORMAL)

            gen.setAlignment(Alignment.CENTER)
            gen.textLine("Centered Text Block Alignment")
            gen.setAlignment(Alignment.RIGHT)
            gen.textLine("Right-Aligned Text Block")
            gen.setAlignment(Alignment.LEFT)
            gen.divider()

            // Column Alignment Test (Item, Qty, Price)
            gen.setBold(true)
            gen.threeColumnRow("ITEM DESCRIPTION", "QTY", "PRICE")
            gen.setBold(false)
            gen.divider()

            gen.threeColumnRow("Men's Ink Blue 3P Suit", "1", "£149.00")
            gen.threeColumnRow("Harris Tweed Travel Bag", "1", "£89.95")
            gen.threeColumnRow("Dusk Velvet Bow Tie", "2", "£35.90")
            gen.threeColumnRow("Dry Cleaning 2P Suit", "1", "£16.00")
            gen.divider()

            // Totals
            gen.twoColumnRow("Subtotal (Net):", "£242.38")
            gen.twoColumnRow("VAT (20%):", "£48.47")
            gen.twoColumnRow("Security Deposit:", "£100.00")
            gen.doubleDivider()

            gen.twoColumnRow("TOTAL TEST COST:", "£390.85", isBold = true, size = FontSize.DOUBLE_HEIGHT)
            gen.doubleDivider()

            // Footer
            gen.setAlignment(Alignment.CENTER)
            gen.setBold(true)
            gen.textLine("*** TEST PRINT SUCCESSFUL ***")
            gen.setBold(false)
            gen.textLine("ESC/POS Commands Streamed OK")
            gen.textLine("Cash Drawer Kick Signal Sent")
            gen.textLine("ELBE EPOS Systems • London")
            gen.emptyLine()

            // Cut Paper
            gen.cutPaper()

            return gen.toByteArray()
        }

        /**
         * Builds an official customer order/docket receipt for live transactions.
         */
        fun buildOrderReceipt(
            order: BookingOrder,
            paperWidth: PaperWidth,
            cashierName: String,
            storeLocation: String,
            kickDrawer: Boolean = true
        ): ByteArray {
            val gen = EscPosCommandGenerator(paperWidth)
            val dateStr = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.UK).format(Date())

            if (kickDrawer) {
                gen.kickCashDrawer()
            }

            // Header - Center
            gen.setAlignment(Alignment.CENTER)
            gen.setBold(true)
            gen.setFontSize(FontSize.DOUBLE_BOTH)
            gen.textLine("ELBE POS")

            gen.setFontSize(FontSize.NORMAL)
            gen.textLine("LONDON FORMALWEAR & SUIT HIRE")
            gen.textLine(storeLocation.ifBlank { "ELBE Weybridge Store" })
            gen.setBold(false)
            gen.doubleDivider()

            // Transaction Details - Left
            gen.setAlignment(Alignment.LEFT)
            gen.twoColumnRow("Docket ID:", "#${order.id}", isBold = true)
            gen.twoColumnRow("Date / Time:", dateStr)
            gen.twoColumnRow("Cashier / Stylist:", order.cashierName.ifBlank { cashierName })
            gen.twoColumnRow("Type:", order.orderType.ifBlank { "Formalwear Booking" })
            gen.divider()

            // Customer
            gen.setBold(true)
            gen.textLine("CUSTOMER:")
            gen.setBold(false)
            gen.twoColumnRow("Name:", order.customerName)
            if (order.customerPhone.isNotBlank()) gen.twoColumnRow("Phone:", order.customerPhone)
            if (order.eventName.isNotBlank()) gen.twoColumnRow("Event:", order.eventName)
            if (order.dateRange.isNotBlank()) gen.twoColumnRow("Hire Dates:", order.dateRange)
            if (order.returnDate.isNotBlank()) gen.twoColumnRow("Return Date:", order.returnDate)
            gen.divider()

            // Items Table Header (Item, Qty, Price)
            gen.setBold(true)
            gen.threeColumnRow("ITEM", "QTY", "PRICE")
            gen.setBold(false)
            gen.divider()

            // Parse and format order items
            if (order.itemsJson.isNotBlank() && order.itemsJson != "[]") {
                try {
                    val arr = org.json.JSONArray(order.itemsJson)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val name = obj.optString("name", "Product")
                        val size = obj.optString("selectedSize", "")
                        val price = obj.optDouble("hirePrice", 0.0)
                        val fullItemDesc = if (size.isNotBlank() && !size.equals("Service Ticket", ignoreCase = true)) {
                            "$name ($size)"
                        } else name
                        gen.threeColumnRow(fullItemDesc, "1", "£${String.format(Locale.UK, "%.2f", price)}")
                    }
                } catch (e: Exception) {
                    gen.threeColumnRow("Custom Order Items", "1", "£${String.format(Locale.UK, "%.2f", order.totalCost)}")
                }
            } else {
                gen.threeColumnRow("Formalwear Garments", "1", "£${String.format(Locale.UK, "%.2f", order.totalCost)}")
            }
            gen.divider()

            // Financial Breakdown
            val subNet = if (order.subtotalNet > 0) order.subtotalNet else (order.totalCost - order.vatAmount - order.bookingFee)
            val vatAmt = if (order.vatAmount > 0) order.vatAmount else (subNet * (order.vatRate / 100.0))

            gen.twoColumnRow("Net Subtotal:", "£${String.format(Locale.UK, "%.2f", subNet)}")
            gen.twoColumnRow("VAT (${order.vatRate.toInt()}%):", "£${String.format(Locale.UK, "%.2f", vatAmt)}")
            if (order.bookingFee > 0) gen.twoColumnRow("Booking Fee:", "£${String.format(Locale.UK, "%.2f", order.bookingFee)}")
            if (order.securityDeposit > 0) gen.twoColumnRow("Refundable Deposit:", "£${String.format(Locale.UK, "%.2f", order.securityDeposit)}")
            gen.doubleDivider()

            // Total Paid
            gen.twoColumnRow("TOTAL PAID:", "£${String.format(Locale.UK, "%.2f", order.totalCost)}", isBold = true, size = FontSize.DOUBLE_HEIGHT)
            gen.twoColumnRow("Status:", order.hireStatus.uppercase(), isBold = true)
            gen.doubleDivider()

            // Footer
            gen.setAlignment(Alignment.CENTER)
            gen.setBold(true)
            gen.textLine("THANK YOU FOR YOUR CUSTOM!")
            gen.setBold(false)
            gen.textLine("Please retain this docket for returns.")
            gen.textLine("ELBE POS • Official Customer Receipt")
            gen.emptyLine()

            gen.cutPaper()

            return gen.toByteArray()
        }
    }
}
