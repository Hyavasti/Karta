package com.karta.budget.ui.settings

import androidx.compose.ui.graphics.Color

enum class AppAccentColor(
    val label: String,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val lightPrimary: Color,
    val lightOnPrimary: Color
) {
    MONOCHROME(
        label = "Monochrome",
        darkPrimary = Color(0xFFF5F5F7),
        darkOnPrimary = Color(0xFF0D0D0F),
        lightPrimary = Color(0xFF0D0D0F),
        lightOnPrimary = Color(0xFFF5F5F7)
    ),
    EMERALD(
        label = "Emerald",
        darkPrimary = Color(0xFF6BC48D),
        darkOnPrimary = Color(0xFF0D0D0F),
        lightPrimary = Color(0xFF217A4B),
        lightOnPrimary = Color(0xFFFFFFFF)
    ),
    COBALT(
        label = "Cobalt",
        darkPrimary = Color(0xFF6BA4E8),
        darkOnPrimary = Color(0xFF0D0D0F),
        lightPrimary = Color(0xFF2563EB),
        lightOnPrimary = Color(0xFFFFFFFF)
    ),
    AMBER(
        label = "Amber",
        darkPrimary = Color(0xFFE0B45C),
        darkOnPrimary = Color(0xFF0D0D0F),
        lightPrimary = Color(0xFFB45309),
        lightOnPrimary = Color(0xFFFFFFFF)
    ),
    VIOLET(
        label = "Violet",
        darkPrimary = Color(0xFFA98AE8),
        darkOnPrimary = Color(0xFF0D0D0F),
        lightPrimary = Color(0xFF6D28D9),
        lightOnPrimary = Color(0xFFFFFFFF)
    ),
    CORAL(
        label = "Coral",
        darkPrimary = Color(0xFFE58F65),
        darkOnPrimary = Color(0xFF0D0D0F),
        lightPrimary = Color(0xFFC2410C),
        lightOnPrimary = Color(0xFFFFFFFF)
    )
}
