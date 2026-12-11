package com.lunarzombieapocalyps.runtime;

import com.lunarzombieapocalyps.config.PluginConfig;
import com.lunarzombieapocalyps.rules.ApocalypseRuleEngine;
import com.lunarzombieapocalyps.rules.RuleDecision;
import com.lunarzombieapocalyps.rules.ZombieVariant;
import org.bukkit.Bukkit;
import org.bukkit.GameRules;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Boat;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Minecart;
import org.bukkit.entity.Player;
import org.bukkit.entity.Vehicle;
import org.bukkit.entity.Zombie;
import org.bukkit.entity.minecart.CommandMinecart;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;
import org.bukkit.event.vehicle.VehicleDestroyEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Bounded main-thread controller executing pursuit, digging, villager block placement,
 * and special utility/vehicle destruction without ever forcing chunk loads.
 */
public final class ZombieApocalypseController implements Listener {

    public static final String BYPASS_PERMISSION = "lunarzombieapocalyps.bypass";

    private final Plugin plugin;
    private PluginConfig config;
    private ApocalypseRuleEngine ruleEngine;

    private final Map<UUID, ZombieRuntimeState> states = new HashMap<>();
    private BukkitTask task;
    private long tickCounter;
    private int roundRobinCursor;
    private static final int MAX_PATH_REQUESTS_PER_CYCLE = 8;
    private int pathRequestsRemaining;
    private CompletableFuture<Map<UUID, UUID>> pendingTargets;
    private long pendingTargetsTick;
    private final Map<UUID, PursuitState> pursuitStates = new HashMap<>();

    private static final class PursuitState {
        UUID selectedPlayer;
        long nextScanTick;
        final PursuitPathGate pathGate = new PursuitPathGate();
    }

    public ZombieApocalypseController(Plugin plugin, PluginConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.ruleEngine = new ApocalypseRuleEngine(config);
    }

    public void start() {
        stop();
        Bukkit.getPluginManager().registerEvents(this, plugin);
        if (!config.isEnabled()) {
            return;
        }
        long interval = config.getTickInterval();
        this.task = Bukkit.getScheduler().runTaskTimer(plugin, this::runCycle, interval, interval);
    }

    public void reload(PluginConfig newConfig) {
        stop();
        this.config = newConfig;
        this.ruleEngine = new ApocalypseRuleEngine(newConfig);
        start();
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        HandlerList.unregisterAll(this);
        clearAllBlockCrackOverlays();
        states.clear();
        pursuitStates.clear();
        if (pendingTargets != null) {
            pendingTargets.cancel(false);
            pendingTargets = null;
        }
        roundRobinCursor = 0;
    }

    public int getTrackedZombieCount() {
        return states.size();
    }

