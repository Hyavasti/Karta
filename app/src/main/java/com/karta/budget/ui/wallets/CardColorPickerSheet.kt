package com.karta.budget.ui.wallets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.karta.budget.ui.theme.KartaHairlineBorderWidth

private enum class ColorCustomizationMode(val label: String) {
    PRESET("Preset"),
    SOLID("Solid"),
    GRADIENT("Gradient")
}

@Composable
fun CardColorPickerSheet(
    cardTitle: String,
    cardBadge: String,
    presetTheme: WalletCardTheme,
    initialStartHex: String?,
    initialEndHex: String?,
    initialUseCustom: Boolean,
    onDismiss: () -> Unit,
    onSave: (startHex: String?, endHex: String?, useCustomColor: Boolean) -> Unit
) {
    val initialMode = when {
        !initialUseCustom -> ColorCustomizationMode.PRESET
        initialEndHex.isNullOrBlank() || initialEndHex == initialStartHex -> ColorCustomizationMode.SOLID
        else -> ColorCustomizationMode.GRADIENT
    }

    var mode by remember { mutableStateOf(initialMode) }
    var startColor by remember {
        mutableStateOf(
            WalletCardThemes.parseHexOrNull(initialStartHex)
                ?: presetTheme.gradientColors.firstOrNull()
                ?: Color(0xFF1E7B50)
        )
    }
    var endColor by remember {
        mutableStateOf(
            WalletCardThemes.parseHexOrNull(initialEndHex)
                ?: presetTheme.gradientColors.lastOrNull()
                ?: Color(0xFF114B32)
        )
    }
    var activeStop by remember { mutableIntStateOf(0) } // 0 = start, 1 = end

    val previewStartHex = WalletCardThemes.colorToHex(startColor)
    val previewEndHex = if (mode == ColorCustomizationMode.GRADIENT) {
        WalletCardThemes.colorToHex(endColor)
    } else {
        null
    }
    val previewTheme = WalletCardThemes.resolveCustomOrPreset(
        preset = presetTheme,
        startHex = previewStartHex,
        endHex = previewEndHex,
        useCustomColor = mode != ColorCustomizationMode.PRESET
    )

    Dialog(
        onDismissRequest = onDismiss,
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
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Customize Card Color",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Live mini card preview
                KartaWalletCard(
                    title = cardTitle,
                    balanceText = "₱12,450.00",
                    typeBadge = cardBadge,
                    theme = previewTheme,
                    hideBalance = false,
                    onClick = {},
                    modifier = Modifier.height(140.dp)
                )

                // Mode selector: Preset | Solid | Gradient
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(KartaHairlineBorderWidth, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        ColorCustomizationMode.entries.forEach { option ->
                            val isSelected = option == mode
                            Surface(
                                onClick = { mode = option },
                                shape = CircleShape,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    Color.Transparent
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = option.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (mode == ColorCustomizationMode.PRESET) {
                    Text(
                        text = "Uses Karta's brand-matched preset gradient and pattern for this card.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    if (mode == ColorCustomizationMode.GRADIENT) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GradientStopChip(
                                label = "Start",
                                color = startColor,
                                selected = activeStop == 0,
                                onClick = { activeStop = 0 },
                                modifier = Modifier.weight(1f)
                            )
                            GradientStopChip(
                                label = "End",
                                color = endColor,
                                selected = activeStop == 1,
                                onClick = { activeStop = 1 },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    val currentEditingColor = if (mode == ColorCustomizationMode.GRADIENT && activeStop == 1) {
                        endColor
                    } else {
                        startColor
                    }

                    key(mode, activeStop) {
                        ColorWheelPicker(
                            selectedColor = currentEditingColor,
                            onColorChanged = { picked ->
                                if (mode == ColorCustomizationMode.GRADIENT && activeStop == 1) {
                                    endColor = picked
                                } else {
                                    startColor = picked
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        shape = CircleShape,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                    ) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            when (mode) {
                                ColorCustomizationMode.PRESET -> onSave(null, null, false)
                                ColorCustomizationMode.SOLID -> onSave(
                                    WalletCardThemes.colorToHex(startColor),
                                    null,
                                    true
                                )
                                ColorCustomizationMode.GRADIENT -> onSave(
                                    WalletCardThemes.colorToHex(startColor),
                                    WalletCardThemes.colorToHex(endColor),
                                    true
                                )
                            }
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
                        Text("Apply")
                    }
                }
            }
        }
    }
}

@Composable
private fun GradientStopChip(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else KartaHairlineBorderWidth,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = WalletCardThemes.colorToHex(color),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
