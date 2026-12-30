package com.example

import com.example.game.engine.LevelRepository
import com.example.game.filament.FilamentCameraCollider
import com.example.game.filament.HOUSE_WORLD_SCALE
import com.example.game.model.BanditIdentity
import com.example.game.model.BanditState
import com.example.game.model.GridPos
import com.example.game.model.TileType
import com.example.game.model.WorldPos
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

class FilamentCameraColliderTest {

    @Test
    fun openRoomKeepsGenerousOverTheShoulderWithoutLift() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE
        // Center of open living room looking East (+X), wide open space behind Kevin (-X)
        val kx = 4.6f * ws
        val kz = 7.4f * ws
        val target = collider.solveOtsTarget(
            level = level,
            floor = 0,
            kx = kx,
            kz = kz,
            crouch = 0f,
            rightX = 0f,
            rightZ = 1f,
            backDirX = -1f,
            backDirZ = 0f,
            desiredLat = 0.24f,
            basePivotY = 1.24f,
            sinPitch = sin(Math.toRadians(13.0)).toFloat(),
            maxArmDist = 3.35f,
        )

        assertTrue("Expected generous arm distance in enlarged open room, got ${target.armDist}", target.armDist >= 2.60f)
        assertTrue("Expected zero upward lift in open room, got ${target.liftY}", target.liftY <= 0.01f)
    }

    @Test
    fun backingAgainstWallPullsCloserTapersShoulderAndLiftsWithoutClipping() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE

        // Find a walkable floor tile directly east of a WALL on floor 0
        var nearWallX = -1f
        var nearWallZ = -1f
        var wallTileX = -1
        outer@ for (y in 2 until level.gridHeight - 2) {
            for (x in 2 until level.gridWidth - 2) {
                val cur = level.tileAt(x, y, 0)
                val west = level.tileAt(x - 1, y, 0)
                if ((cur == TileType.FLOOR_WOOD || cur == TileType.FLOOR_RUG) && west == TileType.WALL) {
                    val hasSpot = level.hidingSpots.any { it.pos == GridPos(x, y, 0) }
                    if (!hasSpot) {
                        wallTileX = x - 1
                        nearWallX = (x + 0.30f) * ws // Standing close to the wall to the West
                        nearWallZ = (y + 0.50f) * ws
                        break@outer
                    }
                }
            }
        }
        assertTrue("Expected to find a walkable tile next to a wall", wallTileX >= 0)

        val basePivotY = 1.24f
        val desiredLat = 0.26f
        val target = collider.solveOtsTarget(
            level = level,
            floor = 0,
            kx = nearWallX,
            kz = nearWallZ,
            crouch = 0f,
            rightX = 0f,
            rightZ = 1f,
            backDirX = -1f, // Camera arm points directly into the West wall
            backDirZ = 0f,
            desiredLat = desiredLat,
            basePivotY = basePivotY,
            sinPitch = sin(Math.toRadians(13.0)).toFloat(),
            maxArmDist = 3.35f,
        )

        val eyeX = target.anchorX - target.armDist
        val eyeY = basePivotY + target.liftY
        val wallRightEdge = (wallTileX + 0.5f + 0.17f) * ws // Max exterior wall half-thickness scaled

        assertTrue(
            "Camera should pull in near wall (armDist=${target.armDist})",
            target.armDist < 1.35f,
        )
        assertTrue(
            "Lateral shoulder offset must taper as camera pulls in so Kevin stays framed (lat=${target.lateralOffset})",
            abs(target.lateralOffset) < desiredLat * 0.75f,
        )
        assertTrue(
            "Camera should smoothly elevate above Kevin's shoulder when backed against wall (liftY=${target.liftY})",
            target.liftY >= 0.45f,
        )
        assertTrue(
            "Camera eyeX ($eyeX) must remain cleanly clear of wall surface ($wallRightEdge)",
            eyeX >= wallRightEdge + 0.20f,
        )
        assertTrue(
            "Camera eyeY ($eyeY) must stay below ceiling beams (3.25m)",
            eyeY <= 3.25f,
        )
    }

    @Test
    fun hidingSpotFurnitureBehindKevinNeverClipsCamera() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE
        val closet = level.hidingSpots.first { it.pos.floor == 0 }
        // Place Kevin just east of the hiding spot so the camera arm aims directly into the closet
        val kx = (closet.pos.x + 1.45f) * ws
        val kz = (closet.pos.y + 0.50f) * ws
        val basePivotY = 1.24f
        val target = collider.solveOtsTarget(
            level = level,
            floor = 0,
            kx = kx,
            kz = kz,
            crouch = 0f,
            rightX = 0f,
            rightZ = 1f,
            backDirX = -1f,
            backDirZ = 0f,
            desiredLat = 0.0f,
            basePivotY = basePivotY,
            sinPitch = 0.12f,
            maxArmDist = 3.35f,
        )

        val eyeX = target.anchorX - target.armDist
        val eyeY = basePivotY + target.liftY
        val eyeZ = target.anchorZ
        val cx = (closet.pos.x + 0.5f) * ws
        val cz = (closet.pos.y + 0.5f) * ws
        // Closest point on scaled closet AABB (cx +/- 0.46*ws, y: 0..1.38*ws, cz +/- 0.42*ws)
        val clX = eyeX.coerceIn(cx - 0.46f * ws, cx + 0.46f * ws)
        val clY = eyeY.coerceIn(0f, 1.38f * ws)
        val clZ = eyeZ.coerceIn(cz - 0.42f * ws, cz + 0.42f * ws)
        val dist3D = sqrt(
            ((eyeX - clX) * (eyeX - clX) + (eyeY - clY) * (eyeY - clY) + (eyeZ - clZ) * (eyeZ - clZ)).toDouble(),
        ).toFloat()

        assertTrue(
            "Camera sphere must stay cleanly outside hiding-spot 3D AABB (dist3D=$dist3D, eye=($eyeX,$eyeY,$eyeZ))",
            dist3D >= 0.24f,
        )
    }

    @Test
    fun dynamicBanditBehindKevinIsAvoidedBySolverAndSafeClamp() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE
        val kxGrid = 4.6f
        val kzGrid = 7.4f
        val kx = kxGrid * ws
        val kz = kzGrid * ws
        val harryBehind = BanditState(
            id = "harry",
            identity = BanditIdentity.HARRY,
            pos = WorldPos(kxGrid - 0.70f, kzGrid, 0), // 1.47m behind Kevin in world meters
            facingAngleRad = 0f,
            hp = 100,
            maxHp = 100,
            patrolWaypoints = emptyList(),
        )
        collider.updateDynamicBandits(listOf(harryBehind), floor = 0)
        val harryWorldX = harryBehind.pos.x * ws
        val harryWorldZ = harryBehind.pos.y * ws

        val target = collider.solveOtsTarget(
            level = level,
            floor = 0,
            kx = kx,
            kz = kz,
            crouch = 0f,
            rightX = 0f,
            rightZ = 1f,
            backDirX = -1f,
            backDirZ = 0f,
            desiredLat = 0.0f,
            basePivotY = 1.24f,
            sinPitch = 0.10f,
            maxArmDist = 3.35f,
        )

        assertTrue(
            "Camera should pull in before hitting Harry standing 1.47m behind Kevin (armDist=${target.armDist})",
            target.armDist < 0.90f,
        )

        // Even if smoothing passed a bad candidate right inside Harry's torso, clampEyeSafe must keep lens outside
        val safe = collider.clampEyeSafe(
            level = level,
            floor = 0,
            anchorX = kx,
            anchorY = 1.24f,
            anchorZ = kz,
            candidateX = harryWorldX,
            candidateY = 1.15f,
            candidateZ = harryWorldZ,
            kx = kx,
            kz = kz,
            crouch = 0f,
            avoidKevin = true,
        )
        val distToHarry = hypot((safe.x - harryWorldX).toDouble(), (safe.z - harryWorldZ).toDouble()).toFloat()
        assertTrue(
            "clampEyeSafe must never leave the camera inside a bandit's body (dist=$distToHarry)",
            distToHarry >= 0.65f,
        )
    }

    @Test
    fun clampEyeSafeGuaranteesDirectLineOfSightAcrossInteriorWall() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE

        // Find an interior WALL with walkable floor on both West and East sides
        var wallX = -1
        var wallY = -1
        outer@ for (y in 2 until level.gridHeight - 2) {
            for (x in 3 until level.gridWidth - 3) {
                if (level.tileAt(x, y, 0) == TileType.WALL &&
                    level.isWalkable(GridPos(x + 1, y, 0)) &&
                    level.isWalkable(GridPos(x - 1, y, 0))
                ) {
                    wallX = x
                    wallY = y
                    break@outer
                }
            }
        }
        assertTrue("Expected an interior wall separating two walkable rooms", wallX >= 0)

        val kx = (wallX + 1.5f) * ws // Kevin on the East side of the wall
        val kz = (wallY + 0.5f) * ws
        val wallEastFace = (wallX + 0.5f + 0.12f) * ws
        val candidateOtherSideX = (wallX - 0.5f) * ws // Candidate eye placed across the wall!

        val safe = collider.clampEyeSafe(
            level = level,
            floor = 0,
            anchorX = kx,
            anchorY = 1.24f,
            anchorZ = kz,
            candidateX = candidateOtherSideX,
            candidateY = 1.45f,
            candidateZ = kz,
            kx = kx,
            kz = kz,
            crouch = 0f,
            avoidKevin = true,
        )

        assertTrue(
            "clampEyeSafe must pull camera back to Kevin's side of interior wall (safeX=${safe.x}, wallEastFace=$wallEastFace)",
            safe.x >= wallEastFace + 0.18f,
        )
    }

    @Test
    fun clampEyeSafeRejectsPointsInsideExteriorWallOrVoid() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE
        val kx = 3.5f * ws
        val kz = 7.5f * ws
        val safe = collider.clampEyeSafe(
            level = level,
            floor = 0,
            anchorX = kx,
            anchorY = 1.24f,
            anchorZ = kz,
            candidateX = 0.2f * ws, // Deep inside exterior wall / snow void
            candidateY = 1.40f,
            candidateZ = kz,
            kx = kx,
            kz = kz,
            crouch = 0f,
            avoidKevin = true,
        )

        assertTrue(
            "Safe eyeX (${safe.x}) must remain strictly inside scaled house interior bounds",
            safe.x >= 1.24f * ws,
        )
        assertTrue("Safe eyeY (${safe.y}) must remain below ceiling (3.25m)", safe.y <= 3.25f)
    }

    @Test
    fun stairsTileNeverTrapsCameraInsideKevin() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE

        // Find a STAIRS_DOWN tile on floor 1 (2F) where camera previously trapped inside Kevin's torso
        var stairX = -1
        var stairY = -1
        outer@ for (y in 1 until level.gridHeight - 1) {
            for (x in 1 until level.gridWidth - 1) {
                if (level.tileAt(x, y, 1) == TileType.STAIRS_DOWN) {
                    stairX = x
                    stairY = y
                    break@outer
                }
            }
        }
        assertTrue("Expected a STAIRS_DOWN tile on floor 1", stairX >= 0)

        val kx = (stairX + 0.5f) * ws
        val kz = (stairY + 0.5f) * ws
        val basePivotY = 1.24f

        val target = collider.solveOtsTarget(
            level = level,
            floor = 1,
            kx = kx,
            kz = kz,
            crouch = 0f,
            rightX = 1f,
            rightZ = 0f,
            backDirX = 0f,
            backDirZ = 1f,
            desiredLat = 0.24f,
            basePivotY = basePivotY,
            sinPitch = sin(Math.toRadians(13.0)).toFloat(),
            maxArmDist = 3.35f,
        )

        val safe = collider.clampEyeSafe(
            level = level,
            floor = 1,
            anchorX = target.anchorX,
            anchorY = basePivotY + target.liftY,
            anchorZ = target.anchorZ,
            candidateX = target.anchorX,
            candidateY = basePivotY + target.liftY,
            candidateZ = target.anchorZ + target.armDist,
            kx = kx,
            kz = kz,
            crouch = 0f,
            avoidKevin = true,
        )

        val horizDist = hypot((safe.x - kx).toDouble(), (safe.z - kz).toDouble()).toFloat()
        assertTrue(
            "Camera on stairs must never trap inside Kevin's head/torso (horizDist=$horizDist, eyeY=${safe.y})",
            horizDist >= 0.70f || safe.y >= 1.88f,
        )
    }

    @Test
    fun clampEyeSafeNeverEntersKevinsBodyCapsule() {
        val level = LevelRepository.getLevel(1)
        val collider = FilamentCameraCollider()
        val ws = HOUSE_WORLD_SCALE
        val kx = 4.6f * ws
        val kz = 7.4f * ws

        // Pass a worst-case candidate directly inside Kevin's torso/backpack
        val safe = collider.clampEyeSafe(
            level = level,
            floor = 0,
            anchorX = kx,
            anchorY = 1.24f,
            anchorZ = kz,
            candidateX = kx + 0.05f,
            candidateY = 1.15f,
            candidateZ = kz + 0.05f,
            kx = kx,
            kz = kz,
            crouch = 0f,
            avoidKevin = true,
        )

        val horizDist = hypot((safe.x - kx).toDouble(), (safe.z - kz).toDouble()).toFloat()
        assertTrue(
            "clampEyeSafe must strictly exclude Kevin's 3D capsule (horizDist=$horizDist, eyeY=${safe.y})",
            horizDist >= 0.70f || safe.y >= 1.88f,
        )
    }
}

