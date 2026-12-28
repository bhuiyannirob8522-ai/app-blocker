package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object BengaliFormat {
    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatInt(value: Int): String = toBengaliDigits(value.toString())

    fun formatRemainingTime(remainingMillis: Long): String {
        val safeMillis = remainingMillis.coerceAtLeast(0L)
        val totalSeconds = (safeMillis + 999L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        val raw = if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
        return toBengaliDigits(raw)
    }

    fun formatDurationMinutes(minutes: Int): String {
        return when {
            minutes >= 60 && minutes % 60 == 0 -> "${formatInt(minutes / 60)} ঘন্টা"
            minutes > 60 -> "${formatInt(minutes / 60)} ঘন্টা ${formatInt(minutes % 60)} মি."
            else -> "${formatInt(minutes)} মিনিট"
        }
    }

    fun formatMinutesCompact(minutes: Int): String {
        return when {
            minutes >= 60 && minutes % 60 == 0 -> "${formatInt(minutes / 60)} ঘ."
            minutes > 60 -> "${formatInt(minutes / 60)} ঘ. ${formatInt(minutes % 60)} মি."
            else -> "${formatInt(minutes)} মি."
        }
    }

    fun formatClockTime(epochMillis: Long): String {
        val sdf = SimpleDateFormat("h:mm a", Locale.US)
        val formatted = sdf.format(Date(epochMillis))
            .replace("AM", "সকাল")
            .replace("PM", "অপরাহ্ণ")
        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val period = when {
            hour24 < 5 -> "রাত"
            hour24 < 12 -> "সকাল"
            hour24 < 15 -> "দুপুর"
            hour24 < 18 -> "বিকেল"
            hour24 < 20 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val hour12 = SimpleDateFormat("h:mm", Locale.US).format(Date(epochMillis))
        val _unused = formatted
        return "$period ${toBengaliDigits(hour12)}"
    }

    fun formatDateTime(epochMillis: Long): String {
        val dateStr = SimpleDateFormat("d MMM", Locale.US).format(Date(epochMillis))
        val bnMonth = dateStr
            .replace("Jan", "জানু")
            .replace("Feb", "ফেব্রু")
            .replace("Mar", "মার্চ")
            .replace("Apr", "এপ্রিল")
            .replace("May", "মে")
            .replace("Jun", "জুন")
            .replace("Jul", "জুলাই")
            .replace("Aug", "আগস্ট")
            .replace("Sep", "সেপ্টে")
            .replace("Oct", "অক্টো")
            .replace("Nov", "নভে")
            .replace("Dec", "ডিসে")
        return "${toBengaliDigits(bnMonth)}, ${formatClockTime(epochMillis)}"
    }

    fun isSameDay(millisA: Long, millisB: Long): Boolean {
        val a = Calendar.getInstance().apply { timeInMillis = millisA }
        val b = Calendar.getInstance().apply { timeInMillis = millisB }
        return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
    }
}
