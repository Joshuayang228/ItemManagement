package com.example.itemmanagement.ui.detail.adapter

import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.example.itemmanagement.R
import com.github.chrisbanes.photoview.PhotoView

/**
 * 全屏照片适配器，支持滑动、缩放、平移、长按保存
 */
class FullscreenPhotoAdapter(
    private val photoUris: List<String>,
    private val onLongClickListener: ((String) -> Unit)? = null
) : RecyclerView.Adapter<FullscreenPhotoAdapter.FullscreenPhotoViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FullscreenPhotoViewHolder {
        android.util.Log.d("FullscreenPhotoAdapter", "🖼️ 创建PhotoView")
        android.util.Log.d("FullscreenPhotoAdapter", "📐 Parent尺寸: width=${parent.width}, height=${parent.height}")
        val photoView = PhotoView(parent.context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            // 设置 PhotoView 的缩放类型为居中
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            android.util.Log.d("FullscreenPhotoAdapter", "📐 PhotoView创建后LayoutParams: width=${layoutParams.width}, height=${layoutParams.height}")
            android.util.Log.d("FullscreenPhotoAdapter", "📐 PhotoView创建后ScaleType: $scaleType")
            // PhotoView 会自动处理缩放和平移
            // 双击放大、捏合缩放、拖动平移
        }
        return FullscreenPhotoViewHolder(photoView)
    }

    override fun onBindViewHolder(holder: FullscreenPhotoViewHolder, position: Int) {
        holder.bind(photoUris[position])
    }

    override fun getItemCount(): Int = photoUris.size

    inner class FullscreenPhotoViewHolder(private val photoView: PhotoView) : RecyclerView.ViewHolder(photoView) {
        fun bind(photoUri: String) {
            android.util.Log.d("FullscreenPhotoAdapter", "━━━━━ 开始绑定图片 ━━━━━")
            android.util.Log.d("FullscreenPhotoAdapter", "🔄 图片URI: '$photoUri'")
            android.util.Log.d("FullscreenPhotoAdapter", "📐 绑定前PhotoView实际尺寸: width=${photoView.width}, height=${photoView.height}")
            android.util.Log.d("FullscreenPhotoAdapter", "📐 绑定前LayoutParams: width=${photoView.layoutParams?.width}, height=${photoView.layoutParams?.height}")
            android.util.Log.d("FullscreenPhotoAdapter", "📐 绑定前ScaleType: ${photoView.scaleType}")
            
            // 强制加载原始尺寸的图片，不进行采样或缩放
            Glide.with(photoView.context)
                .load(photoUri)
                .override(com.bumptech.glide.request.target.Target.SIZE_ORIGINAL, com.bumptech.glide.request.target.Target.SIZE_ORIGINAL)
                .placeholder(R.drawable.ic_image_placeholder)
                .error(R.drawable.ic_image_error)
                .listener(object : com.bumptech.glide.request.RequestListener<android.graphics.drawable.Drawable> {
                    override fun onLoadFailed(
                        e: com.bumptech.glide.load.engine.GlideException?,
                        model: Any?,
                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>,
                        isFirstResource: Boolean
                    ): Boolean {
                        android.util.Log.e("FullscreenPhotoAdapter", "❌ Glide加载失败: ${e?.message}")
                        e?.logRootCauses("FullscreenPhotoAdapter")
                        return false
                    }

                    override fun onResourceReady(
                        resource: android.graphics.drawable.Drawable,
                        model: Any,
                        target: com.bumptech.glide.request.target.Target<android.graphics.drawable.Drawable>?,
                        dataSource: com.bumptech.glide.load.DataSource,
                        isFirstResource: Boolean
                    ): Boolean {
                        android.util.Log.d("FullscreenPhotoAdapter", "✅ Glide加载成功!")
                        android.util.Log.d("FullscreenPhotoAdapter", "📐 原始图片尺寸: width=${resource.intrinsicWidth}, height=${resource.intrinsicHeight}")
                        android.util.Log.d("FullscreenPhotoAdapter", "📐 加载后PhotoView实际尺寸: width=${photoView.width}, height=${photoView.height}")
                        android.util.Log.d("FullscreenPhotoAdapter", "📐 加载后LayoutParams: width=${photoView.layoutParams?.width}, height=${photoView.layoutParams?.height}")
                        android.util.Log.d("FullscreenPhotoAdapter", "📐 加载后ScaleType: ${photoView.scaleType}")
                        android.util.Log.d("FullscreenPhotoAdapter", "📐 加载后ImageMatrix: ${photoView.imageMatrix}")
                        return false
                    }
                })
                .into(photoView)
            
            // 设置长按监听器
            photoView.setOnLongClickListener {
                onLongClickListener?.invoke(photoUri)
                true
            }
        }
    }
}
