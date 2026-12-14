package com.example.wireless

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections

/**
 * One-tap printing to ordinary Wi-Fi office printers (HP DeskJet, Canon, Epson, Brother...)
 * using IPP, the same protocol AirPrint and Mopria use. No Android print screen is shown.
 */
object IppPrinter {

    private const val OP_PRINT_JOB = 0x0002
    private const val OP_GET_PRINTER_ATTRIBUTES = 0x000B

    private fun attr(out: DataOutputStream, tag: Int, name: String, value: String) {
        val n = name.toByteArray(Charsets.UTF_8)
        val v = value.toByteArray(Charsets.UTF_8)
        out.writeByte(tag)
        out.writeShort(n.size); out.write(n)
        out.writeShort(v.size); out.write(v)
    }

    private fun header(op: Int, ip: String, extra: (DataOutputStream) -> Unit): ByteArray {
        val bos = ByteArrayOutputStream()
        val out = DataOutputStream(bos)
        out.writeByte(2); out.writeByte(0)          // IPP 2.0
        out.writeShort(op)
        out.writeInt(1)                               // request id
        out.writeByte(0x01)                           // operation attributes
        attr(out, 0x47, "attributes-charset", "utf-8")
        attr(out, 0x48, "attributes-natural-language", "en")
        attr(out, 0x45, "printer-uri", "ipp://$ip/ipp/print")
        extra(out)
        out.flush()
        return bos.toByteArray()
    }

    private fun post(ip: String, body: ByteArray, timeoutMs: Int): ByteArray {
        val conn = URL("http://$ip:631/ipp/print").openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = timeoutMs
            conn.readTimeout = 60_000
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/ipp")
            conn.setFixedLengthStreamingMode(body.size)
            conn.outputStream.use { it.write(body) }
            if (conn.responseCode != 200) throw IllegalStateException("Printer replied HTTP ${conn.responseCode}")
            return conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    private fun statusOk(resp: ByteArray): Boolean =
        resp.size >= 4 && (((resp[2].toInt() and 0xFF) shl 8) or (resp[3].toInt() and 0xFF)) < 0x0100

    /** Checks the address is an IPP printer; returns its make and model, e.g. "HP DeskJet 4100 series". */
    suspend fun probe(ip: String, timeoutMs: Int = 3500): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val body = header(OP_GET_PRINTER_ATTRIBUTES, ip) { out ->
                attr(out, 0x44, "requested-attributes", "printer-make-and-model")
                out.writeByte(0x03)
            }
            val resp = post(ip, body, timeoutMs)
            if (!statusOk(resp)) throw IllegalStateException("Not an IPP printer")
            val text = String(resp, Charsets.ISO_8859_1)
            val key = "printer-make-and-model"
            val i = text.indexOf(key)
            if (i < 0) "Wi-Fi Printer ($ip)" else {
                val p = i + key.length
                val len = ((resp[p].toInt() and 0xFF) shl 8) or (resp[p + 1].toInt() and 0xFF)
                String(resp, p + 2, len, Charsets.UTF_8).ifBlank { "Wi-Fi Printer ($ip)" }
            }
        }
    }

    /** Prints each page as a JPEG on A4. One print job per page. */
    suspend fun printPages(ip: String, pages: List<Bitmap>, jobName: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            pages.forEachIndexed { index, page ->
                val jpeg = ByteArrayOutputStream().also { page.compress(Bitmap.CompressFormat.JPEG, 90, it) }.toByteArray()
                val head = header(OP_PRINT_JOB, ip) { out ->
                    attr(out, 0x42, "requesting-user-name", "ELBE POS")
                    attr(out, 0x42, "job-name", if (pages.size > 1) "$jobName (${index + 1}/${pages.size})" else jobName)
                    attr(out, 0x49, "document-format", "image/jpeg")
                    out.writeByte(0x02)                   // job attributes
                    attr(out, 0x44, "media", "iso_a4_210x297mm")
                    out.writeByte(0x03)
                }
                val resp = post(ip, head + jpeg, 8000)
                if (!statusOk(resp)) throw IllegalStateException("Printer refused the page")
            }
        }
    }

    /** Finds IPP printers on the Wi-Fi (used when the saved printer's address has changed). */
    suspend fun discover(context: Context, timeoutMs: Long = 5000): List<Pair<String, String>> {
        val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return emptyList()
        val found = Collections.synchronizedList(mutableListOf<Pair<String, String>>())
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onServiceLost(serviceInfo: NsdServiceInfo) {}
            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                @Suppress("DEPRECATION")
                nsd.resolveService(serviceInfo, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(info: NsdServiceInfo) {
                        @Suppress("DEPRECATION")
                        val host = info.host?.hostAddress ?: return
                        if (!host.contains(':')) found.add(info.serviceName to host)
                    }
                })
            }
        }
        return try {
            nsd.discoverServices("_ipp._tcp.", NsdManager.PROTOCOL_DNS_SD, listener)
            delay(timeoutMs)
            found.distinctBy { it.second }
        } catch (_: Exception) {
            emptyList()
        } finally {
            try { nsd.stopServiceDiscovery(listener) } catch (_: Exception) {}
        }
    }
}

