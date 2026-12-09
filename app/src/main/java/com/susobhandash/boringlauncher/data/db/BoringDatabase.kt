package com.susobhandash.boringlauncher.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        HomePlacementEntity::class,
        FolderEntity::class,
        FolderItemEntity::class,
        AppCategoryEntity::class,
        AppOverrideEntity::class,
        ScribbleNoteEntity::class,
        WidgetStackItemEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class BoringDatabase : RoomDatabase() {
    abstract fun launcherDao(): LauncherDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE home_placements ADD COLUMN itemType TEXT NOT NULL DEFAULT 'APP'"
                )
                db.execSQL(
                    "ALTER TABLE home_placements ADD COLUMN folderId INTEGER"
                )
                db.execSQL(
                    "ALTER TABLE home_placements ADD COLUMN spanCols INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "ALTER TABLE home_placements ADD COLUMN spanRows INTEGER NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `folders` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `coverStyle` TEXT NOT NULL,
                        `glyphKey` TEXT,
                        `customCoverAppKey` TEXT,
                        `popupColumns` INTEGER NOT NULL,
                        `popupRows` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `folder_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `folderId` INTEGER NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `activityName` TEXT NOT NULL,
                        `userSerial` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_overrides ADD COLUMN customIconPack TEXT")
                db.execSQL("ALTER TABLE app_overrides ADD COLUMN customIconDrawable TEXT")
                db.execSQL("ALTER TABLE app_overrides ADD COLUMN customLabel TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE home_placements ADD COLUMN appWidgetId INTEGER NOT NULL DEFAULT -1"
                )
                db.execSQL(
                    "ALTER TABLE home_placements ADD COLUMN builtinWidgetType TEXT"
                )
                db.execSQL(
                    "ALTER TABLE home_placements ADD COLUMN widgetConfigJson TEXT"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `scribble_notes` (
                        `placementId` INTEGER NOT NULL,
                        `content` TEXT NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`placementId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE folders ADD COLUMN folderShape TEXT NOT NULL DEFAULT 'ROUNDED'"
                )
                db.execSQL(
                    "ALTER TABLE folders ADD COLUMN backgroundStyle TEXT NOT NULL DEFAULT 'THEME_DEFAULT'"
                )
                db.execSQL(
                    "ALTER TABLE folders ADD COLUMN customBgColorArgb INTEGER"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_categories ADD COLUMN iconKey TEXT")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `widget_stack_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `stackPlacementId` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `itemType` TEXT NOT NULL,
                        `packageName` TEXT NOT NULL,
                        `activityName` TEXT NOT NULL,
                        `appWidgetId` INTEGER NOT NULL DEFAULT -1,
                        `builtinWidgetType` TEXT,
                        `widgetConfigJson` TEXT
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE folder_items ADD COLUMN itemType TEXT NOT NULL DEFAULT 'APP'"
                )
                db.execSQL(
                    "ALTER TABLE folder_items ADD COLUMN customLabel TEXT"
                )
            }
        }

        fun create(context: Context): BoringDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                BoringDatabase::class.java,
                "boring_launcher.db"
            )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8
                )
                .build()
        }
    }
}
