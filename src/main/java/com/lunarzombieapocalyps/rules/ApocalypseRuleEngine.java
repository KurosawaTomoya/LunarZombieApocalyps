package com.lunarzombieapocalyps.rules;

import com.lunarzombieapocalyps.config.PluginConfig;
import org.bukkit.GameMode;
import org.bukkit.Material;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Pure, deterministic rule engine evaluating all LunarZombieApocalyps boundaries.
 * Designed for direct JUnit testing without requiring a live Paper server.
 */
public final class ApocalypseRuleEngine {

    private static final double EPSILON = 1.0e-9;

    /**
     * Liquids forbidden from being broken by any zombie variant.
     */
    public static final Set<Material> LIQUID_MATERIALS = Collections.unmodifiableSet(EnumSet.of(
            Material.WATER,
            Material.LAVA,
            Material.BUBBLE_COLUMN
    ));

    /**
     * Optional version-dependent utility block names resolved safely by name at runtime
     * (e.g. Copper Age torches/lanterns) so missing enum constants never break startup.
     */
    public static final List<String> OPTIONAL_UTILITY_MATERIAL_NAMES = List.of(
            "COPPER_TORCH",
            "COPPER_WALL_TORCH",
            "COPPER_LANTERN",
            "EXPOSED_COPPER_LANTERN",
            "WEATHERED_COPPER_LANTERN",
            "OXIDIZED_COPPER_LANTERN",
            "WAXED_COPPER_LANTERN",
            "WAXED_EXPOSED_COPPER_LANTERN",
            "WAXED_WEATHERED_COPPER_LANTERN",
            "WAXED_OXIDIZED_COPPER_LANTERN"
    );

    /**
     * Special utility blocks breakable by ALL zombie variants at ANY Y within radius 3
     * (torches, lanterns, campfires, jack-o-lanterns, plus any resolved optional variants).
     */
    public static final Set<Material> SPECIAL_UTILITY_BLOCKS = buildSpecialUtilityBlocks();

    private static Set<Material> buildSpecialUtilityBlocks() {
        EnumSet<Material> blocks = EnumSet.of(
                Material.TORCH,
                Material.WALL_TORCH,
                Material.SOUL_TORCH,
                Material.SOUL_WALL_TORCH,
                Material.REDSTONE_TORCH,
                Material.REDSTONE_WALL_TORCH,
                Material.LANTERN,
                Material.SOUL_LANTERN,
                Material.SEA_LANTERN,
                Material.CAMPFIRE,
                Material.SOUL_CAMPFIRE,
                Material.JACK_O_LANTERN
        );
        blocks.addAll(resolveOptionalMaterials(OPTIONAL_UTILITY_MATERIAL_NAMES));
        return Collections.unmodifiableSet(blocks);
    }

    /**
     * Resolves material names safely via {@link Material#matchMaterial(String)}, ignoring
     * null, blank, unknown, or legacy names so version-specific constants never crash startup.
     */
    public static Set<Material> resolveOptionalMaterials(Iterable<String> materialNames) {
        EnumSet<Material> resolved = EnumSet.noneOf(Material.class);
        if (materialNames == null) {
            return Collections.unmodifiableSet(resolved);
        }
        for (String name : materialNames) {
            if (name == null || name.isBlank()) {
                continue;
            }
            Material material = Material.matchMaterial(name.trim());
            if (material != null && !material.isLegacy()) {
                resolved.add(material);
            }
        }
        return Collections.unmodifiableSet(resolved);
    }

    private final PluginConfig config;

    public ApocalypseRuleEngine(PluginConfig config) {
        this.config = Objects.requireNonNull(config, "config");
    }

    public PluginConfig getConfig() {
        return config;
    }

    public boolean isLiquid(Material material) {
        return material != null && LIQUID_MATERIALS.contains(material);
    }

    public boolean isProtectedBlock(Material material) {
        if (material == null) {
            return true;
        }
        if (config.isEnforceCoreProtectedBlocks() && PluginConfig.CORE_PROTECTED_BLOCKS.contains(material)) {
            return true;
        }
        return config.getProtectedBlocks().contains(material);
    }

    public boolean isSpecialUtilityBlock(Material material) {
        return material != null && SPECIAL_UTILITY_BLOCKS.contains(material);
    }

