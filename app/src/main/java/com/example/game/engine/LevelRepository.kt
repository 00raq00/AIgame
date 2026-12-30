package com.example.game.engine

import com.example.game.model.BanditIdentity
import com.example.game.model.BanditSpawnConfig
import com.example.game.model.GridPos
import com.example.game.model.HidingSpot
import com.example.game.model.HidingSpotType
import com.example.game.model.LevelConfig
import com.example.game.model.LevelTheme
import com.example.game.model.RoomZone
import com.example.game.model.SupplyCrate
import com.example.game.model.TrapType

/**
 * Provides 8 distinct two-story Home Alone campaign locations, each with its own
 * architectural floorplan, staircase layout, room geometry, hiding spots, and visual theme.
 */
object LevelRepository {

    private const val WIDTH = LevelBlueprints.WIDTH
    private const val HEIGHT = LevelBlueprints.HEIGHT

    fun getAllLevels(): List<LevelConfig> = listOf(
        buildLevel1McCallisterHouse(),
        buildLevel2BasementFurnace(),
        buildLevel3WestWingAttic(),
        buildLevel4PlazaHotelSuite(),
        buildLevel5DuncansToyChest(),
        buildLevel6MidnightBlackout(),
        buildLevel7NewYorkBrownstone(),
        buildLevel8GrandHolidayShowdown(),
    )

    fun getLevel(id: Int): LevelConfig =
        getAllLevels().firstOrNull { it.id == id } ?: buildLevel1McCallisterHouse()

