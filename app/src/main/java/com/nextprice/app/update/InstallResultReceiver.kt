package com.nextprice.app.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.util.Log
import androidx.core.content.IntentCompat

/** Rückmeldung von Android zur Installation (siehe [Updater.installAvailable]). */
class InstallResultReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirm = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_INTENT, Intent::class.java)
            val shown = confirm != null && runCatching {
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
            Updater.onInstallResult(if (shown) "Bitte die Installation bestätigen" else "Installation nicht möglich")
            return
        }
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE)
        Log.i("InstallResult", "Status $status: $message")
        Updater.onInstallResult(
            when (status) {
                PackageInstaller.STATUS_SUCCESS -> "Installiert"
                PackageInstaller.STATUS_FAILURE_ABORTED -> "Installation abgebrochen"
                PackageInstaller.STATUS_FAILURE_CONFLICT, PackageInstaller.STATUS_FAILURE_INCOMPATIBLE ->
                    "Das Update passt nicht zur installierten App (andere Signatur?)"
                PackageInstaller.STATUS_FAILURE_STORAGE -> "Zu wenig Speicherplatz"
                else -> "Installation fehlgeschlagen"
            }
        )
    }
}
