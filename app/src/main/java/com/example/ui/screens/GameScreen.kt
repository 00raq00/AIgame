package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RemoveRedEye
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Stairs
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.i18n.AppLanguage
import com.example.game.i18n.GameStrings
import com.example.game.i18n.LevelContentLocalization
import com.example.game.i18n.LocalAppLanguage
import com.example.game.model.BanditAlertState
import com.example.ui.components.MgsOverlay
import com.example.game.model.BanditState
import com.example.game.model.CameraMode
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.GraphicsQuality
import com.example.game.model.GridPos
import com.example.game.model.TrapType
import com.example.ui.components.House3DViewport
import com.example.ui.components.SolitonRadar
import com.example.ui.components.VirtualJoystick
import com.example.ui.theme.BlueprintBorder
import com.example.ui.theme.BlueprintCard
import com.example.ui.theme.BlueprintSlate
import com.example.ui.theme.EvergreenPine
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.MgsCamoHigh
import com.example.ui.theme.MgsCamoMid
import com.example.ui.theme.MgsHudGlass
import com.example.ui.theme.MgsHudHairline
import com.example.ui.theme.MgsOliveKhaki
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TacticalCyan

/**
 * Minimalist Metal Gear Solid 4–Inspired Tactical Stealth HUD:
 * - Over 85% unobstructed edge-to-edge 3D Filament viewport with OTS free-look.
 * - Top-left: Slim armored LIFE gauge, live CAMO INDEX %, dynamic THREAT PHASE bar, and intruder telemetry.
 * - Top-right: Compact camera/shoulder/pause bar + sleek low-opacity Soliton radar.
 * - Bottom-center: Context-sensitive tactical action prompt (only appears when Hide, Stairs, or Lure applies).
 * - Bottom-left: Low-profile translucent thumbstick; Bottom-right: Crouch/Sprint toggle & collapsible Trap drawer.
 */
