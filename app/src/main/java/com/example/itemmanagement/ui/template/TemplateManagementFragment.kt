package com.example.itemmanagement.ui.template

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.itemmanagement.R
import com.example.itemmanagement.databinding.FragmentTemplateManagementBinding
import com.example.itemmanagement.data.entity.template.SystemTemplate
import com.example.itemmanagement.data.entity.template.ItemTemplateEntity
import com.example.itemmanagement.utils.SnackbarHelper
import com.example.itemmanagement.utils.TemplatePreferences
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/**
 * 模板管理Fragment
 * 管理所有物品模板
 */
class TemplateManagementFragment : Fragment() {
    
    private var _binding: FragmentTemplateManagementBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: TemplateManagementViewModel by viewModels()
    private lateinit var adapter: TemplateManagementAdapter
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTemplateManagementBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupRecyclerView()
        setupFAB()
        observeTemplates()
        observeOperationState()
        hideBottomNavigation()
    }
    
    private fun setupRecyclerView() {
        adapter = TemplateManagementAdapter(
            onEditClick = { template ->
                // 导航到编辑界面
                val action = TemplateManagementFragmentDirections
                    .actionTemplateManagementToAddEditTemplate(template.id)
                findNavController().navigate(action)
            },
            onDeleteClick = { template ->
                // 系统模板不能删除
                if (SystemTemplate.isSystemTemplate(template.id)) {
                    SnackbarHelper.show(requireView(), "系统模板不能删除")
                    return@TemplateManagementAdapter
                }
                showDeleteConfirmation(template)
            },
            onSetDefaultClick = { template ->
                setDefaultTemplate(template)
            },
            defaultTemplateId = TemplatePreferences.getDefaultTemplateId(requireContext())
        )
        
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = this@TemplateManagementFragment.adapter
        }
    }
    
    private fun setupFAB() {
        binding.fabAdd.setOnClickListener {
            // 导航到创建模板界面
            findNavController().navigate(R.id.action_template_management_to_add_edit_template)
        }
    }
    
    private fun observeTemplates() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.allTemplates.collect { allTemplates ->
                // 所有模板（包括通用模板）都已在数据库中
                adapter.submitList(allTemplates)
                
                // 更新默认模板ID（可能被其他界面修改了）
                adapter.defaultTemplateId = TemplatePreferences.getDefaultTemplateId(requireContext())
                
                // 显示/隐藏空状态
                // 只有在完全没有模板时才显示空态（包括系统模板也没有时）
                // 正常情况下至少有通用模板，所以不会显示空态
                if (allTemplates.isEmpty()) {
                    binding.emptyView.visibility = View.VISIBLE
                } else {
                    binding.emptyView.visibility = View.GONE
                }
            }
        }
    }
    
    private fun observeOperationState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.operationState.collect { state ->
                when (state) {
                    is TemplateManagementViewModel.OperationState.Success -> {
                        SnackbarHelper.showSuccess(requireView(), state.message)
                        viewModel.resetOperationState()
                    }
                    is TemplateManagementViewModel.OperationState.Error -> {
                        SnackbarHelper.showError(requireView(), state.message)
                        viewModel.resetOperationState()
                    }
                    else -> {}
                }
            }
        }
    }
    
    private fun setDefaultTemplate(template: ItemTemplateEntity) {
        // 保存默认模板
        TemplatePreferences.setDefaultTemplateId(requireContext(), template.id)
        
        // 更新adapter的默认模板ID
        adapter.defaultTemplateId = template.id
        adapter.notifyDataSetChanged()
        
        // 显示提示
        SnackbarHelper.showSuccess(requireView(), "已设置「${template.templateName}」为默认模板")
    }
    
    private fun showDeleteConfirmation(template: ItemTemplateEntity) {
        // 检查是否为默认模板
        val isDefault = TemplatePreferences.getDefaultTemplateId(requireContext()) == template.id
        
        val message = if (isDefault) {
            "「${template.templateName}」是当前默认模板，删除后将恢复为通用模板。\n\n确定要删除吗？"
        } else {
            "确定要删除「${template.templateName}」吗？此操作无法撤销。"
        }
        
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("删除模板")
            .setMessage(message)
            .setPositiveButton("删除") { _, _ ->
                // 如果删除的是默认模板，恢复为通用模板
                if (isDefault) {
                    TemplatePreferences.clearDefaultTemplate(requireContext())
                    adapter.defaultTemplateId = SystemTemplate.UNIVERSAL_TEMPLATE_ID
                }
                viewModel.deleteTemplate(template)
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun hideBottomNavigation() {
        activity?.findViewById<View>(R.id.nav_view)?.visibility = View.GONE
    }
    
    private fun showBottomNavigation() {
        activity?.findViewById<View>(R.id.nav_view)?.visibility = View.VISIBLE
    }
    
    override fun onResume() {
        super.onResume()
        // 确保从其他界面返回时底部导航栏保持隐藏
        hideBottomNavigation()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        showBottomNavigation()
        _binding = null
    }
}


