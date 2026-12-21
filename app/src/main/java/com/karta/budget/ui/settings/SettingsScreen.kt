package com.karta.budget.ui.settings

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.domain.validation.InputSanitizers
import com.karta.budget.ui.components.LoadingOverlay
import com.karta.budget.ui.components.ProcessingStatusPill
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth
import com.karta.budget.ui.theme.KartaSuccess
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val LastSyncedFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("MMM d, yyyy · h:mm a", Locale.US)

@Composable
fun SettingsScreen(
    state: SettingsState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAccentColorSelected: (AppAccentColor) -> Unit,
    onCurrencySelected: (AppCurrency) -> Unit,
    onBudgetCycleSelected: (BudgetCycleType, Int?) -> Unit,
    onSmartCaptureToggle: (Boolean) -> Unit,
    onSmartCaptureAutoLogToggle: (Boolean) -> Unit,
    onStartEditProfile: () -> Unit,
    onCancelEditProfile: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onSyncAndSignOut: () -> Unit,
    onSignOutAnyway: () -> Unit,
    onDismissSignOutDialog: () -> Unit,
    onClearTransientMessages: () -> Unit,
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val listState = rememberLazyListState()
    val leftScrollState = rememberScrollState()
    val rightScrollState = rememberScrollState()

    LaunchedEffect(Unit) {
        listState.scrollToItem(0)
        leftScrollState.scrollTo(0)
        rightScrollState.scrollTo(0)
    }

    DisposableEffect(Unit) {
        onDispose { onClearTransientMessages() }
    }

    if (state.showSignOutConfirmDialog) {
        SignOutConfirmDialog(
            isSyncing = state.isSyncing,
            onSyncAndSignOut = onSyncAndSignOut,
            onSignOutAnyway = onSignOutAnyway,
            onDismiss = onDismissSignOutDialog
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTwoPane = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE ||
            maxWidth >= 600.dp

        if (isTwoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .verticalScroll(leftScrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SettingsHeader()
                    ProfileSectionCard(
                        state = state,
                        onStartEditProfile = onStartEditProfile,
                        onCancelEditProfile = onCancelEditProfile,
                        onUsernameChange = onUsernameChange,
                        onSaveProfile = onSaveProfile,
                        onBiometricToggle = onBiometricToggle,
                        onSignOut = onSignOut
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .verticalScroll(rightScrollState),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    CurrencySectionCard(
                        selectedCurrency = state.currency,
                        onCurrencySelected = onCurrencySelected
                    )
                    PaydayCycleSectionCard(
                        selectedCycle = state.budgetCycleType,
                        customDay = state.customPaydayDay,
                        onBudgetCycleSelected = onBudgetCycleSelected
                    )
                    SmartCaptureSettingsCard(
                        enabled = state.smartCaptureEnabled,
                        autoLogEnabled = state.smartCaptureAutoLog,
                        onToggle = onSmartCaptureToggle,
                        onAutoLogToggle = onSmartCaptureAutoLogToggle
                    )
                    AppearanceSectionCard(
                        state = state,
                        onThemeModeSelected = onThemeModeSelected,
                        onAccentColorSelected = onAccentColorSelected
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "settings_header") {
                    SettingsHeader()
                }
                item(key = "settings_profile") {
                    ProfileSectionCard(
                        state = state,
                        onStartEditProfile = onStartEditProfile,
                        onCancelEditProfile = onCancelEditProfile,
                        onUsernameChange = onUsernameChange,
                        onSaveProfile = onSaveProfile,
                        onBiometricToggle = onBiometricToggle,
                        onSignOut = onSignOut
                    )
                }
                item(key = "settings_currency") {
                    CurrencySectionCard(
                        selectedCurrency = state.currency,
                        onCurrencySelected = onCurrencySelected
                    )
                }
                item(key = "settings_payday") {
                    PaydayCycleSectionCard(
                        selectedCycle = state.budgetCycleType,
                        customDay = state.customPaydayDay,
                        onBudgetCycleSelected = onBudgetCycleSelected
                    )
                }
                item(key = "settings_smart_capture") {
                    SmartCaptureSettingsCard(
                        enabled = state.smartCaptureEnabled,
                        autoLogEnabled = state.smartCaptureAutoLog,
                        onToggle = onSmartCaptureToggle,
                        onAutoLogToggle = onSmartCaptureAutoLogToggle
                    )
                }
                item(key = "settings_appearance") {
                    AppearanceSectionCard(
                        state = state,
                        onThemeModeSelected = onThemeModeSelected,
                        onAccentColorSelected = onAccentColorSelected
                    )
                }
            }
        }
        }

        LoadingOverlay(
            visible = state.isSigningOut,
            message = state.signingOutMessage
        )
    }
}

@Composable
private fun SettingsHeader() {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Local profile, currency, theme & accent personalization",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ProfileSectionCard(
    state: SettingsState,
    onStartEditProfile: () -> Unit,
    onCancelEditProfile: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onSaveProfile: () -> Unit,
    onBiometricToggle: (Boolean) -> Unit,
    onSignOut: () -> Unit
) {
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = state.username.ifBlank { "Local Account" },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Stored strictly on this device",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!state.isEditingProfile) {
                    OutlinedButton(
                        onClick = onStartEditProfile,
                        shape = CircleShape,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                    ) {
                        Text(
                            text = if (state.username.isBlank()) "Set Username" else "Edit",
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (state.profileSavedMessage != null && !state.isEditingProfile) {
                Text(
                    text = state.profileSavedMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = KartaSuccess
                )
            }

            AnimatedVisibility(visible = state.isEditingProfile) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = state.usernameDraft,
                        onValueChange = onUsernameChange,
                        label = { Text("Display Name") },
                        placeholder = { Text("Your display name") },
                        singleLine = true,
                        isError = state.displayNameError != null,
                        supportingText = {
                            Text(
                                text = state.displayNameError
                                    ?: "${state.usernameDraft.length}/${InputSanitizers.MAX_USERNAME_LENGTH}",
                                color = if (state.displayNameError != null) {
                                    KartaError
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        },
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onCancelEditProfile) {
                            Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Button(
                            onClick = onSaveProfile,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        ) {
                            Text("Save")
                        }
                    }
                }
            }

            if (!state.isEditingProfile) {
                val lastSyncedText = state.lastSyncedTimestamp?.let { timestamp ->
                    val formatted = Instant.ofEpochMilli(timestamp)
                        .atZone(ZoneId.systemDefault())
                        .format(LastSyncedFormatter)
                    if (state.hasPendingSync) "Last Synced: $formatted · Unsynced changes" else "Last Synced: $formatted"
                } ?: if (state.hasPendingSync) "Last Synced: Never · Unsynced changes" else "Last Synced: Never"

                Text(
                    text = lastSyncedText,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Fingerprint Login",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.isBiometricSupported) {
                                "Unlock Karta with your fingerprint"
                            } else {
                                "Unavailable or not enrolled on this device"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.biometricEnabled && state.isBiometricSupported,
                        onCheckedChange = onBiometricToggle,
                        enabled = state.isBiometricSupported,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                            checkedTrackColor = MaterialTheme.colorScheme.primary
                        )
                    )
                }

                state.syncErrorMessage?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.labelMedium,
                        color = KartaError
                    )
                }

                OutlinedButton(
                    onClick = onSignOut,
                    shape = CircleShape,
                    border = BorderStroke(KartaHairlineBorderWidth, KartaError.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 42.dp)
                ) {
                    Text(
                        text = "Sign Out",
                        color = KartaError
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CurrencySectionCard(
    selectedCurrency: AppCurrency,
    onCurrencySelected: (AppCurrency) -> Unit
) {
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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Currency",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Used across expenses, cards & subscriptions",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppCurrency.entries.forEach { currency ->
                    val isSelected = currency == selectedCurrency
                    Surface(
                        onClick = { onCurrencySelected(currency) },
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .semantics {
                                selected = isSelected
                                contentDescription = "${currency.displayName} (${currency.code})"
                            }
                    ) {
                        Text(
                            text = "${currency.symbol} ${currency.code}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Text(
                text = "Selected: ${selectedCurrency.displayName}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PaydayCycleSectionCard(
    selectedCycle: BudgetCycleType,
    customDay: Int?,
    onBudgetCycleSelected: (BudgetCycleType, Int?) -> Unit
) {
    var customDayInput by remember(customDay) {
        mutableStateOf(customDay?.toString().orEmpty())
    }
    var customDayError by remember { mutableStateOf<String?>(null) }

    val cycleRows = listOf(
        listOf(BudgetCycleType.WEEKLY, BudgetCycleType.BI_MONTHLY),
        listOf(BudgetCycleType.END_OF_MONTH, BudgetCycleType.CUSTOM_DAY)
    )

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
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Payday / Budget Cycle",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Used to calculate Safe-to-Spend Today & upcoming bills",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                cycleRows.forEach { rowCycles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowCycles.forEach { cycle ->
                            val isSelected = selectedCycle == cycle
                            Surface(
                                onClick = {
                                    customDayError = null
                                    if (cycle == BudgetCycleType.CUSTOM_DAY) {
                                        val parsed = customDayInput.toIntOrNull()?.takeIf { it in 1..31 }
                                            ?: customDay
                                            ?: 15
                                        customDayInput = parsed.toString()
                                        onBudgetCycleSelected(cycle, parsed)
                                    } else {
                                        onBudgetCycleSelected(cycle, null)
                                    }
                                },
                                shape = CircleShape,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 40.dp)
                                    .semantics { selected = isSelected }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                                ) {
                                    Text(
                                        text = cycle.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedCycle == BudgetCycleType.CUSTOM_DAY) {
                OutlinedTextField(
                    value = customDayInput,
                    onValueChange = { input ->
                        val sanitized = InputSanitizers.sanitizeDayOfMonth(input)
                        customDayInput = sanitized
                        val parsed = sanitized.toIntOrNull()
                        if (parsed != null && parsed in 1..31) {
                            customDayError = null
                            onBudgetCycleSelected(BudgetCycleType.CUSTOM_DAY, parsed)
                        } else {
                            customDayError = "Enter a day from 1 to 31"
                        }
                    },
                    label = { Text("Payday day of month (1–31)") },
                    placeholder = { Text("e.g. 5, 10, 20") },
                    singleLine = true,
                    isError = customDayError != null,
                    supportingText = customDayError?.let { error ->
                        { Text(text = error, color = KartaError) }
                    },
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
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceSectionCard(
    state: SettingsState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onAccentColorSelected: (AppAccentColor) -> Unit
) {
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Theme Mode",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val isSelected = mode == state.themeMode
                        Surface(
                            onClick = { onThemeModeSelected(mode) },
                            shape = CircleShape,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (isSelected) null else BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 40.dp)
                                .semantics { selected = isSelected }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "App Accent Color",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AccentColorPicker(
                    selectedAccent = state.accentColor,
                    onAccentColorSelected = onAccentColorSelected
                )
            }
        }
    }
}
