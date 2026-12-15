package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object BanglaFormat {
    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toBanglaDigits(number: Long): String = toBanglaDigits(number.toString())

    fun toBanglaDigits(number: Int): String = toBanglaDigits(number.toString())

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = banglaDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0'.code + idx).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseLongFlexible(input: String, default: Long = 0L): Long {
        val cleaned = toAsciiDigits(input).filter { it.isDigit() }
        return cleaned.toLongOrNull() ?: default
    }

    fun formatGroupedNumber(amount: Long): String {
        val negative = amount < 0
        val raw = abs(amount).toString()
        val formatted = if (raw.length <= 3) {
            raw
        } else {
            val lastThree = raw.takeLast(3)
            val rest = raw.dropLast(3)
            val restGrouped = rest.reversed().chunked(2).joinToString(",").reversed()
            "$restGrouped,$lastThree"
        }
        val bangla = toBanglaDigits(formatted)
        return if (negative) "-$bangla" else bangla
    }

    fun formatTaka(amount: Long): String {
        return if (amount < 0) {
            "-৳${formatGroupedNumber(abs(amount))}"
        } else {
            "৳${formatGroupedNumber(amount)}"
        }
    }

    private val banglaMonths = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    fun formatDateNumeric(epochMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        val d = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val m = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val y = cal.get(Calendar.YEAR).toString()
        return toBanglaDigits("$d/$m/$y")
    }

    fun formatDateReadable(epochMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        val d = toBanglaDigits(cal.get(Calendar.DAY_OF_MONTH))
        val m = banglaMonths[cal.get(Calendar.MONTH)]
        val y = toBanglaDigits(cal.get(Calendar.YEAR))
        return "$d $m $y"
    }

    fun formatDateTimeReadable(epochMs: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = epochMs }
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val minute = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        val period = when {
            hour24 < 6 -> "রাত"
            hour24 < 12 -> "সকাল"
            hour24 < 16 -> "দুপুর"
            hour24 < 18 -> "বিকাল"
            hour24 < 20 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return "${formatDateReadable(epochMs)}, $period ${toBanglaDigits("$hour12:$minute")}"
    }

    fun dayKeyFromEpoch(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun monthKeyFromEpoch(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun startOfTodayEpoch(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun endOfTodayEpoch(): Long {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        return cal.timeInMillis
    }

    fun daysRemainingUntil(expiryEpochMs: Long, nowMs: Long = System.currentTimeMillis()): Long {
        val diff = expiryEpochMs - nowMs
        return if (diff < 0) -1L else (diff / 86_400_000L)
    }

    fun normalizeShopCode(raw: String): String {
        val ascii = toAsciiDigits(raw).trim().uppercase(Locale.US)
        return ascii.replace(Regex("[^A-Z0-9\\-_]"), "")
    }

    fun normalizeCustomerCode(raw: String): String {
        return toAsciiDigits(raw).trim()
    }
}
