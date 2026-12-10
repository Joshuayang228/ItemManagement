package com.example.itemmanagement.util

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import com.amap.api.location.AMapLocation
import com.amap.api.location.AMapLocationClient
import com.amap.api.location.AMapLocationClientOption
import com.amap.api.services.core.LatLonPoint
import com.amap.api.services.core.PoiItem
import com.amap.api.services.geocoder.GeocodeResult
import com.amap.api.services.geocoder.GeocodeSearch
import com.amap.api.services.geocoder.RegeocodeQuery
import com.amap.api.services.geocoder.RegeocodeResult
import com.amap.api.services.poisearch.PoiResult
import com.amap.api.services.poisearch.PoiSearch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 地点定位数据类
 */
data class LocationData(
    val address: String,           // 详细地址
    val latitude: Double,          // 纬度
    val longitude: Double,         // 经度
    val province: String = "",     // 省份
    val city: String = "",         // 城市
    val district: String = ""      // 区县
)

/**
 * 地点定位辅助类 - 基于高德地图SDK
 */
class LocationHelper(context: Context) {
    
    // 使用 Application Context 避免内存泄漏
    private val appContext: Context = context.applicationContext
    
    companion object {
        private const val TAG = "LocationHelper"
        private const val LOCATION_TIMEOUT = 10000L  // 10秒超时
        
        /**
         * 检查是否有定位权限
         */
        fun hasLocationPermission(context: Context): Boolean {
            val hasFineLocation = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            
            val hasCoarseLocation = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
            
            return hasFineLocation || hasCoarseLocation
        }
        
        /**
         * 检查位置服务是否开启
         */
        fun isLocationServiceEnabled(context: Context): Boolean {
            val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            return locationManager?.let {
                it.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                it.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
            } ?: false
        }
        
        /**
         * 打开位置设置页面
         */
        fun openLocationSettings(context: Context) {
            val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            context.startActivity(intent)
        }
        
        /**
         * 检查网络连接状态
         */
        @Suppress("DEPRECATION")
        fun isNetworkAvailable(context: Context): Boolean {
            val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val network = connectivityManager.activeNetwork
                val capabilities = connectivityManager.getNetworkCapabilities(network)
                capabilities != null && (
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ||
                    capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
                )
            } else {
                connectivityManager.activeNetworkInfo?.isConnected == true
            }
        }
    }
    
    // 高德定位客户端
    private var locationClient: AMapLocationClient? = null
    
    // GeocodeSearch 和 PoiSearch 实例（需要手动管理）
    private var geocodeSearch: GeocodeSearch? = null
    private var poiSearch: PoiSearch? = null
    
    // 标记是否已销毁，防止销毁后继续操作
    @Volatile
    private var isDestroyed = false
    
    /**
     * 获取当前位置信息
     * @return LocationData 包含地址、纬度和经度
     * @throws SecurityException 如果没有定位权限
     * @throws Exception 定位失败或超时
     */
    suspend fun getCurrentLocation(): LocationData = suspendCancellableCoroutine { continuation ->
        // 检查是否已销毁
        if (isDestroyed) {
            continuation.resumeWithException(Exception("LocationHelper已销毁"))
            return@suspendCancellableCoroutine
        }
        
        // 检查网络连接
        if (!isNetworkAvailable(appContext)) {
            continuation.resumeWithException(Exception("网络未连接，请检查网络设置"))
            return@suspendCancellableCoroutine
        }
        
        // 检查权限
        if (!hasLocationPermission(appContext)) {
            continuation.resumeWithException(SecurityException("没有定位权限"))
            return@suspendCancellableCoroutine
        }
        
        try {
            // 初始化定位客户端
            if (locationClient == null) {
                locationClient = AMapLocationClient(appContext)
            }
            
            // 配置定位参数
            val option = AMapLocationClientOption().apply {
                locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                isNeedAddress = true
                isOnceLocation = true
                httpTimeOut = LOCATION_TIMEOUT
            }
            locationClient?.setLocationOption(option)
            
            // 设置定位监听器
            locationClient?.setLocationListener { location ->
                // 检查是否已销毁
                if (isDestroyed) {
                    return@setLocationListener
                }
                handleLocationResult(location, continuation)
            }
            
            // 启动定位
            locationClient?.startLocation()
            
            // 处理协程取消
            continuation.invokeOnCancellation {
                locationClient?.stopLocation()
                locationClient?.onDestroy()
                locationClient = null
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "定位初始化失败: ${e.message}", e)
            continuation.resumeWithException(Exception("定位初始化失败: ${e.message}", e))
        }
    }
    
    /**
     * 处理定位结果
     */
    private fun handleLocationResult(
        location: AMapLocation?,
        continuation: kotlinx.coroutines.CancellableContinuation<LocationData>
    ) {
        // 停止定位
        locationClient?.stopLocation()
        
        if (location == null) {
            if (continuation.isActive) {
                continuation.resumeWithException(Exception("定位失败：未获取到位置信息"))
            }
            return
        }
        
        // 检查定位结果
        if (location.errorCode != 0) {
            val errorMsg = when (location.errorCode) {
                12 -> "缺少定位权限"
                2 -> "网络连接失败"
                4 -> "定位服务未开启"
                else -> "定位失败(错误码:${location.errorCode}): ${location.errorInfo}"
            }
            Log.e(TAG, "定位失败: $errorMsg")
            if (continuation.isActive) {
                continuation.resumeWithException(Exception(errorMsg))
            }
            return
        }
        
        // 定位成功，构建结果
        try {
            // 如果地址为空，使用坐标作为地址
            val finalAddress = if (location.address.isNullOrBlank()) {
                "坐标: ${String.format("%.6f", location.latitude)}, ${String.format("%.6f", location.longitude)}"
            } else {
                location.address
            }
            
            val locationData = LocationData(
                address = finalAddress,
                latitude = location.latitude,
                longitude = location.longitude,
                province = location.province ?: "",
                city = location.city ?: "",
                district = location.district ?: ""
            )
            
            if (continuation.isActive) {
                continuation.resume(locationData)
            }
        } catch (e: Exception) {
            Log.e(TAG, "解析定位结果失败: ${e.message}", e)
            if (continuation.isActive) {
                continuation.resumeWithException(Exception("解析定位结果失败: ${e.message}", e))
            }
        }
    }
    
    /**
     * 请求位置（回调方式，用于Fragment）
     */
    fun requestLocation(
        onSuccess: (LocationData) -> Unit,
        onFailure: (errorCode: Int, errorInfo: String) -> Unit
    ) {
        // 检查是否已销毁
        if (isDestroyed) {
            onFailure(-99, "LocationHelper已销毁")
            return
        }
        
        // 检查网络连接
        if (!isNetworkAvailable(appContext)) {
            onFailure(-1, "网络未连接，请检查网络设置")
            return
        }
        
        // 检查权限
        if (!hasLocationPermission(appContext)) {
            onFailure(-2, "没有定位权限")
            return
        }
        
        try {
            // 初始化定位客户端
            if (locationClient == null) {
                locationClient = AMapLocationClient(appContext)
            }
            
            // 配置定位参数
            val option = AMapLocationClientOption().apply {
                locationMode = AMapLocationClientOption.AMapLocationMode.Hight_Accuracy
                isNeedAddress = true
                isOnceLocation = true
                httpTimeOut = LOCATION_TIMEOUT
            }
            locationClient?.setLocationOption(option)
            
            // 设置定位监听器
            locationClient?.setLocationListener { location ->
                // 检查是否已销毁
                if (isDestroyed) {
                    return@setLocationListener
                }
                
                locationClient?.stopLocation()
                
                if (location == null) {
                    onFailure(-3, "未获取到位置信息")
                    return@setLocationListener
                }
                
                if (location.errorCode != 0) {
                    onFailure(location.errorCode, location.errorInfo ?: "定位失败")
                    return@setLocationListener
                }
                
                // 定位成功
                val finalAddress = if (location.address.isNullOrBlank()) {
                    "坐标: ${String.format("%.6f", location.latitude)}, ${String.format("%.6f", location.longitude)}"
                } else {
                    location.address
                }
                
                val locationData = LocationData(
                    address = finalAddress,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    province = location.province ?: "",
                    city = location.city ?: "",
                    district = location.district ?: ""
                )
                
                onSuccess(locationData)
            }
            
            // 启动定位
            locationClient?.startLocation()
            
        } catch (e: Exception) {
            Log.e(TAG, "定位初始化失败: ${e.message}", e)
            onFailure(-4, "定位初始化失败: ${e.message}")
        }
    }
    
    /**
     * 逆地理编码：将坐标转换为地址
     * 使用 GeocodeSearch API 将传入的坐标转换为地址
     */
    suspend fun reverseGeocode(latitude: Double, longitude: Double): String = suspendCancellableCoroutine { continuation ->
        // 检查是否已销毁
        if (isDestroyed) {
            if (continuation.isActive) {
                continuation.resume("坐标: ${String.format("%.6f", latitude)}, ${String.format("%.6f", longitude)}")
            }
            return@suspendCancellableCoroutine
        }
        
        try {
            // 创建逆地理编码搜索对象（使用 appContext）
            geocodeSearch = GeocodeSearch(appContext)
            
            // 设置逆地理编码监听器
            geocodeSearch?.setOnGeocodeSearchListener(object : GeocodeSearch.OnGeocodeSearchListener {
                override fun onRegeocodeSearched(result: RegeocodeResult?, errorCode: Int) {
                    // 检查是否已销毁
                    if (isDestroyed) {
                        return
                    }
                    
                    if (errorCode == 1000 && result != null && result.regeocodeAddress != null) {
                        // 成功获取地址
                        val regeocodeAddress = result.regeocodeAddress
                        val formattedAddress = regeocodeAddress.formatAddress
                        
                        if (!formattedAddress.isNullOrBlank()) {
                            if (continuation.isActive) {
                                continuation.resume(formattedAddress)
                            }
                        } else {
                        if (continuation.isActive) {
                                continuation.resume("坐标: ${String.format("%.6f", latitude)}, ${String.format("%.6f", longitude)}")
                            }
                        }
                    } else {
                        // 失败，返回坐标
                        Log.w(TAG, "逆地理编码失败，错误码: $errorCode")
                        if (continuation.isActive) {
                            continuation.resume("坐标: ${String.format("%.6f", latitude)}, ${String.format("%.6f", longitude)}")
                        }
                    }
                }
                
                override fun onGeocodeSearched(result: GeocodeResult?, errorCode: Int) {
                    // 不需要实现，这是正向地理编码（地址转坐标）
                }
            })
            
            // 创建逆地理编码查询对象
            // 参数：LatLonPoint(纬度, 经度), 范围（米，最大3000）, 坐标系类型
            val latLonPoint = LatLonPoint(latitude, longitude)
            val query = RegeocodeQuery(latLonPoint, 200f, GeocodeSearch.AMAP)
            
            // 执行异步查询
            geocodeSearch?.getFromLocationAsyn(query)
            
            // 处理协程取消
            continuation.invokeOnCancellation {
                // 清理 geocodeSearch
                geocodeSearch?.setOnGeocodeSearchListener(null)
                geocodeSearch = null
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "逆地理编码失败: ${e.message}", e)
            if (continuation.isActive) {
                continuation.resume("坐标: ${String.format("%.6f", latitude)}, ${String.format("%.6f", longitude)}")
            }
        }
    }
    
    /**
     * POI搜索数据类
     */
    data class PoiSearchResultData(
        val name: String,
        val address: String,
        val latitude: Double,
        val longitude: Double,
        val distance: Int,
        val cityName: String,
        val typeDes: String
    )
    
    /**
     * POI关键词搜索
     * @param keyword 搜索关键词
     * @param city 城市名称（可选，为空则全国搜索）
     * @param pageSize 每页结果数量（默认20）
     * @return 搜索结果列表
     */
    suspend fun searchPoi(
        keyword: String,
        city: String = "",
        pageSize: Int = 20
    ): List<PoiSearchResultData> = suspendCancellableCoroutine { continuation ->
        // 检查是否已销毁
        if (isDestroyed) {
            if (continuation.isActive) {
                continuation.resume(emptyList())
            }
            return@suspendCancellableCoroutine
        }
        
        try {
            // 创建查询对象
            val query = PoiSearch.Query(keyword, "", city)
            query.pageSize = pageSize
            query.pageNum = 0  // 第一页
            
            // 创建搜索对象（使用 appContext）
            poiSearch = PoiSearch(appContext, query)
            
            // 设置搜索监听器
            poiSearch?.setOnPoiSearchListener(object : PoiSearch.OnPoiSearchListener {
                override fun onPoiSearched(result: PoiResult?, errorCode: Int) {
                    // 检查是否已销毁
                    if (isDestroyed) {
                        return
                    }
                    
                    if (errorCode == 1000 && result != null && result.pois.isNotEmpty()) {
                        // 搜索成功，转换结果
                        val resultList = result.pois.map { poi ->
                            PoiSearchResultData(
                                name = poi.title ?: "未知地点",
                                address = poi.snippet ?: "",
                                latitude = poi.latLonPoint?.latitude ?: 0.0,
                                longitude = poi.latLonPoint?.longitude ?: 0.0,
                                distance = poi.distance,
                                cityName = poi.cityName ?: "",
                                typeDes = poi.typeDes ?: ""
                            )
                        }
                        
                        if (continuation.isActive) {
                            continuation.resume(resultList)
                        }
                    } else {
                        // 搜索失败或无结果
                        Log.w(TAG, "POI搜索失败或无结果，错误码: $errorCode")
                        if (continuation.isActive) {
                            continuation.resume(emptyList())
                        }
                    }
                }
                
                override fun onPoiItemSearched(item: PoiItem?, errorCode: Int) {
                    // 不需要实现，这是单个POI详情查询
                }
            })
            
            // 执行异步搜索
            poiSearch?.searchPOIAsyn()
            
            // 处理协程取消
            continuation.invokeOnCancellation {
                // 清理 poiSearch
                poiSearch?.setOnPoiSearchListener(null)
                poiSearch = null
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "POI搜索失败: ${e.message}", e)
            if (continuation.isActive) {
                continuation.resume(emptyList())
            }
        }
    }
    
    /**
     * 释放资源
     * 必须在 Fragment 的 onPause() 或 onDestroyView() 中调用
     */
    fun destroy() {
        Log.d(TAG, "🔄 LocationHelper.destroy() 被调用")
        
        // 标记为已销毁
        isDestroyed = true
        
        // 停止并销毁定位客户端
        try {
        locationClient?.stopLocation()
        locationClient?.onDestroy()
        locationClient = null
            Log.d(TAG, "✅ 定位客户端已销毁")
        } catch (e: Exception) {
            Log.e(TAG, "销毁定位客户端失败", e)
        }
        
        // 清理 GeocodeSearch
        try {
            geocodeSearch?.setOnGeocodeSearchListener(null)
            geocodeSearch = null
            Log.d(TAG, "✅ GeocodeSearch 已清理")
        } catch (e: Exception) {
            Log.e(TAG, "清理 GeocodeSearch 失败", e)
        }
        
        // 清理 PoiSearch
        try {
            poiSearch?.setOnPoiSearchListener(null)
            poiSearch = null
            Log.d(TAG, "✅ PoiSearch 已清理")
        } catch (e: Exception) {
            Log.e(TAG, "清理 PoiSearch 失败", e)
        }
        
        Log.d(TAG, "✅ LocationHelper 所有资源已释放")
    }
}