    public boolean isWithinInteractionRadius(double distanceBlocks) {
        return !Double.isNaN(distanceBlocks)
                && distanceBlocks >= 0.0
                && distanceBlocks <= config.getInteractionRadius() + EPSILON;
    }

    public boolean isWithinPursuitRange(double distanceBlocks) {
        return !Double.isNaN(distanceBlocks)
                && distanceBlocks >= 0.0
                && distanceBlocks <= config.getPursuitRange() + EPSILON;
    }

    public boolean isWithinPursuitRange(double horizontalDistance, double verticalDistance) {
        return isWithinPursuitRange(horizontalDistance)
                && Double.isFinite(verticalDistance)
                && Math.abs(verticalDistance) <= config.getPursuitVerticalRange() + EPSILON;
    }

    /**
     * Evaluates whether a zombie can acquire/track a player without requiring line of sight.
     */
    public RuleDecision canTargetPlayer(
            ZombieVariant variant,
            boolean isBaby,
            double distanceBlocks,
            boolean hasLineOfSight,
            GameMode targetGameMode,
            boolean targetAlive,
            boolean hasBypassPermission
    ) {
        return canTargetPlayer(variant, isBaby, distanceBlocks, 0.0, hasLineOfSight,
                targetGameMode, targetAlive, hasBypassPermission);
    }

