package com.example.data.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * API-24-compatible date utilities using integer YYYYMM and YYYYMMDD keys.
 */
object DateUtils {

    private val utcTimeZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun currentYearMonth(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 100 + (cal.get(Calendar.MONTH) + 1)
    }

    fun currentDateKey(): Int {
        val cal = Calendar.getInstance()
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return year * 10000 + month * 100 + day
    }

    fun yearMonthFromDateKey(dateKey: Int): Int = dateKey / 100

    fun yearFromYearMonth(yearMonth: Int): Int = yearMonth / 100

    fun monthFromYearMonth(yearMonth: Int): Int = yearMonth % 100

    fun makeYearMonth(year: Int, month1to12: Int): Int = year * 100 + month1to12

    fun shiftYearMonth(yearMonth: Int, deltaMonths: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, yearMonth / 100)
            set(Calendar.MONTH, (yearMonth % 100) - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return cal.get(Calendar.YEAR) * 100 + (cal.get(Calendar.MONTH) + 1)
    }

    fun defaultDateKeyForMonth(yearMonth: Int): Int {
        return if (yearMonth == currentYearMonth()) {
            currentDateKey()
        } else {
            yearMonth * 100 + 1
        }
    }

    fun formatMonthYear(yearMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, yearMonth / 100)
            set(Calendar.MONTH, (yearMonth % 100) - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }

    fun formatShortMonth(yearMonth: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, yearMonth / 100)
            set(Calendar.MONTH, (yearMonth % 100) - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMM yyyy", Locale.US).format(cal.time)
    }

    fun formatDateHeader(dateKey: Int): String {
        val todayKey = currentDateKey()
        val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        val yesterdayKey = yesterdayCal.get(Calendar.YEAR) * 10000 +
            (yesterdayCal.get(Calendar.MONTH) + 1) * 100 +
            yesterdayCal.get(Calendar.DAY_OF_MONTH)

        val formatted = formatShortDate(dateKey)
        return when (dateKey) {
            todayKey -> "Today • $formatted"
            yesterdayKey -> "Yesterday • $formatted"
            else -> {
                val cal = dateKeyToCalendar(dateKey)
                val dayName = SimpleDateFormat("EEE", Locale.US).format(cal.time)
                "$dayName, $formatted"
            }
        }
    }

    fun formatShortDate(dateKey: Int): String {
        val cal = dateKeyToCalendar(dateKey)
        return SimpleDateFormat("MMM d, yyyy", Locale.US).format(cal.time)
    }

    fun dateKeyToUtcMillis(dateKey: Int): Long {
        val year = dateKey / 10000
        val month = ((dateKey / 100) % 100) - 1
        val day = dateKey % 100
        val cal = Calendar.getInstance(utcTimeZone).apply {
            clear()
            set(year, month, day, 0, 0, 0)
        }
        return cal.timeInMillis
    }

    fun utcMillisToDateKey(utcMillis: Long): Int {
        val cal = Calendar.getInstance(utcTimeZone).apply {
            time = Date(utcMillis)
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return year * 10000 + month * 100 + day
    }

    private fun dateKeyToCalendar(dateKey: Int): Calendar {
        val year = dateKey / 10000
        val month = ((dateKey / 100) % 100) - 1
        val day = dateKey % 100
        return Calendar.getInstance().apply {
            clear()
            set(year, month, day)
        }
    }
}
