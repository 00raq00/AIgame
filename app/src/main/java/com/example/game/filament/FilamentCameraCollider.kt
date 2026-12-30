package com.example.game.filament

import com.example.game.model.BanditAlertState
import com.example.game.model.BanditIdentity
import com.example.game.model.BanditState
import com.example.game.model.HidingSpotType
import com.example.game.model.LevelConfig
import com.example.game.model.TileType
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Exact 3D Camera Collision & Over-the-Shoulder Solver for Google Filament (world-meter space).
 *
 * Operates in true world meters where 1 grid tile = [HOUSE_WORLD_SCALE] meters (2.10m).
 * Builds a cached per-floor list of exact 3D AABBs matching [FilamentHouseBuilder]'s scaled geometry:
 * - Walls (true thickness + pillars + wall-mounted furniture/decor protrusions)
 * - Windows & curtains
 * - Interior/exterior doorway jambs and upper lintel headers
 * - Furniture blocks, staircases, hiding spots, fireplace, chandeliers, exterior bounds
 *
 * Guarantees on every frame:
 * 1. Direct line-of-sight from Kevin's upper chest to the camera eye — no wall/furniture/bandit can ever
 *    obstruct Kevin or place a wall right in front of the lens.
 * 2. Smooth pull-in when an obstacle is behind Kevin, plus smooth elevation above Kevin's shoulder
 *    when horizontal room runs out (capped cleanly below overhead beams/lintels).
 * 3. Proportional lateral shoulder offset scaling so Kevin NEVER drifts off-screen on portrait phones.
 */
class FilamentCameraCollider {

    data class BoxObstacle(
        val minX: Float,
        val maxX: Float,
        val minY: Float,
        val maxY: Float,
        val minZ: Float,
        val maxZ: Float,
    )

    data class DynamicCapsule(
        val x: Float,
        val z: Float,
        val radius: Float,
        val minY: Float,
        val maxY: Float,
    )

    data class OtsTarget(
        val anchorX: Float,
        val anchorZ: Float,
        val armDist: Float,
        val liftY: Float,
        val lateralOffset: Float,
        val tightness: Float,
    )

    data class SafePoint(
        val x: Float,
        val y: Float,
        val z: Float,
    )

    private var cachedLevelId: Int = -1
    private var cachedFloor: Int = -1
    private var cachedGridW: Int = 0
    private var cachedGridH: Int = 0
    private val staticBoxes = ArrayList<BoxObstacle>()
    private val banditCapsules = ArrayList<DynamicCapsule>(4)

    // Camera sphere radius > worst-case near-plane corner distance (~0.20m at near=0.12, vfov=78)
    private val camRadius = 0.28f
    // Coffered ceiling beams bottom out at 1.90 * 2.1 = 3.99m; keep eye comfortably below
    private val ceilingMaxEyeY = 3.25f

    fun ensureBuilt(level: LevelConfig, floor: Int) {
        if (cachedLevelId == level.id && cachedFloor == floor &&
            cachedGridW == level.gridWidth && cachedGridH == level.gridHeight
        ) {
            return
        }
        cachedLevelId = level.id
        cachedFloor = floor
        cachedGridW = level.gridWidth
        cachedGridH = level.gridHeight
        staticBoxes.clear()

        val ws = HOUSE_WORLD_SCALE

        fun isWallConnected(tile: TileType): Boolean = when (tile) {
            TileType.WALL, TileType.WINDOW, TileType.DOOR_FRONT, TileType.DOOR_BACK, TileType.DOOR_INTERIOR -> true
            else -> false
        }

        fun isWalkableFloor(tile: TileType): Boolean =
            tile == TileType.FLOOR_WOOD || tile == TileType.FLOOR_RUG || tile == TileType.FLOOR_KITCHEN

        fun addScaledBounds(minX: Float, maxX: Float, minY: Float, maxY: Float, minZ: Float, maxZ: Float) {
            staticBoxes.add(
                BoxObstacle(
                    minX = minX * ws,
                    maxX = maxX * ws,
                    minY = minY * ws,
                    maxY = maxY * ws,
                    minZ = minZ * ws,
                    maxZ = maxZ * ws,
                ),
            )
        }

        fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float) {
            addScaledBounds(
                minX = cx - sx * 0.5f,
                maxX = cx + sx * 0.5f,
                minY = cy - sy * 0.5f,
                maxY = cy + sy * 0.5f,
                minZ = cz - sz * 0.5f,
                maxZ = cz + sz * 0.5f,
            )
        }

        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                val tile = level.tileAt(x, y, floor)
                val cx = x + 0.5f
                val cz = y + 0.5f
                val isExterior = x == 1 || x == level.gridWidth - 2 || y == 1 || y == level.gridHeight - 2

