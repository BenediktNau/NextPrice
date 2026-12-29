package com.nextprice.app.data

import java.time.Instant

/** Alle bekannten Höchstpreise, älteste zuerst. Testdaten stehen nur drin, solange es keine echten gibt. */
data class PriceHistory(val caps: List<PriceCap> = emptyList()) {

    val isTestData: Boolean get() = caps.isNotEmpty() && caps.all { it.isTestData }

    /** Gilt zum Zeitpunkt [now]. */
    fun current(now: Instant): PriceCap? = caps.lastOrNull { !it.validFrom.toInstant().isAfter(now) }

    /** Schon veröffentlicht, gilt aber erst später. */
    fun next(now: Instant): PriceCap? = caps.firstOrNull { it.validFrom.toInstant().isAfter(now) }

    /** Galt unmittelbar vor [cap]. */
    fun before(cap: PriceCap): PriceCap? = caps.lastOrNull { it.validFrom.toInstant() < cap.validFrom.toInstant() }

    /** Nimmt neue Veröffentlichungen auf; bei gleichem Gültigkeitsbeginn gewinnt die neue. */
    fun merge(fresh: List<PriceCap>): PriceHistory {
        val all = (caps + fresh).associateBy { it.validFrom.toInstant() }.toSortedMap().values.toList()
        return PriceHistory(all.filterNot { it.isTestData }.ifEmpty { all })
    }
}
