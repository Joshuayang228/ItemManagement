package com.example.itemmanagement.ui.map

import android.graphics.Color
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResult
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.Marker
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.maps.model.MyLocationStyle
import com.example.itemmanagement.R
import com.example.itemmanagement.databinding.FragmentMapPickerBinding
import com.example.itemmanagement.util.LocationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * 地图选点Fragment
 * 用于在地图上选择位置
 * 支持：点击地图选点、拖拽标记、当前定位
 */
class MapPickerFragment : Fragment() {

    companion object {
        private const val DEFAULT_ZOOM_LEVEL = 15f
    }

    private var _binding: FragmentMapPickerBinding? = null
    private val binding get() = _binding!!
    
    // 使用 Safe Args 接收参数（可选的初始位置）
    private val args: MapPickerFragmentArgs by navArgs()
    
    private var aMap: AMap? = null
    private var currentMarker: Marker? = null
    private var selectedLatLng: LatLng? = null
    private var selectedAddress: String = ""
    private var hasUserMovedMap = false
    private var hasInitialLocationSet = false
    private var isRequestingCurrentLocation = false
    
    private val locationHelper by lazy {
        LocationHelper(requireContext())
    }
    
    // 搜索相关
    private var searchJob: Job? = null
    private val pendingUiJobs = mutableListOf<Job>()
    private lateinit var searchResultAdapter: PoiSearchResultAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapPickerBinding.inflate(inflater, container, false)
        
