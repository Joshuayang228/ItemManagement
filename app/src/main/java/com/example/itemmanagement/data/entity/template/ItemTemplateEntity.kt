package com.example.itemmanagement.data.entity.template

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 物品模板实体
 * 用于快速添加常用类型的物品，预设字段选择
 */
@Entity(tableName = "item_templates")
data class ItemTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    // === 基本信息 ===
    /** 模板名称，如"添加图书"、"添加衣物" */
    val templateName: String,
    
    /** Emoji图标 */
    val icon: String = "📦",
    
    /** 模板描述 */
    val description: String = "",
    
    // === 字段配置（核心）===
    /**
     * 选中的字段列表，逗号分隔
     * 示例："名称,数量,分类,品牌,评分,购买日期"
     */
    val selectedFields: String,
    
    /**
     * 字段默认值（JSON字符串）
     * 例如：{"singleValues":{"分类":"食品"},"multiValues":{"标签":["重要","常用"]}}
     */
    val fieldDefaultValues: String? = null,
    
    // === 统计信息（用于排序）===
    /** 使用次数，用于智能排序 */
    val usageCount: Int = 0,
    
    /** 最后使用时间 */
    val lastUsedAt: Long? = null,
    
    // === 时间戳 ===
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    
    // === 显示控制 ===
    /** 是否在选择对话框中显示 */
    val isVisible: Boolean = true
)
