package com.lunarzombieapocalyps.config;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Immutable, validated runtime configuration for LunarZombieApocalyps.
 */
public final class PluginConfig {

    /**
     * Conservative baseline protected block set confirmed by user requirements:
     * bedrock, barrier, command blocks (+ chain/repeating variants),
     * structure block (+ structure void), jigsaw, and portal/frame/gateway blocks.
     */
    public static final Set<Material> CORE_PROTECTED_BLOCKS = Collections.unmodifiableSet(EnumSet.of(
            Material.BEDROCK,
            Material.BARRIER,
            Material.COMMAND_BLOCK,
            Material.CHAIN_COMMAND_BLOCK,
            Material.REPEATING_COMMAND_BLOCK,
            Material.STRUCTURE_BLOCK,
            Material.STRUCTURE_VOID,
            Material.JIGSAW,
            Material.NETHER_PORTAL,
            Material.END_PORTAL,
            Material.END_PORTAL_FRAME,
            Material.END_GATEWAY
    ));

    private final boolean enabled;
    private final Set<String> allowedWorlds;
    private final boolean respectMobGriefingGameRule;

    private final double pursuitRange;
    private final double pursuitVerticalRange;
    private final Set<GameMode> targetGameModes;
    private final double moveSpeed;

    private final double interactionRadius;
    private final int standardDigMaxY;
    private final boolean standardPlaceEnabled;
    private final int standardPlaceMaxY;
    private final Material standardPlaceMaterial;
    private final boolean standardAllowBridging;
    private final boolean standardAllowPillaring;
    private final boolean progressiveDigging;
    private final int minDigSteps;
    private final int maxDigSteps;
    private final boolean dropBrokenBlocks;
    private final Material villagerPlaceMaterial;
    private final boolean villagerAllowBridging;
    private final boolean villagerAllowPillaring;

    private final int digCooldownTicks;
    private final int placeCooldownTicks;
    private final int utilityBreakCooldownTicks;
    private final int vehicleBreakCooldownTicks;

    private final int tickInterval;
    private final int maxZombiesPerCycle;
    private final int maxBlockOpsPerCycle;
    private final int maxVehicleBreaksPerCycle;
    private final int staleStateTicks;

    private final boolean enforceCoreProtectedBlocks;
    private final boolean protectInventoryContainers;
    private final boolean protectInventoryVehicles;
    private final boolean preserveWaterloggedFluid;
    private final Set<Material> protectedBlocks;

