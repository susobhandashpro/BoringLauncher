package com.susobhandash.boringlauncher.ui.folders

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.ui.components.ActionSheetQuickBar
import com.susobhandash.boringlauncher.ui.components.QuickBarAction

/**
 * Long-press context sheet for a folder with a fixed top bar (Move, Resize, Customize, Remove)
 * matching Widget and App sheets for muscle memory.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderActionSheet(
    folder: FolderEntity,
    canResizeOnHome: Boolean,
    onOpen: () -> Unit,
    onStartEdgeResize: () -> Unit,
    onCustomize: () -> Unit,
    onStartMove: () -> Unit,
    onDissolveFolder: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = folder.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            ActionSheetQuickBar(
                actions = listOf(
                    QuickBarAction(
                        icon = Icons.Outlined.OpenWith,
                        label = "Move",
                        onClick = {
                            onDismiss()
                            onStartMove()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.AspectRatio,
                        label = "Resize",
                        enabled = canResizeOnHome,
                        onClick = {
                            onDismiss()
                            onStartEdgeResize()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.Tune,
                        label = "Customize",
                        onClick = {
                            onDismiss()
                            onCustomize()
                        }
                    ),
                    QuickBarAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Remove",
                        destructive = true,
                        onClick = {
                            onDismiss()
                            onDissolveFolder()
                        }
                    )
                )
            )

            HorizontalDivider()

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        onDismiss()
                        onOpen()
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Open Folder",
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
