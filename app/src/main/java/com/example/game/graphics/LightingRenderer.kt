package com.example.game.graphics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.withSaveLayer
import com.example.game.model.BanditAlertState
import com.example.game.model.BanditState
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.LevelConfig
import com.example.game.model.TrapType
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.TacticalCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * GPU-accelerated dynamic lighting, 64-ray volumetric flashlight beams,
 * offscreen chiaroscuro shadow lightmap, real-time particle drawing, and 3-layer winter snowstorm.
 */
object LightingRenderer {

    private val layerPaint = Paint()

    /**
     * Renders the real-time shadow lightmap using an offscreen saveLayer + BlendMode.DstOut.
     * Room chandeliers, fireplace glow, Kevin's aura, and Harry & Marv's 64-ray flashlights
     * dynamically carve warm light out of the Christmas Eve darkness.
     */
    fun DrawScope.drawDynamicLightingPass(
        state: GameUiState,
        tileSize: Float,
        timeSec: Float,
    ) {
        val level = state.level
        val floor = state.viewedFloor
        val worldW = level.gridWidth * tileSize
        val worldH = level.gridHeight * tileSize
        val isBlackout = level.isNightBlackout && state.phase == GamePhase.PLAYING

        val darknessAlpha = when {
            isBlackout -> 0.80f
            state.phase == GamePhase.PREP -> 0.22f
            else -> 0.42f
        }

        // 1. Offscreen darkness mask with smooth DstOut light cutouts
        drawContext.canvas.withSaveLayer(
            bounds = Rect(0f, 0f, worldW, worldH),
            paint = layerPaint,
        ) {
            // Cool moonlit midnight shadow veil
            drawRect(
                color = Color(0xFF060C18).copy(alpha = darknessAlpha),
                size = Size(worldW, worldH),
            )

            // Warm interior chandelier light pools (dimmed during Blackout!)
            if (!isBlackout) {
                val roomLights = if (floor == 0) {
                    listOf(
                        Triple(3.5f, 3.2f, 2.8f), // Dining Chandelier
                        Triple(3.5f, 7.0f, 3.1f), // Living Room Warmth
                        Triple(7.5f, 5.5f, 3.2f), // Foyer Chandelier
                        Triple(10.5f, 4.5f, 2.8f), // Kitchen Pendant
                    )
                } else {
                    listOf(
                        Triple(3.5f, 3.0f, 2.7f), // Master Bedroom Lamp
                        Triple(3.5f, 7.0f, 2.6f), // Kevin's Room Lamp
                        Triple(7.5f, 4.8f, 3.0f), // Upper Landing Chandelier
                        Triple(10.5f, 7.0f, 2.5f), // Buzz's Room Lamp
                    )
                }
                for ((lx, ly, rad) in roomLights) {
                    carveLightPool(lx * tileSize, ly * tileSize, rad * tileSize, strength = 0.78f)
                }
            }

            // Flickering Fireplace cutout on Ground Floor
            if (floor == 0) {
                val flicker = 1f + sin(timeSec * 14f) * 0.08f + cos(timeSec * 23f) * 0.05f
                carveLightPool(2.1f * tileSize, 8.2f * tileSize, 3.4f * tileSize * flicker, strength = 0.96f)
            }

            // Kevin's proximity vision bubble
            if (state.kevin.pos.floor == floor) {
                carveLightPool(
                    state.kevin.pos.x * tileSize,
                    state.kevin.pos.y * tileSize,
                    (if (isBlackout) 3.4f else 2.6f) * tileSize,
                    strength = 0.92f,
                )
            }

            // Active glowing traps carve light too (Hot Doorknob, Blowtorch, TV Lure)
            for (trap in state.traps.filter { it.pos.floor == floor }) {
                if (trap.type == TrapType.HOT_DOORKNOB ||
                    trap.type == TrapType.BLOWTORCH_DOOR ||
                    trap.type == TrapType.GANGSTER_DECOY
                ) {
                    carveLightPool(
                        (trap.pos.x + 0.5f) * tileSize,
                        (trap.pos.y + 0.5f) * tileSize,
                        2.1f * tileSize,
                        strength = 0.88f,
                    )
                }
            }

            // 64-ray wall-clipped flashlight polygons carve crisp bright shafts through darkness!
            for (bandit in state.bandits.filter {
                it.pos.floor == floor &&
                    it.alertState != BanditAlertState.DEFEATED &&
                    it.alertState != BanditAlertState.STUNNED
            }) {
                val conePath = buildRaycastConePath(level, bandit, tileSize, rayCount = 64)
                drawPath(
                    path = conePath,
                    color = Color.White,
                    blendMode = BlendMode.DstOut,
                )
            }
        }

        // 2. Additive Warm Color Blooms (Fireplace glow, Christmas tree lights, Trap glows, Volumetric Flashlights!)
        if (floor == 0) {
            val flicker = 0.85f + sin(timeSec * 13f) * 0.15f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x66FF9E2C).copy(alpha = 0.42f * flicker),
                        Color(0x22E64545),
                        Color.Transparent,
                    ),
                    center = Offset(2.0f * tileSize, 8.3f * tileSize),
                    radius = 2.9f * tileSize * flicker,
                ),
                radius = 2.9f * tileSize * flicker,
                center = Offset(2.0f * tileSize, 8.3f * tileSize),
                blendMode = BlendMode.Plus,
            )
        }

        // Volumetric Flashlight Beams + Illuminated Dust Motes
        for (bandit in state.bandits.filter {
            it.pos.floor == floor &&
                it.alertState != BanditAlertState.DEFEATED &&
                it.alertState != BanditAlertState.STUNNED
        }) {
            drawVolumetricFlashlight(level, bandit, tileSize, timeSec)
        }

        // Colored light bloom for fiery/electric traps
        for (trap in state.traps.filter { it.pos.floor == floor }) {
            val glowColor = when (trap.type) {
                TrapType.HOT_DOORKNOB -> Color(0x55FF5722)
                TrapType.BLOWTORCH_DOOR -> Color(0x55FFB74D)
                TrapType.GANGSTER_DECOY -> Color(0x554CC9F0)
                else -> null
            } ?: continue
            val cx = (trap.pos.x + 0.5f) * tileSize
            val cy = (trap.pos.y + 0.5f) * tileSize
            val rad = tileSize * (1.35f + sin(timeSec * 9f) * 0.12f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(cx, cy),
                    radius = rad,
                ),
                radius = rad,
                center = Offset(cx, cy),
                blendMode = BlendMode.Plus,
            )
        }
    }

    private fun DrawScope.carveLightPool(cx: Float, cy: Float, radius: Float, strength: Float) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = strength),
                    Color.White.copy(alpha = strength * 0.45f),
                    Color.Transparent,
                ),
                center = Offset(cx, cy),
                radius = radius,
            ),
            radius = radius,
            center = Offset(cx, cy),
            blendMode = BlendMode.DstOut,
        )
    }

    private fun DrawScope.drawVolumetricFlashlight(
        level: LevelConfig,
        bandit: BanditState,
        tileSize: Float,
        timeSec: Float,
    ) {
        val blindFactor = if (bandit.blindTimerSec > 0f) 0.35f else 1f
        val blackoutFactor = if (level.isNightBlackout) 0.88f else 1f
        val maxRange = bandit.identity.visionRange * blindFactor * blackoutFactor

        val conePath = buildRaycastConePath(level, bandit, tileSize, rayCount = 64)
        val start = Offset(bandit.pos.x * tileSize, bandit.pos.y * tileSize)

        val beamColor = when (bandit.alertState) {
            BanditAlertState.CHASING -> McCallisterCrimson
            BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> HolidayAmber
            else -> Color(0xFFFFE9A6)
        }

        // Wide volumetric beam gradient
        drawPath(
            path = conePath,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFBE6).copy(alpha = 0.55f),
                    beamColor.copy(alpha = 0.28f),
                    beamColor.copy(alpha = 0.04f),
                ),
                center = start,
                radius = maxRange * tileSize,
            ),
            blendMode = BlendMode.Plus,
        )

        // Subtle illuminated floating dust motes inside the flashlight beam!
        val halfAngle = (bandit.identity.visionHalfAngleDeg * PI / 180.0).toFloat()
        for (m in 0 until 7) {
            val t = ((m * 0.17f + timeSec * 0.12f) % 0.85f) + 0.12f
            val angOffset = sin(timeSec * 1.4f + m * 2.1f) * halfAngle * 0.65f
            val angle = bandit.facingAngleRad + angOffset
            val hitDist = castRay(level, bandit.pos.x, bandit.pos.y, bandit.pos.floor, angle, maxRange)
            val dist = hitDist * t
            val mx = (bandit.pos.x + cos(angle) * dist) * tileSize
            val my = (bandit.pos.y + sin(angle) * dist) * tileSize
            drawCircle(
                color = Color(0x99FFF7D6),
                radius = tileSize * 0.032f,
                center = Offset(mx, my),
                blendMode = BlendMode.Plus,
            )
        }
    }

    private fun buildRaycastConePath(
        level: LevelConfig,
        bandit: BanditState,
        tileSize: Float,
        rayCount: Int,
    ): Path {
        val blindFactor = if (bandit.blindTimerSec > 0f) 0.35f else 1f
        val blackoutFactor = if (level.isNightBlackout) 0.88f else 1f
        val maxRange = bandit.identity.visionRange * blindFactor * blackoutFactor
        val halfAngleRad = (bandit.identity.visionHalfAngleDeg * PI / 180.0).toFloat()

        val startX = bandit.pos.x * tileSize
        val startY = bandit.pos.y * tileSize

        return Path().apply {
            moveTo(startX, startY)
            for (i in 0..rayCount) {
                val t = i.toFloat() / rayCount.toFloat()
                val angle = bandit.facingAngleRad - halfAngleRad + t * (2f * halfAngleRad)
                val dist = castRay(level, bandit.pos.x, bandit.pos.y, bandit.pos.floor, angle, maxRange)
                lineTo(
                    (bandit.pos.x + cos(angle) * dist) * tileSize,
                    (bandit.pos.y + sin(angle) * dist) * tileSize,
                )
            }
            close()
        }
    }

    private fun castRay(
        level: LevelConfig,
        startX: Float,
        startY: Float,
        floor: Int,
        angleRad: Float,
        maxDist: Float,
    ): Float {
        val step = 0.10f
        var dist = 0.16f
        val dx = cos(angleRad)
        val dy = sin(angleRad)
        while (dist < maxDist) {
            val sx = floor(startX + dx * dist).toInt()
            val sy = floor(startY + dy * dist).toInt()
            if (level.tileAt(sx, sy, floor).blocksVision) {
                return dist
            }
            dist += step
        }
        return maxDist
    }

    fun DrawScope.drawParticles(
        particles: List<Particle>,
        floor: Int,
        tileSize: Float,
    ) {
        for (p in particles) {
            if (p.floor != floor) continue
            val progress = (p.age / p.maxAge).coerceIn(0f, 1f)
            val fade = 1f - progress
            val px = p.x * tileSize
            val py = p.y * tileSize
            val rad = p.size * tileSize * (if (p.kind == ParticleKind.SMOKE) 1f + progress * 1.4f else 1f)

            when (p.kind) {
                ParticleKind.FIRE, ParticleKind.SPARK, ParticleKind.EMBER -> {
                    drawCircle(
                        color = p.color.copy(alpha = fade * 0.9f),
                        radius = rad,
                        center = Offset(px, py),
                        blendMode = BlendMode.Plus,
                    )
                }
                ParticleKind.SMOKE -> {
                    drawCircle(
                        color = p.color.copy(alpha = fade * 0.45f),
                        radius = rad,
                        center = Offset(px, py),
                    )
                }
                ParticleKind.FEATHER -> {
                    rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                        drawOval(
                            color = p.color.copy(alpha = fade),
                            topLeft = Offset(px - rad * 1.3f, py - rad * 0.55f),
                            size = Size(rad * 2.6f, rad * 1.1f),
                        )
                    }
                }
                ParticleKind.GLASS_SHARD, ParticleKind.STAR_BURST -> {
                    rotate(degrees = p.rotation, pivot = Offset(px, py)) {
                        drawRect(
                            color = p.color.copy(alpha = fade),
                            topLeft = Offset(px - rad * 0.7f, py - rad * 0.7f),
                            size = Size(rad * 1.4f, rad * 1.4f),
                        )
                    }
                }
                ParticleKind.PAINT_DROP -> {
                    drawCircle(
                        color = p.color.copy(alpha = fade),
                        radius = rad,
                        center = Offset(px, py),
                    )
                }
            }
        }
    }

    fun DrawScope.drawParallaxSnowstorm(timeSec: Float, canvasSize: Size) {
        // 3 depth layers of drifting Christmas Eve snow (fine distant, mid swirling, foreground bokeh!)
        for (layer in 0..2) {
            val count = when (layer) {
                0 -> 28
                1 -> 22
                else -> 12
            }
            val speedY = when (layer) {
                0 -> 0.055f
                1 -> 0.095f
                else -> 0.145f
            }
            val windX = 0.03f * (layer + 1)
            val baseRad = when (layer) {
                0 -> 1.8f
                1 -> 3.0f
                else -> 5.2f
            }
            val alpha = when (layer) {
                0 -> 0.25f
                1 -> 0.42f
                else -> 0.22f
            }
            for (i in 0 until count) {
                val seedX = ((i * 173 + layer * 41 + 29) % 1000) / 1000f
                val seedY = ((i * 317 + layer * 83 + 13) % 1000) / 1000f
                val nx = (seedX + timeSec * windX + sin(timeSec * 1.5f + i) * 0.02f) % 1f
                val ny = (seedY + timeSec * speedY) % 1f
                val x = (if (nx < 0f) nx + 1f else nx) * canvasSize.width
                val y = ny * canvasSize.height
                drawCircle(
                    color = Color(0xFFEAF4FF).copy(alpha = alpha),
                    radius = baseRad + (i % 3) * 0.7f,
                    center = Offset(x, y),
                )
            }
        }
    }
}
