package com.example.itemmanagement.data.repository

import com.example.itemmanagement.data.dao.template.ItemTemplateDao
import com.example.itemmanagement.data.entity.template.ItemTemplateEntity
import kotlinx.coroutines.flow.Flow

/**
 * 物品模板Repository
 * 提供模板的增删改查功能
 */
class ItemTemplateRepository(
    private val templateDao: ItemTemplateDao
) {
    
    /**
     * 获取所有可见模板（用于选择对话框）
     * 按使用次数排序，常用的排在前面
     */
    val visibleTemplates: Flow<List<ItemTemplateEntity>> = templateDao.getAllVisibleTemplates()
    
    /**
     * 获取所有模板（用于管理界面）
     */
    val allTemplates: Flow<List<ItemTemplateEntity>> = templateDao.getAllTemplates()
    
    /**
     * 根据ID获取模板
     */
    suspend fun getTemplateById(id: Long): ItemTemplateEntity? {
        return templateDao.getTemplateById(id)
    }
    
    /**
     * 保存新模板
     * @return 新插入模板的ID
     */
    suspend fun saveTemplate(template: ItemTemplateEntity): Long {
        return templateDao.insertTemplate(template.copy(
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ))
    }
    
    /**
     * 更新模板
     */
    suspend fun updateTemplate(template: ItemTemplateEntity) {
        templateDao.updateTemplate(template.copy(
            updatedAt = System.currentTimeMillis()
        ))
    }
    
    /**
     * 使用模板（增加使用计数）
     * 用于智能排序，常用模板自动排在前面
     */
    suspend fun useTemplate(templateId: Long) {
        templateDao.incrementUsageCount(templateId, System.currentTimeMillis())
    }
    
    /**
     * 删除模板
     */
    suspend fun deleteTemplate(template: ItemTemplateEntity) {
        templateDao.deleteTemplate(template)
    }
    
    /**
     * 根据ID删除模板
     */
    suspend fun deleteTemplateById(templateId: Long) {
        templateDao.deleteTemplateById(templateId)
    }
}

