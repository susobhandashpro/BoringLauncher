package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

class ChecklistEditorActivity : ComponentActivity() {
    private val manager by lazy { AppWidgetManager.getInstance(this) }
    private val provider = ChecklistProvider()
    private val widgetId by lazy {
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    }

    private fun valid(): Boolean =
        widgetId > 0 && manager.getAppWidgetInfo(widgetId)?.provider == ComponentName(this, ChecklistProvider::class.java)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (!valid()) {
            finish()
            return
        }
        val state = provider.prefs(this, widgetId)
        val initial = ChecklistStore.readOrMigrate(state)
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)
        val focusAdd = intent.getBooleanExtra(EXTRA_FOCUS_ADD, false)

        setContent {
            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                ChecklistEditorScreen(
                    initialConfig = initial,
                    focusAddOnOpen = focusAdd,
                    onSaveAndClose = { finalConfig ->
                        if (valid()) {
                            val grew = finalConfig.items.size > initial.items.size
                            ChecklistStore.save(state, finalConfig)
                            if (grew) {
                                state.edit().putInt("reveal_index", finalConfig.items.lastIndex).apply()
                            }
                            runCatching { manager.updateAppWidget(widgetId, provider.render(this, widgetId)) }
                            refresh(this, ChecklistProvider::class.java)
                        }
                        finish()
                    },
                    onOpenAppearance = {
                        startActivity(
                            Intent(this, AppearanceActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        )
                    },
                    onCancel = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_FOCUS_ADD = "focus_add"
    }
}

@Composable
private fun ChecklistEditorScreen(
    initialConfig: ChecklistConfig,
    focusAddOnOpen: Boolean,
    onSaveAndClose: (ChecklistConfig) -> Unit,
    onOpenAppearance: () -> Unit,
    onCancel: () -> Unit
) {
    var config by remember { mutableStateOf(initialConfig) }
    var draftTask by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<ChecklistItem?>(null) }
    val addFocusRequester = remember { FocusRequester() }

    LaunchedEffect(focusAddOnOpen) {
        if (focusAddOnOpen) {
            runCatching { addFocusRequester.requestFocus() }
        }
    }

    fun addDraft(): ChecklistConfig {
        val clean = draftTask.trim()
        if (clean.isEmpty() || config.items.size >= ChecklistConfig.MAX_ITEMS) return config
        val updated = config.add(clean)
        config = updated
        draftTask = ""
        return updated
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
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onCancel) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Checklist",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    val done = config.items.count { it.done }
                    Text(
                        text = "$done/${config.items.size} done · max ${ChecklistConfig.MAX_ITEMS}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenAppearance) {
                    Icon(Icons.Outlined.Palette, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Style")
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftTask,
                    onValueChange = { draftTask = it.take(160) },
                    singleLine = true,
                    label = { Text("Add task") },
                    placeholder = { Text("Type task & tap Save") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { addDraft() }),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(addFocusRequester)
                )
                Button(
                    enabled = draftTask.isNotBlank() && config.items.size < ChecklistConfig.MAX_ITEMS,
                    onClick = { addDraft() }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add")
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (config.items.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No tasks yet. Type a task above and tap Save to show it immediately on your widget.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(config.items, key = { _, item -> item.id }) { index, item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = item.done,
                                    onCheckedChange = { config = config.toggle(item.id) }
                                )
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (item.done) {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (index > 0) {
                                    IconButton(
                                        onClick = { config = config.move(index, index - 1) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(16.dp))
                                    }
                                }
                                if (index < config.items.lastIndex) {
                                    IconButton(
                                        onClick = { config = config.move(index, index + 1) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(16.dp))
                                    }
                                }
                                IconButton(
                                    onClick = { editingItem = item },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit task", modifier = Modifier.size(16.dp))
                                }
                                IconButton(
                                    onClick = { config = config.remove(item.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    enabled = config.items.any { it.done },
                    onClick = { config = config.clearDone() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear done")
                }
                Button(
                    onClick = {
                        // One save commits any typed text in the box immediately!
                        val committed = addDraft()
                        onSaveAndClose(committed)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Save")
                }
            }
        }
    }

    editingItem?.let { item ->
        var text by remember(item.id) { mutableStateOf(item.text) }
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text("Edit Task") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(160) },
                    label = { Text("Task") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = text.isNotBlank(),
                    onClick = {
                        config = config.rename(item.id, text)
                        editingItem = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) { Text("Cancel") }
            }
        )
    }
}
