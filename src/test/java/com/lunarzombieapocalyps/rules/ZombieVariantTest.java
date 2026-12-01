package com.lunarzombieapocalyps.rules;

import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZombieVariantTest {

    @Test
    @DisplayName("Maps all five supported zombie EntityTypes and rejects non-zombie mobs")
    void mapsSupportedVariantsOnly() {
        assertEquals(ZombieVariant.ZOMBIE, ZombieVariant.fromEntityType(EntityType.ZOMBIE));
        assertEquals(ZombieVariant.HUSK, ZombieVariant.fromEntityType(EntityType.HUSK));
        assertEquals(ZombieVariant.DROWNED, ZombieVariant.fromEntityType(EntityType.DROWNED));
        assertEquals(ZombieVariant.ZOMBIFIED_PIGLIN, ZombieVariant.fromEntityType(EntityType.ZOMBIFIED_PIGLIN));
        assertEquals(ZombieVariant.ZOMBIE_VILLAGER, ZombieVariant.fromEntityType(EntityType.ZOMBIE_VILLAGER));

        assertNull(ZombieVariant.fromEntityType(EntityType.SKELETON));
        assertNull(ZombieVariant.fromEntityType(EntityType.PIGLIN));
        assertNull(ZombieVariant.fromEntityType(EntityType.GIANT));
        assertNull(ZombieVariant.fromEntityType(null));
    }

    @Test
    @DisplayName("Distinct role flags keep piglin, villager, and standard diggers separated")
    void variantRolesStayDistinct() {
        assertTrue(ZombieVariant.ZOMBIE.isStandardUndergroundDigger());
        assertFalse(ZombieVariant.ZOMBIE.canPlaceAndBreakAnyHeight());
        assertFalse(ZombieVariant.ZOMBIE.isNetherrackOnlyDigger());

        assertTrue(ZombieVariant.HUSK.isStandardUndergroundDigger());
        assertTrue(ZombieVariant.DROWNED.isStandardUndergroundDigger());

        assertTrue(ZombieVariant.ZOMBIFIED_PIGLIN.isNetherrackOnlyDigger());
        assertFalse(ZombieVariant.ZOMBIFIED_PIGLIN.isStandardUndergroundDigger());
        assertFalse(ZombieVariant.ZOMBIFIED_PIGLIN.canPlaceAndBreakAnyHeight());

        assertTrue(ZombieVariant.ZOMBIE_VILLAGER.canPlaceAndBreakAnyHeight());
        assertFalse(ZombieVariant.ZOMBIE_VILLAGER.isStandardUndergroundDigger());
        assertFalse(ZombieVariant.ZOMBIE_VILLAGER.isNetherrackOnlyDigger());
    }
}
