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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import com.karta.budget.ui.theme.KartaError
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

private val KartaEmerald = Color(0xFF1B6B46)
private val AuthFeatureHighlights = listOf("Card Limits", "Smart Tracking")

@OptIn(ExperimentalLayoutApi::class)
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
    val isSubmitEnabled = !state.isLoading && state.remainingLockSeconds == 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.karta_icon),
                    contentDescription = "Karta",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (state.isQuickUnlock) "Welcome back" else "Karta",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = if (state.isQuickUnlock) {
                            "@${state.rememberedUsername}"
                        } else {
                            "Smart card limits, cash & expense control"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                if (!state.isQuickUnlock) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuthFeatureHighlights.forEach { feature ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = feature,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (state.isQuickUnlock) {
                        Text(
                            text = "Enter your PIN to unlock Karta.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        QuickPinPad(
                            pin = state.pin,
                            isLoading = state.isLoading,
                            isLocked = state.remainingLockSeconds > 0,
                            hasError = state.pinError != null || state.remainingLockSeconds > 0,
                            onDigitClick = onPinDigitClick,
                            onBackspaceClick = onPinBackspaceClick,
                            onSubmitClick = onSubmit
                        )

                        if (state.remainingLockSeconds > 0) {
                            Text(
                                text = "Too many failed attempts. Try again in ${state.remainingLockSeconds}s",
                                style = MaterialTheme.typography.labelMedium,
                                color = KartaError,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            val quickError = state.pinError ?: state.errorMessage
                            quickError?.let { error ->
                                Text(
                                    text = error,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KartaError,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    } else {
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

                        Text(
                            text = if (state.mode == AuthMode.LOGIN) {
                                "Sign in with your username and PIN to access your account."
                            } else {
                                "Choose a unique username and 4–6 digit PIN to create your account."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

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
                                Text(
                                    if (state.mode == AuthMode.LOGIN) "PIN" else "PIN (4–6 digits)"
                                )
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
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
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

            if (state.isQuickUnlock) {
                TextButton(
                    onClick = onSwitchAccount,
                    enabled = !state.isLoading,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = "Switch account",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
