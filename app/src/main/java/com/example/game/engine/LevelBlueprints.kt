package com.example.game.engine

import com.example.game.model.GridPos
import com.example.game.model.TileType

/**
 * Holds 8 architecturally distinct 14x11 two-story blueprints and stair link helpers
 * so every campaign mission features a unique layout, choke points, and vertical routing.
 */
internal object LevelBlueprints {

    const val WIDTH = 14
    const val HEIGHT = 11

    fun parseFloor(rows: List<String>): List<TileType> {
        require(rows.size == HEIGHT) { "Expected $HEIGHT rows, got ${rows.size}" }
        val result = ArrayList<TileType>(WIDTH * HEIGHT)
        for (row in rows) {
            require(row.length == WIDTH) { "Expected width $WIDTH, got ${row.length} for '$row'" }
            for (ch in row) {
                result.add(
                    when (ch) {
                        '.' -> TileType.EXTERIOR_SNOW
                        '#' -> TileType.WALL
                        '_' -> TileType.FLOOR_WOOD
                        'R' -> TileType.FLOOR_RUG
                        'K' -> TileType.FLOOR_KITCHEN
                        'F' -> TileType.DOOR_FRONT
                        'B' -> TileType.DOOR_BACK
                        'D' -> TileType.DOOR_INTERIOR
                        'W' -> TileType.WINDOW
                        'U' -> TileType.STAIRS_UP
                        'V' -> TileType.STAIRS_DOWN
                        'X' -> TileType.FURNITURE_BLOCK
                        else -> TileType.FLOOR_WOOD
                    },
                )
            }
        }
        return result
    }

    fun stairLinksFor(vararg coords: Pair<Int, Int>): Map<GridPos, GridPos> {
        val links = LinkedHashMap<GridPos, GridPos>(coords.size * 2)
        for ((x, y) in coords) {
            val down = GridPos(x, y, 0)
            val up = GridPos(x, y, 1)
            links[down] = up
            links[up] = down
        }
        return links
    }

