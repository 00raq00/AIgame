package com.example.game.model

import androidx.compose.ui.graphics.Color
import com.example.game.graphics.FloorDecal
import com.example.game.graphics.Particle
import com.example.ui.theme.EvergreenPine
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.McCallisterCrimson
import com.example.ui.theme.TacticalCyan

enum class FloorLevel(val index: Int, val shortCode: String, val displayName: String) {
    GROUND(0, "1F", "Ground Floor"),
    UPPER(1, "2F", "Upper Floor"),
}

data class GridPos(
    val x: Int,
    val y: Int,
    val floor: Int,
) {
    fun toWorldCenter(): WorldPos = WorldPos(x + 0.5f, y + 0.5f, floor)
}

data class WorldPos(
    val x: Float,
    val y: Float,
    val floor: Int,
) {
    fun toGridPos(): GridPos = GridPos(x.toInt(), y.toInt(), floor)
}

enum class TileType(val walkable: Boolean, val blocksVision: Boolean) {
    EXTERIOR_SNOW(walkable = false, blocksVision = false),
    WALL(walkable = false, blocksVision = true),
    FLOOR_WOOD(walkable = true, blocksVision = false),
    FLOOR_RUG(walkable = true, blocksVision = false),
    FLOOR_KITCHEN(walkable = true, blocksVision = false),
    DOOR_FRONT(walkable = true, blocksVision = false),
    DOOR_BACK(walkable = true, blocksVision = false),
    DOOR_INTERIOR(walkable = true, blocksVision = false),
    WINDOW(walkable = false, blocksVision = false),
    STAIRS_UP(walkable = true, blocksVision = false),
    STAIRS_DOWN(walkable = true, blocksVision = false),
    FURNITURE_BLOCK(walkable = false, blocksVision = true),
}

data class RoomZone(
    val id: String,
    val name: String,
    val floor: Int,
    val minX: Int,
    val minY: Int,
    val maxX: Int,
    val maxY: Int,
)

enum class HidingSpotType(val label: String) {
    CLOSET("Closet"),
    BED("Under Bed"),
    CHRISTMAS_TREE("Christmas Tree"),
    LAUNDRY_HAMPER("Laundry Hamper"),
}

data class HidingSpot(
    val id: String,
    val name: String,
    val type: HidingSpotType,
    val pos: GridPos,
)

enum class TrapPlacementRule(val hint: String) {
    FLOOR_ONLY("Place on any open floor tile"),
    FLOOR_AND_STAIRS("Place on open floors or directly on stairs"),
    DOOR_ONLY("Place on a door frame"),
    UPPER_STAIRS("Place on stairs or upper/lower landing"),
    ANY_WALKABLE("Place on floors, doorways, or landings"),
}

