package com.nextprice.app.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import com.nextprice.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Holt neue Builds aus den GitHub-Releases: [look] sucht, [installAvailable] lädt und installiert über
 * Android. Android lehnt dabei jede APK ab, die nicht mit demselben Schlüssel signiert ist.
 * Der Token wird nur gebraucht, wenn das Repo privat ist.
 */
object Updater {
    private const val TAG = "Updater"

    private val mutex = Mutex()
    private val _status = MutableStateFlow("Noch nicht geprüft")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _available = MutableStateFlow<ReleaseInfo?>(null)
    /** Neuerer Build, der auf [installAvailable] wartet. */
    val available: StateFlow<ReleaseInfo?> = _available.asStateFlow()

    private val _installing = MutableStateFlow(false)
    val installing: StateFlow<Boolean> = _installing.asStateFlow()

    /** Sucht nur nach einem neueren Build und legt ihn in [available] ab. */
    suspend fun look(token: String = "") {
        if (_installing.value) return
        mutex.withLock {
            if (_available.value == null) _status.value = "Suche nach Updates …"
            try {
                val release = withContext(Dispatchers.IO) { newerRelease(token) }
                _available.value = release
                _status.value = if (release == null) "Aktuell" else "Build ${release.versionCode} ist verfügbar"
            } catch (e: java.io.IOException) {
                Log.w(TAG, "Update-Prüfung fehlgeschlagen", e)
                _status.value = "Prüfung fehlgeschlagen: ${e.message}"
            }
        }
    }

    /** Lädt [available] und übergibt es an Android. Das Ergebnis meldet [InstallResultReceiver]. */
    suspend fun installAvailable(context: Context, token: String = "") {
        val release = _available.value ?: return
        if (!_installing.compareAndSet(expect = false, update = true)) return
        val problem = mutex.withLock {
            try {
                withContext(Dispatchers.IO) {
                    val apk = File(context.cacheDir, "update.apk")
                    download(context, token, release, apk) ?: run {
                        _status.value = "Installiere Build ${release.versionCode} …"
                        commitSession(context, apk)
                        null
                    }
                }
            } catch (e: java.io.IOException) {
                Log.w(TAG, "Update fehlgeschlagen", e)
                "Update fehlgeschlagen: ${e.message}"
            }
        }
        if (problem != null) onInstallResult(problem)
    }

    fun onInstallResult(text: String) {
        _status.value = text
        _installing.value = false
    }

    private fun commitSession(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        params.setAppPackageName(context.packageName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        try {
            installer.openSession(id).use { session ->
                session.openWrite("nextprice.apk", 0, apk.length()).use { out ->
                    apk.inputStream().use { it.copyTo(out) }
                    session.fsync(out)
                }
                // Android trägt das Ergebnis in den Intent ein, deshalb muss er veränderbar sein.
                val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
                val result = PendingIntent.getBroadcast(
                    context, id, Intent(context, InstallResultReceiver::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or mutable
                )
                session.commit(result.intentSender)
            }
        } catch (e: java.io.IOException) {
            runCatching { installer.abandonSession(id) }
            throw e
        }
    }

    /** Das neueste Release, sofern es neuer als die laufende App ist. */
    private fun newerRelease(token: String): ReleaseInfo? {
        val api = "https://api.github.com/repos/${BuildConfig.UPDATE_REPO}/releases/latest"
        return UpdateLogic.parseRelease(
            open(api, token, "application/vnd.github+json").use { it.readBytes().decodeToString() }
        )?.takeIf { it.versionCode > BuildConfig.VERSION_CODE }
    }

    /** Lädt die APK nach [apk]; liefert den Grund, falls sie nicht installiert werden darf. */
    private fun download(context: Context, token: String, release: ReleaseInfo, apk: File): String? {
        _status.value = "Lade Build ${release.versionCode} …"
        open(release.assetUrl, token, "application/octet-stream").use { input ->
            apk.outputStream().use { input.copyTo(it) }
        }
        return verify(context, apk, release)
    }

    private fun verify(context: Context, apk: File, release: ReleaseInfo): String? {
        val info = context.packageManager.getPackageArchiveInfo(apk.path, 0)
        return when {
            release.sha256 != null && !release.sha256.equals(sha256(apk), ignoreCase = true) ->
                "Download beschädigt (Prüfsumme)"
            info == null || info.packageName != context.packageName -> "Download ist keine NextPrice-APK"
            PackageInfoCompat.getLongVersionCode(info) <= BuildConfig.VERSION_CODE -> "APK ist nicht neuer"
            else -> null
        }
    }

    /** Folgt Weiterleitungen selbst: Der Token geht nur an api.github.com, nicht an den Datei-Server. */
    private fun open(url: String, token: String, accept: String): InputStream {
        var target = URL(url)
        repeat(5) {
            val conn = target.openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout = 30_000
            conn.instanceFollowRedirects = false
            conn.setRequestProperty("Accept", accept)
            if (token.isNotBlank() && target.protocol == "https" && target.host == "api.github.com") {
                conn.setRequestProperty("Authorization", "Bearer $token")
            }
            when (val code = conn.responseCode) {
                in 200..299 -> return conn.inputStream
                301, 302, 303, 307, 308 -> {
                    target = URL(target, conn.getHeaderField("Location"))
                    conn.disconnect()
                }
                401, 403 -> throw java.io.IOException("GitHub lehnt die Anfrage ab ($code)")
                404 -> throw java.io.IOException("Kein Release gefunden")
                else -> throw java.io.IOException("HTTP $code")
            }
        }
        throw java.io.IOException("Zu viele Weiterleitungen")
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
