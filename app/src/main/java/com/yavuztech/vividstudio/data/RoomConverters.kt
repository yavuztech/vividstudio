package com.yavuztech.vividstudio.data

import androidx.room.TypeConverter
import com.yavuztech.vividstudio.ui.editor.FilterType

class RoomConverters {
    @TypeConverter
    fun fromFilterType(value: FilterType): String = value.name

    @TypeConverter
    fun toFilterType(value: String): FilterType = runCatching { FilterType.valueOf(value) }
        .getOrDefault(FilterType.None)
}
