package com.words.ui.component

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 弹性拉伸滑动高亮块组件（v4.2 5.4，所有胶囊滑动场景统一复用）。
 *
 * 方向感知修复：移动方向的前沿用快弹簧（先动），反方向的后沿用慢弹簧（稍停跟随），
 * 确保向左/向右移动都是"先拉长、再收敛"的果冻效果。
 *
 * 参数规范（全应用统一，禁止各处自定义）：
 * - 前沿：DampingRatioNoBouncy（1.0）、StiffnessMedium（~400f）
 * - 后沿：DampingRatioMediumBouncy（0.65）、StiffnessVeryLow（~150f）
 * - 形状：两端始终半圆 RoundedCornerShape(percent = 50)
 */
@Composable
fun ElasticHighlight(
    targetOffset: Dp,          // 目标位置（前沿坐标）
    blockWidth: Dp,            // 静止时的固定宽度
    modifier: Modifier = Modifier
) {
    // 通过上一次目标位置判断移动方向
    var lastOffset by remember { mutableStateOf(targetOffset) }
    val movingRight = targetOffset >= lastOffset
    LaunchedEffect(targetOffset) { lastOffset = targetOffset }

    // 快弹簧：移动方向的前沿，先到达目标位置
    val fastEdge by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "fast_edge"
    )
    // 慢弹簧：后沿，稍作停留后跟随
    val slowEdge by animateDpAsState(
        targetValue = targetOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessVeryLow
        ),
        label = "slow_edge"
    )

    // 向右：右边缘（前沿）先到、左边缘（后沿）慢追；向左则相反
    val currentStart: Dp
    val currentEnd: Dp
    if (movingRight) {
        currentStart = slowEdge
        currentEnd = fastEdge + blockWidth
    } else {
        currentStart = fastEdge
        currentEnd = slowEdge + blockWidth
    }

    Box(
        modifier = modifier
            .offset(x = currentStart)
            .width((currentEnd - currentStart).coerceAtLeast(blockWidth))
            .fillMaxHeight()
            .padding(vertical = 4.dp, horizontal = 4.dp)
            .clip(RoundedCornerShape(percent = 50))
            .background(MiuixTheme.colorScheme.surface)
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(percent = 50),
                ambientColor = Color.Black.copy(alpha = 0.06f),
                spotColor = Color.Black.copy(alpha = 0.06f)
            )
    )
}
