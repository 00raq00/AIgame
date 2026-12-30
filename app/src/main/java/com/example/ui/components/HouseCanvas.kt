package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.game.engine.TrapRules
import com.example.game.graphics.EntityRenderer.drawDetailedBandit
import com.example.game.graphics.EntityRenderer.drawDetailedHidingSpot
import com.example.game.graphics.EntityRenderer.drawDetailedKevin
import com.example.game.graphics.EntityRenderer.drawDetailedTrap
import com.example.game.graphics.EntityRenderer.drawFloorDecal
import com.example.game.graphics.EntityRenderer.drawSupplyCrate
import com.example.game.graphics.FloorTextureCache
import com.example.game.graphics.LightingRenderer.drawDynamicLightingPass
import com.example.game.graphics.LightingRenderer.drawParallaxSnowstorm
import com.example.game.graphics.LightingRenderer.drawParticles
import com.example.game.model.EffectKind
import com.example.game.model.GamePhase
import com.example.game.model.GameUiState
import com.example.game.model.GridPos
import com.example.game.model.VisualEffect
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TacticalCyan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private data class CameraTransform(
    val tileSize: Float,
    val originX: Float,
    val originY: Float,
)

private fun computeCameraTransform(
    canvasWidth: Float,
    canvasHeight: Float,
    state: GameUiState,
): CameraTransform {
    val cols = state.level.gridWidth.toFloat()
    val rows = state.level.gridHeight.toFloat()
    val fitTile = min(canvasWidth / cols, canvasHeight / rows)
    val zoom = if (state.cameraCloseUp && state.phase == GamePhase.PLAYING) 1.58f else 1.0f
    val tileSize = fitTile * zoom
    val worldW = cols * tileSize
    val worldH = rows * tileSize

    val baseOriginX = (canvasWidth - worldW) / 2f
    val baseOriginY = (canvasHeight - worldH) / 2f

    if (zoom <= 1.01f) {
        return CameraTransform(tileSize, baseOriginX, baseOriginY)
    }

    // Center smoothly on Kevin while clamping cleanly within house world bounds!
    val targetX = canvasWidth / 2f - state.kevin.pos.x * tileSize
    val targetY = canvasHeight / 2f - state.kevin.pos.y * tileSize
    val minX = min(0f, canvasWidth - worldW)
    val maxX = maxOf(0f, canvasWidth - worldW)
    val minY = min(0f, canvasHeight - worldH)
    val maxY = maxOf(0f, canvasHeight - worldH)
    return CameraTransform(
        tileSize = tileSize,
        originX = targetX.coerceIn(minX, maxX),
        originY = targetY.coerceIn(minY, maxY),
    )
}

