package com.words.ui.component

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
 * - 窄胶囊居中，宽度55%，左右等距
 * - 图标颜色固定：onSurface（亮黑/暗白），选中不变色
 * - 药丸高亮弹性滑动（ElasticHighlight）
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

    // 纯黑（亮色模式）/ 纯白（暗色模式）
    val isDark = MiuixTheme.colorScheme.surface.luminance() < 0.5f
    val fixedIconColor = if (isDark) Color.White else Color.Black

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

            Box(
                modifier = Modifier
                    .width(capsuleWidth)
                    .height(capsuleHeight)
                    .clip(RoundedCornerShape(cornerRadius))
                    .background(MiuixTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
            ) {
                // ElasticHighlight 弹性滑动药丸
                val tabWidth = (capsuleWidth - innerPadding * 2) / tabs.size
                val highlightWidth = tabWidth - 4.dp
                val targetOffset = innerPadding + tabWidth * selectedTab + 2.dp

                ElasticHighlight(
                    targetOffset = targetOffset,
                    blockWidth = highlightWidth,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                // Tab 内容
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
