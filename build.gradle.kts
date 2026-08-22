// Words 应用 —— 根构建文件
// 版本管理：每次代码改动后必须更新 versionName（见 app/build.gradle.kts）
plugins {
    id("com.android.application") version "9.3.1" apply false
    id("org.jetbrains.kotlin.android") version "2.4.10" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.4.10" apply false
    id("com.google.devtools.ksp") version "2.3.10" apply false
}
