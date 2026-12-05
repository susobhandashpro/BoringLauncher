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

    @Query("SELECT * FROM home_placements WHERE formFactor = :formFactor")
    fun observePlacements(formFactor: String): Flow<List<HomePlacementEntity>>

    @Query("SELECT * FROM home_placements WHERE formFactor = :formFactor")
    suspend fun getPlacements(formFactor: String): List<HomePlacementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlacement(entity: HomePlacementEntity): Long

    @Query("DELETE FROM home_placements WHERE id = :id")
    suspend fun deletePlacementById(id: Long)

    @Query(
        "DELETE FROM home_placements WHERE itemType = 'APP' AND packageName = :packageName AND userSerial = :userSerial"
    )
    suspend fun deletePlacementsForPackage(packageName: String, userSerial: Long)

    @Query(
        "UPDATE home_placements SET spanCols = :spanCols, spanRows = :spanRows WHERE id = :placementId"
    )
    suspend fun updatePlacementSpan(placementId: Long, spanCols: Int, spanRows: Int)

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
                    sortOrder = 0
                ),
                FolderItemEntity(
                    folderId = folderId,
                    packageName = secondaryPlacement.packageName,
                    activityName = secondaryPlacement.activityName,
                    userSerial = secondaryPlacement.userSerial,
                    sortOrder = 1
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
}
