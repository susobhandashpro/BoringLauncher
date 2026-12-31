package com.susobhandash.boringwidgets

import android.app.Activity
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.Layout
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private const val PREF_LINK_NOTES = "link_notes_v1"
private const val SHARED_INBOX_FILE = "link_notes_shared_inbox"
private const val EXTRA_ACTION = "ln_action"
private const val EXTRA_ITEM_ID = "ln_item_id"

internal object LinkNotesStore {
    fun read(context: Context, id: Int): List<LinkNoteItem> {
        val provider = LinkNotesProvider()
        val state = provider.prefs(context, id)
        val raw = state.getString(PREF_LINK_NOTES, null)
        if (raw != null) return LinkNotesCodec.decode(raw)
        val inbox = context.getSharedPreferences(SHARED_INBOX_FILE, Context.MODE_PRIVATE)
        val seeded = inbox.getString(PREF_LINK_NOTES, null)
        return if (seeded != null) {
            state.edit().putString(PREF_LINK_NOTES, seeded).apply()
            LinkNotesCodec.decode(seeded)
        } else {
            emptyList()
        }
    }

    fun write(context: Context, id: Int, items: List<LinkNoteItem>) {
        val encoded = LinkNotesCodec.encode(items)
        LinkNotesProvider().prefs(context, id).edit().putString(PREF_LINK_NOTES, encoded).apply()
        context.getSharedPreferences(SHARED_INBOX_FILE, Context.MODE_PRIVATE)
            .edit().putString(PREF_LINK_NOTES, encoded).apply()
    }

    fun saveSharedItem(
        context: Context,
        targetWidgetId: Int?,
        title: String,
        url: String?,
        note: String?,
        sourceLabel: String?
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, LinkNotesProvider::class.java))
        val targetIds = if (targetWidgetId != null && targetWidgetId in ids) listOf(targetWidgetId) else ids.toList()
        if (targetIds.isEmpty()) {
            val inbox = context.getSharedPreferences(SHARED_INBOX_FILE, Context.MODE_PRIVATE)
            val existing = LinkNotesCodec.decode(inbox.getString(PREF_LINK_NOTES, null))
            val updated = LinkNotesCodec.upsert(existing, title, url, note, sourceLabel)
            inbox.edit().putString(PREF_LINK_NOTES, LinkNotesCodec.encode(updated)).apply()
            return
        }
        targetIds.forEach { wid ->
            val updated = LinkNotesCodec.upsert(read(context, wid), title, url, note, sourceLabel)
            write(context, wid, updated)
        }
        refresh(context, LinkNotesProvider::class.java)
    }
}

