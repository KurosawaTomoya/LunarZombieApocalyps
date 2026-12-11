package com.lunarzombieapocalyps.runtime;

import java.util.UUID;

/** Main-thread path request throttle with bounded failure backoff. */
final class PursuitPathGate {
    private UUID target;
    private long nextTick;
    private long lastTick;
    private double x;
    private double y;
    private double z;
    private int failures;

    boolean shouldRequest(long tick, UUID id, double px, double py, double pz, boolean hasPath) {
        if (!id.equals(target)) {
            return true;
        }
        if (tick < nextTick) {
            return false;
        }
        double dx = px - x;
        double dy = py - y;
        double dz = pz - z;
        return !hasPath || dx * dx + dy * dy + dz * dz >= 4.0 || tick - lastTick >= 40;
    }

    void record(long tick, UUID id, double px, double py, double pz, boolean success) {
        if (!id.equals(target)) {
            failures = 0;
        }
        target = id;
        x = px;
        y = py;
        z = pz;
        lastTick = tick;
        failures = success ? 0 : Math.min(3, failures + 1);
        nextTick = tick + (success ? 10 : 10L << failures);
    }
}