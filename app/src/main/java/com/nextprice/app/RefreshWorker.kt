package com.nextprice.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.nextprice.app.data.euro
import com.nextprice.app.data.headline
import com.nextprice.app.widget.PriceWidget
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Holt neue Höchstpreise im Hintergrund, damit Widgets stimmen und im Verlauf kein Tag fehlt. */
class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext.app
        val before = app.prices.state.value.history.caps.lastOrNull()?.validFrom
        if (!app.prices.refresh()) return Result.retry()
        PriceWidget.updateAll(app)
        val latest = app.prices.state.value.history.caps.lastOrNull()?.validFrom
        if (app.settings.state.value.notifyDrop && latest != before) notifyDrop(app)
        return Result.success()
    }

    private fun notifyDrop(app: NextPriceApp) {
        val s = app.settings.state.value
        val line = app.prices.state.value.history.headline(s.fuel, s.road, Instant.now()) ?: return
        if ((line.change ?: 0) >= 0) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        app.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, "Preissenkungen", NotificationManager.IMPORTANCE_DEFAULT)
        )
        val open = PendingIntent.getActivity(
            app, 0, Intent(app, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        NotificationManagerCompat.from(app).notify(
            1,
            NotificationCompat.Builder(app, CHANNEL)
                .setSmallIcon(R.drawable.ic_drop)
                .setContentTitle("${s.fuel.label}: ${line.changeText}")
                .setContentText("Höchstpreis ${euro(line.cents)} €, ${line.shortDate}")
                .setContentIntent(open)
                .setAutoCancel(true)
                .build()
        )
    }

    companion object {
        private const val CHANNEL = "preissenkung"

        fun schedule(context: Context) {
            val work = PeriodicWorkRequestBuilder<RefreshWorker>(2, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork("preise", ExistingPeriodicWorkPolicy.KEEP, work)
        }
    }
}
