package com.example.game.filament

import android.opengl.Matrix
import android.util.Log
import com.google.android.filament.Engine
import com.google.android.filament.Scene
import com.google.android.filament.gltfio.FilamentAsset
import io.github.sceneview.loaders.ModelLoader

/** Meble z plików GLB. Autorzy i licencje: assets/licenses. */
class FilamentFurniture(
    private val engine: Engine,
    private val scene: Scene,
    private val modelLoader: ModelLoader,
) {
    private class Kind(val path: String, val widthTiles: Float) {
        val copies = ArrayList<FilamentAsset>()
        var used = 0
    }

    private val kinds = listOf(
        Kind("models/GlamVelvetSofa.glb", 0.95f),
        Kind("models/SheenChair.glb", 0.55f),
    )
    private var next = 0

    /** Stawia kolejny mebel; false, gdy limit wyczerpany lub model się nie wczytał. */
    fun place(cx: Float, cz: Float): Boolean {
        for (attempt in kinds.indices) {
            val kind = kinds[(next + attempt) % kinds.size]
            if (kind.used >= MAX_COPIES) continue
            val asset = kind.copies.getOrNull(kind.used) ?: load(kind) ?: continue
            transform(asset, cx, cz, kind.widthTiles)
            scene.addEntities(asset.entities)
            kind.used++
            next++
            return true
        }
        return false
    }

    private fun load(kind: Kind): FilamentAsset? = try {
        modelLoader.createModel(kind.path)?.also { kind.copies.add(it) }
    } catch (t: Throwable) {
        Log.e("FilamentFurniture", "Nie udało się wczytać ${kind.path}", t)
        null
    }

    private fun transform(asset: FilamentAsset, cx: Float, cz: Float, widthTiles: Float) {
        val center = asset.boundingBox.center
        val half = asset.boundingBox.halfExtent
        val scale = widthTiles * HOUSE_WORLD_SCALE / (half[0] * 2f).coerceAtLeast(0.01f)
        val m = FloatArray(16)
        Matrix.setIdentityM(m, 0)
        Matrix.translateM(m, 0, cx * HOUSE_WORLD_SCALE, 0f, cz * HOUSE_WORLD_SCALE)
        Matrix.scaleM(m, 0, scale, scale, scale)
        // Środek modelu nad punktem, spód na podłodze
        Matrix.translateM(m, 0, -center[0], -(center[1] - half[1]), -center[2])
        val tm = engine.transformManager
        tm.setTransform(tm.getInstance(asset.root), m)
    }

    fun hideAll() {
        for (kind in kinds) {
            for (i in 0 until kind.used) scene.removeEntities(kind.copies[i].entities)
            kind.used = 0
        }
        next = 0
    }

    fun destroy() {
        hideAll()
        for (kind in kinds) {
            kind.copies.forEach { runCatching { modelLoader.destroyModel(it) } }
            kind.copies.clear()
        }
    }

    private companion object {
        const val MAX_COPIES = 3
    }
}
