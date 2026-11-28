package com.expense.app.domain.util

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

object Dates {
    private val locale: Locale get() = Locale.getDefault()

    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    private val monthShortFormatter = DateTimeFormatter.ofPattern("MMM yyyy", locale)
    private val mediumDateFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
    private val fullDateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", locale)
    private val dayOfWeekDateFormatter = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale)
    private val dayMonthFormatter = DateTimeFormatter.ofPattern("d MMM", locale)
    private val reportDateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)
    private val reportMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)
    private val isoDateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    fun monthLabel(month: YearMonth): String = month.format(monthFormatter)

    fun monthShortLabel(month: YearMonth): String = month.format(monthShortFormatter)

    fun mediumDate(date: LocalDate): String = date.format(mediumDateFormatter)

    fun fullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun dayMonth(date: LocalDate): String = date.format(dayMonthFormatter)

    fun reportDate(date: LocalDate): String = date.format(reportDateFormatter)

    fun reportMonth(month: YearMonth): String = month.format(reportMonthFormatter)

    fun isoDate(date: LocalDate): String = date.format(isoDateFormatter)

    fun groupHeader(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
        today -> "Today · ${mediumDate(date)}"
        today.minusDays(1) -> "Yesterday · ${mediumDate(date)}"
        else -> date.format(dayOfWeekDateFormatter)
    }

    fun startEpochDay(month: YearMonth): Long = month.atDay(1).toEpochDay()

    fun endEpochDay(month: YearMonth): Long = month.atEndOfMonth().toEpochDay()

    fun daysElapsed(month: YearMonth, today: LocalDate = LocalDate.now()): Int = when {
        month.isAfter(YearMonth.from(today)) -> 0
        month == YearMonth.from(today) -> today.dayOfMonth
        else -> month.lengthOfMonth()
    }

    fun averageDays(month: YearMonth, today: LocalDate = LocalDate.now()): Int =
        daysElapsed(month, today).coerceAtLeast(1)

    fun monthsBetween(from: YearMonth, to: YearMonth): List<YearMonth> {
        if (from.isAfter(to)) return emptyList()
        val result = ArrayList<YearMonth>()
        var cursor = from
        while (!cursor.isAfter(to)) {
            result += cursor
            cursor = cursor.plusMonths(1)
        }
        return result
    }

    fun lastMonthsEndingAt(end: YearMonth, count: Int): List<YearMonth> {
        if (count <= 0) return emptyList()
        return (count - 1 downTo 0).map { end.minusMonths(it.toLong()) }
    }

    fun monthKey(month: YearMonth): String =
        "${month.year}-${month.monthValue.toString().padStart(2, '0')}"

    fun parseMonthKey(key: String?): YearMonth? {
        if (key.isNullOrBlank()) return null
        val parts = key.split("-")
        if (parts.size != 2) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull() ?: return null
        if (month !in 1..12 || year !in 1900..2200) return null
        return YearMonth.of(year, month)
    }

    fun fileNameMonth(month: YearMonth): String = monthKey(month)
}
