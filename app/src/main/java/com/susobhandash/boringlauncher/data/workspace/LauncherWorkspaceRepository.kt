package com.susobhandash.boringlauncher.data.workspace

import com.susobhandash.boringlauncher.core.model.DeviceFormFactor
import com.susobhandash.boringlauncher.core.model.FolderBackgroundPreset
import com.susobhandash.boringlauncher.core.model.FolderShapePreset
import com.susobhandash.boringlauncher.core.model.GridSpec
import com.susobhandash.boringlauncher.core.model.HomePlacementSolver
import com.susobhandash.boringlauncher.core.model.InstalledApp
import com.susobhandash.boringlauncher.core.model.LinkNoteItem
import com.susobhandash.boringlauncher.core.model.LinkNotesCodec
import com.susobhandash.boringlauncher.data.db.AppCategoryEntity
import com.susobhandash.boringlauncher.data.db.AppOverrideEntity
import com.susobhandash.boringlauncher.data.db.BuiltinWidgetType
import com.susobhandash.boringlauncher.data.db.FolderCoverStyle
import com.susobhandash.boringlauncher.data.db.FolderEntity
import com.susobhandash.boringlauncher.data.db.FolderItemEntity
import com.susobhandash.boringlauncher.data.db.HomePlacementEntity
import com.susobhandash.boringlauncher.data.db.LauncherDao
import com.susobhandash.boringlauncher.data.db.PlacementContainer
import com.susobhandash.boringlauncher.data.db.PlacementItemType
import com.susobhandash.boringlauncher.data.db.ScribbleNoteEntity
import com.susobhandash.boringlauncher.data.db.WidgetStackItemEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Coordinates persisted home/dock placements, folders, drawer categories, and app visibility overrides.
 */
class LauncherWorkspaceRepository(private val dao: LauncherDao) {

    fun observePlacements(formFactor: DeviceFormFactor): Flow<List<HomePlacementEntity>> {
        return dao.observePlacements(formFactor.name)
    }

    suspend fun getPlacementsSnapshot(formFactor: DeviceFormFactor): List<HomePlacementEntity> {
        return dao.getPlacements(formFactor.name)
    }

    suspend fun reflowPlacementsForGrid(formFactor: DeviceFormFactor, grid: GridSpec): Int {
        val current = dao.getPlacements(formFactor.name)
        val reflowed = HomePlacementSolver.reflowPlacementsToGrid(current, grid)
        val currentById = current.associateBy { it.id }
        val changed = reflowed.filter { next -> currentById[next.id] != next }
        if (changed.isNotEmpty()) {
            dao.insertPlacements(changed)
        }
        return changed.size
    }

    suspend fun seedTabletLandscapeFromPortraitIfNeeded(targetGrid: GridSpec): Boolean {
        val existingLandscape = dao.getPlacements(DeviceFormFactor.TABLET_LANDSCAPE.name)
        if (existingLandscape.isNotEmpty()) return false
        val portrait = dao.getPlacements(DeviceFormFactor.TABLET.name)
        if (portrait.isEmpty()) return false
        val reflowed = HomePlacementSolver.reflowPlacementsToGrid(portrait, targetGrid)
        dao.copyScopeSnapshot(
            sourceFormFactor = DeviceFormFactor.TABLET.name,
            targetFormFactor = DeviceFormFactor.TABLET_LANDSCAPE.name,
            transformedSourcePlacements = reflowed
        )
        return true
    }

    suspend fun getAllFoldersSnapshot(): List<FolderEntity> = dao.getAllFolders()
    suspend fun getAllFolderItemsSnapshot(): List<FolderItemEntity> = dao.getAllFolderItems()
    suspend fun getAllWidgetStackItemsSnapshot(): List<WidgetStackItemEntity> = dao.getAllWidgetStackItems()
    suspend fun getAllScribbleNotesSnapshot(): List<ScribbleNoteEntity> = dao.getAllScribbleNotes()

    suspend fun replaceScopePlacementsFromProfile(
        formFactor: DeviceFormFactor,
        folders: List<FolderEntity>,
        folderItems: List<FolderItemEntity>,
        placements: List<HomePlacementEntity>,
        scribbleNotes: List<ScribbleNoteEntity>,
        widgetStackItems: List<WidgetStackItemEntity>
    ) {
        dao.replaceScopePlacementsFromProfile(
            targetFormFactor = formFactor.name,
            folders = folders,
            folderItems = folderItems,
            placements = placements,
            scribbleNotes = scribbleNotes,
            widgetStackItems = widgetStackItems
        )
    }

