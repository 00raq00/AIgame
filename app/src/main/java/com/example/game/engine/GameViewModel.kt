package com.example.game.engine

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.filament.HOUSE_WORLD_SCALE
import com.example.game.graphics.DecalKind
import com.example.game.graphics.FloorDecal
import com.example.game.graphics.ParticleFactory
import com.example.game.i18n.AppLanguage
import com.example.game.i18n.GameStrings
import com.example.game.i18n.LevelContentLocalization
import com.example.game.model.AcousticEvent
import com.example.game.model.BanditAlertState
import com.example.game.model.BanditIdentity
import com.example.game.model.BanditState
import com.example.game.model.CameraMode
import com.example.game.model.EffectKind
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.GraphicsQuality
import com.example.game.model.GridPos
import com.example.game.model.HidingSpot
import com.example.game.model.KevinState
import com.example.game.model.LevelConfig
import com.example.game.model.LevelRecord
import com.example.game.model.NoiseSourceType
import com.example.game.model.PlacedTrap
import com.example.game.model.TileType
import com.example.game.model.TrapType
import com.example.game.model.VisualEffect
import com.example.game.model.WorldPos
import com.example.ui.theme.EvergreenPine
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.TacticalCyan
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

class GameViewModel : ViewModel() {

    private val soundEffects = SoundEffects(viewModelScope)
    private var loopJob: Job? = null
    private var nextEffectId = 1L
    private var nextTrapId = 1L
    private var nextNoiseId = 1L

    @Volatile
    private var joystickX: Float = 0f

    @Volatile
    private var joystickY: Float = 0f

    @Volatile
    private var appLanguage: AppLanguage = AppLanguage.EN

    fun setLanguage(language: AppLanguage) {
        appLanguage = language
    }

    private val _campaignRecords = MutableStateFlow<Map<Int, LevelRecord>>(emptyMap())
    val campaignRecords: StateFlow<Map<Int, LevelRecord>> = _campaignRecords.asStateFlow()

    private val _uiState = MutableStateFlow(createInitialState(LevelRepository.getLevel(1)))
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    fun loadLevel(levelId: Int) {
        stopLoop()
        joystickX = 0f
        joystickY = 0f
        val level = LevelRepository.getLevel(levelId)
        val keepSound = _uiState.value.soundEnabled
        val keepQuality = _uiState.value.graphicsQuality
        val keepAutoTurn = _uiState.value.autoFollowCamera
        _uiState.value = createInitialState(level).copy(
            soundEnabled = keepSound,
            graphicsQuality = keepQuality,
            autoFollowCamera = keepAutoTurn,
        )
        startLoop()
    }

    fun stopSimulation() {
        stopLoop()
        joystickX = 0f
        joystickY = 0f
    }

    private fun createInitialState(level: LevelConfig): GameUiState {
        val bandits = level.bandits.map { cfg ->
            val firstTarget = cfg.patrolWaypoints.firstOrNull() ?: cfg.spawnPos
            val initialPath = TacticalNavMesh.findNavPath(level, cfg.spawnPos, firstTarget)
            BanditState(
                id = cfg.id,
                identity = cfg.identity,
                pos = cfg.spawnPos.toWorldCenter(),
                facingAngleRad = if (cfg.spawnPos.y >= level.gridHeight / 2) -PI.toFloat() / 2f else PI.toFloat() / 2f,
                hp = cfg.maxHp,
                maxHp = cfg.maxHp,
                patrolWaypoints = cfg.patrolWaypoints,
                currentPath = initialPath,
            )
        }
        val previews = bandits.associate { b ->
            b.id to BanditAiBrain.buildPatrolPreview(level, b)
        }
        val kevin = KevinState(pos = level.kevinStart.toWorldCenter())
        return GameUiState(
            level = level,
            phase = GamePhase.PREP,
            viewedFloor = level.kevinStart.floor,
            kevin = kevin,
            bandits = bandits,
            supplyCrates = level.supplyCrates,
            scrap = level.startingScrap,
            selectedTrap = level.availableTraps.firstOrNull(),
            prepRemainingSec = level.prepDurationSec.toFloat(),
            nearbyHidingSpot = findNearestHidingSpot(level, kevin.pos),
            nearbyStairTarget = findStairTarget(level, kevin.pos),
            patrolPreviews = previews,
            bannerMessage = null,
            bannerTimerSec = 0f,
        )
    }

    private fun startLoop() {
        stopLoop()
        loopJob = viewModelScope.launch {
            var lastTimeNs = System.nanoTime()
            while (isActive) {
                delay(16L) // Silky 60 FPS graphics & physics tick
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTimeNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastTimeNs = nowNs
                stepSimulation(dt)
            }
        }
    }

    private fun stopLoop() {
        loopJob?.cancel()
        loopJob = null
    }

    fun setJoystickVector(dx: Float, dy: Float) {
        joystickX = dx.coerceIn(-1f, 1f)
        joystickY = dy.coerceIn(-1f, 1f)
        if (hypot(dx.toDouble(), dy.toDouble()) > 0.2) {
            _uiState.update { state ->
                if (state.kevin.hidingSpotId != null && state.phase == GamePhase.PLAYING) {
                    soundEffects.playHideToggle(false)
                    state.copy(kevin = state.kevin.copy(hidingSpotId = null, movePath = emptyList()))
                } else if (state.kevin.movePath.isNotEmpty()) {
                    state.copy(kevin = state.kevin.copy(movePath = emptyList()))
                } else {
                    state
                }
            }
        }
    }

    fun setViewedFloor(floor: Int) {
        _uiState.update { it.copy(viewedFloor = floor.coerceIn(0, 1)) }
    }

    fun selectTrap(trapType: TrapType?) {
        val lang = appLanguage
        _uiState.update { state ->
            val toggled = if (state.selectedTrap == trapType) null else trapType
            val hint = toggled?.let {
                val loc = LevelContentLocalization.trapText(it, lang)
                "${loc.displayName}: ${GameStrings.placementHint(lang, it.placementRule)}"
            }
            state.copy(
                selectedTrap = toggled,
                bannerMessage = hint ?: state.bannerMessage,
                bannerTimerSec = if (hint != null) 3.0f else state.bannerTimerSec,
            )
        }
    }

    private fun pickOpenStartYawDeg(state: GameUiState): Float {
        val level = state.level
        val floor = state.kevin.pos.floor
        val kx = state.kevin.pos.x
        val kz = state.kevin.pos.y
        // Candidate yaws: current facing first, plus 4 cardinal sightlines (N, S, W, E)
        val f = state.kevin.visualFacingRad
        val curYaw = (atan2((-cos(f)).toDouble(), (-sin(f)).toDouble()) * 180.0 / PI).toFloat()
        val candidates = listOf(curYaw, 0f, 180f, 90f, -90f)
        fun scoreYaw(yawDeg: Float): Float {
            val rad = yawDeg * PI.toFloat() / 180f
            val fx = -sin(rad)
            val fz = -cos(rad)
            // Measure open sightline ahead AND open room behind for the OTS camera arm
            var fwdOpen = 0f
            for (step in 1..6) {
                val tx = floor(kx + fx * step * 0.65f).toInt()
                val tz = floor(kz + fz * step * 0.65f).toInt()
                if (!level.isWalkable(GridPos(tx, tz, floor))) break
                fwdOpen += 1f
            }
            var backOpen = 0f
            for (step in 1..4) {
                val tx = floor(kx - fx * step * 0.55f).toInt()
                val tz = floor(kz - fz * step * 0.55f).toInt()
                if (!level.isWalkable(GridPos(tx, tz, floor))) break
                backOpen += 1f
            }
            return fwdOpen * 1.4f + backOpen * 1.0f
        }
        val curScore = scoreYaw(curYaw)
        if (curScore >= 5.5f) return curYaw
        return candidates.maxByOrNull { scoreYaw(it) } ?: curYaw
    }

    fun startRaidNow() {
        _uiState.update { state ->
            if (state.phase != GamePhase.PREP) return@update state
            soundEffects.playAlertSpotted()
            val alignedYaw = pickOpenStartYawDeg(state)
            val yawRad = alignedYaw * PI.toFloat() / 180f
            val alignedFacing = atan2((-cos(yawRad)).toDouble(), (-sin(yawRad)).toDouble()).toFloat()
            state.copy(
                phase = GamePhase.PLAYING,
                selectedTrap = null,
                cameraCloseUp = true,
                cameraMode = CameraMode.THIRD_PERSON,
                cameraYawDeg = alignedYaw,
                cameraPitchDeg = 8f,
                viewedFloor = state.kevin.pos.floor,
                kevin = state.kevin.copy(facingAngleRad = alignedFacing, visualFacingRad = alignedFacing),
                bannerMessage = null,
                bannerTimerSec = 0f,
            )
        }
    }

    fun togglePause() {
        _uiState.update { state ->
            when (state.phase) {
                GamePhase.PLAYING -> state.copy(phase = GamePhase.PAUSED)
                GamePhase.PAUSED -> state.copy(phase = GamePhase.PLAYING)
                else -> state
            }
        }
    }

    fun toggleSound() {
        _uiState.update { state ->
            val next = !state.soundEnabled
            soundEffects.enabled = next
            state.copy(soundEnabled = next)
        }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        _uiState.update { it.copy(graphicsQuality = quality) }
    }

    fun setAutoFollowCamera(enabled: Boolean) {
        _uiState.update { it.copy(autoFollowCamera = enabled) }
    }

    fun setCameraMode(mode: CameraMode, showBanner: Boolean = false) {
        val lang = appLanguage
        _uiState.update { state ->
            // When entering First-Person or Behind-Character mode from Map, align camera toward open sightline!
            val alignedYaw = if (mode != CameraMode.OVERVIEW && state.cameraMode == CameraMode.OVERVIEW) {
                pickOpenStartYawDeg(state)
            } else {
                state.cameraYawDeg
            }
            state.copy(
                cameraMode = mode,
                cameraCloseUp = mode != CameraMode.OVERVIEW,
                cameraYawDeg = alignedYaw,
                viewedFloor = if (mode != CameraMode.OVERVIEW) state.kevin.pos.floor else state.viewedFloor,
                bannerMessage = if (showBanner) GameStrings.bannerCameraSwitched(lang, mode) else state.bannerMessage,
                bannerTimerSec = if (showBanner) 1.6f else state.bannerTimerSec,
            )
        }
    }

