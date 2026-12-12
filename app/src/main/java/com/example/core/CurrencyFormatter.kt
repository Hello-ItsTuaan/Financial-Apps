package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object CurrencyFormatter {
    private val viSymbols = DecimalFormatSymbols(Locale("vi", "VN")).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val intFormat = DecimalFormat("#,##0", viSymbols)
    private val decFormat = DecimalFormat("#,##0.##", viSymbols)

    fun formatVnd(amount: Double, privacyMode: Boolean = false, showSign: Boolean = false): String {
        if (privacyMode) return "•••••••• ₫"
        val rounded = amount.roundToLong()
        val prefix = when {
            showSign && rounded > 0 -> "+"
            rounded < 0 -> "-"
            else -> ""
        }
        return "$prefix${intFormat.format(abs(rounded))} ₫"
    }

    fun formatCompactVnd(amount: Double, privacyMode: Boolean = false): String {
        if (privacyMode) return "•••"
        val absVal = abs(amount)
        val sign = if (amount < 0) "-" else ""
        return when {
            absVal >= 1_000_000_000.0 -> "${sign}${decFormat.format(absVal / 1_000_000_000.0)} tỷ"
            absVal >= 1_000_000.0 -> "${sign}${decFormat.format(absVal / 1_000_000.0)} tr"
            absVal >= 1_000.0 -> "${sign}${intFormat.format((absVal / 1_000.0).roundToLong())}k"
            else -> "${sign}${intFormat.format(absVal.roundToLong())}₫"
        }
    }

    fun formatCurrency(
        amount: Double,
        currencyCode: String,
        privacyMode: Boolean = false
    ): String {
        if (privacyMode) return "•••••• $currencyCode"
        return when (currencyCode.uppercase()) {
            "VND" -> formatVnd(amount, privacyMode = false)
            "JPY", "KRW" -> "${intFormat.format(amount.roundToLong())} $currencyCode"
            else -> "${decFormat.format(amount)} $currencyCode"
        }
    }
}

object DateTimeHelper {
    private val monthKeyFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    private val monthLabelFormat = SimpleDateFormat("MM/yyyy", Locale("vi", "VN"))
    private val shortDateFormat = SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN"))
    private val dayHeaderFormat = SimpleDateFormat("EEE, dd 'thg' MM", Locale("vi", "VN"))
    private val timeFormat = SimpleDateFormat("HH:mm", Locale("vi", "VN"))

    fun currentMonthKey(nowMs: Long = System.currentTimeMillis()): String =
        monthKeyFormat.format(Date(nowMs))

    fun monthKeyOf(epochMs: Long): String = monthKeyFormat.format(Date(epochMs))

    fun monthLabelOf(monthKey: String): String {
        return try {
            val d = monthKeyFormat.parse(monthKey)
            if (d != null) monthLabelFormat.format(d) else monthKey
        } catch (_: Exception) {
            monthKey
        }
    }

    fun formatShortDate(epochMs: Long): String = shortDateFormat.format(Date(epochMs))

    fun formatDayHeader(epochMs: Long): String = dayHeaderFormat.format(Date(epochMs))

    fun formatTime(epochMs: Long): String = timeFormat.format(Date(epochMs))

    fun daysInMonth(monthKey: String): Int {
        val cal = Calendar.getInstance()
        return try {
            val date = monthKeyFormat.parse(monthKey)
            if (date != null) cal.time = date
            cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        } catch (_: Exception) {
            30
        }
    }

    fun currentDayOfMonth(): Int = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)

    fun startOfDayMs(epochMs: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMs
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun endOfDayMs(epochMs: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMs
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        return cal.timeInMillis
    }

    fun monthRangeOf(monthKey: String): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        return try {
            val d = monthKeyFormat.parse(monthKey)
            if (d != null) cal.time = d
            cal.set(Calendar.DAY_OF_MONTH, 1)
            val start = startOfDayMs(cal.timeInMillis)
            cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            val end = endOfDayMs(cal.timeInMillis)
            start to end
        } catch (_: Exception) {
            val now = System.currentTimeMillis()
            startOfDayMs(now) to endOfDayMs(now)
        }
    }

    fun dayRangeOf(monthKey: String, dayOfMonth: Int): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        return try {
            val d = monthKeyFormat.parse(monthKey)
            if (d != null) cal.time = d
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
            val start = startOfDayMs(cal.timeInMillis)
            val end = endOfDayMs(cal.timeInMillis)
            start to end
        } catch (_: Exception) {
            val now = System.currentTimeMillis()
            startOfDayMs(now) to endOfDayMs(now)
        }
    }

    fun dayOfWeekLabel(calendarDayOfWeek: Int): String = when (calendarDayOfWeek) {
        Calendar.MONDAY -> "Thứ 2"
        Calendar.TUESDAY -> "Thứ 3"
        Calendar.WEDNESDAY -> "Thứ 4"
        Calendar.THURSDAY -> "Thứ 5"
        Calendar.FRIDAY -> "Thứ 6"
        Calendar.SATURDAY -> "Thứ 7"
        else -> "Chủ nhật"
    }

    fun addCycleMs(epochMs: Long, cycle: String): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMs
        when (cycle) {
            "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            "YEARLY" -> cal.add(Calendar.YEAR, 1)
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun recentMonthKeys(count: Int): List<String> {
        val cal = Calendar.getInstance()
        val list = mutableListOf<String>()
        for (i in (count - 1) downTo 0) {
            val c = cal.clone() as Calendar
            c.add(Calendar.MONTH, -i)
            list.add(monthKeyFormat.format(c.time))
        }
        return list
    }
}
