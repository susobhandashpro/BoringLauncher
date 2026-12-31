package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.SizeF
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

class AppearanceActivity : ComponentActivity() {
    private val manager by lazy { AppWidgetManager.getInstance(this) }
    private val widgetId by lazy { intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) }
    private lateinit var provider: LabProvider
    private var initialDraft: Appearance = Appearance()
    private var resumeTick by mutableIntStateOf(0)

    private fun valid() =
        widgetId > 0 && manager.getAppWidgetInfo(widgetId)?.provider == ComponentName(this, provider.javaClass)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        val info = if (widgetId > 0) manager.getAppWidgetInfo(widgetId) else null
        if (info == null || info.provider.packageName != packageName) {
            finish()
            return
        }
        provider = when (info.provider.className) {
            ClockProvider::class.java.name -> ClockProvider()
            MediaProvider::class.java.name -> MediaProvider()
            DialProvider::class.java.name -> DialProvider()
            ControlsProvider::class.java.name -> ControlsProvider()
            StackProvider::class.java.name -> StackProvider()
            DigitalProvider::class.java.name -> DigitalProvider()
            CalendarProvider::class.java.name -> CalendarProvider()
            ChecklistProvider::class.java.name -> ChecklistProvider()
            HabitProvider::class.java.name -> HabitProvider()
            CounterProvider::class.java.name -> CounterProvider()
            QuoteProvider::class.java.name -> QuoteProvider()
            PhotoSliderProvider::class.java.name -> PhotoSliderProvider()
            LinkNotesProvider::class.java.name -> LinkNotesProvider()
            ScreenTimeProvider::class.java.name -> ScreenTimeProvider()
            ContactsProvider::class.java.name -> ContactsProvider()
            CoffeeProvider::class.java.name -> CoffeeProvider()
            else -> {
                finish()
                return
            }
        }
        @Suppress("DEPRECATION")
        val restored = savedInstanceState?.getSerializable("draft") as? Appearance
        val prefs = provider.prefs(this, widgetId)
        initialDraft = restored ?: WidgetThemeDefaults.readOrSeed(this, prefs)
        val widgetTitle = info.loadLabel(packageManager).toString()

        setContent {
            var draft by remember { mutableStateOf(initialDraft) }
            var quoteConfig by remember {
                mutableStateOf(DailyQuoteConfig.decode(prefs.getString("quotes_v8", null)))
            }
            var screenTimeGoal by remember {
                mutableIntStateOf(
                    ScreenTimeBudgetCalculator.clampGoalMinutes(
                        prefs.getInt(PREF_SCREEN_TIME_GOAL, ScreenTimeBudgetCalculator.DEFAULT_GOAL_MINUTES)
                    )
                )
            }
            BoringWidgetsTheme(
                look = draft.theme,
                polarity = draft.polarity,
                fontPreset = draft.fontPreset,
                neonAccentArgb = draft.accent
            ) {
                AppearanceEditorScreen(
                    widgetId = widgetId,
                    widgetTitle = widgetTitle,
                    provider = provider,
                    draft = draft,
                    quoteConfig = quoteConfig,
                    screenTimeGoal = screenTimeGoal,
                    resumeTick = resumeTick,
                    onDraftChange = {
                        draft = it
                        initialDraft = it
                    },
                    onQuoteConfigChange = { next ->
                        quoteConfig = next
                        prefs.edit().putString("quotes_v8", next.encode()).apply()
                        runCatching { manager.updateAppWidget(widgetId, provider.render(this, widgetId)) }
                        refresh(this, QuoteProvider::class.java)
                    },
                    onScreenTimeGoalChange = { mins ->
                        val clamped = ScreenTimeBudgetCalculator.clampGoalMinutes(mins)
                        screenTimeGoal = clamped
                        prefs.edit().putInt(PREF_SCREEN_TIME_GOAL, clamped).apply()
                    },
                    onSave = {
                        if (!valid()) {
                            finish()
                            return@AppearanceEditorScreen
                        }
                        draft.save(prefs)
                        if (provider is CalendarProvider) {
                            prefs.edit()
                                .putString("cal_variant", draft.calendarVariant.name)
                                .putBoolean("agenda", draft.calendarVariant == CalendarVariant.MONTH_EVENTS)
                                .apply()
                        }
                        runCatching { manager.updateAppWidget(widgetId, provider.render(this, widgetId)) }
                        refresh(this, provider.javaClass)
                        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId))
                        finish()
                    },
                    onCancel = { finish() }
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putSerializable("draft", initialDraft)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
    }
}

