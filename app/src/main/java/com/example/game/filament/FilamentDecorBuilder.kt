package com.example.game.filament

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Modular Google Filament PBR Interior & Exterior Prop Builder.
 * Spawns retained Filament Renderable Entities into caller-supplied [FilamentRenderPool.EntityGroup]s
 * so static furniture, wall art, kitchen appliances, holiday decor, and exterior winter diorama props
 * stay on the GPU with zero per-frame allocations.
 */
class FilamentDecorBuilder(private val pool: FilamentRenderPool) {

    /** Drobiazgi przy krawędziach kafla: karton (jak w MGS), prezenty, książki, klocki. */
    fun spawnClutter(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float, seed: Int) {
        val x = cx + if (seed and 1 == 0) 0.33f else -0.33f
        val z = cz + if (seed and 2 == 0) 0.33f else -0.33f
        val rot = (seed * 37 % 90).toFloat()
        fun box(dx: Float, y: Float, sx: Float, sy: Float, sz: Float, r: Float, gr: Float, b: Float, turn: Float = 0f) {
            pool.spawnBox(g, x + dx, y, z, sx, sy, sz, r, gr, b, rotYDeg = rot + turn, beveled = true)
        }
        when (seed % 9) {
            1 -> { // lampka z ciepłym kloszem
                box(0f, 0.012f, 0.11f, 0.024f, 0.11f, 0.20f, 0.14f, 0.08f)
                box(0f, 0.14f, 0.018f, 0.24f, 0.018f, 0.55f, 0.42f, 0.18f)
                pool.spawnBox(g, x, 0.29f, z, 0.15f, 0.11f, 0.15f, 1.0f, 0.78f, 0.45f, emissive = 0.8f, beveled = true)
            }
            3 -> { // roślina w donicy
                box(0f, 0.07f, 0.13f, 0.14f, 0.13f, 0.45f, 0.20f, 0.11f)
                for (i in 0..3) box(0f, 0.19f + i * 0.035f, 0.21f - i * 0.04f, 0.028f, 0.06f, 0.08f, 0.26f + i * 0.04f, 0.11f, i * 47f)
            }
            5 -> { // para butów
                box(-0.05f, 0.03f, 0.065f, 0.06f, 0.15f, 0.13f, 0.08f, 0.05f)
                box(0.05f, 0.03f, 0.065f, 0.06f, 0.15f, 0.13f, 0.08f, 0.05f, 14f)
            }
            7 -> { // rozrzucone kartki (plany pułapek)
                box(-0.04f, 0.004f, 0.14f, 0.004f, 0.19f, 0.82f, 0.79f, 0.68f, 20f)
                box(0.06f, 0.009f, 0.14f, 0.004f, 0.19f, 0.90f, 0.87f, 0.76f, -30f)
                box(0.06f, 0.014f, 0.012f, 0.012f, 0.13f, 0.65f, 0.08f, 0.06f, 50f)
            }
            8 -> { // skrzynka wojskowa
                box(0f, 0.09f, 0.27f, 0.18f, 0.18f, 0.20f, 0.25f, 0.13f)
                box(0f, 0.188f, 0.28f, 0.016f, 0.19f, 0.13f, 0.17f, 0.09f)
                box(0f, 0.10f, 0.05f, 0.05f, 0.19f, 0.70f, 0.58f, 0.22f)
            }
            0 -> { // karton z taśmą
                box(0f, 0.11f, 0.26f, 0.22f, 0.22f, 0.50f, 0.36f, 0.20f)
                box(0f, 0.223f, 0.05f, 0.006f, 0.225f, 0.72f, 0.62f, 0.40f)
            }
            2 -> { // prezent ze wstążką
                box(0f, 0.08f, 0.17f, 0.16f, 0.17f, 0.45f, 0.06f, 0.07f)
                box(0f, 0.085f, 0.035f, 0.165f, 0.175f, 0.85f, 0.68f, 0.25f)
            }
            4 -> { // stos książek
                box(0f, 0.02f, 0.18f, 0.04f, 0.13f, 0.12f, 0.22f, 0.16f)
                box(0f, 0.058f, 0.16f, 0.035f, 0.12f, 0.35f, 0.10f, 0.08f, 18f)
                box(0f, 0.09f, 0.14f, 0.03f, 0.11f, 0.62f, 0.55f, 0.40f, -12f)
            }
            6 -> { // rozsypane klocki
                box(-0.08f, 0.022f, 0.07f, 0.044f, 0.044f, 0.75f, 0.10f, 0.08f, 25f)
                box(0.02f, 0.022f, 0.044f, 0.044f, 0.044f, 0.90f, 0.70f, 0.08f, -40f)
                box(0.09f, 0.022f, 0.07f, 0.044f, 0.044f, 0.08f, 0.25f, 0.65f, 60f)
            }
        }
    }

    /** Listwy przy suficie i na wysokości pasa oraz świąteczne lampki. */
    fun spawnWallTrim(g: FilamentRenderPool.EntityGroup, cx: Float, wallZ: Float, index: Int) {
        fun strip(y: Float, h: Float, d: Float) {
            pool.spawnBox(g, cx, y, wallZ + d / 2f, 1.0f, h, d, 0.20f, 0.12f, 0.07f, kind = PbrSurfaceKind.MAHOGANY, shininess = 80f, beveled = true)
        }
        strip(1.24f, 0.06f, 0.05f)
        strip(0.48f, 0.035f, 0.03f)
        strip(0.05f, 0.10f, 0.025f)
        if (index % 2 != 0) return
        for (i in 0..4) {
            val dx = -0.4f + i * 0.2f
            val y = 1.18f - (if (i % 2 == 0) 0f else 0.045f)
            val (r, gr, b) = when (i % 3) {
                0 -> Triple(1.0f, 0.18f, 0.10f)
                1 -> Triple(0.20f, 0.95f, 0.35f)
                else -> Triple(1.0f, 0.72f, 0.22f)
            }
            pool.spawnBox(g, cx + dx, y, wallZ + 0.06f, 0.028f, 0.042f, 0.028f, r, gr, b, emissive = 0.9f, beveled = true)
        }
    }

