package com.susobhandash.boringwidgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.text.Layout
import android.util.LruCache
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

private const val PREF_PHOTO_CONFIG = "photo_slider_config"

internal data class PhotoItemRef(
    val uri: Uri,
    val name: String
)

internal object PhotoFolderLoader {
    private val imageCache = LruCache<String, Bitmap>(12)

    fun listPhotos(context: Context, treeUriString: String?): List<PhotoItemRef> {
        if (treeUriString.isNullOrBlank()) return emptyList()
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return emptyList()
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull() ?: return emptyList()
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)
        val out = mutableListOf<PhotoItemRef>()
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        runCatching {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeCol = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (cursor.moveToNext()) {
                    val mime = cursor.getString(mimeCol).orEmpty()
                    if (mime.startsWith("image/")) {
                        val childId = cursor.getString(idCol)
                        val name = cursor.getString(nameCol).orEmpty()
                        val uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, childId)
                        out += PhotoItemRef(uri, name)
                    }
                }
            }
        }
        return out.sortedBy { it.name.lowercase() }
    }

    fun folderDisplayName(context: Context, treeUri: Uri): String {
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
        val fallback = docId?.substringAfterLast(':')?.substringAfterLast('/')?.ifBlank { "Photos" } ?: "Photos"
        return runCatching {
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null
            )?.use { c ->
                if (c.moveToFirst()) c.getString(0)?.takeIf { it.isNotBlank() } else null
            } ?: fallback
        }.getOrDefault(fallback)
    }

    fun loadRoundedWidgetPhoto(
        context: Context,
        uri: Uri,
        targetW: Int,
        targetH: Int,
        fitCrop: Boolean,
        cornerPx: Float
    ): Bitmap? {
        val key = "$uri|${targetW}x$targetH|$fitCrop|${cornerPx.roundToInt()}"
        imageCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        val decoded = decodeSampled(context, uri, targetW.coerceAtLeast(180), targetH.coerceAtLeast(180)) ?: return null
        val out = Bitmap.createBitmap(targetW.coerceAtLeast(64), targetH.coerceAtLeast(64), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val rect = RectF(0f, 0f, out.width.toFloat(), out.height.toFloat())
        canvas.drawRoundRect(rect, cornerPx, cornerPx, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

        val srcW = decoded.width.toFloat().coerceAtLeast(1f)
        val srcH = decoded.height.toFloat().coerceAtLeast(1f)
        val dstW = out.width.toFloat()
        val dstH = out.height.toFloat()
        if (fitCrop) {
            val scale = maxOf(dstW / srcW, dstH / srcH)
            val drawnW = srcW * scale
            val drawnH = srcH * scale
            val left = (dstW - drawnW) / 2f
            val top = (dstH - drawnH) / 2f
            canvas.drawBitmap(decoded, null, RectF(left, top, left + drawnW, top + drawnH), paint)
        } else {
            val bg = Paint().apply { color = 0xFF0E131B.toInt() }
            canvas.drawRect(rect, bg)
            val scale = minOf(dstW / srcW, dstH / srcH)
            val drawnW = srcW * scale
            val drawnH = srcH * scale
            val left = (dstW - drawnW) / 2f
            val top = (dstH - drawnH) / 2f
            canvas.drawBitmap(decoded, null, RectF(left, top, left + drawnW, top + drawnH), paint)
        }
        imageCache.put(key, out)
        return out
    }

    fun decodeSampled(context: Context, uri: Uri, maxW: Int, maxH: Int): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val srcW = info.size.width.coerceAtLeast(1)
            val srcH = info.size.height.coerceAtLeast(1)
            val ratio = maxOf(srcW.toFloat() / maxW.coerceAtLeast(1), srcH.toFloat() / maxH.coerceAtLeast(1))
            if (ratio > 1f) {
                decoder.setTargetSize(
                    (srcW / ratio).roundToInt().coerceAtLeast(1),
                    (srcH / ratio).roundToInt().coerceAtLeast(1)
                )
            }
        }
    }.getOrNull()

    fun drawPlaceholderArtwork(widthPx: Int, heightPx: Int, cornerPx: Float, accent: Int): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(120)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val clip = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, w.toFloat(), h.toFloat())
        canvas.drawRoundRect(rect, cornerPx, cornerPx, clip)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            shader = LinearGradient(
                0f,
                0f,
                w.toFloat(),
                h.toFloat(),
                intArrayOf(0xFF19273D.toInt(), (accent and 0x00FFFFFF) or 0x66000000, 0xFF101722.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, paint)
        return bmp
    }
}