@Composable
fun GameScreen(
    state: GameUiState,
    currentLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectGraphicsQuality: (GraphicsQuality) -> Unit,
    onToggleAutoFollowCamera: () -> Unit,
    onBack: () -> Unit,
    onSelectFloor: (Int) -> Unit,
    onSelectTrap: (TrapType?) -> Unit,
    onTileTap: (GridPos) -> Unit,
    onStartRaid: () -> Unit,
    onJoystickChange: (Float, Float) -> Unit,
    onToggleSneak: () -> Unit,
    onSetSprinting: (Boolean) -> Unit = { onToggleSneak() },
    onToggleHide: () -> Unit,
    onUseStairs: () -> Unit,
    onTriggerLure: () -> Unit,
    onTogglePause: () -> Unit,
    onToggleSound: () -> Unit,
    onSelectCameraMode: (CameraMode) -> Unit,
    onToggleCameraZoom: () -> Unit,
    onOrbitCamera: (Float) -> Unit,
    onCameraLookDrag: (Float, Float) -> Unit,
    onToggleShoulder: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    hasNextLevel: Boolean,
) {
    val haptics = LocalHapticFeedback.current
    val lang = LocalAppLanguage.current
    var trapDrawerExpanded by remember { mutableStateOf(true) }

    // Auto-expand trap rack during PREP planning, auto-collapse into sleek stealth HUD when live raid starts
    LaunchedEffect(state.phase) {
        trapDrawerExpanded = (state.phase == GamePhase.PREP)
    }

    BackHandler {
        if (state.phase == GamePhase.PLAYING) {
            onTogglePause()
        } else {
            onBack()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MidnightNavy),
    ) {
        MgsOverlay(
            levelKey = state.level.id,
            isPrep = state.phase == GamePhase.PREP,
            chasing = state.bandits.any { it.alertState == BanditAlertState.CHASING },
            polish = lang == AppLanguage.PL,
        )

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 760.dp

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                ) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        House3DViewport(
                            state = state,
                            onTileTap = { pos ->
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTileTap(pos)
                            },
                            onCameraLookDrag = onCameraLookDrag,
                            modifier = Modifier.fillMaxSize(),
                        )
                        MgsTopOverlay(
                            state = state,
                            lang = lang,
                            onBack = onBack,
                            onSelectFloor = onSelectFloor,
                            onTogglePause = onTogglePause,
                            onToggleCameraZoom = onToggleCameraZoom,
                            onToggleAutoFollowCamera = onToggleAutoFollowCamera,
                            onToggleShoulder = onToggleShoulder,
                            onRotateCamera = { onOrbitCamera(45f) },
                            modifier = Modifier.align(Alignment.TopCenter),
                        )
                    }

                    // Tablet / Foldable Tactical Side Console
                    Surface(
                        color = BlueprintSlate.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, MgsHudHairline),
                        modifier = Modifier.width(296.dp).fillMaxHeight(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(12.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            IntruderTelemetryStrip(state.bandits, lang)
                            Spacer(modifier = Modifier.height(8.dp))
                            TrapQuickSlotBar(
                                traps = state.level.availableTraps,
                                selectedTrap = state.selectedTrap,
                                scrap = state.scrap,
                                craftedKits = state.craftedKits,
                                onSelectTrap = onSelectTrap,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ContextActionPrompts(
                                    state = state,
                                    lang = lang,
                                    onToggleHide = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onToggleHide()
                                    },
                                    onUseStairs = onUseStairs,
                                    onTriggerLure = {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onTriggerLure()
                                    },
                                )
                                MgsBottomControls(
                                    state = state,
                                    lang = lang,
                                    trapDrawerExpanded = true,
                                    showDrawerToggle = false,
                                    onToggleTrapDrawer = {},
                                    onStartRaid = onStartRaid,
                                    onJoystickChange = onJoystickChange,
                                    onSetSprinting = onSetSprinting,
                                )
                            }
                        }
                    }
                }
            } else {
                // Edge-to-Edge Portrait Cinematic 3D Layout + Minimalist MGS4 Floating HUD
                Box(modifier = Modifier.fillMaxSize()) {
                    House3DViewport(
                        state = state,
                        onTileTap = { pos ->
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTileTap(pos)
                        },
                        onCameraLookDrag = onCameraLookDrag,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Top Minimalist MGS4 Telemetry + Compact Soliton Radar
                    MgsTopOverlay(
                        state = state,
                        lang = lang,
                        onBack = onBack,
                        onSelectFloor = onSelectFloor,
                        onTogglePause = onTogglePause,
                        onToggleCameraZoom = onToggleCameraZoom,
                        onToggleAutoFollowCamera = onToggleAutoFollowCamera,
                        onToggleShoulder = onToggleShoulder,
                        onRotateCamera = { onOrbitCamera(45f) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding(),
                    )

                    // Bottom Minimalist Controls + Context Prompts + Collapsible Quick-Slot Trap Rack
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color.Transparent,
                                    0.55f to MidnightNavy.copy(alpha = 0.34f),
                                    1f to MidnightNavy.copy(alpha = 0.68f),
                                ),
                            )
                            .navigationBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Context-Sensitive Single Tactical Prompt (only shows when near hide/stairs/lure)
                        if (state.phase == GamePhase.PLAYING) {
                            ContextActionPrompts(
                                state = state,
                                lang = lang,
                                onToggleHide = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onToggleHide()
                                },
                                onUseStairs = onUseStairs,
                                onTriggerLure = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onTriggerLure()
                                },
                            )
                        }

                        // Collapsible MGS4 Quick-Slot Trap Bar (auto-open in PREP, 1-tap toggle in PLAYING)
                        AnimatedVisibility(
                            visible = trapDrawerExpanded || state.phase == GamePhase.PREP,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            TrapQuickSlotBar(
                                traps = state.level.availableTraps,
                                selectedTrap = state.selectedTrap,
                                scrap = state.scrap,
                                craftedKits = state.craftedKits,
                                onSelectTrap = { trap ->
                                    onSelectTrap(trap)
                                    if (state.phase == GamePhase.PLAYING && trap == null) {
                                        trapDrawerExpanded = false
                                    }
                                },
                            )
                        }

                        MgsBottomControls(
                            state = state,
                            lang = lang,
                            trapDrawerExpanded = trapDrawerExpanded,
                            showDrawerToggle = true,
                            onToggleTrapDrawer = { trapDrawerExpanded = !trapDrawerExpanded },
                            onStartRaid = onStartRaid,
                            onJoystickChange = onJoystickChange,
                            onSetSprinting = onSetSprinting,
                        )
                    }
                }
            }
        }

        // Modal Overlays
        when (state.phase) {
            GamePhase.PAUSED -> PauseOverlay(
                levelTitle = LevelContentLocalization.levelText(state.level, lang).title,
                soundEnabled = state.soundEnabled,
                currentLanguage = currentLanguage,
                onSelectLanguage = onSelectLanguage,
                graphicsQuality = state.graphicsQuality,
                onSelectGraphicsQuality = onSelectGraphicsQuality,
                autoFollowCamera = state.autoFollowCamera,
                onToggleAutoFollowCamera = onToggleAutoFollowCamera,
                onToggleSound = onToggleSound,
                onResume = onTogglePause,
                onRestart = onRestart,
                onQuit = onBack,
            )
            GamePhase.VICTORY -> VictoryOverlay(
                state = state,
                hasNextLevel = hasNextLevel,
                onNextLevel = onNextLevel,
                onRestart = onRestart,
                onQuit = onBack,
            )
            GamePhase.DEFEAT -> DefeatOverlay(
                reason = state.defeatReason,
                score = state.score,
                onRestart = onRestart,
                onQuit = onBack,
            )
            else -> Unit
        }
    }
}

