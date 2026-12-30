package com.example.game.engine

import com.example.game.model.AcousticEvent
import com.example.game.model.BanditAlertState
import com.example.game.model.BanditIdentity
import com.example.game.model.BanditState
import com.example.game.model.GridPos
import com.example.game.model.KevinState
import com.example.game.model.LevelConfig
import com.example.game.model.NoiseSourceType
import com.example.game.model.RoomZone
import com.example.game.model.WorldPos
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

enum class VisionZone {
    NONE,
    PERIPHERAL,
    CORE,
}

data class VisionResult(
    val zone: VisionZone,
    val awarenessRatePerSec: Float,
    val distance: Float,
    val angleToTargetRad: Float,
)

data class NoiseReaction(
    val heard: Boolean,
    val targetTile: GridPos?,
    val path: List<GridPos>,
    val effectiveStrength: Float,
)

/**
 * Tactical AI perception, acoustic propagation, and adaptive patrol director for Harry & Marv.
 *
 * Designed to pair with [TacticalNavMesh] for NavMeshAgent-grade stealth gameplay:
 * - Dual-zone Field of View (sharp core cone + wider peripheral motion sense) modulated by
 *   lighting blackout, feather blinding, and Kevin's crouch/sneak silhouette.
 * - Wall-attenuated acoustic perception across rooms and multi-floor staircases with priority rules.
 * - Real-time room heat-map & trap-tile memory so Harry and Marv dynamically adapt their patrol
 *   routes, sweep hiding spots in hot rooms, detour around sprung traps, and coordinate flanks.
 */
object BanditAiBrain {

    private const val TWO_PI = (2.0 * PI).toFloat()

    fun normalizeAngleRad(angle: Float): Float {
        var a = angle
        while (a > PI) a -= TWO_PI
        while (a < -PI) a += TWO_PI
        return a
    }

    /**
     * Evaluates whether [bandit] spots [kevin] inside its core or peripheral field of view,
     * factoring in distance, crouch/sneak concealment, night blackout, blinding, and LOS walls.
     */
    fun evaluateVision(
        level: LevelConfig,
        bandit: BanditState,
        kevin: KevinState,
    ): VisionResult {
        if (bandit.alertState == BanditAlertState.DEFEATED ||
            bandit.alertState == BanditAlertState.STUNNED ||
            kevin.hidingSpotId != null ||
            bandit.pos.floor != kevin.pos.floor
        ) {
            return VisionResult(VisionZone.NONE, 0f, Float.MAX_VALUE, bandit.facingAngleRad)
        }

        val dx = kevin.pos.x - bandit.pos.x
        val dy = kevin.pos.y - bandit.pos.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        val angleToTarget = atan2(dy.toDouble(), dx.toDouble()).toFloat()

        val blindFactor = if (bandit.blindTimerSec > 0f) 0.35f else 1f
        val blackoutFactor = if (level.isNightBlackout) 0.85f else 1f
        val isLowProfile = kevin.isSneaking || kevin.crouchBlend > 0.55f
        val stealthRangeFactor = if (isLowProfile) 0.80f else 1.0f
        val coreRange = bandit.identity.visionRange * blindFactor * blackoutFactor * stealthRangeFactor

        if (dist > coreRange) {
            return VisionResult(VisionZone.NONE, 0f, dist, angleToTarget)
        }

        val stealthRateFactor = if (isLowProfile) 0.65f else 1.0f
        val identityAlertMult = if (bandit.identity == BanditIdentity.HARRY) 1.18f else 0.94f

        // Immediate proximity sixth-sense if Kevin bumps right beside a bandit in clear LOS
        if (dist < 0.88f && Pathfinder.hasLineOfSight(level, bandit.pos, kevin.pos)) {
            return VisionResult(
                zone = VisionZone.CORE,
                awarenessRatePerSec = 3.1f * identityAlertMult,
                distance = dist,
                angleToTargetRad = angleToTarget,
            )
        }

        val deltaAngle = abs(normalizeAngleRad(angleToTarget - bandit.facingAngleRad))
        val coreHalfRad = (bandit.identity.visionHalfAngleDeg * PI / 180.0).toFloat()
        val peripheralHalfRad = (bandit.identity.peripheralHalfAngleDeg * PI / 180.0).toFloat()

        if (deltaAngle <= coreHalfRad) {
            if (!Pathfinder.hasLineOfSight(level, bandit.pos, kevin.pos)) {
                return VisionResult(VisionZone.NONE, 0f, dist, angleToTarget)
            }
            val closeness = (1f - (dist / coreRange).coerceIn(0f, 1f))
            val rate = (1.55f + closeness * 1.65f) * stealthRateFactor * identityAlertMult
            return VisionResult(VisionZone.CORE, rate, dist, angleToTarget)
        }

        val peripheralRange = coreRange * 0.78f
        if (deltaAngle <= peripheralHalfRad && dist <= peripheralRange) {
            if (!Pathfinder.hasLineOfSight(level, bandit.pos, kevin.pos)) {
                return VisionResult(VisionZone.NONE, 0f, dist, angleToTarget)
            }
            val closeness = (1f - (dist / peripheralRange).coerceIn(0f, 1f))
            val rate = (0.72f + closeness * 0.68f) * stealthRateFactor * identityAlertMult
            return VisionResult(VisionZone.PERIPHERAL, rate, dist, angleToTarget)
        }

        return VisionResult(VisionZone.NONE, 0f, dist, angleToTarget)
    }