        // 初始化地图
        binding.mapView.onCreate(savedInstanceState)
        
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupToolbar()
        hideBottomNavigation()
        setupSearch()
        setupMap()
        setupButtons()
    }

    private fun setupToolbar() {
        // 设置 MainActivity 的 ActionBar
        (activity as? AppCompatActivity)?.supportActionBar?.apply {
            title = "选择位置"
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }
    
    private fun setupSearch() {
        // 显示搜索框
        binding.searchCard.visibility = View.VISIBLE
        
        // 初始化搜索结果适配器
        searchResultAdapter = PoiSearchResultAdapter { result ->
            // 点击搜索结果
            onSearchResultClick(result)
        }
        
        // 设置搜索结果列表
        binding.searchResultsRecyclerView.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = searchResultAdapter
        }
        
        // 搜索框输入监听（防抖搜索）
        binding.searchEditText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            
            override fun afterTextChanged(s: Editable?) {
                val keyword = s?.toString()?.trim() ?: ""
                
                // 显示/隐藏清除按钮
                binding.clearSearchButton.visibility = if (keyword.isNotEmpty()) View.VISIBLE else View.GONE
                
                // 防抖搜索
                searchJob?.cancel()
                if (keyword.isNotEmpty()) {
                    searchJob = viewLifecycleOwner.lifecycleScope.launch {
                        delay(300)  // 延迟300ms
                        performSearch(keyword)
                    }
                } else {
                    // 清空搜索结果
                    hideSearchResults()
                }
            }
        })
        
        // 搜索框回车监听
        binding.searchEditText.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val keyword = binding.searchEditText.text.toString().trim()
                if (keyword.isNotEmpty()) {
                    performSearch(keyword)
                }
                true
            } else {
                false
            }
        }
        
        // 清除按钮点击
        binding.clearSearchButton.setOnClickListener {
            binding.searchEditText.text?.clear()
            hideSearchResults()
        }
    }
    
    /**
     * 执行POI搜索
     */
    private fun performSearch(keyword: String) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // 显示加载中
                binding.loadingText.visibility = View.VISIBLE
                binding.loadingText.text = "搜索中..."
                
                // 调用搜索API
                val results = withContext(Dispatchers.IO) {
                    locationHelper.searchPoi(keyword, city = "珠海")
                }
                
                // 隐藏加载提示
                binding.loadingText.visibility = View.GONE
                
                if (results.isNotEmpty()) {
                    // 转换结果
                    val poiResults = results.map { data ->
                        PoiSearchResult(
                            name = data.name,
                            address = data.address,
                            latitude = data.latitude,
                            longitude = data.longitude,
                            distance = data.distance,
                            cityName = data.cityName,
                            typeDes = data.typeDes
                        )
                    }
                    
                    // 显示搜索结果
                    showSearchResults(poiResults)
                } else {
                    // 无搜索结果
                    binding.loadingText.visibility = View.VISIBLE
                    binding.loadingText.text = "未找到相关地点"
                    launchUiDelay(2000) {
                        binding.loadingText.visibility = View.GONE
                    }
                }
            } catch (e: Exception) {
                // 搜索失败
                binding.loadingText.visibility = View.VISIBLE
                binding.loadingText.text = "搜索失败，请重试"
                launchUiDelay(2000) {
                    binding.loadingText.visibility = View.GONE
                }
            }
        }
    }
    
    /**
     * 显示搜索结果
     */
    private fun showSearchResults(results: List<PoiSearchResult>) {
        searchResultAdapter.submitList(results)
        binding.searchResultsCard.visibility = View.VISIBLE
    }
    
    /**
     * 隐藏搜索结果
     */
    private fun hideSearchResults() {
        searchResultAdapter.submitList(emptyList())
        binding.searchResultsCard.visibility = View.GONE
    }
    
    /**
     * 处理搜索结果点击
     */
    private fun onSearchResultClick(result: PoiSearchResult) {
        // 隐藏搜索结果
        hideSearchResults()
        
        // 清空搜索框
        binding.searchEditText.text?.clear()
        
        // 跳转到选中位置
        val latLng = LatLng(result.latitude, result.longitude)
        addMarkerAtPosition(latLng, preserveZoom = false)
        
        // 显示地址
        selectedAddress = result.address
        binding.addressText.text = "${result.name}\n$selectedAddress"
        
        // 隐藏软键盘
        binding.searchEditText.clearFocus()
    }
    
    private fun hideBottomNavigation() {
        val navView = activity?.findViewById<View>(R.id.nav_view)
        navView?.visibility = View.GONE
    }
    
    private fun showBottomNavigation() {
        val navView = activity?.findViewById<View>(R.id.nav_view)
        navView?.visibility = View.VISIBLE
    }

    private fun setupMap() {
        aMap = binding.mapView.map
        
        // 设置地图UI - 禁用默认控件
        aMap?.uiSettings?.apply {
            isZoomControlsEnabled = false  // 禁用缩放控制（我们自己实现）
            isCompassEnabled = false  // 禁用指南针
            isScaleControlsEnabled = false  // 禁用比例尺
            isMyLocationButtonEnabled = false  // 禁用我的位置按钮（我们自己实现）
            isRotateGesturesEnabled = true
            isTiltGesturesEnabled = true
        }

        // 配置定位蓝点，仅显示当前位置，不自动跟踪相机
        aMap?.apply {
            val myLocationStyle = MyLocationStyle().apply {
                myLocationType(MyLocationStyle.LOCATION_TYPE_SHOW)
                showMyLocation(true)
                radiusFillColor(Color.TRANSPARENT)
                strokeColor(Color.TRANSPARENT)
                strokeWidth(0f)
            }
            this.myLocationStyle = myLocationStyle
            isMyLocationEnabled = true
        }

        // 监听地图手势，用户一旦交互则不再自动回到当前位置
        aMap?.setOnMapTouchListener { event ->
            if (event?.action == MotionEvent.ACTION_DOWN || event?.action == MotionEvent.ACTION_MOVE) {
                hasUserMovedMap = true
            }
        }
        
        // 判断是否有初始位置
        val initialLat = args.initialLatitude.toDouble()
        val initialLng = args.initialLongitude.toDouble()
        
        if (initialLat != 0.0 && initialLng != 0.0) {
            // 使用传入的初始位置
            val position = LatLng(initialLat, initialLng)
            addMarkerAtPosition(position, userInitiated = false, preserveZoom = false)
            aMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
            hasInitialLocationSet = true
            
            // 获取地址
            reverseGeocode(initialLat, initialLng)
        } else {
            // 获取当前位置
            getCurrentLocation()
        }
        
        // 设置地图点击监听
        aMap?.setOnMapClickListener { latLng ->
            addMarkerAtPosition(latLng)
            reverseGeocode(latLng.latitude, latLng.longitude)
        }
        
        // 设置POI点击监听（点击地图上的地点标记）
        aMap?.setOnPOIClickListener { poi ->
            poi?.let {
                // 获取POI的坐标
                val latLng = LatLng(it.coordinate.latitude, it.coordinate.longitude)
                
                // 在该位置添加标记
                addMarkerAtPosition(latLng)
                
                // 显示POI名称
                val poiName = if (!it.name.isNullOrEmpty()) it.name else "选中的位置"
                binding.addressText.text = "$poiName\n正在获取详细地址..."
                
                // 异步获取详细地址（逆地理编码）
                reverseGeocode(it.coordinate.latitude, it.coordinate.longitude)
            }
        }
        
        // 设置标记拖拽监听
        aMap?.setOnMarkerDragListener(object : AMap.OnMarkerDragListener {
            override fun onMarkerDragStart(marker: Marker?) {
                hasUserMovedMap = true
                binding.addressText.text = "拖动标记选择位置..."
            }
            
            override fun onMarkerDrag(marker: Marker?) {
                // 可以实时显示坐标
            }
            
            override fun onMarkerDragEnd(marker: Marker?) {
                marker?.position?.let { position ->
                    selectedLatLng = position
                    reverseGeocode(position.latitude, position.longitude)
                }
            }
        })
    }

    /**
     * 在指定位置添加标记
     */
    private fun addMarkerAtPosition(
        position: LatLng,
        userInitiated: Boolean = true,
        preserveZoom: Boolean? = null
    ) {
        // 移除旧标记
        currentMarker?.remove()
        
        // 添加新标记（可拖拽）
        currentMarker = aMap?.addMarker(
            MarkerOptions()
                .position(position)
                .title("选择的位置")
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                .draggable(true)  // 设置为可拖拽
        )
        
        selectedLatLng = position
        hasInitialLocationSet = true
        if (userInitiated) {
            hasUserMovedMap = true
        }
        
        val shouldPreserveZoom = preserveZoom ?: hasUserMovedMap
        if (shouldPreserveZoom) {
            aMap?.animateCamera(CameraUpdateFactory.newLatLng(position))
        } else {
            aMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(position, DEFAULT_ZOOM_LEVEL))
        }
        
        // 添加标记拖动提示动画
        showMarkerHint()
    }
    
    /**
     * 显示标记拖动提示（跳动动画）
     */
    private fun showMarkerHint() {
        currentMarker?.let { marker ->
            // 模拟跳动动画：快速向上移动再回落
            viewLifecycleOwner.lifecycleScope.launch {
                repeat(2) {
                    delay(100)
                    // 标记稍微向上
                    val originalPos = marker.position
                    marker.position = LatLng(originalPos.latitude + 0.0001, originalPos.longitude)
                    delay(100)
                    // 回到原位
                    marker.position = originalPos
                    delay(200)
                }
            }
        }
    }

    /**
     * 获取当前位置
     */
    private fun getCurrentLocation(forceUpdate: Boolean = false) {
        if (isRequestingCurrentLocation) {
            return
        }
        isRequestingCurrentLocation = true
        binding.loadingText.visibility = View.VISIBLE
        binding.loadingText.text = if (forceUpdate) {
            "正在定位当前位置..."
        } else {
            "正在获取当前位置..."
        }
        
        locationHelper.requestLocation(
            onSuccess = { locationData ->
                binding.root.post {
                    if (!isAdded || _binding == null) return@post
                    
                    isRequestingCurrentLocation = false
                    binding.loadingText.visibility = View.GONE
                    
                    if (!forceUpdate && hasUserMovedMap) {
                        return@post
                    }
                    
                    val position = LatLng(locationData.latitude, locationData.longitude)
                    addMarkerAtPosition(position, userInitiated = forceUpdate)
                    
                    selectedAddress = locationData.address
                    binding.addressText.text = selectedAddress
                }
            },
            onFailure = { errorCode, errorInfo ->
                binding.root.post {
                    if (!isAdded || _binding == null) return@post
                    
                    isRequestingCurrentLocation = false
                    binding.loadingText.visibility = View.GONE
                    
                    if (!forceUpdate && !hasInitialLocationSet) {
                        binding.addressText.text = "定位失败，请点击地图选择位置"
                        val defaultPosition = LatLng(39.9042, 116.4074)
                        addMarkerAtPosition(defaultPosition, userInitiated = false, preserveZoom = false)
                        reverseGeocode(39.9042, 116.4074)
                    } else {
                        Toast.makeText(
                            requireContext(),
                            errorInfo.ifBlank { "定位失败，请重试" },
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }

    /**
     * 逆地理编码（坐标转地址）
     */
    private fun reverseGeocode(latitude: Double, longitude: Double) {
        binding.addressText.text = "正在解析地址..."
        
        viewLifecycleOwner.lifecycleScope.launch(Dispatchers.IO) {
            try {
                val address = locationHelper.reverseGeocode(latitude, longitude)
                
                withContext(Dispatchers.Main) {
                    if (!isAdded || _binding == null) return@withContext
                    selectedAddress = address
                    binding.addressText.text = address
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    if (!isAdded || _binding == null) return@withContext
                    selectedAddress = "未知地址"
                    binding.addressText.text = "坐标: $latitude, $longitude"
                }
            }
        }
    }

    private fun setupButtons() {
        // 确认选择按钮
        binding.confirmButton.setOnClickListener {
            selectedLatLng?.let { position ->
                // 通过 FragmentResult 返回选择的位置
                val result = Bundle().apply {
                    putDouble("latitude", position.latitude)
                    putDouble("longitude", position.longitude)
                    putString("address", selectedAddress)
                }
                setFragmentResult("map_picker_result", result)
                
                // 返回上一页
                findNavController().navigateUp()
            }
        }
        
        // 我的位置按钮
        binding.myLocationButton.setOnClickListener {
            getCurrentLocation(forceUpdate = true)
        }
        
        // 放大按钮
        binding.zoomInButton.setOnClickListener {
            hasUserMovedMap = true
            aMap?.animateCamera(CameraUpdateFactory.zoomIn())
        }
        
        // 缩小按钮
        binding.zoomOutButton.setOnClickListener {
            hasUserMovedMap = true
            aMap?.animateCamera(CameraUpdateFactory.zoomOut())
        }
    }

    // ===== 地图生命周期管理 =====
    
    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
        hideBottomNavigation()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
        
        // 立即销毁 LocationHelper，防止回调在 Fragment 销毁后执行
        locationHelper.destroy()
    }

    override fun onDestroyView() {
        // 取消所有待执行的延迟任务，防止在binding被销毁后访问导致崩溃
        pendingUiJobs.forEach { it.cancel() }
        pendingUiJobs.clear()
        
        // 清理地图资源
        try {
            aMap?.clear() // 清除所有覆盖物和标记
            aMap?.isMyLocationEnabled = false // 禁用定位
        } catch (e: Exception) {
            android.util.Log.e("MapPickerFragment", "清理地图资源失败", e)
        }
        
        // ⚠️ WORKAROUND: 由于 AMap SDK 的 GL 线程管理问题，
        // 我们不调用 binding.mapView.onDestroy()，
        // 而是调用 onPause() 来暂停渲染，避免崩溃
        try {
            binding.mapView.onPause()
        } catch (e: Exception) {
            android.util.Log.e("MapPickerFragment", "暂停地图失败", e)
        }
        
        // 不调用 onDestroy()，避免 GL 线程崩溃
        // binding.mapView.onDestroy() // ❌ 会导致崩溃
        
        // 再次确保 LocationHelper 已销毁
        try {
            locationHelper.destroy()
        } catch (e: Exception) {
            android.util.Log.e("MapPickerFragment", "LocationHelper 销毁失败", e)
        }
        
        super.onDestroyView()
        _binding = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.mapView.onSaveInstanceState(outState)
    }

    private fun launchUiDelay(delayMillis: Long, block: () -> Unit) {
        val job = viewLifecycleOwner.lifecycleScope.launch {
            delay(delayMillis)
            if (!isAdded || _binding == null) return@launch
            block()
        }
        pendingUiJobs.add(job)
        job.invokeOnCompletion { pendingUiJobs.remove(job) }
    }
}