@Composable
private fun MgsTopOverlay(
    state: GameUiState,
    lang: AppLanguage,
    onBack: () -> Unit,
    onSelectFloor: (Int) -> Unit,
    onTogglePause: () -> Unit,
    onToggleCameraZoom: () -> Unit,
    onToggleAutoFollowCamera: () -> Unit,
    onToggleShoulder: () -> Unit,
    onRotateCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to MidnightNavy.copy(alpha = 0.68f),
                    0.70f to MidnightNavy.copy(alpha = 0.24f),
                    1f to Color.Transparent,
                ),
            ),
    ) {
        // Row 1: Ultra-clean tactical navigation & camera toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("game_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_button),
                    tint = FrostWhite,
                    modifier = Modifier.size(20.dp),
                )
            }

            FloorSwitcherPill(
                viewedFloor = state.viewedFloor,
                kevinFloor = state.kevin.pos.floor,
                bandits = state.bandits,
                onSelectFloor = onSelectFloor,
            )

            Spacer(modifier = Modifier.weight(1f))

            // Compact Scrap + Crafted Kit Readout
            val totalKits = state.craftedKits.values.sum()
            if (totalKits > 0) {
                Surface(
                    color = EvergreenPine.copy(alpha = 0.22f),
                    shape = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
                    border = BorderStroke(0.8.dp, EvergreenPine.copy(alpha = 0.80f)),
                    modifier = Modifier.testTag("crafted_kits_hud_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = EvergreenPine, modifier = Modifier.size(11.dp))
                        Text("$totalKits", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = EvergreenPine)
                    }
                }
            }

            Surface(
                color = MgsHudGlass,
                shape = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
                border = BorderStroke(0.8.dp, MgsHudHairline),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Build,
                        contentDescription = stringResource(R.string.scrap_label),
                        tint = MgsOliveKhaki,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "${state.scrap}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = FrostWhite,
                    )
                }
            }

            // OTS Shoulder Swap (L/R) button when in Over-the-Shoulder camera
            if (state.phase == GamePhase.PLAYING && state.cameraMode == CameraMode.THIRD_PERSON) {
                IconButton(
                    onClick = onToggleShoulder,
                    modifier = Modifier.testTag("camera_shoulder_toggle"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = GameStrings.cdSwapShoulder(lang),
                            tint = MgsOliveKhaki,
                            modifier = Modifier.size(17.dp),
                        )
                        Text(
                            text = GameStrings.hudShoulderShort(state.cameraRightShoulder),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = MgsOliveKhaki,
                        )
                    }
                }
            } else if (state.phase == GamePhase.PREP || state.cameraMode == CameraMode.OVERVIEW) {
                IconButton(
                    onClick = onRotateCamera,
                    modifier = Modifier.testTag("camera_rotate_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.RotateRight,
                        contentDescription = GameStrings.cdRotateCamera(lang),
                        tint = MgsOliveKhaki,
                        modifier = Modifier.size(19.dp),
                    )
                }
            } else {
                IconButton(
                    onClick = onToggleAutoFollowCamera,
                    modifier = Modifier.testTag("auto_turn_hud_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Sync,
                        contentDescription = GameStrings.autoTurnLabel(lang),
                        tint = if (state.autoFollowCamera) MgsOliveKhaki else FrostMuted,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            // Compact Camera Mode Switcher (OTS / FPV / MAP)
            IconButton(
                onClick = onToggleCameraZoom,
                modifier = Modifier.testTag("camera_zoom_toggle_button"),
            ) {
                val camIcon = when (state.cameraMode) {
                    CameraMode.FIRST_PERSON -> Icons.Filled.RemoveRedEye
                    CameraMode.THIRD_PERSON -> Icons.Filled.Person
                    CameraMode.OVERVIEW -> Icons.Filled.Map
                }
                Icon(
                    imageVector = camIcon,
                    contentDescription = GameStrings.cdSwitchCamera(lang),
                    tint = if (state.cameraMode == CameraMode.THIRD_PERSON) MgsOliveKhaki else FrostWhite,
                    modifier = Modifier.size(19.dp),
                )
            }

            IconButton(
                onClick = onTogglePause,
                modifier = Modifier.testTag("pause_game_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.cd_pause_game),
                    tint = FrostWhite,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        // Row 2: Left = MGS4 LIFE + CAMO INDEX + THREAT PHASE + Intel Toast; Right = Compact Soliton Radar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MgsVitalsAndThreatBlock(state = state, lang = lang)
                IntruderTelemetryStrip(bandits = state.bandits, lang = lang)
                BannerToastOverlay(state.bannerMessage)
            }
            SolitonRadar(state = state)
        }
    }
}

/**
 * Authentic MGS4 Top-Left Tactical Telemetry:
 * Segmented LIFE gauge, live CAMO INDEX %, and dynamic THREAT PHASE bar (INFILTRATION / CAUTION / EVASION / ALERT).
 */
@Composable
private fun MgsVitalsAndThreatBlock(state: GameUiState, lang: AppLanguage) {
    val anyChasing = state.bandits.any { it.alertState == BanditAlertState.CHASING }
    val anyInvestigating = state.bandits.any {
        it.alertState == BanditAlertState.INVESTIGATING || it.alertState == BanditAlertState.SUSPICIOUS
    }
    val isHidden = state.kevin.hidingSpotId != null
    val phaseLabel = when {
        anyChasing -> GameStrings.radarAlert(lang)
        anyInvestigating && isHidden -> GameStrings.hudPhaseEvasion(lang)
        anyInvestigating -> GameStrings.radarCaution(lang)
        else -> GameStrings.hudPhaseInfiltration(lang)
    }
    val phaseColor = when {
        anyChasing -> McCallisterCrimson
        anyInvestigating -> HolidayAmber
        else -> MgsOliveKhaki
    }
    val camo = state.camoIndexPercent.coerceIn(5, 99)
    val camoColor = when {
        camo >= 75 -> MgsCamoHigh
        camo >= 45 -> MgsCamoMid
        else -> McCallisterCrimson
    }

    Surface(
        color = MgsHudGlass,
        shape = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
        border = BorderStroke(0.8.dp, phaseColor.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // Threat Phase + Camo Index Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(phaseColor),
                    )
                    Text(
                        text = phaseLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 9.5.sp,
                            letterSpacing = 0.9.sp,
                        ),
                        color = phaseColor,
                        maxLines = 1,
                    )
                    if (isHidden) {
                        Text(
                            text = "· ${GameStrings.safeBadge(lang)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                            color = TacticalCyan,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = "${GameStrings.hudCamo(lang)} $camo%",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.5.sp,
                        letterSpacing = 0.5.sp,
                    ),
                    color = camoColor,
                    maxLines = 1,
                    modifier = Modifier.testTag("camo_index_readout"),
                )
            }

            // Segmented MGS4 LIFE Bar (2 armored tactical segments, zero cartoon hearts)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = GameStrings.hudLife(lang),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.8.sp),
                    color = FrostMuted,
                )
                repeat(2) { idx ->
                    val filled = idx < state.kevin.lives
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(1.5.dp))
                            .background(
                                if (filled) {
                                    if (state.kevin.lives == 1) McCallisterCrimson else MgsOliveKhaki
                                } else {
                                    BlueprintCard.copy(alpha = 0.65f)
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun IntruderTelemetryStrip(
    bandits: List<BanditState>,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        bandits.forEach { bandit ->
            val ratio = (bandit.hp.toFloat() / bandit.maxHp.toFloat()).coerceIn(0f, 1f)
            val floorTag = GameStrings.floorShort(lang, bandit.pos.floor)
            val barColor = when (bandit.alertState) {
                BanditAlertState.DEFEATED -> FrostMuted.copy(alpha = 0.4f)
                BanditAlertState.CHASING -> McCallisterCrimson
                BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> HolidayAmber
                else -> MgsOliveKhaki.copy(alpha = 0.82f)
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .background(MgsHudGlass.copy(alpha = 0.48f), RoundedCornerShape(3.dp))
                    .padding(horizontal = 5.dp, vertical = 3.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${bandit.identity.displayName.uppercase()} $floorTag",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, letterSpacing = 0.4.sp),
                        color = if (bandit.alertState == BanditAlertState.DEFEATED) FrostMuted else FrostWhite.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (bandit.alertState == BanditAlertState.DEFEATED) "KO" else "${bandit.hp}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                        color = barColor,
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(1.5.dp)),
                    color = barColor,
                    trackColor = BlueprintCard.copy(alpha = 0.55f),
                )
            }
        }
    }
}

