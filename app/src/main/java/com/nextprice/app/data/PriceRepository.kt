package com.nextprice.app.data

import android.content.Context
import android.util.AtomicFile
import androidx.core.util.writeText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

data class PriceState(val history: PriceHistory = PriceHistory(), val loading: Boolean = false, val error: String? = null)

/** Hält den Verlauf und speichert ihn auf dem Handy, weil die Mobilithek nur den neuesten Stand liefert. */
class PriceRepository(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "hoechstpreise.csv"))
    private val mutex = Mutex()
    private val _state = MutableStateFlow(PriceState(load()))
    val state: StateFlow<PriceState> = _state.asStateFlow()

    /** Holt den neuesten Stand; true, wenn das geklappt hat. */
    suspend fun refresh(): Boolean = mutex.withLock {
        _state.value = _state.value.copy(loading = true, error = null)
        try {
            val merged = _state.value.history.merge(Mobilithek.fetch())
            withContext(Dispatchers.IO) { file.writeText(PriceCapCsv.write(merged.caps)) }
            _state.value = PriceState(merged)
            true
        } catch (e: IOException) {
            _state.value = _state.value.copy(loading = false, error = "Preise konnten nicht geladen werden")
            false
        } catch (e: CancellationException) {
            _state.value = _state.value.copy(loading = false)
            throw e
        }
    }

    private fun load(): PriceHistory = try {
        PriceHistory().merge(PriceCapCsv.parse(file.readFully().decodeToString()))
    } catch (e: IOException) {
        PriceHistory()
    }
}
