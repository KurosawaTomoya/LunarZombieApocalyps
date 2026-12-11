package com.lunarzombieapocalyps.rules;

import com.lunarzombieapocalyps.config.PluginConfig;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ApocalypseRuleEngineTest {

    private ApocalypseRuleEngine engine;

    @BeforeEach
    void setUp() {
        engine = new ApocalypseRuleEngine(PluginConfig.defaults());
    }

    @Test
    void piglinPlacesOnlyNetherrackWithinConfiguredHeight() {
        for (boolean baby : new boolean[]{false, true}) {
            assertTrue(engine.canPlaceBlock(ZombieVariant.ZOMBIFIED_PIGLIN, baby,
                    Material.AIR, Material.NETHERRACK, 60, 3.0, false).allowed());
            assertFalse(engine.canPlaceBlock(ZombieVariant.ZOMBIFIED_PIGLIN, baby,
                    Material.AIR, Material.NETHERRACK, 61, 3.0, false).allowed());
            for (Material material : new Material[]{Material.COBBLESTONE, Material.STONE, Material.TORCH}) {
                assertFalse(engine.canPlaceBlock(ZombieVariant.ZOMBIFIED_PIGLIN, baby,
                        Material.AIR, material, 60, 2.0, false).allowed());
                assertFalse(engine.canBreakBlock(ZombieVariant.ZOMBIFIED_PIGLIN, baby,
                        material, 60, 2.0, false, false).allowed());
            }
        }
    }

    @Test
    @DisplayName("Standard diggers (ZOMBIE, HUSK, DROWNED) can dig at Y<=60 and are denied at Y=61")
    void standardDigBoundaryY60vsY61() {
        for (ZombieVariant variant : Set.of(ZombieVariant.ZOMBIE, ZombieVariant.HUSK, ZombieVariant.DROWNED)) {
            RuleDecision atY60 = engine.canBreakBlock(variant, false, Material.STONE, 60, 2.0, false, false);
            assertTrue(atY60.allowed(), () -> variant + " should dig STONE at Y=60");
            assertEquals(RuleDecision.Reason.ALLOWED_STANDARD_DIG, atY60.reason());

            RuleDecision belowY60 = engine.canBreakBlock(variant, false, Material.DEEPSLATE, -32, 2.5, false, false);
            assertTrue(belowY60.allowed(), () -> variant + " should dig DEEPSLATE at Y=-32");

            RuleDecision atY61 = engine.canBreakBlock(variant, false, Material.STONE, 61, 2.0, false, false);
            assertFalse(atY61.allowed(), () -> variant + " must NOT dig STONE at Y=61");
            assertEquals(RuleDecision.Reason.DENIED_ABOVE_STANDARD_DIG_Y, atY61.reason());
        }
    }

    @Test
    @DisplayName("Baby zombies inherit exact parent variant digging, placing, and Y rules")
    void babyInheritanceMatchesParentRules() {
        // Baby ZOMBIE, HUSK, DROWNED -> Y <= 60
        for (ZombieVariant variant : Set.of(ZombieVariant.ZOMBIE, ZombieVariant.HUSK, ZombieVariant.DROWNED)) {
            assertTrue(engine.canBreakBlock(variant, true, Material.OAK_PLANKS, 60, 2.0, false, false).allowed());
            assertFalse(engine.canBreakBlock(variant, true, Material.OAK_PLANKS, 61, 2.0, false, false).allowed());
            assertTrue(engine.canPlaceBlock(variant, true, Material.AIR, Material.COBBLESTONE, 50, 2.0, false).allowed());
        }

        // Baby ZOMBIFIED_PIGLIN -> netherrack blocks only
        assertTrue(engine.canBreakBlock(ZombieVariant.ZOMBIFIED_PIGLIN, true, Material.NETHERRACK, 90, 2.0, false, false).allowed());
        assertFalse(engine.canBreakBlock(ZombieVariant.ZOMBIFIED_PIGLIN, true, Material.STONE, 40, 2.0, false, false).allowed());
        assertTrue(engine.canPlaceBlock(ZombieVariant.ZOMBIFIED_PIGLIN, true, Material.AIR, Material.NETHERRACK, 40, 2.0, false).allowed());

        // Baby ZOMBIE_VILLAGER -> break & place at ANY height
        assertTrue(engine.canBreakBlock(ZombieVariant.ZOMBIE_VILLAGER, true, Material.STONE, 140, 2.0, false, false).allowed());
        assertTrue(engine.canPlaceBlock(ZombieVariant.ZOMBIE_VILLAGER, true, Material.AIR, Material.COBBLESTONE, 140, 2.0, false).allowed());
    }

    @Test
    @DisplayName("Zombified piglin can dig ONLY netherrack (never broadened to other blocks)")
    void piglinNetherrackOnlyRule() {
        RuleDecision netherrackLow = engine.canBreakBlock(ZombieVariant.ZOMBIFIED_PIGLIN, false, Material.NETHERRACK, 30, 2.0, false, false);
        assertTrue(netherrackLow.allowed());
        assertEquals(RuleDecision.Reason.ALLOWED_PIGLIN_NETHERRACK, netherrackLow.reason());

        RuleDecision netherrackHigh = engine.canBreakBlock(ZombieVariant.ZOMBIFIED_PIGLIN, false, Material.NETHERRACK, 110, 2.0, false, false);
        assertTrue(netherrackHigh.allowed());

        for (Material nonNetherrack : Set.of(Material.STONE, Material.DIRT, Material.NETHER_BRICKS, Material.SOUL_SAND, Material.BASALT, Material.OBSIDIAN)) {
            RuleDecision decision = engine.canBreakBlock(ZombieVariant.ZOMBIFIED_PIGLIN, false, nonNetherrack, 30, 2.0, false, false);
            assertFalse(decision.allowed(), () -> "Piglin must not dig " + nonNetherrack);
            assertEquals(RuleDecision.Reason.DENIED_PIGLIN_NON_NETHERRACK, decision.reason());
        }
    }

    @Test
    @DisplayName("Zombie villager can break and place blocks at ANY height, distinct from ordinary zombies")
    void zombieVillagerAnyHeightBreakAndPlace() {
        for (int y : new int[]{-60, 0, 60, 61, 128, 300}) {
            RuleDecision breakDec = engine.canBreakBlock(ZombieVariant.ZOMBIE_VILLAGER, false, Material.OAK_PLANKS, y, 2.5, false, false);
            assertTrue(breakDec.allowed(), () -> "Villager should break at Y=" + y);
            assertEquals(RuleDecision.Reason.ALLOWED_VILLAGER_ANY_HEIGHT_BREAK, breakDec.reason());

            RuleDecision placeDec = engine.canPlaceBlock(ZombieVariant.ZOMBIE_VILLAGER, false, Material.AIR, Material.COBBLESTONE, y, 2.5, false);
            assertTrue(placeDec.allowed(), () -> "Villager should place at Y=" + y);
            assertEquals(RuleDecision.Reason.ALLOWED_VILLAGER_ANY_HEIGHT_PLACE, placeDec.reason());
        }

        // Non-villagers cannot place above the configured ceiling.
        for (ZombieVariant nonVillager : Set.of(ZombieVariant.ZOMBIE, ZombieVariant.HUSK, ZombieVariant.DROWNED, ZombieVariant.ZOMBIFIED_PIGLIN)) {
            RuleDecision placeDec = engine.canPlaceBlock(nonVillager, false, Material.AIR, Material.COBBLESTONE, 61, 2.0, false);
            assertFalse(placeDec.allowed());
            assertEquals(RuleDecision.Reason.DENIED_ABOVE_STANDARD_PLACE_Y, placeDec.reason());
        }
    }

    @Test
    @DisplayName("Interaction radius 3.0 boundary enforced for digging, placing, utilities, and vehicles")
    void radius3BoundaryEnforced() {
        // Exactly 3.0 -> allowed
        assertTrue(engine.canBreakBlock(ZombieVariant.ZOMBIE, false, Material.STONE, 50, 3.0, false, false).allowed());
        assertTrue(engine.canBreakBlock(ZombieVariant.ZOMBIE, false, Material.TORCH, 100, 3.0, false, false).allowed());
        assertTrue(engine.canPlaceBlock(ZombieVariant.ZOMBIE_VILLAGER, false, Material.AIR, Material.COBBLESTONE, 100, 3.0, false).allowed());
        assertTrue(engine.canBreakVehicle(ZombieVariant.ZOMBIE, false, true, false, false, 3.0).allowed());

        // Just outside 3.0 -> denied
        RuleDecision digOut = engine.canBreakBlock(ZombieVariant.ZOMBIE, false, Material.STONE, 50, 3.001, false, false);
        assertFalse(digOut.allowed());
        assertEquals(RuleDecision.Reason.DENIED_OUT_OF_RADIUS, digOut.reason());

        RuleDecision utilOut = engine.canBreakBlock(ZombieVariant.ZOMBIE, false, Material.TORCH, 100, 3.01, false, false);
        assertFalse(utilOut.allowed());
        assertEquals(RuleDecision.Reason.DENIED_OUT_OF_RADIUS, utilOut.reason());

        RuleDecision placeOut = engine.canPlaceBlock(ZombieVariant.ZOMBIE_VILLAGER, false, Material.AIR, Material.COBBLESTONE, 100, 3.01, false);
        assertFalse(placeOut.allowed());
        assertEquals(RuleDecision.Reason.DENIED_OUT_OF_RADIUS, placeOut.reason());

        RuleDecision vehOut = engine.canBreakVehicle(ZombieVariant.ZOMBIE, false, true, false, false, 3.01);
        assertFalse(vehOut.allowed());
        assertEquals(RuleDecision.Reason.DENIED_OUT_OF_RADIUS, vehOut.reason());
    }

    @ParameterizedTest
    @EnumSource(ZombieVariant.class)
    @DisplayName("Non-piglin variants can break utilities; piglins can only break netherrack")
    void specialUtilityBlocksAnyHeightAllVariants(ZombieVariant variant) {
        java.util.Set<Material> utilities = java.util.EnumSet.of(
                Material.TORCH, Material.WALL_TORCH, Material.SOUL_TORCH, Material.REDSTONE_TORCH,
                Material.LANTERN, Material.SOUL_LANTERN, Material.SEA_LANTERN,
                Material.CAMPFIRE, Material.SOUL_CAMPFIRE, Material.JACK_O_LANTERN
        );
        utilities.addAll(ApocalypseRuleEngine.resolveOptionalMaterials(ApocalypseRuleEngine.OPTIONAL_UTILITY_MATERIAL_NAMES));

        for (Material utility : utilities) {
            RuleDecision adult = engine.canBreakBlock(variant, false, utility, 120, 2.9, false, false);
            if (variant.isNetherrackOnlyDigger()) {
                assertFalse(adult.allowed());
                assertEquals(RuleDecision.Reason.DENIED_PIGLIN_NON_NETHERRACK, adult.reason());
                assertFalse(engine.canBreakBlock(variant, true, utility, 120, 2.9, false, false).allowed());
                continue;
            }
            assertTrue(adult.allowed(), () -> variant + " adult should break " + utility + " at Y=120");
            assertEquals(RuleDecision.Reason.ALLOWED_SPECIAL_UTILITY_BREAK, adult.reason());

            RuleDecision baby = engine.canBreakBlock(variant, true, utility, 120, 2.9, false, false);
            assertTrue(baby.allowed(), () -> variant + " baby should break " + utility + " at Y=120");
        }
    }

    @Test
    @DisplayName("Version-safe optional material resolution ignores unknown/blank/legacy names and includes available Copper Age utilities")
    void optionalUtilityMaterialsResolveSafelyWithoutStartupFailure() {
        assertTrue(ApocalypseRuleEngine.resolveOptionalMaterials(null).isEmpty());

        java.util.List<String> mixed = java.util.Arrays.asList(
                null, "", "   ", "TORCH", "NON_EXISTENT_FUTURE_MATERIAL_9999", "LEGACY_TORCH"
        );
        Set<Material> resolved = ApocalypseRuleEngine.resolveOptionalMaterials(mixed);
        assertEquals(Set.of(Material.TORCH), resolved);

        Set<Material> optionalResolved = ApocalypseRuleEngine.resolveOptionalMaterials(
                ApocalypseRuleEngine.OPTIONAL_UTILITY_MATERIAL_NAMES
        );
        assertTrue(ApocalypseRuleEngine.SPECIAL_UTILITY_BLOCKS.containsAll(optionalResolved));
        // Paper 1.21.11 includes Minecraft Copper Age (1.21.9+) copper torches and lanterns
        assertEquals(ApocalypseRuleEngine.OPTIONAL_UTILITY_MATERIAL_NAMES.size(), optionalResolved.size(),
                "Expected all 10 Copper Age utility materials to resolve on Paper 1.21.11 API");
        assertEquals(22, ApocalypseRuleEngine.SPECIAL_UTILITY_BLOCKS.size());
    }

    @ParameterizedTest
    @EnumSource(ZombieVariant.class)
    @DisplayName("Protected blocks and liquids are never broken by any variant at any height")
    void protectedBlocksAndLiquidsNeverBroken(ZombieVariant variant) {
        for (Material protectedMat : PluginConfig.CORE_PROTECTED_BLOCKS) {
            RuleDecision decision = engine.canBreakBlock(variant, false, protectedMat, 30, 1.5, false, false);
            assertFalse(decision.allowed(), () -> variant + " must NEVER break " + protectedMat);
            assertEquals(RuleDecision.Reason.DENIED_PROTECTED_BLOCK, decision.reason());
        }

        for (Material liquid : Set.of(Material.WATER, Material.LAVA, Material.BUBBLE_COLUMN)) {
            RuleDecision decision = engine.canBreakBlock(variant, false, liquid, 30, 1.5, false, true);
            assertFalse(decision.allowed(), () -> variant + " must NEVER break liquid " + liquid);
            assertEquals(RuleDecision.Reason.DENIED_LIQUID, decision.reason());
        }
    }

    @Test
    @DisplayName("Inventory containers, inventory vehicles, and command minecarts are protected safely")
    void inventoryAndCommandMinecartProtection() {
        // Container block denied by default
        RuleDecision chest = engine.canBreakBlock(ZombieVariant.ZOMBIE_VILLAGER, false, Material.CHEST, 50, 2.0, true, false);
        assertFalse(chest.allowed());
        assertEquals(RuleDecision.Reason.DENIED_CONTAINER_PROTECTED, chest.reason());

        // Command minecart ALWAYS protected even when protectInventoryVehicles is false
        PluginConfig permissiveVehicles = new PluginConfig(
                true, Set.of(), true, 64.0, 64.0, EnumSet.of(GameMode.SURVIVAL, GameMode.ADVENTURE),
                1.05, 3.0, 60, true, 60, Material.COBBLESTONE, true, true, true, 1, 12, true, Material.COBBLESTONE, true, true,
                20, 25, 15, 20, 5, 40, 16, 8, 600, true, false, false, true, PluginConfig.CORE_PROTECTED_BLOCKS
        );
        ApocalypseRuleEngine permissiveEngine = new ApocalypseRuleEngine(permissiveVehicles);

        RuleDecision cmdCart = permissiveEngine.canBreakVehicle(ZombieVariant.ZOMBIE, false, true, true, false, 2.0);
        assertFalse(cmdCart.allowed());
        assertEquals(RuleDecision.Reason.DENIED_COMMAND_MINECART_PROTECTED, cmdCart.reason());

        // Inventory vehicle denied by default
        RuleDecision chestBoatDefault = engine.canBreakVehicle(ZombieVariant.ZOMBIE, false, true, false, true, 2.0);
        assertFalse(chestBoatDefault.allowed());
        assertEquals(RuleDecision.Reason.DENIED_INVENTORY_VEHICLE_PROTECTED, chestBoatDefault.reason());

        // Plain boat/minecart allowed at any height within radius 3
        RuleDecision plainBoat = engine.canBreakVehicle(ZombieVariant.ZOMBIFIED_PIGLIN, true, true, false, false, 2.5);
        assertTrue(plainBoat.allowed());
        assertEquals(RuleDecision.Reason.ALLOWED_VEHICLE_BREAK, plainBoat.reason());
    }

    @Test
    @DisplayName("Non-LOS pursuit range 64.0 boundary and game mode/bypass filters")
    void nonLosPursuitRange64AndGameModeFilters() {
        // No LOS at exactly 64.0 blocks in SURVIVAL/ADVENTURE -> allowed
        RuleDecision survival64 = engine.canTargetPlayer(ZombieVariant.ZOMBIE, false, 64.0, false, GameMode.SURVIVAL, true, false);
        assertTrue(survival64.allowed());
        assertEquals(RuleDecision.Reason.ALLOWED_PURSUIT_TARGET, survival64.reason());

        RuleDecision adventure50 = engine.canTargetPlayer(ZombieVariant.DROWNED, true, 50.0, false, GameMode.ADVENTURE, true, false);
        assertTrue(adventure50.allowed());

        // 64.01 blocks -> denied
        RuleDecision outOfRange = engine.canTargetPlayer(ZombieVariant.ZOMBIE, false, 64.01, true, GameMode.SURVIVAL, true, false);
        assertFalse(outOfRange.allowed());
        assertEquals(RuleDecision.Reason.DENIED_OUT_OF_PURSUIT_RANGE, outOfRange.reason());

        // CREATIVE and SPECTATOR -> denied by default
        RuleDecision creative = engine.canTargetPlayer(ZombieVariant.ZOMBIE, false, 10.0, true, GameMode.CREATIVE, true, false);
        assertFalse(creative.allowed());
        assertEquals(RuleDecision.Reason.DENIED_INVALID_GAME_MODE, creative.reason());

        RuleDecision spectator = engine.canTargetPlayer(ZombieVariant.ZOMBIE, false, 10.0, true, GameMode.SPECTATOR, true, false);
        assertFalse(spectator.allowed());
        assertEquals(RuleDecision.Reason.DENIED_INVALID_GAME_MODE, spectator.reason());

        // Bypass permission -> denied
        RuleDecision bypassed = engine.canTargetPlayer(ZombieVariant.ZOMBIE_VILLAGER, false, 5.0, true, GameMode.SURVIVAL, true, true);
        assertFalse(bypassed.allowed());
        assertEquals(RuleDecision.Reason.DENIED_BYPASS_PERMISSION, bypassed.reason());
    }
}
