package com.words.ui.screen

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
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.textureBlur
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Rename
import top.yukonga.miuix.kmp.icon.extended.SelectAll
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 学习模式底部胶囊导航栏（阅读/选义/拼写）。
 * 样式与主页 CapsuleNavigationBar 完全一致。
 */
@Composable
fun StudyModeNavigationBar(
    backdrop: Backdrop,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, "阅读", MiuixIcons.Notes),
        Triple(1, "选义", MiuixIcons.SelectAll),
        Triple(2, "拼写", MiuixIcons.Rename)
    )

    val isDark = when (MiuixTheme.colorSchemeMode) {
        ColorSchemeMode.Dark, ColorSchemeMode.MonetDark -> true
        ColorSchemeMode.Light, ColorSchemeMode.MonetLight -> false
        else -> isSystemInDarkTheme()
    }
    val fixedIconColor = if (isDark) Color.White else Color.Black
    val borderColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.1f)
    val capsuleBaseColor = if (isDark) Color(0xFF1C1C1E).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.65f)
    val pillColor = if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.07f)

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        val capsuleWidth = maxWidth * 0.55f
        val capsuleHeight = 60.dp
        val cornerRadius = capsuleHeight / 2
        val capsuleShape: Shape = RoundedCornerShape(cornerRadius)

        val frostedColors = BlurDefaults.blurColors(
            blendColors = listOf(BlendColorEntry(capsuleBaseColor))
        )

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
            val tabWidth = capsuleWidth / tabs.size
            val pillWidth = tabWidth - 6.dp

            val targetCenter = capsuleWidth * (selectedTab + 0.5f) / tabs.size
            val animatedCenter by animateDpAsState(
                targetValue = targetCenter,
                animationSpec = spring(
                    dampingRatio = 0.75f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "pill_center"
            )

            val rawLeft = animatedCenter - pillWidth / 2
            val rawRight = animatedCenter + pillWidth / 2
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
