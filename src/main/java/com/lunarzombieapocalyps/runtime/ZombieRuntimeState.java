package com.lunarzombieapocalyps.runtime;

import org.bukkit.Location;

import java.util.Objects;
import java.util.UUID;

/**
 * Per-zombie runtime cooldown and progressive digging state.
 */
public final class ZombieRuntimeState {

    private final UUID zombieId;
    private final int crackEntityId;

    private long lastSeenTick;
    private long nextDigTick;
    private long nextPlaceTick;
    private long nextUtilityBreakTick;
    private long nextVehicleBreakTick;

    private Location diggingBlockLocation;
    private int digProgressSteps;

    public ZombieRuntimeState(UUID zombieId, long currentTick) {
        this.zombieId = zombieId;
        this.crackEntityId = 0x4C5A0000 ^ (zombieId.hashCode() & 0x0000FFFF);
        this.lastSeenTick = currentTick;
    }

    public UUID getZombieId() {
        return zombieId;
    }

    public int getCrackEntityId() {
        return crackEntityId;
    }

    public long getLastSeenTick() {
        return lastSeenTick;
    }

    public void touch(long currentTick) {
        this.lastSeenTick = currentTick;
    }

    public boolean canDig(long currentTick) {
        return currentTick >= nextDigTick;
    }

    public void setDigCooldown(long currentTick, int cooldownTicks) {
        this.nextDigTick = currentTick + cooldownTicks;
    }

    public boolean canPlace(long currentTick) {
        return currentTick >= nextPlaceTick;
    }

    public void setPlaceCooldown(long currentTick, int cooldownTicks) {
        this.nextPlaceTick = currentTick + cooldownTicks;
    }

    public boolean canBreakUtility(long currentTick) {
        return currentTick >= nextUtilityBreakTick;
    }

    public void setUtilityBreakCooldown(long currentTick, int cooldownTicks) {
        this.nextUtilityBreakTick = currentTick + cooldownTicks;
    }

    public boolean canBreakVehicle(long currentTick) {
        return currentTick >= nextVehicleBreakTick;
    }

    public void setVehicleBreakCooldown(long currentTick, int cooldownTicks) {
        this.nextVehicleBreakTick = currentTick + cooldownTicks;
    }

    public Location getDiggingBlockLocation() {
        return diggingBlockLocation;
    }

    public int advanceDigProgress(Location blockLocation) {
        if (diggingBlockLocation == null || !isSameBlock(diggingBlockLocation, blockLocation)) {
            diggingBlockLocation = blockLocation.toBlockLocation();
            digProgressSteps = 1;
        } else {
            digProgressSteps++;
        }
        return digProgressSteps;
    }

    public void clearDigProgress() {
        diggingBlockLocation = null;
        digProgressSteps = 0;
    }

    public static boolean isSameBlock(Location a, Location b) {
        return a != null && b != null
                && Objects.equals(a.getWorld(), b.getWorld())
                && a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }
}
