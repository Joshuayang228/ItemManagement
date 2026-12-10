package com.example.itemmanagement.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 用于持久化字段自定义选项/单位等列表的通用存储实体。
 * storageKey 采用前缀约定区分类型，例如：
 *  - option:字段名
 *  - unit:字段名
 */
@Entity(tableName = "field_custom_values")
data class FieldCustomValueEntity(
    @PrimaryKey
    @ColumnInfo(name = "storage_key")
    val storageKey: String,
    @ColumnInfo(name = "values_json")
    val valuesJson: String,
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)

