package com.yavuztech.vividstudio.data.presets

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PresetDao {
    @Insert
    suspend fun insert(preset: PresetEntity)

    @Query("SELECT * FROM presets ORDER BY id DESC")
    fun observeAll(): Flow<List<PresetEntity>>
}
