package com.susobhandash.boringwidgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Palette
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

class HabitManagerActivity : ComponentActivity() {
    private val manager by lazy { AppWidgetManager.getInstance(this) }
    private val provider = HabitProvider()
    private val widgetId by lazy {
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    }

    private fun valid(): Boolean =
        widgetId > 0 && manager.getAppWidgetInfo(widgetId)?.provider == ComponentName(this, HabitProvider::class.java)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (!valid()) {
            finish()
            return
        }
        val state = provider.prefs(this, widgetId)
        val initial = HabitStore.readOrMigrate(state)
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)

        setContent {
            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                HabitManagerScreen(
                    initialConfig = initial,
                    onUpdate = { next ->
                        if (valid()) {
                            HabitStore.save(state, next)
                            runCatching { manager.updateAppWidget(widgetId, provider.render(this, widgetId)) }
                            refresh(this, HabitProvider::class.java)
                        }
                    },
                    onOpenAppearance = {
                        startActivity(
                            Intent(this, AppearanceActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        )
                    },
                    onClose = { finish() }
                )
            }
        }
    }
}

@Composable
private fun HabitManagerScreen(
    initialConfig: HabitTrackerConfig,
    onUpdate: (HabitTrackerConfig) -> Unit,
    onOpenAppearance: () -> Unit,
    onClose: () -> Unit
) {
    var config by remember { mutableStateOf(initialConfig) }
    var draftName by remember { mutableStateOf("") }
    var renamingHabit by remember { mutableStateOf<HabitEntry?>(null) }
    val today = remember { LocalDate.now() }
    val recentDays = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
    val locale = Locale.getDefault()
    val green = Color(0xFF2EB67D)
    val red = Color(0xFFE5484D)

    fun commit(next: HabitTrackerConfig) {
        config = next
        onUpdate(next)
    }

    fun tryAdd() {
        val clean = draftName.trim()
        if (clean.isEmpty() || config.habits.size >= HabitTrackerConfig.MAX_HABITS) return
        commit(config.addHabit(clean))
        draftName = ""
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
                IconButton(onClick = onClose) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Manage Habits",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${config.habits.size}/${HabitTrackerConfig.MAX_HABITS} active · ${today.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))}",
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

            Spacer(Modifier.height(8.dp))

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "How streaks & history work",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Streaks count consecutive completed days up to today (or yesterday while today is unmarked). Rename a habit anytime without losing history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { draftName = it.take(28) },
                    singleLine = true,
                    label = { Text("New habit name") },
                    placeholder = { Text("e.g. Meditate, Walk 20m") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { tryAdd() }),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = draftName.isNotBlank() && config.habits.size < HabitTrackerConfig.MAX_HABITS,
                    onClick = { tryAdd() }
                ) {
                    Text("Add")
                }
            }

            Spacer(Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (config.habits.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No habits yet. Add up to ${HabitTrackerConfig.MAX_HABITS} activities above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp)
                            )
                        }
                    }
                } else {
                    items(config.habits, key = { it.id }) { habit ->
                        val todayMark = habit.markFor(today)
                        val streak = habit.currentStreak(today)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = habit.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = when {
                                                streak > 0 -> "$streak day streak"
                                                todayMark == HabitMark.CROSS -> "Marked missed today"
                                                else -> "0 day streak · tap ✓ to complete today"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (streak > 0) green else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    // Complete / Undo Today button
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (todayMark == HabitMark.CHECK) green else green.copy(alpha = 0.16f))
                                            .border(1.dp, green, CircleShape)
                                            .clickable { commit(config.toggleCheck(habit.id, today)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = if (todayMark == HabitMark.CHECK) "Undo today" else "Complete today",
                                            tint = if (todayMark == HabitMark.CHECK) Color.White else green,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    // Missed / Undo Today button
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(if (todayMark == HabitMark.CROSS) red else red.copy(alpha = 0.16f))
                                            .border(1.dp, red, CircleShape)
                                            .clickable { commit(config.toggleCross(habit.id, today)) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = if (todayMark == HabitMark.CROSS) "Undo missed" else "Mark missed",
                                            tint = if (todayMark == HabitMark.CROSS) Color.White else red,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = { renamingHabit = habit },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Rename ${habit.name}", modifier = Modifier.size(18.dp))
                                    }

                                    IconButton(
                                        onClick = { commit(config.removeHabit(habit.id)) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${habit.name}", modifier = Modifier.size(18.dp))
                                    }
                                }

                                // Labelled 7-day history row (distinct from Today actions)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "7d:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    recentDays.forEach { d ->
                                        val mark = habit.markFor(d)
                                        val isToday = d == today
                                        val label = if (isToday) "Today" else d.dayOfWeek.getDisplayName(TextStyle.NARROW, locale)
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = when (mark) {
                                                HabitMark.CHECK -> green
                                                HabitMark.CROSS -> red
                                                HabitMark.NONE -> MaterialTheme.colorScheme.surfaceContainerHighest
                                            },
                                            border = if (isToday && mark == HabitMark.NONE) {
                                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                                            } else null
                                        ) {
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = when (mark) {
                                                    HabitMark.CHECK, HabitMark.CROSS -> Color.White
                                                    HabitMark.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = if (isToday) 7.dp else 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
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
                    enabled = config.habits.any { it.markFor(today) != HabitMark.NONE },
                    onClick = { commit(config.clearDate(today)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Clear today")
                }
                Button(
                    onClick = onClose,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Done")
                }
            }
        }
    }

    renamingHabit?.let { target ->
        var newName by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renamingHabit = null },
            title = { Text("Rename Habit") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.take(28) },
                    singleLine = true,
                    label = { Text("Name") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = newName.isNotBlank(),
                    onClick = {
                        commit(config.renameHabit(target.id, newName))
                        renamingHabit = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingHabit = null }) { Text("Cancel") }
            }
        )
    }
}
