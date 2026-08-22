package com.words.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp

/**
 * 自定义 MIUIX 图标：SettingsFilled（设置，内圆与外部六边形之间填充）
 *
 * 实现方式：外六边形（顺时针）+ 内圆（逆时针）两个子路径，
 * 用 NonZero 填充规则——同向累加、反向相消，外六边形填充、内圆挖空。
 * 数据来自 miuix-svgs/SettingsFilled.svg（与官方 MiuixIcons.Settings 同坐标）。
 */
val SettingsFilled: ImageVector by lazy {
    ImageVector.Builder(
        name = "SettingsFilled",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 1239.6f,
        viewportHeight = 1239.6f
    ).apply {
        group(scaleY = -1f, translationY = 1239.6f) {
            addPath(
                pathData = buildSettingsFilledPath(),
                fill = SolidColor(Color.Black),
                // NonZero：外六边形顺时针(+) + 内圆逆时针(-) → 中间填充、内圆挖空
                pathFillType = PathFillType.NonZero
            )
        }
    }.build()
}

/**
 * SettingsFilled 路径：外六边形（顺时针）+ 内圆（逆时针）。
 * 坐标与官方 MiuixIcons.Settings 一致。
 */
private fun buildSettingsFilledPath(): List<PathNode> {
    return listOf(
        // ===== 外六边形（顺时针）=====
        PathNode.MoveTo(643.8f, 108.3f),
        PathNode.QuadTo(653.8f, 110.3f, 666.8f, 116.3f),
        PathNode.QuadTo(679.8f, 122.3f, 694.8f, 131.3f),
        PathNode.LineTo(712.8f, 141.3f),
        PathNode.LineTo(993.8f, 299.3f),
        PathNode.QuadTo(1023.8f, 316.3f, 1037.3f, 324.8f),
        PathNode.QuadTo(1050.8f, 333.3f, 1059.8f, 343.3f),
        PathNode.QuadTo(1077.8f, 362.3f, 1084.8f, 386.3f),
        PathNode.QuadTo(1088.8f, 398.3f, 1089.8f, 418.3f),
        PathNode.QuadTo(1090.8f, 438.3f, 1090.8f, 465.3f),
        PathNode.VerticalTo(774.3f),
        PathNode.QuadTo(1090.8f, 801.3f, 1089.8f, 820.8f),
        PathNode.QuadTo(1088.8f, 840.3f, 1084.8f, 852.3f),
        PathNode.QuadTo(1077.8f, 875.3f, 1059.8f, 896.3f),
        PathNode.QuadTo(1051.8f, 905.3f, 1038.3f, 913.8f),
        PathNode.QuadTo(1024.8f, 922.3f, 1005.8f, 932.3f),
        PathNode.LineTo(993.8f, 939.3f),
        PathNode.LineTo(712.8f, 1098.3f),
        PathNode.QuadTo(690.8f, 1111.3f, 673.3f, 1119.8f),
        PathNode.QuadTo(655.8f, 1128.3f, 643.8f, 1130.3f),
        PathNode.QuadTo(619.8f, 1136.3f, 595.8f, 1130.3f),
        PathNode.QuadTo(583.8f, 1128.3f, 566.3f, 1119.8f),
        PathNode.QuadTo(548.8f, 1111.3f, 526.8f, 1098.3f),
        PathNode.LineTo(245.8f, 939.3f),
        PathNode.QuadTo(238.8f, 935.3f, 230.8f, 931.3f),
        PathNode.QuadTo(213.8f, 921.3f, 200.3f, 912.8f),
        PathNode.QuadTo(186.8f, 904.3f, 179.8f, 896.3f),
        PathNode.QuadTo(161.8f, 875.3f, 154.8f, 852.3f),
        PathNode.QuadTo(150.8f, 840.3f, 149.8f, 820.8f),
        PathNode.QuadTo(148.8f, 801.3f, 148.8f, 774.3f),
        PathNode.VerticalTo(465.3f),
        PathNode.QuadTo(148.8f, 438.3f, 149.8f, 418.3f),
        PathNode.QuadTo(150.8f, 398.3f, 154.8f, 386.3f),
        PathNode.QuadTo(161.8f, 362.3f, 179.8f, 343.3f),
        PathNode.QuadTo(187.8f, 334.3f, 201.8f, 325.3f),
        PathNode.QuadTo(215.8f, 316.3f, 234.8f, 305.3f),
        PathNode.LineTo(245.8f, 299.3f),
        PathNode.LineTo(526.8f, 141.3f),
        PathNode.LineTo(544.8f, 131.3f),
        PathNode.QuadTo(559.8f, 122.3f, 572.8f, 116.3f),
        PathNode.QuadTo(585.8f, 110.3f, 595.8f, 108.3f),
        PathNode.QuadTo(619.8f, 103.3f, 643.8f, 108.3f),
        PathNode.Close,

        // ===== 内圆（逆时针，挖空）=====
        PathNode.MoveTo(507.8f, 619.3f),
        PathNode.QuadTo(507.8f, 573.3f, 540.8f, 540.3f),
        PathNode.QuadTo(573.8f, 507.3f, 619.8f, 507.3f),
        PathNode.QuadTo(666.8f, 507.3f, 699.3f, 540.3f),
        PathNode.QuadTo(731.8f, 573.3f, 731.8f, 619.3f),
        PathNode.QuadTo(731.8f, 666.3f, 699.3f, 698.8f),
        PathNode.QuadTo(666.8f, 731.3f, 619.8f, 731.3f),
        PathNode.QuadTo(573.8f, 731.3f, 540.8f, 698.8f),
        PathNode.QuadTo(507.8f, 666.3f, 507.8f, 619.3f),
        PathNode.Close
    )
}
