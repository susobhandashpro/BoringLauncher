package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Bundle
import android.text.Layout
import android.text.format.DateFormat
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import java.util.Date
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong

private const val PREF_COFFEE_CONFIG = "coffee_tracker_v1"

internal object TeddyCoffeeArt {
    fun draw(sizePx: Int = 132): Bitmap {
        val s = sizePx.coerceIn(72, 220)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val u = s / 100f

        val fur = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFC68B59.toInt() }
        val innerEar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFF2C6A0.toInt() }
        val darkInk = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF2B1B12.toInt() }
        val blush = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x88FF8DB0.toInt() }
        val cup = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFDF8F2.toInt() }
        val cupStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFD9C7B8.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 2.6f * u
        }
        val coffee = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF5A3421.toInt() }
        val steam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xCCFFF4E6.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 2.4f * u
        }
        val heart = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF6870.toInt() }

        // Soft sparkle heart in top right
        canvas.drawCircle(82f * u, 16f * u, 3.2f * u, heart)
        canvas.drawCircle(87.5f * u, 16f * u, 3.2f * u, heart)
        val hp = Path().apply {
            moveTo(79f * u, 17.5f * u)
            lineTo(84.8f * u, 24.5f * u)
            lineTo(90.6f * u, 17.5f * u)
            close()
        }
        canvas.drawPath(hp, heart)

        // Steam curls above coffee mug
        for (sx in listOf(42f, 52f)) {
            val sp = Path().apply {
                moveTo(sx * u, 50f * u)
                cubicTo((sx - 4f) * u, 44f * u, (sx + 4f) * u, 39f * u, sx * u, 33f * u)
            }
            canvas.drawPath(sp, steam)
        }

        // Teddy ears
        canvas.drawCircle(27f * u, 24f * u, 11f * u, fur)
        canvas.drawCircle(73f * u, 24f * u, 11f * u, fur)
        canvas.drawCircle(27f * u, 24f * u, 6.2f * u, innerEar)
        canvas.drawCircle(73f * u, 24f * u, 6.2f * u, innerEar)

        // Teddy body (behind cup)
        canvas.drawOval(RectF(23f * u, 56f * u, 77f * u, 96f * u), fur)

        // Teddy head
        canvas.drawOval(RectF(22f * u, 20f * u, 78f * u, 66f * u), fur)

        // Muzzle
        canvas.drawOval(RectF(36f * u, 42f * u, 64f * u, 60f * u), innerEar)

        // Eyes & cheeks
        canvas.drawCircle(38f * u, 38f * u, 3.4f * u, darkInk)
        canvas.drawCircle(62f * u, 38f * u, 3.4f * u, darkInk)
        canvas.drawCircle(30f * u, 47f * u, 4.5f * u, blush)
        canvas.drawCircle(70f * u, 47f * u, 4.5f * u, blush)

        // Nose & smile
        canvas.drawOval(RectF(45.5f * u, 44f * u, 54.5f * u, 49.5f * u), darkInk)
        val smile = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2B1B12.toInt()
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 2.2f * u
        }
        canvas.drawArc(RectF(43f * u, 47f * u, 57f * u, 55f * u), 18f, 144f, false, smile)

        // Coffee mug held in front
        val mugRect = RectF(34f * u, 56f * u, 66f * u, 88f * u)
        // Handle
        canvas.drawArc(RectF(59f * u, 63f * u, 75f * u, 80f * u), -90f, 180f, false, cupStroke)
        canvas.drawRoundRect(mugRect, 7f * u, 7f * u, cup)
        canvas.drawRoundRect(mugRect, 7f * u, 7f * u, cupStroke)
        // Coffee rim & liquid
        canvas.drawOval(RectF(36f * u, 56f * u, 64f * u, 63f * u), coffee)

        // Cute paws hugging the cup sides
        canvas.drawOval(RectF(23f * u, 64f * u, 39f * u, 78f * u), fur)
        canvas.drawOval(RectF(61f * u, 64f * u, 77f * u, 78f * u), fur)

        return bmp
    }
}

class CoffeeProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        val state = prefs(context, id)
        val cfg = CoffeeTrackerConfig.decode(state.getString(PREF_COFFEE_CONFIG, null))
        val updated = when {
            action.startsWith("tap:") -> {
                val entryId = action.removePrefix("tap:")
                cfg.recordTap(entryId, System.currentTimeMillis(), CoffeeTrackerConfig.DEFAULT_CELEBRATION_MS)
            }
            action.startsWith("undo:") -> {
                val entryId = action.removePrefix("undo:")
                cfg.undoTap(entryId)
            }
            else -> return
        }
        state.edit().putString(PREF_COFFEE_CONFIG, updated.encode()).apply()
    }

    override fun deferBroadcastFinish(
        context: Context,
        manager: AppWidgetManager,
        id: Int,
        action: String,
        result: BroadcastReceiver.PendingResult
    ): Boolean {
        if (!action.startsWith("tap:")) return false
        val seq = celebrationSeq.incrementAndGet()
        pendingByWidget.put(id, PendingCelebration(seq, result))?.let { prior ->
            prior.future?.cancel(false)
            runCatching { prior.result.finish() }
        }
        val future = celebrationExecutor.schedule({
            val active = pendingByWidget[id]
            if (active != null && active.seq == seq) {
                pendingByWidget.remove(id, active)
                try {
                    val state = prefs(context, id)
                    val cur = CoffeeTrackerConfig.decode(state.getString(PREF_COFFEE_CONFIG, null))
                    val cleared = cur.clearCelebrations()
                    state.edit().putString(PREF_COFFEE_CONFIG, cleared.encode()).apply()
                    publish(context, manager, id)
                } finally {
                    runCatching { result.finish() }
                }
            } else {
                runCatching { result.finish() }
            }
        }, 2800L, TimeUnit.MILLISECONDS)
        pendingByWidget[id]?.future = future
        return true
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val state = prefs(context, id)
        val isPreview = context is PreviewContext
        val nowMs = System.currentTimeMillis()
        val cfg = if (isPreview && id <= 0) {
            CoffeeTrackerConfig(
                entries = listOf(
                    CoffeeEntry("p1", "Alex", count = 2, lastTapEpochMs = nowMs - 600_000L, celebrateUntilEpochMs = nowMs + 5000L),
                    CoffeeEntry("p2", "Espresso", count = 1, lastTapEpochMs = nowMs - 1_800_000L)
                )
            )
        } else {
            CoffeeTrackerConfig.decode(state.getString(PREF_COFFEE_CONFIG, null))
        }
        val editTap = activityTap(context, id, CoffeeActivity::class.java, requestSalt = 81)
        val teddyBmp = if (cfg.entries.any { it.isCelebrating(nowMs) }) TeddyCoffeeArt.draw() else null

        fun cardView(
            entry: CoffeeEntry,
            wideHorizontalRow: Boolean,
            cardWidthDp: Int,
            compactCard: Boolean
        ): RemoteViews {
            val layoutId = if (wideHorizontalRow) R.layout.widget_coffee_card_h else R.layout.widget_coffee_card_v
            val celebrating = entry.isCelebrating(nowMs)
            val cardTap = click(context, id, "tap:${entry.id}")
            val undoTap = if (entry.canUndo) click(context, id, "undo:${entry.id}") else null

            return RemoteViews(context.packageName, layoutId).apply {
                bgTint(
                    R.id.coffee_card_root,
                    if (celebrating) ((style.accent and 0x00FFFFFF) or 0x4A000000) else style.rowContainer
                )
                setOnClickPendingIntent(R.id.coffee_card_root, cardTap)
                setContentDescription(R.id.coffee_card_root, "${entry.label}, ${entry.count}, tap to count coffee")

                val textW = (cardWidthDp - (if (compactCard) 34 else 42)).coerceIn(48, 190)
                style.setFontText(
                    rv = this,
                    imgViewId = R.id.coffee_card_label,
                    text = entry.label,
                    role = FontRole.DISPLAY,
                    color = style.ink,
                    sizeSp = if (compactCard) 12.5f else 13.5f,
                    maxWidthDp = textW,
                    bold = true
                )

                setViewVisibility(R.id.coffee_card_undo, if (entry.canUndo) View.VISIBLE else View.GONE)
                if (undoTap != null) {
                    bgTint(R.id.coffee_card_undo, style.badgeContainer)
                    tint(R.id.coffee_card_undo, style.secondary)
                    setOnClickPendingIntent(R.id.coffee_card_undo, undoTap)
                    setContentDescription(R.id.coffee_card_undo, "Undo last tap for ${entry.label}")
                }

                style.setFontText(
                    rv = this,
                    imgViewId = R.id.coffee_card_count,
                    text = entry.count.toString(),
                    role = FontRole.DISPLAY,
                    color = if (celebrating) style.accent else style.ink,
                    sizeSp = if (compactCard) 20f else 26f,
                    maxWidthDp = 96,
                    bold = true
                )

                val timeStr = if (celebrating) {
                    "Cheers!"
                } else if (entry.lastTapEpochMs > 0L) {
                    DateFormat.getTimeFormat(context).format(Date(entry.lastTapEpochMs))
                } else {
                    "Tap +1"
                }
                style.setFontText(
                    rv = this,
                    imgViewId = R.id.coffee_card_time,
                    text = timeStr,
                    role = FontRole.MONO,
                    color = if (celebrating) style.accent else style.secondary,
                    sizeSp = if (compactCard) 10f else 11f,
                    maxWidthDp = (cardWidthDp - 16).coerceIn(50, 170),
                    bold = celebrating
                )

                if (celebrating && teddyBmp != null) {
                    setViewVisibility(R.id.coffee_card_teddy, View.VISIBLE)
                    setImageViewBitmap(R.id.coffee_card_teddy, teddyBmp)
                } else {
                    setViewVisibility(R.id.coffee_card_teddy, View.GONE)
                }
            }
        }

        fun buildVariant(fallbackW: Float, fallbackH: Float): RemoteViews {
            val wDp = if (isPreview) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.8f)
            val hDp = if (isPreview) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.8f)
            val compact = wDp < 130f || hDp < 92f
            val rv = dayCard(
                context = context,
                id = id,
                style = style,
                layout = R.layout.widget_coffee,
                title = if (compact) "Coffee" else "Coffee Tracker",
                titleSizeSp = if (compact) 12.5f else 15f,
                widthDp = wDp,
                heightDp = hDp
            )
            rv.setViewVisibility(R.id.coffee_header, if (compact && hDp < 72f) View.GONE else View.VISIBLE)
            rv.setOnClickPendingIntent(R.id.day_title, editTap)
            rv.bgTint(R.id.coffee_edit, style.badgeContainer)
            style.setFontText(
                rv = rv,
                imgViewId = R.id.coffee_edit,
                text = if (compact) "＋" else "＋ Edit",
                role = FontRole.BODY,
                color = style.accent,
                sizeSp = 11.5f,
                maxWidthDp = 68,
                bold = true,
                contentDescription = "Edit coffee tracker items"
            )
            rv.setOnClickPendingIntent(R.id.coffee_edit, editTap)
            rv.setViewVisibility(R.id.coffee_edit, if (compact && hDp < 72f) View.GONE else View.VISIBLE)

            rv.removeAllViews(R.id.coffee_cards_h)
            rv.removeAllViews(R.id.coffee_cards_v)
            if (cfg.entries.isEmpty()) {
                rv.setViewVisibility(R.id.coffee_cards_box, View.GONE)
                rv.setViewVisibility(R.id.coffee_cards_h, View.GONE)
                rv.setViewVisibility(R.id.coffee_cards_v, View.GONE)
                rv.setViewVisibility(R.id.coffee_empty, View.VISIBLE)
                rv.setTextViewText(R.id.coffee_empty, style.type("Tap ＋ Edit to add names or coffee types"))
                rv.setTextColor(R.id.coffee_empty, style.secondary)
                rv.setOnClickPendingIntent(R.id.coffee_empty, editTap)
                return rv
            }

            rv.setViewVisibility(R.id.coffee_empty, View.GONE)
            rv.setViewVisibility(R.id.coffee_cards_box, View.VISIBLE)

            val wideMode = wDp >= hDp * 1.05f && wDp >= 165f
            val list = cfg.entries

            if (wideMode && list.size <= 3) {
                rv.setViewVisibility(R.id.coffee_cards_h, View.VISIBLE)
                rv.setViewVisibility(R.id.coffee_cards_v, View.GONE)
                val cardW = ((wDp - 24f) / list.size).toInt().coerceAtLeast(64)
                list.forEach { entry ->
                    rv.addView(R.id.coffee_cards_h, cardView(entry, wideHorizontalRow = true, cardWidthDp = cardW, compactCard = compact))
                }
            } else if (wideMode && list.size >= 4) {
                rv.setViewVisibility(R.id.coffee_cards_h, View.GONE)
                rv.setViewVisibility(R.id.coffee_cards_v, View.VISIBLE)
                val rows = list.chunked((list.size + 1) / 2)
                rows.forEach { chunk ->
                    val rowHost = RemoteViews(context.packageName, R.layout.widget_coffee_row_container)
                    val cardW = ((wDp - 24f) / chunk.size).toInt().coerceAtLeast(60)
                    chunk.forEach { entry ->
                        rowHost.addView(R.id.coffee_row_container, cardView(entry, wideHorizontalRow = true, cardWidthDp = cardW, compactCard = true))
                    }
                    rv.addView(R.id.coffee_cards_v, rowHost)
                }
            } else {
                rv.setViewVisibility(R.id.coffee_cards_h, View.GONE)
                rv.setViewVisibility(R.id.coffee_cards_v, View.VISIBLE)
                val maxVert = when {
                    compact -> 1
                    hDp < 155f -> 2
                    hDp < 230f -> 3
                    else -> list.size
                }
                val visible = list.take(maxVert)
                val cardW = (wDp - 24f).toInt().coerceAtLeast(70)
                visible.forEach { entry ->
                    rv.addView(
                        R.id.coffee_cards_v,
                        cardView(entry, wideHorizontalRow = false, cardWidthDp = cardW, compactCard = compact || visible.size >= 3)
                    )
                }
            }
            return rv
        }

        return style.variants(
            mapOf(
                SizeF(56f, 56f) to buildVariant(72f, 72f),
                SizeF(110f, 150f) to buildVariant(135f, 195f),
                SizeF(200f, 100f) to buildVariant(245f, 124f),
                SizeF(220f, 170f) to buildVariant(260f, 185f)
            )
        )
    }

    private data class PendingCelebration(
        val seq: Long,
        val result: BroadcastReceiver.PendingResult,
        @Volatile var future: ScheduledFuture<*>? = null
    )

    private companion object {
        val celebrationSeq = AtomicLong(0L)
        val celebrationExecutor = Executors.newSingleThreadScheduledExecutor()
        val pendingByWidget = ConcurrentHashMap<Int, PendingCelebration>()
    }
}

