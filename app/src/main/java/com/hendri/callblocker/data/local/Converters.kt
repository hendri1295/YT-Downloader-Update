package com.hendri.callblocker.data.local

import androidx.room.TypeConverter
import com.hendri.callblocker.data.model.BlockType

/** Room type converters for enums stored as text. */
class Converters {
    @TypeConverter
    fun fromBlockType(type: BlockType): String = type.name

    @TypeConverter
    fun toBlockType(value: String): BlockType = BlockType.fromName(value)
}
