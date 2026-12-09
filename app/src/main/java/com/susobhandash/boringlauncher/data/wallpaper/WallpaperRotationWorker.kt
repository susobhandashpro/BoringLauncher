package com.susobhandash.boringlauncher.data.wallpaper

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.susobhandash.boringlauncher.BoringApplication
import com.susobhandash.boringlauncher.core.model.WallpaperSourceMode
import kotlinx.coroutines.flow.first

/**
 * Periodic WorkManager job rotating wallpapers in the background according to Day/Night or Interval settings.
 */
class WallpaperRotationWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? BoringApplication ?: return Result.success()
        val prefs = app.preferencesRepository.preferences.first()
        val hasValidSource = when (prefs.wallpaperSourceMode) {
            WallpaperSourceMode.MANUAL -> false
            WallpaperSourceMode.LOCAL_FOLDER -> !prefs.wallpaperFolderUri.isNullOrBlank()
            WallpaperSourceMode.MUZEI_PROVIDER -> !prefs.wallpaperMuzeiAuthority.isNullOrBlank()
        }
        if (!prefs.wallpaperEngineEnabled || !hasValidSource) {
            return Result.success()
        }

        // Return success even on transient decode/permission issues so WorkManager does not
        // queue rapid backoff retries that fire all at once when the device unlocks.
        app.wallpaperEngine.applyNextWallpaper(forceAdvance = false)
        return Result.success()
    }
}
