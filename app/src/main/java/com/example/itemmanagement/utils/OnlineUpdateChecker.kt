package com.example.itemmanagement.utils

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * 在线版本更新检查器
 * 从GitHub检查最新版本信息
 */
object OnlineUpdateChecker {
    
    private const val TAG = "OnlineUpdateChecker"
    
    // GitHub仓库信息
    private const val GITHUB_USER = "Joshuayang228"
    private const val GITHUB_REPO = "ItemManagement"
    private const val VERSION_JSON_URL = "https://raw.githubusercontent.com/$GITHUB_USER/$GITHUB_REPO/master/version.json"
    
    // 超时设置
    private const val CONNECT_TIMEOUT = 10000 // 10秒
    private const val READ_TIMEOUT = 10000 // 10秒
    
    /**
     * 在线更新信息
     */
    data class OnlineUpdateInfo(
        val versionCode: Int,
        val versionName: String,
        val downloadUrl: String,
        val updateLog: List<String>,
        val forceUpdate: Boolean = false,
        val minSupportVersion: Int = 1,
        val fileSize: String = "",
        val releaseDate: String = ""
    )
    
    /**
     * 检查在线更新
     * @return 如果有新版本返回更新信息，否则返回null
     */
    suspend fun checkForUpdate(context: Context): OnlineUpdateInfo? = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "开始检查在线更新...")
            
            val currentVersionCode = VersionUpdateManager.getCurrentVersionCode(context)
            Log.d(TAG, "当前版本：$currentVersionCode")
            
            val updateInfo = fetchVersionInfo()
            
            if (updateInfo != null) {
                Log.d(TAG, "获取到在线版本：${updateInfo.versionCode}")
                
                // 检查当前版本是否低于最低支持版本
                if (currentVersionCode < updateInfo.minSupportVersion) {
                    Log.d(TAG, "当前版本过低，需要强制更新")
                    return@withContext updateInfo.copy(forceUpdate = true)
                }
                
                // 检查是否有新版本
                if (updateInfo.versionCode > currentVersionCode) {
                    Log.d(TAG, "发现新版本：${updateInfo.versionName}")
                    return@withContext updateInfo
                } else {
                    Log.d(TAG, "已是最新版本")
                }
            }
            
            null
        } catch (e: Exception) {
            Log.e(TAG, "检查更新失败", e)
            null
        }
    }
    
    /**
     * 从GitHub获取版本信息
     */
    private fun fetchVersionInfo(): OnlineUpdateInfo? {
        var connection: HttpURLConnection? = null
        try {
            val url = URL(VERSION_JSON_URL)
            connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = CONNECT_TIMEOUT
            connection.readTimeout = READ_TIMEOUT
            connection.setRequestProperty("Accept", "application/json")
            
            val responseCode = connection.responseCode
            if (responseCode == HttpURLConnection.HTTP_OK) {
                val response = connection.inputStream.bufferedReader().use { it.readText() }
                return parseVersionJson(response)
            } else {
                Log.e(TAG, "HTTP错误：$responseCode")
            }
        } catch (e: Exception) {
            Log.e(TAG, "获取版本信息失败", e)
        } finally {
            connection?.disconnect()
        }
        return null
    }
    
    /**
     * 解析版本JSON
     */
    private fun parseVersionJson(json: String): OnlineUpdateInfo? {
        return try {
            val jsonObject = JSONObject(json)
            
            val versionCode = jsonObject.getInt("versionCode")
            val versionName = jsonObject.getString("versionName")
            val downloadUrl = jsonObject.getString("downloadUrl")
            val forceUpdate = jsonObject.optBoolean("forceUpdate", false)
            val minSupportVersion = jsonObject.optInt("minSupportVersion", 1)
            val fileSize = jsonObject.optString("fileSize", "")
            val releaseDate = jsonObject.optString("releaseDate", "")
            
            // 解析更新日志（兼容 JSONArray 和多行 String 两种格式）
            val updateLog = mutableListOf<String>()
            val updateLogArray = jsonObject.optJSONArray("updateLog")
            if (updateLogArray != null) {
                for (i in 0 until updateLogArray.length()) {
                    val line = updateLogArray.optString(i).trim()
                    if (line.isNotEmpty()) {
                        updateLog.add(line)
                    }
                }
            } else {
                val updateLogText = jsonObject.optString("updateLog", "")
                updateLogText.lines()
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { updateLog.add(it) }
            }
            
            OnlineUpdateInfo(
                versionCode = versionCode,
                versionName = versionName,
                downloadUrl = downloadUrl,
                updateLog = updateLog,
                forceUpdate = forceUpdate,
                minSupportVersion = minSupportVersion,
                fileSize = fileSize,
                releaseDate = releaseDate
            )
        } catch (e: Exception) {
            Log.e(TAG, "解析版本JSON失败", e)
            null
        }
    }
}

