package com.susobhandash.boringlauncher.data.apps

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.net.Uri
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.susobhandash.boringlauncher.core.model.AppCategoryMapper
import com.susobhandash.boringlauncher.core.model.AppKey
import com.susobhandash.boringlauncher.core.model.AppShortcutItem
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.LauncherDao
import com.susobhandash.boringlauncher.data.icons.IconPackManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class IconRenderConfig(
    val iconPackPackage: String? = null,
    val themedIconsEnabled: Boolean = false,
    val themedBgColor: Int = 0,
    val themedFgColor: Int = 0,
    val customIconPack: String? = null,
    val customIconDrawable: String? = null
) {
    fun cacheKeyFor(appKey: String): String {
        return "$appKey|pack=$iconPackPackage|themed=$themedIconsEnabled|bg=$themedBgColor|fg=$themedFgColor|cp=$customIconPack|cd=$customIconDrawable"
    }
}

/**
 * Discovers launchable apps across user profiles, caches icons, queries native shortcuts,
 * and auto-seeds drawer categories on first run.
 */
class InstalledAppsRepository(
    private val context: Context,
    private val dao: LauncherDao,
    val iconPackManager: IconPackManager
) {
    private val launcherApps = context.getSystemService(LauncherApps::class.java)
    private val userManager = context.getSystemService(UserManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val activityInfoCache = ConcurrentHashMap<String, LauncherActivityInfo>()

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            val serial = userManager?.getSerialNumberForUser(user) ?: 0L
            scope.launch {
                dao.deletePlacementsForPackage(packageName, serial)
                dao.deleteFolderItemsForPackage(packageName, serial)
                refreshApps()
            }
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            scope.launch { refreshApps() }
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            invalidatePackageIcons(packageName)
            scope.launch { refreshApps() }
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            packageNames.forEach(::invalidatePackageIcons)
            scope.launch { refreshApps() }
        }

        override fun onPackagesUnavailable(
            packageNames: Array<out String>,
            user: UserHandle,
            replacing: Boolean
        ) {
            scope.launch { refreshApps() }
        }
    }

    init {
        launcherApps?.registerCallback(callback)
        scope.launch { refreshApps() }
    }

    suspend fun refreshApps() = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext
        val profiles = userManager?.userProfiles ?: listOf(android.os.Process.myUserHandle())

        val discovered = mutableListOf<InstalledApp>()
        val freshInfoMap = mutableMapOf<String, LauncherActivityInfo>()

        for (user in profiles) {
            val serial = userManager?.getSerialNumberForUser(user) ?: 0L
            val activities = runCatching { service.getActivityList(null, user) }.getOrDefault(emptyList())
            for (info in activities) {
                val component = info.componentName
                if (component.packageName == context.packageName) continue

                val key = AppKey.build(serial, component.packageName, component.className)
                val appInfo = info.applicationInfo
                val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0

                discovered += InstalledApp(
                    appKey = key,
                    packageName = component.packageName,
                    activityName = component.className,
                    userSerial = serial,
                    label = info.label?.toString()?.trim().orEmpty().ifEmpty { component.packageName },
                    systemCategory = appInfo.category,
                    isSystemApp = isSystem
                )
                freshInfoMap[key] = info
            }
        }

        activityInfoCache.clear()
        activityInfoCache.putAll(freshInfoMap)

        val sorted = discovered.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
        _apps.value = sorted
        seedCategoriesIfNeeded(sorted)
    }

    suspend fun getAppIcon(
        appKey: String,
        config: IconRenderConfig = IconRenderConfig()
    ): ImageBitmap? {
        val cacheKey = config.cacheKeyFor(appKey)
        iconCache[cacheKey]?.let { return it }
        val info = activityInfoCache[appKey] ?: return null
        return withContext(Dispatchers.Default) {
            // 1. Per-app custom icon pack override
            if (!config.customIconPack.isNullOrBlank() && !config.customIconDrawable.isNullOrBlank()) {
                val customDrawable = iconPackManager.loadPackDrawable(
                    config.customIconPack,
                    config.customIconDrawable
                )
                if (customDrawable != null) {
                    val bmp = iconPackManager.drawableToBitmap(customDrawable, 192).asImageBitmap()
                    iconCache[cacheKey] = bmp
                    return@withContext bmp
                }
            }

            // 2. Global 3rd-party icon pack
            if (!config.iconPackPackage.isNullOrBlank()) {
                val component = info.componentName
                val packDrawable = iconPackManager.resolveIconForApp(
                    packPackage = config.iconPackPackage,
                    packageName = component.packageName,
                    activityName = component.className
                )
                if (packDrawable != null) {
                    val bmp = iconPackManager.drawableToBitmap(packDrawable, 192).asImageBitmap()
                    iconCache[cacheKey] = bmp
                    return@withContext bmp
                }
            }

            // 3. Default icon (optionally themed in default mode)
            val drawable = runCatching {
                info.getBadgedIcon(context.resources.displayMetrics.densityDpi)
            }.getOrNull() ?: return@withContext null

            val bitmap = if (config.iconPackPackage.isNullOrBlank() && config.themedIconsEnabled) {
                iconPackManager.renderThemedIconBitmap(
                    drawable = drawable,
                    backgroundColor = config.themedBgColor,
                    foregroundTint = config.themedFgColor,
                    sizePx = 192
                ).asImageBitmap()
            } else {
                iconPackManager.drawableToBitmap(drawable, targetSizePx = 192).asImageBitmap()
            }
            iconCache[cacheKey] = bitmap
            bitmap
        }
    }

    suspend fun loadShortcuts(app: InstalledApp): List<AppShortcutItem> = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext emptyList()
        val user = userManager?.getUserForSerialNumber(app.userSerial) ?: return@withContext emptyList()
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(app.packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
            )
        }

        val shortcuts = runCatching { service.getShortcuts(query, user) }.getOrNull().orEmpty()
        shortcuts
            .sortedBy { it.rank }
            .take(4)
            .map { info ->
                val icon = runCatching {
                    service.getShortcutIconDrawable(info, context.resources.displayMetrics.densityDpi)
                }.getOrNull()
                AppShortcutItem(
                    id = info.id,
                    packageName = info.`package`,
                    userSerial = app.userSerial,
                    shortLabel = info.shortLabel?.toString().orEmpty().ifEmpty { info.id },
                    longLabel = info.longLabel?.toString(),
                    icon = icon
                )
            }
    }

    fun launchApp(app: InstalledApp): Boolean {
        val service = launcherApps ?: return false
        val user = userManager?.getUserForSerialNumber(app.userSerial) ?: return false
        val component = ComponentName(app.packageName, app.activityName)
        return runCatching {
            service.startMainActivity(component, user, null, null)
            true
        }.getOrDefault(false)
    }

    fun launchShortcut(shortcut: AppShortcutItem): Boolean {
        val service = launcherApps ?: return false
        val user = userManager?.getUserForSerialNumber(shortcut.userSerial) ?: return false
        return runCatching {
            service.startShortcut(shortcut.packageName, shortcut.id, null, null, user)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(app: InstalledApp) {
        val service = launcherApps ?: return
        val user = userManager?.getUserForSerialNumber(app.userSerial) ?: return
        val component = ComponentName(app.packageName, app.activityName)
        runCatching {
            service.startAppDetailsActivity(component, user, null, null)
        }
    }

    fun requestUninstall(app: InstalledApp) {
        if (app.isSystemApp) return
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${app.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private suspend fun seedCategoriesIfNeeded(apps: List<InstalledApp>) {
        if (apps.isEmpty()) return
        val existingCategories = dao.getCategories()
        val categoriesBySystemKey = mutableMapOf<String, Long>()

        if (existingCategories.isEmpty()) {
            val neededSpecs = apps
                .map { AppCategoryMapper.seedSpecForAndroidCategory(it.systemCategory) }
                .distinctBy { it.systemKey }
                .sortedBy { it.sortOrder }

            val entities = neededSpecs.map { spec ->
                AppCategoryEntity(
                    name = spec.displayName,
                    systemKey = spec.systemKey,
                    sortOrder = spec.sortOrder
                )
            }
            val insertedIds = dao.insertCategories(entities)
            neededSpecs.zip(insertedIds).forEach { (spec, id) ->
                categoriesBySystemKey[spec.systemKey] = id
            }
        } else {
            existingCategories.forEach { cat ->
                cat.systemKey?.let { key -> categoriesBySystemKey[key] = cat.id }
            }
        }

        val overridesToInsert = mutableListOf<AppOverrideEntity>()
        for (app in apps) {
            val existing = dao.getOverride(app.appKey)
            if (existing == null) {
                val spec = AppCategoryMapper.seedSpecForAndroidCategory(app.systemCategory)
                val catId = categoriesBySystemKey[spec.systemKey]
                if (catId != null) {
                    overridesToInsert += AppOverrideEntity(
                        appKey = app.appKey,
                        categoryId = catId,
                        isHidden = false
                    )
                }
            }
        }
        if (overridesToInsert.isNotEmpty()) {
            dao.upsertOverrides(overridesToInsert)
        }
    }

    private fun invalidatePackageIcons(packageName: String) {
        iconCache.keys
            .filter { it.contains(":$packageName/") }
            .forEach { iconCache.remove(it) }
    }
}
