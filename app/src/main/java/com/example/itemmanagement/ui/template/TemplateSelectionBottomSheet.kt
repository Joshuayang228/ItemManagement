package com.example.itemmanagement.ui.template

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.itemmanagement.databinding.BottomSheetTemplateSelectionBinding
import com.example.itemmanagement.data.entity.template.ItemTemplateEntity
import com.example.itemmanagement.utils.TemplatePreferences
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import kotlinx.coroutines.launch

/**
 * 模板选择对话框
 * 长按FAB后显示，用户可以快速选择模板
 */
class TemplateSelectionBottomSheet(
    private val onTemplateSelected: (ItemTemplateEntity) -> Unit,
    private val onManageTemplates: () -> Unit
) : BottomSheetDialogFragment() {
    
    private var _binding: BottomSheetTemplateSelectionBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: TemplateManagementViewModel by viewModels()
    private lateinit var adapter: TemplateSelectionAdapter
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = BottomSheetTemplateSelectionBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        setupManageButton()
        observeTemplates()
    }
    
    private fun setupRecyclerView() {
        adapter = TemplateSelectionAdapter(
            onTemplateClick = { template ->
                // 用户选择了模板
                onTemplateSelected(template)
                dismiss()
            },
            defaultTemplateId = TemplatePreferences.getDefaultTemplateId(requireContext())
        )
        
        binding.recyclerViewTemplates.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@TemplateSelectionBottomSheet.adapter
        }
    }
    
    private fun setupManageButton() {
        binding.btnManageTemplates.setOnClickListener {
            onManageTemplates()
            dismiss()
        }
    }
    
    private fun observeTemplates() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.visibleTemplates.collect { userTemplates ->
                // 直接使用数据库中的模板（包括通用模板）
                adapter.submitList(userTemplates)
                
                // 更新默认模板ID
                adapter.defaultTemplateId = TemplatePreferences.getDefaultTemplateId(requireContext())
                
                // 显示/隐藏空状态
                if (userTemplates.isEmpty()) {
                    binding.recyclerViewTemplates.visibility = View.GONE
                    binding.emptyView.visibility = View.VISIBLE
                } else {
                    binding.recyclerViewTemplates.visibility = View.VISIBLE
                    binding.emptyView.visibility = View.GONE
                }
            }
        }
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}

