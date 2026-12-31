package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.content.Context
import android.util.SizeF
import android.util.TypedValue
import android.widget.RemoteViews

class ClockProvider : LabProvider() {
    override fun render(context: Context, id: Int): RemoteViews {
        val options = if (id > 0) AppWidgetManager.getInstance(context).getAppWidgetOptions(id) else android.os.Bundle.EMPTY
        val sizes = options.exactSizes().ifEmpty { options.legacySizes() }
        return widgetStyle(context, id).clock.render(context, (context as? PreviewContext)?.let { listOf(it.size) } ?: sizes)
    }
}

internal interface ClockRenderer {
    fun render(context: Context, sizes: List<SizeF>): RemoteViews
}

internal class SwissClock(private val style: WidgetStyle) : ClockRenderer {
    override fun render(context: Context, sizes: List<SizeF>): RemoteViews {
        val art = ClockArt(style)
        val dial = Icon.createWithBitmap(art.dial())
        val hour = art.hand(true)
        val minute = art.hand(false)
        val seconds = art.seconds()
        val open = PendingIntent.getActivity(context, 0, Intent(context, OpenClockActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE)
        fun face(size: SizeF): RemoteViews {
            val wide = size.width >= 208f && size.width >= size.height + 78f
            return RemoteViews(context.packageName,
                if (wide) R.layout.swiss_landscape else R.layout.swiss_refined).apply {
                style.paint(this, widthDp = size.width, heightDp = size.height)
                setOnClickPendingIntent(R.id.clock_card, open)
                setIcon(R.id.face_clock, "setDial", dial)
                setIcon(R.id.face_clock, "setHourHand", hour)
                setIcon(R.id.face_clock, "setMinuteHand", minute)
                setIcon(R.id.face_clock, "setSecondHand", seconds)
                setTextColor(R.id.swiss_date, if (style.material) style.accent else style.secondary)
                val dateFmt = style.type(if (wide) "EEE\nd MMM" else "EEE d MMM")
                setCharSequence(R.id.swiss_date, "setFormat12Hour", dateFmt)
                setCharSequence(R.id.swiss_date, "setFormat24Hour", dateFmt)
                val hide = !style.spec.date || (!wide && (size.height < 122f || size.width < 100f))
                if (hide) {
                    setViewVisibility(R.id.swiss_date, android.view.View.GONE)
                } else {
                    setViewVisibility(R.id.swiss_date, android.view.View.VISIBLE)
                    val large = size.width >= 202f && size.height >= 204f
                    setTextViewTextSize(R.id.swiss_date, TypedValue.COMPLEX_UNIT_SP,
                        if (wide) 17f else if (large) 16f else 12f)
                    if (!wide && large) setViewLayoutHeight(R.id.swiss_date, 36f, TypedValue.COMPLEX_UNIT_DIP)
                }
            }
        }
                val targets = sizes.ifEmpty {
                    listOf(
                        SizeF(48f, 48f),
                        SizeF(100f, 52f),
                        SizeF(100f, 122f),
                        SizeF(208f, 80f),
                        SizeF(202f, 204f)
                    )
                }
        val variants = targets.associateWith(::face)
        return style.variants(variants)
    }
}


class OpenClockActivity : android.app.Activity() {
    override fun onCreate(state: android.os.Bundle?) {
        super.onCreate(state)
        val alarms = Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS)
        val target = alarms.resolveActivity(packageManager)
        val launch = target?.let { packageManager.getLaunchIntentForPackage(it.packageName) }
        val opened = listOfNotNull(launch, alarms).any { intent ->
            runCatching { startActivity(intent) }.isSuccess
        }
        if (!opened) android.widget.Toast.makeText(this, "No clock app available.", android.widget.Toast.LENGTH_SHORT).show()
        finish()
    }
}
