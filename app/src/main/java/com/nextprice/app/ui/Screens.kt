package com.nextprice.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nextprice.app.data.Estimate
import com.nextprice.app.data.Fuel
import com.nextprice.app.data.PriceState
import com.nextprice.app.data.Road
import com.nextprice.app.data.Settings
import com.nextprice.app.data.date
import com.nextprice.app.data.euro
import com.nextprice.app.data.headline
import com.nextprice.app.data.short
import java.time.Instant

data class UpdateInfo(val version: String, val status: String, val available: Boolean, val installing: Boolean)

/** Alles, was die Ansichten zeigen; so lassen sie sich ohne Android-Umgebung darstellen und testen. */
data class UiState(val prices: PriceState, val settings: Settings, val update: UpdateInfo, val now: Instant) {
    val hasMotorway = prices.history.caps.lastOrNull()?.motorway != null
    val road = if (hasMotorway) settings.road else Road.NORMAL
    val headline = prices.history.headline(settings.fuel, road, now)
    /** Leer, solange es nur Testdaten gibt. */
    val days = prices.history.caps.filterNot { it.isTestData }
        .mapNotNull { cap -> cap.cents(settings.fuel, road)?.let { DayPrice(cap.date(), it) } }
}

class Actions(
    val settings: ((Settings) -> Settings) -> Unit = {},
    val notifyDrop: (Boolean) -> Unit = {},
    val refresh: () -> Unit = {},
    val openTrend: () -> Unit = {},
    val checkUpdate: () -> Unit = {},
    val installUpdate: () -> Unit = {},
)

@Composable
private fun Selection(state: UiState, actions: Actions) {
    Segments(Fuel.entries, state.settings.fuel, { it.label }) { fuel -> actions.settings { it.copy(fuel = fuel) } }
    if (state.hasMotorway) {
        Chips(Road.entries, state.road, { it.label }) { road -> actions.settings { it.copy(road = road) } }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.PriceScreen(state: UiState, actions: Actions) {
    val p = LocalPalette.current
    Selection(state, actions)
    val line = state.headline
    if (line == null) {
        Spacer(Modifier.height(24.dp))
        Title(if (state.prices.loading) "Preise werden geladen" else "Noch keine Preise")
        if (!state.prices.loading) {
            Label(state.prices.error ?: "Für diese Auswahl gibt es keinen Höchstpreis.")
            Button(actions.refresh, Modifier.heightIn(min = 48.dp)) { Text("Erneut versuchen") }
        }
        return
    }
    Column(Modifier.padding(start = 4.dp, end = 4.dp, top = 20.dp, bottom = 16.dp)) {
        val suffix = if (state.road == Road.MOTORWAY) ", Autobahn" else ""
        Label(line.title + suffix, size = 20.sp, weight = FontWeight.SemiBold)
        Label(line.subtitle)
        Row(Modifier.padding(top = 6.dp)) {
            Text(
                euro(line.cents), color = p.ink, fontSize = 116.sp, lineHeight = 116.sp, letterSpacing = (-5).sp,
                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false,
            )
            Label("€", Modifier.padding(start = 10.dp, top = 16.dp), size = 26.sp, weight = FontWeight.SemiBold)
        }
        val change = line.changeText
        if (change != null) FlowRow(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                Modifier.clip(CircleShape).background(p.pick).heightIn(min = 36.dp).padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                if (line.change != 0) {
                    Icon(if (line.change!! < 0) Icons.Down else Icons.Up, null, Modifier.size(16.dp), tint = p.onPick)
                }
                Label(change, weight = FontWeight.SemiBold, color = p.onPick)
            }
            line.reference?.let { Label(it, Modifier.align(Alignment.CenterVertically)) }
        }
    }
    state.prices.error?.let { Label("$it. Du siehst den letzten Stand.", Modifier.padding(horizontal = 4.dp), 14.sp) }
    val week = state.days.takeLast(7)
    if (week.size >= 2) {
        GlassCard(onClick = actions.openTrend) {
            FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                Label("Letzte Preise", weight = FontWeight.SemiBold)
                Label("Trend ansehen", color = p.muted)
            }
            PriceChart(week, Modifier.padding(top = 14.dp).fillMaxWidth().height(140.dp))
        }
    }
    Label("Tankstellen dürfen günstiger sein.", Modifier.padding(horizontal = 4.dp), 13.sp)
}

private enum class Range(val label: String) { WEEK("7 Tage"), ALL("Seit Start") }

