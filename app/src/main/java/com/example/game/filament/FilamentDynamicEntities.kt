package com.example.game.filament

import com.example.game.engine.TrapRules
import com.example.game.graphics.DecalKind
import com.example.game.graphics.ParticleKind
import com.example.game.model.BanditAlertState
import com.example.game.model.BanditIdentity
import com.example.game.model.CameraMode
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.HidingSpotType
import com.example.game.model.LevelConfig
import com.example.game.model.PlacedTrap
import com.example.game.model.SupplyCrate
import com.example.game.model.TileType
import com.example.game.model.TrapType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Retained Google Filament Dynamic Entities & Translucent FX Manager:
 * - Keyed persistent Entity pools for Supply Crates (animated bob & spin) and all 9 Armed Traps
 *   (Lego bricks on floors/stairs, glowing hot doorknob, Micro Machines, glass ornaments, swinging
 *   paint can + rope, tar & spinning fan, blowtorch, gangster decoy TV, dropping laundry iron).
 * - Pre-allocated zero-GC translucent Filament FX pools for volumetric bandit flashlights,
 *   contact AO shadows, valid trap placement pads, prep patrol routes, Kevin move paths,
 *   floor decals, hit particles, fireplace embers, and wind-driven Shadow Moses blizzard sleet.
 */
class FilamentDynamicEntities(private val pool: FilamentRenderPool) {

    private class CrateVisual(
        val group: FilamentRenderPool.EntityGroup,
        val parts: List<CratePart>,
        val cx: Float,
        val cz: Float,
    )

    private data class CratePart(
        val entity: Int,
        val ox: Float,
        val oy: Float,
        val oz: Float,
        val sx: Float,
        val sy: Float,
        val sz: Float,
        val rotOffsetDeg: Float = 0f,
    )

    private class TrapVisual(
        val group: FilamentRenderPool.EntityGroup,
        val type: TrapType,
        val cx: Float,
        val cz: Float,
        val animEntities: List<Int> = emptyList(),
        val baseYList: List<Float> = emptyList(),
        val oxList: List<Float> = emptyList(),
        val ozList: List<Float> = emptyList(),
    )

    private val crateVisuals = HashMap<String, CrateVisual>()
    private val trapVisuals = HashMap<String, TrapVisual>()

    /**
     * Zero-GC Filament FX pool that genuinely attaches/detaches entities from the Scene
     * instead of leaving hundreds of unculled dummy draw calls hidden at y = -50f.
     */
    private inner class ManagedFxPool(
        capacity: Int,
        geo: FilamentGeometry,
        defaultMat: com.google.android.filament.MaterialInstance,
        culling: Boolean = true,
    ) {
        val entities = IntArray(capacity)
        var activeCount = 0
            private set

        init {
            for (i in 0 until capacity) {
                val e = pool.spawnMesh(
                    fxGroup, geo, defaultMat, 0f, 0f, 0f, 1f, 1f, 1f,
                    castShadows = false, receiveShadows = false, culling = culling,
                )
                // Start detached so unused FX slots consume zero GPU draw calls
                pool.scene.removeEntity(e)
                entities[i] = e
            }
        }

        val size: Int get() = entities.size

        fun acquire(index: Int): Int {
            val e = entities[index]
            if (index >= activeCount) {
                for (k in activeCount..index) {
                    pool.scene.addEntity(entities[k])
                }
                activeCount = index + 1
            }
            return e
        }

        fun trimTo(newActiveCount: Int) {
            val clamped = newActiveCount.coerceIn(0, entities.size)
            if (clamped < activeCount) {
                for (k in clamped until activeCount) {
                    pool.scene.removeEntity(entities[k])
                }
                activeCount = clamped
            }
        }
    }

    // Pre-allocated translucent FX pools with genuine Scene attach/detach & frustum culling
    private val fxGroup = pool.createGroup()
    private val shadowQuads: ManagedFxPool
    private val beamCones: ManagedFxPool
    private val padQuads: ManagedFxPool
    private val routeSpheres: ManagedFxPool
    private val decalQuads: ManagedFxPool
    private val particleSpheres: ManagedFxPool
    private val emberSpheres: ManagedFxPool
    private val dustMotes: ManagedFxPool
    private val sleetStreaks: ManagedFxPool

    private val renderableManager = pool.engine.renderableManager
    private val aoCharMat: com.google.android.filament.MaterialInstance
    private val aoFurnMat: com.google.android.filament.MaterialInstance
    private var cachedFurnLevelId = -1
    private var cachedFurnFloor = -1
    private val cachedFurnitureCoords = ArrayList<Pair<Float, Float>>()

    init {
        val g = pool.geometries
        aoCharMat = pool.materials.getFxMaterial(0.008f, 0.011f, 0.009f, 0.80f, fadeMode = 2)
        aoFurnMat = pool.materials.getFxMaterial(0.008f, 0.011f, 0.009f, 0.68f, fadeMode = 2)
        val beamMat = pool.materials.getFxMaterial(0.84f, 0.90f, 0.94f, 0.10f, fadeMode = 1)
        val flatMat = pool.materials.getFxMaterial(0.24f, 0.86f, 0.94f, 0.30f, fadeMode = 0)
        val emberMat = pool.materials.getFxMaterial(1.0f, 0.64f, 0.16f, 0.82f, fadeMode = 0)
        val dustMat = pool.materials.getFxMaterial(0.84f, 0.88f, 0.78f, 0.32f, fadeMode = 0)
        val sleetMat = pool.materials.getFxMaterial(0.72f, 0.84f, 0.92f, 0.24f, fadeMode = 0)

        shadowQuads = ManagedFxPool(64, g.quad, aoCharMat, culling = true)
        beamCones = ManagedFxPool(4, g.beamCone, beamMat, culling = false)
        padQuads = ManagedFxPool(72, g.quad, flatMat, culling = true)
        routeSpheres = ManagedFxPool(64, g.sphere, flatMat, culling = true)
        decalQuads = ManagedFxPool(24, g.quad, flatMat, culling = true)
        particleSpheres = ManagedFxPool(48, g.sphere, flatMat, culling = true)
        emberSpheres = ManagedFxPool(14, g.sphere, emberMat, culling = true)
        dustMotes = ManagedFxPool(32, g.sphere, dustMat, culling = true)
        sleetStreaks = ManagedFxPool(110, g.cube, sleetMat, culling = true)
    }

    private fun setEntityMaterial(entity: Int, mat: com.google.android.filament.MaterialInstance) {
        val ri = renderableManager.getInstance(entity)
        if (ri != 0) renderableManager.setMaterialInstanceAt(ri, 0, mat)
    }

