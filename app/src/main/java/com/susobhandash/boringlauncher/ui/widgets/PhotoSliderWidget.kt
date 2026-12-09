package com.susobhandash.boringlauncher.ui.widgets

import android.content.Context
import android.content.Intent
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperPlanner
import com.susobhandash.boringlauncher.ui.theme.BoringThemeTokens
import com.susobhandash.boringlauncher.ui.theme.FrostedGlassBackdropLayer
import com.susobhandash.boringlauncher.ui.theme.ProvideFrostedSurfaceContrast
import com.susobhandash.boringlauncher.ui.theme.rememberFrostedLayerState
import com.susobhandash.boringlauncher.ui.theme.rememberResolvedSurfaceTokensAndBrushes
import com.susobhandash.boringlauncher.ui.theme.rememberSurfaceBrushes
import com.susobhandash.boringlauncher.ui.theme.tactilePressScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlin.math.max

enum class PhotoSlideTransition(val displayName: String) {
    FADE("Crossfade"),
    SLIDE("Slide"),
    ZOOM("Zoom Drift")
}

data class PhotoSliderConfig(
    val folderUri: String? = null,
    val folderName: String? = null,
    val transition: PhotoSlideTransition = PhotoSlideTransition.FADE,
    val intervalSeconds: Int = 8,
    val transparentBackground: Boolean = false
) {
    fun toJson(): String {
        return buildString {
            append('{')
            append("\"folderUri\":\"").append(escapeJson(folderUri.orEmpty())).append("\",")
            append("\"folderName\":\"").append(escapeJson(folderName.orEmpty())).append("\",")
            append("\"transition\":\"").append(transition.name).append("\",")
            append("\"intervalSec\":").append((if (intervalSeconds == 0) 0 else intervalSeconds.coerceIn(3, 60))).append(',')
            append("\"transparentBg\":").append(transparentBackground)
            append('}')
        }
    }

    companion object {
        private val stringFieldRegex = Regex(""""([^"]+)"\s*:\s*"((?:\\.|[^"\\])*)"""")
        private val scalarFieldRegex = Regex(""""([^"]+)"\s*:\s*(true|false|-?\d+)""")

        fun parse(raw: String?): PhotoSliderConfig {
            if (raw.isNullOrBlank()) return PhotoSliderConfig()
            val trimmed = raw.trim()
            if (!trimmed.startsWith('{') || !trimmed.endsWith('}')) return PhotoSliderConfig()

            val strings = mutableMapOf<String, String>()
            stringFieldRegex.findAll(trimmed).forEach { match ->
                strings[match.groupValues[1]] = unescapeJson(match.groupValues[2])
            }
            val scalars = mutableMapOf<String, String>()
            scalarFieldRegex.findAll(trimmed).forEach { match ->
                scalars[match.groupValues[1]] = match.groupValues[2]
            }

            val transition = PhotoSlideTransition.entries
                .firstOrNull { it.name == strings["transition"] }
                ?: PhotoSlideTransition.FADE
            val interval = scalars["intervalSec"]?.toIntOrNull()?.let { if (it == 0) 0 else it.coerceIn(3, 60) } ?: 8
            val transparent = scalars["transparentBg"]?.toBooleanStrictOrNull() ?: false

            return PhotoSliderConfig(
                folderUri = strings["folderUri"]?.takeIf { it.isNotBlank() },
                folderName = strings["folderName"]?.takeIf { it.isNotBlank() },
                transition = transition,
                intervalSeconds = interval,
                transparentBackground = transparent
            )
        }

        private fun escapeJson(value: String): String = buildString(value.length) {
            for (ch in value) {
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }

        private fun unescapeJson(value: String): String = buildString(value.length) {
            var i = 0
            while (i < value.length) {
                val ch = value[i]
                if (ch == '\\' && i + 1 < value.length) {
                    when (val next = value[i + 1]) {
                        '\\', '"', '/' -> append(next)
                        'n' -> append('\n')
                        'r' -> append('\r')
                        't' -> append('\t')
                        else -> append(next)
                    }
                    i += 2
                } else {
                    append(ch)
                    i += 1
                }
            }
        }
    }
}

/**
 * Resizable home screen Photo Slider widget reading images from any persisted SAF folder
 * with customizable transitions (Fade / Slide / Zoom Drift) and slide duration.
 */
@Composable
fun PhotoSliderWidgetCard(
    config: PhotoSliderConfig,
    isMoveSource: Boolean,
    onChooseFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val frostedState = if (!config.transparentBackground) rememberFrostedLayerState() else null
    val (_, brushes) = rememberResolvedSurfaceTokensAndBrushes(frostedState)
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(24.dp)

    val imageUris by produceState<List<String>>(
        initialValue = emptyList(),
        key1 = config.folderUri
    ) {
        val uriStr = config.folderUri
        value = if (uriStr.isNullOrBlank()) {
            emptyList()
        } else {
            withContext(Dispatchers.IO) { queryFolderImages(context, uriStr) }
        }
    }

    var currentIndex by remember(imageUris) { mutableIntStateOf(0) }
    var slideDirection by remember(imageUris) { mutableIntStateOf(1) }
    fun advance(direction: Int) {
        if (imageUris.size > 1) {
            slideDirection = direction
            currentIndex = (currentIndex + direction + imageUris.size) % imageUris.size
        }
    }
    fun openCurrentPhoto() {
        val photo = imageUris.getOrNull(currentIndex) ?: return
        val uri = Uri.parse(photo)
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, context.contentResolver.getType(uri) ?: "image/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        }.onFailure {
            Toast.makeText(context, "No image viewer could open this photo", Toast.LENGTH_SHORT).show()
        }
    }
    // A manual change starts a fresh dwell. Zero is genuinely manual: no timer.
    LaunchedEffect(imageUris, config.intervalSeconds, currentIndex) {
        if (imageUris.size <= 1 || config.intervalSeconds == 0) return@LaunchedEffect
        delay(config.intervalSeconds.coerceIn(3, 60) * 1000L)
        advance(1)
    }

    val currentUri = imageUris.getOrNull(currentIndex)
    val bitmapCache = remember(config.folderUri) { mutableMapOf<String, ImageBitmap>() }
    val currentBitmap by produceState<ImageBitmap?>(
        initialValue = currentUri?.let { bitmapCache[it] },
        key1 = currentUri
    ) {
        if (currentUri == null) {
            value = null
            return@produceState
        }
        bitmapCache[currentUri]?.let {
            value = it
            return@produceState
        }
        val decoded = withContext(Dispatchers.IO) { decodeSlideBitmap(context, currentUri) }
        if (decoded != null) {
            if (bitmapCache.size >= 8) {
                bitmapCache.keys.firstOrNull()?.let { bitmapCache.remove(it) }
            }
            bitmapCache[currentUri] = decoded
        }
        value = decoded
    }

    Box(
        modifier = modifier
            .padding(3.dp)
            .tactilePressScale(interactionSource, pressedScale = 0.97f)
            .clip(shape)
    ) {
        if (frostedState != null) {
            FrostedGlassBackdropLayer(
                modifier = Modifier.matchParentSize(),
                panel = true,
                state = frostedState
            )
        }
        val innerContent: @Composable () -> Unit = {
            val tokens = BoringThemeTokens.surfaces
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (config.transparentBackground) {
                            Modifier.background(Color.Transparent)
                        } else {
                            Modifier.background(brushes.cardFill)
                        }
                    )
                    .then(
                        when {
                            isMoveSource -> Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                            config.transparentBackground -> Modifier
                            else -> Modifier.border(1.dp, brushes.cardBorder, shape)
                        }
                    )
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction("Previous photo") { advance(-1); true },
                            CustomAccessibilityAction("Next photo") { advance(1); true },
                            CustomAccessibilityAction("Open current photo") { openCurrentPhoto(); true }
                        )
                    }
                    .pointerInput(imageUris) {
                        detectTapGestures(
                            onTap = { position ->
                                if (imageUris.isEmpty()) onChooseFolder()
                                else advance(if (position.x < size.width / 2f) -1 else 1)
                            },
                            onDoubleTap = { openCurrentPhoto() }
                        )
                    }
            ) {
                if (config.folderUri == null || imageUris.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = tokens.badgeContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onChooseFolder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoLibrary,
                                    contentDescription = "Choose photo folder",
                                    tint = tokens.badgeContent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (config.folderUri == null) "Choose Photo Folder" else "Change Empty Folder",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.badgeContent,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = "Hold widget for transition & duration",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedOnOverlay,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
            AnimatedContent(
                targetState = currentBitmap,
                transitionSpec = {
                    when (config.transition) {
                        PhotoSlideTransition.FADE ->
                            fadeIn(tween(650)) togetherWith fadeOut(tween(650))
                        PhotoSlideTransition.SLIDE ->
                            (slideInHorizontally(tween(480)) { it * slideDirection / 2 } + fadeIn(tween(420))) togetherWith
                                (slideOutHorizontally(tween(480)) { -it * slideDirection / 2 } + fadeOut(tween(380)))
                        PhotoSlideTransition.ZOOM ->
                            (scaleIn(tween(700), initialScale = 1.12f) + fadeIn(tween(600))) togetherWith
                                (scaleOut(tween(600), targetScale = 0.94f) + fadeOut(tween(500)))
                    }
                },
                label = "photoSliderTransition",
                modifier = Modifier.fillMaxSize()
            ) { bmp ->
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = config.folderName ?: "Photo slide",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            if (imageUris.size > 1) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Black.copy(alpha = 0.44f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${currentIndex + 1}/${imageUris.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
        }
        }
        if (frostedState != null) {
            ProvideFrostedSurfaceContrast(frostedState.plan, innerContent)
        } else {
            innerContent()
        }
    }
}

private fun queryFolderImages(context: Context, treeUriString: String): List<String> {
    val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return emptyList()
    val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return emptyList()
    val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, rootDocId)
    val projection = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE
    )
    val out = mutableListOf<String>()
    runCatching {
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
            while (cursor.moveToNext()) {
                val docId = if (idCol >= 0) cursor.getString(idCol) else continue
                val name = if (nameCol >= 0) cursor.getString(nameCol).orEmpty() else ""
                val mime = if (mimeCol >= 0) cursor.getString(mimeCol) else null
                if (mime != DocumentsContract.Document.MIME_TYPE_DIR &&
                    WallpaperPlanner.isSupportedImage(name, mime)
                ) {
                    out += DocumentsContract.buildDocumentUriUsingTree(treeUri, docId).toString()
                }
            }
        }
    }
    return out
}

private fun decodeSlideBitmap(context: Context, uriString: String): ImageBitmap? {
    return runCatching {
        val uri = Uri.parse(uriString)
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        val bmp: Bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val maxSide = max(info.size.width, info.size.height)
            if (maxSide > 1280) {
                val scale = 1280f / maxSide.toFloat()
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }
        bmp.asImageBitmap()
    }.getOrNull()
}
