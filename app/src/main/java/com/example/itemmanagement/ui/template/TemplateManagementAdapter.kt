package com.example.itemmanagement.ui.template

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.itemmanagement.R
import com.example.itemmanagement.databinding.ItemTemplateManagementBinding
import com.example.itemmanagement.data.entity.template.ItemTemplateEntity
import com.example.itemmanagement.data.entity.template.SystemTemplate
import java.text.SimpleDateFormat
import java.util.*

/**
 * 模板管理列表适配器
 */
class TemplateManagementAdapter(
    private val onEditClick: (ItemTemplateEntity) -> Unit,
    private val onDeleteClick: (ItemTemplateEntity) -> Unit,
    private val onSetDefaultClick: (ItemTemplateEntity) -> Unit,
    var defaultTemplateId: Long
) : ListAdapter<ItemTemplateEntity, TemplateManagementAdapter.ViewHolder>(TemplateDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTemplateManagementBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding, onEditClick, onDeleteClick, onSetDefaultClick)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), getItem(position).id == defaultTemplateId)
    }
    
    class ViewHolder(
        private val binding: ItemTemplateManagementBinding,
        private val onEditClick: (ItemTemplateEntity) -> Unit,
        private val onDeleteClick: (ItemTemplateEntity) -> Unit,
        private val onSetDefaultClick: (ItemTemplateEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        
        private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        
        fun bind(template: ItemTemplateEntity, isDefault: Boolean) {
            binding.apply {
                // 图标和名称
                tvIcon.text = template.icon
                tvTemplateName.text = template.templateName
                
                // 默认标记
                tvDefaultBadge.visibility = if (isDefault) View.VISIBLE else View.GONE
                
                // 描述或字段信息
                if (template.description.isNotEmpty()) {
                    tvDescription.text = template.description
                } else {
                    val fieldCount = template.selectedFields.split(",").filter { it.isNotEmpty() }.size
                    tvDescription.text = "包含 $fieldCount 个字段"
                }
                
                // 设为默认按钮
                if (isDefault) {
                    // 已经是默认模板，显示实心星星，点击无效果
                    btnSetDefault.setIconResource(R.drawable.ic_star_24)
                    btnSetDefault.iconTint = android.content.res.ColorStateList.valueOf(
                        com.google.android.material.color.MaterialColors.getColor(
                            root.context,
                            com.google.android.material.R.attr.colorPrimary,
                            android.graphics.Color.GRAY
                        )
                    )
                    btnSetDefault.setOnClickListener(null)
                    btnSetDefault.isClickable = false
                } else {
                    // 不是默认模板，显示空心星星，可以点击设为默认
                    btnSetDefault.setIconResource(R.drawable.ic_star_border_24)
                    btnSetDefault.iconTint = android.content.res.ColorStateList.valueOf(
                        com.google.android.material.color.MaterialColors.getColor(
                            root.context,
                            com.google.android.material.R.attr.colorOnSurfaceVariant,
                            android.graphics.Color.GRAY
                        )
                    )
                    btnSetDefault.isClickable = true
                    btnSetDefault.setOnClickListener {
                        onSetDefaultClick(template)
                    }
                }
                
                // 系统模板隐藏删除按钮
                val isSystemTemplate = SystemTemplate.isSystemTemplate(template.id)
                btnDelete.visibility = if (isSystemTemplate) View.GONE else View.VISIBLE
                if (!isSystemTemplate) {
                    btnDelete.setOnClickListener {
                        onDeleteClick(template)
                    }
                }
                
                // 点击整个卡片进入编辑
                root.setOnClickListener {
                    onEditClick(template)
                }
            }
        }
        
        private fun getRelativeTime(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp
            
            return when {
                diff < 60 * 1000 -> "刚刚"
                diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)} 分钟前"
                diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)} 小时前"
                diff < 7 * 24 * 60 * 60 * 1000 -> "${diff / (24 * 60 * 60 * 1000)} 天前"
                else -> dateFormat.format(Date(timestamp))
            }
        }
    }
    
    private class TemplateDiffCallback : DiffUtil.ItemCallback<ItemTemplateEntity>() {
        override fun areItemsTheSame(oldItem: ItemTemplateEntity, newItem: ItemTemplateEntity): Boolean {
            return oldItem.id == newItem.id
        }
        
        override fun areContentsTheSame(oldItem: ItemTemplateEntity, newItem: ItemTemplateEntity): Boolean {
            return oldItem == newItem
        }
    }
}

