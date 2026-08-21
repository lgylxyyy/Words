package com.words.ui.icon

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.SolidColor
import androidx.compose.ui.graphics.vector.Vector
import androidx.compose.ui.graphics.vector.VectorBuilder
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import top.yukonga.miuix.kmp.icon.extended.Settings

/**
 * 自定义空心 Home 图标 —— 线条风格，与其他 MIUIX 图标保持一致
 * 线条粗细 stroke = 1.5f，与 Notes / SelectAll / Settings 同粗细
 */
val HomeOutline: ImageVector by lazy {
    VectorBuilder(
        name = "HomeOutline",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // 屋顶三角形（从顶部到底部左右两侧）
        addPath(
            pathData = listOf(
                PathNode.MoveTo(12f, 2.5f),   // 屋顶尖
                PathNode.LineTo(3.5f, 9.5f),   // 左屋顶
                PathNode.MoveTo(12f, 2.5f),    // 屋顶尖
                PathNode.LineTo(20.5f, 9.5f),  // 右屋顶
            ),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
        // 房体矩形（墙壁）
        addPath(
            pathData = listOf(
                PathNode.MoveTo(5f, 10f),
                PathNode.LineTo(5f, 19.5f),
                PathNode.LineTo(19f, 19.5f),
                PathNode.LineTo(19f, 10f),
            ),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
        // 门
        addPath(
            pathData = listOf(
                PathNode.MoveTo(9.5f, 19.5f),
                PathNode.LineTo(9.5f, 14f),
                PathNode.LineTo(14.5f, 14f),
                PathNode.LineTo(14.5f, 19.5f),
            ),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.5f,
            strokeLineCap = androidx.compose.ui.graphics.StrokeCap.Round,
            strokeLineJoin = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
    }.build()
}

/**
 * 图标对比预览 —— 看看 HomeOutline 与其他 MIUIX 图标是否风格统一
 */
@Preview(showBackground = true, widthDp = 400, heightDp = 600)
@Composable
fun IconComparisonPreview() {
    Column(
        modifier = Modifier
            .padding(24.dp)
            .background(Color(0xFFF5F5F5)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "图标风格对比",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF1D1D1F)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 第一行：底部导航栏三个图标
        Text(
            text = "底部导航栏",
            fontSize = 14.sp,
            color = Color(0xFF86868B),
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(20.dp)
                .width(300.dp)
        ) {
            IconItem(icon = MiuixIcons.Play, label = "开始")
            IconItem(icon = MiuixIcons.SelectAll, label = "统计")
            IconItem(icon = MiuixIcons.Settings, label = "设置")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 第二行：功能图标
        Text(
            text = "功能图标",
            fontSize = 14.sp,
            color = Color(0xFF86868B),
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(20.dp)
                .width(300.dp)
        ) {
            IconItem(icon = MiuixIcons.Notes, label = "学习")
            IconItem(icon = MiuixIcons.Refresh, label = "复习")
            IconItem(icon = MiuixIcons.Search, label = "搜索")
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 第三行：收藏图标
        Text(
            text = "收藏图标",
            fontSize = 14.sp,
            color = Color(0xFF86868B),
            modifier = Modifier.align(Alignment.Start)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            modifier = Modifier
                .background(Color.White, RoundedCornerShape(16.dp))
                .padding(20.dp)
                .width(300.dp)
        ) {
            IconItem(icon = MiuixIcons.Favorites, label = "空心")
            IconItem(icon = MiuixIcons.FavoritesFill, label = "实心")
            Spacer(modifier = Modifier.width(60.dp)) // 占位
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 说明
        Text(
            text = "✅ 底部导航：Play(开始) / SelectAll(统计) / Settings(设置)",
            fontSize = 13.sp,
            color = Color(0xFF34C759)
        )
        Text(
            text = "✅ 全部使用 MIUIX 图标库，风格统一",
            fontSize = 13.sp,
            color = Color(0xFF34C759)
        )
    }
}

@Composable
private fun IconItem(
    icon: ImageVector,
    label: String,
    isCustom: Boolean = false
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .background(
                    if (isCustom) Color(0xFFE8F5E9) else Color.Transparent,
                    RoundedCornerShape(12.dp)
                )
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(24.dp),
                tint = Color(0xFF1D1D1F)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color(0xFF86868B)
        )
    }
}
