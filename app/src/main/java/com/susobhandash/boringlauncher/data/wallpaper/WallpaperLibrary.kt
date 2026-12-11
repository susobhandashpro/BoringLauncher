package com.susobhandash.boringlauncher.data.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.AtomicFile
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class SavedWallpaper(val id: String, val title: String, val favourite: Boolean)
data class WallpaperLibraryState(
    val currentId: String? = null,
    val previousId: String? = null,
    val entries: List<SavedWallpaper> = emptyList(),
    val appliedSystemId: Int = -1,
    val appliedTargetFlags: Int = 1
) {
    val currentFavourite: Boolean get() = entries.any { it.id == currentId && it.favourite }
    val favourites: List<SavedWallpaper> get() = entries.filter { it.favourite }
}

/** Private, bounded image library. Provider URIs may mutate; copies preserve actual applied pixels.
 * No database/schema or JSON-backup changes. Index commits atomically before obsolete files prune.
 */
class WallpaperLibrary(context: Context) {
    private val directory = File(context.noBackupFilesDir, "wallpaper-library")
    private val index = AtomicFile(File(directory, "index.json"))
    private val mutex = Mutex()
    private var loaded = false
    private val mutableState = MutableStateFlow(WallpaperLibraryState())
    val state = mutableState.asStateFlow()
    private val mutableProblem = MutableStateFlow<String?>(null)
    val problem = mutableProblem.asStateFlow()
    private val thumbnailCache = LruCache<String, ImageBitmap>(MAX_FAVOURITES + 4)

    suspend fun load() = withContext(Dispatchers.IO) {
        mutex.withLock {
            try { loadLocked() }
            catch (error: Exception) { mutableProblem.value = error.message ?: "Cannot read saved wallpapers" }
        }
    }

    private fun loadLocked() {
        if (loaded) return
        directory.mkdirs()
        val hasIndex = index.baseFile.exists() || File(directory, "index.json.bak").exists()
        val read = runCatching { JSONObject(index.openRead().bufferedReader().use { it.readText() }) }
        if (hasIndex && read.isFailure) {
            mutableProblem.value = "Cannot read wallpaper library; saved image files have been retained"
            error(mutableProblem.value!!)
        }
        val json = read.getOrNull()
        if (json != null) {
            val entries = json.optJSONArray("entries") ?: JSONArray()
            val saved = (0 until entries.length()).mapNotNull { n ->
                val obj = entries.optJSONObject(n) ?: return@mapNotNull null
                val id = obj.optString("id")
                if (!id.matches(Regex("[a-f0-9]{64}")) || !file(id).isFile) null
                else SavedWallpaper(id, obj.optString("title", "Wallpaper"), obj.optBoolean("favourite"))
            }
            mutableState.value = WallpaperLibraryState(
                json.optString("current").takeIf { id -> saved.any { it.id == id } },
                json.optString("previous").takeIf { id -> saved.any { it.id == id } }, saved,
                json.optInt("systemId", -1), json.optInt("targetFlags", 1)
            )
        }
        loaded = true
    }

    private fun file(id: String) = File(directory, "$id.jpg")

