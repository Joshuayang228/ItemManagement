package com.example.itemmanagement.utils

import android.content.Context
import android.content.SharedPreferences
import com.example.itemmanagement.data.entity.template.SystemTemplate

/**
 * 默认模板设置管理器
 * 用于管理用户选择的默认模板
 */
object TemplatePreferences {
    
    private const val PREFS_NAME = "template_preferences"
    private const val KEY_DEFAULT_TEMPLATE_ID = "default_template_id"
    
    /**
     * 获取SharedPreferences实例
     */
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    
    /**
     * 设置默认模板ID
     */
    fun setDefaultTemplateId(context: Context, templateId: Long) {
        getPrefs(context).edit()
            .putLong(KEY_DEFAULT_TEMPLATE_ID, templateId)
            .apply()
    }
    
    /**
     * 获取默认模板ID
     * @return 默认模板ID，如果未设置则返回通用模板ID
     */
    fun getDefaultTemplateId(context: Context): Long {
        return getPrefs(context).getLong(
            KEY_DEFAULT_TEMPLATE_ID, 
            SystemTemplate.UNIVERSAL_TEMPLATE_ID  // 默认值：通用模板
        )
    }
    
    /**
     * 清除默认模板设置（恢复为通用模板）
     */
    fun clearDefaultTemplate(context: Context) {
        getPrefs(context).edit()
            .putLong(KEY_DEFAULT_TEMPLATE_ID, SystemTemplate.UNIVERSAL_TEMPLATE_ID)
            .apply()
    }
    
    /**
     * 检查是否设置了默认模板（不是通用模板）
     */
    fun hasCustomDefaultTemplate(context: Context): Boolean {
        val templateId = getDefaultTemplateId(context)
        return templateId != SystemTemplate.UNIVERSAL_TEMPLATE_ID
    }
}

