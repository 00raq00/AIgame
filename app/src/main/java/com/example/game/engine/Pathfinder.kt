package com.example.game.engine

import com.example.game.model.GridPos
import com.example.game.model.LevelConfig
import com.example.game.model.WorldPos
import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Multi-floor A* pathfinder and line-of-sight engine for the two-story McCallister house.
 * Handles 4-directional room navigation plus vertical floor transitions across stair portals.
 */
object Pathfinder {

    private data class Node(
        val pos: GridPos,
        val gCost: Float,
        val fCost: Float,
    ) : Comparable<Node> {
        override fun compareTo(other: Node): Int = fCost.compareTo(other.fCost)
    }

    private val cardinals = listOf(
        1 to 0,
        -1 to 0,
        0 to 1,
        0 to -1,
    )

    fun findPath(
        level: LevelConfig,
        start: GridPos,
        goal: GridPos,
        maxVisited: Int = 600,
    ): List<GridPos> {
        if (start == goal) return emptyList()
        if (!level.isWalkable(goal)) return emptyList()

        val open = PriorityQueue<Node>()
        val gScore = HashMap<GridPos, Float>()
        val cameFrom = HashMap<GridPos, GridPos>()
        val closed = HashSet<GridPos>()

        gScore[start] = 0f
        open.add(Node(start, 0f, heuristic(start, goal)))

        var visited = 0
        while (open.isNotEmpty() && visited < maxVisited) {
            val current = open.poll() ?: break
            if (!closed.add(current.pos)) continue
            visited++

            if (current.pos == goal) {
                return reconstructPath(cameFrom, goal)
            }

            val neighbors = buildList {
                for ((dx, dy) in cardinals) {
                    val next = GridPos(current.pos.x + dx, current.pos.y + dy, current.pos.floor)
                    if (level.isWalkable(next)) {
                        add(next to 1f)
                    }
                }
                // Vertical floor transition via linked staircases
                level.stairLinks[current.pos]?.let { linkedStair ->
                    if (level.isWalkable(linkedStair)) {
                        add(linkedStair to 1.6f)
                    }
                }
            }

            for ((neighbor, stepCost) in neighbors) {
                if (neighbor in closed) continue
                val tentativeG = current.gCost + stepCost
                val existingG = gScore[neighbor]
                if (existingG == null || tentativeG < existingG) {
                    cameFrom[neighbor] = current.pos
                    gScore[neighbor] = tentativeG
                    open.add(Node(neighbor, tentativeG, tentativeG + heuristic(neighbor, goal)))
                }
            }
        }
        return emptyList()
    }

    private fun heuristic(a: GridPos, b: GridPos): Float {
        val floorPenalty = if (a.floor != b.floor) 4.0f else 0f
        return abs(a.x - b.x) + abs(a.y - b.y) + floorPenalty
    }

    private fun reconstructPath(cameFrom: Map<GridPos, GridPos>, goal: GridPos): List<GridPos> {
        val path = ArrayList<GridPos>()
        var curr: GridPos? = goal
        while (curr != null && curr in cameFrom) {
            path.add(curr)
            curr = cameFrom[curr]
        }
        path.reverse()
        return path
    }

    /**
     * Checks unobstructed sight between two world coordinates on the same floor.
     * Walls and solid furniture block flashlight vision cones; windows & doors do not.
     */
    fun hasLineOfSight(level: LevelConfig, from: WorldPos, to: WorldPos): Boolean {
        if (from.floor != to.floor) return false
        val dx = to.x - from.x
        val dy = to.y - from.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (dist < 0.05f) return true

        val steps = (dist * 5f).toInt().coerceAtLeast(1)
        for (i in 1 until steps) {
            val t = i.toFloat() / steps.toFloat()
            val sampleX = floor(from.x + dx * t).toInt()
            val sampleY = floor(from.y + dy * t).toInt()
            if (level.tileAt(sampleX, sampleY, from.floor).blocksVision) {
                return false
            }
        }
        return true
    }

    fun distance(a: WorldPos, b: WorldPos): Float {
        if (a.floor != b.floor) return 999f
        return hypot((a.x - b.x).toDouble(), (a.y - b.y).toDouble()).toFloat()
    }
}
