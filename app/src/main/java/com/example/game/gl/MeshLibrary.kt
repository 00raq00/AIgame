package com.example.game.gl

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure CPU procedural 3D mesh data storing 8 floats per vertex:
 * (posX, posY, posZ, normX, normY, normZ, u, v).
 * Uploaded directly into Google Filament VertexBuffer + IndexBuffer + quaternion TANGENTS.
 */
class Mesh(val vertices: FloatArray) {
    val vertexCount: Int = vertices.size / FLOATS_PER_VERTEX

    companion object {
        const val FLOATS_PER_VERTEX = 8
    }
}

object MeshLibrary {

    fun createUnitCube(): Mesh {
        val v = ArrayList<Float>(36 * 8)
        fun addFace(
            p0: FloatArray,
            p1: FloatArray,
            p2: FloatArray,
            p3: FloatArray,
            n: FloatArray,
        ) {
            addVert(v, p0, n, 0f, 1f)
            addVert(v, p1, n, 1f, 1f)
            addVert(v, p2, n, 1f, 0f)
            addVert(v, p0, n, 0f, 1f)
            addVert(v, p2, n, 1f, 0f)
            addVert(v, p3, n, 0f, 0f)
        }

        val h = 0.5f
        addFace(floatArrayOf(-h, -h, h), floatArrayOf(h, -h, h), floatArrayOf(h, h, h), floatArrayOf(-h, h, h), floatArrayOf(0f, 0f, 1f))
        addFace(floatArrayOf(h, -h, -h), floatArrayOf(-h, -h, -h), floatArrayOf(-h, h, -h), floatArrayOf(h, h, -h), floatArrayOf(0f, 0f, -1f))
        addFace(floatArrayOf(h, -h, h), floatArrayOf(h, -h, -h), floatArrayOf(h, h, -h), floatArrayOf(h, h, h), floatArrayOf(1f, 0f, 0f))
        addFace(floatArrayOf(-h, -h, -h), floatArrayOf(-h, -h, h), floatArrayOf(-h, h, h), floatArrayOf(-h, h, -h), floatArrayOf(-1f, 0f, 0f))
        addFace(floatArrayOf(-h, h, h), floatArrayOf(h, h, h), floatArrayOf(h, h, -h), floatArrayOf(-h, h, -h), floatArrayOf(0f, 1f, 0f))
        addFace(floatArrayOf(-h, -h, -h), floatArrayOf(h, -h, -h), floatArrayOf(h, -h, h), floatArrayOf(-h, -h, h), floatArrayOf(0f, -1f, 0f))

        return Mesh(v.toFloatArray())
    }

