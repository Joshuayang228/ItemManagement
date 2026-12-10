package com.example.itemmanagement

import android.app.Application
import android.content.pm.PackageManager
import android.util.Log
import com.amap.api.location.AMapLocationClient
import com.amap.api.maps.MapsInitializer
import com.amap.api.services.core.ServiceSettings
import com.example.itemmanagement.data.AppDatabase
import com.example.itemmanagement.data.repository.UnifiedItemRepository
import com.example.itemmanagement.data.repository.ReminderSettingsRepository
import com.example.itemmanagement.data.repository.WarrantyRepository
import com.example.itemmanagement.data.repository.BorrowRepository
import com.example.itemmanagement.data.repository.RecycleBinRepository
import com.example.itemmanagement.data.repository.UserProfileRepository
import com.example.itemmanagement.notification.EnhancedNotificationManager
import com.example.itemmanagement.reminder.ReminderManager
import com.example.itemmanagement.reminder.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ItemManagementApplication : Application() {
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    // 数据库和基础仓库
    val database by lazy { AppDatabase.getDatabase(this) }
    // 注意：ItemRepository 可能需要重构以使用统一架构
    // 临时使用UnifiedItemRepository替代
    val repository by lazy { 
        com.example.itemmanagement.data.repository.UnifiedItemRepository(
            database,
            database.unifiedItemDao(),
            database.itemStateDao(),
            database.shoppingDetailDao(),
            database.shoppingListDao(),
            database.inventoryDetailDao(),
            database.locationDao(),
            database.tagDao(),
            database.photoDao(),
            database.priceRecordDao(),
            database.warrantyDao(),
            database.borrowDao(),  // 新添加BorrowDao
            database.fieldCustomValueDao()
        )
    }
    
    // 保修管理仓库
    val warrantyRepository by lazy { WarrantyRepository(database.warrantyDao()) }
    
    // 借还管理仓库
    val borrowRepository by lazy { BorrowRepository(database.borrowDao()) }
    
    // 回收站仓库（统一架构）
    val recycleBinRepository by lazy { 
        RecycleBinRepository(
            database,
            database.unifiedItemDao(),
            database.itemStateDao(),
            database.photoDao(),
            database.inventoryDetailDao(),
            database.shoppingDetailDao()
        ) 
    }
    
    // 用户资料仓库
    val userProfileRepository by lazy { UserProfileRepository(database.userProfileDao()) }
    
    // 提醒系统组件
    val reminderSettingsRepository by lazy { ReminderSettingsRepository.getInstance(database) }
    val reminderManager by lazy { ReminderManager.getInstance(repository, reminderSettingsRepository, warrantyRepository, borrowRepository) }
    
    // 统一的增强版通知管理器
    val notificationManager by lazy { EnhancedNotificationManager(this) }
    
    // 提醒调度器
    val reminderScheduler by lazy { ReminderScheduler(this) }
    
    override fun onCreate() {
        super.onCreate()
        
        // 🌟 初始化高德定位/地图/搜索 SDK 隐私接口（3个模块需保持一致）
        AMapLocationClient.updatePrivacyShow(this, true, true)
        AMapLocationClient.updatePrivacyAgree(this, true)
        MapsInitializer.updatePrivacyShow(this, true, true)
        MapsInitializer.updatePrivacyAgree(this, true)
        ServiceSettings.updatePrivacyShow(this, true, true)
        ServiceSettings.updatePrivacyAgree(this, true)
        
        // 初始化增强版通知渠道
        notificationManager.createNotificationChannels()

        // 注册 WorkManager 周期性后台提醒任务
        reminderScheduler.schedulePeriodicCheck()
        
        // 异步初始化提醒系统默认数据和检查提醒
        applicationScope.launch {
            try {
                // 初始化默认数据
                reminderSettingsRepository.initializeDefaultData()
                
                // 检查是否需要发送提醒（应用启动时）
                reminderScheduler.checkAndSendRemindersSuspend()
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e("ItemManagementApp", "启动初始化提醒失败", e)
            }
        }
    }
} 
