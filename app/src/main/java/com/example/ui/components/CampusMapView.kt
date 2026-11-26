package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveSpotEntity
import com.example.data.LotStatus
import com.example.data.LpuCampusData
import com.example.data.ParkingLotEntity
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParkAmber
import com.example.ui.theme.ParkAmberBright
import com.example.ui.theme.ParkFullRed
import com.example.ui.theme.ParkFullRedBright
import com.example.ui.theme.ParkOpenGreen
import com.example.ui.theme.ParkOpenGreenBright
import com.example.ui.theme.UberBlack
import com.example.ui.theme.UberPureWhite
import com.example.ui.theme.UberRouteBlue
import com.example.ui.theme.UberRouteBlueLight
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.roundToInt

private const val UBER_DAY_MAP_STYLE = """
[
  {"featureType":"poi","stylers":[{"visibility":"off"}]},
  {"featureType":"transit","stylers":[{"visibility":"off"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#ffffff"}]},
  {"featureType":"road.arterial","elementType":"geometry","stylers":[{"color":"#f2f4f7"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#e2e8f0"}]},
  {"featureType":"landscape","elementType":"geometry","stylers":[{"color":"#eef1f5"}]},
  {"featureType":"landscape.natural","elementType":"geometry","stylers":[{"color":"#dfece4"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#cfe2f3"}]}
]
"""

private const val UBER_DUSK_MAP_STYLE = """
[
  {"elementType":"geometry","stylers":[{"color":"#161920"}]},
  {"elementType":"labels.text.fill","stylers":[{"color":"#9aa5b1"}]},
  {"elementType":"labels.text.stroke","stylers":[{"color":"#161920"}]},
  {"featureType":"poi","stylers":[{"visibility":"off"}]},
  {"featureType":"road","elementType":"geometry","stylers":[{"color":"#272c37"}]},
  {"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#343b4a"}]},
  {"featureType":"landscape.natural","elementType":"geometry","stylers":[{"color":"#17241e"}]},
  {"featureType":"water","elementType":"geometry","stylers":[{"color":"#0f1d2e"}]}
]
"""

@Composable
fun CampusMapView(
    lots: List<ParkingLotEntity>,
    selectedLotId: String,
    activeSpot: ActiveSpotEntity?,
    riderCoords: Pair<Double, Double>,
    hasLocationPermission: Boolean,
    useGoogleMaps: Boolean,
    isDark: Boolean,
    showWalkRoute: Boolean,
    recenterTrigger: Int,
    onSelectLot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (useGoogleMaps) {
        LiveGoogleCampusMap(
            lots = lots,
            selectedLotId = selectedLotId,
            activeSpot = activeSpot,
            riderCoords = riderCoords,
            hasLocationPermission = hasLocationPermission,
            isDark = isDark,
            showWalkRoute = showWalkRoute,
            recenterTrigger = recenterTrigger,
            onSelectLot = onSelectLot,
            modifier = modifier
        )
    } else {
        OfflineLpuTacticalMap(
            lots = lots,
            selectedLotId = selectedLotId,
            activeSpot = activeSpot,
            isDark = isDark,
            showWalkRoute = showWalkRoute,
            recenterTrigger = recenterTrigger,
            onSelectLot = onSelectLot,
            modifier = modifier
        )
    }
}

