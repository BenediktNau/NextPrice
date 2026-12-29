package com.nextprice.app.data

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

val BERLIN: ZoneId = ZoneId.of("Europe/Berlin")

private val longDay = DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMANY)
private val shortDay = DateTimeFormatter.ofPattern("EEE, d. MMMM", Locale.GERMANY)

fun LocalDate.long(): String = longDay.format(this)
fun LocalDate.short(): String = shortDay.format(this).replace(".,", ",")
fun PriceCap.date(): LocalDate = validFrom.atZoneSameInstant(BERLIN).toLocalDate()

private fun PriceCap.time(): String {
    val t = validFrom.atZoneSameInstant(BERLIN)
    return if (t.minute == 0) "${t.hour} Uhr" else "%d:%02d Uhr".format(t.hour, t.minute)
}

fun euro(cents: Int): String = "%d,%02d".format(cents / 100, cents % 100)

/** Was Preisansicht, Widgets und Benachrichtigung über den neuesten Höchstpreis sagen. */
data class Headline(
    val title: String,
    val subtitle: String,
    /** Kurzform ohne „heute" und „morgen", damit ein Widget über Nacht nicht falsch wird. */
    val shortDate: String,
    val cents: Int,
    /** Preis davor und Abstand dazu, falls bekannt. */
    val reference: String?,
    val change: Int?,
) {
    val changeText: String?
        get() = change?.let {
            when {
                it < 0 -> "${abs(it)} Cent günstiger"
                it > 0 -> "$it Cent teurer"
                else -> "Unverändert"
            }
        }
}

fun PriceHistory.headline(fuel: Fuel, road: Road, now: Instant): Headline? {
    val next = next(now)
    val cap = next ?: current(now) ?: return null
    val cents = cap.cents(fuel, road) ?: return null
    if (isTestData) {
        return Headline("Testwert", "Echte Höchstpreise kommen erst im Januar 2027", "Testwert", cents, null, null)
    }
    val today = now.atZone(BERLIN).toLocalDate()
    val before = before(cap)?.cents(fuel, road)
    return Headline(
        title = when {
            next == null -> "Aktueller Höchstpreis"
            cap.date() == today -> "Höchstpreis heute"
            cap.date() == today.plusDays(1) -> "Höchstpreis morgen"
            else -> "Nächster Höchstpreis"
        },
        subtitle = if (next == null) "Gilt seit ${cap.date().long()}" else "${cap.date().long()}, ab ${cap.time()}",
        shortDate = "${if (next == null) "seit" else "ab"} ${cap.date().short()}",
        cents = cents,
        reference = before?.let { "${if (next == null) "Davor" else "Jetzt"} ${euro(it)} €" },
        change = before?.let { cents - it },
    )
}