    suspend fun recordApplied(bitmap: Bitmap, title: String, systemId: Int, targetFlags: Int) = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadLocked()
            val bytes = ByteArrayOutputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 94, output)) { "Cannot save wallpaper history" }
                output.toByteArray()
            }
            val id = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
            val old = mutableState.value
            val previous = if (old.currentId != id) old.currentId else old.previousId
            val existing = old.entries.firstOrNull { it.id == id }
            val entries = (old.entries.filter { it.favourite || it.id == previous || it.id == id } +
                listOfNotNull(if (existing == null) SavedWallpaper(id, title, false) else null))
            val retainedBytes = entries.filter { it.id != id }.sumOf { file(it.id).length() }
            check(retainedBytes + bytes.size <= MAX_BYTES) { "Wallpaper library is full; remove a favourite to save history" }
            if (!file(id).isFile) {
                val image = AtomicFile(file(id))
                val stream = image.startWrite()
                try { stream.write(bytes); image.finishWrite(stream) }
                catch (error: Throwable) { image.failWrite(stream); throw error }
            }
            commit(WallpaperLibraryState(id, previous, entries, systemId, targetFlags))
        }
    }

    /** External images cannot be claimed as the last saved image when their pixels were never copied. */
    suspend fun reconcileSystemIds(homeId: Int, lockId: Int) = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadLocked()
            val old = mutableState.value
            val actual = if (old.appliedTargetFlags and 1 != 0) homeId else lockId
            if (old.currentId != null && old.appliedSystemId > 0 && actual > 0 && actual != old.appliedSystemId) {
                commit(old.copy(currentId = null, previousId = null, entries = old.entries.filter { it.favourite }))
            }
        }
    }

    suspend fun invalidateHistory() = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadLocked()
            commit(mutableState.value.copy(currentId = null, previousId = null,
                entries = mutableState.value.entries.filter { it.favourite }))
        }
    }

    suspend fun recordRestored(id: String, systemId: Int, targetFlags: Int) = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadLocked()
            val old = mutableState.value
            check(old.entries.any { it.id == id }) { "Saved wallpaper is unavailable" }
            val previous = if (old.currentId != id) old.currentId else old.previousId
            commit(old.copy(currentId = id, previousId = previous, appliedSystemId = systemId, appliedTargetFlags = targetFlags,
                entries = old.entries.filter { it.favourite || it.id == id || it.id == previous }))
        }
    }

    suspend fun toggleFavourite(id: String? = null) = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadLocked()
            val old = mutableState.value
            val target = id ?: old.currentId ?: error("Apply a wallpaper with the launcher first")
            val entry = old.entries.firstOrNull { it.id == target } ?: error("Saved wallpaper is unavailable")
            check(entry.favourite || old.favourites.size < MAX_FAVOURITES) { "Keep up to $MAX_FAVOURITES favourites; remove one first" }
            commit(old.copy(entries = old.entries.map { if (it.id == target) it.copy(favourite = !it.favourite) else it }
                .filter { it.favourite || it.id == old.currentId || it.id == old.previousId }))
        }
    }

    suspend fun decode(id: String): Pair<Bitmap, String> = withContext(Dispatchers.IO) {
        mutex.withLock {
            loadLocked()
            val entry = mutableState.value.entries.firstOrNull { it.id == id } ?: error("Saved wallpaper is unavailable")
            val bitmap = BitmapFactory.decodeFile(file(id).absolutePath) ?: error("Saved image is missing; select another wallpaper")
            bitmap to entry.title
        }
    }

    suspend fun decodeThumbnail(id: String, maxDimPx: Int = 360): ImageBitmap? = withContext(Dispatchers.IO) {
        thumbnailCache.get(id)?.let { return@withContext it }
        val targetFile = mutex.withLock {
            loadLocked()
            if (mutableState.value.entries.any { it.id == id }) file(id) else null
        } ?: return@withContext null
        if (!targetFile.isFile) return@withContext null
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(targetFile.absolutePath, bounds)
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            if (maxSide <= 0) return@runCatching null
            var sampleSize = 1
            while (maxSide / (sampleSize * 2) >= maxDimPx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeFile(targetFile.absolutePath, opts) ?: return@runCatching null
            val decodedMax = max(decoded.width, decoded.height)
            val scaled = if (decodedMax > maxDimPx) {
                val ratio = maxDimPx.toFloat() / decodedMax.toFloat()
                val w = (decoded.width * ratio).roundToInt().coerceAtLeast(1)
                val h = (decoded.height * ratio).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, w, h, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
            scaled.asImageBitmap().also { thumbnailCache.put(id, it) }
        }.getOrNull()
    }

    private fun commit(next: WallpaperLibraryState) {
        val json = JSONObject().put("current", next.currentId).put("previous", next.previousId)
            .put("systemId", next.appliedSystemId).put("targetFlags", next.appliedTargetFlags)
            .put("entries", JSONArray().also { array -> next.entries.forEach { item ->
                array.put(JSONObject().put("id", item.id).put("title", item.title).put("favourite", item.favourite))
            } })
        val stream = index.startWrite()
        try { stream.write(json.toString().toByteArray(Charsets.UTF_8)); index.finishWrite(stream) }
        catch (error: Throwable) { index.failWrite(stream); throw error }
        mutableState.value = next
        val keep = next.entries.map { "${it.id}.jpg" }.toSet()
        directory.listFiles()?.filter { it.extension == "jpg" && it.name !in keep }?.forEach {
            thumbnailCache.remove(it.name.removeSuffix(".jpg"))
            it.delete()
        }
    }

    companion object {
        const val MAX_FAVOURITES = 24
        private const val MAX_BYTES = 64L * 1024 * 1024
    }
}
