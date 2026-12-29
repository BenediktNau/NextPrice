package com.nextprice.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Offenes Angebot „Spritpreisdeckel": https://mobilithek.info/offers/1070746357198643200 */
object Mobilithek {
    private const val CSV_URL =
        "https://mobilithek.info/mdp-api/mdp-conn-server/v1/publication/1070746357198643200/file/noauth"

    /** Holt die Höchstpreise ohne Anmeldung direkt von der Mobilithek. */
    suspend fun fetch(): List<PriceCap> = withContext(Dispatchers.IO) {
        val conn = URL(CSV_URL).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 10_000
            conn.readTimeout = 20_000
            if (conn.responseCode != 200) throw IOException("Mobilithek antwortet mit HTTP ${conn.responseCode}")
            val csv = conn.inputStream.use { it.readBytes().decodeToString() }
            PriceCapCsv.parse(csv).ifEmpty { throw IOException("Unbekanntes Datenformat der Mobilithek") }
        } finally {
            conn.disconnect()
        }
    }
}