    fun update(
        state: GameUiState,
        effectiveMode: CameraMode,
        ultraMode: Boolean,
        timeSec: Float,
        lodScale: Float = 1.0f,
    ) {
        val floor = state.viewedFloor
        val level = state.level

        updateCrates(state, floor, timeSec)
        updateTraps(state, level, floor, timeSec)
        updateContactShadows(state, floor, effectiveMode)
        updateVolumetricFlashlights(state, floor)
        updateValidTrapPads(state, floor, timeSec)
        updatePaths(state, floor, timeSec)
        updateDecals(state, floor)
        updateParticles(state, floor)
        updateFireEmbers(level, floor, timeSec, lodScale)
        updateIndoorDustMotes(level, effectiveMode, ultraMode, timeSec, lodScale)
        updateBlizzardSleet(level, ultraMode, timeSec, lodScale)
    }

    private fun updateCrates(state: GameUiState, floor: Int, timeSec: Float) {
        val activeCrates = state.supplyCrates.filter { !it.collected && it.pos.floor == floor }
        val activeIds = HashSet<String>(activeCrates.size)
        val ws = HOUSE_WORLD_SCALE
        val cs = 1.48f
        for (crate in activeCrates) {
            activeIds.add(crate.id)
            val vis = crateVisuals.getOrPut(crate.id) { spawnCrateVisual(crate) }
            val bobY = 0.42f + sin(timeSec * 3.6f + crate.pos.x) * 0.08f
            val spin = (timeSec * 52f) % 360f
            val rad = spin * PI.toFloat() / 180f
            val c = cos(rad); val s = sin(rad)
            for (p in vis.parts) {
                val wx = vis.cx * ws + (p.ox * c + p.oz * s) * cs
                val wz = vis.cz * ws + (-p.ox * s + p.oz * c) * cs
                pool.updateTransform(p.entity, wx, bobY + p.oy * cs, wz, p.sx * cs, p.sy * cs, p.sz * cs, rotYDeg = spin + p.rotOffsetDeg)
            }
        }
        val iter = crateVisuals.entries.iterator()
        while (iter.hasNext()) {
            val (id, vis) = iter.next()
            if (id !in activeIds) {
                vis.group.clear()
                iter.remove()
            }
        }
    }

    private fun spawnCrateVisual(crate: SupplyCrate): CrateVisual {
        val g = pool.createGroup()
        val ws = HOUSE_WORLD_SCALE
        val cs = 1.48f
        val cx = crate.pos.x + 0.5f
        val cz = crate.pos.y + 0.5f
        val parts = ArrayList<CratePart>()

        // Glowing pickup pedestal ring on floor (static, above rugs)
        pool.spawnCylinder(g, cx * ws, 0.052f, cz * ws, 0.56f * cs, 0.032f, 0.56f * cs, 1.0f, 0.82f, 0.24f, emissive = 0.85f, castShadows = false)

        fun addSpinBox(ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, r: Float, gg: Float, b: Float, rotOff: Float = 0f, kind: PbrSurfaceKind = PbrSurfaceKind.SOLID, em: Float = 0f) {
            val e = pool.spawnBox(g, cx * ws + ox * cs, 0.42f + oy * cs, cz * ws + oz * cs, sx * cs, sy * cs, sz * cs, r, gg, b, kind = kind, emissive = em, beveled = true)
            parts.add(CratePart(e, ox, oy, oz, sx, sy, sz, rotOff))
        }
        fun addSpinCyl(ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, r: Float, gg: Float, b: Float, kind: PbrSurfaceKind = PbrSurfaceKind.SOLID, em: Float = 0f) {
            val e = pool.spawnCylinder(g, cx * ws + ox * cs, 0.42f + oy * cs, cz * ws + oz * cs, sx * cs, sy * cs, sz * cs, r, gg, b, kind = kind, emissive = em)
            parts.add(CratePart(e, ox, oy, oz, sx, sy, sz))
        }
        fun addSpinSph(ox: Float, oy: Float, oz: Float, sx: Float, sy: Float, sz: Float, r: Float, gg: Float, b: Float, kind: PbrSurfaceKind = PbrSurfaceKind.SOLID, em: Float = 0f) {
            val e = pool.spawnSphere(g, cx * ws + ox * cs, 0.42f + oy * cs, cz * ws + oz * cs, sx * cs, sy * cs, sz * cs, r, gg, b, kind = kind, emissive = em)
            parts.add(CratePart(e, ox, oy, oz, sx, sy, sz))
        }

        when (crate.craftItem) {
            TrapType.LEGO_BRICKS -> {
                addSpinBox(0f, 0f, 0f, 0.40f, 0.26f, 0.34f, 0.96f, 0.76f, 0.14f, em = 0.20f)
                addSpinBox(0f, 0.15f, 0f, 0.43f, 0.05f, 0.37f, 0.90f, 0.16f, 0.20f)
                addSpinBox(-0.09f, 0.21f, -0.04f, 0.14f, 0.07f, 0.10f, 0.14f, 0.52f, 0.92f, rotOff = 22f)
                addSpinBox(0.09f, 0.22f, 0.05f, 0.14f, 0.07f, 0.10f, 0.16f, 0.72f, 0.34f, rotOff = -18f)
            }
            TrapType.LAUNDRY_IRON -> {
                addSpinBox(0f, -0.04f, 0f, 0.28f, 0.05f, 0.42f, 0.90f, 0.94f, 0.98f, kind = PbrSurfaceKind.METAL, em = 0.22f)
                addSpinBox(0f, 0.04f, -0.02f, 0.25f, 0.11f, 0.34f, 0.18f, 0.70f, 0.54f)
                addSpinBox(0f, 0.14f, 0f, 0.08f, 0.06f, 0.26f, 0.12f, 0.14f, 0.18f)
                addSpinSph(0f, 0.10f, 0f, 0.07f, 0.04f, 0.07f, 0.96f, 0.24f, 0.22f, em = 0.30f)
            }
            TrapType.SWINGING_PAINT_CAN -> {
                addSpinCyl(0f, 0.04f, 0f, 0.30f, 0.34f, 0.30f, 0.86f, 0.90f, 0.94f, kind = PbrSurfaceKind.METAL)
                addSpinCyl(0f, 0.04f, 0f, 0.315f, 0.14f, 0.315f, 0.92f, 0.18f, 0.22f, em = 0.28f)
                addSpinCyl(0f, 0.23f, 0f, 0.24f, 0.05f, 0.24f, 0.84f, 0.70f, 0.42f)
            }
            TrapType.HOT_DOORKNOB -> {
                addSpinBox(0f, 0f, 0f, 0.14f, 0.10f, 0.38f, 0.20f, 0.22f, 0.26f, kind = PbrSurfaceKind.METAL)
                addSpinCyl(0f, 0.06f, 0f, 0.26f, 0.06f, 0.26f, 1.0f, 0.38f, 0.10f, em = 1.10f)
            }
            TrapType.BLOWTORCH_DOOR -> {
                addSpinCyl(0f, 0.06f, 0f, 0.18f, 0.38f, 0.18f, 0.14f, 0.50f, 0.88f, kind = PbrSurfaceKind.METAL)
                addSpinCyl(0f, 0.28f, 0f, 0.065f, 0.12f, 0.065f, 0.94f, 0.76f, 0.26f, kind = PbrSurfaceKind.METAL, em = 0.35f)
            }
            TrapType.GLASS_ORNAMENTS -> {
                addSpinBox(0f, -0.02f, 0f, 0.40f, 0.16f, 0.40f, 0.14f, 0.50f, 0.28f)
                addSpinSph(-0.09f, 0.11f, -0.09f, 0.15f, 0.15f, 0.15f, 0.94f, 0.20f, 0.24f, kind = PbrSurfaceKind.METAL, em = 0.42f)
                addSpinSph(0.09f, 0.11f, 0.09f, 0.15f, 0.15f, 0.15f, 1.0f, 0.78f, 0.20f, kind = PbrSurfaceKind.METAL, em = 0.42f)
                addSpinSph(-0.09f, 0.11f, 0.09f, 0.15f, 0.15f, 0.15f, 0.24f, 0.80f, 0.96f, kind = PbrSurfaceKind.METAL, em = 0.42f)
                addSpinSph(0.09f, 0.11f, -0.09f, 0.15f, 0.15f, 0.15f, 0.20f, 0.76f, 0.44f, kind = PbrSurfaceKind.METAL, em = 0.42f)
            }
            TrapType.MICRO_MACHINES -> {
                addSpinBox(0f, -0.02f, 0f, 0.42f, 0.14f, 0.30f, 0.18f, 0.36f, 0.70f)
                addSpinBox(-0.09f, 0.09f, 0f, 0.16f, 0.07f, 0.10f, 0.94f, 0.20f, 0.22f, rotOff = 15f)
                addSpinBox(0.09f, 0.09f, 0f, 0.16f, 0.07f, 0.10f, 0.98f, 0.78f, 0.16f, rotOff = -12f)
            }
            TrapType.TAR_AND_FEATHERS -> {
                addSpinBox(0f, 0.04f, 0f, 0.34f, 0.34f, 0.14f, 0.22f, 0.60f, 0.74f, kind = PbrSurfaceKind.METAL)
                val c = pool.spawnCushion(g, cx * ws, 0.42f + 0.24f * cs, cz * ws, 0.30f * cs, 0.14f * cs, 0.24f * cs, 0.96f, 0.96f, 0.98f)
                parts.add(CratePart(c, 0f, 0.24f, 0f, 0.30f, 0.14f, 0.24f))
            }
            TrapType.GANGSTER_DECOY -> {
                addSpinBox(0f, 0.04f, 0f, 0.42f, 0.28f, 0.26f, 0.44f, 0.25f, 0.14f, kind = PbrSurfaceKind.MAHOGANY)
                addSpinBox(0f, 0.05f, 0.135f, 0.28f, 0.20f, 0.02f, 0.32f, 0.88f, 1.0f, em = 0.95f)
            }
            null -> {
                addSpinBox(0f, 0f, 0f, 0.44f, 0.30f, 0.32f, 0.84f, 0.20f, 0.22f, em = 0.18f)
                addSpinBox(0f, 0.02f, 0f, 0.46f, 0.06f, 0.34f, 0.96f, 0.78f, 0.24f, kind = PbrSurfaceKind.METAL, em = 0.38f)
            }
        }
        return CrateVisual(g, parts, cx, cz)
    }

