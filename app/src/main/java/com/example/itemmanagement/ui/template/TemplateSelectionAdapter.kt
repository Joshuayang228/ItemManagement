package com.example.itemmanagement.ui.template

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.itemmanagement.databinding.ItemTemplateSelectionBinding
import com.example.itemmanagement.data.entity.template.ItemTemplateEntity

/**
 * 模板选择列表适配器
 */
class TemplateSelectionAdapter(
    private val onTemplateClick: (ItemTemplateEntity) -> Unit,
    var defaultTemplateId: Long
) : ListAdapter<ItemTemplateEntity, TemplateSelectionAdapter.ViewHolder>(TemplateDiffCallback()) {
    
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemTemplateSelectionBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return ViewHolder(binding, onTemplateClick)
    }
    
    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), getItem(position).id == defaultTemplateId)
    }
    
    class ViewHolder(
        private val binding: ItemTemplateSelectionBinding,
        private val onTemplateClick: (ItemTemplateEntity) -> Unit
    ) : RecyclerView.ViewHolder(binding.root) {
        
        fun bind(template: ItemTemplateEntity, isDefault: Boolean) {
            binding.apply {
                // 图标和名称
                tvIcon.text = template.icon
                tvTemplateName.text = template.templateName
                
                // 默认标记
                tvDefaultBadge.visibility = if (isDefault) View.VISIBLE else View.GONE
                
                // 描述
                if (template.description.isNotEmpty()) {
                    tvDescription.text = template.description
                    tvDescription.visibility = View.VISIBLE
                } else {
                    // 如果没有描述，显示字段信息
                    val fieldCount = template.selectedFields.split(",").filter { it.isNotEmpty() }.size
                    tvDescription.text = "包含 $fieldCount 个字段"
                    tvDescription.visibility = View.VISIBLE
                }
                
                // 点击事件
                root.setOnClickListener {
                    onTemplateClick(template)
                }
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

