package com.example.game.model

/** Obrysy mebli (w kaflach), wpisywane przez budowniczego domu i używane w kolizjach Kevina. */
object FurnitureObstacles {
    class Box(val floor: Int, val x: Float, val z: Float, val halfW: Float, val halfD: Float)

    private val boxes = java.util.concurrent.CopyOnWriteArrayList<Box>()

    fun clear() = boxes.clear()

    fun add(floor: Int, x: Float, z: Float, halfW: Float, halfD: Float) {
        boxes.add(Box(floor, x, z, halfW, halfD))
    }

    fun overlaps(floor: Int, x: Float, z: Float, r: Float): Boolean = boxes.any {
        it.floor == floor && kotlin.math.abs(x - it.x) < it.halfW + r && kotlin.math.abs(z - it.z) < it.halfD + r
    }
}
