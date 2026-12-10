package com.example.itemmanagement.ui.map

/**
 * POI搜索结果数据类
 */
data class PoiSearchResult(
    val name: String,          // POI名称
    val address: String,       // 详细地址
    val latitude: Double,      // 纬度
    val longitude: Double,     // 经度
    val distance: Int = 0,     // 距离（米）
    val cityName: String = "", // 城市名称
    val typeDes: String = ""   // POI类型描述
)


