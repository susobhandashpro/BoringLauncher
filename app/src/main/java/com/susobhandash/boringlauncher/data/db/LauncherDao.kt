package com.susobhandash.boringlauncher.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    @Query("DELETE FROM home_placements WHERE formFactor = :formFactor")
    suspend fun deletePlacementsForFormFactor(formFactor: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlacements(entities: List<HomePlacementEntity>)

    @Transaction
    suspend fun copyScopeSnapshot(
        sourceFormFactor: String,
        targetFormFactor: String,
        transformedSourcePlacements: List<HomePlacementEntity>
    ) {
        val existingTarget = getPlacements(targetFormFactor)
        if (existingTarget.isNotEmpty()) return
        transformedSourcePlacements.forEach { placement ->
            // Skip 3rd-party APP_WIDGETs when cloning across orientations so removing one
            // never destroys the original orientation's bound appWidgetId.
            if (placement.itemType == PlacementItemType.APP_WIDGET.name) return@forEach
            val newFolderId = if (placement.itemType == PlacementItemType.FOLDER.name) {
                val oldFolderId = placement.folderId ?: return@forEach
                val folder = getFolder(oldFolderId) ?: return@forEach
                val clonedFolderId = insertFolder(folder.copy(id = 0))
                val items = getFolderItems(oldFolderId)
                if (items.isNotEmpty()) {
                    insertFolderItems(items.map { it.copy(id = 0, folderId = clonedFolderId) })
                }
                clonedFolderId
            } else {
                null
            }
            val newPlacementId = insertPlacement(
                placement.copy(
                    id = 0,
                    formFactor = targetFormFactor,
                    folderId = newFolderId
                )
            )
            val oldNote = getAllScribbleNotes().firstOrNull { it.placementId == placement.id }
            if (oldNote != null) {
                upsertScribbleNote(oldNote.copy(placementId = newPlacementId))
            }
            val stackItems = getWidgetStackItems(placement.id)
            stackItems.forEach { child ->
                if (child.itemType == PlacementItemType.APP_WIDGET.name) return@forEach
                val newItemId = insertWidgetStackItem(child.copy(id = 0, stackPlacementId = newPlacementId))
                val childNoteId = STACK_SCRIBBLE_ID_OFFSET - child.id
                val childNote = getAllScribbleNotes().firstOrNull { it.placementId == childNoteId }
                if (childNote != null) {
                    upsertScribbleNote(childNote.copy(placementId = STACK_SCRIBBLE_ID_OFFSET - newItemId))
                }
            }
        }
    }

    @Transaction
    suspend fun replaceScopePlacementsFromProfile(
        targetFormFactor: String,
        folders: List<FolderEntity>,
        folderItems: List<FolderItemEntity>,
        placements: List<HomePlacementEntity>,
        scribbleNotes: List<ScribbleNoteEntity>,
        widgetStackItems: List<WidgetStackItemEntity>
    ) {
        val existing = getPlacements(targetFormFactor)
        val existingIds = existing.map { it.id }.toSet()
        existing.forEach { old ->
            val oldChildren = getWidgetStackItems(old.id)
            oldChildren.forEach { child ->
                deleteScribbleNote(STACK_SCRIBBLE_ID_OFFSET - child.id)
            }
            deleteWidgetStackItemsByStackId(old.id)
            deleteScribbleNote(old.id)
            if (old.itemType == PlacementItemType.FOLDER.name && old.folderId != null) {
                val usedElsewhere = getAllPlacements().any { it.id !in existingIds && it.folderId == old.folderId }
                if (!usedElsewhere) {
                    deleteFolderItemsByFolderId(old.folderId)
                    deleteFolder(old.folderId)
                }
            }
        }
        deletePlacementsForFormFactor(targetFormFactor)

        val folderIdMap = HashMap<Long, Long>(folders.size)
        folders.forEach { folder ->
            val newId = insertFolder(folder.copy(id = 0))
            folderIdMap[folder.id] = newId
        }
        val remappedFolderItems = folderItems.mapNotNull { item ->
            val mappedFolderId = folderIdMap[item.folderId] ?: return@mapNotNull null
            item.copy(id = 0, folderId = mappedFolderId)
        }
        if (remappedFolderItems.isNotEmpty()) {
            insertFolderItems(remappedFolderItems)
        }

        val placementIdMap = HashMap<Long, Long>(placements.size)
        placements.forEach { placement ->
            if (placement.itemType == PlacementItemType.APP_WIDGET.name) return@forEach
            val remappedFolderId = if (placement.itemType == PlacementItemType.FOLDER.name) {
                placement.folderId?.let { oldId -> folderIdMap[oldId] } ?: return@forEach
            } else {
                null
            }
            val newId = insertPlacement(
                placement.copy(
                    id = 0,
                    formFactor = targetFormFactor,
                    folderId = remappedFolderId
                )
            )
            placementIdMap[placement.id] = newId
        }

        val stackItemIdMap = HashMap<Long, Long>(widgetStackItems.size)
        widgetStackItems.forEach { child ->
            if (child.itemType == PlacementItemType.APP_WIDGET.name) return@forEach
            val mappedStackId = placementIdMap[child.stackPlacementId] ?: return@forEach
            val newItemId = insertWidgetStackItem(child.copy(id = 0, stackPlacementId = mappedStackId))
            stackItemIdMap[child.id] = newItemId
        }

        scribbleNotes.forEach { note ->
            val targetId = when {
                note.placementId <= STACK_SCRIBBLE_ID_OFFSET -> {
                    val oldItemId = -note.placementId + STACK_SCRIBBLE_ID_OFFSET
                    val mappedItemId = stackItemIdMap[oldItemId] ?: return@forEach
                    STACK_SCRIBBLE_ID_OFFSET - mappedItemId
                }
                note.placementId < 0L -> return@forEach
                else -> placementIdMap[note.placementId] ?: return@forEach
            }
            upsertScribbleNote(note.copy(placementId = targetId))
        }
    }

    @Query("SELECT * FROM home_placements WHERE formFactor = :formFactor")
    fun observePlacements(formFactor: String): Flow<List<HomePlacementEntity>>

    @Query("SELECT * FROM home_placements WHERE formFactor = :formFactor")
    suspend fun getPlacements(formFactor: String): List<HomePlacementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlacement(entity: HomePlacementEntity): Long

    @Query("DELETE FROM home_placements WHERE id = :id")
    suspend fun deletePlacementById(id: Long)

    @Query(
        "DELETE FROM home_placements WHERE itemType IN ('APP', 'SHORTCUT') AND packageName = :packageName AND userSerial = :userSerial"
    )
    suspend fun deletePlacementsForPackage(packageName: String, userSerial: Long)

    @Query(
        "UPDATE home_placements SET spanCols = :spanCols, spanRows = :spanRows WHERE id = :placementId"
    )
    suspend fun updatePlacementSpan(placementId: Long, spanCols: Int, spanRows: Int)

    @Query("UPDATE home_placements SET row = :row WHERE id = :placementId")
    suspend fun updatePlacementRow(placementId: Long, row: Int)

    @Transaction
    suspend fun reorderShelfPlacements(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            updatePlacementRow(id, index)
        }
    }

    @Query(
        "UPDATE home_placements SET column = :column, row = :row, spanCols = :spanCols, spanRows = :spanRows WHERE id = :placementId"
    )
    suspend fun updatePlacementBounds(
        placementId: Long,
        column: Int,
        row: Int,
        spanCols: Int,
        spanRows: Int
    )

    @Query("UPDATE home_placements SET widgetConfigJson = :configJson WHERE id = :placementId")
    suspend fun updateWidgetConfig(placementId: Long, configJson: String?)

    @Query("UPDATE home_placements SET customLabel = :customLabel WHERE id = :placementId")
    suspend fun updatePlacementLabel(placementId: Long, customLabel: String?)

    @Query("SELECT * FROM scribble_notes")
    fun observeAllScribbleNotes(): Flow<List<ScribbleNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertScribbleNote(note: ScribbleNoteEntity)

    @Query("DELETE FROM scribble_notes WHERE placementId = :placementId")
    suspend fun deleteScribbleNote(placementId: Long)

    @Transaction
    suspend fun moveOrSwapPlacement(
        moving: HomePlacementEntity,
        targetContainer: String,
        targetPageIndex: Int,
        targetColumn: Int,
        targetRow: Int,
        targetDockSlot: Int,
        occupant: HomePlacementEntity?
    ) {
        val nextSpanCols = if (targetContainer == PlacementContainer.DOCK.name) 1 else moving.spanCols
        val nextSpanRows = if (targetContainer == PlacementContainer.DOCK.name) 1 else moving.spanRows
        if (occupant != null && occupant.id != moving.id) {
            val occupantSpanCols = if (moving.container == PlacementContainer.DOCK.name) 1 else occupant.spanCols
            val occupantSpanRows = if (moving.container == PlacementContainer.DOCK.name) 1 else occupant.spanRows
            insertPlacement(
                occupant.copy(
                    container = moving.container,
                    pageIndex = moving.pageIndex,
                    column = moving.column,
                    row = moving.row,
                    dockSlot = moving.dockSlot,
                    spanCols = occupantSpanCols,
                    spanRows = occupantSpanRows
                )
            )
        }
        insertPlacement(
            moving.copy(
                container = targetContainer,
                pageIndex = targetPageIndex,
                column = targetColumn,
                row = targetRow,
                dockSlot = targetDockSlot,
                spanCols = nextSpanCols,
                spanRows = nextSpanRows
            )
        )
    }

    @Query("SELECT * FROM folders")
    fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders WHERE id = :folderId")
    suspend fun getFolder(folderId: Long): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: FolderEntity): Long

    @Update
    suspend fun updateFolder(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :folderId")
    suspend fun deleteFolder(folderId: Long)

    @Query("SELECT * FROM folder_items ORDER BY sortOrder ASC, id ASC")
    fun observeAllFolderItems(): Flow<List<FolderItemEntity>>

    @Query("SELECT * FROM folder_items WHERE folderId = :folderId ORDER BY sortOrder ASC, id ASC")
    suspend fun getFolderItems(folderId: Long): List<FolderItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItem(item: FolderItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderItems(items: List<FolderItemEntity>)

    @Query("DELETE FROM folder_items WHERE id = :itemId")
    suspend fun deleteFolderItemById(itemId: Long)

    @Query("DELETE FROM folder_items WHERE folderId = :folderId")
    suspend fun deleteFolderItemsByFolderId(folderId: Long)

    @Query("DELETE FROM folder_items WHERE packageName = :packageName AND userSerial = :userSerial")
    suspend fun deleteFolderItemsForPackage(packageName: String, userSerial: Long)

    @Transaction
    suspend fun createFolderFromTwoPlacements(
        title: String,
        primaryPlacement: HomePlacementEntity,
        secondaryPlacement: HomePlacementEntity
    ): Long {
        val folderId = insertFolder(FolderEntity(title = title))
        insertFolderItems(
            listOf(
                FolderItemEntity(
                    folderId = folderId,
                    packageName = primaryPlacement.packageName,
                    activityName = primaryPlacement.activityName,
                    userSerial = primaryPlacement.userSerial,
                    sortOrder = 0,
                    itemType = primaryPlacement.itemType,
                    customLabel = primaryPlacement.customLabel
                ),
                FolderItemEntity(
                    folderId = folderId,
                    packageName = secondaryPlacement.packageName,
                    activityName = secondaryPlacement.activityName,
                    userSerial = secondaryPlacement.userSerial,
                    sortOrder = 1,
                    itemType = secondaryPlacement.itemType,
                    customLabel = secondaryPlacement.customLabel
                )
            )
        )
        deletePlacementById(secondaryPlacement.id)
        insertPlacement(
            primaryPlacement.copy(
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

    @Transaction
    suspend fun dissolveFolder(placement: HomePlacementEntity, folderId: Long) {
        deleteFolderItemsByFolderId(folderId)
        deleteFolder(folderId)
        deletePlacementById(placement.id)
    }

    @Query("SELECT * FROM app_categories ORDER BY sortOrder ASC, name ASC")
    fun observeCategories(): Flow<List<AppCategoryEntity>>

    @Query("SELECT * FROM app_categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getCategories(): List<AppCategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: AppCategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategories(categories: List<AppCategoryEntity>): List<Long>

    @Query("UPDATE app_categories SET name = :newName, iconKey = :iconKey WHERE id = :categoryId")
    suspend fun updateCategory(categoryId: Long, newName: String, iconKey: String?)

    @Query("DELETE FROM app_categories WHERE id = :categoryId")
    suspend fun deleteCategory(categoryId: Long)

    @Query("UPDATE app_overrides SET categoryId = NULL WHERE categoryId = :categoryId")
    suspend fun clearCategoryAssignments(categoryId: Long)

    @Query("SELECT * FROM app_overrides")
    fun observeOverrides(): Flow<List<AppOverrideEntity>>

    @Query("SELECT * FROM app_overrides WHERE appKey = :appKey")
    suspend fun getOverride(appKey: String): AppOverrideEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverride(override: AppOverrideEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOverrides(overrides: List<AppOverrideEntity>)

    // Full-snapshot queries and atomic restore support for backup export/import.

    @Query("SELECT * FROM home_placements ORDER BY id ASC")
    suspend fun getAllPlacements(): List<HomePlacementEntity>

    @Query("SELECT * FROM folders ORDER BY id ASC")
    suspend fun getAllFolders(): List<FolderEntity>

    @Query("SELECT * FROM folder_items ORDER BY folderId ASC, sortOrder ASC, id ASC")
    suspend fun getAllFolderItems(): List<FolderItemEntity>

    @Query("SELECT * FROM app_overrides ORDER BY appKey ASC")
    suspend fun getAllOverrides(): List<AppOverrideEntity>

    @Query("SELECT * FROM scribble_notes ORDER BY placementId ASC")
    suspend fun getAllScribbleNotes(): List<ScribbleNoteEntity>

    @Query("DELETE FROM home_placements")
    suspend fun deleteAllPlacements()

    @Query("DELETE FROM folder_items")
    suspend fun deleteAllFolderItems()

    @Query("DELETE FROM folders")
    suspend fun deleteAllFolders()

    @Query("DELETE FROM app_categories")
    suspend fun deleteAllCategories()

    @Query("DELETE FROM app_overrides")
    suspend fun deleteAllOverrides()

    @Query("DELETE FROM scribble_notes")
    suspend fun deleteAllScribbleNotes()

    @Query("SELECT * FROM widget_stack_items ORDER BY sortOrder ASC, id ASC")
    fun observeAllWidgetStackItems(): Flow<List<WidgetStackItemEntity>>

    @Query("SELECT * FROM widget_stack_items ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllWidgetStackItems(): List<WidgetStackItemEntity>

    @Query("SELECT * FROM widget_stack_items WHERE stackPlacementId = :stackPlacementId ORDER BY sortOrder ASC, id ASC")
    suspend fun getWidgetStackItems(stackPlacementId: Long): List<WidgetStackItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWidgetStackItem(item: WidgetStackItemEntity): Long

    @Query("UPDATE widget_stack_items SET sortOrder = :sortOrder WHERE id = :id")
    suspend fun updateWidgetStackItemOrder(id: Long, sortOrder: Int)

    @Query("UPDATE widget_stack_items SET widgetConfigJson = :configJson WHERE id = :id")
    suspend fun updateWidgetStackItemConfig(id: Long, configJson: String?)

    @Query("DELETE FROM widget_stack_items WHERE id = :id")
    suspend fun deleteWidgetStackItemById(id: Long)

    @Query("DELETE FROM widget_stack_items WHERE stackPlacementId = :stackPlacementId")
    suspend fun deleteWidgetStackItemsByStackId(stackPlacementId: Long)

    @Query("DELETE FROM widget_stack_items")
    suspend fun deleteAllWidgetStackItems()

    @Transaction
    suspend fun reorderWidgetStackItems(orderedIds: List<Long>) {
        orderedIds.forEachIndexed { index, id ->
            updateWidgetStackItemOrder(id, index)
        }
    }

    /**
     * Atomically replaces workspace database tables from a validated backup payload,
     * remapping auto-generated IDs and returning old -> new category ID mappings.
     */
    @Transaction
    suspend fun replaceWorkspaceSnapshot(
        categories: List<AppCategoryEntity>,
        overrides: List<AppOverrideEntity>,
        folders: List<FolderEntity>,
        folderItems: List<FolderItemEntity>,
        placements: List<HomePlacementEntity>,
        scribbleNotes: List<ScribbleNoteEntity>,
        widgetStackItems: List<WidgetStackItemEntity> = emptyList()
    ): Map<Long, Long> {
        deleteAllWidgetStackItems()
        deleteAllScribbleNotes()
        deleteAllPlacements()
        deleteAllFolderItems()
        deleteAllFolders()
        deleteAllOverrides()
        deleteAllCategories()

        val categoryIdMap = HashMap<Long, Long>(categories.size)
        categories.forEach { cat ->
            val newId = insertCategory(cat.copy(id = 0))
            categoryIdMap[cat.id] = newId
        }

        if (overrides.isNotEmpty()) {
            val remappedOverrides = overrides.map { ov ->
                ov.copy(categoryId = ov.categoryId?.let { oldCat -> categoryIdMap[oldCat] })
            }
            upsertOverrides(remappedOverrides)
        }

        val folderIdMap = HashMap<Long, Long>(folders.size)
        folders.forEach { folder ->
            val newId = insertFolder(folder.copy(id = 0))
            folderIdMap[folder.id] = newId
        }

        val remappedFolderItems = folderItems.mapNotNull { item ->
            val mappedFolderId = folderIdMap[item.folderId] ?: return@mapNotNull null
            item.copy(id = 0, folderId = mappedFolderId)
        }
        if (remappedFolderItems.isNotEmpty()) {
            insertFolderItems(remappedFolderItems)
        }

        val placementIdMap = HashMap<Long, Long>(placements.size)
        placements.forEach { placement ->
            val remappedFolderId = if (placement.itemType == PlacementItemType.FOLDER.name) {
                placement.folderId?.let { oldId -> folderIdMap[oldId] } ?: return@forEach
            } else {
                placement.folderId
            }
            val newId = insertPlacement(
                placement.copy(
                    id = 0,
                    folderId = remappedFolderId
                )
            )
            placementIdMap[placement.id] = newId
        }

        val stackItemIdMap = HashMap<Long, Long>(widgetStackItems.size)
        widgetStackItems.forEach { stackItem ->
            val mappedStackId = placementIdMap[stackItem.stackPlacementId] ?: return@forEach
            val newItemId = insertWidgetStackItem(
                stackItem.copy(id = 0, stackPlacementId = mappedStackId)
            )
            stackItemIdMap[stackItem.id] = newItemId
        }

        scribbleNotes.forEach { note ->
            val targetId = when {
                note.placementId <= STACK_SCRIBBLE_ID_OFFSET -> {
                    val oldItemId = -note.placementId + STACK_SCRIBBLE_ID_OFFSET
                    val mappedItemId = stackItemIdMap[oldItemId] ?: return@forEach
                    STACK_SCRIBBLE_ID_OFFSET - mappedItemId
                }
                note.placementId < 0L -> note.placementId
                else -> placementIdMap[note.placementId] ?: return@forEach
            }
            upsertScribbleNote(note.copy(placementId = targetId))
        }

        return categoryIdMap
    }

    companion object {
        const val STACK_SCRIBBLE_ID_OFFSET = -1_000_000L
    }
}
