package com.nextprice.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.nextprice.app.data.Settings
import com.nextprice.app.ui.Actions
import com.nextprice.app.ui.AppRoot
import com.nextprice.app.ui.NextPriceTheme
import com.nextprice.app.ui.UiState
import com.nextprice.app.ui.UpdateInfo
import com.nextprice.app.update.Updater
import com.nextprice.app.widget.PriceWidget
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant

class MainActivity : ComponentActivity() {
    private var now by mutableStateOf(Instant.now())

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        change { it.copy(notifyDrop = granted) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null && app.settings.state.value.autoUpdate) checkUpdate()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                refresh()
                // Damit „morgen" und „heute" auch bei offener App stimmen.
                while (true) {
                    now = Instant.now()
                    delay(60_000)
                }
            }
        }
        val actions = Actions(
            settings = ::change,
            notifyDrop = { on ->
                if (on && Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                else change { it.copy(notifyDrop = on) }
            },
            refresh = ::refresh,
            checkUpdate = ::checkUpdate,
            installUpdate = { lifecycleScope.launch { Updater.installAvailable(applicationContext) } },
        )
        setContent {
            val prices by app.prices.state.collectAsState()
            val settings by app.settings.state.collectAsState()
            val status by Updater.status.collectAsState()
            val available by Updater.available.collectAsState()
            val installing by Updater.installing.collectAsState()
            val update = UpdateInfo(BuildConfig.VERSION_NAME, status, available != null, installing)
            val state = remember(prices, settings, update, now) { UiState(prices, settings, update, now) }
            NextPriceTheme { AppRoot(state, actions) }
        }
    }

    private fun refresh() {
        lifecycleScope.launch { if (app.prices.refresh()) PriceWidget.updateAll(app) }
    }

    private fun checkUpdate() {
        lifecycleScope.launch { Updater.look() }
    }

    private fun change(edit: (Settings) -> Settings) {
        app.settings.update(edit)
        PriceWidget.updateAll(app)
    }
}
