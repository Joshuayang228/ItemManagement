# Add project specific ProGuard rules here.
# Keep line numbers for crash stacktraces
-keepattributes SourceFile,LineNumberTable,*Annotation*,Signature,InnerClasses,EnclosingMethod

# ===== Data Models, Entities & Gson =====
-keep class com.example.itemmanagement.data.entity.** { *; }
-keep class com.example.itemmanagement.data.model.** { *; }
-keep class com.example.itemmanagement.data.relation.** { *; }
-keep class com.example.itemmanagement.data.view.** { *; }
-keep class com.example.itemmanagement.utils.OnlineUpdateChecker$OnlineUpdateInfo { *; }
-keep class com.google.gson.** { *; }
-keep class * extends com.google.gson.TypeAdapter
-keep class * extends com.google.gson.TypeAdapterFactory
-keep class * extends com.google.gson.JsonSerializer
-keep class * extends com.google.gson.JsonDeserializer

# ===== Room =====
-keep class * extends androidx.room.RoomDatabase
-dontwarn androidx.room.paging.**

# ===== AMap SDK (3DMap / Location / Search) =====
-dontwarn com.amap.api.**
-dontwarn com.autonavi.**
-keep class com.amap.api.** { *; }
-keep class com.autonavi.** { *; }
-keep class com.loc.** { *; }

# ===== SmartRefreshLayout =====
-dontwarn com.scwang.smart.**
-keep class com.scwang.smart.** { *; }

# ===== AAChartCore =====
-dontwarn com.github.aachartmodel.**
-keep class com.github.aachartmodel.** { *; }

# ===== PhotoView =====
-dontwarn com.github.chrisbanes.photoview.**
-keep class com.github.chrisbanes.photoview.** { *; }

# ===== Glide =====
-keep public class * implements com.bumptech.glide.module.GlideModule
-keep class * extends com.bumptech.glide.module.AppGlideModule {
    <init>(...);
}
