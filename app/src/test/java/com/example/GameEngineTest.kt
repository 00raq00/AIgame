package com.example

import com.example.game.engine.LevelRepository
import com.example.game.engine.Pathfinder
import com.example.game.engine.TrapRules
import com.example.game.model.GridPos
import com.example.game.model.TrapType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    @Test
    fun allLevelsHaveValidWalkableSpawnsAndMultiFloorPaths() {
        val levels = LevelRepository.getAllLevels()
        assertTrue("Expected 8 campaign levels, found ${levels.size}", levels.size == 8)

        // Every single level must have a genuinely distinct architectural floorplan!
        val distinctBlueprints = levels.map { it.floors }.toSet()
        assertTrue(
            "Expected all 8 levels to have distinct floor layouts, got ${distinctBlueprints.size}",
            distinctBlueprints.size == 8,
        )

        for (level in levels) {
            assertTrue("Kevin start must be walkable in level ${level.id}", level.isWalkable(level.kevinStart))
            assertTrue("Level ${level.id} must have at least 2 staircases", level.stairLinks.size >= 4)
            for ((from, to) in level.stairLinks) {
                assertTrue("Stair link $from must be walkable in level ${level.id}", level.isWalkable(from))
                assertTrue("Stair link $to must be walkable in level ${level.id}", level.isWalkable(to))
                assertTrue("Stair link must connect different floors in level ${level.id}", from.floor != to.floor)
            }
            for (spot in level.hidingSpots) {
                assertTrue("Hiding spot ${spot.id} must be walkable in level ${level.id}", level.isWalkable(spot.pos))
            }
            for (crate in level.supplyCrates) {
                assertTrue("Supply crate ${crate.id} must be walkable in level ${level.id}", level.isWalkable(crate.pos))
            }
            for (bandit in level.bandits) {
                assertTrue("Bandit ${bandit.id} spawn walkable in level ${level.id}", level.isWalkable(bandit.spawnPos))
                var prev = bandit.spawnPos
                for (wp in bandit.patrolWaypoints) {
                    val path = Pathfinder.findPath(level, prev, wp)
                    assertTrue(
                        "Expected A* path in level ${level.id} for ${bandit.id} from $prev to $wp",
                        path.isNotEmpty(),
                    )
                    prev = wp
                }
            }
        }
    }

    @Test
    fun multiFloorPathfinderConnectsGroundFoyerToUpstairsBedrooms() {
        val level1 = LevelRepository.getLevel(1)
        val frontDoor = GridPos(7, 9, 0)
        val kevinBedRoom = GridPos(3, 7, 1)
        val buzzRoom = GridPos(10, 7, 1)

        val pathToKevin = Pathfinder.findPath(level1, frontDoor, kevinBedRoom)
        assertTrue("Harry should find multi-floor path from Front Door to 2F Kevin's Room", pathToKevin.isNotEmpty())
        assertTrue("Path should transition to floor 1", pathToKevin.any { it.floor == 1 })

        val pathToBuzz = Pathfinder.findPath(level1, frontDoor, buzzRoom)
        assertTrue("Bandit should find multi-floor path to Buzz's Room", pathToBuzz.isNotEmpty())
    }

    @Test
    fun lineOfSightBlockedByInteriorWalls() {
        val level1 = LevelRepository.getLevel(1)
        val livingRoom = GridPos(3, 7, 0).toWorldCenter()
        val kitchen = GridPos(10, 7, 0).toWorldCenter()
        val diningRoomBehindWall = GridPos(3, 3, 0).toWorldCenter()

        // Same open doorway corridor across y=7 has sight between living room & foyer
        val foyer = GridPos(7, 7, 0).toWorldCenter()
        assertTrue(Pathfinder.hasLineOfSight(level1, livingRoom, foyer))
        // Wall between Living Room and Dining Room at x=3, y=5 blocks sight
        assertFalse(Pathfinder.hasLineOfSight(level1, livingRoom, diningRoomBehindWall))
        // Different floors never have line of sight
        val upstairs = GridPos(7, 7, 1).toWorldCenter()
        assertFalse(Pathfinder.hasLineOfSight(level1, foyer, upstairs))
        // Across open double doors at y=7 should have sight to kitchen
        assertTrue(Pathfinder.hasLineOfSight(level1, foyer, kitchen))
    }

    @Test
    fun trapPlacementRulesEnforceDoorsStairsAndHidingSpots() {
        val level1 = LevelRepository.getLevel(1)
        val frontDoor = GridPos(7, 9, 0)
        val upperLanding = GridPos(7, 2, 1)
        val coatCloset = GridPos(2, 2, 0)

        assertTrue(TrapRules.isValidTileForTrap(level1, frontDoor, TrapType.HOT_DOORKNOB, emptyList()))
        assertFalse(TrapRules.isValidTileForTrap(level1, upperLanding, TrapType.HOT_DOORKNOB, emptyList()))
        assertTrue(TrapRules.isValidTileForTrap(level1, upperLanding, TrapType.SWINGING_PAINT_CAN, emptyList()))
        assertFalse(TrapRules.isValidTileForTrap(level1, frontDoor, TrapType.SWINGING_PAINT_CAN, emptyList()))
        assertFalse(TrapRules.isValidTileForTrap(level1, coatCloset, TrapType.MICRO_MACHINES, emptyList()))
        // Lego Bricks & Falling Laundry Iron placement rules
        val foyerFloor = GridPos(7, 6, 0)
        assertTrue(TrapRules.isValidTileForTrap(level1, foyerFloor, TrapType.LEGO_BRICKS, emptyList()))
        assertFalse(TrapRules.isValidTileForTrap(level1, frontDoor, TrapType.LEGO_BRICKS, emptyList()))
        assertTrue(TrapRules.isValidTileForTrap(level1, foyerFloor, TrapType.LAUNDRY_IRON, emptyList()))
    }

    @Test
    fun homeAloneSignatureTrapsDealDamageAndSlowAndAreUnlockedFromLevel1() {
        val level1 = LevelRepository.getLevel(1)
        assertTrue(level1.availableTraps.contains(TrapType.LEGO_BRICKS))
        assertTrue(level1.availableTraps.contains(TrapType.LAUNDRY_IRON))
        assertTrue(level1.availableTraps.contains(TrapType.SWINGING_PAINT_CAN))

        assertTrue("Lego Bricks should deal damage", TrapType.LEGO_BRICKS.damage > 0)
        assertTrue("Lego Bricks should strongly slow burglars", TrapType.LEGO_BRICKS.slowSec >= 6f)
        assertTrue("Falling Laundry Iron should deal heavy damage", TrapType.LAUNDRY_IRON.damage >= 50)
        assertTrue("Falling Laundry Iron should slow burglars", TrapType.LAUNDRY_IRON.slowSec > 0f)
        assertTrue("Swinging Paint Can should deal high damage", TrapType.SWINGING_PAINT_CAN.damage >= 40)
        assertTrue("Swinging Paint Can should slow burglars", TrapType.SWINGING_PAINT_CAN.slowSec > 0f)
    }

    @Test
    fun polishGermanAndEnglishLocalizationsCoverAllLevelsTrapsAndCameraModes() {
        val levels = LevelRepository.getAllLevels()
        for (lang in com.example.game.i18n.AppLanguage.entries) {
            assertTrue(com.example.game.i18n.GameStrings.appName(lang).isNotBlank())
            for (mode in com.example.game.model.CameraMode.entries) {
                assertTrue(com.example.game.i18n.GameStrings.cameraModeLabel(lang, mode).isNotBlank())
            }
            for (level in levels) {
                val loc = com.example.game.i18n.LevelContentLocalization.levelText(level, lang)
                assertTrue(loc.title.isNotBlank())
                assertTrue(loc.subtitle.isNotBlank())
                assertTrue(loc.briefing.isNotBlank())
            }
            for (trap in TrapType.entries) {
                val loc = com.example.game.i18n.LevelContentLocalization.trapText(trap, lang)
                assertTrue(loc.displayName.isNotBlank())
                assertTrue(loc.shortName.isNotBlank())
                assertTrue(loc.description.isNotBlank())
            }
        }
        // Verify Polish and German labels differ from English
        assertTrue(
            com.example.game.i18n.GameStrings.cameraModeLabel(
                com.example.game.i18n.AppLanguage.PL,
                com.example.game.model.CameraMode.FIRST_PERSON,
            ) == "Z oczu",
        )
        assertTrue(
            com.example.game.i18n.GameStrings.cameraModeLabel(
                com.example.game.i18n.AppLanguage.DE,
                com.example.game.model.CameraMode.FIRST_PERSON,
            ) == "Ego-Sicht",
        )
    }

    @Test
    fun legoBricksOnStairsAndHouseholdScavengingItemsAreValid() {
        val level1 = LevelRepository.getLevel(1)
        val stairsUp = GridPos(7, 2, 0)
        val stairsDown = GridPos(7, 2, 1)

        // Lego Bricks and Micro Machines can be scattered directly on stairs
        assertTrue(TrapRules.isValidTileForTrap(level1, stairsUp, TrapType.LEGO_BRICKS, emptyList()))
        assertTrue(TrapRules.isValidTileForTrap(level1, stairsDown, TrapType.LEGO_BRICKS, emptyList()))
        assertTrue(TrapRules.isValidTileForTrap(level1, stairsUp, TrapType.MICRO_MACHINES, emptyList()))

        // Level 1 includes scavengable household movie items (iron, paint can, lego)
        val level1CraftItems = level1.supplyCrates.mapNotNull { it.craftItem }
        assertTrue(level1CraftItems.contains(TrapType.LAUNDRY_IRON))
        assertTrue(level1CraftItems.contains(TrapType.SWINGING_PAINT_CAN))
        assertTrue(level1CraftItems.contains(TrapType.LEGO_BRICKS))

        // Every campaign level has walkable household craft items & localized placement hints
        for (level in LevelRepository.getAllLevels()) {
            assertTrue(
                "Level ${level.id} should have scavengable household craft items",
                level.supplyCrates.any { it.craftItem != null },
            )
        }
        for (lang in com.example.game.i18n.AppLanguage.entries) {
            assertTrue(
                com.example.game.i18n.GameStrings.placementHint(
                    lang,
                    com.example.game.model.TrapPlacementRule.FLOOR_AND_STAIRS,
                ).isNotBlank(),
            )
            assertTrue(com.example.game.i18n.GameStrings.craftedKitBadge(lang, 2).isNotBlank())
            assertTrue(com.example.game.i18n.GameStrings.quipHeardCraftOrClick(lang).isNotBlank())
            assertTrue(com.example.game.i18n.GameStrings.quipPartnerCallout(lang, true).isNotBlank())
            assertTrue(com.example.game.i18n.GameStrings.quipAdaptedPatrol(lang, true).isNotBlank())
        }
    }

    @Test
    fun navMeshConnectsMultiFloorAndDetoursAroundRememberedTrapTiles() {
        val level1 = LevelRepository.getLevel(1)
        val start = GridPos(7, 9, 0)
        val upstairsGoal = GridPos(3, 7, 1)

        // Multi-floor NavMesh pathing connects ground foyer to 2F via stair Off-Mesh Links
        val multiFloorPath = com.example.game.engine.TacticalNavMesh.findNavPath(level1, start, upstairsGoal)
        assertTrue("NavMesh should find multi-floor path", multiFloorPath.isNotEmpty())
        assertTrue("NavMesh path should reach upstairs floor", multiFloorPath.any { it.floor == 1 })
        assertTrue("NavMesh path should end at goal", multiFloorPath.last() == upstairsGoal)

        // Same-floor corridor detour: place high trap penalty on the middle tile of open foyer (7, 7, 0)
        val foyerSouth = GridPos(7, 8, 0)
        val foyerNorth = GridPos(7, 6, 0)
        val hazardTile = GridPos(7, 7, 0)
        val penalties = mapOf(hazardTile to 9.5f)
        val safePath = com.example.game.engine.TacticalNavMesh.findNavPath(
            level = level1,
            start = foyerSouth,
            goal = foyerNorth,
            tilePenalties = penalties,
            smoothPath = false,
        )
        assertTrue("NavMesh should still reach goal around hazard", safePath.isNotEmpty())
        assertFalse(
            "Harry's NavMesh should detour around heavily penalized trap tile $hazardTile",
            safePath.contains(hazardTile),
        )
    }

    @Test
    fun banditDualZoneFieldOfViewDistinguishesCorePeripheralWallAndSneak() {
        val level1 = LevelRepository.getLevel(1)
        val harry = com.example.game.model.BanditState(
            id = "harry",
            identity = com.example.game.model.BanditIdentity.HARRY,
            pos = GridPos(3, 7, 0).toWorldCenter(),
            facingAngleRad = 0f, // Facing +X across open Living Room (x=2..5, y=6..8)
            hp = 100,
            maxHp = 100,
            patrolWaypoints = listOf(GridPos(7, 7, 0)),
        )
        val kevinStandingInFront = com.example.game.model.KevinState(
            pos = GridPos(5, 7, 0).toWorldCenter(),
            isSneaking = false,
        )
        val kevinSneakingInFront = kevinStandingInFront.copy(isSneaking = true, crouchBlend = 1f)

        val coreRes = com.example.game.engine.BanditAiBrain.evaluateVision(level1, harry, kevinStandingInFront)
        assertTrue("Kevin directly ahead should be in CORE vision cone", coreRes.zone == com.example.game.engine.VisionZone.CORE)

        val sneakRes = com.example.game.engine.BanditAiBrain.evaluateVision(level1, harry, kevinSneakingInFront)
        assertTrue(
            "Sneaking Kevin should build awareness slower than standing Kevin",
            sneakRes.awarenessRatePerSec < coreRes.awarenessRatePerSec,
        )

        // Place Kevin at ~48 deg off Harry's gaze inside open Living Room (outside 35 deg core, inside 64 deg peripheral)
        val kevinPeripheral = com.example.game.model.KevinState(
            pos = com.example.game.model.WorldPos(harry.pos.x + 1.0f, harry.pos.y + 1.1f, 0),
            isSneaking = false,
        )
        val periphRes = com.example.game.engine.BanditAiBrain.evaluateVision(level1, harry, kevinPeripheral)
        assertTrue(
            "Kevin at ~48 degrees should trigger PERIPHERAL vision zone, got ${periphRes.zone}",
            periphRes.zone == com.example.game.engine.VisionZone.PERIPHERAL,
        )

        // Place Kevin behind Harry (180 degrees)
        val kevinBehind = com.example.game.model.KevinState(
            pos = GridPos(2, 7, 0).toWorldCenter(),
            isSneaking = false,
        )
        val behindRes = com.example.game.engine.BanditAiBrain.evaluateVision(level1, harry, kevinBehind)
        assertTrue("Kevin behind Harry should not be seen", behindRes.zone == com.example.game.engine.VisionZone.NONE)

        // Wall occlusion between Living Room (3, 7, 0) and Dining Room (3, 3, 0)
        val harryFacingNorth = harry.copy(pos = GridPos(3, 7, 0).toWorldCenter(), facingAngleRad = (-kotlin.math.PI / 2.0).toFloat())
        val kevinBehindWall = com.example.game.model.KevinState(pos = GridPos(3, 3, 0).toWorldCenter())
        val wallRes = com.example.game.engine.BanditAiBrain.evaluateVision(level1, harryFacingNorth, kevinBehindWall)
        assertTrue("Solid interior wall should block vision", wallRes.zone == com.example.game.engine.VisionZone.NONE)
    }

    @Test
    fun banditsReactToSoundsWithWallAttenuationAndCrossFloorPropagation() {
        val level1 = LevelRepository.getLevel(1)
        val harry = com.example.game.model.BanditState(
            id = "harry",
            identity = com.example.game.model.BanditIdentity.HARRY,
            pos = GridPos(7, 7, 0).toWorldCenter(),
            facingAngleRad = 0f,
            hp = 100,
            maxHp = 100,
            patrolWaypoints = listOf(GridPos(7, 7, 0)),
        )
        val marvUpstairs = com.example.game.model.BanditState(
            id = "marv",
            identity = com.example.game.model.BanditIdentity.MARV,
            pos = GridPos(7, 4, 1).toWorldCenter(),
            facingAngleRad = 0f,
            hp = 100,
            maxHp = 100,
            patrolWaypoints = listOf(GridPos(7, 4, 1)),
        )
        val allBandits = listOf(harry, marvUpstairs)

        // Open-corridor trap crafting sound near Harry should be heard & produce a NavMesh path
        val nearSound = com.example.game.model.AcousticEvent(
            id = 1L,
            pos = GridPos(9, 7, 0),
            radius = 3.8f,
            source = com.example.game.model.NoiseSourceType.TRAP_CRAFTING,
        )
        val nearReaction = com.example.game.engine.BanditAiBrain.evaluateNoiseResponse(level1, harry, allBandits, nearSound)
        assertTrue("Harry should hear trap crafting in adjacent open corridor", nearReaction.heard)
        assertTrue("Harry should compute a NavMesh investigation path", nearReaction.path.isNotEmpty())

        // Soft footsteps on 1F should NOT cross floors to Marv on 2F
        val softStep = com.example.game.model.AcousticEvent(
            id = 2L,
            pos = GridPos(7, 7, 0),
            radius = 3.2f,
            source = com.example.game.model.NoiseSourceType.FOOTSTEPS_SPRINT,
        )
        val marvStepReaction = com.example.game.engine.BanditAiBrain.evaluateNoiseResponse(level1, marvUpstairs, allBandits, softStep)
        assertFalse("Soft footsteps should not alert bandit on another floor", marvStepReaction.heard)

        // Loud TV Lure on 1F SHOULD alert Marv on 2F and generate a multi-floor stair path
        val tvLure = com.example.game.model.AcousticEvent(
            id = 3L,
            pos = GridPos(7, 7, 0),
            radius = 11.0f,
            source = com.example.game.model.NoiseSourceType.TV_LURE,
        )
        val marvLureReaction = com.example.game.engine.BanditAiBrain.evaluateNoiseResponse(level1, marvUpstairs, allBandits, tvLure)
        assertTrue("TV Lure should cross floors to Marv on 2F", marvLureReaction.heard)
        assertTrue("Marv should route down the stairs to 1F", marvLureReaction.path.any { it.floor == 0 })
    }

    @Test
    fun adaptivePatrolDirectorUpdatesRoutesForHotRoomsAndSplitsHarryAndMarv() {
        val level1 = LevelRepository.getLevel(1)
        val harryCfg = level1.bandits.first { it.identity == com.example.game.model.BanditIdentity.HARRY }
        val marvCfg = level1.bandits.first { it.identity == com.example.game.model.BanditIdentity.MARV }

        val harry = com.example.game.model.BanditState(
            id = harryCfg.id,
            identity = harryCfg.identity,
            pos = harryCfg.spawnPos.toWorldCenter(),
            facingAngleRad = 0f,
            hp = harryCfg.maxHp,
            maxHp = harryCfg.maxHp,
            patrolWaypoints = harryCfg.patrolWaypoints,
        )
        val marv = com.example.game.model.BanditState(
            id = marvCfg.id,
            identity = marvCfg.identity,
            pos = marvCfg.spawnPos.toWorldCenter(),
            facingAngleRad = 0f,
            hp = marvCfg.maxHp,
            maxHp = marvCfg.maxHp,
            patrolWaypoints = marvCfg.patrolWaypoints,
        )

        // Simulate Kevin repeatedly triggering noise & sightings in Living Room and Kitchen
        var heatMap = emptyMap<String, Float>()
        heatMap = com.example.game.engine.BanditAiBrain.recordRoomHeat(level1, heatMap, GridPos(3, 7, 0), 3.6f)
        heatMap = com.example.game.engine.BanditAiBrain.recordRoomHeat(level1, heatMap, GridPos(10, 7, 0), 2.4f)
        assertTrue("Heat map should track both contested rooms", heatMap.size >= 2)

        val (harryAdapted, harryChanged) = com.example.game.engine.BanditAiBrain.adaptPatrolRoute(
            level = level1,
            bandit = harry,
            allBandits = listOf(harry, marv),
            roomHeatMap = heatMap,
        )
        assertTrue("Harry should dynamically adapt patrol waypoints when rooms heat up", harryChanged)
        assertTrue("Adapted route must remain walkable", harryAdapted.all { level1.isWalkable(it) })

        val updatedHarry = harry.copy(patrolWaypoints = harryAdapted)
        val (marvAdapted, marvChanged) = com.example.game.engine.BanditAiBrain.adaptPatrolRoute(
            level = level1,
            bandit = marv,
            allBandits = listOf(updatedHarry, marv),
            roomHeatMap = heatMap,
        )
        assertTrue("Marv should dynamically adapt patrol waypoints as well", marvChanged)
        assertTrue("Marv's adapted route must remain walkable", marvAdapted.all { level1.isWalkable(it) })
        // Harry & Marv should prioritize different first hot checkpoints to split coverage
        assertTrue(
            "Harry and Marv should split first hot-zone checkpoints",
            harryAdapted.first() != marvAdapted.first(),
        )
    }
}
