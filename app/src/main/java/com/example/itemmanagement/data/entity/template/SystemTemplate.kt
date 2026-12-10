package com.example.itemmanagement.data.entity.template

/**
 * 系统内置模板工具类
 * 通用模板将在数据库初始化时自动创建
 */
object SystemTemplate {
    
    /**
     * 通用模板ID（使用负数避免与数据库ID冲突）
     * 这个ID会在数据库迁移时作为固定ID插入
     */
    const val UNIVERSAL_TEMPLATE_ID = -1L
    
    /**
     * 创建通用模板的数据对象（用于数据库插入）
     * 包含8个基础字段：名称、数量、位置、备注、分类、标签、单价、添加日期
     */
    fun createUniversalTemplate(): ItemTemplateEntity {
        return ItemTemplateEntity(
            id = UNIVERSAL_TEMPLATE_ID,
            templateName = "通用模板",
            icon = "📦",
            description = "包含常用的基础字段，适合大多数物品",
            selectedFields = "名称,数量,位置,备注,分类,标签,单价,添加日期",
            usageCount = 0,
            lastUsedAt = null,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            isVisible = true
        )
    }
    
    /**
     * 判断是否为系统模板
     * 系统模板使用负数ID
     */
    fun isSystemTemplate(id: Long): Boolean {
        return id < 0L
    }
}

