package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LotStatus
import com.example.data.LpuCampusData
import com.example.data.ParkingLotEntity
import com.example.ui.ParkPinUiState
import com.example.ui.components.LotStatusBadge
import com.example.ui.components.UberPrimaryButton
import com.example.ui.components.UberSecondaryButton
import com.example.ui.components.formatTimeAgo
import com.example.ui.components.isDarkModeActive
import com.example.ui.components.lotStatusColors
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.ParkAmber
import com.example.ui.theme.ParkFullRed
import com.example.ui.theme.ParkOpenGreen

@Composable
fun LotsScreen(
    uiState: ParkPinUiState,
    onToggleGuardPatrolMode: (Boolean) -> Unit,
    onParkAtLot: (String) -> Unit,
    onRedirectNearestOpen: () -> Unit,
    onGuardSetStatus: (ParkingLotEntity, LotStatus) -> Unit,
    onGuardAdjustBays: (ParkingLotEntity, Int) -> Unit
) {
    val isDark = isDarkModeActive(uiState.settings.displayMode)
    val isGuardMode = uiState.settings.guardPatrolMode
    var rulesExpanded by remember { mutableStateOf(true) }

    val totalOpenBays = remember(uiState.lots) { uiState.lots.sumOf { it.openBays } }
    val openLotCount = remember(uiState.lots) { uiState.lots.count { it.openBays > 0 } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Live Two-Wheeler Lots",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                // Rider View / Guard Patrol segmented pill (PDF Slide 12 & 13)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        SegmentedRolePill(
                            label = "Rider View",
                            selected = !isGuardMode,
                            onClick = { onToggleGuardPatrolMode(false) },
                            modifier = Modifier.weight(1f),
                            testTag = "lots_rider_view_tab"
                        )
                        SegmentedRolePill(
                            label = "Guard Patrol",
                            selected = isGuardMode,
                            onClick = { onToggleGuardPatrolMode(true) },
                            modifier = Modifier.weight(1f),
                            testTag = "lots_guard_patrol_tab"
                        )
                    }
                }

                // Campus-wide live summary banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isGuardMode) "Guard Patrol Quick-Update" else "$totalOpenBays bays open across $openLotCount lots",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Text(
                                text = if (isGuardMode) {
                                    "Tap Open / Filling / Full on patrol rounds to notify incoming riders."
                                } else {
                                    "Check fullness before reaching Main Gate to avoid circling."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.82f)
                            )
                        }
                        if (!isGuardMode && uiState.nearestOpenLot != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier
                                    .padding(start = 10.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onRedirectNearestOpen)
                                    .testTag("lots_best_open_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Best Lot",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        items(uiState.lots, key = { it.id }) { lot ->
            LotDetailCard(
                lot = lot,
                isDark = isDark,
                isGuardMode = isGuardMode,
                glovedHandMode = uiState.settings.glovedHandMode,
                nearestOpenName = uiState.nearestOpenLot?.shortName,
                onParkHere = { onParkAtLot(lot.id) },
                onRedirectOpen = onRedirectNearestOpen,
                onGuardSetStatus = { status -> onGuardSetStatus(lot, status) },
                onGuardAdjustBays = { delta -> onGuardAdjustBays(lot, delta) }
            )
        }

        // Gate & Timing Rules accordion (PDF Slide 16)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { rulesExpanded = !rulesExpanded }
                            .padding(vertical = 4.dp)
                            .testTag("gate_rules_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Gavel,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Gate & Timing Rules",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Icon(
                            imageVector = if (rulesExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = if (rulesExpanded) "Collapse rules" else "Expand rules"
                        )
                    }

                    AnimatedVisibility(visible = rulesExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LpuCampusData.gateRules.forEach { rule ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = rule.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = MaterialTheme.colorScheme.surface
                                            ) {
                                                Text(
                                                    text = rule.badge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = rule.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun SegmentedRolePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LotDetailCard(
    lot: ParkingLotEntity,
    isDark: Boolean,
    isGuardMode: Boolean,
    glovedHandMode: Boolean,
    nearestOpenName: String?,
    onParkHere: () -> Unit,
    onRedirectOpen: () -> Unit,
    onGuardSetStatus: (LotStatus) -> Unit,
    onGuardAdjustBays: (Int) -> Unit
) {
    val status = lot.lotStatus()
    val (statusFg, _) = lotStatusColors(status, isDark)
    val occupancyFraction = if (lot.totalBays > 0) {
        ((lot.totalBays - lot.openBays).toFloat() / lot.totalBays).coerceIn(0f, 1f)
    } else 1f

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lot_card_${lot.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusFg.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TwoWheeler,
                            contentDescription = null,
                            tint = statusFg
                        )
                    }
                    Column {
                        Text(
                            text = lot.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = lot.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                LotStatusBadge(
                    status = status,
                    openBays = lot.openBays,
                    isDark = isDark
                )
            }

            // Capacity fill meter
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { occupancyFraction },
                    color = statusFg,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(99.dp))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${lot.openBays} / ${lot.totalBays} bays open · ${lot.walkMinutes} min walk",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Guard · ${formatTimeAgo(lot.updatedAtMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Dusk lighting & Staff-friendly badges (Honoring Persona 2 Prof. Meenakshi Sharma)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = ParkAmber,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = lot.lightingNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                if (lot.staffFriendly) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ParkOpenGreen.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = ParkOpenGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Staff Bay",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParkOpenGreen
                            )
                        }
                    }
                }
            }

            if (isGuardMode) {
                // Guard Patrol 1-Tap Fullness Controls (PDF Slide 12 & 13)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Guard 1-Tap Status Update",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GuardQuickStatusButton(
                                label = "Open",
                                selected = status == LotStatus.OPEN,
                                accent = ParkOpenGreen,
                                onClick = { onGuardSetStatus(LotStatus.OPEN) },
                                modifier = Modifier.weight(1f),
                                testTag = "guard_open_${lot.id}"
                            )
                            GuardQuickStatusButton(
                                label = "Filling",
                                selected = status == LotStatus.FILLING,
                                accent = ParkAmber,
                                onClick = { onGuardSetStatus(LotStatus.FILLING) },
                                modifier = Modifier.weight(1f),
                                testTag = "guard_filling_${lot.id}"
                            )
                            GuardQuickStatusButton(
                                label = "Full",
                                selected = status == LotStatus.FULL,
                                accent = ParkFullRed,
                                onClick = { onGuardSetStatus(LotStatus.FULL) },
                                modifier = Modifier.weight(1f),
                                testTag = "guard_full_${lot.id}"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Fine-tune open bays:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                IconButton(
                                    onClick = { onGuardAdjustBays(-5) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .testTag("guard_minus_${lot.id}")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease open bays by 5")
                                }
                                Text(
                                    text = "${lot.openBays}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )
                                IconButton(
                                    onClick = { onGuardAdjustBays(5) },
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .testTag("guard_plus_${lot.id}")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase open bays by 5")
                                }
                            }
                        }
                    }
                }
            } else {
                // Rider action CTA
                if (status == LotStatus.FULL && nearestOpenName != null) {
                    UberSecondaryButton(
                        text = "Lot Full · Redirect to $nearestOpenName",
                        onClick = onRedirectOpen,
                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                        glovedHandMode = glovedHandMode,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "lot_redirect_${lot.id}"
                    )
                } else {
                    UberPrimaryButton(
                        text = "Park at ${lot.shortName}",
                        onClick = onParkHere,
                        glovedHandMode = glovedHandMode,
                        testTag = "lot_park_${lot.id}"
                    )
                }
            }
        }
    }
}

@Composable
private fun GuardQuickStatusButton(
    label: String,
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) accent else MaterialTheme.colorScheme.outline),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