    /**
     * Chamfered / beveled 3D unit box (-0.5..+0.5) with smooth rounded-edge normals so every
     * piece of furniture, molding, cabinet, doorframe, and stair tread catches crisp PBR specular
     * edge highlights instead of razor-sharp 1998 box edges!
     */
    fun createBeveledCube(bevel: Float = 0.06f): Mesh {
        val h = 0.5f
        val i = (h - bevel).coerceAtLeast(0.05f)
        val v = ArrayList<Float>(180 * 8)

        fun addQuad(
            p0: FloatArray,
            p1: FloatArray,
            p2: FloatArray,
            p3: FloatArray,
            n0: FloatArray,
            n1: FloatArray,
            n2: FloatArray,
            n3: FloatArray,
            u0: Float = 0f,
            v0: Float = 1f,
            u1: Float = 1f,
            v1: Float = 0f,
        ) {
            addVert(v, p0, n0, u0, v0)
            addVert(v, p1, n1, u1, v0)
            addVert(v, p2, n2, u1, v1)
            addVert(v, p0, n0, u0, v0)
            addVert(v, p2, n2, u1, v1)
            addVert(v, p3, n3, u0, v1)
        }

        fun addFlatQuad(
            p0: FloatArray,
            p1: FloatArray,
            p2: FloatArray,
            p3: FloatArray,
            n: FloatArray,
        ) {
            addQuad(p0, p1, p2, p3, n, n, n, n)
        }

        fun addBevelStrip(
            p0: FloatArray,
            p1: FloatArray,
            p2: FloatArray,
            p3: FloatArray,
            nA: FloatArray,
            nB: FloatArray,
        ) {
            val mid = normalize(floatArrayOf(nA[0] + nB[0], nA[1] + nB[1], nA[2] + nB[2]))
            addQuad(p0, p1, p2, p3, mid, mid, mid, mid, 0.05f, 0.95f, 0.95f, 0.05f)
        }

        fun addCornerTri(
            p0: FloatArray,
            p1: FloatArray,
            p2: FloatArray,
            sx: Float,
            sy: Float,
            sz: Float,
        ) {
            val n = normalize(floatArrayOf(sx, sy, sz))
            // Ensure outward winding via cross product check
            val e1x = p1[0] - p0[0]
            val e1y = p1[1] - p0[1]
            val e1z = p1[2] - p0[2]
            val e2x = p2[0] - p0[0]
            val e2y = p2[1] - p0[1]
            val e2z = p2[2] - p0[2]
            val cx = e1y * e2z - e1z * e2y
            val cy = e1z * e2x - e1x * e2z
            val cz = e1x * e2y - e1y * e2x
            val dot = cx * n[0] + cy * n[1] + cz * n[2]
            if (dot >= 0f) {
                addVert(v, p0, n, 0.5f, 0.5f)
                addVert(v, p1, n, 0.5f, 0.5f)
                addVert(v, p2, n, 0.5f, 0.5f)
            } else {
                addVert(v, p0, n, 0.5f, 0.5f)
                addVert(v, p2, n, 0.5f, 0.5f)
                addVert(v, p1, n, 0.5f, 0.5f)
            }
        }

        val nFront = floatArrayOf(0f, 0f, 1f)
        val nBack = floatArrayOf(0f, 0f, -1f)
        val nRight = floatArrayOf(1f, 0f, 0f)
        val nLeft = floatArrayOf(-1f, 0f, 0f)
        val nTop = floatArrayOf(0f, 1f, 0f)
        val nBot = floatArrayOf(0f, -1f, 0f)

        // 6 inset main flat faces
        addFlatQuad(floatArrayOf(-i, -i, h), floatArrayOf(i, -i, h), floatArrayOf(i, i, h), floatArrayOf(-i, i, h), nFront)
        addFlatQuad(floatArrayOf(i, -i, -h), floatArrayOf(-i, -i, -h), floatArrayOf(-i, i, -h), floatArrayOf(i, i, -h), nBack)
        addFlatQuad(floatArrayOf(h, -i, i), floatArrayOf(h, -i, -i), floatArrayOf(h, i, -i), floatArrayOf(h, i, i), nRight)
        addFlatQuad(floatArrayOf(-h, -i, -i), floatArrayOf(-h, -i, i), floatArrayOf(-h, i, i), floatArrayOf(-h, i, -i), nLeft)
        addFlatQuad(floatArrayOf(-i, h, i), floatArrayOf(i, h, i), floatArrayOf(i, h, -i), floatArrayOf(-i, h, -i), nTop)
        addFlatQuad(floatArrayOf(-i, -h, -i), floatArrayOf(i, -h, -i), floatArrayOf(i, -h, i), floatArrayOf(-i, -h, i), nBot)

        // 4 Top horizontal bevel strips
        addBevelStrip(floatArrayOf(-i, i, h), floatArrayOf(i, i, h), floatArrayOf(i, h, i), floatArrayOf(-i, h, i), nFront, nTop)
        addBevelStrip(floatArrayOf(i, i, -h), floatArrayOf(-i, i, -h), floatArrayOf(-i, h, -i), floatArrayOf(i, h, -i), nBack, nTop)
        addBevelStrip(floatArrayOf(h, i, i), floatArrayOf(h, i, -i), floatArrayOf(i, h, -i), floatArrayOf(i, h, i), nRight, nTop)
        addBevelStrip(floatArrayOf(-h, i, -i), floatArrayOf(-h, i, i), floatArrayOf(-i, h, i), floatArrayOf(-i, h, -i), nLeft, nTop)

        // 4 Bottom horizontal bevel strips
        addBevelStrip(floatArrayOf(-i, -h, i), floatArrayOf(i, -h, i), floatArrayOf(i, -i, h), floatArrayOf(-i, -i, h), nBot, nFront)
        addBevelStrip(floatArrayOf(i, -h, -i), floatArrayOf(-i, -h, -i), floatArrayOf(-i, -i, -h), floatArrayOf(i, -i, -h), nBot, nBack)
        addBevelStrip(floatArrayOf(i, -h, i), floatArrayOf(i, -h, -i), floatArrayOf(h, -i, -i), floatArrayOf(h, -i, i), nBot, nRight)
        addBevelStrip(floatArrayOf(-i, -h, -i), floatArrayOf(-i, -h, i), floatArrayOf(-h, -i, i), floatArrayOf(-h, -i, -i), nBot, nLeft)

        // 4 Vertical side bevel strips
        addBevelStrip(floatArrayOf(i, -i, h), floatArrayOf(h, -i, i), floatArrayOf(h, i, i), floatArrayOf(i, i, h), nFront, nRight)
        addBevelStrip(floatArrayOf(h, -i, -i), floatArrayOf(i, -i, -h), floatArrayOf(i, i, -h), floatArrayOf(h, i, -i), nRight, nBack)
        addBevelStrip(floatArrayOf(-i, -i, -h), floatArrayOf(-h, -i, -i), floatArrayOf(-h, i, -i), floatArrayOf(-i, i, -h), nBack, nLeft)
        addBevelStrip(floatArrayOf(-h, -i, i), floatArrayOf(-i, -i, h), floatArrayOf(-i, i, h), floatArrayOf(-h, i, i), nLeft, nFront)

        // 8 Corner triangular bevel facets
        for (sx in floatArrayOf(-1f, 1f)) {
            for (sy in floatArrayOf(-1f, 1f)) {
                for (sz in floatArrayOf(-1f, 1f)) {
                    addCornerTri(
                        floatArrayOf(sx * h, sy * i, sz * i),
                        floatArrayOf(sx * i, sy * h, sz * i),
                        floatArrayOf(sx * i, sy * i, sz * h),
                        sx,
                        sy,
                        sz,
                    )
                }
            }
        }

        return Mesh(v.toFloatArray())
    }

    fun createGroundQuad(): Mesh {
        val v = ArrayList<Float>(6 * 8)
        val n = floatArrayOf(0f, 1f, 0f)
        val h = 0.5f
        addVert(v, floatArrayOf(-h, 0f, h), n, 0f, 1f)
        addVert(v, floatArrayOf(h, 0f, h), n, 1f, 1f)
        addVert(v, floatArrayOf(h, 0f, -h), n, 1f, 0f)
        addVert(v, floatArrayOf(-h, 0f, h), n, 0f, 1f)
        addVert(v, floatArrayOf(h, 0f, -h), n, 1f, 0f)
        addVert(v, floatArrayOf(-h, 0f, -h), n, 0f, 0f)
        return Mesh(v.toFloatArray())
    }