    fun toggleCameraZoom() {
        val next = when (_uiState.value.cameraMode) {
            CameraMode.OVERVIEW -> CameraMode.THIRD_PERSON
            CameraMode.THIRD_PERSON -> CameraMode.FIRST_PERSON
            CameraMode.FIRST_PERSON -> CameraMode.OVERVIEW
        }
        setCameraMode(next, showBanner = true)
    }

    fun rotateCameraBy(deltaDeg: Float) {
        rotateCameraLook(deltaDeg, 0f)
    }

    private var manualLookCooldown = 0f

    fun rotateCameraLook(deltaYawDeg: Float, deltaPitchDeg: Float) {
        manualLookCooldown = 1.5f
        _uiState.update { state ->
            val nextYaw = state.cameraYawDeg + deltaYawDeg
            val minPitch = if (state.cameraMode == CameraMode.FIRST_PERSON) -24f else -16f
            val maxPitch = if (state.cameraMode == CameraMode.FIRST_PERSON) 26f else 32f
            val nextPitch = if (state.cameraMode == CameraMode.OVERVIEW || state.phase == GamePhase.PREP) {
                state.cameraPitchDeg
            } else {
                (state.cameraPitchDeg + deltaPitchDeg).coerceIn(minPitch, maxPitch)
            }
            val yawRad = nextYaw * PI.toFloat() / 180f
            val updatedKevin = if (state.cameraMode == CameraMode.FIRST_PERSON && state.phase == GamePhase.PLAYING) {
                val lookAngle = atan2((-cos(yawRad)).toDouble(), (-sin(yawRad)).toDouble()).toFloat()
                state.kevin.copy(facingAngleRad = lookAngle, visualFacingRad = lookAngle)
            } else {
                state.kevin
            }
            state.copy(cameraYawDeg = nextYaw, cameraPitchDeg = nextPitch, kevin = updatedKevin)
        }
    }

    fun toggleCameraShoulder() {
        _uiState.update { state ->
            state.copy(cameraRightShoulder = !state.cameraRightShoulder)
        }
    }

    fun toggleSneak() {
        _uiState.update { state ->
            state.copy(kevin = state.kevin.copy(isSprinting = !state.kevin.isSprinting))
        }
    }

    fun setSprinting(enabled: Boolean) {
        _uiState.update { state ->
            if (state.kevin.isSprinting == enabled) state
            else state.copy(kevin = state.kevin.copy(isSprinting = enabled))
        }
    }

    fun toggleHide() {
        val lang = appLanguage
        _uiState.update { state ->
            if (state.phase != GamePhase.PLAYING && state.phase != GamePhase.PREP) return@update state
            val currentHide = state.kevin.hidingSpotId
            if (currentHide != null) {
                soundEffects.playHideToggle(false)
                var nextBandits = state.bandits
                var nextNoise = state.activeNoiseEvents
                var nextEffects = state.effects
                var nextHeat = state.roomHeatMap
                if (state.phase == GamePhase.PLAYING) {
                    val noisePos = state.kevin.pos.toGridPos()
                    val event = AcousticEvent(
                        id = nextNoiseId++,
                        pos = noisePos,
                        radius = 2.6f,
                        source = NoiseSourceType.CLOSET_CLICK,
                        durationSec = 1.2f,
                    )
                    nextNoise = nextNoise + event
                    nextHeat = BanditAiBrain.recordRoomHeat(state.level, nextHeat, noisePos, 0.7f)
                    nextEffects = nextEffects + VisualEffect(
                        id = nextEffectId++,
                        kind = EffectKind.NOISE_RING,
                        pos = state.kevin.pos,
                        color = HolidayAmber.copy(alpha = 0.65f),
                        durationSec = 0.8f,
                        maxRadius = 2.4f,
                    )
                    nextBandits = dispatchAcousticEvent(
                        level = state.level,
                        bandits = nextBandits,
                        event = event,
                        quipProvider = { GameStrings.quipHeardCraftOrClick(lang) },
                    )
                }
                return@update state.copy(
                    kevin = state.kevin.copy(hidingSpotId = null),
                    bandits = nextBandits,
                    activeNoiseEvents = nextNoise,
                    effects = nextEffects,
                    roomHeatMap = nextHeat,
                    bannerMessage = GameStrings.bannerEmergedFromHiding(lang),
                    bannerTimerSec = 1.6f,
                )
            }
            val spot = findNearestHidingSpot(state.level, state.kevin.pos) ?: return@update state
            val spotLabel = GameStrings.hidingSpotLabel(lang, spot.type)
            soundEffects.playHideToggle(true)
            // Check if any active bandit currently has direct vision on Kevin right as he hides!
            var updatedBandits = state.bandits.map { b ->
                if (BanditAiBrain.canBanditSeePoint(state.level, b, state.kevin.pos)) {
                    b.copy(
                        sawKevinHideSpotId = spot.id,
                        speechText = GameStrings.quipSawYouHide(lang),
                        speechTimerSec = 2.6f,
                    )
                } else {
                    b
                }
            }
            var nextNoise = state.activeNoiseEvents
            var nextHeat = state.roomHeatMap
            if (state.phase == GamePhase.PLAYING) {
                val clickEvent = AcousticEvent(
                    id = nextNoiseId++,
                    pos = spot.pos,
                    radius = 2.1f,
                    source = NoiseSourceType.CLOSET_CLICK,
                    durationSec = 1.0f,
                )
                nextNoise = nextNoise + clickEvent
                nextHeat = BanditAiBrain.recordRoomHeat(state.level, nextHeat, spot.pos, 0.55f)
                updatedBandits = dispatchAcousticEvent(
                    level = state.level,
                    bandits = updatedBandits,
                    event = clickEvent,
                    quipProvider = { GameStrings.quipHeardCraftOrClick(lang) },
                )
            }
            val seen = updatedBandits.any { it.sawKevinHideSpotId == spot.id }
            state.copy(
                kevin = state.kevin.copy(
                    pos = spot.pos.toWorldCenter(),
                    hidingSpotId = spot.id,
                    movePath = emptyList(),
                ),
                bandits = updatedBandits,
                activeNoiseEvents = nextNoise,
                roomHeatMap = nextHeat,
                bannerMessage = if (seen) {
                    GameStrings.bannerSeenHiding(lang, spotLabel)
                } else {
                    GameStrings.bannerHiddenSafely(lang, spotLabel)
                },
                bannerTimerSec = 2.4f,
            )
        }
    }

    fun useNearbyStairs() {
        val lang = appLanguage
        _uiState.update { state ->
            if (state.kevin.hidingSpotId != null) return@update state
            val target = findStairTarget(state.level, state.kevin.pos) ?: return@update state
            val newPos = target.toWorldCenter()
            state.copy(
                kevin = state.kevin.copy(
                    pos = newPos,
                    movePath = emptyList(),
                    stairCooldownSec = 1.4f,
                ),
                viewedFloor = target.floor,
                nearbyHidingSpot = findNearestHidingSpot(state.level, newPos),
                nearbyStairTarget = findStairTarget(state.level, newPos),
                bannerMessage = GameStrings.bannerMovedFloor(lang, target.floor),
                bannerTimerSec = 1.8f,
            )
        }
    }

    fun triggerLureDecoys() {
        val lang = appLanguage
        _uiState.update { state ->
            if (state.phase != GamePhase.PLAYING) return@update state
            val decoys = state.traps.filter { it.type.isDecoy && it.remainingUses > 0 && it.cooldownSec <= 0f }
            if (decoys.isEmpty()) return@update state

            soundEffects.playLureBroadcast()
            val newEffects = state.effects.toMutableList()
            val newNoiseEvents = state.activeNoiseEvents.toMutableList()
            var nextHeat = state.roomHeatMap
            var updatedBandits = state.bandits

            val updatedTraps = state.traps.mapNotNull { trap ->
                if (trap.type.isDecoy && trap.remainingUses > 0 && trap.cooldownSec <= 0f) {
                    val worldPos = trap.pos.toWorldCenter()
                    newEffects.add(
                        VisualEffect(
                            id = nextEffectId++,
                            kind = EffectKind.LURE_WAVE,
                            pos = worldPos,
                            color = TacticalCyan,
                            durationSec = 1.6f,
                            maxRadius = 6.5f,
                        ),
                    )
                    newEffects.add(
                        VisualEffect(
                            id = nextEffectId++,
                            kind = EffectKind.FLOATING_TEXT,
                            pos = worldPos,
                            text = GameStrings.lureFloatingQuote(lang),
                            color = TacticalCyan,
                            durationSec = 2.2f,
                        ),
                    )
                    val lureEvent = AcousticEvent(
                        id = nextNoiseId++,
                        pos = trap.pos,
                        radius = trap.type.noiseRadius,
                        source = NoiseSourceType.TV_LURE,
                        durationSec = 2.2f,
                    )
                    newNoiseEvents.add(lureEvent)
                    nextHeat = BanditAiBrain.recordRoomHeat(state.level, nextHeat, trap.pos, 1.8f)
                    updatedBandits = dispatchAcousticEvent(
                        level = state.level,
                        bandits = updatedBandits,
                        event = lureEvent,
                        quipProvider = { GameStrings.quipLureHeard(lang) },
                    )
                    val remaining = trap.remainingUses - 1
                    if (remaining <= 0) null else trap.copy(
                        remainingUses = remaining,
                        cooldownSec = 5.0f,
                        triggerFlashSec = 1.0f,
                    )
                } else {
                    trap
                }
            }

            state.copy(
                traps = updatedTraps,
                bandits = updatedBandits,
                effects = newEffects,
                activeNoiseEvents = newNoiseEvents,
                roomHeatMap = nextHeat,
                hasActiveLure = updatedTraps.any { it.type.isDecoy && it.remainingUses > 0 },
                bannerMessage = GameStrings.bannerLureTriggered(lang),
                bannerTimerSec = 2.8f,
            )
        }
    }

