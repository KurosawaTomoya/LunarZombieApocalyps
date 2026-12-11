package com.lunarzombieapocalyps.runtime;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class PursuitPathGateTest {
    @Test
    void throttlesMovementAndRefreshesStationaryTarget() {
        var gate = new PursuitPathGate();
        UUID id = UUID.randomUUID();
        assertTrue(gate.shouldRequest(0, id, 0, 0, 0, false));
        gate.record(0, id, 0, 0, 0, true);
        assertFalse(gate.shouldRequest(9, id, 3, 0, 0, false));
        assertTrue(gate.shouldRequest(10, id, 2, 0, 0, true));
        assertFalse(gate.shouldRequest(39, id, 0, 0, 0, true));
        assertTrue(gate.shouldRequest(40, id, 0, 0, 0, true));
        assertTrue(gate.shouldRequest(10, id, 0, 0, 0, false));
    }

    @Test
    void backsOffFailuresAndResetsOnSuccessOrTargetChange() {
        var gate = new PursuitPathGate();
        UUID id = UUID.randomUUID();
        gate.record(0, id, 0, 0, 0, false);
        assertFalse(gate.shouldRequest(19, id, 0, 0, 0, false));
        assertTrue(gate.shouldRequest(20, id, 0, 0, 0, false));
        gate.record(20, id, 0, 0, 0, false);
        assertFalse(gate.shouldRequest(59, id, 0, 0, 0, false));
        gate.record(60, id, 0, 0, 0, false);
        assertFalse(gate.shouldRequest(139, id, 0, 0, 0, false));
        assertTrue(gate.shouldRequest(140, id, 0, 0, 0, false));
        assertTrue(gate.shouldRequest(61, UUID.randomUUID(), 0, 0, 0, false));
        gate.record(140, id, 0, 0, 0, true);
        assertTrue(gate.shouldRequest(150, id, 0, 0, 0, false));
    }
}