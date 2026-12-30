package com.example.game.filament

import android.opengl.Matrix
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.Scene

/**
 * Unified 3D architectural scale: 1 grid tile = 2.10 real meters in Filament space.
 * Gives the two-story mansion grand, spacious rooms (~8.4m x 6.3m), wide corridors (~4.2m),
 * realistic doorframes (~1.85m x 2.98m), and tall ceilings (~4.8m) relative to 1:1 human characters.
 */
internal const val HOUSE_WORLD_SCALE = 2.1f

/**
 * Retained Google Filament Entity-Component-System (ECS) Scene Graph Pool.
 * Creates native Filament Renderable Entities once, updates their 4x4 column-major matrices
 * via Filament's C++ TransformManager with zero per-frame allocation, and cleans up safely.
 */
class FilamentRenderPool(
    val engine: Engine,
    val scene: Scene,
    val geometries: FilamentGeometryLibrary,
    val materials: FilamentMaterialLibrary,
) {
    private val entityManager = EntityManager.get()
    private val transformManager = engine.transformManager
    private val scratchMat = FloatArray(16)

    class EntityGroup(
        private val pool: FilamentRenderPool,
        val worldScale: Float = 1.0f,
    ) {
        val entities = ArrayList<Int>()
        private var attached = true

        fun add(entity: Int): Int {
            entities.add(entity)
            if (!attached) {
                pool.scene.removeEntity(entity)
            }
            return entity
        }

        fun setVisible(visible: Boolean) {
            if (attached == visible) return
            attached = visible
            for (e in entities) {
                if (visible) pool.scene.addEntity(e) else pool.scene.removeEntity(e)
            }
        }

        fun clear() {
            for (e in entities) {
                pool.destroyEntity(e)
            }
            entities.clear()
            attached = true
        }
    }

    fun createGroup(worldScale: Float = 1.0f): EntityGroup = EntityGroup(this, worldScale)

    fun spawnMesh(
        group: EntityGroup,
        geometry: FilamentGeometry,
        materialInstance: MaterialInstance,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        castShadows: Boolean = true,
        receiveShadows: Boolean = true,
        culling: Boolean = true,
    ): Int {
        val ws = group.worldScale
        buildMatrix(scratchMat, x * ws, y * ws, z * ws, sx * ws, sy * ws, sz * ws, rotYDeg, rotXDeg, rotZDeg)
        return spawnMeshMatrix(group, geometry, materialInstance, scratchMat, castShadows, receiveShadows, culling)
    }

    fun spawnMeshMatrix(
        group: EntityGroup,
        geometry: FilamentGeometry,
        materialInstance: MaterialInstance,
        matrix: FloatArray,
        castShadows: Boolean = true,
        receiveShadows: Boolean = true,
        culling: Boolean = true,
    ): Int {
        val entity = entityManager.create()
        RenderableManager.Builder(1)
            .boundingBox(geometry.boundingBox)
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, geometry.vertexBuffer, geometry.indexBuffer, 0, geometry.indexCount)
            .material(0, materialInstance)
            .culling(culling)
            .castShadows(castShadows)
            .receiveShadows(receiveShadows)
            .build(engine, entity)

        transformManager.create(entity)
        val ti = transformManager.getInstance(entity)
        transformManager.setTransform(ti, matrix)
        scene.addEntity(entity)
        return group.add(entity)
    }

    fun spawnBox(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        kind: PbrSurfaceKind = PbrSurfaceKind.SOLID,
        emissive: Float = 0f,
        shininess: Float = 24f,
        beveled: Boolean = false,
        uvScale: Float = 1f,
        castShadows: Boolean = true,
    ): Int {
        val geo = if (beveled) geometries.beveledCube else geometries.cube
        val mat = materials.getPbrMaterial(r, g, b, kind, emissive, shininess, uvScale)
        return spawnMesh(
            group, geo, mat, x, y, z, sx, sy, sz, rotYDeg, rotXDeg, rotZDeg,
            castShadows = castShadows && emissive < 0.45f,
            receiveShadows = true,
        )
    }

    fun spawnSphere(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
        kind: PbrSurfaceKind = PbrSurfaceKind.SOLID,
        emissive: Float = 0f,
        shininess: Float = 36f,
        castShadows: Boolean = true,
    ): Int {
        val mat = materials.getPbrMaterial(r, g, b, kind, emissive, shininess)
        return spawnMesh(
            group, geometries.sphere, mat, x, y, z, sx, sy, sz,
            castShadows = castShadows && emissive < 0.45f,
            receiveShadows = true,
        )
    }

    fun spawnCylinder(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
        rotYDeg: Float = 0f,
        rotZDeg: Float = 0f,
        kind: PbrSurfaceKind = PbrSurfaceKind.SOLID,
        emissive: Float = 0f,
        shininess: Float = 32f,
        castShadows: Boolean = true,
    ): Int {
        val mat = materials.getPbrMaterial(r, g, b, kind, emissive, shininess)
        return spawnMesh(
            group, geometries.cylinder, mat, x, y, z, sx, sy, sz, rotYDeg, 0f, rotZDeg,
            castShadows = castShadows && emissive < 0.45f,
            receiveShadows = true,
        )
    }

    fun spawnCone(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
        emissive: Float = 0f,
        organicPine: Boolean = false,
        rotYDeg: Float = 0f,
        castShadows: Boolean = true,
    ): Int {
        val geo = if (organicPine) geometries.organicPineTier else geometries.cone
        val mat = materials.getPbrMaterial(r, g, b, PbrSurfaceKind.SOLID, emissive, 14f)
        return spawnMesh(
            group, geo, mat, x, y, z, sx, sy, sz, rotYDeg,
            castShadows = castShadows && emissive < 0.45f,
            receiveShadows = true,
        )
    }

    fun spawnCushion(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
        rotYDeg: Float = 0f,
    ): Int {
        val mat = materials.getPbrMaterial(r, g, b, PbrSurfaceKind.VELVET, 0f, 16f)
        return spawnMesh(group, geometries.cushion, mat, x, y, z, sx, sy, sz, rotYDeg)
    }

    fun spawnSpindle(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        r: Float,
        g: Float,
        b: Float,
        kind: PbrSurfaceKind = PbrSurfaceKind.SOLID,
        shininess: Float = 38f,
    ): Int {
        val mat = materials.getPbrMaterial(r, g, b, kind, 0f, shininess)
        return spawnMesh(group, geometries.vaseSpindle, mat, x, y, z, sx, sy, sz)
    }

    fun spawnWreath(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float,
        r: Float,
        g: Float,
        b: Float,
    ): Int {
        val mat = materials.getPbrMaterial(r, g, b, PbrSurfaceKind.SOLID, 0f, 16f)
        return spawnMesh(group, geometries.wreathTorus, mat, x, y, z, sx, sy, sz, rotYDeg, castShadows = false)
    }

    fun spawnCurtain(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float,
        r: Float,
        g: Float,
        b: Float,
    ): Int {
        val mat = materials.getPbrMaterial(r, g, b, PbrSurfaceKind.VELVET, 0f, 10f)
        return spawnMesh(group, geometries.pleatedCurtain, mat, x, y, z, sx, sy, sz, rotYDeg, castShadows = false)
    }

    fun spawnPineBough(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        width: Float,
        thick: Float,
        length: Float,
        rotYDeg: Float,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        r: Float = 0.08f,
        g: Float = 0.16f,
        b: Float = 0.12f,
        kind: PbrSurfaceKind = PbrSurfaceKind.PINE_FOLIAGE,
        castShadows: Boolean = true,
    ): Int {
        val mat = materials.getPbrMaterial(r, g, b, kind, 0f, 8f, uvScale = 2.0f)
        return spawnMesh(
            group, geometries.pineBough, mat, x, y, z, width, thick, length,
            rotYDeg = rotYDeg, rotXDeg = rotXDeg, rotZDeg = rotZDeg,
            castShadows = castShadows, receiveShadows = true,
        )
    }

    fun spawnLightCone(
        group: EntityGroup,
        x: Float,
        y: Float,
        z: Float,
        length: Float,
        radiusY: Float,
        radiusZ: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        r: Float = 0.72f,
        g: Float = 0.84f,
        b: Float = 1.0f,
        alpha: Float = 0.16f,
    ): Int {
        val mat = materials.getFxMaterial(r, g, b, alpha, fadeMode = 1)
        return spawnMesh(
            group, geometries.beamCone, mat, x, y, z, length, radiusY, radiusZ,
            rotYDeg = rotYDeg, rotXDeg = rotXDeg, rotZDeg = rotZDeg,
            castShadows = false, receiveShadows = false, culling = false,
        )
    }

    fun updateTransform(entity: Int, matrix: FloatArray) {
        val ti = transformManager.getInstance(entity)
        if (ti != 0) transformManager.setTransform(ti, matrix)
    }

    fun updateTransform(
        entity: Int,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
    ) {
        buildMatrix(scratchMat, x, y, z, sx, sy, sz, rotYDeg, rotXDeg, rotZDeg)
        updateTransform(entity, scratchMat)
    }

    fun updateTransformScaled(
        entity: Int,
        scale: Float,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
    ) {
        buildMatrix(scratchMat, x * scale, y * scale, z * scale, sx * scale, sy * scale, sz * scale, rotYDeg, rotXDeg, rotZDeg)
        updateTransform(entity, scratchMat)
    }

    fun buildMatrix(
        out: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        sx: Float,
        sy: Float,
        sz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, x, y, z)
        if (rotYDeg != 0f) Matrix.rotateM(out, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(out, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(out, 0, rotZDeg, 0f, 0f, 1f)
        Matrix.scaleM(out, 0, sx, sy, sz)
    }

    fun destroyEntity(entity: Int) {
        scene.removeEntity(entity)
        engine.destroyEntity(entity)
        entityManager.destroy(entity)
    }
}
