package com.nextprice.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private fun icon(name: String, path: String) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
    addPathNodes(path), stroke = SolidColor(Color.Black), strokeLineWidth = 2f,
    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
).build()

object Icons {
    val Drop = icon("Preis", "M12 3c4 5 6 7.6 6 11a6 6 0 0 1-12 0c0-3.4 2-6 6-11z")
    val Trend = icon("Trend", "M3 7l6 6 4-4 8 8M21 11v6h-6")
    val More = icon("Mehr", "M4 7h9M19 7h1M16 4.5v5M4 17h1M11 17h9M8 14.5v5")
    val Down = icon("Günstiger", "M12 4v16M5 13l7 7 7-7")
    val Up = icon("Teurer", "M12 20V4M5 11l7-7 7 7")
}

/** Weiche Bubble oben rechts, eine schwächere unten links. */
fun Modifier.bubbles(p: Palette) = drawBehind {
    drawRect(p.background)
    fun bubble(center: Offset, radius: Float, strength: Float) = drawCircle(
        Brush.radialGradient(
            0f to p.bubble.copy(alpha = strength), 0.45f to p.bubble.copy(alpha = strength * 0.72f),
            0.75f to p.bubble.copy(alpha = strength * 0.2f), 1f to p.bubble.copy(alpha = 0f),
            center = center, radius = radius,
        ),
        radius, center,
    )
    bubble(Offset(size.width * 0.8f, size.width * 0.24f), size.width * 0.86f, 0.85f)
    bubble(Offset(size.width * 0.08f, size.height * 0.95f), size.width * 0.66f, 0.45f)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    padding: PaddingValues = PaddingValues(20.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(p.glass).border(1.dp, p.edge, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(padding),
        content = content,
    )
}

@Composable
fun Title(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, color = LocalPalette.current.ink, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold)

@Composable
fun Label(
    text: String,
    modifier: Modifier = Modifier,
    size: TextUnit = 15.sp,
    weight: FontWeight = FontWeight.Normal,
    color: Color = LocalPalette.current.ink,
) = Text(text, modifier, color = color, fontSize = size, lineHeight = size * 1.35f, fontWeight = weight)

/** Kraftstoffwahl über die ganze Breite. */
@Composable
fun <T> Segments(options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(p.glass).border(1.dp, p.edge, CircleShape)
            .padding(4.dp).height(IntrinsicSize.Min).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEach { Choice(label(it), it == selected, Modifier.weight(1f).fillMaxHeight()) { onPick(it) } }
    }
}

/** Kleine Auswahl nebeneinander, etwa Normal und Autobahn. */
@Composable
fun <T> Chips(options: List<T>, selected: T, label: (T) -> String, onPick: (T) -> Unit) {
    val edge = LocalPalette.current.edge
    Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach {
            Choice(label(it), it == selected, Modifier.border(1.dp, edge, CircleShape), 18) { onPick(it) }
        }
    }
}

@Composable
private fun Choice(text: String, on: Boolean, modifier: Modifier, inset: Int = 4, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        modifier.clip(CircleShape).background(if (on) p.pick else Color.Transparent)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = inset.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (on) p.onPick else p.ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, maxLines = 2)
    }
}