@Composable
private fun FloorSwitcherPill(
    viewedFloor: Int,
    kevinFloor: Int,
    bandits: List<BanditState>,
    onSelectFloor: (Int) -> Unit,
) {
    val lang = LocalAppLanguage.current
    Surface(
        color = MgsHudGlass,
        shape = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
        border = BorderStroke(0.8.dp, MgsHudHairline),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(0, 1).forEach { floorIdx ->
                val code = GameStrings.floorShort(lang, floorIdx)
                val selected = viewedFloor == floorIdx
                val banditsHere = bandits.count {
                    it.pos.floor == floorIdx && it.alertState != BanditAlertState.DEFEATED
                }
                val kevinHere = kevinFloor == floorIdx
                Surface(
                    color = if (selected) MgsOliveKhaki.copy(alpha = 0.24f) else Color.Transparent,
                    shape = CutCornerShape(topStart = 3.dp, bottomEnd = 3.dp),
                    border = if (selected) BorderStroke(0.9.dp, MgsOliveKhaki) else null,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("floor_tab_${floorIdx + 1}f")
                        .clickable { onSelectFloor(floorIdx) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Layers,
                            contentDescription = stringResource(R.string.cd_floor_toggle),
                            tint = if (selected) MgsOliveKhaki else FrostMuted,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = code,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) MgsOliveKhaki else FrostWhite,
                        )
                        if (kevinHere) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(FrostWhite))
                        }
                        if (banditsHere > 0) {
                            Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(McCallisterCrimson))
                        }
                    }
                }
            }
        }
    }
}

