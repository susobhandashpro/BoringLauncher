package com.susobhandash.boringlauncher

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.susobhandash.boringlauncher.core.model.LinkNotesCodec
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferences
import com.susobhandash.boringlauncher.ui.theme.BoringTheme
import kotlinx.coroutines.launch

/**
 * Receives `ACTION_SEND` (`text/plain`) shares from browsers/apps and saves the URL + title
 * directly into BoringLauncher's persistent Link Notes widget store.
 */
class ShareLinkActivity : ComponentActivity() {

    private var activeShareIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        activeShareIntent = intent

        val app = application as BoringApplication
        val workspaceRepository = app.workspaceRepository

        setContent {
            val currentIntent = activeShareIntent ?: intent
            val rawText = remember(currentIntent) {
                currentIntent?.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            }
            val rawSubject = remember(currentIntent) {
                currentIntent?.getStringExtra(Intent.EXTRA_SUBJECT)?.trim()
                    ?: currentIntent?.getStringExtra(Intent.EXTRA_TITLE)?.trim()
                    ?: ""
            }
            val extractedUrl = remember(rawText) {
                LinkNotesCodec.extractHttpUrl(rawText).orEmpty()
            }
            val defaultTitle = remember(rawSubject, rawText, extractedUrl) {
                when {
                    rawSubject.isNotBlank() -> rawSubject
                    extractedUrl.isNotBlank() -> rawText.replace(extractedUrl, "").trim().ifBlank { extractedUrl }
                    else -> rawText.lineSequence().firstOrNull()?.trim().orEmpty().ifBlank { "Saved Link" }
                }
            }

            if (rawText.isBlank() && rawSubject.isBlank()) {
                finish()
                return@setContent
            }

            val openedAtMs = remember(currentIntent) { SystemClock.elapsedRealtime() }
            val preferences by app.preferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = LauncherPreferences()
            )

            var titleDraft by remember(currentIntent) { mutableStateOf(defaultTitle) }
            var urlDraft by remember(currentIntent) { mutableStateOf(extractedUrl) }
            var noteDraft by remember(currentIntent) {
                val leftover = if (extractedUrl.isNotBlank()) {
                    rawText.replace(extractedUrl, "").trim()
                } else {
                    rawText
                }
                mutableStateOf(
                    if (leftover != defaultTitle && leftover != rawSubject) leftover else ""
                )
            }
            var saving by remember(currentIntent) { mutableStateOf(false) }

            BackHandler(enabled = !saving) { finish() }

            BoringTheme(
                surfaceStyle = preferences.surfaceStyle,
                reducedEffects = preferences.reducedEffects,
                neonPrimaryArgb = preferences.neonPrimaryArgb,
                iconShapePreset = preferences.iconShape
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .imePadding()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!saving && SystemClock.elapsedRealtime() - openedAtMs >= 450L) {
                                    finish()
                                }
                            }
                        )
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Save to Link Notes",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Persisted locally as copyable notes & backed up in JSON.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            OutlinedTextField(
                                value = titleDraft,
                                onValueChange = { titleDraft = it },
                                singleLine = true,
                                label = { Text("Title") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = urlDraft,
                                onValueChange = { urlDraft = it },
                                singleLine = true,
                                label = { Text("URL") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = noteDraft,
                                onValueChange = { noteDraft = it },
                                minLines = 1,
                                maxLines = 3,
                                label = { Text("Note (optional)") },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    enabled = !saving,
                                    onClick = { finish() }
                                ) {
                                    Text("Cancel")
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Button(
                                    enabled = !saving && (titleDraft.isNotBlank() || urlDraft.isNotBlank()),
                                    onClick = {
                                        saving = true
                                        lifecycleScope.launch {
                                            workspaceRepository.saveLinkNote(
                                                title = titleDraft.ifBlank { urlDraft },
                                                url = urlDraft.ifBlank { null },
                                                sourceLabel = "Shared Link",
                                                note = noteDraft.ifBlank { null }
                                            )
                                            Toast.makeText(
                                                this@ShareLinkActivity,
                                                "Saved link to Link Notes",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            finish()
                                        }
                                    }
                                ) {
                                    Text(if (saving) "Saving…" else "Save Link")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        activeShareIntent = intent
    }
}
