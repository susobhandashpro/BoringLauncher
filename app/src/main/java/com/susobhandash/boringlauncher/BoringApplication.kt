package com.susobhandash.boringlauncher

import android.app.Application
import com.susobhandash.boringlauncher.data.apps.InstalledAppsRepository
import com.susobhandash.boringlauncher.data.backup.LauncherBackupManager
import com.susobhandash.boringlauncher.data.backup.LayoutProfileStore
import com.susobhandash.boringlauncher.data.db.BoringDatabase
import com.susobhandash.boringlauncher.data.icons.IconPackManager
import com.susobhandash.boringlauncher.data.media.MediaPlaybackController
import com.susobhandash.boringlauncher.data.preferences.LauncherPreferencesRepository
import com.susobhandash.boringlauncher.data.usage.AppLockManager
import com.susobhandash.boringlauncher.data.usage.UsageStatsRepository
import com.susobhandash.boringlauncher.data.wallpaper.WallpaperEngine
import com.susobhandash.boringlauncher.data.widgets.LauncherWidgetHost
import com.susobhandash.boringlauncher.data.workspace.LauncherWorkspaceRepository
import com.susobhandash.boringlauncher.system.MinimalSoundController
import com.susobhandash.boringlauncher.system.TorchController

/**
 * Lightweight application container holding shared launcher database, widgets, and repositories.
 */
class BoringApplication : Application() {
    lateinit var preferencesRepository: LauncherPreferencesRepository
        private set

    lateinit var database: BoringDatabase
        private set

    lateinit var iconPackManager: IconPackManager
        private set

    lateinit var installedAppsRepository: InstalledAppsRepository
        private set

    lateinit var workspaceRepository: LauncherWorkspaceRepository
        private set

    lateinit var widgetHost: LauncherWidgetHost
        private set

    lateinit var torchController: TorchController
        private set

    lateinit var wallpaperEngine: WallpaperEngine
        private set

    lateinit var usageStatsRepository: UsageStatsRepository
        private set

    lateinit var appLockManager: AppLockManager
        private set

    lateinit var minimalSoundController: MinimalSoundController
        private set

    lateinit var backupManager: LauncherBackupManager
        private set

    lateinit var layoutProfileStore: LayoutProfileStore
        private set

    lateinit var mediaPlaybackController: MediaPlaybackController
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = LauncherPreferencesRepository(applicationContext)
        UtilityHost(this).observe()
        database = BoringDatabase.create(applicationContext)
        val dao = database.launcherDao()
        iconPackManager = IconPackManager(applicationContext)
        installedAppsRepository = InstalledAppsRepository(applicationContext, dao, iconPackManager)
        workspaceRepository = LauncherWorkspaceRepository(dao)
        widgetHost = LauncherWidgetHost(applicationContext)
        torchController = TorchController(applicationContext)
        wallpaperEngine = WallpaperEngine(applicationContext, preferencesRepository)
        usageStatsRepository = UsageStatsRepository(applicationContext)
        appLockManager = AppLockManager(preferencesRepository, usageStatsRepository)
        minimalSoundController = MinimalSoundController(applicationContext)
        mediaPlaybackController = MediaPlaybackController(applicationContext)
        backupManager = LauncherBackupManager(
            context = applicationContext,
            preferencesRepository = preferencesRepository,
            dao = dao,
            appsRepository = installedAppsRepository
        )
        layoutProfileStore = LayoutProfileStore(
            context = applicationContext,
            preferencesRepository = preferencesRepository,
            workspaceRepository = workspaceRepository
        )
    }
}
