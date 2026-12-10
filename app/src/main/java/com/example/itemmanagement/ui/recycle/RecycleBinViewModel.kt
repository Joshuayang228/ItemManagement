package com.example.itemmanagement.ui.recycle

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.asLiveData
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.MediatorLiveData
import com.example.itemmanagement.data.repository.RecycleBinRepository
import com.example.itemmanagement.data.view.DeletedItemView
import com.example.itemmanagement.data.entity.unified.ItemStateType
import kotlinx.coroutines.launch

/**
 * 排序方式
 */
enum class SortOrder {
    DESCENDING,  // 降序（默认，最新在前）
    ASCENDING    // 升序（最旧在前）
}

/**
 * 来源筛选
 */
enum class SourceFilter {
    ALL,         // 不筛选（显示全部）
    INVENTORY,   // 只显示库存物品
    SHOPPING     // 只显示购物清单
}

/**
 * 回收站页面的ViewModel
 * 管理已删除物品的显示、恢复、删除等操作
 */
class RecycleBinViewModel(
    private val recycleBinRepository: RecycleBinRepository
) : ViewModel() {
    
    // ==================== 数据 ====================
    
    /**
     * 所有已删除物品的数据流（原始数据）
     */
    private val _allDeletedItems: LiveData<List<DeletedItemView>> = 
        recycleBinRepository.getAllDeletedItems().asLiveData()
    
    /**
     * 排序方式
     */
    private val _sortOrder = MutableLiveData<SortOrder>(SortOrder.DESCENDING)
    val sortOrder: LiveData<SortOrder> = _sortOrder
    
    /**
     * 来源筛选
     */
    private val _sourceFilter = MutableLiveData<SourceFilter>(SourceFilter.ALL)
    val sourceFilter: LiveData<SourceFilter> = _sourceFilter
    
    /**
     * 已删除物品列表（经过排序和筛选处理）
     */
    val deletedItems: LiveData<List<DeletedItemView>> = MediatorLiveData<List<DeletedItemView>>().apply {
        addSource(_allDeletedItems) { items ->
            value = applySortAndFilter(items, _sortOrder.value, _sourceFilter.value)
        }
        addSource(_sortOrder) { order ->
            value = applySortAndFilter(_allDeletedItems.value, order, _sourceFilter.value)
        }
        addSource(_sourceFilter) { filter ->
            value = applySortAndFilter(_allDeletedItems.value, _sortOrder.value, filter)
        }
    }
    
    /**
     * 应用排序和筛选
     */
    private fun applySortAndFilter(
        items: List<DeletedItemView>?,
        order: SortOrder?,
        filter: SourceFilter?
    ): List<DeletedItemView> {
        if (items == null) return emptyList()
        
        var result = items
        
        // 筛选
        result = when (filter ?: SourceFilter.ALL) {
            SourceFilter.ALL -> result
            SourceFilter.INVENTORY -> result.filter { it.previousStateType == ItemStateType.INVENTORY }
            SourceFilter.SHOPPING -> result.filter { it.previousStateType == ItemStateType.SHOPPING }
        }
        
        // 排序
        result = when (order ?: SortOrder.DESCENDING) {
            SortOrder.DESCENDING -> result.sortedByDescending { it.deletedDate }
            SortOrder.ASCENDING -> result.sortedBy { it.deletedDate }
        }
        
        return result
    }
    
    /**
     * 操作结果
     */
    private val _operationResult = MutableLiveData<String?>()
    val operationResult: LiveData<String?> = _operationResult
    
    /**
     * 加载状态
     */
    private val _isLoading = MutableLiveData<Boolean>(false)
    val isLoading: LiveData<Boolean> = _isLoading
    
    /**
     * 选中的物品ID集合（批量操作用）
     */
    private val _selectedItems = MutableLiveData<Set<Long>>(emptySet())
    val selectedItems: LiveData<Set<Long>> = _selectedItems
    
    /**
     * 是否处于选择模式
     */
    private val _isSelectMode = MutableLiveData<Boolean>(false)
    val isSelectMode: LiveData<Boolean> = _isSelectMode
    
    /**
     * 搜索关键词
     */
    private val _searchQuery = MutableLiveData<String>("")
    val searchQuery: LiveData<String> = _searchQuery
    
    /**
     * 搜索结果
     */
    private val _searchResults = MutableLiveData<List<DeletedItemView>>()
    val searchResults: LiveData<List<DeletedItemView>> = _searchResults
    
    // ==================== 恢复操作 ====================
    
    /**
     * 恢复单个物品
     */
    fun restoreItem(itemId: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                recycleBinRepository.restoreFromRecycleBin(itemId)
                _operationResult.value = "物品已恢复"
            } catch (e: Exception) {
                _operationResult.value = "恢复失败：${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 批量恢复物品
     */
    fun restoreSelectedItems() {
        val selectedIds = _selectedItems.value ?: return
        if (selectedIds.isEmpty()) return
        
        viewModelScope.launch {
            _isLoading.value = true
            try {
                selectedIds.forEach { itemId ->
                    recycleBinRepository.restoreFromRecycleBin(itemId)
                }
                _operationResult.value = "已恢复 ${selectedIds.size} 个物品"
                clearSelection()
            } catch (e: Exception) {
                _operationResult.value = "批量恢复失败：${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    // ==================== 彻底删除操作 ====================
    
    /**
     * 彻底删除单个物品
     */
    fun permanentDeleteItem(itemId: Long) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                recycleBinRepository.permanentlyDelete(itemId)
                _operationResult.value = "物品已彻底删除"
            } catch (e: Exception) {
                _operationResult.value = "删除失败：${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 批量彻底删除
     */
    fun permanentDeleteSelectedItems() {
        val selectedIds = _selectedItems.value ?: return
        if (selectedIds.isEmpty()) return
        
        viewModelScope.launch {
            _isLoading.value = true
            try {
                recycleBinRepository.permanentlyDelete(selectedIds.toList())
                _operationResult.value = "已彻底删除 ${selectedIds.size} 个物品"
                clearSelection()
            } catch (e: Exception) {
                _operationResult.value = "批量删除失败：${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    /**
     * 清空回收站
     */
    fun clearRecycleBin() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                recycleBinRepository.clearRecycleBin()
                _operationResult.value = "回收站已清空"
                clearSelection()
            } catch (e: Exception) {
                _operationResult.value = "清空失败：${e.localizedMessage}"
            } finally {
                _isLoading.value = false
            }
        }
    }
    
    // ==================== 搜索功能 ====================
    
    /**
     * 搜索已删除物品
     */
    fun searchDeletedItems(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _searchResults.value = emptyList()
            return
        }
        
        viewModelScope.launch {
            try {
                val allItems = deletedItems.value ?: emptyList()
                val results = allItems.filter { item ->
                    item.name.contains(query, ignoreCase = true) ||
                    item.category.contains(query, ignoreCase = true) ||
                    item.subCategory?.contains(query, ignoreCase = true) == true ||
                    item.brand?.contains(query, ignoreCase = true) == true
                }
                _searchResults.value = results
            } catch (e: Exception) {
                _searchResults.value = emptyList()
            }
        }
    }
    
    /**
     * 清除搜索
     */
    fun clearSearch() {
        _searchQuery.value = ""
        _searchResults.value = emptyList()
    }
    
    // ==================== 排序和筛选 ====================
    
    /**
     * 切换排序方式
     */
    fun toggleSortOrder() {
        _sortOrder.value = when (_sortOrder.value) {
            SortOrder.DESCENDING -> SortOrder.ASCENDING
            SortOrder.ASCENDING -> SortOrder.DESCENDING
            else -> SortOrder.DESCENDING
        }
    }
    
    /**
     * 设置来源筛选
     */
    fun setSourceFilter(filter: SourceFilter) {
        _sourceFilter.value = filter
    }
    
    // ==================== 选择管理 ====================
    
    /**
     * 切换选择模式
     */
    fun toggleSelectMode() {
        _isSelectMode.value = !(_isSelectMode.value ?: false)
        if (!(_isSelectMode.value ?: false)) {
            clearSelection()
        }
    }
    
    /**
     * 选择/取消选择物品
     */
    fun toggleItemSelection(itemId: Long) {
        val currentSelection = _selectedItems.value ?: emptySet()
        _selectedItems.value = if (itemId in currentSelection) {
            currentSelection - itemId
        } else {
            _isSelectMode.value = true
            currentSelection + itemId
        }
    }
    
    /**
     * 全选
     */
    fun selectAll() {
        // 如果在搜索模式，只选择搜索结果；否则选择所有物品
        val itemsToSelect = if (_searchQuery.value?.isNotBlank() == true) {
            _searchResults.value ?: emptyList()
        } else {
            deletedItems.value ?: emptyList()
        }
        
        _selectedItems.value = itemsToSelect.map { it.itemId }.toSet()
        if (itemsToSelect.isNotEmpty()) {
            _isSelectMode.value = true
        }
    }
    
    /**
     * 清除选择
     */
    fun clearSelection() {
        _selectedItems.value = emptySet()
        _isSelectMode.value = false
    }
    
    /**
     * 清除操作结果
     */
    fun clearOperationResult() {
        _operationResult.value = null
    }
}