    // -------------------------------------------------------------------------
    // LEVEL 1: Classic Two-Story McCallister House — Stairs at (7,2) & (11,2)
    // -------------------------------------------------------------------------
    fun level1Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".#########B##.",
            ".#____#U_#KU#.",
            ".#_X__D__DKK#.",
            ".#____#__#KK#.",
            ".###D##__#KX#.",
            ".WRRRR#__#KK#.",
            ".WRRRRD__DKK#.",
            ".#RRRR#__#KK#.",
            ".######F#####.",
            "..............",
        ),
    )

    fun level1Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#RRRR#V_#_V#.",
            ".#RRRRD__D__#.",
            ".#RRRR#__#__#.",
            ".######__####.",
            ".#____#__#__#.",
            ".W____D__D__#.",
            ".#____#__#__#.",
            ".############.",
            "..............",
        ),
    )

    // -------------------------------------------------------------------------
    // LEVEL 2: Basement & Demon Furnace — Stairs at (3,2) & (11,8)
    // -------------------------------------------------------------------------
    fun level2Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".######B#####.",
            ".#_U__#__#KK#.",
            ".#____D__DKK#.",
            ".#__X_#__#KK#.",
            ".#____#__DKKF.",
            ".###D####D###.",
            ".#____#_____#.",
            ".#____D____U#.",
            ".############.",
            "..............",
        ),
    )

    fun level2Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#_V__#__#__#.",
            ".W____D__D__#.",
            ".#____#__#__#.",
            ".####D#__##D#.",
            ".#RRRR#__#__#.",
            ".WRRRRD__D__#.",
            ".#RRRR#__#_V#.",
            ".############.",
            "..............",
        ),
    )

    // -------------------------------------------------------------------------
    // LEVEL 3: West Wing & Attic Hideout — Twin North Stairs at (5,2) & (8,2)
    // -------------------------------------------------------------------------
    fun level3Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".########B###.",
            ".#___U##U___#.",
            ".W__________W.",
            ".#__##DD##__#.",
            ".#__#RRRR#__#.",
            ".#__DRXRRD__#.",
            ".#__##DD##__#.",
            ".W__________W.",
            ".###F########.",
            "..............",
        ),
    )

    fun level3Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#___V##V___#.",
            ".#____##____#.",
            ".##D######D##.",
            ".W__________W.",
            ".##D##DD##D##.",
            ".#RRR#__#RRR#.",
            ".#RRR#__#RRR#.",
            ".############.",
            "..............",
        ),
    )

    // -------------------------------------------------------------------------
    // LEVEL 4: Plaza Hotel Penthouse — Grand Central Double Stairs (6,5) & (7,5)
    // -------------------------------------------------------------------------
    fun level4Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".####WWWW####.",
            ".#RRRRRRRRRR#.",
            ".#RR#RRRR#RKB.",
            ".#RRRRRRRRKK#.",
            ".#RR__UU__KK#.",
            ".#RRRRRRRRKK#.",
            ".#RRXRRRRXRR#.",
            ".#RRRRRRRRRR#.",
            ".#####F######.",
            "..............",
        ),
    )

    fun level4Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".####WWWW####.",
            ".#RRR#__#RRR#.",
            ".#RRRD__DRRR#.",
            ".#RRR#__#RRR#.",
            ".#####VV#####.",
            ".#___#__#___#.",
            ".#___D__D___#.",
            ".#___#__#___#.",
            ".############.",
            "..............",
        ),
    )

    // -------------------------------------------------------------------------
    // LEVEL 5: Duncan's Toy Chest — Side Escalator Stairs at (2,5) & (11,5)
    // -------------------------------------------------------------------------
    fun level5Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".#####B######.",
            ".#KKKKKKKKKK#.",
            ".#K#XK__KX#K#.",
            ".#KKKRRRRKKK#.",
            ".#U_KRRRRK_U#.",
            ".#KKKRRRRKKK#.",
            ".#K#XK__KX#K#.",
            ".#KKKKKKKKKK#.",
            ".#WWWW#F#WWW#.",
            "..............",
        ),
    )

    fun level5Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#____#_____#.",
            ".#____D_____#.",
            ".##D#####D###.",
            ".#V________V#.",
            ".###D#####D##.",
            ".#RRRR#RRRRR#.",
            ".#RRRRDRRRRR#.",
            ".############.",
            "..............",
        ),
    )

    // -------------------------------------------------------------------------
    // LEVEL 6: Midnight Power Outage — Diagonal Corner Stairs (2,8) & (11,2)
    // -------------------------------------------------------------------------
    fun level6Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#RRRRR#___U#.",
            ".#RRRRRD____#.",
            ".#RRXRR#____#.",
            ".###D#####D##.",
            ".B______#KKK#.",
            ".#______DKKK#.",
            ".#U_____#KKK#.",
            ".#########F##.",
            "..............",
        ),
    )

    fun level6Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#RRRR##___V#.",
            ".#RRRR##____#.",
            ".##D######D##.",
            ".#__________#.",
            ".##D######D##.",
            ".#____##RRRR#.",
            ".#V___##RRRR#.",
            ".############.",
            "..............",
        ),
    )

    // -------------------------------------------------------------------------
    // LEVEL 7: Uncle Rob's NY Brownstone — Zig-Zag Demolition Gauntlet (7,5) & (11,8)
    // -------------------------------------------------------------------------
    fun level7Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".#########B##.",
            ".#______#___#.",
            ".W__X___D___#.",
            ".#____###___#.",
            ".#__#__U#___#.",
            ".#__D___D___#.",
            ".#__#___#X__#.",
            ".#______#__U#.",
            ".##F#########.",
            "..............",
        ),
    )

    fun level7Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#____#_____#.",
            ".W____D__X__#.",
            ".#____#_____#.",
            ".###D##V##D##.",
            ".#RRRR#_____#.",
            ".WRRRRD_____#.",
            ".#RRRR#____V#.",
            ".############.",
            "..............",
        ),
    )

    // -------------------------------------------------------------------------
    // LEVEL 8: Grand Holiday Showdown — 3-Staircase Fortress (2,2), (7,5), (11,8)
    // -------------------------------------------------------------------------
    fun level8Ground(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".####B#######.",
            ".#U___#____K#.",
            ".#____D__X_K#.",
            ".###D###D####.",
            ".WRRRR_U_RRR#.",
            ".WRRR#___#RR#.",
            ".#___D___D__#.",
            ".#___#___#_U#.",
            ".######F#####.",
            "..............",
        ),
    )

    fun level8Upper(): List<TileType> = parseFloor(
        listOf(
            "..............",
            ".############.",
            ".#V_________#.",
            ".#__##DD##__#.",
            ".#__#RRRR#__#.",
            ".#__DRRVRD__#.",
            ".#__#RRRR#__#.",
            ".#__##DD##__#.",
            ".#_________V#.",
            ".############.",
            "..............",
        ),
    )
}
