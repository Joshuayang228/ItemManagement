package com.example.itemmanagement.ui.recycle

import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.itemmanagement.ItemManagementApplication
import com.example.itemmanagement.R
import com.example.itemmanagement.data.view.DeletedItemView
import com.example.itemmanagement.databinding.FragmentRecycleBinBinding
import com.example.itemmanagement.ui.utils.Material3Feedback

/**
 * 回收站页面Fragment
 * 显示已删除的物品，支持恢复和彻底删除操作
 */
class RecycleBinFragment : Fragment() {
    
    private var _binding: FragmentRecycleBinBinding? = null
    private val binding get() = _binding!!
    
    private lateinit var viewModel: RecycleBinViewModel
    private lateinit var recycleBinAdapter: RecycleBinAdapter
    
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecycleBinBinding.inflate(inflater, container, false)
        return binding.root
    }
    
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        hideBottomNavigation()
        
        // 启用菜单
        setHasOptionsMenu(true)
        
        // 调整Toolbar右侧按钮边距
        adjustToolbarPadding()
        
        setupEdgeToEdge()
        setupViewModel()
        setupRecyclerView()
        setupSearchView()
        setupClickListeners()
        observeViewModel()
    }

    override fun onResume() {
        super.onResume()
        hideBottomNavigation()
    }
    
    private fun adjustToolbarPadding() {
        (requireActivity() as? androidx.appcompat.app.AppCompatActivity)?.supportActionBar?.let {
            val toolbar = requireActivity().findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
            // 设置右侧按钮距离边缘16dp
            toolbar?.contentInsetEndWithActions = (16 * resources.displayMetrics.density).toInt()
        }
    }
    
    override fun onCreateOptionsMenu(menu: Menu, inflater: MenuInflater) {
        inflater.inflate(R.menu.recycle_bin_menu, menu)
        super.onCreateOptionsMenu(menu, inflater)
    }
    
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_search -> {
                toggleSearchBar()
                true
            }
            R.id.action_clear_all -> {
                showClearAllConfirmDialog()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
    
    private var searchTextWatcher: android.text.TextWatcher? = null
    
    private fun toggleSearchBar() {
        // 获取MainActivity的toolbar和搜索框
        val activity = requireActivity() as? androidx.appcompat.app.AppCompatActivity
        val toolbar = activity?.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val searchBarContainer = activity?.findViewById<android.view.ViewGroup>(R.id.searchBarContainer)
        val searchBar = activity?.findViewById<android.widget.EditText>(R.id.toolbarSearchBar)
        val btnClearSearch = activity?.findViewById<android.widget.ImageButton>(R.id.btnClearSearch)
        
        if (searchBarContainer == null || searchBar == null || toolbar == null) {
            return
        }
        
        if (searchBarContainer.visibility == View.VISIBLE) {
            // 隐藏搜索栏 - 恢复toolbar标题
            searchBarContainer.visibility = View.GONE
            searchBar.setText("")
            toolbar.title = "回收站"
            viewModel.clearSearch()
            
            // 移除文本监听器
            searchTextWatcher?.let { searchBar.removeTextChangedListener(it) }
            searchTextWatcher = null
            
            // 隐藏键盘
            val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(searchBar.windowToken, 0)
        } else {
            // 显示搜索栏 - 隐藏toolbar标题，显示搜索框（保留返回按钮和菜单）
            toolbar.title = ""
            searchBarContainer.visibility = View.VISIBLE
            searchBar.requestFocus()
            
            // 清除搜索按钮点击
            btnClearSearch?.setOnClickListener {
                searchBar.setText("")
                btnClearSearch.visibility = View.GONE
            }
            
            // 显示键盘
            val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.showSoftInput(searchBar, android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT)
            
            // 监听搜索框文本变化
            searchTextWatcher = object : android.text.TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    val query = s?.toString()?.trim() ?: ""
                    
                    // 控制清除按钮的显示
                    btnClearSearch?.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                    
                    if (query.isBlank()) {
                        viewModel.clearSearch()
                    } else {
                        viewModel.searchDeletedItems(query)
                    }
                }
                override fun afterTextChanged(s: android.text.Editable?) {}
            }
            searchBar.addTextChangedListener(searchTextWatcher)
            
            // 处理搜索按钮点击（键盘上的搜索按钮）
            searchBar.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH) {
                    // 隐藏键盘
                    imm.hideSoftInputFromWindow(searchBar.windowToken, 0)
                    true
                } else {
                    false
                }
            }
        }
    }
    
    private fun setupEdgeToEdge() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            // 只设置底部padding，顶部由MainActivity统一管理（Toolbar已处理）
            binding.root.setPadding(0, 0, 0, systemBars.bottom)
            insets
        }
    }
    
    private fun setupViewModel() {
        val app = requireActivity().application as ItemManagementApplication
        val factory = RecycleBinViewModelFactory(app.recycleBinRepository)
        viewModel = ViewModelProvider(this, factory)[RecycleBinViewModel::class.java]
    }
    
    private fun setupRecyclerView() {
        recycleBinAdapter = RecycleBinAdapter(
            onItemClick = { item ->
                // 点击物品 - 显示详情对话框
                showItemDetailDialog(item)
            },
            onRestoreClick = { item ->
                showRestoreConfirmDialog(item)
            },
            onDeleteClick = { item ->
                showDeleteConfirmDialog(item)
            },
            onSelectionChange = { item, _ ->
                viewModel.toggleItemSelection(item.itemId)
            }
        )
        
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = recycleBinAdapter
        }
    }
    
    private fun setupSearchView() {
        // 搜索功能已移至Toolbar，此方法保留用于向后兼容
        // Search functionality has been moved to the Toolbar
    }
    
    private fun setupClickListeners() {
        // 排序按钮
        binding.btnSort.setOnClickListener {
            viewModel.toggleSortOrder()
        }
        
        // 来源筛选 Chips (使用 Suggestion 样式，支持多选过滤)
        binding.chipInventory.setOnCheckedChangeListener { _, _ ->
            updateSourceFilter()
        }
        
        binding.chipShopping.setOnCheckedChangeListener { _, _ ->
            updateSourceFilter()
        }
        
        // 批量操作按钮
        binding.btnSelectAll.setOnClickListener {
            viewModel.selectAll()
        }
        
        binding.btnBatchRestore.setOnClickListener {
            showBatchRestoreConfirmDialog()
        }
        
        binding.btnBatchDelete.setOnClickListener {
            showBatchDeleteConfirmDialog()
        }
        
        binding.btnCancelSelect.setOnClickListener {
            viewModel.clearSelection()
        }
    }
    
    private fun updateSourceFilter() {
        val inventoryChecked = binding.chipInventory.isChecked
        val shoppingChecked = binding.chipShopping.isChecked
        
        when {
            inventoryChecked && shoppingChecked -> viewModel.setSourceFilter(SourceFilter.ALL)
            inventoryChecked -> viewModel.setSourceFilter(SourceFilter.INVENTORY)
            shoppingChecked -> viewModel.setSourceFilter(SourceFilter.SHOPPING)
            else -> viewModel.setSourceFilter(SourceFilter.ALL)
        }
    }
    
    private fun observeViewModel() {
        // 观察排序方式
        viewModel.sortOrder.observe(viewLifecycleOwner) { order ->
            val iconRes = when (order) {
                SortOrder.DESCENDING -> R.drawable.ic_arrow_downward_24dp
                SortOrder.ASCENDING -> R.drawable.ic_arrow_upward_24dp
            }
            binding.btnSort.setIconResource(iconRes)
        }
        
        // 观察已删除物品列表
        viewModel.deletedItems.observe(viewLifecycleOwner) { items ->
            updateDisplayedItems()
        }
        
        // 观察搜索查询
        viewModel.searchQuery.observe(viewLifecycleOwner) { query ->
            updateDisplayedItems()
        }
        
        // 观察搜索结果
        viewModel.searchResults.observe(viewLifecycleOwner) { results ->
            updateDisplayedItems()
        }
        
        // 观察选择模式
        viewModel.isSelectMode.observe(viewLifecycleOwner) { isSelectMode ->
            recycleBinAdapter.isSelectMode = isSelectMode
            binding.layoutBatchActions.visibility = if (isSelectMode) View.VISIBLE else View.GONE
        }
        
        // 观察选中物品
        viewModel.selectedItems.observe(viewLifecycleOwner) { selectedItems ->
            recycleBinAdapter.selectedItems = selectedItems
            
            val selectedCount = selectedItems.size
            binding.tvSelectedCount.text = "已选择 $selectedCount 项"
            
            // 更新批量操作按钮状态
            val hasSelection = selectedCount > 0
            binding.btnBatchRestore.isEnabled = hasSelection
            binding.btnBatchDelete.isEnabled = hasSelection
        }
        
        // 观察加载状态
        viewModel.isLoading.observe(viewLifecycleOwner) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        
        // 观察操作结果
        viewModel.operationResult.observe(viewLifecycleOwner) { result ->
            result?.let {
                view?.let { v -> Material3Feedback.showInfo(v, it) }
                viewModel.clearOperationResult()
            }
        }
    }
    
    /**
     * 更新显示的物品列表（处理搜索和筛选逻辑）
     */
    private fun updateDisplayedItems() {
        val isSearching = viewModel.searchQuery.value?.isNotBlank() == true
        val displayItems = if (isSearching) {
            viewModel.searchResults.value ?: emptyList()
        } else {
            viewModel.deletedItems.value ?: emptyList()
        }
        updateRecyclerView(displayItems)
        updateEmptyState(displayItems.isEmpty())
    }
    
    private fun updateRecyclerView(items: List<DeletedItemView>) {
        recycleBinAdapter.submitList(items)
    }
    
    private fun updateEmptyState(isEmpty: Boolean) {
        binding.layoutEmptyState.visibility = if (isEmpty) View.VISIBLE else View.GONE
        binding.recyclerView.visibility = if (isEmpty) View.GONE else View.VISIBLE
    }
    
    // ==================== 对话框方法 ====================
    
    private fun showItemDetailDialog(item: DeletedItemView) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("物品详情")
            .setMessage(buildItemDetailMessage(item))
            .setPositiveButton("恢复") { _, _ ->
                viewModel.restoreItem(item.itemId)
            }
            .setNegativeButton("删除") { _, _ ->
                showDeleteConfirmDialog(item)
            }
            .setNeutralButton("关闭", null)
            .show()
    }
    
    private fun buildItemDetailMessage(item: DeletedItemView): String {
        return buildString {
            appendLine("名称：${item.name}")
            appendLine("分类：${item.getFullCategory()}")
            if (!item.brand.isNullOrBlank()) {
                appendLine("品牌：${item.brand}")
            }
            appendLine("删除时间：${item.getFormattedDeletedDate()}")
            if (!item.deletedReason.isNullOrBlank()) {
                appendLine("删除原因：${item.deletedReason}")
            }
        }
    }
    
    private fun showRestoreConfirmDialog(item: DeletedItemView) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("恢复物品")
            .setMessage("确定要恢复「${item.name}」吗？")
            .setPositiveButton("恢复") { _, _ ->
                viewModel.restoreItem(item.itemId)
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun showDeleteConfirmDialog(item: DeletedItemView) {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("彻底删除")
            .setMessage("确定要彻底删除「${item.name}」吗？\n\n此操作不可撤销！")
            .setPositiveButton("删除") { _, _ ->
                viewModel.permanentDeleteItem(item.itemId)
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun showBatchRestoreConfirmDialog() {
        val selectedCount = viewModel.selectedItems.value?.size ?: 0
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("批量恢复")
            .setMessage("确定要恢复选中的 $selectedCount 个物品吗？")
            .setPositiveButton("恢复") { _, _ ->
                viewModel.restoreSelectedItems()
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun showBatchDeleteConfirmDialog() {
        val selectedCount = viewModel.selectedItems.value?.size ?: 0
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("批量删除")
            .setMessage("确定要彻底删除选中的 $selectedCount 个物品吗？\n\n此操作不可撤销！")
            .setPositiveButton("删除") { _, _ ->
                viewModel.permanentDeleteSelectedItems()
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    private fun showClearAllConfirmDialog() {
        com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
            .setTitle("清空回收站")
            .setMessage("确定要清空整个回收站吗？\n\n此操作将删除所有物品且不可撤销！")
            .setPositiveButton("清空") { _, _ ->
                viewModel.clearRecycleBin()
            }
            .setNegativeButton("取消", null)
            .show()
    }
    
    override fun onDestroyView() {
        super.onDestroyView()
        
        // 清理搜索栏状态
        val activity = requireActivity() as? androidx.appcompat.app.AppCompatActivity
        val toolbar = activity?.findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        val searchBarContainer = activity?.findViewById<android.view.ViewGroup>(R.id.searchBarContainer)
        val searchBar = activity?.findViewById<android.widget.EditText>(R.id.toolbarSearchBar)
        
        searchTextWatcher?.let { searchBar?.removeTextChangedListener(it) }
        searchTextWatcher = null
        searchBarContainer?.visibility = View.GONE
        toolbar?.title = "回收站"
        
        showBottomNavigation()
        _binding = null
    }

    /**
     * 隐藏底部导航栏
     */
    private fun hideBottomNavigation() {
        activity?.findViewById<View>(R.id.nav_view)?.visibility = View.GONE
    }

    /**
     * 显示底部导航栏
     */
    private fun showBottomNavigation() {
        activity?.findViewById<View>(R.id.nav_view)?.visibility = View.VISIBLE
    }
}
