package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.auth.CountryDialCode
import com.example.auth.PhoneAuthCountries
import com.example.auth.PhoneAuthStep
import com.example.auth.PhoneAuthUiState
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParkFullRed
import com.example.ui.theme.ParkFullRedBright
import com.example.ui.theme.ParkFullTintDark
import com.example.ui.theme.ParkFullTintLight
import com.example.ui.theme.ParkOpenGreen
import com.example.ui.theme.ParkOpenGreenBright
import com.example.ui.theme.ParkOpenTintDark
import com.example.ui.theme.ParkOpenTintLight
import com.example.ui.theme.UberRouteBlue
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneOtpSignInCard(
    state: PhoneAuthUiState,
    isDark: Boolean,
    glovedHandMode: Boolean,
    title: String = "Sign in with Phone Number",
    subtitle: String = "Fast SMS OTP verification with invisible reCAPTCHA protection.",
    onSelectCountry: (CountryDialCode) -> Unit,
    onPhoneNumberChange: (String) -> Unit,
    onSendOtpClick: () -> Unit,
    onOtpChange: (String) -> Unit,
    onVerifyOtpClick: () -> Unit,
    onResendOtpClick: () -> Unit,
    onEditPhoneNumberClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCountryPicker by remember { mutableStateOf(false) }

    // Allow Android back button to step back cleanly from OTP entry to Phone entry
    BackHandler(enabled = state.step == PhoneAuthStep.VERIFY_OTP && !state.isVerifyingOtp) {
        onEditPhoneNumberClick()
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("phone_otp_sign_in_section"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AnimatedContent(
            targetState = state.step,
            transitionSpec = {
                if (targetState == PhoneAuthStep.VERIFY_OTP) {
                    (slideInHorizontally { it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 3 } + fadeOut())
                } else {
                    (slideInHorizontally { -it / 3 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 3 } + fadeOut())
                }
            },
            label = "phone_auth_step_transition"
        ) { currentStep ->
            when (currentStep) {
                PhoneAuthStep.ENTER_PHONE -> {
                    PhoneEntryStep(
                        state = state,
                        glovedHandMode = glovedHandMode,
                        title = title,
                        subtitle = subtitle,
                        onOpenCountryPicker = { showCountryPicker = true },
                        onPhoneNumberChange = onPhoneNumberChange,
                        onSendOtpClick = onSendOtpClick
                    )
                }

                PhoneAuthStep.VERIFY_OTP -> {
                    OtpVerificationStep(
                        state = state,
                        isDark = isDark,
                        glovedHandMode = glovedHandMode,
                        onOtpChange = onOtpChange,
                        onVerifyOtpClick = onVerifyOtpClick,
                        onResendOtpClick = onResendOtpClick,
                        onEditPhoneNumberClick = onEditPhoneNumberClick
                    )
                }
            }
        }

        // Inline info feedback (e.g. SMS dispatched / resend confirmation)
        state.infoMessage?.let { info ->
            val okFg = if (isDark) ParkOpenGreenBright else ParkOpenGreen
            val okBg = if (isDark) ParkOpenTintDark else ParkOpenTintLight
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(okBg)
                    .border(1.dp, okFg.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .testTag("phone_auth_info_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = okFg,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = info,
                    style = MaterialTheme.typography.bodySmall,
                    color = okFg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Inline error feedback (invalid phone number, wrong code, expired OTP, rate limits)
        state.errorMessage?.let { error ->
            val errFg = if (isDark) ParkFullRedBright else ParkFullRed
            val errBg = if (isDark) ParkFullTintDark else ParkFullTintLight
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(errBg)
                    .border(1.dp, errFg.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .padding(12.dp)
                    .testTag("phone_auth_error_banner"),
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
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = errFg,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showCountryPicker) {
        CountryCodePickerSheet(
            selectedCountry = state.selectedCountry,
            onSelect = { country ->
                onSelectCountry(country)
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false }
        )
    }
}

@Composable
private fun PhoneEntryStep(
    state: PhoneAuthUiState,
    glovedHandMode: Boolean,
    title: String,
    subtitle: String,
    onOpenCountryPicker: () -> Unit,
    onPhoneNumberChange: (String) -> Unit,
    onSendOtpClick: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Country Code Selector + Phone Input Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .height(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !state.isSendingOtp, onClick = onOpenCountryPicker)
                    .testTag("country_code_selector")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = state.selectedCountry.flagEmoji,
                        fontSize = 18.sp
                    )
                    Text(
                        text = state.selectedCountry.dialCode,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Select country code",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            OutlinedTextField(
                value = state.localNumber,
                onValueChange = { raw ->
                    val filtered = raw.filter { it.isDigit() || it == ' ' || it == '-' }.take(16)
                    onPhoneNumberChange(filtered)
                },
                enabled = !state.isSendingOtp,
                placeholder = {
                    Text(
                        text = state.selectedCountry.placeholder,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily)
                    )
                },
                label = { Text("Mobile number") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.SemiBold
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (!state.isSendingOtp) onSendOtpClick()
                    }
                ),
                trailingIcon = {
                    if (state.localNumber.isNotEmpty() && !state.isSendingOtp) {
                        IconButton(onClick = { onPhoneNumberChange("") }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear phone number",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("phone_number_input")
            )
        }

        // Send OTP Primary Button with loading state
        Button(
            onClick = onSendOtpClick,
            enabled = !state.isSendingOtp,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (glovedHandMode) 64.dp else 56.dp)
                .testTag("send_otp_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (state.isSendingOtp) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Sending OTP...",
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Sms,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Send OTP",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Invisible reCAPTCHA anti-spam indicator
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Protected by Firebase invisible reCAPTCHA & Play Integrity",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OtpVerificationStep(
    state: PhoneAuthUiState,
    isDark: Boolean,
    glovedHandMode: Boolean,
    onOtpChange: (String) -> Unit,
    onVerifyOtpClick: () -> Unit,
    onResendOtpClick: () -> Unit,
    onEditPhoneNumberClick: () -> Unit
) {
    val otpFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { otpFocusRequester.requestFocus() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Step 2 Header + Edit Number button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Verify 6-digit OTP",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Sent to ${state.submittedDisplayNumber.ifBlank { state.submittedE164 }}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(
                        enabled = !state.isVerifyingOtp && !state.isResendingOtp,
                        onClick = onEditPhoneNumberClick
                    )
                    .testTag("edit_phone_number_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Edit phone number",
                        tint = UberRouteBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = UberRouteBlue
                    )
                }
            }
        }

        // 6-Digit Uber-style Tactile OTP Boxes
        OtpSixDigitInputField(
            otpCode = state.otpCode,
            enabled = !state.isVerifyingOtp,
            isError = !state.errorMessage.isNullOrBlank(),
            isDark = isDark,
            focusRequester = otpFocusRequester,
            onOtpChange = onOtpChange,
            onDone = {
                if (state.canVerifyOtp) onVerifyOtpClick()
            }
        )

        // Verify Button with loading state
        Button(
            onClick = onVerifyOtpClick,
            enabled = state.canVerifyOtp,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (glovedHandMode) 64.dp else 56.dp)
                .testTag("verify_otp_button"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            if (state.isVerifyingOtp) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Verifying OTP...",
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Verify",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Resend Timer & Resend Action Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (state.isSessionExpired) "Code expired" else "Didn't get the SMS?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (state.resendSecondsRemaining > 0 && !state.isResendingOtp && !state.isSessionExpired) {
                val formattedCountdown = String.format(
                    Locale.US,
                    "00:%02d",
                    state.resendSecondsRemaining
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.testTag("otp_resend_timer")
                ) {
                    Text(
                        text = "Resend in $formattedCountdown",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                TextButton(
                    onClick = onResendOtpClick,
                    enabled = state.canResendOtp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("resend_otp_button")
                ) {
                    if (state.isResendingOtp) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = UberRouteBlue
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Resending...",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = UberRouteBlue
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = UberRouteBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Resend OTP",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = UberRouteBlue
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OtpSixDigitInputField(
    otpCode: String,
    enabled: Boolean,
    isError: Boolean,
    isDark: Boolean,
    focusRequester: FocusRequester,
    onOtpChange: (String) -> Unit,
    onDone: () -> Unit
) {
    val errColor = if (isDark) ParkFullRedBright else ParkFullRed

    BasicTextField(
        value = TextFieldValue(text = otpCode, selection = TextRange(otpCode.length)),
        onValueChange = { fieldValue ->
            val clean = fieldValue.text.filter(Char::isDigit).take(6)
            onOtpChange(clean)
        },
        enabled = enabled,
        singleLine = true,
        cursorBrush = SolidColor(UberRouteBlue),
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.NumberPassword,
            imeAction = ImeAction.Done
        ),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(focusRequester)
            .testTag("otp_code_input"),
        decorationBox = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(6) { index ->
                    val char = otpCode.getOrNull(index)?.toString().orEmpty()
                    val isFocusedCell = enabled && (index == otpCode.length || (otpCode.length == 6 && index == 5))
                    val borderColor = when {
                        isError -> errColor
                        isFocusedCell -> UberRouteBlue
                        char.isNotEmpty() -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.outline
                    }
                    val borderWidth = if (isFocusedCell || isError) 2.dp else 1.dp

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (char.isNotEmpty()) {
                                    MaterialTheme.colorScheme.surface
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .border(borderWidth, borderColor, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (char.isNotEmpty()) {
                            Text(
                                text = char,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        } else if (isFocusedCell) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(22.dp)
                                    .background(UberRouteBlue)
                            )
                        }
                    }
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountryCodePickerSheet(
    selectedCountry: CountryDialCode,
    onSelect: (CountryDialCode) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }

    val filteredCountries = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            PhoneAuthCountries.all
        } else {
            PhoneAuthCountries.all.filter { country ->
                country.name.contains(q, ignoreCase = true) ||
                    country.dialCode.contains(q, ignoreCase = true) ||
                    country.isoCode.contains(q, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("country_picker_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Select Country Code",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search country or code (+91, +1...)") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("country_picker_search")
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredCountries, key = { it.isoCode }) { country ->
                    val isSelected = country.isoCode == selectedCountry.isoCode
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.surface
                                }
                            )
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                                },
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(country) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("country_option_${country.isoCode.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = country.flagEmoji, fontSize = 20.sp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = country.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = country.isoCode,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = country.dialCode,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = "Selected",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
