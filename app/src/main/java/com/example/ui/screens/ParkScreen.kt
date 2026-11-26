package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EditLocationAlt
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.ActiveSpotEntity
import com.example.data.LotStatus
import com.example.data.LpuCampusData
import com.example.data.ParkingLotEntity
import com.example.ui.ParkPinUiState
import com.example.ui.SpotDraft
import com.example.ui.components.CampusMapView
import com.example.ui.components.FloatingMapCircleButton
import com.example.ui.components.GlovedQuickChip
import com.example.ui.components.LotStatusBadge
import com.example.ui.components.OfflineModeChip
import com.example.ui.components.PhotoZoomDialog
import com.example.ui.components.SavedOfflineBadge
import com.example.ui.components.UberPrimaryButton
import com.example.ui.components.UberSecondaryButton
import com.example.ui.components.UberSheetDragHandle
import com.example.ui.components.formatDurationShort
import com.example.ui.components.isDarkModeActive
import com.example.ui.components.lotStatusColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParkAmber
import com.example.ui.theme.ParkFullRed
import com.example.ui.theme.ParkFullRedBright
import com.example.ui.theme.ParkFullTintDark
import com.example.ui.theme.ParkFullTintLight
import com.example.ui.theme.ParkOpenGreen
import com.example.ui.theme.UberRouteBlue

@Composable
fun ParkScreen(
    uiState: ParkPinUiState,
    onSelectLot: (String) -> Unit,
    onOpenSaveSheet: () -> Unit,
    onCloseSaveSheet: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onRedirectNearestOpen: () -> Unit,
    onDraftLotChange: (String) -> Unit,
    onDraftZoneChange: (String) -> Unit,
    onDraftChipChange: (String) -> Unit,
    onDraftNoteChange: (String) -> Unit,
    onTakeLandmarkPhoto: () -> Unit,
    onPickLandmarkPhoto: () -> Unit,
    onClearDraftPhoto: () -> Unit,
    onSaveSpotOffline: () -> Unit,
    onNavigateToFind: () -> Unit,
    onToggleDisplayMode: () -> Unit,
    onToggleOfflineMap: () -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    val isDark = isDarkModeActive(uiState.settings.displayMode)
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var zoomedPhotoUri by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = uiState.isSaveSheetOpen) {
        onCloseSaveSheet()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed Uber map layer
        CampusMapView(
            lots = uiState.lots,
            selectedLotId = uiState.selectedLotId,
            activeSpot = uiState.activeSpot,
            riderCoords = uiState.effectiveRiderCoords(),
            hasLocationPermission = uiState.hasLocationPermission,
            useGoogleMaps = uiState.useGoogleMapsEngine,
            isDark = isDark,
            showWalkRoute = uiState.activeSpot != null,
            recenterTrigger = recenterTrigger,
            onSelectLot = onSelectLot,
            modifier = Modifier.fillMaxSize()
        )

        // Floating top Uber bar (Brand pill + Sunlight/Dusk + Offline Map toggle)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.shadow(6.dp, RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TwoWheeler,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "ParkPin Campus",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "LPU Two-Wheeler Lots",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FloatingMapCircleButton(
                        icon = if (isDark) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                        contentDescription = if (isDark) "Switch to Sunlight mode" else "Switch to Dusk dark mode",
                        onClick = onToggleDisplayMode,
                        testTag = "toggle_theme_button"
                    )
                    FloatingMapCircleButton(
                        icon = Icons.Filled.MyLocation,
                        contentDescription = "Recenter map",
                        onClick = {
                            if (!uiState.hasLocationPermission) {
                                onRequestLocationPermission()
                            }
                            recenterTrigger++
                        },
                        testTag = "recenter_map_button"
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OfflineModeChip(
                    isOffline = !uiState.useGoogleMapsEngine,
                    onClick = onToggleOfflineMap,
                    modifier = Modifier.testTag("toggle_offline_map_chip")
                )
                AnimatedVisibility(visible = uiState.lastSavedJustNow || uiState.activeSpot != null) {
                    SavedOfflineBadge(isDark = isDark)
                }
            }
        }

        // Bottom Uber-style anchored action sheet
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .shadow(18.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
        ) {
            AnimatedContent(
                targetState = when {
                    uiState.isSaveSheetOpen -> ParkSheetMode.SAVE_SPOT
                    uiState.activeSpot != null -> ParkSheetMode.ACTIVE_PIN
                    else -> ParkSheetMode.LIVE_LOTS
                },
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "park_sheet_mode"
            ) { mode ->
                when (mode) {
                    ParkSheetMode.SAVE_SPOT -> {
                        SaveSpotSheetContent(
                            lots = uiState.lots,
                            draft = uiState.spotDraft,
                            glovedHandMode = uiState.settings.glovedHandMode,
                            onClose = onCloseSaveSheet,
                            onOpenQrScanner = onOpenQrScanner,
                            onDraftLotChange = onDraftLotChange,
                            onDraftZoneChange = onDraftZoneChange,
                            onDraftChipChange = onDraftChipChange,
                            onDraftNoteChange = onDraftNoteChange,
                            onTakePhoto = onTakeLandmarkPhoto,
                            onPickPhoto = onPickLandmarkPhoto,
                            onClearPhoto = onClearDraftPhoto,
                            onZoomPhoto = { zoomedPhotoUri = it },
                            onSaveSpot = onSaveSpotOffline
                        )
                    }

                    ParkSheetMode.ACTIVE_PIN -> {
                        uiState.activeSpot?.let { spot ->
                            ActiveSpotUberCard(
                                spot = spot,
                                isDark = isDark,
                                glovedHandMode = uiState.settings.glovedHandMode,
                                onGuideMeBack = onNavigateToFind,
                                onUpdateSpot = onOpenSaveSheet,
                                onZoomPhoto = { zoomedPhotoUri = it }
                            )
                        }
                    }

                    ParkSheetMode.LIVE_LOTS -> {
                        LiveLotsUberHomeSheet(
                            lots = uiState.lots,
                            selectedLot = uiState.selectedLot,
                            nearestOpenLot = uiState.nearestOpenLot,
                            isDark = isDark,
                            glovedHandMode = uiState.settings.glovedHandMode,
                            onSelectLot = onSelectLot,
                            onRedirectNearestOpen = onRedirectNearestOpen,
                            onParkHereNow = onOpenSaveSheet,
                            onOpenQrScanner = onOpenQrScanner
                        )
                    }
                }
            }
        }
    }

    zoomedPhotoUri?.let { uri ->
        PhotoZoomDialog(
            photoUri = uri,
            caption = uiState.activeSpot?.let { "${it.lotName} · Row ${it.zoneCode}" } ?: "Landmark Photo Preview",
            onDismiss = { zoomedPhotoUri = null }
        )
    }
}

