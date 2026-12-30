package com.example.game.graphics

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import com.example.game.model.BanditAlertState
import com.example.game.model.BanditIdentity
import com.example.game.model.BanditState
import com.example.game.model.GameUiState
import com.example.game.model.HidingSpot
import com.example.game.model.HidingSpotType
import com.example.game.model.PlacedTrap
import com.example.game.model.TrapType
import com.example.ui.theme.EvergreenPine
import com.example.ui.theme.FrostMuted
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.TacticalCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-detail 2.5D renderer for decals, closets/beds/Christmas trees,
 * all 8 Home Alone movie traps, and articulated animated characters (Kevin, Harry, Marv).
 */
object EntityRenderer {

    fun DrawScope.drawFloorDecal(
        decal: FloorDecal,
        tileSize: Float,
    ) {
        val cx = decal.x * tileSize
        val cy = decal.y * tileSize
        val r = decal.radius * tileSize
        when (decal.kind) {
            DecalKind.PAINT_SPLATTER -> {
                drawCircle(McCallisterCrimson.copy(alpha = 0.65f), radius = r * 0.72f, center = Offset(cx, cy))
                for (i in 0 until 7) {
                    val ang = (decal.seed * 0.7f + i * 0.92f)
                    val dist = r * (0.45f + ((i * 37) % 10) / 16f)
                    drawCircle(
                        McCallisterCrimson.copy(alpha = 0.58f),
                        radius = r * (0.14f + (i % 3) * 0.06f),
                        center = Offset(cx + cos(ang) * dist, cy + sin(ang) * dist),
                    )
                }
            }
            DecalKind.SCORCH_MARK -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xBB101015), Color(0x66221814), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = r,
                    ),
                    radius = r,
                    center = Offset(cx, cy),
                )
            }
            DecalKind.GLASS_BITS -> {
                val colors = listOf(EvergreenPine, HolidayAmber, McCallisterCrimson, FrostWhite)
                for (i in 0 until 9) {
                    val ang = decal.seed + i * 0.72f
                    val dist = r * (0.25f + (i % 4) * 0.2f)
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = 0.75f),
                        radius = tileSize * 0.045f,
                        center = Offset(cx + cos(ang) * dist, cy + sin(ang) * dist),
                    )
                }
            }
            DecalKind.FEATHER_PILE -> {
                for (i in 0 until 8) {
                    val ang = decal.seed * 0.5f + i * 0.8f
                    val dist = r * (0.2f + (i % 3) * 0.28f)
                    val fx = cx + cos(ang) * dist
                    val fy = cy + sin(ang) * dist
                    drawOval(
                        color = FrostWhite.copy(alpha = 0.7f),
                        topLeft = Offset(fx - tileSize * 0.08f, fy - tileSize * 0.035f),
                        size = Size(tileSize * 0.16f, tileSize * 0.07f),
                    )
                }
            }
        }
    }

    fun DrawScope.drawDetailedHidingSpot(
        spot: HidingSpot,
        tileSize: Float,
        timeSec: Float,
        isNearby: Boolean,
        isOccupied: Boolean,
        badgePaint: Paint,
    ) {
        val left = spot.pos.x * tileSize
        val top = spot.pos.y * tileSize
        val cx = left + tileSize * 0.5f
        val cy = top + tileSize * 0.5f
        val pulse = (sin(timeSec * 4.5f) * 0.5f + 0.5f)

        // Interactive cyan tactical halo when nearby or hiding inside
        if (isNearby || isOccupied) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        TacticalCyan.copy(alpha = if (isOccupied) 0.42f else 0.22f + pulse * 0.22f),
                        Color.Transparent,
                    ),
                    center = Offset(cx, cy),
                    radius = tileSize * 0.68f,
                ),
                radius = tileSize * 0.68f,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = TacticalCyan.copy(alpha = 0.85f),
                radius = tileSize * 0.50f,
                center = Offset(cx, cy),
                style = Stroke(
                    width = if (isOccupied) 3.2f else 2.2f,
                    pathEffect = if (isOccupied) null else PathEffect.dashPathEffect(floatArrayOf(8f, 6f)),
                ),
            )
        }

        // Ground shadow under every 2.5D prop
        drawOval(
            color = Color(0x88050912),
            topLeft = Offset(left + tileSize * 0.08f, top + tileSize * 0.18f),
            size = Size(tileSize * 0.86f, tileSize * 0.78f),
        )

        when (spot.type) {
            HidingSpotType.CLOSET -> {
                // 3D Mahogany Wardrobe Cabinet with crown top & louvered doors
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF6A4531), Color(0xFF3E261A)),
                        startY = top + tileSize * 0.08f,
                        endY = top + tileSize * 0.90f,
                    ),
                    topLeft = Offset(left + tileSize * 0.10f, top + tileSize * 0.08f),
                    size = Size(tileSize * 0.80f, tileSize * 0.82f),
                    cornerRadius = CornerRadius(7f, 7f),
                )
                // Recessed dark interior crack if occupied!
                if (isOccupied) {
                    drawRect(
                        color = Color(0xFF0A0F1A),
                        topLeft = Offset(cx - tileSize * 0.14f, top + tileSize * 0.22f),
                        size = Size(tileSize * 0.28f, tileSize * 0.58f),
                    )
                    // Kevin peeking out with bright stealth eyes!
                    drawCircle(TacticalCyan, radius = tileSize * 0.042f, center = Offset(cx - tileSize * 0.055f, cy))
                    drawCircle(TacticalCyan, radius = tileSize * 0.042f, center = Offset(cx + tileSize * 0.055f, cy))
                } else {
                    // Louvered slatted double doors
                    for (slat in 0..4) {
                        val sy = top + tileSize * (0.24f + slat * 0.12f)
                        drawLine(
                            color = Color(0xFF28170F),
                            start = Offset(left + tileSize * 0.18f, sy),
                            end = Offset(left + tileSize * 0.82f, sy),
                            strokeWidth = 2f,
                        )
                    }
                    // Center door seam & brass handles
                    drawLine(
                        color = Color(0xFF1A0F0A),
                        start = Offset(cx, top + tileSize * 0.14f),
                        end = Offset(cx, top + tileSize * 0.86f),
                        strokeWidth = 2.6f,
                    )
                    drawCircle(HolidayAmber, radius = tileSize * 0.05f, center = Offset(cx - tileSize * 0.09f, cy))
                    drawCircle(HolidayAmber, radius = tileSize * 0.05f, center = Offset(cx + tileSize * 0.09f, cy))
                }
                // Cabinet bevel border
                drawRoundRect(
                    color = Color(0xFF8C6245),
                    topLeft = Offset(left + tileSize * 0.10f, top + tileSize * 0.08f),
                    size = Size(tileSize * 0.80f, tileSize * 0.82f),
                    cornerRadius = CornerRadius(7f, 7f),
                    style = Stroke(width = 2f),
                )
            }
            HidingSpotType.BED -> {
                // Carved wooden headboard & footboard
                drawRoundRect(
                    color = Color(0xFF4A2B1A),
                    topLeft = Offset(left + tileSize * 0.08f, top + tileSize * 0.08f),
                    size = Size(tileSize * 0.84f, tileSize * 0.84f),
                    cornerRadius = CornerRadius(8f, 8f),
                )
                // Crisp cream bedsheet
                drawRoundRect(
                    color = Color(0xFFE8EEF5),
                    topLeft = Offset(left + tileSize * 0.14f, top + tileSize * 0.16f),
                    size = Size(tileSize * 0.72f, tileSize * 0.68f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                // Dual fluffy pillows
                drawRoundRect(
                    color = FrostWhite,
                    topLeft = Offset(left + tileSize * 0.18f, top + tileSize * 0.20f),
                    size = Size(tileSize * 0.29f, tileSize * 0.18f),
                    cornerRadius = CornerRadius(5f, 5f),
                )
                drawRoundRect(
                    color = FrostWhite,
                    topLeft = Offset(left + tileSize * 0.53f, top + tileSize * 0.20f),
                    size = Size(tileSize * 0.29f, tileSize * 0.18f),
                    cornerRadius = CornerRadius(5f, 5f),
                )
                // Cozy McCallister holiday plaid quilt comforter
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFB82936), Color(0xFF7D1924)),
                        startY = top + tileSize * 0.42f,
                        endY = top + tileSize * 0.84f,
                    ),
                    topLeft = Offset(left + tileSize * 0.14f, top + tileSize * 0.42f),
                    size = Size(tileSize * 0.72f, tileSize * 0.42f),
                    cornerRadius = CornerRadius(5f, 5f),
                )
                // Plaid stripes
                drawLine(
                    color = EvergreenPine.copy(alpha = 0.55f),
                    start = Offset(left + tileSize * 0.15f, top + tileSize * 0.58f),
                    end = Offset(left + tileSize * 0.85f, top + tileSize * 0.58f),
                    strokeWidth = 3f,
                )
                drawLine(
                    color = HolidayAmber.copy(alpha = 0.55f),
                    start = Offset(cx, top + tileSize * 0.43f),
                    end = Offset(cx, top + tileSize * 0.83f),
                    strokeWidth = 2.5f,
                )
            }
            HidingSpotType.CHRISTMAS_TREE -> {
                // Wrapped holiday gift boxes peeking under the boughs!
                drawRoundRect(
                    color = McCallisterCrimson,
                    topLeft = Offset(left + tileSize * 0.10f, top + tileSize * 0.64f),
                    size = Size(tileSize * 0.24f, tileSize * 0.22f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                drawRoundRect(
                    color = HolidayAmber,
                    topLeft = Offset(left + tileSize * 0.68f, top + tileSize * 0.66f),
                    size = Size(tileSize * 0.22f, tileSize * 0.20f),
                    cornerRadius = CornerRadius(3f, 3f),
                )
                // Multi-tiered lush evergreen foliage with radial depth shading
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF28965A), Color(0xFF124D2E)),
                        center = Offset(cx - tileSize * 0.06f, cy - tileSize * 0.06f),
                        radius = tileSize * 0.46f,
                    ),
                    radius = tileSize * 0.44f,
                    center = Offset(cx, cy),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF39BA73), Color(0xFF1A6B41)),
                        center = Offset(cx - tileSize * 0.04f, cy - tileSize * 0.04f),
                        radius = tileSize * 0.30f,
                    ),
                    radius = tileSize * 0.30f,
                    center = Offset(cx, cy),
                )
                // Golden tinsel garland ring
                drawCircle(
                    color = HolidayAmber.copy(alpha = 0.65f),
                    radius = tileSize * 0.26f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f))),
                )
                // 8 twinkling multicolored Christmas bulbs
                val bulbColors = listOf(McCallisterCrimson, HolidayAmber, TacticalCyan, FrostWhite)
                for (i in 0 until 8) {
                    val ang = i * (PI / 4.0) + 0.3
                    val rad = if (i % 2 == 0) tileSize * 0.33f else tileSize * 0.20f
                    val bx = cx + cos(ang).toFloat() * rad
                    val by = cy + sin(ang).toFloat() * rad
                    val twinkle = (sin(timeSec * 5.2f + i * 1.3f) * 0.35f + 0.65f)
                    val col = bulbColors[i % bulbColors.size]
                    drawCircle(col.copy(alpha = twinkle * 0.45f), radius = tileSize * 0.11f, center = Offset(bx, by))
                    drawCircle(col.copy(alpha = twinkle), radius = tileSize * 0.055f, center = Offset(bx, by))
                }
                // Glowing golden tree-topper star
                drawCircle(HolidayAmber.copy(alpha = 0.45f), radius = tileSize * 0.16f, center = Offset(cx, cy))
                drawCircle(Color(0xFFFFF8C9), radius = tileSize * 0.085f, center = Offset(cx, cy))
            }
            HidingSpotType.LAUNDRY_HAMPER -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFA88966), Color(0xFF755A3E)),
                        startY = top + tileSize * 0.14f,
                        endY = top + tileSize * 0.86f,
                    ),
                    topLeft = Offset(left + tileSize * 0.16f, top + tileSize * 0.16f),
                    size = Size(tileSize * 0.68f, tileSize * 0.68f),
                    cornerRadius = CornerRadius(12f, 12f),
                )
                // Woven wicker lines
                for (w in 1..3) {
                    val wy = top + tileSize * (0.16f + w * 0.17f)
                    drawLine(
                        color = Color(0xFF59422B),
                        start = Offset(left + tileSize * 0.18f, wy),
                        end = Offset(left + tileSize * 0.82f, wy),
                        strokeWidth = 2f,
                    )
                }
                // Soft white cloth rim
                drawRoundRect(
                    color = FrostWhite.copy(alpha = 0.8f),
                    topLeft = Offset(left + tileSize * 0.22f, top + tileSize * 0.22f),
                    size = Size(tileSize * 0.56f, tileSize * 0.56f),
                    cornerRadius = CornerRadius(10f, 10f),
                    style = Stroke(width = 2.4f),
                )
            }
        }

        if (isNearby || isOccupied) {
            badgePaint.textSize = (tileSize * 0.22f).coerceIn(13f, 22f)
            badgePaint.color = TacticalCyan.toArgb()
            drawContext.canvas.nativeCanvas.drawText(
                if (isOccupied) "HIDDEN" else "HIDE",
                cx,
                top - tileSize * 0.06f,
                badgePaint,
            )
            badgePaint.color = FrostWhite.toArgb()
        }
    }

    fun DrawScope.drawSupplyCrate(
        gx: Int,
        gy: Int,
        tileSize: Float,
        timeSec: Float,
    ) {
        val bob = sin(timeSec * 3.8f + gx) * tileSize * 0.04f
        val cx = (gx + 0.5f) * tileSize
        val cy = (gy + 0.5f) * tileSize + bob

        // Golden aura & drop shadow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(HolidayAmber.copy(alpha = 0.36f), Color.Transparent),
                center = Offset(cx, cy),
                radius = tileSize * 0.52f,
            ),
            radius = tileSize * 0.52f,
            center = Offset(cx, cy),
        )
        drawOval(
            color = Color(0x77000000),
            topLeft = Offset(cx - tileSize * 0.25f, (gy + 0.66f) * tileSize),
            size = Size(tileSize * 0.50f, tileSize * 0.18f),
        )
        // 3D Red/Gold Tool Chest
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFD93838), Color(0xFF8C1C1C)),
                startY = cy - tileSize * 0.22f,
                endY = cy + tileSize * 0.22f,
            ),
            topLeft = Offset(cx - tileSize * 0.26f, cy - tileSize * 0.22f),
            size = Size(tileSize * 0.52f, tileSize * 0.44f),
            cornerRadius = CornerRadius(6f, 6f),
        )
        // Gold clasp & lid seam
        drawLine(
            color = HolidayAmber,
            start = Offset(cx - tileSize * 0.26f, cy - tileSize * 0.02f),
            end = Offset(cx + tileSize * 0.26f, cy - tileSize * 0.02f),
            strokeWidth = 2.6f,
        )
        drawRoundRect(
            color = HolidayAmber,
            topLeft = Offset(cx - tileSize * 0.07f, cy - tileSize * 0.08f),
            size = Size(tileSize * 0.14f, tileSize * 0.14f),
            cornerRadius = CornerRadius(2f, 2f),
        )
    }

    fun DrawScope.drawDetailedTrap(
        trap: PlacedTrap,
        tileSize: Float,
        timeSec: Float,
    ) {
        val cx = (trap.pos.x + 0.5f) * tileSize
        val cy = (trap.pos.y + 0.5f) * tileSize
        val isReady = trap.cooldownSec <= 0f
        val alpha = if (isReady) 1f else 0.38f
        val pulse = sin(timeSec * 5f) * 0.5f + 0.5f

        // Armed tactical pad ring
        drawCircle(
            color = trap.type.accentColor.copy(alpha = (0.18f + pulse * 0.14f) * alpha),
            radius = tileSize * 0.42f,
            center = Offset(cx, cy),
        )

        when (trap.type) {
            TrapType.HOT_DOORKNOB -> {
                // Red-hot electric BBQ starter coil + molten glowing doorknob!
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFF5B8).copy(alpha = alpha),
                            McCallisterCrimson.copy(alpha = alpha),
                            Color.Transparent,
                        ),
                        center = Offset(cx, cy),
                        radius = tileSize * 0.38f,
                    ),
                    radius = tileSize * (0.34f + pulse * 0.06f),
                    center = Offset(cx, cy),
                )
                drawCircle(Color(0xFFFF8833).copy(alpha = alpha), radius = tileSize * 0.18f, center = Offset(cx, cy))
                drawCircle(Color(0xFFFFF6CC).copy(alpha = alpha), radius = tileSize * 0.09f, center = Offset(cx, cy))
            }
            TrapType.MICRO_MACHINES -> {
                val cars = listOf(
                    Triple(-0.20f, -0.14f, McCallisterCrimson),
                    Triple(0.16f, -0.15f, HolidayAmber),
                    Triple(-0.04f, 0.12f, TacticalCyan),
                    Triple(0.20f, 0.15f, EvergreenPine),
                )
                cars.forEachIndexed { idx, (ox, oy, col) ->
                    val px = cx + ox * tileSize
                    val py = cy + oy * tileSize
                    rotate(degrees = (idx * 37f - 25f), pivot = Offset(px, py)) {
                        drawRoundRect(
                            color = Color(0x66000000),
                            topLeft = Offset(px - tileSize * 0.11f, py - tileSize * 0.05f + 2f),
                            size = Size(tileSize * 0.22f, tileSize * 0.12f),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                        drawRoundRect(
                            color = col.copy(alpha = alpha),
                            topLeft = Offset(px - tileSize * 0.11f, py - tileSize * 0.06f),
                            size = Size(tileSize * 0.22f, tileSize * 0.12f),
                            cornerRadius = CornerRadius(3f, 3f),
                        )
                        // Windshield glint
                        drawRect(
                            color = FrostWhite.copy(alpha = 0.8f * alpha),
                            topLeft = Offset(px - tileSize * 0.03f, py - tileSize * 0.045f),
                            size = Size(tileSize * 0.07f, tileSize * 0.09f),
                        )
                    }
                }
            }
            TrapType.GLASS_ORNAMENTS -> {
                val bulbs = listOf(
                    Triple(-0.18f, -0.14f, EvergreenPine),
                    Triple(0.18f, -0.10f, McCallisterCrimson),
                    Triple(0.02f, 0.16f, HolidayAmber),
                    Triple(-0.16f, 0.14f, TacticalCyan),
                    Triple(0.16f, 0.14f, Color(0xFFD16FFF)),
                )
                bulbs.forEach { (ox, oy, col) ->
                    val bx = cx + ox * tileSize
                    val by = cy + oy * tileSize
                    drawCircle(col.copy(alpha = alpha), radius = tileSize * 0.095f, center = Offset(bx, by))
                    // Glass specular glint
                    drawCircle(
                        FrostWhite.copy(alpha = 0.9f * alpha),
                        radius = tileSize * 0.032f,
                        center = Offset(bx - tileSize * 0.03f, by - tileSize * 0.03f),
                    )
                }
            }
            TrapType.SWINGING_PAINT_CAN -> {
                val swing = sin(timeSec * 3.4f) * tileSize * 0.16f
                // Taut rope anchored at railing
                drawLine(
                    color = Color(0xFFD9B26F).copy(alpha = alpha),
                    start = Offset(cx, cy - tileSize * 0.42f),
                    end = Offset(cx + swing, cy - tileSize * 0.04f),
                    strokeWidth = 3f,
                )
                // Metallic paint bucket with crimson label & specular sheen
                val canX = cx + swing
                val canY = cy + tileSize * 0.06f
                drawOval(
                    color = Color(0x66000000),
                    topLeft = Offset(canX - tileSize * 0.18f, canY + tileSize * 0.18f),
                    size = Size(tileSize * 0.36f, tileSize * 0.12f),
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF9EAAB8), FrostWhite, Color(0xFF727F8E)),
                        startX = canX - tileSize * 0.18f,
                        endX = canX + tileSize * 0.18f,
                    ),
                    topLeft = Offset(canX - tileSize * 0.18f, canY - tileSize * 0.15f),
                    size = Size(tileSize * 0.36f, tileSize * 0.34f),
                    cornerRadius = CornerRadius(4f, 4f),
                    alpha = alpha,
                )
                // Crimson paint stripe
                drawRect(
                    color = McCallisterCrimson.copy(alpha = alpha),
                    topLeft = Offset(canX - tileSize * 0.18f, canY - tileSize * 0.02f),
                    size = Size(tileSize * 0.36f, tileSize * 0.12f),
                )
            }
            TrapType.TAR_AND_FEATHERS -> {
                // Glossy pitch tar puddle
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF282B36), Color(0xFF0E1016)),
                        center = Offset(cx - tileSize * 0.06f, cy - tileSize * 0.06f),
                        radius = tileSize * 0.36f,
                    ),
                    topLeft = Offset(cx - tileSize * 0.34f, cy - tileSize * 0.28f),
                    size = Size(tileSize * 0.68f, tileSize * 0.56f),
                    alpha = alpha,
                )
                // Spinning fan blades in corner
                val fanX = cx + tileSize * 0.18f
                val fanY = cy - tileSize * 0.16f
                drawCircle(TacticalCyan.copy(alpha = 0.7f * alpha), radius = tileSize * 0.14f, center = Offset(fanX, fanY), style = Stroke(2f))
                rotate(degrees = timeSec * 420f, pivot = Offset(fanX, fanY)) {
                    drawLine(FrostWhite.copy(alpha = alpha), Offset(fanX - tileSize * 0.11f, fanY), Offset(fanX + tileSize * 0.11f, fanY), 2.4f)
                    drawLine(FrostWhite.copy(alpha = alpha), Offset(fanX, fanY - tileSize * 0.11f), Offset(fanX, fanY + tileSize * 0.11f), 2.4f)
                }
                // Floating white feathers
                drawOval(FrostWhite.copy(alpha = 0.9f * alpha), Offset(cx - tileSize * 0.22f, cy + tileSize * 0.04f), Size(tileSize * 0.16f, tileSize * 0.07f))
                drawOval(FrostWhite.copy(alpha = 0.9f * alpha), Offset(cx - tileSize * 0.02f, cy - tileSize * 0.08f), Size(tileSize * 0.14f, tileSize * 0.06f))
            }
            TrapType.BLOWTORCH_DOOR -> {
                // Blue propane cylinder
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFF1A5276), Color(0xFF3498DB), Color(0xFF154360)),
                        startX = cx - tileSize * 0.12f,
                        endX = cx + tileSize * 0.12f,
                    ),
                    topLeft = Offset(cx - tileSize * 0.12f, cy - tileSize * 0.06f),
                    size = Size(tileSize * 0.24f, tileSize * 0.30f),
                    cornerRadius = CornerRadius(5f, 5f),
                    alpha = alpha,
                )
                // Roaring blue/gold torch flame
                val flameScale = 0.85f + sin(timeSec * 22f) * 0.18f
                drawCircle(
                    color = HolidayAmber.copy(alpha = 0.85f * alpha),
                    radius = tileSize * 0.18f * flameScale,
                    center = Offset(cx, cy - tileSize * 0.18f),
                )
                drawCircle(
                    color = Color(0xFF7DF9FF).copy(alpha = 0.95f * alpha),
                    radius = tileSize * 0.10f * flameScale,
                    center = Offset(cx, cy - tileSize * 0.16f),
                )
            }
            TrapType.GANGSTER_DECOY -> {
                // Retro wood-grain CRT TV glowing bright cyan!
                drawRoundRect(
                    color = Color(0xFF4A2E1E).copy(alpha = alpha),
                    topLeft = Offset(cx - tileSize * 0.28f, cy - tileSize * 0.20f),
                    size = Size(tileSize * 0.56f, tileSize * 0.40f),
                    cornerRadius = CornerRadius(6f, 6f),
                )
                val flicker = 0.72f + sin(timeSec * 18f) * 0.22f
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(FrostWhite, TacticalCyan),
                        center = Offset(cx - tileSize * 0.04f, cy),
                        radius = tileSize * 0.24f,
                    ),
                    topLeft = Offset(cx - tileSize * 0.22f, cy - tileSize * 0.14f),
                    size = Size(tileSize * 0.34f, tileSize * 0.28f),
                    cornerRadius = CornerRadius(4f, 4f),
                    alpha = flicker * alpha,
                )
                // Rabbit-ear antenna
                drawLine(FrostMuted.copy(alpha = alpha), Offset(cx, cy - tileSize * 0.20f), Offset(cx - tileSize * 0.14f, cy - tileSize * 0.34f), 2f)
                drawLine(FrostMuted.copy(alpha = alpha), Offset(cx, cy - tileSize * 0.20f), Offset(cx + tileSize * 0.14f, cy - tileSize * 0.34f), 2f)
            }
            TrapType.LAUNDRY_IRON -> {
                val ironPath = Path().apply {
                    moveTo(cx, cy - tileSize * 0.26f)
                    lineTo(cx + tileSize * 0.22f, cy + tileSize * 0.20f)
                    lineTo(cx - tileSize * 0.22f, cy + tileSize * 0.20f)
                    close()
                }
                drawPath(ironPath, color = Color(0xFFB8C4D4).copy(alpha = alpha))
                drawPath(ironPath, color = EvergreenPine.copy(alpha = alpha), style = Stroke(width = 2.6f))
                drawLine(Color(0xFF1F2A38).copy(alpha = alpha), Offset(cx, cy - tileSize * 0.12f), Offset(cx, cy + tileSize * 0.12f), 4f, StrokeCap.Round)
            }
            TrapType.LEGO_BRICKS -> {
                val legoColors = listOf(Color(0xFFE63946), Color(0xFFFFCA3A), Color(0xFF1982C4), Color(0xFF2A9D8F))
                val offsets = listOf(-0.18f to -0.14f, 0.14f to -0.10f, -0.12f to 0.14f, 0.16f to 0.14f)
                offsets.forEachIndexed { idx, (ox, oy) ->
                    drawRoundRect(
                        color = legoColors[idx % legoColors.size].copy(alpha = alpha),
                        topLeft = Offset(cx + ox * tileSize - tileSize * 0.08f, cy + oy * tileSize - tileSize * 0.05f),
                        size = Size(tileSize * 0.16f, tileSize * 0.10f),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }
        }

        // Remaining uses indicator pips
        for (u in 0 until trap.remainingUses) {
            val px = cx + (u - (trap.remainingUses - 1) / 2f) * tileSize * 0.16f
            drawCircle(
                color = HolidayAmber.copy(alpha = alpha),
                radius = tileSize * 0.052f,
                center = Offset(px, cy + tileSize * 0.38f),
            )
        }
    }

    fun DrawScope.drawDetailedKevin(
        state: GameUiState,
        tileSize: Float,
        timeSec: Float,
    ) {
        val kevin = state.kevin
        val cx = kevin.pos.x * tileSize
        val cy = kevin.pos.y * tileSize
        val isHidden = kevin.hidingSpotId != null
        val isMoving = kevin.movePath.isNotEmpty() || (!isHidden && state.phase.name == "PLAYING")
        val bob = if (isHidden) 0f else sin(timeSec * (if (kevin.isSneaking) 5.5f else 9.5f)) * tileSize * 0.03f
        val alpha = if (isHidden) 0.30f else if (kevin.invulnerableSec > 0f && sin(timeSec * 24f) > 0f) 0.45f else 1f
        val scale = if (kevin.isSneaking) 0.88f else 1f

        // Stealth cloak ring when sneaking
        if (kevin.isSneaking && !isHidden) {
            drawCircle(
                color = TacticalCyan.copy(alpha = 0.55f),
                radius = tileSize * 0.44f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 5f))),
            )
        }

        // Soft cast ground shadow
        drawOval(
            color = Color(0x99040812).copy(alpha = alpha),
            topLeft = Offset(cx - tileSize * 0.28f * scale, cy + tileSize * 0.14f),
            size = Size(tileSize * 0.56f * scale, tileSize * 0.22f),
        )

        val dirX = cos(kevin.facingAngleRad)
        val dirY = sin(kevin.facingAngleRad)

        // Stepping sneakers
        val stride = if (isMoving && !isHidden) sin(timeSec * 12f) * tileSize * 0.07f else 0f
        drawCircle(
            Color(0xFF1F2A38).copy(alpha = alpha),
            radius = tileSize * 0.08f * scale,
            center = Offset(cx - dirY * tileSize * 0.11f + dirX * stride, cy + dirX * tileSize * 0.11f + dirY * stride + tileSize * 0.14f),
        )
        drawCircle(
            Color(0xFF1F2A38).copy(alpha = alpha),
            radius = tileSize * 0.08f * scale,
            center = Offset(cx + dirY * tileSize * 0.11f - dirX * stride, cy - dirX * tileSize * 0.11f - dirY * stride + tileSize * 0.14f),
        )

        // Iconic Red Fair Isle Holiday Sweater torso
        val torsoY = cy - tileSize * 0.02f + bob
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFF5959), Color(0xFFBF242A)),
                center = Offset(cx - tileSize * 0.06f, torsoY - tileSize * 0.06f),
                radius = tileSize * 0.30f * scale,
            ),
            radius = tileSize * 0.26f * scale,
            center = Offset(cx, torsoY),
            alpha = alpha,
        )
        // White Nordic Fair Isle sweater band
        drawArc(
            color = FrostWhite.copy(alpha = 0.85f * alpha),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - tileSize * 0.22f * scale, torsoY - tileSize * 0.20f * scale),
            size = Size(tileSize * 0.44f * scale, tileSize * 0.40f * scale),
            style = Stroke(width = 3f),
        )

        // Head & tousled golden-blonde Kevin hair
        val headX = cx + dirX * tileSize * 0.04f
        val headY = torsoY - tileSize * 0.10f + dirY * tileSize * 0.04f
        drawCircle(Color(0xFFFAD3B4).copy(alpha = alpha), radius = tileSize * 0.17f * scale, center = Offset(headX, headY))
        drawArc(
            color = Color(0xFFF5CA69).copy(alpha = alpha),
            startAngle = 175f,
            sweepAngle = 190f,
            useCenter = true,
            topLeft = Offset(headX - tileSize * 0.18f * scale, headY - tileSize * 0.20f * scale),
            size = Size(tileSize * 0.36f * scale, tileSize * 0.28f * scale),
        )
        // Subtle player highlight ring
        drawCircle(
            color = FrostWhite.copy(alpha = 0.75f * alpha),
            radius = tileSize * 0.27f * scale,
            center = Offset(cx, torsoY),
            style = Stroke(width = 1.8f),
        )
    }

    fun DrawScope.drawDetailedBandit(
        bandit: BanditState,
        tileSize: Float,
        timeSec: Float,
        badgePaint: Paint,
        speechPaint: Paint,
    ) {
        val cx = bandit.pos.x * tileSize
        val cy = bandit.pos.y * tileSize
        val isDefeated = bandit.alertState == BanditAlertState.DEFEATED
        val isStunned = bandit.alertState == BanditAlertState.STUNNED
        val alpha = if (isDefeated) 0.38f else 1f
        val walkBob = if (!isDefeated && !isStunned) sin(timeSec * 8.5f + bandit.id.hashCode()) * tileSize * 0.03f else 0f
        val dirX = cos(bandit.facingAngleRad)
        val dirY = sin(bandit.facingAngleRad)

        // Ground shadow
        drawOval(
            color = Color(0xAA040812).copy(alpha = alpha),
            topLeft = Offset(cx - tileSize * 0.34f, cy + tileSize * 0.14f),
            size = Size(tileSize * 0.68f, tileSize * 0.26f),
        )

        // Heavy winter trench coat with shoulder breadth & collar
        val coatTop = if (bandit.identity == BanditIdentity.HARRY) Color(0xFF39485E) else Color(0xFF49593F)
        val coatBot = if (bandit.identity == BanditIdentity.HARRY) Color(0xFF1F2836) else Color(0xFF2B3624)
        val torsoY = cy + walkBob
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(coatTop, coatBot),
                center = Offset(cx - tileSize * 0.08f, torsoY - tileSize * 0.08f),
                radius = tileSize * 0.38f,
            ),
            radius = tileSize * 0.33f,
            center = Offset(cx, torsoY),
            alpha = alpha,
        )

        // Marv's trailing striped winter scarf!
        if (bandit.identity == BanditIdentity.MARV) {
            val scarfX = cx - dirX * tileSize * 0.24f
            val scarfY = torsoY - dirY * tileSize * 0.24f
            drawLine(
                color = McCallisterCrimson.copy(alpha = alpha),
                start = Offset(cx, torsoY),
                end = Offset(scarfX, scarfY + sin(timeSec * 8f) * 4f),
                strokeWidth = tileSize * 0.11f,
                cap = StrokeCap.Round,
            )
        }

        // Gloved hand holding chrome flashlight pointed down vision cone!
        if (!isDefeated) {
            val handX = cx + dirX * tileSize * 0.32f - dirY * tileSize * 0.12f
            val handY = torsoY + dirY * tileSize * 0.32f + dirX * tileSize * 0.12f
            drawLine(
                color = Color(0xFFB5C4D4).copy(alpha = alpha),
                start = Offset(cx + dirX * tileSize * 0.16f, torsoY + dirY * tileSize * 0.16f),
                end = Offset(handX + dirX * tileSize * 0.12f, handY + dirY * tileSize * 0.12f),
                strokeWidth = tileSize * 0.09f,
                cap = StrokeCap.Round,
            )
            // Flashlight lens bulb glow
            drawCircle(
                color = Color(0xFFFFF4B8),
                radius = tileSize * 0.055f,
                center = Offset(handX + dirX * tileSize * 0.14f, handY + dirY * tileSize * 0.14f),
            )
        }

        // Head
        val headX = cx + dirX * tileSize * 0.05f
        val headY = torsoY - tileSize * 0.10f + dirY * tileSize * 0.05f
        drawCircle(Color(0xFFE7BA9A).copy(alpha = alpha), radius = tileSize * 0.18f, center = Offset(headX, headY))

        if (bandit.identity == BanditIdentity.HARRY) {
            // Iconic knit charcoal beanie
            drawArc(
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF2B313D), Color(0xFF12161E)),
                    startY = headY - tileSize * 0.24f,
                    endY = headY,
                ),
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(headX - tileSize * 0.20f, headY - tileSize * 0.24f),
                size = Size(tileSize * 0.40f, tileSize * 0.30f),
                alpha = alpha,
            )
        } else {
            // Marv's bushy curly brown hair
            val curls = listOf(-0.12f to -0.14f, 0f to -0.18f, 0.12f to -0.14f, -0.15f to -0.05f, 0.15f to -0.05f)
            curls.forEach { (ox, oy) ->
                drawCircle(
                    color = Color(0xFF4F3222).copy(alpha = alpha),
                    radius = tileSize * 0.095f,
                    center = Offset(headX + ox * tileSize, headY + oy * tileSize),
                )
            }
        }

        // Alert status outer rim
        val rimColor = when (bandit.alertState) {
            BanditAlertState.CHASING -> McCallisterCrimson
            BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> HolidayAmber
            BanditAlertState.STUNNED -> HolidayAmber
            BanditAlertState.DEFEATED -> FrostMuted
            else -> Color(0x66FFFFFF)
        }
        drawCircle(rimColor.copy(alpha = alpha), radius = tileSize * 0.34f, center = Offset(cx, torsoY), style = Stroke(width = 2.6f))

        // Feathers clinging when blinded
        if (bandit.blindTimerSec > 0f && !isDefeated) {
            for (i in 0 until 5) {
                val a = timeSec * 4f + i * 1.25f
                drawOval(
                    color = FrostWhite,
                    topLeft = Offset(cx + cos(a) * tileSize * 0.30f - 5f, torsoY + sin(a) * tileSize * 0.30f - 2.5f),
                    size = Size(10f, 5f),
                )
            }
        }

        // Orbiting golden dizzy stars when stunned
        if (isStunned) {
            for (i in 0 until 4) {
                val a = timeSec * 6.5f + i * (PI.toFloat() / 2f)
                drawCircle(
                    color = HolidayAmber,
                    radius = tileSize * 0.075f,
                    center = Offset(cx + cos(a) * tileSize * 0.36f, headY - tileSize * 0.24f + sin(a) * tileSize * 0.11f),
                )
            }
        }

        // Crisp Overhead Grit Bar & Name Badge
        if (!isDefeated) {
            val barW = tileSize * 0.86f
            val barH = (tileSize * 0.11f).coerceAtLeast(5.5f)
            val barX = cx - barW / 2f
            val barY = cy - tileSize * 0.62f
            val hpRatio = (bandit.hp.toFloat() / bandit.maxHp.toFloat()).coerceIn(0f, 1f)

            drawRoundRect(
                color = MidnightNavy.copy(alpha = 0.88f),
                topLeft = Offset(barX - 1.5f, barY - 1.5f),
                size = Size(barW + 3f, barH + 3f),
                cornerRadius = CornerRadius(4f, 4f),
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = if (hpRatio > 0.45f) listOf(McCallisterCrimson, Color(0xFFFF6B6B)) else listOf(HolidayAmber, Color(0xFFFFE082)),
                    startX = barX,
                    endX = barX + barW,
                ),
                topLeft = Offset(barX, barY),
                size = Size(barW * hpRatio, barH),
                cornerRadius = CornerRadius(3f, 3f),
            )

            val alertBadge = when (bandit.alertState) {
                BanditAlertState.CHASING -> "!"
                BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> "?"
                else -> null
            }
            if (alertBadge != null) {
                badgePaint.textSize = (tileSize * 0.38f).coerceIn(18f, 34f)
                badgePaint.color = if (alertBadge == "!") McCallisterCrimson.toArgb() else HolidayAmber.toArgb()
                drawContext.canvas.nativeCanvas.drawText(alertBadge, cx + tileSize * 0.42f, barY + barH, badgePaint)
                badgePaint.color = FrostWhite.toArgb()
            }
        }

        // Comic Speech Bubble with pointer tail
        val speech = bandit.speechText
        if (!speech.isNullOrBlank()) {
            speechPaint.textSize = (tileSize * 0.24f).coerceIn(13f, 22f)
            val textW = speechPaint.measureText(speech)
            val padH = 14f
            val bw = textW + padH * 2f
            val bh = speechPaint.textSize + 16f
            val bx = (cx - bw / 2f).coerceIn(8f, (tileSize * 14f) - bw - 8f)
            val by = (cy - tileSize * 0.96f - bh).coerceAtLeast(8f)

            // Bubble shadow
            drawRoundRect(
                color = Color(0x88000000),
                topLeft = Offset(bx + 2f, by + 3f),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(12f, 12f),
            )
            drawRoundRect(
                color = FrostWhite.copy(alpha = 0.97f),
                topLeft = Offset(bx, by),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(12f, 12f),
            )
            drawRoundRect(
                color = HolidayAmber,
                topLeft = Offset(bx, by),
                size = Size(bw, bh),
                cornerRadius = CornerRadius(12f, 12f),
                style = Stroke(width = 2f),
            )
            drawContext.canvas.nativeCanvas.drawText(
                speech,
                bx + bw / 2f,
                by + bh * 0.68f,
                speechPaint,
            )
        }
    }
}
