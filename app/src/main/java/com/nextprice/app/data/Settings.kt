package com.nextprice.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Settings(
    val fuel: Fuel = Fuel.DIESEL,
    val road: Road = Road.NORMAL,
    val notifyDrop: Boolean = false,
    val showEstimate: Boolean = true,
    val autoUpdate: Boolean = true,
)

class SettingsStore(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(
        Settings(
            fuel = Fuel.entries.find { it.name == prefs.getString("fuel", null) } ?: Fuel.DIESEL,
            road = Road.entries.find { it.name == prefs.getString("road", null) } ?: Road.NORMAL,
            notifyDrop = prefs.getBoolean("notifyDrop", false),
            showEstimate = prefs.getBoolean("showEstimate", true),
            autoUpdate = prefs.getBoolean("autoUpdate", true),
        )
    )
    val state: StateFlow<Settings> = _state.asStateFlow()

    fun update(change: (Settings) -> Settings) {
        val s = change(_state.value)
        _state.value = s
        prefs.edit()
            .putString("fuel", s.fuel.name)
            .putString("road", s.road.name)
            .putBoolean("notifyDrop", s.notifyDrop)
            .putBoolean("showEstimate", s.showEstimate)
            .putBoolean("autoUpdate", s.autoUpdate)
            .apply()
    }
}
