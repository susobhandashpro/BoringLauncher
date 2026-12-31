package com.susobhandash.boringwidgets

import android.app.ActivityOptions
import android.appwidget.AppWidgetManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.Collator

internal const val MEDIA_DEFAULT_PACKAGE = "default_player_package"
internal const val MEDIA_SESSION_PACKAGE = "player"
internal const val MEDIA_OPEN = "com.susobhandash.boringwidgets.OPEN_MEDIA"
internal const val EXTRA_MEDIA_TARGET_PACKAGE = "media_target_package"

fun mediaPicker(context: Context, id: Int): Intent =
    Intent(context, MediaPickerActivity::class.java).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)

fun mediaDefaultLabel(context: Context, id: Int): String? {
    val player = MediaProvider().prefs(context, id).getString(MEDIA_DEFAULT_PACKAGE, null) ?: return null
    return if (context.packageManager.getLaunchIntentForPackage(player) != null) mediaAppLabel(context, player) else null
}

internal fun mediaAppLabel(context: Context, appPackage: String): String? {
    val manager = context.packageManager
    return try {
        val app = manager.getApplicationInfo(appPackage, PackageManager.ApplicationInfoFlags.of(0))
        manager.getApplicationLabel(app).toString()
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }
}

internal fun activeMediaSessions(context: Context) = try {
    context.getSystemService(MediaSessionManager::class.java)
        .getActiveSessions(ComponentName(context, SessionListener::class.java))
        .sortedByDescending { it.playbackState?.state == PlaybackState.STATE_PLAYING }
} catch (_: SecurityException) {
    emptyList()
}

private data class PickerPlayerApp(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap?
)

class MediaPickerActivity : ComponentActivity() {
    private val manager by lazy { AppWidgetManager.getInstance(this) }
    private val provider = MediaProvider()
    private val widgetId by lazy {
        intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    }
    private val settings by lazy { provider.prefs(this, widgetId) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (!widgetExists()) {
            finish()
            return
        }
        val chosen = settings.getString(MEDIA_DEFAULT_PACKAGE, null)
        val activeTarget = intent.getStringExtra(EXTRA_MEDIA_TARGET_PACKAGE)?.takeIf { it.isNotBlank() }
        val openRequested = intent.action == MEDIA_OPEN
        if (savedInstanceState == null && openRequested) {
            val target = activeTarget ?: chosen
            if (target != null && launch(target)) {
                finish()
                return
            }
            if (activeTarget != null) {
                val controller = activeMediaSessions(this).firstOrNull { it.packageName == activeTarget }
                val sessionIntent = controller?.sessionActivity
                if (sessionIntent != null) {
                    val launched = runCatching {
                        val opts = ActivityOptions.makeBasic()
                            .setPendingIntentBackgroundActivityStartMode(
                                ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                            )
                        sessionIntent.send(this, 0, null, null, null, null, opts.toBundle())
                        true
                    }.getOrDefault(false)
                    if (launched) {
                        finish()
                        return
                    }
                }
            }
        }

        val appearance = WidgetThemeDefaults.readOrSeed(this, settings)
        val missingPlayer = openRequested && chosen != null && activeTarget == null

        setContent {
            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                MediaPickerScreen(
                    selectedPackage = chosen,
                    sessionPackage = settings.getString(MEDIA_SESSION_PACKAGE, null),
                    missingPlayer = missingPlayer,
                    onSelectDefaultApp = { pkg ->
                        if (!widgetExists()) {
                            finish()
                            return@MediaPickerScreen
                        }
                        if (pkg != null && packageManager.getLaunchIntentForPackage(pkg) == null) {
                            Toast.makeText(this, "This app is no longer available", Toast.LENGTH_SHORT).show()
                            return@MediaPickerScreen
                        }
                        // Clear any prior active-session pin so choosing Spotify takes effect immediately.
                        settings.edit()
                            .putString(MEDIA_DEFAULT_PACKAGE, pkg)
                            .remove(MEDIA_SESSION_PACKAGE)
                            .apply()
                        runCatching { manager.updateAppWidget(widgetId, provider.render(this, widgetId)) }
                        refresh(this, MediaProvider::class.java)
                        finish()
                    },
                    onSelectSessionSource = { sessionPkg ->
                        if (!widgetExists()) {
                            finish()
                            return@MediaPickerScreen
                        }
                        settings.edit().putString(MEDIA_SESSION_PACKAGE, sessionPkg).apply()
                        runCatching { manager.updateAppWidget(widgetId, provider.render(this, widgetId)) }
                        refresh(this, MediaProvider::class.java)
                    },
                    onOpenAppearance = {
                        startActivity(
                            Intent(this, AppearanceActivity::class.java)
                                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                        )
                    },
                    onBack = { finish() }
                )
            }
        }
    }

    private fun widgetExists(): Boolean =
        manager.getAppWidgetInfo(widgetId)?.provider == ComponentName(this, MediaProvider::class.java)

    private fun launch(appPackage: String): Boolean {
        val target = packageManager.getLaunchIntentForPackage(appPackage) ?: return false
        target.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            startActivity(target)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}