class LinkNotesProvider : LabProvider() {
    private fun rowView(
        context: Context,
        style: WidgetStyle,
        item: LinkNoteItem,
        interactive: Boolean
    ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_link_notes_row).apply {
        bgTint(R.id.ln_row_box, style.rowContainer)
        style.setFontText(
            rv = this,
            imgViewId = R.id.ln_row_title,
            text = item.title,
            role = FontRole.DISPLAY,
            color = style.ink,
            sizeSp = 13f,
            maxWidthDp = (style.targetWidthDp.toInt() - 88).coerceIn(96, 220),
            bold = true,
            contentDescription = item.title
        )
        style.setFontText(
            rv = this,
            imgViewId = R.id.ln_row_sub,
            text = item.displaySubtitle(),
            role = FontRole.BODY,
            color = style.secondary,
            sizeSp = 11f,
            maxWidthDp = (style.targetWidthDp.toInt() - 88).coerceIn(96, 220),
            contentDescription = null
        )
        bgTint(R.id.ln_row_copy, style.badgeContainer)
        style.setFontText(
            rv = this,
            imgViewId = R.id.ln_row_copy,
            text = "Copy",
            role = FontRole.BODY,
            color = style.accent,
            sizeSp = 10.5f,
            maxWidthDp = 52,
            bold = true,
            contentDescription = "Copy ${item.title}"
        )
        if (interactive) {
            setOnClickFillInIntent(
                R.id.ln_row_box,
                Intent().putExtra(EXTRA_ACTION, "open").putExtra(EXTRA_ITEM_ID, item.id)
            )
            setOnClickFillInIntent(
                R.id.ln_row_copy,
                Intent().putExtra(EXTRA_ACTION, "copy").putExtra(EXTRA_ITEM_ID, item.id)
            )
        }
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val isPreview = context is PreviewContext
        val items = if (isPreview && id <= 0) {
            listOf(
                LinkNoteItem("p1", "Design Inspiration", "https://material.io", "Check glass elevation"),
                LinkNoteItem("p2", "Weekend Grocery List", null, "Coffee beans & oat milk")
            )
        } else {
            LinkNotesStore.read(context, id)
        }
        val manageTap = activityTap(context, id, LinkNotesActivity::class.java, requestSalt = 51)
        val addTap = activityTap(context, id, LinkNotesActivity::class.java, requestSalt = 52) {
            putExtra("focus_add", true)
        }
        val wDp = style.targetWidthDp.coerceAtLeast(96f)
        val hDp = style.targetHeightDp.coerceAtLeast(48f)
        val compact = wDp < 120f || hDp < 84f

        val rv = dayCard(
            context = context,
            id = id,
            style = style,
            layout = R.layout.widget_link_notes,
            title = if (compact) "Links" else "Link Notes",
            titleSizeSp = if (compact) 13f else 15.5f,
            widthDp = wDp,
            heightDp = hDp
        ).apply {
            setOnClickPendingIntent(R.id.day_title, manageTap)
            bgTint(R.id.ln_count, style.badgeContainer)
            style.setFontText(
                rv = this,
                imgViewId = R.id.ln_count,
                text = items.size.toString(),
                role = FontRole.MONO,
                color = style.secondary,
                sizeSp = 11f,
                maxWidthDp = 48,
                bold = true
            )
            setViewVisibility(R.id.ln_count, if (compact) View.GONE else View.VISIBLE)
            setOnClickPendingIntent(R.id.ln_count, manageTap)

            bgTint(R.id.ln_add, style.badgeContainer)
            style.setFontText(
                rv = this,
                imgViewId = R.id.ln_add,
                text = if (compact) "＋" else "＋ Add",
                role = FontRole.BODY,
                color = style.accent,
                sizeSp = 12f,
                maxWidthDp = 72,
                bold = true,
                contentDescription = "Add link or quick note"
            )
            setOnClickPendingIntent(R.id.ln_add, addTap)

            if (items.isEmpty()) {
                setViewVisibility(R.id.ln_list, View.GONE)
                setViewVisibility(R.id.ln_preview_box, View.GONE)
                setViewVisibility(R.id.ln_empty, View.VISIBLE)
                setTextViewText(R.id.ln_empty, style.type("Share a link or tap ＋ Add"))
                setTextColor(R.id.ln_empty, style.secondary)
                setOnClickPendingIntent(R.id.ln_empty, addTap)
            } else if (isPreview) {
                setViewVisibility(R.id.ln_list, View.GONE)
                setViewVisibility(R.id.ln_empty, View.GONE)
                setViewVisibility(R.id.ln_preview_box, View.VISIBLE)
                removeAllViews(R.id.ln_preview_box)
                items.take(if (compact) 1 else 3).forEach { item ->
                    addView(R.id.ln_preview_box, rowView(context, style, item, interactive = false))
                }
            } else {
                setViewVisibility(R.id.ln_empty, View.GONE)
                setViewVisibility(R.id.ln_preview_box, View.GONE)
                setViewVisibility(R.id.ln_list, View.VISIBLE)
                val rows = RemoteViews.RemoteCollectionItems.Builder()
                    .setHasStableIds(true)
                    .setViewTypeCount(1)
                items.forEach { item ->
                    rows.addItem(item.id.hashCode().toLong(), rowView(context, style, item, interactive = true))
                }
                setRemoteAdapter(R.id.ln_list, rows.build())
                val templateIntent = PendingIntent.getActivity(
                    context,
                    id * 31 + 53,
                    Intent(context, LinkNotesActionActivity::class.java)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
                setPendingIntentTemplate(R.id.ln_list, templateIntent)
            }
        }
        return rv
    }
}

/** Direct Activity trampoline exempt from Android background-launch restrictions for URL open & copy. */
class LinkNotesActionActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
        val action = intent.getStringExtra(EXTRA_ACTION)
        val itemId = intent.getStringExtra(EXTRA_ITEM_ID)
        val item = if (widgetId > 0 && itemId != null) {
            LinkNotesStore.read(this, widgetId).firstOrNull { it.id == itemId }
        } else null