    fun onTileTapped(gridPos: GridPos) {
        val state = _uiState.value
        val lang = appLanguage
        if (state.phase == GamePhase.PAUSED || state.phase == GamePhase.VICTORY || state.phase == GamePhase.DEFEAT) {
            return
        }

        // 1. In Prep Phase: tapping an existing trap refunds & removes it (refunds Kit or Scrap!)
        if (state.phase == GamePhase.PREP) {
            val existing = state.traps.firstOrNull { it.pos == gridPos }
            if (existing != null) {
                soundEffects.playTrapPlaced()
                val trapName = LevelContentLocalization.trapText(existing.type, lang).displayName
                _uiState.update { cur ->
                    val remaining = cur.traps.filterNot { it.id == existing.id }
                    val nextKits = cur.craftedKits.toMutableMap()
                    val refundMsg = if (existing.craftedBonus) {
                        nextKits[existing.type] = (nextKits[existing.type] ?: 0) + 1
                        GameStrings.bannerTrapRemovedKit(lang, trapName)
                    } else {
                        GameStrings.bannerTrapRemovedScrap(lang, trapName, existing.type.cost)
                    }
                    cur.copy(
                        traps = remaining,
                        scrap = if (existing.craftedBonus) cur.scrap else cur.scrap + existing.type.cost,
                        craftedKits = nextKits,
                        hasActiveLure = remaining.any { it.type.isDecoy },
                        bannerMessage = refundMsg,
                        bannerTimerSec = 1.8f,
                    )
                }
                return
            }

            // In Prep Phase: tapping an uncollected household item scavenges it immediately into Kevin's kit backpack!
            val tappedCrate = state.supplyCrates.firstOrNull { !it.collected && it.pos == gridPos }
            if (tappedCrate != null) {
                soundEffects.playCratePickup()
                _uiState.update { cur ->
                    val nextKits = cur.craftedKits.toMutableMap()
                    val craftItem = tappedCrate.craftItem
                    if (craftItem != null) {
                        nextKits[craftItem] = (nextKits[craftItem] ?: 0) + 1
                    }
                    val locTrap = craftItem?.let { LevelContentLocalization.trapText(it, lang) }
                    val pickupText = if (locTrap != null) {
                        GameStrings.floatingPickupKit(lang, locTrap.shortName)
                    } else {
                        GameStrings.floatingPickupScrap(lang, tappedCrate.scrapAmount)
                    }
                    val itemLabel = locTrap?.displayName ?: tappedCrate.label
                    cur.copy(
                        supplyCrates = cur.supplyCrates.map { c -> if (c.id == tappedCrate.id) c.copy(collected = true) else c },
                        scrap = cur.scrap + tappedCrate.scrapAmount,
                        craftedKits = nextKits,
                        selectedTrap = craftItem ?: cur.selectedTrap,
                        score = cur.score + 100,
                        effects = cur.effects + VisualEffect(
                            id = nextEffectId++,
                            kind = EffectKind.FLOATING_TEXT,
                            pos = tappedCrate.pos.toWorldCenter(),
                            text = pickupText,
                            color = EvergreenPine,
                            durationSec = 1.8f,
                        ),
                        bannerMessage = GameStrings.bannerCollectedCratePrep(lang, itemLabel),
                        bannerTimerSec = 2.6f,
                    )
                }
                return
            }
        }

        // 2. If a trap is selected, try to construct/place it (using scavenged Household Kit first, or Scrap!)
        val selected = state.selectedTrap
        if (selected != null) {
            val locSelected = LevelContentLocalization.trapText(selected, lang)
            val validTile = TrapRules.isValidTileForTrap(state.level, gridPos, selected, state.traps)
            if (validTile) {
                val availableKitCount = state.craftedKits[selected] ?: 0
                val useCraftedKit = availableKitCount > 0
                if (!useCraftedKit && state.scrap < selected.cost) {
                    _uiState.update {
                        it.copy(
                            bannerMessage = GameStrings.bannerNotEnoughScrap(lang, selected.cost),
                            bannerTimerSec = 2.4f,
                        )
                    }
                    return
                }
                // During Live Raid, Kevin must be near the tile to construct & plant it
                if (state.phase == GamePhase.PLAYING) {
                    val dist = Pathfinder.distance(state.kevin.pos, gridPos.toWorldCenter())
                    if (state.kevin.hidingSpotId != null) {
                        _uiState.update {
                            it.copy(bannerMessage = GameStrings.bannerEmergeBeforeTrap(lang), bannerTimerSec = 2.0f)
                        }
                        return
                    }
                    if (dist > 2.8f) {
                        commandKevinMoveTo(gridPos)
                        _uiState.update {
                            it.copy(
                                bannerMessage = GameStrings.bannerMovingToConstruct(lang, locSelected.displayName),
                                bannerTimerSec = 1.8f,
                            )
                        }
                        return
                    }
                }
                soundEffects.playTrapPlaced()
                val newTrap = PlacedTrap(
                    id = "trap_${nextTrapId++}",
                    type = selected,
                    pos = gridPos,
                    craftedBonus = useCraftedKit,
                )
                _uiState.update { cur ->
                    val updatedTraps = cur.traps + newTrap
                    val nextKits = cur.craftedKits.toMutableMap()
                    if (useCraftedKit) {
                        val rem = (nextKits[selected] ?: 1) - 1
                        if (rem <= 0) nextKits.remove(selected) else nextKits[selected] = rem
                    }
                    val nextEffects = cur.effects.toMutableList()
                    nextEffects.add(
                        VisualEffect(
                            id = nextEffectId++,
                            kind = EffectKind.FLOATING_TEXT,
                            pos = gridPos.toWorldCenter(),
                            text = if (useCraftedKit) {
                                GameStrings.floatingTrapCrafted(lang, locSelected.shortName)
                            } else {
                                GameStrings.floatingTrapArmed(lang, locSelected.shortName)
                            },
                            color = if (useCraftedKit) EvergreenPine else selected.accentColor,
                            durationSec = 1.5f,
                        ),
                    )
                    var nextBandits = cur.bandits
                    var nextNoise = cur.activeNoiseEvents
                    var nextHeat = cur.roomHeatMap
                    // Live trap crafting emits clatter audible through nearby corridors!
                    if (cur.phase == GamePhase.PLAYING) {
                        val craftEvent = AcousticEvent(
                            id = nextNoiseId++,
                            pos = gridPos,
                            radius = 3.8f,
                            source = NoiseSourceType.TRAP_CRAFTING,
                            durationSec = 1.4f,
                        )
                        nextNoise = nextNoise + craftEvent
                        nextHeat = BanditAiBrain.recordRoomHeat(cur.level, nextHeat, gridPos, 1.35f)
                        nextEffects.add(
                            VisualEffect(
                                id = nextEffectId++,
                                kind = EffectKind.NOISE_RING,
                                pos = gridPos.toWorldCenter(),
                                color = HolidayAmber.copy(alpha = 0.78f),
                                durationSec = 0.95f,
                                maxRadius = 3.4f,
                            ),
                        )
                        nextBandits = dispatchAcousticEvent(
                            level = cur.level,
                            bandits = nextBandits,
                            event = craftEvent,
                            quipProvider = { GameStrings.quipHeardCraftOrClick(lang) },
                        )
                    }
                    cur.copy(
                        traps = updatedTraps,
                        bandits = nextBandits,
                        activeNoiseEvents = nextNoise,
                        roomHeatMap = nextHeat,
                        scrap = if (useCraftedKit) cur.scrap else cur.scrap - selected.cost,
                        craftedKits = nextKits,
                        hasActiveLure = updatedTraps.any { it.type.isDecoy },
                        effects = nextEffects,
                    )
                }
                return
            } else if (state.phase == GamePhase.PREP) {
                _uiState.update {
                    it.copy(
                        bannerMessage = "${locSelected.displayName}: ${GameStrings.placementHint(lang, selected.placementRule)}",
                        bannerTimerSec = 2.2f,
                    )
                }
                return
            }
        }

        // 3. During Playing (or when no trap selected): check if tapping nearby hiding spot
        val tappedSpot = state.level.hidingSpots.firstOrNull { it.pos == gridPos }
        if (tappedSpot != null && Pathfinder.distance(state.kevin.pos, tappedSpot.pos.toWorldCenter()) <= 1.5f) {
            toggleHide()
            return
        }

        // 4. Otherwise, tap-to-move Kevin via multi-floor A* pathfinding!
        if (state.phase == GamePhase.PLAYING && state.level.isWalkable(gridPos)) {
            commandKevinMoveTo(gridPos)
        }
    }

    private fun commandKevinMoveTo(target: GridPos) {
        _uiState.update { state ->
            val start = state.kevin.pos.toGridPos()
            val path = Pathfinder.findPath(state.level, start, target)
            if (path.isEmpty()) return@update state
            state.copy(
                kevin = state.kevin.copy(
                    hidingSpotId = null,
                    movePath = path,
                ),
            )
        }
    }

