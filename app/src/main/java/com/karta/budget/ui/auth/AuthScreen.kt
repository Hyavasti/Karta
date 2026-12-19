package com.karta.budget.ui.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.karta.budget.R
import com.karta.budget.ui.components.ProcessingStatusPill
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

private val KartaEmerald = Color(0xFF1B6B46)
private val EmeraldErrorTint = Color(0xFFFFB4AB)

@Composable
fun AuthScreen(
    state: AuthUiState,
    onModeSelected: (AuthMode) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onPinDigitClick: (Char) -> Unit,
    onPinBackspaceClick: () -> Unit,
    onConfirmPinChange: (String) -> Unit,
    onTogglePinVisibility: () -> Unit,
    onToggleConfirmPinVisibility: () -> Unit,
    onRememberMeChange: (Boolean) -> Unit,
    onSwitchAccount: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showHelpDialog by remember { mutableStateOf(false) }

    if (state.isQuickUnlock) {
        QuickPinUnlockLayout(
            state = state,
            onPinDigitClick = onPinDigitClick,
            onPinBackspaceClick = onPinBackspaceClick,
            onSwitchAccount = onSwitchAccount,
            onNeedHelpClick = { showHelpDialog = true },
            modifier = modifier
        )
    } else {
        FullAuthLayout(
            state = state,
            onModeSelected = onModeSelected,
            onUsernameChange = onUsernameChange,
            onPinChange = onPinChange,
            onConfirmPinChange = onConfirmPinChange,
            onTogglePinVisibility = onTogglePinVisibility,
            onToggleConfirmPinVisibility = onToggleConfirmPinVisibility,
            onRememberMeChange = onRememberMeChange,
            onSubmit = onSubmit,
            modifier = modifier
        )
    }

    if (showHelpDialog) {
        AlertDialog(
            onDismissRequest = { showHelpDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Need Help?") },
            text = {
                Text(
                    text = "Enter your 4-digit PIN to unlock your Karta account. If you want to log in with a different username, tap Switch Account.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                TextButton(onClick = { showHelpDialog = false }) {
                    Text("Got it", color = KartaEmerald)
                }
            }
        )
    }
}

@Composable
private fun QuickPinUnlockLayout(
    state: AuthUiState,
    onPinDigitClick: (Char) -> Unit,
    onPinBackspaceClick: () -> Unit,
    onSwitchAccount: () -> Unit,
    onNeedHelpClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPinError = state.pinError != null || state.errorMessage != null || state.remainingLockSeconds > 0
    val keypadEnabled = !state.isLoading && state.remainingLockSeconds == 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KartaEmerald)
    ) {
        // Top Emerald Hero (~52% height)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.52f)
                .statusBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.karta_icon),
                    contentDescription = "Karta",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Text(
                    text = "Karta",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White
                )
            }

            Surface(
                onClick = { if (!state.isLoading) onSwitchAccount() },
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "@${state.rememberedUsername}",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Switch account",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Enter your 4-digit PIN",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )

                PinDotIndicator(
                    pinLength = state.pin.length,
                    hasError = hasPinError,
                    isLoading = state.isLoading,
                    errorTrigger = state.errorTrigger
                )

                when {
                    state.isLoading -> {
                        ProcessingStatusPill(
                            text = state.loadingStatusText,
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                            borderColor = Color.White.copy(alpha = 0.25f)
                        )
                    }

                    state.remainingLockSeconds > 0 -> {
                        Text(
                            text = "Too many attempts. Try again in ${state.remainingLockSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldErrorTint,
                            textAlign = TextAlign.Center
                        )
                    }

                    state.pinError != null || state.errorMessage != null -> {
                        Text(
                            text = state.pinError ?: state.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldErrorTint,
                            textAlign = TextAlign.Center
                        )
                    }

                    else -> {
                        Text(
                            text = "Never share your PIN with anyone.",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Bottom Numeric Keypad Sheet (~48% height)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.48f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    NumericPinPad(
                        enabled = keypadEnabled,
                        canBackspace = state.pin.isNotEmpty(),
                        onDigitClick = onPinDigitClick,
                        onBackspaceClick = onPinBackspaceClick
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onSwitchAccount,
                        enabled = !state.isLoading
                    ) {
                        Text(
                            text = "Switch Account",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    TextButton(
                        onClick = onNeedHelpClick,
                        enabled = !state.isLoading
                    ) {
                        Text(
                            text = "Need Help?",
                            style = MaterialTheme.typography.labelLarge,
                            color = KartaEmerald
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FullAuthLayout(
    state: AuthUiState,
    onModeSelected: (AuthMode) -> Unit,
    onUsernameChange: (String) -> Unit,
    onPinChange: (String) -> Unit,
    onConfirmPinChange: (String) -> Unit,
    onTogglePinVisibility: () -> Unit,
    onToggleConfirmPinVisibility: () -> Unit,
    onRememberMeChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSubmitEnabled = !state.isLoading && state.remainingLockSeconds == 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(KartaEmerald)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Top Emerald Brand Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.karta_icon),
                contentDescription = "Karta",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(14.dp))
            )
            Text(
                text = "Karta",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White
            )
            Text(
                text = if (state.mode == AuthMode.LOGIN) {
                    "Enter your 4-digit PIN to sign in"
                } else {
                    "Create your 4-digit PIN"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }

        // Bottom Form Sheet
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AuthMode.entries.forEach { mode ->
                                val isSelected = mode == state.mode
                                val pillColor by animateColorAsState(
                                    targetValue = if (isSelected) KartaEmerald else Color.Transparent,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "auth_mode_pill"
                                )
                                val textColor by animateColorAsState(
                                    targetValue = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    animationSpec = tween(durationMillis = 180),
                                    label = "auth_mode_text"
                                )

                                Surface(
                                    onClick = { if (!state.isLoading) onModeSelected(mode) },
                                    shape = CircleShape,
                                    color = pillColor,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .semantics { selected = isSelected }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = textColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = state.username,
                        onValueChange = onUsernameChange,
                        enabled = !state.isLoading,
                        label = { Text("Username") },
                        placeholder = { Text("e.g. moki") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        isError = state.usernameError != null,
                        supportingText = state.usernameError?.let { error ->
                            { Text(text = error, color = KartaError) }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KartaEmerald,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            errorBorderColor = KartaError,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = state.pin,
                        onValueChange = onPinChange,
                        enabled = !state.isLoading,
                        label = {
                            Text(if (state.mode == AuthMode.LOGIN) "PIN" else "4-digit PIN")
                        },
                        placeholder = { Text("••••") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = onTogglePinVisibility) {
                                Icon(
                                    imageVector = if (state.isPinVisible) {
                                        Icons.Rounded.VisibilityOff
                                    } else {
                                        Icons.Rounded.Visibility
                                    },
                                    contentDescription = if (state.isPinVisible) "Hide PIN" else "Show PIN",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        isError = state.pinError != null,
                        supportingText = state.pinError?.let { error ->
                            { Text(text = error, color = KartaError) }
                        },
                        singleLine = true,
                        visualTransformation = if (state.isPinVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.NumberPassword,
                            imeAction = if (state.mode == AuthMode.SIGN_UP) ImeAction.Next else ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (state.mode == AuthMode.LOGIN && isSubmitEnabled) onSubmit() }
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KartaEmerald,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            errorBorderColor = KartaError,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (state.mode == AuthMode.SIGN_UP) {
                        OutlinedTextField(
                            value = state.confirmPin,
                            onValueChange = onConfirmPinChange,
                            enabled = !state.isLoading,
                            label = { Text("Confirm PIN") },
                            placeholder = { Text("••••") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = onToggleConfirmPinVisibility) {
                                    Icon(
                                        imageVector = if (state.isConfirmPinVisible) {
                                            Icons.Rounded.VisibilityOff
                                        } else {
                                            Icons.Rounded.Visibility
                                        },
                                        contentDescription = if (state.isConfirmPinVisible) "Hide Confirm PIN" else "Show Confirm PIN",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            isError = state.confirmPinError != null,
                            supportingText = state.confirmPinError?.let { error ->
                                { Text(text = error, color = KartaError) }
                            },
                            singleLine = true,
                            visualTransformation = if (state.isConfirmPinVisible) {
                                VisualTransformation.None
                            } else {
                                PasswordVisualTransformation()
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { if (isSubmitEnabled) onSubmit() }
                            ),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = KartaEmerald,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                errorBorderColor = KartaError,
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !state.isLoading) {
                                onRememberMeChange(!state.rememberMe)
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = state.rememberMe,
                            onCheckedChange = onRememberMeChange,
                            enabled = !state.isLoading,
                            colors = CheckboxDefaults.colors(
                                checkedColor = KartaEmerald,
                                checkmarkColor = Color.White
                            )
                        )
                        Text(
                            text = "Remember me",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (state.remainingLockSeconds > 0) {
                        Text(
                            text = "Too many failed attempts. Try again in ${state.remainingLockSeconds}s",
                            style = MaterialTheme.typography.labelMedium,
                            color = KartaError
                        )
                    } else {
                        state.errorMessage?.let { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.labelMedium,
                                color = KartaError
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Button(
                        onClick = onSubmit,
                        enabled = isSubmitEnabled,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = KartaEmerald,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        if (state.isLoading) {
                            ProcessingStatusPill(
                                text = state.loadingStatusText,
                                containerColor = Color.Transparent,
                                contentColor = Color.White,
                                borderColor = null
                            )
                        } else {
                            Text(
                                text = if (state.mode == AuthMode.LOGIN) "Sign In" else "Create Account",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