@Composable
private fun AppearanceEditorScreen(
    widgetId: Int,
    widgetTitle: String,
    provider: LabProvider,
    draft: Appearance,
    quoteConfig: DailyQuoteConfig,
    screenTimeGoal: Int,
    resumeTick: Int,
    onDraftChange: (Appearance) -> Unit,
    onQuoteConfigChange: (DailyQuoteConfig) -> Unit,
    onScreenTimeGoalChange: (Int) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    var showRenamePlacement by remember { mutableStateOf(false) }
    var showCounterName by remember { mutableStateOf(false) }
    var showDetails by remember { mutableStateOf(false) }
    var showQuoteLibrary by remember { mutableStateOf(false) }
    var showSavedDefaultBanner by remember { mutableStateOf(false) }

    val options = remember(widgetId, resumeTick) { manager.getAppWidgetOptions(widgetId) }
    val sizes = remember(options) { options.exactSizes().ifEmpty { options.legacySizes() } }
    val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val previewSize = remember(sizes, isLandscape, provider) {
        (if (isLandscape) sizes.maxByOrNull { it.width } else sizes.minByOrNull { it.width })
            ?: SizeF(if (provider is ClockProvider) 180f else 300f, 180f)
    }
    var previewBackdrop by remember { mutableIntStateOf(1) } // 0 = Dark, 1 = Warm, 2 = Light
    val previewGradient = when (previewBackdrop) {
        0 -> listOf(Color(0xFF1A222D), Color(0xFF0E131B), Color(0xFF1E2938))
        2 -> listOf(Color(0xFFDDE6F2), Color(0xFFC8D7EA), Color(0xFFEBD9CC))
        else -> listOf(Color(0xFF585A71), Color(0xFF353341), Color(0xFF735044))
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Cancel")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = draft.nickname.ifBlank { widgetTitle },
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (draft.nickname.isNotBlank()) {
                        Text(
                            text = widgetTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Button(onClick = onSave) {
                    Text("Save")
                }
            }

            Spacer(Modifier.height(8.dp))

            // Live non-interactive RemoteViews preview over selectable wallpaper tone
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(previewGradient))
                    .padding(12.dp),
                contentAlignment = Alignment.Center
            ) {
                val renderTrigger = Triple(draft, Pair(quoteConfig, screenTimeGoal), resumeTick)
                AndroidView(
                    factory = { ctx ->
                        object : FrameLayout(ctx) {
                            override fun onInterceptTouchEvent(ev: MotionEvent) = true
                        }.apply {
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                            addOnLayoutChangeListener { _, l, t, r, b, ol, ot, or, ob ->
                                if (r - l != or - ot || b - t != ob - ot) {
                                    @Suppress("UNCHECKED_CAST")
                                    (tag as? (() -> Unit))?.invoke()
                                }
                            }
                        }
                    },
                    update = { stage ->
                        @Suppress("UNUSED_EXPRESSION")
                        renderTrigger
                        val renderNow: () -> Unit = {
                            if (stage.width > 0 && stage.height > 0) {
                                stage.removeAllViews()
                                val density = context.resources.displayMetrics.density
                                val wPx = (previewSize.width * density).roundToInt().coerceAtLeast(1)
                                val hPx = (previewSize.height * density).roundToInt().coerceAtLeast(1)
                                val scale = minOf(
                                    1f,
                                    (stage.width - 8).toFloat() / wPx,
                                    (stage.height - 8).toFloat() / hPx
                                )
                                runCatching {
                                    val views = provider.render(PreviewContext(context, draft, previewSize), widgetId)
                                    val child = views.apply(context, stage)
                                    child.scaleX = scale
                                    child.scaleY = scale
                                    stage.addView(child, FrameLayout.LayoutParams(wPx, hPx, Gravity.CENTER))
                                }
                            }
                        }
                        stage.tag = renderNow
                        if (stage.width > 0 && stage.height > 0) renderNow()
                        else stage.post { renderNow() }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0x9912161E),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("Dark" to 0, "Warm" to 1, "Light" to 2).forEach { (label, idx) ->
                            val active = previewBackdrop == idx
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.White else Color(0xFFB8C0CC),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) Color(0x44FFFFFF) else Color.Transparent)
                                    .clickable { previewBackdrop = idx }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Provider-specific direct tools
                when (provider) {
                    is HabitProvider -> ToolRow("Manage habits (up to 8 activities)") {
                        context.startActivity(
                            Intent(context, HabitManagerActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        )
                    }
                    is ChecklistProvider -> ToolRow("Manage checklist tasks") {
                        context.startActivity(
                            Intent(context, ChecklistEditorActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        )
                    }
                    is ControlsProvider -> ToolRow("Choose controls") {
                        context.startActivity(
                            Intent(context, ControlsActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        )
                    }
                    is StackProvider -> ToolRow("Edit stack contents") {
                        context.startActivity(stackIntent(context, widgetId))
                    }
                    is MediaProvider -> ToolRow("Choose music app & playback source") {
                        context.startActivity(mediaPicker(context, widgetId))
                    }
                    is CounterProvider -> {
                        ToolRow("Rename counter") { showCounterName = true }
                        ToolRow("Reset counter to 0") {
                            provider.prefs(context, widgetId).edit().putInt("count", 0).apply()
                            refresh(context, CounterProvider::class.java)
                        }
                    }
                    is QuoteProvider -> {
                        ToolRow("Quotes & mantras library (30 built-in + custom)") { showQuoteLibrary = true }
                    }
                    is PhotoSliderProvider -> {
                        ToolRow("Choose photo folder & interval") {
                            context.startActivity(
                                Intent(context, PhotoSliderActivity::class.java)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                        }
                    }
                    is LinkNotesProvider -> {
                        ToolRow("Manage links & quick notes") {
                            context.startActivity(
                                Intent(context, LinkNotesActivity::class.java)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                        }
                    }
                    is ContactsProvider -> {
                        ToolRow("Manage priority contacts") {
                            context.startActivity(
                                Intent(context, ContactsActivity::class.java)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                        }
                    }
                    is CoffeeProvider -> {
                        ToolRow("Edit people & coffee types") {
                            context.startActivity(
                                Intent(context, CoffeeActivity::class.java)
                                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                            )
                        }
                    }
                    is ScreenTimeProvider -> {
                        SectionLabel("Daily screen-time budget · ${ScreenTimeBudgetCalculator.formatDuration(screenTimeGoal * 60_000L)}")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(60 to "1h", 120 to "2h", 180 to "3h", 240 to "4h", 360 to "6h").forEach { (mins, label) ->
                                FilterChip(
                                    selected = screenTimeGoal == mins,
                                    onClick = { onScreenTimeGoalChange(mins) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Slider(
                            value = screenTimeGoal.toFloat(),
                            onValueChange = { onScreenTimeGoalChange((it / 15f).roundToInt() * 15) },
                            valueRange = 30f..480f
                        )
                    }
                    is CalendarProvider -> {
                        SectionLabel("Calendar view")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CalendarVariant.entries.forEach { variant ->
                                FilterChip(
                                    selected = draft.calendarVariant == variant,
                                    onClick = { onDraftChange(draft.copy(calendarVariant = variant)) },
                                    label = { Text(variant.title) }
                                )
                            }
                        }
                        if (!context.hasAgenda()) {
                            ToolRow("Enable calendar agenda") {
                                context.startActivity(
                                    Intent(context, CalendarPermissionActivity::class.java)
                                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                                )
                            }
                        }
                    }
                    is DigitalProvider -> {
                        SectionLabel("Digital face · ${digitalFaces.size} styles")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            digitalFaces.forEachIndexed { index, name ->
                                val selected = draft.digital == index
                                val sampleBitmap = remember(
                                    index,
                                    draft.theme,
                                    draft.polarity,
                                    draft.fontPreset,
                                    draft.accent,
                                    draft.background,
                                    draft.date,
                                    draft.opacity
                                ) {
                                    val sampleStyle = WidgetStyle(context, draft.copy(digital = index))
                                    DigitalClockRenderer.render(
                                        context = context,
                                        style = sampleStyle,
                                        faceIndex = index,
                                        now = LocalDateTime.now(),
                                        widthDp = 112f,
                                        heightDp = 68f,
                                        previewMode = true
                                    ).asImageBitmap()
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .width(114.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onDraftChange(draft.copy(digital = index)) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color(0xFF0E131B)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                bitmap = sampleBitmap,
                                                contentDescription = name,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (!context.canScheduleDigitalTick()) {
                            ToolRow("Allow Alarms & reminders for custom dot clock fonts on Home") {
                                val alarmIntent = Intent(
                                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(alarmIntent) }
                            }
                        }
                    }
                    is ClockProvider -> {
                        SectionLabel("Analog face · ${Face.entries.size} styles")
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val numberedFaces = setOf(Face.Bloom, Face.Eclipse, Face.Bold, Face.Memphis, Face.Orbit)
                            val cleanSecondless = setOf(Face.Dot, Face.Bauhaus, Face.Eclipse, Face.Bloom, Face.Bold, Face.Orbit, Face.Memphis)
                            Face.entries.forEach { face ->
                                val selected = draft.face == face
                                val sampleBitmap = remember(face, draft.theme, draft.polarity, draft.fontPreset, draft.accent, draft.background) {
                                    val style = WidgetStyle(
                                        context,
                                        draft.copy(
                                            face = face,
                                            numbers = face in numberedFaces,
                                            seconds = face !in cleanSecondless
                                        )
                                    )
                                    ClockArt(style).sample().asImageBitmap()
                                }
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .width(96.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            onDraftChange(
                                                draft.copy(
                                                    face = face,
                                                    numbers = face in numberedFaces,
                                                    seconds = face !in cleanSecondless
                                                )
                                            )
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Image(
                                            bitmap = sampleBitmap,
                                            contentDescription = face.title,
                                            modifier = Modifier.size(56.dp)
                                        )
                                        Text(
                                            text = face.title,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider()

                SectionLabel("Widget theme (self-contained across launchers)")
                Text(
                    text = draft.theme.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Look.entries.forEach { look ->
                        val previewAccent = Color(WidgetStyle(context, Appearance(theme = look)).accent)
                        FilterChip(
                            selected = draft.theme == look,
                            onClick = {
                                val nextOpacity = when {
                                    look == Look.Frosted && draft.opacity == 100 -> WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY
                                    draft.theme == Look.Frosted && look != Look.Frosted &&
                                        (draft.opacity == WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY ||
                                            draft.opacity == WidgetSurfaceRenderer.LEGACY_V10_FROSTED_OPACITY ||
                                            draft.opacity == WidgetSurfaceRenderer.LEGACY_AUTO_FROSTED_OPACITY) -> 100
                                    else -> draft.opacity
                                }
                                onDraftChange(draft.copy(theme = look, opacity = nextOpacity))
                            },
                            leadingIcon = {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(previewAccent)
                                )
                            },
                            label = { Text(look.title) }
                        )
                    }
                }

                if (draft.theme == Look.Frosted) {
                    SectionLabel("Glass polarity")
                    Text(
                        text = "Frosted uses one smoky translucent style with high-contrast white text across both light and dark wallpapers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    SectionLabel("Polarity")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePolarity.entries.forEach { polarity ->
                            FilterChip(
                                selected = draft.polarity == polarity,
                                onClick = {
                                    onDraftChange(
                                        draft.copy(
                                            polarity = polarity,
                                            light = polarity == ThemePolarity.LIGHT,
                                            background = if (polarity != draft.polarity) 0 else draft.background
                                        )
                                    )
                                },
                                label = { Text(polarity.title) }
                            )
                        }
                    }
                }

                SectionLabel("Font style")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FontPreset.entries.forEach { preset ->
                        val sampleFamily = remember(preset) { fontFamilyForPreset(preset) }
                        FilterChip(
                            selected = draft.fontPreset == preset,
                            onClick = { onDraftChange(draft.copy(fontPreset = preset)) },
                            leadingIcon = {
                                Text(
                                    text = "Aa",
                                    fontFamily = sampleFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            },
                            label = {
                                Text(
                                    text = preset.title,
                                    fontFamily = sampleFamily
                                )
                            }
                        )
                    }
                }
                if (provider is DigitalProvider && !context.canScheduleDigitalTick()) {
                    Text(
                        text = "Note: Home clock updates rely on Notification Access or Alarms permission for pixel-accurate dot/custom fonts; otherwise safe OS system fonts are used.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SectionLabel("Surface tint")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Default" to 0,
                        "Ink" to 0xFF152137.toInt(),
                        "Pine" to 0xFF10332F.toInt(),
                        "Plum" to 0xFF352136.toInt(),
                        "Sand" to 0xFFF0E4D2.toInt()
                    ).forEach { (name, colorInt) ->
                        val lightSurface = name == "Sand"
                        val selected = draft.background == colorInt
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onDraftChange(
                                    draft.copy(
                                        background = colorInt,
                                        light = if (colorInt == 0) draft.polarity == ThemePolarity.LIGHT else lightSurface,
                                        polarity = if (colorInt != 0 && lightSurface) ThemePolarity.LIGHT else if (colorInt != 0) ThemePolarity.DARK else draft.polarity
                                    )
                                )
                            },
                            leadingIcon = if (colorInt != 0) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(colorInt))
                                    )
                                }
                            } else null,
                            label = { Text(name) }
                        )
                    }
                }

                SectionLabel("Accent")
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "Default" to 0,
                        "Red" to 0xFFD71921.toInt(),
                        "Coral" to 0xFFFF6870.toInt(),
                        "Mint" to 0xFF68E0BF.toInt(),
                        "Sky" to 0xFF7ABAFF.toInt(),
                        "Apricot" to 0xFFFFB275.toInt(),
                        "Lilac" to 0xFFC7A3FF.toInt()
                    ).forEach { (name, colorInt) ->
                        FilterChip(
                            selected = draft.accent == colorInt,
                            onClick = { onDraftChange(draft.copy(accent = colorInt)) },
                            leadingIcon = if (colorInt != 0) {
                                {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(colorInt))
                                    )
                                }
                            } else null,
                            label = { Text(name) }
                        )
                    }
                }

                Column {
                    Text(
                        text = "Surface opacity · ${draft.opacity}%${if (draft.theme == Look.Frosted) " (glass veil)" else ""}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = draft.opacity.toFloat(),
                        onValueChange = { onDraftChange(draft.copy(opacity = it.roundToInt())) },
                        valueRange = 0f..100f
                    )
                }

                if (provider is DigitalProvider || provider is ClockProvider) {
                    ToggleRow("Show date", draft.date) { onDraftChange(draft.copy(date = it)) }
                }
                if (provider is ClockProvider) {
                    ToggleRow("Seconds hand", draft.seconds) { onDraftChange(draft.copy(seconds = it)) }
                    ToggleRow("Hour numerals", draft.numbers) { onDraftChange(draft.copy(numbers = it)) }
                }
                if (provider is StackProvider) {
                    Text(
                        text = "Styles apply to the stack frame and navigation. Hosted widgets keep their own design.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()

                OutlinedButton(
                    onClick = {
                        WidgetThemeDefaults.save(context, draft)
                        showSavedDefaultBanner = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (showSavedDefaultBanner) "Saved as default theme for new widgets"
                        else "Use this theme as default for new widgets"
                    )
                }

                ToolRow("Rename placement") { showRenamePlacement = true }
                ToolRow("Placement details (#$widgetId)") { showDetails = true }

                TextButton(
                    onClick = {
                        onDraftChange(
                            Appearance(content = draft.content, nickname = draft.nickname)
                        )
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Reset appearance")
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showRenamePlacement) {
        var text by remember(draft.nickname) { mutableStateOf(draft.nickname) }
        AlertDialog(
            onDismissRequest = { showRenamePlacement = false },
            title = { Text("Placement name") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(36) },
                    singleLine = true,
                    label = { Text("Nickname") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDraftChange(draft.copy(nickname = text.trim()))
                    showRenamePlacement = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showRenamePlacement = false }) { Text("Cancel") }
            }
        )
    }

    if (showCounterName) {
        var text by remember(draft.content) { mutableStateOf(draft.content) }
        AlertDialog(
            onDismissRequest = { showCounterName = false },
            title = { Text("Counter label") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(32) },
                    singleLine = true,
                    label = { Text("Title") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onDraftChange(draft.copy(content = text.trim()))
                    showCounterName = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showCounterName = false }) { Text("Cancel") }
            }
        )
    }

    if (showDetails) {
        val dims = sizes.joinToString("\n") { "${it.width.toInt()} × ${it.height.toInt()} dp" }
            .ifBlank { "Pending host measurement" }
        AlertDialog(
            onDismissRequest = { showDetails = false },
            title = { Text(draft.nickname.ifBlank { "Widget #$widgetId" }) },
            text = { Text("Placement #$widgetId\n$dims") },
            confirmButton = {
                Button(onClick = { showDetails = false }) { Text("Close") }
            }
        )
    }

    if (showQuoteLibrary) {
        QuoteLibraryDialog(
            config = quoteConfig,
            onSave = onQuoteConfigChange,
            onDismiss = { showQuoteLibrary = false }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun ToolRow(title: String, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun QuoteLibraryDialog(
    config: DailyQuoteConfig,
    onSave: (DailyQuoteConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedCategory by remember { mutableStateOf("All") }
    var newText by remember { mutableStateOf("") }
    var newAuthor by remember { mutableStateOf("") }
    var showAdd by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }
    val active = config.resolveActiveQuote(today)
    val filtered = remember(config.allQuotes, selectedCategory) {
        if (selectedCategory == "All") config.allQuotes
        else config.allQuotes.filter { it.category == selectedCategory }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quotes & Mantras") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Rotate daily", style = MaterialTheme.typography.labelLarge)
                        Text(
                            text = "Updates automatically each day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = config.dailyRotate,
                        onCheckedChange = { onSave(config.copy(dailyRotate = it)) }
                    )
                }

                OutlinedButton(
                    onClick = { showAdd = !showAdd },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (showAdd) "Hide custom quote form" else "Add custom quote")
                }

                if (showAdd) {
                    OutlinedTextField(
                        value = newText,
                        onValueChange = { newText = it.take(200) },
                        label = { Text("Quote or mantra") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newAuthor,
                        onValueChange = { newAuthor = it.take(40) },
                        label = { Text("Author (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        enabled = newText.isNotBlank(),
                        onClick = {
                            onSave(config.addCustomQuote(newText, newAuthor, today))
                            newText = ""
                            newAuthor = ""
                            showAdd = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save to list") }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DailyQuoteLibrary.categories.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val isActive = item.id == active.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSave(config.selectQuote(item.id, today)) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.text,
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                    Text(
                                        text = item.category + if (item.author.isNotBlank()) " · ${item.author}" else "",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (item.isCustom) {
                                    IconButton(
                                        onClick = { onSave(config.removeCustomQuote(item.id)) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete quote", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Done") }
        }
    )
}
