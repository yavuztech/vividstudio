package com.yavuztech.vividstudio.data

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.yavuztech.vividstudio.data.presets.PresetDao
import com.yavuztech.vividstudio.data.presets.PresetEntity

@Database(
    entities = [PresetEntity::class],
    version = 2,
    exportSchema = true,
)
@TypeConverters(RoomConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun presetDao(): PresetDao

    companion object {
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE presets ADD COLUMN warmth REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE presets ADD COLUMN vignette REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE presets ADD COLUMN sharpen REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE presets ADD COLUMN rotationQuarterTurns INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE presets ADD COLUMN cropAspectRatio REAL")
            }
        }
    }
}
