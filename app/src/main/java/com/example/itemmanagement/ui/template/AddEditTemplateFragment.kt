package com.example.itemmanagement.ui.template

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.children
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.itemmanagement.ItemManagementApplication
import com.example.itemmanagement.R
import com.example.itemmanagement.data.model.template.TemplateFieldDefaults
import com.example.itemmanagement.databinding.FragmentAddEditTemplateBinding
import com.example.itemmanagement.ui.add.AddItemViewModel
import com.example.itemmanagement.ui.add.AddItemViewModelFactory
import com.example.itemmanagement.ui.add.Field
import com.example.itemmanagement.ui.add.FieldViewFactory
import com.example.itemmanagement.ui.add.DialogFactory
import com.example.itemmanagement.ui.base.ItemStateCacheViewModel
import com.example.itemmanagement.utils.SnackbarHelper
import com.google.android.material.chip.Chip
import kotlinx.coroutines.launch

/**
 * 创建/编辑模板Fragment
 */
class AddEditTemplateFragment : Fragment() {
    
    private var _binding: FragmentAddEditTemplateBinding? = null
    private val binding get() = _binding!!
    
    private val viewModel: TemplateManagementViewModel by viewModels()
    private val args: AddEditTemplateFragmentArgs by navArgs()
    
    private val selectedFields = mutableSetOf<String>()
    private var selectedIcon = "📦"
    
    private val supportedDefaultFields = linkedSetOf("分类", "子分类", "品牌", "标签")
    
    private lateinit var templateCacheViewModel: ItemStateCacheViewModel
    private lateinit var templateFieldViewModel: AddItemViewModel
    private lateinit var defaultFieldViewFactory: FieldViewFactory
    private lateinit var defaultDialogFactory: DialogFactory
    
    private val isEditMode: Boolean
        get() = args.templateId != -1L
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAddEditTemplateBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupUI()
        setupIconSelector()
        setupDefaultValueEngine()
        setupFieldGroups()
        setupSaveButton()
        observeOperationState()
        
        if (isEditMode) {
            loadTemplate()
        } else {
            renderDefaultValueInputs()
        }
        