internal object PhotoSliderWork {
    private const val WORK_NAME = "boringwidgets_photo_slider_cycle"

    fun sync(context: Context) {
        val app = context.applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val provider = PhotoSliderProvider()
        val ids = manager.getAppWidgetIds(ComponentName(app, PhotoSliderProvider::class.java))
        val minInterval = ids.map { id ->
            PhotoSliderConfig.decode(provider.prefs(app, id).getString(PREF_PHOTO_CONFIG, null)).intervalMinutes
        }.filter { it > 0 }.minOrNull()

        val wm = WorkManager.getInstance(app)
        if (minInterval == null) {
            wm.cancelUniqueWork(WORK_NAME)
        } else {
            val mins = minInterval.toLong().coerceAtLeast(15L)
            wm.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<PhotoCycleWorker>(mins, TimeUnit.MINUTES).build()
            )
        }
    }
}

class PhotoCycleWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext
        val manager = AppWidgetManager.getInstance(app)
        val provider = PhotoSliderProvider()
        val ids = manager.getAppWidgetIds(ComponentName(app, PhotoSliderProvider::class.java))
        var changed = false
        ids.forEach { id ->
            val state = provider.prefs(app, id)
            val cfg = PhotoSliderConfig.decode(state.getString(PREF_PHOTO_CONFIG, null))
            if (cfg.intervalMinutes > 0 && !cfg.folderUri.isNullOrBlank()) {
                val photos = PhotoFolderLoader.listPhotos(app, cfg.folderUri)
                if (photos.isNotEmpty()) {
                    val nextIdx = PhotoSliderConfig.wrapIndex(cfg.currentIndex, +1, photos.size)
                    state.edit()
                        .putString(
                            PREF_PHOTO_CONFIG,
                            cfg.copy(currentIndex = nextIdx, currentUri = photos[nextIdx].uri.toString()).encode()
                        )
                        .apply()
                    changed = true
                }
            }
        }
        if (changed) refresh(app, PhotoSliderProvider::class.java)
        return Result.success()
    }
}

class PhotoSliderProvider : LabProvider() {
    override fun act(context: Context, id: Int, action: String) {
        val delta = when (action) {
            "prev" -> -1
            "next" -> +1
            else -> return
        }
        val state = prefs(context, id)
        val cfg = PhotoSliderConfig.decode(state.getString(PREF_PHOTO_CONFIG, null))
        val photos = PhotoFolderLoader.listPhotos(context, cfg.folderUri)
        if (photos.isEmpty()) return
        val currentIdx = cfg.currentUri?.let { cur -> photos.indexOfFirst { it.uri.toString() == cur } }
            ?.takeIf { it >= 0 } ?: cfg.currentIndex.coerceIn(0, photos.lastIndex)
        val nextIdx = PhotoSliderConfig.wrapIndex(currentIdx, delta, photos.size)
        val updated = cfg.copy(currentIndex = nextIdx, currentUri = photos[nextIdx].uri.toString())
        state.edit().putString(PREF_PHOTO_CONFIG, updated.encode()).apply()
    }