    public PluginConfig getConfig() {
        return config;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDeath(EntityDeathEvent event) {
        UUID id = event.getEntity().getUniqueId();
        pursuitStates.remove(id);
        ZombieRuntimeState removed = states.remove(id);
        if (removed != null) {
            clearCrackOverlay(removed);
        }
    }

    private void runCycle() {
        if (!config.isEnabled()) {
            return;
        }
        tickCounter += config.getTickInterval();
        pathRequestsRemaining = MAX_PATH_REQUESTS_PER_CYCLE;
        if (pendingTargets != null && pendingTargets.isDone()) {
            if (!pendingTargets.isCompletedExceptionally() && tickCounter - pendingTargetsTick <= Math.max(20, config.getTickInterval())) {
                pendingTargets.join().forEach((id, playerId) -> {
                    PursuitState pursuit = pursuitStates.get(id);
                    if (pursuit != null) {
                        pursuit.selectedPlayer = playerId;
                    }
                });
            }
            pendingTargets = null;
        }
        Map<UUID, List<PursuitSelector.Point>> playerSnapshots = new HashMap<>();
        Map<UUID, Player> eligiblePlayers = new HashMap<>();
        List<PursuitSelector.Point> targetQueries = new ArrayList<>();

        List<Zombie> candidates = new ArrayList<>();
        for (World world : Bukkit.getWorlds()) {
            if (!config.isWorldAllowed(world.getName())) {
                continue;
            }
            if (world.getPlayers().isEmpty()) {
                continue;
            }
            List<PursuitSelector.Point> players = new ArrayList<>();
            for (Player player : world.getPlayers()) {
                if (player.isOnline() && player.isValid() && !player.isDead()
                        && config.getTargetGameModes().contains(player.getGameMode())
                        && !player.hasPermission(BYPASS_PERMISSION)) {
                    Location location = player.getLocation();
                    players.add(new PursuitSelector.Point(player.getUniqueId(), world.getUID(),
                            location.getX(), location.getY(), location.getZ()));
                    eligiblePlayers.put(player.getUniqueId(), player);
                }
            }
            playerSnapshots.put(world.getUID(), List.copyOf(players));
            candidates.addAll(world.getEntitiesByClass(Zombie.class));
        }

        if (candidates.isEmpty()) {
            pruneStaleStates();
            return;
        }

        int total = candidates.size();
        int budgetZombies = Math.min(total, config.getMaxZombiesPerCycle());
        int blockOpsUsed = 0;
        int vehicleOpsUsed = 0;
        int startIdx = roundRobinCursor % total;

        for (int i = 0; i < budgetZombies; i++) {
            Zombie zombie = candidates.get((startIdx + i) % total);
            if (!zombie.isValid() || zombie.isDead()) {
                continue;
            }
            ZombieVariant variant = ZombieVariant.fromEntityType(zombie.getType());
            if (variant == null) {
                continue;
            }
            World world = zombie.getWorld();
            Location zLoc = zombie.getLocation();
            if (!isChunkLoadedForBlock(world, zLoc.getBlockX(), zLoc.getBlockZ())) {
                continue;
            }

            ZombieRuntimeState state = states.computeIfAbsent(
                    zombie.getUniqueId(),
                    id -> new ZombieRuntimeState(id, tickCounter)
            );
            state.touch(tickCounter);

            boolean isBaby = !zombie.isAdult();
            PursuitState pursuit = pursuitStates.computeIfAbsent(zombie.getUniqueId(), id -> new PursuitState());
            if (pendingTargets == null && tickCounter >= pursuit.nextScanTick) {
                targetQueries.add(new PursuitSelector.Point(zombie.getUniqueId(), world.getUID(),
                        zLoc.getX(), zLoc.getY(), zLoc.getZ()));
                pursuit.nextScanTick = tickCounter + 20;
            }
            Player target = acquireAndTrackPlayer(zombie, pursuit, eligiblePlayers);

            if (!isMobGriefingAllowed(world)) {
                continue;
            }

            // 1. All zombie variants can break boats and minecarts within radius 3 at any height.
            if (vehicleOpsUsed < config.getMaxVehicleBreaksPerCycle() && state.canBreakVehicle(tickCounter)) {
                if (tryBreakNearbyVehicle(zombie, variant, isBaby, state)) {
                    vehicleOpsUsed++;
                    continue;
                }
            }

            if (blockOpsUsed >= config.getMaxBlockOpsPerCycle()) {
                continue;
            }

            // 2. All zombie variants can break special utility blocks (torches, lanterns, campfires, jack-o-lanterns)
            // at any height within radius 3.
            if (state.canBreakUtility(tickCounter)) {
                if (tryBreakNearbyUtilityBlock(zombie, variant, isBaby, state)) {
                    blockOpsUsed++;
                    continue;
                }
            }

            if (target == null) {
                continue;
            }

            // 3. Dig through obstructing walls/ceilings/floors toward the pursued player.
            if (state.canDig(tickCounter)) {
                if (tryDigTowardTarget(zombie, variant, isBaby, target, state)) {
                    blockOpsUsed++;
                    continue;
                }
            }

            // 4. Bridge/pillar toward the player; placement rules enforce variant-specific Y limits.
            if ((variant.canPlaceAndBreakAnyHeight() || config.isStandardPlaceEnabled()) && state.canPlace(tickCounter)) {
                if (tryPlaceBlock(zombie, variant, isBaby, target, state)) {
                    blockOpsUsed++;
                }
            }
        }

        if (!targetQueries.isEmpty()) {
            List<PursuitSelector.Point> queries = List.copyOf(targetQueries);
            Map<UUID, List<PursuitSelector.Point>> snapshots = Map.copyOf(playerSnapshots);
            double horizontalRange = config.getPursuitRange();
            double verticalRange = config.getPursuitVerticalRange();
            CompletableFuture<Map<UUID, UUID>> result = new CompletableFuture<>();
            pendingTargets = result;
            pendingTargetsTick = tickCounter;
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
                if (result.isCancelled()) {
                    return;
                }
                try {
                    result.complete(PursuitSelector.select(queries, snapshots, horizontalRange, verticalRange));
                } catch (RuntimeException exception) {
                    plugin.getLogger().warning("Async pursuit selection failed: " + exception);
                    result.completeExceptionally(exception);
                }
            });
        }
        roundRobinCursor = (startIdx + (budgetZombies == total
                ? Math.min(MAX_PATH_REQUESTS_PER_CYCLE, total - 1) : budgetZombies)) % total;
        pruneStaleStates();
    }

    private Player acquireAndTrackPlayer(Zombie zombie, PursuitState pursuit, Map<UUID, Player> players) {
        Location origin = zombie.getLocation();
        AttributeInstance followAttr = zombie.getAttribute(Attribute.FOLLOW_RANGE);
        double followRange = Math.hypot(config.getPursuitRange(), config.getPursuitVerticalRange());
        if (followAttr != null && followAttr.getBaseValue() != followRange) {
            followAttr.setBaseValue(followRange);
        }
        Player target = players.get(pursuit.selectedPlayer);
        if (!isValidPursuitTarget(target, origin)) {
            target = zombie.getTarget() instanceof Player current ? players.get(current.getUniqueId()) : null;
        }
        if (!isValidPursuitTarget(target, origin)) {
            pursuit.selectedPlayer = null;
            if (zombie.getTarget() instanceof Player) {
                zombie.setTarget(null);
                zombie.getPathfinder().stopPathfinding();
            }
            return null;
        }
        LivingEntity current = zombie.getTarget();
        if (current == null || !current.getUniqueId().equals(target.getUniqueId())) {
            EntityTargetLivingEntityEvent event = new EntityTargetLivingEntityEvent(
                    zombie, target, EntityTargetEvent.TargetReason.CLOSEST_PLAYER);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled() || !(event.getTarget() instanceof Player resolved)
                    || !players.containsKey(resolved.getUniqueId()) || !isValidPursuitTarget(resolved, origin)) {
                return null;
            }
            zombie.setTarget(resolved);
            if (!(zombie.getTarget() instanceof Player actual)
                    || !players.containsKey(actual.getUniqueId()) || !isValidPursuitTarget(actual, origin)) {
                return null;
            }
            target = actual;
        }
        Location destination = target.getLocation();
        if (pathRequestsRemaining > 0 && pursuit.pathGate.shouldRequest(
                tickCounter, target.getUniqueId(), destination.getX(), destination.getY(), destination.getZ(),
                zombie.getPathfinder().hasPath())) {
            pathRequestsRemaining--;
            boolean success = zombie.getPathfinder().moveTo(target, config.getMoveSpeed());
            pursuit.pathGate.record(tickCounter, target.getUniqueId(),
                    destination.getX(), destination.getY(), destination.getZ(), success);
        }
        return target;
    }

    private boolean isValidPursuitTarget(Player player, Location origin) {
        if (player == null || !player.isOnline() || !player.isValid() || player.isDead()
                || player.getWorld() != origin.getWorld()
                || !config.getTargetGameModes().contains(player.getGameMode())) {
            return false;
        }
        Location destination = player.getLocation();
        double dx = destination.getX() - origin.getX();
        double dz = destination.getZ() - origin.getZ();
        double range = config.getPursuitRange() + 1.0e-9;
        return dx * dx + dz * dz <= range * range
                && Math.abs(destination.getY() - origin.getY()) <= config.getPursuitVerticalRange() + 1.0e-9;
    }
    private boolean tryBreakNearbyVehicle(
            Zombie zombie,
            ZombieVariant variant,
            boolean isBaby,
            ZombieRuntimeState state
    ) {
        double radius = config.getInteractionRadius();
        Location origin = zombie.getLocation();
        List<Vehicle> nearby = new ArrayList<>();

        for (Entity entity : zombie.getWorld().getNearbyEntities(origin, radius, radius, radius)) {
            if (!(entity instanceof Vehicle vehicle) || !vehicle.isValid() || vehicle.isDead()) {
                continue;
            }
            if (!(vehicle instanceof Boat || vehicle instanceof Minecart)) {
                continue;
            }
            double dist = origin.distance(vehicle.getLocation());
            if (dist <= radius + 1.0e-9) {
                nearby.add(vehicle);
            }
        }
        if (nearby.isEmpty()) {
            return false;
        }
        nearby.sort(Comparator.comparingDouble(v -> origin.distanceSquared(v.getLocation())));

        for (Vehicle vehicle : nearby) {
            boolean isCommandCart = vehicle instanceof CommandMinecart;
            boolean hasInventory = vehicle instanceof InventoryHolder;
            double dist = origin.distance(vehicle.getLocation());
            RuleDecision decision = ruleEngine.canBreakVehicle(
                    variant,
                    isBaby,
                    true,
                    isCommandCart,
                    hasInventory,
                    dist
            );
            if (!decision.allowed()) {
                continue;
            }
            if (destroyVehicleSafely(zombie, vehicle)) {
                state.setVehicleBreakCooldown(tickCounter, config.getVehicleBreakCooldownTicks());
                return true;
            }
        }
        return false;
    }

    private boolean destroyVehicleSafely(Zombie zombie, Vehicle vehicle) {
        VehicleDamageEvent damageEvent = new VehicleDamageEvent(vehicle, zombie, 40.0);
        Bukkit.getPluginManager().callEvent(damageEvent);
        if (damageEvent.isCancelled()) {
            return false;
        }

        VehicleDestroyEvent destroyEvent = new VehicleDestroyEvent(vehicle, zombie);
        Bukkit.getPluginManager().callEvent(destroyEvent);
        if (destroyEvent.isCancelled()) {
            return false;
        }

        Location dropLoc = vehicle.getLocation();
        World world = vehicle.getWorld();

        // Eject passengers safely before removing the vehicle.
        vehicle.eject();

        // Never silently delete inventory contents if inventory vehicle breaking was explicitly enabled.
        if (vehicle instanceof InventoryHolder holder) {
            Inventory inv = holder.getInventory();
            for (ItemStack item : inv.getContents()) {
                if (item != null && !item.getType().isAir()) {
                    world.dropItemNaturally(dropLoc, item.clone());
                }
            }
            inv.clear();
        }

        if (config.isDropBrokenBlocks()) {
            Material dropMat = null;
            if (vehicle instanceof Boat boat) {
                dropMat = boat.getBoatMaterial();
            } else if (vehicle instanceof Minecart minecart) {
                dropMat = minecart.getMinecartMaterial();
            }
            if (dropMat != null && !dropMat.isAir()) {
                world.dropItemNaturally(dropLoc, new ItemStack(dropMat, 1));
            }
        }

        zombie.swingMainHand();
        world.playSound(dropLoc, Sound.ENTITY_ZOMBIE_BREAK_WOODEN_DOOR, SoundCategory.HOSTILE, 0.7f, 1.1f);
        vehicle.remove();
        return true;
    }

    private boolean tryBreakNearbyUtilityBlock(
            Zombie zombie,
            ZombieVariant variant,
            boolean isBaby,
            ZombieRuntimeState state
    ) {
        World world = zombie.getWorld();
        Location origin = zombie.getLocation();
        double radius = config.getInteractionRadius();
        int intRadius = (int) Math.ceil(radius);
        int cx = origin.getBlockX();
        int cy = origin.getBlockY();
        int cz = origin.getBlockZ();

        Block nearestUtility = null;
        double nearestDistSq = Double.MAX_VALUE;

        for (int dx = -intRadius; dx <= intRadius; dx++) {
            int bx = cx + dx;
            for (int dz = -intRadius; dz <= intRadius; dz++) {
                int bz = cz + dz;
                if (!isChunkLoadedForBlock(world, bx, bz)) {
                    continue;
                }
                for (int dy = -intRadius; dy <= intRadius; dy++) {
                    int by = cy + dy;
                    if (by < world.getMinHeight() || by >= world.getMaxHeight()) {
                        continue;
                    }
                    Block candidate = world.getBlockAt(bx, by, bz);
                    Material mat = candidate.getType();
                    if (!ruleEngine.isSpecialUtilityBlock(mat)) {
                        continue;
                    }
                    double dist = distanceToBlockCenter(origin, candidate);
                    if (!ruleEngine.isWithinInteractionRadius(dist)) {
                        continue;
                    }
                    double distSq = dist * dist;
                    if (distSq < nearestDistSq) {
                        RuleDecision decision = ruleEngine.canBreakBlock(
                                variant,
                                isBaby,
                                mat,
                                by,
                                dist,
                                isContainerBlock(candidate),
                                candidate.isLiquid()
                        );
                        if (decision.allowed()) {
                            nearestDistSq = distSq;
                            nearestUtility = candidate;
                        }
                    }
                }
            }
        }

        if (nearestUtility == null) {
            return false;
        }
        if (breakBlockWithEvent(zombie, nearestUtility, state)) {
            state.setUtilityBreakCooldown(tickCounter, config.getUtilityBreakCooldownTicks());
            return true;
        }
        return false;
    }

    private boolean tryDigTowardTarget(
            Zombie zombie,
            ZombieVariant variant,
            boolean isBaby,
            Player target,
            ZombieRuntimeState state
    ) {
        World world = zombie.getWorld();
        Location zLoc = zombie.getLocation();
        Location tLoc = target.getLocation();

        // If already close enough in direct melee and unobstructed, let vanilla attack handle it.
        if (zLoc.distanceSquared(tLoc) < 2.25 && zombie.hasLineOfSight(target)) {
            clearCrackOverlay(state);
            return false;
        }

        List<Block> digCandidates = collectDigCandidates(world, zLoc, tLoc, isBaby);
        for (Block block : digCandidates) {
            double dist = distanceToBlockCenter(zLoc, block);
            RuleDecision decision = ruleEngine.canBreakBlock(
                    variant,
                    isBaby,
                    block.getType(),
                    block.getY(),
                    dist,
                    isContainerBlock(block),
                    block.isLiquid()
            );
            if (!decision.allowed()) {
                continue;
            }

            float hardness = block.getType().getHardness();
            int requiredSteps = ruleEngine.computeRequiredDigSteps(hardness, ruleEngine.isSpecialUtilityBlock(block.getType()));
            if (requiredSteps == Integer.MAX_VALUE) {
                continue;
            }

            int progress = state.advanceDigProgress(block.getLocation());
            zombie.lookAt(block.getLocation().toCenterLocation());
            zombie.swingMainHand();

            if (progress < requiredSteps) {
                float stage = Math.min(0.95f, (float) progress / (float) requiredSteps);
                sendBlockCrack(block.getLocation(), stage, state.getCrackEntityId());
                world.playSound(block.getLocation(), block.getBlockSoundGroup().getHitSound(), SoundCategory.HOSTILE, 0.7f, 1.0f);
                state.setDigCooldown(tickCounter, config.getDigCooldownTicks());
                return true;
            }

            boolean broken = breakBlockWithEvent(zombie, block, state);
            if (broken) {
                state.setDigCooldown(tickCounter, config.getDigCooldownTicks());
                return true;
            }
            // If a protection plugin cancelled the event, clear crack progress and try next candidate.
            clearCrackOverlay(state);
        }
        return false;
    }

    private List<Block> collectDigCandidates(World world, Location zLoc, Location tLoc, boolean isBaby) {
        List<Block> candidates = new ArrayList<>(8);
        int zx = zLoc.getBlockX();
        int zy = zLoc.getBlockY();
        int zz = zLoc.getBlockZ();

        double dx = tLoc.getX() - zLoc.getX();
        double dy = tLoc.getY() - zLoc.getY();
        double dz = tLoc.getZ() - zLoc.getZ();

        int stepX = Integer.compare((int) Math.round(Math.signum(dx) * (Math.abs(dx) > 0.35 ? 1 : 0)), 0);
        int stepZ = Integer.compare((int) Math.round(Math.signum(dz) * (Math.abs(dz) > 0.35 ? 1 : 0)), 0);
        if (Math.abs(dx) >= Math.abs(dz) && Math.abs(dx) > 0.35) {
            stepX = dx > 0 ? 1 : -1;
            stepZ = Math.abs(dz) > Math.abs(dx) * 0.6 ? (dz > 0 ? 1 : -1) : 0;
        } else if (Math.abs(dz) > 0.35) {
            stepZ = dz > 0 ? 1 : -1;
            stepX = Math.abs(dx) > Math.abs(dz) * 0.6 ? (dx > 0 ? 1 : -1) : 0;
        }

        // If target is clearly above, clear overhead ceiling first.
        if (dy > 1.2) {
            addCandidateIfLoaded(candidates, world, zx, zy + (isBaby ? 1 : 2), zz);
            if (stepX != 0 || stepZ != 0) {
                addCandidateIfLoaded(candidates, world, zx + stepX, zy + (isBaby ? 1 : 2), zz + stepZ);
            }
        }

        // Forward wall blocks (head level first for adult, then foot level).
        if (stepX != 0 || stepZ != 0) {
            if (!isBaby) {
                addCandidateIfLoaded(candidates, world, zx + stepX, zy + 1, zz + stepZ);
            }
            addCandidateIfLoaded(candidates, world, zx + stepX, zy, zz + stepZ);
            if (stepX != 0 && stepZ != 0) {
                addCandidateIfLoaded(candidates, world, zx + stepX, zy, zz);
                addCandidateIfLoaded(candidates, world, zx, zy, zz + stepZ);
            }
        }

        // If target is clearly below, dig floor beneath or ahead-below.
        if (dy < -1.2) {
            if (stepX != 0 || stepZ != 0) {
                addCandidateIfLoaded(candidates, world, zx + stepX, zy - 1, zz + stepZ);
            }
            addCandidateIfLoaded(candidates, world, zx, zy - 1, zz);
        }

        return candidates;
    }

    private boolean tryPlaceBlock(
            Zombie zombie,
            ZombieVariant variant,
            boolean isBaby,
            Player target,
            ZombieRuntimeState state
    ) {
        World world = zombie.getWorld();
        Location zLoc = zombie.getLocation();
        Location tLoc = target.getLocation();
        int zx = zLoc.getBlockX();
        int zy = zLoc.getBlockY();
        int zz = zLoc.getBlockZ();

        double dx = tLoc.getX() - zLoc.getX();
        double dy = tLoc.getY() - zLoc.getY();
        double dz = tLoc.getZ() - zLoc.getZ();
        boolean villager = variant.canPlaceAndBreakAnyHeight();
        Material placeMaterial = variant.isNetherrackOnlyDigger() ? Material.NETHERRACK
                : (villager ? config.getVillagerPlaceMaterial() : config.getStandardPlaceMaterial());
        boolean allowPillaring = villager ? config.isVillagerAllowPillaring() : config.isStandardAllowPillaring();
        boolean allowBridging = villager ? config.isVillagerAllowBridging() : config.isStandardAllowBridging();

        // Option A: Pillar upward if target is higher and overhead is clear.
        if (allowPillaring && dy > 1.35) {
            int clearanceY = zy + (isBaby ? 1 : 2);
            if (isChunkLoadedForBlock(world, zx, zz)
                    && zy >= world.getMinHeight()
                    && clearanceY < world.getMaxHeight()) {
                Block feetBlock = world.getBlockAt(zx, zy, zz);
                Block headClear = world.getBlockAt(zx, clearanceY, zz);
                Block belowFeet = zy - 1 >= world.getMinHeight() ? world.getBlockAt(zx, zy - 1, zz) : null;
                boolean supportedBelow = belowFeet != null && belowFeet.getType().isSolid();
                if (supportedBelow && feetBlock.getType().isAir() && headClear.getType().isAir()) {
                    if (!hasOtherLivingEntityInside(world, feetBlock, zombie.getUniqueId())) {
                        double dist = distanceToBlockCenter(zLoc, feetBlock);
                        RuleDecision decision = ruleEngine.canPlaceBlock(
                                variant,
                                isBaby,
                                feetBlock.getType(),
                                placeMaterial,
                                feetBlock.getY(),
                                dist,
                                feetBlock.isLiquid()
                        );
                        if (decision.allowed() && placeBlockWithEvent(zombie, feetBlock, placeMaterial)) {
                            // Safely lift the zombie onto the newly placed block.
                            Location lifted = zLoc.clone().add(0.0, 1.05, 0.0);
                            zombie.teleport(lifted);
                            zombie.setVelocity(new Vector(0.0, 0.15, 0.0));
                            state.setPlaceCooldown(tickCounter, config.getPlaceCooldownTicks());
                            return true;
                        }
                    }
                }
            }
        }

        // Option B: Bridge across air gap toward target.
        if (allowBridging && (Math.abs(dx) > 0.75 || Math.abs(dz) > 0.75)) {
            int stepX = Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? 1 : -1) : 0;
            int stepZ = Math.abs(dz) > Math.abs(dx) ? (dz > 0 ? 1 : -1) : 0;
            int bx = zx + stepX;
            int by = zy - 1;
            int bz = zz + stepZ;
            if (isChunkLoadedForBlock(world, bx, bz) && by >= world.getMinHeight() && by < world.getMaxHeight()) {
                Block bridgeBlock = world.getBlockAt(bx, by, bz);
                double dist = distanceToBlockCenter(zLoc, bridgeBlock);
                RuleDecision decision = ruleEngine.canPlaceBlock(
                        variant,
                        isBaby,
                        bridgeBlock.getType(),
                        placeMaterial,
                        bridgeBlock.getY(),
                        dist,
                        bridgeBlock.isLiquid()
                );
                if (decision.allowed() && !hasOtherLivingEntityInside(world, bridgeBlock, zombie.getUniqueId())) {
                    if (placeBlockWithEvent(zombie, bridgeBlock, placeMaterial)) {
                        state.setPlaceCooldown(tickCounter, config.getPlaceCooldownTicks());
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private boolean breakBlockWithEvent(Zombie zombie, Block block, ZombieRuntimeState state) {
        BlockData originalData = block.getBlockData();
        boolean preserveWater = config.isPreserveWaterloggedFluid()
                && originalData instanceof Waterlogged wl
                && wl.isWaterlogged();

        BlockData replacementData = preserveWater
                ? Material.WATER.createBlockData()
                : Material.AIR.createBlockData();

        EntityChangeBlockEvent event = new EntityChangeBlockEvent(zombie, block, replacementData);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }

        World world = block.getWorld();
        Location center = block.getLocation().toCenterLocation();
        world.playSound(center, block.getBlockSoundGroup().getBreakSound(), SoundCategory.HOSTILE, 0.9f, 1.0f);
        world.spawnParticle(Particle.BLOCK, center, 12, 0.25, 0.25, 0.25, originalData);

        if (preserveWater) {
            BlockState rawState = block.getState(false);
            if (rawState instanceof InventoryHolder holder) {
                Inventory inv = holder.getInventory();
                for (ItemStack item : inv.getContents()) {
                    if (item != null && !item.getType().isAir()) {
                        world.dropItemNaturally(center, item.clone());
                    }
                }
                inv.clear();
            }
            if (config.isDropBrokenBlocks()) {
                for (ItemStack drop : block.getDrops()) {
                    if (drop != null && !drop.getType().isAir()) {
                        world.dropItemNaturally(center, drop);
                    }
                }
            }
            block.setBlockData(replacementData, true);
        } else if (config.isDropBrokenBlocks()) {
            block.breakNaturally();
        } else {
            // Even when dropBrokenBlocks=false, never silently erase container inventories.
            if (isContainerBlock(block)) {
                block.breakNaturally();
            } else {
                block.setBlockData(replacementData, true);
            }
        }

        clearCrackOverlay(state);
        return true;
    }

    private boolean placeBlockWithEvent(Zombie zombie, Block targetBlock, Material placeMaterial) {
        BlockData placeData = placeMaterial.createBlockData();
        EntityChangeBlockEvent event = new EntityChangeBlockEvent(zombie, targetBlock, placeData);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return false;
        }
        targetBlock.setBlockData(placeData, true);
        zombie.swingMainHand();
        targetBlock.getWorld().playSound(
                targetBlock.getLocation().toCenterLocation(),
                targetBlock.getBlockSoundGroup().getPlaceSound(),
                SoundCategory.HOSTILE,
                0.85f,
                1.0f
        );
        return true;
    }

    private void addCandidateIfLoaded(List<Block> list, World world, int x, int y, int z) {
        if (y < world.getMinHeight() || y >= world.getMaxHeight()) {
            return;
        }
        if (!isChunkLoadedForBlock(world, x, z)) {
            return;
        }
        Block block = world.getBlockAt(x, y, z);
        if (!block.getType().isAir()) {
            list.add(block);
        }
    }

    private boolean hasOtherLivingEntityInside(World world, Block block, UUID ignoredEntityId) {
        BoundingBox box = BoundingBox.of(block);
        for (Entity entity : world.getNearbyEntities(box)) {
            if (entity instanceof LivingEntity && !entity.getUniqueId().equals(ignoredEntityId)) {
                return true;
            }
        }
        return false;
    }

    private boolean isContainerBlock(Block block) {
        BlockState state = block.getState(false);
        return state instanceof Container || state instanceof InventoryHolder;
    }

    private boolean isMobGriefingAllowed(World world) {
        if (!config.isRespectMobGriefingGameRule()) {
            return true;
        }
        Boolean value = world.getGameRuleValue(GameRules.MOB_GRIEFING);
        return value == null || value;
    }

    private static boolean isChunkLoadedForBlock(World world, int blockX, int blockZ) {
        return world.isChunkLoaded(blockX >> 4, blockZ >> 4);
    }

    private static double distanceToBlockCenter(Location entityLoc, Block block) {
        double dx = entityLoc.getX() - (block.getX() + 0.5);
        double dy = entityLoc.getY() - (block.getY() + 0.5);
        double dz = entityLoc.getZ() - (block.getZ() + 0.5);
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    private void sendBlockCrack(Location blockLocation, float progress, int sourceId) {
        World world = blockLocation.getWorld();
        if (world == null) {
            return;
        }
        for (Player player : world.getPlayers()) {
            if (player.getLocation().distanceSquared(blockLocation) <= 4096.0) {
                player.sendBlockDamage(blockLocation, progress, sourceId);
            }
        }
    }

    private void clearCrackOverlay(ZombieRuntimeState state) {
        Location loc = state.getDiggingBlockLocation();
        if (loc != null) {
            sendBlockCrack(loc, 0.0f, state.getCrackEntityId());
            state.clearDigProgress();
        }
    }

    private void clearAllBlockCrackOverlays() {
        for (ZombieRuntimeState state : states.values()) {
            clearCrackOverlay(state);
        }
    }

    private void pruneStaleStates() {
        long staleCutoff = tickCounter - config.getStaleStateTicks();
        Iterator<Map.Entry<UUID, ZombieRuntimeState>> it = states.entrySet().iterator();
        while (it.hasNext()) {
            ZombieRuntimeState state = it.next().getValue();
            if (state.getLastSeenTick() < staleCutoff) {
                clearCrackOverlay(state);
                pursuitStates.remove(state.getZombieId());
                it.remove();
            }
        }
    }
}
