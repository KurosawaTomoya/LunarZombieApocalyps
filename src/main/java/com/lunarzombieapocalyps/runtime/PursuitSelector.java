package com.lunarzombieapocalyps.runtime;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Immutable numeric snapshots only; no Bukkit access on the worker thread. */
final class PursuitSelector {
    record Point(UUID id, UUID world, double x, double y, double z) {}

    static Map<UUID, UUID> select(List<Point> zombies, Map<UUID, List<Point>> players,
                                  double horizontalRange, double verticalRange) {
        Map<UUID, UUID> targets = new HashMap<>();
        double rangeSquared = (horizontalRange + 1.0e-9) * (horizontalRange + 1.0e-9);
        for (Point zombie : zombies) {
            UUID best = null;
            double bestDistance = Double.POSITIVE_INFINITY;
            for (Point player : players.getOrDefault(zombie.world(), List.of())) {
                double dy = player.y() - zombie.y();
                if (Math.abs(dy) > verticalRange + 1.0e-9) {
                    continue;
                }
                double dx = player.x() - zombie.x();
                double dz = player.z() - zombie.z();
                double horizontal = dx * dx + dz * dz;
                double distance = horizontal + dy * dy;
                if (horizontal <= rangeSquared && distance < bestDistance) {
                    best = player.id();
                    bestDistance = distance;
                }
            }
            targets.put(zombie.id(), best);
        }
        return targets;
    }

    private PursuitSelector() {}
}