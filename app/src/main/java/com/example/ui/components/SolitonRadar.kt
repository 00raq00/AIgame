package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.i18n.GameStrings
import com.example.game.i18n.LocalAppLanguage
import com.example.game.model.BanditAlertState
import com.example.game.model.GameUiState
import com.example.game.model.TileType
import com.example.ui.theme.FrostWhite
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.RadarBg
import com.example.ui.theme.RadarBorder
import com.example.ui.theme.RadarConeAlert
import com.example.ui.theme.RadarConeSafe
import com.example.ui.theme.RadarConeWarn
import com.example.ui.theme.RadarGridLine
import com.example.ui.theme.RadarWallFill
import com.example.ui.theme.RadarWallStroke
import com.example.ui.theme.TacticalCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Metal Gear Solid–Inspired Live SOLITON TACTICAL RADAR:
 * Renders real-time floor blueprint walls, scanning radar grid, Kevin's facing vector,
 * armed trap markers, and live intruder vision cones that shift from phosphor emerald (PATROL)
 * to caution amber (CAUTION) to jamming crimson (ALERT).
 */
@Composable
fun SolitonRadar(
    state: GameUiState,
    modifier: Modifier = Modifier,
) {
    val lang = LocalAppLanguage.current
    val floor = state.viewedFloor
    val floorBandits = state.bandits.filter {
        it.pos.floor == floor && it.alertState != BanditAlertState.DEFEATED
    }
    val anyChasing = state.bandits.any { it.alertState == BanditAlertState.CHASING }
    val anyCaution = state.bandits.any {
        it.alertState == BanditAlertState.SUSPICIOUS || it.alertState == BanditAlertState.INVESTIGATING
    }

    val statusColor = when {
        anyChasing -> McCallisterCrimson
        anyCaution -> HolidayAmber
        else -> com.example.ui.theme.MgsOliveKhaki
    }
    val statusLabel = when {
        anyChasing -> GameStrings.radarAlert(lang)
        anyCaution -> GameStrings.radarCaution(lang)
        else -> GameStrings.radarTitle(lang, floor)
    }
    val pulseOn = ((state.animTimeSec * 4.5f).toInt() % 2) == 0

    Surface(
        color = RadarBg.copy(alpha = 0.68f),
        shape = CutCornerShape(topStart = 5.dp, bottomEnd = 5.dp),
        border = BorderStroke(
            width = if (anyChasing && pulseOn) 1.4.dp else 0.8.dp,
            color = if (anyChasing) McCallisterCrimson else if (anyCaution) HolidayAmber else RadarBorder.copy(alpha = 0.72f),
        ),
        modifier = modifier
            .width(96.dp)
            .testTag("soliton_radar_widget"),
    ) {
        Column {
            // Minimalist MGS4 Status Header Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(statusColor.copy(alpha = if (anyChasing) 0.34f else 0.14f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 8.sp,
                        letterSpacing = 0.6.sp,
                    ),
                    color = if (anyChasing) FrostWhite else statusColor,
                    maxLines = 1,
                )
                Text(
                    text = if (anyChasing) "99.9" else GameStrings.radarLive(lang),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 7.sp,
                    ),
                    color = statusColor.copy(alpha = 0.90f),
                    maxLines = 1,
                )
            }

            // Real-Time Tactical Radar Scope Canvas
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(3.dp),
            ) {
                val gw = state.level.gridWidth.coerceAtLeast(1)
                val gh = state.level.gridHeight.coerceAtLeast(1)
                val cellW = size.width / gw.toFloat()
                val cellH = size.height / gh.toFloat()
                val cell = minOf(cellW, cellH)
                val offX = (size.width - gw * cell) * 0.5f
                val offY = (size.height - gh * cell) * 0.5f

                // 1. Phosphor tactical radar coordinate grid
                val gridStep = cell * 2f
                var gx = offX
                while (gx <= offX + gw * cell + 0.5f) {
                    drawLine(RadarGridLine, Offset(gx, offY), Offset(gx, offY + gh * cell), strokeWidth = 1f)
                    gx += gridStep
                }
                var gy = offY
                while (gy <= offY + gh * cell + 0.5f) {
                    drawLine(RadarGridLine, Offset(offX, gy), Offset(offX + gw * cell, gy), strokeWidth = 1f)
                    gy += gridStep
                }

                // 2. Floor architecture walls & stairs
                val wallFill = if (anyChasing) McCallisterCrimson.copy(alpha = 0.36f) else RadarWallFill
                val wallEdge = if (anyChasing) McCallisterCrimson.copy(alpha = 0.78f) else RadarWallStroke
                for (y in 0 until gh) {
                    for (x in 0 until gw) {
                        val tile = state.level.tileAt(x, y, floor)
                        val rx = offX + x * cell
                        val ry = offY + y * cell
                        when (tile) {
                            TileType.WALL, TileType.WINDOW, TileType.DOOR_FRONT, TileType.DOOR_BACK -> {
                                drawRect(wallFill, Offset(rx, ry), Size(cell, cell))
                                drawRect(wallEdge, Offset(rx, ry), Size(cell, cell), style = Stroke(width = 0.8f))
                            }
                            TileType.STAIRS_UP, TileType.STAIRS_DOWN -> {
                                drawRect(HolidayAmber.copy(alpha = 0.45f), Offset(rx + 1f, ry + 1f), Size(cell - 2f, cell - 2f))
                            }
                            else -> Unit
                        }
                    }
                }

                // 3. Armed trap tactical diamond markers
                for (trap in state.traps) {
                    if (trap.pos.floor != floor) continue
                    val tx = offX + (trap.pos.x + 0.5f) * cell
                    val ty = offY + (trap.pos.y + 0.5f) * cell
                    val r = cell * 0.34f
                    val diamond = Path().apply {
                        moveTo(tx, ty - r)
                        lineTo(tx + r, ty)
                        lineTo(tx, ty + r)
                        lineTo(tx - r, ty)
                        close()
                    }
                    drawPath(diamond, color = HolidayAmber.copy(alpha = 0.85f))
                }

                // 3b. Live acoustic propagation ripples (footsteps, trap crafting, impacts, TV lures)
                for (noise in state.activeNoiseEvents) {
                    if (noise.pos.floor != floor && !noise.source.crossesFloors) continue
                    val progress = (noise.ageSec / noise.durationSec.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                    val nx = offX + (noise.pos.x + 0.5f) * cell
                    val ny = offY + (noise.pos.y + 0.5f) * cell
                    val maxR = (noise.radius * cell * 0.85f).coerceAtMost(size.width * 0.55f)
                    val currR = (maxR * (0.2f + 0.8f * progress)).coerceAtLeast(2.5f)
                    val ringColor = when (noise.source) {
                        com.example.game.model.NoiseSourceType.TV_LURE -> TacticalCyan
                        com.example.game.model.NoiseSourceType.PARTNER_CALLOUT,
                        com.example.game.model.NoiseSourceType.TRAP_TRIGGER,
                        -> McCallisterCrimson
                        else -> HolidayAmber
                    }
                    drawCircle(
                        color = ringColor.copy(alpha = (1f - progress) * 0.72f),
                        radius = currR,
                        center = Offset(nx, ny),
                        style = Stroke(width = 1.2f),
                    )
                }

                // 4. Live Intruder Dual-Zone Vision Cones (Peripheral + Core) & Blips
                for (bandit in floorBandits) {
                    val bx = offX + bandit.pos.x * cell
                    val by = offY + bandit.pos.y * cell
                    val facing = bandit.visualFacingRad
                    val blindFactor = if (bandit.blindTimerSec > 0f) 0.35f else 1f
                    val blackoutFactor = if (state.level.isNightBlackout) 0.85f else 1f
                    val coneLen = bandit.identity.visionRange * blindFactor * blackoutFactor * cell
                    val coreHalfFov = (bandit.identity.visionHalfAngleDeg * PI / 180.0).toFloat()
                    val peripheralHalfFov = (bandit.identity.peripheralHalfAngleDeg * PI / 180.0).toFloat()

                    if (bandit.alertState != BanditAlertState.STUNNED) {
                        val coneColor = when (bandit.alertState) {
                            BanditAlertState.CHASING -> RadarConeAlert
                            BanditAlertState.SUSPICIOUS, BanditAlertState.INVESTIGATING -> RadarConeWarn
                            else -> RadarConeSafe
                        }
                        // Wider peripheral awareness wedge
                        val peripheralLen = coneLen * 0.76f
                        val peripheralPath = Path().apply {
                            moveTo(bx, by)
                            val steps = 8
                            for (i in 0..steps) {
                                val a = facing - peripheralHalfFov + (2f * peripheralHalfFov) * (i.toFloat() / steps)
                                lineTo(bx + cos(a) * peripheralLen, by + sin(a) * peripheralLen)
                            }
                            close()
                        }
                        drawPath(peripheralPath, color = coneColor.copy(alpha = coneColor.alpha * 0.38f))

                        // Sharp core vision cone
                        val conePath = Path().apply {
                            moveTo(bx, by)
                            val steps = 8
                            for (i in 0..steps) {
                                val a = facing - coreHalfFov + (2f * coreHalfFov) * (i.toFloat() / steps)
                                lineTo(bx + cos(a) * coneLen, by + sin(a) * coneLen)
                            }
                            close()
                        }
                        drawPath(conePath, color = coneColor)
                    }

                    // Intruder solid crimson blip
                    drawCircle(
                        color = if (bandit.alertState == BanditAlertState.STUNNED) HolidayAmber else McCallisterCrimson,
                        radius = (cell * 0.38f).coerceAtLeast(3.2f),
                        center = Offset(bx, by),
                    )
                }

                // 5. Kevin's Live Tactical Position & Directional Arrow
                if (state.kevin.pos.floor == floor) {
                    val kx = offX + state.kevin.pos.x * cell
                    val ky = offY + state.kevin.pos.y * cell
                    val dir = state.kevin.visualFacingRad
                    val r = (cell * 0.44f).coerceAtLeast(3.8f)
                    val tip = Offset(kx + cos(dir) * r * 1.45f, ky + sin(dir) * r * 1.45f)
                    val left = Offset(kx + cos(dir + 2.4f) * r, ky + sin(dir + 2.4f) * r)
                    val right = Offset(kx + cos(dir - 2.4f) * r, ky + sin(dir - 2.4f) * r)
                    val arrow = Path().apply {
                        moveTo(tip.x, tip.y)
                        lineTo(left.x, left.y)
                        lineTo(right.x, right.y)
                        close()
                    }
                    drawPath(
                        arrow,
                        color = if (state.kevin.hidingSpotId != null) TacticalCyan else FrostWhite,
                    )
                }

                // 6. Animated phosphor scanline sweep (or crimson jamming static during ALERT)
                val scanY = offY + ((state.animTimeSec * 0.35f) % 1f) * (gh * cell)
                drawLine(
                    color = statusColor.copy(alpha = 0.42f),
                    start = Offset(offX, scanY),
                    end = Offset(offX + gw * cell, scanY),
                    strokeWidth = 1.4f,
                )
            }
        }
    }
}