    private fun stairStepElevation(tile: TileType, localOffsetZ: Float): Float = when (tile) {
        TileType.STAIRS_UP -> (((localOffsetZ + 0.5f) * 6f).toInt().coerceIn(0, 5) + 1) * 0.14f + 0.032f
        TileType.STAIRS_DOWN -> (6 - ((localOffsetZ + 0.5f) * 6f).toInt().coerceIn(0, 5)) * 0.14f + 0.032f
        else -> 0f
    }

    private fun updateTraps(state: GameUiState, level: LevelConfig, floor: Int, timeSec: Float) {
        val activeTraps = state.traps.filter { it.pos.floor == floor }
        val activeIds = HashSet<String>(activeTraps.size)
        for (trap in activeTraps) {
            activeIds.add(trap.id)
            val vis = trapVisuals.getOrPut(trap.id) { spawnTrapVisual(level, trap) }
            animateTrapVisual(vis, trap, timeSec)
        }
        val iter = trapVisuals.entries.iterator()
        while (iter.hasNext()) {
            val (id, vis) = iter.next()
            if (id !in activeIds) {
                vis.group.clear()
                iter.remove()
            }
        }
    }

    private fun spawnTrapVisual(level: LevelConfig, trap: PlacedTrap): TrapVisual {
        val g = pool.createGroup(HOUSE_WORLD_SCALE)
        val cx = trap.pos.x + 0.5f
        val cz = trap.pos.y + 0.5f
        val tile = level.tileAt(trap.pos)
        val anim = ArrayList<Int>()
        val baseY = ArrayList<Float>()
        val oxL = ArrayList<Float>()
        val ozL = ArrayList<Float>()

        when (trap.type) {
            TrapType.LEGO_BRICKS -> {
                val bricks = listOf(
                    Triple(-0.24f, -0.30f, Triple(0.92f, 0.16f, 0.20f)),
                    Triple(0.18f, -0.22f, Triple(0.99f, 0.80f, 0.14f)),
                    Triple(-0.06f, -0.04f, Triple(0.12f, 0.50f, 0.92f)),
                    Triple(-0.22f, 0.14f, Triple(0.14f, 0.68f, 0.34f)),
                    Triple(0.22f, 0.18f, Triple(0.92f, 0.16f, 0.20f)),
                    Triple(0.02f, 0.32f, Triple(0.99f, 0.80f, 0.14f)),
                )
                bricks.forEachIndexed { idx, (ox, oz, col) ->
                    val rot = idx * 37f - 24f
                    val elev = stairStepElevation(tile, oz) + 0.042f
                    val e = pool.spawnBox(g, cx + ox, elev, cz + oz, 0.18f, 0.068f, 0.115f, col.first, col.second, col.third, rotYDeg = rot, shininess = 90f, beveled = true)
                    anim.add(e); baseY.add(elev); oxL.add(ox); ozL.add(oz)
                }
            }
            TrapType.HOT_DOORKNOB -> {
                pool.spawnBox(g, cx, 0.44f, cz - 0.10f, 0.22f, 0.46f, 0.06f, 0.78f, 0.30f, 0.12f, kind = PbrSurfaceKind.METAL, emissive = 0.55f, beveled = true)
                pool.spawnCylinder(g, cx, 0.56f, cz + 0.02f, 0.09f, 0.20f, 0.09f, 0.96f, 0.30f, 0.10f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL, emissive = 0.85f)
                pool.spawnSphere(g, cx, 0.56f, cz + 0.10f, 0.24f, 0.24f, 0.20f, 1.0f, 0.42f, 0.12f, kind = PbrSurfaceKind.METAL, emissive = 1.25f, shininess = 88f)
                pool.spawnCylinder(g, cx, 0.26f, cz, 0.06f, 0.42f, 0.06f, 0.92f, 0.26f, 0.14f, emissive = 0.65f)
                pool.spawnBox(g, cx, 0.14f, cz, 0.24f, 0.06f, 0.14f, 0.22f, 0.24f, 0.28f, kind = PbrSurfaceKind.METAL, beveled = true)
            }
            TrapType.MICRO_MACHINES -> {
                val cars = listOf(
                    Triple(-0.22f, -0.22f, Triple(0.92f, 0.20f, 0.24f)),
                    Triple(0.19f, -0.10f, Triple(0.98f, 0.76f, 0.20f)),
                    Triple(-0.08f, 0.14f, Triple(0.24f, 0.80f, 0.96f)),
                    Triple(0.23f, 0.26f, Triple(0.20f, 0.74f, 0.44f)),
                )
                cars.forEachIndexed { idx, (ox, oz, col) ->
                    val rot = idx * 44f - 18f
                    val elev = stairStepElevation(tile, oz)
                    pool.spawnBox(g, cx + ox, elev + 0.075f, cz + oz, 0.24f, 0.065f, 0.13f, col.first, col.second, col.third, rotYDeg = rot, shininess = 84f, beveled = true)
                    pool.spawnBox(g, cx + ox, elev + 0.13f, cz + oz, 0.12f, 0.055f, 0.105f, 0.20f, 0.28f, 0.36f, rotYDeg = rot, kind = PbrSurfaceKind.GLASS, shininess = 90f, beveled = true)
                }
            }
            TrapType.GLASS_ORNAMENTS -> {
                val bulbs = listOf(
                    Triple(-0.20f, -0.16f, Triple(0.18f, 0.78f, 0.46f)),
                    Triple(0.18f, -0.12f, Triple(0.94f, 0.22f, 0.28f)),
                    Triple(0.02f, 0.18f, Triple(0.98f, 0.78f, 0.22f)),
                    Triple(-0.18f, 0.16f, Triple(0.28f, 0.82f, 0.98f)),
                )
                for ((ox, oz, col) in bulbs) {
                    pool.spawnSphere(g, cx + ox, 0.10f, cz + oz, 0.18f, 0.18f, 0.18f, col.first, col.second, col.third, kind = PbrSurfaceKind.METAL, emissive = 0.40f, shininess = 92f)
                    pool.spawnCylinder(g, cx + ox, 0.20f, cz + oz, 0.055f, 0.04f, 0.055f, 0.96f, 0.78f, 0.28f, kind = PbrSurfaceKind.METAL, shininess = 88f, castShadows = false)
                }
            }
            TrapType.SWINGING_PAINT_CAN -> {
                pool.spawnBox(g, cx, 1.54f, cz, 0.88f, 0.08f, 0.14f, 0.46f, 0.28f, 0.16f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                val rope = pool.spawnCylinder(g, cx, 1.04f, cz, 0.036f, 0.88f, 0.036f, 0.84f, 0.70f, 0.44f)
                val body = pool.spawnCylinder(g, cx, 0.60f, cz, 0.30f, 0.34f, 0.30f, 0.86f, 0.90f, 0.94f, kind = PbrSurfaceKind.METAL, shininess = 88f)
                val label = pool.spawnCylinder(g, cx, 0.60f, cz, 0.315f, 0.13f, 0.315f, 0.92f, 0.20f, 0.22f, emissive = 0.32f)
                val rim = pool.spawnCylinder(g, cx, 0.77f, cz, 0.32f, 0.03f, 0.32f, 0.94f, 0.96f, 0.98f, kind = PbrSurfaceKind.METAL, shininess = 90f)
                anim.addAll(listOf(rope, body, label, rim))
            }
            TrapType.TAR_AND_FEATHERS -> {
                pool.spawnCylinder(g, cx - 0.05f, 0.022f, cz, 0.76f, 0.035f, 0.66f, 0.07f, 0.08f, 0.11f, shininess = 94f, castShadows = false)
                pool.spawnCylinder(g, cx + 0.10f, 0.028f, cz + 0.16f, 0.34f, 0.025f, 0.28f, 0.09f, 0.10f, 0.13f, shininess = 94f, castShadows = false)
                pool.spawnCylinder(g, cx + 0.28f, 0.05f, cz - 0.20f, 0.22f, 0.06f, 0.22f, 0.18f, 0.44f, 0.54f, kind = PbrSurfaceKind.METAL)
                pool.spawnCylinder(g, cx + 0.28f, 0.19f, cz - 0.20f, 0.055f, 0.24f, 0.055f, 0.80f, 0.84f, 0.88f, kind = PbrSurfaceKind.METAL, shininess = 86f)
                pool.spawnCylinder(g, cx + 0.31f, 0.36f, cz - 0.20f, 0.16f, 0.16f, 0.16f, 0.22f, 0.56f, 0.68f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL)
                val b1 = pool.spawnBox(g, cx + 0.22f, 0.36f, cz - 0.20f, 0.035f, 0.36f, 0.085f, 0.92f, 0.96f, 1.0f, kind = PbrSurfaceKind.METAL, shininess = 84f)
                val b2 = pool.spawnBox(g, cx + 0.22f, 0.36f, cz - 0.20f, 0.035f, 0.085f, 0.36f, 0.92f, 0.96f, 1.0f, kind = PbrSurfaceKind.METAL, shininess = 84f)
                pool.spawnSphere(g, cx + 0.20f, 0.36f, cz - 0.20f, 0.08f, 0.08f, 0.08f, 0.92f, 0.74f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 88f)
                pool.spawnCushion(g, cx - 0.28f, 0.16f, cz - 0.24f, 0.26f, 0.20f, 0.22f, 0.94f, 0.94f, 0.96f)
                anim.addAll(listOf(b1, b2))
            }
            TrapType.BLOWTORCH_DOOR -> {
                pool.spawnBox(g, cx + 0.12f, 0.86f, cz, 0.10f, 0.34f, 0.16f, 0.24f, 0.26f, 0.30f, kind = PbrSurfaceKind.METAL, beveled = true)
                pool.spawnCylinder(g, cx + 0.02f, 0.82f, cz, 0.18f, 0.38f, 0.18f, 0.14f, 0.48f, 0.84f, rotZDeg = 42f, kind = PbrSurfaceKind.METAL, shininess = 80f)
                pool.spawnCylinder(g, cx - 0.12f, 0.94f, cz, 0.065f, 0.16f, 0.065f, 0.94f, 0.76f, 0.26f, rotZDeg = 42f, kind = PbrSurfaceKind.METAL, shininess = 88f)
                val fl = pool.spawnCone(g, cx - 0.16f, 0.92f, cz, 0.22f, 0.40f, 0.22f, 1.0f, 0.56f, 0.12f, emissive = 1.35f)
                pool.spawnSphere(g, cx - 0.16f, 0.98f, cz, 0.14f, 0.14f, 0.14f, 0.38f, 0.90f, 1.0f, emissive = 1.45f)
                anim.add(fl)
            }
            TrapType.GANGSTER_DECOY -> {
                for (lx in listOf(-0.20f, 0.20f)) {
                    for (lz in listOf(-0.14f, 0.14f)) {
                        pool.spawnCylinder(g, cx + lx, 0.09f, cz + lz, 0.04f, 0.18f, 0.04f, 0.36f, 0.21f, 0.11f, kind = PbrSurfaceKind.MAHOGANY)
                    }
                }
                pool.spawnBox(g, cx, 0.36f, cz, 0.56f, 0.40f, 0.38f, 0.46f, 0.27f, 0.15f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
                pool.spawnBox(g, cx - 0.05f, 0.37f, cz + 0.18f, 0.39f, 0.31f, 0.03f, 0.12f, 0.14f, 0.16f, beveled = true)
                pool.spawnBox(g, cx - 0.05f, 0.37f, cz + 0.195f, 0.34f, 0.26f, 0.025f, 0.36f, 0.88f, 1.0f, emissive = 1.15f)
                pool.spawnCylinder(g, cx - 0.10f, 0.68f, cz, 0.022f, 0.28f, 0.022f, 0.86f, 0.90f, 0.94f, rotZDeg = 28f, kind = PbrSurfaceKind.METAL, shininess = 88f, castShadows = false)
                pool.spawnCylinder(g, cx + 0.10f, 0.68f, cz, 0.022f, 0.28f, 0.022f, 0.86f, 0.90f, 0.94f, rotZDeg = -28f, kind = PbrSurfaceKind.METAL, shininess = 88f, castShadows = false)
            }
            TrapType.LAUNDRY_IRON -> {
                val cord = pool.spawnCylinder(g, cx, 1.54f, cz, 0.028f, 0.36f, 0.028f, 0.84f, 0.84f, 0.86f)
                val plate = pool.spawnBox(g, cx, 1.28f, cz, 0.32f, 0.05f, 0.46f, 0.88f, 0.92f, 0.96f, kind = PbrSurfaceKind.METAL, shininess = 94f, beveled = true)
                val body = pool.spawnBox(g, cx, 1.36f, cz - 0.02f, 0.28f, 0.12f, 0.38f, 0.72f, 0.80f, 0.86f, kind = PbrSurfaceKind.METAL, shininess = 80f, beveled = true)
                val handle = pool.spawnBox(g, cx, 1.48f, cz, 0.08f, 0.07f, 0.28f, 0.16f, 0.64f, 0.44f, beveled = true)
                anim.addAll(listOf(cord, plate, body, handle))
            }
        }
        return TrapVisual(g, trap.type, cx, cz, anim, baseY, oxL, ozL)
    }

    private fun animateTrapVisual(vis: TrapVisual, trap: PlacedTrap, timeSec: Float) {
        val ws = HOUSE_WORLD_SCALE
        when (vis.type) {
            TrapType.LEGO_BRICKS -> {
                val pop = if (trap.triggerFlashSec > 0f) abs(sin(trap.triggerFlashSec * 14f)) * 0.14f else 0f
                if (pop > 0.001f) {
                    vis.animEntities.forEachIndexed { idx, e ->
                        val rot = idx * 37f - 24f + pop * 140f
                        val by = vis.baseYList[idx] + pop * (0.6f + (idx % 3) * 0.25f)
                        pool.updateTransformScaled(e, ws, vis.cx + vis.oxList[idx], by, vis.cz + vis.ozList[idx], 0.18f, 0.068f, 0.115f, rotYDeg = rot)
                    }
                }
            }
            TrapType.SWINGING_PAINT_CAN -> {
                val impactBoost = (trap.triggerFlashSec / 1.15f).coerceIn(0f, 1f)
                val swingAmp = 0.34f + impactBoost * 0.96f
                val swingFreq = if (impactBoost > 0f) 11.5f else 3.2f
                val swingRad = sin(timeSec * swingFreq) * swingAmp
                val ropeLen = 0.88f
                val canX = vis.cx + sin(swingRad) * ropeLen
                val canY = 1.48f - cos(swingRad) * ropeLen
                val swingDeg = -(swingRad * 180f / PI.toFloat())
                pool.updateTransformScaled(vis.animEntities[0], ws, (vis.cx + canX) * 0.5f, (1.48f + canY) * 0.5f, vis.cz, 0.036f, ropeLen, 0.036f, rotZDeg = swingDeg)
                pool.updateTransformScaled(vis.animEntities[1], ws, canX, canY, vis.cz, 0.30f, 0.34f, 0.30f, rotZDeg = swingDeg * 0.85f)
                pool.updateTransformScaled(vis.animEntities[2], ws, canX, canY, vis.cz, 0.315f, 0.13f, 0.315f, rotZDeg = swingDeg * 0.85f)
                pool.updateTransformScaled(vis.animEntities[3], ws, canX, canY + 0.17f, vis.cz, 0.32f, 0.03f, 0.32f)
            }
            TrapType.TAR_AND_FEATHERS -> {
                val spin = (timeSec * 560f) % 360f
                pool.updateTransformScaled(vis.animEntities[0], ws, vis.cx + 0.22f, 0.36f, vis.cz - 0.20f, 0.035f, 0.36f, 0.085f, rotXDeg = spin)
                pool.updateTransformScaled(vis.animEntities[1], ws, vis.cx + 0.22f, 0.36f, vis.cz - 0.20f, 0.035f, 0.085f, 0.36f, rotXDeg = spin)
            }
            TrapType.BLOWTORCH_DOOR -> {
                val flameLen = 0.40f + sin(timeSec * 24f) * 0.09f
                pool.updateTransformScaled(vis.animEntities[0], ws, vis.cx - 0.16f, 0.92f, vis.cz, 0.22f, flameLen, 0.22f)
            }
            TrapType.LAUNDRY_IRON -> {
                val hangY = if (trap.triggerFlashSec > 0f) {
                    val elapsed = (1.15f - trap.triggerFlashSec).coerceAtLeast(0f)
                    val dropT = (elapsed / 0.24f).coerceIn(0f, 1f)
                    val bounce = if (dropT >= 1f) abs(sin((elapsed - 0.24f) * 14f)) * 0.12f * (trap.triggerFlashSec / 0.9f) else 0f
                    1.40f - (dropT * dropT) * 1.16f + bounce
                } else {
                    1.34f + sin(timeSec * 2.5f) * 0.045f
                }
                val cordLen = (1.72f - hangY).coerceAtLeast(0.12f)
                pool.updateTransformScaled(vis.animEntities[0], ws, vis.cx, hangY + cordLen * 0.5f, vis.cz, 0.028f, cordLen, 0.028f)
                pool.updateTransformScaled(vis.animEntities[1], ws, vis.cx, hangY - 0.06f, vis.cz, 0.32f, 0.05f, 0.46f)
                pool.updateTransformScaled(vis.animEntities[2], ws, vis.cx, hangY + 0.02f, vis.cz - 0.02f, 0.28f, 0.12f, 0.38f)
                pool.updateTransformScaled(vis.animEntities[3], ws, vis.cx, hangY + 0.14f, vis.cz, 0.08f, 0.07f, 0.28f)
            }
            else -> Unit
        }
    }

    private fun ensureFurnitureCache(level: LevelConfig, floor: Int) {
        if (cachedFurnLevelId == level.id && cachedFurnFloor == floor) return
        cachedFurnLevelId = level.id
        cachedFurnFloor = floor
        cachedFurnitureCoords.clear()
        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                if (level.tileAt(x, y, floor) == TileType.FURNITURE_BLOCK) {
                    cachedFurnitureCoords.add((x + 0.5f) to (y + 0.5f))
                }
            }
        }
    }