    private fun stepSimulation(dt: Float) {
        val current = _uiState.value
        if (current.phase == GamePhase.PAUSED ||
            current.phase == GamePhase.VICTORY ||
            current.phase == GamePhase.DEFEAT
        ) {
            return
        }

        val nextAnimTime = current.animTimeSec + dt
        val nextShake = (current.cameraShakeSec - dt).coerceAtLeast(0f)
        val nextParticles = ParticleFactory.tickParticles(current.particles, dt).toMutableList()

        if (current.phase == GamePhase.PREP) {
            val remaining = (current.prepRemainingSec - dt).coerceAtLeast(0f)
            val nextEffects = tickEffects(current.effects, dt)
            val bannerTimer = (current.bannerTimerSec - dt).coerceAtLeast(0f)
            if (remaining <= 0f) {
                startRaidNow()
            } else {
                _uiState.update {
                    it.copy(
                        prepRemainingSec = remaining,
                        effects = nextEffects,
                        particles = nextParticles,
                        animTimeSec = nextAnimTime,
                        cameraShakeSec = nextShake,
                        bannerTimerSec = bannerTimer,
                        bannerMessage = if (bannerTimer > 0f) it.bannerMessage else null,
                    )
                }
            }
            return
        }

        // LIVE RAID TICK (PLAYING)
        val level = current.level
        val effects = tickEffects(current.effects, dt).toMutableList()
        val noiseEvents = tickNoiseEvents(current.activeNoiseEvents, dt).toMutableList()
        var roomHeatMap = BanditAiBrain.decayRoomHeat(current.roomHeatMap, dt)
        val decals = current.decals.toMutableList()
        var shakeSec = nextShake
        var score = current.score
        var maxCombo = current.maxCombo
        var timesSpotted = current.timesSpotted
        var trapsTriggered = current.trapsTriggered
        var scrap = current.scrap
        var bannerMsg = if (current.bannerTimerSec - dt > 0f) current.bannerMessage else null
        var bannerTimer = (current.bannerTimerSec - dt).coerceAtLeast(0f)
        var patrolsAdaptedThisTick = false

        // 1. Camera NEVER auto-rotates behind Kevin: yaw is controlled exclusively by the player's right-side drag.
        // Kamera łagodnie ustawia się za plecami Kevina, gdy ten idzie (nie przy cofaniu).
        var nextCameraYaw = current.cameraYawDeg
        manualLookCooldown = (manualLookCooldown - dt).coerceAtLeast(0f)
        if (current.autoFollowCamera && manualLookCooldown <= 0f && current.cameraMode == CameraMode.THIRD_PERSON &&
            current.kevin.groundSpeedMps > 0.15f
        ) {
            val f = current.kevin.visualFacingRad
            val behind = atan2((-cos(f)).toDouble(), (-sin(f)).toDouble()).toFloat() * 180f / PI.toFloat()
            var diff = (behind - nextCameraYaw) % 360f
            if (diff > 180f) diff -= 360f
            if (diff < -180f) diff += 360f
            if (diff > -110f && diff < 110f) {
                nextCameraYaw += (diff * 1.5f).coerceIn(-70f, 70f) * dt
            }
        }

        // Update Kevin movement (Camera-relative Virtual Joystick OR Tap-to-Move A* path)
        var kevin = updateKevin(level, current.kevin, dt, nextCameraYaw)
        val lang = appLanguage
        var viewedFloor = current.viewedFloor
        if (kevin.pos.floor != current.kevin.pos.floor) {
            viewedFloor = kevin.pos.floor
            bannerMsg = GameStrings.bannerFloorShort(lang, kevin.pos.floor)
            bannerTimer = 1.4f
        }

        // 2. Scavenge Household Items & Supply Crates when Kevin walks near them!
        val nextCraftedKits = current.craftedKits.toMutableMap()
        val scavengedPositions = ArrayList<GridPos>(2)
        val updatedCrates = current.supplyCrates.map { crate ->
            if (!crate.collected && Pathfinder.distance(kevin.pos, crate.pos.toWorldCenter()) < 0.85f) {
                scrap += crate.scrapAmount
                score += 100
                val craftItem = crate.craftItem
                val locTrap = craftItem?.let { LevelContentLocalization.trapText(it, lang) }
                if (craftItem != null && locTrap != null) {
                    nextCraftedKits[craftItem] = (nextCraftedKits[craftItem] ?: 0) + 1
                    bannerMsg = GameStrings.bannerCollectedCrateLive(lang, locTrap.displayName, locTrap.shortName)
                    bannerTimer = 2.8f
                }
                soundEffects.playCratePickup()
                effects.add(
                    VisualEffect(
                        id = nextEffectId++,
                        kind = EffectKind.FLOATING_TEXT,
                        pos = crate.pos.toWorldCenter(),
                        text = if (locTrap != null) {
                            GameStrings.floatingPickupKit(lang, locTrap.shortName)
                        } else {
                            GameStrings.floatingPickupScrap(lang, crate.scrapAmount)
                        },
                        color = if (craftItem != null) EvergreenPine else HolidayAmber,
                        durationSec = 1.8f,
                    ),
                )
                scavengedPositions.add(crate.pos)
                crate.copy(collected = true)
            } else {
                crate
            }
        }

        var bandits = current.bandits
        for (scavPos in scavengedPositions) {
            val scavEvent = AcousticEvent(
                id = nextNoiseId++,
                pos = scavPos,
                radius = 3.4f,
                source = NoiseSourceType.CRATE_SCAVENGE,
                durationSec = 1.3f,
            )
            noiseEvents.add(scavEvent)
            roomHeatMap = BanditAiBrain.recordRoomHeat(level, roomHeatMap, scavPos, 1.1f)
            effects.add(
                VisualEffect(
                    id = nextEffectId++,
                    kind = EffectKind.NOISE_RING,
                    pos = scavPos.toWorldCenter(),
                    color = HolidayAmber.copy(alpha = 0.72f),
                    durationSec = 0.85f,
                    maxRadius = 3.0f,
                ),
            )
            bandits = dispatchAcousticEvent(
                level = level,
                bandits = bandits,
                event = scavEvent,
                quipProvider = { GameStrings.quipHeardCraftOrClick(lang) },
            )
        }

        // 3. Emit footsteps noise only when Kevin is actively sprinting (BIEG active & moving fast)
        if (kevin.stepNoisePulseSec <= 0f && kevin.isSprinting && kevin.hidingSpotId == null &&
            kevin.groundSpeedMps > 1.75f
        ) {
            kevin = kevin.copy(stepNoisePulseSec = 0.85f)
            val footGrid = kevin.pos.toGridPos()
            val stepEvent = AcousticEvent(
                id = nextNoiseId++,
                pos = footGrid,
                radius = 3.2f,
                source = NoiseSourceType.FOOTSTEPS_SPRINT,
                durationSec = 1.0f,
            )
            noiseEvents.add(stepEvent)
            roomHeatMap = BanditAiBrain.recordRoomHeat(level, roomHeatMap, footGrid, 0.55f)
            effects.add(
                VisualEffect(
                    id = nextEffectId++,
                    kind = EffectKind.NOISE_RING,
                    pos = kevin.pos,
                    color = HolidayAmber.copy(alpha = 0.7f),
                    durationSec = 0.7f,
                    maxRadius = 2.6f,
                ),
            )
            bandits = dispatchAcousticEvent(
                level = level,
                bandits = bandits,
                event = stepEvent,
                quipProvider = { GameStrings.quipHeardFootsteps(lang) },
            )
        }

        // 4. Tick trap cooldowns & animations (remove depleted traps only after trigger animation completes!)
        val activeTraps = current.traps.mapNotNull { t ->
            val nextFlash = (t.triggerFlashSec - dt).coerceAtLeast(0f)
            if (t.remainingUses <= 0 && nextFlash <= 0f) {
                null
            } else {
                t.copy(
                    cooldownSec = (t.cooldownSec - dt).coerceAtLeast(0f),
                    triggerFlashSec = nextFlash,
                )
            }
        }.toMutableList()

        // 5. Update Harry & Marv AI (Dual-Zone FOV, Acoustic Callouts, Adaptive NavMesh Patrol)
        var kevinCaughtThisTick = false
        var catcherName = ""
        val pendingPartnerNoises = ArrayList<Triple<AcousticEvent, String, GridPos?>>()
        val nextBandits = ArrayList<BanditState>(bandits.size)

        for (rawBandit in bandits) {
            var b = rawBandit.copy(
                stairCooldownSec = (rawBandit.stairCooldownSec - dt).coerceAtLeast(0f),
                slowTimerSec = (rawBandit.slowTimerSec - dt).coerceAtLeast(0f),
                blindTimerSec = (rawBandit.blindTimerSec - dt).coerceAtLeast(0f),
                speechTimerSec = (rawBandit.speechTimerSec - dt).coerceAtLeast(0f),
                speechText = if (rawBandit.speechTimerSec - dt > 0f) rawBandit.speechText else null,
                comboWindowSec = (rawBandit.comboWindowSec - dt).coerceAtLeast(0f),
                comboCount = if (rawBandit.comboWindowSec - dt > 0f) rawBandit.comboCount else 0,
                hitRecoilSec = (rawBandit.hitRecoilSec - dt).coerceAtLeast(0f),
                partnerCalloutCooldownSec = (rawBandit.partnerCalloutCooldownSec - dt).coerceAtLeast(0f),
                rememberedTrapTiles = BanditAiBrain.decayTrapMemory(rawBandit, dt),
            )

            if (b.alertState == BanditAlertState.DEFEATED) {
                nextBandits.add(b.copy(speedNormalized = 0f, groundSpeedMps = 0f, velX = 0f, velZ = 0f))
                continue
            }

            // Stunned state countdown -> recover and adapt patrol route around remembered traps!
            if (b.stunTimerSec > 0f) {
                val remStun = (b.stunTimerSec - dt).coerceAtLeast(0f)
                if (remStun > 0f) {
                    b = b.copy(
                        stunTimerSec = remStun,
                        speedNormalized = 0f,
                        groundSpeedMps = 0f,
                        velX = 0f,
                        velZ = 0f,
                        turnTiltRad = b.turnTiltRad * 0.85f,
                        alertState = BanditAlertState.STUNNED,
                    )
                } else {
                    val (adaptedWaypoints, didAdapt) = BanditAiBrain.adaptPatrolRoute(level, b, bandits, roomHeatMap)
                    if (didAdapt) patrolsAdaptedThisTick = true
                    b = b.copy(
                        stunTimerSec = 0f,
                        speedNormalized = 0f,
                        turnTiltRad = 0f,
                        alertState = BanditAlertState.PATROL,
                        patrolWaypoints = adaptedWaypoints,
                        patrolIndex = 0,
                        adaptationLevel = if (didAdapt) b.adaptationLevel + 1 else b.adaptationLevel,
                        lastHeardNoisePriority = 0,
                        speechText = if (didAdapt) GameStrings.quipAdaptedPatrol(lang, b.identity == BanditIdentity.HARRY) else b.speechText,
                        speechTimerSec = if (didAdapt) 2.1f else b.speechTimerSec,
                    )
                }
                nextBandits.add(b)
                continue
            }

            // Dual-zone Field of View evaluation against Kevin
            val vision = BanditAiBrain.evaluateVision(level, b, kevin)
            val spottedInsideHidingSpot = kevin.hidingSpotId != null && b.sawKevinHideSpotId == kevin.hidingSpotId
            val navPenalties = BanditAiBrain.buildNavPenalties(b, bandits)

            if (vision.zone == VisionZone.CORE || spottedInsideHidingSpot) {
                val prevState = b.alertState
                val gainRate = if (spottedInsideHidingSpot) 2.6f else vision.awarenessRatePerSec
                val nextMeter = (b.alertMeter + dt * gainRate).coerceAtMost(1f)
                val targetGrid = kevin.pos.toGridPos()
                roomHeatMap = BanditAiBrain.recordRoomHeat(level, roomHeatMap, targetGrid, dt * 1.45f)
                val snappedGoal = TacticalNavMesh.sampleNearestWalkable(level, targetGrid, maxRadius = 1) ?: targetGrid
                val chasePath = TacticalNavMesh.findNavPath(level, b.pos.toGridPos(), snappedGoal, navPenalties)
                val justEnteredChase = prevState != BanditAlertState.CHASING && nextMeter >= 0.65f
                if (justEnteredChase) {
                    timesSpotted++
                    soundEffects.playAlertSpotted()
                }
                var calloutCooldown = b.partnerCalloutCooldownSec
                var speech = b.speechText
                var speechTimer = b.speechTimerSec
                if (justEnteredChase) {
                    speech = if (calloutCooldown <= 0f) {
                        GameStrings.quipPartnerCallout(lang, b.identity == BanditIdentity.HARRY)
                    } else {
                        GameStrings.quipSpottedKevin(lang, b.identity == BanditIdentity.HARRY)
                    }
                    speechTimer = 2.3f
                    if (calloutCooldown <= 0f) {
                        calloutCooldown = 8.5f
                        val flankTarget = BanditAiBrain.computeFlankInterceptTile(level, b, targetGrid)
                        val calloutEvent = AcousticEvent(
                            id = nextNoiseId++,
                            pos = b.pos.toGridPos(),
                            radius = 7.5f,
                            source = NoiseSourceType.PARTNER_CALLOUT,
                            durationSec = 1.6f,
                        )
                        noiseEvents.add(calloutEvent)
                        pendingPartnerNoises.add(Triple(calloutEvent, b.id, flankTarget))
                    }
                }
                b = b.copy(
                    alertMeter = nextMeter,
                    alertState = if (nextMeter >= 0.65f) BanditAlertState.CHASING else BanditAlertState.SUSPICIOUS,
                    investigateTarget = targetGrid,
                    currentPath = if (chasePath.isNotEmpty()) chasePath else b.currentPath,
                    searchTimerSec = 3.4f,
                    searchSweepBaseAngleRad = vision.angleToTargetRad,
                    searchSweepPhase = 0f,
                    partnerCalloutCooldownSec = calloutCooldown,
                    speechText = speech,
                    speechTimerSec = speechTimer,
                )
            } else if (vision.zone == VisionZone.PERIPHERAL) {
                // Peripheral motion glance: turn toward movement and ramp suspicion before full chase
                val nextMeter = (b.alertMeter + dt * vision.awarenessRatePerSec).coerceAtMost(0.95f)
                val targetGrid = kevin.pos.toGridPos()
                roomHeatMap = BanditAiBrain.recordRoomHeat(level, roomHeatMap, targetGrid, dt * 0.65f)
                val stepToward = if (nextMeter >= 0.36f && b.currentPath.isEmpty()) {
                    TacticalNavMesh.findNavPath(level, b.pos.toGridPos(), targetGrid, navPenalties)
                } else {
                    b.currentPath
                }
                val isFirstGlance = b.alertState == BanditAlertState.PATROL
                b = b.copy(
                    alertMeter = nextMeter,
                    alertState = if (nextMeter >= 0.72f) BanditAlertState.CHASING else BanditAlertState.SUSPICIOUS,
                    facingAngleRad = vision.angleToTargetRad,
                    investigateTarget = targetGrid,
                    currentPath = stepToward,
                    searchTimerSec = 3.0f,
                    searchSweepBaseAngleRad = vision.angleToTargetRad,
                    searchSweepPhase = 0f,
                    speechText = if (isFirstGlance) GameStrings.quipPeripheralMotion(lang) else b.speechText,
                    speechTimerSec = if (isFirstGlance) 1.7f else b.speechTimerSec,
                )
            } else {
                // Decay alert smoothly if Kevin escaped into shadows or a hiding spot
                val decayed = (b.alertMeter - dt * 0.35f).coerceAtLeast(0f)
                if (b.alertState == BanditAlertState.CHASING ||
                    b.alertState == BanditAlertState.SUSPICIOUS ||
                    b.alertState == BanditAlertState.INVESTIGATING
                ) {
                    if (b.currentPath.isEmpty()) {
                        val remSearch = (b.searchTimerSec - dt).coerceAtLeast(0f)
                        if (remSearch <= 0f) {
                            val (adaptedWaypoints, didAdapt) = BanditAiBrain.adaptPatrolRoute(level, b, bandits, roomHeatMap)
                            if (didAdapt) patrolsAdaptedThisTick = true
                            b = b.copy(
                                alertMeter = 0f,
                                alertState = BanditAlertState.PATROL,
                                investigateTarget = null,
                                sawKevinHideSpotId = null,
                                lastHeardNoisePriority = 0,
                                patrolWaypoints = adaptedWaypoints,
                                patrolIndex = 0,
                                adaptationLevel = if (didAdapt) b.adaptationLevel + 1 else b.adaptationLevel,
                                speechText = if (didAdapt) {
                                    GameStrings.quipAdaptedPatrol(lang, b.identity == BanditIdentity.HARRY)
                                } else {
                                    GameStrings.quipLostKevin(lang)
                                },
                                speechTimerSec = 2.0f,
                            )
                        } else {
                            // Realistic sinusoidal tactical flashlight sweep left & right
                            val nextPhase = b.searchSweepPhase + dt * 2.5f
                            val sweepFacing = BanditAiBrain.computeSearchSweepFacing(b.searchSweepBaseAngleRad, nextPhase)
                            b = b.copy(
                                alertMeter = decayed,
                                alertState = BanditAlertState.INVESTIGATING,
                                searchTimerSec = remSearch,
                                searchSweepPhase = nextPhase,
                                facingAngleRad = sweepFacing,
                            )
                        }
                    } else {
                        b = b.copy(alertMeter = decayed, alertState = BanditAlertState.INVESTIGATING)
                    }
                } else {
                    b = b.copy(alertMeter = decayed)
                }
            }

            // Move bandit along TacticalNavMesh path (with adaptive patrol loop refresh)
            val (movedBandit, patrolLoopAdapted) = advanceBanditPath(level, b, bandits, roomHeatMap, dt)
            if (patrolLoopAdapted) patrolsAdaptedThisTick = true
            b = movedBandit

            // Check trap collision on bandit's current tile!
            val bGrid = b.pos.toGridPos()
            val trapIdx = activeTraps.indexOfFirst { t ->
                !t.type.isDecoy && t.remainingUses > 0 && t.cooldownSec <= 0f && t.pos == bGrid
            }
            if (trapIdx >= 0) {
                val trap = activeTraps[trapIdx]
                val newCombo = b.comboCount + 1
                if (newCombo > maxCombo) maxCombo = newCombo
                trapsTriggered++

                val comboMultiplier = 1f + ((newCombo - 1).coerceAtMost(3) * 0.30f)
                val craftMultiplier = if (trap.craftedBonus) 1.25f else 1.0f
                val bonusDmg = if (trap.type.bonusVs == b.identity) 14 else 0
                val totalDmg = ((trap.type.damage + bonusDmg) * comboMultiplier * craftMultiplier).toInt()
                val newHp = (b.hp - totalDmg).coerceAtLeast(0)
                score += (totalDmg * 4) + (if (trap.craftedBonus) 60 else 0) + (if (newCombo >= 2) newCombo * 120 else 0)

                if (trap.type.knocksDownstairs) {
                    soundEffects.playPaintCanClang()
                } else {
                    soundEffects.playTrapTrigger()
                }

                val effectPos = b.pos
                // Spawn rich physics particles + persistent floor decals + camera shake!
                when (trap.type) {
                    TrapType.HOT_DOORKNOB, TrapType.BLOWTORCH_DOOR -> {
                        nextParticles.addAll(ParticleFactory.spawnFireExplosion(effectPos, 32))
                        decals.add(FloorDecal(effectPos.x, effectPos.y, effectPos.floor, DecalKind.SCORCH_MARK, 0.55f, decals.size + 11))
                        shakeSec = maxOf(shakeSec, 0.34f)
                    }
                    TrapType.SWINGING_PAINT_CAN -> {
                        nextParticles.addAll(ParticleFactory.spawnPaintSplash(effectPos, 38))
                        decals.add(FloorDecal(effectPos.x, effectPos.y, effectPos.floor, DecalKind.PAINT_SPLATTER, 0.65f, decals.size + 23))
                        shakeSec = maxOf(shakeSec, 0.42f)
                    }
                    TrapType.TAR_AND_FEATHERS -> {
                        nextParticles.addAll(ParticleFactory.spawnFeatherBurst(effectPos, 32))
                        decals.add(FloorDecal(effectPos.x, effectPos.y, effectPos.floor, DecalKind.FEATHER_PILE, 0.58f, decals.size + 37))
                        shakeSec = maxOf(shakeSec, 0.22f)
                    }
                    TrapType.GLASS_ORNAMENTS -> {
                        nextParticles.addAll(ParticleFactory.spawnGlassShatter(effectPos, 28))
                        decals.add(FloorDecal(effectPos.x, effectPos.y, effectPos.floor, DecalKind.GLASS_BITS, 0.52f, decals.size + 51))
                        shakeSec = maxOf(shakeSec, 0.24f)
                    }
                    TrapType.LEGO_BRICKS -> {
                        nextParticles.addAll(ParticleFactory.spawnImpactStars(effectPos, HolidayAmber, 22))
                        nextParticles.addAll(ParticleFactory.spawnImpactStars(effectPos, McCallisterCrimson, 14))
                        shakeSec = maxOf(shakeSec, 0.24f)
                    }
                    TrapType.LAUNDRY_IRON -> {
                        nextParticles.addAll(ParticleFactory.spawnImpactStars(effectPos, Color(0xFFD8E6F5), 36))
                        shakeSec = maxOf(shakeSec, 0.44f)
                    }
                    else -> {
                        nextParticles.addAll(ParticleFactory.spawnImpactStars(effectPos, trap.type.accentColor, 26))
                        shakeSec = maxOf(shakeSec, 0.30f)
                    }
                }
                if (decals.size > 28) decals.removeAt(0)
                if (nextParticles.size > 240) {
                    nextParticles.subList(0, nextParticles.size - 240).clear()
                }

                effects.add(
                    VisualEffect(
                        id = nextEffectId++,
                        kind = when (trap.type) {
                            TrapType.HOT_DOORKNOB, TrapType.BLOWTORCH_DOOR -> EffectKind.FIRE_BURST
                            TrapType.SWINGING_PAINT_CAN -> EffectKind.PAINT_SPLASH
                            else -> EffectKind.IMPACT_BURST
                        },
                        pos = effectPos,
                        color = trap.type.accentColor,
                        durationSec = 1.1f,
                        maxRadius = 2.4f,
                    ),
                )
                val comboTag = if (newCombo >= 2) GameStrings.floatingComboTag(lang, newCombo) else ""
                val slowTag = if (trap.type.slowSec >= 4.5f) GameStrings.floatingSlowTag(lang) else ""
                effects.add(
                    VisualEffect(
                        id = nextEffectId++,
                        kind = EffectKind.FLOATING_TEXT,
                        pos = effectPos,
                        text = "-$totalDmg$slowTag$comboTag",
                        color = if (newCombo >= 2) HolidayAmber else McCallisterCrimson,
                        durationSec = 1.9f,
                    ),
                )

                // Paint can blasts bandit straight back down the nearest staircase to Ground Floor 1F!
                var knockedPos = b.pos
                if (trap.type.knocksDownstairs && b.pos.floor == 1) {
                    val linkedLower = level.stairLinks.entries
                        .filter { it.key.floor == 1 }
                        .minByOrNull { Pathfinder.distance(b.pos, it.key.toWorldCenter()) }
                        ?.value
                    val dropPos = linkedLower?.let { base ->
                        listOf(
                            GridPos(base.x, base.y + 1, 0),
                            GridPos(base.x, base.y - 1, 0),
                            GridPos(base.x + 1, base.y, 0),
                            GridPos(base.x - 1, base.y, 0),
                            base,
                        ).firstOrNull { level.isWalkable(it) } ?: base
                    } ?: GridPos(7, 4, 0)
                    knockedPos = dropPos.toWorldCenter()
                    decals.add(FloorDecal(knockedPos.x, knockedPos.y, 0, DecalKind.PAINT_SPLATTER, 0.72f, decals.size + 77))
                    nextParticles.addAll(ParticleFactory.spawnPaintSplash(knockedPos, 30))
                    bannerMsg = GameStrings.bannerStairKnockdown(lang, b.identity.displayName)
                    bannerTimer = 3.0f
                }

                // Record spatial trap memory & room heat so bandits adapt and detour around sprung traps!
                val updatedTrapMemory = BanditAiBrain.recordTrapMemory(b, trap.pos)
                roomHeatMap = BanditAiBrain.recordRoomHeat(level, roomHeatMap, trap.pos, 2.2f)
                val crashNoise = AcousticEvent(
                    id = nextNoiseId++,
                    pos = trap.pos,
                    radius = trap.type.noiseRadius,
                    source = NoiseSourceType.TRAP_TRIGGER,
                    durationSec = 1.8f,
                )
                noiseEvents.add(crashNoise)
                pendingPartnerNoises.add(Triple(crashNoise, b.id, null))

                b = b.copy(
                    pos = knockedPos,
                    hp = newHp,
                    alertState = if (newHp <= 0) BanditAlertState.DEFEATED else BanditAlertState.STUNNED,
                    stunTimerSec = trap.type.stunSec,
                    hitRecoilSec = 0.75f,
                    slowTimerSec = maxOf(b.slowTimerSec, trap.type.slowSec),
                    blindTimerSec = maxOf(b.blindTimerSec, trap.type.blindSec),
                    comboCount = newCombo,
                    comboWindowSec = 9.0f,
                    currentPath = emptyList(),
                    rememberedTrapTiles = updatedTrapMemory,
                    speechText = if (newHp <= 0) GameStrings.quipGiveUp(lang) else GameStrings.trapTriggerQuip(lang, trap.type),
                    speechTimerSec = 2.6f,
                )

                val remUses = trap.remainingUses - 1
                activeTraps[trapIdx] = trap.copy(
                    remainingUses = remUses,
                    cooldownSec = if (remUses <= 0) 99f else 3.6f,
                    triggerFlashSec = 1.15f,
                )
            }

            // Check if bandit caught Kevin!
            if (b.alertState != BanditAlertState.DEFEATED &&
                b.alertState != BanditAlertState.STUNNED &&
                kevin.invulnerableSec <= 0f
            ) {
                val catchDist = Pathfinder.distance(b.pos, kevin.pos)
                val canGrab = (kevin.hidingSpotId == null && catchDist < 0.62f) ||
                    (kevin.hidingSpotId != null && b.sawKevinHideSpotId == kevin.hidingSpotId && catchDist < 0.85f)
                if (canGrab) {
                    kevinCaughtThisTick = true
                    catcherName = b.identity.displayName
                    b = b.copy(
                        stunTimerSec = 2.2f,
                        alertState = BanditAlertState.STUNNED,
                        sawKevinHideSpotId = null,
                        speechText = GameStrings.quipCaughtKevin(lang),
                        speechTimerSec = 2.0f,
                    )
                }
            }

            nextBandits.add(b)
        }

        // 5b. Dispatch queued partner callouts & trap-crash acoustic alerts between Harry and Marv
        var resolvedBandits: List<BanditState> = nextBandits
        for ((event, excludedId, flankTarget) in pendingPartnerNoises) {
            resolvedBandits = dispatchAcousticEvent(
                level = level,
                bandits = resolvedBandits,
                event = event,
                excludeBanditId = excludedId,
                targetOverride = flankTarget,
                quipProvider = { responder ->
                    if (event.source == NoiseSourceType.PARTNER_CALLOUT) {
                        GameStrings.quipPartnerCallout(lang, responder.identity == BanditIdentity.HARRY)
                    } else {
                        GameStrings.quipHeardTrapImpact(lang, responder.identity == BanditIdentity.HARRY)
                    }
                },
            )
        }

        val updatedPatrolPreviews = if (patrolsAdaptedThisTick) {
            resolvedBandits.associate { b -> b.id to BanditAiBrain.buildPatrolPreview(level, b) }
        } else {
            current.patrolPreviews
        }

        // 6. Resolve Catch / Defeat or Victory!
        var nextPhase = current.phase
        var defeatReason = ""
        var earnedStars = current.earnedStars

        if (kevinCaughtThisTick) {
            soundEffects.playAlertSpotted()
            val newLives = kevin.lives - 1
            if (newLives <= 0) {
                nextPhase = GamePhase.DEFEAT
                defeatReason = GameStrings.defeatCaughtReason(lang, catcherName)
            } else {
                kevin = kevin.copy(
                    lives = newLives,
                    hidingSpotId = null,
                    invulnerableSec = 3.0f,
                )
                bannerMsg = GameStrings.bannerCloseCall(lang, catcherName)
                bannerTimer = 3.2f
            }
        }

        val allBanditsDefeated = resolvedBandits.all { it.alertState == BanditAlertState.DEFEATED }
        if (allBanditsDefeated && nextPhase == GamePhase.PLAYING) {
            nextPhase = GamePhase.VICTORY
            soundEffects.playVictory()
            val timeBonus = ((level.parTimeSec - current.elapsedPlaySec).coerceAtLeast(0f) * 8f).toInt()
            val stealthBonus = if (timesSpotted == 0) 500 else (200 - timesSpotted * 50).coerceAtLeast(0)
            score += timeBonus + stealthBonus + (kevin.lives * 150)

            earnedStars = when {
                timesSpotted <= 1 && current.elapsedPlaySec <= level.parTimeSec -> 3
                timesSpotted <= 3 || maxCombo >= 2 -> 2
                else -> 1
            }
            recordLevelVictory(level.id, earnedStars, score)
        }

        val anyChasing = resolvedBandits.any { it.pos.floor == kevin.pos.floor && it.alertState == BanditAlertState.CHASING }
        val anySuspicious = resolvedBandits.any {
            it.pos.floor == kevin.pos.floor &&
                (it.alertState == BanditAlertState.SUSPICIOUS || it.alertState == BanditAlertState.INVESTIGATING)
        }
        val baseCamo = when {
            kevin.hidingSpotId != null -> {
                val compromised = resolvedBandits.any { it.sawKevinHideSpotId == kevin.hidingSpotId }
                if (compromised) 30 else 98
            }
            !kevin.isSprinting && kevin.groundSpeedMps < 0.08f -> if (level.isNightBlackout) 90 else 80
            !kevin.isSprinting -> if (level.isNightBlackout) 74 else 66
            kevin.groundSpeedMps < 0.08f -> if (level.isNightBlackout) 72 else 62
            else -> if (level.isNightBlackout) 42 else 28
        }
        val camoIndex = (baseCamo - (if (anyChasing) 26 else if (anySuspicious) 10 else 0)).coerceIn(5, 99)

        val yawDelta = nextCameraYaw - current.cameraYawDeg
        _uiState.update {
            it.copy(
                phase = nextPhase,
                viewedFloor = viewedFloor,
                kevin = kevin,
                bandits = resolvedBandits,
                traps = activeTraps,
                supplyCrates = updatedCrates,
                scrap = scrap,
                craftedKits = nextCraftedKits,
                score = score,
                maxCombo = maxCombo,
                timesSpotted = timesSpotted,
                trapsTriggered = trapsTriggered,
                elapsedPlaySec = current.elapsedPlaySec + dt,
                effects = effects,
                patrolPreviews = updatedPatrolPreviews,
                roomHeatMap = roomHeatMap,
                activeNoiseEvents = noiseEvents,
                nearbyHidingSpot = findNearestHidingSpot(level, kevin.pos),
                nearbyStairTarget = findStairTarget(level, kevin.pos),
                hasActiveLure = activeTraps.any { t -> t.type.isDecoy && t.remainingUses > 0 },
                bannerMessage = bannerMsg,
                bannerTimerSec = bannerTimer,
                earnedStars = earnedStars,
                defeatReason = defeatReason,
                particles = nextParticles,
                decals = decals,
                cameraYawDeg = it.cameraYawDeg + yawDelta,
                cameraShakeSec = if (kevinCaughtThisTick) 0.45f else shakeSec,
                camoIndexPercent = camoIndex,
                animTimeSec = nextAnimTime,
            )
        }
    }

