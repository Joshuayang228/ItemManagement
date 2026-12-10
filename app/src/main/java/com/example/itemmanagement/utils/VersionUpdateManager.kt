package com.example.itemmanagement.utils

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * 版本更新管理器
 * 用于检测版本更新并显示更新日志
 */
object VersionUpdateManager {
    
    private const val PREFS_NAME = "version_update_prefs"
    private const val KEY_LAST_SHOWN_VERSION_CODE = "last_shown_version_code"
    
    /**
     * 获取当前APP版本号
     */
    fun getCurrentVersionCode(context: Context): Int {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode.toInt()
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode
            }
        } catch (e: Exception) {
            1
        }
    }
    
    /**
     * 获取当前APP版本名称
     */
    fun getCurrentVersionName(context: Context): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            packageInfo.versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
    }
    
    /**
     * 检查是否需要显示更新日志
     * 如果当前版本比上次显示的版本高，则需要显示
     */
    fun shouldShowUpdateDialog(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastShownVersionCode = prefs.getInt(KEY_LAST_SHOWN_VERSION_CODE, 0)
        val currentVersionCode = getCurrentVersionCode(context)
        
        return currentVersionCode > lastShownVersionCode
    }
    
    /**
     * 标记已经显示过更新日志
     */
    fun markUpdateDialogShown(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentVersionCode = getCurrentVersionCode(context)
        prefs.edit().putInt(KEY_LAST_SHOWN_VERSION_CODE, currentVersionCode).apply()
    }
    
    /**
     * 重置更新状态（用于测试）
     */
    fun resetUpdateStatus(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
    }
}

