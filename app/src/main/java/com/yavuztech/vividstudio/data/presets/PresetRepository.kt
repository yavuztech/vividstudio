package com.yavuztech.vividstudio.data.presets

import com.yavuztech.vividstudio.ui.editor.FilterType
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class PresetRepository @Inject constructor(
    private val presetDao: PresetDao,
) {
    fun observePresets(): Flow<List<PresetEntity>> = presetDao.observeAll()

    suspend fun savePreset(
        name: String,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        warmth: Float,
        vignette: Float,
        sharpen: Float,
        filterType: FilterType,
        rotationQuarterTurns: Int,
        cropAspectRatio: Float?,
    ) {
        presetDao.insert(
            PresetEntity(
                name = name,
                brightness = brightness,
                contrast = contrast,
                saturation = saturation,
                warmth = warmth,
                vignette = vignette,
                sharpen = sharpen,
                filterType = filterType,
                rotationQuarterTurns = rotationQuarterTurns,
                cropAspectRatio = cropAspectRatio,
            )
        )
    }
}