enum class TrapType(
    val id: String,
    val displayName: String,
    val shortName: String,
    val cost: Int,
    val damage: Int,
    val stunSec: Float,
    val slowSec: Float,
    val blindSec: Float,
    val noiseRadius: Float,
    val maxUses: Int,
    val placementRule: TrapPlacementRule,
    val knocksDownstairs: Boolean,
    val isDecoy: Boolean,
    val bonusVs: BanditIdentity?,
    val movieReference: String,
    val description: String,
    val triggerQuip: String,
    val accentColor: Color,
) {
    LEGO_BRICKS(
        id = "lego_bricks",
        displayName = "Lego Bricks",
        shortName = "Lego Bricks",
        cost = 25,
        damage = 24,
        stunSec = 1.6f,
        slowSec = 7.5f,
        blindSec = 0f,
        noiseRadius = 3.8f,
        maxUses = 3,
        placementRule = TrapPlacementRule.FLOOR_AND_STAIRS,
        knocksDownstairs = false,
        isDecoy = false,
        bonusVs = BanditIdentity.MARV,
        movieReference = "Colorful razor-sharp Lego bricks spilled across stairs and hallways",
        description = "Place on floors or STAIRS! Deals sharp pain and heavily slows burglars for 7.5s. Reusable 3x!",
        triggerQuip = "AAAH! LEGO BRICKS!! MY FEET!!",
        accentColor = HolidayAmber,
    ),
    HOT_DOORKNOB(
        id = "hot_doorknob",
        displayName = "Hot Doorknob",
        shortName = "Doorknob",
        cost = 35,
        damage = 38,
        stunSec = 3.2f,
        slowSec = 2.0f,
        blindSec = 0f,
        noiseRadius = 5.5f,
        maxUses = 2,
        placementRule = TrapPlacementRule.DOOR_ONLY,
        knocksDownstairs = false,
        isDecoy = false,
        bonusVs = BanditIdentity.HARRY,
        movieReference = "BBQ starter hung on the front door knob",
        description = "Sears any bandit grabbing the door. Bonus burn damage against Harry!",
        triggerQuip = "AAAH! MY HAND!!",
        accentColor = McCallisterCrimson,
    ),
    MICRO_MACHINES(
        id = "micro_machines",
        displayName = "Micro Machines",
        shortName = "Toy Cars",
        cost = 25,
        damage = 24,
        stunSec = 2.8f,
        slowSec = 1.5f,
        blindSec = 0f,
        noiseRadius = 4.5f,
        maxUses = 2,
        placementRule = TrapPlacementRule.FLOOR_AND_STAIRS,
        knocksDownstairs = false,
        isDecoy = false,
        bonusVs = null,
        movieReference = "Toy cars scattered across the entry foyer",
        description = "Instant wipeout crash! Cheap, reusable, and perfect for chaining combos.",
        triggerQuip = "WHOA—CRASH!!",
        accentColor = HolidayAmber,
    ),
    GLASS_ORNAMENTS(
        id = "glass_ornaments",
        displayName = "Glass Ornaments",
        shortName = "Ornaments",
        cost = 30,
        damage = 28,
        stunSec = 1.8f,
        slowSec = 6.5f,
        blindSec = 0f,
        noiseRadius = 4.0f,
        maxUses = 2,
        placementRule = TrapPlacementRule.FLOOR_ONLY,
        knocksDownstairs = false,
        isDecoy = false,
        bonusVs = BanditIdentity.MARV,
        movieReference = "Shattered Christmas bulbs beneath the living room window",
        description = "Cripples bandit movement speed for 6.5s. Devastating bonus vs barefoot Marv!",
        triggerQuip = "OW! MY FEET!!",
        accentColor = EvergreenPine,
    ),
    SWINGING_PAINT_CAN(
        id = "paint_can",
        displayName = "Swinging Paint Can",
        shortName = "Paint Can",
        cost = 45,
        damage = 46,
        stunSec = 3.8f,
        slowSec = 2.5f,
        blindSec = 0f,
        noiseRadius = 7.0f,
        maxUses = 2,
        placementRule = TrapPlacementRule.UPPER_STAIRS,
        knocksDownstairs = true,
        isDecoy = false,
        bonusVs = null,
        movieReference = "Gallon paint cans swung off the upstairs landing rail",
        description = "Mounted at 2F stairs! Blasts climbing bandits straight back down to 1F!",
        triggerQuip = "CLANG!! LOOK OUT!",
        accentColor = McCallisterCrimson,
    ),
    TAR_AND_FEATHERS(
        id = "tar_feathers",
        displayName = "Glue & Feather Fan",
        shortName = "Feathers",
        cost = 35,
        damage = 22,
        stunSec = 1.6f,
        slowSec = 4.5f,
        blindSec = 6.5f,
        noiseRadius = 4.0f,
        maxUses = 2,
        placementRule = TrapPlacementRule.ANY_WALKABLE,
        knocksDownstairs = false,
        isDecoy = false,
        bonusVs = null,
        movieReference = "Saran wrap glue and pillow feathers blown by a box fan",
        description = "Coats bandits in feathers, shrinking their vision cone by 65% for stealth escapes.",
        triggerQuip = "I CAN'T SEE! FEATHERS!",
        accentColor = TacticalCyan,
    ),
    BLOWTORCH_DOOR(
        id = "blowtorch",
        displayName = "Blowtorch Door",
        shortName = "Blowtorch",
        cost = 50,
        damage = 48,
        stunSec = 3.5f,
        slowSec = 1.5f,
        blindSec = 0f,
        noiseRadius = 6.5f,
        maxUses = 1,
        placementRule = TrapPlacementRule.DOOR_ONLY,
        knocksDownstairs = false,
        isDecoy = false,
        bonusVs = BanditIdentity.HARRY,
        movieReference = "Rigged kitchen back-door blowtorch aimed at Harry's beanie",
        description = "Massive fire burst on door entry! Extra scorching damage to Harry.",
        triggerQuip = "MY HEAD IS ON FIRE!",
        accentColor = HolidayAmber,
    ),
    GANGSTER_DECOY(
        id = "gangster_decoy",
        displayName = "Gangster Movie Lure",
        shortName = "TV Lure",
        cost = 30,
        damage = 0,
        stunSec = 0f,
        slowSec = 0f,
        blindSec = 0f,
        noiseRadius = 11.0f,
        maxUses = 3,
        placementRule = TrapPlacementRule.FLOOR_ONLY,
        knocksDownstairs = false,
        isDecoy = true,
        bonusVs = BanditIdentity.MARV,
        movieReference = "Angels with Filthy Souls blasting on the stereo",
        description = "Tap 'Trigger Lure' to blast audio across both floors, pulling bandits into traps!",
        triggerQuip = "Keep the change!",
        accentColor = TacticalCyan,
    ),
    LAUNDRY_IRON(
        id = "laundry_iron",
        displayName = "Falling Laundry Iron",
        shortName = "Heavy Iron",
        cost = 55,
        damage = 54,
        stunSec = 4.2f,
        slowSec = 3.0f,
        blindSec = 0f,
        noiseRadius = 6.0f,
        maxUses = 1,
        placementRule = TrapPlacementRule.ANY_WALKABLE,
        knocksDownstairs = false,
        isDecoy = false,
        bonusVs = BanditIdentity.MARV,
        movieReference = "Laundry chute iron drop straight onto Marv's face",
        description = "Heavy single-use knockout drop with massive stun and impact damage.",
        triggerQuip = "BONK!! WHO TURNED OUT THE LIGHTS?",
        accentColor = EvergreenPine,
    ),
}