    /**
     * Quick binary sight check (used when Kevin ducks into a hiding spot in front of a bandit).
     */
    fun canBanditSeePoint(level: LevelConfig, bandit: BanditState, target: WorldPos): Boolean {
        if (bandit.alertState == BanditAlertState.DEFEATED || bandit.alertState == BanditAlertState.STUNNED) {
            return false
        }
        if (bandit.pos.floor != target.floor) return false

        val blindFactor = if (bandit.blindTimerSec > 0f) 0.35f else 1f
        val blackoutFactor = if (level.isNightBlackout) 0.85f else 1f
        val range = bandit.identity.visionRange * blindFactor * blackoutFactor

        val dx = target.x - bandit.pos.x
        val dy = target.y - bandit.pos.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (dist > range) return false

        if (dist < 0.88f && Pathfinder.hasLineOfSight(level, bandit.pos, target)) return true

        val angleToTarget = atan2(dy.toDouble(), dx.toDouble()).toFloat()
        val deltaAngle = abs(normalizeAngleRad(angleToTarget - bandit.facingAngleRad))
        val halfRad = (bandit.identity.visionHalfAngleDeg * PI / 180.0).toFloat()
        if (deltaAngle > halfRad) return false

        return Pathfinder.hasLineOfSight(level, bandit.pos, target)
    }

    /**
     * Evaluates whether [bandit] hears [event] after wall attenuation and priority filtering,
     * returning a dynamic NavMesh route avoiding remembered traps if the bandit should investigate.
     */
    fun evaluateNoiseResponse(
        level: LevelConfig,
        bandit: BanditState,
        allBandits: List<BanditState>,
        event: AcousticEvent,
        targetOverride: GridPos? = null,
    ): NoiseReaction {
        if (bandit.alertState == BanditAlertState.DEFEATED ||
            bandit.alertState == BanditAlertState.STUNNED ||
            bandit.alertState == BanditAlertState.CHASING
        ) {
            return NoiseReaction(false, null, emptyList(), 0f)
        }

        val originWorld = event.pos.toWorldCenter()
        val horizontalDist = hypot(
            (bandit.pos.x - originWorld.x).toDouble(),
            (bandit.pos.y - originWorld.y).toDouble(),
        ).toFloat()

        val sameFloor = bandit.pos.floor == event.pos.floor
        if (!sameFloor && !event.source.crossesFloors) {
            return NoiseReaction(false, null, emptyList(), 0f)
        }

        val wallCount = if (sameFloor) {
            TacticalNavMesh.countWallAttenuation(level, bandit.pos, originWorld)
        } else {
            2 // Ceiling/floor slab muffles cross-floor impacts slightly
        }

        val wallAttenuationTiles = when (event.source) {
            NoiseSourceType.TV_LURE -> wallCount * 0.35f
            NoiseSourceType.TRAP_TRIGGER, NoiseSourceType.PARTNER_CALLOUT -> wallCount * 0.55f
            else -> wallCount * 0.95f
        }
        val effectiveRadius = (event.radius * bandit.identity.hearingMultiplier - wallAttenuationTiles)
            .coerceAtLeast(if (event.source.crossesFloors) 2.2f else 0f)

        if (horizontalDist > effectiveRadius) {
            return NoiseReaction(false, null, emptyList(), 0f)
        }

        // Priority arbitration: don't let soft footsteps pull a bandit off a high-priority lure/callout
        if (bandit.alertState == BanditAlertState.INVESTIGATING &&
            event.source.priority < bandit.lastHeardNoisePriority
        ) {
            return NoiseReaction(false, null, emptyList(), 0f)
        }

        val desiredTarget = targetOverride ?: event.pos
        val snappedTarget = TacticalNavMesh.sampleNearestWalkable(level, desiredTarget, maxRadius = 2)
            ?: return NoiseReaction(false, null, emptyList(), 0f)

        val penalties = buildNavPenalties(bandit, allBandits)
        val path = TacticalNavMesh.findNavPath(
            level = level,
            start = bandit.pos.toGridPos(),
            goal = snappedTarget,
            tilePenalties = penalties,
        )
        if (path.isEmpty() && bandit.pos.toGridPos() != snappedTarget) {
            return NoiseReaction(false, null, emptyList(), 0f)
        }

        val strength = (1f - (horizontalDist / effectiveRadius.coerceAtLeast(0.1f))).coerceIn(0.1f, 1f)
        return NoiseReaction(
            heard = true,
            targetTile = snappedTarget,
            path = path,
            effectiveStrength = strength,
        )
    }