    private fun shadowElevationAt(level: LevelConfig, floor: Int, gridX: Float, gridZ: Float): Float {
        val gx = floor(gridX.toDouble()).toInt()
        val gz = floor(gridZ.toDouble()).toInt()
        // Enlarged Persian rugs top out at y = 0.020f * HOUSE_WORLD_SCALE (0.042m); stay cleanly above!
        return if (level.tileAt(gx, gz, floor) == TileType.FLOOR_RUG) {
            0.020f * HOUSE_WORLD_SCALE + 0.008f
        } else {
            0.010f
        }
    }

    /**
     * Readable, grounded soft contact AO shadows under characters (Kevin, Harry, Marv),
     * all hiding spots, all furniture blocks, and supply crates — cleanly above rugs.
     */
    private fun updateContactShadows(state: GameUiState, floor: Int, effectiveMode: CameraMode) {
        val level = state.level
        ensureFurnitureCache(level, floor)
        val ws = HOUSE_WORLD_SCALE
        var idx = 0

        // 1. Kevin grounded contact AO shadow (1:1 human scale)
        if (state.kevin.pos.floor == floor && state.kevin.hidingSpotId == null && effectiveMode != CameraMode.FIRST_PERSON && idx < shadowQuads.size) {
            val s = if (state.kevin.isSneaking) 0.92f else 0.82f
            val y = shadowElevationAt(level, floor, state.kevin.pos.x, state.kevin.pos.y)
            val e = shadowQuads.acquire(idx++)
            setEntityMaterial(e, aoCharMat)
            pool.updateTransform(e, state.kevin.pos.x * ws, y, state.kevin.pos.y * ws, s, 1f, s)
        }

        // 2. Bandits (Harry & Marv) grounded contact AO shadows (1:1 human scale)
        for (b in state.bandits) {
            if (b.pos.floor != floor || idx >= shadowQuads.size) continue
            val s = when {
                b.alertState == BanditAlertState.DEFEATED -> 1.48f
                b.identity == BanditIdentity.MARV -> 1.12f
                else -> 1.00f
            }
            val y = shadowElevationAt(level, floor, b.pos.x, b.pos.y)
            val e = shadowQuads.acquire(idx++)
            setEntityMaterial(e, aoCharMat)
            pool.updateTransform(e, b.pos.x * ws, y, b.pos.y * ws, s, 1f, s)
        }

        // 3. Hiding spots (closets, beds, Christmas trees, laundry hampers)
        for (spot in level.hidingSpots) {
            if (spot.pos.floor != floor || idx >= shadowQuads.size) continue
            val cx = spot.pos.x + 0.5f
            val cz = spot.pos.y + 0.5f
            val (sx, sz) = when (spot.type) {
                HidingSpotType.CLOSET -> 1.06f to 0.96f
                HidingSpotType.BED -> 1.08f to 1.10f
                HidingSpotType.CHRISTMAS_TREE -> 1.14f to 1.14f
                HidingSpotType.LAUNDRY_HAMPER -> 0.84f to 0.84f
            }
            val y = shadowElevationAt(level, floor, cx, cz)
            val e = shadowQuads.acquire(idx++)
            setEntityMaterial(e, aoFurnMat)
            pool.updateTransform(e, cx * ws, y, cz * ws, sx * ws, 1f, sz * ws)
        }

        // 4. Static floor furniture blocks
        for ((fx, fz) in cachedFurnitureCoords) {
            if (idx >= shadowQuads.size) break
            val y = shadowElevationAt(level, floor, fx, fz)
            val e = shadowQuads.acquire(idx++)
            setEntityMaterial(e, aoFurnMat)
            pool.updateTransform(e, fx * ws, y, fz * ws, 1.16f * ws, 1f, 1.16f * ws)
        }

        // 5. Uncollected supply crates
        for (c in state.supplyCrates) {
            if (c.collected || c.pos.floor != floor || idx >= shadowQuads.size) continue
            val cx = c.pos.x + 0.5f
            val cz = c.pos.y + 0.5f
            val y = shadowElevationAt(level, floor, cx, cz)
            val e = shadowQuads.acquire(idx++)
            setEntityMaterial(e, aoFurnMat)
            pool.updateTransform(e, cx * ws, y, cz * ws, 0.92f, 1f, 0.92f)
        }

        shadowQuads.trimTo(idx)
    }

