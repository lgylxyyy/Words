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
 * 数据来自 miuix-svgs/SettingsFilled.svg，原始路径坐标（Y 轴朝下），
 * 通过 group(scaleY = -1, translationY = 1239.6) 翻转与官方 MIUIX 图标保持一致。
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
                pathData = settingsFilledPathNodes(),
                fill = SolidColor(Color.Black),
                // SVG 原始 fill-rule="evenodd"：内圆与外六边形之间填充
                pathFillType = PathFillType.EvenOdd
            )
        }
    }.build()
}

/**
 * SettingsFilled 的路径数据（fill-rule="evenodd"，4 个子路径合并为单个 path）。
 * 数据源：miuix-svgs/SettingsFilled.svg，用 parseSvgPath 转为 PathNode 列表。
 */
private fun settingsFilledPathNodes(): List<PathNode> {
    val d = "M643.8 108.3 Q653.8 110.3 666.8 116.3 Q679.8 122.3 694.8 131.3 L712.8 141.3 L993.8 299.3 " +
        "Q1023.8 316.3 1037.3 324.8 Q1050.8 333.3 1059.8 343.3 Q1077.8 362.3 1084.8 386.3 Q1088.8 398.3 1089.8 418.3 " +
        "Q1090.8 438.3 1090.8 465.3 V774.3 Q1090.8 801.3 1089.8 820.8 Q1088.8 840.3 1084.8 852.3 Q1077.8 875.3 1059.8 896.3 " +
        "Q1051.8 905.3 1038.3 913.8 Q1024.8 922.3 1005.8 932.3 L993.8 939.3 L712.8 1098.3 Q690.8 1111.3 673.3 1119.8 " +
        "Q655.8 1128.3 643.8 1130.3 Q619.8 1136.3 595.8 1130.3 Q583.8 1128.3 566.3 1119.8 Q548.8 1111.3 526.8 1098.3 " +
        "L245.8 939.3 Q238.8 935.3 230.8 931.3 Q213.8 921.3 200.3 912.8 Q186.8 904.3 179.8 896.3 Q161.8 875.3 154.8 852.3 " +
        "Q150.8 840.3 149.8 820.8 Q148.8 801.3 148.8 774.3 V465.3 Q148.8 438.3 149.8 418.3 Q150.8 398.3 154.8 386.3 " +
        "Q161.8 362.3 179.8 343.3 Q187.8 334.3 201.8 325.3 Q215.8 316.3 234.8 305.3 L245.8 299.3 L526.8 141.3 " +
        "L544.8 131.3 Q559.8 122.3 572.8 116.3 Q585.8 110.3 595.8 108.3 Q619.8 103.3 643.8 108.3 Z " +
        "M234.8 438.3 V807.3 Q234.8 821.3 241.3 831.8 Q247.8 842.3 262.8 851.3 L587.8 1034.3 Q606.8 1045.3 618.3 1045.8 " +
        "Q629.8 1046.3 646.8 1037.3 L966.8 857.3 Q991.8 843.3 998.8 831.3 Q1005.8 819.3 1005.8 790.3 V441.3 " +
        "Q1005.8 422.3 1000.8 410.8 Q995.8 399.3 981.8 391.3 L651.8 204.3 Q632.8 193.3 620.3 193.3 Q607.8 193.3 587.8 204.3 " +
        "L265.8 386.3 Q247.8 396.3 241.3 406.8 Q234.8 417.3 234.8 438.3 Z " +
        "M819.8 619.3 Q819.8 674.3 792.8 719.8 Q765.8 765.3 720.3 792.3 Q674.8 819.3 619.8 819.3 Q565.8 819.3 519.8 792.3 " +
        "Q473.8 765.3 446.8 719.8 Q419.8 674.3 419.8 619.3 Q419.8 565.3 446.8 519.3 Q473.8 473.3 519.8 446.3 " +
        "Q565.8 419.3 619.8 419.3 Q674.8 419.3 720.3 446.3 Q765.8 473.3 792.8 519.3 Q819.8 565.3 819.8 619.3 Z " +
        "M507.8 619.3 Q507.8 666.3 540.8 698.8 Q573.8 731.3 619.8 731.3 Q666.8 731.3 699.3 698.8 Q731.8 666.3 731.8 619.3 " +
        "Q731.8 573.3 699.3 540.3 Q666.8 507.3 619.8 507.3 Q573.8 507.3 540.8 540.3 Q507.8 573.3 507.8 619.3 Z"
    return parseSvgPath(d)
}
