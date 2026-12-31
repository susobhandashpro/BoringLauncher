package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.util.SizeF
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.susobhandash.utilities.usage.UsageHistory
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class CatalogEntry(
    val name: String,
    val provider: LabProvider,
    val group: String
)

private val widgetCatalog = listOf(
    CatalogEntry("Analog clock", ClockProvider(), "Time & date"),
    CatalogEntry("Digital clock", DigitalProvider(), "Time & date"),
    CatalogEntry("Calendar", CalendarProvider(), "Time & date"),
    CatalogEntry("Daily quote", QuoteProvider(), "Daily rhythm"),
    CatalogEntry("Habit tracker", HabitProvider(), "Daily rhythm"),
    CatalogEntry("Checklist", ChecklistProvider(), "Daily rhythm"),
    CatalogEntry("Tap counter", CounterProvider(), "Daily rhythm"),
    CatalogEntry("Coffee tracker", CoffeeProvider(), "Daily rhythm"),
    CatalogEntry("Link notes", LinkNotesProvider(), "Daily rhythm"),
    CatalogEntry("Photo slider", PhotoSliderProvider(), "Daily rhythm"),
    CatalogEntry("Screen-time budget", ScreenTimeProvider(), "Daily rhythm"),
    CatalogEntry("Usage insights", InsightsProvider(), "Daily rhythm"),
    CatalogEntry("Priority contacts", ContactsProvider(), "Controls & media"),
    CatalogEntry("Volume slider", DialProvider(), "Controls & media"),
    CatalogEntry("Control grid", ControlsProvider(), "Controls & media"),
    CatalogEntry("Music player", MediaProvider(), "Controls & media"),
    CatalogEntry("Widget stack", StackProvider(), "Controls & media")
)

class MainActivity : ComponentActivity() {
    private val history by lazy { UsageHistory(applicationContext) }
    private var resumeTick by mutableIntStateOf(0)
    private var themeTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        registerDynamicInsightsPreview(this)
        setContent {
            val activeDefaults = remember(resumeTick, themeTick) { WidgetThemeDefaults.read(this) }
            BoringWidgetsTheme(
                look = activeDefaults.theme,
                polarity = activeDefaults.polarity,
                fontPreset = activeDefaults.fontPreset,
                neonAccentArgb = activeDefaults.accent
            ) {
                BoringWidgetsHomeScreen(
                    history = history,
                    resumeTick = resumeTick + themeTick,
                    onThemeDefaultsChanged = { themeTick++ }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick++
        refresh(this, InsightsProvider::class.java)
        refresh(this, MediaProvider::class.java)
        audioUpdated(this)
        refresh(this, StackProvider::class.java)
        refresh(this, HabitProvider::class.java)
        refresh(this, CalendarProvider::class.java)
        refresh(this, ChecklistProvider::class.java)
        refresh(this, ScreenTimeProvider::class.java)
        refresh(this, PhotoSliderProvider::class.java)
        refresh(this, LinkNotesProvider::class.java)
        refresh(this, ContactsProvider::class.java)
        refresh(this, CoffeeProvider::class.java)
    }
}

private data class PlacedCardModel(
    val entry: CatalogEntry,
    val widgetId: Int,
    val index: Int
)

@Composable
private fun BoringWidgetsHomeScreen(
    history: UsageHistory,
    resumeTick: Int,
    onThemeDefaultsChanged: () -> Unit
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    var inSettings by remember { mutableStateOf(false) }
    var discoverTab by remember { mutableStateOf(false) }
    var pinGuideItem by remember { mutableStateOf<CatalogEntry?>(null) }

    BackHandler(enabled = inSettings) {
        inSettings = false
    }

    if (inSettings) {
        WidgetsSettingsScreen(
            history = history,
            resumeTick = resumeTick,
            onThemeDefaultsChanged = onThemeDefaultsChanged,
            onBack = { inSettings = false }
        )
        return
    }

    val defaultTheme = remember(resumeTick) { WidgetThemeDefaults.read(context) }
    val placedCards = remember(resumeTick) {
        widgetCatalog.flatMap { entry ->
            val ids = manager.getAppWidgetIds(ComponentName(context, entry.provider.javaClass)).sorted()
            ids.mapIndexed { idx, id ->
                PlacedCardModel(entry = entry, widgetId = id, index = if (ids.size > 1) idx + 1 else 0)
            }
        }
    }

    val cards = if (discoverTab) {
        widgetCatalog.map { PlacedCardModel(it, -1, 0) }
    } else {
        placedCards
    }
    val sections = remember(cards, discoverTab) {
        cards.groupBy { if (discoverTab) it.entry.group else "On your Home screen" }
    }

    fun requestAdd(entry: CatalogEntry) {
        val homePkg = runCatching {
            val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            context.packageManager.resolveActivity(homeIntent, 0)?.activityInfo?.packageName
        }.getOrNull()
        val hasPinConfirm = homePkg != "com.susobhandash.boringlauncher"
        val supported = hasPinConfirm && manager.isRequestPinAppWidgetSupported && runCatching {
            manager.requestPinAppWidget(ComponentName(context, entry.provider.javaClass), null, null)
        }.getOrDefault(false)
        if (!supported) {
            pinGuideItem = entry
        }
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
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "BoringWidgets",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { inSettings = true }) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                }
            }