    fun observeFoldersMap(): Flow<Map<Long, FolderEntity>> {
        return dao.observeFolders().map { list -> list.associateBy { it.id } }
    }

    fun observeFolderItemsMap(): Flow<Map<Long, List<FolderItemEntity>>> {
        return dao.observeAllFolderItems().map { list -> list.groupBy { it.folderId } }
    }

    fun observeCategories(): Flow<List<AppCategoryEntity>> = dao.observeCategories()

    fun observeOverridesMap(): Flow<Map<String, AppOverrideEntity>> {
        return dao.observeOverrides().map { list -> list.associateBy { it.appKey } }
    }

    fun observeScribbleNotesMap(): Flow<Map<Long, ScribbleNoteEntity>> {
        return dao.observeAllScribbleNotes().map { list -> list.associateBy { it.placementId } }
    }

    fun observeWidgetStackItemsMap(): Flow<Map<Long, List<WidgetStackItemEntity>>> {
        return dao.observeAllWidgetStackItems().map { list ->
            list.groupBy { it.stackPlacementId }
        }
    }

    suspend fun addAppToHome(
        app: InstalledApp,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        preferredPage: Int
    ): Boolean {
        val current = dao.getPlacements(formFactor.name)
        val slot = HomePlacementSolver.findNextFreeHomeSlot(current, grid, preferredPage)
            ?: return false

        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.HOME.name,
                pageIndex = slot.pageIndex,
                column = slot.column,
                row = slot.row,
                dockSlot = -1,
                packageName = app.packageName,
                activityName = app.activityName,
                userSerial = app.userSerial,
                itemType = PlacementItemType.APP.name
            )
        )
        return true
    }

    suspend fun addAppToHomeAtSlot(
        app: InstalledApp,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        pageIndex: Int,
        column: Int,
        row: Int
    ): Boolean {
        val current = dao.getPlacements(formFactor.name)
        if (!HomePlacementSolver.canPlaceWithSpan(
                placements = current,
                grid = grid,
                pageIndex = pageIndex,
                column = column,
                row = row,
                spanCols = 1,
                spanRows = 1
            )
        ) {
            return false
        }
        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.HOME.name,
                pageIndex = pageIndex,
                column = column,
                row = row,
                dockSlot = -1,
                packageName = app.packageName,
                activityName = app.activityName,
                userSerial = app.userSerial,
                itemType = PlacementItemType.APP.name
            )
        )
        return true
    }

    suspend fun addAppToDock(
        app: InstalledApp,
        formFactor: DeviceFormFactor,
        dockCapacity: Int
    ): Boolean {
        val current = dao.getPlacements(formFactor.name)
        val freeSlot = HomePlacementSolver.findNextFreeDockSlot(current, dockCapacity)
            ?: return false

        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.DOCK.name,
                pageIndex = 0,
                column = -1,
                row = -1,
                dockSlot = freeSlot,
                packageName = app.packageName,
                activityName = app.activityName,
                userSerial = app.userSerial,
                itemType = PlacementItemType.APP.name
            )
        )
        return true
    }

    suspend fun addAppToDockAtSlot(
        app: InstalledApp,
        formFactor: DeviceFormFactor,
        dockSlot: Int
    ): Boolean {
        val current = dao.getPlacements(formFactor.name)
        val occupied = current.any {
            it.container == PlacementContainer.DOCK.name && it.dockSlot == dockSlot
        }
        if (occupied) return false

        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.DOCK.name,
                pageIndex = 0,
                column = -1,
                row = -1,
                dockSlot = dockSlot,
                packageName = app.packageName,
                activityName = app.activityName,
                userSerial = app.userSerial,
                itemType = PlacementItemType.APP.name
            )
        )
        return true
    }

    suspend fun moveOrSwapToHomeSlot(
        moving: HomePlacementEntity,
        pageIndex: Int,
        column: Int,
        row: Int,
        occupant: HomePlacementEntity?,
        grid: GridSpec,
        formFactor: DeviceFormFactor
    ): Boolean {
        if (occupant == null && (moving.spanCols > 1 || moving.spanRows > 1)) {
            val all = dao.getPlacements(formFactor.name)
            val clampedCol = column.coerceAtMost((grid.columns - moving.spanCols).coerceAtLeast(0))
            val clampedRow = row.coerceAtMost((grid.rows - moving.spanRows).coerceAtLeast(0))
            if (!HomePlacementSolver.canPlaceWithSpan(
                    placements = all,
                    grid = grid,
                    pageIndex = pageIndex,
                    column = clampedCol,
                    row = clampedRow,
                    spanCols = moving.spanCols,
                    spanRows = moving.spanRows,
                    excludePlacementId = moving.id
                )
            ) {
                return false
            }
            dao.moveOrSwapPlacement(
                moving = moving,
                targetContainer = PlacementContainer.HOME.name,
                targetPageIndex = pageIndex,
                targetColumn = clampedCol,
                targetRow = clampedRow,
                targetDockSlot = -1,
                occupant = null
            )
            return true
        }

        dao.moveOrSwapPlacement(
            moving = moving,
            targetContainer = PlacementContainer.HOME.name,
            targetPageIndex = pageIndex,
            targetColumn = column,
            targetRow = row,
            targetDockSlot = -1,
            occupant = occupant
        )
        return true
    }

    suspend fun moveOrSwapToDockSlot(
        moving: HomePlacementEntity,
        dockSlot: Int,
        occupant: HomePlacementEntity?
    ) {
        dao.moveOrSwapPlacement(
            moving = moving,
            targetContainer = PlacementContainer.DOCK.name,
            targetPageIndex = 0,
            targetColumn = -1,
            targetRow = -1,
            targetDockSlot = dockSlot,
            occupant = occupant
        )
    }

    suspend fun removePlacement(placementId: Long) {
        val stackChildren = dao.getWidgetStackItems(placementId)
        stackChildren.forEach { child ->
            dao.deleteScribbleNote(LauncherDao.STACK_SCRIBBLE_ID_OFFSET - child.id)
        }
        dao.deleteWidgetStackItemsByStackId(placementId)
        dao.deleteScribbleNote(placementId)
        dao.deletePlacementById(placementId)
    }

    suspend fun addBuiltinToWidgetStack(
        stackPlacementId: Long,
        type: BuiltinWidgetType
    ): Long? {
        if (type == BuiltinWidgetType.WIDGET_STACK) return null
        val existing = dao.getWidgetStackItems(stackPlacementId)
        return dao.insertWidgetStackItem(
            WidgetStackItemEntity(
                stackPlacementId = stackPlacementId,
                sortOrder = existing.size,
                itemType = PlacementItemType.BUILTIN_WIDGET.name,
                builtinWidgetType = type.name
            )
        )
    }

    suspend fun addAppWidgetToWidgetStack(
        stackPlacementId: Long,
        appWidgetId: Int,
        providerPackage: String,
        providerClass: String
    ): Long {
        val existing = dao.getWidgetStackItems(stackPlacementId)
        return dao.insertWidgetStackItem(
            WidgetStackItemEntity(
                stackPlacementId = stackPlacementId,
                sortOrder = existing.size,
                itemType = PlacementItemType.APP_WIDGET.name,
                packageName = providerPackage,
                activityName = providerClass,
                appWidgetId = appWidgetId
            )
        )
    }

    suspend fun moveWidgetIntoStack(
        moving: HomePlacementEntity,
        stackPlacementId: Long
    ): Boolean {
        if (moving.id == stackPlacementId) return false
        val isBuiltinWidget = moving.itemType == PlacementItemType.BUILTIN_WIDGET.name &&
            moving.builtinWidgetType != BuiltinWidgetType.WIDGET_STACK.name
        val isAppWidget = moving.itemType == PlacementItemType.APP_WIDGET.name
        if (!isBuiltinWidget && !isAppWidget) return false

        val existing = dao.getWidgetStackItems(stackPlacementId)
        val newItemId = dao.insertWidgetStackItem(
            WidgetStackItemEntity(
                stackPlacementId = stackPlacementId,
                sortOrder = existing.size,
                itemType = moving.itemType,
                packageName = moving.packageName,
                activityName = moving.activityName,
                appWidgetId = moving.appWidgetId,
                builtinWidgetType = moving.builtinWidgetType,
                widgetConfigJson = moving.widgetConfigJson
            )
        )
        if (moving.builtinWidgetType == BuiltinWidgetType.SCRIBBLE_PAD.name) {
            val oldNote = dao.getAllScribbleNotes().firstOrNull { it.placementId == moving.id }
            if (oldNote != null) {
                dao.upsertScribbleNote(
                    ScribbleNoteEntity(
                        placementId = LauncherDao.STACK_SCRIBBLE_ID_OFFSET - newItemId,
                        content = oldNote.content,
                        updatedAtEpochMs = oldNote.updatedAtEpochMs
                    )
                )
            }
            dao.deleteScribbleNote(moving.id)
        }
        dao.deletePlacementById(moving.id)
        return true
    }

    suspend fun moveWidgetStackItem(
        stackPlacementId: Long,
        itemId: Long,
        direction: Int
    ) {
        if (direction == 0) return
        val items = dao.getWidgetStackItems(stackPlacementId)
        val idx = items.indexOfFirst { it.id == itemId }
        if (idx < 0) return
        val targetIdx = (idx + direction).coerceIn(0, items.lastIndex)
        if (targetIdx == idx) return
        val mutable = items.toMutableList()
        val moved = mutable.removeAt(idx)
        mutable.add(targetIdx, moved)
        dao.reorderWidgetStackItems(mutable.map { it.id })
    }

    suspend fun updateWidgetStackItemConfig(itemId: Long, configJson: String?) {
        dao.updateWidgetStackItemConfig(itemId, configJson)
    }

    suspend fun removeWidgetStackItem(item: WidgetStackItemEntity): Int? {
        dao.deleteScribbleNote(LauncherDao.STACK_SCRIBBLE_ID_OFFSET - item.id)
        dao.deleteWidgetStackItemById(item.id)
        return if (item.itemType == PlacementItemType.APP_WIDGET.name && item.appWidgetId > 0) {
            item.appWidgetId
        } else {
            null
        }
    }

    suspend fun addBuiltinWidget(
        type: BuiltinWidgetType,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        preferredPage: Int
    ): Long? {
        val current = dao.getPlacements(formFactor.name)
        var spanCols = type.defaultSpanCols.coerceAtMost(grid.columns)
        var spanRows = type.defaultSpanRows.coerceAtMost(grid.rows)
        var slot = HomePlacementSolver.findNextFreeHomeSlotWithSpan(
            placements = current,
            grid = grid,
            spanCols = spanCols,
            spanRows = spanRows,
            preferredPage = preferredPage
        )
        if (slot == null) {
            spanCols = 1
            spanRows = 1
            slot = HomePlacementSolver.findNextFreeHomeSlot(current, grid, preferredPage)
                ?: return null
        }

        val placementId = dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.HOME.name,
                pageIndex = slot.pageIndex,
                column = slot.column,
                row = slot.row,
                dockSlot = -1,
                packageName = "",
                activityName = "",
                userSerial = 0L,
                itemType = PlacementItemType.BUILTIN_WIDGET.name,
                spanCols = spanCols,
                spanRows = spanRows,
                builtinWidgetType = type.name
            )
        )
        if (type == BuiltinWidgetType.SCRIBBLE_PAD) {
            dao.upsertScribbleNote(
                ScribbleNoteEntity(
                    placementId = placementId,
                    content = "",
                    updatedAtEpochMs = System.currentTimeMillis()
                )
            )
        }
        return placementId
    }

    suspend fun addAppWidget(
        appWidgetId: Int,
        providerPackage: String,
        providerClass: String,
        preferredSpanCols: Int,
        preferredSpanRows: Int,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        preferredPage: Int,
        minSpanCols: Int = 1,
        minSpanRows: Int = 1
    ): Boolean {
        val current = dao.getPlacements(formFactor.name)
        val targetCols = preferredSpanCols.coerceIn(1, grid.columns)
        val targetRows = preferredSpanRows.coerceIn(1, grid.rows)
        val safeMinCols = minSpanCols.coerceIn(1, targetCols)
        val safeMinRows = minSpanRows.coerceIn(1, targetRows)

        var spanCols = targetCols
        var spanRows = targetRows
        var slot = HomePlacementSolver.findNextFreeHomeSlotWithSpan(
            placements = current,
            grid = grid,
            spanCols = spanCols,
            spanRows = spanRows,
            preferredPage = preferredPage
        )
        if (slot == null) {
            val candidates = buildList {
                for (c in targetCols downTo safeMinCols) {
                    for (r in targetRows downTo safeMinRows) {
                        if (c == targetCols && r == targetRows) continue
                        add(c to r)
                    }
                }
            }.sortedWith(
                compareByDescending<Pair<Int, Int>> { it.first * it.second }
                    .thenByDescending { it.first }
                    .thenByDescending { it.second }
            )
            for ((c, r) in candidates) {
                val found = HomePlacementSolver.findNextFreeHomeSlotWithSpan(
                    placements = current,
                    grid = grid,
                    spanCols = c,
                    spanRows = r,
                    preferredPage = preferredPage
                )
                if (found != null) {
                    spanCols = c
                    spanRows = r
                    slot = found
                    break
                }
            }
        }
        val resolvedSlot = slot ?: return false

        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.HOME.name,
                pageIndex = resolvedSlot.pageIndex,
                column = resolvedSlot.column,
                row = resolvedSlot.row,
                dockSlot = -1,
                packageName = providerPackage,
                activityName = providerClass,
                userSerial = 0L,
                itemType = PlacementItemType.APP_WIDGET.name,
                spanCols = spanCols,
                spanRows = spanRows,
                appWidgetId = appWidgetId
            )
        )
        return true
    }

    suspend fun addShelfAppWidget(
        appWidgetId: Int,
        providerPackage: String,
        providerClass: String,
        preferredSpanCols: Int,
        preferredSpanRows: Int,
        formFactor: DeviceFormFactor
    ): Boolean {
        val shelfOrder = dao.getPlacements(formFactor.name)
            .count { it.container == PlacementContainer.SHELF.name }
        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.SHELF.name,
                pageIndex = 0,
                column = 0,
                row = shelfOrder,
                dockSlot = -1,
                packageName = providerPackage,
                activityName = providerClass,
                userSerial = 0L,
                itemType = PlacementItemType.APP_WIDGET.name,
                spanCols = preferredSpanCols.coerceIn(1, 4),
                spanRows = preferredSpanRows.coerceIn(1, 4),
                appWidgetId = appWidgetId
            )
        )
        return true
    }

    suspend fun addShelfBuiltinWidget(
        type: BuiltinWidgetType,
        formFactor: DeviceFormFactor
    ): Long? {
        if (type == BuiltinWidgetType.WIDGET_STACK) return null
        val shelfOrder = dao.getPlacements(formFactor.name)
            .count { it.container == PlacementContainer.SHELF.name }
        return dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.SHELF.name,
                pageIndex = 0,
                column = 0,
                row = shelfOrder,
                dockSlot = -1,
                packageName = "builtin.widget",
                activityName = type.name,
                userSerial = 0L,
                itemType = PlacementItemType.BUILTIN_WIDGET.name,
                builtinWidgetType = type.name,
                spanCols = 4,
                spanRows = type.defaultSpanRows.coerceIn(1, 4)
            )
        )
    }

    suspend fun resizeHomePlacementBounds(
        placement: HomePlacementEntity,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        newColumn: Int,
        newRow: Int,
        newSpanCols: Int,
        newSpanRows: Int
    ): Boolean {
        if (placement.container != PlacementContainer.HOME.name) return false
        val all = dao.getPlacements(formFactor.name)
        if (!HomePlacementSolver.canPlaceWithSpan(
                placements = all,
                grid = grid,
                pageIndex = placement.pageIndex,
                column = newColumn,
                row = newRow,
                spanCols = newSpanCols,
                spanRows = newSpanRows,
                excludePlacementId = placement.id
            )
        ) {
            return false
        }
        dao.updatePlacementBounds(placement.id, newColumn, newRow, newSpanCols, newSpanRows)
        return true
    }

    suspend fun resizeHomePlacement(
        placement: HomePlacementEntity,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        newSpanCols: Int,
        newSpanRows: Int
    ): Boolean {
        return resizeHomePlacementBounds(
            placement = placement,
            formFactor = formFactor,
            grid = grid,
            newColumn = placement.column,
            newRow = placement.row,
            newSpanCols = newSpanCols,
            newSpanRows = newSpanRows
        )
    }

    suspend fun resizeShelfWidgetRows(placementId: Long, newSpanRows: Int) {
        dao.updatePlacementSpan(
            placementId = placementId,
            spanCols = 4,
            spanRows = newSpanRows.coerceIn(1, 4)
        )
    }

    suspend fun moveShelfWidget(
        formFactor: DeviceFormFactor,
        placementId: Long,
        direction: Int
    ) {
        if (direction == 0) return
        val shelf = dao.getPlacements(formFactor.name)
            .filter { it.container == PlacementContainer.SHELF.name }
            .sortedWith(compareBy<HomePlacementEntity> { it.row }.thenBy { it.id })
        val currentIdx = shelf.indexOfFirst { it.id == placementId }
        if (currentIdx < 0) return
        val targetIdx = (currentIdx + direction).coerceIn(0, shelf.lastIndex)
        if (targetIdx == currentIdx) return
        val reordered = shelf.toMutableList()
        val moved = reordered.removeAt(currentIdx)
        reordered.add(targetIdx, moved)
        dao.reorderShelfPlacements(reordered.map { it.id })
    }

    suspend fun updateWidgetConfig(placementId: Long, configJson: String?) {
        dao.updateWidgetConfig(placementId, configJson)
    }

    suspend fun updatePlacementLabel(placementId: Long, customLabel: String?) {
        dao.updatePlacementLabel(placementId, customLabel?.trim()?.takeIf { it.isNotEmpty() })
    }

    suspend fun addPinnedShortcutToHome(
        packageName: String,
        shortcutId: String,
        userSerial: Long,
        label: String?,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        preferredPage: Int = 0
    ): Boolean {
        val current = dao.getPlacements(formFactor.name)
        val slot = HomePlacementSolver.findNextFreeHomeSlot(current, grid, preferredPage)
            ?: return false
        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.HOME.name,
                pageIndex = slot.pageIndex,
                column = slot.column,
                row = slot.row,
                dockSlot = -1,
                packageName = packageName,
                activityName = shortcutId,
                userSerial = userSerial,
                customLabel = label?.trim()?.takeIf { it.isNotEmpty() },
                itemType = PlacementItemType.SHORTCUT.name
            )
        )
        return true
    }

    suspend fun saveScribbleNote(placementId: Long, content: String) {
        dao.upsertScribbleNote(
            ScribbleNoteEntity(
                placementId = placementId,
                content = content,
                updatedAtEpochMs = System.currentTimeMillis()
            )
        )
    }

    fun observeLinkNotes(): Flow<List<LinkNoteItem>> {
        return observeScribbleNotesMap().map { notesMap ->
            LinkNotesCodec.parse(notesMap[LinkNotesCodec.LINK_NOTES_PLACEMENT_ID]?.content)
        }
    }

    suspend fun saveLinkNote(
        title: String,
        url: String?,
        packageName: String? = null,
        shortcutId: String? = null,
        userSerial: Long = 0L,
        sourceLabel: String? = null,
        note: String? = null
    ) {
        val currentRaw = dao.getAllScribbleNotes()
            .firstOrNull { it.placementId == LinkNotesCodec.LINK_NOTES_PLACEMENT_ID }
            ?.content
        val current = LinkNotesCodec.parse(currentRaw)
        val updated = LinkNotesCodec.upsertLink(
            existing = current,
            title = title,
            url = url,
            packageName = packageName,
            shortcutId = shortcutId,
            userSerial = userSerial,
            sourceLabel = sourceLabel,
            note = note
        )
        saveScribbleNote(
            placementId = LinkNotesCodec.LINK_NOTES_PLACEMENT_ID,
            content = LinkNotesCodec.encode(updated)
        )
    }

    suspend fun updateLinkNote(
        id: String,
        title: String,
        url: String?,
        note: String?
    ) {
        val currentRaw = dao.getAllScribbleNotes()
            .firstOrNull { it.placementId == LinkNotesCodec.LINK_NOTES_PLACEMENT_ID }
            ?.content
        val updated = LinkNotesCodec.updateLink(
            existing = LinkNotesCodec.parse(currentRaw),
            id = id,
            title = title,
            url = url,
            note = note
        )
        saveScribbleNote(
            placementId = LinkNotesCodec.LINK_NOTES_PLACEMENT_ID,
            content = LinkNotesCodec.encode(updated)
        )
    }

    suspend fun deleteLinkNote(id: String) {
        val currentRaw = dao.getAllScribbleNotes()
            .firstOrNull { it.placementId == LinkNotesCodec.LINK_NOTES_PLACEMENT_ID }
            ?.content
        val updated = LinkNotesCodec.removeLink(
            existing = LinkNotesCodec.parse(currentRaw),
            id = id
        )
        saveScribbleNote(
            placementId = LinkNotesCodec.LINK_NOTES_PLACEMENT_ID,
            content = LinkNotesCodec.encode(updated)
        )
    }

    suspend fun clearAllLinkNotes() {
        saveScribbleNote(
            placementId = LinkNotesCodec.LINK_NOTES_PLACEMENT_ID,
            content = "[]"
        )
    }

    suspend fun createFolderFromApp(
        title: String,
        sourcePlacement: HomePlacementEntity
    ): Long {
        val folderId = dao.insertFolder(FolderEntity(title = title.ifBlank { "Folder" }))
        dao.insertFolderItem(
            FolderItemEntity(
                folderId = folderId,
                packageName = sourcePlacement.packageName,
                activityName = sourcePlacement.activityName,
                userSerial = sourcePlacement.userSerial,
                sortOrder = 0,
                itemType = sourcePlacement.itemType,
                customLabel = sourcePlacement.customLabel
            )
        )
        dao.insertPlacement(
            sourcePlacement.copy(
                packageName = "",
                activityName = "",
                userSerial = 0L,
                customLabel = null,
                itemType = PlacementItemType.FOLDER.name,
                folderId = folderId,
                spanCols = 1,
                spanRows = 1
            )
        )
        return folderId
    }

    suspend fun createEmptyFolderOnHome(
        title: String,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        preferredPage: Int
    ): Long? {
        val current = dao.getPlacements(formFactor.name)
        val slot = HomePlacementSolver.findNextFreeHomeSlot(current, grid, preferredPage)
            ?: return null
        val folderId = dao.insertFolder(FolderEntity(title = title.ifBlank { "Folder" }))
        dao.insertPlacement(
            HomePlacementEntity(
                formFactor = formFactor.name,
                container = PlacementContainer.HOME.name,
                pageIndex = slot.pageIndex,
                column = slot.column,
                row = slot.row,
                dockSlot = -1,
                packageName = "",
                activityName = "",
                userSerial = 0L,
                itemType = PlacementItemType.FOLDER.name,
                folderId = folderId,
                spanCols = 1,
                spanRows = 1
            )
        )
        return folderId
    }

    suspend fun groupPlacementsIntoFolder(
        title: String,
        movingApp: HomePlacementEntity,
        targetApp: HomePlacementEntity
    ): Long {
        return dao.createFolderFromTwoPlacements(
            title = title.ifBlank { "Folder" },
            primaryPlacement = targetApp,
            secondaryPlacement = movingApp
        )
    }

    suspend fun groupDrawerAppWithPlacementIntoFolder(
        title: String,
        drawerApp: InstalledApp,
        targetAppPlacement: HomePlacementEntity
    ): Long {
        val folderId = dao.insertFolder(FolderEntity(title = title.ifBlank { "Folder" }))
        dao.insertFolderItems(
            listOf(
                FolderItemEntity(
                    folderId = folderId,
                    packageName = targetAppPlacement.packageName,
                    activityName = targetAppPlacement.activityName,
                    userSerial = targetAppPlacement.userSerial,
                    sortOrder = 0,
                    itemType = targetAppPlacement.itemType,
                    customLabel = targetAppPlacement.customLabel
                ),
                FolderItemEntity(
                    folderId = folderId,
                    packageName = drawerApp.packageName,
                    activityName = drawerApp.activityName,
                    userSerial = drawerApp.userSerial,
                    sortOrder = 1,
                    itemType = PlacementItemType.APP.name
                )
            )
        )
        dao.insertPlacement(
            targetAppPlacement.copy(
                packageName = "",
                activityName = "",
                userSerial = 0L,
                customLabel = null,
                itemType = PlacementItemType.FOLDER.name,
                folderId = folderId,
                spanCols = 1,
                spanRows = 1
            )
        )
        return folderId
    }

    suspend fun moveHomeAppIntoFolder(
        movingApp: HomePlacementEntity,
        folderId: Long
    ) {
        val currentItems = dao.getFolderItems(folderId)
        val alreadyPresent = currentItems.any {
            it.itemType == movingApp.itemType &&
                it.packageName == movingApp.packageName &&
                it.activityName == movingApp.activityName &&
                it.userSerial == movingApp.userSerial
        }
        if (!alreadyPresent) {
            val nextOrder = (currentItems.maxOfOrNull { it.sortOrder } ?: -1) + 1
            dao.insertFolderItem(
                FolderItemEntity(
                    folderId = folderId,
                    packageName = movingApp.packageName,
                    activityName = movingApp.activityName,
                    userSerial = movingApp.userSerial,
                    sortOrder = nextOrder,
                    itemType = movingApp.itemType,
                    customLabel = movingApp.customLabel
                )
            )
        }
        dao.deletePlacementById(movingApp.id)
    }

    suspend fun addAppToFolder(folderId: Long, app: InstalledApp): Boolean {
        val currentItems = dao.getFolderItems(folderId)
        val alreadyPresent = currentItems.any {
            it.itemType == PlacementItemType.APP.name &&
                it.packageName == app.packageName &&
                it.activityName == app.activityName &&
                it.userSerial == app.userSerial
        }
        if (alreadyPresent) return false
        val nextOrder = (currentItems.maxOfOrNull { it.sortOrder } ?: -1) + 1
        dao.insertFolderItem(
            FolderItemEntity(
                folderId = folderId,
                packageName = app.packageName,
                activityName = app.activityName,
                userSerial = app.userSerial,
                sortOrder = nextOrder,
                itemType = PlacementItemType.APP.name
            )
        )
        return true
    }

    suspend fun removeAppFromFolder(itemId: Long) {
        dao.deleteFolderItemById(itemId)
    }

    suspend fun updateFolder(
        folderId: Long,
        title: String? = null,
        coverStyle: FolderCoverStyle? = null,
        glyphKey: String? = null,
        customCoverAppKey: String? = null,
        popupColumns: Int? = null,
        popupRows: Int? = null,
        folderShape: FolderShapePreset? = null,
        backgroundStyle: FolderBackgroundPreset? = null,
        customBgColorArgb: Long? = null
    ) {
        val existing = dao.getFolder(folderId) ?: return
        dao.updateFolder(
            existing.copy(
                title = title?.trim()?.ifEmpty { existing.title } ?: existing.title,
                coverStyle = coverStyle?.name ?: existing.coverStyle,
                glyphKey = glyphKey ?: existing.glyphKey,
                customCoverAppKey = customCoverAppKey ?: existing.customCoverAppKey,
                popupColumns = (popupColumns ?: existing.popupColumns).coerceIn(2, 5),
                popupRows = (popupRows ?: existing.popupRows).coerceIn(2, 5),
                folderShape = folderShape?.name ?: existing.folderShape,
                backgroundStyle = backgroundStyle?.name ?: existing.backgroundStyle,
                customBgColorArgb = customBgColorArgb ?: existing.customBgColorArgb
            )
        )
    }

    suspend fun resizeFolderHomeFootprint(
        placement: HomePlacementEntity,
        formFactor: DeviceFormFactor,
        grid: GridSpec,
        newSpanCols: Int,
        newSpanRows: Int
    ): Boolean {
        if (placement.container != PlacementContainer.HOME.name) return false
        val all = dao.getPlacements(formFactor.name)
        if (!HomePlacementSolver.canPlaceWithSpan(
                placements = all,
                grid = grid,
                pageIndex = placement.pageIndex,
                column = placement.column,
                row = placement.row,
                spanCols = newSpanCols,
                spanRows = newSpanRows,
                excludePlacementId = placement.id
            )
        ) {
            return false
        }
        dao.updatePlacementSpan(placement.id, newSpanCols, newSpanRows)
        return true
    }

    suspend fun dissolveFolder(placement: HomePlacementEntity, folderId: Long) {
        dao.dissolveFolder(placement, folderId)
    }

    suspend fun createCategory(name: String, iconKey: String? = null): Long? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val nextOrder = (dao.getCategories().maxOfOrNull { it.sortOrder } ?: -1) + 1
        return dao.insertCategory(
            AppCategoryEntity(
                name = trimmed,
                systemKey = null,
                sortOrder = nextOrder,
                iconKey = iconKey
            )
        )
    }

    suspend fun updateCategory(categoryId: Long, newName: String, iconKey: String?) {
        val trimmed = newName.trim()
        if (trimmed.isNotEmpty()) {
            dao.updateCategory(categoryId, trimmed, iconKey)
        }
    }

    suspend fun deleteCategory(categoryId: Long) {
        dao.clearCategoryAssignments(categoryId)
        dao.deleteCategory(categoryId)
    }

    suspend fun assignAppCategory(appKey: String, categoryId: Long?) {
        val existing = dao.getOverride(appKey)
        dao.upsertOverride(
            existing?.copy(categoryId = categoryId)
                ?: AppOverrideEntity(appKey = appKey, categoryId = categoryId, isHidden = false)
        )
    }

    suspend fun assignAppCategoriesBatch(assignments: Map<String, Long?>) {
        if (assignments.isEmpty()) return
        val existingByKey = assignments.keys.associateWith { key -> dao.getOverride(key) }
        val toUpsert = assignments.map { (appKey, categoryId) ->
            val existing = existingByKey[appKey]
            existing?.copy(categoryId = categoryId)
                ?: AppOverrideEntity(appKey = appKey, categoryId = categoryId, isHidden = false)
        }
        dao.upsertOverrides(toUpsert)
    }

    suspend fun setAppHidden(appKey: String, hidden: Boolean) {
        val existing = dao.getOverride(appKey)
        dao.upsertOverride(
            existing?.copy(isHidden = hidden)
                ?: AppOverrideEntity(appKey = appKey, categoryId = null, isHidden = hidden)
        )
    }

    suspend fun setAppCustomPresentation(
        appKey: String,
        customIconPack: String?,
        customIconDrawable: String?,
        customLabel: String?
    ) {
        val existing = dao.getOverride(appKey)
        dao.upsertOverride(
            (existing ?: AppOverrideEntity(appKey = appKey)).copy(
                customIconPack = customIconPack?.takeIf { it.isNotBlank() },
                customIconDrawable = customIconDrawable?.takeIf { it.isNotBlank() },
                customLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() }
            )
        )
    }
}
