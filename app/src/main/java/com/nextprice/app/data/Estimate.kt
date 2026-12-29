package com.nextprice.app.data

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class EstimatedDay(val date: LocalDate, val cents: Int, val low: Int, val high: Int)

/**
 * Schreibt die letzten Änderungen gedämpft fort: Neuere zählen mehr, und mit jedem Tag lässt der Trend
 * nach. Die Spanne kommt daraus, wie weit dieselbe Rechnung bisher danebenlag.
 */
object Estimate {
    const val MIN_VALUES = 5
    private const val WINDOW = 5
    private const val DAMPING = 0.7

    /** [cents] sind die bisherigen Werte in Reihenfolge, der letzte gilt ab [lastDate]. */
    fun next(cents: List<Int>, lastDate: LocalDate, days: Int = 3): List<EstimatedDay> {
        if (cents.size < MIN_VALUES) return emptyList()
        val misses = (3 until cents.size).map { i -> abs(cents[i] - (cents[i - 1] + DAMPING * slope(cents.take(i)))) }
        val error = max(1.0, misses.average())
        val slope = slope(cents)
        var value = cents.last().toDouble()
        var step = slope
        var date = lastDate
        return (1..days).map { n ->
            step *= DAMPING
            value += step
            date = nextWorkday(date)
            val mid = value.roundToInt()
            val spread = ceil(error * sqrt(n.toDouble())).toInt()
            EstimatedDay(date, mid, mid - spread, mid + spread)
        }
    }

    private fun slope(cents: List<Int>): Double {
        val changes = cents.zipWithNext { a, b -> b - a }.takeLast(WINDOW)
        val weights = changes.indices.map { it + 1 }
        return changes.zip(weights) { change, weight -> change * weight }.sum().toDouble() / weights.sum()
    }

    /** Neue Höchstpreise gibt es nur an Werktagen; Feiertage kennt die Schätzung nicht. */
    private fun nextWorkday(date: LocalDate): LocalDate =
        generateSequence(date.plusDays(1)) { it.plusDays(1) }
            .first { it.dayOfWeek != DayOfWeek.SATURDAY && it.dayOfWeek != DayOfWeek.SUNDAY }
}
