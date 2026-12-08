package com.digivice.retro.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope

/** 5x7 點陣字型。只包含本 App 會用到的字元。 */
object PixelFont {
    const val GLYPH_W = 5
    const val GLYPH_H = 7
    private const val ADVANCE = GLYPH_W + 1

    private val glyphs: Map<Char, List<String>> = mapOf(
        '0' to listOf("01110", "10001", "10011", "10101", "11001", "10001", "01110"),
        '1' to listOf("00100", "01100", "00100", "00100", "00100", "00100", "01110"),
        '2' to listOf("01110", "10001", "00001", "00010", "00100", "01000", "11111"),
        '3' to listOf("11111", "00010", "00100", "00010", "00001", "10001", "01110"),
        '4' to listOf("00010", "00110", "01010", "10010", "11111", "00010", "00010"),
        '5' to listOf("11111", "10000", "11110", "00001", "00001", "10001", "01110"),
        '6' to listOf("00110", "01000", "10000", "11110", "10001", "10001", "01110"),
        '7' to listOf("11111", "00001", "00010", "00100", "01000", "01000", "01000"),
        '8' to listOf("01110", "10001", "10001", "01110", "10001", "10001", "01110"),
        '9' to listOf("01110", "10001", "10001", "01111", "00001", "00010", "01100"),
        'A' to listOf("01110", "10001", "10001", "11111", "10001", "10001", "10001"),
        'B' to listOf("11110", "10001", "10001", "11110", "10001", "10001", "11110"),
        'C' to listOf("01110", "10001", "10000", "10000", "10000", "10001", "01110"),
        'D' to listOf("11110", "10001", "10001", "10001", "10001", "10001", "11110"),
        'E' to listOf("11111", "10000", "10000", "11110", "10000", "10000", "11111"),
        'F' to listOf("11111", "10000", "10000", "11110", "10000", "10000", "10000"),
        'G' to listOf("01110", "10001", "10000", "10111", "10001", "10001", "01111"),
        'H' to listOf("10001", "10001", "10001", "11111", "10001", "10001", "10001"),
        'I' to listOf("11111", "00100", "00100", "00100", "00100", "00100", "11111"),
        'K' to listOf("10001", "10010", "10100", "11000", "10100", "10010", "10001"),
        'L' to listOf("10000", "10000", "10000", "10000", "10000", "10000", "11111"),
        'M' to listOf("10001", "11011", "10101", "10101", "10001", "10001", "10001"),
        'N' to listOf("10001", "11001", "10101", "10011", "10001", "10001", "10001"),
        'O' to listOf("01110", "10001", "10001", "10001", "10001", "10001", "01110"),
        'P' to listOf("11110", "10001", "10001", "11110", "10000", "10000", "10000"),
        'R' to listOf("11110", "10001", "10001", "11110", "10100", "10010", "10001"),
        'S' to listOf("01111", "10000", "10000", "01110", "00001", "00001", "11110"),
        'T' to listOf("11111", "00100", "00100", "00100", "00100", "00100", "00100"),
        'U' to listOf("10001", "10001", "10001", "10001", "10001", "10001", "01110"),
        'V' to listOf("10001", "10001", "10001", "10001", "10001", "01010", "00100"),
        'W' to listOf("10001", "10001", "10001", "10101", "10101", "11011", "10001"),
        'Y' to listOf("10001", "10001", "01010", "00100", "00100", "00100", "00100"),
        ' ' to listOf("00000", "00000", "00000", "00000", "00000", "00000", "00000"),
        '-' to listOf("00000", "00000", "00000", "11111", "00000", "00000", "00000"),
        ':' to listOf("00000", "00100", "00100", "00000", "00100", "00100", "00000"),
        '.' to listOf("00000", "00000", "00000", "00000", "00000", "00100", "00100"),
    )

    fun width(text: String): Int = text.length * ADVANCE - 1

    fun fitScale(text: String, maxWidth: Float, maxHeight: Float): Float {
        if (text.isEmpty()) return 1f
        val w = width(text).toFloat()
        return minOf(maxWidth / w, maxHeight / GLYPH_H).coerceAtLeast(1f)
    }

    fun glyphFor(ch: Char): List<String> = glyphs[ch] ?: glyphs[' ']!!
}

fun DrawScope.drawPixelText(
    text: String,
    x: Float,
    y: Float,
    scale: Float,
    color: Color,
) {
    var cursor = x
    text.uppercase().forEach { ch ->
        val glyph = PixelFont.glyphFor(ch)
        glyph.forEachIndexed { gy, row ->
            row.forEachIndexed { gx, c ->
                if (c == '1') {
                    drawRect(
                        color = color,
                        topLeft = Offset(cursor + gx * scale, y + gy * scale),
                        size = Size(scale, scale),
                    )
                }
            }
        }
        cursor += (PixelFont.GLYPH_W + 1) * scale
    }
}

fun DrawScope.drawPixelTextCentered(
    text: String,
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color,
) {
    val scale = PixelFont.fitScale(text, width, height)
    val textW = PixelFont.width(text) * scale
    val textH = PixelFont.GLYPH_H * scale
    drawPixelText(
        text = text,
        x = left + (width - textW) / 2f,
        y = top + (height - textH) / 2f,
        scale = scale,
        color = color,
    )
}
