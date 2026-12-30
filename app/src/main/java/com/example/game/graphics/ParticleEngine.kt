package com.example.game.graphics

import androidx.compose.ui.graphics.Color
import com.example.game.model.WorldPos
import com.example.ui.theme.EvergreenPine
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.TacticalCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class ParticleKind {
    SPARK,
    FIRE,
    SMOKE,
    PAINT_DROP,
    FEATHER,
    GLASS_SHARD,
    EMBER,
    STAR_BURST,
}

data class Particle(
    val x: Float,
    val y: Float,
    val floor: Int,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val rotation: Float,
    val vRot: Float,
    val color: Color,
    val kind: ParticleKind,
    val age: Float = 0f,
    val maxAge: Float = 1f,
    val drag: Float = 0.94f,
)

enum class DecalKind {
    PAINT_SPLATTER,
    SCORCH_MARK,
    GLASS_BITS,
    FEATHER_PILE,
}

data class FloorDecal(
    val x: Float,
    val y: Float,
    val floor: Int,
    val kind: DecalKind,
    val radius: Float,
    val seed: Int,
)

object ParticleFactory {

    fun spawnFireExplosion(pos: WorldPos, count: Int = 28): List<Particle> {
        val list = ArrayList<Particle>(count)
        repeat(count) { i ->
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 0.9f + Random.nextFloat() * 3.2f
            val isSmoke = i % 4 == 0
            list.add(
                Particle(
                    x = pos.x,
                    y = pos.y,
                    floor = pos.floor,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - (if (isSmoke) 0.8f else 0.3f),
                    size = if (isSmoke) 0.14f + Random.nextFloat() * 0.14f else 0.07f + Random.nextFloat() * 0.1f,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 260f,
                    color = when {
                        isSmoke -> Color(0xAA2B2D36)
                        i % 2 == 0 -> HolidayAmber
                        else -> McCallisterCrimson
                    },
                    kind = if (isSmoke) ParticleKind.SMOKE else if (i % 3 == 0) ParticleKind.SPARK else ParticleKind.FIRE,
                    maxAge = if (isSmoke) 1.35f else 0.55f + Random.nextFloat() * 0.45f,
                    drag = if (isSmoke) 0.96f else 0.90f,
                ),
            )
        }
        return list
    }

    fun spawnPaintSplash(pos: WorldPos, count: Int = 34): List<Particle> {
        val list = ArrayList<Particle>(count)
        repeat(count) { i ->
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 1.0f + Random.nextFloat() * 3.8f
            val color = when (i % 3) {
                0 -> McCallisterCrimson
                1 -> Color(0xFFFF6B6B)
                else -> HolidayAmber
            }
            list.add(
                Particle(
                    x = pos.x,
                    y = pos.y,
                    floor = pos.floor,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    size = 0.06f + Random.nextFloat() * 0.11f,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 200f,
                    color = color,
                    kind = ParticleKind.PAINT_DROP,
                    maxAge = 0.7f + Random.nextFloat() * 0.55f,
                    drag = 0.88f,
                ),
            )
        }
        return list
    }

    fun spawnFeatherBurst(pos: WorldPos, count: Int = 30): List<Particle> {
        val list = ArrayList<Particle>(count)
        repeat(count) { i ->
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 0.6f + Random.nextFloat() * 2.4f
            list.add(
                Particle(
                    x = pos.x,
                    y = pos.y,
                    floor = pos.floor,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 0.4f,
                    size = 0.09f + Random.nextFloat() * 0.09f,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 320f,
                    color = if (i % 4 == 0) Color(0xFFE6F4FF) else FrostWhite,
                    kind = ParticleKind.FEATHER,
                    maxAge = 1.5f + Random.nextFloat() * 1.1f,
                    drag = 0.93f,
                ),
            )
        }
        return list
    }

    fun spawnGlassShatter(pos: WorldPos, count: Int = 26): List<Particle> {
        val colors = listOf(EvergreenPine, McCallisterCrimson, HolidayAmber, TacticalCyan, FrostWhite)
        val list = ArrayList<Particle>(count)
        repeat(count) { i ->
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 0.8f + Random.nextFloat() * 3.0f
            list.add(
                Particle(
                    x = pos.x,
                    y = pos.y,
                    floor = pos.floor,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    size = 0.05f + Random.nextFloat() * 0.07f,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 420f,
                    color = colors[i % colors.size],
                    kind = ParticleKind.GLASS_SHARD,
                    maxAge = 0.85f + Random.nextFloat() * 0.45f,
                    drag = 0.89f,
                ),
            )
        }
        return list
    }

    fun spawnImpactStars(pos: WorldPos, accent: Color, count: Int = 22): List<Particle> {
        val list = ArrayList<Particle>(count)
        repeat(count) { i ->
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 0.9f + Random.nextFloat() * 2.8f
            list.add(
                Particle(
                    x = pos.x,
                    y = pos.y,
                    floor = pos.floor,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    size = 0.07f + Random.nextFloat() * 0.08f,
                    rotation = Random.nextFloat() * 360f,
                    vRot = (Random.nextFloat() - 0.5f) * 300f,
                    color = if (i % 2 == 0) accent else HolidayAmber,
                    kind = ParticleKind.STAR_BURST,
                    maxAge = 0.65f + Random.nextFloat() * 0.4f,
                    drag = 0.90f,
                ),
            )
        }
        return list
    }

    fun tickParticles(particles: List<Particle>, dt: Float): List<Particle> {
        if (particles.isEmpty()) return emptyList()
        val result = ArrayList<Particle>(particles.size)
        for (p in particles) {
            val nextAge = p.age + dt
            if (nextAge >= p.maxAge) continue
            val flutter = if (p.kind == ParticleKind.FEATHER) sin((nextAge * 9f + p.rotation).toDouble()).toFloat() * 0.6f else 0f
            val rise = if (p.kind == ParticleKind.SMOKE || p.kind == ParticleKind.EMBER) -0.45f * dt else 0f
            val damp = if (dt > 0f) Math.pow(p.drag.toDouble(), (dt * 60f).toDouble()).toFloat() else 1f
            result.add(
                p.copy(
                    x = p.x + (p.vx + flutter) * dt,
                    y = p.y + p.vy * dt + rise,
                    vx = p.vx * damp,
                    vy = p.vy * damp,
                    rotation = p.rotation + p.vRot * dt,
                    age = nextAge,
                ),
            )
        }
        return result
    }
}