        if (item == null) {
            finish()
            return
        }

        if (action == "copy") {
            val clipText = item.url ?: listOfNotNull(item.title, item.note).joinToString("\n")
            getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(item.title, clipText))
            Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        if (item.hasDirectUrl) {
            val opened = runCatching {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(item.url))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }.isSuccess
            if (!opened) Toast.makeText(this, "Could not open link", Toast.LENGTH_SHORT).show()
        } else {
            startActivity(
                Intent(this, LinkNotesActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    .putExtra("edit_item_id", item.id)
            )
        }
        finish()
    }
}

class LinkNotesActivity : ComponentActivity() {
    private val id by lazy { intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) }
    private val manager by lazy { AppWidgetManager.getInstance(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (id <= 0 || manager.getAppWidgetInfo(id)?.provider != ComponentName(this, LinkNotesProvider::class.java)) {
            finish()
            return
        }
        val state = LinkNotesProvider().prefs(this, id)
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)
        val initialEditId = intent.getStringExtra("edit_item_id")

        setContent {
            var items by remember { mutableStateOf(LinkNotesStore.read(this, id)) }
            var titleDraft by remember { mutableStateOf("") }
            var urlDraft by remember { mutableStateOf("") }
            var noteDraft by remember { mutableStateOf("") }
            var editingItem by remember(initialEditId) {
                mutableStateOf(initialEditId?.let { eid -> items.firstOrNull { it.id == eid } })
            }

            fun saveList(next: List<LinkNoteItem>) {
                items = next
                LinkNotesStore.write(this, id, next)
                refresh(this, LinkNotesProvider::class.java)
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
                                text = "Link Notes",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                startActivity(
                                    Intent(this@LinkNotesActivity, AppearanceActivity::class.java)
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
                                    text = "Add link or quick note (also works from Android Share → Save to Link Notes)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedTextField(
                                    value = titleDraft,
                                    onValueChange = { titleDraft = it },
                                    label = { Text("Title (or note)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = urlDraft,
                                    onValueChange = { urlDraft = it },
                                    label = { Text("URL (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = noteDraft,
                                    onValueChange = { noteDraft = it },
                                    label = { Text("Quick note (optional)") },
                                    maxLines = 3,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = titleDraft.isNotBlank() || urlDraft.isNotBlank() || noteDraft.isNotBlank(),
                                        onClick = {
                                            saveList(LinkNotesCodec.upsert(items, titleDraft, urlDraft, noteDraft))
                                            titleDraft = ""
                                            urlDraft = ""
                                            noteDraft = ""
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Text(" Save item")
                                    }
                                    if (items.isNotEmpty()) {
                                        OutlinedButton(onClick = {
                                            getSystemService(ClipboardManager::class.java)
                                                ?.setPrimaryClip(ClipData.newPlainText("Link Notes", LinkNotesCodec.formatAsPlainText(items)))
                                            Toast.makeText(this@LinkNotesActivity, "Copied all notes", Toast.LENGTH_SHORT).show()
                                        }) {
                                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text(" Copy all")
                                        }
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(items, key = { it.id }) { item ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingItem = item }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = item.displaySubtitle(),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (item.hasDirectUrl) {
                                            IconButton(onClick = {
                                                runCatching {
                                                    startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(item.url)))
                                                }
                                            }) {
                                                Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open link")
                                            }
                                        }
                                        IconButton(onClick = { saveList(LinkNotesCodec.remove(items, item.id)) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                editingItem?.let { edit ->
                    var editTitle by remember(edit.id) { mutableStateOf(edit.title) }
                    var editUrl by remember(edit.id) { mutableStateOf(edit.url.orEmpty()) }
                    var editNote by remember(edit.id) { mutableStateOf(edit.note.orEmpty()) }
                    AlertDialog(
                        onDismissRequest = { editingItem = null },
                        title = { Text("Edit note") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Title") })
                                OutlinedTextField(value = editUrl, onValueChange = { editUrl = it }, label = { Text("URL") })
                                OutlinedTextField(value = editNote, onValueChange = { editNote = it }, label = { Text("Note") }, maxLines = 4)
                            }
                        },
                        confirmButton = {
                            Button(onClick = {
                                saveList(LinkNotesCodec.update(items, edit.id, editTitle, editUrl, editNote))
                                editingItem = null
                            }) { Text("Save") }
                        },
                        dismissButton = {
                            TextButton(onClick = { editingItem = null }) { Text("Cancel") }
                        }
                    )
                }
            }
        }
    }
}

class ShareLinkActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val rawText = intent?.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val rawSubject = intent?.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()
            ?: intent?.getStringExtra(Intent.EXTRA_TITLE)?.trim().orEmpty()
        if (rawText.isBlank() && rawSubject.isBlank()) {
            finish()
            return
        }
        val extractedUrl = LinkNotesCodec.extractHttpUrl(rawText, rawSubject).orEmpty()
        val defaultTitle = when {
            rawSubject.isNotBlank() -> rawSubject
            extractedUrl.isNotBlank() -> rawText.replace(extractedUrl, "").trim().ifBlank { extractedUrl }
            else -> rawText.lineSequence().firstOrNull()?.trim().orEmpty().ifBlank { "Saved link" }
        }
        val placedIds = AppWidgetManager.getInstance(this)
            .getAppWidgetIds(ComponentName(this, LinkNotesProvider::class.java)).toList()
        val defaults = WidgetThemeDefaults.read(this)

        setContent {
            var titleDraft by remember { mutableStateOf(defaultTitle) }
            var urlDraft by remember { mutableStateOf(extractedUrl) }
            var noteDraft by remember {
                val leftover = if (extractedUrl.isNotBlank()) rawText.replace(extractedUrl, "").trim() else rawText
                mutableStateOf(if (leftover != defaultTitle && leftover != rawSubject) leftover else "")
            }
            var selectedId by remember { mutableStateOf<Int?>(placedIds.firstOrNull()) }

            BoringWidgetsTheme(
                look = defaults.theme,
                polarity = defaults.polarity,
                fontPreset = defaults.fontPreset,
                neonAccentArgb = defaults.accent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .imePadding()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Save to Link Notes", style = MaterialTheme.typography.titleLarge)
                            OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = urlDraft, onValueChange = { urlDraft = it }, label = { Text("URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = noteDraft, onValueChange = { noteDraft = it }, label = { Text("Note (optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                            if (placedIds.size > 1) {
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    placedIds.forEachIndexed { idx, wid ->
                                        FilterChip(
                                            selected = selectedId == wid,
                                            onClick = { selectedId = wid },
                                            label = { Text("Link Notes ${idx + 1}") }
                                        )
                                    }
                                    FilterChip(
                                        selected = selectedId == null,
                                        onClick = { selectedId = null },
                                        label = { Text("All") }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { finish() }) { Text("Cancel") }
                                Button(onClick = {
                                    LinkNotesStore.saveSharedItem(
                                        context = this@ShareLinkActivity,
                                        targetWidgetId = selectedId,
                                        title = titleDraft,
                                        url = urlDraft,
                                        note = noteDraft,
                                        sourceLabel = "Shared link"
                                    )
                                    Toast.makeText(this@ShareLinkActivity, "Saved to Link Notes", Toast.LENGTH_SHORT).show()
                                    finish()
                                }) { Text("Save") }
                            }
                        }
                    }
                }
            }
        }
    }
}
