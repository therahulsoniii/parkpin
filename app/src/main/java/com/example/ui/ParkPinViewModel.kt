package com.example.ui

import android.app.Activity
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.auth.CountryDialCode
import com.example.auth.PhoneAuthController
import com.example.auth.PhoneAuthFriendlyException
import com.example.auth.PhoneAuthStep
import com.example.auth.PhoneAuthUiState
import com.example.auth.PhoneValidationResult
import com.example.auth.authStateFlow
import com.example.auth.validateAndFormatPhone
import com.example.data.ActiveSpotEntity
import com.example.data.AppTab
import com.example.data.AuthSessionMode
import com.example.data.CloudAccountRepository
import com.example.data.CloudSpotRecord
import com.example.data.DisplayMode
import com.example.data.LotStatus
import com.example.data.LpuCampusData
import com.example.data.ParkPinDatabase
import com.example.data.ParkPinRepository
import com.example.data.ParkingLotEntity
import com.example.data.UserProfile
import com.example.data.UserSettings
import com.example.sensors.CampusGeoMath
import com.example.sensors.CampusSensorTracker
import com.example.sensors.CompassHeading
import com.example.sensors.RiderLocation
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GoogleUserSummary(
    val uid: String,
    val displayName: String,
    val email: String,
    val phoneNumber: String = "",
    val photoUrl: String?,
    val isPhoneAuth: Boolean = false
)

data class SpotDraft(
    val lotId: String = "lot_block_34",
    val zoneCode: String = "B3",
    val landmarkChip: String = "Near blue pillar",
    val note: String = "",
    val photoUri: String? = null
)

data class ParkPinUiState(
    val currentTab: AppTab = AppTab.PARK,
    val lots: List<ParkingLotEntity> = emptyList(),
    val selectedLotId: String = "lot_block_34",
    val activeSpot: ActiveSpotEntity? = null,
    val settings: UserSettings = UserSettings(),
    val isSaveSheetOpen: Boolean = false,
    val isQrScannerOpen: Boolean = false,
    val spotDraft: SpotDraft = SpotDraft(),
    val riderLocation: RiderLocation? = null,
    val hasLocationPermission: Boolean = false,
    val compassHeading: CompassHeading = CompassHeading(0f, hasHardwareSensor = false),
    val isDeviceOnline: Boolean = true,
    val hasValidMapsApiKey: Boolean = false,
    val snackbarMessage: String? = null,
    val lastSavedJustNow: Boolean = false,
    val googleUser: GoogleUserSummary? = null,
    val cloudProfile: UserProfile? = null,
    val cloudSpots: List<CloudSpotRecord> = emptyList(),
    val authError: String? = null,
    val cloudSyncError: String? = null,
    val phoneAuthState: PhoneAuthUiState = PhoneAuthUiState(),
    val isAuthInitialized: Boolean = false
) {
    val authSessionMode: AuthSessionMode
        get() = when {
            googleUser != null && googleUser.isPhoneAuth -> AuthSessionMode.PHONE
            googleUser != null -> AuthSessionMode.GOOGLE
            settings.guestLoggedIn -> AuthSessionMode.GUEST
            else -> AuthSessionMode.SIGNED_OUT
        }

    val isAuthenticated: Boolean
        get() = authSessionMode != AuthSessionMode.SIGNED_OUT

    val sessionKey: String
        get() = when (authSessionMode) {
            AuthSessionMode.GOOGLE, AuthSessionMode.PHONE -> googleUser?.uid ?: "cloud"
            AuthSessionMode.GUEST -> "guest"
            AuthSessionMode.SIGNED_OUT -> "signed_out"
        }

    val effectiveDisplayName: String
        get() = when (authSessionMode) {
            AuthSessionMode.GOOGLE, AuthSessionMode.PHONE ->
                cloudProfile?.displayName?.ifBlank { null }
                    ?: googleUser?.displayName?.ifBlank { null }
                    ?: googleUser?.phoneNumber?.ifBlank { null }
                    ?: "LPU Rider"
            AuthSessionMode.GUEST -> settings.guestDisplayName.ifBlank { "Guest Rider" }
            AuthSessionMode.SIGNED_OUT -> "Sign in to ParkPin"
        }

    val effectiveVehicleName: String
        get() = when (authSessionMode) {
            AuthSessionMode.GOOGLE, AuthSessionMode.PHONE ->
                cloudProfile?.vehicleName?.ifBlank { "Two-Wheeler" } ?: "Two-Wheeler"
            AuthSessionMode.GUEST -> settings.guestVehicleName.ifBlank { "Honda Activa 6G" }
            AuthSessionMode.SIGNED_OUT -> settings.guestVehicleName
        }

    val effectiveCampusRole: String
        get() = when (authSessionMode) {
            AuthSessionMode.GOOGLE, AuthSessionMode.PHONE ->
                cloudProfile?.campusRole?.ifBlank { "STUDENT" } ?: "STUDENT"
            AuthSessionMode.GUEST -> settings.guestCampusRole.ifBlank { "STUDENT" }
            AuthSessionMode.SIGNED_OUT -> "STUDENT"
        }

    val selectedLot: ParkingLotEntity?
        get() = lots.firstOrNull { it.id == selectedLotId } ?: lots.firstOrNull()

    val nearestOpenLot: ParkingLotEntity?
        get() = lots.filter { it.lotStatus() != LotStatus.FULL && it.openBays > 0 }
            .sortedByDescending { it.openBays }
            .firstOrNull()

    val useGoogleMapsEngine: Boolean
        get() = hasValidMapsApiKey && !settings.forceOfflineMap && isDeviceOnline

    fun effectiveRiderCoords(): Pair<Double, Double> {
        val gps = riderLocation
        if (gps != null) {
            val distToCampus = CampusGeoMath.distanceMeters(
                gps.latitude,
                gps.longitude,
                LpuCampusData.CAMPUS_CENTER_LAT,
                LpuCampusData.CAMPUS_CENTER_LNG
            )
            if (distToCampus <= 5000f) {
                return gps.latitude to gps.longitude
            }
        }
        return 31.25625 to 75.70495
    }
}

class ParkPinViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ParkPinRepository(
        context = application,
        database = ParkPinDatabase.getInstance(application)
    )
    private val cloudAccountRepo = CloudAccountRepository(application)
    private val phoneAuthController = PhoneAuthController()
    private val sensorTracker = CampusSensorTracker(application)

    private val currentTabFlow = MutableStateFlow(AppTab.PARK)
    private val selectedLotIdFlow = MutableStateFlow("lot_block_34")
    private val isSaveSheetOpenFlow = MutableStateFlow(false)
    private val isQrScannerOpenFlow = MutableStateFlow(false)
    private val spotDraftFlow = MutableStateFlow(SpotDraft())
    private val riderLocationFlow = MutableStateFlow<RiderLocation?>(null)
    private val hasLocationPermissionFlow = MutableStateFlow(false)
    private val compassFlow = MutableStateFlow(CompassHeading(0f, hasHardwareSensor = false))
    private val snackbarFlow = MutableStateFlow<String?>(null)
    private val lastSavedJustNowFlow = MutableStateFlow(false)
    private val isOnlineFlow = MutableStateFlow(CampusGeoMath.isOnline(application))

    private val googleUserFlow = MutableStateFlow<GoogleUserSummary?>(null)
    private val cloudProfileFlow = MutableStateFlow<UserProfile?>(null)
    private val cloudSpotsFlow = MutableStateFlow<List<CloudSpotRecord>>(emptyList())
    private val authErrorFlow = MutableStateFlow<String?>(null)
    private val cloudSyncErrorFlow = MutableStateFlow<String?>(null)
    private val phoneAuthStateFlow = MutableStateFlow(PhoneAuthUiState())
    private val isSettingsLoadedFlow = MutableStateFlow(false)
    private val isFirebaseAuthLoadedFlow = MutableStateFlow(false)

    private var locationJob: Job? = null
    private var profileListenerJob: Job? = null
    private var spotsListenerJob: Job? = null
    private var otpCountdownJob: Job? = null
    private var activeCloudUid: String? = null
    private var findStartMillis: Long? = null

    private val hasValidMapsApiKey: Boolean = run {
        val key = BuildConfig.MAPS_API_KEY.trim()
        key.isNotEmpty() && key != "YOUR_MAPS_API_KEY" && key != "null"
    }

    init {
        viewModelScope.launch {
            repository.ensureLotsSeeded()
        }
        viewModelScope.launch {
            sensorTracker.observeCompass().collect { heading ->
                compassFlow.value = heading
            }
        }
        // Real-time FirebaseAuth state observation
        viewModelScope.launch {
            Firebase.auth.authStateFlow().collect { firebaseUser ->
                handleAuthUserChange(firebaseUser)
                isFirebaseAuthLoadedFlow.value = true
            }
        }
    }

    private fun handleAuthUserChange(user: FirebaseUser?) {
        if (user == null || user.uid.isBlank()) {
            stopCloudListeners()
            googleUserFlow.value = null
            cloudProfileFlow.value = null
            cloudSpotsFlow.value = emptyList()
            cloudSyncErrorFlow.value = null
            return
        }

        val hasPhoneProvider = user.providerData.any { it.providerId == PhoneAuthProvider.PROVIDER_ID }
        val isPhonePrimary = (hasPhoneProvider || !user.phoneNumber.isNullOrBlank()) && user.email.isNullOrBlank()
        val summary = GoogleUserSummary(
            uid = user.uid,
            displayName = user.displayName?.ifBlank { null }
                ?: user.phoneNumber?.ifBlank { null }
                ?: "LPU Rider",
            email = user.email.orEmpty(),
            phoneNumber = user.phoneNumber.orEmpty(),
            photoUrl = user.photoUrl?.toString(),
            isPhoneAuth = isPhonePrimary
        )
        val wasSignedOut = googleUserFlow.value == null
        googleUserFlow.value = summary
        authErrorFlow.value = null
        if (wasSignedOut) {
            currentTabFlow.value = AppTab.PARK
        }

        // Reset any in-flight OTP verification UI once authenticated
        otpCountdownJob?.cancel()
        otpCountdownJob = null
        phoneAuthController.clearSessionToken()
        phoneAuthStateFlow.value = PhoneAuthUiState(selectedCountry = phoneAuthStateFlow.value.selectedCountry)

        // Exit local guest mode when cloud account signs in
        viewModelScope.launch {
            repository.setGuestSession(loggedIn = false)
            cloudAccountRepo.ensureUserProfile(user).onFailure { err ->
                cloudSyncErrorFlow.value = err.localizedMessage ?: "Cloud profile sync paused"
            }
        }

        if (activeCloudUid != user.uid) {
            startCloudListeners(user.uid)
        }
    }

    private fun startCloudListeners(uid: String) {
        stopCloudListeners()
        activeCloudUid = uid
        cloudSyncErrorFlow.value = null

        profileListenerJob = viewModelScope.launch {
            cloudAccountRepo.observeUserProfile(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w("ParkPinVM", "Profile listener error", firestoreError ?: error)
                    cloudSyncErrorFlow.value = (firestoreError ?: error).localizedMessage
                }
                .collect { profile ->
                    cloudProfileFlow.value = profile
                }
        }

        spotsListenerJob = viewModelScope.launch {
            cloudAccountRepo.observeCloudSpots(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w("ParkPinVM", "Spots listener error", firestoreError ?: error)
                    cloudSyncErrorFlow.value = (firestoreError ?: error).localizedMessage
                }
                .collect { spots ->
                    cloudSpotsFlow.value = spots
                }
        }
    }

    fun stopCloudListeners() {
        profileListenerJob?.cancel()
        profileListenerJob = null
        spotsListenerJob?.cancel()
        spotsListenerJob = null
        activeCloudUid = null
    }

    override fun onCleared() {
        super.onCleared()
        stopCloudListeners()
        locationJob?.cancel()
        otpCountdownJob?.cancel()
    }

    private val coreDataFlow = combine(
        repository.lotsFlow,
        repository.activeSpotFlow,
        repository.settingsFlow,
        lastSavedJustNowFlow,
        isOnlineFlow
    ) { lots, spot, settings, savedNow, online ->
        if (!isSettingsLoadedFlow.value) {
            isSettingsLoadedFlow.value = true
        }
        CoreDataBundle(lots, spot, settings, savedNow, online)
    }

    private val navigationStateFlow = combine(
        currentTabFlow,
        selectedLotIdFlow,
        isSaveSheetOpenFlow,
        isQrScannerOpenFlow,
        spotDraftFlow
    ) { tab, lotId, saveOpen, qrOpen, draft ->
        NavBundle(tab, lotId, saveOpen, qrOpen, draft)
    }

    private val liveTelemetryFlow = combine(
        riderLocationFlow,
        hasLocationPermissionFlow,
        compassFlow,
        snackbarFlow
    ) { location, hasLocPerm, compass, snackbar ->
        TelemetryBundle(location, hasLocPerm, compass, snackbar)
    }

    private val authCloudFlow = combine(
        googleUserFlow,
        cloudProfileFlow,
        cloudSpotsFlow,
        authErrorFlow,
        cloudSyncErrorFlow
    ) { googleUser, cloudProfile, cloudSpots, authError, cloudSyncError ->
        AuthCloudBundle(googleUser, cloudProfile, cloudSpots, authError, cloudSyncError)
    }

    private val authReadinessAndPhoneFlow = combine(
        phoneAuthStateFlow,
        isSettingsLoadedFlow,
        isFirebaseAuthLoadedFlow
    ) { phoneAuth, settingsLoaded, firebaseLoaded ->
        PhoneAndReadyBundle(phoneAuth, settingsLoaded && firebaseLoaded)
    }

    val uiState: StateFlow<ParkPinUiState> = combine(
        coreDataFlow,
        navigationStateFlow,
        liveTelemetryFlow,
        authCloudFlow,
        authReadinessAndPhoneFlow
    ) { core, nav, tel, authCloud, phoneAndReady ->
        ParkPinUiState(
            currentTab = nav.tab,
            lots = core.lots,
            selectedLotId = nav.selectedLotId,
            activeSpot = core.activeSpot,
            settings = core.settings,
            isSaveSheetOpen = nav.isSaveSheetOpen,
            isQrScannerOpen = nav.isQrScannerOpen,
            spotDraft = nav.spotDraft,
            riderLocation = tel.riderLocation,
            hasLocationPermission = tel.hasLocationPermission,
            compassHeading = tel.compassHeading,
            isDeviceOnline = core.isOnline,
            hasValidMapsApiKey = hasValidMapsApiKey,
            snackbarMessage = tel.snackbarMessage,
            lastSavedJustNow = core.savedNow,
            googleUser = authCloud.googleUser,
            cloudProfile = authCloud.cloudProfile,
            cloudSpots = authCloud.cloudSpots,
            authError = authCloud.authError,
            cloudSyncError = authCloud.cloudSyncError,
            phoneAuthState = phoneAndReady.phoneAuth,
            isAuthInitialized = phoneAndReady.isAuthInitialized
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ParkPinUiState(hasValidMapsApiKey = hasValidMapsApiKey)
    )

    fun refreshConnectivity() {
        isOnlineFlow.value = CampusGeoMath.isOnline(getApplication())
    }

    fun onLocationPermissionChanged(granted: Boolean) {
        hasLocationPermissionFlow.value = granted
        if (granted) {
            if (locationJob?.isActive != true) {
                locationJob = viewModelScope.launch {
                    sensorTracker.observeLocation().collect { loc ->
                        riderLocationFlow.value = loc
                    }
                }
            }
        } else {
            locationJob?.cancel()
            locationJob = null
        }
    }

    fun selectTab(tab: AppTab) {
        if (tab == AppTab.FIND && uiState.value.activeSpot != null && findStartMillis == null) {
            findStartMillis = System.currentTimeMillis()
        }
        currentTabFlow.value = tab
    }

    fun selectLot(lotId: String) {
        selectedLotIdFlow.value = lotId
        val lot = uiState.value.lots.firstOrNull { it.id == lotId } ?: return
        val defaultZone = lot.zonesList().getOrNull(2) ?: lot.zonesList().firstOrNull() ?: "B3"
        spotDraftFlow.value = spotDraftFlow.value.copy(lotId = lot.id, zoneCode = defaultZone)
    }

    fun redirectToNearestOpenLot() {
        val openLot = uiState.value.nearestOpenLot ?: return
        selectLot(openLot.id)
        currentTabFlow.value = AppTab.PARK
        snackbarFlow.value = "Redirected to ${openLot.shortName} (${openLot.openBays} bays open)"
    }

    fun openSaveSpotSheet(lotIdOverride: String? = null) {
        val targetLot = uiState.value.lots.firstOrNull { it.id == (lotIdOverride ?: selectedLotIdFlow.value) }
            ?.takeIf { it.lotStatus() != LotStatus.FULL }
            ?: uiState.value.nearestOpenLot
            ?: uiState.value.selectedLot

        if (targetLot != null) {
            selectedLotIdFlow.value = targetLot.id
            val preferredZone = if (spotDraftFlow.value.lotId == targetLot.id) {
                spotDraftFlow.value.zoneCode
            } else {
                targetLot.zonesList().getOrNull(2) ?: targetLot.zonesList().firstOrNull() ?: "B3"
            }
            spotDraftFlow.value = spotDraftFlow.value.copy(
                lotId = targetLot.id,
                zoneCode = preferredZone
            )
        }
        currentTabFlow.value = AppTab.PARK
        isSaveSheetOpenFlow.value = true
    }

    fun closeSaveSpotSheet() {
        isSaveSheetOpenFlow.value = false
    }

    fun openQrScanner() {
        isQrScannerOpenFlow.value = true
    }

    fun closeQrScanner() {
        isQrScannerOpenFlow.value = false
    }

    fun onQrCodeScanned(rawValue: String) {
        isQrScannerOpenFlow.value = false
        val parsed = LpuCampusData.parsePoleQr(rawValue, uiState.value.lots)
        if (parsed != null) {
            val (lot, zone) = parsed
            selectedLotIdFlow.value = lot.id
            spotDraftFlow.value = spotDraftFlow.value.copy(
                lotId = lot.id,
                zoneCode = zone
            )
            isSaveSheetOpenFlow.value = true
            snackbarFlow.value = "Pole QR scanned: ${lot.shortName} · Zone $zone"
        } else {
            snackbarFlow.value = "Unknown pole code. Scan a zone like B3 or select it manually."
        }
    }

    fun updateSpotDraftLot(lotId: String) {
        val lot = uiState.value.lots.firstOrNull { it.id == lotId } ?: return
        selectedLotIdFlow.value = lotId
        val zone = lot.zonesList().firstOrNull() ?: "B1"
        spotDraftFlow.value = spotDraftFlow.value.copy(lotId = lotId, zoneCode = zone)
    }

    fun updateSpotDraftZone(zone: String) {
        spotDraftFlow.value = spotDraftFlow.value.copy(zoneCode = zone)
    }

    fun updateSpotDraftChip(chip: String) {
        val current = spotDraftFlow.value.landmarkChip
        spotDraftFlow.value = spotDraftFlow.value.copy(
            landmarkChip = if (current == chip) "" else chip
        )
    }

    fun updateSpotDraftNote(note: String) {
        spotDraftFlow.value = spotDraftFlow.value.copy(note = note)
    }

    fun updateSpotDraftPhoto(uriString: String?) {
        spotDraftFlow.value = spotDraftFlow.value.copy(photoUri = uriString)
    }

    fun saveSpotOffline() {
        val draft = spotDraftFlow.value
        val lot = uiState.value.lots.firstOrNull { it.id == draft.lotId }
            ?: return
        if (draft.zoneCode !in lot.zonesList()) {
            snackbarFlow.value = "Select a valid zone for ${lot.shortName}."
            return
        }

        val gps = uiState.value.riderLocation
        val useLiveLatLng = gps != null && CampusGeoMath.distanceMeters(
            gps.latitude, gps.longitude, lot.latitude, lot.longitude
        ) < 400f

        val spot = ActiveSpotEntity(
            id = 1,
            lotId = lot.id,
            lotName = lot.shortName,
            zoneCode = draft.zoneCode.ifBlank { lot.zonesList().firstOrNull() ?: "B3" },
            landmarkChip = draft.landmarkChip,
            note = draft.note.trim(),
            photoUri = draft.photoUri,
            latitude = if (useLiveLatLng && gps != null) gps.latitude else lot.latitude,
            longitude = if (useLiveLatLng && gps != null) gps.longitude else lot.longitude,
            mapX = lot.mapX,
            mapY = lot.mapY,
            savedAtMillis = System.currentTimeMillis(),
            savedOffline = true
        )

        if (!isSaveSheetOpenFlow.value) return
        mutateSpot {
            repository.saveSpot(spot)
            isSaveSheetOpenFlow.value = false
            lastSavedJustNowFlow.value = true

            val label = "${spot.lotName} · ${spot.zoneCode}"
            snackbarFlow.value = "Saved on device · $label"
            viewModelScope.launch {
                delay(4500)
                lastSavedJustNowFlow.value = false
            }
            val uid = Firebase.auth.currentUser?.uid ?: return@mutateSpot
            val result = kotlinx.coroutines.withTimeoutOrNull(8000L) {
                cloudAccountRepo.recordCloudSpot(
                    lotId = spot.lotId, lotName = spot.lotName,
                    zoneCode = spot.zoneCode, landmarkChip = spot.landmarkChip, note = spot.note
                ).getOrNull()
            }
            if (Firebase.auth.currentUser?.uid != uid) return@mutateSpot
            if (result != null) {
                repository.setActiveCloudSpotId(result)
                snackbarFlow.value = "Saved and synced · $label"
            } else {
                snackbarFlow.value = "Saved on device · Cloud sync unconfirmed"
            }
        }
    }

    private var updatingSpot = false

    private fun mutateSpot(action: suspend () -> Unit) {
        if (updatingSpot) {
            snackbarFlow.value = "Finishing the previous update. Try again shortly."
            return
        }
        updatingSpot = true
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                Log.e("ParkPin", "Parking update failed", failure)
                snackbarFlow.value = "Check the saved spot and lot availability before retrying."
            } finally {
                updatingSpot = false
            }
        }
    }

    fun markBikeFound() {
        val currentSpot = uiState.value.activeSpot ?: return
        val elapsed = findStartMillis?.let {
            ((System.currentTimeMillis() - it) / 1000L).toInt().coerceIn(0, 3600)
        }
        mutateSpot {
            val activeCloudId = repository.settingsFlow.first().activeCloudSpotId
            if (!repository.clearActiveSpot(currentSpot, elapsed)) return@mutateSpot
            findStartMillis = null
            lastSavedJustNowFlow.value = false
            spotDraftFlow.value = SpotDraft(
                lotId = currentSpot.lotId,
                zoneCode = currentSpot.zoneCode
            )
            currentTabFlow.value = AppTab.PARK
            snackbarFlow.value = "Spot cleared on device. Ride safe!"
            if (Firebase.auth.currentUser != null && !activeCloudId.isNullOrBlank()) {
                val synced = kotlinx.coroutines.withTimeoutOrNull(8000L) {
                    cloudAccountRepo.markCloudSpotCleared(activeCloudId).isSuccess
                }
                if (synced != true) snackbarFlow.value = "Spot cleared locally · Cloud update unconfirmed"
            }
        }
    }

    fun guardSetLotStatus(lot: ParkingLotEntity, status: LotStatus) {
        val openBays = when (status) {
            LotStatus.FULL -> 0
            LotStatus.FILLING -> (lot.totalBays * 0.18f).toInt().coerceAtLeast(6)
            LotStatus.OPEN -> (lot.totalBays * 0.45f).toInt().coerceAtLeast(25)
        }
        viewModelScope.launch {
            repository.updateLotFullness(lot.id, openBays, status)
            snackbarFlow.value = "Guard update: ${lot.shortName} marked ${status.label} ($openBays open)"
        }
    }

    fun guardAdjustOpenBays(lot: ParkingLotEntity, delta: Int) {
        val nextOpen = (lot.openBays + delta).coerceIn(0, lot.totalBays)
        val nextStatus = computeLotStatus(nextOpen, lot.totalBays)
        viewModelScope.launch {
            repository.updateLotFullness(lot.id, nextOpen, nextStatus)
        }
    }

    private fun computeLotStatus(openBays: Int, totalBays: Int): LotStatus {
        val ratio = if (totalBays > 0) openBays.toFloat() / totalBays else 0f
        return when {
            openBays <= 0 -> LotStatus.FULL
            ratio < 0.25f -> LotStatus.FILLING
            else -> LotStatus.OPEN
        }
    }

    // --- Real-time Account & Guest Session Actions ---

    fun onGoogleSignInSuccess(user: FirebaseUser?) {
        authErrorFlow.value = null
        val name = user?.displayName?.ifBlank { null } ?: user?.email ?: "Google Account"
        snackbarFlow.value = "Signed in as $name"
    }

    fun onGoogleSignInError(message: String) {
        authErrorFlow.value = message
    }

    fun clearAuthError() {
        authErrorFlow.value = null
    }

    fun onGoogleSignOutCompleted() {
        viewModelScope.launch {
            repository.setGuestSession(loggedIn = false)
            isSaveSheetOpenFlow.value = false
            isQrScannerOpenFlow.value = false
            currentTabFlow.value = AppTab.PARK
            snackbarFlow.value = "Logged out successfully"
        }
    }

    // --- Firebase Phone Number Sign-In & SMS OTP Verification ---

    fun selectPhoneCountry(country: CountryDialCode) {
        phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
            selectedCountry = country,
            errorMessage = null
        )
    }

    fun updatePhoneLocalNumber(rawNumber: String) {
        phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
            localNumber = rawNumber,
            errorMessage = null,
            infoMessage = null
        )
    }

    fun updatePhoneOtpCode(code: String) {
        val sanitized = code.filter(Char::isDigit).take(6)
        phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
            otpCode = sanitized,
            errorMessage = null
        )
    }

    fun editPhoneNumber() {
        if (phoneAuthStateFlow.value.isVerifyingOtp) return
        otpCountdownJob?.cancel()
        otpCountdownJob = null
        phoneAuthController.clearSessionToken()
        phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
            step = PhoneAuthStep.ENTER_PHONE,
            otpCode = "",
            verificationId = null,
            resendSecondsRemaining = 0,
            isSendingOtp = false,
            isVerifyingOtp = false,
            isResendingOtp = false,
            isSessionExpired = false,
            infoMessage = null,
            errorMessage = null
        )
    }

    fun setPhoneAuthError(message: String) {
        phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
            isSendingOtp = false,
            isVerifyingOtp = false,
            isResendingOtp = false,
            errorMessage = message
        )
    }

    fun sendPhoneOtp(activity: Activity) {
        val current = phoneAuthStateFlow.value
        if (current.isSendingOtp || current.isVerifyingOtp || current.isResendingOtp) return

        when (val validation = validateAndFormatPhone(current.selectedCountry, current.localNumber)) {
            is PhoneValidationResult.Invalid -> {
                phoneAuthStateFlow.value = current.copy(
                    errorMessage = validation.message,
                    infoMessage = null
                )
                return
            }

            is PhoneValidationResult.Valid -> {
                val formatted = validation.formatted
                authErrorFlow.value = null
                phoneAuthStateFlow.value = current.copy(
                    submittedE164 = formatted.e164,
                    submittedDisplayNumber = formatted.display,
                    isSendingOtp = true,
                    isSessionExpired = false,
                    errorMessage = null,
                    infoMessage = null
                )
                dispatchPhoneVerification(
                    activity = activity,
                    e164 = formatted.e164,
                    display = formatted.display,
                    isResend = false
                )
            }
        }
    }

    fun resendPhoneOtp(activity: Activity) {
        val current = phoneAuthStateFlow.value
        if (!current.canResendOtp) return

        phoneAuthStateFlow.value = current.copy(
            isResendingOtp = true,
            isSessionExpired = false,
            otpCode = "",
            errorMessage = null,
            infoMessage = null
        )
        dispatchPhoneVerification(
            activity = activity,
            e164 = current.submittedE164,
            display = current.submittedDisplayNumber.ifBlank { current.submittedE164 },
            isResend = true
        )
    }

    private fun dispatchPhoneVerification(
        activity: Activity,
        e164: String,
        display: String,
        isResend: Boolean
    ) {
        phoneAuthController.sendVerificationCode(
            activity = activity,
            e164PhoneNumber = e164,
            isResend = isResend,
            onAutoVerifiedCredential = { credential ->
                if (!phoneAuthStateFlow.value.isVerifyingOtp) completePhoneSignInWithCredential(credential, display)
            },
            onCodeSent = { verificationId ->
                phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
                    step = PhoneAuthStep.VERIFY_OTP,
                    verificationId = verificationId,
                    isSendingOtp = false,
                    isResendingOtp = false,
                    isSessionExpired = false,
                    errorMessage = null,
                    infoMessage = if (isResend) {
                        "New 6-digit SMS OTP resent to $display."
                    } else {
                        "6-digit SMS OTP sent to $display."
                    }
                )
                startOtpResendCountdown()
            },
            onAutoRetrievalTimeout = { verificationId ->
                val stateNow = phoneAuthStateFlow.value
                if (stateNow.step == PhoneAuthStep.VERIFY_OTP && !stateNow.isVerifyingOtp) {
                    phoneAuthStateFlow.value = stateNow.copy(
                        verificationId = verificationId,
                        infoMessage = "Enter the 6-digit SMS code manually or tap Resend OTP if it didn't arrive."
                    )
                }
            },
            onVerificationFailed = { friendlyMessage, isExpired ->
                phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
                    isSendingOtp = false,
                    isResendingOtp = false,
                    isVerifyingOtp = false,
                    isSessionExpired = isExpired,
                    errorMessage = friendlyMessage,
                    infoMessage = null
                )
            }
        )
    }

    fun verifyPhoneOtp() {
        val current = phoneAuthStateFlow.value
        if (current.isVerifyingOtp || current.isResendingOtp || current.isSendingOtp) return

        val verificationId = current.verificationId
        if (current.isSessionExpired || verificationId.isNullOrBlank()) {
            phoneAuthStateFlow.value = current.copy(
                isSessionExpired = true,
                errorMessage = "OTP session expired. Tap Resend OTP to receive a fresh code.",
                infoMessage = null
            )
            return
        }
        if (current.otpCode.length != 6) {
            phoneAuthStateFlow.value = current.copy(
                errorMessage = "Enter all 6 digits from your SMS verification message.",
                infoMessage = null
            )
            return
        }

        phoneAuthStateFlow.value = current.copy(
            isVerifyingOtp = true,
            errorMessage = null,
            infoMessage = null
        )

        val display = current.submittedDisplayNumber.ifBlank { current.submittedE164 }
        viewModelScope.launch {
            phoneAuthController.signInWithOtpCode(verificationId, current.otpCode)
                .onSuccess { user ->
                    val label = user?.phoneNumber?.ifBlank { null } ?: display
                    snackbarFlow.value = "Phone verified & signed in ($label)"
                }
                .onFailure { error ->
                    val friendly = error as? PhoneAuthFriendlyException
                    phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
                        isVerifyingOtp = false,
                        isSessionExpired = friendly?.isExpired == true,
                        errorMessage = error.message ?: "Unable to verify OTP code. Please try again."
                    )
                }
        }
    }

    private fun completePhoneSignInWithCredential(
        credential: PhoneAuthCredential,
        display: String
    ) {
        phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
            isSendingOtp = false,
            isResendingOtp = false,
            isVerifyingOtp = true,
            errorMessage = null,
            infoMessage = "Verification detected automatically. Signing you in..."
        )
        viewModelScope.launch {
            phoneAuthController.signInWithCredential(credential)
                .onSuccess { user ->
                    val label = user?.phoneNumber?.ifBlank { null } ?: display
                    snackbarFlow.value = "Phone verified automatically ($label)"
                }
                .onFailure { error ->
                    val friendly = error as? PhoneAuthFriendlyException
                    phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(
                        isVerifyingOtp = false,
                        isSessionExpired = friendly?.isExpired == true,
                        infoMessage = null,
                        errorMessage = error.message ?: "Automatic phone sign-in failed. Enter the OTP manually."
                    )
                }
        }
    }

    private fun startOtpResendCountdown() {
        otpCountdownJob?.cancel()
        otpCountdownJob = viewModelScope.launch {
            for (sec in PhoneAuthController.OTP_TIMEOUT_SECONDS.toInt() downTo 1) {
                phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(resendSecondsRemaining = sec)
                delay(1000L)
            }
            phoneAuthStateFlow.value = phoneAuthStateFlow.value.copy(resendSecondsRemaining = 0)
        }
    }

    fun continueAsGuest(displayName: String = "Guest Rider", vehicleName: String = "Honda Activa 6G") {
        authErrorFlow.value = null
        currentTabFlow.value = AppTab.PARK
        viewModelScope.launch {
            repository.setGuestSession(
                loggedIn = true,
                displayName = displayName.ifBlank { "Guest Rider" },
                vehicleName = vehicleName.ifBlank { "Honda Activa 6G" }
            )
            snackbarFlow.value = "Signed in as Guest · Session saved on device"
        }
    }

    fun exitGuestSession() {
        viewModelScope.launch {
            repository.setGuestSession(loggedIn = false)
            isSaveSheetOpenFlow.value = false
            isQrScannerOpenFlow.value = false
            currentTabFlow.value = AppTab.PARK
            snackbarFlow.value = "Logged out of Guest session"
        }
    }

    fun saveRiderVehicleAndRole(vehicleName: String, campusRole: String) {
        val cleanVehicle = vehicleName.trim().take(60).ifBlank { "Two-Wheeler" }
        val cleanRole = if (campusRole == "STAFF") "STAFF" else "STUDENT"
        viewModelScope.launch {
            if (Firebase.auth.currentUser != null) {
                cloudAccountRepo.updateVehicleAndRole(cleanVehicle, cleanRole)
                    .onSuccess {
                        snackbarFlow.value = "Rider profile synced to Cloud Account"
                    }
                    .onFailure { err ->
                        snackbarFlow.value = err.localizedMessage ?: "Failed to sync profile"
                    }
            } else {
                repository.updateGuestVehicleAndRole(cleanVehicle, cleanRole)
                snackbarFlow.value = "Saved locally for Guest session"
            }
        }
    }

    fun setDisplayMode(mode: DisplayMode) {
        viewModelScope.launch { repository.setDisplayMode(mode) }
    }

    fun toggleSunlightDuskMode() {
        val next = if (uiState.value.settings.displayMode == DisplayMode.DUSK) {
            DisplayMode.SUNLIGHT
        } else {
            DisplayMode.DUSK
        }
        setDisplayMode(next)
    }

    fun setForceOfflineMap(enabled: Boolean) {
        viewModelScope.launch { repository.setForceOfflineMap(enabled) }
    }

    fun setGlovedHandMode(enabled: Boolean) {
        viewModelScope.launch { repository.setGlovedHandMode(enabled) }
    }

    fun setGuardPatrolMode(enabled: Boolean) {
        viewModelScope.launch { repository.setGuardPatrolMode(enabled) }
    }

    fun clearSnackbar() {
        snackbarFlow.value = null
    }

    private data class CoreDataBundle(
        val lots: List<ParkingLotEntity>,
        val activeSpot: ActiveSpotEntity?,
        val settings: UserSettings,
        val savedNow: Boolean,
        val isOnline: Boolean
    )

    private data class NavBundle(
        val tab: AppTab,
        val selectedLotId: String,
        val isSaveSheetOpen: Boolean,
        val isQrScannerOpen: Boolean,
        val spotDraft: SpotDraft
    )

    private data class TelemetryBundle(
        val riderLocation: RiderLocation?,
        val hasLocationPermission: Boolean,
        val compassHeading: CompassHeading,
        val snackbarMessage: String?
    )

    private data class AuthCloudBundle(
        val googleUser: GoogleUserSummary?,
        val cloudProfile: UserProfile?,
        val cloudSpots: List<CloudSpotRecord>,
        val authError: String?,
        val cloudSyncError: String?
    )

    private data class PhoneAndReadyBundle(
        val phoneAuth: PhoneAuthUiState,
        val isAuthInitialized: Boolean
    )
}
