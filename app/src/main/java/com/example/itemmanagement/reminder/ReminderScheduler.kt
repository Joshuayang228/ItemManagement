package com.example.itemmanagement.reminder

import android.content.Context
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.itemmanagement.ItemManagementApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

/**
 * 提醒调度器 - 结合 WorkManager 周期性后台检查与应用启动检查
 */
class ReminderScheduler(private val context: Context) {
    
    private val app = context.applicationContext as ItemManagementApplication
    private val reminderManager = app.reminderManager
    private val settingsRepository = app.reminderSettingsRepository
    private val notificationManager = app.notificationManager
    private val schedulerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    companion object {
        private const val TAG = "ReminderScheduler"
        private const val PREFS_NAME = "reminder_scheduler"
        private const val KEY_LAST_CHECK = "last_check_date"
        private const val KEY_LAST_NOTIFICATION = "last_notification_time"
    }

    /**
     * 注册 WorkManager 周期性后台检查（每小时唤醒检查一次，重启后自动恢复）
     */
    fun schedulePeriodicCheck() {
        val workRequest = PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            ReminderWorker.UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )
    }
    
    /**
     * 检查是否需要发送提醒（应用启动时调用）
     */
    fun checkAndSendReminders() {
        schedulerScope.launch {
            checkAndSendRemindersSuspend()
        }
    }

    /**
     * 挂起版本的提醒检查，供 WorkManager 与启动流程共用
     */
    suspend fun checkAndSendRemindersSuspend() {
        try {
            val settings = settingsRepository.getSettings()
            
            // 检查是否应该发送提醒
            if (shouldSendReminder(settings)) {
                val summary = reminderManager.getAllReminders()
                
                // 检查勿扰时间和周末设置
                val canSend = canSendNow(settings)
                
                if (canSend && summary.hasItems()) {
                    notificationManager.sendPeriodicReminderNotification(summary)
                    updateLastNotificationTime()
                }
                
                // 更新检查时间
                updateLastCheckDate()
            }
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "检查提醒失败", e)
        }
    }
    
    /**
     * 立即检查并发送提醒（测试用）
     */
    fun sendImmediateReminder() {
        schedulerScope.launch {
            try {
                val summary = reminderManager.getAllReminders()
                if (summary.hasItems()) {
                    notificationManager.sendPeriodicReminderNotification(summary)
                    updateLastNotificationTime()
                }
            } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                Log.e(TAG, "立即发送提醒失败", e)
            }
        }
    }
    
    /**
     * 判断是否应该发送提醒
     */
    private suspend fun shouldSendReminder(settings: com.example.itemmanagement.data.entity.ReminderSettingsEntity): Boolean {
        // 检查推送通知是否启用
        if (!settings.pushNotificationEnabled) {
            return false
        }
        
        val today = getTodayDateString()
        val lastCheck = getLastCheckDate()
        
        // 每天最多检查一次
        if (today == lastCheck) {
            return false
        }
        
        // 检查是否到了设定的通知时间
        val currentTime = getCurrentTimeString()
        val notificationTime = settings.notificationTime
        
        // 简单的时间比较（可以容错前后30分钟）
        return isTimeToNotify(currentTime, notificationTime)
    }
    
    /**
     * 检查当前是否可以发送通知
     */
    private suspend fun canSendNow(settings: com.example.itemmanagement.data.entity.ReminderSettingsEntity): Boolean {
        // 检查勿扰时间
        if (!notificationManager.canSendNotification(settings.quietHourStart, settings.quietHourEnd)) {
            return false
        }
        
        // 检查周末暂停
        if (settings.weekendPause && notificationManager.isWeekend()) {
            return false
        }
        
        return true
    }
    
    /**
     * 判断是否到了通知时间
     */
    private fun isTimeToNotify(currentTime: String, targetTime: String): Boolean {
        val current = timeToMinutes(currentTime)
        val target = timeToMinutes(targetTime)
        
        // 允许在目标时间前后30分钟内发送
        val tolerance = 30
        return Math.abs(current - target) <= tolerance
    }
    
    /**
     * 获取今日日期字符串
     */
    private fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }
    
    /**
     * 获取当前时间字符串
     */
    private fun getCurrentTimeString(): String {
        return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    }
    
    /**
     * 将时间转换为分钟数（容错畸形输入，默认 09:00）
     */
    private fun timeToMinutes(time: String): Int {
        val parts = time.split(":")
        val hour = parts.getOrNull(0)?.toIntOrNull()
        val minute = parts.getOrNull(1)?.toIntOrNull()
        return if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
            hour * 60 + minute
        } else {
            9 * 60
        }
    }
    
    /**
     * 获取上次检查日期
     */
    private fun getLastCheckDate(): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LAST_CHECK, null)
    }
    
    /**
     * 更新最后检查日期
     */
    private fun updateLastCheckDate() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_LAST_CHECK, getTodayDateString())
            .apply()
    }
    
    /**
     * 更新最后通知时间
     */
    private fun updateLastNotificationTime() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putLong(KEY_LAST_NOTIFICATION, System.currentTimeMillis())
            .apply()
    }
    
    /**
     * 获取最后通知时间
     */
    fun getLastNotificationTime(): Date? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val timestamp = prefs.getLong(KEY_LAST_NOTIFICATION, 0)
        return if (timestamp > 0) Date(timestamp) else null
    }
    
    /**
     * 清除调度数据（用于重置）
     */
    fun clearScheduleData() {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}