                when (tile) {
                    TileType.EXTERIOR_SNOW -> {
                        addScaledBounds(x.toFloat(), x + 1f, 0f, 2.3f, y.toFloat(), y + 1f)
                    }
                    TileType.WALL -> {
                        val thick = if (isExterior) 0.34f else 0.24f
                        val hasN = y > 0 && isWallConnected(level.tileAt(x, y - 1, floor))
                        val hasS = y < level.gridHeight - 1 && isWallConnected(level.tileAt(x, y + 1, floor))
                        val hasW = x > 0 && isWallConnected(level.tileAt(x - 1, y, floor))
                        val hasE = x < level.gridWidth - 1 && isWallConnected(level.tileAt(x + 1, y, floor))

                        if (!hasN && !hasS && !hasE && !hasW) {
                            addBox(cx, 1.15f, cz, 0.48f, 2.30f, 0.48f)
                        } else {
                            val minX = if (hasW) -0.502f else -thick * 0.5f
                            val maxX = if (hasE) 0.502f else thick * 0.5f
                            val minZ = if (hasN) -0.502f else -thick * 0.5f
                            val maxZ = if (hasS) 0.502f else thick * 0.5f
                            if (hasE || hasW) {
                                addScaledBounds(
                                    cx + minX, cx + maxX, 0f, 2.30f,
                                    cz - thick * 0.5f - 0.02f, cz + thick * 0.5f + 0.02f,
                                )
                            }
                            if (hasN || hasS) {
                                addScaledBounds(
                                    cx - thick * 0.5f - 0.02f, cx + thick * 0.5f + 0.02f, 0f, 2.30f,
                                    cz + minZ, cz + maxZ,
                                )
                            }
                        }

                        // Wall-mounted furniture & decor protrusions matching FilamentHouseBuilder
                        if (!hasS && y < level.gridHeight - 3) {
                            val southTile = level.tileAt(x, y + 1, floor)
                            if (isWalkableFloor(southTile)) {
                                val wfZ = cz + thick * 0.5f
                                val h = (x * 7 + y * 13 + floor * 5) % 12
                                if (southTile == TileType.FLOOR_KITCHEN) {
                                    when (h % 3) {
                                        0 -> addScaledBounds(cx - 0.34f, cx + 0.34f, 0f, 0.86f, wfZ, wfZ + 0.33f)
                                        1 -> addScaledBounds(cx - 0.30f, cx + 0.30f, 0f, 1.22f, wfZ, wfZ + 0.35f)
                                        else -> addScaledBounds(cx - 0.38f, cx + 0.38f, 0f, 1.30f, wfZ, wfZ + 0.27f)
                                    }
                                } else {
                                    when (h) {
                                        0 -> addScaledBounds(cx - 0.42f, cx + 0.42f, 0f, 0.96f, wfZ, wfZ + 0.42f)
                                        1 -> addScaledBounds(cx - 0.12f, cx + 0.12f, 0.72f, 1.12f, wfZ, wfZ + 0.16f)
                                        2 -> addScaledBounds(cx - 0.32f, cx + 0.32f, 0f, 0.76f, wfZ, wfZ + 0.35f)
                                        3 -> addScaledBounds(cx - 0.40f, cx + 0.40f, 0f, 1.16f, wfZ, wfZ + 0.27f)
                                        4 -> addScaledBounds(cx - 0.20f, cx + 0.20f, 0f, 1.38f, wfZ, wfZ + 0.28f)
                                        5 -> addScaledBounds(cx - 0.31f, cx + 0.31f, 0.70f, 1.20f, wfZ, wfZ + 0.08f)
                                        6 -> addScaledBounds(cx - 0.40f, cx + 0.40f, 0f, 1.06f, wfZ, wfZ + 0.29f)
                                        7 -> addScaledBounds(cx - 0.36f, cx + 0.36f, 0f, 0.84f, wfZ, wfZ + 0.28f)
                                        8 -> addScaledBounds(cx - 0.40f, cx + 0.40f, 0f, 0.82f, wfZ, wfZ + 0.30f)
                                        9 -> addScaledBounds(cx - 0.36f, cx + 0.36f, 0f, 1.22f, wfZ, wfZ + 0.27f)
                                        10 -> addScaledBounds(cx - 0.20f, cx + 0.20f, 0f, 0.58f, wfZ, wfZ + 0.32f)
                                        else -> addScaledBounds(cx - 0.34f, cx + 0.34f, 0f, 1.20f, wfZ, wfZ + 0.16f)
                                    }
                                }
                            }
                        }
                        if (!hasE && x < level.gridWidth - 3 && isWalkableFloor(level.tileAt(x + 1, y, floor))) {
                            val wfX = cx + thick * 0.5f
                            val variant = (x * 11 + y * 5 + floor * 3) % 6
                            val depth = if (variant == 4 || variant == 5) 0.18f else 0.10f
                            addScaledBounds(wfX, wfX + depth, 0f, 1.22f, cz - 0.34f, cz + 0.34f)
                        }
                        if (!hasW && x > 2 && isWalkableFloor(level.tileAt(x - 1, y, floor))) {
                            val wfX = cx - thick * 0.5f
                            val variant = (x * 13 + y * 7 + floor * 5) % 5
                            val depth = if (variant == 4) 0.16f else 0.10f
                            addScaledBounds(wfX - depth, wfX, 0f, 1.22f, cz - 0.34f, cz + 0.34f)
                        }
                        if (!hasN && y > 2 && isWalkableFloor(level.tileAt(x, y - 1, floor))) {
                            val wfZ = cz - thick * 0.5f
                            addScaledBounds(cx - 0.32f, cx + 0.32f, 0.68f, 1.22f, wfZ - 0.10f, wfZ)
                        }
                    }
                    TileType.WINDOW -> {
                        val ewWall = (x > 0 && isWallConnected(level.tileAt(x - 1, y, floor))) ||
                            (x < level.gridWidth - 1 && isWallConnected(level.tileAt(x + 1, y, floor)))
                        val thick = 0.44f
                        if (ewWall) {
                            addBox(cx, 1.15f, cz, 1.004f, 2.30f, thick)
                        } else {
                            addBox(cx, 1.15f, cz, thick, 2.30f, 1.004f)
                        }
                    }
                    TileType.DOOR_INTERIOR -> {
                        val ewWall = (x > 0 && isWallConnected(level.tileAt(x - 1, y, floor))) ||
                            (x < level.gridWidth - 1 && isWallConnected(level.tileAt(x + 1, y, floor)))
                        val jambThick = 0.30f
                        if (ewWall) {
                            addBox(cx - 0.44f, 1.15f, cz, 0.13f, 2.30f, jambThick)
                            addBox(cx + 0.44f, 1.15f, cz, 0.13f, 2.30f, jambThick)
                            addScaledBounds(cx - 0.50f, cx + 0.50f, 1.42f, 2.30f, cz - jambThick * 0.5f, cz + jambThick * 0.5f)
                        } else {
                            addBox(cx, 1.15f, cz - 0.44f, jambThick, 2.30f, 0.13f)
                            addBox(cx, 1.15f, cz + 0.44f, jambThick, 2.30f, 0.13f)
                            addScaledBounds(cx - jambThick * 0.5f, cx + jambThick * 0.5f, 1.42f, 2.30f, cz - 0.50f, cz + 0.50f)
                        }
                    }
                    TileType.DOOR_FRONT, TileType.DOOR_BACK -> {
                        addBox(cx - 0.44f, 1.15f, cz, 0.16f, 2.30f, 0.38f)
                        addBox(cx + 0.44f, 1.15f, cz, 0.16f, 2.30f, 0.38f)
                        addScaledBounds(cx - 0.50f, cx + 0.50f, 1.46f, 2.30f, cz - 0.20f, cz + 0.20f)
                    }
                    TileType.FURNITURE_BLOCK -> {
                        addScaledBounds(cx - 0.46f, cx + 0.46f, 0f, 0.88f, cz - 0.46f, cz + 0.46f)
                    }
                    TileType.STAIRS_UP, TileType.STAIRS_DOWN -> {
                        // Only outer side banisters collide with the camera; center stair passage stays open for Kevin!
                        addScaledBounds(cx - 0.51f, cx - 0.41f, 0f, 1.06f, cz - 0.50f, cz + 0.50f)
                        addScaledBounds(cx + 0.41f, cx + 0.51f, 0f, 1.06f, cz - 0.50f, cz + 0.50f)
                    }
                    else -> Unit
                }
            }
        }

        if (floor == 0) {
            level.fireplacePos?.let { (fx, fz) ->
                addScaledBounds(fx - 0.26f, fx + 0.42f, 0f, 1.72f, fz - 0.56f, fz + 0.56f)
            }
        }

        for (spot in level.hidingSpots) {
            if (spot.pos.floor != floor) continue
            val cx = spot.pos.x + 0.5f
            val cz = spot.pos.y + 0.5f
            when (spot.type) {
                HidingSpotType.CLOSET ->
                    addScaledBounds(cx - 0.46f, cx + 0.46f, 0f, 1.38f, cz - 0.42f, cz + 0.42f)
                HidingSpotType.BED ->
                    addScaledBounds(cx - 0.45f, cx + 0.45f, 0f, 0.94f, cz - 0.46f, cz + 0.46f)
                HidingSpotType.CHRISTMAS_TREE ->
                    addScaledBounds(cx - 0.46f, cx + 0.46f, 0f, 1.72f, cz - 0.46f, cz + 0.46f)
                HidingSpotType.LAUNDRY_HAMPER ->
                    addScaledBounds(cx - 0.34f, cx + 0.34f, 0f, 0.78f, cz - 0.34f, cz + 0.34f)
            }
        }

        // Overhead chandeliers
        addScaledBounds(4.2f - 0.44f, 4.2f + 0.44f, 1.66f, 2.15f, 4.8f - 0.44f, 4.8f + 0.44f)
        addScaledBounds(9.8f - 0.44f, 9.8f + 0.44f, 1.66f, 2.15f, 5.2f - 0.44f, 5.2f + 0.44f)
    }

    fun updateDynamicBandits(bandits: List<BanditState>, floor: Int) {
        banditCapsules.clear()
        val ws = HOUSE_WORLD_SCALE
        for (b in bandits) {
            if (b.pos.floor != floor) continue
            val isDefeated = b.alertState == BanditAlertState.DEFEATED
            val r = if (isDefeated) 0.50f else if (b.identity == BanditIdentity.MARV) 0.46f else 0.42f
            val h = if (isDefeated) 0.44f else if (b.identity == BanditIdentity.MARV) 2.02f else 1.84f
            banditCapsules.add(DynamicCapsule(b.pos.x * ws, b.pos.y * ws, r, 0f, h))
        }
    }

    /**
     * Resolves an unobstructed, well-framed Over-the-Shoulder camera target in world meters.
     * - Sweeps laterally from Kevin's chest to the shoulder anchor (never poking into side walls).
     * - Sweeps 3D sphere backward along the arm; pulls in smoothly on walls, furniture, or bandits.
     * - Smoothly elevates above Kevin's shoulder when horizontal space runs out, capped below ceilings.
     * - Proportionally tapers lateral shoulder offset as arm pulls in so Kevin stays in frame on phones.
     */
    fun solveOtsTarget(
        level: LevelConfig,
        floor: Int,
        kx: Float,
        kz: Float,
        crouch: Float,
        rightX: Float,
        rightZ: Float,
        backDirX: Float,
        backDirZ: Float,
        desiredLat: Float,
        basePivotY: Float,
        sinPitch: Float,
        maxArmDist: Float,
    ): OtsTarget {
        ensureBuilt(level, floor)

        // 1. Resolve lateral shoulder offset directly from Kevin's chest
        val maxSafeLat = resolveSafeLateral(kx, kz, basePivotY, rightX, rightZ, desiredLat)
        val probeAnchorX = kx + rightX * maxSafeLat
        val probeAnchorZ = kz + rightZ * maxSafeLat

        // 2. Sweep backward from anchor at base OTS height
        val lowClearDist = sweepArm3D(
            originX = probeAnchorX,
            originZ = probeAnchorZ,
            baseY = basePivotY,
            dirX = backDirX,
            dirZ = backDirZ,
            sinPitch = sinPitch,
            maxDist = maxArmDist,
            radius = camRadius,
        )

        // 3. When horizontal room behind Kevin becomes tight (< 2.15m), smoothly elevate above his shoulder
        val tightStart = (maxArmDist * 0.68f).coerceAtLeast(1.85f)
        val tightFull = 0.72f
        val rawTight = ((tightStart - lowClearDist) / (tightStart - tightFull)).coerceIn(0f, 1f)
        val tightness = rawTight * rawTight * (3f - 2f * rawTight)

        val kevinTopY = 1.40f - crouch * 0.30f
        val desiredOverShoulderY = (kevinTopY + 0.95f).coerceAtMost(ceilingMaxEyeY)
        val desiredLift = (desiredOverShoulderY - basePivotY).coerceAtLeast(0.45f) * tightness

        // 4. Taper lateral shoulder offset proportionally with arm tightness so Kevin NEVER exits left edge of portrait screen
        val latFactor = (lowClearDist / maxArmDist).coerceIn(0.20f, 1.0f)
        val finalLat = maxSafeLat * latFactor
        val anchorX = kx + rightX * finalLat
        val anchorZ = kz + rightZ * finalLat

        // Re-check low clear dist from the tapered anchor if it moved significantly
        val actualLowClear = if (abs(finalLat - maxSafeLat) > 0.04f) {
            sweepArm3D(anchorX, anchorZ, basePivotY, backDirX, backDirZ, sinPitch, maxArmDist, camRadius)
        } else {
            lowClearDist
        }

        // 5. Verify overhead clearance from the safe low point BEFORE sweeping at elevated height
        var finalArmDist = actualLowClear
        var finalLiftY = 0f
        if (tightness > 0.01f) {
            val lowX = anchorX + backDirX * actualLowClear
            val lowZ = anchorZ + backDirZ * actualLowClear
            val targetElevatedY = (basePivotY + desiredLift).coerceAtMost(ceilingMaxEyeY)
            val safeElevatedY = findCeilingLimitAt(lowX, lowZ, basePivotY, targetElevatedY, camRadius)
            finalLiftY = (safeElevatedY - basePivotY).coerceAtLeast(0f)

            val elevatedBaseY = basePivotY + finalLiftY
            val elevatedSinPitch = sinPitch * (1f - tightness * 0.55f)
            var highClearDist = sweepArm3D(
                originX = anchorX,
                originZ = anchorZ,
                baseY = elevatedBaseY,
                dirX = backDirX,
                dirZ = backDirZ,
                sinPitch = elevatedSinPitch,
                maxDist = maxArmDist,
                radius = camRadius,
            )
            // Never let the elevated sweep leap behind a bandit or tall obstacle that would sit between Kevin and the lens
            if (highClearDist > actualLowClear + 0.05f) {
                val chestY = (1.08f - crouch * 0.24f).coerceIn(0.65f, 1.35f)
                val candX = anchorX + backDirX * highClearDist
                val candY = (elevatedBaseY + elevatedSinPitch * highClearDist).coerceIn(0.55f, ceilingMaxEyeY)
                val candZ = anchorZ + backDirZ * highClearDist
                val losSafe = sweepSegmentSafe(kx, chestY, kz, candX, candY, candZ, camRadius, checkBandits = true)
                val losProj = (losSafe.x - anchorX) * backDirX + (losSafe.z - anchorZ) * backDirZ
                highClearDist = min(highClearDist, losProj.coerceAtLeast(0.18f))
            }
            finalArmDist = if (highClearDist > actualLowClear) {
                actualLowClear + (highClearDist - actualLowClear) * tightness
            } else {
                highClearDist
            }
        }

        // 6. Hard Kevin body/backpack exclusion: if horizontally within Kevin's capsule + camRadius,
        //    lift cleanly above Kevin's head so the lens NEVER enters his armor or rucksack.
        val checkX = anchorX + backDirX * finalArmDist
        val checkZ = anchorZ + backDirZ * finalArmDist
        val horizToKevin = hypot((checkX - kx).toDouble(), (checkZ - kz).toDouble()).toFloat()
        val kevinHeadTopY = 1.50f - crouch * 0.30f
        val kevinBodyClearR = 0.44f + camRadius // 0.72m
        if (horizToKevin < kevinBodyClearR) {
            val minOverHeadY = (kevinHeadTopY + camRadius + 0.16f).coerceAtMost(ceilingMaxEyeY)
            val requiredLift = (minOverHeadY - basePivotY).coerceAtLeast(0f)
            if (requiredLift > finalLiftY) {
                val curY = basePivotY + finalLiftY
                val targetY = (basePivotY + requiredLift).coerceAtMost(ceilingMaxEyeY)
                val maxSafeY = findCeilingLimitAt(checkX, checkZ, curY, targetY, camRadius)
                finalLiftY = (maxSafeY - basePivotY).coerceAtLeast(finalLiftY)
                val recheckedDist = sweepArm3D(
                    originX = anchorX,
                    originZ = anchorZ,
                    baseY = basePivotY + finalLiftY,
                    dirX = backDirX,
                    dirZ = backDirZ,
                    sinPitch = sinPitch * (1f - tightness * 0.55f),
                    maxDist = finalArmDist,
                    radius = camRadius,
                )
                finalArmDist = min(finalArmDist, recheckedDist)
            }
        }

        return OtsTarget(
            anchorX = anchorX,
            anchorZ = anchorZ,
            armDist = finalArmDist.coerceAtLeast(0.18f),
            liftY = finalLiftY,
            lateralOffset = finalLat,
            tightness = tightness,
        )
    }

    /**
     * Hard post-smoothing safety guarantee: validates and clamps ANY candidate camera eye position
     * (including after smoothing or camera shake) AND verifies unobstructed 3D sightline directly
     * from Kevin's chest to the camera eye so no wall/furniture/character can EVER block Kevin.
     */
    fun clampEyeSafe(
        level: LevelConfig,
        floor: Int,
        anchorX: Float,
        anchorY: Float,
        anchorZ: Float,
        candidateX: Float,
        candidateY: Float,
        candidateZ: Float,
        kx: Float,
        kz: Float,
        crouch: Float,
        avoidKevin: Boolean,
    ): SafePoint {
        ensureBuilt(level, floor)
        val ws = HOUSE_WORLD_SCALE
        var x = candidateX
        var y = candidateY.coerceIn(0.55f, ceilingMaxEyeY)
        var z = candidateZ

        // 1. Direct Kevin-chest -> Eye line-of-sight guarantee!
        //    Since Kevin's chest is ALWAYS on walkable floor inside the room, sweeping from Kevin -> Eye
        //    guarantees ZERO walls, doorframes, furniture, or bandits can ever sit between camera and Kevin.
        val chestY = (1.08f - crouch * 0.24f).coerceIn(0.65f, 1.35f)
        val losPoint = sweepSegmentSafe(kx, chestY, kz, x, y, z, camRadius, checkBandits = true)
        x = losPoint.x
        y = losPoint.y
        z = losPoint.z

        // 2. Also validate anchor -> eye segment
        val anchorPoint = sweepSegmentSafe(anchorX, anchorY.coerceIn(0.60f, ceilingMaxEyeY), anchorZ, x, y, z, camRadius, checkBandits = true)
        x = anchorPoint.x
        y = anchorPoint.y
        z = anchorPoint.z

        // 3. Depenetrate from any dynamic bandit capsule
        for (b in banditCapsules) {
            if (y + camRadius < b.minY || y - camRadius > b.maxY) continue
            val dx = x - b.x
            val dz = z - b.z
            val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
            val minSep = b.radius + camRadius
            if (dist < minSep) {
                if (dist > 0.001f) {
                    val push = minSep - dist
                    val nx = x + (dx / dist) * push
                    val nz = z + (dz / dist) * push
                    if (!isSphereBlocked(nx, y, nz, camRadius, checkBandits = false)) {
                        x = nx
                        z = nz
                    } else {
                        x = kx + (x - kx) * 0.45f
                        z = kz + (z - kz) * 0.45f
                        y = (y + 0.48f).coerceAtMost(ceilingMaxEyeY)
                    }
                } else {
                    y = (y + 0.52f).coerceAtMost(ceilingMaxEyeY)
                }
            }
        }

        // 4. Iterative static AABB depenetration
        repeat(2) {
            for (box in staticBoxes) {
                val cx = x.coerceIn(box.minX, box.maxX)
                val cy = y.coerceIn(box.minY, box.maxY)
                val cz = z.coerceIn(box.minZ, box.maxZ)
                val dx = x - cx
                val dy = y - cy
                val dz = z - cz
                val distSq = dx * dx + dy * dy + dz * dz
                if (distSq < camRadius * camRadius) {
                    if (distSq > 1e-6f) {
                        val dist = sqrt(distSq.toDouble()).toFloat()
                        val push = (camRadius - dist) + 0.006f
                        x += (dx / dist) * push
                        y = (y + (dy / dist) * push).coerceIn(0.55f, ceilingMaxEyeY)
                        z += (dz / dist) * push
                    } else {
                        x = kx + (x - kx) * 0.35f
                        z = kz + (z - kz) * 0.35f
                    }
                }
            }
        }

        // 5. Hard Kevin 3D body/backpack exclusion capsule: camera must NEVER intersect Kevin's mesh
        if (avoidKevin) {
            val kevinTopY = 1.50f - crouch * 0.30f
            val kevinClearR = 0.44f + camRadius // 0.72m horizontal clearance
            val minOverHeadY = (kevinTopY + camRadius + 0.14f).coerceAtMost(ceilingMaxEyeY) // ~1.92m
            val dx = x - kx
            val dz = z - kz
            val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
            if (dist < kevinClearR && y < minOverHeadY) {
                // First try lifting cleanly above Kevin's head at current XZ
                val liftedY = findCeilingLimitAt(x, z, y, minOverHeadY + 0.08f, camRadius)
                if (liftedY >= minOverHeadY - 0.02f && !isSphereBlocked(x, liftedY, z, camRadius, checkBandits = true)) {
                    y = liftedY
                } else {
                    // Fallback: search a clean ring around Kevin (preferring direction closest to candidate)
                    val escapeR = kevinClearR + 0.08f
                    var bestX = x
                    var bestY = liftedY
                    var bestZ = z
                    var bestScore = Float.MAX_VALUE
                    val tryHeights = floatArrayOf(y.coerceIn(1.10f, ceilingMaxEyeY), minOverHeadY + 0.10f)
                    for (h in tryHeights) {
                        val ey = h.coerceIn(0.65f, ceilingMaxEyeY)
                        // Also test directly overhead if ey >= minOverHeadY
                        if (ey >= minOverHeadY && !isSphereBlocked(kx, ey, kz, camRadius, checkBandits = true)) {
                            val sc = hypot((kx - candidateX).toDouble(), (kz - candidateZ).toDouble()).toFloat() + 0.35f
                            if (sc < bestScore) {
                                bestScore = sc
                                bestX = kx; bestY = ey; bestZ = kz
                            }
                        }
                        for (k in 0 until 8) {
                            val ang = k * (kotlin.math.PI.toFloat() * 0.25f)
                            val px = kx + kotlin.math.cos(ang) * escapeR
                            val pz = kz + kotlin.math.sin(ang) * escapeR
                            if (!isSphereBlocked(px, ey, pz, camRadius, checkBandits = true)) {
                                val sc = hypot((px - candidateX).toDouble(), (pz - candidateZ).toDouble()).toFloat()
                                if (sc < bestScore) {
                                    bestScore = sc
                                    bestX = px; bestY = ey; bestZ = pz
                                }
                            }
                        }
                    }
                    x = bestX
                    y = bestY
                    z = bestZ
                }
            }
        }

        // 6. Final bandit separation check after Kevin escape
        for (b in banditCapsules) {
            if (y + camRadius < b.minY || y - camRadius > b.maxY) continue
            val dx = x - b.x
            val dz = z - b.z
            val dist = hypot(dx.toDouble(), dz.toDouble()).toFloat()
            val minSep = b.radius + camRadius
            if (dist < minSep) {
                val liftAboveBandit = (b.maxY + camRadius + 0.10f).coerceAtMost(ceilingMaxEyeY)
                if (!isSphereBlocked(x, liftAboveBandit, z, camRadius, checkBandits = false)) {
                    y = liftAboveBandit
                } else if (dist > 0.001f) {
                    val push = minSep - dist + 0.02f
                    val nx = x + (dx / dist) * push
                    val nz = z + (dz / dist) * push
                    if (!isSphereBlocked(nx, y, nz, camRadius, checkBandits = false)) {
                        x = nx
                        z = nz
                    }
                }
            }
        }

        // 7. Hard house interior bounds clamp (never exit into exterior void)
        val minBoundX = 1.24f * ws
        val maxBoundX = ((level.gridWidth - 1.24f) * ws).coerceAtLeast(minBoundX)
        val minBoundZ = 1.24f * ws
        val maxBoundZ = ((level.gridHeight - 1.24f) * ws).coerceAtLeast(minBoundZ)
        x = x.coerceIn(minBoundX, maxBoundX)
        z = z.coerceIn(minBoundZ, maxBoundZ)

        return SafePoint(x, y.coerceIn(0.55f, ceilingMaxEyeY), z)
    }

    /**
     * Clamps First-Person eye position (world meters) so Kevin cannot clip into walls, furniture,
     * or an attacking bandit's mesh.
     */
    fun clampFirstPersonEye(
        level: LevelConfig,
        floor: Int,
        kx: Float,
        kz: Float,
        eyeX: Float,
        eyeY: Float,
        eyeZ: Float,
    ): SafePoint {
        ensureBuilt(level, floor)
        val fppR = 0.20f
        val safeY = eyeY.coerceIn(0.58f, ceilingMaxEyeY)
        if (!isSphereBlocked(eyeX, safeY, eyeZ, fppR, checkBandits = true)) {
            return SafePoint(eyeX, safeY, eyeZ)
        }
        val midX = (kx + eyeX) * 0.5f
        val midZ = (kz + eyeZ) * 0.5f
        if (!isSphereBlocked(midX, safeY, midZ, fppR, checkBandits = true)) {
            return SafePoint(midX, safeY, midZ)
        }
        return SafePoint(kx, safeY, kz)
    }

    private fun sweepSegmentSafe(
        startX: Float,
        startY: Float,
        startZ: Float,
        endX: Float,
        endY: Float,
        endZ: Float,
        radius: Float,
        checkBandits: Boolean,
    ): SafePoint {
        val dx = endX - startX
        val dy = endY - startY
        val dz = endZ - startZ
        val len = sqrt((dx * dx + dy * dy + dz * dz).toDouble()).toFloat()
        if (len <= 0.04f) return SafePoint(endX, endY, endZ)
        val inv = 1f / len
        val ux = dx * inv
        val uy = dy * inv
        val uz = dz * inv
        val step = 0.07f
        var t = 0.14f
        while (t <= len) {
            val px = startX + ux * t
            val py = (startY + uy * t).coerceIn(0.55f, ceilingMaxEyeY)
            val pz = startZ + uz * t
            if (isSphereBlockedIgnoringStart(px, py, pz, radius, checkBandits, startX, startY, startZ)) {
                val safeT = (t - 0.10f).coerceAtLeast(0.05f)
                return SafePoint(
                    startX + ux * safeT,
                    (startY + uy * safeT).coerceIn(0.55f, ceilingMaxEyeY),
                    startZ + uz * safeT,
                )
            }
            t += step
        }
        return SafePoint(endX, endY, endZ)
    }

    private fun isSphereBlockedIgnoringStart(
        x: Float,
        y: Float,
        z: Float,
        radius: Float,
        checkBandits: Boolean,
        startX: Float,
        startY: Float,
        startZ: Float,
    ): Boolean {
        val rSq = radius * radius
        val ws = HOUSE_WORLD_SCALE
        if (x - radius < 1.0f * ws || x + radius > (cachedGridW - 1.0f) * ws ||
            z - radius < 1.0f * ws || z + radius > (cachedGridH - 1.0f) * ws
        ) {
            return true
        }
        for (i in 0 until staticBoxes.size) {
            val b = staticBoxes[i]
            // If Kevin's start chest point is already overlapping a prop edge (e.g. closet), skip only that prop on outward sweep
            if (startX in b.minX..b.maxX && startY in b.minY..b.maxY && startZ in b.minZ..b.maxZ) {
                continue
            }
            if (x + radius < b.minX || x - radius > b.maxX ||
                z + radius < b.minZ || z - radius > b.maxZ ||
                y + radius < b.minY || y - radius > b.maxY
            ) {
                continue
            }
            val cx = x.coerceIn(b.minX, b.maxX)
            val cy = y.coerceIn(b.minY, b.maxY)
            val cz = z.coerceIn(b.minZ, b.maxZ)
            val ddx = x - cx
            val ddy = y - cy
            val ddz = z - cz
            if (ddx * ddx + ddy * ddy + ddz * ddz < rSq) {
                return true
            }
        }
        if (checkBandits) {
            for (i in 0 until banditCapsules.size) {
                val c = banditCapsules[i]
                if (y + radius < c.minY || y - radius > c.maxY) continue
                val ddx = x - c.x
                val ddz = z - c.z
                val sumR = c.radius + radius
                if (ddx * ddx + ddz * ddz < sumR * sumR) {
                    return true
                }
            }
        }
        return false
    }

    private fun resolveSafeLateral(
        kx: Float,
        kz: Float,
        pivotY: Float,
        rightX: Float,
        rightZ: Float,
        desiredOffset: Float,
    ): Float {
        val sign = if (desiredOffset >= 0f) 1f else -1f
        val maxOff = abs(desiredOffset)
        var d = 0.06f
        while (d <= maxOff) {
            val px = kx + rightX * (d * sign)
            val pz = kz + rightZ * (d * sign)
            if (isSphereBlocked(px, pivotY, pz, camRadius, checkBandits = true)) {
                return ((d - 0.08f).coerceAtLeast(0f)) * sign
            }
            d += 0.05f
        }
        return desiredOffset
    }

    private fun sweepArm3D(
        originX: Float,
        originZ: Float,
        baseY: Float,
        dirX: Float,
        dirZ: Float,
        sinPitch: Float,
        maxDist: Float,
        radius: Float,
    ): Float {
        val step = 0.07f
        var d = 0.08f
        while (d <= maxDist) {
            val px = originX + dirX * d
            val py = (baseY + sinPitch * d).coerceIn(0.55f, ceilingMaxEyeY)
            val pz = originZ + dirZ * d
            if (isSphereBlocked(px, py, pz, radius, checkBandits = true)) {
                return (d - 0.09f).coerceAtLeast(0.10f)
            }
            d += step
        }
        return maxDist
    }

    private fun findCeilingLimitAt(
        x: Float,
        z: Float,
        fromY: Float,
        targetY: Float,
        radius: Float,
    ): Float {
        if (targetY <= fromY) return targetY
        var y = fromY
        val step = 0.08f
        while (y < targetY) {
            val nextY = min(y + step, targetY)
            if (isSphereBlocked(x, nextY, z, radius, checkBandits = false)) {
                return y
            }
            y = nextY
        }
        return targetY
    }

    private fun isSphereBlocked(
        x: Float,
        y: Float,
        z: Float,
        radius: Float,
        checkBandits: Boolean,
    ): Boolean {
        val rSq = radius * radius
        val ws = HOUSE_WORLD_SCALE
        if (x - radius < 1.0f * ws || x + radius > (cachedGridW - 1.0f) * ws ||
            z - radius < 1.0f * ws || z + radius > (cachedGridH - 1.0f) * ws
        ) {
            return true
        }
        for (i in 0 until staticBoxes.size) {
            val b = staticBoxes[i]
            if (x + radius < b.minX || x - radius > b.maxX ||
                z + radius < b.minZ || z - radius > b.maxZ ||
                y + radius < b.minY || y - radius > b.maxY
            ) {
                continue
            }
            val cx = x.coerceIn(b.minX, b.maxX)
            val cy = y.coerceIn(b.minY, b.maxY)
            val cz = z.coerceIn(b.minZ, b.maxZ)
            val dx = x - cx
            val dy = y - cy
            val dz = z - cz
            if (dx * dx + dy * dy + dz * dz < rSq) {
                return true
            }
        }
        if (checkBandits) {
            for (i in 0 until banditCapsules.size) {
                val c = banditCapsules[i]
                if (y + radius < c.minY || y - radius > c.maxY) continue
                val dx = x - c.x
                val dz = z - c.z
                val sumR = c.radius + radius
                if (dx * dx + dz * dz < sumR * sumR) {
                    return true
                }
            }
        }
        return false
    }
}
