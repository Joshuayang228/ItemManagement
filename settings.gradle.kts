// 根项目设置，用于管理插件和依赖解析

// 插件管理：定义从何处获取 Gradle 插件（官方源优先，阿里云作为兜底）
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
    }
}

// 依赖解析管理：定义如何解析项目依赖
dependencyResolutionManagement {
    // 强制项目仅使用在 settings.gradle.kts 中定义的仓库
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://www.jitpack.io") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }
    }
}

// 项目根名称
rootProject.name = "ItemManagement"

// 包含的子模块
include(":app") 

// 本地AAChartCore-Kotlin模块
include(":charts")
project(":charts").projectDir = file("libs/AAChartCore-Kotlin-7.4.0/charts") 