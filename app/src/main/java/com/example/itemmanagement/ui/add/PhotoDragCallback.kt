package com.example.itemmanagement.ui.add

import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView

/**
 * 照片拖动回调
 * 支持照片网格的拖动排序
 */
class PhotoDragCallback(
    private val adapter: PhotoAdapter,
    private val onPhotosReordered: (() -> Unit)? = null
) : ItemTouchHelper.Callback() {
    
    override fun getMovementFlags(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder
    ): Int {
        // 只允许照片ViewHolder拖动，不允许"添加照片"按钮拖动
        return if (viewHolder is PhotoAdapter.PhotoViewHolder) {
            val dragFlags = ItemTouchHelper.UP or ItemTouchHelper.DOWN or 
                           ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT
            makeMovementFlags(dragFlags, 0)
        } else {
            0
        }
    }

    override fun onMove(
        recyclerView: RecyclerView,
        viewHolder: RecyclerView.ViewHolder,
        target: RecyclerView.ViewHolder
    ): Boolean {
        // 只允许照片之间互相移动，不能移动到"添加照片"按钮位置
        if (target !is PhotoAdapter.PhotoViewHolder) {
            return false
        }
        
        val fromPosition = viewHolder.adapterPosition
        val toPosition = target.adapterPosition
        
        adapter.movePhoto(fromPosition, toPosition)
        return true
    }
    
    override fun clearView(recyclerView: RecyclerView, viewHolder: RecyclerView.ViewHolder) {
        super.clearView(recyclerView, viewHolder)
        // 拖动结束后，通知外部更新 ViewModel
        onPhotosReordered?.invoke()
    }

    override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
        // 不支持滑动删除
    }

    override fun isLongPressDragEnabled(): Boolean {
        // 启用长按拖动
        return true
    }

    override fun isItemViewSwipeEnabled(): Boolean {
        // 禁用滑动
        return false
    }
}