    override fun render(context: Context, id: Int): RemoteViews {
        val style = widgetStyle(context, id)
        val state = prefs(context, id)
        val cfg = PhotoSliderConfig.decode(state.getString(PREF_PHOTO_CONFIG, null))
        val isPreview = context is PreviewContext
        val photos = if (cfg.folderUri.isNullOrBlank()) emptyList() else PhotoFolderLoader.listPhotos(context, cfg.folderUri)
        val configureTap = activityTap(context, id, PhotoSliderActivity::class.java, requestSalt = 41)
        val viewTap = activityTap(context, id, PhotoViewerActivity::class.java, requestSalt = 42)
        val prevTap = if (photos.size > 1) click(context, id, "prev") else configureTap
        val nextTap = if (photos.size > 1) click(context, id, "next") else configureTap

        fun buildVariant(fallbackW: Float, fallbackH: Float): RemoteViews {
            val wDp = if (isPreview) fallbackW else style.targetWidthDp.coerceAtLeast(fallbackW * 0.8f)
            val hDp = if (isPreview) fallbackH else style.targetHeightDp.coerceAtLeast(fallbackH * 0.8f)
            val tiny = wDp < 105f || hDp < 84f
            val rv = RemoteViews(context.packageName, R.layout.widget_photo_slider)
            style.paint(rv, widthDp = wDp, heightDp = hDp)

            val density = context.resources.displayMetrics.density
            val pxW = (wDp * density).roundToInt().coerceIn(120, 620)
            val pxH = (hDp * density).roundToInt().coerceIn(120, 620)
            val cornerPx = (minOf(wDp, hDp) * 0.14f).coerceIn(14f, 24f) * density

            if (photos.isEmpty()) {
                if (isPreview) {
                    val sampleBmp = PhotoFolderLoader.drawPlaceholderArtwork(pxW, pxH, cornerPx, style.accent)
                    rv.setViewVisibility(R.id.photo_image, View.VISIBLE)
                    rv.setImageViewBitmap(R.id.photo_image, sampleBmp)
                    rv.setViewVisibility(R.id.photo_empty_box, View.VISIBLE)
                    rv.setViewVisibility(R.id.photo_caption_bar, View.GONE)
                    rv.setViewVisibility(R.id.photo_zone_prev, View.GONE)
                    rv.setViewVisibility(R.id.photo_zone_center, View.GONE)
                    rv.setViewVisibility(R.id.photo_zone_next, View.GONE)
                } else {
                    rv.setViewVisibility(R.id.photo_image, View.GONE)
                    rv.setViewVisibility(R.id.photo_empty_box, View.VISIBLE)
                    rv.setViewVisibility(R.id.photo_caption_bar, View.GONE)
                    rv.setViewVisibility(R.id.photo_zone_prev, View.GONE)
                    rv.setViewVisibility(R.id.photo_zone_center, View.GONE)
                    rv.setViewVisibility(R.id.photo_zone_next, View.GONE)
                    rv.setOnClickPendingIntent(R.id.photo_root, configureTap)
                }
                style.setFontText(
                    rv = rv,
                    imgViewId = R.id.photo_empty_title,
                    text = if (tiny) "Photos" else "Photo Slider",
                    role = FontRole.DISPLAY,
                    color = style.ink,
                    sizeSp = if (tiny) 13f else 15.5f,
                    maxWidthDp = (wDp.toInt() - 28).coerceIn(60, 220),
                    align = Layout.Alignment.ALIGN_CENTER,
                    bold = true
                )
                rv.setViewVisibility(R.id.photo_empty_sub, if (tiny) View.GONE else View.VISIBLE)
                if (!tiny) {
                    style.setFontText(
                        rv = rv,
                        imgViewId = R.id.photo_empty_sub,
                        text = if (cfg.folderUri.isNullOrBlank()) "Tap to pick photo folder" else "No images in folder",
                        role = FontRole.BODY,
                        color = style.secondary,
                        sizeSp = 12f,
                        maxWidthDp = (wDp.toInt() - 28).coerceIn(80, 220),
                        align = Layout.Alignment.ALIGN_CENTER
                    )
                }
                return rv
            }

            val idx = cfg.currentUri?.let { cur -> photos.indexOfFirst { it.uri.toString() == cur } }
                ?.takeIf { it >= 0 } ?: cfg.currentIndex.coerceIn(0, photos.lastIndex)
            val currentPhoto = photos[idx]
            val photoBmp = PhotoFolderLoader.loadRoundedWidgetPhoto(
                context = context,
                uri = currentPhoto.uri,
                targetW = pxW,
                targetH = pxH,
                fitCrop = cfg.fitCrop,
                cornerPx = cornerPx
            )
            rv.setViewVisibility(R.id.photo_empty_box, View.GONE)
            rv.setViewVisibility(R.id.photo_image, View.VISIBLE)
            if (photoBmp != null) rv.setImageViewBitmap(R.id.photo_image, photoBmp)

            rv.setViewVisibility(R.id.photo_caption_bar, if (tiny) View.GONE else View.VISIBLE)
            if (!tiny) {
                rv.bgTint(R.id.photo_caption_pill, 0x990B1018.toInt())
                style.setFontText(
                    rv = rv,
                    imgViewId = R.id.photo_caption_text,
                    text = "${cfg.folderName ?: "Photos"} · ${idx + 1}/${photos.size}",
                    role = FontRole.BODY,
                    color = 0xFFFFFFFF.toInt(),
                    sizeSp = 11f,
                    maxWidthDp = (wDp.toInt() - 68).coerceIn(60, 200),
                    bold = false
                )
                rv.tint(R.id.photo_settings_btn, 0xFFFFFFFF.toInt())
                rv.setOnClickPendingIntent(R.id.photo_settings_btn, configureTap)
            }

            if (tiny) {
                rv.setViewVisibility(R.id.photo_zone_prev, View.GONE)
                rv.setViewVisibility(R.id.photo_zone_center, View.GONE)
                rv.setViewVisibility(R.id.photo_zone_next, View.GONE)
                rv.setOnClickPendingIntent(R.id.photo_root, nextTap)
            } else {
                rv.setViewVisibility(R.id.photo_zone_prev, View.VISIBLE)
                rv.setViewVisibility(R.id.photo_zone_center, View.VISIBLE)
                rv.setViewVisibility(R.id.photo_zone_next, View.VISIBLE)
                rv.setOnClickPendingIntent(R.id.photo_zone_prev, prevTap)
                rv.setContentDescription(R.id.photo_zone_prev, "Previous photo")
                rv.setOnClickPendingIntent(R.id.photo_zone_center, viewTap)
                rv.setContentDescription(R.id.photo_zone_center, "View photo full screen")
                rv.setOnClickPendingIntent(R.id.photo_zone_next, nextTap)
                rv.setContentDescription(R.id.photo_zone_next, "Next photo")
            }
            return rv
        }

        return style.variants(
            mapOf(
                SizeF(56f, 56f) to buildVariant(64f, 64f),
                SizeF(140f, 100f) to buildVariant(170f, 128f),
                SizeF(220f, 170f) to buildVariant(250f, 190f)
            )
        )
    }
}

