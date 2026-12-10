package com.example.itemmanagement.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.itemmanagement.data.entity.FieldCustomValueEntity

@Dao
interface FieldCustomValueDao {

    @Query("SELECT * FROM field_custom_values WHERE storage_key = :storageKey LIMIT 1")
    suspend fun getByKey(storageKey: String): FieldCustomValueEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FieldCustomValueEntity)

    @Query("DELETE FROM field_custom_values WHERE storage_key = :storageKey")
    suspend fun deleteByKey(storageKey: String)
}

