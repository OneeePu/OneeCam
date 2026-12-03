package com.onecam.sapphiren.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** iOS-style "Liquid Glass" design tokens. */
object Glass {
    val Cream = Color(0xFFF4F2EC)
    val Inky = Color(0xFF101014)

    // Translucent surfaces (alpha layered over live preview).
    val White12 = Color(0x1FFFFFFF)
    val White20 = Color(0x33FFFFFF)
    val White35 = Color(0x59FFFFFF)
    val White55 = Color(0x8CFFFFFF)
    val Black25 = Color(0x40000000)
    val Black45 = Color(0x73000000)
    val Black60 = Color(0x99000000)

    // Accent system (iOS control-center colors).
    val AccentAmber = Color(0xFFFFB024)
    val AccentPink = Color(0xFFFF375F)
    val AccentViolet = Color(0xFFAF52DE)
    val AccentTeal = Color(0xFF30D158)
    val AccentBlue = Color(0xFF0A84FF)

    val hairline = Color(0x24FFFFFF)

    val cornerPill = 999.dp
    val cornerLg = 28.dp
    val cornerMd = 20.dp
    val cornerSm = 14.dp
}

enum class GlassPalette(val label: String, val pill: Color) {
    Natural("Natural", Glass.White55),
    Amber("Amber", Glass.AccentAmber),
    Rose("Rose", Glass.AccentPink),
    Violet("Violet", Glass.AccentViolet),
    Teal("Teal", Glass.AccentTeal),
    Ice("Ice", Glass.AccentBlue),
}