    private fun updateKevin(
        level: LevelConfig,
        current: KevinState,
        dt: Float,
        activeYawDeg: Float,
    ): KevinState {
        val targetCrouch = if (current.isSneaking) 1f else 0f
        val nextCrouch = current.crouchBlend + (targetCrouch - current.crouchBlend) * (1f - exp(-10f * dt))
        var kevin = current.copy(
            invulnerableSec = (current.invulnerableSec - dt).coerceAtLeast(0f),
            stairCooldownSec = (current.stairCooldownSec - dt).coerceAtLeast(0f),
            stepNoisePulseSec = (current.stepNoisePulseSec - dt).coerceAtLeast(0f),
            crouchBlend = nextCrouch,
        )
        if (kevin.hidingSpotId != null) {
            return kevin.copy(speedNormalized = 0f, groundSpeedMps = 0f, velX = 0f, velZ = 0f, turnTiltRad = 0f)
        }

        val prevPos = kevin.pos
        // Exact grounded human speeds in world meters/sec: walk 1.2 m/s, sprint 2.6 m/s (only with BIEG active)
        val maxSpeedMps = if (kevin.isSprinting) KEVIN_RUN_MPS else KEVIN_WALK_MPS
        val joyMag = hypot(joystickX.toDouble(), joystickY.toDouble()).toFloat()

        var targetVx = 0f
        var targetVz = 0f
        var targetFacing = kevin.facingAngleRad
        var hasMoveIntent = false

        if (joyMag > 0.10f) {
            // Pure camera-relative joystick steering: up = camera forward, right = camera right
            val yawRad = activeYawDeg * PI.toFloat() / 180f
            val rotX = joystickX * cos(yawRad) + joystickY * sin(yawRad)
            val rotZ = -joystickX * sin(yawRad) + joystickY * cos(yawRad)
            val nx = rotX / joyMag
            val nz = rotZ / joyMag
            val analogScale = ((joyMag - 0.10f) / 0.90f).coerceIn(0f, 1f)
            val desiredSpeed = maxSpeedMps * analogScale
            targetVx = nx * desiredSpeed
            targetVz = nz * desiredSpeed
            targetFacing = atan2(nz.toDouble(), nx.toDouble()).toFloat()
            hasMoveIntent = true
            if (kevin.movePath.isNotEmpty()) {
                kevin = kevin.copy(movePath = emptyList())
            }
        } else if (kevin.movePath.isNotEmpty()) {
            val nextTile = kevin.movePath.first()
            if (nextTile.floor != kevin.pos.floor) {
                kevin = kevin.copy(
                    pos = nextTile.toWorldCenter(),
                    movePath = kevin.movePath.drop(1),
                    stairCooldownSec = 1.2f,
                    velX = 0f,
                    velZ = 0f,
                    groundSpeedMps = 0f,
                )
                return kevin
            } else {
                val target = nextTile.toWorldCenter()
                val dx = target.x - kevin.pos.x
                val dz = target.y - kevin.pos.y
                val distGrid = hypot(dx.toDouble(), dz.toDouble()).toFloat()
                val isFinalNode = kevin.movePath.size == 1
                val arriveRadius = if (isFinalNode) 0.10f else 0.24f
                if (distGrid <= arriveRadius) {
                    kevin = kevin.copy(movePath = kevin.movePath.drop(1))
                } else {
                    val nx = dx / distGrid
                    val nz = dz / distGrid
                    val brakeFactor = if (isFinalNode) (distGrid / 0.45f).coerceIn(0.28f, 1f) else 1f
                    val desiredSpeed = maxSpeedMps * brakeFactor
                    targetVx = nx * desiredSpeed
                    targetVz = nz * desiredSpeed
                    targetFacing = atan2(nz.toDouble(), nx.toDouble()).toFloat()
                    hasMoveIntent = true
                }
            }
        }

        // Smooth framerate-independent acceleration & braking in world meters/sec
        val curSpeed = hypot(kevin.velX.toDouble(), kevin.velZ.toDouble()).toFloat()
        val targetSpeed = hypot(targetVx.toDouble(), targetVz.toDouble()).toFloat()
        val velRate = when {
            !hasMoveIntent || targetSpeed < curSpeed -> 9.2f // Crisp, weighted braking
            else -> 6.8f // Smooth grounded acceleration
        }
        val velAlpha = 1f - exp(-velRate * dt)
        var nextVx = kevin.velX + (targetVx - kevin.velX) * velAlpha
        var nextVz = kevin.velZ + (targetVz - kevin.velZ) * velAlpha
        if (!hasMoveIntent && hypot(nextVx.toDouble(), nextVz.toDouble()) < 0.035) {
            nextVx = 0f
            nextVz = 0f
        }

        // Move in grid coordinates (world meters / HOUSE_WORLD_SCALE) with wall slide & velocity projection
        val dxGrid = (nextVx * dt) / HOUSE_WORLD_SCALE
        val dzGrid = (nextVz * dt) / HOUSE_WORLD_SCALE
        val movedPos = if (dxGrid != 0f || dzGrid != 0f) {
            moveWithCollision(level, kevin.pos, dxGrid, dzGrid)
        } else {
            kevin.pos
        }
        if (abs(dxGrid) > 1e-5f && abs(movedPos.x - prevPos.x) < 1e-5f) nextVx = 0f
        if (abs(dzGrid) > 1e-5f && abs(movedPos.y - prevPos.y) < 1e-5f) nextVz = 0f

        // Real ground displacement in world meters/sec (0 if blocked by wall -> zero foot sliding!)
        val actualDistMeters = if (movedPos.floor == prevPos.floor) {
            hypot((movedPos.x - prevPos.x).toDouble(), (movedPos.y - prevPos.y).toDouble()).toFloat() * HOUSE_WORLD_SCALE
        } else 0f
        val instantGroundMps = actualDistMeters / dt.coerceAtLeast(0.001f)
        val spdAlpha = if (instantGroundMps < kevin.groundSpeedMps) 1f - exp(-20f * dt) else 1f - exp(-14f * dt)
        val smoothGroundMps = (kevin.groundSpeedMps + (instantGroundMps - kevin.groundSpeedMps) * spdAlpha)
            .let { if (it < 0.025f) 0f else it }
        val smoothSpeedNorm = (smoothGroundMps / KEVIN_RUN_MPS).coerceIn(0f, 1.15f)

        // Smooth shortest-angle character body turn with capped angular velocity (no 90s snapping)
        val angleDelta = normalizeAngleRad(targetFacing - kevin.visualFacingRad)
        val maxTurnRateRad = if (kevin.isSprinting) 9.8f else 7.6f
        val rawTurnStep = angleDelta * (1f - exp(-10.5f * dt))
        val clampedTurnStep = rawTurnStep.coerceIn(-maxTurnRateRad * dt, maxTurnRateRad * dt)
        val nextVisualFacing = normalizeAngleRad(kevin.visualFacingRad + clampedTurnStep)
        val targetBank = (angleDelta * smoothSpeedNorm * 0.36f).coerceIn(-0.22f, 0.22f)
        val nextBank = kevin.turnTiltRad + (targetBank - kevin.turnTiltRad) * (1f - exp(-9f * dt))

        kevin = kevin.copy(
            pos = movedPos,
            facingAngleRad = targetFacing,
            visualFacingRad = nextVisualFacing,
            speedNormalized = smoothSpeedNorm,
            groundSpeedMps = smoothGroundMps,
            velX = nextVx,
            velZ = nextVz,
            walkCycleRad = kevin.walkCycleRad + actualDistMeters * 3.2f,
            turnTiltRad = nextBank,
        )

        // Auto-climb stairs when walking directly onto a stair tile with joystick
        if (kevin.stairCooldownSec <= 0f && kevin.movePath.isEmpty()) {
            val standingTile = kevin.pos.toGridPos()
            val linked = level.stairLinks[standingTile]
            if (linked != null && joyMag > 0.25f) {
                kevin = kevin.copy(
                    pos = linked.toWorldCenter(),
                    stairCooldownSec = 1.6f,
                    velX = 0f,
                    velZ = 0f,
                    groundSpeedMps = 0f,
                )
            }
        }
        return kevin
    }