    private fun raycastBeamLength(
        level: LevelConfig,
        floor: Int,
        ox: Float,
        oz: Float,
        dx: Float,
        dz: Float,
        maxLen: Float,
    ): Float {
        var dist = 0.25f
        val step = 0.14f
        while (dist < maxLen) {
            val px = ox + dx * dist
            val pz = oz + dz * dist
            val gx = kotlin.math.floor(px.toDouble()).toInt()
            val gz = kotlin.math.floor(pz.toDouble()).toInt()
            val tile = level.tileAt(gx, gz, floor)
            if (tile == TileType.WALL || tile == TileType.FURNITURE_BLOCK || tile == TileType.EXTERIOR_SNOW) {
                return (dist - 0.12f).coerceAtLeast(0.45f)
            }
            dist += step
        }
        return maxLen
    }

    private fun updateVolumetricFlashlights(state: GameUiState, floor: Int) {
        val ws = HOUSE_WORLD_SCALE
        var idx = 0
        for (b in state.bandits) {
            if (b.pos.floor != floor || b.alertState == BanditAlertState.DEFEATED || b.alertState == BanditAlertState.STUNNED) continue
            if (idx >= beamCones.size) break
            val e = beamCones.acquire(idx++)
            val blindFactor = if (b.blindTimerSec > 0f) 0.35f else 1f
            val maxLen = b.identity.visionRange * blindFactor
            val facing = b.visualFacingRad
            val dx = cos(facing); val dz = sin(facing)
            val yawDeg = -(facing * 180f / PI.toFloat())
            val lampY = if (b.identity == BanditIdentity.HARRY) 1.08f else 1.20f
            val gridOriginX = b.pos.x + dx * 0.22f + dz * 0.10f
            val gridOriginZ = b.pos.y + dz * 0.22f - dx * 0.10f
            val clippedLen = raycastBeamLength(state.level, floor, gridOriginX, gridOriginZ, dx, dz, maxLen) * ws
            val originX = b.pos.x * ws + dx * 0.42f + dz * 0.19f
            val originZ = b.pos.y * ws + dz * 0.42f - dx * 0.19f
            val (r, g, bl) = when (b.alertState) {
                BanditAlertState.CHASING -> Triple(0.92f, 0.22f, 0.20f)
                BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> Triple(0.96f, 0.70f, 0.26f)
                else -> Triple(0.84f, 0.92f, 1.0f)
            }
            val alpha = when (b.alertState) {
                BanditAlertState.CHASING -> 0.12f
                BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> 0.105f
                else -> 0.085f
            }
            setEntityMaterial(e, pool.materials.getFxMaterial(r, g, bl, alpha, fadeMode = 1))
            pool.updateTransform(
                e,
                originX,
                lampY,
                originZ,
                clippedLen,
                0.95f,
                clippedLen * 0.62f,
                rotYDeg = yawDeg,
                rotZDeg = -7f,
            )
        }
        beamCones.trimTo(idx)
    }