    // =========================================================================
    // LEVEL 1: Classic Two-Story McCallister House
    // =========================================================================
    private fun buildLevel1McCallisterHouse(): LevelConfig = LevelConfig(
        id = 1,
        title = "671 Lincoln Blvd",
        subtitle = "The Two-Story McCallister House",
        difficulty = "Tactical Intro",
        briefing = "Harry approaches the Front Door while Marv sneaks toward the Kitchen Back Door. Rig doors, corridors, and the 2F Grand Staircase, then hide inside closets or under beds while they patrol both floors!",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level1Ground(), LevelBlueprints.level1Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(7 to 2, 11 to 2),
        rooms = listOf(
            RoomZone("dining", "DINING ROOM", 0, 2, 2, 5, 4),
            RoomZone("living", "LIVING ROOM", 0, 2, 6, 5, 8),
            RoomZone("foyer", "FOYER & STAIRS", 0, 7, 2, 8, 8),
            RoomZone("kitchen", "KITCHEN", 0, 10, 2, 11, 8),
            RoomZone("master", "MASTER BEDROOM", 1, 2, 2, 5, 4),
            RoomZone("kevin", "KEVIN'S ROOM", 1, 2, 6, 5, 8),
            RoomZone("landing", "UPPER LANDING", 1, 7, 2, 8, 8),
            RoomZone("bath", "UPSTAIRS BATH", 1, 10, 2, 11, 4),
            RoomZone("buzz", "BUZZ'S ROOM", 1, 10, 6, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("closet_dining", "Coat Closet", HidingSpotType.CLOSET, GridPos(2, 2, 0)),
            HidingSpot("tree_living", "Christmas Tree", HidingSpotType.CHRISTMAS_TREE, GridPos(2, 8, 0)),
            HidingSpot("closet_pantry", "Pantry Closet", HidingSpotType.CLOSET, GridPos(11, 8, 0)),
            HidingSpot("bed_master", "Parents' Bed", HidingSpotType.BED, GridPos(2, 2, 1)),
            HidingSpot("closet_master", "Walk-In Closet", HidingSpotType.CLOSET, GridPos(2, 4, 1)),
            HidingSpot("bed_kevin", "Kevin's Bed", HidingSpotType.BED, GridPos(2, 8, 1)),
            HidingSpot("closet_linen", "Linen Closet", HidingSpotType.CLOSET, GridPos(8, 8, 1)),
            HidingSpot("hamper_bath", "Laundry Hamper", HidingSpotType.LAUNDRY_HAMPER, GridPos(10, 2, 1)),
            HidingSpot("closet_buzz", "Buzz's Closet", HidingSpotType.CLOSET, GridPos(11, 8, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_1_1", GridPos(4, 2, 0), 25, "Laundry Iron & Cord", TrapType.LAUNDRY_IRON),
            SupplyCrate("crate_1_2", GridPos(11, 6, 1), 25, "Paint Can & Rope", TrapType.SWINGING_PAINT_CAN),
            SupplyCrate("crate_1_3", GridPos(4, 7, 1), 25, "Box of Lego Bricks", TrapType.LEGO_BRICKS),
            SupplyCrate("crate_1_4", GridPos(10, 6, 0), 25, "BBQ Electric Starter", TrapType.HOT_DOORKNOB),
            SupplyCrate("crate_1_5", GridPos(4, 7, 0), 20, "Holiday Ornament Box", TrapType.GLASS_ORNAMENTS),
        ),
        startingScrap = 175,
        availableTraps = listOf(
            TrapType.LEGO_BRICKS,
            TrapType.SWINGING_PAINT_CAN,
            TrapType.LAUNDRY_IRON,
            TrapType.HOT_DOORKNOB,
            TrapType.MICRO_MACHINES,
            TrapType.GLASS_ORNAMENTS,
            TrapType.TAR_AND_FEATHERS,
            TrapType.GANGSTER_DECOY,
        ),
        kevinStart = GridPos(7, 6, 0),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(7, 9, 0),
                maxHp = 110,
                speedMultiplier = 0.92f,
                patrolWaypoints = listOf(
                    GridPos(7, 7, 0), GridPos(4, 7, 0), GridPos(4, 3, 0), GridPos(7, 3, 0),
                    GridPos(7, 2, 0), GridPos(7, 4, 1), GridPos(4, 3, 1), GridPos(4, 7, 1),
                    GridPos(7, 7, 1), GridPos(7, 2, 1),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(10, 1, 0),
                maxHp = 100,
                speedMultiplier = 0.88f,
                patrolWaypoints = listOf(
                    GridPos(10, 3, 0), GridPos(10, 7, 0), GridPos(8, 7, 0), GridPos(3, 7, 0),
                    GridPos(10, 4, 0), GridPos(11, 2, 0), GridPos(10, 3, 1), GridPos(8, 7, 1),
                    GridPos(10, 7, 1), GridPos(11, 2, 1),
                ),
            ),
        ),
        parTimeSec = 110,
        prepDurationSec = 40,
        theme = LevelTheme.MCCALLISTER_MANSION,
        fireplacePos = 1.62f to 8.5f,
    )

    // =========================================================================
    // LEVEL 2: Basement & Demon Furnace (Cellar + Upstairs Parlor Gallery)
    // =========================================================================
    private fun buildLevel2BasementFurnace(): LevelConfig = LevelConfig(
        id = 2,
        title = "Cellar & Demon Furnace",
        subtitle = "Boiler Room Choke Points",
        difficulty = "Standard",
        briefing = "The Wet Bandits break into the cellar bulkhead and garage side door! Narrow boiler corridors and opposite-corner stairs let you chain Lego Bricks, Falling Laundry Irons, and Blowtorch Doors right beside the glowing furnace.",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level2Ground(), LevelBlueprints.level2Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(3 to 2, 11 to 8),
        rooms = listOf(
            RoomZone("furnace", "DEMON FURNACE", 0, 2, 2, 5, 5),
            RoomZone("boiler", "BOILER HALL", 0, 7, 2, 8, 5),
            RoomZone("laundry", "CELLAR LAUNDRY", 0, 10, 2, 11, 5),
            RoomZone("workshop", "TOOL WORKSHOP", 0, 2, 7, 5, 8),
            RoomZone("storage", "PAINT STORAGE", 0, 7, 7, 11, 8),
            RoomZone("stairwell", "WEST GALLERY", 1, 2, 2, 5, 4),
            RoomZone("parlor", "SUNLIT PARLOR", 1, 2, 6, 5, 8),
            RoomZone("hall2", "UPPER GALLERY", 1, 7, 2, 8, 8),
            RoomZone("study", "DAD'S STUDY", 1, 10, 2, 11, 4),
            RoomZone("pantry2", "SERVICE LANDING", 1, 10, 6, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("l2_boiler_locker", "Boiler Locker", HidingSpotType.CLOSET, GridPos(2, 2, 0)),
            HidingSpot("l2_laundry_hamper", "Laundry Chute", HidingSpotType.LAUNDRY_HAMPER, GridPos(11, 2, 0)),
            HidingSpot("l2_tool_cabinet", "Tool Cabinet", HidingSpotType.CLOSET, GridPos(2, 8, 0)),
            HidingSpot("l2_parlor_bed", "Parlor Daybed", HidingSpotType.BED, GridPos(2, 8, 1)),
            HidingSpot("l2_coat_wardrobe", "Coat Wardrobe", HidingSpotType.CLOSET, GridPos(5, 2, 1)),
            HidingSpot("l2_study_closet", "Study Closet", HidingSpotType.CLOSET, GridPos(10, 2, 1)),
            HidingSpot("l2_upper_hamper", "Linen Hamper", HidingSpotType.LAUNDRY_HAMPER, GridPos(10, 8, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_2_1", GridPos(5, 4, 0), 30, "Propane Blowtorch", TrapType.BLOWTORCH_DOOR),
            SupplyCrate("crate_2_2", GridPos(8, 7, 0), 30, "Paint Can & Rope", TrapType.SWINGING_PAINT_CAN),
            SupplyCrate("crate_2_3", GridPos(3, 7, 1), 30, "Vintage Laundry Iron", TrapType.LAUNDRY_IRON),
            SupplyCrate("crate_2_4", GridPos(10, 4, 1), 30, "Bucket of Lego Bricks", TrapType.LEGO_BRICKS),
        ),
        startingScrap = 170,
        availableTraps = listOf(
            TrapType.LEGO_BRICKS,
            TrapType.LAUNDRY_IRON,
            TrapType.SWINGING_PAINT_CAN,
            TrapType.BLOWTORCH_DOOR,
            TrapType.TAR_AND_FEATHERS,
            TrapType.GLASS_ORNAMENTS,
            TrapType.MICRO_MACHINES,
            TrapType.GANGSTER_DECOY,
        ),
        kevinStart = GridPos(7, 4, 0),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(7, 1, 0),
                maxHp = 130,
                speedMultiplier = 0.96f,
                patrolWaypoints = listOf(
                    GridPos(7, 3, 0), GridPos(4, 3, 0), GridPos(4, 7, 0), GridPos(8, 8, 0),
                    GridPos(11, 8, 0), GridPos(10, 7, 1), GridPos(7, 7, 1), GridPos(4, 7, 1),
                    GridPos(7, 3, 1), GridPos(3, 2, 1),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(12, 5, 0),
                maxHp = 120,
                speedMultiplier = 0.92f,
                patrolWaypoints = listOf(
                    GridPos(10, 5, 0), GridPos(8, 5, 0), GridPos(4, 5, 0), GridPos(3, 2, 0),
                    GridPos(4, 3, 1), GridPos(8, 3, 1), GridPos(11, 4, 1), GridPos(11, 8, 1),
                    GridPos(9, 7, 0),
                ),
            ),
        ),
        parTimeSec = 120,
        prepDurationSec = 38,
        theme = LevelTheme.BASEMENT_WORKSHOP,
        fireplacePos = 1.62f to 4.5f,
    )

    // =========================================================================
    // LEVEL 3: West Wing & Attic Hideout (360° Sunroom Loop + Attic Spine)
    // =========================================================================
    private fun buildLevel3WestWingAttic(): LevelConfig = LevelConfig(
        id = 3,
        title = "West Wing & Attic Hideout",
        subtitle = "Sunroom Loop & Twin Stairway",
        difficulty = "Tactical",
        briefing = "A full perimeter corridor loops around the central glass Sunroom while twin staircases climb directly into the long Attic spine. Kite Harry and Marv around the conservatory loop and drop Paint Cans on both stairheads!",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level3Ground(), LevelBlueprints.level3Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(5 to 2, 8 to 2),
        rooms = listOf(
            RoomZone("north_gal", "NORTH CONSERVATORY", 0, 2, 2, 11, 3),
            RoomZone("sunroom", "CENTRAL SUNROOM", 0, 5, 5, 8, 6),
            RoomZone("west_ver", "WEST VERANDA", 0, 2, 4, 3, 7),
            RoomZone("east_ver", "EAST VERANDA", 0, 10, 4, 11, 7),
            RoomZone("south_prom", "SOUTH PROMENADE", 0, 2, 8, 11, 8),
            RoomZone("w_loft", "WEST STAIR LOFT", 1, 2, 2, 5, 3),
            RoomZone("e_loft", "EAST STAIR LOFT", 1, 8, 2, 11, 3),
            RoomZone("attic_hall", "ATTIC SPINE CORRIDOR", 1, 2, 5, 11, 5),
            RoomZone("w_dormer", "WEST DORMER", 1, 2, 7, 4, 8),
            RoomZone("c_nook", "ATTIC NOOK", 1, 6, 7, 7, 8),
            RoomZone("e_dormer", "EAST DORMER", 1, 9, 7, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("l3_w_closet", "Garden Coat Closet", HidingSpotType.CLOSET, GridPos(2, 2, 0)),
            HidingSpot("l3_sun_tree", "Conservatory Tree", HidingSpotType.CHRISTMAS_TREE, GridPos(8, 5, 0)),
            HidingSpot("l3_e_closet", "Sunroom Cabinet", HidingSpotType.CLOSET, GridPos(11, 2, 0)),
            HidingSpot("l3_trunk", "Attic Cedar Wardrobe", HidingSpotType.CLOSET, GridPos(2, 2, 1)),
            HidingSpot("l3_w_bed", "Third-Floor Cot", HidingSpotType.BED, GridPos(2, 8, 1)),
            HidingSpot("l3_nook_hamper", "Attic Laundry Basket", HidingSpotType.LAUNDRY_HAMPER, GridPos(6, 8, 1)),
            HidingSpot("l3_e_bed", "Guest Attic Bed", HidingSpotType.BED, GridPos(11, 8, 1)),
            HidingSpot("l3_e_closet_up", "Dormer Closet", HidingSpotType.CLOSET, GridPos(11, 3, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_3_1", GridPos(2, 6, 0), 30, "Glass Ornament Crate", TrapType.GLASS_ORNAMENTS),
            SupplyCrate("crate_3_2", GridPos(11, 6, 0), 30, "Lego Toy Tub", TrapType.LEGO_BRICKS),
            SupplyCrate("crate_3_3", GridPos(4, 3, 1), 35, "Attic Laundry Iron", TrapType.LAUNDRY_IRON),
            SupplyCrate("crate_3_4", GridPos(9, 3, 1), 35, "Paint Buckets & Rope", TrapType.SWINGING_PAINT_CAN),
        ),
        startingScrap = 175,
        availableTraps = listOf(
            TrapType.LEGO_BRICKS,
            TrapType.SWINGING_PAINT_CAN,
            TrapType.LAUNDRY_IRON,
            TrapType.HOT_DOORKNOB,
            TrapType.MICRO_MACHINES,
            TrapType.GLASS_ORNAMENTS,
            TrapType.TAR_AND_FEATHERS,
            TrapType.GANGSTER_DECOY,
        ),
        kevinStart = GridPos(7, 5, 0),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(4, 9, 0),
                maxHp = 140,
                speedMultiplier = 1.0f,
                patrolWaypoints = listOf(
                    GridPos(4, 8, 0), GridPos(2, 6, 0), GridPos(3, 3, 0), GridPos(5, 2, 0),
                    GridPos(3, 5, 1), GridPos(3, 7, 1), GridPos(7, 5, 1), GridPos(10, 7, 1),
                    GridPos(8, 2, 1), GridPos(10, 6, 0),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(9, 1, 0),
                maxHp = 135,
                speedMultiplier = 0.96f,
                patrolWaypoints = listOf(
                    GridPos(9, 3, 0), GridPos(10, 6, 0), GridPos(7, 6, 0), GridPos(6, 4, 0),
                    GridPos(8, 2, 0), GridPos(10, 5, 1), GridPos(6, 7, 1), GridPos(3, 5, 1),
                    GridPos(5, 2, 1), GridPos(3, 8, 0),
                ),
            ),
        ),
        parTimeSec = 125,
        prepDurationSec = 38,
        theme = LevelTheme.ATTIC_AND_WING,
        fireplacePos = 1.62f to 5.5f,
    )

    // =========================================================================
    // LEVEL 4: Plaza Hotel Penthouse (Open Ballroom + Central Double Stairs)
    // =========================================================================
    private fun buildLevel4PlazaHotelSuite(): LevelConfig = LevelConfig(
        id = 4,
        title = "Plaza Hotel Penthouse",
        subtitle = "Grand Ballroom & Central Atrium",
        difficulty = "Tactical",
        briefing = "Room service is canceled! The open Plaza Ballroom features marble columns and a grand double staircase right in the center of the floor. Lure the bandits toward the center stairs with Gangster Decoys and spring multi-suite ambushes upstairs!",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level4Ground(), LevelBlueprints.level4Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(6 to 5, 7 to 5),
        rooms = listOf(
            RoomZone("ballroom", "GRAND BALLROOM", 0, 2, 2, 9, 8),
            RoomZone("room_svc", "SERVICE PANTRY", 0, 10, 3, 11, 6),
            RoomZone("nw_suite", "ROYAL WEST SUITE", 1, 2, 2, 4, 4),
            RoomZone("ne_suite", "CENTRAL PARK SUITE", 1, 9, 2, 11, 4),
            RoomZone("mezz", "ATRIUM MEZZANINE", 1, 6, 2, 7, 8),
            RoomZone("sw_suite", "CONCIERGE LOUNGE", 1, 2, 6, 4, 8),
            RoomZone("se_suite", "VIP GUEST SUITE", 1, 9, 6, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("l4_coat_check", "Coat Check Closet", HidingSpotType.CLOSET, GridPos(2, 2, 0)),
            HidingSpot("l4_lobby_tree", "Plaza Holiday Tree", HidingSpotType.CHRISTMAS_TREE, GridPos(11, 8, 0)),
            HidingSpot("l4_bellhop", "Bellhop Wardrobe", HidingSpotType.CLOSET, GridPos(2, 8, 0)),
            HidingSpot("l4_royal_bed", "Royal King Bed", HidingSpotType.BED, GridPos(2, 2, 1)),
            HidingSpot("l4_park_bed", "Penthouse King Bed", HidingSpotType.BED, GridPos(11, 2, 1)),
            HidingSpot("l4_suite_closet", "Suite Wardrobe", HidingSpotType.CLOSET, GridPos(2, 8, 1)),
            HidingSpot("l4_valet_hamper", "Valet Laundry Cart", HidingSpotType.LAUNDRY_HAMPER, GridPos(11, 8, 1)),
            HidingSpot("l4_butler", "Butler Closet", HidingSpotType.CLOSET, GridPos(4, 4, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_4_1", GridPos(7, 2, 0), 35, "Room Service Iron", TrapType.LAUNDRY_IRON),
            SupplyCrate("crate_4_2", GridPos(10, 5, 0), 35, "Gangster VHS & TV", TrapType.GANGSTER_DECOY),
            SupplyCrate("crate_4_3", GridPos(3, 7, 1), 35, "Lego Suitcase", TrapType.LEGO_BRICKS),
            SupplyCrate("crate_4_4", GridPos(10, 7, 1), 40, "Paint Bucket & Cord", TrapType.SWINGING_PAINT_CAN),
        ),
        startingScrap = 185,
        availableTraps = TrapType.entries,
        kevinStart = GridPos(6, 3, 0),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(6, 9, 0),
                maxHp = 150,
                speedMultiplier = 1.02f,
                patrolWaypoints = listOf(
                    GridPos(6, 7, 0), GridPos(3, 5, 0), GridPos(6, 2, 0), GridPos(6, 5, 0),
                    GridPos(6, 3, 1), GridPos(3, 3, 1), GridPos(7, 3, 1), GridPos(10, 3, 1),
                    GridPos(7, 5, 1), GridPos(9, 8, 0),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(12, 3, 0),
                maxHp = 145,
                speedMultiplier = 0.98f,
                patrolWaypoints = listOf(
                    GridPos(10, 4, 0), GridPos(8, 6, 0), GridPos(3, 8, 0), GridPos(7, 5, 0),
                    GridPos(7, 7, 1), GridPos(10, 7, 1), GridPos(6, 7, 1), GridPos(3, 7, 1),
                    GridPos(6, 5, 1), GridPos(10, 2, 0),
                ),
            ),
        ),
        parTimeSec = 130,
        prepDurationSec = 36,
        theme = LevelTheme.PLAZA_HOTEL_SUITE,
        fireplacePos = 1.62f to 5.5f,
    )

    // =========================================================================
    // LEVEL 5: Duncan's Toy Chest (Cross-Aisle Store + East/West Escalators)
    // =========================================================================
    private fun buildLevel5DuncansToyChest(): LevelConfig = LevelConfig(
        id = 5,
        title = "Duncan's Toy Chest",
        subtitle = "Cross-Aisle Toy Store & Mezzanine",
        difficulty = "Hard",
        briefing = "Protect the holiday charity register inside Duncan's Toy Chest! Four toy display islands create cross-aisle ambushes around the giant center Christmas Tree, with twin side escalators leading up to the Toy Mezzanine.",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level5Ground(), LevelBlueprints.level5Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(2 to 5, 11 to 5),
        rooms = listOf(
            RoomZone("aisle_n", "NORTH TOY AISLE", 0, 2, 2, 11, 3),
            RoomZone("showcase", "CENTER TREE PLAZA", 0, 5, 4, 8, 6),
            RoomZone("aisle_s", "SOUTH SHOWCASE", 0, 2, 7, 11, 8),
            RoomZone("stockroom", "TOY STOCKROOM", 1, 2, 2, 5, 3),
            RoomZone("office", "MR. DUNCAN'S OFFICE", 1, 7, 2, 11, 3),
            RoomZone("catwalk", "MEZZANINE CATWALK", 1, 2, 5, 11, 5),
            RoomZone("trains", "MODEL TRAIN ROOM", 1, 2, 7, 5, 8),
            RoomZone("plush", "PLUSH GALLERY", 1, 7, 7, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("l5_giant_tree", "Giant Toy Tree", HidingSpotType.CHRISTMAS_TREE, GridPos(7, 5, 0)),
            HidingSpot("l5_wrap_closet", "Gift Wrap Closet", HidingSpotType.CLOSET, GridPos(2, 2, 0)),
            HidingSpot("l5_toy_bin", "Giant Toy Bin", HidingSpotType.LAUNDRY_HAMPER, GridPos(11, 8, 0)),
            HidingSpot("l5_stock_closet", "Stockroom Cabinet", HidingSpotType.CLOSET, GridPos(2, 2, 1)),
            HidingSpot("l5_office_closet", "Duncan's Wardrobe", HidingSpotType.CLOSET, GridPos(11, 2, 1)),
            HidingSpot("l5_doll_bed", "Display Canopy Bed", HidingSpotType.BED, GridPos(2, 8, 1)),
            HidingSpot("l5_plush_bin", "Plush Toy Hamper", HidingSpotType.LAUNDRY_HAMPER, GridPos(11, 8, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_5_1", GridPos(6, 3, 0), 35, "Giant Lego Set", TrapType.LEGO_BRICKS),
            SupplyCrate("crate_5_2", GridPos(7, 7, 0), 35, "Micro Machines Pack", TrapType.MICRO_MACHINES),
            SupplyCrate("crate_5_3", GridPos(4, 2, 1), 40, "Stockroom Paint Can", TrapType.SWINGING_PAINT_CAN),
            SupplyCrate("crate_5_4", GridPos(9, 7, 1), 40, "Glass Ornaments Box", TrapType.GLASS_ORNAMENTS),
        ),
        startingScrap = 185,
        availableTraps = TrapType.entries,
        kevinStart = GridPos(6, 5, 0),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(7, 9, 0),
                maxHp = 160,
                speedMultiplier = 1.04f,
                patrolWaypoints = listOf(
                    GridPos(7, 7, 0), GridPos(2, 7, 0), GridPos(2, 5, 0), GridPos(5, 5, 1),
                    GridPos(9, 5, 1), GridPos(9, 3, 1), GridPos(4, 3, 1), GridPos(11, 5, 1),
                    GridPos(11, 2, 0), GridPos(6, 3, 0),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(6, 1, 0),
                maxHp = 150,
                speedMultiplier = 1.0f,
                patrolWaypoints = listOf(
                    GridPos(6, 3, 0), GridPos(11, 3, 0), GridPos(11, 5, 0), GridPos(10, 7, 1),
                    GridPos(6, 8, 1), GridPos(4, 7, 1), GridPos(2, 5, 1), GridPos(5, 5, 0),
                    GridPos(9, 8, 0),
                ),
            ),
        ),
        parTimeSec = 135,
        prepDurationSec = 36,
        theme = LevelTheme.DUNCANS_TOY_CHEST,
        fireplacePos = null,
    )

    // =========================================================================
    // LEVEL 6: Midnight Power Outage (Den & Garage + Split-Wing 2F Skybridge)
    // =========================================================================
    private fun buildLevel6MidnightBlackout(): LevelConfig = LevelConfig(
        id = 6,
        title = "Midnight Power Outage",
        subtitle = "Blackout Garage & Skybridge Wing",
        difficulty = "Hard",
        briefing = "A blizzard knocked out the power! Diagonal corner stairs link the Fireplace Den and Garage Bay to a pitch-black 2F Skybridge separating four guest rooms. Watch flashlight cones and turn the dark bridge into a lethal trap corridor!",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level6Ground(), LevelBlueprints.level6Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(2 to 8, 11 to 2),
        rooms = listOf(
            RoomZone("den", "FIREPLACE DEN", 0, 2, 2, 6, 4),
            RoomZone("g_work", "GARAGE WORKSHOP", 0, 8, 2, 11, 4),
            RoomZone("mudhall", "WEST MUDROOM HALL", 0, 2, 6, 7, 8),
            RoomZone("garage", "DOUBLE GARAGE BAY", 0, 9, 6, 11, 8),
            RoomZone("nw_wing", "NW MASTER SUITE", 1, 2, 2, 5, 3),
            RoomZone("ne_wing", "NE GUEST LOFT", 1, 8, 2, 11, 3),
            RoomZone("skybridge", "DARK SKYBRIDGE", 1, 2, 5, 11, 5),
            RoomZone("sw_wing", "SW STAIR ROOM", 1, 2, 7, 5, 8),
            RoomZone("se_wing", "SE ATTIC BEDROOM", 1, 8, 7, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("l6_den_tree", "Den Christmas Tree", HidingSpotType.CHRISTMAS_TREE, GridPos(2, 2, 0)),
            HidingSpot("l6_den_closet", "Den Closet", HidingSpotType.CLOSET, GridPos(6, 2, 0)),
            HidingSpot("l6_garage_locker", "Garage Locker", HidingSpotType.CLOSET, GridPos(11, 8, 0)),
            HidingSpot("l6_mud_hamper", "Mudroom Hamper", HidingSpotType.LAUNDRY_HAMPER, GridPos(6, 8, 0)),
            HidingSpot("l6_nw_bed", "Master Blackout Bed", HidingSpotType.BED, GridPos(2, 2, 1)),
            HidingSpot("l6_se_bed", "Guest Wing Bed", HidingSpotType.BED, GridPos(11, 8, 1)),
            HidingSpot("l6_sw_closet", "Hallway Closet", HidingSpotType.CLOSET, GridPos(5, 7, 1)),
            HidingSpot("l6_ne_closet", "Loft Wardrobe", HidingSpotType.CLOSET, GridPos(8, 2, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_6_1", GridPos(5, 6, 0), 35, "Glue & Feather Fan", TrapType.TAR_AND_FEATHERS),
            SupplyCrate("crate_6_2", GridPos(9, 3, 0), 40, "Garage Blowtorch", TrapType.BLOWTORCH_DOOR),
            SupplyCrate("crate_6_3", GridPos(4, 5, 1), 40, "Skybridge Laundry Iron", TrapType.LAUNDRY_IRON),
            SupplyCrate("crate_6_4", GridPos(9, 5, 1), 40, "Paint Can & Rope", TrapType.SWINGING_PAINT_CAN),
        ),
        startingScrap = 190,
        availableTraps = TrapType.entries,
        kevinStart = GridPos(6, 5, 1),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(10, 9, 0),
                maxHp = 170,
                speedMultiplier = 1.07f,
                patrolWaypoints = listOf(
                    GridPos(10, 7, 0), GridPos(10, 3, 0), GridPos(11, 2, 0), GridPos(10, 5, 1),
                    GridPos(3, 5, 1), GridPos(3, 3, 1), GridPos(3, 7, 1), GridPos(2, 8, 1),
                    GridPos(4, 7, 0), GridPos(4, 3, 0),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(1, 6, 0),
                maxHp = 160,
                speedMultiplier = 1.03f,
                patrolWaypoints = listOf(
                    GridPos(4, 6, 0), GridPos(4, 3, 0), GridPos(9, 3, 0), GridPos(10, 7, 0),
                    GridPos(5, 7, 0), GridPos(2, 8, 0), GridPos(4, 5, 1), GridPos(10, 7, 1),
                    GridPos(10, 3, 1), GridPos(11, 2, 1),
                ),
            ),
        ),
        parTimeSec = 140,
        isNightBlackout = true,
        prepDurationSec = 35,
        theme = LevelTheme.MCCALLISTER_MANSION,
        fireplacePos = 1.62f to 3.5f,
    )

    // =========================================================================
    // LEVEL 7: Uncle Rob's NY Brownstone (S-Curve Demolition Trap Gauntlet)
    // =========================================================================
    private fun buildLevel7NewYorkBrownstone(): LevelConfig = LevelConfig(
        id = 7,
        title = "Uncle Rob's Brownstone",
        subtitle = "Manhattan Demolition Gauntlet",
        difficulty = "Expert",
        briefing = "Welcome to the ultimate Home Alone 2 trap house! Staggered renovation walls carve an S-curve gauntlet from the front stoop to the back fire stairs, topped by an open timber loft built for brutal Lego, Iron, and Paint Can combos.",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level7Ground(), LevelBlueprints.level7Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(7 to 5, 11 to 8),
        rooms = listOf(
            RoomZone("parlor_demo", "PARLOR DEMOLITION", 0, 2, 2, 7, 3),
            RoomZone("stoop_hall", "STOOP GAUNTLET", 0, 2, 5, 7, 8),
            RoomZone("alley_util", "REAR TOOL ALLEY", 0, 9, 2, 11, 8),
            RoomZone("tool_loft", "WEST TOOL LOFT", 1, 2, 2, 5, 4),
            RoomZone("paint_loft", "SCAFFOLDING LOFT", 1, 7, 2, 11, 4),
            RoomZone("bunk_loft", "RENOVATION BUNK", 1, 2, 6, 5, 8),
            RoomZone("fire_landing", "REAR FIRE LANDING", 1, 7, 6, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("l7_front_closet", "Front Tool Closet", HidingSpotType.CLOSET, GridPos(2, 2, 0)),
            HidingSpot("l7_alley_closet", "Alley Supply Locker", HidingSpotType.CLOSET, GridPos(11, 2, 0)),
            HidingSpot("l7_drop_hamper", "Drop-Cloth Bin", HidingSpotType.LAUNDRY_HAMPER, GridPos(2, 8, 0)),
            HidingSpot("l7_loft_closet", "Renovation Wardrobe", HidingSpotType.CLOSET, GridPos(2, 2, 1)),
            HidingSpot("l7_cot_bed", "Contractor Cot", HidingSpotType.BED, GridPos(2, 8, 1)),
            HidingSpot("l7_paint_closet", "Paint Locker", HidingSpotType.CLOSET, GridPos(11, 2, 1)),
            HidingSpot("l7_scaff_hamper", "Scaffolding Hamper", HidingSpotType.LAUNDRY_HAMPER, GridPos(7, 8, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_7_1", GridPos(6, 3, 0), 40, "Lego Bucket", TrapType.LEGO_BRICKS),
            SupplyCrate("crate_7_2", GridPos(10, 5, 0), 40, "Kerosene Blowtorch", TrapType.BLOWTORCH_DOOR),
            SupplyCrate("crate_7_3", GridPos(4, 2, 1), 40, "Heavy Steam Iron", TrapType.LAUNDRY_IRON),
            SupplyCrate("crate_7_4", GridPos(8, 7, 1), 45, "Paint Can & Rope", TrapType.SWINGING_PAINT_CAN),
        ),
        startingScrap = 195,
        availableTraps = TrapType.entries,
        kevinStart = GridPos(6, 7, 0),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(3, 9, 0),
                maxHp = 180,
                speedMultiplier = 1.10f,
                patrolWaypoints = listOf(
                    GridPos(3, 8, 0), GridPos(6, 6, 0), GridPos(7, 5, 0), GridPos(7, 3, 1),
                    GridPos(4, 3, 1), GridPos(4, 7, 1), GridPos(9, 7, 1), GridPos(11, 8, 1),
                    GridPos(10, 5, 0), GridPos(6, 3, 0),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(10, 1, 0),
                maxHp = 170,
                speedMultiplier = 1.06f,
                patrolWaypoints = listOf(
                    GridPos(10, 3, 0), GridPos(10, 6, 0), GridPos(11, 8, 0), GridPos(8, 7, 1),
                    GridPos(10, 4, 1), GridPos(7, 5, 1), GridPos(5, 6, 0), GridPos(3, 6, 0),
                    GridPos(3, 2, 0), GridPos(9, 3, 0),
                ),
            ),
        ),
        parTimeSec = 145,
        prepDurationSec = 36,
        theme = LevelTheme.NEW_YORK_BROWNSTONE,
        fireplacePos = 1.62f to 2.5f,
    )

    // =========================================================================
    // LEVEL 8: Grand Holiday Showdown (3-Staircase Fortress + 2F Command Ring)
    // =========================================================================
    private fun buildLevel8GrandHolidayShowdown(): LevelConfig = LevelConfig(
        id = 8,
        title = "This Is My House!",
        subtitle = "3-Staircase Fortress & Command Ring",
        difficulty = "Master",
        briefing = "The ultimate finale! Three separate staircases link a sprawling Grand Holiday Fortress to a full 2F perimeter command ring encircling the central Holiday Vault. Master all 9 traps and shut down Harry and Marv for good!",
        gridWidth = WIDTH,
        gridHeight = HEIGHT,
        floors = listOf(LevelBlueprints.level8Ground(), LevelBlueprints.level8Upper()),
        stairLinks = LevelBlueprints.stairLinksFor(2 to 2, 7 to 5, 11 to 8),
        rooms = listOf(
            RoomZone("nw_hall", "WEST BANQUET HALL", 0, 2, 2, 5, 3),
            RoomZone("e_kitchen", "GRAND BANQUET KITCHEN", 0, 7, 2, 11, 3),
            RoomZone("atrium", "CENTRAL ATRIUM", 0, 2, 5, 11, 5),
            RoomZone("s_foyer", "GRAND FOYER", 0, 6, 6, 8, 8),
            RoomZone("sw_parlor", "WEST PARLOR", 0, 2, 6, 4, 8),
            RoomZone("se_wing", "EAST GALLERY", 0, 10, 6, 11, 8),
            RoomZone("ring_n", "NORTH COMMAND RING", 1, 2, 2, 11, 2),
            RoomZone("vault", "CENTRAL HOLIDAY VAULT", 1, 5, 4, 8, 6),
            RoomZone("ring_s", "SOUTH COMMAND RING", 1, 2, 8, 11, 8),
        ),
        hidingSpots = listOf(
            HidingSpot("l8_grand_tree", "Grand Atrium Tree", HidingSpotType.CHRISTMAS_TREE, GridPos(2, 6, 0)),
            HidingSpot("l8_kitchen_closet", "Banquet Pantry", HidingSpotType.CLOSET, GridPos(11, 2, 0)),
            HidingSpot("l8_foyer_closet", "Foyer Wardrobe", HidingSpotType.CLOSET, GridPos(2, 8, 0)),
            HidingSpot("l8_silver_closet", "Silver Cabinet", HidingSpotType.CLOSET, GridPos(11, 6, 0)),
            HidingSpot("l8_vault_bed", "Vault Canopy Bed", HidingSpotType.BED, GridPos(5, 4, 1)),
            HidingSpot("l8_vault_closet", "Vault Safe Closet", HidingSpotType.CLOSET, GridPos(8, 6, 1)),
            HidingSpot("l8_sw_closet", "West Ring Wardrobe", HidingSpotType.CLOSET, GridPos(2, 8, 1)),
            HidingSpot("l8_ne_hamper", "East Ring Hamper", HidingSpotType.LAUNDRY_HAMPER, GridPos(11, 2, 1)),
        ),
        supplyCrates = listOf(
            SupplyCrate("crate_8_1", GridPos(3, 3, 0), 40, "Box of Lego Bricks", TrapType.LEGO_BRICKS),
            SupplyCrate("crate_8_2", GridPos(10, 7, 0), 40, "Kitchen Blowtorch", TrapType.BLOWTORCH_DOOR),
            SupplyCrate("crate_8_3", GridPos(6, 2, 1), 45, "Heavy Laundry Iron", TrapType.LAUNDRY_IRON),
            SupplyCrate("crate_8_4", GridPos(6, 8, 1), 45, "Paint Can & Rope", TrapType.SWINGING_PAINT_CAN),
            SupplyCrate("crate_8_5", GridPos(10, 5, 1), 45, "Glue & Feather Fan", TrapType.TAR_AND_FEATHERS),
        ),
        startingScrap = 215,
        availableTraps = TrapType.entries,
        kevinStart = GridPos(6, 5, 1),
        bandits = listOf(
            BanditSpawnConfig(
                id = "harry",
                identity = BanditIdentity.HARRY,
                spawnPos = GridPos(7, 9, 0),
                maxHp = 195,
                speedMultiplier = 1.14f,
                patrolWaypoints = listOf(
                    GridPos(7, 7, 0), GridPos(7, 5, 0), GridPos(6, 5, 1), GridPos(6, 2, 1),
                    GridPos(2, 2, 1), GridPos(4, 3, 0), GridPos(8, 3, 0), GridPos(10, 7, 0),
                    GridPos(11, 8, 0), GridPos(7, 8, 1),
                ),
            ),
            BanditSpawnConfig(
                id = "marv",
                identity = BanditIdentity.MARV,
                spawnPos = GridPos(5, 1, 0),
                maxHp = 185,
                speedMultiplier = 1.10f,
                patrolWaypoints = listOf(
                    GridPos(4, 3, 0), GridPos(2, 2, 0), GridPos(10, 2, 1), GridPos(10, 5, 1),
                    GridPos(7, 5, 1), GridPos(4, 5, 0), GridPos(4, 7, 0), GridPos(10, 7, 0),
                    GridPos(11, 8, 0), GridPos(3, 8, 1),
                ),
            ),
        ),
        parTimeSec = 155,
        prepDurationSec = 40,
        theme = LevelTheme.PLAZA_HOTEL_SUITE,
        fireplacePos = 1.62f to 5.5f,
    )
}
