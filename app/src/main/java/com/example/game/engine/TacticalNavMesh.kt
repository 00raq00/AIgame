package com.example.game.engine

import com.example.game.model.GridPos
import com.example.game.model.LevelConfig
import com.example.game.model.TileType
import com.example.game.model.WorldPos
import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Native multi-floor Navigation Mesh & Off-Mesh Link pathfinder for Harry and Marv.
 *
 * Provides NavMeshAgent-grade navigation inside our Android Filament engine:
 * - 8-directional connected navigation graph with strict diagonal corner-clearance checks
 *   so agents never clip wall corners or furniture.
 * - Bidirectional vertical Off-Mesh Links across multi-story staircases.
 * - Dynamic NavMesh area cost penalties (e.g., remembered trap tiles, congested partner tiles)
 *   enabling bandits to adaptively route around known hazards during a match.
 * - Line-of-sight corridor smoothing (string-pulling) for natural fluid trajectories.
 */
object TacticalNavMesh {

    private data class NavNode(
        val pos: GridPos,
        val gCost: Float,
        val fCost: Float,
    ) : Comparable<NavNode> {
        override fun compareTo(other: NavNode): Int = fCost.compareTo(other.fCost)
    }

    private data class StepDir(val dx: Int, val dy: Int, val baseCost: Float, val diagonal: Boolean)

    private val directions = listOf(
        StepDir(1, 0, 1.0f, false),
        StepDir(-1, 0, 1.0f, false),
        StepDir(0, 1, 1.0f, false),
        StepDir(0, -1, 1.0f, false),
        StepDir(1, 1, 1.414f, true),
        StepDir(1, -1, 1.414f, true),
        StepDir(-1, 1, 1.414f, true),
        StepDir(-1, -1, 1.414f, true),
    )

    /**
     * Computes a multi-floor NavMesh path from [start] to [goal] respecting dynamic per-tile
     * area penalties (such as remembered traps or partner avoidance) and optionally smoothing
     * straight-line walkable segments on the same floor.
     */
    fun findNavPath(
        level: LevelConfig,
        start: GridPos,
        goal: GridPos,
        tilePenalties: Map<GridPos, Float> = emptyMap(),
        allowDiagonals: Boolean = true,
        smoothPath: Boolean = true,
        maxVisited: Int = 750,
    ): List<GridPos> {
        if (start == goal) return emptyList()
        if (!level.isWalkable(goal)) return emptyList()

        val open = PriorityQueue<NavNode>()
        val gScore = HashMap<GridPos, Float>(128)
        val cameFrom = HashMap<GridPos, GridPos>(128)
        val closed = HashSet<GridPos>(128)

        gScore[start] = 0f
        open.add(NavNode(start, 0f, heuristic(start, goal)))

        var visited = 0
        while (open.isNotEmpty() && visited < maxVisited) {
            val current = open.poll() ?: break
            if (!closed.add(current.pos)) continue
            visited++

            if (current.pos == goal) {
                val raw = reconstructPath(cameFrom, goal)
                return if (smoothPath && tilePenalties.isEmpty()) {
                    smoothCorridorPath(level, start, raw)
                } else if (smoothPath) {
                    smoothCorridorPathAvoidingPenalties(level, start, raw, tilePenalties)
                } else {
                    raw
                }
            }

            for (dir in directions) {
                if (dir.diagonal && !allowDiagonals) continue
                val nx = current.pos.x + dir.dx
                val ny = current.pos.y + dir.dy
                val next = GridPos(nx, ny, current.pos.floor)
                if (!level.isWalkable(next)) continue

                // Prevent corner-cutting on diagonals: both adjacent cardinal cells must be walkable
                if (dir.diagonal) {
                    val adjX = GridPos(current.pos.x + dir.dx, current.pos.y, current.pos.floor)
                    val adjY = GridPos(current.pos.x, current.pos.y + dir.dy, current.pos.floor)
                    if (!level.isWalkable(adjX) || !level.isWalkable(adjY)) continue
                }

                if (next in closed) continue
                val penalty = tilePenalties[next] ?: 0f
                val stepCost = dir.baseCost + penalty
                val tentativeG = current.gCost + stepCost
                val existingG = gScore[next]
                if (existingG == null || tentativeG < existingG) {
                    cameFrom[next] = current.pos
                    gScore[next] = tentativeG
                    open.add(NavNode(next, tentativeG, tentativeG + heuristic(next, goal)))
                }
            }

            // Vertical Off-Mesh Link via linked staircases
            level.stairLinks[current.pos]?.let { linkedStair ->
                if (level.isWalkable(linkedStair) && linkedStair !in closed) {
                    val stairPenalty = tilePenalties[linkedStair] ?: 0f
                    val tentativeG = current.gCost + 1.55f + stairPenalty
                    val existingG = gScore[linkedStair]
                    if (existingG == null || tentativeG < existingG) {
                        cameFrom[linkedStair] = current.pos
                        gScore[linkedStair] = tentativeG
                        open.add(NavNode(linkedStair, tentativeG, tentativeG + heuristic(linkedStair, goal)))
                    }
                }
            }
        }
        return emptyList()
    }