    private fun moveWithCollision(level: LevelConfig, pos: WorldPos, dx: Float, dy: Float): WorldPos {
        // Małe kroki i mniejszy promień: Kevin ześlizguje się po rogach zamiast się na nich zacinać.
        val radius = 0.18f
        val steps = (maxOf(abs(dx), abs(dy)) / 0.05f).toInt() + 1
        var x = pos.x
        var y = pos.y
        fun free(px: Float, py: Float): Boolean =
            isCircleWalkable(level, px, py, pos.floor, radius) &&
                (!com.example.game.model.FurnitureObstacles.overlaps(pos.floor, px, py, radius) ||
                    // gdy już stoi w obrysie (np. po wyjściu z kryjówki), może z niego wyjść
                    com.example.game.model.FurnitureObstacles.overlaps(pos.floor, x, y, radius))
        repeat(steps) {
            val sx = dx / steps
            val sy = dy / steps
            val movedX = sx != 0f && free(x + sx, y)
            if (movedX) x += sx
            val movedY = sy != 0f && free(x, y + sy)
            if (movedY) y += sy
            // Zahaczenie o futrynę: delikatnie przesuń w bok, w stronę otwartego przejścia.
            val nudge = 0.025f
            if (!movedX && !movedY) {
                if (abs(sx) > abs(sy)) {
                    if (free(x + sx, y + 0.2f)) { if (free(x, y + nudge)) y += nudge }
                    else if (free(x + sx, y - 0.2f) && free(x, y - nudge)) y -= nudge
                } else if (sy != 0f) {
                    if (free(x + 0.2f, y + sy)) { if (free(x + nudge, y)) x += nudge }
                    else if (free(x - 0.2f, y + sy) && free(x - nudge, y)) x -= nudge
                }
            }
        }
        return WorldPos(x, y, pos.floor)
    }