    private fun updateValidTrapPads(state: GameUiState, floor: Int, timeSec: Float) {
        val ws = HOUSE_WORLD_SCALE
        var idx = 0
        val selected = state.selectedTrap
        if (selected != null && (state.phase == GamePhase.PREP || state.phase == GamePhase.PLAYING)) {
            val valid = TrapRules.getValidTilesForFloor(state.level, floor, selected, state.traps)
            val pulse = 0.24f + sin(timeSec * 5f) * 0.10f
            val col = selected.accentColor
            val mat = pool.materials.getFxMaterial(col.red, col.green, col.blue, pulse, fadeMode = 0)
            for (pos in valid) {
                if (idx >= padQuads.size) break
                val e = padQuads.acquire(idx++)
                setEntityMaterial(e, mat)
                pool.updateTransform(e, (pos.x + 0.5f) * ws, 0.056f, (pos.y + 0.5f) * ws, 0.86f * ws, 1f, 0.86f * ws)
            }
        }
        padQuads.trimTo(idx)
    }

    private fun updatePaths(state: GameUiState, floor: Int, timeSec: Float) {
        val ws = HOUSE_WORLD_SCALE
        var idx = 0
        if (state.phase == GamePhase.PREP) {
            state.patrolPreviews.forEach { (id, route) ->
                val isHarry = id == "harry"
                val mat = pool.materials.getFxMaterial(
                    if (isHarry) 0.98f else 0.28f,
                    if (isHarry) 0.74f else 0.80f,
                    if (isHarry) 0.26f else 0.96f,
                    0.34f,
                    fadeMode = 0,
                )
                route.forEachIndexed { stepIdx, p ->
                    if (p.floor == floor && idx < routeSpheres.size) {
                        val e = routeSpheres.acquire(idx++)
                        val s = (0.15f + sin(timeSec * 6f - stepIdx * 0.5f) * 0.03f) * ws
                        setEntityMaterial(e, mat)
                        pool.updateTransform(e, (p.x + 0.5f) * ws, 0.18f, (p.y + 0.5f) * ws, s, s, s)
                    }
                }
            }
        }
        val moveMat = pool.materials.getFxMaterial(0.30f, 0.86f, 1.0f, 0.55f, fadeMode = 0)
        for (p in state.kevin.movePath) {
            if (p.floor == floor && idx < routeSpheres.size) {
                val e = routeSpheres.acquire(idx++)
                setEntityMaterial(e, moveMat)
                val s = 0.26f
                pool.updateTransform(e, (p.x + 0.5f) * ws, 0.18f, (p.y + 0.5f) * ws, s, s, s)
            }
        }
        routeSpheres.trimTo(idx)
    }

