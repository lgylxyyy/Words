package com.words.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.words.ui.theme.SettingsFilled

/**
 * 底部悬浮胶囊导航栏（HyperOS 风格）。
 *
 * 结构：阴影层 → 磨砂底座(边框) → 高亮药丸 → Tab内容
 */
@Composable
fun CapsuleNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, "首页", MiuixIcons.Home),
        Triple(1, "统计", MiuixIcons.Recent),
        Triple(2, "设置", SettingsFilled)
    )

    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val fixedIconColor = if (isDark) Color.White else Color.Black
    // 边框：亮色模式细黑线，暗色模式细白线（半透明，不突兀）
    val borderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f)
    // 底座背景：亮色浅灰，暗色深灰
    val capsuleBg = if (isDark) Color(0xFF2A2A2A) else Color(0xFFF0F0F0)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 20.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier.align(Alignment.Center)
        ) {
            val capsuleWidth = maxWidth * 0.55f
            val capsuleHeight = 60.dp
            val cornerRadius = capsuleHeight / 2
            val innerPadding = 6.dp

            // === 磨砂底座 + 阴影 + 白色细边 ===
            Box(
                modifier = Modifier
                    .width(capsuleWidth)
                    .height(capsuleHeight)
                    .shadow(8.dp, RoundedCornerShape(cornerRadius), ambientColor = Color.Black.copy(alpha = 0.15f), spotColor = Color.Black.copy(alpha = 0.1f))
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(capsuleBg)
                    .border(0.5.dp, borderColor, RoundedCornerShape(cornerRadius))
            ) {
                // === 高亮药丸（弹性滑动） ===
                val tabWidth = (capsuleWidth - innerPadding * 2) / tabs.size
                val highlightWidth = tabWidth - 4.dp

                // 高亮目标位置
                val targetOffset = innerPadding + tabWidth * selectedTab + 2.dp

                // 弹性动画：前沿快弹簧
                val fastEdge by animateDpAsState(
                    targetValue = targetOffset,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "fast"
                )
                // 弹性动画：后沿慢弹簧（微过冲）
                val slowEdge by animateDpAsState(
                    targetValue = targetOffset,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessVeryLow
                    ),
                    label = "slow"
                )

                // 药丸位置：正常范围取两者之间
                val pillStart = slowEdge
                val pillWidth = (fastEdge + highlightWidth - slowEdge).coerceAtLeast(highlightWidth)

                Box(
                    modifier = Modifier
                        .offset(x = pillStart)
                        .width(pillWidth)
                        .fillMaxSize()
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(if (isDark) Color.White.copy(alpha = 0.15f) else Color.White)
                )

                // === Tab 内容 ===
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = innerPadding),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { (id, label, icon) ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { onTabSelected(id) }
                                .weight(1f)
                                .height(56.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = fixedIconColor,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Normal,
                                color = fixedIconColor
                            )
                        }
                    }
                }
            }
        }
    }
}