        hideBottomNavigation()
    }
    
    override fun onResume() {
        super.onResume()
        hideBottomNavigation()
    }
    
    private fun setupUI() {
        // 通过 MainActivity 设置标题
        activity?.title = if (isEditMode) "编辑模板" else "创建模板"
    }
    
    private fun setupIconSelector() {
        val icons = listOf("📦", "📚", "👕", "🍎", "📱", "🎮", "🏠", "🚗", "💊", "🎨", "🔧", "⚽")
        
        binding.chipGroupIcons.removeAllViews()
        icons.forEach { icon ->
            val chip = Chip(requireContext()).apply {
                text = icon
                textSize = 24f
                isCheckable = true
                chipCornerRadius = 16f.dpToPx()
                chipStrokeWidth = 1f.dpToPx()
                setOnClickListener {
                    selectedIcon = icon
                    // 取消其他chip的选中状态
                    binding.chipGroupIcons.children.forEach { view ->
                        (view as? Chip)?.isChecked = (view == this)
                    }
                }
            }
            binding.chipGroupIcons.addView(chip)
            
            if (icon == selectedIcon) {
                chip.isChecked = true
            }
        }
    }
    
    private fun Float.dpToPx(): Float {
        return this * resources.displayMetrics.density
    }
    
    private fun setupFieldGroups() {
        // 基础信息（移除"单价"，因为它属于数字类）
        addFieldChips(binding.chipGroupBasic, listOf(
            "名称", "数量", "分类", "子分类", "品牌", "标签", "季节", "备注"
        ))
        
        // 库存管理
        addFieldChips(binding.chipGroupInventory, listOf(
            "位置", "地点", "开封状态"
        ))
        
        // 数字类字段（包含"单价"，移除重复的"数量"）
        addFieldChips(binding.chipGroupNumeric, listOf(
            "单价", "总价", "容量", "规格", "评分"
        ))
        
        // 日期类字段
        addFieldChips(binding.chipGroupDate, listOf(
            "添加日期", "购买日期", "生产日期", "保质期", "保质过期时间", "保修期", "保修到期时间"
        ))
        
        // 商业类字段（移除"品牌"，因为它属于基础信息）
        addFieldChips(binding.chipGroupCommercial, listOf(
            "购买渠道", "商家名称", "序列号"
        ))
        
        renderDefaultValueInputs()
    }
    
    private fun addFieldChips(chipGroup: com.google.android.material.chip.ChipGroup, fields: List<String>) {
        chipGroup.removeAllViews()
        fields.forEach { fieldName ->
            val chip = Chip(requireContext()).apply {
                text = fieldName
                isCheckable = true
                chipCornerRadius = 16f.dpToPx()
                chipStrokeWidth = 1f.dpToPx()
                setOnCheckedChangeListener { _, isChecked ->
                    handleFieldSelectionChange(fieldName, isChecked)
                }
            }
            chipGroup.addView(chip)
            
            if (selectedFields.contains(fieldName)) {
                chip.isChecked = true
            }
        }
    }
    
    
    private fun Int.dpToInt(): Int {
        return (this * resources.displayMetrics.density).toInt()
    }
    
    private fun setupSaveButton() {
        binding.btnSave.setOnClickListener {
            saveTemplate()
        }
    }
    
    private fun saveTemplate() {
        val templateName = binding.etTemplateName.text.toString().trim()
        val description = binding.etDescription.text.toString().trim()
        val defaultValuesJson = collectDefaultValuesJson()
        
        if (templateName.isEmpty()) {
            SnackbarHelper.showError(requireView(), "请输入模板名称")
            return
        }
        
        if (selectedFields.isEmpty()) {
            SnackbarHelper.showError(requireView(), "请至少选择一个字段")
            return
        }
        
        if (isEditMode) {
            viewModel.updateTemplate(
                templateId = args.templateId,
                templateName = templateName,
                icon = selectedIcon,
                description = description,
                selectedFields = selectedFields.toList(),
                fieldDefaultValues = defaultValuesJson
            )
        } else {
            viewModel.saveTemplate(
                templateName = templateName,
                icon = selectedIcon,
                description = description,
                selectedFields = selectedFields.toList(),
                fieldDefaultValues = defaultValuesJson
            )
        }
    }
    
    private fun loadTemplate() {
        viewLifecycleOwner.lifecycleScope.launch {
            val template = viewModel.getTemplateById(args.templateId)
            template?.let {
                binding.etTemplateName.setText(it.templateName)
                binding.etDescription.setText(it.description)
                
                selectedIcon = it.icon
                selectedFields.clear()
                selectedFields.addAll(it.selectedFields.split(",").filter { field -> field.isNotEmpty() })
                
                setupIconSelector()
                setupFieldGroups()
                restoreDefaultValues(it.fieldDefaultValues)
                renderDefaultValueInputs()
            }
        }
    }
    
    private fun observeOperationState() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.operationState.collect { state ->
                when (state) {
                    is TemplateManagementViewModel.OperationState.Loading -> {
                        binding.btnSave.isEnabled = false
                    }
                    is TemplateManagementViewModel.OperationState.Success -> {
                        SnackbarHelper.showSuccess(requireView(), state.message)
                        viewModel.resetOperationState()
                        findNavController().navigateUp()
                    }
                    is TemplateManagementViewModel.OperationState.Error -> {
                        binding.btnSave.isEnabled = true
                        SnackbarHelper.showError(requireView(), state.message)
                        viewModel.resetOperationState()
                    }
                    else -> {
                        binding.btnSave.isEnabled = true
                    }
                }
            }
        }
    }
    
    private fun hideBottomNavigation() {
        activity?.findViewById<View>(R.id.nav_view)?.visibility = View.GONE
    }
    
    private fun showBottomNavigation() {
        activity?.findViewById<View>(R.id.nav_view)?.visibility = View.VISIBLE
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        showBottomNavigation()
        _binding = null
    }

    private fun setupDefaultValueEngine() {
        templateCacheViewModel = ViewModelProvider(this)[ItemStateCacheViewModel::class.java]
        val app = requireActivity().application as ItemManagementApplication
        val factory = AddItemViewModelFactory(app.repository, templateCacheViewModel, app.warrantyRepository)
        templateFieldViewModel = ViewModelProvider(this, factory)[AddItemViewModel::class.java]
        defaultDialogFactory = DialogFactory(requireContext())
        defaultFieldViewFactory = FieldViewFactory(requireContext(), templateFieldViewModel, defaultDialogFactory, resources, parentFragmentManager)
    }

    private fun handleFieldSelectionChange(fieldName: String, isSelected: Boolean) {
        if (isSelected) {
            selectedFields.add(fieldName)
        } else {
            selectedFields.remove(fieldName)
            clearDefaultValue(fieldName)
        }
        renderDefaultValueInputs()
    }

    private fun clearDefaultValue(fieldName: String) {
        if (!this::templateFieldViewModel.isInitialized) return
        if (fieldName == "标签") {
            templateFieldViewModel.updateSelectedTags(fieldName, emptySet())
        }
        templateFieldViewModel.clearFieldValue(fieldName)
    }

    private fun renderDefaultValueInputs() {
        if (!this::defaultFieldViewFactory.isInitialized || _binding == null) return
        val container = binding.defaultValuesContainer
        container.removeAllViews()
        
        val fieldsToRender = selectedFields.filter { supportedDefaultFields.contains(it) }
        if (fieldsToRender.isEmpty()) {
            binding.tvDefaultValuesHint.visibility = View.VISIBLE
            return
        }
        binding.tvDefaultValuesHint.visibility = View.GONE
        
        fieldsToRender.forEach { fieldName ->
            val field = Field(group = "默认值", name = fieldName, isSelected = true)
            val fieldView = defaultFieldViewFactory.createFieldView(field)
            container.addView(fieldView)
        }
    }

    private fun collectDefaultValuesJson(): String? {
        if (!this::templateFieldViewModel.isInitialized) return null
        val singleValues = mutableMapOf<String, String>()
        val currentCategory = templateFieldViewModel.getFieldValue("分类")?.toString()?.trim()
        
        listOf("分类", "子分类", "品牌").forEach { field ->
            if (selectedFields.contains(field)) {
                val rawValue = templateFieldViewModel.getFieldValue(field)?.toString()?.trim()
                val contextKey = if (field == "子分类") currentCategory else null
                val resolvedValue = templateFieldViewModel.resolveTemplateSingleValue(field, rawValue, contextKey)
                if (!resolvedValue.isNullOrEmpty()) {
                    singleValues[field] = resolvedValue
                }
            }
        }
        
        val multiValues = mutableMapOf<String, List<String>>()
        if (selectedFields.contains("标签")) {
            val tags = templateFieldViewModel.getFieldValue("标签")
            val tagList = when (tags) {
                is Set<*> -> tags.filterIsInstance<String>()
                is List<*> -> tags.filterIsInstance<String>()
                else -> emptyList()
            }
            val resolvedTags = templateFieldViewModel.resolveTemplateMultiValues("标签", tagList)
            if (resolvedTags.isNotEmpty()) {
                multiValues["标签"] = resolvedTags
            }
        }
        
        if (singleValues.isEmpty() && multiValues.isEmpty()) {
            return null
        }
        return TemplateFieldDefaults(singleValues, multiValues).toJson()
    }

    private fun restoreDefaultValues(json: String?) {
        if (!this::templateFieldViewModel.isInitialized || json.isNullOrBlank()) return
        val defaults = TemplateFieldDefaults.fromJson(json) ?: return
        var resolvedCategory: String? = null
        
        defaults.singleValues.forEach { (field, value) ->
            val contextKey = if (field == "子分类") resolvedCategory else null
            val resolvedValue = templateFieldViewModel.resolveTemplateSingleValue(field, value, contextKey)
            if (!resolvedValue.isNullOrBlank()) {
                templateFieldViewModel.saveFieldValue(field, resolvedValue)
                if (field == "分类") {
                    resolvedCategory = resolvedValue
                    templateFieldViewModel.updateSubCategoryOptions(resolvedValue)
                }
            }
        }
        
        defaults.multiValues["标签"]?.let { tags ->
            val resolvedTags = templateFieldViewModel.resolveTemplateMultiValues("标签", tags)
            val tagSet = resolvedTags.filter { it.isNotBlank() }.toSet()
            if (tagSet.isNotEmpty()) {
                templateFieldViewModel.updateSelectedTags("标签", tagSet)
                templateFieldViewModel.saveFieldValue("标签", tagSet)
            }
        }
    }
}

