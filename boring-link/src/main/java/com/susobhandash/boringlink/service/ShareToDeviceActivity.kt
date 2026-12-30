package com.susobhandash.boringlink.service

import android.content.Intent
import android.net.Uri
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
import com.susobhandash.boringlink.ui.theme.BoringLinkTheme
import kotlinx.coroutines.launch

/**
 * Android Share Sheet receiver allowing 1-tap sending of links, text, or files to any paired device.
 */
class ShareToDeviceActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val manager = (application as BoringLinkApplication).manager
        val peers = manager.store.peers.value
        if (peers.isEmpty()) {
            Toast.makeText(this, "Pair a device in BoringLink first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val sharedText = intent?.getStringExtra(Intent.EXTRA_TEXT)?.trim()?.takeIf { it.isNotEmpty() }
        val sharedUris: List<Uri> = when (intent?.action) {
            Intent.ACTION_SEND -> listOfNotNull(intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE -> intent.getParcelableArrayListExtra(Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> emptyList()
        }

        if (sharedText == null && sharedUris.isEmpty()) {
            Toast.makeText(this, "Nothing shareable found", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        val summaryText = when {
            sharedUris.size == 1 -> "1 file ready to send"
            sharedUris.size > 1 -> "${sharedUris.size} files ready to send"
            else -> sharedText.orEmpty()
        }

        setContent {
            BoringLinkTheme {
                val scope = rememberCoroutineScope()
                var busy by remember { mutableStateOf(false) }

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
                                text = "Send via BoringLink",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = summaryText,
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
                                            val result = if (sharedUris.isNotEmpty()) {
                                                manager.sendFiles(peer, sharedUris).map { "Sent $it file(s) to ${peer.name}" }
                                            } else {
                                                manager.sendTextOrLink(peer, sharedText.orEmpty()).map { "Sent to ${peer.name}" }
                                            }
                                            val msg = result.getOrElse { it.message ?: "Send failed" }
                                            Toast.makeText(this@ShareToDeviceActivity, msg, Toast.LENGTH_SHORT).show()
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
                                if (peers.size > 1) {
                                    Button(
                                        onClick = {
                                            if (busy) return@Button
                                            busy = true
                                            scope.launch {
                                                var okCount = 0
                                                peers.forEach { peer ->
                                                    val res = if (sharedUris.isNotEmpty()) {
                                                        manager.sendFiles(peer, sharedUris)
                                                    } else {
                                                        manager.sendTextOrLink(peer, sharedText.orEmpty())
                                                    }
                                                    if (res.isSuccess) okCount++
                                                }
                                                Toast.makeText(
                                                    this@ShareToDeviceActivity,
                                                    "Delivered to $okCount of ${peers.size} devices",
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
}