    fun spawnUprightPiano(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.44f, cz - 0.02f, 0.78f, 0.88f, 0.20f, 0.26f, 0.14f, 0.09f, kind = PbrSurfaceKind.MAHOGANY, shininess = 84f, beveled = true)
        pool.spawnBox(g, cx, 0.90f, cz - 0.02f, 0.84f, 0.05f, 0.24f, 0.22f, 0.12f, 0.08f, kind = PbrSurfaceKind.MAHOGANY, shininess = 86f, beveled = true)
        pool.spawnBox(g, cx, 0.48f, cz + 0.10f, 0.74f, 0.06f, 0.14f, 0.24f, 0.13f, 0.08f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.52f, cz + 0.11f, 0.66f, 0.025f, 0.10f, 0.96f, 0.95f, 0.90f, shininess = 74f)
        for (k in -4..4) {
            if (k == 0 || k == -3 || k == 3) continue
            pool.spawnBox(g, cx + k * 0.068f, 0.54f, cz + 0.088f, 0.026f, 0.024f, 0.058f, 0.08f, 0.08f, 0.10f, shininess = 80f)
        }
        pool.spawnBox(g, cx, 0.66f, cz + 0.088f, 0.30f, 0.18f, 0.018f, 0.95f, 0.93f, 0.88f, rotXDeg = -14f)
        for (px in listOf(-0.07f, 0.07f)) {
            pool.spawnBox(g, cx + px, 0.06f, cz + 0.09f, 0.036f, 0.022f, 0.075f, 0.90f, 0.74f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        }
        pool.spawnBox(g, cx, 0.24f, cz + 0.22f, 0.42f, 0.05f, 0.14f, 0.30f, 0.16f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnCushion(g, cx, 0.28f, cz + 0.22f, 0.38f, 0.045f, 0.12f, 0.52f, 0.14f, 0.17f)
        for (lx in listOf(-0.16f, 0.16f)) {
            pool.spawnSpindle(g, cx + lx, 0.12f, cz + 0.22f, 0.042f, 0.24f, 0.042f, 0.28f, 0.15f, 0.09f, kind = PbrSurfaceKind.MAHOGANY)
        }
    }

    fun spawnVelvetArmchair(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float, accent: Triple<Float, Float, Float>) {
        // Distressed leather club armchair with mahogany legs, brass nailhead trim & muted cushion
        val lr = (accent.first * 0.72f + 0.10f).coerceIn(0.14f, 0.42f)
        val lg = (accent.second * 0.65f + 0.07f).coerceIn(0.09f, 0.28f)
        val lb = (accent.third * 0.58f + 0.05f).coerceIn(0.07f, 0.22f)
        for (lx in listOf(-0.24f, 0.24f)) {
            for (lz in listOf(-0.10f, 0.10f)) {
                pool.spawnCylinder(g, cx + lx, 0.09f, cz + lz, 0.045f, 0.18f, 0.045f, 0.24f, 0.14f, 0.09f, kind = PbrSurfaceKind.MAHOGANY)
            }
        }
        pool.spawnBox(g, cx, 0.22f, cz, 0.60f, 0.12f, 0.30f, lr, lg, lb, kind = PbrSurfaceKind.LEATHER, beveled = true)
        pool.spawnCushion(g, cx, 0.31f, cz + 0.02f, 0.48f, 0.12f, 0.26f, lr * 1.15f, lg * 1.15f, lb * 1.15f)
        pool.spawnBox(g, cx, 0.50f, cz - 0.11f, 0.60f, 0.46f, 0.09f, lr, lg, lb, kind = PbrSurfaceKind.LEATHER, beveled = true)
        pool.spawnBox(g, cx - 0.27f, 0.38f, cz, 0.09f, 0.24f, 0.30f, lr * 0.90f, lg * 0.90f, lb * 0.90f, kind = PbrSurfaceKind.LEATHER, beveled = true)
        pool.spawnBox(g, cx + 0.27f, 0.38f, cz, 0.09f, 0.24f, 0.30f, lr * 0.90f, lg * 0.90f, lb * 0.90f, kind = PbrSurfaceKind.LEATHER, beveled = true)
        // Brass upholstery studs along front armrests
        for (sx in listOf(-0.27f, 0.27f)) {
            pool.spawnSphere(g, cx + sx, 0.39f, cz + 0.152f, 0.028f, 0.028f, 0.018f, 0.72f, 0.58f, 0.22f, kind = PbrSurfaceKind.METAL, shininess = 86f)
        }
        pool.spawnCushion(g, cx + 0.12f, 0.42f, cz - 0.02f, 0.18f, 0.18f, 0.10f, 0.44f, 0.38f, 0.22f, rotYDeg = -18f)
    }

    fun spawnGrandfatherClock(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.14f, cz, 0.34f, 0.28f, 0.24f, 0.36f, 0.20f, 0.12f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.64f, cz, 0.26f, 0.76f, 0.20f, 0.42f, 0.24f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.64f, cz + 0.095f, 0.16f, 0.56f, 0.02f, 0.10f, 0.10f, 0.10f, kind = PbrSurfaceKind.GLASS)
        pool.spawnCylinder(g, cx, 0.64f, cz + 0.11f, 0.016f, 0.36f, 0.016f, 0.92f, 0.74f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 88f)
        pool.spawnSphere(g, cx, 0.46f, cz + 0.112f, 0.075f, 0.075f, 0.028f, 0.94f, 0.76f, 0.28f, kind = PbrSurfaceKind.METAL, emissive = 0.22f, shininess = 90f)
        pool.spawnBox(g, cx, 1.14f, cz, 0.34f, 0.28f, 0.24f, 0.38f, 0.21f, 0.13f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnSphere(g, cx, 1.14f, cz + 0.12f, 0.18f, 0.18f, 0.03f, 0.96f, 0.92f, 0.80f, emissive = 0.35f)
        pool.spawnBox(g, cx, 1.17f, cz + 0.138f, 0.016f, 0.075f, 0.01f, 0.10f, 0.10f, 0.12f)
        pool.spawnBox(g, cx + 0.026f, 1.14f, cz + 0.138f, 0.055f, 0.014f, 0.01f, 0.10f, 0.10f, 0.12f)
        pool.spawnSphere(g, cx, 1.32f, cz, 0.065f, 0.09f, 0.065f, 0.92f, 0.74f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 88f)
    }

    fun spawnVintageKitchenRange(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.32f, cz, 0.64f, 0.64f, 0.30f, 0.46f, 0.45f, 0.43f, kind = PbrSurfaceKind.METAL, beveled = true)
        pool.spawnBox(g, cx, 0.29f, cz + 0.145f, 0.46f, 0.32f, 0.03f, 0.09f, 0.11f, 0.14f, kind = PbrSurfaceKind.GLASS, beveled = true)
        pool.spawnBox(g, cx, 0.48f, cz + 0.165f, 0.42f, 0.026f, 0.03f, 0.68f, 0.70f, 0.74f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        pool.spawnBox(g, cx, 0.72f, cz - 0.12f, 0.64f, 0.20f, 0.06f, 0.44f, 0.43f, 0.41f, kind = PbrSurfaceKind.METAL, beveled = true)
        pool.spawnCylinder(g, cx - 0.16f, 0.65f, cz, 0.16f, 0.025f, 0.16f, 0.88f, 0.30f, 0.08f, emissive = 0.78f)
        pool.spawnCylinder(g, cx + 0.16f, 0.65f, cz, 0.16f, 0.025f, 0.16f, 0.16f, 0.18f, 0.20f, kind = PbrSurfaceKind.METAL)
        pool.spawnSphere(g, cx - 0.16f, 0.74f, cz, 0.18f, 0.15f, 0.18f, 0.62f, 0.34f, 0.18f, kind = PbrSurfaceKind.METAL, shininess = 88f)
    }

    fun spawnRetroFridge(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.58f, cz, 0.56f, 1.16f, 0.32f, 0.44f, 0.50f, 0.49f, kind = PbrSurfaceKind.METAL, shininess = 72f, beveled = true)
        pool.spawnBox(g, cx, 0.80f, cz + 0.16f, 0.54f, 0.02f, 0.02f, 0.28f, 0.32f, 0.34f)
        pool.spawnBox(g, cx - 0.19f, 0.94f, cz + 0.175f, 0.03f, 0.18f, 0.035f, 0.76f, 0.78f, 0.82f, kind = PbrSurfaceKind.METAL, shininess = 94f)
        pool.spawnBox(g, cx - 0.19f, 0.56f, cz + 0.175f, 0.03f, 0.24f, 0.035f, 0.76f, 0.78f, 0.82f, kind = PbrSurfaceKind.METAL, shininess = 94f)
    }