@Composable
private fun LiveGoogleCampusMap(
    lots: List<ParkingLotEntity>,
    selectedLotId: String,
    activeSpot: ActiveSpotEntity?,
    riderCoords: Pair<Double, Double>,
    hasLocationPermission: Boolean,
    isDark: Boolean,
    showWalkRoute: Boolean,
    recenterTrigger: Int,
    onSelectLot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val defaultCenter = LatLng(LpuCampusData.CAMPUS_CENTER_LAT, LpuCampusData.CAMPUS_CENTER_LNG)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultCenter, 16.2f)
    }

    LaunchedEffect(selectedLotId, recenterTrigger, showWalkRoute, activeSpot?.id) {
        val target = when {
            showWalkRoute && activeSpot != null -> LatLng(activeSpot.latitude, activeSpot.longitude)
            else -> lots.firstOrNull { it.id == selectedLotId }?.let { LatLng(it.latitude, it.longitude) } ?: defaultCenter
        }
        val zoom = if (showWalkRoute && activeSpot != null) 17.2f else 16.4f
        cameraPositionState.animate(
            update = CameraUpdateFactory.newLatLngZoom(target, zoom),
            durationMs = 450
        )
    }

    val mapStyle = remember(isDark) {
        MapStyleOptions(if (isDark) UBER_DUSK_MAP_STYLE else UBER_DAY_MAP_STYLE)
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission,
            mapStyleOptions = mapStyle
        ),
        uiSettings = MapUiSettings(
            myLocationButtonEnabled = false,
            zoomControlsEnabled = false,
            compassEnabled = false,
            mapToolbarEnabled = false
        )
    ) {
        lots.forEach { lot ->
            val hue = when (lot.lotStatus()) {
                LotStatus.OPEN -> BitmapDescriptorFactory.HUE_GREEN
                LotStatus.FILLING -> BitmapDescriptorFactory.HUE_ORANGE
                LotStatus.FULL -> BitmapDescriptorFactory.HUE_RED
            }
            val snippet = if (lot.lotStatus() == LotStatus.FULL) {
                "FULL · Redirect to nearest open lot"
            } else {
                "${lot.openBays} bays open · ${lot.walkMinutes} min walk"
            }
            Marker(
                state = MarkerState(position = LatLng(lot.latitude, lot.longitude)),
                title = lot.name,
                snippet = snippet,
                icon = BitmapDescriptorFactory.defaultMarker(hue),
                onClick = {
                    onSelectLot(lot.id)
                    false
                }
            )
        }

        if (activeSpot != null) {
            val spotLatLng = LatLng(activeSpot.latitude, activeSpot.longitude)
            Marker(
                state = MarkerState(position = spotLatLng),
                title = "Parked: ${activeSpot.lotName} · Zone ${activeSpot.zoneCode}",
                snippet = activeSpot.landmarkChip.ifBlank { activeSpot.note.ifBlank { "Saved offline" } },
                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
            )

            if (showWalkRoute) {
                val riderLatLng = LatLng(riderCoords.first, riderCoords.second)
                Polyline(
                    points = listOf(riderLatLng, spotLatLng),
                    color = if (isDark) UberRouteBlueLight else UberRouteBlue,
                    width = 12f,
                    pattern = listOf(Dash(24f), Gap(12f))
                )
            }
        }
    }
}

/**
 * Uber-grade Offline LPU Campus Tactical Map:
 * Works with zero signal/basement coverage (PDF Slide 4, 8, 21) and renders LPU's
 * two-wheeler lots (Main Gate, Block 32-34, Uni-Mall, Block 55-57, BH-1) with pan/zoom.
 */