    private fun updateDecals(state: GameUiState, floor: Int) {
        val ws = HOUSE_WORLD_SCALE
        var idx = 0
        for (d in state.decals) {
            if (d.floor != floor || idx >= decalQuads.size) continue
            val e = decalQuads.acquire(idx++)
            val mat = when (d.kind) {
                DecalKind.PAINT_SPLATTER -> pool.materials.getFxMaterial(0.88f, 0.16f, 0.20f, 0.76f)
                DecalKind.SCORCH_MARK -> pool.materials.getFxMaterial(0.08f, 0.08f, 0.10f, 0.74f)
                DecalKind.GLASS_BITS -> pool.materials.getFxMaterial(0.35f, 0.90f, 0.75f, 0.70f)
                DecalKind.FEATHER_PILE -> pool.materials.getFxMaterial(0.96f, 0.98f, 1.0f, 0.74f)
            }
            setEntityMaterial(e, mat)
            pool.updateTransform(e, d.x * ws, 0.052f, d.y * ws, d.radius * 1.6f * ws, 1f, d.radius * 1.6f * ws, rotYDeg = d.seed * 31f)
        }
        decalQuads.trimTo(idx)
    }

    private fun updateParticles(state: GameUiState, floor: Int) {
        val ws = HOUSE_WORLD_SCALE
        var idx = 0
        for (p in state.particles) {
            if (p.floor != floor || idx >= particleSpheres.size) continue
            val e = particleSpheres.acquire(idx++)
            val prog = (p.age / p.maxAge).coerceIn(0f, 1f)
            val py = when (p.kind) {
                ParticleKind.SMOKE -> 0.55f + prog * 1.9f
                ParticleKind.FEATHER -> 1.15f * (1f - prog * 0.65f)
                else -> 0.70f + sin(prog * PI.toFloat()) * 1.05f
            }
            val s = p.size * 2.8f
            setEntityMaterial(e, pool.materials.getFxMaterial(p.color.red, p.color.green, p.color.blue, (1f - prog) * 0.85f))
            pool.updateTransform(e, p.x * ws, py, p.y * ws, s, s, s, rotYDeg = p.rotation)
        }
        particleSpheres.trimTo(idx)
    }

