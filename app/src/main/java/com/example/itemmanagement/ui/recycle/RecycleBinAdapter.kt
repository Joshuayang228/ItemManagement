package com.example.itemmanagement.ui.recycle

import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import android.graphics.drawable.Drawable
import com.bumptech.glide.Glide
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.bumptech.glide.request.target.Target
import com.example.itemmanagement.R
import com.example.itemmanagement.data.entity.unified.ItemStateType
import com.example.itemmanagement.data.view.DeletedItemView
import com.example.itemmanagement.databinding.ItemDeletedItemBinding
import java.io.File

/**
 * 回收站物品列表适配器
 */
class RecycleBinAdapter(
    private val onItemClick: (DeletedItemView) -> Unit,
    private val onRestoreClick: (DeletedItemView) -> Unit,
    private val onDeleteClick: (DeletedItemView) -> Unit,
    private val onSelectionChange: (DeletedItemView, Boolean) -> Unit
) : ListAdapter<DeletedItemView, RecycleBinAdapter.DeletedItemViewHolder>(DeletedItemDiffCallback()) {

    var isSelectMode: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                // 使用 post 避免在布局过程中调用 notifyDataSetChanged
                recyclerView?.post { notifyDataSetChanged() }
            }
        }

    var selectedItems: Set<Long> = emptySet()
        set(value) {
            if (field != value) {
                field = value
                // 使用 post 避免在布局过程中调用 notifyDataSetChanged
                recyclerView?.post { notifyDataSetChanged() }
            }
        }

    private var recyclerView: RecyclerView? = null

    override fun onAttachedToRecyclerView(recyclerView: RecyclerView) {
        super.onAttachedToRecyclerView(recyclerView)
        this.recyclerView = recyclerView
    }

    override fun onDetachedFromRecyclerView(recyclerView: RecyclerView) {
        super.onDetachedFromRecyclerView(recyclerView)
        this.recyclerView = null
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DeletedItemViewHolder {
        val binding = ItemDeletedItemBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false
        )
        return DeletedItemViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DeletedItemViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class DeletedItemViewHolder(
        private val binding: ItemDeletedItemBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: DeletedItemView) {
            binding.apply {
                // 加载物品图片
                if (!item.firstPhotoUri.isNullOrEmpty()) {
                    // 重置 padding 和 scaleType
                    ivItemIcon.setPadding(0, 0, 0, 0)
                    ivItemIcon.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                    
                    // 清除 tint，否则图片会被染色
                    ivItemIcon.imageTintList = null
                    
                    // 判断URI类型并加载图片
                    val imageSource = if (item.firstPhotoUri.startsWith("content://")) {
                        // Content URI：直接传递给 Glide
                        android.net.Uri.parse(item.firstPhotoUri)
                    } else {
                        // 文件路径：转换为 File 对象
                        File(item.firstPhotoUri)
                    }
                    
                    // 使用 Glide 加载图片
                    Glide.with(ivItemIcon.context)
                        .load(imageSource)
                        .centerCrop()
                        .placeholder(R.drawable.ic_inventory_24dp)
                        .error(R.drawable.ic_inventory_24dp)
                        .diskCacheStrategy(DiskCacheStrategy.ALL)
                        .into(ivItemIcon)
                } else {
                    // 没有照片时使用默认图标，使用padding让图标居中显示
                    ivItemIcon.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
                    val paddingPx = (18 * ivItemIcon.context.resources.displayMetrics.density).toInt()
                    ivItemIcon.setPadding(paddingPx, paddingPx, paddingPx, paddingPx)
                    
                    // 恢复 tint 用于默认图标
                    val typedValue = android.util.TypedValue()
                    ivItemIcon.context.theme.resolveAttribute(
                        com.google.android.material.R.attr.colorOnSecondaryContainer,
                        typedValue,
                        true
                    )
                    ivItemIcon.imageTintList = android.content.res.ColorStateList.valueOf(typedValue.data)
                    
                    Glide.with(ivItemIcon.context)
                        .load(R.drawable.ic_inventory_24dp)
                        .into(ivItemIcon)
                }
                
                // 设置物品名称
                tvItemName.text = item.name

                // 设置来源标签
                tvSourceTag.text = when (item.previousStateType) {
                    ItemStateType.INVENTORY -> "库存物品"
                    ItemStateType.SHOPPING -> "购物清单"
                    else -> "其他"
                }

                // 设置数量、分类、品牌（同一行）
                val quantityDivider = binding.root.findViewById<TextView>(R.id.tvQuantityDivider)
                
                // 设置数量（如果有）
                if (item.quantity != null && item.quantityUnit != null) {
                    // 去掉小数点，显示整数
                    val quantityInt = item.quantity.toInt()
                    tvQuantity.text = "$quantityInt${item.quantityUnit}"
                    tvQuantity.visibility = View.VISIBLE
                    quantityDivider.visibility = View.VISIBLE
                } else {
                    tvQuantity.visibility = View.GONE
                    quantityDivider.visibility = View.GONE
                }
                
                // 设置分类
                tvCategory.text = item.category

                // 设置品牌（如果有）
                if (!item.brand.isNullOrBlank()) {
                    tvBrand.text = item.brand
                    tvBrand.visibility = View.VISIBLE
                    tvBrandDivider.visibility = View.VISIBLE
                } else {
                    tvBrand.visibility = View.GONE
                    tvBrandDivider.visibility = View.GONE
                }

                // 设置删除时间
                tvDeletedDate.text = "删除于 ${item.getRelativeDeletedTime()}"

                // 选择模式处理
                if (isSelectMode) {
                    checkboxSelect.visibility = View.VISIBLE
                    layoutActions.visibility = View.GONE
                    
                    // 先移除监听器，避免在设置 isChecked 时触发回调
                    checkboxSelect.setOnCheckedChangeListener(null)
                    checkboxSelect.isChecked = item.itemId in selectedItems
                    
                    // 然后重新设置监听器
                    checkboxSelect.setOnCheckedChangeListener { _, isChecked ->
                        root.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        onSelectionChange(item, isChecked)
                    }
                } else {
                    checkboxSelect.visibility = View.GONE
                    layoutActions.visibility = View.VISIBLE
                    checkboxSelect.setOnCheckedChangeListener(null) // 清除监听器
                }

                // 设置点击事件（仅用于选择模式）
                root.setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    if (isSelectMode) {
                        checkboxSelect.isChecked = !checkboxSelect.isChecked
                    }
                    // 移除点击查看详情功能
                }

                // 长按进入选择模式
                root.setOnLongClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    if (!isSelectMode) {
                        onSelectionChange(item, true)
                    }
                    true
                }

                // 恢复按钮
                btnRestore.setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onRestoreClick(item)
                }

                // 删除按钮
                btnDelete.setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onDeleteClick(item)
                }
            }
        }
    }
}

/**
 * DiffUtil 回调，用于高效更新列表
 */
class DeletedItemDiffCallback : DiffUtil.ItemCallback<DeletedItemView>() {
    override fun areItemsTheSame(oldItem: DeletedItemView, newItem: DeletedItemView): Boolean {
        return oldItem.itemId == newItem.itemId
    }

    override fun areContentsTheSame(oldItem: DeletedItemView, newItem: DeletedItemView): Boolean {
        return oldItem == newItem
    }
}