package com.example.game.engine

import com.example.game.model.GridPos
import com.example.game.model.LevelConfig
import com.example.game.model.PlacedTrap
import com.example.game.model.TileType
import com.example.game.model.TrapPlacementRule
import com.example.game.model.TrapType

/**
 * Shared validation rules for trap placement across both Prep and Live Raid phases.
 */
object TrapRules {

    fun isValidTileForTrap(
        level: LevelConfig,
        pos: GridPos,
        trapType: TrapType,
        existingTraps: List<PlacedTrap>,
    ): Boolean {
        if (existingTraps.any { it.pos == pos }) return false
        if (level.hidingSpots.any { it.pos == pos }) return false

        val tile = level.tileAt(pos)
        if (!tile.walkable) return false

        return when (trapType.placementRule) {
            TrapPlacementRule.DOOR_ONLY -> {
                tile == TileType.DOOR_FRONT ||
                    tile == TileType.DOOR_BACK ||
                    tile == TileType.DOOR_INTERIOR
            }
            TrapPlacementRule.FLOOR_ONLY -> {
                tile == TileType.FLOOR_WOOD ||
                    tile == TileType.FLOOR_RUG ||
                    tile == TileType.FLOOR_KITCHEN
            }
            TrapPlacementRule.FLOOR_AND_STAIRS -> {
                tile == TileType.FLOOR_WOOD ||
                    tile == TileType.FLOOR_RUG ||
                    tile == TileType.FLOOR_KITCHEN ||
                    tile == TileType.STAIRS_UP ||
                    tile == TileType.STAIRS_DOWN
            }
            TrapPlacementRule.UPPER_STAIRS -> {
                tile == TileType.STAIRS_UP ||
                    tile == TileType.STAIRS_DOWN ||
                    level.stairLinks.keys.any { st ->
                        st.floor == pos.floor &&
                            (kotlin.math.abs(st.x - pos.x) + kotlin.math.abs(st.y - pos.y)) <= 2
                    }
            }
            TrapPlacementRule.ANY_WALKABLE -> true
        }
    }

    fun getValidTilesForFloor(
        level: LevelConfig,
        floor: Int,
        trapType: TrapType,
        existingTraps: List<PlacedTrap>,
    ): List<GridPos> {
        val valid = ArrayList<GridPos>()
        for (y in 0 until level.gridHeight) {
            for (x in 0 until level.gridWidth) {
                val pos = GridPos(x, y, floor)
                if (isValidTileForTrap(level, pos, trapType, existingTraps)) {
                    valid.add(pos)
                }
            }
        }
        return valid
    }
}
