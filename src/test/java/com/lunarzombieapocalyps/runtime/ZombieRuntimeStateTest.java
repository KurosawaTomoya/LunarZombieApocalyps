package com.lunarzombieapocalyps.runtime;

import org.bukkit.Location;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ZombieRuntimeStateTest {

    @Test
    @DisplayName("Cooldown gates enforce tick intervals for dig, place, utility, and vehicle actions")
    void cooldownGatesEnforceTicks() {
        ZombieRuntimeState state = new ZombieRuntimeState(UUID.randomUUID(), 100L);
        assertTrue(state.canDig(100L));
        state.setDigCooldown(100L, 20);
        assertFalse(state.canDig(119L));
        assertTrue(state.canDig(120L));

        state.setPlaceCooldown(100L, 25);
        assertFalse(state.canPlace(124L));
        assertTrue(state.canPlace(125L));

        state.setUtilityBreakCooldown(100L, 15);
        assertFalse(state.canBreakUtility(114L));
        assertTrue(state.canBreakUtility(115L));

        state.setVehicleBreakCooldown(100L, 10);
        assertFalse(state.canBreakVehicle(109L));
        assertTrue(state.canBreakVehicle(110L));
    }

    @Test
    @DisplayName("Progressive dig progress increments on same block and resets when target block changes")
    void digProgressTracksBlockCoordinates() {
        UUID id = UUID.randomUUID();
        ZombieRuntimeState state = new ZombieRuntimeState(id, 0L);
        Location first = new Location(null, 10, 50, -4);
        Location second = new Location(null, 11, 50, -4);

        assertEquals(1, state.advanceDigProgress(first));
        assertEquals(2, state.advanceDigProgress(first));
        assertEquals(1, state.advanceDigProgress(second));

        state.clearDigProgress();
        assertNull(state.getDiggingBlockLocation());
        assertEquals(1, state.advanceDigProgress(second));

        ZombieRuntimeState sameIdState = new ZombieRuntimeState(id, 5L);
        assertEquals(state.getCrackEntityId(), sameIdState.getCrackEntityId());
    }
}
