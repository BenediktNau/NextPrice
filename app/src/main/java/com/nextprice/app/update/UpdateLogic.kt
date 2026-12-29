package com.nextprice.app.update

import org.json.JSONObject

/** Ein veröffentlichter Build: Version, Download-Adresse und Prüfsumme der APK. */
data class ReleaseInfo(val versionCode: Int, val assetUrl: String, val sha256: String?)

object UpdateLogic {
    private const val TAG_PREFIX = "build-"

    /** Liest die Antwort von `GET /repos/{repo}/releases/latest`; null, wenn keine passende APK dabei ist. */
    fun parseRelease(json: String): ReleaseInfo? = runCatching {
        val o = JSONObject(json)
        val version = o.getString("tag_name").removePrefix(TAG_PREFIX).toInt()
        val assets = o.getJSONArray("assets")
        val apk = (0 until assets.length()).map { assets.getJSONObject(it) }
            .first { it.getString("name").endsWith(".apk") }
        ReleaseInfo(
            versionCode = version,
            assetUrl = apk.getString("url"),
            sha256 = apk.optString("digest").takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:"),
        )
    }.getOrNull()
}