    public PluginConfig(
            boolean enabled,
            Set<String> allowedWorlds,
            boolean respectMobGriefingGameRule,
            double pursuitRange,
            double pursuitVerticalRange,
            Set<GameMode> targetGameModes,
            double moveSpeed,
            double interactionRadius,
            int standardDigMaxY,
            boolean standardPlaceEnabled,
            int standardPlaceMaxY,
            Material standardPlaceMaterial,
            boolean standardAllowBridging,
            boolean standardAllowPillaring,
            boolean progressiveDigging,
            int minDigSteps,
            int maxDigSteps,
            boolean dropBrokenBlocks,
            Material villagerPlaceMaterial,
            boolean villagerAllowBridging,
            boolean villagerAllowPillaring,
            int digCooldownTicks,
            int placeCooldownTicks,
            int utilityBreakCooldownTicks,
            int vehicleBreakCooldownTicks,
            int tickInterval,
            int maxZombiesPerCycle,
            int maxBlockOpsPerCycle,
            int maxVehicleBreaksPerCycle,
            int staleStateTicks,
            boolean enforceCoreProtectedBlocks,
            boolean protectInventoryContainers,
            boolean protectInventoryVehicles,
            boolean preserveWaterloggedFluid,
            Set<Material> protectedBlocks
    ) {
        this.enabled = enabled;
        this.allowedWorlds = Collections.unmodifiableSet(new HashSet<>(allowedWorlds));
        this.respectMobGriefingGameRule = respectMobGriefingGameRule;
        this.pursuitRange = clampDouble(pursuitRange, 4.0, 256.0);
        this.pursuitVerticalRange = clampDouble(pursuitVerticalRange, 0.0, 256.0);
        this.targetGameModes = targetGameModes.isEmpty()
                ? Collections.unmodifiableSet(EnumSet.of(GameMode.SURVIVAL, GameMode.ADVENTURE))
                : Collections.unmodifiableSet(EnumSet.copyOf(targetGameModes));
        this.moveSpeed = clampDouble(moveSpeed, 0.5, 2.5);
        this.interactionRadius = clampDouble(interactionRadius, 1.0, 8.0);
        this.standardDigMaxY = standardDigMaxY;
        this.standardPlaceEnabled = standardPlaceEnabled;
        this.standardPlaceMaxY = standardPlaceMaxY;
        this.standardPlaceMaterial = isValidPlaceMaterial(standardPlaceMaterial)
                ? standardPlaceMaterial : Material.COBBLESTONE;
        this.standardAllowBridging = standardAllowBridging;
        this.standardAllowPillaring = standardAllowPillaring;
        this.progressiveDigging = progressiveDigging;
        this.minDigSteps = Math.max(1, minDigSteps);
        this.maxDigSteps = Math.max(this.minDigSteps, Math.min(100, maxDigSteps));
        this.dropBrokenBlocks = dropBrokenBlocks;
        this.villagerPlaceMaterial = isValidPlaceMaterial(villagerPlaceMaterial)
                ? villagerPlaceMaterial
                : Material.COBBLESTONE;
        this.villagerAllowBridging = villagerAllowBridging;
        this.villagerAllowPillaring = villagerAllowPillaring;
        this.digCooldownTicks = Math.max(1, digCooldownTicks);
        this.placeCooldownTicks = Math.max(1, placeCooldownTicks);
        this.utilityBreakCooldownTicks = Math.max(1, utilityBreakCooldownTicks);
        this.vehicleBreakCooldownTicks = Math.max(1, vehicleBreakCooldownTicks);
        this.tickInterval = Math.max(1, Math.min(200, tickInterval));
        this.maxZombiesPerCycle = Math.max(1, Math.min(1000, maxZombiesPerCycle));
        this.maxBlockOpsPerCycle = Math.max(1, Math.min(500, maxBlockOpsPerCycle));
        this.maxVehicleBreaksPerCycle = Math.max(1, Math.min(200, maxVehicleBreaksPerCycle));
        this.staleStateTicks = Math.max(40, staleStateTicks);
        this.enforceCoreProtectedBlocks = enforceCoreProtectedBlocks;
        this.protectInventoryContainers = protectInventoryContainers;
        this.protectInventoryVehicles = protectInventoryVehicles;
        this.preserveWaterloggedFluid = preserveWaterloggedFluid;

        EnumSet<Material> mergedProtected = EnumSet.noneOf(Material.class);
        mergedProtected.addAll(protectedBlocks);
        if (enforceCoreProtectedBlocks) {
            mergedProtected.addAll(CORE_PROTECTED_BLOCKS);
        }
        this.protectedBlocks = Collections.unmodifiableSet(mergedProtected);
    }

    public static PluginConfig defaults() {
        return new PluginConfig(
                true,
                Set.of(),
                true,
                64.0,
                64.0,
                EnumSet.of(GameMode.SURVIVAL, GameMode.ADVENTURE),
                1.05,
                3.0,
                60,
                true, 60, Material.COBBLESTONE, true, true,
                true,
                1,
                12,
                true,
                Material.COBBLESTONE,
                true,
                true,
                20,
                25,
                15,
                20,
                5,
                40,
                16,
                8,
                600,
                true,
                true,
                true,
                true,
                CORE_PROTECTED_BLOCKS
        );
    }

