package com.karta.budget.ui.subscriptions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.karta.budget.data.local.entity.SubscriptionEntity
import com.karta.budget.domain.model.BillingCycle
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.DiscardChangesDialog
import com.karta.budget.ui.settings.LocalAppCurrency
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaNumericTextStyles
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val DetailBillingDateFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionDetailSheet(
    subscription: SubscriptionEntity,
    paymentMethodLabel: String,
    onDismiss: () -> Unit,
    onSave: (SubscriptionEntity) -> Unit
) {
    val currency = LocalAppCurrency.current
    val zone = ZoneId.systemDefault()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val initialPrice = remember(subscription.id) {
        BigDecimal.valueOf(subscription.amount).stripTrailingZeros().toPlainString()
    }
    val initialCustomDays = remember(subscription.id) {
        (subscription.customIntervalDays ?: 30)
            .coerceIn(InputSanitizers.MIN_CUSTOM_DAYS, InputSanitizers.MAX_CUSTOM_DAYS)
            .toString()
    }

    var isEditing by remember(subscription.id) { mutableStateOf(false) }
    var priceInput by remember(subscription.id) { mutableStateOf(initialPrice) }
    var priceError by remember(subscription.id) { mutableStateOf<String?>(null) }
    var nextBillingMillis by remember(subscription.id) {
        mutableLongStateOf(subscription.nextBillingTimestamp)
    }
    var customDays by remember(subscription.id) { mutableStateOf(initialCustomDays) }
    var customDaysError by remember(subscription.id) { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val isDirty = isEditing && (
        priceInput != initialPrice ||
            nextBillingMillis != subscription.nextBillingTimestamp ||
            customDays != initialCustomDays
        )

    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { targetValue ->
            if (targetValue == SheetValue.Hidden && isDirty) {
                focusManager.clearFocus()
                keyboardController?.hide()
                showDiscardDialog = true
                false
            } else {
                true
            }
        }
    )

    val cycleText = if (subscription.billingCycle == BillingCycle.CUSTOM) {
        val days = if (isEditing) customDays.toIntOrNull() ?: subscription.customIntervalDays ?: 30 else subscription.customIntervalDays ?: 30
        "Every $days days"
    } else {
        subscription.billingCycle.displayName
    }

    val formattedNextDate = Instant.ofEpochMilli(nextBillingMillis)
        .atZone(zone)
        .format(DetailBillingDateFormatter)

    ModalBottomSheet(
        onDismissRequest = {
            if (isDirty) {
                focusManager.clearFocus()
                keyboardController?.hide()
                showDiscardDialog = true
            } else {
                onDismiss()
            }
        },
        sheetState = sheetState,
        contentWindowInsets = { WindowInsets(0) },
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        dragHandle = { BottomSheetDefaults.DragHandle(color = MaterialTheme.colorScheme.outline) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit Subscription" else "Subscription Details",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (!isEditing) {
                    OutlinedButton(
                        onClick = { isEditing = true },
                        shape = CircleShape,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Text("Edit", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            // Locked fields (always read-only)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailRow(label = "Service Name", value = subscription.serviceName)
                    DetailRow(label = "Payment Method", value = paymentMethodLabel)
                    DetailRow(label = "Billing Cycle", value = cycleText)
                    if (!isEditing) {
                        DetailRow(label = "Price", value = currency.format(subscription.amount))
                        DetailRow(label = "Next Billing Date", value = formattedNextDate)
                        DetailRow(
                            label = "Reminder",
                            value = "${subscription.reminderDaysBefore} ${if (subscription.reminderDaysBefore == 1) "day" else "days"} before"
                        )
                    }
                }
            }

            if (isEditing) {
                OutlinedTextField(
                    value = priceInput,
                    onValueChange = { input ->
                        priceInput = InputSanitizers.sanitizeDecimalAmount(input)
                        priceError = null
                    },
                    label = { Text("Price") },
                    placeholder = { Text("0.00") },
                    prefix = {
                        Text(
                            text = "${currency.symbol} ",
                            style = KartaNumericTextStyles.rowAmount,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    textStyle = KartaNumericTextStyles.rowAmount.copy(color = MaterialTheme.colorScheme.onSurface),
                    singleLine = true,
                    isError = priceError != null,
                    supportingText = priceError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (subscription.billingCycle == BillingCycle.CUSTOM) {
                    OutlinedTextField(
                        value = customDays,
                        onValueChange = { input ->
                            val sanitized = InputSanitizers.sanitizeCustomDays(input)
                            customDays = sanitized
                            customDaysError = null
                            val parsed = sanitized.toIntOrNull()
                            if (parsed != null && parsed in InputSanitizers.MIN_CUSTOM_DAYS..InputSanitizers.MAX_CUSTOM_DAYS) {
                                nextBillingMillis = LocalDate.now(zone)
                                    .plusDays(parsed.toLong())
                                    .atStartOfDay(zone)
                                    .toInstant()
                                    .toEpochMilli()
                            }
                        },
                        label = { Text("Custom Interval (1–365 days)") },
                        singleLine = true,
                        isError = customDaysError != null,
                        supportingText = customDaysError?.let { { Text(it, color = MaterialTheme.colorScheme.error) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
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
            }

            Spacer(modifier = Modifier.height(2.dp))

            if (isEditing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = {
                            isEditing = false
                            priceInput = BigDecimal.valueOf(subscription.amount).stripTrailingZeros().toPlainString()
                            priceError = null
                            nextBillingMillis = subscription.nextBillingTimestamp
                            customDays = (subscription.customIntervalDays ?: 30).toString()
                            customDaysError = null
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            val amountErr = InputSanitizers.validateDecimalAmount(
                                input = priceInput,
                                emptyMessage = "Enter a price"
                            )
                            val parsedDays = customDays.toIntOrNull()
                            val daysErr = if (
                                subscription.billingCycle == BillingCycle.CUSTOM &&
                                (parsedDays == null || parsedDays !in InputSanitizers.MIN_CUSTOM_DAYS..InputSanitizers.MAX_CUSTOM_DAYS)
                            ) {
                                "Enter 1–365 days"
                            } else {
                                null
                            }

                            if (amountErr != null || daysErr != null) {
                                priceError = amountErr
                                customDaysError = daysErr
                                return@Button
                            }

                            onSave(
                                subscription.copy(
                                    amount = priceInput.toDouble(),
                                    nextBillingTimestamp = nextBillingMillis,
                                    customIntervalDays = if (subscription.billingCycle == BillingCycle.CUSTOM) {
                                        parsedDays
                                    } else {
                                        subscription.customIntervalDays
                                    }
                                )
                            )
                            onDismiss()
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
            } else {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            initialSelectedDateMillis = nextBillingMillis.coerceIn(minMillis, maxMillis),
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
                            val selectedDate = Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()
                            if (subscription.billingCycle == BillingCycle.CUSTOM) {
                                val clampedDays = ChronoUnit.DAYS.between(today, selectedDate)
                                    .toInt()
                                    .coerceIn(InputSanitizers.MIN_CUSTOM_DAYS, InputSanitizers.MAX_CUSTOM_DAYS)
                                customDays = clampedDays.toString()
                                customDaysError = null
                                nextBillingMillis = today.plusDays(clampedDays.toLong())
                                    .atStartOfDay(zone)
                                    .toInstant()
                                    .toEpochMilli()
                            } else {
                                val safeDate = if (selectedDate.isBefore(today)) today else selectedDate
                                nextBillingMillis = safeDate.atStartOfDay(zone).toInstant().toEpochMilli()
                            }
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
                onDismiss()
            }
        )
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