    private fun isCircleWalkable(level: LevelConfig, cx: Float, cy: Float, floor: Int, r: Float): Boolean {
        val offsets = listOf(-r to -r, r to -r, -r to r, r to r)
        return offsets.all { (ox, oy) ->
            level.tileAt((cx + ox).toInt(), (cy + oy).toInt(), floor).walkable
        }
    }

    private fun advanceBanditPath(
        level: LevelConfig,
        bandit: BanditState,
        allBandits: List<BanditState>,
        roomHeatMap: Map<String, Float>,
        dt: Float,
    ): Pair<BanditState, Boolean> {
        var b = bandit
        var didAdaptRoute = false
        // Pick next NavMesh patrol waypoint if current path finished
        if (b.currentPath.isEmpty() && b.alertState == BanditAlertState.PATROL && b.patrolWaypoints.isNotEmpty()) {
            val nextIdx = (b.patrolIndex + 1) % b.patrolWaypoints.size
            // Re-evaluate adaptive patrol route whenever completing a patrol cycle
            if (nextIdx == 0) {
                val (adaptedWaypoints, changed) = BanditAiBrain.adaptPatrolRoute(level, b, allBandits, roomHeatMap)
                if (changed) {
                    didAdaptRoute = true
                    b = b.copy(
                        patrolWaypoints = adaptedWaypoints,
                        adaptationLevel = b.adaptationLevel + 1,
                    )
                }
            }
            val safeIdx = nextIdx.coerceIn(0, b.patrolWaypoints.lastIndex)
            val targetWp = b.patrolWaypoints[safeIdx]
            val penalties = BanditAiBrain.buildNavPenalties(b, allBandits)
            val path = TacticalNavMesh.findNavPath(level, b.pos.toGridPos(), targetWp, penalties)
            b = b.copy(patrolIndex = safeIdx, currentPath = path)
        }
        if (b.currentPath.isEmpty()) {
            // Smoothly brake to idle when path ends
            val brakeAlpha = 1f - exp(-8.5f * dt)
            var nextVx = b.velX * (1f - brakeAlpha)
            var nextVz = b.velZ * (1f - brakeAlpha)
            if (hypot(nextVx.toDouble(), nextVz.toDouble()) < 0.03) {
                nextVx = 0f
                nextVz = 0f
            }
            val prevPos = b.pos
            val movedPos = if (nextVx != 0f || nextVz != 0f) {
                moveWithCollision(level, b.pos, (nextVx * dt) / HOUSE_WORLD_SCALE, (nextVz * dt) / HOUSE_WORLD_SCALE)
            } else {
                b.pos
            }
            val actualMps = hypot((movedPos.x - prevPos.x).toDouble(), (movedPos.y - prevPos.y).toDouble()).toFloat() *
                HOUSE_WORLD_SCALE / dt.coerceAtLeast(0.001f)
            val smoothMps = (b.groundSpeedMps + (actualMps - b.groundSpeedMps) * (1f - exp(-16f * dt)))
                .let { if (it < 0.025f) 0f else it }
            val angleDelta = normalizeAngleRad(b.facingAngleRad - b.visualFacingRad)
            val maxTurn = 6.2f * dt
            val stepTurn = (angleDelta * (1f - exp(-7.5f * dt))).coerceIn(-maxTurn, maxTurn)
            return b.copy(
                pos = movedPos,
                visualFacingRad = normalizeAngleRad(b.visualFacingRad + stepTurn),
                velX = nextVx,
                velZ = nextVz,
                groundSpeedMps = smoothMps,
                speedNormalized = (smoothMps / BANDIT_CHASE_MPS).coerceIn(0f, 1.15f),
                turnTiltRad = b.turnTiltRad * (1f - exp(-8f * dt)),
            ) to didAdaptRoute
        }

        // Exact requested bandit speeds in world meters/sec: patrol 1.0 m/s, chase 2.3 m/s
        val baseMps = when (b.alertState) {
            BanditAlertState.CHASING -> BANDIT_CHASE_MPS
            BanditAlertState.INVESTIGATING, BanditAlertState.SUSPICIOUS -> BANDIT_INVESTIGATE_MPS
            else -> BANDIT_PATROL_MPS
        }
        val slowMult = if (b.slowTimerSec > 0f) 0.48f else 1f
        val targetMaxMps = baseMps * slowMult

        // Consume reached intermediate waypoints smoothly so bandits carve arcs instead of stuttering tile-to-tile
        var path = b.currentPath
        while (path.size > 1 && path.first().floor == b.pos.floor) {
            val wp = path.first().toWorldCenter()
            val d = hypot((wp.x - b.pos.x).toDouble(), (wp.y - b.pos.y).toDouble()).toFloat()
            if (d <= 0.22f) {
                path = path.drop(1)
            } else {
                break
            }
        }
        if (path.isEmpty()) {
            return b.copy(currentPath = emptyList()) to didAdaptRoute
        }

        val nextNode = path.first()
        if (nextNode.floor != b.pos.floor) {
            return b.copy(
                pos = nextNode.toWorldCenter(),
                currentPath = path.drop(1),
                stairCooldownSec = 1.0f,
                velX = 0f,
                velZ = 0f,
                groundSpeedMps = 0f,
                speechText = GameStrings.quipBanditStairs(appLanguage, nextNode.floor == 1),
                speechTimerSec = 1.5f,
            ) to didAdaptRoute
        }

        val target = nextNode.toWorldCenter()
        val dx = target.x - b.pos.x
        val dz = target.y - b.pos.y
        val distGrid = hypot(dx.toDouble(), dz.toDouble()).toFloat()
        val isFinal = path.size == 1
        val prevPos = b.pos

        if (isFinal && distGrid <= 0.10f) {
            path = path.drop(1)
        }

        val angle = if (distGrid > 0.01f) atan2(dz.toDouble(), dx.toDouble()).toFloat() else b.facingAngleRad
        val angleDelta = normalizeAngleRad(angle - b.visualFacingRad)
        val turnRateLimit = if (b.alertState == BanditAlertState.CHASING) 8.4f else 5.6f
        val turnStep = (angleDelta * (1f - exp(-8.5f * dt))).coerceIn(-turnRateLimit * dt, turnRateLimit * dt)
        val nextVisualFacing = normalizeAngleRad(b.visualFacingRad + turnStep)

        // Slow naturally around sharp corners & final destination approach
        val cornerSlow = cos(angleDelta).coerceIn(0.32f, 1.0f)
        val arriveBrake = if (isFinal) (distGrid / 0.42f).coerceIn(0.25f, 1.0f) else 1.0f
        val desiredSpeedMps = if (path.isEmpty()) 0f else targetMaxMps * cornerSlow * arriveBrake
        val nx = if (distGrid > 0.001f) dx / distGrid else 0f
        val nz = if (distGrid > 0.001f) dz / distGrid else 0f
        val targetVx = nx * desiredSpeedMps
        val targetVz = nz * desiredSpeedMps

        val curSpeed = hypot(b.velX.toDouble(), b.velZ.toDouble()).toFloat()
        val accelRate = if (desiredSpeedMps < curSpeed) 7.6f else 5.2f
        val velAlpha = 1f - exp(-accelRate * dt)
        var nextVx = b.velX + (targetVx - b.velX) * velAlpha
        var nextVz = b.velZ + (targetVz - b.velZ) * velAlpha

        val dxGrid = (nextVx * dt) / HOUSE_WORLD_SCALE
        val dzGrid = (nextVz * dt) / HOUSE_WORLD_SCALE
        val movedPos = moveWithCollision(level, b.pos, dxGrid, dzGrid)
        if (abs(dxGrid) > 1e-5f && abs(movedPos.x - prevPos.x) < 1e-5f) nextVx = 0f
        if (abs(dzGrid) > 1e-5f && abs(movedPos.y - prevPos.y) < 1e-5f) nextVz = 0f

        val actualDistMeters = hypot((movedPos.x - prevPos.x).toDouble(), (movedPos.y - prevPos.y).toDouble()).toFloat() * HOUSE_WORLD_SCALE
        val instantMps = actualDistMeters / dt.coerceAtLeast(0.001f)
        val smoothMps = (b.groundSpeedMps + (instantMps - b.groundSpeedMps) * (1f - exp(-15f * dt)))
            .let { if (it < 0.025f) 0f else it }
        val speedNorm = (smoothMps / BANDIT_CHASE_MPS).coerceIn(0f, 1.15f)
        val targetBank = (angleDelta * speedNorm * 0.30f).coerceIn(-0.20f, 0.20f)
        val nextBank = b.turnTiltRad + (targetBank - b.turnTiltRad) * (1f - exp(-8.5f * dt))

        return b.copy(
            pos = movedPos,
            facingAngleRad = angle,
            visualFacingRad = nextVisualFacing,
            currentPath = path,
            velX = nextVx,
            velZ = nextVz,
            groundSpeedMps = smoothMps,
            speedNormalized = speedNorm,
            walkCycleRad = b.walkCycleRad + actualDistMeters * 3.0f,
            turnTiltRad = nextBank,
        ) to didAdaptRoute
    }