    /**
     * Smooth realistic left-right tactical flashlight pan while inspecting a room or sound source.
     */
    fun computeSearchSweepFacing(baseAngleRad: Float, sweepPhase: Float): Float {
        val sweepArcRad = 0.98f // ~56 degrees left & right
        return normalizeAngleRad(baseAngleRad + sin(sweepPhase) * sweepArcRad)
    }

    /**
     * Records Kevin's activity heat inside the corresponding [RoomZone] so bandits adapt patrols
     * toward heavily contested rooms during the raid.
     */
    fun recordRoomHeat(
        level: LevelConfig,
        heatMap: Map<String, Float>,
        pos: GridPos,
        amount: Float,
    ): Map<String, Float> {
        val room = findRoomForPos(level, pos) ?: return heatMap
        val next = heatMap.toMutableMap()
        next[room.id] = ((next[room.id] ?: 0f) + amount).coerceAtMost(10f)
        return next
    }

    fun decayRoomHeat(heatMap: Map<String, Float>, dt: Float): Map<String, Float> {
        if (heatMap.isEmpty()) return heatMap
        val next = HashMap<String, Float>(heatMap.size)
        for ((roomId, heat) in heatMap) {
            val cooled = heat - dt * 0.055f
            if (cooled > 0.12f) {
                next[roomId] = cooled
            }
        }
        return next
    }

    /**
     * Stores a triggered trap location in [bandit]'s spatial NavMesh memory.
     * Harry has sharp spatial memory and strongly detours around remembered hazards;
     * Marv remembers briefly and with lower avoidance weight.
     */
    fun recordTrapMemory(bandit: BanditState, trapPos: GridPos): Map<GridPos, Float> {
        val memory = bandit.rememberedTrapTiles.toMutableMap()
        val weight = bandit.identity.trapMemoryWeight
        memory[trapPos] = maxOf(memory[trapPos] ?: 0f, weight)
        // Mild adjacent caution so Harry prefers a clean alternate hallway when available
        val splash = weight * 0.28f
        val neighbors = listOf(
            GridPos(trapPos.x + 1, trapPos.y, trapPos.floor),
            GridPos(trapPos.x - 1, trapPos.y, trapPos.floor),
            GridPos(trapPos.x, trapPos.y + 1, trapPos.floor),
            GridPos(trapPos.x, trapPos.y - 1, trapPos.floor),
        )
        for (n in neighbors) {
            memory[n] = maxOf(memory[n] ?: 0f, splash)
        }
        return memory
    }

    fun decayTrapMemory(bandit: BanditState, dt: Float): Map<GridPos, Float> {
        if (bandit.rememberedTrapTiles.isEmpty()) return bandit.rememberedTrapTiles
        val decayRate = if (bandit.identity == BanditIdentity.HARRY) 0.032f else 0.085f
        val next = HashMap<GridPos, Float>(bandit.rememberedTrapTiles.size)
        for ((tile, weight) in bandit.rememberedTrapTiles) {
            val rem = weight - dt * decayRate
            if (rem > 0.35f) {
                next[tile] = rem
            }
        }
        return next
    }

