package com.karta.budget.ui.theme

import androidx.compose.ui.graphics.Color
import com.karta.budget.domain.model.ExpenseCategory

// Dark-first monochrome tokens
val KartaBackground = Color(0xFF0D0D0F)
val KartaSurfaceElevated = Color(0xFF16161A)
val KartaSurfaceInteractive = Color(0xFF1E1E24)
val KartaBorderHairline = Color(0xFF26262E)
val KartaTextPrimary = Color(0xFFF5F5F7)
val KartaTextSecondary = Color(0xFF9E9EA9)
val KartaTextMuted = Color(0xFF6E6E78)

// Light monochrome tokens
val KartaLightBackground = Color(0xFFF7F7F9)
val KartaLightSurfaceElevated = Color(0xFFFFFFFF)
val KartaLightSurfaceInteractive = Color(0xFFEEEEF3)
val KartaLightBorderHairline = Color(0xFFE0E0E8)
val KartaLightTextPrimary = Color(0xFF0D0D0F)
val KartaLightTextSecondary = Color(0xFF5A5A66)
val KartaLightTextMuted = Color(0xFF7B7B88)

val KartaAccentPrimary = Color(0xFFF5F5F7)
val KartaOnAccent = Color(0xFF0D0D0F)
val KartaError = Color(0xFFE06C75)
val KartaWarning = Color(0xFFE0B45C)
val KartaSuccess = Color(0xFF6BC48D)

// Muted-vibrant category palette tuned for high contrast
val CategoryFoodColor = Color(0xFFE58F65)
val CategoryGroceriesColor = Color(0xFF6BC48D)
val CategoryTransportColor = Color(0xFF6BA4E8)
val CategoryUtilitiesColor = Color(0xFFE0B45C)
val CategorySubscriptionsColor = Color(0xFFA98AE8)
val CategoryEntertainmentColor = Color(0xFFE378A1)
val CategoryHealthColor = Color(0xFF5BC2C7)
val CategoryShoppingColor = Color(0xFF8C97E8)
val CategoryOtherColor = Color(0xFF8E929B)

fun ExpenseCategory.accentColor(): Color = when (this) {
    ExpenseCategory.FOOD -> CategoryFoodColor
    ExpenseCategory.GROCERIES -> CategoryGroceriesColor
    ExpenseCategory.TRANSPORT -> CategoryTransportColor
    ExpenseCategory.UTILITIES -> CategoryUtilitiesColor
    ExpenseCategory.SUBSCRIPTIONS -> CategorySubscriptionsColor
    ExpenseCategory.ENTERTAINMENT -> CategoryEntertainmentColor
    ExpenseCategory.HEALTH -> CategoryHealthColor
    ExpenseCategory.SHOPPING -> CategoryShoppingColor
    ExpenseCategory.OTHER -> CategoryOtherColor
}