    /**
     * Inverted sky dome sphere (inward-facing winding) of radius 1.0 for the moonlit starry winter
     * Chicago night sky & horizon snow glow.
     */
    fun createSkyDome(rings: Int = 18, sectors: Int = 36): Mesh {
        val v = ArrayList<Float>(rings * sectors * 6 * 8)
        for (i in 0 until rings) {
            val phi0 = (i.toFloat() / rings) * PI.toFloat()
            val phi1 = ((i + 1).toFloat() / rings) * PI.toFloat()
            for (j in 0 until sectors) {
                val theta0 = (j.toFloat() / sectors) * (2f * PI.toFloat())
                val theta1 = ((j + 1).toFloat() / sectors) * (2f * PI.toFloat())

                val p00 = spherePoint(phi0, theta0, 1f)
                val p10 = spherePoint(phi1, theta0, 1f)
                val p11 = spherePoint(phi1, theta1, 1f)
                val p01 = spherePoint(phi0, theta1, 1f)

                val n00 = floatArrayOf(-p00[0], -p00[1], -p00[2])
                val n10 = floatArrayOf(-p10[0], -p10[1], -p10[2])
                val n11 = floatArrayOf(-p11[0], -p11[1], -p11[2])
                val n01 = floatArrayOf(-p01[0], -p01[1], -p01[2])

                // Inward winding so we view from inside the dome with backface culling enabled
                addVert(v, p00, n00, j.toFloat() / sectors, i.toFloat() / rings)
                addVert(v, p11, n11, (j + 1).toFloat() / sectors, (i + 1).toFloat() / rings)
                addVert(v, p10, n10, j.toFloat() / sectors, (i + 1).toFloat() / rings)

                addVert(v, p00, n00, j.toFloat() / sectors, i.toFloat() / rings)
                addVert(v, p01, n01, (j + 1).toFloat() / sectors, i.toFloat() / rings)
                addVert(v, p11, n11, (j + 1).toFloat() / sectors, (i + 1).toFloat() / rings)
            }
        }
        return Mesh(v.toFloatArray())
    }

