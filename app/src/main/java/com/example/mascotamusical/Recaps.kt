package com.example.mascotamusical

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** Rangos de fechas para los resúmenes semanales y mensuales. */
object Recaps {

    enum class Kind(val label: String) {
        THIS_WEEK("Esta semana"),
        LAST_WEEK("Semana pasada"),
        THIS_MONTH("Este mes"),
        LAST_MONTH("Mes pasado")
    }

    data class Range(val from: Long, val to: Long, val title: String)

    private val es = Locale("es", "AR")
    private val dayMonth = DateTimeFormatter.ofPattern("d 'de' MMMM", es)
    private val dayOnly = DateTimeFormatter.ofPattern("d", es)
    private val monthYear = DateTimeFormatter.ofPattern("MMMM yyyy", es)

    fun mondayOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

    private fun millis(d: LocalDate): Long =
        d.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    fun weekRange(monday: LocalDate): Range {
        val sunday = monday.plusDays(6)
        val title = if (monday.month == sunday.month) {
            "Semana del ${monday.format(dayOnly)} al ${sunday.format(dayMonth)}"
        } else {
            "Semana del ${monday.format(dayMonth)} al ${sunday.format(dayMonth)}"
        }
        return Range(millis(monday), millis(monday.plusDays(7)), title)
    }

    fun monthRange(first: LocalDate): Range {
        val title = first.format(monthYear).replaceFirstChar { it.uppercase() }
        return Range(millis(first), millis(first.plusMonths(1)), title)
    }

    fun range(kind: Kind, today: LocalDate = LocalDate.now()): Range = when (kind) {
        Kind.THIS_WEEK -> weekRange(mondayOf(today))
        Kind.LAST_WEEK -> weekRange(mondayOf(today).minusWeeks(1))
        Kind.THIS_MONTH -> monthRange(today.withDayOfMonth(1))
        Kind.LAST_MONTH -> monthRange(today.withDayOfMonth(1).minusMonths(1))
    }
}
