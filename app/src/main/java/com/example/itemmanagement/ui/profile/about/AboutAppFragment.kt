package com.example.itemmanagement.ui.profile.about

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.example.itemmanagement.databinding.FragmentAboutAppBinding

/**
 * 关于应用Fragment
 * 展示应用版本、开发者信息等
 */
class AboutAppFragment : Fragment() {

    private var _binding: FragmentAboutAppBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAboutAppBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // 隐藏底部导航栏
        hideBottomNavigation()
        
        // 加载应用信息
        loadAppInfo()
        
        // 设置点击事件
        setupClickListeners()
    }
    
    /**
     * 设置点击事件
     */
    private fun setupClickListeners() {
        // 点击版本信息卡片显示更新日志
        binding.cardVersionInfo.setOnClickListener {
            val dialog = com.example.itemmanagement.ui.dialog.UpdateLogDialog.newInstance(isFirstLaunch = false)
            dialog.show(childFragmentManager, "UpdateLogDialog")
        }
    }

    /**
     * 加载应用信息
     */
    private fun loadAppInfo() {
        try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                requireContext().packageManager.getPackageInfo(
                    requireContext().packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                requireContext().packageManager.getPackageInfo(
                    requireContext().packageName,
                    0
                )
            }

            // 设置版本信息
            binding.tvVersionName.text = packageInfo.versionName
            binding.tvVersionCode.text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                packageInfo.longVersionCode.toString()
            } else {
                @Suppress("DEPRECATION")
                packageInfo.versionCode.toString()
            }
            binding.tvPackageName.text = packageInfo.packageName

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        hideBottomNavigation()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        showBottomNavigation()
        _binding = null
    }

    /**
     * 隐藏底部导航栏
     */
    private fun hideBottomNavigation() {
        activity?.findViewById<View>(com.example.itemmanagement.R.id.nav_view)?.visibility = View.GONE
    }

    /**
     * 显示底部导航栏
     */
    private fun showBottomNavigation() {
        activity?.findViewById<View>(com.example.itemmanagement.R.id.nav_view)?.visibility = View.VISIBLE
    }
}