class CoffeeActivity : ComponentActivity() {
    private val id by lazy { intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) }
    private val manager by lazy { AppWidgetManager.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (id <= 0 || manager.getAppWidgetInfo(id)?.provider != ComponentName(this, CoffeeProvider::class.java)) {
            finish()
            return
        }
        val state = CoffeeProvider().prefs(this, id)
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)
        val teddyBitmap = TeddyCoffeeArt.draw(160).asImageBitmap()

        setContent {
            var config by remember { mutableStateOf(CoffeeTrackerConfig.decode(state.getString(PREF_COFFEE_CONFIG, null))) }
            var labelDraft by remember { mutableStateOf("") }
            var renaming by remember { mutableStateOf<CoffeeEntry?>(null) }
            var showResetConfirm by remember { mutableStateOf(false) }

            val now = System.currentTimeMillis()
            val anyCelebrating = config.entries.any { it.isCelebrating(now) }
            LaunchedEffect(anyCelebrating, config) {
                if (anyCelebrating) {
                    delay(CoffeeTrackerConfig.DEFAULT_CELEBRATION_MS)
                    config = config.clearCelebrations()
                    state.edit().putString(PREF_COFFEE_CONFIG, config.encode()).apply()
                    refresh(this@CoffeeActivity, CoffeeProvider::class.java)
                }
            }

            fun save(next: CoffeeTrackerConfig) {
                config = next
                state.edit().putString(PREF_COFFEE_CONFIG, next.encode()).apply()
                refresh(this, CoffeeProvider::class.java)
            }

            fun addCurrent() {
                val trimmed = labelDraft.trim()
                if (trimmed.isEmpty()) return
                save(config.addEntry(trimmed))
                labelDraft = ""
            }

            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                            }
                            Text(
                                text = "Coffee Tracker",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (config.entries.any { it.count > 0 }) {
                                IconButton(onClick = { showResetConfirm = true }) {
                                    Icon(Icons.Outlined.RestartAlt, contentDescription = "Reset counts")
                                }
                            }
                            IconButton(onClick = {
                                startActivity(
                                    Intent(this@CoffeeActivity, AppearanceActivity::class.java)
                                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                )
                            }) {
                                Icon(Icons.Outlined.Palette, contentDescription = "Appearance")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Add a person or coffee type (up to ${CoffeeTrackerConfig.MAX_ENTRIES})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedTextField(
                                        value = labelDraft,
                                        onValueChange = { labelDraft = it },
                                        placeholder = { Text("e.g. Alex or Espresso") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        keyboardActions = KeyboardActions(onDone = { addCurrent() }),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        enabled = labelDraft.isNotBlank() && config.entries.size < CoffeeTrackerConfig.MAX_ENTRIES,
                                        onClick = { addCurrent() }
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(" Add")
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(config.entries, key = { it.id }) { entry ->
                                val celebrating = entry.isCelebrating(System.currentTimeMillis())
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (celebrating) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            save(config.recordTap(entry.id, System.currentTimeMillis()))
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append("${entry.count} cup${if (entry.count == 1) "" else "s"}")
                                                    if (entry.lastTapEpochMs > 0L) {
                                                        append(" · ")
                                                        append(DateFormat.getTimeFormat(this@CoffeeActivity).format(Date(entry.lastTapEpochMs)))
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        AnimatedVisibility(
                                            visible = celebrating,
                                            enter = fadeIn() + scaleIn(),
                                            exit = fadeOut() + scaleOut()
                                        ) {
                                            Image(
                                                bitmap = teddyBitmap,
                                                contentDescription = "Teddy celebrating coffee",
                                                modifier = Modifier.size(44.dp)
                                            )
                                        }

                                        if (entry.canUndo) {
                                            IconButton(onClick = { save(config.undoTap(entry.id)) }) {
                                                Icon(Icons.AutoMirrored.Outlined.Undo, contentDescription = "Undo")
                                            }
                                        }
                                        IconButton(onClick = { renaming = entry }) {
                                            Icon(Icons.Outlined.Edit, contentDescription = "Rename")
                                        }
                                        IconButton(onClick = { save(config.removeEntry(entry.id)) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                renaming?.let { target ->
                    var renameDraft by remember(target.id) { mutableStateOf(target.label) }
                    AlertDialog(
                        onDismissRequest = { renaming = null },
                        title = { Text("Rename item") },
                        text = {
                            OutlinedTextField(
                                value = renameDraft,
                                onValueChange = { renameDraft = it },
                                label = { Text("Name") },
                                singleLine = true
                            )
                        },
                        confirmButton = {
                            Button(onClick = {
                                save(config.renameEntry(target.id, renameDraft))
                                renaming = null
                            }) { Text("Save") }
                        },
                        dismissButton = {
                            TextButton(onClick = { renaming = null }) { Text("Cancel") }
                        }
                    )
                }

                if (showResetConfirm) {
                    AlertDialog(
                        onDismissRequest = { showResetConfirm = false },
                        title = { Text("Reset all coffee counters?") },
                        text = { Text("Sets all counts back to 0 while keeping your people and coffee types.") },
                        confirmButton = {
                            Button(onClick = {
                                save(config.resetAllCounts())
                                showResetConfirm = false
                            }) { Text("Reset") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}
