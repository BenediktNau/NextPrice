package com.nextprice.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class EstimateTest {
    private val thursday = LocalDate.of(2027, 1, 21)

    @Test
    fun `braucht erst genug Werte`() = assertTrue(Estimate.next(listOf(230, 229, 228, 227), thursday).isEmpty())

    @Test
    fun `gleiche Preise bleiben gleich, das Wochenende faellt aus`() {
        val days = Estimate.next(List(6) { 220 }, thursday)
        assertEquals(listOf(220, 220, 220), days.map { it.cents })
        assertEquals(listOf(22, 25, 26), days.map { it.date.dayOfMonth })
        assertEquals(219..221, days[0].low..days[0].high)
    }

    @Test
    fun `fallender Trend laeuft gedaempft weiter und wird unsicherer`() {
        val days = Estimate.next(listOf(240, 238, 236, 234, 232, 230), thursday)
        assertEquals(listOf(229, 228, 227), days.map { it.cents })
        assertTrue(days.zipWithNext().all { (a, b) -> b.high - b.low >= a.high - a.low })
    }
}
