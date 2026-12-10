package com.example.itemmanagement.ui.recycle

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.itemmanagement.data.repository.RecycleBinRepository

/**
 * RecycleBinViewModel 的工厂类
 * 用于创建带有依赖注入的 RecycleBinViewModel 实例
 */
class RecycleBinViewModelFactory(
    private val recycleBinRepository: RecycleBinRepository
) : ViewModelProvider.Factory {
    
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(RecycleBinViewModel::class.java)) {
            return RecycleBinViewModel(recycleBinRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

