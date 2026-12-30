package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PeriodFilter(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This week"),
    THIS_MONTH("This month"),
    LAST_MONTH("Last month"),
    THIS_YEAR("This year"),
    CUSTOM("Custom")
}

object GymChiefFormatters {
    private val indianLocale = Locale("en", "IN")

    fun currency(amount: Double, symbol: String = "₹", hidden: Boolean = false): String {
        if (hidden) return "$symbol••••"
        val rounded = amount.toLong()
        val nf = NumberFormat.getIntegerInstance(indianLocale)
        return "$symbol${nf.format(rounded)}"
    }

    fun shortDate(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(millis))
    }

    fun dayMonth(millis: Long): String {
        if (millis <= 0L) return "—"
        return SimpleDateFormat("d MMM", Locale.ENGLISH).format(Date(millis))
    }

    fun fullTodayHeader(millis: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("EEEE, d MMMM", Locale.ENGLISH).format(Date(millis))
    }

    fun dateRangeLabel(start: Long, end: Long, includeYear: Boolean = true): String {
        val pattern = if (includeYear) "d MMM yyyy" else "d MMM"
        val sdf = SimpleDateFormat(pattern, Locale.ENGLISH)
        return if (includeYear) {
            "${sdf.format(Date(start))} – ${sdf.format(Date(end))}"
        } else {
            val endFull = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(Date(end))
            "${sdf.format(Date(start))} – $endFull"
        }
    }

    fun periodBounds(period: PeriodFilter, customStart: Long = 0L, customEnd: Long = 0L): Pair<Long, Long> {
        val cal = Calendar.getInstance()
        val now = cal.timeInMillis
        fun startOfDay(c: Calendar): Long {
            c.set(Calendar.HOUR_OF_DAY, 0)
            c.set(Calendar.MINUTE, 0)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            return c.timeInMillis
        }
        fun endOfDay(c: Calendar): Long {
            c.set(Calendar.HOUR_OF_DAY, 23)
            c.set(Calendar.MINUTE, 59)
            c.set(Calendar.SECOND, 59)
            c.set(Calendar.MILLISECOND, 999)
            return c.timeInMillis
        }
        return when (period) {
            PeriodFilter.TODAY -> startOfDay(cal.clone() as Calendar) to endOfDay(cal.clone() as Calendar)
            PeriodFilter.THIS_WEEK -> {
                val s = cal.clone() as Calendar
                s.set(Calendar.DAY_OF_WEEK, s.firstDayOfWeek)
                startOfDay(s) to endOfDay(cal.clone() as Calendar)
            }
            PeriodFilter.THIS_MONTH -> {
                val s = cal.clone() as Calendar
                s.set(Calendar.DAY_OF_MONTH, 1)
                startOfDay(s) to endOfDay(cal.clone() as Calendar)
            }
            PeriodFilter.LAST_MONTH -> {
                val s = cal.clone() as Calendar
                s.add(Calendar.MONTH, -1)
                s.set(Calendar.DAY_OF_MONTH, 1)
                val e = s.clone() as Calendar
                e.set(Calendar.DAY_OF_MONTH, e.getActualMaximum(Calendar.DAY_OF_MONTH))
                startOfDay(s) to endOfDay(e)
            }
            PeriodFilter.THIS_YEAR -> {
                val s = cal.clone() as Calendar
                s.set(Calendar.MONTH, Calendar.JANUARY)
                s.set(Calendar.DAY_OF_MONTH, 1)
                startOfDay(s) to endOfDay(cal.clone() as Calendar)
            }
            PeriodFilter.CUSTOM -> {
                if (customStart > 0L && customEnd >= customStart) customStart to customEnd
                else {
                    val s = cal.clone() as Calendar
                    s.set(Calendar.DAY_OF_MONTH, 1)
                    startOfDay(s) to now
                }
            }
        }
    }

    fun formatReceiptNumber(prefix: String, year: Int, sequence: Int): String {
        val clean = prefix.trim().ifBlank { "S" }
        return "$clean-$year-${sequence.toString().padStart(5, '0')}"
    }

    fun formatMemberCode(prefix: String, number: Long, padding: Int): String {
        val padded = number.toString().padStart(padding.coerceAtLeast(1), '0')
        return if (prefix.isBlank()) padded else "$prefix$padded"
    }

    fun daysUntil(expiryMillis: Long): Int {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val exp = Calendar.getInstance().apply {
            timeInMillis = expiryMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        return ((exp - now) / (24L * 60 * 60 * 1000)).toInt()
    }
}