    private fun updateFireEmbers(level: LevelConfig, floor: Int, timeSec: Float, lodScale: Float) {
        val fp = if (floor == 0) level.fireplacePos else null
        if (fp == null) {
            emberSpheres.trimTo(0)
            return
        }
        val ws = HOUSE_WORLD_SCALE
        val count = (emberSpheres.size * lodScale).toInt().coerceIn(4, emberSpheres.size)
        for (i in 0 until count) {
            val e = emberSpheres.acquire(i)
            val phase = ((timeSec * (0.45f + (i % 3) * 0.14f) + i * 0.19f) % 1f)
            val ex = (fp.first + 0.26f + sin(timeSec * 3.5f + i * 2.1f) * 0.12f) * ws
            val ey = (0.18f + phase * 1.15f) * ws
            val ez = (fp.second + cos(timeSec * 2.8f + i * 1.7f) * 0.24f) * ws
            val s = 0.052f * (1f - phase * 0.45f)
            pool.updateTransform(e, ex, ey, ez, s, s, s)
        }
        emberSpheres.trimTo(count)
    }

    private fun updateIndoorDustMotes(
        level: LevelConfig,
        effectiveMode: CameraMode,
        ultraMode: Boolean,
        timeSec: Float,
        lodScale: Float,
    ) {
        if (effectiveMode == CameraMode.OVERVIEW) {
            dustMotes.trimTo(0)
            return
        }
        val ws = HOUSE_WORLD_SCALE
        val baseCount = if (ultraMode) dustMotes.size else 16
        val count = (baseCount * lodScale).toInt().coerceIn(6, dustMotes.size)
        val minX = 1.6f * ws
        val spanX = ((level.gridWidth - 3.2f) * ws).coerceAtLeast(4f)
        val minZ = 1.6f * ws
        val spanZ = ((level.gridHeight - 3.2f) * ws).coerceAtLeast(4f)
        for (i in 0 until count) {
            val e = dustMotes.acquire(i)
            val baseX = minX + ((i * 197 + 43) % 1000) / 1000f * spanX
            val baseZ = minZ + ((i * 353 + 89) % 1000) / 1000f * spanZ
            val baseY = 0.55f + ((i * 131 + 17) % 1000) / 1000f * 2.45f
            val driftX = baseX + sin(timeSec * (0.32f + (i % 5) * 0.06f) + i * 1.3f) * 0.45f
            val driftY = baseY + cos(timeSec * (0.24f + (i % 4) * 0.05f) + i * 0.9f) * 0.22f
            val driftZ = baseZ + cos(timeSec * (0.29f + (i % 3) * 0.07f) + i * 2.1f) * 0.45f
            val sz = 0.018f + (i % 3) * 0.005f
            pool.updateTransform(e, driftX, driftY, driftZ, sz, sz, sz)
        }
        dustMotes.trimTo(count)
    }

    private fun updateBlizzardSleet(
        level: LevelConfig,
        ultraMode: Boolean,
        timeSec: Float,
        lodScale: Float,
    ) {
        val ws = HOUSE_WORLD_SCALE
        val baseCount = if (ultraMode) sleetStreaks.size else 60
        val count = (baseCount * lodScale).toInt().coerceIn(24, sleetStreaks.size)
        for (i in 0 until count) {
            val e = sleetStreaks.acquire(i)
            val sx = (((i * 173 + 29) % 1000) / 1000f * (level.gridWidth + 6f) - 3f) * ws
            val sz = (((i * 317 + 71) % 1000) / 1000f * (level.gridHeight + 6f) - 3f) * ws
            val seedY = ((i * 491 + 13) % 1000) / 1000f
            val fall = (seedY - timeSec * (0.28f + (i % 4) * 0.05f)) % 1f
            val y = (if (fall < 0f) fall + 1f else fall) * 12.0f
            val x = sx + sin(timeSec * 2.1f + i) * 0.75f - (1f - y / 12.0f) * 1.8f
            val streakW = if (ultraMode) 0.018f else 0.022f
            val streakH = if (ultraMode) (0.12f + (i % 3) * 0.04f) else 0.14f
            pool.updateTransform(e, x, y, sz, streakW, streakH, streakW, rotYDeg = 18f)
        }
        sleetStreaks.trimTo(count)
    }

    fun destroy() {
        for (v in crateVisuals.values) v.group.clear()
        crateVisuals.clear()
        for (v in trapVisuals.values) v.group.clear()
        trapVisuals.clear()
        fxGroup.clear()
    }
}
