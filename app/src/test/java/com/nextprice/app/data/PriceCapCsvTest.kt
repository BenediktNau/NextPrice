package com.nextprice.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.OffsetDateTime

class PriceCapCsvTest {
    private val header = "\uFEFFveroeffentlicht_am,gueltig_ab,hoechstpreis_e5,hoechstpreis_e10,hoechstpreis_diesel," +
        "hoechstpreis_bat_e5,hoechstpreis_bat_e10,hoechstpreis_bat_diesel\n"

    @Test
    fun `liest die Testdaten der Mobilithek`() {
        val cap = PriceCapCsv.parse(header + "2026-12-21,2200-12-22T12:00:00+01:00,1.99,1.99,2.66,2.99,2.99,2.99\r\n").single()
        assertEquals(LocalDate.of(2026, 12, 21), cap.publishedOn)
        assertEquals(FuelCents(199, 199, 266), cap.regular)
        assertEquals(FuelCents(299, 299, 299), cap.motorway)
        assertTrue(cap.isTestData)
    }

    @Test
    fun `sortiert mehrere Zeilen und laesst kaputte weg`() {
        val caps = PriceCapCsv.parse(
            header + "2027-01-06,2027-01-07T12:00:00+01:00,2.08,2.02,2.27,2.43,2.37,2.62\n" +
                "2027-01-07,kaputt,2.08,2.02,2.27,2.43,2.37,2.62\n" +
                "2027-01-05,2027-01-06T12:00:00+01:00,2.1,2.04,2.29,2.45,2.39,2.64\n"
        )
        assertEquals(listOf(210, 208), caps.map { it.regular.e5 })
        assertEquals(OffsetDateTime.parse("2027-01-06T12:00:00+01:00"), caps.first().validFrom)
        assertFalse(caps.any { it.isTestData })
    }

    @Test
    fun `ohne Autobahnpreise bleibt der normale Preis`() {
        val cap = PriceCapCsv.parse(
            "veroeffentlicht_am,gueltig_ab,hoechstpreis_e5,hoechstpreis_e10,hoechstpreis_diesel\n" +
                "2027-01-05,2027-01-06T12:00:00+01:00,2.10,2.04,2.29\n"
        ).single()
        assertEquals(FuelCents(210, 204, 229), cap.regular)
        assertNull(cap.motorway)
    }

    @Test
    fun `fremdes Format ergibt keine Preise`() {
        assertTrue(PriceCapCsv.parse("").isEmpty())
        assertTrue(PriceCapCsv.parse("<html></html>\nFehler").isEmpty())
    }
}