    /**
     * Draped pleated velvet curtain panel (x in -0.5..0.5, y in -0.5..0.5) with soft sinusoidal
     * folds and subtle cinched waist for framing mansion windows.
     */
    fun createPleatedCurtain(cols: Int = 14, rows: Int = 8): Mesh {
        val v = ArrayList<Float>(cols * rows * 12 * 8)
        fun eval(u: Float, vv: Float): FloatArray {
            val pinch = 1f - exp(-((vv - 0.56f) * 3.8f).let { it * it }) * 0.28f
            val x = (u - 0.5f) * pinch
            val y = 0.5f - vv
            val wave = sin(u * PI.toFloat() * 5f) * 0.14f * (0.55f + vv * 0.45f)
            return floatArrayOf(x, y, wave)
        }
        val pts = Array(rows + 1) { r ->
            val vv = r.toFloat() / rows
            Array(cols + 1) { c ->
                val u = c.toFloat() / cols
                eval(u, vv)
            }
        }
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val p00 = pts[r][c]
                val p10 = pts[r + 1][c]
                val p11 = pts[r + 1][c + 1]
                val p01 = pts[r][c + 1]

                val e1 = floatArrayOf(p10[0] - p00[0], p10[1] - p00[1], p10[2] - p00[2])
                val e2 = floatArrayOf(p01[0] - p00[0], p01[1] - p00[1], p01[2] - p00[2])
                val nF = normalize(
                    floatArrayOf(
                        e1[1] * e2[2] - e1[2] * e2[1],
                        e1[2] * e2[0] - e1[0] * e2[2],
                        e1[0] * e2[1] - e1[1] * e2[0],
                    ),
                )
                val nB = floatArrayOf(-nF[0], -nF[1], -nF[2])
                val u0 = c.toFloat() / cols
                val u1 = (c + 1).toFloat() / cols
                val v0 = r.toFloat() / rows
                val v1 = (r + 1).toFloat() / rows

                // Front side
                addVert(v, p00, nF, u0, v0)
                addVert(v, p10, nF, u0, v1)
                addVert(v, p11, nF, u1, v1)
                addVert(v, p00, nF, u0, v0)
                addVert(v, p11, nF, u1, v1)
                addVert(v, p01, nF, u1, v0)
                // Back side (visible from any camera orbit)
                addVert(v, p00, nB, u0, v0)
                addVert(v, p11, nB, u1, v1)
                addVert(v, p10, nB, u0, v1)
                addVert(v, p00, nB, u0, v0)
                addVert(v, p01, nB, u1, v0)
                addVert(v, p11, nB, u1, v1)
            }
        }
        return Mesh(v.toFloatArray())
    }

    /**
     * Softly tufted upholstered cushion / armchair pillow (radius ~0.5 in X/Z, ~0.5 in Y)
     * with plump rounded sides and subtle central button dimple.
     */
    fun createCushion(rings: Int = 12, sectors: Int = 22): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val phi = v * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)
            val dirX = sin(theta)
            val dirZ = cos(theta)
            // Squircle cross-section for realistic sofa/chair cushions
            val sq = 1f / sqrt(1f - 0.36f * dirX * dirX * dirZ * dirZ).coerceAtLeast(0.55f)
            val rx = 0.48f * sinP * dirX * sq * 0.92f
            val rz = 0.48f * sinP * dirZ * sq * 0.92f
            val dimple = 1f - exp(-((rx * rx + rz * rz) * 18f)) * 0.14f
            val ry = 0.48f * cosP * dimple
            return floatArrayOf(rx, ry, rz)
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Organic drooping scalloped pine bough tier (y in 0..1) so Christmas trees and snowy yard
     * evergreens have lush ruffled branches instead of rigid traffic cones!
     */
    fun createOrganicPineTier(rings: Int = 8, sectors: Int = 24): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val y = 1f - v // 1 = apex, 0 = lower ruffled skirt
            val lobe = 1f + sin(theta * 8f) * 0.12f * v + cos(theta * 16f) * 0.04f * v
            val droop = -sin(v * PI.toFloat() * 0.85f) * 0.06f * (0.5f + 0.5f * sin(theta * 8f))
            val r = (0.04f + v * 0.48f) * lobe
            return floatArrayOf(
                r * sin(theta),
                (y + droop).coerceAtLeast(0f),
                r * cos(theta),
            )
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    fun createCylinder(segments: Int = 28): Mesh {
        val v = ArrayList<Float>(segments * 12 * 8)
        val halfH = 0.5f
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val x0 = cos(a0) * r
            val z0 = sin(a0) * r
            val x1 = cos(a1) * r
            val z1 = sin(a1) * r

            val n0 = floatArrayOf(cos(a0), 0f, sin(a0))
            val n1 = floatArrayOf(cos(a1), 0f, sin(a1))
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            addVert(v, floatArrayOf(x0, -halfH, z0), n0, u0, 1f)
            addVert(v, floatArrayOf(x1, -halfH, z1), n1, u1, 1f)
            addVert(v, floatArrayOf(x1, halfH, z1), n1, u1, 0f)
            addVert(v, floatArrayOf(x0, -halfH, z0), n0, u0, 1f)
            addVert(v, floatArrayOf(x1, halfH, z1), n1, u1, 0f)
            addVert(v, floatArrayOf(x0, halfH, z0), n0, u0, 0f)

            val nUp = floatArrayOf(0f, 1f, 0f)
            addVert(v, floatArrayOf(0f, halfH, 0f), nUp, 0.5f, 0.5f)
            addVert(v, floatArrayOf(x1, halfH, z1), nUp, 0.5f + x1, 0.5f + z1)
            addVert(v, floatArrayOf(x0, halfH, z0), nUp, 0.5f + x0, 0.5f + z0)
        }
        return Mesh(v.toFloatArray())
    }

    fun createCone(segments: Int = 26): Mesh {
        val v = ArrayList<Float>(segments * 6 * 8)
        val r = 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val am = (a0 + a1) * 0.5f
            val x0 = cos(a0) * r
            val z0 = sin(a0) * r
            val x1 = cos(a1) * r
            val z1 = sin(a1) * r

            val n0 = normalize(floatArrayOf(cos(a0), 0.5f, sin(a0)))
            val n1 = normalize(floatArrayOf(cos(a1), 0.5f, sin(a1)))
            val nApex = normalize(floatArrayOf(cos(am), 0.5f, sin(am)))

            addVert(v, floatArrayOf(x0, 0f, z0), n0, i.toFloat() / segments, 1f)
            addVert(v, floatArrayOf(x1, 0f, z1), n1, (i + 1).toFloat() / segments, 1f)
            addVert(v, floatArrayOf(0f, 1f, 0f), nApex, 0.5f, 0f)

            val nDown = floatArrayOf(0f, -1f, 0f)
            addVert(v, floatArrayOf(0f, 0f, 0f), nDown, 0.5f, 0.5f)
            addVert(v, floatArrayOf(x0, 0f, z0), nDown, 0.5f + x0, 0.5f + z0)
            addVert(v, floatArrayOf(x1, 0f, z1), nDown, 0.5f + x1, 0.5f + z1)
        }
        return Mesh(v.toFloatArray())
    }

    fun createSphere(rings: Int = 18, sectors: Int = 28): Mesh {
        val v = ArrayList<Float>(rings * sectors * 6 * 8)
        val r = 0.5f
        for (i in 0 until rings) {
            val phi0 = (i.toFloat() / rings) * PI.toFloat()
            val phi1 = ((i + 1).toFloat() / rings) * PI.toFloat()
            for (j in 0 until sectors) {
                val theta0 = (j.toFloat() / sectors) * (2f * PI.toFloat())
                val theta1 = ((j + 1).toFloat() / sectors) * (2f * PI.toFloat())

                val p00 = spherePoint(phi0, theta0, r)
                val p10 = spherePoint(phi1, theta0, r)
                val p11 = spherePoint(phi1, theta1, r)
                val p01 = spherePoint(phi0, theta1, r)

                addVert(v, p00, normalize(p00), j.toFloat() / sectors, i.toFloat() / rings)
                addVert(v, p10, normalize(p10), j.toFloat() / sectors, (i + 1).toFloat() / rings)
                addVert(v, p11, normalize(p11), (j + 1).toFloat() / sectors, (i + 1).toFloat() / rings)

                addVert(v, p00, normalize(p00), j.toFloat() / sectors, i.toFloat() / rings)
                addVert(v, p11, normalize(p11), (j + 1).toFloat() / sectors, (i + 1).toFloat() / rings)
                addVert(v, p01, normalize(p01), (j + 1).toFloat() / sectors, i.toFloat() / rings)
            }
        }
        return Mesh(v.toFloatArray())
    }

    fun createBeamCone(segments: Int = 26): Mesh {
        val v = ArrayList<Float>(segments * 3 * 8)
        val r = 0.55f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val y0 = cos(a0) * r * 0.45f
            val z0 = sin(a0) * r
            val y1 = cos(a1) * r * 0.45f
            val z1 = sin(a1) * r
            val n = floatArrayOf(0f, 1f, 0f)
            addVert(v, floatArrayOf(0f, 0f, 0f), n, 0f, 0.5f)
            addVert(v, floatArrayOf(1f, y0, z0), n, 1f, 0f)
            addVert(v, floatArrayOf(1f, y1, z1), n, 1f, 1f)
        }
        return Mesh(v.toFloatArray())
    }

    fun createCapsule(capRings: Int = 8, sectors: Int = 26): Mesh {
        val totalRings = capRings * 2 + 2
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val s = sin(theta)
            val c = cos(theta)
            val r = 0.5f
            val bodyHalf = 0.28f
            val capH = 0.22f
            return when {
                v < 0.35f -> {
                    val t = v / 0.35f
                    val phi = t * (PI.toFloat() * 0.5f)
                    val rad = sin(phi) * r
                    val y = bodyHalf + cos(phi) * capH
                    floatArrayOf(rad * s, y, rad * c)
                }
                v <= 0.65f -> {
                    val t = (v - 0.35f) / 0.30f
                    val y = bodyHalf - t * (bodyHalf * 2f)
                    floatArrayOf(r * s, y, r * c)
                }
                else -> {
                    val t = (v - 0.65f) / 0.35f
                    val phi = t * (PI.toFloat() * 0.5f)
                    val rad = cos(phi) * r
                    val y = -bodyHalf - sin(phi) * capH
                    floatArrayOf(rad * s, y, rad * c)
                }
            }
        }
        return buildParametricSurface(totalRings, sectors, ::eval)
    }

    /**
     * High-detail anatomically sculpted stylized human head (y in -0.5..+0.5, facing +Z):
     * sculpted brow ridge, subtly recessed eye sockets, defined nose bridge, rounded cheekbones,
     * gentle lip contour, tapered jawline, and rounded occiput.
     */
    fun createSculptedHead(rings: Int = 24, sectors: Int = 34): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val phi = v * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)
            val dirX = sin(theta)
            val dirZ = cos(theta)
            val frontMask = maxOf(0f, dirZ)

            val jawFactor = if (cosP < 0f) 1f + cosP * 0.32f else 1f - cosP * 0.05f
            val rx = 0.46f * jawFactor
            val rz = 0.48f * (if (cosP < 0f) 1f + cosP * 0.16f else 1f)
            var x = rx * sinP * dirX
            var y = 0.52f * cosP
            var z = rz * sinP * dirZ

            // Sculpted brow ridge above eye line
            val browBand = exp(-((cosP - 0.25f) * 8.5f).let { it * it })
            z += browBand * frontMask * frontMask * 0.032f

            // Subtly recessed eye sockets flanking the nose bridge
            val eyeSocketY = exp(-((cosP - 0.08f) * 10.5f).let { it * it })
            val leftEyeX = exp(-((dirX + 0.38f) * 4.8f).let { it * it })
            val rightEyeX = exp(-((dirX - 0.38f) * 4.8f).let { it * it })
            z -= eyeSocketY * (leftEyeX + rightEyeX) * frontMask * 0.038f

            // Subtle central nose bridge ridge
            val noseBridgeY = exp(-((cosP + 0.03f) * 7.5f).let { it * it })
            val centerX = exp(-((dirX) * 6.2f).let { it * it })
            z += noseBridgeY * centerX * frontMask * 0.042f

            // Fuller sculpted cheeks
            val cheekBand = exp(-((cosP + 0.14f) * 6.2f).let { it * it })
            val sideCheek = frontMask * (1f - abs(dirX) * 0.32f)
            z += cheekBand * sideCheek * 0.038f
            x += cheekBand * frontMask * dirX * 0.028f

            // Subtle lip/muzzle contour & projecting chin
            val lipBand = exp(-((cosP + 0.42f) * 9.0f).let { it * it })
            z += lipBand * exp(-((dirX) * 3.8f).let { it * it }) * frontMask * 0.022f

            val chinBand = exp(-((cosP + 0.78f) * 5.2f).let { it * it })
            z += chinBand * frontMask * frontMask * 0.062f
            y -= chinBand * frontMask * 0.022f

            // Fuller back of cranium
            val backMask = maxOf(0f, -dirZ)
            val occiput = exp(-((cosP - 0.14f) * 4.5f).let { it * it })
            z -= occiput * backMask * 0.040f

            return floatArrayOf(x, y, z)
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Sculpted stylized human hand (palm + tapered curled fingers + side thumb)
     * replacing primitive sphere balls at the wrists.
     */
    fun createSculptedHand(rings: Int = 12, sectors: Int = 20): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val phi = v * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)
            val dirX = sin(theta)
            val dirZ = cos(theta)
            // Elongated palm/finger mitten profile along -Y with subtle thumb bump on +X/+Z
            val fingerTaper = if (cosP < 0f) 1f + cosP * 0.32f else 1f
            var x = 0.42f * fingerTaper * sinP * dirX
            val y = 0.56f * cosP
            var z = 0.28f * sinP * dirZ
            // Subtle knuckle curl toward +Z on lower half
            if (cosP < -0.1f) {
                z += (-cosP - 0.1f) * 0.18f
            }
            // Sculpted projecting thumb on side
            val thumbMask = exp(-((cosP - 0.05f) * 5.2f).let { it * it }) *
                exp(-((dirX - 0.85f) * 2.8f).let { it * it })
            x += thumbMask * 0.24f
            z += thumbMask * 0.14f
            return floatArrayOf(x, y, z)
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    fun createSculptedTorso(stacks: Int = 18, slices: Int = 28): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val dirX = sin(theta)
            val dirZ = cos(theta)
            val y = 1f - v
            val frontMask = maxOf(0f, dirZ)

            val widthX = when {
                y > 0.84f -> {
                    val t = (y - 0.84f) / 0.16f
                    0.50f * cos(t * PI.toFloat() * 0.44f)
                }
                y < 0.12f -> {
                    val t = (0.12f - y) / 0.12f
                    0.41f * cos(t * PI.toFloat() * 0.38f)
                }
                else -> {
                    val t = (y - 0.12f) / 0.72f
                    0.41f + 0.11f * sin(t * PI.toFloat() * 0.75f)
                }
            }
            val depthZ = widthX * 0.68f
            val chestCurve = sin(y * PI.toFloat()) * frontMask * 0.050f
            val bellyCurve = exp(-((y - 0.30f) * 4.0f).let { it * it }) * frontMask * 0.035f
            return floatArrayOf(
                widthX * dirX,
                y,
                (depthZ + chestCurve + bellyCurve) * dirZ,
            )
        }
        return buildParametricSurface(stacks, slices, ::eval)
    }

    fun createCoatSkirt(stacks: Int = 14, slices: Int = 32): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val dirX = sin(theta)
            val dirZ = cos(theta)
            val y = 1f - v
            val flare = 1f - y
            val pleat = 1f + cos(theta * 7f) * 0.048f * flare
            val rx = (0.44f + flare * 0.18f) * pleat
            val rz = (0.33f + flare * 0.16f) * pleat
            return floatArrayOf(rx * dirX, y, rz * dirZ)
        }
        return buildParametricSurface(stacks, slices, ::eval)
    }

    fun createTorus(
        majorRadius: Float = 0.38f,
        minorRadius: Float = 0.12f,
        majorSegs: Int = 28,
        minorSegs: Int = 16,
    ): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val phi = v * 2f * PI.toFloat()
            val r = majorRadius + minorRadius * cos(phi)
            return floatArrayOf(
                r * sin(theta),
                -minorRadius * sin(phi),
                r * cos(theta),
            )
        }
        return buildParametricSurface(minorSegs, majorSegs, ::eval)
    }

    fun createSculptedShoe(stacks: Int = 12, slices: Int = 24): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val phi = v * PI.toFloat()
            val sinP = sin(phi)
            val cosP = cos(phi)
            val dirX = sin(theta)
            val dirZ = cos(theta)

            val zScale = if (dirZ > 0f) 0.62f else 0.38f
            val xScale = 0.34f * (1f - maxOf(0f, dirZ) * 0.12f)
            val rawY = cosP * 0.45f
            val y = if (rawY < 0f) rawY * 0.18f else {
                val instepSlope = 1f - maxOf(0f, dirZ) * 0.42f
                rawY * instepSlope
            }
            return floatArrayOf(xScale * sinP * dirX, y + 0.08f, zScale * sinP * dirZ)
        }
        return buildParametricSurface(stacks, slices, ::eval)
    }

    fun createHairCap(rings: Int = 14, sectors: Int = 30): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val dirX = sin(theta)
            val dirZ = cos(theta)
            val frontMask = maxOf(0f, dirZ)
            val maxPhi = PI.toFloat() * (0.65f - frontMask * 0.17f + sin(theta * 3f) * 0.03f)
            val phi = v * maxPhi
            val sinP = sin(phi)
            val cosP = cos(phi)
            val puff = 1f + sin(v * PI.toFloat()) * 0.07f
            return floatArrayOf(
                0.50f * puff * sinP * dirX,
                0.53f * puff * cosP,
                0.52f * puff * sinP * dirZ,
            )
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Sculpted 90s layered golden-blonde hair mesh for Kevin with feathered locks & soft side-part
     * contour integrated into a single cohesive high-poly mesh.
     */
    fun createKevinHairMesh(rings: Int = 16, sectors: Int = 34): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val dirX = sin(theta)
            val dirZ = cos(theta)
            val frontMask = maxOf(0f, dirZ)
            // Parted bangs sweep lower on forehead left/right, neatly tapered at nape
            val partNotch = exp(-((dirX + 0.22f) * 5.0f).let { it * it }) * frontMask * 0.11f
            val strandWave = sin(theta * 9f + v * 2.2f) * 0.024f * v
            val maxPhi = PI.toFloat() * (0.68f - frontMask * 0.13f - partNotch + strandWave)
            val phi = v * maxPhi
            val sinP = sin(phi)
            val cosP = cos(phi)
            val lockRidge = 1f + sin(theta * 11f - v * 1.4f) * 0.032f * sin(v * PI.toFloat())
            val volume = (1.03f + sin(v * PI.toFloat()) * 0.09f) * lockRidge
            return floatArrayOf(
                0.51f * volume * sinP * dirX,
                0.55f * volume * cosP + frontMask * 0.025f * sin(v * PI.toFloat()),
                0.53f * volume * sinP * dirZ,
            )
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Continuous sculpted organic wild curly hair mop for Marv using multi-frequency
     * 3D curl ridges (replacing floating primitive spheres!).
     */
    fun createMarvHairMesh(rings: Int = 18, sectors: Int = 34): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val dirX = sin(theta)
            val dirZ = cos(theta)
            val frontMask = maxOf(0f, dirZ)
            val maxPhi = PI.toFloat() * (0.72f - frontMask * 0.20f)
            val phi = v * maxPhi
            val sinP = sin(phi)
            val cosP = cos(phi)
            // Multi-layered lush curly hair silhouette
            val curlA = sin(theta * 7f + phi * 6f) * 0.075f
            val curlB = cos(theta * 11f - phi * 8f) * 0.048f
            val topLift = exp(-((phi) * 1.6f).let { it * it }) * 0.14f
            val puff = 1.10f + sin(v * PI.toFloat()) * 0.13f + curlA + curlB
            return floatArrayOf(
                0.52f * puff * sinP * dirX,
                0.56f * (puff + topLift) * cosP,
                0.53f * puff * sinP * dirZ,
            )
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Anatomically tapered sculpted human limb segment (y in -0.5..+0.5):
     * fuller upper muscle belly (thigh/calf/bicep/forearm) tapering gracefully toward the lower
     * joint with subtle elliptical cross-section and rounded end caps so limbs look organically
     * sculpted rather than cylindrical pipes.
     */
    fun createSculptedLimb(rings: Int = 14, sectors: Int = 24): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val s = sin(theta)
            val c = cos(theta)
            val y = 0.5f - v // +0.5 at proximal joint -> -0.5 at distal joint
            val capEnv = sin(v * PI.toFloat()).coerceAtLeast(0.02f)
            val endCap = if (v < 0.14f) {
                sin((v / 0.14f) * PI.toFloat() * 0.5f)
            } else if (v > 0.86f) {
                sin(((1f - v) / 0.14f) * PI.toFloat() * 0.5f)
            } else {
                1f
            }
            // Taper smoothly from proximal (top) to distal (bottom) + anatomical muscle bulge at upper 35%
            val taper = 0.54f - v * 0.17f
            val muscleBelly = exp(-((v - 0.34f) * 3.8f).let { it * it }) * 0.085f
            val r = (taper + muscleBelly) * endCap * (0.94f + 0.06f * capEnv)
            // Subtle calf/quad depth along Z for realistic silhouette from every camera angle
            val zBias = if (c < 0f) 1.08f else 0.96f
            return floatArrayOf(r * s * 0.94f, y, r * c * zBias)
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Sculpted upturned wool overcoat collar wrapping the back and sides of the neck with an
     * open V-notch in front (+Z) so Harry & Marv have crisp tailored winter silhouettes.
     */
    fun createOvercoatCollar(rings: Int = 10, sectors: Int = 28): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            // Wrap from -145 deg to +145 deg around the back (-Z) leaving front chest open
            val theta = PI.toFloat() + (u - 0.5f) * (2.0f * PI.toFloat() * 0.82f)
            val dirX = sin(theta)
            val dirZ = cos(theta)
            val edgeFade = sin(u * PI.toFloat()).coerceAtLeast(0.08f)
            val flare = 0.36f + v * 0.16f * (0.65f + 0.35f * edgeFade)
            val thickness = 0.05f * sin(v * PI.toFloat())
            val y = -0.35f + v * 0.78f * (0.52f + 0.48f * edgeFade)
            return floatArrayOf(
                (flare + thickness) * dirX,
                y,
                (flare * 0.88f + thickness) * dirZ,
            )
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Classical Georgian lathe-turned architectural spindle/baluster/table leg/urn profile
     * (y in -0.5..+0.5) with carved collar rings, tapered waist, and rounded pear-shaped belly.
     */
    fun createVaseSpindle(rings: Int = 16, sectors: Int = 20): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val y = 0.5f - v
            val baseCollar = exp(-((v - 0.90f) * 14f).let { it * it }) * 0.16f
            val topCollar = exp(-((v - 0.10f) * 14f).let { it * it }) * 0.15f
            val pearBelly = exp(-((v - 0.62f) * 4.5f).let { it * it }) * 0.24f
            val midRing = exp(-((v - 0.34f) * 16f).let { it * it }) * 0.10f
            val endCap = if (v < 0.04f) v / 0.04f else if (v > 0.96f) (1f - v) / 0.04f else 1f
            val r = (0.24f + baseCollar + topCollar + pearBelly + midRing) * endCap.coerceAtLeast(0.05f)
            return floatArrayOf(r * sin(theta), y, r * cos(theta))
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    /**
     * Organic lumpy evergreen holiday wreath torus lying in the X-Y plane (facing +Z) with
     * sculpted pine-needle bough clusters for doors, mantels, and hallway walls.
     */
    fun createWreathTorus(majorSegs: Int = 28, minorSegs: Int = 14): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val phi = v * 2f * PI.toFloat()
            val needles = 1f + sin(theta * 12f + phi * 3f) * 0.18f + cos(theta * 7f - phi * 2f) * 0.10f
            val majorR = 0.36f
            val minorR = 0.13f * needles
            val r = majorR + minorR * cos(phi)
            return floatArrayOf(
                r * cos(theta),
                r * sin(theta),
                minorR * sin(phi) * 0.85f,
            )
        }
        return buildParametricSurface(minorSegs, majorSegs, ::eval)
    }

    /**
     * Irregular, multi-lobed drooping coniferous evergreen bough extending along +Z (0..1)
     * with jagged lateral needle fans, natural gravity droop, and organic thickness so trees
     * are composed of layered, irregular branches instead of smooth toy cones.
     */
    fun createPineBoughCluster(rings: Int = 10, sectors: Int = 18): Mesh {
        fun eval(u: Float, v: Float): FloatArray {
            val theta = u * 2f * PI.toFloat()
            val c = cos(theta)
            val s = sin(theta)
            // Length along +Z from trunk attachment (v=0) to drooping tip (v=1)
            val z = v
            // Organic multi-tuft needle envelope: swells in irregular sub-fronds along the branch
            val frondLobe = 1f + 0.34f * sin(v * PI.toFloat() * 3.6f) + 0.16f * cos(v * PI.toFloat() * 7.2f + c * 2.1f)
            val taper = sin(v * PI.toFloat() * 0.92f + 0.12f).coerceAtLeast(0.06f) * (1.05f - 0.52f * v * v)
            val tipPinch = if (v < 0.08f) (v / 0.08f).coerceAtLeast(0.18f) else if (v > 0.92f) ((1f - v) / 0.08f).coerceAtLeast(0.05f) else 1f
            val needleJagged = 1f + 0.22f * sin(theta * 5f + v * 9f) + 0.12f * cos(theta * 3f - v * 6f)

            val halfWidth = 0.42f * taper * frondLobe * tipPinch * needleJagged
            val halfThick = 0.135f * taper * (0.82f + 0.28f * frondLobe) * tipPinch
            // Gravity droop along length + slight upward needle curl at outer rim
            val droopY = -0.26f * v * v + 0.04f * sin(v * PI.toFloat() * 2.5f)
            val rimCurl = abs(s) * 0.045f * v

            val x = s * halfWidth
            val y = droopY + c * halfThick + rimCurl
            return floatArrayOf(x, y, z)
        }
        return buildParametricSurface(rings, sectors, ::eval)
    }

    private fun buildParametricSurface(
        rings: Int,
        sectors: Int,
        eval: (Float, Float) -> FloatArray,
    ): Mesh {
        val v = ArrayList<Float>(rings * sectors * 6 * 8)
        val eps = 0.004f

        fun normalAt(u: Float, vv: Float): FloatArray {
            val p = eval(u, vv)
            val pu = eval((u + eps) % 1f, vv)
            val pv = eval(u, (vv + eps).coerceAtMost(0.9995f))
            val pvBack = eval(u, (vv - eps).coerceAtLeast(0.0005f))
            val du = floatArrayOf(pu[0] - p[0], pu[1] - p[1], pu[2] - p[2])
            val dv = floatArrayOf(pv[0] - pvBack[0], pv[1] - pvBack[1], pv[2] - pvBack[2])
            val nx = dv[1] * du[2] - dv[2] * du[1]
            val ny = dv[2] * du[0] - dv[0] * du[2]
            val nz = dv[0] * du[1] - dv[1] * du[0]
            val lenSq = nx * nx + ny * ny + nz * nz
            if (lenSq < 1e-10f) {
                return normalize(p)
            }
            return normalize(floatArrayOf(nx, ny, nz))
        }

        val pts = Array(rings + 1) { i ->
            val vv = i.toFloat() / rings
            Array(sectors + 1) { j ->
                val u = j.toFloat() / sectors
                eval(u, vv)
            }
        }
        val norms = Array(rings + 1) { i ->
            val vv = (i.toFloat() / rings).coerceIn(0.001f, 0.999f)
            Array(sectors + 1) { j ->
                val u = j.toFloat() / sectors
                normalAt(u, vv)
            }
        }

        for (i in 0 until rings) {
            val v0 = i.toFloat() / rings
            val v1 = (i + 1).toFloat() / rings
            for (j in 0 until sectors) {
                val u0 = j.toFloat() / sectors
                val u1 = (j + 1).toFloat() / sectors

                val p00 = pts[i][j]
                val p10 = pts[i + 1][j]
                val p11 = pts[i + 1][j + 1]
                val p01 = pts[i][j + 1]

                val n00 = norms[i][j]
                val n10 = norms[i + 1][j]
                val n11 = norms[i + 1][j + 1]
                val n01 = norms[i][j + 1]

                addVert(v, p00, n00, u0, v0)
                addVert(v, p10, n10, u0, v1)
                addVert(v, p11, n11, u1, v1)

                addVert(v, p00, n00, u0, v0)
                addVert(v, p11, n11, u1, v1)
                addVert(v, p01, n01, u1, v0)
            }
        }
        return Mesh(v.toFloatArray())
    }

    private fun spherePoint(phi: Float, theta: Float, r: Float): FloatArray {
        val sinPhi = sin(phi)
        return floatArrayOf(
            r * sinPhi * cos(theta),
            r * cos(phi),
            r * sinPhi * sin(theta),
        )
    }

    private fun normalize(p: FloatArray): FloatArray {
        val len = sqrt((p[0] * p[0] + p[1] * p[1] + p[2] * p[2]).toDouble()).toFloat().coerceAtLeast(0.0001f)
        return floatArrayOf(p[0] / len, p[1] / len, p[2] / len)
    }

    private fun addVert(list: ArrayList<Float>, p: FloatArray, n: FloatArray, u: Float, v: Float) {
        list.add(p[0])
        list.add(p[1])
        list.add(p[2])
        list.add(n[0])
        list.add(n[1])
        list.add(n[2])
        list.add(u)
        list.add(v)
    }
}
