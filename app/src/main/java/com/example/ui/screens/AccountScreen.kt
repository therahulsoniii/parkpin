package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.signOutGoogleAccount
import com.example.data.AuthSessionMode
import com.example.data.CloudSpotRecord
import com.example.data.DisplayMode
import com.example.data.LpuCampusData
import com.example.ui.ParkPinUiState
import com.example.ui.components.GlovedQuickChip
import com.example.ui.components.UberPrimaryButton
import com.example.ui.components.isDarkModeActive
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParkAmber
import com.example.ui.theme.ParkAmberBright
import com.example.ui.theme.ParkAmberTintDark
import com.example.ui.theme.ParkAmberTintLight
import com.example.ui.theme.ParkFullRed
import com.example.ui.theme.ParkFullRedBright
import com.example.ui.theme.ParkFullTintDark
import com.example.ui.theme.ParkFullTintLight
import com.example.ui.theme.ParkOpenGreen
import com.example.ui.theme.ParkOpenGreenBright
import com.example.ui.theme.ParkOpenTintDark
import com.example.ui.theme.ParkOpenTintLight

/**
 * Signed-in Account tab displaying logged-in user details, vehicle profile, cloud-synced log,
 * Offline & Display Settings, campus guard quick-dial, and a Log Out button that clears the
 * persisted session and returns immediately to the standalone startup login screen.
 */