data class PlacedTrap(
    val id: String,
    val type: TrapType,
    val pos: GridPos,
    val remainingUses: Int = type.maxUses,
    val cooldownSec: Float = 0f,
    val triggerFlashSec: Float = 0f,
    val craftedBonus: Boolean = false,
)

data class SupplyCrate(
    val id: String,
    val pos: GridPos,
    val scrapAmount: Int,
    val label: String,
    val craftItem: TrapType? = null,
    val collected: Boolean = false,
)

enum class BanditIdentity(
    val displayName: String,
    val subtitle: String,
    val baseSpeed: Float,
    val visionRange: Float,
    val visionHalfAngleDeg: Float,
    val peripheralHalfAngleDeg: Float,
    val hearingMultiplier: Float,
    val trapMemoryWeight: Float,
) {
    HARRY(
        displayName = "Harry",
        subtitle = "Sharp Leader",
        baseSpeed = 2.05f,
        visionRange = 4.9f,
        visionHalfAngleDeg = 35f,
        peripheralHalfAngleDeg = 64f,
        hearingMultiplier = 1.12f,
        trapMemoryWeight = 7.5f,
    ),
    MARV(
        displayName = "Marv",
        subtitle = "Clumsy Wet Bandit",
        baseSpeed = 1.72f,
        visionRange = 3.9f,
        visionHalfAngleDeg = 31f,
        peripheralHalfAngleDeg = 54f,
        hearingMultiplier = 1.05f,
        trapMemoryWeight = 3.8f,
    ),
}

enum class NoiseSourceType(val priority: Int, val crossesFloors: Boolean) {
    FOOTSTEPS_SPRINT(priority = 1, crossesFloors = false),
    CLOSET_CLICK(priority = 2, crossesFloors = false),
    TRAP_CRAFTING(priority = 2, crossesFloors = false),
    CRATE_SCAVENGE(priority = 2, crossesFloors = false),
    TRAP_TRIGGER(priority = 3, crossesFloors = true),
    PARTNER_CALLOUT(priority = 4, crossesFloors = false),
    TV_LURE(priority = 4, crossesFloors = true),
}