/**
 * Turns a page picture into ESC/POS raster commands (GS v 0), the format portable
 * thermal page printers such as the Phomemo M834 understand.
 */
object ThermalRasterEncoder {

    /** Printable width in dots used for A4 portable thermal printers (216 bytes per line). */
    const val A4_THERMAL_DOTS = 1728

    /** Shrinks long blank gaps so the printer does not feed empty paper. */
    fun collapseBlankRows(src: Bitmap, maxGap: Int = 40): Bitmap {
        val w = src.width
        val row = IntArray(w)
        val keep = ArrayList<Int>(src.height)
        var gap = 0
        for (y in 0 until src.height) {
            src.getPixels(row, 0, w, 0, y, w, 1)
            val blank = row.all { Color.red(it) > 200 && Color.green(it) > 200 && Color.blue(it) > 200 }
            if (blank) { gap++; if (gap <= maxGap) keep.add(y) } else { gap = 0; keep.add(y) }
        }
        val out = Bitmap.createBitmap(w, keep.size.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        keep.forEachIndexed { i, y ->
            src.getPixels(row, 0, w, 0, y, w, 1)
            out.setPixels(row, 0, w, 0, i, w, 1)
        }
        return out
    }

    fun encode(bitmap: Bitmap, feedLinesAfter: Int = 4): ByteArray {
        val w = bitmap.width
        val bytesPerRow = (w + 7) / 8
        val out = ByteArrayOutputStream()
        out.write(byteArrayOf(0x1B, 0x40))                       // ESC @ initialise
        val row = IntArray(w)
        var y = 0
        while (y < bitmap.height) {
            val band = minOf(255, bitmap.height - y)
            out.write(byteArrayOf(0x1D, 0x76, 0x30, 0x00,
                (bytesPerRow and 0xFF).toByte(), (bytesPerRow shr 8).toByte(),
                (band and 0xFF).toByte(), (band shr 8).toByte()))
            for (by in 0 until band) {
                bitmap.getPixels(row, 0, w, 0, y + by, w, 1)
                val line = ByteArray(bytesPerRow)
                for (x in 0 until w) {
                    val c = row[x]
                    val lum = (Color.red(c) * 299 + Color.green(c) * 587 + Color.blue(c) * 114) / 1000
                    if (lum < 128) line[x shr 3] = (line[x shr 3].toInt() or (0x80 ushr (x and 7))).toByte()
                }
                out.write(line)
            }
            y += band
        }
        out.write(byteArrayOf(0x1B, 0x64, feedLinesAfter.toByte()))   // ESC d n feed
        return out.toByteArray()
    }
}
