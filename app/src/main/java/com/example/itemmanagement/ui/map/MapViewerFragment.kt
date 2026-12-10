package com.example.itemmanagement.ui.map

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.amap.api.maps.AMap
import com.amap.api.maps.CameraUpdateFactory
import com.amap.api.maps.model.BitmapDescriptorFactory
import com.amap.api.maps.model.LatLng
import com.amap.api.maps.model.MarkerOptions
import com.amap.api.maps.model.MyLocationStyle
import com.example.itemmanagement.R
import com.example.itemmanagement.databinding.FragmentMapViewerBinding
import com.example.itemmanagement.util.LocationHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 全屏地图查看Fragment
 * 用于查看物品的地理位置
 */
class MapViewerFragment : Fragment() {

    private var _binding: FragmentMapViewerBinding? = null
    private val binding get() = _binding!!

    // 使用 Safe Args 接收参数
    private val args: MapViewerFragmentArgs by navArgs()

    private var aMap: AMap? = null
    private val pendingUiJobs = mutableListOf<Job>()
    private var deviceLocationHelper: LocationHelper? = null
    private var isRequestingDeviceLocation = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMapViewerBinding.inflate(inflater, container, false)

        // 初始化地图
        binding.mapView.onCreate(savedInstanceState)

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        hideBottomNavigation()
        setupToolbar()
        setupMap()
        setupButtons()
    }

    override fun onStart() {
        super.onStart()
    }

    private fun setupToolbar() {
        // 设置 Activity 的 ActionBar
        (activity as? androidx.appcompat.app.AppCompatActivity)?.supportActionBar?.apply {
            title = getString(R.string.map_viewer_title)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
        }
    }

    private fun setupMap() {
        aMap = binding.mapView.map

        // 设置地图UI - 禁用默认控件，使用自定义按钮
        aMap?.uiSettings?.apply {
            isZoomControlsEnabled = false  // 禁用缩放控制（使用自定义按钮）
            isCompassEnabled = false       // 禁用指南针
            isScaleControlsEnabled = false // 禁用比例尺
            isMyLocationButtonEnabled = false  // 禁用默认的"我的位置"按钮
            isRotateGesturesEnabled = true
            isTiltGesturesEnabled = true
        }

        // 配置定位蓝点样式，只显示当前位置，不自动跟踪相机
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
        
        // 添加物品位置标记
        val position = LatLng(args.latitude.toDouble(), args.longitude.toDouble())
        aMap?.addMarker(
            MarkerOptions()
                .position(position)
                .title(args.itemName)
                .snippet(args.address)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
        )

        // 移动相机到物品位置
        aMap?.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))

        // 显示信息卡片
        binding.itemNameText.text = args.itemName
        binding.locationAddressText.text = buildAddressText()
    }

    private fun setupButtons() {
        // 导航按钮
        binding.navigateButton.setOnClickListener {
            // 调用高德地图导航
            navigateToLocation(args.latitude.toDouble(), args.longitude.toDouble(), args.itemName)
        }

        // 点击信息卡片也可以导航
        binding.infoCard.setOnClickListener {
            navigateToLocation(args.latitude.toDouble(), args.longitude.toDouble(), args.itemName)
        }
        
        // 我的位置按钮
        binding.myLocationButton.setOnClickListener {
            requestDeviceLocation()
        }
        
        // 放大按钮
        binding.zoomInButton.setOnClickListener {
            aMap?.animateCamera(CameraUpdateFactory.zoomIn())
        }
        
        // 缩小按钮
        binding.zoomOutButton.setOnClickListener {
            aMap?.animateCamera(CameraUpdateFactory.zoomOut())
        }
    }

    private fun requestDeviceLocation() {
        if (isRequestingDeviceLocation) {
            return
        }
        isRequestingDeviceLocation = true
        binding.myLocationButton.isEnabled = false
        binding.myLocationButton.alpha = 0.6f

        val helper = deviceLocationHelper ?: LocationHelper(requireContext()).also {
            deviceLocationHelper = it
        }

        helper.requestLocation(
            onSuccess = { locationData ->
                helper.destroy()
                deviceLocationHelper = null
                if (!isAdded || _binding == null) {
                    isRequestingDeviceLocation = false
                    return@requestLocation
                }
                binding.root.post {
                    if (!isAdded || _binding == null) return@post
                    isRequestingDeviceLocation = false
                    binding.myLocationButton.isEnabled = true
                    binding.myLocationButton.alpha = 1f
                    val position = LatLng(locationData.latitude, locationData.longitude)
                    aMap?.animateCamera(CameraUpdateFactory.newLatLngZoom(position, 16f))
                }
            },
            onFailure = { _, errorInfo ->
                helper.destroy()
                deviceLocationHelper = null
                if (!isAdded || _binding == null) {
                    isRequestingDeviceLocation = false
                    return@requestLocation
                }
                binding.root.post {
                    if (!isAdded || _binding == null) return@post
                    isRequestingDeviceLocation = false
                    binding.myLocationButton.isEnabled = true
                    binding.myLocationButton.alpha = 1f
                    Toast.makeText(
                        requireContext(),
                        errorInfo.ifBlank { "定位失败，请检查定位权限" },
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        )
    }

    private fun buildAddressText(): String {
        val address = args.address
        return if (address.isNullOrBlank()) {
            getString(
                R.string.map_viewer_coordinate_format,
                args.latitude.toDouble(),
                args.longitude.toDouble()
            )
        } else {
            address
        }
    }

    private fun hideBottomNavigation() {
        val navView = activity?.findViewById<View>(R.id.nav_view)
        navView?.visibility = View.GONE
    }

    private fun showBottomNavigation() {
        val navView = activity?.findViewById<View>(R.id.nav_view)
        navView?.visibility = View.VISIBLE
    }

    /**
     * 调用高德地图APP进行导航
     */
    private fun navigateToLocation(latitude: Double, longitude: Double, name: String) {
        try {
            // 尝试调用高德地图APP
            val intent = Intent(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                data = Uri.parse("amapuri://route/plan/?dlat=$latitude&dlon=$longitude&dname=$name&dev=0&t=0")
            }

            // 检查是否安装了高德地图
            if (intent.resolveActivity(requireActivity().packageManager) != null) {
                startActivity(intent)
            } else {
                // 如果没有安装高德地图，使用浏览器打开高德地图网页版
                val webIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse("https://uri.amap.com/navigation?to=$longitude,$latitude,$name&mode=car&policy=1&src=myapp&coordinate=gaode&callnative=0")
                }
                startActivity(webIntent)
            }
        } catch (e: Exception) {
            android.util.Log.e("MapViewerFragment", "导航失败", e)
        }
    }

    // ===== 地图生命周期管理 =====

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
        
        hideBottomNavigation()
        
        // 延迟100ms后强制隐藏（在状态被恢复之前）
        launchUiDelay(100) {
            activity?.findViewById<View>(R.id.nav_view)?.visibility = View.GONE
        }
        
        // 延迟250ms后再次强制隐藏
        launchUiDelay(250) {
            activity?.findViewById<View>(R.id.nav_view)?.visibility = View.GONE
        }
        
        // 延迟400ms后最后一次检查
        launchUiDelay(400) {
            activity?.findViewById<View>(R.id.nav_view)?.visibility = View.GONE
        }
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }

    override fun onStop() {
        super.onStop()
    }

    override fun onDestroyView() {
        // 取消所有待执行的延迟任务，防止在binding被销毁后访问导致崩溃
        pendingUiJobs.forEach { it.cancel() }
        pendingUiJobs.clear()
        
        deviceLocationHelper?.destroy()
        deviceLocationHelper = null
        
        // 清理地图资源
        try {
            aMap?.clear() // 清除所有覆盖物
            aMap?.isMyLocationEnabled = false // 禁用定位
        } catch (e: Exception) {
            android.util.Log.e("MapViewerFragment", "清理地图资源失败", e)
        }
        
        // ⚠️ WORKAROUND: 由于 AMap SDK 的 GL 线程管理问题，
        // 我们不调用 binding.mapView.onDestroy()，
        // 而是调用 onPause() 来暂停渲染，避免崩溃
        try {
            binding.mapView.onPause()
        } catch (e: Exception) {
            android.util.Log.e("MapViewerFragment", "暂停地图失败", e)
        }
        
        // 不调用 onDestroy()，避免 GL 线程崩溃
        // binding.mapView.onDestroy() // ❌ 会导致崩溃
        
        super.onDestroyView()
        _binding = null
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        binding.mapView.onSaveInstanceState(outState)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        binding.mapView.onLowMemory()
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


