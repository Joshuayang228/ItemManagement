package com.example.itemmanagement.data

import android.net.Uri
import androidx.room.TypeConverter
import com.example.itemmanagement.data.model.*
import com.example.itemmanagement.data.entity.WarrantyStatus
import com.example.itemmanagement.data.entity.BorrowStatus
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Date

class Converters {
    private val gson = Gson()

    @TypeConverter
    fun fromTimestamp(value: Long?): Date? {
        return value?.let { Date(it) }
    }

    @TypeConverter
    fun dateToTimestamp(date: Date?): Long? {
        return date?.time
    }

    @TypeConverter
    fun fromOpenStatus(value: OpenStatus?): String? {
        return value?.name
    }

    @TypeConverter
    fun toOpenStatus(value: String?): OpenStatus? {
        return value?.let { runCatching { OpenStatus.valueOf(it) }.getOrNull() }
    }

    @TypeConverter
    fun fromItemStatus(value: ItemStatus): String {
        return value.name
    }

    @TypeConverter
    fun toItemStatus(value: String): ItemStatus {
        return runCatching { ItemStatus.valueOf(value) }.getOrDefault(ItemStatus.IN_STOCK)
    }

    @TypeConverter
    fun fromUriList(value: List<Uri>?): String {
        if (value == null) return ""
        return gson.toJson(value.map { it.toString() })
    }

    @TypeConverter
    fun toUriList(value: String): List<Uri> {
        if (value.isBlank()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<String>>() {}.type
            val stringList = gson.fromJson<List<String>>(value, type) ?: emptyList()
            stringList.mapNotNull { runCatching { Uri.parse(it) }.getOrNull() }
        }.getOrDefault(emptyList())
    }

    // Calendar Event related converters
    @TypeConverter
    fun fromEventType(value: EventType?): String? {
        return value?.name
    }

    @TypeConverter
    fun toEventType(value: String?): EventType? {
        return value?.let { runCatching { EventType.valueOf(it) }.getOrNull() }
    }

    @TypeConverter
    fun fromPriority(value: Priority?): String? {
        return value?.name
    }

    @TypeConverter
    fun toPriority(value: String?): Priority? {
        return value?.let { runCatching { Priority.valueOf(it) }.getOrNull() }
    }

    @TypeConverter
    fun fromRecurrenceType(value: RecurrenceType?): String? {
        return value?.name
    }

    @TypeConverter
    fun toRecurrenceType(value: String?): RecurrenceType? {
        return value?.let { runCatching { RecurrenceType.valueOf(it) }.getOrNull() }
    }

    @TypeConverter
    fun fromIntList(value: List<Int>?): String {
        return gson.toJson(value ?: emptyList<Int>())
    }

    @TypeConverter
    fun toIntList(value: String): List<Int> {
        if (value.isBlank()) return emptyList()
        return runCatching {
            val type = object : TypeToken<List<Int>>() {}.type
            gson.fromJson<List<Int>>(value, type) ?: emptyList()
        }.getOrDefault(emptyList())
    }

    // Warranty related converters
    @TypeConverter
    fun fromWarrantyStatus(value: WarrantyStatus?): String? {
        return value?.name
    }

    @TypeConverter
    fun toWarrantyStatus(value: String?): WarrantyStatus? {
        return value?.let { runCatching { WarrantyStatus.valueOf(it) }.getOrNull() }
    }

    // BorrowStatus 转换器
    @TypeConverter
    fun fromBorrowStatus(value: BorrowStatus?): String? {
        return value?.name
    }

    @TypeConverter
    fun toBorrowStatus(value: String?): BorrowStatus? {
        return value?.let { runCatching { BorrowStatus.valueOf(it) }.getOrNull() }
    }
} 