    private fun normalizeAngleRad(angle: Float): Float = BanditAiBrain.normalizeAngleRad(angle)

    private fun dispatchAcousticEvent(
        level: LevelConfig,
        bandits: List<BanditState>,
        event: AcousticEvent,
        excludeBanditId: String? = null,
        targetOverride: GridPos? = null,
        quipProvider: (BanditState) -> String,
    ): List<BanditState> {
        return bandits.map { b ->
            if (b.id == excludeBanditId) return@map b
            val reaction = BanditAiBrain.evaluateNoiseResponse(
                level = level,
                bandit = b,
                allBandits = bandits,
                event = event,
                targetOverride = targetOverride,
            )
            if (!reaction.heard || reaction.targetTile == null) return@map b

            val dx = reaction.targetTile.x + 0.5f - b.pos.x
            val dy = reaction.targetTile.y + 0.5f - b.pos.y
            val lookAngle = atan2(dy.toDouble(), dx.toDouble()).toFloat()
            b.copy(
                alertState = BanditAlertState.INVESTIGATING,
                alertMeter = maxOf(b.alertMeter, (0.28f + reaction.effectiveStrength * 0.28f).coerceAtMost(0.60f)),
                investigateTarget = reaction.targetTile,
                currentPath = reaction.path,
                searchTimerSec = 3.6f,
                searchSweepBaseAngleRad = lookAngle,
                searchSweepPhase = 0f,
                lastHeardNoisePriority = event.source.priority,
                facingAngleRad = lookAngle,
                speechText = quipProvider(b),
                speechTimerSec = 2.0f,
            )
        }
    }

    private fun findNearestHidingSpot(level: LevelConfig, pos: WorldPos): HidingSpot? {
        return level.hidingSpots
            .filter { it.pos.floor == pos.floor }
            .minByOrNull { Pathfinder.distance(pos, it.pos.toWorldCenter()) }
            ?.takeIf { Pathfinder.distance(pos, it.pos.toWorldCenter()) <= 1.35f }
    }

    private fun findStairTarget(level: LevelConfig, pos: WorldPos): GridPos? {
        val currentGrid = pos.toGridPos()
        level.stairLinks[currentGrid]?.let { return it }
        return level.stairLinks.entries
            .firstOrNull { (from, _) ->
                from.floor == pos.floor && Pathfinder.distance(pos, from.toWorldCenter()) <= 1.25f
            }?.value
    }

    private fun tickEffects(effects: List<VisualEffect>, dt: Float): List<VisualEffect> {
        return effects.mapNotNull { fx ->
            val nextAge = fx.ageSec + dt
            if (nextAge >= fx.durationSec) null else fx.copy(ageSec = nextAge)
        }
    }

    private fun tickNoiseEvents(events: List<AcousticEvent>, dt: Float): List<AcousticEvent> {
        return events.mapNotNull { ev ->
            val nextAge = ev.ageSec + dt
            if (nextAge >= ev.durationSec) null else ev.copy(ageSec = nextAge)
        }
    }

    private fun recordLevelVictory(levelId: Int, stars: Int, score: Int) {
        _campaignRecords.update { current ->
            val existing = current[levelId]
            val merged = LevelRecord(
                stars = maxOf(existing?.stars ?: 0, stars),
                bestScore = maxOf(existing?.bestScore ?: 0, score),
                completed = true,
            )
            current + (levelId to merged)
        }
    }

    companion object {
        const val KEVIN_WALK_MPS = 1.2f
        const val KEVIN_RUN_MPS = 2.6f
        const val BANDIT_PATROL_MPS = 1.0f
        const val BANDIT_INVESTIGATE_MPS = 1.45f
        const val BANDIT_CHASE_MPS = 2.3f
    }
}
