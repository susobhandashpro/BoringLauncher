package com.susobhandash.boringlink.service

import android.content.ClipboardManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlink.BoringLinkApplication
import com.susobhandash.boringlink.core.model.PeerDevice
import com.susobhandash.boringlink.ui.theme.BoringLinkTheme
import kotlinx.coroutines.launch

/**
 * Brief focused trampoline launched by ClipboardTileService so Android 14+ grants primary
 * clipboard access without Shizuku or Accessibility permissions.
 */
class ClipboardDispatchActivity : ComponentActivity() {

    private var clipboardHandled = false
    private val clipTextState = mutableStateOf<String?>(null)
    private val focusReadyState = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = (application as BoringLinkApplication).manager
        val peers = manager.store.peers.value
        if (peers.isEmpty()) {
            Toast.makeText(this, "Pair a device in BoringLink first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        setContent {
            BoringLinkTheme {
                val focusReady by focusReadyState
                val clipText by clipTextState
                val scope = rememberCoroutineScope()
                var busy by remember { mutableStateOf(false) }

                if (focusReady && peers.size > 1 && !clipText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable { if (!busy) finish() },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                                .clickable(enabled = false) {},
                            shape = RoundedCornerShape(26.dp),
                            tonalElevation = 8.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Push Clipboard",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = clipText.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                peers.forEach { peer ->
                                    OutlinedButton(
                                        onClick = {
                                            if (busy) return@OutlinedButton
                                            busy = true
                                            scope.launch {
                                                val res = manager.sendClipboard(peer, clipText.orEmpty())
                                                val msg = if (res.isSuccess) {
                                                    "Clipboard sent to ${peer.name}"
                                                } else {
                                                    res.exceptionOrNull()?.message ?: "Send failed"
                                                }
                                                Toast.makeText(this@ClipboardDispatchActivity, msg, Toast.LENGTH_SHORT).show()
                                                finish()
                                            }
                                        },
                                        enabled = !busy,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(peer.name)
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TextButton(onClick = { finish() }, enabled = !busy) {
                                        Text("Cancel")
                                    }
                                    Button(
                                        onClick = {
                                            if (busy) return@Button
                                            busy = true
                                            scope.launch {
                                                var sent = 0
                                                peers.forEach { p ->
                                                    if (manager.sendClipboard(p, clipText.orEmpty()).isSuccess) sent++
                                                }
                                                Toast.makeText(
                                                    this@ClipboardDispatchActivity,
                                                    "Sent to $sent of ${peers.size} devices",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                finish()
                                            }
                                        },
                                        enabled = !busy
                                    ) {
                                        Text("Send to All")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || clipboardHandled) return
        clipboardHandled = true

        val cm = getSystemService(ClipboardManager::class.java)
        val text = cm?.primaryClip
            ?.takeIf { it.itemCount > 0 }
            ?.getItemAt(0)
            ?.coerceToText(this)
            ?.toString()
            ?.trim()

        if (text.isNullOrEmpty()) {
            Toast.makeText(this, "Clipboard is empty", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val manager = (application as BoringLinkApplication).manager
        val peers: List<PeerDevice> = manager.store.peers.value
        if (peers.size == 1) {
            val target = peers.first()
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main.immediate).launch {
                val res = manager.sendClipboard(target, text)
                val msg = if (res.isSuccess) {
                    "Clipboard sent to ${target.name}"
                } else {
                    res.exceptionOrNull()?.message ?: "Failed to send clipboard"
                }
                Toast.makeText(this@ClipboardDispatchActivity, msg, Toast.LENGTH_SHORT).show()
                finish()
            }
        } else {
            clipTextState.value = text
            focusReadyState.value = true
        }
    }
}
