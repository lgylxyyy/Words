# Words 混淆规则

# MIUIX / Compose 保留
-keep class top.yukonga.miuix.** { *; }

# Room 实体保留
-keep class com.words.data.local.entity.** { *; }

# POI 规则
-dontwarn org.apache.poi.**
-keep class org.apache.poi.** { *; }

# kotlinx
-keep class kotlinx.coroutines.** { *; }
