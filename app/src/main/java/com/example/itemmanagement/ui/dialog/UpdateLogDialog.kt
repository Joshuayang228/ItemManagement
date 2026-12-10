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
import com.example.itemmanagement.databinding.DialogUpdateLogBinding
import com.example.itemmanagement.databinding.ItemUpdateContentBinding
import com.example.itemmanagement.utils.VersionUpdateManager

/**
 * 版本更新日志对话框（全屏居中对话框）
 */
class UpdateLogDialog : DialogFragment() {
    
    private var _binding: DialogUpdateLogBinding? = null
    private val binding get() = _binding!!
    
    private var isFirstLaunch = false
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState)
        // 去除默认标题栏
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        return dialog
    }
    
    override fun onStart() {
        super.onStart()
        // 设置对话框宽度为屏幕宽度的90%
        dialog?.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.9).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        // 设置圆角背景
        dialog?.window?.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded)
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogUpdateLogBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        isFirstLaunch = arguments?.getBoolean(ARG_IS_FIRST_LAUNCH, false) ?: false
        
        setupUI()
        setupClickListeners()
    }
    
    private fun setupUI() {
        val latestUpdate = VersionHistory.getLatestUpdate()
        
        if (latestUpdate != null) {
            // 显示版本信息
            binding.tvVersionNumber.text = "v${latestUpdate.versionName}"
            binding.tvReleaseDate.text = latestUpdate.releaseDate
            
            // 设置更新内容列表
            binding.rvUpdateContent.layoutManager = LinearLayoutManager(requireContext())
            binding.rvUpdateContent.adapter = UpdateContentAdapter(latestUpdate.updateContent)
        }
        
        // 根据是否首次启动调整标题
        if (isFirstLaunch) {
            binding.tvTitle.text = "🎉 欢迎更新到新版本"
        } else {
            binding.tvTitle.text = "📝 更新日志"
        }
    }
    
    private fun setupClickListeners() {
        binding.btnConfirm.setOnClickListener {
            // 标记已显示
            if (isFirstLaunch) {
                VersionUpdateManager.markUpdateDialogShown(requireContext())
            }
            dismiss()
        }
        
        // 查看历史版本更新
        binding.tvViewHistory.setOnClickListener {
            // 打开历史更新对话框
            val historyDialog = UpdateHistoryDialog.newInstance()
            historyDialog.show(parentFragmentManager, "UpdateHistoryDialog")
            // 关闭当前对话框
            dismiss()
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    companion object {
        private const val ARG_IS_FIRST_LAUNCH = "is_first_launch"
        
        fun newInstance(isFirstLaunch: Boolean = false): UpdateLogDialog {
            return UpdateLogDialog().apply {
                arguments = Bundle().apply {
                    putBoolean(ARG_IS_FIRST_LAUNCH, isFirstLaunch)
                }
            }
        }
    }
    
    /**
     * 更新内容适配器
     */
    private class UpdateContentAdapter(
        private val items: List<String>
    ) : RecyclerView.Adapter<UpdateContentAdapter.ViewHolder>() {
        
        class ViewHolder(val binding: ItemUpdateContentBinding) : RecyclerView.ViewHolder(binding.root)
        
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val binding = ItemUpdateContentBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false
            )
            return ViewHolder(binding)
        }
        
        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.binding.tvContent.text = items[position]
        }
        
        override fun getItemCount() = items.size
    }
}

