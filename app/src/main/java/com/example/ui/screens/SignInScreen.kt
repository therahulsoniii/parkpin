package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.auth.CountryDialCode
import com.example.auth.findPhoneAuthActivity
import com.example.auth.onGoogleSignInClicked
import com.example.ui.ParkPinUiState
import com.example.ui.components.PhoneOtpSignInCard
import com.example.ui.components.UberSecondaryButton
import com.example.ui.components.isDarkModeActive
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParkFullRed
import com.example.ui.theme.ParkFullRedBright
import com.example.ui.theme.ParkFullTintDark
import com.example.ui.theme.ParkFullTintLight
import com.example.ui.theme.ParkOpenGreen
import com.example.ui.theme.ParkOpenGreenBright
import com.example.ui.theme.UberRouteBlue
import com.google.firebase.auth.FirebaseUser

/**
 * Full-screen startup gate shown briefly while persisted Firebase Auth & DataStore session state loads.
 * Prevents any premature flash of the main navigation shell or login screen.
 */
@Composable
fun StartupAuthLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("startup_auth_loading_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalParking,
                    contentDescription = "ParkPin Campus",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(40.dp)
                )
            }
            Text(
                text = "ParkPin Campus",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            CircularProgressIndicator(
                modifier = Modifier.size(28.dp),
                strokeWidth = 3.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Restoring your session...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Standalone full-screen Uber-style authentication screen displayed before accessing the main app
 * whenever no persisted Firebase Auth or Guest session exists.
 */
@Composable
fun SignInScreen(
    uiState: ParkPinUiState,
    onGoogleSignInSuccess: (FirebaseUser?) -> Unit,
    onGoogleSignInError: (String) -> Unit,
    onClearAuthError: () -> Unit,
    onSelectPhoneCountry: (CountryDialCode) -> Unit,
    onPhoneNumberChange: (String) -> Unit,
    onSendPhoneOtp: (Activity) -> Unit,
    onPhoneOtpChange: (String) -> Unit,
    onVerifyPhoneOtp: () -> Unit,
    onResendPhoneOtp: (Activity) -> Unit,
    onEditPhoneNumber: () -> Unit,
    onPhoneAuthError: (String) -> Unit,
    onContinueAsGuest: (String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isDark = isDarkModeActive(uiState.settings.displayMode)
    val gloved = uiState.settings.glovedHandMode

    var isGoogleLoading by remember { mutableStateOf(false) }
    var guestNameInput by remember(uiState.settings.guestDisplayName) {
        mutableStateOf(
            uiState.settings.guestDisplayName.takeIf { it != "Guest Rider" }.orEmpty()
        )
    }

    fun canSwitchMethod(): Boolean {
        val phone = uiState.phoneAuthState
        if (isGoogleLoading || phone.isVerifyingOtp) return false
        onEditPhoneNumber()
        return true
    }

    fun triggerInteractiveGoogleSignIn() {
        if (!canSwitchMethod()) return
        onClearAuthError()
        isGoogleLoading = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { user ->
                isGoogleLoading = false
                onGoogleSignInSuccess(user)
            },
            onAuthCancelled = {
                isGoogleLoading = false
            },
            onAuthError = { msg ->
                isGoogleLoading = false
                onGoogleSignInError(msg)
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("standalone_sign_in_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Uber-style High-Contrast Brand Hero
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TwoWheeler,
                            contentDescription = "ParkPin Campus",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    Column {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = (if (isDark) ParkOpenGreenBright else ParkOpenGreen).copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "LPU CAMPUS PARKING",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (isDark) ParkOpenGreenBright else ParkOpenGreen,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Sign in to ParkPin",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
                Text(
                    text = "Save your two-wheeler bay offline, follow the live walk-back compass, and keep your session signed in across restarts.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 2. Primary Authentication Card (Phone SMS OTP + Google + Guest)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("sign_in_main_card")
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Two-Step Phone Number + SMS OTP Flow
                    PhoneOtpSignInCard(
                        state = uiState.phoneAuthState,
                        isDark = isDark,
                        glovedHandMode = gloved,
                        title = "Continue with Phone",
                        subtitle = "Verify with a 6-digit SMS OTP powered by Firebase Authentication.",
                        onSelectCountry = onSelectPhoneCountry,
                        onPhoneNumberChange = onPhoneNumberChange,
                        onSendOtpClick = request@{
                            if (isGoogleLoading) return@request
                            val activity = context.findPhoneAuthActivity()
                            if (activity != null) {
                                onSendPhoneOtp(activity)
                            } else {
                                onPhoneAuthError("Unable to launch phone verification from current screen.")
                            }
                        },
                        onOtpChange = onPhoneOtpChange,
                        onVerifyOtpClick = { if (!isGoogleLoading) onVerifyPhoneOtp() },
                        onResendOtpClick = request@{
                            if (isGoogleLoading) return@request
                            val activity = context.findPhoneAuthActivity()
                            if (activity != null) {
                                onResendPhoneOtp(activity)
                            } else {
                                onPhoneAuthError("Unable to resend OTP from current screen.")
                            }
                        },
                        onEditPhoneNumberClick = onEditPhoneNumber
                    )

                    SignInOrDivider()

                    // Real-Time Google Sign-In Button
                    GoogleSignInPrimaryButton(
                        label = "Continue with Google",
                        isLoading = isGoogleLoading,
                        glovedHandMode = gloved,
                        onClick = ::triggerInteractiveGoogleSignIn
                    )

                    // Inline Google Sign-In Error Banner
                    uiState.authError?.let { errorMsg ->
                        val errFg = if (isDark) ParkFullRedBright else ParkFullRed
                        val errBg = if (isDark) ParkFullTintDark else ParkFullTintLight
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(errBg)
                                .border(1.dp, errFg.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                                .testTag("google_auth_error_banner"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = errFg,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = errFg,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    SignInOrDivider()

                    // Persistent Offline Guest Access
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = guestNameInput,
                            onValueChange = { guestNameInput = it },
                            label = { Text("Rider Name for Guest Mode (optional)") },
                            placeholder = { Text("e.g. Rohan Verma") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_name_input")
                        )

                        UberSecondaryButton(
                            text = "Continue as Guest",
                            onClick = {
                                if (canSwitchMethod()) onContinueAsGuest(
                                    guestNameInput.ifBlank { "Guest Rider" },
                                    uiState.settings.guestVehicleName
                                )
                            },
                            icon = Icons.Filled.PersonOutline,
                            glovedHandMode = gloved,
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "continue_as_guest_button"
                        )
                    }
                }
            }

            Text(
                text = "Your login or guest session stays saved on this device until you choose Log Out in the Account tab.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun SignInOrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        )
        Text(
            text = "or",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun GoogleSignInPrimaryButton(
    label: String,
    isLoading: Boolean,
    glovedHandMode: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        enabled = !isLoading,
        modifier = Modifier
            .fillMaxWidth()
            .height(if (glovedHandMode) 64.dp else 56.dp)
            .testTag("google_sign_in_button"),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onSurface,
                strokeWidth = 2.5.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Signing in with Google...",
                style = MaterialTheme.typography.labelLarge
            )
        } else {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "G",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = UberRouteBlue
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