@Composable
private fun MediaPickerScreen(
    selectedPackage: String?,
    sessionPackage: String?,
    missingPlayer: Boolean,
    onSelectDefaultApp: (String?) -> Unit,
    onSelectSessionSource: (String?) -> Unit,
    onOpenAppearance: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var currentSessionOverride by remember(sessionPackage) { mutableStateOf(sessionPackage) }
    var showSessionDialog by remember { mutableStateOf(false) }

    val apps by produceState<List<PickerPlayerApp>>(initialValue = emptyList()) {
        value = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val collator = Collator.getInstance()
            val raw = pm.queryIntentActivities(launcher, PackageManager.ResolveInfoFlags.of(0))
                .map { it.activityInfo.packageName }
                .filter { it != context.packageName }
                .distinct()
                .map { pkg ->
                    val label = mediaAppLabel(context, pkg) ?: pkg
                    val icon = runCatching {
                        pm.getApplicationIcon(pkg).toBitmap(width = 96, height = 96).asImageBitmap()
                    }.getOrNull()
                    PickerPlayerApp(pkg, label, icon)
                }
                .sortedWith { a, b ->
                    collator.compare(a.label, b.label).takeIf { it != 0 } ?: a.packageName.compareTo(b.packageName)
                }
            val dupCounts = raw.groupingBy { it.label }.eachCount()
            raw.map { app ->
                if (dupCounts.getValue(app.label) > 1) app.copy(label = "${app.label} (${app.packageName})")
                else app
            }
        }
    }

    val liveSessions = remember {
        activeMediaSessions(context)
            .filter { it.packageName != "com.android.server.telecom" && it.playbackState?.state != null }
            .map { it.packageName }
            .distinct()
    }

    val filteredApps = remember(apps, query) {
        val clean = query.trim()
        if (clean.isEmpty()) apps
        else apps.filter {
            it.label.contains(clean, ignoreCase = true) || it.packageName.contains(clean, ignoreCase = true)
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
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Linked Music Player",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (missingPlayer) {
                            "Selected app is unavailable. Pick another player."
                        } else {
                            "Shown when idle and opened when tapping outside playback buttons."
                        },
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

            if (liveSessions.isNotEmpty() || currentSessionOverride != null) {
                OutlinedButton(
                    onClick = { showSessionDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val activeName = currentSessionOverride?.let { mediaAppLabel(context, it) ?: it } ?: "Automatic"
                    Text("Playback source: $activeName")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                placeholder = { Text("Search music app...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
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
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "auto_mode") {
                    val isAuto = selectedPackage == null
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isAuto) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (isAuto) 1.5.dp else 1.dp,
                            color = if (isAuto) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectDefaultApp(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto (Active Session)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Follow whichever media app starts playing",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = if (isAuto) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isAuto) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                items(filteredApps, key = { it.packageName }) { app ->
                    val selected = app.packageName == selectedPackage
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectDefaultApp(app.packageName) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                if (app.icon != null) {
                                    Image(
                                        bitmap = app.icon,
                                        contentDescription = app.label,
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Icon(Icons.Outlined.MusicNote, contentDescription = null, modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = app.packageName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = if (selected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSessionDialog) {
        val options = listOf<String?>(null) + liveSessions
        AlertDialog(
            onDismissRequest = { showSessionDialog = false },
            title = { Text("Playback source") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    options.forEach { pkg ->
                        val label = pkg?.let { mediaAppLabel(context, it) ?: it } ?: "Automatic"
                        val active = currentSessionOverride == pkg
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    currentSessionOverride = pkg
                                    showSessionDialog = false
                                    onSelectSessionSource(pkg)
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, modifier = Modifier.weight(1f))
                                if (active) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSessionDialog = false }) { Text("Close") }
            }
        )
    }
}