@Composable
fun HouseCanvas(
    state: GameUiState,
    onTileTap: (GridPos) -> Unit,
    modifier: Modifier = Modifier,
) {
    val floorBitmap = remember(state.level.id, state.viewedFloor) {
        FloorTextureCache.getOrBakeFloor(state.level, state.viewedFloor).asImageBitmap()
    }

    val badgePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = FrostWhite.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, android.graphics.Color.argb(200, 0, 0, 0))
        }
    }
    val speechPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MidnightNavy.toArgb()
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    val validTiles = remember(state.level.id, state.viewedFloor, state.selectedTrap, state.traps) {
        val trap = state.selectedTrap
        if (trap != null && (state.phase == GamePhase.PREP || state.phase == GamePhase.PLAYING)) {
            TrapRules.getValidTilesForFloor(state.level, state.viewedFloor, trap, state.traps)
        } else {
            emptyList()
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("house_blueprint_canvas")
            .pointerInput(state.level.id, state.viewedFloor, state.cameraCloseUp, state.phase, state.kevin.pos) {
                detectTapGestures { offset ->
                    val cam = computeCameraTransform(size.width.toFloat(), size.height.toFloat(), state)
                    val gx = floor((offset.x - cam.originX) / cam.tileSize).toInt()
                    val gy = floor((offset.y - cam.originY) / cam.tileSize).toInt()
                    if (gx in 0 until state.level.gridWidth && gy in 0 until state.level.gridHeight) {
                        onTileTap(GridPos(gx, gy, state.viewedFloor))
                    }
                }
            },
    ) {
        val timeSec = state.animTimeSec
        val pulse = sin(timeSec * 4.2f) * 0.5f + 0.5f
        val floor = state.viewedFloor
        val cam = computeCameraTransform(size.width, size.height, state)

        // Damped micro-camera-shake on heavy impacts (Paint Can, Blowtorch, Iron, Caught!)
        val shakeAmp = (state.cameraShakeSec / 0.42f).coerceIn(0f, 1f) * 9f
        val shakeX = if (shakeAmp > 0.1f) sin(timeSec * 65f) * shakeAmp else 0f
        val shakeY = if (shakeAmp > 0.1f) cos(timeSec * 57f) * shakeAmp else 0f

        drawRect(color = Color(0xFF091322))

        withTransform({
            translate(left = cam.originX + shakeX, top = cam.originY + shakeY)
        }) {
            val tileSize = cam.tileSize
            val worldW = (state.level.gridWidth * tileSize).roundToInt()
            val worldH = (state.level.gridHeight * tileSize).roundToInt()

            // 1. Pre-baked high-resolution 2.5D architectural floorplan (parquet, rugs, brick walls, AO, fireplace, pines!)
            drawImage(
                image = floorBitmap,
                dstOffset = IntOffset.Zero,
                dstSize = IntSize(worldW, worldH),
                filterQuality = FilterQuality.High,
            )

            // 2. Persistent Floor Decals (paint splatters, blast scorch marks, glass bits, feathers)
            for (decal in state.decals.filter { it.floor == floor }) {
                drawFloorDecal(decal, tileSize)
            }

            // 3. Prep Phase: Animated A* Bandit Patrol Preview Lines
            if (state.phase == GamePhase.PREP) {
                state.patrolPreviews.forEach { (banditId, route) ->
                    val routeColor = if (banditId == "harry") HolidayAmber else TacticalCyan
                    drawPatrolPreview(route, floor, tileSize, routeColor, timeSec)
                }
            }

            // 4. Valid Trap Placement Highlights
            if (validTiles.isNotEmpty() && state.selectedTrap != null) {
                val highlightColor = state.selectedTrap.accentColor
                for (pos in validTiles) {
                    val left = pos.x * tileSize
                    val top = pos.y * tileSize
                    drawRoundRect(
                        color = highlightColor.copy(alpha = 0.16f + pulse * 0.16f),
                        topLeft = Offset(left + 3f, top + 3f),
                        size = Size(tileSize - 6f, tileSize - 6f),
                        cornerRadius = CornerRadius(7f, 7f),
                    )
                    drawRoundRect(
                        color = highlightColor.copy(alpha = 0.85f),
                        topLeft = Offset(left + 3f, top + 3f),
                        size = Size(tileSize - 6f, tileSize - 6f),
                        cornerRadius = CornerRadius(7f, 7f),
                        style = Stroke(width = 2.4f),
                    )
                }
            }

            // 5. Detailed 2.5D Hiding Spots (Closets, Beds, Christmas Tree, Laundry Hamper)
            for (spot in state.level.hidingSpots.filter { it.pos.floor == floor }) {
                val isNearby = state.nearbyHidingSpot?.id == spot.id && state.kevin.pos.floor == floor
                val isOccupied = state.kevin.hidingSpotId == spot.id
                drawDetailedHidingSpot(spot, tileSize, timeSec, isNearby, isOccupied, badgePaint)
            }

            // 6. Floating Holiday Supply Crates
            for (crate in state.supplyCrates.filter { !it.collected && it.pos.floor == floor }) {
                drawSupplyCrate(crate.pos.x, crate.pos.y, tileSize, timeSec)
            }

            // 7. Placed Home Alone 2.5D Movie Traps
            for (trap in state.traps.filter { it.pos.floor == floor }) {
                drawDetailedTrap(trap, tileSize, timeSec)
            }

            // 8. Kevin Tap-to-Move A* Path
            if (state.kevin.movePath.isNotEmpty()) {
                drawKevinPath(state.kevin.movePath, floor, tileSize)
            }

            // 9. Articulated 2.5D Kevin Character
            if (state.kevin.pos.floor == floor) {
                drawDetailedKevin(state, tileSize, timeSec)
            }

            // 10. Articulated Harry & Marv Characters
            for (bandit in state.bandits.filter { it.pos.floor == floor }) {
                drawDetailedBandit(bandit, tileSize, timeSec, badgePaint, speechPaint)
            }

            // 11. GPU Dynamic Chiaroscuro Lighting, 64-Ray Volumetric Flashlights, Dust Motes & Warm Blooms!
            drawDynamicLightingPass(state, tileSize, timeSec)

            // 12. Real-Time Physics Particles (Fire, Smoke, Paint Drops, Feathers, Shattered Glass)
            drawParticles(state.particles, floor, tileSize)

            // 13. Shockwave Rings & Floating Comic Damage / Lure Callouts
            for (fx in state.effects.filter { it.pos.floor == floor }) {
                drawVisualEffect(fx, tileSize, badgePaint)
            }
        }

        // 14. 3-Layer Parallax Christmas Eve Snowstorm over viewport
        drawParallaxSnowstorm(timeSec, size)

        // 15. Cinematic Soft Midnight Edge Vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, Color.Transparent, Color(0x55040812)),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = maxOf(size.width, size.height) * 0.72f,
            ),
        )
    }
}