    fun spawnWallKitchenCabinet(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.30f, cz, 0.72f, 0.60f, 0.24f, 0.48f, 0.46f, 0.42f, kind = PbrSurfaceKind.PLASTER, beveled = true)
        pool.spawnBox(g, cx, 0.62f, cz, 0.76f, 0.05f, 0.28f, 0.26f, 0.30f, 0.34f, kind = PbrSurfaceKind.CONCRETE, beveled = true)
        pool.spawnBox(g, cx, 1.06f, cz - 0.02f, 0.70f, 0.42f, 0.20f, 0.48f, 0.46f, 0.42f, kind = PbrSurfaceKind.PLASTER, beveled = true)
        pool.spawnBox(g, cx - 0.16f, 1.06f, cz + 0.085f, 0.26f, 0.30f, 0.02f, 0.36f, 0.44f, 0.52f, kind = PbrSurfaceKind.GLASS)
        pool.spawnBox(g, cx + 0.16f, 1.06f, cz + 0.085f, 0.26f, 0.30f, 0.02f, 0.36f, 0.44f, 0.52f, kind = PbrSurfaceKind.GLASS)
    }

    fun spawnPottedPoinsettia(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnCylinder(g, cx, 0.14f, cz, 0.22f, 0.28f, 0.22f, 0.58f, 0.30f, 0.20f)
        pool.spawnCylinder(g, cx, 0.28f, cz, 0.26f, 0.05f, 0.26f, 0.64f, 0.34f, 0.22f)
        pool.spawnSphere(g, cx, 0.38f, cz, 0.34f, 0.22f, 0.34f, 0.10f, 0.34f, 0.18f)
        for (i in 0 until 5) {
            val ang = i * (2f * PI.toFloat() / 5f)
            pool.spawnSphere(g, cx + cos(ang) * 0.11f, 0.49f, cz + sin(ang) * 0.11f, 0.13f, 0.08f, 0.13f, 0.72f, 0.12f, 0.16f, kind = PbrSurfaceKind.VELVET)
        }
        pool.spawnSphere(g, cx, 0.52f, cz, 0.07f, 0.07f, 0.07f, 0.96f, 0.80f, 0.24f, emissive = 0.28f)
    }

    fun spawnWallBookshelf(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float, seed: Int) {
        pool.spawnBox(g, cx, 0.54f, cz, 0.72f, 1.08f, 0.22f, 0.38f, 0.22f, 0.13f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.54f, cz + 0.03f, 0.62f, 0.96f, 0.18f, 0.14f, 0.09f, 0.07f)
        pool.spawnBox(g, cx, 1.10f, cz, 0.78f, 0.06f, 0.26f, 0.34f, 0.19f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        val bookCols = listOf(
            Triple(0.36f, 0.12f, 0.13f),
            Triple(0.12f, 0.24f, 0.18f),
            Triple(0.14f, 0.20f, 0.32f),
            Triple(0.42f, 0.32f, 0.16f),
            Triple(0.28f, 0.16f, 0.22f),
        )
        for (shelf in 0 until 3) {
            val sy = 0.20f + shelf * 0.30f
            pool.spawnBox(g, cx, sy, cz + 0.02f, 0.64f, 0.035f, 0.19f, 0.40f, 0.23f, 0.14f, kind = PbrSurfaceKind.MAHOGANY)
            for (b in 0 until 6) {
                val col = bookCols[(seed + shelf * 3 + b) % bookCols.size]
                val bx = cx - 0.25f + b * 0.098f
                val bh = 0.19f + ((b + shelf) % 3) * 0.028f
                pool.spawnBox(g, bx, sy + 0.02f + bh * 0.5f, cz + 0.05f, 0.072f, bh, 0.13f, col.first, col.second, col.third, beveled = true)
            }
        }
    }

    fun spawnHallwayConsoleTable(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        for (lx in listOf(-0.28f, 0.28f)) {
            for (lz in listOf(-0.08f, 0.08f)) {
                pool.spawnCylinder(g, cx + lx, 0.24f, cz + lz, 0.042f, 0.48f, 0.042f, 0.34f, 0.19f, 0.11f, kind = PbrSurfaceKind.MAHOGANY)
            }
        }
        pool.spawnBox(g, cx, 0.50f, cz, 0.68f, 0.06f, 0.24f, 0.40f, 0.23f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnCylinder(g, cx - 0.14f, 0.56f, cz, 0.09f, 0.06f, 0.09f, 0.88f, 0.70f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 86f)
        pool.spawnCylinder(g, cx - 0.14f, 0.65f, cz, 0.032f, 0.14f, 0.032f, 0.88f, 0.70f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 86f)
        pool.spawnCone(g, cx - 0.14f, 0.68f, cz, 0.22f, 0.18f, 0.22f, 1.0f, 0.84f, 0.48f, emissive = 0.82f)
        pool.spawnBox(g, cx + 0.16f, 0.62f, cz, 0.14f, 0.18f, 0.03f, 0.86f, 0.68f, 0.24f, rotYDeg = -18f, kind = PbrSurfaceKind.METAL, beveled = true)
    }

    fun spawnVintageTvConsole(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.20f, cz, 0.74f, 0.40f, 0.26f, 0.38f, 0.22f, 0.13f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.42f, cz, 0.78f, 0.04f, 0.28f, 0.34f, 0.19f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        for (dx in listOf(-0.18f, 0.18f)) {
            pool.spawnSphere(g, cx + dx, 0.22f, cz + 0.14f, 0.042f, 0.042f, 0.042f, 0.88f, 0.72f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
        }
        pool.spawnBox(g, cx - 0.06f, 0.62f, cz, 0.46f, 0.36f, 0.22f, 0.30f, 0.17f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx - 0.11f, 0.63f, cz + 0.112f, 0.30f, 0.24f, 0.018f, 0.32f, 0.74f, 0.94f, kind = PbrSurfaceKind.GLASS, emissive = 0.82f, shininess = 94f)
        pool.spawnSphere(g, cx + 0.11f, 0.70f, cz + 0.115f, 0.042f, 0.042f, 0.025f, 0.84f, 0.86f, 0.90f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        pool.spawnSphere(g, cx + 0.11f, 0.62f, cz + 0.115f, 0.042f, 0.042f, 0.025f, 0.84f, 0.86f, 0.90f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        pool.spawnCylinder(g, cx - 0.14f, 0.91f, cz, 0.014f, 0.26f, 0.014f, 0.84f, 0.88f, 0.92f, rotZDeg = 28f, kind = PbrSurfaceKind.METAL, shininess = 94f)
        pool.spawnCylinder(g, cx + 0.02f, 0.91f, cz, 0.014f, 0.26f, 0.014f, 0.84f, 0.88f, 0.92f, rotZDeg = -28f, kind = PbrSurfaceKind.METAL, shininess = 94f)
        pool.spawnBox(g, cx + 0.26f, 0.465f, cz + 0.02f, 0.14f, 0.036f, 0.09f, 0.14f, 0.15f, 0.18f, beveled = true)
        pool.spawnBox(g, cx + 0.26f, 0.502f, cz + 0.02f, 0.14f, 0.036f, 0.09f, 0.66f, 0.16f, 0.18f, rotYDeg = 10f, beveled = true)
    }

    fun spawnWritingDesk(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx - 0.26f, 0.24f, cz, 0.20f, 0.48f, 0.24f, 0.36f, 0.21f, 0.12f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx + 0.26f, 0.24f, cz, 0.20f, 0.48f, 0.24f, 0.36f, 0.21f, 0.12f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.50f, cz, 0.76f, 0.055f, 0.28f, 0.42f, 0.25f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        for (px in listOf(-0.26f, 0.26f)) {
            for (py in listOf(0.16f, 0.34f)) {
                pool.spawnBox(g, cx + px, py, cz + 0.128f, 0.08f, 0.018f, 0.02f, 0.88f, 0.72f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
            }
        }
        // Grained leather desk blotter, Kevin's tactical mansion blueprint, brass banker lamp & codec radio
        pool.spawnBox(g, cx - 0.02f, 0.535f, cz + 0.01f, 0.36f, 0.012f, 0.19f, 0.14f, 0.22f, 0.16f, kind = PbrSurfaceKind.LEATHER)
        pool.spawnBox(g, cx - 0.04f, 0.545f, cz + 0.01f, 0.22f, 0.008f, 0.14f, 0.34f, 0.46f, 0.56f, rotYDeg = 7f)
        // Tactical field transceiver radio on left desk corner
        pool.spawnBox(g, cx - 0.26f, 0.56f, cz - 0.03f, 0.11f, 0.065f, 0.08f, 0.16f, 0.18f, 0.20f, kind = PbrSurfaceKind.METAL, beveled = true)
        pool.spawnSphere(g, cx - 0.23f, 0.575f, cz + 0.012f, 0.016f, 0.016f, 0.016f, 0.28f, 0.92f, 0.80f, emissive = 1.15f)
        pool.spawnCylinder(g, cx + 0.24f, 0.55f, cz - 0.02f, 0.09f, 0.04f, 0.09f, 0.78f, 0.62f, 0.22f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        pool.spawnCylinder(g, cx + 0.24f, 0.65f, cz - 0.02f, 0.024f, 0.18f, 0.024f, 0.78f, 0.62f, 0.22f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        pool.spawnBox(g, cx + 0.24f, 0.75f, cz - 0.02f, 0.16f, 0.07f, 0.10f, 0.12f, 0.68f, 0.34f, kind = PbrSurfaceKind.GLASS, emissive = 0.82f, beveled = true)
    }

    fun spawnChinaCabinet(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.24f, cz, 0.68f, 0.48f, 0.24f, 0.36f, 0.20f, 0.12f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.80f, cz - 0.02f, 0.64f, 0.66f, 0.20f, 0.40f, 0.23f, 0.13f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 1.15f, cz - 0.01f, 0.72f, 0.06f, 0.24f, 0.32f, 0.18f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.80f, cz + 0.075f, 0.54f, 0.54f, 0.03f, 0.88f, 0.78f, 0.56f, kind = PbrSurfaceKind.GLASS, emissive = 0.28f)
        for (sy in listOf(0.66f, 0.86f)) {
            pool.spawnBox(g, cx, sy, cz + 0.06f, 0.54f, 0.025f, 0.14f, 0.34f, 0.19f, 0.11f, kind = PbrSurfaceKind.MAHOGANY)
            for (px in listOf(-0.16f, 0f, 0.16f)) {
                pool.spawnSphere(g, cx + px, sy + 0.09f, cz + 0.075f, 0.11f, 0.12f, 0.03f, 0.92f, 0.92f, 0.95f, shininess = 88f)
                pool.spawnSphere(g, cx + px, sy + 0.09f, cz + 0.088f, 0.06f, 0.06f, 0.02f, 0.18f, 0.38f, 0.70f, shininess = 88f)
            }
        }
        pool.spawnBox(g, cx, 0.80f, cz + 0.095f, 0.03f, 0.56f, 0.02f, 0.34f, 0.19f, 0.11f, kind = PbrSurfaceKind.MAHOGANY)
    }

    fun spawnCastIronRadiator(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float, rotYDeg: Float = 0f) {
        val isX = (rotYDeg == 0f || rotYDeg == 180f)
        for (f in -3..3) {
            val ox = if (isX) f * 0.078f else 0f
            val oz = if (isX) 0f else f * 0.078f
            pool.spawnBox(
                g, cx + ox, 0.22f, cz + oz,
                if (isX) 0.045f else 0.12f, 0.36f, if (isX) 0.12f else 0.045f,
                0.72f, 0.70f, 0.66f, kind = PbrSurfaceKind.METAL, shininess = 66f, beveled = true,
            )
        }
        val vx = if (isX) 0.30f else 0f
        val vz = if (isX) 0f else 0.30f
        pool.spawnSphere(g, cx + vx, 0.10f, cz + vz, 0.055f, 0.055f, 0.055f, 0.88f, 0.70f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
    }

    fun spawnWallWreath(g: FilamentRenderPool.EntityGroup, cx: Float, cy: Float, cz: Float, rotYDeg: Float) {
        // Muted dark winter pine & deep velvet burgundy bow so the wreath blends into dark wood walls
        pool.spawnWreath(g, cx, cy, cz, 0.42f, 0.42f, 0.42f, rotYDeg, 0.06f, 0.18f, 0.10f)
        val rad = rotYDeg * PI.toFloat() / 180f
        val bowOffX = sin(rad) * 0.040f
        val bowOffZ = cos(rad) * 0.040f
        pool.spawnSphere(g, cx + bowOffX, cy + 0.14f, cz + bowOffZ, 0.098f, 0.082f, 0.070f, 0.36f, 0.08f, 0.10f, kind = PbrSurfaceKind.VELVET, emissive = 0f)
        for (i in 0 until 4) {
            val ang = i * (PI.toFloat() * 0.5f) + 0.78f
            val localX = cos(ang) * 0.155f
            val localY = sin(ang) * 0.155f
            val bx = cx + localX * cos(rad) + bowOffX
            val bz = cz - localX * sin(rad) + bowOffZ
            pool.spawnSphere(g, bx, cy + localY, bz, 0.032f, 0.032f, 0.032f, 0.50f, 0.38f, 0.16f, kind = PbrSurfaceKind.METAL, emissive = 0.08f)
        }
    }

    fun spawnFramedGalleryArt(g: FilamentRenderPool.EntityGroup, cx: Float, cy: Float, cz: Float, rotYDeg: Float, variant: Int) {
        val rad = rotYDeg * PI.toFloat() / 180f
        val nx = sin(rad); val nz = cos(rad)
        val isNS = (rotYDeg == 0f || rotYDeg == 180f)
        val outerW = 0.58f; val outerH = 0.42f
        val railT = 0.046f; val railDepth = 0.048f
        val cw = if (isNS) 0.49f else 0.014f; val cd = if (isNS) 0.014f else 0.49f

        // Recessed dark walnut 3D perimeter frame (4 protruding rails + matte shadow liner)
        val fr = 0.18f; val fg = 0.11f; val fb = 0.07f
        val trimR = 0.32f; val trimG = 0.25f; val trimB = 0.14f
        val fOff = 0.030f
        // Top & bottom frame rails
        for (sy in listOf(-outerH * 0.5f + railT * 0.5f, outerH * 0.5f - railT * 0.5f)) {
            pool.spawnBox(
                g, cx + nx * fOff, cy + sy, cz + nz * fOff,
                if (isNS) outerW else railDepth, railT, if (isNS) railDepth else outerW,
                fr, fg, fb, kind = PbrSurfaceKind.MAHOGANY, shininess = 34f, beveled = true,
            )
        }
        // Left & right frame rails
        val sideOffset = outerW * 0.5f - railT * 0.5f
        for (side in listOf(-1f, 1f)) {
            val sx = if (isNS) side * sideOffset else 0f
            val sz = if (isNS) 0f else side * sideOffset
            pool.spawnBox(
                g, cx + nx * fOff + sx, cy, cz + nz * fOff + sz,
                if (isNS) railT else railDepth, outerH - railT * 1.4f, if (isNS) railDepth else railT,
                fr, fg, fb, kind = PbrSurfaceKind.MAHOGANY, shininess = 34f, beveled = true,
            )
        }
        // Subtle aged-bronze recessed inner fillet behind the frame lip
        pool.spawnBox(
            g, cx + nx * 0.018f, cy, cz + nz * 0.018f,
            if (isNS) 0.51f else 0.016f, 0.34f, if (isNS) 0.016f else 0.51f,
            trimR, trimG, trimB, kind = PbrSurfaceKind.METAL, shininess = 46f,
        )

        // Muted nocturnal oil-painting canvases recessed inside the 3D frame (zero bright sticker contrast)
        when (variant % 3) {
            0 -> {
                pool.spawnBox(g, cx + nx * 0.025f, cy, cz + nz * 0.025f, cw, 0.32f, cd, 0.09f, 0.13f, 0.19f)
                pool.spawnBox(g, cx + nx * 0.030f, cy - 0.08f, cz + nz * 0.030f, if (isNS) 0.44f else 0.010f, 0.10f, if (isNS) 0.010f else 0.44f, 0.28f, 0.31f, 0.35f)
                pool.spawnSphere(g, cx + nx * 0.032f, cy + 0.065f, cz + nz * 0.032f, 0.062f, 0.062f, 0.014f, 0.48f, 0.44f, 0.32f, emissive = 0.04f)
            }
            1 -> {
                pool.spawnBox(g, cx + nx * 0.025f, cy, cz + nz * 0.025f, cw, 0.32f, cd, 0.16f, 0.09f, 0.10f)
                pool.spawnSphere(g, cx + nx * 0.030f, cy + 0.035f, cz + nz * 0.030f, 0.090f, 0.108f, 0.016f, 0.38f, 0.30f, 0.25f)
                pool.spawnBox(g, cx + nx * 0.030f, cy - 0.085f, cz + nz * 0.030f, if (isNS) 0.20f else 0.012f, 0.11f, if (isNS) 0.012f else 0.20f, 0.10f, 0.11f, 0.15f)
            }
            else -> {
                pool.spawnBox(g, cx + nx * 0.025f, cy, cz + nz * 0.025f, cw, 0.32f, cd, 0.16f, 0.21f, 0.25f)
                pool.spawnBox(g, cx + nx * 0.030f, cy - 0.08f, cz + nz * 0.030f, if (isNS) 0.44f else 0.010f, 0.11f, if (isNS) 0.010f else 0.44f, 0.09f, 0.17f, 0.12f)
                pool.spawnSphere(g, cx + nx * 0.032f, cy + 0.02f, cz + nz * 0.032f, 0.10f, 0.085f, 0.014f, 0.34f, 0.22f, 0.12f)
            }
        }
    }

    fun spawnGildedOvalMirror(g: FilamentRenderPool.EntityGroup, cx: Float, cy: Float, cz: Float, rotYDeg: Float) {
        val rad = rotYDeg * PI.toFloat() / 180f
        val nx = sin(rad); val nz = cos(rad)
        val isNS = (rotYDeg == 0f || rotYDeg == 180f)
        // Thick weathered walnut & antique bronze 3D bezel with smoky low-glare mirror glass
        pool.spawnSphere(g, cx + nx * 0.028f, cy, cz + nz * 0.028f, if (isNS) 0.42f else 0.068f, 0.54f, if (isNS) 0.068f else 0.42f, 0.22f, 0.15f, 0.09f, kind = PbrSurfaceKind.MAHOGANY, shininess = 38f)
        pool.spawnSphere(g, cx + nx * 0.042f, cy, cz + nz * 0.042f, if (isNS) 0.36f else 0.044f, 0.47f, if (isNS) 0.044f else 0.36f, 0.38f, 0.30f, 0.16f, kind = PbrSurfaceKind.METAL, shininess = 56f)
        pool.spawnSphere(g, cx + nx * 0.050f, cy, cz + nz * 0.050f, if (isNS) 0.30f else 0.024f, 0.40f, if (isNS) 0.024f else 0.30f, 0.24f, 0.30f, 0.36f, kind = PbrSurfaceKind.GLASS, emissive = 0.04f, shininess = 88f)
    }

    fun spawnWallSconce(g: FilamentRenderPool.EntityGroup, cx: Float, cy: Float, cz: Float, rotYDeg: Float) {
        val rad = rotYDeg * PI.toFloat() / 180f
        val nx = sin(rad); val nz = cos(rad)
        val isNS = (rotYDeg == 0f || rotYDeg == 180f)
        pool.spawnBox(g, cx + nx * 0.02f, cy, cz + nz * 0.02f, if (isNS) 0.12f else 0.04f, 0.18f, if (isNS) 0.04f else 0.12f, 0.86f, 0.68f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f, beveled = true)
        pool.spawnCylinder(g, cx + nx * 0.075f, cy + 0.04f, cz + nz * 0.075f, 0.028f, 0.08f, 0.028f, 0.86f, 0.68f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
        pool.spawnSphere(g, cx + nx * 0.085f, cy + 0.10f, cz + nz * 0.085f, 0.11f, 0.14f, 0.11f, 1.0f, 0.88f, 0.56f, emissive = 1.05f)
    }

    fun spawnDiningTable(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        for (ox in listOf(-0.32f, 0.32f)) {
            for (oz in listOf(-0.28f, 0.28f)) {
                pool.spawnSpindle(g, cx + ox, 0.24f, cz + oz, 0.088f, 0.48f, 0.088f, 0.32f, 0.18f, 0.10f, kind = PbrSurfaceKind.MAHOGANY)
            }
        }
        pool.spawnBox(g, cx, 0.43f, cz, 0.74f, 0.07f, 0.66f, 0.36f, 0.20f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.50f, cz, 0.88f, 0.075f, 0.80f, 0.44f, 0.25f, 0.14f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.545f, cz, 0.90f, 0.018f, 0.26f, 0.60f, 0.12f, 0.16f, kind = PbrSurfaceKind.VELVET, beveled = true)
        pool.spawnBox(g, cx, 0.548f, cz, 0.91f, 0.014f, 0.04f, 0.88f, 0.72f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 86f)
        for (ox in listOf(-0.26f, 0.26f)) {
            for (oz in listOf(-0.24f, 0.24f)) {
                pool.spawnCylinder(g, cx + ox, 0.55f, cz + oz, 0.15f, 0.02f, 0.15f, 0.90f, 0.90f, 0.93f, shininess = 78f)
                pool.spawnSpindle(g, cx + ox + 0.09f, 0.595f, cz + oz, 0.048f, 0.09f, 0.048f, 0.78f, 0.88f, 0.96f, kind = PbrSurfaceKind.GLASS, shininess = 94f)
            }
        }
        pool.spawnCylinder(g, cx, 0.56f, cz, 0.24f, 0.02f, 0.18f, 0.84f, 0.86f, 0.90f, kind = PbrSurfaceKind.METAL, shininess = 92f)
        pool.spawnSphere(g, cx, 0.61f, cz, 0.17f, 0.10f, 0.13f, 0.68f, 0.36f, 0.14f, shininess = 66f)
        for (ox in listOf(-0.18f, 0.18f)) {
            pool.spawnSpindle(g, cx + ox, 0.62f, cz, 0.068f, 0.15f, 0.068f, 0.88f, 0.70f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
            pool.spawnCylinder(g, cx + ox, 0.70f, cz, 0.038f, 0.12f, 0.038f, 0.94f, 0.92f, 0.84f)
            pool.spawnSphere(g, cx + ox, 0.80f, cz, 0.052f, 0.095f, 0.052f, 1.0f, 0.82f, 0.24f, emissive = 1.15f)
        }
        spawnDiningChair(g, cx - 0.24f, cz - 0.44f, 0f)
        spawnDiningChair(g, cx + 0.24f, cz - 0.44f, 0f)
        spawnDiningChair(g, cx - 0.24f, cz + 0.44f, 180f)
        spawnDiningChair(g, cx + 0.24f, cz + 0.44f, 180f)
    }

    private fun spawnDiningChair(g: FilamentRenderPool.EntityGroup, x: Float, z: Float, rotYDeg: Float) {
        val dir = if (rotYDeg == 0f) -1f else 1f
        pool.spawnBox(g, x, 0.29f, z, 0.24f, 0.05f, 0.24f, 0.30f, 0.17f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, x, 0.332f, z, 0.22f, 0.048f, 0.22f, 0.34f, 0.15f, 0.13f, kind = PbrSurfaceKind.LEATHER, beveled = true)
        for (lx in listOf(-0.095f, 0.095f)) {
            for (lz in listOf(-0.095f, 0.095f)) {
                pool.spawnBox(g, x + lx, 0.145f, z + lz, 0.035f, 0.29f, 0.035f, 0.32f, 0.17f, 0.10f, kind = PbrSurfaceKind.MAHOGANY)
            }
        }
        val bz = z + dir * 0.105f
        pool.spawnBox(g, x - 0.095f, 0.48f, bz, 0.035f, 0.36f, 0.035f, 0.34f, 0.19f, 0.10f, kind = PbrSurfaceKind.MAHOGANY)
        pool.spawnBox(g, x + 0.095f, 0.48f, bz, 0.035f, 0.36f, 0.035f, 0.34f, 0.19f, 0.10f, kind = PbrSurfaceKind.MAHOGANY)
        pool.spawnBox(g, x, 0.63f, bz, 0.23f, 0.06f, 0.038f, 0.38f, 0.21f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, x, 0.48f, bz, 0.18f, 0.045f, 0.03f, 0.38f, 0.21f, 0.11f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
    }

    fun spawnKitchenIsland(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.06f, cz, 0.78f, 0.12f, 0.78f, 0.66f, 0.62f, 0.56f, beveled = true)
        pool.spawnBox(g, cx, 0.34f, cz, 0.82f, 0.52f, 0.82f, 0.78f, 0.75f, 0.68f, beveled = true)
        pool.spawnBox(g, cx - 0.18f, 0.48f, cz + 0.42f, 0.14f, 0.025f, 0.03f, 0.88f, 0.72f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f, beveled = true)
        pool.spawnBox(g, cx + 0.18f, 0.48f, cz + 0.42f, 0.14f, 0.025f, 0.03f, 0.88f, 0.72f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f, beveled = true)
        pool.spawnBox(g, cx, 0.64f, cz, 0.92f, 0.085f, 0.92f, 0.36f, 0.42f, 0.48f, kind = PbrSurfaceKind.KITCHEN_TILE, shininess = 78f, beveled = true)
        pool.spawnBox(g, cx - 0.14f, 0.695f, cz + 0.06f, 0.36f, 0.03f, 0.26f, 0.62f, 0.42f, 0.24f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx - 0.18f, 0.735f, cz + 0.06f, 0.20f, 0.06f, 0.10f, 0.78f, 0.56f, 0.28f, beveled = true)
        pool.spawnCylinder(g, cx + 0.18f, 0.74f, cz - 0.18f, 0.22f, 0.11f, 0.22f, 0.82f, 0.44f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
        pool.spawnBox(g, cx + 0.34f, 0.76f, cz - 0.18f, 0.18f, 0.025f, 0.03f, 0.22f, 0.24f, 0.28f, kind = PbrSurfaceKind.METAL)
        pool.spawnCylinder(g, cx + 0.24f, 0.745f, cz + 0.16f, 0.10f, 0.12f, 0.10f, 0.74f, 0.18f, 0.20f, shininess = 68f)
    }

    fun spawnWorkbench(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        // Gritty tactical trap-crafting workbench with steel vise, blueprint map, toolbox & copper spool
        for (ox in listOf(-0.34f, 0.34f)) {
            for (oz in listOf(-0.30f, 0.30f)) {
                pool.spawnBox(g, cx + ox, 0.28f, cz + oz, 0.09f, 0.56f, 0.09f, 0.28f, 0.19f, 0.12f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            }
        }
        // Lower utility shelf
        pool.spawnBox(g, cx, 0.16f, cz, 0.72f, 0.04f, 0.60f, 0.24f, 0.17f, 0.11f, kind = PbrSurfaceKind.MAHOGANY)
        // Heavy scarred butcher-block bench top
        pool.spawnBox(g, cx, 0.58f, cz, 0.90f, 0.09f, 0.80f, 0.38f, 0.26f, 0.16f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        // Unrolled tactical house-defense blueprint + weights
        pool.spawnBox(g, cx + 0.02f, 0.630f, cz + 0.10f, 0.34f, 0.010f, 0.24f, 0.22f, 0.38f, 0.50f, rotYDeg = -6f)
        // Heavy crimson steel mechanic's toolbox with chrome latch
        pool.spawnBox(g, cx - 0.20f, 0.71f, cz - 0.14f, 0.32f, 0.17f, 0.20f, 0.46f, 0.13f, 0.13f, kind = PbrSurfaceKind.METAL, beveled = true)
        pool.spawnBox(g, cx - 0.20f, 0.74f, cz - 0.035f, 0.08f, 0.03f, 0.018f, 0.78f, 0.80f, 0.84f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        // Cast-iron bench vise on front-right corner
        pool.spawnBox(g, cx + 0.32f, 0.68f, cz + 0.26f, 0.14f, 0.12f, 0.12f, 0.20f, 0.24f, 0.28f, kind = PbrSurfaceKind.METAL, beveled = true)
        pool.spawnCylinder(g, cx + 0.39f, 0.68f, cz + 0.26f, 0.025f, 0.18f, 0.025f, 0.76f, 0.78f, 0.82f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL, shininess = 88f)
        // Brushed steel canister / paint solvent tin + warm inspection lantern
        pool.spawnCylinder(g, cx + 0.22f, 0.71f, cz - 0.14f, 0.17f, 0.18f, 0.17f, 0.56f, 0.58f, 0.62f, kind = PbrSurfaceKind.METAL, shininess = 84f)
        pool.spawnSphere(g, cx - 0.30f, 0.70f, cz + 0.20f, 0.075f, 0.11f, 0.075f, 1.0f, 0.76f, 0.34f, emissive = 1.05f)
    }

    fun spawnToyDisplayIsland(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.28f, cz, 0.84f, 0.56f, 0.84f, 0.12f, 0.28f, 0.20f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, cx, 0.58f, cz, 0.90f, 0.07f, 0.90f, 0.68f, 0.54f, 0.20f, kind = PbrSurfaceKind.METAL, shininess = 84f, beveled = true)
        pool.spawnBox(g, cx - 0.20f, 0.72f, cz - 0.18f, 0.24f, 0.22f, 0.24f, 0.48f, 0.15f, 0.16f, kind = PbrSurfaceKind.VELVET, beveled = true)
        pool.spawnBox(g, cx + 0.20f, 0.70f, cz + 0.16f, 0.22f, 0.18f, 0.22f, 0.16f, 0.30f, 0.46f, kind = PbrSurfaceKind.VELVET, beveled = true)
        pool.spawnBox(g, cx + 0.16f, 0.74f, cz - 0.18f, 0.16f, 0.24f, 0.16f, 0.74f, 0.58f, 0.20f, rotYDeg = 32f, kind = PbrSurfaceKind.METAL, emissive = 0.20f, beveled = true)
    }

    fun spawnStaircase(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float, isUp: Boolean, runner: Triple<Float, Float, Float>) {
        val steps = 6
        val sz = 1f / steps
        for (i in 0 until steps) {
            val h = if (isUp) (i + 1) * 0.14f else (steps - i) * 0.14f
            val zPos = cz - 0.5f + (i + 0.5f) * sz
            pool.spawnBox(g, cx, h * 0.5f, zPos, 0.94f, h, sz + 0.01f, 0.44f, 0.27f, 0.16f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            pool.spawnBox(g, cx, h + 0.016f, zPos, 0.54f, 0.03f, sz, runner.first, runner.second, runner.third, kind = PbrSurfaceKind.VELVET, beveled = true)
            val rodZ = if (isUp) zPos - sz * 0.42f else zPos + sz * 0.42f
            pool.spawnCylinder(g, cx, h + 0.026f, rodZ, 0.024f, 0.58f, 0.024f, 0.88f, 0.72f, 0.26f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL, shininess = 88f, castShadows = false)
        }
        val slopeDeg = if (isUp) -36f else 36f
        for (side in listOf(-1f, 1f)) {
            val bx = cx + side * 0.45f
            pool.spawnBox(g, bx, 0.82f, cz, 0.075f, 0.065f, 1.12f, 0.34f, 0.18f, 0.10f, rotXDeg = slopeDeg, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            for (b in 0 until 4) {
                val frac = (b + 0.5f) / 4f
                val bz = cz - 0.42f + frac * 0.84f
                val stepH = if (isUp) 0.18f + frac * 0.68f else 0.86f - frac * 0.68f
                val railY = stepH + 0.34f
                val spindleH = (railY - stepH * 0.5f).coerceAtLeast(0.32f)
                pool.spawnSpindle(g, bx, stepH * 0.5f + spindleH * 0.5f, bz, 0.044f, spindleH, 0.044f, 0.82f, 0.78f, 0.72f)
                pool.spawnSphere(g, bx + side * 0.03f, railY - 0.05f, bz, 0.095f, 0.085f, 0.12f, 0.09f, 0.36f, 0.18f, castShadows = false)
                if (b % 2 == 0) {
                    pool.spawnSphere(g, bx + side * 0.065f, railY - 0.05f, bz, 0.040f, 0.040f, 0.040f, 1.0f, 0.82f, 0.28f, emissive = 0.92f)
                }
            }
            pool.spawnBox(g, bx, 0.50f, cz + 0.44f, 0.105f, 1.00f, 0.105f, 0.34f, 0.18f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            pool.spawnSphere(g, bx, 1.05f, cz + 0.44f, 0.125f, 0.125f, 0.125f, 0.90f, 0.72f, 0.26f, kind = PbrSurfaceKind.METAL, emissive = 0.18f, shininess = 88f)
            pool.spawnBox(g, bx, 0.52f, cz - 0.44f, 0.095f, 1.04f, 0.095f, 0.34f, 0.18f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
            pool.spawnSphere(g, bx, 1.08f, cz - 0.44f, 0.115f, 0.115f, 0.115f, 0.90f, 0.72f, 0.26f, kind = PbrSurfaceKind.METAL, emissive = 0.16f, shininess = 88f)
        }
    }

    fun spawnFireplace(g: FilamentRenderPool.EntityGroup, x: Float, z: Float, ultraMode: Boolean): List<Int> {
        pool.spawnBox(g, x + 0.14f, 0.04f, z, 0.74f, 0.08f, 1.12f, 0.38f, 0.36f, 0.35f, beveled = true)
        pool.spawnBox(g, x, 0.82f, z, 0.44f, 1.64f, 0.96f, 0.42f, 0.18f, 0.16f, kind = PbrSurfaceKind.BRICK_WALL)
        pool.spawnBox(g, x + 0.08f, 0.92f, z, 0.56f, 0.095f, 1.10f, 0.38f, 0.21f, 0.13f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, x + 0.06f, 0.85f, z, 0.50f, 0.06f, 1.02f, 0.30f, 0.16f, 0.10f, kind = PbrSurfaceKind.MAHOGANY, beveled = true)
        pool.spawnBox(g, x + 0.14f, 0.34f, z, 0.26f, 0.52f, 0.60f, 0.05f, 0.04f, 0.04f)
        pool.spawnBox(g, x + 0.22f, 0.11f, z, 0.18f, 0.05f, 0.42f, 1.0f, 0.36f, 0.08f, emissive = 1.15f)
        pool.spawnCylinder(g, x + 0.21f, 0.16f, z - 0.05f, 0.075f, 0.38f, 0.075f, 0.22f, 0.13f, 0.08f, rotYDeg = 18f, rotZDeg = 78f)
        pool.spawnCylinder(g, x + 0.23f, 0.18f, z + 0.06f, 0.070f, 0.36f, 0.070f, 0.18f, 0.11f, 0.07f, rotYDeg = -24f, rotZDeg = 82f)

        val f1 = pool.spawnCone(g, x + 0.20f, 0.14f, z, 0.26f, 0.36f, 0.28f, 1.0f, 0.44f, 0.08f, emissive = 1.25f)
        val f2 = pool.spawnCone(g, x + 0.22f, 0.14f, z - 0.10f, 0.18f, 0.28f, 0.18f, 1.0f, 0.84f, 0.24f, emissive = 1.35f)
        val f3 = pool.spawnCone(g, x + 0.22f, 0.14f, z + 0.11f, 0.15f, 0.22f, 0.16f, 1.0f, 0.68f, 0.16f, emissive = 1.20f)

        val stockings = listOf(Triple(-0.30f, 0.72f, 0.16f), Triple(0.00f, 0.12f, 0.44f), Triple(0.30f, 0.72f, 0.16f))
        stockings.forEachIndexed { idx, (oz, sr, sg) ->
            val sb = if (idx == 1) 0.22f else 0.18f
            pool.spawnBox(g, x + 0.34f, 0.86f, z + oz, 0.05f, 0.055f, 0.11f, 0.88f, 0.88f, 0.90f, beveled = true)
            pool.spawnBox(g, x + 0.34f, 0.74f, z + oz, 0.045f, 0.19f, 0.09f, sr, sg, sb, kind = PbrSurfaceKind.VELVET, beveled = true)
            pool.spawnBox(g, x + 0.34f, 0.65f, z + oz + 0.04f, 0.048f, 0.07f, 0.14f, sr, sg, sb, kind = PbrSurfaceKind.VELVET, beveled = true)
        }
        if (ultraMode) {
            for (i in -4..4) {
                val gz = z + i * 0.115f
                pool.spawnSphere(g, x + 0.33f, 0.97f, gz, 0.11f, 0.09f, 0.14f, 0.09f, 0.36f, 0.18f, castShadows = false)
                val isGold = (i % 2 == 0)
                pool.spawnSphere(
                    g, x + 0.38f, 0.98f, gz, 0.036f, 0.036f, 0.036f,
                    if (isGold) 1.0f else 0.92f, if (isGold) 0.82f else 0.18f, if (isGold) 0.24f else 0.20f,
                    emissive = 0.88f,
                )
            }
            pool.spawnCylinder(g, x + 0.36f, 0.09f, z + 0.46f, 0.14f, 0.03f, 0.14f, 0.86f, 0.68f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
            pool.spawnCylinder(g, x + 0.36f, 0.34f, z + 0.46f, 0.025f, 0.50f, 0.025f, 0.86f, 0.68f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 88f)
            pool.spawnSphere(g, x + 0.36f, 0.60f, z + 0.46f, 0.055f, 0.055f, 0.055f, 0.90f, 0.72f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        }
        // Recessed dark mahogany 3D frame overmantel oil painting
        for (sy in listOf(-0.20f, 0.20f)) {
            pool.spawnBox(g, x + 0.245f, 1.32f + sy, z, 0.055f, 0.045f, 0.58f, 0.19f, 0.11f, 0.07f, kind = PbrSurfaceKind.MAHOGANY, shininess = 34f, beveled = true)
        }
        for (sz in listOf(-0.27f, 0.27f)) {
            pool.spawnBox(g, x + 0.245f, 1.32f, z + sz, 0.055f, 0.38f, 0.045f, 0.19f, 0.11f, 0.07f, kind = PbrSurfaceKind.MAHOGANY, shininess = 34f, beveled = true)
        }
        pool.spawnBox(g, x + 0.232f, 1.32f, z, 0.025f, 0.34f, 0.48f, 0.09f, 0.13f, 0.19f)
        pool.spawnBox(g, x + 0.240f, 1.22f, z, 0.014f, 0.10f, 0.44f, 0.28f, 0.31f, 0.35f)
        pool.spawnBox(g, x + 0.244f, 1.30f, z + 0.05f, 0.014f, 0.09f, 0.12f, 0.28f, 0.13f, 0.10f)
        pool.spawnBox(g, x + 0.248f, 1.30f, z + 0.05f, 0.014f, 0.036f, 0.036f, 0.58f, 0.46f, 0.20f, emissive = 0.14f)
        return listOf(f1, f2, f3)
    }

    fun spawnDemonFurnace(g: FilamentRenderPool.EntityGroup, x: Float, z: Float) {
        pool.spawnBox(g, x + 0.06f, 0.64f, z, 0.54f, 1.28f, 0.92f, 0.20f, 0.22f, 0.26f, kind = PbrSurfaceKind.METAL, shininess = 64f, beveled = true)
        pool.spawnCylinder(g, x + 0.04f, 1.48f, z - 0.22f, 0.20f, 0.52f, 0.20f, 0.30f, 0.32f, 0.36f, kind = PbrSurfaceKind.METAL, shininess = 72f)
        pool.spawnCylinder(g, x + 0.04f, 1.48f, z + 0.22f, 0.20f, 0.52f, 0.20f, 0.30f, 0.32f, 0.36f, kind = PbrSurfaceKind.METAL, shininess = 72f)
        pool.spawnBox(g, x + 0.34f, 0.42f, z, 0.05f, 0.38f, 0.58f, 1.0f, 0.36f, 0.08f, emissive = 1.20f)
        for (bar in -2..2) {
            pool.spawnBox(g, x + 0.365f, 0.42f, z + bar * 0.11f, 0.03f, 0.40f, 0.035f, 0.12f, 0.12f, 0.14f, kind = PbrSurfaceKind.METAL)
        }
        pool.spawnSphere(g, x + 0.35f, 0.90f, z - 0.18f, 0.11f, 0.09f, 0.14f, 1.0f, 0.82f, 0.18f, emissive = 1.15f)
        pool.spawnSphere(g, x + 0.35f, 0.90f, z + 0.18f, 0.11f, 0.09f, 0.14f, 1.0f, 0.82f, 0.18f, emissive = 1.15f)
    }

    fun spawnChandelier(g: FilamentRenderPool.EntityGroup, x: Float, y: Float, z: Float) {
        pool.spawnCylinder(g, x, y + 0.35f, z, 0.04f, 0.70f, 0.04f, 0.88f, 0.70f, 0.24f, kind = PbrSurfaceKind.METAL, shininess = 90f, castShadows = false)
        pool.spawnSphere(g, x, y - 0.04f, z, 0.13f, 0.17f, 0.13f, 0.90f, 0.95f, 1.0f, kind = PbrSurfaceKind.GLASS, emissive = 0.55f, shininess = 96f, castShadows = false)
        for (i in 0 until 6) {
            val ang = i * (PI.toFloat() / 3f)
            val ax = x + cos(ang) * 0.36f
            val az = z + sin(ang) * 0.36f
            pool.spawnBox(g, x + cos(ang) * 0.18f, y, z + sin(ang) * 0.18f, 0.36f, 0.03f, 0.03f, 0.88f, 0.70f, 0.24f, rotYDeg = -(ang * 180f / PI.toFloat()), kind = PbrSurfaceKind.METAL, shininess = 90f, beveled = true, castShadows = false)
            pool.spawnCylinder(g, ax, y + 0.07f, az, 0.035f, 0.11f, 0.035f, 0.94f, 0.92f, 0.86f, castShadows = false)
            pool.spawnSphere(g, ax, y + 0.15f, az, 0.055f, 0.085f, 0.055f, 1.0f, 0.86f, 0.44f, emissive = 1.25f)
        }
    }

    fun spawnVintageStreetLamp(g: FilamentRenderPool.EntityGroup, x: Float, z: Float) {
        pool.spawnCylinder(g, x, 0.12f, z, 0.22f, 0.24f, 0.22f, 0.11f, 0.13f, 0.16f, kind = PbrSurfaceKind.METAL, shininess = 68f)
        pool.spawnCylinder(g, x, 0.98f, z, 0.068f, 1.68f, 0.068f, 0.12f, 0.14f, 0.17f, kind = PbrSurfaceKind.METAL, shininess = 72f)
        pool.spawnBox(g, x, 1.76f, z, 0.22f, 0.055f, 0.22f, 0.11f, 0.13f, 0.16f, kind = PbrSurfaceKind.METAL, beveled = true)
        pool.spawnSphere(g, x, 1.92f, z, 0.20f, 0.26f, 0.20f, 1.0f, 0.80f, 0.40f, kind = PbrSurfaceKind.SOLID, emissive = 1.45f)
        pool.spawnCone(g, x, 2.04f, z, 0.28f, 0.14f, 0.28f, 0.10f, 0.12f, 0.15f)
        // Volumetric warm sodium-amber light cone spilling downward onto the snowy winter yard
        pool.spawnLightCone(
            g, x, 1.88f, z,
            length = 2.05f, radiusY = 1.15f, radiusZ = 1.15f,
            rotZDeg = -90f,
            r = 1.0f, g = 0.72f, b = 0.30f, alpha = 0.14f,
        )
    }

    /**
     * Irregular, multi-layered northern winter conifer built from a gnarled bark trunk,
     * 5 staggered asymmetric whorls of drooping pine boughs (matte PINE_FOLIAGE texture),
     * and patchy matte snow clumps resting only on upper needle surfaces — ZERO smooth cones.
     */
    fun spawnSnowyPine(g: FilamentRenderPool.EntityGroup, x: Float, z: Float) {
        val seed = ((x * 37f + z * 53f).toInt() and 0x7FFF)
        val baseYaw = (seed % 360).toFloat()
        // Tapered gnarled bark trunk + flared root base
        pool.spawnCylinder(g, x, 0.16f, z, 0.24f, 0.32f, 0.24f, 0.19f, 0.13f, 0.09f, kind = PbrSurfaceKind.MAHOGANY)
        pool.spawnCylinder(g, x, 1.05f, z, 0.14f, 1.85f, 0.14f, 0.22f, 0.15f, 0.10f, kind = PbrSurfaceKind.MAHOGANY)

        // 5 staggered irregular branch whorls (bottom widest -> crown jagged spire)
        data class TierSpec(val y: Float, val count: Int, val len: Float, val wid: Float, val pitch: Float, val snowChance: Int)
        val tiers = listOf(
            TierSpec(0.56f, 6, 0.86f, 0.62f, 16f, 2),
            TierSpec(0.94f, 6, 0.74f, 0.54f, 13f, 2),
            TierSpec(1.30f, 5, 0.60f, 0.46f, 10f, 1),
            TierSpec(1.62f, 5, 0.46f, 0.38f, 6f, 1),
            TierSpec(1.90f, 4, 0.30f, 0.28f, -14f, 1),
        )
        tiers.forEachIndexed { tIdx, tier ->
            val tierTwist = baseYaw + tIdx * 37f
            for (b in 0 until tier.count) {
                val h = (seed + tIdx * 19 + b * 31) % 100
                val yaw = tierTwist + (b * 360f / tier.count) + (h % 21 - 10) * 1.1f
                val lenJitter = 0.84f + (h % 33) * 0.010f
                val pitchJitter = tier.pitch + (h % 13 - 6) * 1.2f
                val yOff = tier.y + (h % 9 - 4) * 0.014f
                val shade = 0.84f + (h % 25) * 0.012f
                pool.spawnPineBough(
                    g, x, yOff, z,
                    width = tier.wid * lenJitter,
                    thick = 0.24f + (4 - tIdx) * 0.03f,
                    length = tier.len * lenJitter,
                    rotYDeg = yaw,
                    rotXDeg = pitchJitter,
                    r = 0.06f * shade,
                    g = 0.14f * shade,
                    b = 0.10f * shade,
                    kind = PbrSurfaceKind.PINE_FOLIAGE,
                )
                // Irregular matte winter snow drift resting on top of selected outer boughs
                if ((b + tIdx) % tier.snowChance == 0) {
                    pool.spawnPineBough(
                        g, x, yOff + 0.055f, z,
                        width = tier.wid * lenJitter * 0.72f,
                        thick = 0.12f,
                        length = tier.len * lenJitter * 0.78f,
                        rotYDeg = yaw + 3f,
                        rotXDeg = pitchJitter - 2f,
                        r = 0.54f,
                        g = 0.62f,
                        b = 0.72f,
                        kind = PbrSurfaceKind.SNOW,
                        castShadows = false,
                    )
                }
            }
        }
        // Asymmetric jagged evergreen crown spire
        pool.spawnPineBough(g, x, 2.02f, z, 0.22f, 0.18f, 0.32f, baseYaw, rotXDeg = -72f, r = 0.07f, g = 0.15f, b = 0.11f)
        pool.spawnPineBough(g, x, 2.08f, z, 0.16f, 0.12f, 0.22f, baseYaw + 125f, rotXDeg = -76f, r = 0.56f, g = 0.64f, b = 0.74f, kind = PbrSurfaceKind.SNOW, castShadows = false)
    }

    fun spawnGeorgianFrontPortico(g: FilamentRenderPool.EntityGroup, cx: Float, cz: Float) {
        pool.spawnBox(g, cx, 0.04f, cz + 0.56f, 1.56f, 0.10f, 0.78f, 0.40f, 0.19f, 0.17f, kind = PbrSurfaceKind.BRICK_WALL, beveled = true)
        pool.spawnBox(g, cx, 0.01f, cz + 1.02f, 1.24f, 0.06f, 0.34f, 0.48f, 0.50f, 0.54f, beveled = true)
        for (side in listOf(-0.62f, 0.62f)) {
            val px = cx + side
            val pz = cz + 0.78f
            pool.spawnBox(g, px, 0.14f, pz, 0.20f, 0.12f, 0.20f, 0.76f, 0.74f, 0.70f, beveled = true)
            pool.spawnSpindle(g, px, 0.78f, pz, 0.17f, 1.22f, 0.17f, 0.80f, 0.78f, 0.74f, shininess = 42f)
            pool.spawnBox(g, px, 1.38f, pz, 0.22f, 0.09f, 0.22f, 0.76f, 0.74f, 0.70f, beveled = true)
            for (k in 0 until 6) {
                val ang = k * 1.15f
                val gy = 0.28f + k * 0.19f
                val gx = px + cos(ang) * 0.10f
                val gz = pz + sin(ang) * 0.10f
                pool.spawnSphere(g, gx, gy, gz, 0.09f, 0.075f, 0.09f, 0.08f, 0.32f, 0.16f, castShadows = false)
                pool.spawnSphere(g, gx + cos(ang) * 0.03f, gy, gz + sin(ang) * 0.03f, 0.038f, 0.038f, 0.038f, 1.0f, 0.84f, 0.30f, emissive = 0.92f)
            }
        }
        pool.spawnBox(g, cx, 1.48f, cz + 0.46f, 1.66f, 0.12f, 0.92f, 0.78f, 0.76f, 0.72f, beveled = true)
        pool.spawnBox(g, cx, 1.56f, cz + 0.46f, 1.72f, 0.07f, 0.98f, 0.74f, 0.80f, 0.86f, kind = PbrSurfaceKind.SNOW, beveled = true)
    }

    fun spawnSnowyFoundationHedges(g: FilamentRenderPool.EntityGroup, gridWidth: Int, gridHeight: Int) {
        val midX = gridWidth * 0.5f
        val bushSpots = listOf(
            2.4f to (gridHeight - 0.95f), 3.5f to (gridHeight - 0.95f), 4.8f to (gridHeight - 0.95f),
            (gridWidth - 4.8f) to (gridHeight - 0.95f), (gridWidth - 3.5f) to (gridHeight - 0.95f), (gridWidth - 2.4f) to (gridHeight - 0.95f),
            0.88f to 2.5f, 0.88f to 5.5f, (gridWidth - 0.88f) to 2.5f, (gridWidth - 0.88f) to 5.5f,
        )
        for ((bx, bz) in bushSpots) {
            if (kotlin.math.abs(bx - midX) < 1.35f && bz > gridHeight - 1.5f) continue
            pool.spawnSphere(g, bx, 0.24f, bz, 0.72f, 0.46f, 0.54f, 0.08f, 0.28f, 0.15f)
            pool.spawnSphere(g, bx, 0.42f, bz, 0.58f, 0.18f, 0.44f, 0.72f, 0.78f, 0.86f, kind = PbrSurfaceKind.SNOW)
            for (l in -1..1) {
                pool.spawnSphere(g, bx + l * 0.20f, 0.30f, bz + 0.22f, 0.045f, 0.045f, 0.045f, 1.0f, 0.82f, 0.28f, emissive = 0.85f)
            }
        }
    }

    fun spawnSuburbanMailbox(g: FilamentRenderPool.EntityGroup, x: Float, z: Float) {
        pool.spawnBox(g, x, 0.34f, z, 0.09f, 0.68f, 0.09f, 0.76f, 0.78f, 0.82f, beveled = true)
        pool.spawnBox(g, x, 0.72f, z, 0.18f, 0.16f, 0.32f, 0.14f, 0.18f, 0.24f, kind = PbrSurfaceKind.METAL, beveled = true)
        pool.spawnBox(g, x, 0.81f, z, 0.19f, 0.04f, 0.30f, 0.74f, 0.80f, 0.88f, kind = PbrSurfaceKind.SNOW, beveled = true)
        pool.spawnBox(g, x + 0.105f, 0.78f, z + 0.06f, 0.02f, 0.12f, 0.04f, 0.78f, 0.16f, 0.18f)
    }

    fun spawnWetBanditsVan(g: FilamentRenderPool.EntityGroup, x: Float, z: Float) {
        pool.spawnBox(g, x, 0.56f, z, 2.35f, 0.72f, 1.02f, 0.20f, 0.30f, 0.44f, kind = PbrSurfaceKind.METAL, shininess = 62f, beveled = true)
        pool.spawnBox(g, x, 0.52f, z, 2.38f, 0.14f, 1.04f, 0.78f, 0.80f, 0.82f, beveled = true)
        pool.spawnBox(g, x - 0.26f, 1.06f, z, 1.66f, 0.44f, 0.96f, 0.22f, 0.32f, 0.46f, kind = PbrSurfaceKind.METAL, shininess = 64f, beveled = true)
        pool.spawnBox(g, x - 0.26f, 1.30f, z, 1.56f, 0.06f, 0.90f, 0.74f, 0.80f, 0.88f, kind = PbrSurfaceKind.SNOW, beveled = true)
        pool.spawnBox(g, x + 0.62f, 0.98f, z, 0.22f, 0.34f, 0.86f, 0.16f, 0.24f, 0.34f, rotZDeg = 20f, kind = PbrSurfaceKind.GLASS, shininess = 94f)
        pool.spawnBox(g, x + 0.44f, 0.98f, z + 0.49f, 0.42f, 0.28f, 0.02f, 0.16f, 0.24f, 0.34f, kind = PbrSurfaceKind.GLASS)
        pool.spawnBox(g, x + 0.44f, 0.98f, z - 0.49f, 0.42f, 0.28f, 0.02f, 0.16f, 0.24f, 0.34f, kind = PbrSurfaceKind.GLASS)
        pool.spawnBox(g, x + 1.22f, 0.28f, z, 0.12f, 0.12f, 1.06f, 0.76f, 0.80f, 0.84f, kind = PbrSurfaceKind.METAL, shininess = 92f, beveled = true)
        pool.spawnBox(g, x - 1.22f, 0.28f, z, 0.12f, 0.12f, 1.06f, 0.76f, 0.80f, 0.84f, kind = PbrSurfaceKind.METAL, shininess = 92f, beveled = true)
        pool.spawnBox(g, x - 0.24f, 1.38f, z - 0.24f, 1.56f, 0.04f, 0.04f, 0.76f, 0.80f, 0.84f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        pool.spawnBox(g, x - 0.24f, 1.38f, z + 0.24f, 1.56f, 0.04f, 0.04f, 0.76f, 0.80f, 0.84f, kind = PbrSurfaceKind.METAL, shininess = 90f)
        for (r in -3..3) {
            pool.spawnBox(g, x - 0.24f + r * 0.22f, 1.38f, z, 0.035f, 0.035f, 0.46f, 0.76f, 0.80f, 0.84f, kind = PbrSurfaceKind.METAL)
        }
        for (wx in listOf(-0.74f, 0.76f)) {
            for (wz in listOf(-0.52f, 0.52f)) {
                pool.spawnCylinder(g, x + wx, 0.22f, z + wz, 0.42f, 0.16f, 0.42f, 0.09f, 0.10f, 0.12f, rotYDeg = 90f, rotZDeg = 90f)
                pool.spawnCylinder(g, x + wx, 0.22f, z + wz + (if (wz > 0) 0.04f else -0.04f), 0.22f, 0.12f, 0.22f, 0.78f, 0.82f, 0.86f, rotYDeg = 90f, rotZDeg = 90f, kind = PbrSurfaceKind.METAL, shininess = 92f)
            }
        }
        for (lz in listOf(-0.34f, 0.34f)) {
            pool.spawnBox(g, x + 1.19f, 0.54f, z + lz, 0.04f, 0.14f, 0.18f, 1.0f, 0.90f, 0.58f, emissive = 1.20f)
            pool.spawnBox(g, x - 1.19f, 0.54f, z + lz, 0.04f, 0.18f, 0.12f, 0.96f, 0.16f, 0.16f, emissive = 0.95f)
        }
    }

    fun spawnBrickChimneyStack(g: FilamentRenderPool.EntityGroup, x: Float, z: Float) {
        pool.spawnBox(g, x - 0.36f, 1.18f, z, 0.56f, 2.36f, 0.86f, 0.42f, 0.18f, 0.16f, kind = PbrSurfaceKind.BRICK_WALL)
        pool.spawnBox(g, x - 0.36f, 2.38f, z, 0.66f, 0.10f, 0.96f, 0.70f, 0.68f, 0.64f, beveled = true)
        pool.spawnBox(g, x - 0.36f, 2.45f, z, 0.68f, 0.06f, 0.98f, 0.74f, 0.80f, 0.88f, kind = PbrSurfaceKind.SNOW, beveled = true)
        pool.spawnCylinder(g, x - 0.36f, 2.58f, z - 0.18f, 0.18f, 0.24f, 0.18f, 0.58f, 0.32f, 0.22f)
        pool.spawnCylinder(g, x - 0.36f, 2.58f, z + 0.18f, 0.18f, 0.24f, 0.18f, 0.58f, 0.32f, 0.22f)
    }

    fun spawnWrappedGift(
        g: FilamentRenderPool.EntityGroup,
        x: Float,
        z: Float,
        w: Float,
        h: Float,
        r: Float,
        gg: Float,
        b: Float,
        rr: Float,
        rg: Float,
        rb: Float,
        rotDeg: Float,
    ) {
        pool.spawnBox(g, x, h * 0.5f + 0.02f, z, w, h, w, r, gg, b, rotYDeg = rotDeg, beveled = true)
        pool.spawnBox(g, x, h * 0.5f + 0.02f, z, w + 0.015f, h + 0.01f, 0.04f, rr, rg, rb, rotYDeg = rotDeg, kind = PbrSurfaceKind.METAL, shininess = 78f, castShadows = false)
        pool.spawnBox(g, x, h * 0.5f + 0.02f, z, 0.04f, h + 0.01f, w + 0.015f, rr, rg, rb, rotYDeg = rotDeg, kind = PbrSurfaceKind.METAL, shininess = 78f, castShadows = false)
        pool.spawnSphere(g, x, h + 0.04f, z, 0.06f, 0.045f, 0.06f, rr, rg, rb, emissive = 0.16f, castShadows = false)
    }
}