    public RuleDecision canTargetPlayer(
            ZombieVariant variant, boolean isBaby, double horizontalDistance, double verticalDistance,
            boolean hasLineOfSight, GameMode targetGameMode, boolean targetAlive, boolean hasBypassPermission
    ) {
        if (variant == null) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_UNSUPPORTED_VARIANT);
        }
        if (!targetAlive) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_TARGET_NOT_ALIVE);
        }
        if (hasBypassPermission) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_BYPASS_PERMISSION);
        }
        if (targetGameMode == null || !config.getTargetGameModes().contains(targetGameMode)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_INVALID_GAME_MODE);
        }
        if (!isWithinPursuitRange(horizontalDistance, verticalDistance)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_OUT_OF_PURSUIT_RANGE);
        }
        // Intentionally does NOT require hasLineOfSight; both adult and baby inherit non-LOS pursuit.
        return RuleDecision.allow(RuleDecision.Reason.ALLOWED_PURSUIT_TARGET);
    }

    /**
     * Evaluates whether a zombie variant (adult or baby) may break a specific block.
     */
    public RuleDecision canBreakBlock(
            ZombieVariant variant,
            boolean isBaby,
            Material material,
            int blockY,
            double distanceBlocks,
            boolean isContainerBlock,
            boolean isLiquidFlag
    ) {
        if (variant == null) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_UNSUPPORTED_VARIANT);
        }
        if (!isWithinInteractionRadius(distanceBlocks)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_OUT_OF_RADIUS);
        }
        if (material == null || PluginConfig.isAirMaterial(material)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_AIR_OR_EMPTY);
        }
        if (isLiquidFlag || isLiquid(material)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_LIQUID);
        }
        if (isProtectedBlock(material)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_PROTECTED_BLOCK);
        }
        if (isContainerBlock && config.isProtectInventoryContainers()) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_CONTAINER_PROTECTED);
        }

        if (variant.isNetherrackOnlyDigger()) {
            if (material == Material.NETHERRACK) {
                return RuleDecision.allow(RuleDecision.Reason.ALLOWED_PIGLIN_NETHERRACK);
            }
            return RuleDecision.deny(RuleDecision.Reason.DENIED_PIGLIN_NON_NETHERRACK);
        }

        // All other zombie variants (including baby forms) can break special
        // utility blocks (torches, lanterns, campfires, jack-o-lanterns) at ANY height within radius.
        if (isSpecialUtilityBlock(material)) {
            return RuleDecision.allow(RuleDecision.Reason.ALLOWED_SPECIAL_UTILITY_BREAK);
        }

        // Baby zombies inherit their parent variant's exact digging rule.
        if (variant.canPlaceAndBreakAnyHeight()) {
            return RuleDecision.allow(RuleDecision.Reason.ALLOWED_VILLAGER_ANY_HEIGHT_BREAK);
        }

        if (variant.isStandardUndergroundDigger()) {
            if (blockY <= config.getStandardDigMaxY()) {
                return RuleDecision.allow(RuleDecision.Reason.ALLOWED_STANDARD_DIG);
            }
            return RuleDecision.deny(RuleDecision.Reason.DENIED_ABOVE_STANDARD_DIG_Y);
        }

        return RuleDecision.deny(RuleDecision.Reason.DENIED_UNSUPPORTED_VARIANT);
    }

    /**
     * Evaluates whether a zombie variant may place a block at target coordinates.
     * Villagers may place at any height; other variants obey the configured placement Y limit.
     */
    public RuleDecision canPlaceBlock(
            ZombieVariant variant,
            boolean isBaby,
            Material currentTargetMaterial,
            Material materialToPlace,
            int blockY,
            double distanceBlocks,
            boolean targetIsLiquid
    ) {
        if (variant == null) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_UNSUPPORTED_VARIANT);
        }
        if (!variant.canPlaceAndBreakAnyHeight()) {
            if (!config.isStandardPlaceEnabled()) {
                return RuleDecision.deny(RuleDecision.Reason.DENIED_VARIANT_CANNOT_PLACE);
            }
            if (blockY > config.getStandardPlaceMaxY()) {
                return RuleDecision.deny(RuleDecision.Reason.DENIED_ABOVE_STANDARD_PLACE_Y);
            }
        }
        if (!isWithinInteractionRadius(distanceBlocks)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_OUT_OF_RADIUS);
        }
        if (currentTargetMaterial == null) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_PLACE_BLOCK_NOT_REPLACEABLE);
        }
        if (targetIsLiquid || isLiquid(currentTargetMaterial)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_LIQUID);
        }
        if (isProtectedBlock(currentTargetMaterial)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_PROTECTED_BLOCK);
        }
        if (!PluginConfig.isAirMaterial(currentTargetMaterial)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_PLACE_BLOCK_NOT_REPLACEABLE);
        }
        if (variant.isNetherrackOnlyDigger() && materialToPlace != Material.NETHERRACK) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_PIGLIN_NON_NETHERRACK);
        }
        if (materialToPlace == null
                || isLiquid(materialToPlace)
                || isProtectedBlock(materialToPlace)
                || !PluginConfig.isValidPlaceMaterial(materialToPlace)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_PLACE_MATERIAL_PROTECTED_OR_LIQUID);
        }
        return RuleDecision.allow(variant.canPlaceAndBreakAnyHeight()
                ? RuleDecision.Reason.ALLOWED_VILLAGER_ANY_HEIGHT_PLACE
                : RuleDecision.Reason.ALLOWED_STANDARD_PLACE);
    }

    /**
     * Evaluates whether a zombie variant may break a boat or minecart entity at any height within radius.
     */
    public RuleDecision canBreakVehicle(
            ZombieVariant variant,
            boolean isBaby,
            boolean isBoatOrMinecart,
            boolean isCommandMinecart,
            boolean hasInventory,
            double distanceBlocks
    ) {
        if (variant == null) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_UNSUPPORTED_VARIANT);
        }
        if (!isBoatOrMinecart) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_UNSUPPORTED_VEHICLE);
        }
        if (!isWithinInteractionRadius(distanceBlocks)) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_OUT_OF_RADIUS);
        }
        // Command block minecart is conservatively always protected as a command-block variant.
        if (isCommandMinecart) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_COMMAND_MINECART_PROTECTED);
        }
        if (hasInventory && config.isProtectInventoryVehicles()) {
            return RuleDecision.deny(RuleDecision.Reason.DENIED_INVENTORY_VEHICLE_PROTECTED);
        }
        return RuleDecision.allow(RuleDecision.Reason.ALLOWED_VEHICLE_BREAK);
    }

    /**
     * Computes the bounded number of dig hits required to break a block with given hardness.
     */
    public int computeRequiredDigSteps(float hardness, boolean isSpecialUtility) {
        if (!config.isProgressiveDigging() || isSpecialUtility) {
            return 1;
        }
        if (hardness < 0.0f) {
            return Integer.MAX_VALUE;
        }
        int raw = Math.max(1, Math.round(hardness / 1.5f) + 1);
        return Math.max(config.getMinDigSteps(), Math.min(config.getMaxDigSteps(), raw));
    }
}
