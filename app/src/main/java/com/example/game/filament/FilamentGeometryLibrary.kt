package com.example.game.filament

import com.example.game.gl.Mesh
import com.example.game.gl.MeshLibrary
import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.IndexBuffer
import com.google.android.filament.VertexBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Native Google Filament GPU geometry handle holding VertexBuffer (POSITION, TANGENTS, UV0),
 * IndexBuffer, and exact axis-aligned bounding Box for frustum culling.
 */
data class FilamentGeometry(
    val vertexBuffer: VertexBuffer,
    val indexBuffer: IndexBuffer,
    val indexCount: Int,
    val boundingBox: Box,
)

/**
 * Uploads the active procedural 3D prop/FX meshes from [MeshLibrary] once into native
 * Google Filament VertexBuffer / IndexBuffer resources with packed orthonormal TBN quaternions
 * so Filament's physically-based Cook-Torrance BRDF and tangent-space normal maps shade cleanly.
 * Unused legacy primitive character meshes have been removed to conserve mobile GPU VRAM.
 */
class FilamentGeometryLibrary(private val engine: Engine) {

    val cube: FilamentGeometry = upload(MeshLibrary.createUnitCube())
    val beveledCube: FilamentGeometry = upload(MeshLibrary.createBeveledCube(0.06f))
    val quad: FilamentGeometry = upload(MeshLibrary.createGroundQuad())
    val cylinder: FilamentGeometry = upload(MeshLibrary.createCylinder(28))
    val cone: FilamentGeometry = upload(MeshLibrary.createCone(26))
    val sphere: FilamentGeometry = upload(MeshLibrary.createSphere(18, 28))
    val beamCone: FilamentGeometry = upload(MeshLibrary.createBeamCone(26))
    val torus: FilamentGeometry = upload(MeshLibrary.createTorus(0.38f, 0.12f, 28, 16))
    val vaseSpindle: FilamentGeometry = upload(MeshLibrary.createVaseSpindle(16, 20))
    val wreathTorus: FilamentGeometry = upload(MeshLibrary.createWreathTorus(28, 14))
    val pleatedCurtain: FilamentGeometry = upload(MeshLibrary.createPleatedCurtain(14, 8))
    val cushion: FilamentGeometry = upload(MeshLibrary.createCushion(12, 22))
    val organicPineTier: FilamentGeometry = upload(MeshLibrary.createOrganicPineTier(8, 24))
    val pineBough: FilamentGeometry = upload(MeshLibrary.createPineBoughCluster(10, 18))

    private val allGeometries: List<FilamentGeometry> = listOf(
        cube, beveledCube, quad, cylinder, cone, sphere, beamCone, torus,
        vaseSpindle, wreathTorus, pleatedCurtain, cushion, organicPineTier, pineBough,
    )

    private fun upload(mesh: Mesh): FilamentGeometry {
        val verts = mesh.vertices
        val count = mesh.vertexCount

        // Interleaved buffer: POSITION (3f) + TANGENTS quaternion (4f) + UV0 (2f) = 9 floats = 36 bytes
        val strideBytes = 9 * 4
        val vbData = ByteBuffer.allocateDirect(count * strideBytes).order(ByteOrder.nativeOrder())
        val fb = vbData.asFloatBuffer()

        var minX = Float.POSITIVE_INFINITY
        var minY = Float.POSITIVE_INFINITY
        var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY
        var maxY = Float.NEGATIVE_INFINITY
        var maxZ = Float.NEGATIVE_INFINITY

        val quat = FloatArray(4)
        for (i in 0 until count) {
            val base = i * Mesh.FLOATS_PER_VERTEX
            val px = verts[base]
            val py = verts[base + 1]
            val pz = verts[base + 2]
            val nx = verts[base + 3]
            val ny = verts[base + 4]
            val nz = verts[base + 5]
            val u = verts[base + 6]
            val v = verts[base + 7]

            minX = min(minX, px); maxX = max(maxX, px)
            minY = min(minY, py); maxY = max(maxY, py)
            minZ = min(minZ, pz); maxZ = max(maxZ, pz)

            normalToTangentQuaternion(nx, ny, nz, quat)

            fb.put(px).put(py).put(pz)
            fb.put(quat[0]).put(quat[1]).put(quat[2]).put(quat[3])
            fb.put(u).put(v)
        }
        vbData.rewind()

        val vertexBuffer = VertexBuffer.Builder()
            .bufferCount(1)
            .vertexCount(count)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, strideBytes)
            .attribute(VertexBuffer.VertexAttribute.TANGENTS, 0, VertexBuffer.AttributeType.FLOAT4, 3 * 4, strideBytes)
            .attribute(VertexBuffer.VertexAttribute.UV0, 0, VertexBuffer.AttributeType.FLOAT2, 7 * 4, strideBytes)
            .build(engine)
        vertexBuffer.setBufferAt(engine, 0, vbData)

