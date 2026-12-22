package com.karta.budget.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.ShoppingBasket
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.graphics.vector.ImageVector
import com.karta.budget.domain.model.ExpenseCategory

/**
 * Centralized minimal outlined/rounded icon tokens for consistent stroke weight across Karta.
 */
object KartaIcons {
    // Top-level 4-tab navigation
    val NavOverview: ImageVector = Icons.Outlined.DonutLarge
    val NavWallets: ImageVector = Icons.Outlined.AccountBalanceWallet
    val NavSubscriptions: ImageVector = Icons.Outlined.Autorenew
    val NavSettings: ImageVector = Icons.Outlined.Settings

    // Wallets hub sub-tabs
    val WalletCash: ImageVector = Icons.Outlined.Payments
    val WalletEWallet: ImageVector = Icons.Outlined.AccountBalanceWallet
    val WalletCard: ImageVector = Icons.Outlined.CreditCard

    // Quick actions & affordances
    val Affordability: ImageVector = Icons.Outlined.Calculate
    val ImpulseHold: ImageVector = Icons.Outlined.HourglassTop
    val Transfer: ImageVector = Icons.Outlined.SwapHoriz

    // Common UI controls
    val Add: ImageVector = Icons.Rounded.Add
    val Close: ImageVector = Icons.Rounded.Close
    val Check: ImageVector = Icons.Rounded.Check
    val ChevronRight: ImageVector = Icons.Rounded.ChevronRight
    val Info: ImageVector = Icons.Outlined.Info
    val History: ImageVector = Icons.Outlined.History
    val Delete: ImageVector = Icons.Outlined.DeleteOutline

    fun categoryIcon(category: ExpenseCategory): ImageVector = when (category) {
        ExpenseCategory.FOOD -> Icons.Outlined.Restaurant
        ExpenseCategory.GROCERIES -> Icons.Outlined.ShoppingBasket
        ExpenseCategory.TRANSPORT -> Icons.Outlined.DirectionsCar
        ExpenseCategory.UTILITIES -> Icons.Outlined.Bolt
        ExpenseCategory.SUBSCRIPTIONS -> NavSubscriptions
        ExpenseCategory.ENTERTAINMENT -> Icons.Outlined.Movie
        ExpenseCategory.HEALTH -> Icons.Outlined.FavoriteBorder
        ExpenseCategory.SHOPPING -> Icons.Outlined.ShoppingBag
        ExpenseCategory.OTHER -> Icons.Outlined.Category
    }
}
