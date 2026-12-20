package com.karta.budget.ui.subscriptions

import com.karta.budget.ui.settings.LocalAppCurrency

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.domain.worker.ReminderScheduler
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale

private val SubscriptionCalendarFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

private val SubscriptionCycleOptions = listOf(
    BillingCycle.MONTHLY,
    BillingCycle.YEARLY,
    BillingCycle.WEEKLY,
    BillingCycle.CUSTOM
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSubscriptionBottomSheet(
    viewModel: AddSubscriptionViewModel,
    onDismiss: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val isDirty = state.serviceNameInput.isNotBlank() ||
        state.amountInput.isNotBlank() ||
        state.selectedCardId != null ||
        state.selectedEWalletId != null ||
        state.billingCycle != BillingCycle.MONTHLY

    val zone = ZoneId.systemDefault()
    val formattedNextDate = Instant.ofEpochMilli(state.nextBillingTimestamp)
        .atZone(zone)
        .toLocalDate()
        .format(SubscriptionCalendarFormatter)

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            ReminderScheduler.ensureDailyReminderSchedule(context)
            ReminderScheduler.triggerImmediateCheck(context)
        }
        onDismiss()
    }

    Dialog(
        onDismissRequest = {
            if (isDirty) {
                focusManager.clearFocus()
                keyboardController?.hide()
                showDiscardDialog = true
            } else {
                viewModel.reset()
                onDismiss()
            }
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            Text(
                text = "New Subscription",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = state.serviceNameInput,
                onValueChange = viewModel::onServiceNameChange,
                label = { Text("Service Name") },
                placeholder = { Text("Netflix, Gemini Pro, Spotify...") },
                singleLine = true,
                isError = state.serviceNameError != null,
                supportingText = {
                    Text(
                        text = state.serviceNameError ?: "${state.serviceNameInput.length}/${InputSanitizers.MAX_SERVICE_NAME_LENGTH}",
                        color = if (state.serviceNameError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = state.amountInput,
                onValueChange = viewModel::onAmountChange,
                label = { Text("Price") },
                placeholder = { Text("0.00") },
                prefix = {
                    val currency = LocalAppCurrency.current
                    Text(
                        text = "${currency.symbol} ",
                        style = KartaNumericTextStyles.rowAmount,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                singleLine = true,
                isError = state.amountError != null,
                supportingText = state.amountError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Every when",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SubscriptionCycleOptions.forEach { cycle ->
                        val label = if (cycle == BillingCycle.CUSTOM) "Custom days" else cycle.displayName
                        SubscriptionPill(
                            label = label,
                            isSelected = state.billingCycle == cycle,
                            onClick = { viewModel.onBillingCycleSelected(cycle) }
                        )
                    }
                }

                AnimatedVisibility(visible = state.billingCycle == BillingCycle.CUSTOM) {
                    OutlinedTextField(
                        value = state.customDaysInput,
                        onValueChange = viewModel::onCustomDaysChange,
                        label = { Text("Interval (days)") },
                        placeholder = { Text("30") },
                        singleLine = true,
                        isError = state.customDaysError != null,
                        supportingText = state.customDaysError?.let {
                            { Text(it, color = MaterialTheme.colorScheme.error) }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Next Billing Date",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = formattedNextDate,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = "Select next billing date",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Reminder Lead Time",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(listOf(1, 3, 7, 14), key = { it }) { days ->
                        SubscriptionPill(
                            label = "$days ${if (days == 1) "day" else "days"} before",
                            isSelected = state.reminderDaysBefore == days,
                            onClick = { viewModel.onReminderDaysSelected(days) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Payment Method",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                var paymentMenuExpanded by remember { mutableStateOf(false) }
                val selectedCard = state.availableCards.firstOrNull { it.id == state.selectedCardId }
                val selectedWallet = state.availableEWallets.firstOrNull { it.id == state.selectedEWalletId }
                val selectedPaymentLabel = when {
                    selectedWallet != null -> selectedWallet.displayName()
                    selectedCard != null -> "${selectedCard.cardName} • ${selectedCard.lastFourDigits}"
                    else -> "Cash"
                }

                ExposedDropdownMenuBox(
                    expanded = paymentMenuExpanded,
                    onExpandedChange = { paymentMenuExpanded = !paymentMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedPaymentLabel,
                        onValueChange = {},
                        readOnly = true,
                        singleLine = true,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = paymentMenuExpanded)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )

                    ExposedDropdownMenu(
                        expanded = paymentMenuExpanded,
                        onDismissRequest = { paymentMenuExpanded = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("Cash") },
                            onClick = {
                                viewModel.onCardSelected(null)
                                paymentMenuExpanded = false
                            }
                        )
                        state.availableCards.forEach { card ->
                            DropdownMenuItem(
                                text = { Text("${card.cardName} • ${card.lastFourDigits}") },
                                onClick = {
                                    viewModel.onCardSelected(card.id)
                                    paymentMenuExpanded = false
                                }
                            )
                        }
                        state.availableEWallets.forEach { wallet ->
                            DropdownMenuItem(
                                text = { Text(wallet.displayName()) },
                                onClick = {
                                    viewModel.onEWalletSelected(wallet.id)
                                    paymentMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (state.saveError != null) {
                Text(
                    text = state.saveError!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                onClick = {
                    viewModel.saveSubscription {
                        val needsPermission =
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED

                        if (needsPermission) {
                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        } else {
                            ReminderScheduler.ensureDailyReminderSchedule(context)
                            ReminderScheduler.triggerImmediateCheck(context)
                            onDismiss()
                        }
                    }
                },
                enabled = !state.isSaving,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Text(
                    text = if (state.isSaving) "Saving..." else "Save Subscription",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            }
        }
    }

    if (showDatePicker) {
        val today = LocalDate.now(zone)
        val minDate = today.plusDays(1)
        val maxDate = today.plusDays(InputSanitizers.MAX_CUSTOM_DAYS.toLong())
        val minMillis = minDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val maxMillis = maxDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = state.nextBillingTimestamp.coerceIn(minMillis, maxMillis),
            yearRange = today.year..(today.year + 1),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis in minMillis..maxMillis
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            viewModel.onNextBillingDateSelected(utcMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Confirm", color = MaterialTheme.colorScheme.onSurface)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onKeepEditing = { showDiscardDialog = false },
            onDiscard = {
                showDiscardDialog = false
                viewModel.reset()
                onDismiss()
            }
        )
    }
}

@Composable
private fun SubscriptionPill(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .defaultMinSize(minHeight = 36.dp)
            .semantics { selected = isSelected }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