class PhotoSliderActivity : ComponentActivity() {
    private val id by lazy { intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) }
    private val manager by lazy { AppWidgetManager.getInstance(this) }
    private val provider = PhotoSliderProvider()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (id <= 0 || manager.getAppWidgetInfo(id)?.provider != ComponentName(this, PhotoSliderProvider::class.java)) {
            finish()
            return
        }
        val state = provider.prefs(this, id)
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)
        setContent {
            var config by remember { mutableStateOf(PhotoSliderConfig.decode(state.getString(PREF_PHOTO_CONFIG, null))) }
            var photoCount by remember(config.folderUri) {
                mutableIntStateOf(PhotoFolderLoader.listPhotos(this, config.folderUri).size)
            }

            fun persist(next: PhotoSliderConfig) {
                config = next
                state.edit().putString(PREF_PHOTO_CONFIG, next.encode()).apply()
                PhotoSliderWork.sync(this)
                refresh(this, PhotoSliderProvider::class.java)
            }

            val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
                if (uri != null) {
                    runCatching {
                        contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val folderName = PhotoFolderLoader.folderDisplayName(this, uri)
                    val list = PhotoFolderLoader.listPhotos(this, uri.toString())
                    photoCount = list.size
                    persist(
                        config.copy(
                            folderUri = uri.toString(),
                            folderName = folderName,
                            currentIndex = 0,
                            currentUri = list.firstOrNull()?.uri?.toString()
                        )
                    )
                }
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
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                            }
                            Text(
                                text = "Photo Slider",
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = {
                                startActivity(
                                    Intent(this@PhotoSliderActivity, AppearanceActivity::class.java)
                                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                )
                            }) {
                                Icon(Icons.Outlined.Palette, contentDescription = "Widget appearance")
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Local photo folder", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = if (config.folderUri.isNullOrBlank()) {
                                        "No folder chosen yet. Pick any image folder on your device."
                                    } else {
                                        "${config.folderName ?: "Selected folder"} · $photoCount photo${if (photoCount == 1) "" else "s"}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(onClick = { folderPicker.launch(null) }) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(if (config.folderUri.isNullOrBlank()) "Choose photo folder" else "Change folder")
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Auto-cycle interval", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "Tap the left/right edges of the widget anytime to switch photos manually.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        0 to "Manual",
                                        15 to "15 min",
                                        30 to "30 min",
                                        60 to "1 hour",
                                        1440 to "Daily"
                                    ).forEach { (mins, label) ->
                                        FilterChip(
                                            selected = config.intervalMinutes == mins,
                                            onClick = { persist(config.copy(intervalMinutes = mins)) },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { persist(config.copy(fitCrop = !config.fitCrop)) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Fill card (center crop)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "Off fits the whole image inside the card.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = config.fitCrop,
                                    onCheckedChange = { persist(config.copy(fitCrop = it)) }
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Button(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) {
                            Text("Done")
                        }
                    }
                }
            }
        }
    }
}