@Composable
private fun OfflineLpuTacticalMap(
    lots: List<ParkingLotEntity>,
    selectedLotId: String,
    activeSpot: ActiveSpotEntity?,
    isDark: Boolean,
    showWalkRoute: Boolean,
    recenterTrigger: Int,
    onSelectLot: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(recenterTrigger) {
        scale = 1f
        panOffset = Offset.Zero
    }

    val pulseTransition = rememberInfiniteTransition(label = "rider_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val mapBg = if (isDark) Color(0xFF13161D) else Color(0xFFEBEFF5)
    val campusLawn = if (isDark) Color(0xFF16261E) else Color(0xFFD8EBDF)
    val buildingFill = if (isDark) Color(0xFF1E2430) else Color(0xFFDCE2EC)
    val buildingStroke = if (isDark) Color(0xFF2D3545) else Color(0xFFC5CFDD)
    val roadMain = if (isDark) Color(0xFF2C3342) else Color(0xFFFFFFFF)
    val roadHighway = if (isDark) Color(0xFF384152) else Color(0xFFD6DEE8)
    val routeColor = if (isDark) UberRouteBlueLight else UberRouteBlue

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(mapBg)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (scale * zoom).coerceIn(0.92f, 2.2f)
                    scale = newScale
                    val maxPan = 220f * (newScale - 0.8f)
                    panOffset = Offset(
                        x = (panOffset.x + pan.x).coerceIn(-maxPan, maxPan),
                        y = (panOffset.y + pan.y).coerceIn(-maxPan, maxPan)
                    )
                }
            }
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()

        fun toScreen(nx: Float, ny: Float): Offset {
            val cx = widthPx * 0.5f
            val cy = heightPx * 0.5f
            val rawX = nx * widthPx
            val rawY = ny * heightPx
            return Offset(
                x = cx + (rawX - cx) * scale + panOffset.x,
                y = cy + (rawY - cy) * scale + panOffset.y
            )
        }

        val riderNormX = 0.44f
        val riderNormY = 0.48f

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Campus green lawn patches
            val lawn1 = toScreen(0.24f, 0.20f)
            drawRoundRect(
                color = campusLawn,
                topLeft = lawn1,
                size = Size(widthPx * 0.24f * scale, heightPx * 0.18f * scale),
                cornerRadius = CornerRadius(24f * scale, 24f * scale)
            )
            val lawn2 = toScreen(0.54f, 0.50f)
            drawRoundRect(
                color = campusLawn,
                topLeft = lawn2,
                size = Size(widthPx * 0.16f * scale, heightPx * 0.14f * scale),
                cornerRadius = CornerRadius(20f * scale, 20f * scale)
            )

            // Academic blocks (Block 32-34, Uni-Mall, Block 55-57, BH-1)
            val blocks = listOf(
                Triple(0.46f, 0.21f, Size(0.18f, 0.10f)), // Block 32-34
                Triple(0.66f, 0.53f, Size(0.17f, 0.11f)), // Uni-Mall
                Triple(0.73f, 0.14f, Size(0.15f, 0.08f)), // Block 55-57
                Triple(0.31f, 0.69f, Size(0.16f, 0.09f))  // BH-1
            )
            blocks.forEach { (bx, by, bSize) ->
                val tl = toScreen(bx, by)
                val sz = Size(widthPx * bSize.width * scale, heightPx * bSize.height * scale)
                drawRoundRect(
                    color = buildingFill,
                    topLeft = tl,
                    size = sz,
                    cornerRadius = CornerRadius(12f * scale, 12f * scale)
                )
                drawRoundRect(
                    color = buildingStroke,
                    topLeft = tl,
                    size = sz,
                    cornerRadius = CornerRadius(12f * scale, 12f * scale),
                    style = Stroke(width = 2.5f)
                )
            }

            // NH-44 / GT Road along left-bottom approach
            val hwStart = toScreen(0.05f, 0.98f)
            val hwEnd = toScreen(0.14f, 0.02f)
            drawLine(
                color = roadHighway,
                start = hwStart,
                end = hwEnd,
                strokeWidth = 26f * scale,
                cap = StrokeCap.Round
            )

            // Main Gate to Campus Spine Road
            val spinePath = Path().apply {
                val p0 = toScreen(0.10f, 0.62f)
                val p1 = toScreen(0.28f, 0.60f)
                val p2 = toScreen(0.46f, 0.48f)
                val p3 = toScreen(0.62f, 0.36f)
                val p4 = toScreen(0.86f, 0.24f)
                moveTo(p0.x, p0.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                lineTo(p3.x, p3.y)
                lineTo(p4.x, p4.y)
            }
            drawPath(
                path = spinePath,
                color = roadMain,
                style = Stroke(width = 16f * scale, cap = StrokeCap.Round)
            )

            // Branch road to Uni-Mall & BH-1
            val southBranch = Path().apply {
                val s0 = toScreen(0.44f, 0.48f)
                val s1 = toScreen(0.54f, 0.68f)
                val s2 = toScreen(0.76f, 0.68f)
                moveTo(s0.x, s0.y)
                lineTo(s1.x, s1.y)
                lineTo(s2.x, s2.y)
            }
            drawPath(
                path = southBranch,
                color = roadMain,
                style = Stroke(width = 12f * scale, cap = StrokeCap.Round)
            )

            // Active walk-back route polyline (Uber Route Blue dashed line)
            if (activeSpot != null && showWalkRoute) {
                val startPt = toScreen(riderNormX, riderNormY)
                val midPt = toScreen(
                    (riderNormX + activeSpot.mapX) * 0.5f,
                    activeSpot.mapY
                )
                val endPt = toScreen(activeSpot.mapX, activeSpot.mapY)
                val routePath = Path().apply {
                    moveTo(startPt.x, startPt.y)
                    lineTo(midPt.x, midPt.y)
                    lineTo(endPt.x, endPt.y)
                }
                drawPath(
                    path = routePath,
                    color = routeColor.copy(alpha = 0.28f),
                    style = Stroke(width = 18f * scale, cap = StrokeCap.Round)
                )
                drawPath(
                    path = routePath,
                    color = routeColor,
                    style = Stroke(
                        width = 8f * scale,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 14f), 0f)
                    )
                )
            }

            // Rider live pulsing location halo
            val riderPos = toScreen(riderNormX, riderNormY)
            drawCircle(
                color = routeColor.copy(alpha = pulseAlpha),
                radius = 28f * pulseScale,
                center = riderPos
            )
            drawCircle(
                color = UberPureWhite,
                radius = 12f,
                center = riderPos
            )
            drawCircle(
                color = routeColor,
                radius = 8f,
                center = riderPos
            )
        }

        // Subtle landmark labels on the canvas
        val roadLabelPos = toScreen(0.08f, 0.34f)
        Text(
            text = "GT ROAD · NH-44",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, letterSpacing = 1.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.offset {
                IntOffset(roadLabelPos.x.roundToInt(), roadLabelPos.y.roundToInt())
            }
        )

        // Interactive Uber-style Lot Pills
        lots.forEach { lot ->
            val pos = toScreen(lot.mapX, lot.mapY)
            val isSelected = lot.id == selectedLotId
            val isParkedHere = activeSpot?.lotId == lot.id
            val statusColor = when (lot.lotStatus()) {
                LotStatus.OPEN -> if (isDark) ParkOpenGreenBright else ParkOpenGreen
                LotStatus.FILLING -> if (isDark) ParkAmberBright else ParkAmber
                LotStatus.FULL -> if (isDark) ParkFullRedBright else ParkFullRed
            }

            Surface(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (pos.x - 130f).roundToInt(),
                            (pos.y - 46f).roundToInt()
                        )
                    }
                    .shadow(if (isSelected || isParkedHere) 10.dp else 4.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSelectLot(lot.id) }
                    .testTag("map_pin_${lot.id}"),
                color = when {
                    isParkedHere -> UberRouteBlue
                    isSelected -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.surface
                },
                border = BorderStroke(
                    width = if (isSelected || isParkedHere) 2.dp else 1.dp,
                    color = if (isParkedHere) UberPureWhite else statusColor
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isParkedHere) {
                        Icon(
                            imageVector = Icons.Filled.TwoWheeler,
                            contentDescription = "Parked bike pin",
                            tint = UberPureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                    }
                    Column {
                        Text(
                            text = if (isParkedHere && activeSpot != null) {
                                "${lot.shortName} · ${activeSpot.zoneCode}"
                            } else {
                                lot.shortName
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                isParkedHere -> UberPureWhite
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                        Text(
                            text = if (isParkedHere) {
                                "MY BIKE"
                            } else if (lot.lotStatus() == LotStatus.FULL) {
                                "FULL"
                            } else {
                                "${lot.openBays} open"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = MonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = when {
                                isParkedHere -> UberPureWhite.copy(alpha = 0.9f)
                                isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                else -> statusColor
                            }
                        )
                    }
                }
            }
        }
    }
}
