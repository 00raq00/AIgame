package com.example.game.filament

import com.example.game.model.CameraMode
import com.example.game.model.GameUiState
import com.example.game.model.HidingSpot
import com.example.game.model.HidingSpotType
import com.example.game.model.LevelConfig
import com.example.game.model.LevelTheme
import com.example.game.model.TileType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Retained Google Filament Architectural House & Hiding-Spot Builder.
 * - Rebuilds the static 3D house geometry on the GPU ONLY when (levelId, floor, ultraMode, isOverview) changes.
 * - Implements smooth, C1-continuous sightline-only 3D wall cutaway in Third-Person mode by updating
 *   Filament's C++ TransformManager matrices and scene attachments ONLY for walls whose cutaway delta
 *   exceeds 0.004 — delivering locked 60 FPS with zero per-frame entity allocations.
 */
class FilamentHouseBuilder(
    private val pool: FilamentRenderPool,
    private val furniture: FilamentFurniture,
) {

    private val decor = FilamentDecorBuilder(pool)
    private fun newHouseGroup() = pool.createGroup(HOUSE_WORLD_SCALE)
    private val staticGroup = newHouseGroup()
    private val chandelierGroup = newHouseGroup()
    private val clutterGroup = newHouseGroup()
    private val cutawayItems = ArrayList<CutawayElement>()
    private val hidingRigs = ArrayList<HidingSpotRig>()
    private val flameEntities = ArrayList<FlameEntity>()
    private var staticArchBatch: FilamentStaticMeshBatcher.BuiltBatch? = null
    private var ceilingBatch: FilamentStaticMeshBatcher.BuiltBatch? = null

    private var builtKey: BuildKey? = null

    private data class BuildKey(
        val levelId: Int,
        val floor: Int,
        val ultraMode: Boolean,
        val isOverview: Boolean,
    )

    private data class FlameEntity(
        val entity: Int,
        val x: Float,
        val z: Float,
        val sx: Float,
        val baseSy: Float,
        val sz: Float,
        val freq: Float,
        val amp: Float,
        val phase: Float,
    )

    private data class ScalablePart(
        val entity: Int,
        val x: Float,
        val z: Float,
        val sx: Float,
        val baseH: Float,
        val sz: Float,
        val isCap: Boolean = false,
        val capYOffset: Float = 0.020f,
        val fixedSy: Float = 0.044f,
        val cornerDelta: Float = 0f,
    )

    private class CutawayElement(
        val cx: Float,
        val cz: Float,
        val baseWallH: Float,
        val scalableParts: List<ScalablePart> = emptyList(),
        val floorFurnGroup: FilamentRenderPool.EntityGroup? = null,
        val highDecorGroup: FilamentRenderPool.EntityGroup? = null,
        val propGroup: FilamentRenderPool.EntityGroup? = null,
        val propHideCutThreshold: Float = 0.45f,
    ) {
        var lastCut: Float = -1f
    }

    private class HidingSpotRig(
        val spot: HidingSpot,
        val group: FilamentRenderPool.EntityGroup,
        val highlightEntity: Int,
        val closetLeftDoor: Int = 0,
        val closetRightDoor: Int = 0,
        val closetInteriorGroup: FilamentRenderPool.EntityGroup? = null,
        val hamperLid: Int = 0,
        val hamperInside: Int = 0,
        val treeStar: Int = 0,
    ) {
        var lastOccupied: Boolean = false
        var lastHighlightVisible: Boolean = false
    }

    private data class ThemePalette(
        val extWall: Triple<Float, Float, Float>,
        val intWall1F: Triple<Float, Float, Float>,
        val intWall2F: Triple<Float, Float, Float>,
        val woodFloor: Triple<Float, Float, Float>,
        val rugColor: Triple<Float, Float, Float>,
        val tileFloor: Triple<Float, Float, Float>,
        val stairRunner: Triple<Float, Float, Float>,
        val curtainColor: Triple<Float, Float, Float>,
    )

    private fun paletteFor(theme: LevelTheme): ThemePalette = when (theme) {
        LevelTheme.MCCALLISTER_MANSION -> ThemePalette(
            extWall = Triple(0.30f, 0.21f, 0.19f),
            intWall1F = Triple(0.27f, 0.23f, 0.21f),
            intWall2F = Triple(0.23f, 0.26f, 0.28f),
            woodFloor = Triple(0.28f, 0.23f, 0.18f),
            rugColor = Triple(0.26f, 0.16f, 0.15f),
            tileFloor = Triple(0.38f, 0.40f, 0.39f),
            stairRunner = Triple(0.27f, 0.16f, 0.15f),
            curtainColor = Triple(0.24f, 0.16f, 0.16f),
        )
        LevelTheme.BASEMENT_WORKSHOP -> ThemePalette(
            extWall = Triple(0.22f, 0.25f, 0.25f),
            intWall1F = Triple(0.23f, 0.26f, 0.26f),
            intWall2F = Triple(0.27f, 0.27f, 0.25f),
            woodFloor = Triple(0.24f, 0.23f, 0.20f),
            rugColor = Triple(0.18f, 0.24f, 0.24f),
            tileFloor = Triple(0.34f, 0.36f, 0.36f),
            stairRunner = Triple(0.25f, 0.21f, 0.17f),
            curtainColor = Triple(0.19f, 0.23f, 0.24f),
        )
        LevelTheme.ATTIC_AND_WING -> ThemePalette(
            extWall = Triple(0.29f, 0.22f, 0.19f),
            intWall1F = Triple(0.21f, 0.26f, 0.23f),
            intWall2F = Triple(0.29f, 0.25f, 0.21f),
            woodFloor = Triple(0.28f, 0.24f, 0.19f),
            rugColor = Triple(0.18f, 0.24f, 0.20f),
            tileFloor = Triple(0.38f, 0.40f, 0.38f),
            stairRunner = Triple(0.19f, 0.25f, 0.20f),
            curtainColor = Triple(0.18f, 0.24f, 0.20f),
        )
        LevelTheme.PLAZA_HOTEL_SUITE -> ThemePalette(
            extWall = Triple(0.34f, 0.34f, 0.32f),
            intWall1F = Triple(0.32f, 0.30f, 0.26f),
            intWall2F = Triple(0.26f, 0.20f, 0.20f),
            woodFloor = Triple(0.30f, 0.25f, 0.20f),
            rugColor = Triple(0.18f, 0.22f, 0.26f),
            tileFloor = Triple(0.40f, 0.41f, 0.39f),
            stairRunner = Triple(0.28f, 0.17f, 0.18f),
            curtainColor = Triple(0.18f, 0.22f, 0.26f),
        )
        LevelTheme.DUNCANS_TOY_CHEST -> ThemePalette(
            extWall = Triple(0.21f, 0.26f, 0.22f),
            intWall1F = Triple(0.29f, 0.20f, 0.20f),
            intWall2F = Triple(0.21f, 0.26f, 0.24f),
            woodFloor = Triple(0.29f, 0.25f, 0.19f),
            rugColor = Triple(0.27f, 0.17f, 0.17f),
            tileFloor = Triple(0.38f, 0.39f, 0.37f),
            stairRunner = Triple(0.32f, 0.27f, 0.18f),
            curtainColor = Triple(0.27f, 0.17f, 0.17f),
        )
        LevelTheme.NEW_YORK_BROWNSTONE -> ThemePalette(
            extWall = Triple(0.28f, 0.22f, 0.19f),
            intWall1F = Triple(0.27f, 0.26f, 0.23f),
            intWall2F = Triple(0.25f, 0.24f, 0.21f),
            woodFloor = Triple(0.26f, 0.22f, 0.18f),
            rugColor = Triple(0.26f, 0.21f, 0.18f),
            tileFloor = Triple(0.36f, 0.37f, 0.36f),
            stairRunner = Triple(0.26f, 0.20f, 0.17f),
            curtainColor = Triple(0.24f, 0.20f, 0.17f),
        )
    }

    private fun isWallConnected(tile: TileType): Boolean = when (tile) {
        TileType.WALL, TileType.WINDOW, TileType.DOOR_FRONT, TileType.DOOR_BACK, TileType.DOOR_INTERIOR -> true
        else -> false
    }

    private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun wallCutawayFactor(
        cx: Float,
        cz: Float,
        kevinX: Float,
        kevinZ: Float,
        eyeX: Float,
        eyeZ: Float,
        cameraMode: CameraMode,
    ): Float {
        if (cameraMode != CameraMode.THIRD_PERSON) return 0f

        val vx = eyeX - kevinX
        val vz = eyeZ - kevinZ
        val distKE = hypot(vx.toDouble(), vz.toDouble()).toFloat()
        // Never cutaway when camera is already pulled in close (prevents dropping walls behind camera into void)
        if (distKE < 1.25f) return 0f
        val ux = vx / distKE
        val uz = vz / distKE

        val dx = cx - kevinX
        val dz = cz - kevinZ
        val along = dx * ux + dz * uz
        // Strictly only walls positioned BETWEEN Kevin and the camera — NEVER walls behind the camera!
        if (along <= 0.55f || along >= distKE - 0.35f) return 0f

        val perp = abs(dx * uz - dz * ux)
        val alongMask = smoothstep(0.55f, 1.15f, along) *
            (1f - smoothstep(distKE - 0.75f, distKE - 0.35f, along))

        val t = (along / distKE).coerceIn(0f, 1f)
        val innerHalfW = 0.48f + t * 0.24f
        val outerHalfW = 0.96f + t * 0.38f
        val perpMask = 1f - smoothstep(innerHalfW, outerHalfW, perp)
        return (alongMask * perpMask).coerceIn(0f, 1f)
    }

    fun update(
        state: GameUiState,
        effectiveMode: CameraMode,
        eyeX: Float,
        eyeZ: Float,
        ultraMode: Boolean,
        timeSec: Float,
    ) {
        val level = state.level
        val floor = state.viewedFloor
        val isOverview = (effectiveMode == CameraMode.OVERVIEW)
        val key = BuildKey(level.id, floor, ultraMode, isOverview)

        if (builtKey != key) {
            rebuildHouse(level, floor, ultraMode, isOverview)
            builtKey = key
        }

        // Chandeliers and batched coffered ceiling + oak rafters visible in OTS & First-Person POV
        chandelierGroup.setVisible(ultraMode && effectiveMode != CameraMode.OVERVIEW)
        ceilingBatch?.setVisible(effectiveMode != CameraMode.OVERVIEW)

        // Smooth sightline cutaway update via Filament TransformManager (evaluated in world meters)
        val ws = HOUSE_WORLD_SCALE
        val kx = state.kevin.pos.x * ws
        val kz = state.kevin.pos.y * ws
        for (item in cutawayItems) {
            val cut = wallCutawayFactor(item.cx * ws, item.cz * ws, kx, kz, eyeX, eyeZ, effectiveMode)
            if (abs(cut - item.lastCut) > 0.004f) {
                item.lastCut = cut
                val wallH = item.baseWallH * (1f - cut) + 0.16f * cut
                for (p in item.scalableParts) {
                    val h = (wallH - p.cornerDelta).coerceAtLeast(0.12f)
                    if (p.isCap) {
                        pool.updateTransformScaled(p.entity, ws, p.x, h + p.capYOffset, p.z, p.sx, p.fixedSy, p.sz)
                    } else {
                        val slideCenterY = h - p.baseH * 0.5f
                        pool.updateTransformScaled(p.entity, ws, p.x, slideCenterY, p.z, p.sx, p.baseH, p.sz)
                    }
                }
                item.floorFurnGroup?.setVisible(wallH > 1.05f)
                item.highDecorGroup?.setVisible(wallH > 1.32f)
                item.propGroup?.setVisible(cut < item.propHideCutThreshold)
            }
        }

        // Animate fireplace flames smoothly via TransformManager
        for (f in flameEntities) {
            val h = f.baseSy + sin(timeSec * f.freq + f.phase) * f.amp
            pool.updateTransformScaled(f.entity, ws, f.x, 0.14f, f.z, f.sx, h, f.sz)
        }

        // Animate hiding spots (closet doors, hamper lid, Christmas tree star, highlight ring)
        for (rig in hidingRigs) {
            val spot = rig.spot
            val cx = spot.pos.x + 0.5f
            val cz = spot.pos.y + 0.5f
            val isNearby = state.nearbyHidingSpot?.id == spot.id && state.kevin.pos.floor == floor
            val isOccupied = state.kevin.hidingSpotId == spot.id

            val showHi = isNearby || isOccupied
            if (showHi != rig.lastHighlightVisible) {
                rig.lastHighlightVisible = showHi
                if (showHi) pool.scene.addEntity(rig.highlightEntity) else pool.scene.removeEntity(rig.highlightEntity)
            }
            if (showHi) {
                val s = 0.94f + sin(timeSec * 5f) * 0.03f
                pool.updateTransformScaled(rig.highlightEntity, ws, cx, 0.025f, cz, s, 0.035f, s)
            }

            if (rig.treeStar != 0) {
                pool.updateTransformScaled(rig.treeStar, ws, cx, 1.62f, cz, 0.16f, 0.16f, 0.06f, rotYDeg = timeSec * 40f, rotZDeg = 45f)
            }

            if (isOccupied != rig.lastOccupied) {
                rig.lastOccupied = isOccupied
                when (spot.type) {
                    HidingSpotType.CLOSET -> {
                        val doorAngle = if (isOccupied) 58f else 0f
                        val leftOffX = if (isOccupied) -0.36f else -0.19f
                        val rightOffX = if (isOccupied) 0.36f else 0.19f
                        val doorOffZ = if (isOccupied) 0.44f else 0.33f
                        pool.updateTransformScaled(rig.closetLeftDoor, ws, cx + leftOffX, 0.62f, cz + doorOffZ, 0.36f, 1.08f, 0.055f, rotYDeg = -doorAngle)
                        pool.updateTransformScaled(rig.closetRightDoor, ws, cx + rightOffX, 0.62f, cz + doorOffZ, 0.36f, 1.08f, 0.055f, rotYDeg = doorAngle)
                        rig.closetInteriorGroup?.setVisible(isOccupied)
                    }
                    HidingSpotType.LAUNDRY_HAMPER -> {
                        val lidTilt = if (isOccupied) 34f else 0f
                        pool.updateTransformScaled(rig.hamperLid, ws, cx, 0.66f, cz, 0.62f, 0.08f, 0.62f, rotZDeg = lidTilt)
                        if (isOccupied) pool.scene.addEntity(rig.hamperInside) else pool.scene.removeEntity(rig.hamperInside)
                    }
                    else -> Unit
                }
            }
        }
    }

    private fun clearAll() {
        staticArchBatch?.destroy()
        staticArchBatch = null
        ceilingBatch?.destroy()
        ceilingBatch = null
        staticGroup.clear()
        chandelierGroup.clear()
        furniture.hideAll()
        com.example.game.model.FurnitureObstacles.clear()
        clutterGroup.clear()
        for (c in cutawayItems) {
            c.floorFurnGroup?.clear()
            c.highDecorGroup?.clear()
            c.propGroup?.clear()
        }
        cutawayItems.clear()
        for (r in hidingRigs) {
            r.group.clear()
            r.closetInteriorGroup?.clear()
        }
        hidingRigs.clear()
        flameEntities.clear()
    }

    private fun rebuildHouse(level: LevelConfig, floor: Int, ultraMode: Boolean, isOverview: Boolean) {
        clearAll()
        val pal = paletteFor(level.theme)
        val archBatcher = FilamentStaticMeshBatcher(pool.engine, pool.scene, worldScale = HOUSE_WORLD_SCALE)
        val ceilBatcher = FilamentStaticMeshBatcher(pool.engine, pool.scene, worldScale = HOUSE_WORLD_SCALE)

        val woodFloorMat = pool.materials.getPbrMaterial(
            pal.woodFloor.first, pal.woodFloor.second, pal.woodFloor.third,
            kind = PbrSurfaceKind.WOOD_PARQUET, uvScale = 1.0f,
        )
        val kitchenFloorMat = pool.materials.getPbrMaterial(
            pal.tileFloor.first, pal.tileFloor.second, pal.tileFloor.third,
            kind = PbrSurfaceKind.KITCHEN_TILE, uvScale = 1.0f,
        )
        val rugMat = pool.materials.getPbrMaterial(
            pal.rugColor.first, pal.rugColor.second, pal.rugColor.third,
            kind = PbrSurfaceKind.PERSIAN_RUG, uvScale = 1.0f,
        )
        val baseboardMat = pool.materials.getPbrMaterial(
            0.14f, 0.09f, 0.06f,
            kind = PbrSurfaceKind.MAHOGANY, uvScale = 1.0f,
        )
        val foundationMat = pool.materials.getPbrMaterial(
            0.24f, 0.26f, 0.29f,
            kind = PbrSurfaceKind.CONCRETE, uvScale = 1.0f,
        )
        val snowMat = pool.materials.getPbrMaterial(
            0.54f, 0.62f, 0.72f,
            kind = PbrSurfaceKind.SNOW, emissive = 0.0f, shininess = 8f, uvScale = 1.0f,
        )

        // 1. Batched Moonlit Winter Snow Ground Yard + Stone Foundation Plinth (compact bounds for sharp shadow maps)
        archBatcher.addGroundQuad(
            material = snowMat,
            cx = level.gridWidth / 2f,
            y = -0.055f,
            cz = level.gridHeight / 2f,
            width = level.gridWidth + 14f,
            depth = level.gridHeight + 14f,
            uvPerMeter = 0.36f,
            receiveShadows = true,
        )
        archBatcher.addBox(
            material = foundationMat,
            cx = level.gridWidth / 2f,
            cy = -0.15f,
            cz = level.gridHeight / 2f,
            sx = level.gridWidth - 1.6f,
            sy = 0.24f,
            sz = level.gridHeight - 1.6f,
            castShadows = false,
            receiveShadows = true,
            uvPerMeter = 0.55f,
        )

        // 2. Architectural tiles on active floor (floors, rugs & baseboards batched with true world-space UVs)
        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                val tile = level.tileAt(x, y, floor)
                val cx = x + 0.5f
                val cz = y + 0.5f
                val isSouthCutaway = (isOverview && y == level.gridHeight - 2)
                val isExterior = x == 1 || x == level.gridWidth - 2 || y == 1 || y == level.gridHeight - 2

                when (tile) {
                    TileType.EXTERIOR_SNOW -> Unit
                    TileType.FLOOR_WOOD, TileType.DOOR_INTERIOR -> {
                        if (tile == TileType.FLOOR_WOOD) decor.spawnClutter(clutterGroup, cx, cz, x * 31 + y * 17 + floor * 7)
                        archBatcher.addBox(woodFloorMat, cx, -0.04f, cz, 1.004f, 0.08f, 1.004f, castShadows = false, uvPerMeter = 0.62f, topOnly = true)
                        if (tile == TileType.DOOR_INTERIOR) {
                            spawnInteriorDoorway(level, x, y, floor, cx, cz, ultraMode)
                        }
                    }
                    TileType.FLOOR_RUG -> {
                        archBatcher.addBox(woodFloorMat, cx, -0.04f, cz, 1.004f, 0.08f, 1.004f, castShadows = false, uvPerMeter = 0.62f, topOnly = true)
                        archBatcher.addBox(rugMat, cx, 0.010f, cz, 0.96f, 0.020f, 0.96f, castShadows = false, uvPerMeter = 0.85f)
                    }
                    TileType.FLOOR_KITCHEN -> {
                        archBatcher.addBox(kitchenFloorMat, cx, -0.04f, cz, 1.004f, 0.08f, 1.004f, castShadows = false, uvPerMeter = 0.82f, topOnly = true)
                    }
                    TileType.WALL -> {
                        val underKitchen = (level.tileAt(x - 1, y, floor) == TileType.FLOOR_KITCHEN ||
                            level.tileAt(x + 1, y, floor) == TileType.FLOOR_KITCHEN ||
                            level.tileAt(x, y + 1, floor) == TileType.FLOOR_KITCHEN)
                        val underMat = if (underKitchen && !isExterior) kitchenFloorMat else woodFloorMat
                        val underUv = if (underKitchen && !isExterior) 0.82f else 0.62f
                        archBatcher.addBox(underMat, cx, -0.04f, cz, 1.004f, 0.08f, 1.004f, castShadows = false, uvPerMeter = underUv, topOnly = true)
                        spawnArchitecturalWall(level, x, y, floor, cx, cz, isExterior, isSouthCutaway, pal, ultraMode, archBatcher, baseboardMat)
                    }
                    TileType.WINDOW -> {
                        archBatcher.addBox(woodFloorMat, cx, -0.04f, cz, 1.004f, 0.08f, 1.004f, castShadows = false, uvPerMeter = 0.62f, topOnly = true)
                        spawnArchitecturalWindow(level, x, y, floor, cx, cz, isSouthCutaway, pal, ultraMode)
                    }
                    TileType.DOOR_FRONT, TileType.DOOR_BACK -> {
                        archBatcher.addBox(woodFloorMat, cx, -0.04f, cz, 1.004f, 0.08f, 1.004f, castShadows = false, uvPerMeter = 0.62f, topOnly = true)
                        spawnExteriorEntryDoor(cx, cz, tile == TileType.DOOR_FRONT, isSouthCutaway, ultraMode)
                    }
                    TileType.STAIRS_UP, TileType.STAIRS_DOWN -> {
                        decor.spawnStaircase(staticGroup, cx, cz, isUp = tile == TileType.STAIRS_UP, runner = pal.stairRunner)
                    }
                    TileType.FURNITURE_BLOCK -> {
                        archBatcher.addBox(woodFloorMat, cx, -0.04f, cz, 1.004f, 0.08f, 1.004f, castShadows = false, uvPerMeter = 0.62f, topOnly = true)
                        when {
                            level.theme == LevelTheme.DUNCANS_TOY_CHEST -> decor.spawnToyDisplayIsland(staticGroup, cx, cz)
                            level.theme == LevelTheme.BASEMENT_WORKSHOP || level.theme == LevelTheme.NEW_YORK_BROWNSTONE -> decor.spawnWorkbench(staticGroup, cx, cz)
                            floor == 0 && x >= 9 -> decor.spawnKitchenIsland(staticGroup, cx, cz)
                            else -> decor.spawnDiningTable(staticGroup, cx, cz)
                        }
                    }
                }
            }
        }

        // 3. Fireplace / Demon Furnace on ground floor
        if (floor == 0) {
            level.fireplacePos?.let { (fx, fz) ->
                val fpGroup = newHouseGroup()
                if (level.theme == LevelTheme.BASEMENT_WORKSHOP) {
                    decor.spawnDemonFurnace(fpGroup, fx, fz)
                } else {
                    val flames = decor.spawnFireplace(fpGroup, fx, fz, ultraMode)
                    if (flames.size == 3) {
                        flameEntities.add(FlameEntity(flames[0], fx + 0.20f, fz, 0.26f, 0.36f, 0.28f, 16f, 0.08f, 0f))
                        flameEntities.add(FlameEntity(flames[1], fx + 0.22f, fz - 0.10f, 0.18f, 0.28f, 0.18f, 21f, 0.06f, 1.57f))
                        flameEntities.add(FlameEntity(flames[2], fx + 0.22f, fz + 0.11f, 0.15f, 0.22f, 0.16f, 27f, 0.05f, 1.2f))
                    }
                }
                cutawayItems.add(CutawayElement(fx, fz, 1.64f, propGroup = fpGroup, propHideCutThreshold = 0.45f))
            }
        }

        // 4. Chandeliers & batched Coffered Ceiling + Structural Beams (shown in OTS & First-Person POV)
        if (ultraMode) {
            decor.spawnChandelier(chandelierGroup, 4.2f, 2.02f, 4.8f)
            decor.spawnChandelier(chandelierGroup, 9.8f, 2.02f, 5.2f)
            chandelierGroup.setVisible(false)
        }
        buildCofferedCeilingBatch(level, ceilBatcher)

        // 5. Exterior Winter Yard (stepping stones batched into archBatcher)
        spawnExteriorWinterYard(level, floor, ultraMode, archBatcher)

        // Compile static GPU batches (collapses ~400+ architectural entities into ~10-14 batched draw calls!)
        staticArchBatch = archBatcher.build(visible = true)
        ceilingBatch = ceilBatcher.build(visible = false)

        // 6. Hiding Spots on active floor
        for (spot in level.hidingSpots.filter { it.pos.floor == floor }) {
            spawnHidingSpot(spot)
        }
    }

    private fun spawnArchitecturalWall(
        level: LevelConfig,
        x: Int,
        y: Int,
        floor: Int,
        cx: Float,
        cz: Float,
        isExterior: Boolean,
        isSouthCutaway: Boolean,
        pal: ThemePalette,
        ultraMode: Boolean,
        archBatcher: FilamentStaticMeshBatcher,
        baseboardMat: com.google.android.filament.MaterialInstance,
    ) {
        val baseWallH = if (isSouthCutaway) 0.40f else if (isExterior) 1.76f else 1.58f
        val thick = if (isExterior) 0.34f else 0.24f
        val matKind = when {
            level.theme == LevelTheme.BASEMENT_WORKSHOP -> PbrSurfaceKind.CONCRETE
            isExterior -> PbrSurfaceKind.BRICK_WALL
            else -> PbrSurfaceKind.WAINSCOT_WALL
        }
        val wc = if (isExterior) pal.extWall else if (floor == 0) pal.intWall1F else pal.intWall2F

        val hasN = y > 0 && isWallConnected(level.tileAt(x, y - 1, floor))
        val hasS = y < level.gridHeight - 1 && isWallConnected(level.tileAt(x, y + 1, floor))
        val hasW = x > 0 && isWallConnected(level.tileAt(x - 1, y, floor))
        val hasE = x < level.gridWidth - 1 && isWallConnected(level.tileAt(x + 1, y, floor))

        val scalable = ArrayList<ScalablePart>()

        if (!hasN && !hasS && !hasE && !hasW) {
            pool.spawnBox(staticGroup, cx, 0.08f, cz, 0.44f, 0.16f, 0.44f, 0.22f, 0.23f, 0.25f, beveled = true)
            val shaft = pool.spawnCylinder(staticGroup, cx, baseWallH * 0.5f, cz, 0.30f, baseWallH, 0.30f, 0.28f, 0.29f, 0.31f, shininess = 32f)
            val cap = pool.spawnBox(staticGroup, cx, baseWallH - 0.05f, cz, 0.46f, 0.10f, 0.46f, 0.18f, 0.20f, 0.22f, beveled = true)
            scalable.add(ScalablePart(shaft, cx, cz, 0.30f, baseWallH, 0.30f))
            scalable.add(ScalablePart(cap, cx, cz, 0.46f, baseWallH, 0.46f, isCap = true, capYOffset = -0.05f, fixedSy = 0.10f))
            cutawayItems.add(CutawayElement(cx, cz, baseWallH, scalable))
            return
        }

        val minX = if (hasW) -0.502f else -thick * 0.5f
        val maxX = if (hasE) 0.502f else thick * 0.5f
        val minZ = if (hasN) -0.502f else -thick * 0.5f
        val maxZ = if (hasS) 0.502f else thick * 0.5f
        val spanX = maxX - minX
        val centerX = cx + (minX + maxX) * 0.5f
        val spanZ = maxZ - minZ
        val centerZ = cz + (minZ + maxZ) * 0.5f
        val isCorner = (hasN || hasS) && (hasE || hasW)
        val capCol = if (isExterior) Triple(0.08f, 0.11f, 0.13f) else Triple(0.07f, 0.10f, 0.12f)
        val wallUvScale = if (isExterior) 1.35f else 1.15f

        if (hasE || hasW) {
            val wallE = pool.spawnBox(staticGroup, centerX, baseWallH * 0.5f, cz, spanX, baseWallH, thick, wc.first, wc.second, wc.third, kind = matKind, uvScale = wallUvScale)
            val capE = pool.spawnBox(staticGroup, centerX, baseWallH + 0.020f, cz, spanX + 0.008f, 0.044f, thick + 0.040f, capCol.first, capCol.second, capCol.third, beveled = true, castShadows = false)
            scalable.add(ScalablePart(wallE, centerX, cz, spanX, baseWallH, thick))
            scalable.add(ScalablePart(capE, centerX, cz, spanX + 0.008f, baseWallH, thick + 0.040f, isCap = true, capYOffset = 0.020f, fixedSy = 0.044f))
            // Batched dark oak baseboards (listwy przypodłogowe) with world-space UVs
            archBatcher.addBox(baseboardMat, centerX, 0.050f, cz, spanX + 0.008f, 0.10f, thick + 0.042f, castShadows = false, uvPerMeter = 1.0f)
        }
        if (hasN || hasS) {
            val delta = if (isCorner) 0.003f else 0f
            val nsH = (baseWallH - delta).coerceAtLeast(0.12f)
            val nsThick = if (isCorner) thick - 0.004f else thick
            val wallN = pool.spawnBox(staticGroup, cx, nsH * 0.5f, centerZ, nsThick, nsH, spanZ, wc.first, wc.second, wc.third, kind = matKind, uvScale = wallUvScale)
            val capN = pool.spawnBox(staticGroup, cx, nsH + 0.019f, centerZ, nsThick + 0.040f, 0.042f, spanZ + 0.008f, capCol.first, capCol.second, capCol.third, beveled = true, castShadows = false)
            scalable.add(ScalablePart(wallN, cx, centerZ, nsThick, baseWallH, spanZ, cornerDelta = delta))
            scalable.add(ScalablePart(capN, cx, centerZ, nsThick + 0.040f, baseWallH, spanZ + 0.008f, isCap = true, capYOffset = 0.019f, fixedSy = 0.042f, cornerDelta = delta))
            // Batched dark oak baseboards (listwy przypodłogowe) with world-space UVs
            archBatcher.addBox(baseboardMat, cx, 0.050f, centerZ, nsThick + 0.040f, 0.098f, spanZ + 0.008f, castShadows = false, uvPerMeter = 1.0f)
        }
        if (isCorner && !isSouthCutaway) {
            val qCol = if (isExterior) Triple(0.16f, 0.16f, 0.18f) else Triple(0.13f, 0.11f, 0.11f)
            val pil = pool.spawnBox(staticGroup, cx, baseWallH * 0.5f, cz, thick + 0.045f, baseWallH + 0.012f, thick + 0.045f, qCol.first, qCol.second, qCol.third, kind = PbrSurfaceKind.PLASTER, beveled = true, castShadows = false)
            scalable.add(ScalablePart(pil, cx, cz, thick + 0.045f, baseWallH, thick + 0.045f))
        }

        // 360-degree dark moody room furnishings & architectural moldings (always active, cutaway-aware)
        var floorFurn: FilamentRenderPool.EntityGroup? = null
        var highDecor: FilamentRenderPool.EntityGroup? = null

        if (!isSouthCutaway) {
            val ff = newHouseGroup()
            val hd = newHouseGroup()

            if (!isExterior) {
                val railKind = if (level.theme == LevelTheme.BASEMENT_WORKSHOP) PbrSurfaceKind.CONCRETE else PbrSurfaceKind.MAHOGANY
                if (hasE || hasW) {
                    pool.spawnBox(hd, centerX, 0.56f, cz, spanX + 0.008f, 0.042f, thick + 0.036f, 0.16f, 0.11f, 0.08f, kind = railKind, beveled = true, castShadows = false)
                    // Upper architectural crown molding cornice
                    pool.spawnBox(hd, centerX, baseWallH - 0.06f, cz, spanX + 0.008f, 0.055f, thick + 0.052f, 0.13f, 0.10f, 0.08f, kind = railKind, beveled = true, castShadows = false)
                }
                if (hasN || hasS) {
                    pool.spawnBox(hd, cx, 0.56f, centerZ, thick + 0.034f, 0.040f, spanZ + 0.008f, 0.16f, 0.11f, 0.08f, kind = railKind, beveled = true, castShadows = false)
                    pool.spawnBox(hd, cx, baseWallH - 0.06f, centerZ, thick + 0.050f, 0.055f, spanZ + 0.008f, 0.13f, 0.10f, 0.08f, kind = railKind, beveled = true, castShadows = false)
                }
            }

            if (!hasS && y < level.gridHeight - 3) {
                val southTile = level.tileAt(x, y + 1, floor)
                val southWalk = southTile == TileType.FLOOR_WOOD || southTile == TileType.FLOOR_RUG || southTile == TileType.FLOOR_KITCHEN
                val wfZ = cz + thick * 0.5f
                if (southWalk) {
                    decor.spawnWallTrim(hd, cx, wfZ, x)
                    val h = (x * 7 + y * 13 + floor * 5) % 12
                    if (southTile == TileType.FLOOR_KITCHEN) {
                        when (h % 3) {
                            0 -> decor.spawnVintageKitchenRange(ff, cx, wfZ + 0.16f)
                            1 -> decor.spawnRetroFridge(hd, cx, wfZ + 0.17f)
                            else -> decor.spawnWallKitchenCabinet(hd, cx, wfZ + 0.12f)
                        }
                    } else {
                        if (h == 0 || h == 2 || h == 3 || h == 4 || h == 6 || h == 7) {
                            com.example.game.model.FurnitureObstacles.add(floor, cx, wfZ + 0.18f, 0.38f, 0.18f)
                        }
                        when (h) {
                            1 -> decor.spawnWallSconce(hd, cx, 0.88f, wfZ, 0f)
                            0, 2 -> if (!furniture.place(cx, wfZ + 0.27f)) {
                                decor.spawnVelvetArmchair(ff, cx, wfZ + 0.18f, pal.curtainColor)
                            }
                            3 -> decor.spawnWallBookshelf(hd, cx, wfZ + 0.12f, x + y)
                            4 -> decor.spawnGrandfatherClock(hd, cx, wfZ + 0.13f)
                            5 -> decor.spawnFramedGalleryArt(hd, cx, 0.94f, wfZ, 0f, x + y)
                            6 -> decor.spawnVintageTvConsole(ff, cx, wfZ + 0.14f)
                            7 -> decor.spawnHallwayConsoleTable(ff, cx, wfZ + 0.14f)
                            8 -> decor.spawnWritingDesk(ff, cx, wfZ + 0.14f)
                            9 -> decor.spawnChinaCabinet(hd, cx, wfZ + 0.13f)
                            10 -> decor.spawnPottedPoinsettia(ff, cx, wfZ + 0.15f)
                            else -> {
                                decor.spawnWallWreath(hd, cx, 0.96f, wfZ + 0.03f, 0f)
                                decor.spawnCastIronRadiator(ff, cx, wfZ + 0.08f, 0f)
                            }
                        }
                    }
                }
            }
            if (!hasE && x < level.gridWidth - 3) {
                val et = level.tileAt(x + 1, y, floor)
                if (et == TileType.FLOOR_WOOD || et == TileType.FLOOR_RUG || et == TileType.FLOOR_KITCHEN) {
                    val wfX = cx + thick * 0.5f
                    when ((x * 11 + y * 5 + floor * 3) % 6) {
                        0 -> decor.spawnFramedGalleryArt(hd, wfX, 0.94f, cz, 90f, x + y + 1)
                        1 -> decor.spawnGildedOvalMirror(hd, wfX, 0.94f, cz, 90f)
                        2 -> decor.spawnWallWreath(hd, wfX + 0.03f, 0.96f, cz, 90f)
                        3 -> decor.spawnWallSconce(hd, wfX, 0.88f, cz, 90f)
                        4 -> decor.spawnCastIronRadiator(ff, wfX + 0.08f, cz, 90f)
                        else -> decor.spawnPottedPoinsettia(ff, wfX + 0.14f, cz)
                    }
                }
            }
            if (!hasW && x > 2) {
                val wt = level.tileAt(x - 1, y, floor)
                if (wt == TileType.FLOOR_WOOD || wt == TileType.FLOOR_RUG || wt == TileType.FLOOR_KITCHEN) {
                    val wfX = cx - thick * 0.5f
                    when ((x * 13 + y * 7 + floor * 5) % 5) {
                        0 -> decor.spawnFramedGalleryArt(hd, wfX, 0.94f, cz, -90f, x + y + 2)
                        1 -> decor.spawnWallSconce(hd, wfX, 0.88f, cz, -90f)
                        2 -> decor.spawnGildedOvalMirror(hd, wfX, 0.94f, cz, -90f)
                        3 -> decor.spawnWallWreath(hd, wfX - 0.03f, 0.96f, cz, -90f)
                        else -> decor.spawnCastIronRadiator(ff, wfX - 0.08f, cz, -90f)
                    }
                }
            }
            if (!hasN && y > 2) {
                val nt = level.tileAt(x, y - 1, floor)
                if (nt == TileType.FLOOR_WOOD || nt == TileType.FLOOR_RUG || nt == TileType.FLOOR_KITCHEN) {
                    val wfZ = cz - thick * 0.5f
                    when ((x * 5 + y * 17 + floor * 7) % 4) {
                        0 -> decor.spawnFramedGalleryArt(hd, cx, 0.94f, wfZ, 180f, x + y)
                        1 -> decor.spawnWallWreath(hd, cx, 0.96f, wfZ - 0.03f, 180f)
                        2 -> decor.spawnWallSconce(hd, cx, 0.88f, wfZ, 180f)
                        else -> decor.spawnGildedOvalMirror(hd, cx, 0.94f, wfZ, 180f)
                    }
                }
            }

            if (ff.entities.isNotEmpty()) floorFurn = ff else ff.clear()
            if (hd.entities.isNotEmpty()) highDecor = hd else hd.clear()
        }

        cutawayItems.add(CutawayElement(cx, cz, baseWallH, scalable, floorFurnGroup = floorFurn, highDecorGroup = highDecor))
    }

    private fun spawnInteriorDoorway(level: LevelConfig, x: Int, y: Int, floor: Int, cx: Float, cz: Float, ultraMode: Boolean) {
        val ewWall = (x > 0 && isWallConnected(level.tileAt(x - 1, y, floor))) ||
            (x < level.gridWidth - 1 && isWallConnected(level.tileAt(x + 1, y, floor)))
        val jambThick = 0.28f
        val scalable = ArrayList<ScalablePart>()
        val upper = newHouseGroup()

        if (ewWall) {
            val l = pool.spawnBox(staticGroup, cx - 0.44f, 0.71f, cz, 0.11f, 1.42f, jambThick, 0.28f, 0.17f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            val r = pool.spawnBox(staticGroup, cx + 0.44f, 0.71f, cz, 0.11f, 1.42f, jambThick, 0.28f, 0.17f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            scalable.add(ScalablePart(l, cx - 0.44f, cz, 0.11f, 1.42f, jambThick))
            scalable.add(ScalablePart(r, cx + 0.44f, cz, 0.11f, 1.42f, jambThick))
            pool.spawnBox(upper, cx, 1.50f, cz, 1.02f, 0.16f, jambThick + 0.02f, 0.24f, 0.15f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = ultraMode)
            pool.spawnBox(upper, cx, 1.60f, cz, 1.04f, 0.044f, jambThick + 0.04f, 0.07f, 0.10f, 0.12f, beveled = ultraMode, castShadows = false)
        } else {
            val l = pool.spawnBox(staticGroup, cx, 0.71f, cz - 0.44f, jambThick, 1.42f, 0.11f, 0.28f, 0.17f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            val r = pool.spawnBox(staticGroup, cx, 0.71f, cz + 0.44f, jambThick, 1.42f, 0.11f, 0.28f, 0.17f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            scalable.add(ScalablePart(l, cx, cz - 0.44f, jambThick, 1.42f, 0.11f))
            scalable.add(ScalablePart(r, cx, cz + 0.44f, jambThick, 1.42f, 0.11f))
            pool.spawnBox(upper, cx, 1.50f, cz, jambThick + 0.02f, 0.16f, 1.02f, 0.24f, 0.15f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = ultraMode)
            pool.spawnBox(upper, cx, 1.60f, cz, jambThick + 0.04f, 0.044f, 1.04f, 0.07f, 0.10f, 0.12f, beveled = ultraMode, castShadows = false)
        }
        cutawayItems.add(CutawayElement(cx, cz, 1.58f, scalable, highDecorGroup = upper))
    }

    private fun spawnArchitecturalWindow(
        level: LevelConfig,
        x: Int,
        y: Int,
        floor: Int,
        cx: Float,
        cz: Float,
        isSouthCutaway: Boolean,
        pal: ThemePalette,
        ultraMode: Boolean,
    ) {
        val ewWall = (x > 0 && isWallConnected(level.tileAt(x - 1, y, floor))) ||
            (x < level.gridWidth - 1 && isWallConnected(level.tileAt(x + 1, y, floor)))
        val ew = pal.extWall
        val thick = 0.34f
        val sx = if (ewWall) 1.004f else thick
        val sz = if (ewWall) thick else 1.004f
        val baseWallH = if (isSouthCutaway) 0.40f else 1.76f
        val apronH = minOf(0.44f, baseWallH)

        val apron = pool.spawnBox(staticGroup, cx, apronH * 0.5f, cz, sx, apronH, sz, ew.first, ew.second, ew.third, kind = PbrSurfaceKind.BRICK_WALL)
        val scalable = listOf(ScalablePart(apron, cx, cz, sx, apronH, sz))

        if (isSouthCutaway) {
            pool.spawnBox(staticGroup, cx, 0.42f, cz, sx + 0.01f, 0.044f, sz + 0.04f, 0.08f, 0.11f, 0.13f, beveled = ultraMode, castShadows = false)
            cutawayItems.add(CutawayElement(cx, cz, 0.40f, scalable))
            return
        }

        val upper = newHouseGroup()
        pool.spawnBox(upper, cx, 1.53f, cz, sx, 0.46f, sz, ew.first, ew.second, ew.third, kind = PbrSurfaceKind.BRICK_WALL)
        pool.spawnBox(upper, cx, 1.78f, cz, sx + 0.01f, 0.044f, sz + 0.04f, 0.08f, 0.11f, 0.13f, beveled = ultraMode, castShadows = false)
        val gx = if (ewWall) 0.86f else 0.10f
        val gz = if (ewWall) 0.10f else 0.86f
        pool.spawnBox(upper, cx, 0.88f, cz, gx, 0.84f, gz, 0.28f, 0.42f, 0.58f, kind = PbrSurfaceKind.GLASS, emissive = 0.24f, shininess = 92f)
        // Dark molded window frame perimeter + mullions + weathered stone sill
        val fx = if (ewWall) 0.94f else 0.20f
        val fz = if (ewWall) 0.20f else 0.94f
        pool.spawnBox(upper, cx, 1.31f, cz, fx, 0.065f, fz, 0.18f, 0.14f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(upper, cx, 0.88f, cz, fx, 0.046f, fz, 0.22f, 0.18f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(upper, cx, 0.88f, cz, if (ewWall) 0.046f else 0.20f, 0.86f, if (ewWall) 0.20f else 0.046f, 0.22f, 0.18f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(upper, cx, 0.46f, cz, sx + 0.09f, 0.068f, sz + 0.09f, 0.34f, 0.36f, 0.39f, kind = PbrSurfaceKind.PLASTER, beveled = true)

        // Always render dark pleated floor-length curtains, brass rod, shutters, snow ledge, and volumetric moonlight shaft
        pool.spawnCylinder(upper, cx, 0.56f, cz, 0.038f, 0.15f, 0.038f, 0.72f, 0.68f, 0.60f, castShadows = false)
        pool.spawnSphere(upper, cx, 0.66f, cz, 0.044f, 0.070f, 0.044f, 1.0f, 0.68f, 0.22f, kind = PbrSurfaceKind.SOLID, emissive = 1.25f)
        val cc = pal.curtainColor
        if (ewWall) {
            val inwardSign = if (y == level.gridHeight - 2) -1f else 1f
            val rz = cz + inwardSign * 0.22f
            pool.spawnCylinder(upper, cx, 1.33f, rz, 0.028f, 1.08f, 0.028f, 0.44f, 0.36f, 0.18f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL, shininess = 86f, castShadows = false)
            pool.spawnCurtain(upper, cx - 0.35f, 0.82f, rz, 0.28f, 0.96f, 0.18f, 0f, cc.first, cc.second, cc.third)
            pool.spawnCurtain(upper, cx + 0.35f, 0.82f, rz, 0.28f, 0.96f, 0.18f, 0f, cc.first, cc.second, cc.third)
            // Volumetric cool moonlight shaft streaming inward from the window pane
            val shaftYaw = if (inwardSign > 0f) -90f else 90f
            pool.spawnLightCone(
                upper, cx, 1.02f, cz + inwardSign * 0.14f,
                length = 2.05f, radiusY = 0.72f, radiusZ = 0.82f,
                rotYDeg = shaftYaw, rotZDeg = -28f,
                r = 0.56f, g = 0.76f, b = 1.0f, alpha = 0.11f,
            )
            val outZ = cz - inwardSign * 0.19f
            for (shX in listOf(-0.56f, 0.56f)) {
                pool.spawnBox(upper, cx + shX, 0.88f, outZ, 0.20f, 0.84f, 0.045f, 0.06f, 0.12f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            }
            pool.spawnBox(upper, cx, 0.50f, outZ, 0.92f, 0.055f, 0.11f, 0.52f, 0.60f, 0.68f, kind = PbrSurfaceKind.SNOW, beveled = true, castShadows = false)
        } else {
            val inwardSign = if (x == level.gridWidth - 2) -1f else 1f
            val rx = cx + inwardSign * 0.22f
            pool.spawnCylinder(upper, rx, 1.33f, cz, 0.028f, 1.08f, 0.028f, 0.44f, 0.36f, 0.18f, rotYDeg = 90f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL, shininess = 86f, castShadows = false)
            pool.spawnCurtain(upper, rx, 0.82f, cz - 0.35f, 0.28f, 0.96f, 0.18f, 90f, cc.first, cc.second, cc.third)
            pool.spawnCurtain(upper, rx, 0.82f, cz + 0.35f, 0.28f, 0.96f, 0.18f, 90f, cc.first, cc.second, cc.third)
            val shaftYaw = if (inwardSign > 0f) 0f else 180f
            pool.spawnLightCone(
                upper, cx + inwardSign * 0.14f, 1.02f, cz,
                length = 2.05f, radiusY = 0.72f, radiusZ = 0.82f,
                rotYDeg = shaftYaw, rotZDeg = -28f,
                r = 0.56f, g = 0.76f, b = 1.0f, alpha = 0.11f,
            )
            val outX = cx - inwardSign * 0.19f
            for (shZ in listOf(-0.56f, 0.56f)) {
                pool.spawnBox(upper, outX, 0.88f, cz + shZ, 0.045f, 0.84f, 0.20f, 0.06f, 0.12f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            }
            pool.spawnBox(upper, outX, 0.50f, cz, 0.11f, 0.055f, 0.92f, 0.52f, 0.60f, 0.68f, kind = PbrSurfaceKind.SNOW, beveled = true, castShadows = false)
        }
        cutawayItems.add(CutawayElement(cx, cz, baseWallH, scalable, floorFurnGroup = upper))
    }

    private fun spawnExteriorEntryDoor(cx: Float, cz: Float, isFront: Boolean, isSouthCutaway: Boolean, ultraMode: Boolean) {
        val baseWallH = if (isSouthCutaway) 0.40f else 1.76f
        val doorPostH = minOf(1.48f, baseWallH)
        val l = pool.spawnBox(staticGroup, cx - 0.44f, doorPostH * 0.5f, cz, 0.14f, doorPostH, 0.34f, 0.44f, 0.44f, 0.45f, beveled = true)
        val r = pool.spawnBox(staticGroup, cx + 0.44f, doorPostH * 0.5f, cz, 0.14f, doorPostH, 0.34f, 0.44f, 0.44f, 0.45f, beveled = true)
        pool.spawnBox(staticGroup, cx, 0.02f, cz, 0.84f, 0.04f, 0.38f, 0.72f, 0.56f, 0.22f, kind = PbrSurfaceKind.METAL, emissive = 0.18f, shininess = 84f, castShadows = false)
        val scalable = listOf(
            ScalablePart(l, cx - 0.44f, cz, 0.14f, doorPostH, 0.34f),
            ScalablePart(r, cx + 0.44f, cz, 0.14f, doorPostH, 0.34f),
        )
        if (isSouthCutaway) {
            cutawayItems.add(CutawayElement(cx, cz, baseWallH, scalable))
            return
        }
        val upper = newHouseGroup()
        pool.spawnBox(upper, cx, 1.62f, cz, 1.06f, 0.28f, 0.38f, 0.36f, 0.36f, 0.38f, beveled = ultraMode)
        pool.spawnBox(upper, cx, 1.78f, cz, 1.08f, 0.044f, 0.40f, 0.08f, 0.11f, 0.13f, beveled = ultraMode, castShadows = false)
        if (isFront) decor.spawnWallWreath(upper, cx, 1.34f, cz + 0.08f, 0f)
        if (ultraMode) {
            for (side in listOf(-0.56f, 0.56f)) {
                pool.spawnBox(upper, cx + side, 0.98f, cz + 0.22f, 0.12f, 0.20f, 0.12f, 0.16f, 0.17f, 0.19f, kind = PbrSurfaceKind.METAL, beveled = true)
                pool.spawnSphere(upper, cx + side, 0.98f, cz + 0.22f, 0.09f, 0.14f, 0.09f, 1.0f, 0.80f, 0.38f, emissive = 1.05f)
            }
            if (isFront) decor.spawnGeorgianFrontPortico(upper, cx, cz)
        }
        cutawayItems.add(CutawayElement(cx, cz, baseWallH, scalable, highDecorGroup = upper))
    }

    private fun spawnExteriorWinterYard(
        level: LevelConfig,
        floor: Int,
        ultraMode: Boolean,
        archBatcher: FilamentStaticMeshBatcher,
    ) {
        if (floor == 0) {
            val midX = level.gridWidth * 0.5f
            val stoneMat = pool.materials.getPbrMaterial(0.36f, 0.38f, 0.42f, kind = PbrSurfaceKind.CONCRETE)
            for (s in 0 until 5) {
                val sz = level.gridHeight - 1.2f + s * 0.62f
                val ox = sin(s * 1.4f) * 0.08f
                archBatcher.addBox(stoneMat, midX + ox, -0.025f, sz, 0.88f, 0.05f, 0.46f, castShadows = false, uvPerMeter = 0.9f)
            }
        }
        // Always render streetlamps with translucent sodium light cones in the nocturnal yard
        val lamps = listOf(
            0.35f to (level.gridHeight - 0.45f), (level.gridWidth - 0.35f) to (level.gridHeight - 0.45f),
            0.35f to 0.40f, (level.gridWidth - 0.35f) to 0.40f,
        )
        for ((lx, lz) in lamps) {
            val lg = newHouseGroup()
            decor.spawnVintageStreetLamp(lg, lx, lz)
            cutawayItems.add(CutawayElement(lx, lz, 2.0f, propGroup = lg, propHideCutThreshold = 0.45f))
        }
        if (ultraMode) {
            val fencePositions = listOf(
                0.15f to 1.8f, 0.15f to 6.8f,
                (level.gridWidth - 0.15f) to 2.2f, (level.gridWidth - 0.15f) to 7.4f,
            )
            for ((fx, fz) in fencePositions) {
                val fg = newHouseGroup()
                pool.spawnBox(fg, fx, 0.28f, fz, 1.65f, 0.06f, 0.06f, 0.36f, 0.38f, 0.42f, rotYDeg = 90f, kind = PbrSurfaceKind.PLASTER, beveled = true)
                pool.spawnBox(fg, fx, 0.52f, fz, 1.65f, 0.06f, 0.06f, 0.36f, 0.38f, 0.42f, rotYDeg = 90f, kind = PbrSurfaceKind.PLASTER, beveled = true)
                for (p in -3..3) {
                    pool.spawnBox(fg, fx, 0.36f, fz + p * 0.23f, 0.07f, 0.72f, 0.09f, 0.40f, 0.42f, 0.46f, kind = PbrSurfaceKind.PLASTER, beveled = true)
                }
                cutawayItems.add(CutawayElement(fx, fz, 0.72f, propGroup = fg, propHideCutThreshold = 0.40f))
            }
        }
        val pines = listOf(
            0.22f to 0.35f, 0.18f to 3.6f, 0.22f to 9.6f,
            (level.gridWidth - 0.25f) to 0.35f, (level.gridWidth - 0.22f) to 5.0f, (level.gridWidth - 0.25f) to 9.5f,
            3.1f to (level.gridHeight - 0.35f), (level.gridWidth - 3.1f) to (level.gridHeight - 0.35f),
        )
        for ((px, pz) in pines) {
            val pg = newHouseGroup()
            decor.spawnSnowyPine(pg, px, pz)
            cutawayItems.add(CutawayElement(px, pz, 1.9f, propGroup = pg, propHideCutThreshold = 0.45f))
        }
        if (ultraMode && floor == 0) {
            decor.spawnSnowyFoundationHedges(staticGroup, level.gridWidth, level.gridHeight)
            decor.spawnSuburbanMailbox(staticGroup, level.gridWidth * 0.5f + 1.45f, level.gridHeight + 0.45f)
            level.fireplacePos?.let { (fx, fz) ->
                if (fx < 2.2f) {
                    val cg = newHouseGroup()
                    decor.spawnBrickChimneyStack(cg, fx, fz)
                    cutawayItems.add(CutawayElement(fx - 0.36f, fz, 2.6f, propGroup = cg, propHideCutThreshold = 0.45f))
                }
            }
            val vg = newHouseGroup()
            val vx = level.gridWidth * 0.5f - 2.6f
            val vz = level.gridHeight + 1.45f
            decor.spawnWetBanditsVan(vg, vx, vz)
            cutawayItems.add(CutawayElement(vx, vz, 1.4f, propGroup = vg, propHideCutThreshold = 0.45f))
        }
    }

    private fun spawnHidingSpot(spot: HidingSpot) {
        val g = newHouseGroup()
        val cx = spot.pos.x + 0.5f
        val cz = spot.pos.y + 0.5f
        val highlight = pool.spawnBox(g, cx, 0.025f, cz, 0.94f, 0.035f, 0.94f, 0.24f, 0.86f, 0.94f, emissive = 0.85f, beveled = true, castShadows = false)
        pool.scene.removeEntity(highlight)

        var cLeft = 0; var cRight = 0; var cInterior: FilamentRenderPool.EntityGroup? = null
        var hLid = 0; var hInside = 0; var star = 0

        when (spot.type) {
            HidingSpotType.CLOSET -> {
                pool.spawnBox(g, cx, 0.06f, cz, 0.82f, 0.12f, 0.72f, 0.32f, 0.18f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx, 0.64f, cz - 0.04f, 0.78f, 1.16f, 0.60f, 0.40f, 0.23f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx, 1.24f, cz, 0.86f, 0.07f, 0.76f, 0.36f, 0.20f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx, 1.30f, cz, 0.92f, 0.06f, 0.82f, 0.32f, 0.17f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                cLeft = pool.spawnBox(g, cx - 0.19f, 0.62f, cz + 0.33f, 0.36f, 1.08f, 0.055f, 0.46f, 0.27f, 0.17f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                cRight = pool.spawnBox(g, cx + 0.19f, 0.62f, cz + 0.33f, 0.36f, 1.08f, 0.055f, 0.46f, 0.27f, 0.17f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                val ci = newHouseGroup()
                pool.spawnBox(ci, cx, 0.62f, cz + 0.26f, 0.68f, 1.06f, 0.08f, 0.09f, 0.07f, 0.06f)
                pool.spawnCylinder(ci, cx, 1.04f, cz + 0.24f, 0.025f, 0.64f, 0.025f, 0.88f, 0.72f, 0.26f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL)
                pool.spawnBox(ci, cx - 0.20f, 0.78f, cz + 0.24f, 0.12f, 0.48f, 0.14f, 0.16f, 0.24f, 0.40f, kind = PbrSurfaceKind.FABRIC_KNIT, beveled = true)
                pool.spawnBox(ci, cx + 0.20f, 0.76f, cz + 0.24f, 0.12f, 0.50f, 0.14f, 0.48f, 0.14f, 0.18f, kind = PbrSurfaceKind.FABRIC_KNIT, beveled = true)
                ci.setVisible(false)
                cInterior = ci
            }
            HidingSpotType.BED -> {
                pool.spawnBox(g, cx, 0.16f, cz, 0.80f, 0.16f, 0.86f, 0.36f, 0.21f, 0.12f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx, 0.44f, cz - 0.40f, 0.84f, 0.62f, 0.08f, 0.42f, 0.24f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx, 0.48f, cz - 0.35f, 0.66f, 0.38f, 0.03f, 0.32f, 0.18f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx, 0.28f, cz + 0.41f, 0.82f, 0.32f, 0.07f, 0.40f, 0.23f, 0.13f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                for (px in listOf(-0.40f, 0.40f)) {
                    pool.spawnSpindle(g, cx + px, 0.42f, cz - 0.40f, 0.095f, 0.84f, 0.095f, 0.34f, 0.19f, 0.11f, kind = PbrSurfaceKind.MAHOGANY)
                    pool.spawnSphere(g, cx + px, 0.88f, cz - 0.40f, 0.095f, 0.095f, 0.095f, 0.88f, 0.72f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 88f)
                    pool.spawnSpindle(g, cx + px, 0.28f, cz + 0.41f, 0.088f, 0.56f, 0.088f, 0.34f, 0.19f, 0.11f, kind = PbrSurfaceKind.MAHOGANY)
                    pool.spawnSphere(g, cx + px, 0.59f, cz + 0.41f, 0.085f, 0.085f, 0.085f, 0.88f, 0.72f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 88f)
                }
                pool.spawnBox(g, cx, 0.30f, cz, 0.76f, 0.14f, 0.78f, 0.84f, 0.85f, 0.88f, beveled = true)
                pool.spawnBox(g, cx, 0.37f, cz + 0.12f, 0.78f, 0.14f, 0.54f, 0.60f, 0.14f, 0.18f, kind = PbrSurfaceKind.FABRIC_KNIT, beveled = true)
                pool.spawnBox(g, cx, 0.44f, cz - 0.11f, 0.79f, 0.05f, 0.12f, 0.88f, 0.86f, 0.82f, beveled = true)
                pool.spawnCushion(g, cx - 0.19f, 0.42f, cz - 0.23f, 0.30f, 0.13f, 0.20f, 0.88f, 0.88f, 0.92f)
                pool.spawnCushion(g, cx + 0.19f, 0.42f, cz - 0.23f, 0.30f, 0.13f, 0.20f, 0.88f, 0.88f, 0.92f)
                pool.spawnCylinder(g, cx + 0.46f, 0.22f, cz - 0.24f, 0.20f, 0.44f, 0.20f, 0.34f, 0.20f, 0.12f, kind = PbrSurfaceKind.MAHOGANY)
                pool.spawnSpindle(g, cx + 0.46f, 0.50f, cz - 0.24f, 0.07f, 0.14f, 0.07f, 0.86f, 0.70f, 0.24f, kind = PbrSurfaceKind.METAL)
                pool.spawnCone(g, cx + 0.46f, 0.54f, cz - 0.24f, 0.22f, 0.18f, 0.22f, 1.0f, 0.84f, 0.48f, emissive = 0.82f)
            }
            HidingSpotType.CHRISTMAS_TREE -> {
                pool.spawnCylinder(g, cx, 0.025f, cz, 0.86f, 0.03f, 0.86f, 0.30f, 0.08f, 0.10f, kind = PbrSurfaceKind.VELVET, castShadows = false)
                pool.spawnCylinder(g, cx, 0.76f, cz, 0.12f, 1.48f, 0.12f, 0.22f, 0.14f, 0.09f, kind = PbrSurfaceKind.MAHOGANY)
                // Irregular multi-layered dark conifer boughs instead of stacked smooth cones
                val boughTiers = listOf(
                    Triple(0.42f, 6, 0.62f),
                    Triple(0.72f, 6, 0.52f),
                    Triple(1.02f, 5, 0.40f),
                    Triple(1.28f, 4, 0.28f),
                )
                boughTiers.forEachIndexed { tIdx, (ty, count, len) ->
                    for (b in 0 until count) {
                        val yaw = tIdx * 31f + (b * 360f / count) + ((b * 17) % 15 - 7)
                        pool.spawnPineBough(
                            g, cx, ty, cz,
                            width = len * 0.72f,
                            thick = 0.20f,
                            length = len,
                            rotYDeg = yaw,
                            rotXDeg = 14f - tIdx * 4f,
                            r = 0.06f, g = 0.15f, b = 0.10f,
                            kind = PbrSurfaceKind.PINE_FOLIAGE,
                        )
                    }
                }
                pool.spawnPineBough(g, cx, 1.44f, cz, 0.18f, 0.14f, 0.24f, 20f, rotXDeg = -74f, r = 0.07f, g = 0.17f, b = 0.11f)
                star = pool.spawnBox(g, cx, 1.62f, cz, 0.14f, 0.14f, 0.05f, 0.96f, 0.76f, 0.22f, rotZDeg = 45f, kind = PbrSurfaceKind.METAL, emissive = 1.15f, beveled = true)
                pool.spawnSphere(g, cx, 1.62f, cz, 0.10f, 0.10f, 0.10f, 1.0f, 0.86f, 0.42f, kind = PbrSurfaceKind.SOLID, emissive = 1.30f)
                val cols = listOf(Triple(0.68f, 0.14f, 0.16f), Triple(0.86f, 0.66f, 0.20f), Triple(0.18f, 0.56f, 0.68f), Triple(0.76f, 0.72f, 0.62f))
                for (i in 0 until 12) {
                    val ang = i * (PI.toFloat() / 3.1f) + i * 0.28f
                    val tier = i % 3
                    val tierY = when (tier) { 0 -> 0.44f; 1 -> 0.78f; else -> 1.10f }
                    val rad = when (tier) { 0 -> 0.38f; 1 -> 0.28f; else -> 0.18f }
                    val col = cols[i % cols.size]
                    pool.spawnSphere(g, cx + cos(ang) * rad, tierY, cz + sin(ang) * rad, 0.064f, 0.064f, 0.064f, col.first, col.second, col.third, kind = PbrSurfaceKind.METAL, emissive = 0.62f, shininess = 88f, castShadows = false)
                }
                decor.spawnWrappedGift(g, cx - 0.30f, cz + 0.24f, 0.20f, 0.17f, 0.42f, 0.12f, 0.14f, 0.68f, 0.54f, 0.18f, 14f)
                decor.spawnWrappedGift(g, cx + 0.28f, cz + 0.22f, 0.18f, 0.15f, 0.12f, 0.28f, 0.20f, 0.56f, 0.14f, 0.16f, -22f)
                decor.spawnWrappedGift(g, cx + 0.04f, cz + 0.34f, 0.17f, 0.13f, 0.48f, 0.38f, 0.16f, 0.16f, 0.26f, 0.42f, 6f)
            }
            HidingSpotType.LAUNDRY_HAMPER -> {
                pool.spawnCylinder(g, cx, 0.32f, cz, 0.58f, 0.62f, 0.58f, 0.58f, 0.46f, 0.30f, kind = PbrSurfaceKind.FABRIC_KNIT)
                pool.spawnCylinder(g, cx, 0.14f, cz, 0.60f, 0.05f, 0.60f, 0.46f, 0.34f, 0.22f, kind = PbrSurfaceKind.MAHOGANY)
                pool.spawnCylinder(g, cx, 0.56f, cz, 0.61f, 0.06f, 0.61f, 0.46f, 0.34f, 0.22f, kind = PbrSurfaceKind.MAHOGANY)
                pool.spawnBox(g, cx - 0.31f, 0.48f, cz, 0.06f, 0.05f, 0.16f, 0.38f, 0.24f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx + 0.31f, 0.48f, cz, 0.06f, 0.05f, 0.16f, 0.38f, 0.24f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                hInside = pool.spawnCushion(g, cx, 0.58f, cz, 0.42f, 0.16f, 0.42f, 0.76f, 0.82f, 0.88f)
                pool.scene.removeEntity(hInside)
                hLid = pool.spawnCylinder(g, cx, 0.66f, cz, 0.62f, 0.08f, 0.62f, 0.78f, 0.74f, 0.66f)
                pool.spawnSphere(g, cx, 0.72f, cz, 0.08f, 0.06f, 0.08f, 0.38f, 0.24f, 0.14f, kind = PbrSurfaceKind.MAHOGANY)
            }
        }

        hidingRigs.add(HidingSpotRig(spot, g, highlight, cLeft, cRight, cInterior, hLid, hInside, star))
    }

    /**
     * Batches a full enclosed coffered interior ceiling + dark-oak (or industrial steel in basement)
     * structural rafters & crown tie-beams into ONE compact GPU batch.
     * Hidden in Overview mode for unobstructed tactical planning, and visible in Over-the-Shoulder
     * and First-Person views so looking upward reveals enclosed AAA interior architecture instead of void.
     */
    private fun buildCofferedCeilingBatch(level: LevelConfig, ceilBatcher: FilamentStaticMeshBatcher) {
        val isBasement = level.theme == LevelTheme.BASEMENT_WORKSHOP
        val beamKind = if (isBasement) PbrSurfaceKind.METAL else PbrSurfaceKind.MAHOGANY
        val br = if (isBasement) 0.22f else 0.16f
        val bg = if (isBasement) 0.24f else 0.11f
        val bb = if (isBasement) 0.27f else 0.08f
        val beamMat = pool.materials.getPbrMaterial(br, bg, bb, kind = beamKind)
        val ceilingMat = pool.materials.getPbrMaterial(
            if (isBasement) 0.17f else 0.22f,
            if (isBasement) 0.19f else 0.21f,
            if (isBasement) 0.22f else 0.20f,
            kind = if (isBasement) PbrSurfaceKind.CONCRETE else PbrSurfaceKind.PLASTER,
        )

        val spanX = (level.gridWidth - 2.3f).coerceAtLeast(2f)
        val spanZ = (level.gridHeight - 2.3f).coerceAtLeast(2f)
        val midX = level.gridWidth * 0.5f
        val midZ = level.gridHeight * 0.5f

        // Enclosed matte plaster/concrete ceiling slab (downward-facing quad only so top-down moonlight passes)
        ceilBatcher.addBox(
            material = ceilingMat,
            cx = midX,
            cy = 2.12f,
            cz = midZ,
            sx = spanX,
            sy = 0.08f,
            sz = spanZ,
            castShadows = false,
            receiveShadows = false,
            uvPerMeter = 0.55f,
            bottomOnly = true,
        )

        // Transverse primary rafters every 2.4 tiles
        var z = 2.4f
        while (z <= level.gridHeight - 2.2f) {
            ceilBatcher.addBox(
                material = beamMat,
                cx = midX,
                cy = 1.97f,
                cz = z,
                sx = spanX,
                sy = 0.14f,
                sz = 0.16f,
                castShadows = false,
                receiveShadows = false,
                uvPerMeter = 0.85f,
            )
            z += 2.4f
        }
        // Longitudinal tie beams along left, center, and right corridors
        for (bx in listOf(3.2f, midX, level.gridWidth - 3.2f)) {
            ceilBatcher.addBox(
                material = beamMat,
                cx = bx,
                cy = 2.02f,
                cz = midZ,
                sx = 0.14f,
                sy = 0.10f,
                sz = spanZ,
                castShadows = false,
                receiveShadows = false,
                uvPerMeter = 0.85f,
            )
        }
    }

    fun destroy() {
        clearAll()
        furniture.destroy()
        builtKey = null
    }
}
