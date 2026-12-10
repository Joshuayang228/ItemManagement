package com.example.itemmanagement.data.dao.template

import androidx.room.*
import com.example.itemmanagement.data.entity.template.ItemTemplateEntity
import kotlinx.coroutines.flow.Flow

/**
 * 物品模板Dao
 */
@Dao
interface ItemTemplateDao {
    
    // === 查询 ===
    
    /**
     * 获取所有可见模板，系统模板（ID<0）排在最前面，然后按使用次数排序
     * 用于模板选择对话框
     */
    @Query("SELECT * FROM item_templates WHERE isVisible = 1 ORDER BY CASE WHEN id < 0 THEN 0 ELSE 1 END, usageCount DESC, createdAt DESC")
    fun getAllVisibleTemplates(): Flow<List<ItemTemplateEntity>>
    
    /**
     * 根据ID获取模板
     */
    @Query("SELECT * FROM item_templates WHERE id = :templateId")
    suspend fun getTemplateById(templateId: Long): ItemTemplateEntity?
    
    /**
     * 获取所有模板（用于管理界面）
     * 系统模板（ID<0）排在最前面，然后按创建时间排序
     */
    @Query("SELECT * FROM item_templates ORDER BY CASE WHEN id < 0 THEN 0 ELSE 1 END, createdAt DESC")
    fun getAllTemplates(): Flow<List<ItemTemplateEntity>>
    
    // === 插入/更新 ===
    
    /**
     * 插入模板
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: ItemTemplateEntity): Long
    
    /**
     * 更新模板
     */
    @Update
    suspend fun updateTemplate(template: ItemTemplateEntity)
    
    // === 使用统计 ===
    
    /**
     * 增加使用次数
     */
    @Query("UPDATE item_templates SET usageCount = usageCount + 1, lastUsedAt = :timestamp WHERE id = :templateId")
    suspend fun incrementUsageCount(templateId: Long, timestamp: Long = System.currentTimeMillis())
    
    // === 删除 ===
    
    /**
     * 删除模板
     */
    @Delete
    suspend fun deleteTemplate(template: ItemTemplateEntity)
    
    /**
     * 根据ID删除模板
     */
    @Query("DELETE FROM item_templates WHERE id = :templateId")
    suspend fun deleteTemplateById(templateId: Long)
}

