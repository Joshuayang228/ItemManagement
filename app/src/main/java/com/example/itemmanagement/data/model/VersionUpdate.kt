package com.example.itemmanagement.data.model

/**
 * 版本更新日志
 */
data class VersionUpdate(
    val versionCode: Int,
    val versionName: String,
    val releaseDate: String,
    val updateContent: List<String>,
    val isImportant: Boolean = false
)

/**
 * 获取所有版本更新日志
 */
object VersionHistory {
    
    fun getAllUpdates(): List<VersionUpdate> {
        return listOf(
            VersionUpdate(
                versionCode = 3,
                versionName = "1.0.2",
                releaseDate = "2025-11-16",
                updateContent = listOf(
                    "✨ 全屏查看图片时长按保存到相册",
                    "✨ 添加/编辑物品时图片可拖动排序",
                    "✨ Apple 风格底部菜单设计",
                    "🐛 修复地图查看/选点返回时闪退问题",
                    "🐛 修复日历事件显示问题",
                    "🐛 修复编辑物品未记录到日历",
                    "🐛 修复模板字段选择不生效问题",
                    "🎨 M3 主题色自动适配深色模式",
                    "🎨 底部菜单交互优化",
                    "⚡ 代码性能优化，移除调试日志"
                ),
                isImportant = true
            ),
            VersionUpdate(
                versionCode = 2,
                versionName = "1.0.1",
                releaseDate = "2025-11-10",
                updateContent = listOf(
                    "全面优化了应用交互体验，操作更加流畅自然",
                    "新增「物品模板」功能，快速添加常用物品类型",
                    "新增「GPS定位」功能，记录物品购买地点",
                    "完善了深色模式适配，保护您的眼睛",
                    "修复了部分界面切换时的视觉重叠问题",
                    "新增「关于应用」功能，方便查看版本信息",
                    "优化了数据加载速度，提升整体性能"
                ),
                isImportant = false
            ),
            VersionUpdate(
                versionCode = 1,
                versionName = "1.0.0",
                releaseDate = "2025-10-01",
                updateContent = listOf(
                    "🎉 记万物正式发布！",
                    "📦 支持物品智能分类管理",
                    "⏰ 过期提醒，避免食品浪费",
                    "📊 库存统计，一目了然",
                    "🛒 购物清单，便捷规划",
                    "💾 数据导出，安全备份"
                ),
                isImportant = true
            )
        )
    }
    
    /**
     * 获取最新版本更新
     */
    fun getLatestUpdate(): VersionUpdate? {
        return getAllUpdates().firstOrNull()
    }
    
    /**
     * 获取指定版本的更新内容
     */
    fun getUpdateByVersionCode(versionCode: Int): VersionUpdate? {
        return getAllUpdates().find { it.versionCode == versionCode }
    }
}

