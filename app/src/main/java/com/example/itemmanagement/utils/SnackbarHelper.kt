package com.example.itemmanagement.utils

import android.view.View
import com.google.android.material.snackbar.Snackbar

/**
 * Material Design 3 Snackbar 工具类
 * 
 * 用于在应用中统一显示临时消息，符合 M3 设计规范。
 * 
 * 使用示例：
 * ```
 * // 普通消息
 * SnackbarHelper.show(view, "操作成功")
 * 
 * // 长时间消息
 * SnackbarHelper.showLong(view, "这是一条较长的消息")
 * 
 * // 成功消息（带关闭按钮）
 * SnackbarHelper.showSuccess(view, "保存成功")
 * 
 * // 错误消息（带关闭按钮）
 * SnackbarHelper.showError(view, "保存失败，请重试")
 * 
 * // 带操作按钮的消息
 * SnackbarHelper.showWithAction(view, "物品已删除", "撤销") {
 *     // 撤销操作
 * }
 * ```
 */
object SnackbarHelper {
    
    /**
     * 显示短时间消息（默认）
     * 
     * @param view 依附的View，通常使用 binding.root 或 requireView()
     * @param message 要显示的消息
     */
    fun show(view: View, message: String) {
        Snackbar.make(view, message, Snackbar.LENGTH_SHORT).show()
    }
    
    /**
     * 显示长时间消息
     * 
     * @param view 依附的View
     * @param message 要显示的消息
     */
    fun showLong(view: View, message: String) {
        Snackbar.make(view, message, Snackbar.LENGTH_LONG).show()
    }
    
    /**
     * 显示成功消息（带关闭按钮）
     * 
     * @param view 依附的View
     * @param message 要显示的消息
     */
    fun showSuccess(view: View, message: String) {
        Snackbar.make(view, message, Snackbar.LENGTH_SHORT)
            .setAction("关闭") { /* Snackbar会自动关闭 */ }
            .show()
    }
    
    /**
     * 显示错误消息（带关闭按钮，显示时间较长）
     * 
     * @param view 依附的View
     * @param message 要显示的消息
     */
    fun showError(view: View, message: String) {
        Snackbar.make(view, message, Snackbar.LENGTH_LONG)
            .setAction("关闭") { /* Snackbar会自动关闭 */ }
            .show()
    }
    
    /**
     * 显示带自定义操作按钮的消息
     * 
     * @param view 依附的View
     * @param message 要显示的消息
     * @param actionText 操作按钮文本
     * @param action 操作按钮点击回调
     */
    fun showWithAction(
        view: View, 
        message: String, 
        actionText: String, 
        action: () -> Unit
    ) {
        Snackbar.make(view, message, Snackbar.LENGTH_LONG)
            .setAction(actionText) { action() }
            .show()
    }
    
    /**
     * 显示无限时长的消息（需要用户主动关闭）
     * 
     * @param view 依附的View
     * @param message 要显示的消息
     * @return Snackbar 实例，可以手动调用 dismiss() 关闭
     */
    fun showIndefinite(view: View, message: String): Snackbar {
        return Snackbar.make(view, message, Snackbar.LENGTH_INDEFINITE)
            .setAction("关闭") { /* Snackbar会自动关闭 */ }
            .apply { show() }
    }
}



