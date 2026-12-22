package com.karta.budget.ui.cards

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.domain.model.CardDetail
import com.karta.budget.domain.model.CardSummary
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.components.EditableDetailRow
import com.karta.budget.ui.components.ExpenseListItem
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import com.karta.budget.ui.wallets.CardColorPickerSheet
import com.karta.budget.ui.wallets.KartaWalletCard
import com.karta.budget.ui.wallets.WalletCardThemes
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SubscriptionDueFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

@Composable
fun CardDetailScreen(
    detail: CardDetail?,
    onUpdateDebitBalance: (CardSummary, Double) -> Unit,
    onUpdateCardDetails: (
        summary: CardSummary,
        cardName: String,
        lastFourDigits: String,
        expirationDate: String,
        newLimitOrBalance: Double,
        cutOffDay: Int?,
        dueDay: Int?,
        customColorStartHex: String?,
        customColorEndHex: String?,
        useCustomColor: Boolean
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _ -> },
    onDeleteCard: (Long) -> Unit = {},
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (detail == null) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Loading card details...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val currency = LocalAppCurrency.current
    val card = detail.summary.card
    val isDebit = card.isDebit
    val cardTag = "${card.cardName} • ${card.lastFourDigits}"
    val configuration = LocalConfiguration.current

    val initialAmount = remember(card.id, detail.summary.remainingLimit, card.spendingLimit) {
        val value = if (isDebit) detail.summary.remainingLimit.coerceAtLeast(0.0) else card.spendingLimit
        if (value >= 1.0) BigDecimal.valueOf(value).stripTrailingZeros().toPlainString() else ""
    }
    val initialExpDigits = remember(card.id, card.expirationDate) {
        card.expirationDate.filter { it.isDigit() }.take(4)
    }
    val initialCutOff = remember(card.id, card.cutOffDay) { card.cutOffDay?.toString().orEmpty() }
    val initialDue = remember(card.id, card.dueDay) { card.dueDay?.toString().orEmpty() }

    var isEditing by remember { mutableStateOf(false) }
    var editName by remember(card.id, isEditing) { mutableStateOf(card.cardName) }
    var editLastFour by remember(card.id, isEditing) { mutableStateOf(card.lastFourDigits) }
    var editExpDigits by remember(card.id, isEditing) { mutableStateOf(initialExpDigits) }
    var editAmount by remember(card.id, isEditing) { mutableStateOf(initialAmount) }
    var editCutOff by remember(card.id, isEditing) { mutableStateOf(initialCutOff) }
    var editDue by remember(card.id, isEditing) { mutableStateOf(initialDue) }
    var editStartHex by remember(card.id, isEditing) { mutableStateOf(card.customColorStartHex) }
    var editEndHex by remember(card.id, isEditing) { mutableStateOf(card.customColorEndHex) }
    var editUseCustom by remember(card.id, isEditing) { mutableStateOf(card.useCustomColor) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var digitsError by remember { mutableStateOf<String?>(null) }
    var expError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var cutOffError by remember { mutableStateOf<String?>(null) }
    var dueError by remember { mutableStateOf<String?>(null) }

    var showColorPicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val isDirty = isEditing && (
        editName != card.cardName ||
            editLastFour != card.lastFourDigits ||
            editExpDigits != initialExpDigits ||
            editAmount != initialAmount ||
            editCutOff != initialCutOff ||
            editDue != initialDue ||
            editStartHex != card.customColorStartHex ||
            editEndHex != card.customColorEndHex ||
            editUseCustom != card.useCustomColor
        )

    fun handleBackOrCancelEdit() {
        if (isDirty) {
            showDiscardDialog = true
        } else if (isEditing) {
            isEditing = false
        } else {
            onBackClick()
        }
    }

    val activeName = if (isEditing) editName.ifBlank { card.cardName } else card.cardName
    val activeFour = if (isEditing) editLastFour.ifBlank { card.lastFourDigits } else card.lastFourDigits
    val activeExp = if (isEditing && editExpDigits.length == 4) {
        ExpirationDateVisualTransformation.formatMmYy(editExpDigits)
    } else {
        card.expirationDate
    }
    val heroTheme = WalletCardThemes.forCard(
        cardName = activeName,
        accentHex = card.accentHex,
        customColorStartHex = if (isEditing) editStartHex else card.customColorStartHex,
        customColorEndHex = if (isEditing) editEndHex else card.customColorEndHex,
        useCustomColor = if (isEditing) editUseCustom else card.useCustomColor
    )

    val heroCard: @Composable () -> Unit = {
        KartaWalletCard(
            title = "$activeName •••• $activeFour",
            balanceText = currency.format(detail.summary.remainingLimit),
            balanceCaption = if (isDebit) "Available" else "Remaining limit",
            typeBadge = if (isDebit) "DEBIT" else "CREDIT",
            theme = heroTheme,
            hideBalance = false,
            subtitleLeft = activeExp.takeIf { it.isNotBlank() }?.let { "Exp $it" },
            onClick = { if (isEditing) showColorPicker = true }
        )
    }

    val editFormSection: @Composable () -> Unit = {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditableDetailRow(
                    label = "Card Name / Label",
                    value = editName,
                    onValueChange = {
                        editName = it.take(InputSanitizers.MAX_CARD_NAME_LENGTH)
                        nameError = null
                    },
                    error = nameError,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EditableDetailRow(
                        label = "Last 4 Digits",
                        value = editLastFour,
                        onValueChange = { raw ->
                            editLastFour = raw.filter { it.isDigit() }.take(4)
                            digitsError = null
                        },
                        error = digitsError,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    EditableDetailRow(
                        label = "Exp (MM/YY)",
                        value = editExpDigits,
                        onValueChange = { raw ->
                            editExpDigits = InputSanitizers.sanitizeExpiryDigits(raw)
                            expError = null
                        },
                        error = expError,
                        visualTransformation = ExpirationDateVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Next
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                EditableDetailRow(
                    label = if (isDebit) "Available Balance" else "Spending Limit",
                    value = editAmount,
                    onValueChange = { raw ->
                        editAmount = if (isDebit) {
                            InputSanitizers.sanitizeDecimalAmount(raw)
                        } else {
                            InputSanitizers.sanitizeWholeAmount(raw)
                        }
                        amountError = null
                    },
                    error = amountError,
                    prefix = {
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.rowAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = KartaNumericTextStyles.rowAmount,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (isDebit) KeyboardType.Decimal else KeyboardType.Number,
                        imeAction = if (isDebit) ImeAction.Done else ImeAction.Next
                    )
                )

                if (!isDebit) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        EditableDetailRow(
                            label = "Cut-Off Day (1-31)",
                            value = editCutOff,
                            onValueChange = { raw ->
                                editCutOff = InputSanitizers.sanitizeDayOfMonth(raw)
                                cutOffError = null
                            },
                            error = cutOffError,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        EditableDetailRow(
                            label = "Due Day (1-31)",
                            value = editDue,
                            onValueChange = { raw ->
                                editDue = InputSanitizers.sanitizeDayOfMonth(raw)
                                dueError = null
                            },
                            error = dueError,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Done
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { showColorPicker = true },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 44.dp)
                ) {
                    Text(if (editUseCustom) "Customize Color (Custom)" else "Customize Color")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = ::handleBackOrCancelEdit,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            val trimmedName = editName.trim()
                            nameError = when {
                                trimmedName.isBlank() -> "Card name is required"
                                trimmedName.length > InputSanitizers.MAX_CARD_NAME_LENGTH -> "Max ${InputSanitizers.MAX_CARD_NAME_LENGTH} characters"
                                else -> null
                            }
                            digitsError = if (editLastFour.length != 4) "4 digits required" else null
                            expError = if (!ExpirationDateVisualTransformation.isValidMmYy(editExpDigits)) {
                                "Valid MM/YY required"
                            } else {
                                null
                            }
                            amountError = if (isDebit) {
                                InputSanitizers.validateDecimalAmount(
                                    input = editAmount,
                                    emptyMessage = "Balance is required"
                                )
                            } else {
                                InputSanitizers.validateWholeAmount(
                                    input = editAmount,
                                    emptyMessage = "Spending limit is required"
                                )
                            }
                            cutOffError = if (isDebit) null else InputSanitizers.validateOptionalDayOfMonth(editCutOff)
                            dueError = if (isDebit) null else InputSanitizers.validateOptionalDayOfMonth(editDue)

                            if (
                                nameError == null &&
                                digitsError == null &&
                                expError == null &&
                                amountError == null &&
                                cutOffError == null &&
                                dueError == null
                            ) {
                                val parsedAmount = if (isDebit) editAmount.toDouble() else editAmount.toLong().toDouble()
                                onUpdateCardDetails(
                                    detail.summary,
                                    trimmedName,
                                    editLastFour,
                                    ExpirationDateVisualTransformation.formatMmYy(editExpDigits),
                                    parsedAmount,
                                    if (isDebit) null else editCutOff.toIntOrNull(),
                                    if (isDebit) null else editDue.toIntOrNull(),
                                    editStartHex,
                                    editEndHex,
                                    editUseCustom
                                )
                                isEditing = false
                            }
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Save Changes")
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxWidth >= 600.dp

        if (isTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "detail_top_bar") {
                        CardDetailTopBar(
                            detail = detail,
                            isEditing = isEditing,
                            onBackClick = ::handleBackOrCancelEdit,
                            onToggleEdit = {
                                if (isEditing) handleBackOrCancelEdit() else isEditing = true
                            }
                        )
                    }
                    item(key = "detail_hero_card") { heroCard() }
                    if (isEditing) {
                        item(key = "detail_edit_form") { editFormSection() }
                        item(key = "detail_delete_land") {
                            OutlinedButton(
                                onClick = { showDeleteConfirm = true },
                                shape = CircleShape,
                                border = BorderStroke(KartaHairlineBorderWidth, KartaError.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                            ) {
                                Text("Delete Card", color = KartaError)
                            }
                        }
                    } else if (!isDebit && (card.cutOffDay != null || card.dueDay != null)) {
                        item(key = "credit_cycle_info_land") {
                            CreditCycleInfoCard(summary = detail.summary)
                        }
                    }
                    if (!isEditing) {
                        item(key = "subscriptions_header") {
                            Text(
                                text = "Connected Subscriptions (${detail.subscriptions.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (detail.subscriptions.isEmpty()) {
                            item(key = "subscriptions_empty") {
                                SectionEmptyCard("No recurring subscriptions attached to this card.")
                            }
                        } else {
                            items(detail.subscriptions, key = { "sub_${it.id}" }) { subscription ->
                                ConnectedSubscriptionRow(subscription = subscription)
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "history_header") {
                        Text(
                            text = "Expense History (${detail.expenses.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    if (detail.expenses.isEmpty()) {
                        item(key = "history_empty") {
                            SectionEmptyCard("No expenses recorded on this card yet.")
                        }
                    } else {
                        items(detail.expenses, key = { "exp_${it.id}" }) { expense ->
                            ExpenseListItem(expense = expense, cardTag = cardTag)
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "detail_top_bar") {
                    CardDetailTopBar(
                        detail = detail,
                        isEditing = isEditing,
                        onBackClick = ::handleBackOrCancelEdit,
                        onToggleEdit = {
                            if (isEditing) handleBackOrCancelEdit() else isEditing = true
                        }
                    )
                }

                item(key = "detail_hero_card") { heroCard() }

                if (isEditing) {
                    item(key = "detail_edit_form") { editFormSection() }
                    item(key = "detail_delete_portrait") {
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            shape = CircleShape,
                            border = BorderStroke(KartaHairlineBorderWidth, KartaError.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 46.dp)
                        ) {
                            Text("Delete Card", color = KartaError)
                        }
                    }
                } else {
                    if (!isDebit && (card.cutOffDay != null || card.dueDay != null)) {
                        item(key = "credit_cycle_info") {
                            CreditCycleInfoCard(summary = detail.summary)
                        }
                    }

                    item(key = "subscriptions_header") {
                        Text(
                            text = "Connected Subscriptions (${detail.subscriptions.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (detail.subscriptions.isEmpty()) {
                        item(key = "subscriptions_empty") {
                            SectionEmptyCard("No recurring subscriptions attached to this card.")
                        }
                    } else {
                        items(
                            items = detail.subscriptions,
                            key = { sub -> "sub_${sub.id}" }
                        ) { subscription ->
                            ConnectedSubscriptionRow(subscription = subscription)
                        }
                    }

                    item(key = "history_header") {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Expense History (${detail.expenses.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }

                    if (detail.expenses.isEmpty()) {
                        item(key = "history_empty") {
                            SectionEmptyCard("No expenses recorded on this card yet.")
                        }
                    } else {
                        items(
                            items = detail.expenses,
                            key = { expense -> "exp_${expense.id}" }
                        ) { expense ->
                            ExpenseListItem(
                                expense = expense,
                                cardTag = cardTag
                            )
                        }
                    }
                }
            }
        }
    }

    if (showColorPicker) {
        CardColorPickerSheet(
            cardTitle = "$activeName •••• $activeFour",
            cardBadge = if (isDebit) "DEBIT" else "CREDIT",
            presetTheme = WalletCardThemes.forCard(activeName, card.accentHex),
            initialStartHex = editStartHex,
            initialEndHex = editEndHex,
            initialUseCustom = editUseCustom,
            onDismiss = { showColorPicker = false },
            onSave = { startHex, endHex, useCustom ->
                editStartHex = startHex
                editEndHex = endHex
                editUseCustom = useCustom
            }
        )
    }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                isEditing = false
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text("Delete card?") },
            text = {
                Text("${card.cardName} (•••• ${card.lastFourDigits}) will be removed from your vault. Past expenses will be kept as Cash.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteCard(card.id)
                        onBackClick()
                    }
                ) {
                    Text("Delete", color = KartaError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }
}

@Composable
private fun CreditCycleInfoCard(summary: CardSummary) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            summary.card.cutOffDay?.let { day ->
                Column {
                    Text(
                        text = "Cut-Off Day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Day $day",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            summary.card.dueDay?.let { day ->
                Column {
                    Text(
                        text = "Due Day",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Day $day",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun CardDetailTopBar(
    detail: CardDetail,
    isEditing: Boolean,
    onBackClick: () -> Unit,
    onToggleEdit: () -> Unit
) {
    val subtitle = buildString {
        append("•••• ${detail.summary.card.lastFourDigits}")
        if (detail.summary.card.expirationDate.isNotBlank()) {
            append(" · Exp ${detail.summary.card.expirationDate}")
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = detail.summary.card.cardName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isEditing) "Editing Card" else subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }

        TextButton(onClick = onToggleEdit) {
            if (!isEditing) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 4.dp)
                )
            }
            Text(if (isEditing) "Cancel" else "Edit")
        }
    }
}

@Composable
private fun ConnectedSubscriptionRow(
    subscription: SubscriptionEntity
) {
    val formattedPrice = LocalAppCurrency.current.format(subscription.amount)
    val nextDue = Instant.ofEpochMilli(subscription.nextBillingTimestamp)
        .atZone(ZoneId.systemDefault())
        .format(SubscriptionDueFormatter)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = subscription.serviceName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Next bill: $nextDue",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = formattedPrice,
                style = KartaNumericTextStyles.rowAmount,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun SectionEmptyCard(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
