package com.example.itemmanagement.ui.template

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.itemmanagement.data.AppDatabase
import com.example.itemmanagement.data.entity.template.ItemTemplateEntity
import com.example.itemmanagement.data.repository.ItemTemplateRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * 模板管理ViewModel
 * 管理模板的增删改查和状态
 */
class TemplateManagementViewModel(application: Application) : AndroidViewModel(application) {
    
    private val templateRepository: ItemTemplateRepository
    
    init {
        val database = AppDatabase.getDatabase(application)
        templateRepository = ItemTemplateRepository(database.itemTemplateDao())
    }
    
    // === 模板列表 ===
    
    /** 所有可见模板（用于选择对话框） */
    val visibleTemplates: StateFlow<List<ItemTemplateEntity>> = templateRepository.visibleTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    
    /** 所有模板（用于管理界面） */
    val allTemplates: StateFlow<List<ItemTemplateEntity>> = templateRepository.allTemplates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    
    // === 操作状态 ===
    
    private val _operationState = MutableStateFlow<OperationState>(OperationState.Idle)
    val operationState: StateFlow<OperationState> = _operationState.asStateFlow()
    
    // === 模板操作 ===
    
    /**
     * 根据ID获取模板
     */
    suspend fun getTemplateById(id: Long): ItemTemplateEntity? {
        return try {
            templateRepository.getTemplateById(id)
        } catch (e: Exception) {
            _operationState.value = OperationState.Error("获取模板失败：${e.message}")
            null
        }
    }
    
    /**
     * 保存新模板
     */
    fun saveTemplate(
        templateName: String,
        icon: String,
        description: String,
        selectedFields: List<String>,
        fieldDefaultValues: String?
    ) {
        viewModelScope.launch {
            try {
                _operationState.value = OperationState.Loading
                
                // 验证必填字段
                if (templateName.isBlank()) {
                    _operationState.value = OperationState.Error("模板名称不能为空")
                    return@launch
                }
                
                if (selectedFields.isEmpty()) {
                    _operationState.value = OperationState.Error("请至少选择一个字段")
                    return@launch
                }
                
                // 创建模板实体
                val template = ItemTemplateEntity(
                    templateName = templateName.trim(),
                    icon = icon,
                    description = description.trim(),
                    selectedFields = selectedFields.joinToString(","),
                    fieldDefaultValues = fieldDefaultValues
                )
                
                templateRepository.saveTemplate(template)
                _operationState.value = OperationState.Success("模板已保存")
                
            } catch (e: Exception) {
                _operationState.value = OperationState.Error("保存失败：${e.message}")
            }
        }
    }
    
    /**
     * 更新模板
     */
    fun updateTemplate(
        templateId: Long,
        templateName: String,
        icon: String,
        description: String,
        selectedFields: List<String>,
        fieldDefaultValues: String?
    ) {
        viewModelScope.launch {
            try {
                _operationState.value = OperationState.Loading
                
                // 验证必填字段
                if (templateName.isBlank()) {
                    _operationState.value = OperationState.Error("模板名称不能为空")
                    return@launch
                }
                
                if (selectedFields.isEmpty()) {
                    _operationState.value = OperationState.Error("请至少选择一个字段")
                    return@launch
                }
                
                // 获取原模板保留统计数据
                val existingTemplate = templateRepository.getTemplateById(templateId)
                if (existingTemplate == null) {
                    _operationState.value = OperationState.Error("模板不存在")
                    return@launch
                }
                
                // 更新模板
                val updatedTemplate = existingTemplate.copy(
                    templateName = templateName.trim(),
                    icon = icon,
                    description = description.trim(),
                    selectedFields = selectedFields.joinToString(","),
                    fieldDefaultValues = fieldDefaultValues,
                    updatedAt = System.currentTimeMillis()
                )
                
                templateRepository.updateTemplate(updatedTemplate)
                _operationState.value = OperationState.Success("模板已更新")
                
            } catch (e: Exception) {
                _operationState.value = OperationState.Error("更新失败：${e.message}")
            }
        }
    }
    
    /**
     * 删除模板
     */
    fun deleteTemplate(template: ItemTemplateEntity) {
        viewModelScope.launch {
            try {
                _operationState.value = OperationState.Loading
                templateRepository.deleteTemplate(template)
                _operationState.value = OperationState.Success("模板已删除")
            } catch (e: Exception) {
                _operationState.value = OperationState.Error("删除失败：${e.message}")
            }
        }
    }
    
    /**
     * 使用模板（增加使用次数）
     */
    fun useTemplate(templateId: Long) {
        viewModelScope.launch {
            try {
                templateRepository.useTemplate(templateId)
            } catch (e: Exception) {
                // 使用计数失败不影响主流程，静默处理
                android.util.Log.e("TemplateVM", "增加使用次数失败", e)
            }
        }
    }
    
    /**
     * 重置操作状态
     */
    fun resetOperationState() {
        _operationState.value = OperationState.Idle
    }
    
    // === 操作状态密封类 ===
    
    sealed class OperationState {
        object Idle : OperationState()
        object Loading : OperationState()
        data class Success(val message: String) : OperationState()
        data class Error(val message: String) : OperationState()
    }
}