            // Segmented My widgets / Discover toggle
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("My widgets" to false, "Discover" to true).forEach { (label, isDiscover) ->
                        val selected = discoverTab == isDiscover
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.secondary
                                    else Color.Transparent
                                )
                                .clickable { discoverTab = isDiscover },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onSecondary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            if (!discoverTab && cards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Your placed widgets will appear here.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { discoverTab = true }) {
                            Text("Explore widgets  →")
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 156.dp),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    sections.forEach { (sectionTitle, items) ->
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            Text(
                                text = sectionTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                            )
                        }
                        items(items, key = { "${it.entry.provider.javaClass.name}:${it.widgetId}" }) { item ->
                            WidgetGalleryCard(
                                item = item,
                                defaultTheme = defaultTheme,
                                discover = discoverTab,
                                resumeTick = resumeTick,
                                onClick = {
                                    when {
                                        item.widgetId < 0 -> requestAdd(item.entry)
                                        item.entry.provider is InsightsProvider -> inSettings = true
                                        else -> context.startActivity(
                                            Intent(context, AppearanceActivity::class.java)
                                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    pinGuideItem?.let { item ->
        AlertDialog(
            onDismissRequest = { pinGuideItem = null },
            title = { Text("Add ${item.name}") },
            text = {
                Text("Long-press an empty space on Home, open Widgets, and choose BoringWidgets → ${item.name}.")
            },
            confirmButton = {
                Button(onClick = { pinGuideItem = null }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun WidgetGalleryCard(
    item: PlacedCardModel,
    defaultTheme: Appearance,
    discover: Boolean,
    resumeTick: Int,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val manager = remember { AppWidgetManager.getInstance(context) }
    val provider = item.entry.provider
    val draft = remember(item.widgetId, resumeTick, defaultTheme) {
        if (item.widgetId > 0) {
            WidgetThemeDefaults.readOrSeed(context, provider.prefs(context, item.widgetId))
        } else {
            when (provider) {
                is ClockProvider -> defaultTheme.copy(face = Face.Bauhaus)
                is DigitalProvider -> defaultTheme.copy(digital = 3)
                is CounterProvider -> defaultTheme.copy(content = "Counter")
                else -> defaultTheme
            }
        }
    }

    val quickAction: Pair<String, () -> Unit>? = if (discover || item.widgetId <= 0) null else when (provider) {
        is ChecklistProvider -> "Tasks" to {
            context.startActivity(
                Intent(context, ChecklistEditorActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        is HabitProvider -> "Habits" to {
            context.startActivity(
                Intent(context, HabitManagerActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        is QuoteProvider -> "Library" to {
            context.startActivity(
                Intent(context, QuoteLibraryActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        is MediaProvider -> "Player" to {
            context.startActivity(mediaPicker(context, item.widgetId))
        }
        is StackProvider -> "Edit" to {
            context.startActivity(stackIntent(context, item.widgetId))
        }
        is ControlsProvider -> "Keys" to {
            context.startActivity(
                Intent(context, ControlsActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        is PhotoSliderProvider -> "Photos" to {
            context.startActivity(
                Intent(context, PhotoSliderActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        is LinkNotesProvider -> "Notes" to {
            context.startActivity(
                Intent(context, LinkNotesActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        is ContactsProvider -> "People" to {
            context.startActivity(
                Intent(context, ContactsActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        is CoffeeProvider -> "Coffee" to {
            context.startActivity(
                Intent(context, CoffeeActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, item.widgetId)
            )
        }
        else -> null
    }

    val title = draft.nickname.ifBlank {
        item.entry.name + if (item.index > 0) " ${item.index}" else ""
    }
    val subtitle = when {
        discover -> when (provider) {
            is ClockProvider -> "${Face.entries.size} analog dial faces"
            is DigitalProvider -> "${digitalFaces.size} digital styles"
            is CalendarProvider -> "Month grid, strip & agenda"
            is QuoteProvider -> "30 built-in + custom"
            is HabitProvider -> "Up to 8 habits & streaks"
            is ChecklistProvider -> "Tasks with instant toggle"
            is CounterProvider -> "Step & reset tally"
            is CoffeeProvider -> "Cards, undo & last tap time"
            is LinkNotesProvider -> "Share links & quick notes"
            is PhotoSliderProvider -> "Local folder frame"
            is ScreenTimeProvider -> "Daily goal progress gauge"
            is ContactsProvider -> "1-tap Call, SMS & Email"
            is InsightsProvider -> "Local 90-day usage charts"
            is DialProvider -> "Media & Ring step slider"
            is ControlsProvider -> "Direct quick toggles"
            is MediaProvider -> "Artwork & live progress"
            is StackProvider -> "Multi-widget Home card"
            else -> "＋ Add widget"
        }
        provider is InsightsProvider -> "Usage settings"
        provider is ClockProvider -> draft.face.title
        provider is DigitalProvider -> digitalFaces.getOrElse(draft.digital) { digitalFaces[0] }
        draft.nickname.isNotBlank() -> item.entry.name
        else -> "${draft.theme.title} · ${draft.fontPreset.title}"
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (draft.opacity < 100) Color(0xFF434857) else Color(0xFF121215)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    provider is InsightsProvider -> InsightsIllustrativePreview(Modifier.fillMaxSize())
                    provider is StackProvider && (item.widgetId < 0 || !provider.prefs(context, item.widgetId).contains(PAGES)) -> {
                        StackIllustrativePreview(Modifier.fillMaxSize())
                    }
                    else -> {
                        val size = remember(item.widgetId, resumeTick) {
                            val opts = if (item.widgetId > 0) manager.getAppWidgetOptions(item.widgetId) else null
                            opts?.let { it.exactSizes().ifEmpty { it.legacySizes() }.firstOrNull() } ?: when (provider) {
                                is ClockProvider -> SizeF(178f, 208f)
                                is CalendarProvider -> SizeF(250f, 276f)
                                is ChecklistProvider -> SizeF(220f, 182f)
                                is HabitProvider, is CounterProvider -> SizeF(210f, 148f)
                                is StackProvider -> SizeF(250f, 204f)
                                else -> SizeF(260f, 158f)
                            }
                        }
                        val renderKey = Triple(draft, size, resumeTick)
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
                                renderKey
                                val renderNow: () -> Unit = {
                                    if (stage.width > 0 && stage.height > 0) {
                                        stage.removeAllViews()
                                        val density = context.resources.displayMetrics.density
                                        val wPx = (size.width * density).roundToInt().coerceAtLeast(1)
                                        val hPx = (size.height * density).roundToInt().coerceAtLeast(1)
                                        val scale = minOf(
                                            (stage.width - 8).toFloat() / wPx,
                                            (stage.height - 8).toFloat() / hPx
                                        )
                                        runCatching {
                                            val views = provider.render(PreviewContext(context, draft, size), item.widgetId)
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
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (discover) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (quickAction != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = quickAction.second)
                    ) {
                        Text(
                            text = quickAction.first,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightsIllustrativePreview(modifier: Modifier = Modifier) {
    val mint = MaterialTheme.colorScheme.secondary
    val lilac = Color(0xFFB399EC)
    val blue = Color(0xFF87AEE7)
    Canvas(modifier = modifier) {
        val bars = listOf(0.36f, 0.52f, 0.30f, 0.68f, 0.42f, 0.56f, 0.74f)
        val unit = size.width / 10f
        bars.forEachIndexed { i, h ->
            val col = when (i) {
                6 -> mint
                3 -> lilac
                else -> blue
            }
            val top = size.height * (0.87f - h)
            val bottom = size.height * 0.87f
            drawRoundRect(
                color = col,
                topLeft = Offset((i + 1.65f) * unit, top),
                size = Size(unit * 0.71f, bottom - top),
                cornerRadius = CornerRadius(unit * 0.34f, unit * 0.34f)
            )
        }
    }
}

@Composable
private fun StackIllustrativePreview(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        listOf(
            Color(0xFFF2A574) to 70.dp,
            Color(0xFFB69BDF) to 86.dp,
            MaterialTheme.colorScheme.secondary to 102.dp
        ).forEach { (color, width) ->
            Box(
                modifier = Modifier
                    .padding(vertical = 2.dp)
                    .width(width)
                    .height(22.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "‹  • • •  ›",
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFACADB6)
        )
    }
}

@Composable
private fun WidgetsSettingsScreen(
    history: UsageHistory,
    resumeTick: Int,
    onThemeDefaultsChanged: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val manager = remember { AppWidgetManager.getInstance(context) }
    var defaults by remember(resumeTick) { mutableStateOf(WidgetThemeDefaults.read(context)) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showApplyAllConfirm by remember { mutableStateOf(false) }
    var statusTick by remember { mutableIntStateOf(0) }
    val mediaGranted = remember(resumeTick, statusTick) { context.mediaAllowed() }
    val usageGranted = remember(resumeTick, statusTick) { history.hasAccess() }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Default widget theme across launchers
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Default widget theme", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "BoringWidgets carries its own theme on any launcher. Newly added widgets start with this preset; each placed widget can still be customized independently.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Look.entries.forEach { look ->
                                val dotColor = Color(WidgetStyle(context, Appearance(theme = look)).accent)
                                FilterChip(
                                    selected = defaults.theme == look,
                                    onClick = {
                                        val opacity = when {
                                            look == Look.Frosted && defaults.opacity == 100 -> WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY
                                            look != Look.Frosted && defaults.theme == Look.Frosted &&
                                                (defaults.opacity == WidgetSurfaceRenderer.DEFAULT_FROSTED_OPACITY ||
                                                    defaults.opacity == WidgetSurfaceRenderer.LEGACY_V10_FROSTED_OPACITY ||
                                                    defaults.opacity == WidgetSurfaceRenderer.LEGACY_AUTO_FROSTED_OPACITY) -> 100
                                            else -> defaults.opacity
                                        }
                                        defaults = defaults.copy(theme = look, opacity = opacity)
                                        WidgetThemeDefaults.save(context, defaults)
                                        onThemeDefaultsChanged()
                                    },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(dotColor)
                                        )
                                    },
                                    label = { Text(look.title) }
                                )
                            }
                        }
                        if (defaults.theme == Look.Frosted) {
                            Text(
                                text = "Frosted uses one semi-transparent smoky glass style (${defaults.opacity}%) with high-contrast white text across all wallpapers.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemePolarity.entries.forEach { pol ->
                                    FilterChip(
                                        selected = defaults.polarity == pol,
                                        onClick = {
                                            defaults = defaults.copy(polarity = pol, light = pol == ThemePolarity.LIGHT)
                                            WidgetThemeDefaults.save(context, defaults)
                                            onThemeDefaultsChanged()
                                        },
                                        label = { Text(pol.title) }
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontPreset.entries.forEach { preset ->
                                val sampleFamily = remember(preset) { fontFamilyForPreset(preset) }
                                FilterChip(
                                    selected = defaults.fontPreset == preset,
                                    onClick = {
                                        defaults = defaults.copy(fontPreset = preset)
                                        WidgetThemeDefaults.save(context, defaults)
                                        onThemeDefaultsChanged()
                                    },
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
                        OutlinedButton(
                            onClick = { showApplyAllConfirm = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Apply default theme to all placed widgets")
                        }
                    }
                }

                // Media access
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Media access", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Notification Access is ${if (mediaGranted) "on" else "off"}. Used solely for live media sessions and progress without storing notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                                    .onFailure { Toast.makeText(context, "Open Notification Access in Settings", Toast.LENGTH_LONG).show() }
                            }
                        ) {
                            Text("Manage Notification Access")
                        }
                    }
                }

                // Usage history (Usage Insights untouched)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Usage history", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Usage Access ${if (usageGranted) "granted" else "off"} · Collection ${if (history.enabled) "enabled" else "paused"}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Stores up to 90 days of hourly app activity locally on this device. Pausing keeps saved history.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                    runCatching { context.startActivity(intent) }.onFailure {
                                        runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                                    }
                                }
                            ) {
                                Text("Manage access")
                            }
                            OutlinedButton(
                                enabled = usageGranted || history.enabled,
                                onClick = {
                                    history.setEnabled(!history.enabled)
                                    refresh(context, InsightsProvider::class.java)
                                    statusTick++
                                }
                            ) {
                                Text(if (history.enabled) "Pause" else "Enable")
                            }
                        }
                        TextButton(onClick = { showClearConfirm = true }) {
                            Text("Clear saved history", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                HorizontalDivider()
                Text(
                    text = "BoringWidgets  ·  0.12.0 (Build 12)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear BoringWidgets history?") },
            text = {
                Text("This pauses collection and deletes this app's local usage summaries.")
            },
            confirmButton = {
                Button(onClick = {
                    showClearConfirm = false
                    history.setEnabled(false)
                    scope.launch {
                        history.clear()
                        refresh(context, InsightsProvider::class.java)
                        statusTick++
                    }
                }) { Text("Clear") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }

    if (showApplyAllConfirm) {
        AlertDialog(
            onDismissRequest = { showApplyAllConfirm = false },
            title = { Text("Apply theme to all widgets?") },
            text = {
                Text("Updates every placed BoringWidgets widget (except Usage Insights) to ${defaults.theme.title} (${defaults.polarity.title}) while preserving widget data and faces.")
            },
            confirmButton = {
                Button(onClick = {
                    showApplyAllConfirm = false
                    widgetCatalog
                        .filter { it.provider !is InsightsProvider }
                        .forEach { entry ->
                            val ids = manager.getAppWidgetIds(ComponentName(context, entry.provider.javaClass))
                            ids.forEach { id ->
                                val p = entry.provider.prefs(context, id)
                                val current = Appearance.read(p)
                                current.copy(
                                    theme = defaults.theme,
                                    polarity = defaults.polarity,
                                    light = defaults.polarity == ThemePolarity.LIGHT,
                                    fontPreset = defaults.fontPreset,
                                    background = 0,
                                    opacity = defaults.opacity
                                ).save(p)
                            }
                            if (ids.isNotEmpty()) refresh(context, entry.provider.javaClass)
                        }
                    Toast.makeText(context, "Updated placed widgets", Toast.LENGTH_SHORT).show()
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showApplyAllConfirm = false }) { Text("Cancel") }
            }
        )
    }
}