@Composable
fun AccountScreen(
    uiState: ParkPinUiState,
    onBeforeCloudSignOut: () -> Unit,
    onCloudSignOutComplete: () -> Unit,
    onLogoutGuestSession: () -> Unit,
    onSaveVehicleAndRole: (String, String) -> Unit,
    onDialGuard: (String) -> Unit,
    onSetDisplayMode: (DisplayMode) -> Unit,
    onSetOfflineMap: (Boolean) -> Unit,
    onSetGlovedHandMode: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val isDark = isDarkModeActive(uiState.settings.displayMode)
    val gloved = uiState.settings.glovedHandMode

    var isLoggingOut by remember { mutableStateOf(false) }
    var vehicleInput by remember(uiState.effectiveVehicleName) {
        mutableStateOf(uiState.effectiveVehicleName)
    }
    var roleInput by remember(uiState.effectiveCampusRole) {
        mutableStateOf(uiState.effectiveCampusRole)
    }

    LaunchedEffect(uiState.effectiveVehicleName, uiState.effectiveCampusRole) {
        vehicleInput = uiState.effectiveVehicleName
        roleInput = uiState.effectiveCampusRole
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .testTag("account_screen_list"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Logged-in User Profile Header
        item {
            UberAccountHeaderCard(
                uiState = uiState,
                isDark = isDark
            )
        }

        // 2. Logged-in Session Details Card (No sign-in form)
        item {
            LoggedInDetailsCard(
                uiState = uiState,
                isDark = isDark
            )
        }

        // 3. Rider Vehicle & Campus Role Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TwoWheeler,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Column {
                            Text(
                                text = "My Two-Wheeler Profile",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (uiState.authSessionMode.isCloudAuthenticated) {
                                    "Synced in real time to your verified cloud account"
                                } else {
                                    "Saved locally on this device for your Guest session"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = vehicleInput,
                        onValueChange = { vehicleInput = it },
                        label = { Text("Scooter / Bike Model (e.g. Honda Activa 6G)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("account_vehicle_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlovedQuickChip(
                            label = "Student Rider",
                            selected = roleInput == "STUDENT",
                            glovedHandMode = gloved,
                            onClick = { roleInput = "STUDENT" },
                            modifier = Modifier.weight(1f),
                            testTag = "role_student_chip"
                        )
                        GlovedQuickChip(
                            label = "Faculty / Staff",
                            selected = roleInput == "STAFF",
                            glovedHandMode = gloved,
                            onClick = { roleInput = "STAFF" },
                            modifier = Modifier.weight(1f),
                            testTag = "role_staff_chip"
                        )
                    }

                    UberPrimaryButton(
                        text = if (uiState.authSessionMode.isCloudAuthenticated) {
                            "Save & Sync Profile"
                        } else {
                            "Save Rider Profile"
                        },
                        onClick = { onSaveVehicleAndRole(vehicleInput, roleInput) },
                        icon = Icons.Filled.CheckCircle,
                        glovedHandMode = gloved,
                        testTag = "save_profile_button"
                    )
                }
            }
        }

        // 4. Offline & Display Settings Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("offline_display_settings_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Contrast,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Column {
                            Text(
                                text = "Offline & Display Settings",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "High-contrast readability for sunlight & dusk",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DisplayMode.entries.forEach { mode ->
                            GlovedQuickChip(
                                label = mode.label,
                                selected = uiState.settings.displayMode == mode,
                                glovedHandMode = gloved,
                                onClick = { onSetDisplayMode(mode) },
                                modifier = Modifier.weight(1f),
                                testTag = "display_mode_${mode.name.lowercase()}"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = ParkAmber
                            )
                            Column {
                                Text(
                                    text = "Offline Campus Map",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (uiState.hasValidMapsApiKey) {
                                        "Use zero-data LPU vector map"
                                    } else {
                                        "Active · Add MAPS_API_KEY in Secrets for live Google tiles"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = uiState.settings.forceOfflineMap || !uiState.hasValidMapsApiKey,
                            enabled = uiState.hasValidMapsApiKey,
                            onCheckedChange = onSetOfflineMap,
                            modifier = Modifier.testTag("offline_map_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = ParkOpenGreen
                            )
                            Column {
                                Text(
                                    text = "Gloved-Hand Large Targets",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "64dp primary buttons for 1-handed helmet use",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = gloved,
                            onCheckedChange = onSetGlovedHandMode,
                            modifier = Modifier.testTag("gloved_hand_switch")
                        )
                    }
                }
            }
        }

        // 5. Real-Time Cloud-Synced Parking History (visible for Google & Phone verified users)
        if (uiState.authSessionMode.isCloudAuthenticated) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Cloud-Synced Parking Log",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            if (uiState.cloudSpots.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Your saved LPU parking bays will appear here in real time whenever you park while signed in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(uiState.cloudSpots, key = { it.id.ifBlank { "${it.lotId}_${it.zoneCode}" } }) { record ->
                    CloudSpotHistoryRow(record = record, isDark = isDark)
                }
            }
        }

        // 6. Campus Guard Quick-Dial
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "LPU Parking Guard Posts",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    LpuCampusData.guardContacts.forEach { contact ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { onDialGuard(contact.phoneNumber) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("account_call_${contact.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = contact.postName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${contact.lotName} · ${contact.hours}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Call,
                                contentDescription = "Call ${contact.postName}",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // 7. Prominent Log Out Button (clears saved session & returns to standalone startup Sign-In)
        item {
            val logoutFg = if (isDark) ParkFullRedBright else ParkFullRed
            val logoutBg = if (isDark) ParkFullTintDark else ParkFullTintLight

            Button(
                onClick = {
                    if (!isLoggingOut) {
                        isLoggingOut = true
                        if (uiState.authSessionMode.isCloudAuthenticated) {
                            signOutGoogleAccount(
                                credentialManager = credentialManager,
                                scope = scope,
                                onBeforeSignOut = onBeforeCloudSignOut,
                                onSignOutComplete = {
                                    isLoggingOut = false
                                    onCloudSignOutComplete()
                                }
                            )
                        } else {
                            isLoggingOut = false
                            onLogoutGuestSession()
                        }
                    }
                },
                enabled = !isLoggingOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (gloved) 64.dp else 56.dp)
                    .testTag("account_logout_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = logoutBg,
                    contentColor = logoutFg
                ),
                border = BorderStroke(1.dp, logoutFg.copy(alpha = 0.4f))
            ) {
                if (isLoggingOut) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = logoutFg,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Logging out...",
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Log Out",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(10.dp)) }
    }
}

@Composable
private fun LoggedInDetailsCard(
    uiState: ParkPinUiState,
    isDark: Boolean
) {
    val (icon, statusTitle, statusSubtitle, methodLabel, accountIdentifier, fg, bg) = when (uiState.authSessionMode) {
        AuthSessionMode.GOOGLE -> SessionDetailsVisual(
            icon = Icons.Filled.CloudDone,
            statusTitle = "Google Account Active · Real-Time Sync",
            statusSubtitle = "Your session stays signed in across app restarts and device reboots.",
            methodLabel = "Google Sign-In",
            accountIdentifier = uiState.googleUser?.email?.ifBlank { "Google Account" } ?: "Google Account",
            fg = if (isDark) ParkOpenGreenBright else ParkOpenGreen,
            bg = if (isDark) ParkOpenTintDark else ParkOpenTintLight
        )

        AuthSessionMode.PHONE -> SessionDetailsVisual(
            icon = Icons.Filled.PhoneAndroid,
            statusTitle = "Phone Account Active · Real-Time Sync",
            statusSubtitle = "Verified via Firebase SMS OTP and kept signed in on this device.",
            methodLabel = "Phone SMS OTP",
            accountIdentifier = uiState.googleUser?.phoneNumber?.ifBlank { "Verified Phone" } ?: "Verified Phone",
            fg = if (isDark) ParkOpenGreenBright else ParkOpenGreen,
            bg = if (isDark) ParkOpenTintDark else ParkOpenTintLight
        )

        else -> SessionDetailsVisual(
            icon = Icons.Filled.PersonOutline,
            statusTitle = "Guest Session Active · Saved Locally",
            statusSubtitle = "Stored on this device across restarts. Log out anytime to sign in with Phone or Google.",
            methodLabel = "Guest Mode (Offline)",
            accountIdentifier = uiState.effectiveDisplayName,
            fg = if (isDark) ParkAmberBright else ParkAmber,
            bg = if (isDark) ParkAmberTintDark else ParkAmberTintLight
        )
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("account_logged_in_details_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(24.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = statusTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = fg
                    )
                    Text(
                        text = statusSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

            DetailKeyValueRow(label = "Sign-In Method", value = methodLabel)
            DetailKeyValueRow(label = "Account", value = accountIdentifier)
            DetailKeyValueRow(
                label = "Campus Role",
                value = if (uiState.effectiveCampusRole == "STAFF") "Faculty / Staff" else "Student Rider"
            )
            DetailKeyValueRow(
                label = "Vehicle",
                value = uiState.effectiveVehicleName.ifBlank { "Two-Wheeler" }
            )
        }
    }
}

private data class SessionDetailsVisual(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val statusTitle: String,
    val statusSubtitle: String,
    val methodLabel: String,
    val accountIdentifier: String,
    val fg: androidx.compose.ui.graphics.Color,
    val bg: androidx.compose.ui.graphics.Color
)

@Composable
private fun DetailKeyValueRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UberAccountHeaderCard(
    uiState: ParkPinUiState,
    isDark: Boolean
) {
    val (badgeText, badgeFg, badgeBg) = when (uiState.authSessionMode) {
        AuthSessionMode.GOOGLE -> Triple(
            "GOOGLE VERIFIED",
            if (isDark) ParkOpenGreenBright else ParkOpenGreen,
            if (isDark) ParkOpenTintDark else ParkOpenTintLight
        )
        AuthSessionMode.PHONE -> Triple(
            "PHONE VERIFIED",
            if (isDark) ParkOpenGreenBright else ParkOpenGreen,
            if (isDark) ParkOpenTintDark else ParkOpenTintLight
        )
        AuthSessionMode.GUEST -> Triple(
            "GUEST SESSION",
            if (isDark) ParkAmberBright else ParkAmber,
            if (isDark) ParkAmberTintDark else ParkAmberTintLight
        )
        AuthSessionMode.SIGNED_OUT -> Triple(
            "NOT SIGNED IN",
            MaterialTheme.colorScheme.onSurfaceVariant,
            MaterialTheme.colorScheme.surfaceVariant
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = uiState.effectiveDisplayName,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val secondaryIdentity = when (uiState.authSessionMode) {
                AuthSessionMode.GOOGLE -> uiState.googleUser?.email.orEmpty()
                AuthSessionMode.PHONE -> uiState.googleUser?.phoneNumber.orEmpty()
                    .takeIf { it != uiState.effectiveDisplayName }
                    .orEmpty()
                else -> ""
            }
            if (secondaryIdentity.isNotBlank()) {
                Text(
                    text = secondaryIdentity,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, badgeFg.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.authSessionMode.isCloudAuthenticated) {
                                Icons.Filled.VerifiedUser
                            } else {
                                Icons.Filled.AccountCircle
                            },
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = badgeFg
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        val photoUrl = uiState.googleUser?.photoUrl
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = "Google account profile picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
            )
        } else {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (uiState.authSessionMode == AuthSessionMode.PHONE) {
                        Icons.Filled.PhoneAndroid
                    } else {
                        Icons.Filled.AccountCircle
                    },
                    contentDescription = "Rider avatar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
    }
}

@Composable
private fun CloudSpotHistoryRow(
    record: CloudSpotRecord,
    isDark: Boolean
) {
    val isActive = record.status == "ACTIVE"
    val fg = if (isActive) {
        if (isDark) ParkOpenGreenBright else ParkOpenGreen
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${record.lotName} · Row ${record.zoneCode}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = listOf(record.landmarkChip, record.note)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { "Cloud-synced spot" }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = fg.copy(alpha = 0.14f)
            ) {
                Text(
                    text = record.status,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = fg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
