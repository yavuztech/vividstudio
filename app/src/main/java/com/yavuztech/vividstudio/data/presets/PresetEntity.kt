package com.yavuztech.vividstudio.data.presets

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.yavuztech.vividstudio.ui.editor.FilterType

@Entity(tableName = "presets")
data class PresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val brightness: Float,
    val contrast: Float,
    val saturation: Float,
    val warmth: Float,
    val vignette: Float,
    val sharpen: Float,
    val filterType: FilterType,
    val rotationQuarterTurns: Int,
    val cropAspectRatio: Float?,
)
