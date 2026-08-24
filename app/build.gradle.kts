import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.words"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.words"
        // minSdk 33：miuix-blur 毛玻璃需要（完整功能，不降级）
        minSdk = 33
        targetSdk = 37
        // 版本管理规则：每次代码改动后必须更新 versionName（major.minor.patch）
        versionCode = 17
        versionName = "1.8.3"
        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // POI 需要 desugaring 支持 java.time 等
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // POI 的 META-INF 重复文件排除
    packaging {
        resources {
            excludes += setOf(
                "META-INF/DEPENDENCIES",
                "META-INF/LICENSE",
                "META-INF/LICENSE.txt",
                "META-INF/license.txt",
                "META-INF/NOTICE",
                "META-INF/NOTICE.txt",
                "META-INF/notice.txt",
                "META-INF/ASL2.0",
                "META-INF/*.kotlin_module",
                "META-INF/versions/9/previous-compilation-data.bin"
            )
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // ===== MIUIX（Android 变体，-android 后缀）=====
    implementation("top.yukonga.miuix.kmp:miuix-ui-android:0.9.4-rc01")
    implementation("top.yukonga.miuix.kmp:miuix-preference-android:0.9.4-rc01")
    implementation("top.yukonga.miuix.kmp:miuix-icons-android:0.9.4-rc01")
    implementation("top.yukonga.miuix.kmp:miuix-squircle-android:0.9.4-rc01")
    // miuix-blur 毛玻璃（minSdk 33，完整功能不降级）
    implementation("top.yukonga.miuix.kmp:miuix-blur-android:0.9.4-rc01")

    // ===== Compose（BOM 与 MIUIX 对齐到 1.12）=====
    implementation(platform("androidx.compose:compose-bom:2026.08.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ===== Navigation =====
    implementation("androidx.navigation:navigation-compose:2.8.0")

    // ===== Room（KSP2：K2 分析 API，无需处理 metadata 版本）=====
    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")

    // ===== Coroutines =====
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")

    // ===== Apache POI（Excel 解析）=====
    // poi-ooxml 提供 XSSFWorkbookFactory（解析 .xlsx），内置 poi-ooxml-lite schema
    implementation("org.apache.poi:poi:5.2.5")
    implementation("org.apache.poi:poi-ooxml:5.2.5")
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.0.4")

    // ===== Activity / Lifecycle =====
    implementation("androidx.activity:activity-compose:1.9.0")
    // MIUIX 传递依赖，显式声明以在代码中直接使用（MainActivity 挂 NavigationEventDispatcher）
    implementation("androidx.navigationevent:navigationevent:1.1.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.0")

    // ===== 其他 =====
    implementation("androidx.core:core-ktx:1.13.1")

    // ===== ExoPlayer（发音音频播放）=====
    implementation("androidx.media3:media3-exoplayer:1.5.1")
}
