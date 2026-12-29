package com.nextprice.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import android.widget.RemoteViews
import com.nextprice.app.MainActivity
import com.nextprice.app.R
import com.nextprice.app.app
import com.nextprice.app.data.Estimate
import com.nextprice.app.data.EstimatedDay
import com.nextprice.app.data.Fuel
import com.nextprice.app.data.Headline
import com.nextprice.app.data.PriceHistory
import com.nextprice.app.data.Road
import com.nextprice.app.data.Settings
import com.nextprice.app.data.date
import com.nextprice.app.data.euro
import com.nextprice.app.data.headline
import java.time.Instant

/** Widgets zeigen die in der App gewählte Sorte und Straßenart. */
abstract class PriceWidget(private val layout: Int) : AppWidgetProvider() {

    abstract fun RemoteViews.fill(history: PriceHistory, settings: Settings, now: Instant)

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) =
        ids.forEach { manager.updateAppWidget(it, render(context)) }

    fun render(
        context: Context,
        history: PriceHistory = context.app.prices.state.value.history,
        settings: Settings = context.app.settings.state.value,
        now: Instant = Instant.now(),
    ) = RemoteViews(context.packageName, layout).apply {
        val hasMotorway = history.caps.lastOrNull()?.motorway != null
        fill(history, if (hasMotorway) settings else settings.copy(road = Road.NORMAL), now)
        setOnClickPendingIntent(
            R.id.widget,
            PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        )
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            listOf(PillWidget(), FuelWidget(), AllWidget(), TrendWidget()).forEach { widget ->
                val ids = manager.getAppWidgetIds(ComponentName(context, widget.javaClass))
                if (ids.isNotEmpty()) widget.onUpdate(context, manager, ids)
            }
        }
    }
}

private fun name(s: Settings) = if (s.road == Road.MOTORWAY) "${s.fuel.label}, Autobahn" else s.fuel.label

private fun Headline?.price() = this?.let { euro(it.cents) } ?: "–"

private fun Headline?.shortChange() = this?.change?.let {
    if (it < 0) "${-it} ct weniger" else if (it > 0) "$it ct mehr" else "unverändert"
}.orEmpty()

class PillWidget : PriceWidget(R.layout.widget_pill) {
    override fun RemoteViews.fill(history: PriceHistory, settings: Settings, now: Instant) {
        val name = when {
            history.isTestData -> "Testwert"
            settings.road == Road.MOTORWAY -> "${settings.fuel.label} BAB"
            else -> settings.fuel.label
        }
        setTextViewText(R.id.name, name)
        setTextViewText(R.id.price, history.headline(settings.fuel, settings.road, now).price())
    }
}

class FuelWidget : PriceWidget(R.layout.widget_fuel) {
    override fun RemoteViews.fill(history: PriceHistory, settings: Settings, now: Instant) {
        val line = history.headline(settings.fuel, settings.road, now)
        setTextViewText(R.id.name, name(settings))
        setTextViewText(R.id.price, line.price())
        setTextViewText(R.id.change, line.shortChange())
        setTextViewText(R.id.date, line?.shortDate ?: "Noch keine Preise")
    }
}

class AllWidget : PriceWidget(R.layout.widget_all) {
    override fun RemoteViews.fill(history: PriceHistory, settings: Settings, now: Instant) {
        val lines = Fuel.entries.associateWith { history.headline(it, settings.road, now) }
        setTextViewText(R.id.name, if (settings.road == Road.MOTORWAY) "Höchstpreise Autobahn" else "Höchstpreise")
        setTextViewText(R.id.date, lines[Fuel.DIESEL]?.shortDate ?: "Noch keine Preise")
        val views = mapOf(
            Fuel.DIESEL to (R.id.price_diesel to R.id.change_diesel),
            Fuel.E10 to (R.id.price_e10 to R.id.change_e10),
            Fuel.E5 to (R.id.price_e5 to R.id.change_e5),
        )
        views.forEach { (fuel, ids) ->
            setTextViewText(ids.first, lines[fuel].price())
            setTextViewText(ids.second, lines[fuel].shortChange())
        }
    }
}

class TrendWidget : PriceWidget(R.layout.widget_trend) {
    override fun RemoteViews.fill(history: PriceHistory, settings: Settings, now: Instant) {
        val line = history.headline(settings.fuel, settings.road, now)
        setTextViewText(R.id.name, name(settings))
        setTextViewText(R.id.price, line.price())
        setTextViewText(R.id.change, line.shortChange())
        setTextViewText(R.id.date, line?.shortDate ?: "Noch keine Preise")
        val caps = history.caps.filterNot { it.isTestData }
        val cents = caps.mapNotNull { it.cents(settings.fuel, settings.road) }
        setViewVisibility(R.id.chart, if (cents.size >= 2) View.VISIBLE else View.GONE)
        if (cents.size < 2) return
        val estimate = if (settings.showEstimate) Estimate.next(cents, caps.last().date()) else emptyList()
        setImageViewBitmap(R.id.chart, chart(cents.takeLast(14), estimate))
    }

    /** RemoteViews können nicht zeichnen, deshalb kommt der Verlauf als Bild. */
    private fun chart(cents: List<Int>, estimate: List<EstimatedDay>): Bitmap {
        val bitmap = Bitmap.createBitmap(900, 240, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val all = cents + estimate.map { it.cents }
        val low = all.min()
        val span = (all.max() - low).coerceAtLeast(1)
        fun x(i: Int) = 18f + i * (864f / (all.size - 1))
        fun y(c: Int) = 222f - (c - low) * 204f / span
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 9f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = 0xFFF3FBFA.toInt()
        }
        val steps = Path().apply {
            moveTo(x(0), y(cents[0]))
            for (i in 1 until cents.size) {
                lineTo(x(i), y(cents[i - 1]))
                lineTo(x(i), y(cents[i]))
            }
        }
        canvas.drawPath(steps, paint)
        val last = cents.lastIndex
        paint.color = 0xFFFFCB91.toInt()
        if (estimate.isNotEmpty()) {
            val line = Path().apply {
                moveTo(x(last), y(cents[last]))
                estimate.forEachIndexed { i, day -> lineTo(x(last + 1 + i), y(day.cents)) }
            }
            paint.pathEffect = DashPathEffect(floatArrayOf(6f, 21f), 0f)
            canvas.drawPath(line, paint)
            paint.pathEffect = null
        }
        paint.style = Paint.Style.FILL
        canvas.drawCircle(x(last), y(cents[last]), 17f, paint)
        return bitmap
    }
}