data class AcousticEvent(
    val id: Long,
    val pos: GridPos,
    val radius: Float,
    val source: NoiseSourceType,
    val ageSec: Float = 0f,
    val durationSec: Float = 1.6f,
)

enum class BanditAlertState(val label: String) {
    PATROL("Patrolling"),
    SUSPICIOUS("Suspicious"),
    INVESTIGATING("Investigating"),
    CHASING("Chasing Kevin!"),
    STUNNED("Stunned!"),
    DEFEATED("Knocked Out"),
}

data class BanditState(
    val id: String,
    val identity: BanditIdentity,
    val pos: WorldPos,
    val facingAngleRad: Float,
    val hp: Int,
    val maxHp: Int,
    val alertState: BanditAlertState = BanditAlertState.PATROL,
    val alertMeter: Float = 0f, // 0..1
    val patrolWaypoints: List<GridPos>,
    val patrolIndex: Int = 0,
    val currentPath: List<GridPos> = emptyList(),
    val investigateTarget: GridPos? = null,
    val searchTimerSec: Float = 0f,
    val stunTimerSec: Float = 0f,
    val slowTimerSec: Float = 0f,
    val blindTimerSec: Float = 0f,
    val comboCount: Int = 0,
    val comboWindowSec: Float = 0f,
    val stairCooldownSec: Float = 0f,
    val speechText: String? = null,
    val speechTimerSec: Float = 0f,
    val sawKevinHideSpotId: String? = null,
    // Adaptive Patrol & Tactical AI Memory
    val rememberedTrapTiles: Map<GridPos, Float> = emptyMap(),
    val adaptationLevel: Int = 0,
    val lastHeardNoisePriority: Int = 0,
    val searchSweepBaseAngleRad: Float = facingAngleRad,
    val searchSweepPhase: Float = 0f,
    val partnerCalloutCooldownSec: Float = 0f,
    // Smooth 3D skeletal locomotion kinematics
    val visualFacingRad: Float = facingAngleRad,
    val speedNormalized: Float = 0f,
    val groundSpeedMps: Float = 0f,
    val velX: Float = 0f,
    val velZ: Float = 0f,
    val walkCycleRad: Float = 0f,
    val turnTiltRad: Float = 0f,
    val hitRecoilSec: Float = 0f,
)

data class KevinState(
    val pos: WorldPos,
    val facingAngleRad: Float = 0f,
    val isSneaking: Boolean = false,
    val isSprinting: Boolean = false,
    val hidingSpotId: String? = null,
    val lives: Int = 2,
    val maxLives: Int = 2,
    val invulnerableSec: Float = 0f,
    val movePath: List<GridPos> = emptyList(),
    val stairCooldownSec: Float = 0f,
    val stepNoisePulseSec: Float = 0f,
    // Smooth 3D skeletal locomotion kinematics
    val visualFacingRad: Float = facingAngleRad,
    val speedNormalized: Float = 0f,
    val groundSpeedMps: Float = 0f,
    val velX: Float = 0f,
    val velZ: Float = 0f,
    val walkCycleRad: Float = 0f,
    val turnTiltRad: Float = 0f,
    val crouchBlend: Float = 0f,
)

enum class EffectKind {
    NOISE_RING,
    IMPACT_BURST,
    FIRE_BURST,
    PAINT_SPLASH,
    LURE_WAVE,
    FLOATING_TEXT,
}

data class VisualEffect(
    val id: Long,
    val kind: EffectKind,
    val pos: WorldPos,
    val text: String = "",
    val color: Color = HolidayAmber,
    val ageSec: Float = 0f,
    val durationSec: Float = 1.2f,
    val maxRadius: Float = 2.5f,
)

enum class GamePhase {
    PREP,
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT,
}

enum class CameraMode {
    OVERVIEW,
    THIRD_PERSON,
    FIRST_PERSON,
}

enum class GraphicsQuality(val code: String) {
    STANDARD("standard"),
    ULTRA_4K("ultra_4k");

    companion object {
        fun fromCode(code: String?): GraphicsQuality = when (code) {
            "standard" -> STANDARD
            else -> ULTRA_4K
        }
    }
}

