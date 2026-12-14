package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    fun getTodayDateString(): String {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.UK)
        return sdf.format(Date())
    }

    fun getDefaultReturnDateString(daysAhead: Int = 3): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, daysAhead)
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.UK)
        return sdf.format(calendar.time)
    }

    fun getDefaultDateRangeString(): String {
        return "${getTodayDateString()} - ${getDefaultReturnDateString(3)}"
    }

    fun isDatePast(dateStr: String): Boolean {
        if (dateStr.isBlank()) return false
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.UK)
            val parsedDate = sdf.parse(dateStr.trim()) ?: return false
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            parsedDate.before(cal.time)
        } catch (e: Exception) {
            false
        }
    }

    fun isDateToday(dateStr: String): Boolean {
        if (dateStr.isBlank()) return false
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.UK)
            val parsedDate = sdf.parse(dateStr.trim()) ?: return false
            val todayStr = sdf.format(Date())
            val todayDate = sdf.parse(todayStr) ?: return false
            parsedDate == todayDate
        } catch (e: Exception) {
            false
        }
    }

    fun getDaysOverdue(dateStr: String): Int {
        if (dateStr.isBlank()) return 0
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.UK)
            val parsedDate = sdf.parse(dateStr.trim()) ?: return 0
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val diff = cal.time.time - parsedDate.time
            if (diff > 0) {
                (diff / (1000L * 60 * 60 * 24)).toInt()
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }

    fun getPastDateString(daysAgo: Int): String {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -daysAgo)
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.UK)
        return sdf.format(calendar.time)
    }

    fun formatTimestamp(timestamp: Long): String {
        return try {
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.UK)
            sdf.format(Date(timestamp))
        } catch (e: Exception) {
            getTodayDateString()
        }
    }

    fun formatTransactionDateTime(timestamp: Long): String {
        return try {
            val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.UK)
            sdf.format(Date(timestamp))
        } catch (e: Exception) {
            getTodayDateString()
        }
    }

    fun getDaysRemaining(dateStr: String): Int {
        if (dateStr.isBlank()) return 0
        return try {
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.UK)
            val parsedDate = sdf.parse(dateStr.trim()) ?: return 0
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val diff = parsedDate.time - cal.time.time
            if (diff > 0) {
                (diff / (1000L * 60 * 60 * 24)).toInt()
            } else {
                0
            }
        } catch (e: Exception) {
            0
        }
    }

    fun getPickupTimelineText(pickupDateStr: String): String {
        if (pickupDateStr.isBlank()) return "Collection Scheduled"
        return when {
            isDateToday(pickupDateStr) -> "Collection Scheduled for TODAY"
            isDatePast(pickupDateStr) -> "Pickup Date Past (${getDaysOverdue(pickupDateStr)}d late for collection)"
            else -> {
                val remaining = getDaysRemaining(pickupDateStr)
                if (remaining == 1) "Collection Scheduled for Tomorrow"
                else "Collection in $remaining days ($pickupDateStr)"
            }
        }
    }
}


