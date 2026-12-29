package com.nextprice.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nextprice.app.data.EstimatedDay
import com.nextprice.app.data.euro
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class DayPrice(val date: LocalDate, val cents: Int)

/** Treppenlinie, weil ein Höchstpreis immer bis zum nächsten gilt. [labels] zeigt Achsen und Daten. */
@Composable
fun PriceChart(
    prices: List<DayPrice>,
    modifier: Modifier = Modifier,
    estimate: List<EstimatedDay> = emptyList(),
    labels: Boolean = false,
) {
    val p = LocalPalette.current
    val measurer = rememberTextMeasurer()
    val small = remember(p) { TextStyle(color = p.muted, fontSize = 12.sp) }
    val description = "Verlauf von ${euro(prices.first().cents)} € bis ${euro(prices.last().cents)} €"
    Canvas(modifier.semantics { contentDescription = description }) {
        val start = prices.first().date
        fun days(d: LocalDate) = ChronoUnit.DAYS.between(start, d).toFloat()
        val end = days(estimate.lastOrNull()?.date ?: prices.last().date).coerceAtLeast(1f)
        val all = prices.map { it.cents } + estimate.flatMap { listOf(it.low, it.high) }
        val low = all.min() - 1
        val high = all.max() + 1

        val dot = 6.dp.toPx()
        val right = if (labels) 44.dp.toPx() else dot
        val bottom = if (labels) 28.dp.toPx() else dot
        fun x(d: LocalDate) = days(d) / end * (size.width - right)
        fun y(c: Int) = dot + (high - c).toFloat() / (high - low) * (size.height - bottom - dot)

        if (labels) {
            listOf(low + 1, (low + high) / 2, high - 1).distinct().forEach { c ->
                drawLine(p.edge, Offset(0f, y(c)), Offset(size.width - right, y(c)), 1.dp.toPx())
                val text = measurer.measure(euro(c), small)
                drawText(text, topLeft = Offset(size.width - text.size.width, y(c) - text.size.height / 2f))
            }
            val first = measurer.measure("${start.dayOfMonth}.${start.monthValue}.", small)
            val last = prices.last().date
            val lastText = measurer.measure("${last.dayOfMonth}.${last.monthValue}.", small.copy(color = p.ink, fontWeight = FontWeight.Bold))
            val lastX = (x(last) - lastText.size.width / 2f).coerceIn(0f, size.width - lastText.size.width)
            if (lastX > first.size.width * 1.3f) drawText(first, topLeft = Offset(0f, size.height - first.size.height))
            drawText(lastText, topLeft = Offset(lastX, size.height - lastText.size.height))
        }

        val tip = Offset(x(prices.last().date), y(prices.last().cents))
        if (estimate.isNotEmpty()) {
            val band = Path().apply {
                moveTo(tip.x, tip.y)
                estimate.forEach { lineTo(x(it.date), y(it.high)) }
                estimate.asReversed().forEach { lineTo(x(it.date), y(it.low)) }
                close()
            }
            drawPath(band, p.warm.copy(alpha = 0.28f))
            val line = Path().apply {
                moveTo(tip.x, tip.y)
                estimate.forEach { lineTo(x(it.date), y(it.cents)) }
            }
            val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 7.dp.toPx()))
            drawPath(line, p.warm, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, pathEffect = dash))
        }
        val steps = Path().apply {
            moveTo(x(start), y(prices.first().cents))
            prices.zipWithNext { a, b ->
                lineTo(x(b.date), y(a.cents))
                lineTo(x(b.date), y(b.cents))
            }
        }
        drawPath(steps, p.ink, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawCircle(p.background, dot + 3.dp.toPx(), tip)
        drawCircle(p.warm, dot, tip)
    }
}