    /**
     * Merges a bandit's remembered trap penalties with mild partner-repulsion costs so
     * Harry and Marv naturally take distinct corridors and avoid bunching up.
     */
    fun buildNavPenalties(
        bandit: BanditState,
        allBandits: List<BanditState>,
    ): Map<GridPos, Float> {
        val penalties = HashMap<GridPos, Float>(bandit.rememberedTrapTiles.size + 4)
        penalties.putAll(bandit.rememberedTrapTiles)
        for (other in allBandits) {
            if (other.id == bandit.id || other.alertState == BanditAlertState.DEFEATED) continue
            val otherGrid = other.pos.toGridPos()
            penalties[otherGrid] = (penalties[otherGrid] ?: 0f) + 1.85f
            other.investigateTarget?.let { target ->
                penalties[target] = (penalties[target] ?: 0f) + 1.15f
            }
        }
        return penalties
    }

    /**
     * Dynamically adapts [bandit]'s patrol route in response to Kevin's recent sounds,
     * sightings, hiding spots, and sprung traps, while splitting room coverage with the partner.
     *
     * Returns a pair of `(updatedWaypoints, didAdapt)`.
     */
    fun adaptPatrolRoute(
        level: LevelConfig,
        bandit: BanditState,
        allBandits: List<BanditState>,
        roomHeatMap: Map<String, Float>,
    ): Pair<List<GridPos>, Boolean> {
        val baseWaypoints = level.bandits.firstOrNull { it.id == bandit.id }?.patrolWaypoints
            ?: bandit.patrolWaypoints
        if (baseWaypoints.isEmpty()) return bandit.patrolWaypoints to false

        val hotRooms = roomHeatMap.entries
            .filter { it.value >= 1.15f }
            .sortedByDescending { it.value }
            .mapNotNull { entry ->
                level.rooms.firstOrNull { it.id == entry.key }?.let { it to entry.value }
            }

        val hasTrapDetours = bandit.rememberedTrapTiles.any { it.value >= 2.5f }
        if (hotRooms.isEmpty() && !hasTrapDetours) {
            return bandit.patrolWaypoints to false
        }

        val partner = allBandits.firstOrNull { it.id != bandit.id && it.alertState != BanditAlertState.DEFEATED }
        val partnerClaimedRooms = partner?.patrolWaypoints
            ?.take(2)
            ?.mapNotNull { findRoomForPos(level, it)?.id }
            ?.toSet()
            ?: emptySet()

        // Harry prioritizes the hottest contested room; Marv splits to the secondary hot room or flank
        val orderedHotRooms = if (bandit.identity == BanditIdentity.HARRY) {
            hotRooms
        } else {
            val unclaimed = hotRooms.filterNot { it.first.id in partnerClaimedRooms }
            val claimed = hotRooms.filter { it.first.id in partnerClaimedRooms }
            unclaimed + claimed
        }

        val adapted = ArrayList<GridPos>(baseWaypoints.size + 3)

        // 1. Insert up to 2 dynamic hot-zone checkpoints (including hiding spot checks in very hot rooms)
        var addedHot = 0
        for ((room, heat) in orderedHotRooms) {
            if (addedHot >= 2) break
            val checkpoint = pickSafeRoomCheckpoint(level, room, bandit.rememberedTrapTiles) ?: continue
            if (checkpoint !in adapted) {
                adapted.add(checkpoint)
                addedHot++
            }
            // If Kevin has been very active in this room, schedule a close sweep by a hiding spot!
            if (heat >= 2.6f && addedHot < 2) {
                val hidingCheck = level.hidingSpots
                    .firstOrNull { spot ->
                        spot.pos.floor == room.floor &&
                            spot.pos.x in room.minX..room.maxX &&
                            spot.pos.y in room.minY..room.maxY &&
                            (bandit.rememberedTrapTiles[spot.pos] ?: 0f) < 3.5f
                    }?.pos
                if (hidingCheck != null && hidingCheck !in adapted) {
                    adapted.add(hidingCheck)
                    addedHot++
                }
            }
        }

        // 2. Retain safe core patrol anchors (skipping heavily trapped tiles if alternatives exist)
        val safeBase = baseWaypoints.filter { (bandit.rememberedTrapTiles[it] ?: 0f) < 4.5f }
        val anchors = if (safeBase.size >= 2) safeBase else baseWaypoints
        for (wp in anchors) {
            if (wp !in adapted && adapted.size < 7) {
                adapted.add(wp)
            }
        }

        if (adapted.size < 2) {
            return baseWaypoints to false
        }

        val changed = adapted != bandit.patrolWaypoints
        return adapted to changed
    }

