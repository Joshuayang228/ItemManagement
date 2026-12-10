package com.example.itemmanagement.ui.map

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.itemmanagement.R

/**
 * POI搜索结果适配器
 */
class PoiSearchResultAdapter(
    private val onItemClick: (PoiSearchResult) -> Unit
) : ListAdapter<PoiSearchResult, PoiSearchResultAdapter.ViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(android.R.layout.simple_list_item_2, parent, false)
        return ViewHolder(view, onItemClick)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(
        itemView: View,
        private val onItemClick: (PoiSearchResult) -> Unit
    ) : RecyclerView.ViewHolder(itemView) {
        
        private val text1: TextView = itemView.findViewById(android.R.id.text1)
        private val text2: TextView = itemView.findViewById(android.R.id.text2)

        fun bind(result: PoiSearchResult) {
            // 第一行：POI名称 + 距离
            text1.text = if (result.distance > 0) {
                "${result.name}  (${formatDistance(result.distance)})"
            } else {
                result.name
            }
            
            // 第二行：地址
            text2.text = result.address
            
            // 点击事件
            itemView.setOnClickListener {
                onItemClick(result)
            }
        }
        
        private fun formatDistance(distance: Int): String {
            return when {
                distance < 1000 -> "${distance}m"
                else -> String.format("%.1fkm", distance / 1000.0)
            }
        }
    }

    private class DiffCallback : DiffUtil.ItemCallback<PoiSearchResult>() {
        override fun areItemsTheSame(oldItem: PoiSearchResult, newItem: PoiSearchResult): Boolean {
            return oldItem.latitude == newItem.latitude && oldItem.longitude == newItem.longitude
        }

        override fun areContentsTheSame(oldItem: PoiSearchResult, newItem: PoiSearchResult): Boolean {
            return oldItem == newItem
        }
    }
}


