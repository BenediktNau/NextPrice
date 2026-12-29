package com.nextprice.app.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class Tab(val label: String, val icon: ImageVector) {
    PRICE("Preis", Icons.Drop), TREND("Trend", Icons.Trend), MORE("Mehr", Icons.More)
}

@Composable
fun AppRoot(state: UiState, actions: Actions, pager: PagerState = rememberPagerState { 3 }) {
    val haze = remember { HazeState() }
    val scope = rememberCoroutineScope()
    fun go(tab: Tab) { scope.launch { pager.animateScrollToPage(tab.ordinal) } }
    val withTrend = Actions(
        actions.settings, actions.notifyDrop, actions.refresh, { go(Tab.TREND) }, actions.checkUpdate, actions.installUpdate,
    )
    Box(Modifier.fillMaxSize()) {
        HorizontalPager(pager, Modifier.fillMaxSize().hazeSource(haze).bubbles(LocalPalette.current), beyondViewportPageCount = 1) { page ->
            Box(Modifier.fillMaxSize(), Alignment.TopCenter) {
                Column(
                    Modifier.widthIn(max = 560.dp).fillMaxSize().verticalScroll(rememberScrollState())
                        .statusBarsPadding().padding(horizontal = 20.dp).padding(top = 16.dp),
                    Arrangement.spacedBy(16.dp),
                ) {
                    when (Tab.entries[page]) {
                        Tab.PRICE -> PriceScreen(state, withTrend)
                        Tab.TREND -> TrendScreen(state, withTrend)
                        Tab.MORE -> MoreScreen(state, withTrend)
                    }
                    Spacer(Modifier.navigationBarsPadding().height(104.dp))
                }
            }
        }
        NavBar(
            pager, haze, ::go,
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 16.dp),
        )
    }
}

/** Die helle Markierung folgt dem Finger, weil sie direkt an der Position des Pagers hängt. */
@Composable
private fun NavBar(pager: PagerState, haze: HazeState, go: (Tab) -> Unit, modifier: Modifier) {
    val p = LocalPalette.current
    // Echte Unschärfe gibt es ab Android 12, davor bleibt die Leiste fast deckend.
    val tint = p.nav.copy(alpha = if (Build.VERSION.SDK_INT >= 31) 0.72f else 0.96f)
    BoxWithConstraints(
        modifier.widthIn(max = 520.dp).fillMaxWidth().height(72.dp).clip(CircleShape)
            .hazeEffect(haze, HazeStyle(backgroundColor = p.background, tint = HazeTint(tint), blurRadius = 28.dp))
            .border(1.dp, p.edge, CircleShape).padding(6.dp)
    ) {
        val full = maxWidth
        val slot = full / Tab.entries.size
        fun position(slotPx: Float) = ((pager.currentPage + pager.currentPageOffsetFraction) * slotPx).roundToInt()
        Row(Modifier.fillMaxSize().selectableGroup()) {
            Tab.entries.forEach { tab ->
                TabLabel(
                    tab, p.ink, slot,
                    Modifier.clip(CircleShape).selectable(
                        pager.targetPage == tab.ordinal, remember { MutableInteractionSource() }, null, role = Role.Tab,
                    ) { go(tab) },
                )
            }
        }
        // Zweite Beschriftung in Kontrastfarbe: sichtbar nur, wo gerade die Markierung liegt.
        Box(
            Modifier.offset { IntOffset(position(slot.toPx()), 0) }.size(slot, maxHeight).clip(CircleShape)
                .background(p.pick).clearAndSetSemantics {}
        ) {
            Row(
                Modifier.wrapContentWidth(Alignment.Start, unbounded = true).requiredWidth(full)
                    .offset { IntOffset(-position(slot.toPx()), 0) }.fillMaxHeight()
            ) { Tab.entries.forEach { TabLabel(it, p.onPick, slot) } }
        }
    }
}

@Composable
private fun TabLabel(tab: Tab, color: Color, width: Dp, modifier: Modifier = Modifier) = Column(
    modifier.requiredWidth(width).fillMaxHeight(), Arrangement.Center, Alignment.CenterHorizontally,
) {
    Icon(tab.icon, null, Modifier.size(22.dp), tint = color)
    Text(tab.label, color = color, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
}
