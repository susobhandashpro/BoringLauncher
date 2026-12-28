package com.susobhandash.boringlauncher.data.apps

import android.app.role.RoleManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.BaseBundle
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import com.susobhandash.boringlauncher.core.model.AppCategoryMapper
import com.susobhandash.boringlauncher.core.model.AppKey
import com.susobhandash.boringlauncher.core.model.AppShortcutItem
import com.susobhandash.boringlauncher.core.model.IconShapePreset
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.LinkNotesCodec
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.LauncherDao
import com.susobhandash.boringlauncher.data.icons.BuiltinThemeIconStyle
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
    val themeIconStyle: BuiltinThemeIconStyle = BuiltinThemeIconStyle.STANDARD,
    val themedBgColor: Int = 0,
    val themedFgColor: Int = 0,
    val themedAccentColor: Int = 0,
    val customIconPack: String? = null,
    val customIconDrawable: String? = null,
    val iconShapePreset: IconShapePreset = IconShapePreset.DEFAULT
) {
    fun cacheKeyFor(appKey: String): String {
        val shaped = iconShapePreset != IconShapePreset.DEFAULT
        return "$appKey|pack=$iconPackPackage|themed=$themedIconsEnabled|tstyle=${themeIconStyle.name}|bg=$themedBgColor|fg=$themedFgColor|ac=$themedAccentColor|cp=$customIconPack|cd=$customIconDrawable|shaped=$shaped"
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
    private val roleManager = context.getSystemService(RoleManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _hasPrivateSpace = MutableStateFlow(false)
    val hasPrivateSpace: StateFlow<Boolean> = _hasPrivateSpace.asStateFlow()

    private val _isPrivateSpaceLocked = MutableStateFlow(false)
    val isPrivateSpaceLocked: StateFlow<Boolean> = _isPrivateSpaceLocked.asStateFlow()

    private val _requiresDefaultHomeForPrivateSpace = MutableStateFlow(false)
    val requiresDefaultHomeForPrivateSpace: StateFlow<Boolean> = _requiresDefaultHomeForPrivateSpace.asStateFlow()

    @Volatile
    private var privateSpaceUser: UserHandle? = null

    private val recentPrefs = context.getSharedPreferences("boring_recent_apps", Context.MODE_PRIVATE)
    private val _recentAppKeys = MutableStateFlow(loadRecentKeys())
    val recentAppKeys: StateFlow<List<String>> = _recentAppKeys.asStateFlow()

    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val activityInfoCache = ConcurrentHashMap<String, LauncherActivityInfo>()

    private val profileReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            scope.launch { refreshApps() }
        }
    }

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

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle
        ) {
            val serial = userManager?.getSerialNumberForUser(user) ?: 0L
            invalidateShortcutIcons(packageName, serial)
        }
    }

    init {
        launcherApps?.registerCallback(callback)
        val filter = IntentFilter().apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                addAction(Intent.ACTION_PROFILE_AVAILABLE)
                addAction(Intent.ACTION_PROFILE_UNAVAILABLE)
            }
            addAction(Intent.ACTION_MANAGED_PROFILE_AVAILABLE)
            addAction(Intent.ACTION_MANAGED_PROFILE_UNAVAILABLE)
            addAction(Intent.ACTION_USER_UNLOCKED)
        }
        runCatching {
            context.registerReceiver(profileReceiver, filter, Context.RECEIVER_EXPORTED)
        }
        scope.launch { refreshApps() }
    }

    private fun isPrivateUserHandle(user: UserHandle): Boolean {
        if (user == Process.myUserHandle()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            val userInfo = runCatching { launcherApps?.getLauncherUserInfo(user) }.getOrNull()
            if (userInfo?.userType == UserManager.USER_TYPE_PROFILE_PRIVATE) {
                return true
            }
        }
        return false
    }

    fun togglePrivateSpaceLock() {
        val handle = privateSpaceUser ?: return
        val currentlyLocked = userManager?.isQuietModeEnabled(handle) == true
        runCatching {
            userManager?.requestQuietModeEnabled(!currentlyLocked, handle)
        }
        scope.launch { refreshApps() }
    }

    suspend fun refreshApps() = withContext(Dispatchers.IO) {
        val service = launcherApps ?: return@withContext
        val profiles = (service.profiles.takeIf { it.isNotEmpty() }
            ?: userManager?.userProfiles
            ?: listOf(Process.myUserHandle()))

        val discovered = mutableListOf<InstalledApp>()
        val freshInfoMap = mutableMapOf<String, LauncherActivityInfo>()
        var detectedPrivateHandle: UserHandle? = null
        var detectedPrivateLocked = false

        for (user in profiles) {
            val isPrivate = isPrivateUserHandle(user)
            if (isPrivate) {
                detectedPrivateHandle = user
                detectedPrivateLocked = userManager?.isQuietModeEnabled(user) == true
            }
            val serial = userManager?.getSerialNumberForUser(user) ?: 0L
            val activities = runCatching { service.getActivityList(null, user) }.getOrDefault(emptyList())
            for (info in activities) {
                val component = info.componentName
                // The explicit LauncherSettings alias is a normal discoverable app entry.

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
                    isSystemApp = isSystem,
                    isPrivateProfile = isPrivate
                )
                freshInfoMap[key] = info
            }
        }

        privateSpaceUser = detectedPrivateHandle
        _hasPrivateSpace.value = detectedPrivateHandle != null
        _isPrivateSpaceLocked.value = detectedPrivateLocked
        val isDefaultHome = roleManager?.isRoleHeld(RoleManager.ROLE_HOME) == true
        _requiresDefaultHomeForPrivateSpace.value =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM &&
            detectedPrivateHandle == null &&
            !isDefaultHome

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
            val useCustomShape = config.iconShapePreset != IconShapePreset.DEFAULT

            // 1. Per-app custom icon pack override
            if (!config.customIconPack.isNullOrBlank() && !config.customIconDrawable.isNullOrBlank()) {
                val customDrawable = iconPackManager.loadPackDrawable(
                    config.customIconPack,
                    config.customIconDrawable
                )
                if (customDrawable != null) {
                    val bmp = if (useCustomShape) {
                        iconPackManager.renderShapeReadyIconBitmap(customDrawable, 192, normalizeLegacy = false)
                    } else {
                        iconPackManager.drawableToBitmap(customDrawable, 192)
                    }.asImageBitmap()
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
                    val bmp = if (useCustomShape) {
                        iconPackManager.renderShapeReadyIconBitmap(packDrawable, 192, normalizeLegacy = false)
                    } else {
                        iconPackManager.drawableToBitmap(packDrawable, 192)
                    }.asImageBitmap()
                    iconCache[cacheKey] = bmp
                    return@withContext bmp
                }
            }

            // 3. Default icon (optionally themed in default mode)
            val dpi = context.resources.displayMetrics.densityDpi
            val drawable = if (useCustomShape) {
                runCatching { info.getIcon(dpi) }.getOrNull()
                    ?: runCatching { info.getBadgedIcon(dpi) }.getOrNull()
            } else {
                runCatching { info.getBadgedIcon(dpi) }.getOrNull()
            } ?: return@withContext null

            val baseBitmap = if (config.iconPackPackage.isNullOrBlank() && config.themedIconsEnabled) {
                iconPackManager.renderThemeStyledIconBitmap(
                    style = config.themeIconStyle,
                    drawable = drawable,
                    backgroundColor = config.themedBgColor,
                    foregroundTint = config.themedFgColor,
                    accentColor = config.themedAccentColor,
                    sizePx = 192,
                    useCustomShape = useCustomShape
                )
            } else if (useCustomShape) {
                iconPackManager.renderShapeReadyIconBitmap(
                    drawable = drawable,
                    targetSizePx = 192,
                    normalizeLegacy = true
                )
            } else {
                iconPackManager.drawableToBitmap(drawable, targetSizePx = 192)
            }

            val finalBitmap = if (useCustomShape && info.user != Process.myUserHandle()) {
                val badgeBounds = Rect(108, 108, 170, 170)
                val badged = runCatching {
                    context.packageManager.getUserBadgedDrawableForDensity(
                        BitmapDrawable(context.resources, baseBitmap),
                        info.user,
                        badgeBounds,
                        dpi
                    )
                }.getOrNull()
                if (badged != null) {
                    iconPackManager.drawableToBitmap(badged, targetSizePx = 192)
                } else {
                    baseBitmap
                }
            } else {
                baseBitmap
            }.asImageBitmap()

            iconCache[cacheKey] = finalBitmap
            finalBitmap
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
            if (!app.isPrivateProfile) {
                recordRecentApp(app.appKey)
            }
            true
        }.getOrDefault(false)
    }

    private fun recordRecentApp(appKey: String) {
        val updated = listOf(appKey) + _recentAppKeys.value.filter { it != appKey }.take(15)
        _recentAppKeys.value = updated
        recentPrefs.edit().putString("keys", updated.joinToString("\n")).apply()
    }

    private fun loadRecentKeys(): List<String> {
        return recentPrefs.getString("keys", null)
            ?.split('\n')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            .orEmpty()
    }

    fun launchShortcut(shortcut: AppShortcutItem): Boolean {
        val service = launcherApps ?: return false
        val user = userManager?.getUserForSerialNumber(shortcut.userSerial) ?: return false
        return runCatching {
            service.startShortcut(shortcut.packageName, shortcut.id, null, null, user)
            true
        }.getOrDefault(false)
    }

    fun getUserSerial(user: UserHandle): Long = userManager?.getSerialNumberForUser(user) ?: 0L

    fun launchPinnedShortcut(packageName: String, shortcutId: String, userSerial: Long): Boolean {
        val service = launcherApps ?: return false
        val user = userManager?.getUserForSerialNumber(userSerial) ?: Process.myUserHandle()
        return runCatching {
            service.startShortcut(packageName, shortcutId, null, null, user)
            true
        }.getOrDefault(false)
    }

    fun openPackageAppInfo(packageName: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    suspend fun cachePinnedShortcutIcon(info: ShortcutInfo, userSerial: Long): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val service = launcherApps ?: return@withContext null
            val dpi = context.resources.displayMetrics.densityDpi
            val drawable = runCatching {
                service.getShortcutBadgedIconDrawable(info, dpi)
                    ?: service.getShortcutIconDrawable(info, dpi)
            }.getOrNull() ?: return@withContext null
            val bmp = iconPackManager.drawableToBitmap(drawable, targetSizePx = 192)
            saveShortcutBitmapToDisk(info.`package`, info.id, userSerial, bmp)
            val image = bmp.asImageBitmap()
            iconCache[shortcutCacheKey(info.`package`, info.id, userSerial)] = image
            image
        }

    suspend fun getPinnedShortcutIcon(
        packageName: String,
        shortcutId: String,
        userSerial: Long,
        iconShapePreset: IconShapePreset = IconShapePreset.DEFAULT
    ): ImageBitmap? {
        val shaped = iconShapePreset != IconShapePreset.DEFAULT
        val key = shortcutCacheKey(packageName, shortcutId, userSerial, shaped)
        iconCache[key]?.let { return it }

        return withContext(Dispatchers.IO) {
            val service = launcherApps
            val user = userManager?.getUserForSerialNumber(userSerial) ?: Process.myUserHandle()
            if (service != null) {
                val query = LauncherApps.ShortcutQuery().apply {
                    setPackage(packageName)
                    setShortcutIds(listOf(shortcutId))
                    setQueryFlags(
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                            LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                            LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                    )
                }
                val info = runCatching { service.getShortcuts(query, user) }.getOrNull()?.firstOrNull()
                if (info != null) {
                    val dpi = context.resources.displayMetrics.densityDpi
                    val drawable = runCatching {
                        if (shaped) {
                            service.getShortcutIconDrawable(info, dpi)
                                ?: service.getShortcutBadgedIconDrawable(info, dpi)
                        } else {
                            service.getShortcutBadgedIconDrawable(info, dpi)
                                ?: service.getShortcutIconDrawable(info, dpi)
                        }
                    }.getOrNull()
                    if (drawable != null) {
                        val bmp = if (shaped) {
                            iconPackManager.renderShapeReadyIconBitmap(drawable, targetSizePx = 192, normalizeLegacy = true)
                        } else {
                            iconPackManager.drawableToBitmap(drawable, targetSizePx = 192)
                        }
                        if (!shaped) {
                            saveShortcutBitmapToDisk(packageName, shortcutId, userSerial, bmp)
                        }
                        val image = bmp.asImageBitmap()
                        iconCache[key] = image
                        return@withContext image
                    }
                }
            }

            val diskBmp = loadShortcutBitmapFromDisk(packageName, shortcutId, userSerial)
            if (diskBmp != null) {
                val finalBmp = if (shaped) {
                    iconPackManager.renderShapeReadyIconBitmap(
                        BitmapDrawable(context.resources, diskBmp),
                        targetSizePx = 192,
                        normalizeLegacy = true
                    )
                } else {
                    diskBmp
                }
                val image = finalBmp.asImageBitmap()
                iconCache[key] = image
                return@withContext image
            }

            val fallbackDrawable = runCatching {
                context.packageManager.getApplicationIcon(packageName)
            }.getOrNull() ?: return@withContext null
            val image = if (shaped) {
                iconPackManager.renderShapeReadyIconBitmap(fallbackDrawable, targetSizePx = 192, normalizeLegacy = true)
            } else {
                iconPackManager.drawableToBitmap(fallbackDrawable, targetSizePx = 192)
            }.asImageBitmap()
            iconCache[key] = image
            image
        }
    }

    private fun shortcutCacheKey(
        packageName: String,
        shortcutId: String,
        userSerial: Long,
        shaped: Boolean = false
    ): String = "shortcut:$userSerial:$packageName/$shortcutId|shaped=$shaped"

    private fun shortcutDiskFile(packageName: String, shortcutId: String, userSerial: Long): File {
        val dir = File(context.filesDir, "shortcut_icons").apply { mkdirs() }
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$userSerial:$packageName/$shortcutId".toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
        return File(dir, "$hex.png")
    }

    private fun saveShortcutBitmapToDisk(
        packageName: String,
        shortcutId: String,
        userSerial: Long,
        bitmap: Bitmap
    ) {
        runCatching {
            val file = shortcutDiskFile(packageName, shortcutId, userSerial)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        }
    }

    private fun loadShortcutBitmapFromDisk(
        packageName: String,
        shortcutId: String,
        userSerial: Long
    ): Bitmap? {
        val file = shortcutDiskFile(packageName, shortcutId, userSerial)
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private fun invalidateShortcutIcons(packageName: String, userSerial: Long) {
        val prefix = "shortcut:$userSerial:$packageName/"
        iconCache.keys.filter { it.startsWith(prefix) }.forEach { iconCache.remove(it) }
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
        val user = userManager?.getUserForSerialNumber(app.userSerial)
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:${app.packageName}")
            if (user != null && user != Process.myUserHandle()) {
                putExtra(Intent.EXTRA_USER, user)
            }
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

    fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val info = context.packageManager.getApplicationInfo(
                packageName,
                PackageManager.ApplicationInfoFlags.of(0)
            )
            context.packageManager.getApplicationLabel(info).toString().trim()
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: packageName
    }

    fun openWebUrl(url: String): Boolean {
        val normalized = LinkNotesCodec.normalizeUrl(url) ?: return false
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun extractShortcutUrl(info: ShortcutInfo?, extraBundle: Bundle? = null): String? {
        if (info == null && extraBundle == null) return null
        val candidates = buildList<String?> {
            val directIntent = runCatching { info?.intent }.getOrNull()
            add(directIntent?.dataString)
            add(runCatching { directIntent?.getStringExtra(Intent.EXTRA_TEXT) }.getOrNull())
            collectBundleStrings(runCatching { info?.extras }.getOrNull(), this)
            collectBundleStrings(extraBundle, this)
            add(info?.longLabel?.toString())
            add(info?.shortLabel?.toString())
            add(info?.id)
        }
        return LinkNotesCodec.extractHttpUrl(*candidates.toTypedArray())
    }

    fun rememberPinnedShortcutUrl(
        packageName: String,
        shortcutId: String,
        userSerial: Long,
        url: String?
    ) {
        val clean = LinkNotesCodec.normalizeUrl(url) ?: return
        val prefs = context.getSharedPreferences(SHORTCUT_URL_CACHE_PREFS, Context.MODE_PRIVATE)
        prefs.edit().putString(shortcutCacheKey(packageName, shortcutId, userSerial), clean).apply()
    }

    suspend fun lookupPinnedShortcutUrl(
        packageName: String,
        shortcutId: String,
        userSerial: Long
    ): String? = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(SHORTCUT_URL_CACHE_PREFS, Context.MODE_PRIVATE)
        val cached = prefs.getString(shortcutCacheKey(packageName, shortcutId, userSerial), null)
        if (!cached.isNullOrBlank()) return@withContext cached

        val service = launcherApps
        val user = userManager?.getUserForSerialNumber(userSerial)
        if (service != null && user != null) {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setShortcutIds(listOf(shortcutId))
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
            }
            val info = runCatching { service.getShortcuts(query, user) }.getOrNull()?.firstOrNull()
            val extracted = extractShortcutUrl(info)
            if (!extracted.isNullOrBlank()) {
                prefs.edit().putString(shortcutCacheKey(packageName, shortcutId, userSerial), extracted).apply()
                return@withContext extracted
            }
        }
        null
    }

    private fun collectBundleStrings(bundle: BaseBundle?, out: MutableList<String?>) {
        if (bundle == null) return
        for (key in bundle.keySet()) {
            val value = runCatching { bundle.get(key) }.getOrNull()
            when (value) {
                is String -> out += value
                is Uri -> out += value.toString()
                is CharSequence -> out += value.toString()
            }
        }
    }

    companion object {
        private const val SHORTCUT_URL_CACHE_PREFS = "shortcut_url_cache"
    }
}
