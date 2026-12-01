package com.lunarzombieapocalyps.rules;

import org.bukkit.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Supported zombie variants governed by LunarZombieApocalyps rules.
 */
public enum ZombieVariant {
    ZOMBIE,
    HUSK,
    DROWNED,
    ZOMBIFIED_PIGLIN,
    ZOMBIE_VILLAGER;

    @Nullable
    public static ZombieVariant fromEntityType(@Nullable EntityType type) {
        if (type == null) {
            return null;
        }
        return switch (type) {
            case ZOMBIE -> ZOMBIE;
            case HUSK -> HUSK;
            case DROWNED -> DROWNED;
            case ZOMBIFIED_PIGLIN -> ZOMBIFIED_PIGLIN;
            case ZOMBIE_VILLAGER -> ZOMBIE_VILLAGER;
            default -> null;
        };
    }

    /**
     * Standard underground diggers: zombie, husk, drowned (both adult and baby).
     */
    public boolean isStandardUndergroundDigger() {
        return this == ZOMBIE || this == HUSK || this == DROWNED;
    }

    /**
     * Only zombie villagers can place and break blocks at any height.
     */
    public boolean canPlaceAndBreakAnyHeight() {
        return this == ZOMBIE_VILLAGER;
    }

    /**
     * Zombified piglins have the narrow netherrack-only digging rule.
     */
    public boolean isNetherrackOnlyDigger() {
        return this == ZOMBIFIED_PIGLIN;
    }
}