/**
 * Context-Sensitive Tactical Interaction Prompts:
 * Only renders actionable prompts (Hide/Emerge, Stairs, TV Lure) when actually available,
 * eliminating the cluttered permanent 4-button mobile grid.
 */
@Composable
private fun ContextActionPrompts(
    state: GameUiState,
    lang: AppLanguage,
    onToggleHide: () -> Unit,
    onUseStairs: () -> Unit,
    onTriggerLure: () -> Unit,
) {
    val isHidden = state.kevin.hidingSpotId != null
    val canHide = isHidden || state.nearbyHidingSpot != null
    val stairTarget = state.nearbyStairTarget
    val canUseStairs = stairTarget != null && !isHidden
    val canLure = state.hasActiveLure

    if (!canHide && !canUseStairs && !canLure) return

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (canHide) {
            val label = if (isHidden) {
                GameStrings.actionEmerge(lang)
            } else {
                val spot = state.nearbyHidingSpot?.let { GameStrings.hidingSpotLabel(lang, it.type) }
                if (spot != null) "${GameStrings.actionHide(lang)} · $spot" else GameStrings.actionHide(lang)
            }
            ContextPromptChip(
                label = label.uppercase(),
                icon = if (isHidden) Icons.Filled.MeetingRoom else Icons.Filled.VisibilityOff,
                accent = if (isHidden) HolidayAmber else MgsCamoHigh,
                testTag = "hide_action_button",
                onClick = onToggleHide,
            )
        }
        if (canUseStairs) {
            ContextPromptChip(
                label = GameStrings.actionStairs(lang, stairTarget?.floor).uppercase(),
                icon = Icons.Filled.Stairs,
                accent = MgsOliveKhaki,
                testTag = "stairs_action_button",
                onClick = onUseStairs,
            )
        }
        if (canLure) {
            ContextPromptChip(
                label = GameStrings.actionLure(lang).uppercase(),
                icon = Icons.Filled.Campaign,
                accent = HolidayAmber,
                testTag = "trigger_lure_button",
                onClick = onTriggerLure,
            )
        }
    }
}

