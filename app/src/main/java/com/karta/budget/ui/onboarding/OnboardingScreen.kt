package com.karta.budget.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel,
    isSignedIn: Boolean = false,
    signedInUsername: String = "",
    isReplayMode: Boolean = false,
    onCompleted: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    BackHandler(enabled = isReplayMode || state.currentStep > 0) {
        if (state.currentStep > 0) {
            viewModel.goToStep(state.currentStep - 1)
        } else if (isReplayMode) {
            onCompleted()
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Progress dots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (stepIndex in 0..3) {
                        val isActive = stepIndex == state.currentStep
                        val isCompleted = stepIndex < state.currentStep
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (isActive) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isActive -> MaterialTheme.colorScheme.primary
                                        isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
                                    }
                                )
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = state.currentStep,
                label = "onboarding_step"
            ) { step ->
                when (step) {
                    0 -> OnboardingWelcomeStep(
                        onGetStarted = { viewModel.goToStep(1) },
                        onSkipSetup = {
                            if (isReplayMode) onCompleted() else viewModel.skipSetup(onCompleted)
                        }
                    )

                    1 -> OnboardingQuickSetupStep(
                        state = state,
                        onSelectBudgetCycle = viewModel::selectBudgetCycle,
                        onCustomPaydayDayChange = viewModel::onCustomPaydayDayChange,
                        onStartingCashChange = viewModel::onStartingCashChange,
                        onToggleQuickWallet = viewModel::toggleQuickWallet,
                        onQuickWalletBalanceChange = viewModel::onQuickWalletBalanceChange,
                        onContinue = viewModel::saveQuickSetupAndNext,
                        onSkipStep = { viewModel.goToStep(2) }
                    )

                    2 -> OnboardingCaptureStep(
                        smartCaptureEnabled = state.smartCaptureEnabled,
                        isSaving = state.isSaving,
                        onEnableSmartCapture = viewModel::enableSmartCapture,
                        onFinish = { viewModel.goToStep(3) }
                    )

                    else -> OnboardingBackupStep(
                        isSaving = state.isSaving,
                        isSignedIn = isSignedIn,
                        signedInUsername = signedInUsername,
                        isReplayMode = isReplayMode,
                        onSignInClick = onSignInClick,
                        onContinueOffline = {
                            if (isReplayMode) onCompleted() else viewModel.completeOnboarding(onCompleted)
                        },
                        onReturnToApp = {
                            if (isReplayMode) onCompleted() else viewModel.completeOnboarding(onCompleted)
                        }
                    )
                }
            }
        }
    }
}
