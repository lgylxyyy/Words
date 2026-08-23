package com.words.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.words.ui.theme.SettingsFilled

/**
 * 底部悬浮胶囊导航栏（HyperOS 风格）。
 *
 * - 高斯模糊磨砂底座 + 细边框（亮色黑 / 暗色白）
 * - 药丸高亮，两侧时与胶囊边缘间隙 2dp
 * - 图标颜色固定：亮色纯黑 / 暗色纯白
 */
@Composable
fun CapsuleNavigationBar(
    backdrop: Backdrop,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, "首页", MiuixIcons.Home),
        Triple(1, "统计", MiuixIcons.Recent),
        Triple(2, "设置", SettingsFilled)
    )

    // 暗色检测：优先用应用主题模式，System 时回退系统设置
    val isDark = when (MiuixTheme.colorSchemeMode) {
        ColorSchemeMode.Dark, ColorSchemeMode.MonetDark -> true
        ColorSchemeMode.Light, ColorSchemeMode.MonetLight -> false
        else -> isSystemInDarkTheme()
    }
    val fixedIconColor = if (isDark) Color.White else Color.Black
    val borderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f)
    // 磨砂底色（与高斯模糊混合）
    val capsuleBaseColor = if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f)
    // 药丸颜色（不透明度）
    val pillColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.07f)

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val capsuleWidth = maxWidth * 0.55f
        val capsuleHeight = 60.dp
        val cornerRadius = capsuleHeight / 2
        val capsuleShape: Shape = RoundedCornerShape(cornerRadius)

        // 磨砂混合色
        val frostedColors = BlurDefaults.blurColors(
            blendColors = listOf(BlendColorEntry(capsuleBaseColor))
        )

        // === 磨砂底座（高斯模糊） ===
        Box(
            modifier = Modifier
                .width(capsuleWidth)
                .height(capsuleHeight)
                .background(capsuleBaseColor, capsuleShape)
                .textureBlur(
                    backdrop = backdrop,
                    shape = capsuleShape,
                    blurRadius = 40f,
                    colors = frostedColors
                )
                .border(0.5.dp, borderColor, capsuleShape)
        ) {
            // === 高亮药丸（弹性滑动，两侧间隙2dp） ===
            val tabWidth = capsuleWidth / tabs.size
            val pillWidth = tabWidth - 6.dp

            // 药丸中心目标位置（弹性过冲动画）
            val targetCenter = capsuleWidth * (selectedTab + 0.5f) / tabs.size
            val animatedCenter by animateDpAsState(
                targetValue = targetCenter,
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "pill_center"
            )

            // 药丸左右边缘（含过冲）
            val rawLeft = animatedCenter - pillWidth / 2
            val rawRight = animatedCenter + pillWidth / 2
            // 边缘夹紧：靠近胶囊边缘的一侧固定3dp，另一侧向运动方向压缩（撞墙）
            val pillLeft = rawLeft.coerceAtLeast(3.dp)
            val pillRight = rawRight.coerceAtMost(capsuleWidth - 3.dp)
            val actualWidth = (pillRight - pillLeft).coerceAtLeast(0.dp)

            Box(
                modifier = Modifier
                    .offset(x = pillLeft)
                    .width(actualWidth)
                    .fillMaxSize()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(pillColor)
            )

            // === Tab 内容 ===
            Row(
                modifier = Modifier.fillMaxSize(),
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