    public static PluginConfig fromConfiguration(FileConfiguration cfg, Logger logger) {
        boolean enabled = cfg.getBoolean("enabled", true);
        Set<String> allowedWorlds = new HashSet<>();
        for (String worldName : cfg.getStringList("allowed-worlds")) {
            if (worldName != null && !worldName.isBlank()) {
                allowedWorlds.add(worldName.trim());
            }
        }
        boolean respectMobGriefing = cfg.getBoolean("respect-mob-griefing-gamerule", true);

        double legacyRange = cfg.getDouble("pursuit.range", 64.0);
        double pursuitRange = cfg.getDouble("pursuit.horizontal-range", legacyRange);
        double pursuitVerticalRange = cfg.getDouble("pursuit.vertical-range", legacyRange);
        EnumSet<GameMode> gameModes = EnumSet.noneOf(GameMode.class);
        List<String> rawModes = cfg.getStringList("pursuit.target-game-modes");
        for (String raw : rawModes) {
            if (raw == null || raw.isBlank()) {
                continue;
            }
            try {
                gameModes.add(GameMode.valueOf(raw.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException ex) {
                if (logger != null) {
                    logger.warning("Ignoring unknown target-game-mode in config.yml: " + raw);
                }
            }
        }
        if (gameModes.isEmpty()) {
            gameModes.add(GameMode.SURVIVAL);
            gameModes.add(GameMode.ADVENTURE);
        }
        double moveSpeed = cfg.getDouble("pursuit.move-speed", 1.05);

        double radius = cfg.getDouble("interaction.radius", 3.0);
        int standardDigMaxY = cfg.getInt("interaction.standard-dig-max-y", 60);
        boolean progressiveDigging = cfg.getBoolean("interaction.progressive-digging", true);
        int minDigSteps = cfg.getInt("interaction.min-dig-steps", 1);
        int maxDigSteps = cfg.getInt("interaction.max-dig-steps", 12);
        boolean dropBrokenBlocks = cfg.getBoolean("interaction.drop-broken-blocks", true);

        String placeMatName = cfg.getString("interaction.villager-place-material", "COBBLESTONE");
        Material placeMaterial = parseMaterial(placeMatName, Material.COBBLESTONE, logger, "interaction.villager-place-material");
        if (!isValidPlaceMaterial(placeMaterial)) {
            if (logger != null) {
                logger.warning("Invalid villager-place-material '" + placeMatName + "'; falling back to COBBLESTONE.");
            }
            placeMaterial = Material.COBBLESTONE;
        }

        boolean allowBridging = cfg.getBoolean("interaction.villager-allow-bridging", true);
        boolean allowPillaring = cfg.getBoolean("interaction.villager-allow-pillaring", true);

        int digCooldown = cfg.getInt("cooldowns.dig-ticks", 20);
        int placeCooldown = cfg.getInt("cooldowns.place-ticks", 25);
        int utilityCooldown = cfg.getInt("cooldowns.utility-break-ticks", 15);
        int vehicleCooldown = cfg.getInt("cooldowns.vehicle-break-ticks", 20);

        int tickInterval = cfg.getInt("scheduler.tick-interval", 5);
        int maxZombies = cfg.getInt("scheduler.max-zombies-per-cycle", 40);
        int maxBlockOps = cfg.getInt("scheduler.max-block-ops-per-cycle", 16);
        int maxVehicleBreaks = cfg.getInt("scheduler.max-vehicle-breaks-per-cycle", 8);
        int staleStateTicks = cfg.getInt("scheduler.stale-state-ticks", 600);

        boolean enforceCoreProtected = cfg.getBoolean("safety.enforce-core-protected-blocks", true);
        boolean protectContainers = cfg.getBoolean("safety.protect-inventory-containers", true);
        boolean protectInvVehicles = cfg.getBoolean("safety.protect-inventory-vehicles", true);
        boolean preserveWaterlogged = cfg.getBoolean("safety.preserve-waterlogged-fluid", true);

        EnumSet<Material> configuredProtected = EnumSet.noneOf(Material.class);
        List<String> rawProtected = cfg.getStringList("safety.protected-blocks");
        if (rawProtected.isEmpty()) {
            configuredProtected.addAll(CORE_PROTECTED_BLOCKS);
        } else {
            for (String raw : rawProtected) {
                if (raw == null || raw.isBlank()) {
                    continue;
                }
                Material mat = parseMaterial(raw, null, logger, "safety.protected-blocks");
                if (mat != null) {
                    configuredProtected.add(mat);
                }
            }
        }

        return new PluginConfig(
                enabled,
                allowedWorlds,
                respectMobGriefing,
                pursuitRange,
                pursuitVerticalRange,
                gameModes,
                moveSpeed,
                radius,
                standardDigMaxY,
                cfg.getBoolean("interaction.standard-place-enabled", true),
                cfg.getInt("interaction.standard-place-max-y", 60),
                parseMaterial(cfg.getString("interaction.standard-place-material", "COBBLESTONE"),
                        Material.COBBLESTONE, logger, "interaction.standard-place-material"),
                cfg.getBoolean("interaction.standard-allow-bridging", true),
                cfg.getBoolean("interaction.standard-allow-pillaring", true),
                progressiveDigging,
                minDigSteps,
                maxDigSteps,
                dropBrokenBlocks,
                placeMaterial,
                allowBridging,
                allowPillaring,
                digCooldown,
                placeCooldown,
                utilityCooldown,
                vehicleCooldown,
                tickInterval,
                maxZombies,
                maxBlockOps,
                maxVehicleBreaks,
                staleStateTicks,
                enforceCoreProtected,
                protectContainers,
                protectInvVehicles,
                preserveWaterlogged,
                configuredProtected
        );
    }

    private static Material parseMaterial(String raw, Material fallback, Logger logger, String key) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        Material parsed = Material.matchMaterial(raw.trim());
        if (parsed == null && logger != null) {
            logger.warning("Ignoring unknown Material '" + raw + "' at config key " + key);
        }
        return parsed != null ? parsed : fallback;
    }

    private static double clampDouble(double value, double min, double max) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    public static boolean isAirMaterial(Material material) {
        return material == Material.AIR
                || material == Material.CAVE_AIR
                || material == Material.VOID_AIR;
    }

    public static boolean isValidPlaceMaterial(Material material) {
        if (material == null
                || isAirMaterial(material)
                || material == Material.WATER
                || material == Material.LAVA
                || material == Material.BUBBLE_COLUMN
                || CORE_PROTECTED_BLOCKS.contains(material)) {
            return false;
        }
        String name = material.name();
        if (name.startsWith("LEGACY_")
                || name.endsWith("_SWORD")
                || name.endsWith("_PICKAXE")
                || name.endsWith("_AXE")
                || name.endsWith("_SHOVEL")
                || name.endsWith("_HOE")
                || name.endsWith("_BUCKET")
                || name.endsWith("_SPAWN_EGG")
                || name.equals("STICK")
                || name.equals("BOW")
                || name.equals("CROSSBOW")
                || name.equals("ARROW")) {
            return false;
        }
        // In modern Paper (1.21.11+), Material#isBlock() / #isSolid() delegate to BlockType via RegistryAccess,
        // which is only bootstrapped when a live Paper server is running.
        if (Bukkit.getServer() != null) {
            return material.isBlock() && material.isSolid();
        }
        return true;
    }

    public boolean isWorldAllowed(String worldName) {
        return allowedWorlds.isEmpty() || allowedWorlds.contains(worldName);
    }

    public boolean isEnabled() { return enabled; }
    public Set<String> getAllowedWorlds() { return allowedWorlds; }
    public boolean isRespectMobGriefingGameRule() { return respectMobGriefingGameRule; }
    public double getPursuitRange() { return pursuitRange; }
    public double getPursuitVerticalRange() { return pursuitVerticalRange; }
    public Set<GameMode> getTargetGameModes() { return targetGameModes; }
    public double getMoveSpeed() { return moveSpeed; }
    public double getInteractionRadius() { return interactionRadius; }
    public boolean isStandardPlaceEnabled() { return standardPlaceEnabled; }
    public int getStandardPlaceMaxY() { return standardPlaceMaxY; }
    public Material getStandardPlaceMaterial() { return standardPlaceMaterial; }
    public boolean isStandardAllowBridging() { return standardAllowBridging; }
    public boolean isStandardAllowPillaring() { return standardAllowPillaring; }
    public int getStandardDigMaxY() { return standardDigMaxY; }
    public boolean isProgressiveDigging() { return progressiveDigging; }
    public int getMinDigSteps() { return minDigSteps; }
    public int getMaxDigSteps() { return maxDigSteps; }
    public boolean isDropBrokenBlocks() { return dropBrokenBlocks; }
    public Material getVillagerPlaceMaterial() { return villagerPlaceMaterial; }
    public boolean isVillagerAllowBridging() { return villagerAllowBridging; }
    public boolean isVillagerAllowPillaring() { return villagerAllowPillaring; }
    public int getDigCooldownTicks() { return digCooldownTicks; }
    public int getPlaceCooldownTicks() { return placeCooldownTicks; }
    public int getUtilityBreakCooldownTicks() { return utilityBreakCooldownTicks; }
    public int getVehicleBreakCooldownTicks() { return vehicleBreakCooldownTicks; }
    public int getTickInterval() { return tickInterval; }
    public int getMaxZombiesPerCycle() { return maxZombiesPerCycle; }
    public int getMaxBlockOpsPerCycle() { return maxBlockOpsPerCycle; }
    public int getMaxVehicleBreaksPerCycle() { return maxVehicleBreaksPerCycle; }
    public int getStaleStateTicks() { return staleStateTicks; }
    public boolean isEnforceCoreProtectedBlocks() { return enforceCoreProtectedBlocks; }
    public boolean isProtectInventoryContainers() { return protectInventoryContainers; }
    public boolean isProtectInventoryVehicles() { return protectInventoryVehicles; }
    public boolean isPreserveWaterloggedFluid() { return preserveWaterloggedFluid; }
    public Set<Material> getProtectedBlocks() { return protectedBlocks; }
}
