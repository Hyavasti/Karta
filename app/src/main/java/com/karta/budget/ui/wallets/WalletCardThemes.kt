package com.karta.budget.ui.wallets

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import java.util.Locale

enum class WalletCardPattern {
    RIPPLE_ARCS,
    RADIAL_GLOW,
    GEOMETRIC_GRID,
    WAVE
}

data class WalletCardTheme(
    val gradientColors: List<Color>,
    val accentColor: Color,
    val contentColor: Color = Color.White,
    val mutedContentColor: Color = Color.White.copy(alpha = 0.76f),
    val badgeBackground: Color = Color.White.copy(alpha = 0.16f),
    val borderColor: Color = Color.White.copy(alpha = 0.18f),
    val pattern: WalletCardPattern = WalletCardPattern.GEOMETRIC_GRID
)

object WalletCardThemes {

    fun forCash(
        customColorStartHex: String? = null,
        customColorEndHex: String? = null,
        useCustomColor: Boolean = false
    ): WalletCardTheme = resolveCustomOrPreset(
        preset = WalletCardTheme(
            gradientColors = listOf(Color(0xFF1E7B50), Color(0xFF114B32)),
            accentColor = Color(0xFF6EE7B7),
            pattern = WalletCardPattern.WAVE
        ),
        startHex = customColorStartHex,
        endHex = customColorEndHex,
        useCustomColor = useCustomColor
    )

    fun forEWallet(
        provider: String,
        customColorStartHex: String? = null,
        customColorEndHex: String? = null,
        useCustomColor: Boolean = false
    ): WalletCardTheme {
        val normalized = provider.trim().lowercase(Locale.US)
        val preset = when {
            normalized.contains("gcash") -> WalletCardTheme(
                gradientColors = listOf(Color(0xFF007DFE), Color(0xFF0047B3)),
                accentColor = Color(0xFF93C5FD),
                pattern = WalletCardPattern.RIPPLE_ARCS
            )

            normalized.contains("maya") -> WalletCardTheme(
                gradientColors = listOf(Color(0xFF191D24), Color(0xFF0D1015)),
                accentColor = Color(0xFF10B981),
                pattern = WalletCardPattern.RADIAL_GLOW
            )

            normalized.contains("gotyme") -> WalletCardTheme(
                gradientColors = listOf(Color(0xFF122842), Color(0xFF091627)),
                accentColor = Color(0xFF2DD4BF),
                pattern = WalletCardPattern.GEOMETRIC_GRID
            )

            else -> WalletCardTheme(
                gradientColors = listOf(Color(0xFF1E293B), Color(0xFF0F172A)),
                accentColor = Color(0xFF38BDF8),
                pattern = WalletCardPattern.RADIAL_GLOW
            )
        }
        return resolveCustomOrPreset(preset, customColorStartHex, customColorEndHex, useCustomColor)
    }

    fun forCard(
        cardName: String,
        accentHex: String? = null,
        customColorStartHex: String? = null,
        customColorEndHex: String? = null,
        useCustomColor: Boolean = false
    ): WalletCardTheme {
        val normalized = cardName.trim().lowercase(Locale.US)
        val preset = when {
            normalized.contains("bdo") -> WalletCardTheme(
                gradientColors = listOf(Color(0xFF003B7A), Color(0xFF001F45)),
                accentColor = Color(0xFFF5B800),
                pattern = WalletCardPattern.GEOMETRIC_GRID
            )

            normalized.contains("bpi") -> WalletCardTheme(
                gradientColors = listOf(Color(0xFF9B1B2E), Color(0xFF5A0D18)),
                accentColor = Color(0xFFF2C94C),
                pattern = WalletCardPattern.WAVE
            )

            normalized.contains("unionbank") || normalized.contains("union bank") -> WalletCardTheme(
                gradientColors = listOf(Color(0xFFD9531E), Color(0xFF2A140D)),
                accentColor = Color(0xFFFDBA74),
                pattern = WalletCardPattern.RADIAL_GLOW
            )

            else -> {
                val parsedAccent = parseHexOrNull(accentHex) ?: Color(0xFFD4AF37)
                WalletCardTheme(
                    gradientColors = listOf(Color(0xFF232938), Color(0xFF121620)),
                    accentColor = parsedAccent,
                    pattern = WalletCardPattern.GEOMETRIC_GRID
                )
            }
        }
        return resolveCustomOrPreset(preset, customColorStartHex, customColorEndHex, useCustomColor)
    }

    fun resolveCustomOrPreset(
        preset: WalletCardTheme,
        startHex: String?,
        endHex: String?,
        useCustomColor: Boolean
    ): WalletCardTheme {
        if (!useCustomColor) return preset
        val startColor = parseHexOrNull(startHex) ?: return preset
        val endColor = parseHexOrNull(endHex) ?: startColor
        val avgLuminance = (startColor.luminance() + endColor.luminance()) / 2f
        val isLightSurface = avgLuminance > 0.52f
        val content = if (isLightSurface) Color(0xFF111827) else Color.White
        val muted = if (isLightSurface) Color(0xFF111827).copy(alpha = 0.72f) else Color.White.copy(alpha = 0.78f)
        val badgeBg = if (isLightSurface) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.16f)
        val border = if (isLightSurface) Color.Black.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.20f)
        val accent = if (isLightSurface) Color(0xFF1F2937) else Color.White

        return WalletCardTheme(
            gradientColors = listOf(startColor, endColor),
            accentColor = accent,
            contentColor = content,
            mutedContentColor = muted,
            badgeBackground = badgeBg,
            borderColor = border,
            pattern = preset.pattern
        )
    }

    fun parseHexOrNull(hex: String?): Color? {
        if (hex.isNullOrBlank()) return null
        return runCatching {
            Color(android.graphics.Color.parseColor(hex))
        }.getOrNull()
    }

    fun colorToHex(color: Color): String {
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return String.format(Locale.US, "#%02X%02X%02X", r, g, b)
    }
}
