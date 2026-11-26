package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sensors.CampusGeoMath
import com.example.ui.ParkPinUiState
import com.example.ui.components.CampusMapView
import com.example.ui.components.FloatingMapCircleButton
import com.example.ui.components.PhotoZoomDialog
import com.example.ui.components.SavedOfflineBadge
import com.example.ui.components.UberPrimaryButton
import com.example.ui.components.UberSecondaryButton
import com.example.ui.components.UberSheetDragHandle
import com.example.ui.components.formatDurationShort
import com.example.ui.components.isDarkModeActive
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParkAmber
import com.example.ui.theme.ParkOpenGreen
import com.example.ui.theme.ParkOpenGreenBright
import com.example.ui.theme.ParkOpenTintDark
import com.example.ui.theme.ParkOpenTintLight
import com.example.ui.theme.UberPureWhite
import com.example.ui.theme.UberRouteBlue

@Composable
fun FindScreen(
    uiState: ParkPinUiState,
    onSelectLot: (String) -> Unit,
    onFoundMyBike: () -> Unit,
    onShareSpot: () -> Unit,
    onReportBoxedIn: () -> Unit,
    onGoToPark: () -> Unit,
    onAddLandmarkPhoto: () -> Unit
) {
    val isDark = isDarkModeActive(uiState.settings.displayMode)
    val spot = uiState.activeSpot
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var showZoomedPhoto by remember { mutableStateOf(false) }

    if (spot == null) {
        EmptyFindState(
            lastRetrievalSeconds = uiState.settings.lastRetrievalSeconds,
            glovedHandMode = uiState.settings.glovedHandMode,
            onGoToPark = onGoToPark
        )
        return
    }

    val riderCoords = uiState.effectiveRiderCoords()
    val distanceMeters = remember(riderCoords, spot.latitude, spot.longitude) {
        CampusGeoMath.distanceMeters(
            riderCoords.first,
            riderCoords.second,
            spot.latitude,
            spot.longitude
        ).coerceAtLeast(12f)
    }
    val walkMinutes = CampusGeoMath.walkMinutesFromMeters(distanceMeters)
    val targetBearing = remember(riderCoords, spot.latitude, spot.longitude) {
        CampusGeoMath.bearingDegrees(
            riderCoords.first,
            riderCoords.second,
            spot.latitude,
            spot.longitude
        )
    }
    val relativeAngle = if (uiState.compassHeading.hasHardwareSensor) {
        CampusGeoMath.relativeBearing(targetBearing, uiState.compassHeading.azimuthDegrees)
    } else {
        targetBearing
    }
    val animatedArrowAngle by animateFloatAsState(
        targetValue = relativeAngle,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "compass_arrow_angle"
    )
    val cardinal = CampusGeoMath.cardinalDirection(targetBearing)

    val compassFg = if (isDark) ParkOpenGreenBright else ParkOpenGreen
    val compassBg = if (isDark) ParkOpenTintDark else ParkOpenTintLight

    Column(modifier = Modifier.fillMaxSize()) {
        // Top live walk-back map
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.38f)
        ) {
            CampusMapView(
                lots = uiState.lots,
                selectedLotId = spot.lotId,
                activeSpot = spot,
                riderCoords = riderCoords,
                hasLocationPermission = uiState.hasLocationPermission,
                useGoogleMaps = uiState.useGoogleMapsEngine,
                isDark = isDark,
                showWalkRoute = true,
                recenterTrigger = recenterTrigger,
                onSelectLot = onSelectLot,
                modifier = Modifier.fillMaxSize()
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.shadow(6.dp, RoundedCornerShape(999.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Explore,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Walk-Back Guide · ${spot.lotName}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                FloatingMapCircleButton(
                    icon = Icons.Filled.MyLocation,
                    contentDescription = "Recenter route",
                    onClick = { recenterTrigger++ },
                    testTag = "find_recenter_button"
                )
            }
        }

        // Bottom Uber Walk-Back Compass + Enlarged Tap-to-Zoom Landmark Photo Card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.62f)
                .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UberSheetDragHandle()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Hero Walk-Back Compass Beacon (Slide 19)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = compassBg,
                        border = BorderStroke(1.5.dp, compassFg.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("walk_back_compass_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Live rotating directional arrow ring
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(compassFg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Navigation,
                                    contentDescription = "Compass arrow pointing toward parked scooter",
                                    tint = UberPureWhite,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .rotate(animatedArrowAngle)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = CampusGeoMath.formatDistance(distanceMeters),
                                        style = MaterialTheme.typography.displayLarge.copy(
                                            fontFamily = MonoFontFamily
                                        ),
                                        color = compassFg
                                    )
                                    Text(
                                        text = "$walkMinutes min · $cardinal",
                                        style = MaterialTheme.typography.titleSmall.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                Text(
                                    text = "${spot.lotName} · Row ${spot.zoneCode}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (uiState.compassHeading.hasHardwareSensor) {
                                        "Live compass locked · Parked ${formatDurationShort(spot.savedAtMillis)} ago"
                                    } else {
                                        "Bearing $cardinal (${targetBearing.toInt()}°) · Saved ${formatDurationShort(spot.savedAtMillis)} ago"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Offline status + Landmark Tag Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SavedOfflineBadge(isDark = isDark)
                        if (spot.landmarkChip.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = spot.landmarkChip,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    if (spot.note.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Landmark Note: ${spot.note}",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    // Enlarged Landmark Photo Card with Tap-to-Zoom (PDF Slide 20 Finding 3)
                    if (spot.photoUri != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(205.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                .clickable { showZoomedPhoto = true }
                                .testTag("find_enlarged_photo_preview")
                        ) {
                            AsyncImage(
                                model = spot.photoUri,
                                contentDescription = "Saved landmark photo, tap to zoom",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ZoomIn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Tap photo to zoom",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onAddLandmarkPhoto)
                                .testTag("find_add_photo_prompt")
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddAPhoto,
                                    contentDescription = null,
                                    tint = UberRouteBlue,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = "No landmark photo saved",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Tap to attach a pillar photo for dusk retrieval",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // Secondary actions: Share Spot with Friend & Boxed In? Guard Alert
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        UberSecondaryButton(
                            text = "Share Spot",
                            onClick = onShareSpot,
                            icon = Icons.Filled.Share,
                            glovedHandMode = uiState.settings.glovedHandMode,
                            modifier = Modifier.weight(1f),
                            testTag = "share_spot_button"
                        )
                        UberSecondaryButton(
                            text = "Call Guard",
                            onClick = onReportBoxedIn,
                            icon = Icons.Filled.ReportProblem,
                            glovedHandMode = uiState.settings.glovedHandMode,
                            modifier = Modifier.weight(1f),
                            testTag = "find_boxed_in_button"
                        )
                    }
                }

                // Giant lower thumb-zone CTA (Auto-expiry privacy clears spot & photo)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    UberPrimaryButton(
                        text = "I Found My Bike",
                        onClick = onFoundMyBike,
                        icon = Icons.Filled.CheckCircle,
                        glovedHandMode = uiState.settings.glovedHandMode,
                        containerColor = ParkAmber,
                        contentColor = UberPureWhite,
                        testTag = "found_my_bike_button"
                    )
                    Text(
                        text = "Auto-expiry privacy: clears saved bay & deletes photo",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showZoomedPhoto && spot.photoUri != null) {
        PhotoZoomDialog(
            photoUri = spot.photoUri,
            caption = "${spot.lotName} · Row ${spot.zoneCode}" +
                if (spot.landmarkChip.isNotBlank()) " · ${spot.landmarkChip}" else "",
            onDismiss = { showZoomedPhoto = false }
        )
    }
}

@Composable
private fun EmptyFindState(
    lastRetrievalSeconds: Int?,
    glovedHandMode: Boolean,
    onGoToPark: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.TwoWheeler,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(44.dp)
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = "No active parked spot",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Save your two-wheeler bay in 1 tap when you arrive so ParkPin can guide you straight back at 5 PM — even offline.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (lastRetrievalSeconds != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer
            ) {
                Text(
                    text = "Last bike retrieved in ${lastRetrievalSeconds}s",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(28.dp))
        UberPrimaryButton(
            text = "+ Park Here Now",
            onClick = onGoToPark,
            glovedHandMode = glovedHandMode,
            testTag = "empty_find_park_button"
        )
    }
}
