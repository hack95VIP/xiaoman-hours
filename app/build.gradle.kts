import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// 签名信息不随源码分发。可选：在仓库根目录放 signing.properties（已被 .gitignore 忽略），或用环境变量 XM_SIGNING 指定路径，内容见 README。
// 没有它时只构建未签名的 release。
val signProps = Properties().apply {
    val f = file(System.getenv("XM_SIGNING") ?: "../signing.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.tong.workhours"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.tong.workhours"; minSdk = 24; targetSdk = 35
        versionCode = 24; versionName = "2.0.1"
    }
    androidResources { localeFilters += listOf("zh-rCN", "zh", "en") }
    signingConfigs { create("release") {
        if (signProps.isNotEmpty()) {
            storeFile = file(signProps.getProperty("storeFile")); storePassword = signProps.getProperty("storePassword")
            keyAlias = signProps.getProperty("keyAlias"); keyPassword = signProps.getProperty("keyPassword")
        }
    } }
    buildTypes { release {
        isMinifyEnabled = true; isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        if (signProps.isNotEmpty()) signingConfig = signingConfigs.getByName("release")
    } }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.foundation:foundation:1.11.4")
    implementation("androidx.compose.ui:ui:1.11.4")
    implementation("androidx.compose.ui:ui-graphics:1.11.4")
    implementation("androidx.compose.animation:animation:1.11.4")
    implementation("androidx.exifinterface:exifinterface:1.4.1")
    // AGSL 液态玻璃：Kyant0/AndroidLiquidGlass 的 backdrop 库（Apache-2.0）
    implementation("io.github.kyant0:backdrop:1.0.6")
    implementation("io.github.kyant0:shapes:1.2.0")
}