@Composable
private fun ContextPromptChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        color = MidnightNavy.copy(alpha = 0.78f),
        shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
        border = BorderStroke(1.2.dp, accent),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                ),
                color = FrostWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TrapQuickSlotBar(
    traps: List<TrapType>,
    selectedTrap: TrapType?,
    scrap: Int,
    craftedKits: Map<TrapType, Int>,
    onSelectTrap: (TrapType?) -> Unit,
) {
    val lang = LocalAppLanguage.current
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 2.dp),
    ) {
        items(traps, key = { it.id }) { trap ->
            val isSelected = selectedTrap == trap
            val kitCount = craftedKits[trap] ?: 0
            val hasKit = kitCount > 0
            val affordable = hasKit || scrap >= trap.cost
            val loc = LevelContentLocalization.trapText(trap, lang)
            Surface(
                color = when {
                    isSelected -> trap.accentColor.copy(alpha = 0.28f)
                    hasKit -> EvergreenPine.copy(alpha = 0.18f)
                    else -> MgsHudGlass
                },
                shape = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
                border = BorderStroke(
                    width = if (isSelected || hasKit) 1.3.dp else 0.8.dp,
                    color = when {
                        isSelected -> trap.accentColor
                        hasKit -> EvergreenPine
                        else -> BlueprintBorder.copy(alpha = 0.60f)
                    },
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("trap_slot_${trap.id}")
                    .clickable { onSelectTrap(trap) },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = loc.shortName,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (affordable) FrostWhite else FrostMuted,
                    )
                    if (hasKit) {
                        Text(
                            text = GameStrings.craftedKitBadge(lang, kitCount),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 9.sp),
                            color = EvergreenPine,
                        )
                    } else {
                        Text(
                            text = GameStrings.scrapUnit(lang, trap.cost),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = if (affordable) MgsOliveKhaki else McCallisterCrimson,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MgsBottomControls(
    state: GameUiState,
    lang: AppLanguage,
    trapDrawerExpanded: Boolean,
    showDrawerToggle: Boolean,
    onToggleTrapDrawer: () -> Unit,
    onStartRaid: () -> Unit,
    onJoystickChange: (Float, Float) -> Unit,
    onSetSprinting: (Boolean) -> Unit,
) {
    if (state.phase == GamePhase.PREP) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = GameStrings.prepTime(lang, state.prepRemainingSec.toInt()),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.7.sp),
                    color = MgsOliveKhaki,
                )
                Text(
                    text = GameStrings.prepHint(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = FrostWhite.copy(alpha = 0.80f),
                    maxLines = 2,
                )
            }
            Button(
                onClick = onStartRaid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MgsOliveKhaki,
                    contentColor = MidnightNavy,
                ),
                shape = CutCornerShape(topStart = 6.dp, bottomEnd = 6.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("start_raid_button"),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(GameStrings.startRaid(lang), style = MaterialTheme.typography.labelLarge)
            }
        }
        return
    }

    // Minimalist Live Stealth Controls: Translucent Thumbstick (Left) + Stance & Trap Drawer (Right)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        VirtualJoystick(
            onVectorChange = onJoystickChange,
            size = 84.dp,
        )

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Sprint Button (BIEG): default OFF (walk 1.2 m/s); press-and-hold OR quick-tap toggle for 2.6 m/s sprint
            val isSprinting = state.kevin.isSprinting
            val currentSprinting by rememberUpdatedState(isSprinting)
            val currentSetSprinting by rememberUpdatedState(onSetSprinting)
            val stanceAccent = if (isSprinting) HolidayAmber else FrostWhite.copy(alpha = 0.78f)
            Surface(
                color = if (isSprinting) HolidayAmber.copy(alpha = 0.24f) else MgsHudGlass,
                shape = CutCornerShape(topStart = 5.dp, bottomEnd = 5.dp),
                border = BorderStroke(
                    width = if (isSprinting) 1.4.dp else 1.0.dp,
                    color = if (isSprinting) HolidayAmber else BlueprintBorder.copy(alpha = 0.75f),
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("sneak_toggle_button")
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            val wasSprinting = currentSprinting
                            val downMs = System.currentTimeMillis()
                            currentSetSprinting(true)
                            waitForUpOrCancellation()
                            val heldMs = System.currentTimeMillis() - downMs
                            if (heldMs >= 220L || wasSprinting) {
                                currentSetSprinting(false)
                            }
                        }
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (isSprinting) Icons.Filled.DirectionsRun else Icons.Filled.DirectionsWalk,
                        contentDescription = null,
                        tint = stanceAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = GameStrings.actionSprint(lang).uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
                        color = stanceAccent,
                    )
                }
            }

            // Collapsible Trap Quick-Slot Toggle (keeps 3D stealth screen unobstructed!)
            if (showDrawerToggle) {
                val hasSelection = state.selectedTrap != null
                val drawerAccent = if (trapDrawerExpanded || hasSelection) MgsOliveKhaki else FrostMuted
                Surface(
                    color = if (trapDrawerExpanded) MgsOliveKhaki.copy(alpha = 0.22f) else MgsHudGlass,
                    shape = CutCornerShape(topStart = 5.dp, bottomEnd = 5.dp),
                    border = BorderStroke(1.1.dp, drawerAccent.copy(alpha = 0.80f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("trap_drawer_toggle")
                        .clickable(onClick = onToggleTrapDrawer),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Build,
                            contentDescription = GameStrings.cdToggleTraps(lang),
                            tint = drawerAccent,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = GameStrings.hudTraps(lang),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
                            color = if (trapDrawerExpanded) MgsOliveKhaki else FrostWhite,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BannerToastOverlay(message: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = !message.isNullOrBlank(),
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            color = MidnightNavy.copy(alpha = 0.80f),
            shape = CutCornerShape(topStart = 4.dp, bottomEnd = 4.dp),
            border = BorderStroke(0.9.dp, MgsOliveKhaki.copy(alpha = 0.72f)),
        ) {
            Text(
                text = message.orEmpty(),
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = FrostWhite,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
