package com.example.itemmanagement.data.model.template

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName

/**
 * 模板字段默认值的轻量包装
 *
 * - singleValues：用于分类、品牌等单值字段
 * - multiValues：用于标签等多选字段
 */
data class TemplateFieldDefaults(
    @SerializedName("singleValues")
    val singleValues: Map<String, String> = emptyMap(),
    @SerializedName("multiValues")
    val multiValues: Map<String, List<String>> = emptyMap()
) {
    fun isEmpty(): Boolean = singleValues.isEmpty() && multiValues.isEmpty()

    fun toJson(): String = gson.toJson(this)

    companion object {
        private val gson = Gson()

        fun fromJson(json: String?): TemplateFieldDefaults? {
            if (json.isNullOrBlank()) return null
            return try {
                gson.fromJson(json, TemplateFieldDefaults::class.java)
            } catch (e: Exception) {
                null
            }
        }
    }
}