enum class LevelTheme(val label: String) {
    MCCALLISTER_MANSION("Georgian Mansion"),
    BASEMENT_WORKSHOP("Cellar & Furnace"),
    ATTIC_AND_WING("Attic & Sunroom"),
    PLAZA_HOTEL_SUITE("Plaza Penthouse"),
    DUNCANS_TOY_CHEST("Toy Store"),
    NEW_YORK_BROWNSTONE("NY Brownstone"),
}

data class BanditSpawnConfig(
    val id: String,
    val identity: BanditIdentity,
    val spawnPos: GridPos,
    val maxHp: Int,
    val speedMultiplier: Float,
    val patrolWaypoints: List<GridPos>,
)

data class LevelConfig(
    val id: Int,
    val title: String,
    val subtitle: String,
    val difficulty: String,
    val briefing: String,
    val gridWidth: Int,
    val gridHeight: Int,
    val floors: List<List<TileType>>, // index 0 = 1F, index 1 = 2F; row-major y * width + x
    val stairLinks: Map<GridPos, GridPos>, // bidirectional stairs mapping
    val rooms: List<RoomZone>,
    val hidingSpots: List<HidingSpot>,
    val supplyCrates: List<SupplyCrate>,
    val startingScrap: Int,
    val availableTraps: List<TrapType>,
    val kevinStart: GridPos,
    val bandits: List<BanditSpawnConfig>,
    val parTimeSec: Int,
    val isNightBlackout: Boolean = false,
    val prepDurationSec: Int = 35,
    val theme: LevelTheme = LevelTheme.MCCALLISTER_MANSION,
    val fireplacePos: Pair<Float, Float>? = 1.62f to 8.5f,
) {
    fun tileAt(x: Int, y: Int, floor: Int): TileType {
        if (floor !in floors.indices || x !in 0 until gridWidth || y !in 0 until gridHeight) {
            return TileType.EXTERIOR_SNOW
        }
        return floors[floor][y * gridWidth + x]
    }

    fun tileAt(pos: GridPos): TileType = tileAt(pos.x, pos.y, pos.floor)

    fun isWalkable(pos: GridPos): Boolean = tileAt(pos).walkable
}

data class LevelRecord(
    val stars: Int = 0,
    val bestScore: Int = 0,
    val completed: Boolean = false,
)

data class GameUiState(
    val level: LevelConfig,
    val phase: GamePhase = GamePhase.PREP,
    val viewedFloor: Int = FloorLevel.GROUND.index,
    val kevin: KevinState,
    val bandits: List<BanditState>,
    val traps: List<PlacedTrap> = emptyList(),
    val supplyCrates: List<SupplyCrate>,
    val scrap: Int,
    val craftedKits: Map<TrapType, Int> = emptyMap(),
    val selectedTrap: TrapType? = TrapType.HOT_DOORKNOB,
    val score: Int = 0,
    val maxCombo: Int = 0,
    val timesSpotted: Int = 0,
    val trapsTriggered: Int = 0,
    val prepRemainingSec: Float = 35f,
    val elapsedPlaySec: Float = 0f,
    val effects: List<VisualEffect> = emptyList(),
    val nearbyHidingSpot: HidingSpot? = null,
    val nearbyStairTarget: GridPos? = null,
    val hasActiveLure: Boolean = false,
    val patrolPreviews: Map<String, List<GridPos>> = emptyMap(),
    val roomHeatMap: Map<String, Float> = emptyMap(),
    val activeNoiseEvents: List<AcousticEvent> = emptyList(),
    val bannerMessage: String? = null,
    val bannerTimerSec: Float = 0f,
    val soundEnabled: Boolean = true,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.ULTRA_4K,
    val autoFollowCamera: Boolean = false,
    val earnedStars: Int = 0,
    val defeatReason: String = "",
    val particles: List<Particle> = emptyList(),
    val decals: List<FloorDecal> = emptyList(),
    val cameraShakeSec: Float = 0f,
    val cameraCloseUp: Boolean = true,
    val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
    val cameraYawDeg: Float = -18f,
    val cameraPitchDeg: Float = 8f,
    val cameraRightShoulder: Boolean = true,
    val camoIndexPercent: Int = 78,
    val animTimeSec: Float = 0f,
)