private enum class ParkSheetMode {
    LIVE_LOTS,
    ACTIVE_PIN,
    SAVE_SPOT
}

@Composable
private fun LiveLotsUberHomeSheet(
    lots: List<ParkingLotEntity>,
    selectedLot: ParkingLotEntity?,
    nearestOpenLot: ParkingLotEntity?,
    isDark: Boolean,
    glovedHandMode: Boolean,
    onSelectLot: (String) -> Unit,
    onRedirectNearestOpen: () -> Unit,
    onParkHereNow: () -> Unit,
    onOpenQrScanner: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        UberSheetDragHandle()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Where are you parking?",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Live guard-updated LPU two-wheeler lots",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Failure path redirect banner from PDF Slide 17 when user selects a FULL lot
        if (selectedLot != null && selectedLot.lotStatus() == LotStatus.FULL && nearestOpenLot != null) {
            val alertFg = if (isDark) ParkFullRedBright else ParkFullRed
            val alertBg = if (isDark) ParkFullTintDark else ParkFullTintLight
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = alertBg,
                border = BorderStroke(1.dp, alertFg.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onRedirectNearestOpen)
                    .testTag("full_lot_redirect_banner")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = alertFg,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedLot.shortName} is FULL",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = alertFg
                        )
                        Text(
                            text = "Redirect to ${nearestOpenLot.shortName} (${nearestOpenLot.openBays} bays open)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Redirect to nearest open lot",
                        tint = alertFg
                    )
                }
            }
        }

        // Uber Ride-Selector style lot rows (Top 3 primary LPU lots: Main Gate, Block 34, Uni-Mall)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            lots.take(3).forEach { lot ->
                val isSelected = lot.id == selectedLot?.id
                val (statusFg, _) = lotStatusColors(lot.lotStatus(), isDark)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLot(lot.id) }
                        .testTag("home_lot_row_${lot.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(statusFg.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.TwoWheeler,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lot.name,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lot.walkMinutes} min walk · Zones ${lot.zonesList().firstOrNull() ?: ""}–${lot.zonesList().lastOrNull() ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        LotStatusBadge(
                            status = lot.lotStatus(),
                            openBays = lot.openBays,
                            isDark = isDark
                        )
                    }
                }
            }
        }

        // Thumb-zone 1-Tap Park CTA + Pole QR shortcut (PDF Slide 21)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UberPrimaryButton(
                text = "+ Park Here Now",
                onClick = onParkHereNow,
                icon = Icons.Filled.AddLocationAlt,
                glovedHandMode = glovedHandMode,
                modifier = Modifier.weight(1f),
                testTag = "park_here_now_button"
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(if (glovedHandMode) 64.dp else 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenQrScanner)
                    .testTag("home_scan_qr_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = "Scan Pole QR Code",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveSpotUberCard(
    spot: ActiveSpotEntity,
    isDark: Boolean,
    glovedHandMode: Boolean,
    onGuideMeBack: () -> Unit,
    onUpdateSpot: () -> Unit,
    onZoomPhoto: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        UberSheetDragHandle()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SavedOfflineBadge(isDark = isDark)
            Text(
                text = "Parked ${formatDurationShort(spot.savedAtMillis)} ago",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${spot.lotName} · Row ${spot.zoneCode}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val landmarkText = listOf(spot.landmarkChip, spot.note)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { "Zone tag saved offline" }
                Text(
                    text = landmarkText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (spot.photoUri != null) {
                AsyncImage(
                    model = spot.photoUri,
                    contentDescription = "Saved landmark thumbnail",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(74.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                        .clickable { onZoomPhoto(spot.photoUri) }
                        .testTag("active_spot_photo_thumb")
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(UberRouteBlue.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = spot.zoneCode,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily),
                        color = UberRouteBlue
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UberPrimaryButton(
                text = "Guide Me Back",
                onClick = onGuideMeBack,
                icon = Icons.Filled.Navigation,
                glovedHandMode = glovedHandMode,
                modifier = Modifier.weight(1f),
                testTag = "guide_me_back_button"
            )
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .size(if (glovedHandMode) 64.dp else 56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onUpdateSpot)
                    .testTag("edit_saved_spot_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.EditLocationAlt,
                        contentDescription = "Update parked spot",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SaveSpotSheetContent(
    lots: List<ParkingLotEntity>,
    draft: SpotDraft,
    glovedHandMode: Boolean,
    onClose: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onDraftLotChange: (String) -> Unit,
    onDraftZoneChange: (String) -> Unit,
    onDraftChipChange: (String) -> Unit,
    onDraftNoteChange: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onZoomPhoto: (String) -> Unit,
    onSaveSpot: () -> Unit
) {
    val activeLot = lots.firstOrNull { it.id == draft.lotId } ?: lots.firstOrNull()
    val zones = activeLot?.zonesList() ?: listOf("B1", "B2", "B3", "B4")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 580.dp)
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        UberSheetDragHandle()

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "1-Tap Spot Saver",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Works offline · Zero typing required",
                    style = MaterialTheme.typography.bodySmall,
                    color = ParkOpenGreen
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("close_save_sheet_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close spot saver"
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Landmark Photo Card (Camera or zero-permission Photo Picker)
            if (draft.photoUri != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                        .clickable { onZoomPhoto(draft.photoUri) }
                ) {
                    AsyncImage(
                        model = draft.photoUri,
                        contentDescription = "Captured landmark photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Landmark Photo Captured",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(
                        onClick = onClearPhoto,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                            .testTag("clear_draft_photo_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove photo",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UberSecondaryButton(
                        text = "Snap Pillar Photo",
                        onClick = onTakePhoto,
                        icon = Icons.Filled.CameraAlt,
                        glovedHandMode = glovedHandMode,
                        modifier = Modifier.weight(1f),
                        testTag = "take_landmark_photo_button"
                    )
                    UberSecondaryButton(
                        text = "Photos",
                        onClick = onPickPhoto,
                        icon = Icons.Filled.PhotoLibrary,
                        glovedHandMode = glovedHandMode,
                        testTag = "pick_landmark_photo_button"
                    )
                }
            }

            // 2. Lot Selector Row
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Parking Lot & Painted Zone",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ParkAmber.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenQrScanner)
                            .testTag("sheet_scan_pole_qr_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                tint = ParkAmber,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Scan Pole QR",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ParkAmber
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    lots.forEach { lot ->
                        GlovedQuickChip(
                            label = lot.shortName,
                            selected = lot.id == draft.lotId,
                            glovedHandMode = glovedHandMode,
                            onClick = { onDraftLotChange(lot.id) },
                            testTag = "draft_lot_${lot.id}"
                        )
                    }
                }

                // Zone Pillar Codes (B1, B2, B3, B4...)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    zones.forEach { zone ->
                        GlovedQuickChip(
                            label = "Row $zone",
                            selected = draft.zoneCode == zone,
                            glovedHandMode = glovedHandMode,
                            onClick = { onDraftZoneChange(zone) },
                            modifier = Modifier.weight(1f),
                            testTag = "draft_zone_$zone"
                        )
                    }
                }
            }

            // 3. Zero-Typing Quick Landmark Chips (Slide 20 Finding 1 & Slide 21 >=50dp targets)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Quick Landmark Tag (1-tap)",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LpuCampusData.quickLandmarkChips.forEach { chip ->
                        GlovedQuickChip(
                            label = chip,
                            selected = draft.landmarkChip == chip,
                            glovedHandMode = glovedHandMode,
                            onClick = { onDraftChipChange(chip) },
                            testTag = "landmark_chip_${chip.lowercase().replace(" ", "_")}"
                        )
                    }
                }
            }

            // 4. Optional Note
            OutlinedTextField(
                value = draft.note,
                onValueChange = onDraftNoteChange,
                label = { Text("Optional note (e.g. Opposite water cooler)") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("landmark_note_input")
            )
        }

        // Giant lower thumb-zone Save CTA (PDF Slide 19 & 21)
        UberPrimaryButton(
            text = "Save Spot (Offline Ready)",
            onClick = onSaveSpot,
            icon = Icons.Filled.AddLocationAlt,
            glovedHandMode = glovedHandMode,
            testTag = "save_spot_offline_button"
        )
    }
}
