package com.tong.workhours.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** 小满系列视觉：青禾 → 新叶 → 麦金。键名沿用旧数据（cp/bp/mint/op），老用户设置不丢。 */
@Immutable
data class Pal(val key: String, val c0: Color, val c1: Color, val c2: Color, val zh: String, val en: String) {
    val brush get() = Brush.linearGradient(listOf(c0, c1, c2))
    val hBrush get() = Brush.horizontalGradient(listOf(c0, c1, c2))
}
val PALS = listOf(
    Pal("cp", Color(0xFF34D399), Color(0xFFA3E635), Color(0xFFFBBF24), "小满", "Xiaoman"),
    Pal("bp", Color(0xFF4F8BFF), Color(0xFF7B5CFF), Color(0xFFC04DFF), "蓝紫", "Blue-Violet"),
    Pal("mint", Color(0xFF3FF0C0), Color(0xFF22C8E6), Color(0xFF4F8BFF), "薄荷青", "Mint"),
    Pal("op", Color(0xFFFFB347), Color(0xFFFF6A88), Color(0xFFFF3FD8), "橙粉", "Sunset"))
fun palOf(k: String?) = PALS.firstOrNull { it.key == k } ?: PALS[0]

@Immutable
data class Th(
    val dark: Boolean, val pal: Pal,
    val bg: Color, val fg: Color, val fg2: Color, val fg3: Color,
    val card: Color, val cardLine: Color, val glassTint: Color, val glassTintStrong: Color,
    val pos: Color, val neg: Color, val gold: Color, val danger: Color,
    val cardSolid: Color = card,
) {
    val accent get() = pal.c0
    /** 文字/图标用的强调色：浅色主题下压暗，保证对比度 */
    val acc get() = if (dark) pal.c0 else pal.c0.darken(0.62f)
}
fun makeTheme(dark: Boolean, pal: Pal, transp: Int): Th {
    // 模块透明度 0..100（默认 60）：0 = 最不透明，100 = 最通透（仍保留一层很淡的底色保证可读）
    val k = (transp.coerceIn(0, 100)) / 100f
    // 玻璃卡片的着色层：越通透越淡；Android 12 以下没有实时模糊，用 cardSolid 兜底
    val cardA = if (dark) 0.60f - k * 0.40f else 0.70f - k * 0.42f
    return if (dark) Th(true, pal, Color(0xFF060814), Color(0xFFF4F7FB), Color(0xC7E8EEF6), Color(0x85E8EEF6),
        Color(0xFF0A0F1E).copy(alpha = cardA), Color.White.copy(alpha = 0.16f), Color(0xFF0A0F1E).copy(alpha = 0.36f), Color(0xFF0A0F1E).copy(alpha = 0.52f),
        Color(0xFF5BE3B5), Color(0xFFFF8A8A), Color(0xFFFFC94D), Color(0xFFFF6B6B),
        cardSolid = Color(0xFF141A2B).copy(alpha = 0.92f))
    else Th(false, pal, Color(0xFFEEF2F8), Color(0xFF111827), Color(0xB3111827), Color(0x73111827),
        Color.White.copy(alpha = cardA), Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.62f),
        Color(0xFF0E9F78), Color(0xFFE25555), Color(0xFFD69A12), Color(0xFFE04848),
        cardSolid = Color.White.copy(alpha = 0.93f))
}
val LocalTh = staticCompositionLocalOf { makeTheme(true, PALS[0], 60) }

/** 浅色主题下把强调色压暗一点，保证白底上的图标对比度 */
fun Color.darken(f: Float = 0.72f) = Color(red * f, green * f, blue * f, alpha)