class PhotoViewerActivity : ComponentActivity() {
    private val id by lazy { intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) }
    private val provider = PhotoSliderProvider()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (id <= 0) {
            finish()
            return
        }
        val state = provider.prefs(this, id)
        val cfg = PhotoSliderConfig.decode(state.getString(PREF_PHOTO_CONFIG, null))
        val photos = PhotoFolderLoader.listPhotos(this, cfg.folderUri)
        if (photos.isEmpty()) {
            startActivity(
                Intent(this, PhotoSliderActivity::class.java)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            )
            finish()
            return
        }
        val initialIdx = cfg.currentUri?.let { cur -> photos.indexOfFirst { it.uri.toString() == cur } }
            ?.takeIf { it >= 0 } ?: cfg.currentIndex.coerceIn(0, photos.lastIndex)
        val appearance = WidgetThemeDefaults.readOrSeed(this, state)

        setContent {
            val pagerState = rememberPagerState(initialPage = initialIdx, pageCount = { photos.size })
            BoringWidgetsTheme(
                look = appearance.theme,
                polarity = appearance.polarity,
                fontPreset = appearance.fontPreset,
                neonAccentArgb = appearance.accent
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                            .navigationBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { finish() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
                            }
                            Text(
                                text = photos.getOrNull(pagerState.currentPage)?.name ?: "Photo",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${pagerState.currentPage + 1} / ${photos.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFB8C2D1),
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }

                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) { page ->
                            val item = photos[page]
                            val bmp by produceState<Bitmap?>(initialValue = null, key1 = item.uri) {
                                value = withContext(Dispatchers.IO) {
                                    PhotoFolderLoader.decodeSampled(this@PhotoViewerActivity, item.uri, 1600, 1600)
                                }
                            }
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp!!.asImageBitmap(),
                                        contentDescription = item.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Text("Loading...", color = Color(0xFFA0AABB))
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(onClick = {
                                val chosen = photos[pagerState.currentPage]
                                state.edit().putString(
                                    PREF_PHOTO_CONFIG,
                                    cfg.copy(currentIndex = pagerState.currentPage, currentUri = chosen.uri.toString()).encode()
                                ).apply()
                                refresh(this@PhotoViewerActivity, PhotoSliderProvider::class.java)
                                finish()
                            }) {
                                Text("Keep on widget")
                            }
                            OutlinedButton(onClick = {
                                startActivity(
                                    Intent(this@PhotoViewerActivity, PhotoSliderActivity::class.java)
                                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
                                )
                                finish()
                            }) {
                                Text("Folder settings")
                            }
                        }
                    }
                }
            }
        }
    }
}
