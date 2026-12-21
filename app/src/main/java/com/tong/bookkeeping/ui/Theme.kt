package com.tong.bookkeeping.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** 主题色：key 与旧版数据兼容（cp 现为默认「小满」配色） */
data class Pal(val key: String, val name: String, val a: Color, val b: Color, val c: Color)
val PALS = listOf(
    Pal("cp", "小满", Color(0xFF34D399), Color(0xFFA3E635), Color(0xFFFBBF24)),
    Pal("bp", "蓝紫", Color(0xFF4F8BFF), Color(0xFF7B5CFF), Color(0xFFC04DFF)),
    Pal("mint", "薄荷青", Color(0xFF3FF0C0), Color(0xFF22C8E6), Color(0xFF4F8BFF)),
    Pal("op", "橙粉", Color(0xFFFFB347), Color(0xFFFF6A88), Color(0xFFFF3FD8)),
)

data class Th(
    val dark: Boolean, val pal: Pal,
    val fg: Color, val sub: Color, val faint: Color,
    val card: Color, val line: Color,
    val bgTop: Color, val bgBottom: Color, val blobs: List<Color>,
    val out: Color, val inc: Color,
    val glassTint: Color, val glassFallback: Color, val chip: Color,
    val cardTint: Color = Color.Transparent,
) {
    val grad get() = Brush.linearGradient(listOf(pal.a, pal.b, pal.c))
    val gradH get() = Brush.horizontalGradient(listOf(pal.a, pal.b, pal.c))
    val chart get() = listOf(pal.a, pal.c, pal.b, Color(0xFF4F8BFF), Color(0xFFFF8A7A), Color(0xFF5FF0D0), Color(0xFFC86BFF), Color(0xFF7AD8FF), Color(0xFFFFC27A), Color(0xFF8F9BFF))
}

fun makeTheme(dark: Boolean, palKey: String, transp: Int): Th {
    val p = PALS.firstOrNull { it.key == palKey } ?: PALS[0]
    // 模块透明度：0 最实，100 最透；默认 60
    val tv = transp.coerceIn(0, 100) / 100f
    val cardA = (0.97f - tv * 0.42f)
    return if (dark) Th(true, p,
        fg = Color(0xFFF2F6F1), sub = Color(0xFFA9B5AE), faint = Color(0xFF6E7B74),
        card = Color(0xFF16201D).copy(alpha = cardA), line = Color.White.copy(alpha = 0.08f),
        bgTop = Color(0xFF03100B), bgBottom = Color(0xFF071210),
        blobs = listOf(p.a.copy(alpha = 0.95f), p.c.copy(alpha = 0.85f), p.b.copy(alpha = 0.80f)),
        out = Color(0xFFFF8A7A), inc = Color(0xFF4ADE9B),
        glassTint = Color(0xFF07110D).copy(alpha = 0.16f + (1 - tv) * 0.22f), glassFallback = Color(0xF0182320), chip = Color.White.copy(alpha = 0.10f),
        cardTint = Color(0xFF06100C).copy(alpha = 0.22f + (1 - tv) * 0.40f))
    else Th(false, p,
        fg = Color(0xFF14201B), sub = Color(0xFF5B6B63), faint = Color(0xFF94A39B),
        card = Color(0xFFFFFFFF).copy(alpha = cardA), line = Color(0xFF14201B).copy(alpha = 0.07f),
        bgTop = Color(0xFFEAF5E4), bgBottom = Color(0xFFFBF5E2),
        blobs = listOf(p.a.copy(alpha = 0.80f), p.c.copy(alpha = 0.78f), p.b.copy(alpha = 0.72f)),
        out = Color(0xFFE5533D), inc = Color(0xFF16A36A),
        glassTint = Color.White.copy(alpha = 0.16f + (1 - tv) * 0.25f), glassFallback = Color(0xF2FFFFFF), chip = Color(0xFF14201B).copy(alpha = 0.06f),
        cardTint = Color.White.copy(alpha = 0.26f + (1 - tv) * 0.40f))
}

val LocalTh = staticCompositionLocalOf { makeTheme(true, "cp", 60) }
val LocalBackdrop = staticCompositionLocalOf { Backdrop() }
