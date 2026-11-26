package com.example.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.LocalParking
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.attemptAutoSignIn
import com.example.data.AppTab
import com.example.data.AuthSessionMode
import com.example.data.LpuCampusData
import com.example.data.PhotoFileHelper
import com.example.ui.components.PoleQrScannerDialog
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.FindScreen
import com.example.ui.screens.LotsScreen
import com.example.ui.screens.ParkScreen
import com.example.ui.screens.SignInScreen
import com.example.ui.screens.StartupAuthLoadingScreen
import com.example.ui.theme.ParkAmber
import com.example.ui.theme.ParkOpenGreen
import com.example.ui.theme.ParkPinTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class PendingPhotoTarget {
    LANDMARK_DRAFT,
    QR_SCANNER
}

@Composable
fun ParkPinApp(viewModel: ParkPinViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var pendingPhotoTarget by remember { mutableStateOf<PendingPhotoTarget?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var hasCheckedStartupAutoSignIn by remember { mutableStateOf(false) }

    // Check location permissions and connectivity on launch
    LaunchedEffect(Unit) {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        viewModel.onLocationPermissionChanged(fine || coarse)
        viewModel.refreshConnectivity()
    }

    // Attempt silent Google Credential Manager restore once on cold startup if no persisted session exists
    LaunchedEffect(uiState.isAuthInitialized) {
        if (uiState.isAuthInitialized && !hasCheckedStartupAutoSignIn) {
            hasCheckedStartupAutoSignIn = true
            if (!uiState.isAuthenticated) {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    scope = scope,
                    onAuthSuccess = { /* AuthStateListener updates UI and opens Park tab automatically */ },
                    onUnauthenticated = { /* Remain on standalone SignInScreen */ }
                )
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        viewModel.onLocationPermissionChanged(granted)
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Location denied · Using offline LPU campus map")
            }
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingCaptureUri
        if (success && uri != null && pendingPhotoTarget == PendingPhotoTarget.LANDMARK_DRAFT) {
            viewModel.updateSpotDraftPhoto(uri.toString())
        }
        pendingCaptureUri = null
        pendingPhotoTarget = null
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null && pendingPhotoTarget == PendingPhotoTarget.LANDMARK_DRAFT) {
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    PhotoFileHelper.copyPickedUriToPrivateFile(context, uri, "landmark")
                }
                if (savedPath != null) {
                    viewModel.updateSpotDraftPhoto(savedPath)
                }
            }
        }
        pendingPhotoTarget = null
    }

    fun launchCameraCapture(target: PendingPhotoTarget) {
        runCatching {
            val uri = PhotoFileHelper.createPrivatePhotoUri(context, "landmark")
            pendingPhotoTarget = target
            pendingCaptureUri = uri
            takePictureLauncher.launch(uri)
        }.onFailure {
            scope.launch {
                snackbarHostState.showSnackbar("Camera unavailable · Try picking from Photos instead")
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            when (val target = pendingPhotoTarget) {
                PendingPhotoTarget.LANDMARK_DRAFT -> launchCameraCapture(target)
                PendingPhotoTarget.QR_SCANNER -> {
                    pendingPhotoTarget = null
                    viewModel.openQrScanner()
                }
                null -> Unit
            }
        } else {
            if (pendingPhotoTarget == PendingPhotoTarget.QR_SCANNER) {
                viewModel.openQrScanner()
            } else {
                scope.launch {
                    snackbarHostState.showSnackbar("Camera permission denied · You can still pick from Photos")
                }
            }
            pendingPhotoTarget = null
        }
    }

    fun requestCameraFor(target: PendingPhotoTarget) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        hasCameraPermission = granted
        if (granted) {
            if (target == PendingPhotoTarget.QR_SCANNER) {
                viewModel.openQrScanner()
            } else {
                launchCameraCapture(target)
            }
        } else {
            pendingPhotoTarget = target
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestPhotoPickerFor(target: PendingPhotoTarget) {
        pendingPhotoTarget = target
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun shareActiveSpot() {
        val spot = uiState.activeSpot ?: return
        val landmarkLine = listOf(spot.landmarkChip, spot.note)
            .filter { it.isNotBlank() }
            .joinToString(" · ")
        val shareBody = buildString {
            append("My two-wheeler is parked at LPU ${spot.lotName} · Row ${spot.zoneCode}.")
            if (landmarkLine.isNotBlank()) {
                append("\nLandmark: $landmarkLine")
            }
            append("\nMap Pin: https://maps.google.com/?q=${spot.latitude},${spot.longitude}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "ParkPin Campus Spot: ${spot.lotName} ${spot.zoneCode}")
            putExtra(Intent.EXTRA_TEXT, shareBody)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Parked Spot"))
        }
    }

    fun dialGuard(phoneNumber: String) {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
        runCatching { context.startActivity(intent) }
    }

    BackHandler(enabled = uiState.isAuthenticated && uiState.currentTab != AppTab.PARK) {
        viewModel.selectTab(AppTab.PARK)
    }

    ParkPinTheme(displayMode = uiState.settings.displayMode) {
        when {
            // 1. Cold-start session check before rendering any main screen or bottom bar
            !uiState.isAuthInitialized -> {
                StartupAuthLoadingScreen()
            }

            // 2. Unauthenticated: standalone full-screen Sign-In view (no bottom nav or main tabs)
            !uiState.isAuthenticated -> {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                shape = RoundedCornerShape(12.dp),
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        SignInScreen(
                            uiState = uiState,
                            onGoogleSignInSuccess = viewModel::onGoogleSignInSuccess,
                            onGoogleSignInError = viewModel::onGoogleSignInError,
                            onClearAuthError = viewModel::clearAuthError,
                            onSelectPhoneCountry = viewModel::selectPhoneCountry,
                            onPhoneNumberChange = viewModel::updatePhoneLocalNumber,
                            onSendPhoneOtp = viewModel::sendPhoneOtp,
                            onPhoneOtpChange = viewModel::updatePhoneOtpCode,
                            onVerifyPhoneOtp = viewModel::verifyPhoneOtp,
                            onResendPhoneOtp = viewModel::resendPhoneOtp,
                            onEditPhoneNumber = viewModel::editPhoneNumber,
                            onPhoneAuthError = viewModel::setPhoneAuthError,
                            onContinueAsGuest = viewModel::continueAsGuest
                        )
                    }
                }
            }

            // 3. Authenticated (Phone OTP, Google, or persistent Guest): key-scoped main app starting on Park tab
            else -> {
                key(uiState.sessionKey) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavigationRail = maxWidth >= 600.dp

                        Scaffold(
                            modifier = Modifier.fillMaxSize(),
                            contentWindowInsets = WindowInsets(0, 0, 0, 0),
                            snackbarHost = {
                                SnackbarHost(
                                    hostState = snackbarHostState,
                                    modifier = Modifier.padding(bottom = if (useNavigationRail) 16.dp else 4.dp)
                                ) { data ->
                                    Snackbar(
                                        snackbarData = data,
                                        shape = RoundedCornerShape(12.dp),
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            },
                            bottomBar = {
                                if (!useNavigationRail) {
                                    UberBottomNavBar(
                                        currentTab = uiState.currentTab,
                                        hasActiveSpot = uiState.activeSpot != null,
                                        authSessionMode = uiState.authSessionMode,
                                        onSelectTab = viewModel::selectTab
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (useNavigationRail) {
                                    UberSideNavRail(
                                        currentTab = uiState.currentTab,
                                        hasActiveSpot = uiState.activeSpot != null,
                                        authSessionMode = uiState.authSessionMode,
                                        onSelectTab = viewModel::selectTab
                                    )
                                }

                                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                    when (uiState.currentTab) {
                                        AppTab.PARK -> ParkScreen(
                                            uiState = uiState,
                                            onSelectLot = viewModel::selectLot,
                                            onOpenSaveSheet = { viewModel.openSaveSpotSheet() },
                                            onCloseSaveSheet = viewModel::closeSaveSpotSheet,
                                            onOpenQrScanner = { requestCameraFor(PendingPhotoTarget.QR_SCANNER) },
                                            onRedirectNearestOpen = viewModel::redirectToNearestOpenLot,
                                            onDraftLotChange = viewModel::updateSpotDraftLot,
                                            onDraftZoneChange = viewModel::updateSpotDraftZone,
                                            onDraftChipChange = viewModel::updateSpotDraftChip,
                                            onDraftNoteChange = viewModel::updateSpotDraftNote,
                                            onTakeLandmarkPhoto = { requestCameraFor(PendingPhotoTarget.LANDMARK_DRAFT) },
                                            onPickLandmarkPhoto = { requestPhotoPickerFor(PendingPhotoTarget.LANDMARK_DRAFT) },
                                            onClearDraftPhoto = { viewModel.updateSpotDraftPhoto(null) },
                                            onSaveSpotOffline = viewModel::saveSpotOffline,
                                            onNavigateToFind = { viewModel.selectTab(AppTab.FIND) },
                                            onToggleDisplayMode = viewModel::toggleSunlightDuskMode,
                                            onToggleOfflineMap = {
                                                viewModel.setForceOfflineMap(!uiState.settings.forceOfflineMap)
                                            },
                                            onRequestLocationPermission = {
                                                locationPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                                        Manifest.permission.ACCESS_FINE_LOCATION
                                                    )
                                                )
                                            }
                                        )

                                        AppTab.FIND -> FindScreen(
                                            uiState = uiState,
                                            onSelectLot = viewModel::selectLot,
                                            onFoundMyBike = viewModel::markBikeFound,
                                            onShareSpot = ::shareActiveSpot,
                                            onReportBoxedIn = {
                                                val spot = uiState.activeSpot
                                                val contact = LpuCampusData.guardContacts.firstOrNull {
                                                    spot != null && it.lotName.contains(spot.lotName, ignoreCase = true)
                                                } ?: LpuCampusData.guardContacts.first()
                                                dialGuard(contact.phoneNumber)
                                            },
                                            onGoToPark = { viewModel.openSaveSpotSheet() },
                                            onAddLandmarkPhoto = { viewModel.openSaveSpotSheet() }
                                        )

                                        AppTab.LOTS -> LotsScreen(
                                            uiState = uiState,
                                            onToggleGuardPatrolMode = viewModel::setGuardPatrolMode,
                                            onParkAtLot = { lotId -> viewModel.openSaveSpotSheet(lotId) },
                                            onRedirectNearestOpen = viewModel::redirectToNearestOpenLot,
                                            onGuardSetStatus = viewModel::guardSetLotStatus,
                                            onGuardAdjustBays = viewModel::guardAdjustOpenBays
                                        )

                                        AppTab.ACCOUNT -> AccountScreen(
                                            uiState = uiState,
                                            onBeforeCloudSignOut = viewModel::stopCloudListeners,
                                            onCloudSignOutComplete = viewModel::onGoogleSignOutCompleted,
                                            onLogoutGuestSession = viewModel::exitGuestSession,
                                            onSaveVehicleAndRole = viewModel::saveRiderVehicleAndRole,
                                            onDialGuard = ::dialGuard,
                                            onSetDisplayMode = viewModel::setDisplayMode,
                                            onSetOfflineMap = viewModel::setForceOfflineMap,
                                            onSetGlovedHandMode = viewModel::setGlovedHandMode
                                        )
                                    }
                                }
                            }
                        }

                        if (uiState.isQrScannerOpen) {
                            PoleQrScannerDialog(
                                hasCameraPermission = hasCameraPermission,
                                onRequestCameraPermission = {
                                    pendingPhotoTarget = PendingPhotoTarget.QR_SCANNER
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                onQrDetected = viewModel::onQrCodeScanned,
                                onDismiss = viewModel::closeQrScanner
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun tabIcons(tab: AppTab): Pair<ImageVector, ImageVector> = when (tab) {
    AppTab.PARK -> Icons.Filled.LocalParking to Icons.Outlined.LocalParking
    AppTab.FIND -> Icons.Filled.Explore to Icons.Outlined.Explore
    AppTab.LOTS -> Icons.Filled.Map to Icons.Outlined.Map
    AppTab.ACCOUNT -> Icons.Filled.AccountCircle to Icons.Outlined.AccountCircle
}

@Composable
private fun UberBottomNavBar(
    currentTab: AppTab,
    hasActiveSpot: Boolean,
    authSessionMode: AuthSessionMode,
    onSelectTab: (AppTab) -> Unit
) {
    androidx.compose.foundation.layout.Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.navigationBarsPadding()
        ) {
            AppTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val (filled, outlined) = tabIcons(tab)
                NavigationBarItem(
                    selected = selected,
                    onClick = { onSelectTab(tab) },
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                    icon = {
                        BadgedBox(
                            badge = {
                                when {
                                    tab == AppTab.FIND && hasActiveSpot -> Badge(containerColor = ParkOpenGreen)
                                    tab == AppTab.ACCOUNT && authSessionMode.isCloudAuthenticated -> Badge(containerColor = ParkOpenGreen)
                                    tab == AppTab.ACCOUNT && authSessionMode == AuthSessionMode.GUEST -> Badge(containerColor = ParkAmber)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) filled else outlined,
                                contentDescription = tab.label
                            )
                        }
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                        selectedTextColor = MaterialTheme.colorScheme.onSurface,
                        indicatorColor = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
private fun UberSideNavRail(
    currentTab: AppTab,
    hasActiveSpot: Boolean,
    authSessionMode: AuthSessionMode,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxHeight()
    ) {
        AppTab.entries.forEach { tab ->
            val selected = currentTab == tab
            val (filled, outlined) = tabIcons(tab)
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                icon = {
                    BadgedBox(
                        badge = {
                            when {
                                tab == AppTab.FIND && hasActiveSpot -> Badge(containerColor = ParkOpenGreen)
                                tab == AppTab.ACCOUNT && authSessionMode.isCloudAuthenticated -> Badge(containerColor = ParkOpenGreen)
                                tab == AppTab.ACCOUNT && authSessionMode == AuthSessionMode.GUEST -> Badge(containerColor = ParkAmber)
                            }
                        }
                    ) {
                        Icon(
                            imageVector = if (selected) filled else outlined,
                            contentDescription = tab.label
                        )
                    }
                },
                label = { Text(tab.label) }
            )
        }
    }
}
