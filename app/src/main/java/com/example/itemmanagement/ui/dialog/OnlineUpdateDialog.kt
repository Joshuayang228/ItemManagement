package com.example.itemmanagement.ui.dialog

import android.app.Dialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.itemmanagement.databinding.DialogOnlineUpdateBinding
import com.example.itemmanagement.databinding.ItemUpdateContentBinding
import com.example.itemmanagement.utils.OnlineUpdateChecker
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment

/**
 * 在线更新对话框
 * 显示从GitHub获取的最新版本信息
 */
class OnlineUpdateDialog : BottomSheetDialogFragment() {
    
    private var _binding: DialogOnlineUpdateBinding? = null
    private val binding get() = _binding!!
    
    private val updateInfo: OnlineUpdateChecker.OnlineUpdateInfo? by lazy {
        val args = arguments ?: return@lazy null
        val versionName = args.getString(ARG_VERSION_NAME) ?: return@lazy null
        val downloadUrl = args.getString(ARG_DOWNLOAD_URL) ?: return@lazy null
        OnlineUpdateChecker.OnlineUpdateInfo(
            versionCode = args.getInt(ARG_VERSION_CODE, 0),
            versionName = versionName,
            downloadUrl = downloadUrl,
            updateLog = args.getStringArrayList(ARG_UPDATE_LOG) ?: emptyList(),
            forceUpdate = args.getBoolean(ARG_FORCE_UPDATE, false),
            minSupportVersion = args.getInt(ARG_MIN_SUPPORT_VERSION, 1),
            fileSize = args.getString(ARG_FILE_SIZE, ""),
            releaseDate = args.getString(ARG_RELEASE_DATE, "")
        )
    }
    
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dialog = super.onCreateDialog(savedInstanceState) as BottomSheetDialog
        dialog.behavior.state = BottomSheetBehavior.STATE_EXPANDED
        // 如果是强制更新，禁止关闭
        dialog.setCancelable(!(updateInfo?.forceUpdate ?: false))
        return dialog
    }
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogOnlineUpdateBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val info = updateInfo
        if (info == null) {
            dismissAllowingStateLoss()
            return
        }
        setupUI(info)
        setupClickListeners(info)
    }
    
    private fun setupUI(info: OnlineUpdateChecker.OnlineUpdateInfo) {
        // 显示版本信息
        binding.tvVersionNumber.text = "v${info.versionName}"
        binding.tvReleaseDate.text = info.releaseDate
        
        // 显示文件大小
        if (info.fileSize.isNotEmpty()) {
            binding.tvFileSize.text = "安装包大小：${info.fileSize}"
            binding.tvFileSize.visibility = View.VISIBLE
        } else {
            binding.tvFileSize.visibility = View.GONE
        }
        
        // 根据是否强制更新调整UI
        if (info.forceUpdate) {
            binding.tvTitle.text = "⚠️ 发现重要更新"
            binding.tvSubtitle.text = "此版本包含重要修复，建议立即更新"
            binding.btnLater.visibility = View.GONE
            binding.btnUpdate.text = "立即更新"
        } else {
            binding.tvTitle.text = "🎉 发现新版本"
            binding.tvSubtitle.text = "新版本已发布，建议更新体验新功能"
            binding.btnLater.visibility = View.VISIBLE
            binding.btnUpdate.text = "更新"
        }
        
        // 设置更新内容列表
        binding.rvUpdateContent.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUpdateContent.adapter = UpdateContentAdapter(info.updateLog)
    }
    
    private fun setupClickListeners(info: OnlineUpdateChecker.OnlineUpdateInfo) {
        // 更新按钮
        binding.btnUpdate.setOnClickListener {
            openDownloadPage(info.downloadUrl)
            if (!info.forceUpdate) {
                dismiss()
            }
        }
        
        // 稍后按钮
        binding.btnLater.setOnClickListener {
            dismiss()
        }
    }
    
    /**
     * 打开下载页面（浏览器），仅允许 HTTPS 链接
     */
    private fun openDownloadPage(downloadUrl: String) {
        try {
            val uri = Uri.parse(downloadUrl.trim())
            if (!"https".equals(uri.scheme, ignoreCase = true) || uri.host.isNullOrBlank()) {
                android.util.Log.w("OnlineUpdateDialog", "已拒绝非 HTTPS 更新链接: $downloadUrl")
                return
            }
            val intent = Intent(Intent.ACTION_VIEW, uri)
            startActivity(intent)
        } catch (e: Exception) {
            android.util.Log.e("OnlineUpdateDialog", "打开下载链接失败", e)
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
    
    companion object {
        private const val ARG_VERSION_CODE = "version_code"
        private const val ARG_VERSION_NAME = "version_name"
        private const val ARG_DOWNLOAD_URL = "download_url"
        private const val ARG_UPDATE_LOG = "update_log"
        private const val ARG_FORCE_UPDATE = "force_update"
        private const val ARG_MIN_SUPPORT_VERSION = "min_support_version"
        private const val ARG_FILE_SIZE = "file_size"
        private const val ARG_RELEASE_DATE = "release_date"

        fun newInstance(updateInfo: OnlineUpdateChecker.OnlineUpdateInfo): OnlineUpdateDialog {
            return OnlineUpdateDialog().apply {
                arguments = Bundle().apply {
                    putInt(ARG_VERSION_CODE, updateInfo.versionCode)
                    putString(ARG_VERSION_NAME, updateInfo.versionName)
                    putString(ARG_DOWNLOAD_URL, updateInfo.downloadUrl)
                    putStringArrayList(ARG_UPDATE_LOG, ArrayList(updateInfo.updateLog))
                    putBoolean(ARG_FORCE_UPDATE, updateInfo.forceUpdate)
                    putInt(ARG_MIN_SUPPORT_VERSION, updateInfo.minSupportVersion)
                    putString(ARG_FILE_SIZE, updateInfo.fileSize)
                    putString(ARG_RELEASE_DATE, updateInfo.releaseDate)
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

