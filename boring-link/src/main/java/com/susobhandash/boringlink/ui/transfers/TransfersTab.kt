package com.susobhandash.boringlink.ui.transfers

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.susobhandash.boringlink.core.model.MirroredNotificationItem
import com.susobhandash.boringlink.core.model.TransferDirection
import com.susobhandash.boringlink.core.model.TransferKind
import com.susobhandash.boringlink.data.BoringLinkManager
import com.susobhandash.boringlink.data.features.LinkNotificationHelper
import com.susobhandash.utilities.link.LinkNotificationPolicy
import com.susobhandash.utilities.link.MirroredNotifAction
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransfersTab(manager: BoringLinkManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val transfers by manager.store.transfers.collectAsStateWithLifecycle()
    val mirrored by manager.mirroredNotifications.collectAsStateWithLifecycle()

    var pendingReplyTarget by remember { mutableStateOf<Pair<MirroredNotificationItem, MirroredNotifAction>?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (mirrored.isNotEmpty()) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Mirrored Notifications (${mirrored.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(mirrored, key = { it.compositeId }) { item ->
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.postedAtEpochMs))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${item.appName}${if (item.title.isNotBlank()) " • ${item.title}" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$timeStr • ${item.peerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        if (item.text.isNotBlank()) {
                            Text(
                                text = item.text,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            item.actions.take(2).forEach { action ->
                                OutlinedButton(
                                    onClick = {
                                        if (action.hasRemoteInput) {
                                            pendingReplyTarget = item to action
                                        } else {
                                            scope.launch {
                                                val res = manager.triggerRemoteNotifAction(
                                                    peerDeviceId = item.peerDeviceId,
                                                    sourceKey = item.sourceKey,
                                                    actionId = action.id,
                                                    replyText = null
                                                )
                                                res.onFailure {
                                                    Toast.makeText(context, it.message ?: "Action failed", Toast.LENGTH_SHORT).show()
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Text(action.label)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        manager.triggerRemoteNotifAction(
                                            peerDeviceId = item.peerDeviceId,
                                            sourceKey = item.sourceKey,
                                            actionId = LinkNotificationPolicy.ACTION_DISMISS_ID,
                                            replyText = null
                                        )
                                    }
                                }
                            ) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent Activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                if (transfers.isNotEmpty()) {
                    TextButton(onClick = { manager.store.clearTransfers() }) {
                        Text("Clear")
                    }
                }
            }
        }

        if (transfers.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Links, clipboard handoffs, files, calls, SMS, and BoringLauncher sync events will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(transfers, key = { it.id }) { item ->
                val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(item.timestampEpochMs))
                val dirArrow = if (item.direction == TransferDirection.INCOMING) "↓" else "↑"
                val smsOtp = if (item.kind == TransferKind.SMS && item.detail.startsWith("OTP: ")) {
                    item.detail.removePrefix("OTP: ").substringBefore(" •").trim().takeIf { it.isNotEmpty() }
                } else null

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "$dirArrow ${item.title}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$timeStr • ${item.peerName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (item.detail.isNotBlank()) {
                            Text(
                                text = item.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (smsOtp != null) {
                                Button(
                                    onClick = {
                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                        cm?.setPrimaryClip(ClipData.newPlainText("OTP", smsOtp))
                                        Toast.makeText(context, "Copied OTP $smsOtp", Toast.LENGTH_SHORT).show()
                                    }
                                ) { Text("Copy OTP $smsOtp") }
                            }
                            if (item.kind in setOf(TransferKind.CLIPBOARD, TransferKind.LINK, TransferKind.TEXT, TransferKind.SMS) &&
                                item.detail.isNotBlank()
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val cm = context.getSystemService(ClipboardManager::class.java)
                                        cm?.setPrimaryClip(ClipData.newPlainText("BoringLink", item.detail))
                                        Toast.makeText(context, "Copied", Toast.LENGTH_SHORT).show()
                                    }
                                ) { Text("Copy") }
                            }
                            LinkNotificationHelper.extractHttpUrlOrNull(item.detail)?.let { url ->
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                ) { Text("Open URL") }
                            }
                            item.savedUri?.let { uriStr ->
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(uriStr))
                                                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    }
                                ) { Text("Open File") }
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    pendingReplyTarget?.let { (notif, action) ->
        var replyDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { pendingReplyTarget = null },
            title = { Text("${action.label} (${notif.appName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = notif.text.ifBlank { notif.title },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    OutlinedTextField(
                        value = replyDraft,
                        onValueChange = { replyDraft = it },
                        label = { Text("Reply text") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val txt = replyDraft.trim()
                        pendingReplyTarget = null
                        if (txt.isNotEmpty()) {
                            scope.launch {
                                val res = manager.triggerRemoteNotifAction(
                                    peerDeviceId = notif.peerDeviceId,
                                    sourceKey = notif.sourceKey,
                                    actionId = action.id,
                                    replyText = txt
                                )
                                Toast.makeText(
                                    context,
                                    res.fold(
                                        onSuccess = { "Reply sent via ${notif.peerName}" },
                                        onFailure = { it.message ?: "Reply failed" }
                                    ),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    },
                    enabled = replyDraft.isNotBlank()
                ) { Text("Send Reply") }
            },
            dismissButton = {
                TextButton(onClick = { pendingReplyTarget = null }) { Text("Cancel") }
            }
        )
    }
}
