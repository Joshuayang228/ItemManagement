package com.example.itemmanagement.ui.dialog

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.DialogFragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.itemmanagement.R
import com.example.itemmanagement.data.model.VersionHistory
import com.example.itemmanagement.data.model.VersionUpdate
import com.example.itemmanagement.databinding.DialogUpdateHistoryBinding
import com.example.itemmanagement.databinding.ItemVersionHistoryBinding
import com.google.android.material.chip.Chip

/**
 * 历史更新对话框（显示所有版本更新日志）
 */
class UpdateHistoryDialog : DialogFragment() {
    
    private var _binding: DialogUpdateHistoryBinding? = null
    private val binding get() = _binding!!
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        // 去除默认标题栏
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        return dialog
    }
    
    override fun onStart() {
        super.onStart()
        // 设置对话框宽度为屏幕宽度的90%，高度为屏幕高度的80%
        dialog?.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            (resources.displayMetrics.heightPixels * 0.8).toInt()
        )
        // 设置圆角背景
        dialog?.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded)
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogUpdateHistoryBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupUI()
        setupClickListeners()
    }
    
    private fun setupUI() {
        // 获取所有版本更新
        val allUpdates = VersionHistory.getAllUpdates()
        
        // 设置RecyclerView
        binding.rvVersionHistory.layoutManager = LinearLayoutManager(requireContext())
        binding.rvVersionHistory.adapter = VersionHistoryAdapter(allUpdates)
    }
    
    private fun setupClickListeners() {
        binding.btnClose.setOnClickListener {
            dismiss()
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    companion object {
        fun newInstance(): UpdateHistoryDialog {
            return UpdateHistoryDialog()
        }
    }
    
    /**
     * 版本历史适配器
     */
    private class VersionHistoryAdapter(
        private val versions: List<VersionUpdate>
    ) : RecyclerView.Adapter<VersionHistoryAdapter.ViewHolder>() {
        
        class ViewHolder(val binding: ItemVersionHistoryBinding) : RecyclerView.ViewHolder(binding.root)
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemVersionHistoryBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return ViewHolder(binding)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val version = versions[position]
            
            // 设置版本号
            holder.binding.tvVersionNumber.text = "v${version.versionName}"
            
            // 设置发布日期
            holder.binding.tvReleaseDate.text = version.releaseDate
            
            // 设置重要标签
            if (version.isImportant) {
                holder.binding.chipImportant.visibility = View.VISIBLE
            } else {
                holder.binding.chipImportant.visibility = View.GONE
            }
            
            // 设置更新内容
            holder.binding.tvUpdateContent.text = version.updateContent.joinToString("\n")
            
            // 第一个版本（最新）高亮显示
            if (position == 0) {
                holder.binding.cardVersion.strokeWidth = 4
                // 使用 TypedValue 获取主题属性
                val typedValue = android.util.TypedValue()
                holder.itemView.context.theme.resolveAttribute(
                    com.google.android.material.R.attr.colorPrimary,
                    typedValue,
                    true
                )
                holder.binding.cardVersion.strokeColor = typedValue.data
            } else {
                holder.binding.cardVersion.strokeWidth = 0
            }
        }
        
        override fun getItemCount() = versions.size
    }
}

