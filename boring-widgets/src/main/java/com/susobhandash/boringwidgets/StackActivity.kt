package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.util.SizeF
import android.view.Gravity
import android.view.MotionEvent
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val BIND = 10
private const val CONFIGURE = 11
private const val PENDING = "pendingChild"

private data class StackExternalProvider(
    val info: AppWidgetProviderInfo,
    val label: String,
    val appLabel: String,
    val packageName: String,
    val appIcon: ImageBitmap?,
    val previewBitmap: ImageBitmap?,
    val spanCols: Int,
    val spanRows: Int
)

class StackActivity : ComponentActivity() {
    private val id by lazy { intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) }
    private val host by lazy { AppWidgetHost(this, id) }
    private val manager by lazy { AppWidgetManager.getInstance(this) }
    private val provider = StackProvider()
    private val state by lazy { provider.prefs(this, id) }
    private val valid get() = id > 0 && manager.getAppWidgetInfo(id)?.provider == ComponentName(this, StackProvider::class.java)
    private var editing by mutableStateOf(true)
    private var listening = false
    private var stateRevision by mutableIntStateOf(0)

    private val changed = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        stateRevision++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (!valid) {
            finish()
            return
        }
        editing = savedInstanceState?.getBoolean("editing") ?: (intent.action != "live")
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)

        setContent {
            val revision = stateRevision
            val currentPages = remember(revision) { pages(state) }
            val currentKey = remember(revision) { current(state) }
            val isEditing = if (currentPages.isEmpty()) true else editing

            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                StackManagerScreen(
                    stackId = id,
                    provider = provider,
                    host = host,
                    manager = manager,
                    prefs = state,
                    appearance = appearance,
                    pagesList = currentPages,
                    currentKey = currentKey,
                    editing = isEditing,
                    revision = revision,
                    onToggleEditing = { editing = it },
                    onSaveOrder = { newList, newCurrent ->
                        save(newList, newCurrent)
                    },
                    onToggleInline = { childKey, checked ->
                        state.edit().putBoolean("inline-$childKey", checked).apply()
                        runCatching { manager.updateAppWidget(id, provider.render(this, id)) }
                        refresh(this, StackProvider::class.java)
                        stateRevision++
                    },
                    onRemoveItem = { target ->
                        val kept = currentPages - target
                        target.toIntOrNull()?.let { child ->
                            if (child in host.appWidgetIds) runCatching { host.deleteAppWidgetId(child) }
                            state.edit().remove("inline-$target").apply()
                        }
                        val nextSelected = if (target == currentKey) kept.firstOrNull().orEmpty() else currentKey
                        save(kept, nextSelected)
                    },
                    onAddLocalPage = { localKey ->
                        if (localKey !in currentPages) {
                            save(currentPages + localKey, localKey)
                        }
                    },
                    onBindExternalWidget = { info ->
                        bind(info)
                    },
                    onRestoreLegacyVertical = { index ->
                        state.edit()
                            .remove(PAGES)
                            .remove(CURRENT)
                            .remove(STACK_INLINE_MIGRATED)
                            .putInt("stack_selected", index.coerceAtLeast(0))
                            .apply()
                        refresh(this, StackProvider::class.java)
                        finish()
                    },
                    onOpenAppearance = {
                        startActivity(
                            Intent(this, AppearanceActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                        )
                    },
                    onDone = { finish() }
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("editing", editing)
        super.onSaveInstanceState(outState)
    }

    override fun onStart() {
        super.onStart()
        if (!valid) return
        state.registerOnSharedPreferenceChangeListener(changed)
        listening = runCatching { host.startListening() }.isSuccess
        if (!listening) Toast.makeText(this, "Widget updates unavailable", Toast.LENGTH_SHORT).show()
        stateRevision++
    }

    override fun onStop() {
        if (id > 0) runCatching { state.unregisterOnSharedPreferenceChangeListener(changed) }
        if (listening) runCatching { host.stopListening() }
        listening = false
        if (valid) {
            runCatching { manager.updateAppWidget(id, provider.render(this, id)) }
            refresh(this, StackProvider::class.java)
        }
        super.onStop()
    }

    private fun save(list: List<String>, selected: String) {
        if (!valid) {
            finish()
            return
        }
        state.edit()
            .putString(PAGES, list.joinToString(","))
            .putString(CURRENT, selected)
            .apply()
        runCatching { manager.updateAppWidget(id, provider.render(this, id)) }
        refresh(this, StackProvider::class.java)
        stateRevision++
    }

    private fun discard() {
        val child = state.getInt(PENDING, -1)
        if (child > 0 && child.toString() !in pages(state)) {
            runCatching { host.deleteAppWidgetId(child) }
        }
        state.edit().remove(PENDING).apply()
    }

    @Suppress("DEPRECATION")
    private fun bind(info: AppWidgetProviderInfo) {
        discard()
        runCatching {
            val child = host.allocateAppWidgetId()
            state.edit().putInt(PENDING, child).apply()
            if (manager.bindAppWidgetIdIfAllowed(child, info.profile, info.provider, null)) {
                configure(child)
            } else {
                startActivityForResult(
                    Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, child)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile),
                    BIND
                )
            }
        }.onFailure {
            discard()
            Toast.makeText(this, "Android could not bind this widget", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != BIND && requestCode != CONFIGURE) return
        if (!valid) {
            finish()
            return
        }
        val child = state.getInt(PENDING, -1)
        if (resultCode != RESULT_OK || child !in host.appWidgetIds ||
            data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, child)?.let { it != child } == true
        ) {
            discard()
            return
        }
        runCatching { if (requestCode == BIND) configure(child) else complete(child) }
            .onFailure {
                discard()
                Toast.makeText(this, "Widget setup unavailable", Toast.LENGTH_SHORT).show()
            }
    }

    @Suppress("DEPRECATION")
    private fun configure(child: Int) {
        val info = checkNotNull(manager.getAppWidgetInfo(child))
        if (info.configure != null) {
            host.startAppWidgetConfigureActivityForResult(this, child, 0, CONFIGURE, null)
        } else {
            complete(child)
        }
    }

    private fun complete(child: Int) {
        val key = child.toString()
        val parent = manager.getAppWidgetOptions(id)
        manager.updateAppWidgetOptions(child, stackPageOptions(parent))
        state.edit()
            .remove(PENDING)
            .putBoolean(STACK_INLINE_MIGRATED, true)
            .putBoolean("inline-$key", true)
            .apply()
        save(pages(state) + key, key)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StackManagerScreen(
    stackId: Int,
    provider: StackProvider,
    host: AppWidgetHost,
    manager: AppWidgetManager,
    prefs: SharedPreferences,
    appearance: Appearance,
    pagesList: List<String>,
    currentKey: String,
    editing: Boolean,
    revision: Int,
    onToggleEditing: (Boolean) -> Unit,
    onSaveOrder: (List<String>, String) -> Unit,
    onToggleInline: (String, Boolean) -> Unit,
    onRemoveItem: (String) -> Unit,
    onAddLocalPage: (String) -> Unit,
    onBindExternalWidget: (AppWidgetProviderInfo) -> Unit,
    onRestoreLegacyVertical: (Int) -> Unit,
    onOpenAppearance: () -> Unit,
    onDone: () -> Unit
) {
    val context = LocalContext.current
    var showPickerSheet by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    val activeIndex = pagesList.indexOf(currentKey).coerceAtLeast(0)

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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDone) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Done")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (editing) "Widget stack" else pageName(context, currentKey),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pagesList.size} widget${if (pagesList.size == 1) "" else "s"} · #$stackId",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenAppearance) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Style")
                }
            }

            if (editing) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (pagesList.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ViewCarousel,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                    Text(
                                        text = "Stack is empty",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Tap ＋ Add widget below to combine clocks, counters, checklists, or 3rd-party widgets.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(pagesList, key = { idx, item -> "$idx:$item" }) { index, itemKey ->
                            val isSelected = itemKey == currentKey
                            val childId = itemKey.toIntOrNull()
                            val childInfo = remember(childId) {
                                childId?.let { runCatching { manager.getAppWidgetInfo(it) }.getOrNull() }
                            }
                            val title = remember(itemKey, revision) { pageName(context, itemKey) }
                            val subLabel = when {
                                itemKey in localPages -> "Built-in stack card"
                                childInfo != null -> runCatching {
                                    context.packageManager.getApplicationLabel(
                                        context.packageManager.getApplicationInfo(childInfo.provider.packageName, 0)
                                    ).toString()
                                }.getOrDefault(childInfo.provider.packageName)
                                else -> "Unavailable widget"
                            }
                            val inlineEnabled = remember(itemKey, revision) {
                                prefs.getBoolean("inline-$itemKey", true)
                            }

                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        onToggleEditing(false)
                                        onSaveOrder(pagesList, itemKey)
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        StackChildMiniThumb(
                                            provider = provider,
                                            stackId = stackId,
                                            itemKey = itemKey,
                                            childInfo = childInfo,
                                            appearance = appearance
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${index + 1}. $title",
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = subLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (index > 0) {
                                            IconButton(
                                                onClick = {
                                                    val next = pagesList.toMutableList().apply { add(index - 1, removeAt(index)) }
                                                    onSaveOrder(next, currentKey)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move $title up", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        if (index < pagesList.lastIndex) {
                                            IconButton(
                                                onClick = {
                                                    val next = pagesList.toMutableList().apply { add(index + 1, removeAt(index)) }
                                                    onSaveOrder(next, currentKey)
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move $title down", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = { pendingDelete = itemKey },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove $title", modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    if (childId != null) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Render inline on Home",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "Shows live widget inside the Home stack instead of shortcut card",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Switch(
                                                checked = inlineEnabled,
                                                onCheckedChange = { onToggleInline(itemKey, it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (pagesList == localPages.keys.toList() && prefs.contains(PAGES)) {
                            item {
                                OutlinedButton(
                                    onClick = { onRestoreLegacyVertical(activeIndex) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Restore native swipeable vertical stack")
                                }
                            }
                        }
                    }
                }
            } else {
                // Live interactive Compose Pager view matching BoringLauncher WidgetStackCard
                val pagerState = rememberPagerState(
                    initialPage = activeIndex.coerceIn(0, (pagesList.size - 1).coerceAtLeast(0)),
                    pageCount = { pagesList.size }
                )
                val scope = rememberCoroutineScope()

                LaunchedEffect(pagesList.size, activeIndex) {
                    if (activeIndex in pagesList.indices && pagerState.currentPage != activeIndex) {
                        pagerState.scrollToPage(activeIndex)
                    }
                }
                LaunchedEffect(pagerState, pagesList) {
                    snapshotFlow { pagerState.settledPage }.collect { page ->
                        val settledKey = pagesList.getOrNull(page)
                        if (settledKey != null && settledKey != currentKey) {
                            onSaveOrder(pagesList, settledKey)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        modifier = Modifier.fillMaxSize()
                    ) { pageIdx ->
                        val keyItem = pagesList[pageIdx]
                        val childId = keyItem.toIntOrNull()
                        val cardBorder = LocalWidgetUiTokens.current.cardBorder
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(vertical = 8.dp)
                        ) {
                            AndroidView(
                                factory = { ctx -> FrameLayout(ctx) },
                                update = { frame ->
                                    frame.removeAllViews()
                                    val view = runCatching {
                                        if (childId == null) {
                                            provider.localPage(context, stackId, keyItem).apply(context, frame)
                                        } else {
                                            check(childId in host.appWidgetIds)
                                            val info = checkNotNull(manager.getAppWidgetInfo(childId))
                                            host.createView(context, childId, info).apply {
                                                setPadding(0, 0, 0, 0)
                                            }
                                        }
                                    }.getOrNull()
                                    if (view != null) {
                                        frame.addView(view, FrameLayout.LayoutParams(-1, -1))
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(8.dp)
                            )
                        }
                    }
                }

                if (pagesList.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        pagesList.forEachIndexed { idx, _ ->
                            val isCurrent = idx == pagerState.currentPage
                            val widthDp by animateDpAsState(targetValue = if (isCurrent) 18.dp else 6.dp, label = "dotW")
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .width(widthDp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        enabled = pagesList.size > 1,
                        onClick = {
                            val prev = Math.floorMod(pagerState.currentPage - 1, pagesList.size)
                            scope.launch { pagerState.animateScrollToPage(prev) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Prev")
                    }
                    OutlinedButton(
                        onClick = { onToggleEditing(true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit")
                    }
                    OutlinedButton(
                        enabled = pagesList.size > 1,
                        onClick = {
                            val next = (pagerState.currentPage + 1) % pagesList.size
                            scope.launch { pagerState.animateScrollToPage(next) }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Next")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editing) {
                    Button(
                        onClick = { showPickerSheet = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add widget")
                    }
                    if (pagesList.isNotEmpty()) {
                        OutlinedButton(
                            onClick = { onToggleEditing(false) }
                        ) {
                            Text("Live")
                        }
                    }
                }
                if (editing) {
                    OutlinedButton(onClick = onDone) { Text("Done") }
                } else {
                    Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Done") }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        val name = pageName(context, target)
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Remove widget?") },
            text = { Text("Remove $name from this stack?") },
            confirmButton = {
                Button(onClick = {
                    pendingDelete = null
                    onRemoveItem(target)
                }) { Text("Remove") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }

    if (showPickerSheet) {
        StackWidgetPickerSheet(
            manager = manager,
            existingPages = pagesList,
            appearance = appearance,
            provider = provider,
            stackId = stackId,
            onSelectLocal = { key ->
                showPickerSheet = false
                onAddLocalPage(key)
            },
            onSelectExternal = { info ->
                showPickerSheet = false
                onBindExternalWidget(info)
            },
            onDismiss = { showPickerSheet = false }
        )
    }
}

@Composable
private fun StackChildMiniThumb(
    provider: StackProvider,
    stackId: Int,
    itemKey: String,
    childInfo: AppWidgetProviderInfo?,
    appearance: Appearance
) {
    val context = LocalContext.current
    val thumb by produceState<ImageBitmap?>(initialValue = null, itemKey, childInfo) {
        value = withContext(Dispatchers.IO) {
            if (childInfo == null) null
            else runCatching {
                val d = childInfo.loadPreviewImage(context, 0) ?: childInfo.loadIcon(context, 0)
                d?.toBitmap(width = 112, height = 112)?.asImageBitmap()
            }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        when {
            itemKey in localPages -> Icon(
                imageVector = Icons.Outlined.ViewCarousel,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            thumb != null -> Image(
                bitmap = thumb!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            else -> Icon(
                imageVector = Icons.Outlined.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StackWidgetPickerSheet(
    manager: AppWidgetManager,
    existingPages: List<String>,
    appearance: Appearance,
    provider: StackProvider,
    stackId: Int,
    onSelectLocal: (String) -> Unit,
    onSelectExternal: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var expandBuiltins by remember { mutableStateOf(true) }
    var expandedApps by remember { mutableStateOf(setOf<String>()) }

    val availableLocal = remember(existingPages) {
        localPages.keys.filterNot { it in existingPages }
    }

    val externalProviders by produceState<List<StackExternalProvider>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
            val myUser = Process.myUserHandle()
            val stackCmp = ComponentName(context, StackProvider::class.java)
            manager.installedProviders
                .filter {
                    it.profile == myUser &&
                        it.provider != stackCmp &&
                        (it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN) != 0
                }
                .map { info ->
                    val pkg = info.provider.packageName
                    val label = runCatching { info.loadLabel(pm).toString() }.getOrDefault(info.provider.shortClassName)
                    val appInfo = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
                    val appLabel = appInfo?.let { runCatching { pm.getApplicationLabel(it).toString() }.getOrNull() } ?: pkg
                    val appIcon = appInfo?.let {
                        runCatching { pm.getApplicationIcon(it).toBitmap(width = 72, height = 72).asImageBitmap() }.getOrNull()
                    }
                    val previewBitmap = runCatching {
                        (info.loadPreviewImage(context, 0) ?: info.loadIcon(context, 0))
                            ?.toBitmap(width = 240, height = 160)?.asImageBitmap()
                    }.getOrNull()
                    val cols = if (info.targetCellWidth > 0) info.targetCellWidth.coerceIn(1, 5)
                    else ceil(((info.minWidth / density).coerceAtLeast(40f)) / 72f).toInt().coerceIn(1, 5)
                    val rows = if (info.targetCellHeight > 0) info.targetCellHeight.coerceIn(1, 5)
                    else ceil(((info.minHeight / density).coerceAtLeast(40f)) / 72f).toInt().coerceIn(1, 5)
                    StackExternalProvider(info, label, appLabel, pkg, appIcon, previewBitmap, cols, rows)
                }
                .sortedWith(compareBy({ it.appLabel.lowercase() }, { it.label.lowercase() }))
        }
    }

    val cleanQuery = searchQuery.trim()
    val isSearching = cleanQuery.isNotEmpty()

    val filteredLocal = remember(availableLocal, cleanQuery) {
        if (cleanQuery.isEmpty()) availableLocal
        else availableLocal.filter { key ->
            localPages.getValue(key).contains(cleanQuery, ignoreCase = true) ||
                "BoringWidgets".contains(cleanQuery, ignoreCase = true)
        }
    }

    val groupedExternal = remember(externalProviders, cleanQuery) {
        externalProviders
            .groupBy { it.packageName }
            .values
            .mapNotNull { entries ->
                val first = entries.first()
                val matches = if (cleanQuery.isEmpty()) entries
                else entries.filter {
                    it.label.contains(cleanQuery, ignoreCase = true) ||
                        it.appLabel.contains(cleanQuery, ignoreCase = true)
                }
                if (matches.isEmpty()) null else first to matches
            }
            .sortedBy { (first, _) -> first.appLabel.lowercase() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column {
                Text(
                    text = "Add to stack",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = "Browse widget previews by app or search by name",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = { Text("Search widget name or app...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (isSearching) {
                    {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                } else null,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (filteredLocal.isNotEmpty()) {
                    item(key = "local_stack_group") {
                        PickerAppGroupCard(
                            appLabel = "Built-in Stack Cards",
                            widgetCount = filteredLocal.size,
                            appIconBitmap = null,
                            expanded = isSearching || expandBuiltins,
                            onToggleExpand = { expandBuiltins = !expandBuiltins }
                        ) {
                            filteredLocal.forEach { localKey ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, LocalWidgetUiTokens.current.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onSelectLocal(localKey) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(108.dp)
                                                .height(68.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AndroidView(
                                                factory = { ctx ->
                                                    object : FrameLayout(ctx) {
                                                        override fun onInterceptTouchEvent(ev: MotionEvent) = true
                                                    }.apply {
                                                        descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                                                        importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                                                    }
                                                },
                                                update = { frame ->
                                                    frame.post {
                                                        if (frame.width <= 0 || frame.height <= 0) return@post
                                                        frame.removeAllViews()
                                                        val density = context.resources.displayMetrics.density
                                                        val wPx = (200f * density).roundToInt()
                                                        val hPx = (120f * density).roundToInt()
                                                        val scale = minOf(frame.width.toFloat() / wPx, frame.height.toFloat() / hPx)
                                                        runCatching {
                                                            val child = provider.localPage(
                                                                PreviewContext(context, appearance, SizeF(200f, 120f)),
                                                                stackId,
                                                                localKey
                                                            ).apply(context, frame)
                                                            child.scaleX = scale
                                                            child.scaleY = scale
                                                            frame.addView(child, FrameLayout.LayoutParams(wPx, hPx, Gravity.CENTER))
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = localPages.getValue(localKey),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "Lightweight stack card",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(groupedExternal, key = { (first, _) -> first.packageName }) { (first, widgets) ->
                    val expanded = isSearching || (first.packageName in expandedApps)
                    PickerAppGroupCard(
                        appLabel = first.appLabel,
                        widgetCount = widgets.size,
                        appIconBitmap = first.appIcon,
                        expanded = expanded,
                        onToggleExpand = {
                            expandedApps = if (first.packageName in expandedApps) {
                                expandedApps - first.packageName
                            } else {
                                expandedApps + first.packageName
                            }
                        }
                    ) {
                        widgets.forEach { entry ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, LocalWidgetUiTokens.current.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectExternal(entry.info) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    StackWidgetPreviewThumbnail(
                                        entry = entry,
                                        appearance = appearance
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant
                                        ) {
                                            Text(
                                                text = "${entry.spanCols}×${entry.spanRows}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StackWidgetPreviewThumbnail(
    entry: StackExternalProvider,
    appearance: Appearance
) {
    val context = LocalContext.current
    val ownProvider = remember(entry.info.provider) {
        if (entry.packageName != context.packageName) null else when (entry.info.provider.className) {
            ClockProvider::class.java.name -> ClockProvider()
            DigitalProvider::class.java.name -> DigitalProvider()
            CalendarProvider::class.java.name -> CalendarProvider()
            ChecklistProvider::class.java.name -> ChecklistProvider()
            HabitProvider::class.java.name -> HabitProvider()
            CounterProvider::class.java.name -> CounterProvider()
            QuoteProvider::class.java.name -> QuoteProvider()
            ControlsProvider::class.java.name -> ControlsProvider()
            DialProvider::class.java.name -> DialProvider()
            MediaProvider::class.java.name -> MediaProvider()
            else -> null
        }
    }
    val hasPreviewLayout = Build.VERSION.SDK_INT >= 31 && entry.info.previewLayout != 0 && entry.previewBitmap == null

    Box(
        modifier = Modifier
            .width(108.dp)
            .height(68.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141418)),
        contentAlignment = Alignment.Center
    ) {
        when {
            ownProvider != null -> {
                AndroidView(
                    factory = { ctx ->
                        object : FrameLayout(ctx) {
                            override fun onInterceptTouchEvent(ev: MotionEvent) = true
                        }.apply {
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        }
                    },
                    update = { frame ->
                        frame.post {
                            if (frame.width <= 0 || frame.height <= 0) return@post
                            frame.removeAllViews()
                            val density = context.resources.displayMetrics.density
                            val previewDp = SizeF(210f, 132f)
                            val wPx = (previewDp.width * density).roundToInt()
                            val hPx = (previewDp.height * density).roundToInt()
                            val scale = minOf((frame.width - 4f) / wPx, (frame.height - 4f) / hPx)
                            runCatching {
                                val child = ownProvider.render(PreviewContext(context, appearance, previewDp), -1)
                                    .apply(context, frame)
                                child.scaleX = scale
                                child.scaleY = scale
                                frame.addView(child, FrameLayout.LayoutParams(wPx, hPx, Gravity.CENTER))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            entry.previewBitmap != null -> {
                Image(
                    bitmap = entry.previewBitmap,
                    contentDescription = entry.label,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                )
            }
            hasPreviewLayout -> {
                AndroidView(
                    factory = { ctx ->
                        object : FrameLayout(ctx) {
                            override fun onInterceptTouchEvent(ev: MotionEvent) = true
                        }.apply {
                            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                            importantForAccessibility = android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        }
                    },
                    update = { frame ->
                        frame.post {
                            if (frame.width <= 0 || frame.height <= 0) return@post
                            frame.removeAllViews()
                            val density = context.resources.displayMetrics.density
                            val wPx = (200f * density).roundToInt()
                            val hPx = (126f * density).roundToInt()
                            val scale = minOf((frame.width - 4f) / wPx, (frame.height - 4f) / hPx)
                            runCatching {
                                val child = RemoteViews(entry.packageName, entry.info.previewLayout).apply(context, frame)
                                child.scaleX = scale
                                child.scaleY = scale
                                frame.addView(child, FrameLayout.LayoutParams(wPx, hPx, Gravity.CENTER))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
            entry.appIcon != null -> {
                Image(
                    bitmap = entry.appIcon,
                    contentDescription = entry.label,
                    modifier = Modifier.size(36.dp)
                )
            }
            else -> {
                Icon(
                    imageVector = Icons.Outlined.Widgets,
                    contentDescription = null,
                    tint = Color(0xFFB4B4BC),
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun PickerAppGroupCard(
    appLabel: String,
    widgetCount: Int,
    appIconBitmap: ImageBitmap?,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable () -> Unit
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "stackGroupChevron"
    )
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, LocalWidgetUiTokens.current.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (appIconBitmap != null) {
                        Image(
                            bitmap = appIconBitmap,
                            contentDescription = appLabel,
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$widgetCount widget${if (widgetCount == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ExpandMore,
                    contentDescription = if (expanded) "Collapse $appLabel" else "Expand $appLabel",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.rotate(chevronRotation)
                )
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    content()
                }
            }
        }
    }
}