    /**
     * Calculates a flanking intercept tile when one burglar calls out Kevin's position
     * so the partner cuts off an escape corridor instead of trailing directly behind.
     */
    fun computeFlankInterceptTile(
        level: LevelConfig,
        caller: BanditState,
        kevinPos: GridPos,
    ): GridPos {
        val dx = kevinPos.x - caller.pos.x.toInt()
        val dy = kevinPos.y - caller.pos.y.toInt()
        val candidates = listOf(
            GridPos(kevinPos.x + dx.coerceIn(-1, 1) * 2, kevinPos.y, kevinPos.floor),
            GridPos(kevinPos.x, kevinPos.y + dy.coerceIn(-1, 1) * 2, kevinPos.floor),
            GridPos(kevinPos.x - dy.coerceIn(-1, 1) * 2, kevinPos.y + dx.coerceIn(-1, 1) * 2, kevinPos.floor),
            GridPos(kevinPos.x + dy.coerceIn(-1, 1) * 2, kevinPos.y - dx.coerceIn(-1, 1) * 2, kevinPos.floor),
        )
        for (cand in candidates) {
            val snapped = TacticalNavMesh.sampleNearestWalkable(level, cand, maxRadius = 1)
            if (snapped != null && snapped != caller.pos.toGridPos()) {
                return snapped
            }
        }
        return TacticalNavMesh.sampleNearestWalkable(level, kevinPos, maxRadius = 2) ?: kevinPos
    }

    /**
     * Rebuilds the tactical patrol preview polyline for a bandit using [TacticalNavMesh].
     */
    fun buildPatrolPreview(level: LevelConfig, bandit: BanditState): List<GridPos> {
        val route = ArrayList<GridPos>()
        var prev = bandit.pos.toGridPos()
        route.add(prev)
        for (wp in bandit.patrolWaypoints.take(6)) {
            val seg = TacticalNavMesh.findNavPath(
                level = level,
                start = prev,
                goal = wp,
                tilePenalties = bandit.rememberedTrapTiles,
                smoothPath = false,
            )
            route.addAll(seg)
            prev = wp
        }
        return route
    }

    fun findRoomForPos(level: LevelConfig, pos: GridPos): RoomZone? {
        level.rooms.firstOrNull { room ->
            room.floor == pos.floor &&
                pos.x in room.minX..room.maxX &&
                pos.y in room.minY..room.maxY
        }?.let { return it }

        return level.rooms
            .filter { it.floor == pos.floor }
            .minByOrNull { room ->
                val cx = (room.minX + room.maxX) * 0.5f
                val cy = (room.minY + room.maxY) * 0.5f
                hypot((pos.x - cx).toDouble(), (pos.y - cy).toDouble())
            }
    }

    private fun pickSafeRoomCheckpoint(
        level: LevelConfig,
        room: RoomZone,
        trapMemory: Map<GridPos, Float>,
    ): GridPos? {
        val cx = (room.minX + room.maxX) / 2
        val cy = (room.minY + room.maxY) / 2
        val center = GridPos(cx, cy, room.floor)
        if (level.isWalkable(center) && (trapMemory[center] ?: 0f) < 3.5f) {
            return center
        }

        var best: GridPos? = null
        var bestScore = Float.MAX_VALUE
        for (y in room.minY..room.maxY) {
            for (x in room.minX..room.maxX) {
                val gp = GridPos(x, y, room.floor)
                if (!level.isWalkable(gp)) continue
                val penalty = trapMemory[gp] ?: 0f
                val distFromCenter = hypot((x - cx).toDouble(), (y - cy).toDouble()).toFloat()
                val score = distFromCenter + penalty * 2f
                if (score < bestScore) {
                    bestScore = score
                    best = gp
                }
            }
        }
        return best
    }
}
