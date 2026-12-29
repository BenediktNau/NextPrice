package com.nextprice.app.data

import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime

enum class Fuel(val label: String) { DIESEL("Diesel"), E10("Super E10"), E5("Super E5") }

enum class Road(val label: String) { NORMAL("Normal"), MOTORWAY("Autobahn") }

/** Höchstpreise je Liter in Cent. */
data class FuelCents(val e5: Int, val e10: Int, val diesel: Int)

/** Eine Veröffentlichung der Markttransparenzstelle; [motorway] gilt an Autobahntankstellen, falls angegeben. */
data class PriceCap(
    val publishedOn: LocalDate,
    val validFrom: OffsetDateTime,
    val regular: FuelCents,
    val motorway: FuelCents?,
) {
    /** Vor dem Start liefert die Stelle Testdaten, die erst im Jahr 2200 gelten. */
    val isTestData: Boolean
        get() = Duration.between(publishedOn.atStartOfDay(validFrom.offset), validFrom).toDays() > 31

    fun cents(fuel: Fuel, road: Road): Int? {
        val prices = if (road == Road.MOTORWAY) motorway else regular
        return when (fuel) {
            Fuel.DIESEL -> prices?.diesel
            Fuel.E10 -> prices?.e10
            Fuel.E5 -> prices?.e5
        }
    }
}

object PriceCapCsv {
    private const val HEADER = "veroeffentlicht_am,gueltig_ab,hoechstpreis_e5,hoechstpreis_e10,hoechstpreis_diesel," +
        "hoechstpreis_bat_e5,hoechstpreis_bat_e10,hoechstpreis_bat_diesel"

    /** Schreibt dasselbe Format, das [parse] liest; so speichert die App ihren Verlauf. */
    fun write(caps: List<PriceCap>): String = caps.joinToString("\n", prefix = "$HEADER\n") { cap ->
        val prices = listOf(cap.regular, cap.motorway).flatMap { listOf(it?.e5, it?.e10, it?.diesel) }
        (listOf(cap.publishedOn, cap.validFrom) + prices.map { c -> c?.let { BigDecimal(it).movePointLeft(2) } ?: "" })
            .joinToString(",")
    }

    /** Liest die Spalten über ihre Namen; unvollständige Zeilen fallen weg. Älteste Gültigkeit zuerst. */
    fun parse(csv: String): List<PriceCap> {
        val lines = csv.removePrefix("\uFEFF").lines().filter { it.isNotBlank() }
        val header = lines.firstOrNull()?.split(',')?.map { it.trim() } ?: return emptyList()
        return lines.drop(1).mapNotNull { line ->
            val row = header.zip(line.split(',').map { it.trim() }).toMap()
            runCatching {
                PriceCap(
                    publishedOn = LocalDate.parse(row.getValue("veroeffentlicht_am")),
                    validFrom = OffsetDateTime.parse(row.getValue("gueltig_ab")),
                    regular = row.fuels("hoechstpreis"),
                    motorway = runCatching { row.fuels("hoechstpreis_bat") }.getOrNull(),
                )
            }.getOrNull()
        }.sortedBy { it.validFrom.toInstant() }
    }

    private fun Map<String, String>.fuels(prefix: String) = FuelCents(
        e5 = cents("${prefix}_e5"), e10 = cents("${prefix}_e10"), diesel = cents("${prefix}_diesel")
    )

    private fun Map<String, String>.cents(column: String) =
        BigDecimal(getValue(column)).movePointRight(2).intValueExact()
}