@Composable
fun ColumnScope.TrendScreen(state: UiState, actions: Actions) {
    val p = LocalPalette.current
    val days = state.days
    Selection(state, actions)
    if (days.size < 2) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp)) {
            Title("Der Verlauf wächst noch")
            Label("Die App sammelt ab jetzt jeden Höchstpreis. Ab zwei Preisen siehst du hier den Verlauf, ab ${Estimate.MIN_VALUES} auch eine Schätzung.")
        }
        return
    }
    var range by rememberSaveable { mutableStateOf(Range.ALL) }
    val last = days.last()
    val from = last.date.minusDays(7)
    val shown = if (range == Range.WEEK) days.filter { !it.date.isBefore(from) }.ifEmpty { days } else days
    val estimate = if (state.settings.showEstimate) Estimate.next(days.map { it.cents }, last.date) else emptyList()
    val move = last.cents - days[(days.size - 4).coerceAtLeast(0)].cents
    Column(Modifier.padding(horizontal = 4.dp, vertical = 4.dp), Arrangement.spacedBy(8.dp)) {
        Title("${state.settings.fuel.label} " + if (move < 0) "wird gerade günstiger" else if (move > 0) "wird gerade teurer" else "bleibt stabil")
        Label("Neuester Wert ${euro(last.cents)} €. Höchster bisher: ${euro(days.maxOf { it.cents })} €.")
    }
    GlassCard(padding = PaddingValues(16.dp)) {
        PriceChart(shown, Modifier.fillMaxWidth().height(226.dp), estimate, labels = true)
        Spacer(Modifier.height(14.dp))
        Chips(Range.entries, range, { it.label }) { range = it }
    }
    if (estimate.isNotEmpty()) {
        GlassCard(padding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)) {
            Label("So könnte es weitergehen", Modifier.padding(bottom = 6.dp), 18.sp, FontWeight.SemiBold)
            estimate.forEach { day ->
                HorizontalDivider(color = p.edge)
                Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
                    Label(day.date.short(), Modifier.weight(1f))
                    Label("${euro(day.low)} bis ${euro(day.high)}", Modifier.padding(end = 12.dp), 14.sp, color = p.muted)
                    Label("${euro(day.cents)} €", size = 20.sp, weight = FontWeight.SemiBold)
                }
            }
        }
        Label("Eigene Schätzung aus den bisherigen Höchstpreisen, keine amtliche Angabe.", Modifier.padding(horizontal = 4.dp), 13.sp)
    } else if (state.settings.showEstimate) {
        Label("Eine Schätzung gibt es ab ${Estimate.MIN_VALUES} Höchstpreisen.", Modifier.padding(horizontal = 4.dp), 13.sp)
    }
}

@Composable
fun ColumnScope.MoreScreen(state: UiState, actions: Actions) {
    val p = LocalPalette.current
    val s = state.settings
    val u = state.update
    Title("Einstellungen", Modifier.padding(horizontal = 4.dp, vertical = 8.dp))
    GlassCard {
        Label("App-Update", size = 18.sp, weight = FontWeight.SemiBold)
        Label("Installiert: Version ${u.version}", Modifier.padding(top = 4.dp), color = p.muted)
        Label(u.status, color = p.muted)
        Button(
            if (u.available) actions.installUpdate else actions.checkUpdate,
            Modifier.padding(top = 14.dp).heightIn(min = 48.dp), enabled = !u.installing,
        ) { Text(if (u.available) "Installieren" else "Jetzt prüfen", fontWeight = FontWeight.SemiBold) }
    }
    GlassCard(padding = PaddingValues(horizontal = 20.dp, vertical = 8.dp)) {
        SwitchRow("Bei Preissenkung melden", "Für die gewählte Sorte", s.notifyDrop, actions.notifyDrop)
        SwitchRow("Schätzung anzeigen", "Gepunktete Linie im Trend", s.showEstimate) { on -> actions.settings { it.copy(showEstimate = on) } }
        SwitchRow("Automatisch nach Updates suchen", "Beim Öffnen der App", s.autoUpdate) { on -> actions.settings { it.copy(autoUpdate = on) } }
    }
    Label(
        "Preisdaten: Markttransparenzstelle für Kraftstoffe über die Mobilithek. Der Abruf läuft direkt vom Handy, ohne eigenen Server.",
        Modifier.padding(horizontal = 4.dp), 14.sp,
    )
}

@Composable
private fun SwitchRow(title: String, subtitle: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().toggleable(on, role = Role.Switch, onValueChange = onChange).heightIn(min = 72.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Label(title, size = 16.sp, weight = FontWeight.SemiBold)
            Label(subtitle, size = 14.sp, color = p.muted)
        }
        Box { Switch(on, null, colors = SwitchDefaults.colors(uncheckedTrackColor = p.glass, uncheckedBorderColor = p.muted, uncheckedThumbColor = p.muted)) }
    }
}
