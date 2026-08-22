package com.words.ui.theme

import androidx.compose.ui.graphics.vector.PathNode

/**
 * 轻量 SVG path `d` 解析器。
 *
 * 支持 MIUIX 图标路径用到的命令：M/L/H/V/Q/T/C/Z（绝对坐标，可带连续参数）。
 * 产出 Compose 的 [PathNode] 列表，供 VectorBuilder.addPath 使用。
 */
internal fun parseSvgPath(d: String): List<PathNode> {
    val nodes = mutableListOf<PathNode>()
    val tokens = tokenize(d)
    var i = 0
    var lastCmd = 'M'
    var cx = 0f
    var cy = 0f

    // Q 的上一控制点（用于 T）
    var lastQuadCx = 0f
    var lastQuadCy = 0f
    var hasQuad = false

    fun nextNum(): Float {
        if (i >= tokens.size) return 0f
        val t = tokens[i++]
        if (t.isEmpty()) return 0f
        return t.toFloatOrNull() ?: 0f
    }

    while (i < tokens.size) {
        val tok = tokens[i]
        val cmd: Char
        if (tok.isCommand()) {
            cmd = tok[0]
            i++
            lastCmd = cmd
        } else {
            cmd = lastCmd
        }

        when (cmd) {
            'M', 'm' -> {
                var x = nextNum()
                var y = nextNum()
                if (cmd == 'm') { x += cx; y += cy }
                nodes.add(PathNode.MoveTo(x, y))
                cx = x; cy = y
                hasQuad = false
                // 后续参数视为 L
                if (i < tokens.size && !tokens[i].isCommand()) lastCmd = if (cmd == 'm') 'l' else 'L'
            }
            'L', 'l' -> {
                var x = nextNum()
                var y = nextNum()
                if (cmd == 'l') { x += cx; y += cy }
                nodes.add(PathNode.LineTo(x, y))
                cx = x; cy = y
                hasQuad = false
            }
            'H', 'h' -> {
                val x = if (cmd == 'h') cx + nextNum() else nextNum()
                nodes.add(PathNode.LineTo(x, cy))
                cx = x
                hasQuad = false
            }
            'V', 'v' -> {
                val y = if (cmd == 'v') cy + nextNum() else nextNum()
                nodes.add(PathNode.LineTo(cx, y))
                cy = y
                hasQuad = false
            }
            'Q', 'q' -> {
                var x1 = nextNum()
                var y1 = nextNum()
                var x = nextNum()
                var y = nextNum()
                if (cmd == 'q') { x1 += cx; y1 += cy; x += cx; y += cy }
                nodes.add(PathNode.QuadTo(x1, y1, x, y))
                lastQuadCx = x1; lastQuadCy = y1
                hasQuad = true
                cx = x; cy = y
            }
            'T', 't' -> {
                val x1 = if (hasQuad) (2 * cx - lastQuadCx) else cx
                val y1 = if (hasQuad) (2 * cy - lastQuadCy) else cy
                var x = nextNum()
                var y = nextNum()
                if (cmd == 't') { x += cx; y += cy }
                nodes.add(PathNode.QuadTo(x1, y1, x, y))
                lastQuadCx = x1; lastQuadCy = y1
                hasQuad = true
                cx = x; cy = y
            }
            'C', 'c' -> {
                var x1 = nextNum(); var y1 = nextNum()
                var x2 = nextNum(); var y2 = nextNum()
                var x = nextNum(); var y = nextNum()
                if (cmd == 'c') { x1 += cx; y1 += cy; x2 += cx; y2 += cy; x += cx; y += cy }
                nodes.add(PathNode.CurveTo(x1, y1, x2, y2, x, y))
                cx = x; cy = y
                hasQuad = false
            }
            'Z', 'z' -> {
                nodes.add(PathNode.Close)
                hasQuad = false
            }
        }
    }
    return nodes
}

private fun String.isCommand(): Boolean = this[0] in "MmLlHhVvQqTtCcZz"

private fun tokenize(d: String): List<String> {
    val result = mutableListOf<String>()
    val sb = StringBuilder()
    var i = 0
    while (i < d.length) {
        val c = d[i]
        when {
            c.isDigit() || c == '.' || c == '-' || c == '+' -> {
                // 数字开头，或紧邻的正负号（"1-2" → 两个数字 1 与 -2）
                if (sb.isNotEmpty() && (c == '-' || c == '+') && sb.last().isDigit()) {
                    result.add(sb.toString())
                    sb.clear()
                }
                sb.append(c)
                i++
                while (i < d.length) {
                    val n = d[i]
                    if (n.isDigit() || n == '.' || n == '-' || n == '+' || n == 'e' || n == 'E') {
                        // "e-" / "e+" 保持为一个数字；数字后的 "-" 视为新数字开始
                        if ((n == '-' || n == '+') && sb.last().isDigit()) break
                        sb.append(n)
                        i++
                    } else break
                }
                result.add(sb.toString())
                sb.clear()
            }
            c.isLetter() || c == 'z' || c == 'Z' -> {
                result.add(c.toString())
                i++
            }
            else -> i++ // 逗号、空格、换行等分隔符
        }
    }
    return result
}