private fun DrawScope.drawPatrolPreview(
    route: List<GridPos>,
    viewedFloor: Int,
    tileSize: Float,
    color: Color,
    timeSec: Float,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), phase = -timeSec * 36f)
    for (i in 0 until route.size - 1) {
        val a = route[i]
        val b = route[i + 1]
        if (a.floor == viewedFloor && b.floor == viewedFloor) {
            drawLine(
                color = color.copy(alpha = 0.68f),
                start = Offset((a.x + 0.5f) * tileSize, (a.y + 0.5f) * tileSize),
                end = Offset((b.x + 0.5f) * tileSize, (b.y + 0.5f) * tileSize),
                strokeWidth = 3.4f,
                pathEffect = dash,
            )
        }
    }
}

private fun DrawScope.drawKevinPath(
    path: List<GridPos>,
    viewedFloor: Int,
    tileSize: Float,
) {
    val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 7f), 0f)
    for (i in 0 until path.size - 1) {
        val a = path[i]
        val b = path[i + 1]
        if (a.floor == viewedFloor && b.floor == viewedFloor) {
            drawLine(
                color = FrostWhite.copy(alpha = 0.65f),
                start = Offset((a.x + 0.5f) * tileSize, (a.y + 0.5f) * tileSize),
                end = Offset((b.x + 0.5f) * tileSize, (b.y + 0.5f) * tileSize),
                strokeWidth = 2.8f,
                pathEffect = dash,
            )
        }
    }
    val dest = path.lastOrNull()
    if (dest != null && dest.floor == viewedFloor) {
        drawCircle(
            color = TacticalCyan.copy(alpha = 0.9f),
            radius = tileSize * 0.17f,
            center = Offset((dest.x + 0.5f) * tileSize, (dest.y + 0.5f) * tileSize),
            style = Stroke(width = 2.6f),
        )
    }
}

private fun DrawScope.drawVisualEffect(
    fx: VisualEffect,
    tileSize: Float,
    badgePaint: Paint,
) {
    val progress = (fx.ageSec / fx.durationSec).coerceIn(0f, 1f)
    val fade = 1f - progress
    val cx = fx.pos.x * tileSize
    val cy = fx.pos.y * tileSize

    when (fx.kind) {
        EffectKind.NOISE_RING, EffectKind.LURE_WAVE -> {
            val radius = (0.3f + progress * fx.maxRadius) * tileSize
            drawCircle(
                color = fx.color.copy(alpha = fade * 0.78f),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = if (fx.kind == EffectKind.LURE_WAVE) 4.5f else 2.6f),
            )
        }
        EffectKind.IMPACT_BURST, EffectKind.FIRE_BURST, EffectKind.PAINT_SPLASH -> {
            val radius = (0.25f + progress * fx.maxRadius * 0.6f) * tileSize
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(fx.color.copy(alpha = fade * 0.6f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = radius,
                ),
                radius = radius,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = HolidayAmber.copy(alpha = fade * 0.85f),
                radius = radius * 0.58f,
                center = Offset(cx, cy),
                style = Stroke(width = 3.2f),
            )
        }
        EffectKind.FLOATING_TEXT -> {
            val floatY = cy - tileSize * (0.45f + progress * 0.95f)
            badgePaint.textSize = (tileSize * 0.31f).coerceIn(16f, 28f)
            badgePaint.color = fx.color.copy(alpha = fade).toArgb()
            drawContext.canvas.nativeCanvas.drawText(fx.text, cx, floatY, badgePaint)
            badgePaint.color = FrostWhite.toArgb()
        }
    }
}
