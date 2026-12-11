package com.lunarzombieapocalyps.runtime;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class PursuitSelectorTest {
    @Test
    void selectsNearestEligiblePointInsideCylinderAndSameWorld() {
        UUID world = UUID.randomUUID();
        var zombie = new PursuitSelector.Point(UUID.randomUUID(), world, 0, 0, 0);
        var outside = new PursuitSelector.Point(UUID.randomUUID(), world, 4, 0, 4);
        var above = new PursuitSelector.Point(UUID.randomUUID(), world, 0, 4, 0);
        var far = new PursuitSelector.Point(UUID.randomUUID(), world, 5, 0, 0);
        var near = new PursuitSelector.Point(UUID.randomUUID(), world, 1, 1, 0);
        var result = PursuitSelector.select(List.of(zombie),
                Map.of(world, List.of(outside, above, far, near)), 5, 3);
        assertEquals(near.id(), result.get(zombie.id()));
        assertNull(PursuitSelector.select(List.of(zombie),
                Map.of(UUID.randomUUID(), List.of(near)), 5, 3).get(zombie.id()));
    }

    @Test
    void acceptsRangeBoundaryAndClearsMissingTargets() {
        UUID world = UUID.randomUUID();
        var zombie = new PursuitSelector.Point(UUID.randomUUID(), world, 0, 0, 0);
        var edge = new PursuitSelector.Point(UUID.randomUUID(), world, 3, -3, 4);
        assertEquals(edge.id(), PursuitSelector.select(List.of(zombie),
                Map.of(world, List.of(edge)), 5, 3).get(zombie.id()));
        var empty = PursuitSelector.select(List.of(zombie), Map.of(), 5, 3);
        assertTrue(empty.containsKey(zombie.id()));
        assertNull(empty.get(zombie.id()));
    }
}