    /**
     * Finds the nearest walkable NavMesh tile to [desired] on the same floor, useful when an
     * acoustic event or chase target falls near a wall or furniture edge.
     */
    fun sampleNearestWalkable(level: LevelConfig, desired: GridPos, maxRadius: Int = 3): GridPos? {
        if (level.isWalkable(desired)) return desired
        for (r in 1..maxRadius) {
            var best: GridPos? = null
            var bestDist = Float.MAX_VALUE
            for (dy in -r..r) {
                for (dx in -r..r) {
                    if (abs(dx) != r && abs(dy) != r) continue
                    val candidate = GridPos(desired.x + dx, desired.y + dy, desired.floor)
                    if (level.isWalkable(candidate)) {
                        val d = hypot(dx.toDouble(), dy.toDouble()).toFloat()
                        if (d < bestDist) {
                            bestDist = d
                            best = candidate
                        }
                    }
                }
            }
            if (best != null) return best
        }
        return null
    }

    /**
     * Counts how many solid walls / blocking partitions lie along the acoustic ray between two points
     * on the same floor so sound propagation naturally attenuates through walls.
     */
    fun countWallAttenuation(level: LevelConfig, from: WorldPos, to: WorldPos): Int {
        if (from.floor != to.floor) return 3
        val dx = to.x - from.x
        val dy = to.y - from.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (dist < 0.25f) return 0

        val steps = (dist * 4f).toInt().coerceAtLeast(2)
        var wallsHit = 0
        var lastTile: GridPos? = null
        for (i in 1 until steps) {
            val t = i.toFloat() / steps.toFloat()
            val gx = floor(from.x + dx * t).toInt()
            val gy = floor(from.y + dy * t).toInt()
            val gp = GridPos(gx, gy, from.floor)
            if (gp == lastTile) continue
            lastTile = gp
            val tile = level.tileAt(gx, gy, from.floor)
            if (tile == TileType.WALL || tile == TileType.FURNITURE_BLOCK) {
                wallsHit++
            }
        }
        return wallsHit
    }

    /**
     * Checks whether an agent of collision radius 0.28 can walk cleanly in a straight line
     * between two tiles on the same floor without scraping walls or furniture.
     */
    fun hasWalkableCorridor(
        level: LevelConfig,
        from: GridPos,
        to: GridPos,
        tilePenalties: Map<GridPos, Float> = emptyMap(),
    ): Boolean {
        if (from.floor != to.floor) return false
        val startW = from.toWorldCenter()
        val endW = to.toWorldCenter()
        val dx = endW.x - startW.x
        val dy = endW.y - startW.y
        val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat()
        if (dist < 0.2f) return true

        val steps = (dist * 5f).toInt().coerceAtLeast(2)
        val margin = 0.28f
        for (i in 1 until steps) {
            val t = i.toFloat() / steps.toFloat()
            val sx = startW.x + dx * t
            val sy = startW.y + dy * t
            // Verify agent clearance box around the straight corridor ray
            if (!level.tileAt(floor(sx - margin).toInt(), floor(sy - margin).toInt(), from.floor).walkable ||
                !level.tileAt(floor(sx + margin).toInt(), floor(sy - margin).toInt(), from.floor).walkable ||
                !level.tileAt(floor(sx - margin).toInt(), floor(sy + margin).toInt(), from.floor).walkable ||
                !level.tileAt(floor(sx + margin).toInt(), floor(sy + margin).toInt(), from.floor).walkable
            ) {
                return false
            }
            if (tilePenalties.isNotEmpty()) {
                val gp = GridPos(floor(sx).toInt(), floor(sy).toInt(), from.floor)
                if ((tilePenalties[gp] ?: 0f) > 1.5f) return false
            }
        }
        return true
    }

    private fun smoothCorridorPath(level: LevelConfig, start: GridPos, raw: List<GridPos>): List<GridPos> {
        return smoothCorridorPathAvoidingPenalties(level, start, raw, emptyMap())
    }

    private fun smoothCorridorPathAvoidingPenalties(
        level: LevelConfig,
        start: GridPos,
        raw: List<GridPos>,
        tilePenalties: Map<GridPos, Float>,
    ): List<GridPos> {
        if (raw.size <= 2) return raw
        val result = ArrayList<GridPos>(raw.size)
        var anchor = start
        var idx = 0
        while (idx < raw.size) {
            val curr = raw[idx]
            // Never smooth across a staircase floor transition — preserve both stair endpoints
            if (curr.floor != anchor.floor || level.stairLinks.containsKey(curr)) {
                result.add(curr)
                anchor = curr
                idx++
                continue
            }
            var furthest = idx
            var probe = idx + 1
            while (probe < raw.size) {
                val candidate = raw[probe]
                if (candidate.floor != anchor.floor || level.stairLinks.containsKey(candidate)) break
                if (hasWalkableCorridor(level, anchor, candidate, tilePenalties)) {
                    furthest = probe
                    probe++
                } else {
                    break
                }
            }
            val chosen = raw[furthest]
            result.add(chosen)
            anchor = chosen
            idx = furthest + 1
        }
        return result
    }

    private fun heuristic(a: GridPos, b: GridPos): Float {
        val dx = abs(a.x - b.x)
        val dy = abs(a.y - b.y)
        // Octile distance heuristic for 8-directional NavMesh A*
        val octile = maxOf(dx, dy) + 0.414f * minOf(dx, dy)
        val floorPenalty = if (a.floor != b.floor) 4.0f else 0f
        return octile + floorPenalty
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
}
