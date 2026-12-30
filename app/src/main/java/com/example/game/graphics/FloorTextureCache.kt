package com.example.game.graphics

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.game.model.LevelConfig
import com.example.game.model.TileType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-resolution procedural 2.5D architectural renderer that pre-bakes each floor
 * of the McCallister house into a crisp GPU-backed Bitmap texture:
 * - Multi-tone winter snowscape with snowy pines & warm window light spill
 * - Detailed hardwood parquet planks with wood grain & bevel seams
 * - Ornate crimson Persian rugs with golden filigree borders & corner medallions
 * - Glossy checkered kitchen tiles with subtle overhead reflections
 * - Extruded 2.5D brick & wainscoting walls with mortar, crown molding, baseboards & cast ambient occlusion
 * - Carved oak staircases with crimson carpet runners & brass rail posts
 * - Detailed 2.5D dining table with chairs & kitchen granite counter island
 */
object FloorTextureCache {

    private const val TILE_PX = 96f
    private val cache = HashMap<String, Bitmap>()

    fun getOrBakeFloor(level: LevelConfig, floor: Int): Bitmap {
        val key = "${level.id}_$floor"
        return cache.getOrPut(key) { bakeFloorBitmap(level, floor) }
    }

    private fun bakeFloorBitmap(level: LevelConfig, floor: Int): Bitmap {
        val widthPx = (level.gridWidth * TILE_PX).toInt()
        val heightPx = (level.gridHeight * TILE_PX).toInt()
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Moonlit snowy exterior yard with depth gradient & snowdrifts
        drawSnowExterior(c, widthPx.toFloat(), heightPx.toFloat(), floor, paint)

        // 2. Interior Floor Surfaces (parquet wood, ornate rugs, glossy kitchen tiles, stairs, doors)
        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                val tile = level.tileAt(x, y, floor)
                val l = x * TILE_PX
                val t = y * TILE_PX
                when (tile) {
                    TileType.FLOOR_WOOD,
                    TileType.DOOR_FRONT,
                    TileType.DOOR_BACK,
                    TileType.DOOR_INTERIOR,
                    TileType.FURNITURE_BLOCK,
                    -> drawParquetWood(c, l, t, x, y, paint)
                    TileType.FLOOR_RUG -> drawOrnateRugTile(c, level, x, y, floor, l, t, paint)
                    TileType.FLOOR_KITCHEN -> drawGlossyKitchenTile(c, l, t, x, y, paint)
                    TileType.STAIRS_UP, TileType.STAIRS_DOWN -> drawDetailedStairs(c, l, t, tile == TileType.STAIRS_UP, paint)
                    else -> Unit
                }
            }
        }

        // 3. Soft Ambient Occlusion shadows cast by all walls onto adjacent floors!
        drawWallAmbientOcclusion(c, level, floor, paint)

        // 4. Exterior warm window light spill onto the snow outside!
        drawWindowLightSpillOnSnow(c, level, floor, paint)

        // 5. Extruded 2.5D Walls, Windows & Entry Doorways (drawn top-to-bottom for authentic 2.5D overlap!)
        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                val tile = level.tileAt(x, y, floor)
                val l = x * TILE_PX
                val t = y * TILE_PX
                when (tile) {
                    TileType.WALL -> drawExtrudedWall(c, level, x, y, floor, l, t, paint)
                    TileType.WINDOW -> drawGlowingWindowWall(c, l, t, paint)
                    TileType.DOOR_FRONT, TileType.DOOR_BACK -> drawExteriorDoorFrame(c, l, t, tile == TileType.DOOR_FRONT, paint)
                    TileType.DOOR_INTERIOR -> drawInteriorDoorThreshold(c, l, t, paint)
                    TileType.FURNITURE_BLOCK -> drawFurnitureProp(c, l, t, x, y, floor, paint)
                    else -> Unit
                }
            }
        }

        // 6. Living Room Fireplace Hearth on 1F (west wall between windows / south corner)
        if (floor == 0) {
            drawLivingRoomFireplace(c, 1 * TILE_PX, 8 * TILE_PX, paint)
        }

        // 7. Snowy Evergreen Pine Trees framing the exterior yard
        drawExteriorPines(c, level, floor, paint)

        // 8. Architectural Room Blueprint Labels (subtle engraved brass/gold lettering)
        drawRoomLabels(c, level, floor)

        return bmp
    }

    private fun drawSnowExterior(c: Canvas, w: Float, h: Float, floor: Int, paint: Paint) {
        paint.shader = LinearGradient(
            0f,
            0f,
            w,
            h,
            intArrayOf(
                Color.parseColor("#0B1626"),
                Color.parseColor("#13253D"),
                Color.parseColor("#0D1C30"),
            ),
            null,
            Shader.TileMode.CLAMP,
        )
        c.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Subtle snowdrifts
        val rng = Random(100 + floor * 77)
        for (i in 0 until 24) {
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * h
            val rx = 60f + rng.nextFloat() * 140f
            val ry = 28f + rng.nextFloat() * 64f
            paint.shader = RadialGradient(
                sx,
                sy,
                rx,
                Color.argb(38, 180, 215, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP,
            )
            c.drawOval(RectF(sx - rx, sy - ry, sx + rx, sy + ry), paint)
        }
        paint.shader = null

        // Subtle front walkway footprints leading to Front Door (7,9) on Ground Floor
        if (floor == 0) {
            val walkX = 7.5f * TILE_PX
            paint.color = Color.argb(70, 140, 175, 210)
            c.drawRoundRect(
                RectF(walkX - TILE_PX * 0.45f, 9.75f * TILE_PX, walkX + TILE_PX * 0.45f, h),
                12f,
                12f,
                paint,
            )
            // Snowy footsteps approaching front door
            paint.color = Color.argb(120, 20, 35, 55)
            for (step in 0..3) {
                val fy = h - 18f - step * 20f
                val fx = walkX + (if (step % 2 == 0) -12f else 12f)
                c.drawOval(RectF(fx - 5f, fy - 9f, fx + 5f, fy + 9f), paint)
            }
        }
    }

    private fun drawParquetWood(c: Canvas, l: Float, t: Float, gx: Int, gy: Int, paint: Paint) {
        val baseTone = if ((gx + gy) % 2 == 0) Color.parseColor("#6B472D") else Color.parseColor("#644229")
        paint.color = baseTone
        c.drawRect(l, t, l + TILE_PX + 1f, t + TILE_PX + 1f, paint)

        val planks = 4
        val plankH = TILE_PX / planks
        val rng = Random(gx * 31 + gy * 97)
        for (p in 0 until planks) {
            val py = t + p * plankH
            val shade = rng.nextInt(-10, 11)
            paint.color = Color.rgb(
                (106 + shade).coerceIn(0, 255),
                (70 + shade / 2).coerceIn(0, 255),
                (44 + shade / 3).coerceIn(0, 255),
            )
            c.drawRect(l, py, l + TILE_PX, py + plankH, paint)

            // Fine wood grain striations
            paint.color = Color.argb(38, 42, 22, 10)
            paint.strokeWidth = 1.4f
            c.drawLine(l, py + plankH * 0.35f, l + TILE_PX, py + plankH * 0.42f, paint)
            c.drawLine(l, py + plankH * 0.72f, l + TILE_PX, py + plankH * 0.68f, paint)

            // Plank horizontal seam
            paint.color = Color.argb(115, 36, 20, 10)
            paint.strokeWidth = 1.8f
            c.drawLine(l, py, l + TILE_PX, py, paint)

            // Staggered vertical plank joint
            val jointX = l + ((gx * 37 + p * 53) % 72 + 12)
            c.drawLine(jointX, py, jointX, py + plankH, paint)
        }
        // Subtle top gloss highlight on planks
        paint.shader = LinearGradient(
            l,
            t,
            l,
            t + TILE_PX,
            Color.argb(18, 255, 220, 170),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
        c.drawRect(l, t, l + TILE_PX, t + TILE_PX, paint)
        paint.shader = null
    }

    private fun drawOrnateRugTile(
        c: Canvas,
        level: LevelConfig,
        gx: Int,
        gy: Int,
        floor: Int,
        l: Float,
        t: Float,
        paint: Paint,
    ) {
        drawParquetWood(c, l, t, gx, gy, paint)

        val rugLeft = level.tileAt(gx - 1, gy, floor) == TileType.FLOOR_RUG
        val rugRight = level.tileAt(gx + 1, gy, floor) == TileType.FLOOR_RUG
        val rugTop = level.tileAt(gx, gy - 1, floor) == TileType.FLOOR_RUG
        val rugBottom = level.tileAt(gx, gy + 1, floor) == TileType.FLOOR_RUG

        val padL = if (rugLeft) 0f else 8f
        val padR = if (rugRight) 0f else 8f
        val padT = if (rugTop) 0f else 8f
        val padB = if (rugBottom) 0f else 8f

        val rect = RectF(l + padL, t + padT, l + TILE_PX - padR + 0.5f, t + TILE_PX - padB + 0.5f)
        // Rich burgundy-crimson velvet tapestry
        paint.shader = LinearGradient(
            rect.left,
            rect.top,
            rect.right,
            rect.bottom,
            Color.parseColor("#8A2630"),
            Color.parseColor("#6D1B24"),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(rect, paint)
        paint.shader = null

        // Subtle woven tapestry diamonds
        paint.color = Color.argb(42, 245, 195, 95)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f
        val cx = l + TILE_PX / 2f
        val cy = t + TILE_PX / 2f
        val d = TILE_PX * 0.24f
        val diamond = Path().apply {
            moveTo(cx, cy - d)
            lineTo(cx + d, cy)
            lineTo(cx, cy + d)
            lineTo(cx - d, cy)
            close()
        }
        c.drawPath(diamond, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(55, 245, 185, 66)
        c.drawCircle(cx, cy, 4f, paint)

        // Gold filigree border along exposed rug edges
        paint.color = Color.parseColor("#D4A143")
        paint.strokeWidth = 4f
        if (!rugLeft) c.drawLine(rect.left + 6f, rect.top, rect.left + 6f, rect.bottom, paint)
        if (!rugRight) c.drawLine(rect.right - 6f, rect.top, rect.right - 6f, rect.bottom, paint)
        if (!rugTop) c.drawLine(rect.left, rect.top + 6f, rect.right, rect.top + 6f, paint)
        if (!rugBottom) c.drawLine(rect.left, rect.bottom - 6f, rect.right, rect.bottom - 6f, paint)
    }

    private fun drawGlossyKitchenTile(c: Canvas, l: Float, t: Float, gx: Int, gy: Int, paint: Paint) {
        val sub = TILE_PX / 2f
        for (sy in 0..1) {
            for (sx in 0..1) {
                val isLight = ((gx * 2 + sx) + (gy * 2 + sy)) % 2 == 0
                val tl = l + sx * sub
                val tt = t + sy * sub
                paint.shader = LinearGradient(
                    tl,
                    tt,
                    tl + sub,
                    tt + sub,
                    if (isLight) Color.parseColor("#6E7F91") else Color.parseColor("#394859"),
                    if (isLight) Color.parseColor("#5B6B7C") else Color.parseColor("#2E3B4A"),
                    Shader.TileMode.CLAMP,
                )
                c.drawRect(tl, tt, tl + sub + 0.5f, tt + sub + 0.5f, paint)
                paint.shader = null
                // Crisp porcelain bevel highlight
                paint.color = Color.argb(35, 255, 255, 255)
                paint.strokeWidth = 1.5f
                c.drawLine(tl + 1f, tt + 1f, tl + sub - 1f, tt + 1f, paint)
                paint.color = Color.argb(95, 20, 28, 38)
                c.drawRect(tl, tt, tl + sub, tt + sub, Paint(paint).apply { style = Paint.Style.STROKE; strokeWidth = 1.4f })
            }
        }
    }

    private fun drawDetailedStairs(c: Canvas, l: Float, t: Float, isUp: Boolean, paint: Paint) {
        // Oak base
        paint.color = Color.parseColor("#5D3C24")
        c.drawRect(l, t, l + TILE_PX, t + TILE_PX, paint)

        val steps = 6
        val stepH = TILE_PX / steps
        for (i in 0 until steps) {
            val sy = t + i * stepH
            val depthShade = if (isUp) i * 10 else (steps - i) * 10
            paint.color = Color.rgb(
                (118 + depthShade / 2).coerceIn(0, 255),
                (78 + depthShade / 3).coerceIn(0, 255),
                (48 + depthShade / 4).coerceIn(0, 255),
            )
            c.drawRect(l + 4f, sy + 1f, l + TILE_PX - 4f, sy + stepH - 2f, paint)

            // Plush crimson stair carpet runner down the center!
            paint.color = Color.rgb((138 + depthShade / 3).coerceIn(0, 255), 32, 42)
            c.drawRect(l + TILE_PX * 0.22f, sy + 1f, l + TILE_PX * 0.78f, sy + stepH - 2f, paint)

            // Brass carpet stair rod
            paint.color = Color.parseColor("#E3B448")
            paint.strokeWidth = 2f
            c.drawLine(l + TILE_PX * 0.20f, sy + stepH - 2f, l + TILE_PX * 0.80f, sy + stepH - 2f, paint)

            // Step riser shadow
            paint.color = Color.argb(120, 15, 8, 5)
            c.drawRect(l + 4f, sy + stepH - 2f, l + TILE_PX - 4f, sy + stepH, paint)
        }

        // Mahogany side banisters with brass posts
        paint.color = Color.parseColor("#3D2216")
        c.drawRect(l, t, l + 8f, t + TILE_PX, paint)
        c.drawRect(l + TILE_PX - 8f, t, l + TILE_PX, t + TILE_PX, paint)
        paint.color = Color.parseColor("#F5B942")
        c.drawCircle(l + 4f, t + 10f, 5f, paint)
        c.drawCircle(l + TILE_PX - 4f, t + 10f, 5f, paint)
        c.drawCircle(l + 4f, t + TILE_PX - 10f, 5f, paint)
        c.drawCircle(l + TILE_PX - 4f, t + TILE_PX - 10f, 5f, paint)
    }

    private fun drawWallAmbientOcclusion(c: Canvas, level: LevelConfig, floor: Int, paint: Paint) {
        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                if (!level.tileAt(x, y, floor).walkable) continue
                val l = x * TILE_PX
                val t = y * TILE_PX
                val shadowSize = TILE_PX * 0.34f

                // North wall casts deep dramatic 2.5D shadow downward onto floor!
                if (level.tileAt(x, y - 1, floor).blocksVision) {
                    paint.shader = LinearGradient(
                        l,
                        t,
                        l,
                        t + shadowSize * 1.45f,
                        Color.argb(145, 6, 10, 18),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                    c.drawRect(l, t, l + TILE_PX, t + shadowSize * 1.45f, paint)
                }
                // West wall casts soft right shadow
                if (level.tileAt(x - 1, y, floor).blocksVision) {
                    paint.shader = LinearGradient(
                        l,
                        t,
                        l + shadowSize,
                        t,
                        Color.argb(115, 6, 10, 18),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                    c.drawRect(l, t, l + shadowSize, t + TILE_PX, paint)
                }
                // East wall casts subtle left AO
                if (level.tileAt(x + 1, y, floor).blocksVision) {
                    paint.shader = LinearGradient(
                        l + TILE_PX,
                        t,
                        l + TILE_PX - shadowSize * 0.7f,
                        t,
                        Color.argb(85, 6, 10, 18),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                    c.drawRect(l + TILE_PX - shadowSize * 0.7f, t, l + TILE_PX, t + TILE_PX, paint)
                }
                // South wall subtle AO
                if (level.tileAt(x, y + 1, floor).blocksVision) {
                    paint.shader = LinearGradient(
                        l,
                        t + TILE_PX,
                        l,
                        t + TILE_PX - shadowSize * 0.65f,
                        Color.argb(85, 6, 10, 18),
                        Color.TRANSPARENT,
                        Shader.TileMode.CLAMP,
                    )
                    c.drawRect(l, t + TILE_PX - shadowSize * 0.65f, l + TILE_PX, t + TILE_PX, paint)
                }
                paint.shader = null
            }
        }
    }

    private fun drawWindowLightSpillOnSnow(c: Canvas, level: LevelConfig, floor: Int, paint: Paint) {
        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                if (level.tileAt(x, y, floor) != TileType.WINDOW) continue
                val cx = (x - 0.35f) * TILE_PX
                val cy = (y + 0.5f) * TILE_PX
                paint.shader = RadialGradient(
                    cx,
                    cy,
                    TILE_PX * 1.45f,
                    Color.argb(110, 255, 198, 92),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
                c.drawCircle(cx, cy, TILE_PX * 1.45f, paint)
                paint.shader = null
            }
        }
    }

    private fun drawExtrudedWall(
        c: Canvas,
        level: LevelConfig,
        gx: Int,
        gy: Int,
        floor: Int,
        l: Float,
        t: Float,
        paint: Paint,
    ) {
        val southWalkable = level.tileAt(gx, gy + 1, floor).walkable
        val isExterior = gx == 1 || gx == level.gridWidth - 2 || gy == 1 || gy == level.gridHeight - 2

        // Top roof/wall cap (2.5D raised bevel)
        paint.shader = LinearGradient(
            l,
            t,
            l,
            t + TILE_PX,
            if (isExterior) Color.parseColor("#542B2D") else Color.parseColor("#3B2B30"),
            if (isExterior) Color.parseColor("#3A1D20") else Color.parseColor("#2A1F24"),
            Shader.TileMode.CLAMP,
        )
        c.drawRect(l, t, l + TILE_PX + 1f, t + TILE_PX + 1f, paint)
        paint.shader = null

        // Georgian brick masonry pattern on exterior walls
        if (isExterior) {
            paint.color = Color.argb(55, 255, 195, 170)
            paint.strokeWidth = 1.5f
            for (row in 0..3) {
                val by = t + row * (TILE_PX / 4f)
                c.drawLine(l, by, l + TILE_PX, by, paint)
                val offset = if (row % 2 == 0) 0f else TILE_PX * 0.25f
                c.drawLine(l + offset + TILE_PX * 0.25f, by, l + offset + TILE_PX * 0.25f, by + TILE_PX / 4f, paint)
                c.drawLine(l + offset + TILE_PX * 0.75f, by, l + offset + TILE_PX * 0.75f, by + TILE_PX / 4f, paint)
            }
            // Snowy frost cap along exterior northern/outer wall edges
            if (gy == 1) {
                paint.color = Color.argb(185, 226, 240, 255)
                c.drawRoundRect(RectF(l, t, l + TILE_PX, t + 14f), 6f, 6f, paint)
            }
        }

        // 2.5D Front Interior Wall Face (wainscoting + warm wallpaper + baseboard!) when south tile is a room!
        if (southWalkable) {
            val faceTop = t + TILE_PX * 0.46f
            // Classic McCallister emerald/cream holiday wallpaper strip
            paint.color = if (floor == 0) Color.parseColor("#6B3A35") else Color.parseColor("#47536B")
            c.drawRect(l, faceTop, l + TILE_PX + 0.5f, t + TILE_PX * 0.80f, paint)
            // Cream wooden wainscoting lower paneling
            paint.color = Color.parseColor("#C7B49A")
            c.drawRect(l, t + TILE_PX * 0.80f, l + TILE_PX + 0.5f, t + TILE_PX, paint)
            // Crown molding & dark wood baseboard line
            paint.color = Color.parseColor("#E3D4BC")
            paint.strokeWidth = 3f
            c.drawLine(l, faceTop, l + TILE_PX, faceTop, paint)
            paint.color = Color.parseColor("#3E281B")
            paint.strokeWidth = 3.5f
            c.drawLine(l, t + TILE_PX - 2f, l + TILE_PX, t + TILE_PX - 2f, paint)
        } else {
            // Crisp architectural trim highlight on wall top edges
            paint.color = Color.argb(55, 255, 232, 200)
            paint.strokeWidth = 2f
            c.drawLine(l, t + 2f, l + TILE_PX, t + 2f, paint)
        }
    }

    private fun drawGlowingWindowWall(c: Canvas, l: Float, t: Float, paint: Paint) {
        paint.color = Color.parseColor("#4A2528")
        c.drawRect(l, t, l + TILE_PX + 1f, t + TILE_PX + 1f, paint)

        // Warm golden window glass with cream mullions
        val frame = RectF(l + 14f, t + 12f, l + TILE_PX - 14f, t + TILE_PX - 12f)
        paint.shader = RadialGradient(
            frame.centerX(),
            frame.centerY(),
            TILE_PX * 0.5f,
            Color.parseColor("#FFF4C2"),
            Color.parseColor("#F5A623"),
            Shader.TileMode.CLAMP,
        )
        c.drawRoundRect(frame, 6f, 6f, paint)
        paint.shader = null

        paint.color = Color.parseColor("#F0E6D2")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 5f
        c.drawRoundRect(frame, 6f, 6f, paint)
        paint.strokeWidth = 3.5f
        c.drawLine(frame.centerX(), frame.top, frame.centerX(), frame.bottom, paint)
        c.drawLine(frame.left, frame.centerY(), frame.right, frame.centerY(), paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawExteriorDoorFrame(c: Canvas, l: Float, t: Float, isFront: Boolean, paint: Paint) {
        // Festive dark wood door slab + wreath on front door!
        val slab = RectF(l + 6f, t + TILE_PX * 0.28f, l + TILE_PX - 6f, t + TILE_PX * 0.72f)
        paint.color = if (isFront) Color.parseColor("#5C1E22") else Color.parseColor("#4A3426")
        c.drawRoundRect(slab, 6f, 6f, paint)

        paint.color = Color.parseColor("#E3B448")
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f
        c.drawRoundRect(slab, 6f, 6f, paint)
        paint.style = Paint.Style.FILL

        // Brass doorknob
        c.drawCircle(slab.right - 14f, slab.centerY(), 5.5f, paint)

        // Holiday wreath on the iconic Front Door
        if (isFront) {
            paint.color = Color.parseColor("#1F7A4C")
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 7f
            c.drawCircle(slab.centerX(), slab.centerY(), 11f, paint)
            paint.style = Paint.Style.FILL
            paint.color = Color.parseColor("#E64545")
            c.drawCircle(slab.centerX(), slab.centerY() - 10f, 4.5f, paint)
        }
    }

    private fun drawInteriorDoorThreshold(c: Canvas, l: Float, t: Float, paint: Paint) {
        // Warm brass & mahogany doorway threshold strip
        paint.color = Color.parseColor("#8C5834")
        c.drawRect(l + 8f, t + TILE_PX * 0.44f, l + TILE_PX - 8f, t + TILE_PX * 0.56f, paint)
        paint.color = Color.parseColor("#D9B26F")
        c.drawCircle(l + 10f, t + TILE_PX * 0.5f, 4f, paint)
        c.drawCircle(l + TILE_PX - 10f, t + TILE_PX * 0.5f, 4f, paint)
    }

    private fun drawFurnitureProp(c: Canvas, l: Float, t: Float, gx: Int, gy: Int, floor: Int, paint: Paint) {
        // Soft drop shadow
        paint.color = Color.argb(120, 8, 12, 20)
        c.drawRoundRect(RectF(l + 10f, t + 16f, l + TILE_PX - 4f, t + TILE_PX - 2f), 14f, 14f, paint)

        if (floor == 0 && gx >= 9) {
            // Kitchen Granite Counter Island with chopping board & mug
            paint.shader = LinearGradient(
                l,
                t,
                l + TILE_PX,
                t + TILE_PX,
                Color.parseColor("#788696"),
                Color.parseColor("#4F5C6B"),
                Shader.TileMode.CLAMP,
            )
            c.drawRoundRect(RectF(l + 8f, t + 8f, l + TILE_PX - 8f, t + TILE_PX - 10f), 12f, 12f, paint)
            paint.shader = null
            // Butcher block cutting board
            paint.color = Color.parseColor("#B57E4C")
            c.drawRoundRect(RectF(l + 18f, t + 20f, l + 54f, t + 58f), 6f, 6f, paint)
            // Coffee mug
            paint.color = Color.parseColor("#E64545")
            c.drawCircle(l + 70f, t + 36f, 8f, paint)
            paint.color = Color.parseColor("#3B2214")
            c.drawCircle(l + 70f, t + 36f, 5f, paint)
        } else {
            // Ornate McCallister Walnut Dining Table with holiday runner & flickering candles
            paint.shader = LinearGradient(
                l,
                t,
                l + TILE_PX,
                t + TILE_PX,
                Color.parseColor("#6E3F24"),
                Color.parseColor("#462514"),
                Shader.TileMode.CLAMP,
            )
            c.drawRoundRect(RectF(l + 8f, t + 10f, l + TILE_PX - 8f, t + TILE_PX - 12f), 14f, 14f, paint)
            paint.shader = null

            // Crimson holiday table runner
            paint.color = Color.parseColor("#9B2330")
            c.drawRect(l + 12f, t + TILE_PX * 0.36f, l + TILE_PX - 12f, t + TILE_PX * 0.64f, paint)
            // Golden centerpiece plate + candle
            paint.color = Color.parseColor("#E3B448")
            c.drawCircle(l + TILE_PX / 2f, t + TILE_PX / 2f, 11f, paint)
            paint.color = Color.parseColor("#FFF8DC")
            c.drawCircle(l + TILE_PX / 2f, t + TILE_PX / 2f, 5f, paint)
        }
    }

    private fun drawLivingRoomFireplace(c: Canvas, l: Float, t: Float, paint: Paint) {
        // Cozy brick fireplace mantel tucked on the living room west wall
        paint.color = Color.parseColor("#4A2622")
        c.drawRoundRect(RectF(l + TILE_PX * 0.42f, t + 12f, l + TILE_PX, t + TILE_PX - 12f), 8f, 8f, paint)
        paint.color = Color.parseColor("#211210")
        c.drawRoundRect(RectF(l + TILE_PX * 0.58f, t + 22f, l + TILE_PX, t + TILE_PX - 22f), 6f, 6f, paint)
        // Glowing hearth embers
        paint.shader = RadialGradient(
            l + TILE_PX * 0.85f,
            t + TILE_PX * 0.5f,
            26f,
            Color.parseColor("#FFFFA8"),
            Color.parseColor("#E64545"),
            Shader.TileMode.CLAMP,
        )
        c.drawCircle(l + TILE_PX * 0.84f, t + TILE_PX * 0.5f, 16f, paint)
        paint.shader = null
    }

    private fun drawExteriorPines(c: Canvas, level: LevelConfig, floor: Int, paint: Paint) {
        val treePositions = listOf(
            0.48f to 0.52f,
            0.46f to 3.2f,
            0.48f to 9.5f,
            13.52f to 0.52f,
            13.52f to 4.8f,
            13.50f to 9.4f,
            3.2f to 10.48f,
            10.8f to 10.48f,
        )
        for ((tx, ty) in treePositions) {
            val cx = tx * TILE_PX
            val cy = ty * TILE_PX
            val r = TILE_PX * (if (floor == 0) 0.42f else 0.34f)
            // Tree shadow on snow
            paint.color = Color.argb(95, 5, 10, 20)
            c.drawCircle(cx + 8f, cy + 10f, r, paint)
            // Evergreen pine layers
            paint.color = Color.parseColor("#133D2B")
            c.drawCircle(cx, cy, r, paint)
            paint.color = Color.parseColor("#1D593D")
            c.drawCircle(cx - 2f, cy - 2f, r * 0.74f, paint)
            // Snow-dusted pine tips
            paint.color = Color.argb(175, 220, 238, 255)
            for (b in 0 until 6) {
                val ang = b * 1.05f
                c.drawCircle(cx + cos(ang) * r * 0.45f, cy + sin(ang) * r * 0.45f, r * 0.22f, paint)
            }
        }
    }

    private fun drawRoomLabels(c: Canvas, level: LevelConfig, floor: Int) {
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 255, 238, 198)
            textAlign = Paint.Align.CENTER
            textSize = 20f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            setShadowLayer(4f, 0f, 2f, Color.argb(180, 0, 0, 0))
        }
        for (room in level.rooms.filter { it.floor == floor }) {
            val cx = ((room.minX + room.maxX + 1) / 2f) * TILE_PX
            val cy = (room.minY + 0.42f) * TILE_PX
            c.drawText(room.name, cx, cy, labelPaint)
        }
    }
}
