package com.nextprice.app

import android.app.Application
import android.content.Context
import com.nextprice.app.data.PriceRepository
import com.nextprice.app.data.SettingsStore

class NextPriceApp : Application() {
    val prices by lazy { PriceRepository(this) }
    val settings by lazy { SettingsStore(this) }

    override fun onCreate() {
        super.onCreate()
        RefreshWorker.schedule(this)
    }
}

val Context.app: NextPriceApp get() = applicationContext as NextPriceApp
