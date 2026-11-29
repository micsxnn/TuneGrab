package com.tunegrab.app.theme

import androidx.compose.ui.graphics.Color

/**
 * Paleta dourada do TuneGrab (v0.22.9+). Espelha res/values/colors.xml.
 * Dynamic color (Monet) fica de fora de propósito: no Android 15 ele devolveria
 * roxo/verde e quebraria a identidade da marca.
 */
object GoldTheme {
    val Background = Color(0xFF14120D)
    val Surface = Color(0xFF211E15)
    val Stroke = Color(0xFF3A3320)
    val Primary = Color(0xFFE8C158)
    val Secondary = Color(0xFFC9974C)
    val OnBackground = Color(0xFFF1EEE5)
    val OnSurface = Color(0xFFF1EEE5)
    val OnSurfaceVariant = Color(0xFFA79F8C)
    val OnPrimary = Color(0xFF2A1D04)
    val PrimaryContainer = Color(0xFF3E3414)
    val OnPrimaryContainer = Color(0xFFF5D161)
    val SecondaryContainer = Color(0xFF50421F)
    val OnSecondaryContainer = Color(0xFFF5D161)
    val TertiaryContainer = Color(0xFF5C471F)
    val OnTertiaryContainer = Color(0xFFFFF0C2)
    val Outline = Color(0xFF8A8270)
    val SelectedCard = Color(0xFF372E0F)
    val Success = Color(0xFF4ADE80)
    val Danger = Color(0xFFF87171)
}