        val useShortIndices = count <= 65535
        val indexBuffer = IndexBuffer.Builder()
            .indexCount(count)
            .bufferType(if (useShortIndices) IndexBuffer.Builder.IndexType.USHORT else IndexBuffer.Builder.IndexType.UINT)
            .build(engine)

        if (useShortIndices) {
            val ibData = ByteBuffer.allocateDirect(count * 2).order(ByteOrder.nativeOrder())
            val sb = ibData.asShortBuffer()
            for (i in 0 until count) sb.put(i.toShort())
            ibData.rewind()
            indexBuffer.setBuffer(engine, ibData)
        } else {
            val ibData = ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder())
            val ib = ibData.asIntBuffer()
            for (i in 0 until count) ib.put(i)
            ibData.rewind()
            indexBuffer.setBuffer(engine, ibData)
        }

        val cx = (minX + maxX) * 0.5f
        val cy = (minY + maxY) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val hx = ((maxX - minX) * 0.5f).coerceAtLeast(0.01f)
        val hy = ((maxY - minY) * 0.5f).coerceAtLeast(0.01f)
        val hz = ((maxZ - minZ) * 0.5f).coerceAtLeast(0.01f)

        return FilamentGeometry(
            vertexBuffer = vertexBuffer,
            indexBuffer = indexBuffer,
            indexCount = count,
            boundingBox = Box(cx, cy, cz, hx, hy, hz),
        )
    }

    /**
     * Converts a surface normal N into a right-handed orthonormal TBN rotation matrix and packs it
     * as a unit quaternion (x, y, z, w) in Google Filament's TANGENTS convention.
     */
    private fun normalToTangentQuaternion(nxIn: Float, nyIn: Float, nzIn: Float, out: FloatArray) {
        val nLen = sqrt((nxIn * nxIn + nyIn * nyIn + nzIn * nzIn).toDouble()).toFloat().coerceAtLeast(1e-5f)
        val nx = nxIn / nLen
        val ny = nyIn / nLen
        val nz = nzIn / nLen

        // Choose a stable world reference axis aligned with architectural horizontal/vertical surfaces
        val rx: Float
        val ry: Float
        val rz: Float
        if (abs(ny) < 0.96f) {
            rx = 0f; ry = 1f; rz = 0f
        } else {
            rx = 0f; ry = 0f; rz = 1f
        }

        // Tangent T = normalize(cross(ref, N))
        var tx = ry * nz - rz * ny
        var ty = rz * nx - rx * nz
        var tz = rx * ny - ry * nx
        val tLen = sqrt((tx * tx + ty * ty + tz * tz).toDouble()).toFloat().coerceAtLeast(1e-5f)
        tx /= tLen; ty /= tLen; tz /= tLen

        // Bitangent B = cross(N, T) ensuring right-handed det([T B N]) = +1
        val bx = ny * tz - nz * ty
        val by = nz * tx - nx * tz
        val bz = nx * ty - ny * tx

        // Matrix columns are T (col 0), B (col 1), N (col 2)
        val m00 = tx; val m01 = bx; val m02 = nx
        val m10 = ty; val m11 = by; val m12 = ny
        val m20 = tz; val m21 = bz; val m22 = nz

        val trace = m00 + m11 + m22
        var qx: Float
        var qy: Float
        var qz: Float
        var qw: Float
        if (trace > 0f) {
            val s = sqrt((trace + 1f).toDouble()).toFloat() * 2f
            qw = 0.25f * s
            qx = (m21 - m12) / s
            qy = (m02 - m20) / s
            qz = (m10 - m01) / s
        } else if (m00 > m11 && m00 > m22) {
            val s = sqrt((1f + m00 - m11 - m22).toDouble()).toFloat() * 2f
            qw = (m21 - m12) / s
            qx = 0.25f * s
            qy = (m01 + m10) / s
            qz = (m02 + m20) / s
        } else if (m11 > m22) {
            val s = sqrt((1f + m11 - m00 - m22).toDouble()).toFloat() * 2f
            qw = (m02 - m20) / s
            qx = (m01 + m10) / s
            qy = 0.25f * s
            qz = (m12 + m21) / s
        } else {
            val s = sqrt((1f + m22 - m00 - m11).toDouble()).toFloat() * 2f
            qw = (m10 - m01) / s
            qx = (m02 + m20) / s
            qy = (m12 + m21) / s
            qz = 0.25f * s
        }

        val qLen = sqrt((qx * qx + qy * qy + qz * qz + qw * qw).toDouble()).toFloat().coerceAtLeast(1e-5f)
        val sign = if (qw < 0f) -1f else 1f
        out[0] = (qx / qLen) * sign
        out[1] = (qy / qLen) * sign
        out[2] = (qz / qLen) * sign
        out[3] = (qw / qLen) * sign
    }

    fun destroy() {
        for (geo in allGeometries) {
            engine.destroyVertexBuffer(geo.vertexBuffer)
            engine.destroyIndexBuffer(geo.indexBuffer)
        }
    }
}
