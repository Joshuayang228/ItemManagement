package com.example.itemmanagement.ui.photo

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.itemmanagement.R
import com.example.itemmanagement.databinding.ActivityFullscreenPhotoBinding
import com.example.itemmanagement.ui.detail.adapter.FullscreenPhotoAdapter
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.snackbar.Snackbar
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class FullscreenPhotoActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFullscreenPhotoBinding
    private lateinit var photoAdapter: FullscreenPhotoAdapter
    private var pendingSaveUri: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityFullscreenPhotoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val photoUris = intent.getStringArrayListExtra(EXTRA_PHOTO_URIS)
        val initialPosition = intent.getIntExtra(EXTRA_INITIAL_POSITION, 0)

        if (photoUris.isNullOrEmpty()) {
            finish()
            return
        }

        setupViewPager(photoUris, initialPosition)
        setupCloseButton()
    }

    private fun setupViewPager(photoUris: List<String>, initialPosition: Int) {
        photoAdapter = FullscreenPhotoAdapter(photoUris) { photoUri ->
            // 长按显示菜单
            showPhotoOptionsMenu(photoUri)
        }
        binding.fullscreenPhotoViewPager.adapter = photoAdapter

        val safePosition = initialPosition.coerceIn(0, photoUris.lastIndex)
        binding.fullscreenPhotoViewPager.setCurrentItem(safePosition, false)
        binding.photoCounterText.text = "${safePosition + 1}/${photoUris.size}"

        binding.fullscreenPhotoViewPager.registerOnPageChangeCallback(object :
            androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                binding.photoCounterText.text = "${position + 1}/${photoUris.size}"
            }
        })
    }
    
    private fun showPhotoOptionsMenu(photoUri: String) {
        val bottomSheet = BottomSheetDialog(this)
        val sheetView = layoutInflater.inflate(R.layout.bottom_sheet_photo_options, null)
        
        // 设置保存图片点击事件
        sheetView.findViewById<View>(R.id.save_photo_option)?.setOnClickListener {
            bottomSheet.dismiss()
            checkPermissionAndSave(photoUri)
        }
        
        // 设置取消点击事件
        sheetView.findViewById<View>(R.id.cancel_option)?.setOnClickListener {
            bottomSheet.dismiss()
        }
        
        bottomSheet.setContentView(sheetView)
        bottomSheet.show()
    }
    
    private fun checkPermissionAndSave(photoUri: String) {
        // 检查权限
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
                pendingSaveUri = photoUri
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE),
                    REQUEST_WRITE_STORAGE
                )
                return
            }
        }
        
        saveImageToGallery(photoUri)
    }
    
    private fun saveImageToGallery(photoUri: String) {
        Snackbar.make(binding.root, "正在保存图片...", Snackbar.LENGTH_SHORT).show()
        
        Glide.with(this)
            .asBitmap()
            .load(photoUri)
            .into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    try {
                        val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            saveImageQ(resource)
                        } else {
                            saveImageLegacy(resource)
                        }
                        
                        if (saved) {
                            Snackbar.make(binding.root, "✅ 图片已保存到相册", Snackbar.LENGTH_LONG).show()
                        } else {
                            Snackbar.make(binding.root, "❌ 保存失败", Snackbar.LENGTH_LONG).show()
                        }
                    } catch (e: Exception) {
                        Snackbar.make(binding.root, "❌ 保存失败: ${e.message}", Snackbar.LENGTH_LONG).show()
                    }
                }

                override fun onLoadCleared(placeholder: Drawable?) {
                    // 清理资源
                }
            })
    }
    
    private fun saveImageQ(bitmap: Bitmap): Boolean {
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val displayName = "IMG_$timestamp.jpg"
        
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/记万物")
        }
        
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        return uri?.let {
            contentResolver.openOutputStream(it)?.use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            }
            true
        } ?: false
    }
    
    private fun saveImageLegacy(bitmap: Bitmap): Boolean {
        val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val appDir = File(picturesDir, "记万物")
        if (!appDir.exists()) {
            appDir.mkdirs()
        }
        
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val fileName = "IMG_$timestamp.jpg"
        val file = File(appDir, fileName)
        
        return try {
            FileOutputStream(file).use { outputStream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, outputStream)
            }
            
            // 通知系统图库更新
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DATA, file.absolutePath)
            }
            contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            
            true
        } catch (e: Exception) {
            false
        }
    }
    
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_WRITE_STORAGE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                pendingSaveUri?.let { saveImageToGallery(it) }
                pendingSaveUri = null
            } else {
                Snackbar.make(binding.root, "需要存储权限才能保存图片", Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun setupCloseButton() {
        binding.closeButton.setOnClickListener {
            finish()
        }
    }

    companion object {
        private const val REQUEST_WRITE_STORAGE = 1001
        private const val EXTRA_PHOTO_URIS = "extra_photo_uris"
        private const val EXTRA_INITIAL_POSITION = "extra_initial_position"

        fun createIntent(
            context: Context,
            photoUris: List<String>,
            initialPosition: Int
        ): Intent {
            return Intent(context, FullscreenPhotoActivity::class.java).apply {
                putStringArrayListExtra(EXTRA_PHOTO_URIS, ArrayList(photoUris))
                putExtra(EXTRA_INITIAL_POSITION, initialPosition)
            }
        }
    }
}
