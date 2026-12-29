package com.nextprice.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.nextprice.app.update.Updater
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                Surface(Modifier.fillMaxSize()) {
                    UpdateSection(
                        onCheck = { lifecycleScope.launch { Updater.look() } },
                        onInstall = { lifecycleScope.launch { Updater.installAvailable(applicationContext) } },
                    )
                }
            }
        }
    }
}

/** Vorläufig die einzige Ansicht, bis Preis und Trend dazukommen. */
@Composable
private fun UpdateSection(onCheck: () -> Unit, onInstall: () -> Unit) {
    val status by Updater.status.collectAsState()
    val available by Updater.available.collectAsState()
    val installing by Updater.installing.collectAsState()
    LaunchedEffect(Unit) { Updater.look() }
    Column(Modifier.safeDrawingPadding().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("App-Update", style = MaterialTheme.typography.headlineMedium)
        Text("Installiert: Version ${BuildConfig.VERSION_NAME}")
        Text(status)
        if (available != null) Button(onInstall, enabled = !installing) { Text("Installieren") }
        else Button(onCheck) { Text("Jetzt prüfen") }
    }
}
