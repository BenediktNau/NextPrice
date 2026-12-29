package com.nextprice.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime

class PriceHistoryTest {
    private fun cap(day: String, diesel: Int) = PriceCap(
        publishedOn = LocalDate.parse(day).minusDays(1),
        validFrom = OffsetDateTime.parse("${day}T12:00:00+01:00"),
        regular = FuelCents(diesel - 20, diesel - 25, diesel),
        motorway = null,
    )
    private val test = PriceCapCsv.parse(
        "veroeffentlicht_am,gueltig_ab,hoechstpreis_e5,hoechstpreis_e10,hoechstpreis_diesel\n" +
            "2026-12-21,2200-12-22T12:00:00+01:00,1.99,1.99,2.66"
    )
    private val evening = Instant.parse("2027-01-20T18:00:00Z")

    @Test
    fun `echte Preise verdraengen Testdaten und bleiben ueber Speichern erhalten`() {
        val onlyTest = PriceHistory().merge(test)
        assertTrue(onlyTest.isTestData)
        assertEquals("Testwert", onlyTest.headline(Fuel.DIESEL, Road.NORMAL, evening)?.title)

        val real = onlyTest.merge(listOf(cap("2027-01-21", 227), cap("2027-01-20", 229)))
        assertEquals(listOf(229, 227), real.caps.map { it.regular.diesel })
        assertEquals(real.caps, real.merge(test).caps)
        assertEquals(real.caps, PriceCapCsv.parse(PriceCapCsv.write(real.caps)))
    }

    @Test
    fun `zeigt abends den Preis fuer morgen mit Abstand`() {
        val h = PriceHistory(listOf(cap("2027-01-20", 229), cap("2027-01-21", 227)))
        val line = h.headline(Fuel.DIESEL, Road.NORMAL, evening)!!
        assertEquals("Höchstpreis morgen", line.title)
        assertEquals("Donnerstag, 21. Januar, ab 12 Uhr", line.subtitle)
        assertEquals("2 Cent günstiger", line.changeText)
        assertEquals("Jetzt 2,29 €", line.reference)
        assertEquals("ab Do, 21. Januar", line.shortDate)
        assertNull(h.headline(Fuel.DIESEL, Road.MOTORWAY, evening))
    }

    @Test
    fun `am Morgen gilt der alte Preis noch bis mittags`() {
        val h = PriceHistory(listOf(cap("2027-01-20", 229), cap("2027-01-21", 227)))
        assertEquals("Höchstpreis heute", h.headline(Fuel.DIESEL, Road.NORMAL, Instant.parse("2027-01-21T08:00:00Z"))?.title)
        val noon = h.headline(Fuel.DIESEL, Road.NORMAL, Instant.parse("2027-01-21T11:00:00Z"))!!
        assertEquals("Aktueller Höchstpreis", noon.title)
        assertEquals("Davor 2,29 €", noon.reference)
    }
}
