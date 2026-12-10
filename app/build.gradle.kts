import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    // id("kotlin-kapt")  // 暂时禁用KAPT
    alias(libs.plugins.navigation.safeargs)
    id("kotlin-parcelize")
    id("com.google.devtools.ksp")  // 重新启用KSP
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun getSecretProperty(key: String, defaultValue: String = ""): String {
    return localProps.getProperty(key)
        ?: System.getenv(key)
        ?: defaultValue
}

android {
    namespace = "com.example.itemmanagement"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.jiwanwu.app"
        minSdk = 24
        targetSdk = 34
        versionCode = 3
        versionName = "1.0.2"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        
        // 添加Room模式导出目录
        ksp {
            arg("room.schemaLocation", "$projectDir/schemas")
        }
        
        // 高德地图 API Key 从 local.properties 或环境变量读取
        manifestPlaceholders["AMAP_KEY"] = getSecretProperty("AMAP_KEY_DEBUG")
    }

    val releaseStorePath = getSecretProperty("RELEASE_STORE_FILE", "keystore/release-key.jks")
    val releaseStorePassword = getSecretProperty("RELEASE_STORE_PASSWORD")
    val releaseKeyAlias = getSecretProperty("RELEASE_KEY_ALIAS")
    val releaseKeyPassword = getSecretProperty("RELEASE_KEY_PASSWORD")
    val hasReleaseSigning = releaseStorePassword.isNotBlank() &&
        releaseKeyAlias.isNotBlank() &&
        releaseKeyPassword.isNotBlank() &&
        rootProject.file(releaseStorePath).exists()

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStorePath)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        debug {
            // Debug 版本使用调试 Key（从 local.properties / 环境变量读取）
            manifestPlaceholders["AMAP_KEY"] = getSecretProperty("AMAP_KEY_DEBUG")
        }
        
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseSigning) {
                signingConfig = signingConfigs.getByName("release")
            }
            
            // Release 版本使用发布 Key（从 local.properties / 环境变量读取）
            manifestPlaceholders["AMAP_KEY"] = getSecretProperty(
                "AMAP_KEY_RELEASE",
                getSecretProperty("AMAP_KEY_DEBUG")
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
        freeCompilerArgs = listOf("-Xjvm-default=all")
    }
    
    // kapt {
    //     correctErrorTypes = true
    //     useBuildCache = true
    // }
    buildFeatures {
        viewBinding = true
        dataBinding = true
        buildConfig = true
    }
    
    androidResources {
        additionalParameters += listOf("--warn-manifest-validation")
    }
    
    lint {
        // 添加lint配置
        abortOnError = false
        checkReleaseBuilds = false
        baseline = file("lint-baseline.xml")
    }
}

dependencies {
    // AndroidX核心库
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)
    implementation("androidx.swiperefreshlayout:swiperefreshlayout:1.1.0")

    // Lifecycle组件
    implementation(libs.lifecycle.viewmodel)
    implementation(libs.lifecycle.livedata)
    implementation(libs.lifecycle.runtime)

    // Navigation组件
    implementation(libs.navigation.fragment)
    implementation(libs.navigation.ui)

    // Room数据库
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)  // 重新启用KSP用于Room

    // WorkManager 后台提醒调度
    implementation("androidx.work:work-runtime-ktx:2.9.0")

    // Glide图片加载
    implementation(libs.glide)
    ksp(libs.glide.compiler)  // 使用KSP用于Glide

    // Gson for JSON serialization
    implementation("com.google.code.gson:gson:2.10.1")
    
    // SmartRefreshLayout 3.0.0-alpha - AndroidX完美支持版本 🌟
    implementation("io.github.scwang90:refresh-layout-kernel:3.0.0-alpha")      // 核心必须依赖
    implementation("io.github.scwang90:refresh-header-material:3.0.0-alpha")     // Material Design头部
    implementation("io.github.scwang90:refresh-header-classics:3.0.0-alpha")     // 经典头部（备选）
    implementation("io.github.scwang90:refresh-header-radar:3.0.0-alpha")        // 雷达头部（炫酷）
    implementation("io.github.scwang90:refresh-footer-classics:3.0.0-alpha")     // 经典底部加载
    
    // Testing
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso)

    // Google Flexbox
    implementation("com.google.android.flexbox:flexbox:3.0.0")
    
    // PhotoView for zoomable images
    implementation("com.github.chrisbanes:PhotoView:2.3.0")
    
    // 高德3D地图SDK - 指定版本 9.7.0（与搜索SDK版本匹配）
    implementation("com.amap.api:3dmap:9.7.0")
    // 高德地图搜索服务SDK - 指定版本 9.7.0
    implementation("com.amap.api:search:9.7.0")
    
    // AAInfographics (AAChartCore-Kotlin) for charts - 本地依赖
    implementation(project(":charts"))
} 