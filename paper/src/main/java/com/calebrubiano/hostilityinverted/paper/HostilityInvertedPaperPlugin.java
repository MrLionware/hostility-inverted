package com.calebrubiano.hostilityinverted.paper;

import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Creeper;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EvokerFangs;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Monster;
import org.bukkit.entity.EnderDragon;
import org.bukkit.entity.Pillager;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.SpawnCategory;
import org.bukkit.entity.Villager;
import org.bukkit.entity.Warden;
import org.bukkit.entity.Wither;
import org.bukkit.entity.Witch;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabExecutor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EntityEquipment;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public final class HostilityInvertedPaperPlugin extends JavaPlugin implements Listener, TabExecutor {
    private static final String ILLAGER_ALLY_TAG = "hostility_inverted_ally";
    private static final String LIGHT_INVERSION_DEBUG_TAG = "hostility_inverted_light_debug";
    private static final String SUNLIGHT_BURN_TAG = "hostility_inverted_sun_burning";
    private static final String PROVOKED_HOSTILE_TAG = "hostility_inverted_provoked_hostile";

    private static final int PASSIVE_UPDATE_INTERVAL_TICKS = 2;
    private static final int RAID_UPDATE_INTERVAL_TICKS = 10;
    private static final int PASSIVE_DAY_SPAWN_BOOST_INTERVAL_TICKS = 20;
    private static final int PASSIVE_DAY_SPAWN_ATTEMPTS_PER_PLAYER = 2;
    private static final int PASSIVE_DAY_SPAWN_MIN_DISTANCE = 24;
    private static final int PASSIVE_DAY_SPAWN_MAX_DISTANCE = 48;
    private static final int PASSIVE_DAY_SPAWN_POSITION_TRIES = 8;
    private static final int PASSIVE_DAY_SPAWN_MAX_NEARBY = 28;
    private static final int INVERTED_SLEEP_ANIMATION_TICKS = 30;
    private static final int PASSIVE_ATTACK_INTERVAL_TICKS = 20;
    private static final int SUNLIGHT_BURN_DURATION_TICKS = 8 * 20;
    private static final double SUNLIGHT_BURN_DAMAGE_MULTIPLIER = 0.75;
    private static final int LIGHT_INVERSION_UPDATE_INTERVAL_TICKS = 4;
    private static final int LIGHT_INVERSION_DEBUG_INTERVAL_TICKS = 20;
    private static final int LIGHT_INVERSION_DARKNESS_CONFIRM_ENTER_STEPS = 3;
    private static final int LIGHT_INVERSION_DARKNESS_CONFIRM_EXIT_STEPS = 2;
    private static final int LIGHT_INVERSION_BRIGHTNESS_CONFIRM_FROM_NIGHT_VISION_STEPS = 3;
    private static final int LIGHT_INVERSION_MODE_HOLD_TICKS = 24;
    private static final int LIGHT_INVERSION_BLINDNESS_DURATION_TICKS = 80;
    private static final int LIGHT_INVERSION_BLINDNESS_REFRESH_THRESHOLD_TICKS = 30;
    private static final int LIGHT_INVERSION_NIGHT_VISION_DURATION_TICKS = 320;
    private static final int LIGHT_INVERSION_NIGHT_VISION_REFRESH_THRESHOLD_TICKS = 220;
    private static final double LIGHT_INVERSION_STRENGTH_STEP = 0.18;
    private static final double LIGHT_INVERSION_MILD_BLINDNESS_MIN_STRENGTH = 0.50;
    private static final double LIGHT_INVERSION_MILD_BLINDNESS_EXIT_STRENGTH = 0.44;
    private static final double LIGHT_INVERSION_STRONG_BLINDNESS_MIN_STRENGTH = 0.78;
    private static final double LIGHT_INVERSION_BLINDNESS_FORCE_ENTER_SUNLIGHT = 0.62;
    private static final double LIGHT_INVERSION_BLINDNESS_FORCE_EXIT_SUNLIGHT = 0.50;
    private static final double LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_ENTER_MIN_AVERAGE_SKY_LIGHT = 7.0;
    private static final double LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_EXIT_MIN_AVERAGE_SKY_LIGHT = 6.0;
    private static final int LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_ENTER_MIN_MAX_SKY_LIGHT = 10;
    private static final int LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_EXIT_MIN_MAX_SKY_LIGHT = 8;
    private static final long LIGHT_INVERSION_DAYLIGHT_FORCE_START = 1000L;
    private static final long LIGHT_INVERSION_DAYLIGHT_FORCE_END = 12000L;
    private static final double LIGHT_INVERSION_DAYLIGHT_FORCE_ENTER_MIN_REGIONAL_AVERAGE_SKY_LIGHT = 8.0;
    private static final double LIGHT_INVERSION_DAYLIGHT_FORCE_EXIT_MIN_REGIONAL_AVERAGE_SKY_LIGHT = 7.0;
    private static final double LIGHT_INVERSION_DAYLIGHT_FORCE_ENTER_MIN_REGIONAL_BRIGHT_FRACTION = 0.45;
    private static final double LIGHT_INVERSION_DAYLIGHT_FORCE_EXIT_MIN_REGIONAL_BRIGHT_FRACTION = 0.35;
    private static final long LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START = 13000L;
    private static final long LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_END = 23000L;
    private static final long LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_START = 12000L;
    private static final long LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_END = 1000L;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_OCCLUSION = 3.4;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_OCCLUSION = 2.6;
    private static final int LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS = 1;
    private static final int LIGHT_INVERSION_DAYTIME_DARKNESS_SKY_SCAN_DEPTH = 32;
    private static final int LIGHT_INVERSION_DAYTIME_BRIGHT_SKY_LIGHT_LEVEL = 14;
    private static final int LIGHT_INVERSION_DAYTIME_REGIONAL_BRIGHT_SKY_LIGHT_LEVEL = 8;
    private static final double LIGHT_INVERSION_LEAF_OCCLUSION_WEIGHT = 0.20;
    private static final int LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS = 10;
    private static final int LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS = 12;
    private static final int LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_STEP = 2;
    private static final int LIGHT_INVERSION_DAYTIME_SURFACE_DEEP_DEPTH = 12;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MAX_REGIONAL_AVERAGE_SKY_LIGHT = 2.4;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MAX_REGIONAL_AVERAGE_SKY_LIGHT = 3.4;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MAX_REGIONAL_BRIGHT_FRACTION = 0.06;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MAX_REGIONAL_BRIGHT_FRACTION = 0.12;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_AVERAGE_DEPTH = 9.5;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_AVERAGE_DEPTH = 7.5;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_DEEP_FRACTION = 0.45;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_DEEP_FRACTION = 0.32;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_RELAXED_MIN_SURFACE_DEEP_FRACTION = 0.28;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_REGIONAL_AVERAGE_SKY_LIGHT = 1.4;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_REGIONAL_BRIGHT_FRACTION = 0.04;
    private static final double LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_LOCAL_AVERAGE_SKY_LIGHT = 1.0;
    private static final int LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_LOCAL_MAX_SKY_LIGHT = 1;
    private static final double LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MIN_OCCLUSION = 5.5;
    private static final double LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_REGIONAL_AVERAGE_SKY_LIGHT = 0.80;
    private static final double LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_REGIONAL_BRIGHT_FRACTION = 0.01;
    private static final double LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT = 0.75;
    private static final int LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT = 0;
    private static final double LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT = 1.5;
    private static final double LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MIN_OCCLUSION = 4.5;
    private static final double LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MIN_SURFACE_AVERAGE_DEPTH = 8.5;
    private static final double LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MIN_SURFACE_DEEP_FRACTION = 0.40;
    private static final double LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT = 1.0;
    private static final double LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT = 0.80;
    private static final int LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT = 1;
    private static final double LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT = 0.75;
    private static final double LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT = 0.20;
    private static final int LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT = 0;
    private static final double LIGHT_INVERSION_REAL_DARKNESS_ENTER_AVERAGE_LIGHT = 6.0;
    private static final double LIGHT_INVERSION_REAL_DARKNESS_EXIT_AVERAGE_LIGHT = 7.2;
    private static final int LIGHT_INVERSION_REAL_DARKNESS_ENTER_MAX_SKY_LIGHT = 3;
    private static final int LIGHT_INVERSION_REAL_DARKNESS_EXIT_MAX_SKY_LIGHT = 5;
    private static final double LIGHT_INVERSION_REAL_DARKNESS_ENTER_AVERAGE_SKY_LIGHT = 2.0;
    private static final double LIGHT_INVERSION_REAL_DARKNESS_EXIT_AVERAGE_SKY_LIGHT = 3.2;
    private static final int LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS = 1;
    private static final double LIGHT_INVERSION_SAMPLE_AVERAGE_WEIGHT = 0.58;
    private static final double LIGHT_INVERSION_SAMPLE_MAX_WEIGHT = 0.42;
    private static final double SKY_CONTRIBUTION_WEIGHT = 0.82;
    private static final double BLOCK_CONTRIBUTION_WEIGHT = 0.90;
    private static final double SECONDARY_LIGHT_WEIGHT = 0.35;
    private static final double SKY_NO_VIEW_MULTIPLIER = 0.35;
    private static final double MIN_SKY_BRIGHTNESS_FACTOR = 0.25;
    private static final double STORM_DARKENING_FACTOR = 0.35;
    private static final double THUNDER_DARKENING_FACTOR = 0.45;
    private static final double MIN_WEATHER_FACTOR = 0.35;

    private static final double PASSIVE_AGGRO_RANGE = 20.0;
    private static final double PASSIVE_AGGRO_RANGE_SQUARED = PASSIVE_AGGRO_RANGE * PASSIVE_AGGRO_RANGE;
    private static final double PASSIVE_ATTACK_RANGE_SQUARED = 4.0;
    private static final double VILLAGER_FEAR_SCAN_RANGE = 24.0;

    private static final double ALLY_RAID_RADIUS = 32.0;
    private static final double ALLY_RAID_RADIUS_SQUARED = ALLY_RAID_RADIUS * ALLY_RAID_RADIUS;
    private static final double ALLY_DEFENDER_SCAN_RADIUS = ALLY_RAID_RADIUS * 2.0;

    private static final double PASSIVE_MIN_DAMAGE = 0.75;
    private static final double PASSIVE_MAX_DAMAGE = 16.0;

    private static final Material[] WITCH_BASIC_REWARDS = new Material[] {
        Material.REDSTONE,
        Material.GLOWSTONE_DUST,
        Material.GUNPOWDER,
        Material.FERMENTED_SPIDER_EYE,
        Material.SUGAR
    };
    private static final org.bukkit.entity.EntityType[] DAYTIME_PASSIVE_BOOST_TYPES = new org.bukkit.entity.EntityType[] {
        org.bukkit.entity.EntityType.SHEEP,
        org.bukkit.entity.EntityType.COW,
        org.bukkit.entity.EntityType.PIG,
        org.bukkit.entity.EntityType.CHICKEN,
        org.bukkit.entity.EntityType.RABBIT
    };

    private @Nullable BukkitTask mainLoopTask;
    private volatile long lastHeartbeatTick = -1L;
    private volatile long lastHeartbeatTimeMs = -1L;
    private final Map<UUID, Double> lightInversionStrengths = new HashMap<>();
    private final Map<UUID, Long> lightDebugLastTicks = new HashMap<>();
    private final Map<UUID, Integer> darknessCandidateSteps = new HashMap<>();
    private final Map<UUID, Integer> brightnessCandidateSteps = new HashMap<>();
    private final Map<UUID, LightInversionMode> lightInversionActiveModes = new HashMap<>();
    private final Map<UUID, Long> lightInversionModeHoldUntilTicks = new HashMap<>();
    private final Map<UUID, Long> pendingInvertedSleepWakeTicks = new HashMap<>();

    @Override
    public void onEnable() {
        Bukkit.getPluginManager().registerEvents(this, this);

        PluginCommand pluginCommand = getCommand("hostilityinverted");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(this);
            pluginCommand.setTabCompleter(this);
        } else {
            getLogger().warning("Command 'hostilityinverted' is missing from plugin.yml.");
        }

        mainLoopTask = Bukkit.getScheduler().runTaskTimer(this, () -> {
            long tick = Bukkit.getCurrentTick();
            lastHeartbeatTick = tick;
            lastHeartbeatTimeMs = System.currentTimeMillis();
            processPendingInvertedSleepWakeups(tick);

            for (World world : Bukkit.getWorlds()) {
                applySunlightBurning(world);
                if (tick % LIGHT_INVERSION_UPDATE_INTERVAL_TICKS == 0) {
                    applyLightInversion(world);
                }
                if (tick % PASSIVE_DAY_SPAWN_BOOST_INTERVAL_TICKS == 0) {
                    runDaytimePassiveSpawnBoost(world);
                }
                if (tick % PASSIVE_UPDATE_INTERVAL_TICKS == 0) {
                    updateNearbyMobBehavior(world, tick);
                    clearWardenDarkness(world);
                }
                if (tick % RAID_UPDATE_INTERVAL_TICKS == 0) {
                    runIllagerAllyRaidLogic(world);
                }
            }
        }, 1L, 1L);
    }

    @Override
    public void onDisable() {
        if (mainLoopTask != null) {
            mainLoopTask.cancel();
            mainLoopTask = null;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getScoreboardTags().contains(SUNLIGHT_BURN_TAG)) {
                player.removeScoreboardTag(SUNLIGHT_BURN_TAG);
                if (player.getFireTicks() > 0) {
                    player.setFireTicks(0);
                }
            }
            clearTrackedPlayerState(player.getUniqueId());
        }
        clearRuntimeCaches();
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!command.getName().equalsIgnoreCase("hostilityinverted")) {
            return false;
        }

        if (!sender.hasPermission("hostilityinverted.admin")) {
            sender.sendMessage("You do not have permission for this command.");
            return true;
        }

        if (args.length == 0) {
            sender.sendMessage("Usage: /" + label + " status [player] | debuglight <on|off|once> [player]");
            return true;
        }

        String subcommand = args[0].toLowerCase(Locale.ROOT);
        if (subcommand.equals("status")) {
            return handleStatusCommand(sender, label, args);
        }
        if (subcommand.equals("debuglight")) {
            return handleDebugLightCommand(sender, label, args);
        }

        sender.sendMessage("Usage: /" + label + " status [player] | debuglight <on|off|once> [player]");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("hostilityinverted")) {
            return Collections.emptyList();
        }

        if (!sender.hasPermission("hostilityinverted.admin")) {
            return Collections.emptyList();
        }

        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> suggestions = new ArrayList<>();
            if ("status".startsWith(prefix)) {
                suggestions.add("status");
            }
            if ("debuglight".startsWith(prefix)) {
                suggestions.add("debuglight");
            }
            return suggestions;
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("status")) {
            return completeOnlinePlayerNames(args[1]);
        }

        if (args.length == 2 && args[0].equalsIgnoreCase("debuglight")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> suggestions = new ArrayList<>();
            if ("on".startsWith(prefix)) {
                suggestions.add("on");
            }
            if ("off".startsWith(prefix)) {
                suggestions.add("off");
            }
            if ("once".startsWith(prefix)) {
                suggestions.add("once");
            }
            return suggestions;
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("debuglight")) {
            return completeOnlinePlayerNames(args[2]);
        }

        return Collections.emptyList();
    }

    private boolean handleStatusCommand(CommandSender sender, String label, String[] args) {
        if (args.length > 2) {
            sender.sendMessage("Usage: /" + label + " status [player]");
            return true;
        }

        Player target = null;
        if (args.length >= 2) {
            target = Bukkit.getPlayer(args[1]);
            if (target == null) {
                sender.sendMessage("Player not found or offline: " + args[1]);
                return true;
            }
        } else if (sender instanceof Player playerSender) {
            target = playerSender;
        }

        boolean mainLoopRunning = mainLoopTask != null && !mainLoopTask.isCancelled();
        long heartbeatAgeMs = lastHeartbeatTimeMs > 0 ? Math.max(0L, System.currentTimeMillis() - lastHeartbeatTimeMs) : -1L;

        sender.sendMessage("[HostilityInverted] Enabled: " + isEnabled());
        sender.sendMessage("[HostilityInverted] Main loop running: " + mainLoopRunning + ", last heartbeat tick: " + lastHeartbeatTick + ", age: " + formatHeartbeatAge(heartbeatAgeMs));
        sender.sendMessage("[HostilityInverted] Intervals (ticks): passive=" + PASSIVE_UPDATE_INTERVAL_TICKS + ", passive_attack=" + PASSIVE_ATTACK_INTERVAL_TICKS + ", raid=" + RAID_UPDATE_INTERVAL_TICKS);

        if (target == null) {
            sender.sendMessage("[HostilityInverted] No player context. Use /" + label + " status <player> for ally and nearby-mob diagnostics.");
            return true;
        }

        int nearbyPassive = 0;
        int nearbyHostile = 0;
        for (Entity entity : target.getNearbyEntities(PASSIVE_AGGRO_RANGE, PASSIVE_AGGRO_RANGE, PASSIVE_AGGRO_RANGE)) {
            if (!(entity instanceof Mob mob) || !mob.isValid() || mob.isDead()) {
                continue;
            }

            if (isInvertedHostileMob(mob)) {
                nearbyHostile++;
            } else {
                nearbyPassive++;
            }
        }

        sender.sendMessage("[HostilityInverted] Player: " + target.getName() + " (" + target.getGameMode() + ") in world '" + target.getWorld().getName() + "'.");
        sender.sendMessage("[HostilityInverted] Illager ally: " + isIllagerAlly(target) + ", survival-tracked: " + isSurvivalPlayer(target));
        LightSample lightSample = getLightSample(target);
        double sunlightBrightness = getSunlightBrightness(target);
        LocalLightSample localLightSample = getLocalLightSample(target);
        boolean realBrightness = isRealBrightness(sunlightBrightness, target.hasPotionEffect(PotionEffectType.BLINDNESS));
        long statusDayTime = Math.floorMod(target.getWorld().getTime(), 24000L);
        boolean realDarkness = isRealDarkness(target, localLightSample, target.hasPotionEffect(PotionEffectType.NIGHT_VISION), statusDayTime);
        sender.sendMessage("[HostilityInverted] Light sample: sky=" + lightSample.skyLight() + ", block=" + lightSample.blockLight() + ", perceived=" + (int) Math.round(lightSample.perceivedBrightness() * 100.0) + "%, sunlight=" + (int) Math.round(sunlightBrightness * 100.0) + "% (mode: " + describeInvertedLightMode(sunlightBrightness, realBrightness, realDarkness) + ")");
        sender.sendMessage("[HostilityInverted] Nearby mobs in " + (int) PASSIVE_AGGRO_RANGE + " blocks -> passive(inverted): " + nearbyPassive + ", hostile(pacified): " + nearbyHostile);

        return true;
    }

    private boolean handleDebugLightCommand(CommandSender sender, String label, String[] args) {
        if (args.length < 2 || args.length > 3) {
            sender.sendMessage("Usage: /" + label + " debuglight <on|off|once> [player]");
            return true;
        }

        String mode = args[1].toLowerCase(Locale.ROOT);
        Player target;
        if (args.length == 3) {
            target = Bukkit.getPlayer(args[2]);
            if (target == null) {
                sender.sendMessage("Player not found or offline: " + args[2]);
                return true;
            }
        } else if (sender instanceof Player playerSender) {
            target = playerSender;
        } else {
            sender.sendMessage("Specify a player: /" + label + " debuglight <on|off|once> <player>");
            return true;
        }

        if (mode.equals("on")) {
            target.addScoreboardTag(LIGHT_INVERSION_DEBUG_TAG);
            sender.sendMessage("Light debug enabled for " + target.getName() + ".");
            return true;
        }
        if (mode.equals("off")) {
            target.removeScoreboardTag(LIGHT_INVERSION_DEBUG_TAG);
            lightDebugLastTicks.remove(target.getUniqueId());
            sender.sendMessage("Light debug disabled for " + target.getName() + ".");
            return true;
        }
        if (mode.equals("once")) {
            LightDebugSnapshot snapshot = createLightDebugSnapshot(target.getWorld(), target);
            for (String line : snapshot.detailLines()) {
                sender.sendMessage(line);
            }
            return true;
        }

        sender.sendMessage("Usage: /" + label + " debuglight <on|off|once> [player]");
        return true;
    }

    private List<String> completeOnlinePlayerNames(String prefixArg) {
        String prefix = prefixArg.toLowerCase(Locale.ROOT);
        List<String> suggestions = new ArrayList<>();
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                suggestions.add(player.getName());
            }
        }
        return suggestions;
    }

    private String formatHeartbeatAge(long heartbeatAgeMs) {
        if (heartbeatAgeMs < 0) {
            return "unknown";
        }

        if (heartbeatAgeMs < 1000) {
            return heartbeatAgeMs + "ms";
        }

        return String.format("%.2fs", heartbeatAgeMs / 1000.0);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Player player = event.getPlayer();
        Entity clicked = event.getRightClicked();

        if (!(clicked instanceof Pillager) && !(clicked instanceof Witch)) {
            return;
        }

        event.setCancelled(true);

        ItemStack held = player.getInventory().getItemInMainHand();
        Material paymentType = held.getType();

        if (paymentType == Material.OMINOUS_BOTTLE) {
            joinIllagers(player);
            consumeInMainHand(player, 1);
            return;
        }

        if (paymentType == Material.AIR && player.isSneaking()) {
            leaveIllagers(player);
            return;
        }

        if (paymentType == Material.EMERALD_BLOCK) {
            completePremiumTrade(player, clicked);
            consumeInMainHand(player, 1);
            return;
        }

        if (paymentType == Material.EMERALD) {
            completeBasicTrade(player, clicked);
            consumeInMainHand(player, 1);
            return;
        }

        player.sendMessage("Bring Emeralds to trade. Use an Ominous Bottle to join the illagers.");
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onPlayerInteractBed(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Block clicked = event.getClickedBlock();
        if (clicked == null || !Tag.BEDS.isTagged(clicked.getType())) {
            return;
        }

        Player player = event.getPlayer();
        if (!isSurvivalPlayer(player)) {
            return;
        }

        World world = clicked.getWorld();
        if (world.getEnvironment() != World.Environment.NORMAL) {
            return;
        }

        long dayTime = Math.floorMod(world.getTime(), 24000L);
        if (dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START) {
            event.setCancelled(true);
            player.sendMessage("You can only sleep during the day.");
            return;
        }

        event.setCancelled(true);
        boolean startedSleeping = player.sleep(clicked.getLocation(), true);
        if (!startedSleeping) {
            player.sendMessage("You cannot sleep right now.");
            return;
        }

        pendingInvertedSleepWakeTicks.put(player.getUniqueId(), (long) Bukkit.getCurrentTick() + INVERTED_SLEEP_ANIMATION_TICKS);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onEntityTargetLivingEntity(EntityTargetLivingEntityEvent event) {
        if (!(event.getEntity() instanceof Mob mob)) {
            return;
        }

        LivingEntity target = event.getTarget();
        if (!(target instanceof Player player)) {
            return;
        }

        if (isInvertedHostileMob(mob) && isSurvivalPlayer(player)) {
            event.setCancelled(true);
            LivingEntity villageDefenderTarget = findClosestVillageDefenderTarget(mob);
            if (villageDefenderTarget != null) {
                mob.setTarget(villageDefenderTarget);
            } else {
                pacifyHostileMob(mob);
            }
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onEntityDamageByEntity(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isSurvivalPlayer(player)) {
            return;
        }

        Mob hostileSource = resolveMobDamager(event.getDamager());
        if (hostileSource != null && isInvertedHostileMob(hostileSource)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.MONITOR)
    public void onEntityDamagedByPlayerPost(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Mob victimMob) || !isInvertedHostileMob(victimMob)) {
            return;
        }

        Player playerDamager = resolvePlayerDamager(event.getDamager());
        if (playerDamager == null) {
            return;
        }

        markHostileAsProvoked(victimMob, playerDamager);
    }

    @EventHandler(ignoreCancelled = true, priority = EventPriority.HIGHEST)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || !isSurvivalPlayer(player)) {
            return;
        }
        if (!player.getScoreboardTags().contains(SUNLIGHT_BURN_TAG)) {
            return;
        }

        EntityDamageEvent.DamageCause cause = event.getCause();
        if (cause == EntityDamageEvent.DamageCause.FIRE || cause == EntityDamageEvent.DamageCause.FIRE_TICK) {
            event.setDamage(event.getDamage() * SUNLIGHT_BURN_DAMAGE_MULTIPLIER);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        clearTrackedPlayerState(player.getUniqueId());
        if (player.getScoreboardTags().contains(SUNLIGHT_BURN_TAG)) {
            player.removeScoreboardTag(SUNLIGHT_BURN_TAG);
        }
    }

    private void completeBasicTrade(Player player, Entity trader) {
        if (trader instanceof Pillager) {
            giveOrDrop(player, new ItemStack(Material.ARROW, 16));
            player.sendMessage("Pillager deal: 1 Emerald for 16 Arrows.");
            return;
        }

        Material rewardMaterial = WITCH_BASIC_REWARDS[ThreadLocalRandom.current().nextInt(WITCH_BASIC_REWARDS.length)];
        giveOrDrop(player, new ItemStack(rewardMaterial, 3));
        player.sendMessage("Witch deal: 1 Emerald for brewing supplies.");
    }

    private void completePremiumTrade(Player player, Entity trader) {
        if (trader instanceof Pillager) {
            giveOrDrop(player, new ItemStack(Material.CROSSBOW, 1));
            giveOrDrop(player, new ItemStack(Material.ARROW, 32));
            player.sendMessage("Elite pillager deal: Emerald Block for a Crossbow bundle.");
            return;
        }

        giveOrDrop(player, new ItemStack(Material.EXPERIENCE_BOTTLE, 4));
        giveOrDrop(player, new ItemStack(Material.ENDER_PEARL, 2));
        player.sendMessage("Elite witch deal: Emerald Block for dark arcane supplies.");
    }

    private void joinIllagers(Player player) {
        if (isIllagerAlly(player)) {
            player.sendMessage("You are already sworn to the illagers.");
            return;
        }

        player.addScoreboardTag(ILLAGER_ALLY_TAG);
        player.sendMessage("You swore loyalty to the illagers. They will raid villages with you.");
    }

    private void leaveIllagers(Player player) {
        if (!isIllagerAlly(player)) {
            player.sendMessage("You are not allied with the illagers.");
            return;
        }

        player.removeScoreboardTag(ILLAGER_ALLY_TAG);
        player.sendMessage("You abandoned the illager pact.");
    }

    private boolean isIllagerAlly(Player player) {
        return player.getScoreboardTags().contains(ILLAGER_ALLY_TAG);
    }

    private void consumeInMainHand(Player player, int amount) {
        if (player.getGameMode() == GameMode.CREATIVE) {
            return;
        }

        ItemStack stack = player.getInventory().getItemInMainHand();
        stack.setAmount(Math.max(0, stack.getAmount() - amount));
        player.getInventory().setItemInMainHand(stack);
    }

    private void giveOrDrop(Player player, ItemStack itemStack) {
        player.getInventory().addItem(itemStack).values().forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }

    private void runDaytimePassiveSpawnBoost(World world) {
        if (world.getEnvironment() != World.Environment.NORMAL) {
            return;
        }

        long dayTime = Math.floorMod(world.getTime(), 24000L);
        if (dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START) {
            return;
        }

        List<Player> survivalPlayers = collectSurvivalPlayers(world);
        if (survivalPlayers.isEmpty()) {
            return;
        }

        for (Player player : survivalPlayers) {
            int nearbyConvertedPassives = 0;
            for (Entity entity : player.getNearbyEntities(
                PASSIVE_DAY_SPAWN_MAX_DISTANCE,
                PASSIVE_DAY_SPAWN_MAX_DISTANCE,
                PASSIVE_DAY_SPAWN_MAX_DISTANCE
            )) {
                if (entity instanceof Mob mob && mob.isValid() && !mob.isDead() && !isOriginalHostileMob(mob)) {
                    nearbyConvertedPassives++;
                }
            }
            if (nearbyConvertedPassives >= PASSIVE_DAY_SPAWN_MAX_NEARBY) {
                continue;
            }

            for (int attempt = 0; attempt < PASSIVE_DAY_SPAWN_ATTEMPTS_PER_PLAYER; attempt++) {
                Location spawnLocation = findDaytimePassiveSpawnLocation(world, player);
                if (spawnLocation == null) {
                    continue;
                }
                if (trySpawnDaytimePassiveMob(world, spawnLocation)) {
                    break;
                }
            }
        }
    }

    private @Nullable Location findDaytimePassiveSpawnLocation(World world, Player player) {
        for (int i = 0; i < PASSIVE_DAY_SPAWN_POSITION_TRIES; i++) {
            double angle = ThreadLocalRandom.current().nextDouble() * (Math.PI * 2.0);
            int distance = PASSIVE_DAY_SPAWN_MIN_DISTANCE
                + ThreadLocalRandom.current().nextInt(PASSIVE_DAY_SPAWN_MAX_DISTANCE - PASSIVE_DAY_SPAWN_MIN_DISTANCE + 1);
            int x = (int) Math.floor(player.getLocation().getX() + Math.cos(angle) * distance);
            int z = (int) Math.floor(player.getLocation().getZ() + Math.sin(angle) * distance);
            int y = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING);

            Block spawnBlock = world.getBlockAt(x, y, z);
            Block below = spawnBlock.getRelative(0, -1, 0);
            if (!world.getWorldBorder().isInside(spawnBlock.getLocation())) {
                continue;
            }
            if (!Tag.ANIMALS_SPAWNABLE_ON.isTagged(below.getType())) {
                continue;
            }
            if (!spawnBlock.isPassable() || !spawnBlock.getRelative(0, 1, 0).isPassable()) {
                continue;
            }
            return spawnBlock.getLocation().add(0.5, 0.0, 0.5);
        }
        return null;
    }

    private boolean trySpawnDaytimePassiveMob(World world, Location spawnLocation) {
        org.bukkit.entity.EntityType type = DAYTIME_PASSIVE_BOOST_TYPES[
            ThreadLocalRandom.current().nextInt(DAYTIME_PASSIVE_BOOST_TYPES.length)
        ];
        Entity entity = world.spawnEntity(spawnLocation, type, CreatureSpawnEvent.SpawnReason.NATURAL);
        if (!(entity instanceof Mob mob)) {
            entity.remove();
            return false;
        }
        if (isOriginalHostileMob(mob) || mob instanceof Villager || mob instanceof IronGolem) {
            mob.remove();
            return false;
        }
        return true;
    }

    private void updateNearbyMobBehavior(World world, long tick) {
        List<Player> survivalPlayers = collectSurvivalPlayers(world);
        if (survivalPlayers.isEmpty()) {
            return;
        }

        Set<Mob> nearbyPassiveMobs = new HashSet<>();
        Set<Mob> hostileMobsAggroedToPlayers = new HashSet<>();

        for (Player player : survivalPlayers) {
            for (Entity entity : player.getNearbyEntities(PASSIVE_AGGRO_RANGE, PASSIVE_AGGRO_RANGE, PASSIVE_AGGRO_RANGE)) {
                if (!(entity instanceof Mob mob) || !mob.isValid() || mob.isDead() || !mob.isAware()) {
                    continue;
                }

                if (isInvertedHostileMob(mob)) {
                    if (mob.getTarget() instanceof Player target && isSurvivalPlayer(target)) {
                        hostileMobsAggroedToPlayers.add(mob);
                    }
                } else {
                    nearbyPassiveMobs.add(mob);
                }
            }
        }

        for (Mob hostileMob : hostileMobsAggroedToPlayers) {
            pacifyHostileMob(hostileMob);
        }

        for (Mob passiveMob : nearbyPassiveMobs) {
            Player target = findClosestSurvivalPlayerInRange(passiveMob, survivalPlayers);
            if (target != null) {
                forcePassiveMobAggression(passiveMob, target, tick);
            }
        }
    }

    private void pacifyHostileMob(Mob mob) {
        LivingEntity target = mob.getTarget();
        boolean hasVillageDefenderTarget = target != null && isVillageDefender(target);
        LivingEntity fallbackVillageDefenderTarget = hasVillageDefenderTarget ? null : findClosestVillageDefenderTarget(mob);

        if (!hasVillageDefenderTarget && fallbackVillageDefenderTarget != null) {
            mob.setTarget(fallbackVillageDefenderTarget);
            hasVillageDefenderTarget = true;
        }

        if (!hasVillageDefenderTarget) {
            mob.setTarget(null);
        }

        if (mob instanceof Creeper creeper && !hasVillageDefenderTarget) {
            creeper.setIgnited(false);
        }
    }

    private void forcePassiveMobAggression(Mob mob, Player player, long tick) {
        if (!isSurvivalPlayer(player)) {
            return;
        }

        if (mob instanceof Villager villager && shouldPreserveVillagerFear(villager)) {
            if (villager.getTarget() instanceof Player) {
                villager.setTarget(null);
            }
            villager.setAware(true);
            return;
        }

        if (mob.getTarget() != player) {
            mob.setTarget(player);
        }

        if (tick % PASSIVE_ATTACK_INTERVAL_TICKS == 0 && mob.getLocation().distanceSquared(player.getLocation()) <= PASSIVE_ATTACK_RANGE_SQUARED) {
            double damage = calculatePassiveMobDamage(mob);
            player.damage(damage, mob);
            safeSwingMainHand(mob);
        }
    }

    private double calculatePassiveMobDamage(Mob mob) {
        AttributeInstance attackDamageAttribute = mob.getAttribute(Attribute.ATTACK_DAMAGE);
        double baseDamage = attackDamageAttribute != null ? attackDamageAttribute.getValue() : getFallbackBaseDamage(mob);

        double equipmentBonus = hasMainHandItem(mob) ? 0.8 : 0.0;
        double speedBonus = getSpeedBonus(mob);
        double groupMultiplier = getSpawnCategoryDamageMultiplier(mob.getSpawnCategory());
        double variance = 0.9 + ThreadLocalRandom.current().nextDouble() * 0.2;

        double totalDamage = (baseDamage + equipmentBonus + speedBonus) * groupMultiplier * variance;
        return clamp(totalDamage, PASSIVE_MIN_DAMAGE, PASSIVE_MAX_DAMAGE);
    }

    private double getFallbackBaseDamage(Mob mob) {
        AttributeInstance maxHealth = mob.getAttribute(Attribute.MAX_HEALTH);
        double health = maxHealth != null ? maxHealth.getValue() : mob.getHealth();

        double width = mob.getBoundingBox().getWidthX();
        double height = mob.getBoundingBox().getHeight();

        double healthComponent = health * 0.08;
        double sizeComponent = width * 1.2 + height * 0.3;
        double massComponent = Math.sqrt(Math.max(0.1, width * height)) * 0.45;

        return 0.6 + healthComponent + sizeComponent + massComponent;
    }

    private boolean hasMainHandItem(Mob mob) {
        EntityEquipment equipment = mob.getEquipment();
        return equipment != null && equipment.getItemInMainHand().getType() != Material.AIR;
    }

    private double getSpeedBonus(Mob mob) {
        AttributeInstance movementSpeed = mob.getAttribute(Attribute.MOVEMENT_SPEED);
        if (movementSpeed == null) {
            return 0.0;
        }

        return Math.max(0.0, movementSpeed.getValue() - 0.1) * 2.0;
    }

    private double getSpawnCategoryDamageMultiplier(SpawnCategory spawnCategory) {
        return switch (spawnCategory) {
            case AMBIENT -> 0.7;
            case WATER_AMBIENT -> 0.65;
            case WATER_ANIMAL -> 0.8;
            case AXOLOTL -> 0.9;
            default -> 1.0;
        };
    }

    private boolean shouldPreserveVillagerFear(Villager villager) {
        for (Entity entity : villager.getNearbyEntities(
            VILLAGER_FEAR_SCAN_RANGE,
            VILLAGER_FEAR_SCAN_RANGE,
            VILLAGER_FEAR_SCAN_RANGE
        )) {
            if (entity instanceof Mob mob && mob.isValid() && !mob.isDead() && isOriginalHostileMob(mob)) {
                return true;
            }
        }
        return false;
    }

    private @Nullable LivingEntity findClosestVillageDefenderTarget(Mob mob) {
        LivingEntity closest = null;
        double closestDistance = VILLAGER_FEAR_SCAN_RANGE * VILLAGER_FEAR_SCAN_RANGE;

        for (Entity entity : mob.getNearbyEntities(
            VILLAGER_FEAR_SCAN_RANGE,
            VILLAGER_FEAR_SCAN_RANGE,
            VILLAGER_FEAR_SCAN_RANGE
        )) {
            if (!(entity instanceof LivingEntity living) || !isVillageDefender(living) || living.isDead()) {
                continue;
            }

            double distance = mob.getLocation().distanceSquared(living.getLocation());
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = living;
            }
        }

        return closest;
    }

    private void safeSwingMainHand(Mob mob) {
        try {
            mob.swingMainHand();
        } catch (Throwable ignored) {
            // Some entities do not expose a hand animation in older API mappings.
        }
    }

    private @Nullable Player findClosestSurvivalPlayerInRange(Mob mob, List<Player> players) {
        Player closest = null;
        double closestDistance = PASSIVE_AGGRO_RANGE_SQUARED;
        Location mobLocation = mob.getLocation();

        for (Player player : players) {
            if (player.getWorld() != mob.getWorld()) {
                continue;
            }

            double distance = mobLocation.distanceSquared(player.getLocation());
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = player;
            }
        }

        return closest;
    }

    private List<Player> collectSurvivalPlayers(World world) {
        List<Player> result = new ArrayList<>();
        for (Player player : world.getPlayers()) {
            if (isSurvivalPlayer(player)) {
                result.add(player);
            }
        }
        return result;
    }

    private boolean isSurvivalPlayer(Player player) {
        return player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE;
    }

    private void applySunlightBurning(World world) {
        for (Player player : world.getPlayers()) {
            if (!isSurvivalPlayer(player) || player.isDead()) {
                clearSunlightBurning(player);
                continue;
            }
            tryBurnPlayerInSunlight(world, player);
        }
    }

    private void tryBurnPlayerInSunlight(World world, Player player) {
        Location eye = player.getEyeLocation();
        Block eyeBlock = eye.getBlock();
        int x = eye.getBlockX();
        int y = eye.getBlockY();
        int z = eye.getBlockZ();
        LocalLightSample localLightSample = getLocalLightSample(player);

        if (!isSunlightBurnExposure(world, eyeBlock, x, y, z, localLightSample)) {
            clearSunlightBurning(player);
            return;
        }

        EntityEquipment equipment = player.getEquipment();
        ItemStack helmet = equipment != null ? equipment.getHelmet() : null;
        if (helmet != null && helmet.getType() != Material.AIR && isSunProtectiveHelmet(helmet)) {
            if (helmet.getType().getMaxDurability() > 0 && helmet.getItemMeta() instanceof Damageable damageable) {
                int damage = damageable.getDamage() + ThreadLocalRandom.current().nextInt(2);
                if (damage >= helmet.getType().getMaxDurability()) {
                    equipment.setHelmet(null);
                } else {
                    damageable.setDamage(damage);
                    helmet.setItemMeta(damageable);
                    equipment.setHelmet(helmet);
                }
            }
            clearSunlightBurning(player);
            return;
        }

        player.setFireTicks(Math.max(player.getFireTicks(), SUNLIGHT_BURN_DURATION_TICKS));
        player.addScoreboardTag(SUNLIGHT_BURN_TAG);
    }

    private boolean isSunProtectiveHelmet(ItemStack helmet) {
        Material type = helmet.getType();
        return type == Material.DIAMOND_HELMET || type == Material.NETHERITE_HELMET;
    }

    private boolean isSunlightBurnExposure(
        World world,
        Block eyeBlock,
        int x,
        int y,
        int z,
        LocalLightSample localLightSample
    ) {
        long dayTime = Math.floorMod(world.getTime(), 24000L);
        if (dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START) {
            return false;
        }
        if (!isSkyVisibleAt(world, x, y, z)) {
            return false;
        }
        if (world.hasStorm() || eyeBlock.isLiquid()) {
            return false;
        }
        return isLocalSkyBrightForBlindness(localLightSample, false);
    }

    private void clearSunlightBurning(Player player) {
        if (!player.getScoreboardTags().contains(SUNLIGHT_BURN_TAG)) {
            return;
        }
        player.removeScoreboardTag(SUNLIGHT_BURN_TAG);
        if (player.getFireTicks() > 0) {
            player.setFireTicks(0);
        }
    }

    private boolean isSkyVisibleAt(World world, int x, int y, int z) {
        return world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING) <= y;
    }

    private void runIllagerAllyRaidLogic(World world) {
        Set<Mob> nearbyRaiders = new HashSet<>();
        Set<LivingEntity> nearbyDefenders = new HashSet<>();

        for (Player player : world.getPlayers()) {
            if (!isIllagerAlly(player)) {
                continue;
            }

            for (Entity entity : player.getNearbyEntities(ALLY_RAID_RADIUS, ALLY_RAID_RADIUS, ALLY_RAID_RADIUS)) {
                if (entity instanceof Mob mob && mob.isValid() && !mob.isDead() && mob.isAware() && isInvertedHostileMob(mob)) {
                    nearbyRaiders.add(mob);
                }
            }

            for (Entity entity : player.getNearbyEntities(ALLY_DEFENDER_SCAN_RADIUS, ALLY_DEFENDER_SCAN_RADIUS, ALLY_DEFENDER_SCAN_RADIUS)) {
                if (entity instanceof LivingEntity livingEntity && isVillageDefender(livingEntity)) {
                    nearbyDefenders.add(livingEntity);
                }
            }
        }

        if (nearbyRaiders.isEmpty() || nearbyDefenders.isEmpty()) {
            return;
        }

        for (Mob raider : nearbyRaiders) {
            LivingEntity target = findClosestVillageDefender(raider, nearbyDefenders);
            if (target != null && raider.getTarget() != target) {
                raider.setTarget(target);
            }
        }
    }

    private @Nullable LivingEntity findClosestVillageDefender(Mob raider, Set<LivingEntity> defenders) {
        LivingEntity closest = null;
        double closestDistance = ALLY_RAID_RADIUS_SQUARED;

        for (LivingEntity defender : defenders) {
            if (defender.getWorld() != raider.getWorld()) {
                continue;
            }

            double distance = raider.getLocation().distanceSquared(defender.getLocation());
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = defender;
            }
        }

        return closest;
    }

    private boolean isVillageDefender(LivingEntity entity) {
        return entity instanceof Villager || entity instanceof IronGolem;
    }

    private boolean isOriginalHostileMob(Mob mob) {
        return mob instanceof Monster || mob.getSpawnCategory() == SpawnCategory.MONSTER;
    }

    private boolean isInvertedHostileMob(Mob mob) {
        if (!isOriginalHostileMob(mob)) {
            return false;
        }
        if (isProvokedHostileMob(mob)) {
            return false;
        }
        return !(mob instanceof Warden) && !(mob instanceof Wither) && !(mob instanceof EnderDragon);
    }

    private boolean isProvokedHostileMob(Mob mob) {
        return mob.getScoreboardTags().contains(PROVOKED_HOSTILE_TAG);
    }

    private @Nullable Mob resolveMobDamager(Entity damager) {
        if (damager instanceof Mob mob) {
            return mob;
        }

        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Mob mob) {
                return mob;
            }
        }

        if (damager instanceof AreaEffectCloud cloud && cloud.getSource() instanceof Mob mob) {
            return mob;
        }

        if (damager instanceof EvokerFangs evokerFangs && evokerFangs.getOwner() instanceof Mob mob) {
            return mob;
        }

        return null;
    }

    private @Nullable Player resolvePlayerDamager(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }

        if (damager instanceof Projectile projectile) {
            ProjectileSource shooter = projectile.getShooter();
            if (shooter instanceof Player player) {
                return player;
            }
        }

        return null;
    }

    private void markHostileAsProvoked(Mob mob, Player attacker) {
        mob.addScoreboardTag(PROVOKED_HOSTILE_TAG);
        mob.setAware(true);
        mob.setTarget(attacker);
    }

    private void applyLightInversion(World world) {
        for (Player player : world.getPlayers()) {
            UUID playerId = player.getUniqueId();
            if (!isSurvivalPlayer(player)) {
                clearTrackedPlayerState(playerId);
                removeModManagedPotionEffect(player, PotionEffectType.BLINDNESS);
                removeModManagedPotionEffect(player, PotionEffectType.DARKNESS);
                removeModManagedPotionEffect(player, PotionEffectType.NIGHT_VISION);
                continue;
            }

            LocalLightSample localLightSample = getLocalLightSample(player);
            double targetStrength = getSunlightBrightness(player);
            double currentStrength = lightInversionStrengths.getOrDefault(playerId, targetStrength);
            double nextStrength = moveTowards(currentStrength, targetStrength, LIGHT_INVERSION_STRENGTH_STEP);
            lightInversionStrengths.put(playerId, nextStrength);
            PotionEffect blindnessEffect = player.getPotionEffect(PotionEffectType.BLINDNESS);
            PotionEffect nightVisionEffect = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
            boolean hasManagedBlindnessEffect = isModManagedPotionEffect(blindnessEffect);
            boolean hasManagedNightVisionEffect = isModManagedPotionEffect(nightVisionEffect);
            LightInversionMode currentMode = lightInversionActiveModes.getOrDefault(
                playerId,
                inferLightInversionMode(hasManagedBlindnessEffect, hasManagedNightVisionEffect)
            );
            boolean blindnessModeActive = currentMode == LightInversionMode.BLINDNESS || hasManagedBlindnessEffect;
            double blindnessThreshold = blindnessModeActive
                ? LIGHT_INVERSION_MILD_BLINDNESS_EXIT_STRENGTH
                : LIGHT_INVERSION_MILD_BLINDNESS_MIN_STRENGTH;
            boolean forceBlindness = isRealBrightness(targetStrength, blindnessModeActive);
            boolean nightVisionModeActive = currentMode == LightInversionMode.NIGHT_VISION || hasManagedNightVisionEffect;
            long dayTime = Math.floorMod(world.getTime(), 24000L);
            boolean nightTimeVision = isNightTimeForNightVision(dayTime, nightVisionModeActive);
            Location eye = player.getEyeLocation();
            boolean forceBlindnessFromSunlightExposure = isSunlightBurnExposure(
                world,
                eye.getBlock(),
                eye.getBlockX(),
                eye.getBlockY(),
                eye.getBlockZ(),
                localLightSample
            );
            boolean regionalDaylightBright = false;
            if (!nightTimeVision && nextStrength < blindnessThreshold && !forceBlindness) {
                regionalDaylightBright = isRegionalDaylightBright(
                    dayTime,
                    sampleRegionalSkyLight(world, eye.getBlockX(), eye.getBlockY(), eye.getBlockZ()),
                    blindnessModeActive
                );
            }
            boolean localSkyBrightForBlindness = !nightVisionModeActive
                && isLocalSkyBrightForBlindness(localLightSample, blindnessModeActive);

            boolean blindnessDecision = forceBlindnessFromSunlightExposure
                || (!nightTimeVision
                    && (nextStrength >= blindnessThreshold || forceBlindness || regionalDaylightBright || localSkyBrightForBlindness));
            int brightSteps = brightnessCandidateSteps.getOrDefault(playerId, 0);
            brightSteps = blindnessDecision ? brightSteps + 1 : 0;
            brightnessCandidateSteps.put(playerId, brightSteps);
            boolean suppressBlindnessSwitch = nightVisionModeActive
                && blindnessDecision
                && !forceBlindnessFromSunlightExposure
                && brightSteps < LIGHT_INVERSION_BRIGHTNESS_CONFIRM_FROM_NIGHT_VISION_STEPS;
            boolean realDarkness = isRealDarkness(player, localLightSample, nightVisionModeActive, dayTime);
            int darkSteps = darknessCandidateSteps.getOrDefault(playerId, 0);
            darkSteps = realDarkness ? darkSteps + 1 : 0;
            darknessCandidateSteps.put(playerId, darkSteps);
            int requiredDarkSteps = nightVisionModeActive
                ? LIGHT_INVERSION_DARKNESS_CONFIRM_EXIT_STEPS
                : LIGHT_INVERSION_DARKNESS_CONFIRM_ENTER_STEPS;
            boolean nightVisionConfirmed = realDarkness && darkSteps >= requiredDarkSteps;
            boolean retainBlindnessInDarkTransition = blindnessModeActive && realDarkness && !nightVisionConfirmed;

            LightInversionMode desiredMode;
            if (suppressBlindnessSwitch) {
                desiredMode = LightInversionMode.NIGHT_VISION;
            } else if (blindnessDecision) {
                desiredMode = LightInversionMode.BLINDNESS;
            } else if (nightVisionConfirmed) {
                desiredMode = LightInversionMode.NIGHT_VISION;
            } else if (retainBlindnessInDarkTransition) {
                desiredMode = LightInversionMode.BLINDNESS;
            } else {
                desiredMode = LightInversionMode.NONE;
            }

            if (desiredMode == LightInversionMode.BLINDNESS && blindnessDecision) {
                darknessCandidateSteps.put(playerId, 0);
            }

            long currentTick = Bukkit.getCurrentTick();
            long holdUntilTick = lightInversionModeHoldUntilTicks.getOrDefault(playerId, 0L);
            boolean holdActive = currentMode != LightInversionMode.NONE && currentTick < holdUntilTick;
            boolean bypassHoldForSunlight = forceBlindnessFromSunlightExposure && desiredMode == LightInversionMode.BLINDNESS;
            if (holdActive && desiredMode != currentMode && !bypassHoldForSunlight) {
                desiredMode = currentMode;
            }

            if (desiredMode != currentMode) {
                currentMode = desiredMode;
                if (currentMode == LightInversionMode.NONE) {
                    lightInversionActiveModes.remove(playerId);
                    lightInversionModeHoldUntilTicks.remove(playerId);
                } else {
                    lightInversionActiveModes.put(playerId, currentMode);
                    lightInversionModeHoldUntilTicks.put(playerId, currentTick + LIGHT_INVERSION_MODE_HOLD_TICKS);
                }
            } else if (currentMode == LightInversionMode.NONE) {
                lightInversionActiveModes.remove(playerId);
                lightInversionModeHoldUntilTicks.remove(playerId);
            }

            if (currentMode == LightInversionMode.NIGHT_VISION) {
                applyOrRefreshPotionEffect(
                    player,
                    PotionEffectType.NIGHT_VISION,
                    0,
                    LIGHT_INVERSION_NIGHT_VISION_DURATION_TICKS,
                    LIGHT_INVERSION_NIGHT_VISION_REFRESH_THRESHOLD_TICKS
                );
                removeModManagedPotionEffect(player, PotionEffectType.BLINDNESS);
                removeModManagedPotionEffect(player, PotionEffectType.DARKNESS);
                emitPeriodicLightDebug(player);
                continue;
            }

            if (currentMode == LightInversionMode.BLINDNESS) {
                PotionEffect managedBlindnessEffect = hasManagedBlindnessEffect ? blindnessEffect : null;
                int blindnessAmplifier = nextStrength >= LIGHT_INVERSION_STRONG_BLINDNESS_MIN_STRENGTH
                    || targetStrength >= LIGHT_INVERSION_STRONG_BLINDNESS_MIN_STRENGTH
                    ? 1
                    : 0;
                if (!blindnessDecision && managedBlindnessEffect != null) {
                    blindnessAmplifier = managedBlindnessEffect.getAmplifier();
                }
                applyOrRefreshPotionEffect(
                    player,
                    PotionEffectType.BLINDNESS,
                    blindnessAmplifier,
                    LIGHT_INVERSION_BLINDNESS_DURATION_TICKS,
                    LIGHT_INVERSION_BLINDNESS_REFRESH_THRESHOLD_TICKS
                );
                removeModManagedPotionEffect(player, PotionEffectType.DARKNESS);
                removeModManagedPotionEffect(player, PotionEffectType.NIGHT_VISION);
                emitPeriodicLightDebug(player);
                continue;
            }

            removeModManagedPotionEffect(player, PotionEffectType.NIGHT_VISION);
            removeModManagedPotionEffect(player, PotionEffectType.BLINDNESS);
            removeModManagedPotionEffect(player, PotionEffectType.DARKNESS);
            emitPeriodicLightDebug(player);
        }
    }

    private void clearTrackedPlayerState(UUID playerId) {
        lightInversionStrengths.remove(playerId);
        lightDebugLastTicks.remove(playerId);
        darknessCandidateSteps.remove(playerId);
        brightnessCandidateSteps.remove(playerId);
        lightInversionActiveModes.remove(playerId);
        lightInversionModeHoldUntilTicks.remove(playerId);
        pendingInvertedSleepWakeTicks.remove(playerId);
    }

    private void clearRuntimeCaches() {
        lightInversionStrengths.clear();
        lightDebugLastTicks.clear();
        darknessCandidateSteps.clear();
        brightnessCandidateSteps.clear();
        lightInversionActiveModes.clear();
        lightInversionModeHoldUntilTicks.clear();
        pendingInvertedSleepWakeTicks.clear();
    }

    private void processPendingInvertedSleepWakeups(long tick) {
        if (pendingInvertedSleepWakeTicks.isEmpty()) {
            return;
        }

        List<UUID> completed = new ArrayList<>();
        for (Map.Entry<UUID, Long> entry : pendingInvertedSleepWakeTicks.entrySet()) {
            if (tick < entry.getValue()) {
                continue;
            }

            Player player = Bukkit.getPlayer(entry.getKey());
            if (player == null || !player.isOnline() || player.isDead()) {
                completed.add(entry.getKey());
                continue;
            }

            if (player.isSleeping()) {
                player.wakeup(true);
            }

            World world = player.getWorld();
            if (world.getEnvironment() == World.Environment.NORMAL) {
                setWorldToNextNight(world);
                player.sendMessage("You slept through the day. Night has fallen.");
            }
            completed.add(entry.getKey());
        }

        for (UUID playerId : completed) {
            pendingInvertedSleepWakeTicks.remove(playerId);
        }
    }

    private void setWorldToNextNight(World world) {
        long dayTime = Math.floorMod(world.getTime(), 24000L);
        long worldTime = world.getFullTime();
        long nextNightTime = worldTime - dayTime + LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START;
        if (nextNightTime <= worldTime) {
            nextNightTime += 24000L;
        }
        world.setFullTime(nextNightTime);
    }

    private void clearWardenDarkness(World world) {
        for (Player player : world.getPlayers()) {
            if (!player.hasPotionEffect(PotionEffectType.DARKNESS)) {
                continue;
            }
            if (!isSurvivalPlayer(player)) {
                continue;
            }

            boolean nearbyWarden = false;
            for (Entity entity : player.getNearbyEntities(PASSIVE_AGGRO_RANGE, PASSIVE_AGGRO_RANGE, PASSIVE_AGGRO_RANGE)) {
                if (entity instanceof Warden warden && isInvertedHostileMob(warden)) {
                    nearbyWarden = true;
                    break;
                }
            }

            if (nearbyWarden) {
                player.removePotionEffect(PotionEffectType.DARKNESS);
            }
        }
    }

    private String describeInvertedLightMode(double perceivedBrightness, boolean realBrightness, boolean realDarkness) {
        double target = perceivedBrightness;
        if (realBrightness && target >= LIGHT_INVERSION_STRONG_BLINDNESS_MIN_STRENGTH) {
            return "light->strong_blindness";
        }
        if (realBrightness || target >= LIGHT_INVERSION_MILD_BLINDNESS_MIN_STRENGTH) {
            return "light->mild_blindness";
        }
        return realDarkness ? "dark->night_vision" : "neutral";
    }

    private boolean isRealDarkness(Player player, LocalLightSample localLightSample, boolean nightVisionModeActive, long dayTime) {
        if (isNightTimeForNightVision(dayTime, nightVisionModeActive)) {
            return true;
        }

        if (isLocalPitchBlackOverride(localLightSample)) {
            return true;
        }

        Location eye = player.getEyeLocation();
        double daytimeOcclusion = sampleDaytimeOcclusion(
            player.getWorld(),
            eye.getBlockX(),
            eye.getBlockY(),
            eye.getBlockZ()
        );
        double minOcclusion = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_OCCLUSION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_OCCLUSION;
        if (daytimeOcclusion < minOcclusion) {
            return false;
        }

        SurfaceDepthSample surfaceDepthSample = sampleSurfaceDepth(
            player.getWorld(),
            eye.getBlockX(),
            eye.getBlockY(),
            eye.getBlockZ()
        );
        double minSurfaceAverageDepth = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_AVERAGE_DEPTH
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_AVERAGE_DEPTH;
        double minSurfaceDeepFraction = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_DEEP_FRACTION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_DEEP_FRACTION;

        double averageCombinedThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_REAL_DARKNESS_EXIT_AVERAGE_LIGHT
            : LIGHT_INVERSION_REAL_DARKNESS_ENTER_AVERAGE_LIGHT;
        int maxSkyThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_REAL_DARKNESS_EXIT_MAX_SKY_LIGHT
            : LIGHT_INVERSION_REAL_DARKNESS_ENTER_MAX_SKY_LIGHT;
        double averageSkyThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_REAL_DARKNESS_EXIT_AVERAGE_SKY_LIGHT
            : LIGHT_INVERSION_REAL_DARKNESS_ENTER_AVERAGE_SKY_LIGHT;
        boolean localPass = localLightSample.averageCombinedLight() <= averageCombinedThreshold
            && localLightSample.maxSkyLight() <= maxSkyThreshold
            && localLightSample.averageSkyLight() <= averageSkyThreshold;
        if (!localPass) {
            return false;
        }

        RegionalSkySample regionalSkySample = sampleRegionalSkyLight(
            player.getWorld(),
            eye.getBlockX(),
            eye.getBlockY(),
            eye.getBlockZ()
        );
        double averageRegionalSkyThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MAX_REGIONAL_AVERAGE_SKY_LIGHT
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MAX_REGIONAL_AVERAGE_SKY_LIGHT;
        double brightFractionThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MAX_REGIONAL_BRIGHT_FRACTION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MAX_REGIONAL_BRIGHT_FRACTION;
        boolean regionalPass = regionalSkySample.averageSkyLight() <= averageRegionalSkyThreshold
            && regionalSkySample.brightFraction() <= brightFractionThreshold;
        boolean regionalLeakOverride = isRegionalLeakOverride(
            daytimeOcclusion,
            minOcclusion,
            surfaceDepthSample,
            minSurfaceAverageDepth,
            minSurfaceDeepFraction,
            localLightSample
        );
        if (!regionalPass && !regionalLeakOverride) {
            return false;
        }

        if (isHardDarknessOverride(daytimeOcclusion, regionalSkySample, localLightSample)) {
            return true;
        }

        if (regionalLeakOverride) {
            return true;
        }

        if (surfaceDepthSample.averageDepth() < minSurfaceAverageDepth) {
            return false;
        }

        double effectiveMinSurfaceDeepFraction = minSurfaceDeepFraction;
        if (surfaceDepthSample.deepFraction() < minSurfaceDeepFraction
            && canRelaxSurfaceDeepFractionThreshold(regionalSkySample, localLightSample)) {
            effectiveMinSurfaceDeepFraction = Math.min(
                minSurfaceDeepFraction,
                LIGHT_INVERSION_DAYTIME_DARKNESS_RELAXED_MIN_SURFACE_DEEP_FRACTION
            );
        }

        return surfaceDepthSample.deepFraction() >= effectiveMinSurfaceDeepFraction;
    }

    private void emitPeriodicLightDebug(Player player) {
        if (!player.getScoreboardTags().contains(LIGHT_INVERSION_DEBUG_TAG)) {
            lightDebugLastTicks.remove(player.getUniqueId());
            return;
        }

        long tick = Bukkit.getCurrentTick();
        Long lastTick = lightDebugLastTicks.get(player.getUniqueId());
        if (lastTick != null && tick - lastTick < LIGHT_INVERSION_DEBUG_INTERVAL_TICKS) {
            return;
        }
        lightDebugLastTicks.put(player.getUniqueId(), tick);

        LightDebugSnapshot snapshot = createLightDebugSnapshot(player.getWorld(), player);
        player.sendMessage(snapshot.summaryLine());
    }

    private LightDebugSnapshot createLightDebugSnapshot(World world, Player player) {
        Location eye = player.getEyeLocation();
        LocalLightSample localLightSample = getLocalLightSample(player);
        PotionEffect nightVisionEffect = player.getPotionEffect(PotionEffectType.NIGHT_VISION);
        PotionEffect blindnessEffect = player.getPotionEffect(PotionEffectType.BLINDNESS);
        boolean hasNightVisionEffect = isModManagedPotionEffect(nightVisionEffect);
        int nightVisionDuration = hasNightVisionEffect ? nightVisionEffect.getDuration() : 0;
        boolean hasBlindnessEffect = isModManagedPotionEffect(blindnessEffect);
        int blindnessDuration = hasBlindnessEffect ? blindnessEffect.getDuration() : 0;
        LightInversionMode activeMode = lightInversionActiveModes.getOrDefault(
            player.getUniqueId(),
            inferLightInversionMode(hasBlindnessEffect, hasNightVisionEffect)
        );
        boolean blindnessModeActive = activeMode == LightInversionMode.BLINDNESS || hasBlindnessEffect;
        boolean nightVisionModeActive = activeMode == LightInversionMode.NIGHT_VISION || hasNightVisionEffect;
        long dayTime = Math.floorMod(world.getTime(), 24000L);
        boolean nightTimeVision = isNightTimeForNightVision(dayTime, nightVisionModeActive);
        int darkSteps = darknessCandidateSteps.getOrDefault(player.getUniqueId(), 0);
        int requiredDarkSteps = nightVisionModeActive
            ? LIGHT_INVERSION_DARKNESS_CONFIRM_EXIT_STEPS
            : LIGHT_INVERSION_DARKNESS_CONFIRM_ENTER_STEPS;
        int brightSteps = brightnessCandidateSteps.getOrDefault(player.getUniqueId(), 0);
        int requiredBrightSteps = LIGHT_INVERSION_BRIGHTNESS_CONFIRM_FROM_NIGHT_VISION_STEPS;
        double targetStrength = getSunlightBrightness(player);
        double currentStrength = lightInversionStrengths.getOrDefault(player.getUniqueId(), targetStrength);
        double nextStrength = moveTowards(currentStrength, targetStrength, LIGHT_INVERSION_STRENGTH_STEP);
        double blindnessThreshold = blindnessModeActive
            ? LIGHT_INVERSION_MILD_BLINDNESS_EXIT_STRENGTH
            : LIGHT_INVERSION_MILD_BLINDNESS_MIN_STRENGTH;
        boolean forceBlindness = isRealBrightness(targetStrength, blindnessModeActive);
        boolean forceBlindnessFromSunlightExposure = isSunlightBurnExposure(
            world,
            eye.getBlock(),
            eye.getBlockX(),
            eye.getBlockY(),
            eye.getBlockZ(),
            localLightSample
        );

        double daytimeOcclusion = sampleDaytimeOcclusion(
            world,
            eye.getBlockX(),
            eye.getBlockY(),
            eye.getBlockZ()
        );
        double minOcclusion = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_OCCLUSION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_OCCLUSION;
        boolean occlusionPass = daytimeOcclusion >= minOcclusion;

        SurfaceDepthSample surfaceDepthSample = sampleSurfaceDepth(
            world,
            eye.getBlockX(),
            eye.getBlockY(),
            eye.getBlockZ()
        );
        double minSurfaceAverageDepth = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_AVERAGE_DEPTH
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_AVERAGE_DEPTH;
        double minSurfaceDeepFraction = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_DEEP_FRACTION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_DEEP_FRACTION;
        boolean surfaceAveragePass = surfaceDepthSample.averageDepth() >= minSurfaceAverageDepth;

        RegionalSkySample regionalSkySample = sampleRegionalSkyLight(
            world,
            eye.getBlockX(),
            eye.getBlockY(),
            eye.getBlockZ()
        );
        double averageRegionalSkyThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MAX_REGIONAL_AVERAGE_SKY_LIGHT
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MAX_REGIONAL_AVERAGE_SKY_LIGHT;
        double brightFractionThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MAX_REGIONAL_BRIGHT_FRACTION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MAX_REGIONAL_BRIGHT_FRACTION;
        boolean regionalPass = regionalSkySample.averageSkyLight() <= averageRegionalSkyThreshold
            && regionalSkySample.brightFraction() <= brightFractionThreshold;
        boolean regionalDaylightBright = isRegionalDaylightBright(dayTime, regionalSkySample, blindnessModeActive);
        boolean localSkyBrightForBlindness = !nightVisionModeActive
            && isLocalSkyBrightForBlindness(localLightSample, blindnessModeActive);
        boolean blindnessDecision = forceBlindnessFromSunlightExposure
            || (!nightTimeVision
                && (nextStrength >= blindnessThreshold || forceBlindness || regionalDaylightBright || localSkyBrightForBlindness));
        boolean suppressBlindnessSwitch = nightVisionModeActive
            && blindnessDecision
            && !forceBlindnessFromSunlightExposure
            && brightSteps < requiredBrightSteps;

        double averageCombinedThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_REAL_DARKNESS_EXIT_AVERAGE_LIGHT
            : LIGHT_INVERSION_REAL_DARKNESS_ENTER_AVERAGE_LIGHT;
        int maxSkyThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_REAL_DARKNESS_EXIT_MAX_SKY_LIGHT
            : LIGHT_INVERSION_REAL_DARKNESS_ENTER_MAX_SKY_LIGHT;
        double averageSkyThreshold = nightVisionModeActive
            ? LIGHT_INVERSION_REAL_DARKNESS_EXIT_AVERAGE_SKY_LIGHT
            : LIGHT_INVERSION_REAL_DARKNESS_ENTER_AVERAGE_SKY_LIGHT;
        boolean localPass = localLightSample.averageCombinedLight() <= averageCombinedThreshold
            && localLightSample.maxSkyLight() <= maxSkyThreshold
            && localLightSample.averageSkyLight() <= averageSkyThreshold;
        boolean localPitchBlackOverride = isLocalPitchBlackOverride(localLightSample);
        boolean regionalLeakOverride = isRegionalLeakOverride(
            daytimeOcclusion,
            minOcclusion,
            surfaceDepthSample,
            minSurfaceAverageDepth,
            minSurfaceDeepFraction,
            localLightSample
        );
        boolean allowRelaxedDeepFraction = regionalPass
            && localPass
            && canRelaxSurfaceDeepFractionThreshold(regionalSkySample, localLightSample);
        double effectiveMinSurfaceDeepFraction = minSurfaceDeepFraction;
        if (allowRelaxedDeepFraction) {
            effectiveMinSurfaceDeepFraction = Math.min(
                minSurfaceDeepFraction,
                LIGHT_INVERSION_DAYTIME_DARKNESS_RELAXED_MIN_SURFACE_DEEP_FRACTION
            );
        }
        boolean surfaceDeepPass = surfaceDepthSample.deepFraction() >= effectiveMinSurfaceDeepFraction;
        boolean surfacePass = surfaceAveragePass && surfaceDeepPass;
        boolean hardDarknessOverride = occlusionPass
            && regionalPass
            && localPass
            && isHardDarknessOverride(daytimeOcclusion, regionalSkySample, localLightSample);

        boolean realDarkness = nightTimeVision
            || localPitchBlackOverride
            || hardDarknessOverride
            || regionalLeakOverride
            || (occlusionPass && surfacePass && regionalPass && localPass);
        boolean nightVisionConfirmed = realDarkness && darkSteps >= requiredDarkSteps;
        boolean retainBlindnessInDarkTransition = blindnessModeActive && realDarkness && !nightVisionConfirmed;
        LightInversionMode desiredMode;
        if (suppressBlindnessSwitch) {
            desiredMode = LightInversionMode.NIGHT_VISION;
        } else if (blindnessDecision) {
            desiredMode = LightInversionMode.BLINDNESS;
        } else if (nightVisionConfirmed) {
            desiredMode = LightInversionMode.NIGHT_VISION;
        } else if (retainBlindnessInDarkTransition) {
            desiredMode = LightInversionMode.BLINDNESS;
        } else {
            desiredMode = LightInversionMode.NONE;
        }
        long holdRemainingTicks = activeMode == LightInversionMode.NONE
            ? 0L
            : Math.max(0L, lightInversionModeHoldUntilTicks.getOrDefault(player.getUniqueId(), 0L) - Bukkit.getCurrentTick());
        String failReason;
        if (nightTimeVision) {
            failReason = "night_time_override";
        } else if (localPitchBlackOverride) {
            failReason = "local_pitch_black_override";
        } else if (regionalLeakOverride) {
            failReason = "regional_leak_override";
        } else if (hardDarknessOverride) {
            failReason = "hard_darkness_override";
        } else if (!occlusionPass) {
            failReason = "occlusion";
        } else if (!regionalPass) {
            failReason = regionalSkySample.averageSkyLight() > averageRegionalSkyThreshold
                ? "regional_average_sky"
                : "regional_bright_fraction";
        } else if (!localPass) {
            if (localLightSample.averageCombinedLight() > averageCombinedThreshold) {
                failReason = "local_average_combined";
            } else if (localLightSample.maxSkyLight() > maxSkyThreshold) {
                failReason = "local_max_sky";
            } else {
                failReason = "local_average_sky";
            }
        } else if (!surfaceAveragePass) {
            failReason = "surface_average_depth";
        } else if (!surfaceDeepPass) {
            failReason = "surface_deep_fraction";
        } else {
            failReason = "pass";
        }

        return new LightDebugSnapshot(
            realDarkness,
            failReason,
            dayTime,
            hasNightVisionEffect,
            nightVisionDuration,
            hasBlindnessEffect,
            blindnessDuration,
            blindnessDecision,
            darkSteps,
            requiredDarkSteps,
            brightSteps,
            requiredBrightSteps,
            suppressBlindnessSwitch,
            activeMode,
            desiredMode,
            holdRemainingTicks,
            nextStrength,
            blindnessThreshold,
            forceBlindness,
            regionalDaylightBright,
            daytimeOcclusion,
            minOcclusion,
            surfaceDepthSample.averageDepth(),
            minSurfaceAverageDepth,
            surfaceDepthSample.deepFraction(),
            effectiveMinSurfaceDeepFraction,
            regionalSkySample.averageSkyLight(),
            averageRegionalSkyThreshold,
            regionalSkySample.brightFraction(),
            brightFractionThreshold,
            localLightSample.averageCombinedLight(),
            averageCombinedThreshold,
            localLightSample.maxSkyLight(),
            maxSkyThreshold,
            localLightSample.averageSkyLight(),
            averageSkyThreshold
        );
    }

    private double sampleDaytimeOcclusion(World world, int x, int y, int z) {
        double occlusionSum = 0.0;
        int columnCount = 0;

        for (int xOffset = -LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; xOffset <= LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; xOffset++) {
            for (int zOffset = -LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; zOffset <= LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; zOffset++) {
                occlusionSum += sampleDaytimeColumnOcclusion(world, x + xOffset, y, z + zOffset);
                columnCount++;
            }
        }

        if (columnCount == 0) {
            return 0.0;
        }

        return occlusionSum / columnCount;
    }

    private double sampleDaytimeColumnOcclusion(World world, int x, int y, int z) {
        double occlusion = 0.0;
        int firstOpenSkyY = world.getHighestBlockYAt(x, z) + 1;

        for (int depth = 0; depth <= LIGHT_INVERSION_DAYTIME_DARKNESS_SKY_SCAN_DEPTH; depth++) {
            int sampleY = y + depth;
            Block sampleBlock = world.getBlockAt(x, sampleY, z);
            if (sampleY >= firstOpenSkyY
                && sampleBlock.getLightFromSky() >= LIGHT_INVERSION_DAYTIME_BRIGHT_SKY_LIGHT_LEVEL) {
                break;
            }

            occlusion += getDaytimeBlockOcclusion(sampleBlock);
        }

        return occlusion;
    }

    private SurfaceDepthSample sampleSurfaceDepth(World world, int x, int y, int z) {
        double depthSum = 0.0;
        int sampleCount = 0;
        int deepCount = 0;

        for (int xOffset = -LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; xOffset <= LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; xOffset += LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_STEP) {
            for (int zOffset = -LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; zOffset <= LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; zOffset += LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_STEP) {
                int surfaceY = world.getHighestBlockYAt(
                    x + xOffset,
                    z + zOffset,
                    HeightMap.MOTION_BLOCKING_NO_LEAVES
                );
                int depth = Math.max(0, surfaceY - y);
                depthSum += depth;
                if (depth >= LIGHT_INVERSION_DAYTIME_SURFACE_DEEP_DEPTH) {
                    deepCount++;
                }
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            return new SurfaceDepthSample(0.0, 0.0);
        }

        return new SurfaceDepthSample(depthSum / sampleCount, deepCount / (double) sampleCount);
    }

    private double getDaytimeBlockOcclusion(Block block) {
        Material material = block.getType();
        if (material.isAir()) {
            return 0.0;
        }

        if (Tag.LEAVES.isTagged(material)) {
            return LIGHT_INVERSION_LEAF_OCCLUSION_WEIGHT;
        }

        if (material.isOccluding()) {
            return 1.0;
        }

        if (material.isSolid()) {
            return 0.55;
        }

        return 0.20;
    }

    private RegionalSkySample sampleRegionalSkyLight(World world, int x, int y, int z) {
        double skyLightSum = 0.0;
        int sampleCount = 0;
        int brightCount = 0;

        for (int xOffset = -LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; xOffset <= LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; xOffset++) {
            for (int zOffset = -LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; zOffset <= LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; zOffset++) {
                Block sampleBlock = world.getBlockAt(x + xOffset, y, z + zOffset);
                int skyLight = sampleBlock.getLightFromSky();
                skyLightSum += skyLight;
                if (skyLight >= LIGHT_INVERSION_DAYTIME_REGIONAL_BRIGHT_SKY_LIGHT_LEVEL) {
                    brightCount++;
                }
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            int skyLight = world.getBlockAt(x, y, z).getLightFromSky();
            double brightFraction = skyLight >= LIGHT_INVERSION_DAYTIME_REGIONAL_BRIGHT_SKY_LIGHT_LEVEL ? 1.0 : 0.0;
            return new RegionalSkySample(skyLight, brightFraction);
        }

        return new RegionalSkySample(skyLightSum / sampleCount, brightCount / (double) sampleCount);
    }

    private boolean isNightTimeForNightVision(long dayTime, boolean nightVisionModeActive) {
        if (nightVisionModeActive) {
            return dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_START
                || dayTime <= LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_END;
        }

        return dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START
            && dayTime <= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_END;
    }

    private boolean isRealBrightness(double sunlightBrightness, boolean blindnessModeActive) {
        double threshold = blindnessModeActive
            ? LIGHT_INVERSION_BLINDNESS_FORCE_EXIT_SUNLIGHT
            : LIGHT_INVERSION_BLINDNESS_FORCE_ENTER_SUNLIGHT;
        return sunlightBrightness >= threshold;
    }

    private boolean isRegionalDaylightBright(long dayTime, RegionalSkySample regionalSkySample, boolean blindnessModeActive) {
        if (dayTime < LIGHT_INVERSION_DAYLIGHT_FORCE_START || dayTime > LIGHT_INVERSION_DAYLIGHT_FORCE_END) {
            return false;
        }

        double minAverageRegionalSky = blindnessModeActive
            ? LIGHT_INVERSION_DAYLIGHT_FORCE_EXIT_MIN_REGIONAL_AVERAGE_SKY_LIGHT
            : LIGHT_INVERSION_DAYLIGHT_FORCE_ENTER_MIN_REGIONAL_AVERAGE_SKY_LIGHT;
        double minBrightFraction = blindnessModeActive
            ? LIGHT_INVERSION_DAYLIGHT_FORCE_EXIT_MIN_REGIONAL_BRIGHT_FRACTION
            : LIGHT_INVERSION_DAYLIGHT_FORCE_ENTER_MIN_REGIONAL_BRIGHT_FRACTION;
        return regionalSkySample.averageSkyLight() >= minAverageRegionalSky
            || regionalSkySample.brightFraction() >= minBrightFraction;
    }

    private boolean isLocalSkyBrightForBlindness(LocalLightSample localLightSample, boolean blindnessModeActive) {
        double minAverageSky = blindnessModeActive
            ? LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_EXIT_MIN_AVERAGE_SKY_LIGHT
            : LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_ENTER_MIN_AVERAGE_SKY_LIGHT;
        int minMaxSky = blindnessModeActive
            ? LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_EXIT_MIN_MAX_SKY_LIGHT
            : LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_ENTER_MIN_MAX_SKY_LIGHT;
        return localLightSample.averageSkyLight() >= minAverageSky
            && localLightSample.maxSkyLight() >= minMaxSky;
    }

    private boolean canRelaxSurfaceDeepFractionThreshold(RegionalSkySample regionalSkySample, LocalLightSample localLightSample) {
        return regionalSkySample.averageSkyLight() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_REGIONAL_AVERAGE_SKY_LIGHT
            && regionalSkySample.brightFraction() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_REGIONAL_BRIGHT_FRACTION
            && localLightSample.averageSkyLight() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_LOCAL_AVERAGE_SKY_LIGHT
            && localLightSample.maxSkyLight() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_LOCAL_MAX_SKY_LIGHT;
    }

    private boolean isHardDarknessOverride(double daytimeOcclusion, RegionalSkySample regionalSkySample, LocalLightSample localLightSample) {
        return daytimeOcclusion >= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MIN_OCCLUSION
            && regionalSkySample.averageSkyLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_REGIONAL_AVERAGE_SKY_LIGHT
            && regionalSkySample.brightFraction() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_REGIONAL_BRIGHT_FRACTION
            && localLightSample.averageSkyLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT
            && localLightSample.maxSkyLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT
            && localLightSample.averageCombinedLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT;
    }

    private boolean isRegionalLeakOverride(
        double daytimeOcclusion,
        double minOcclusion,
        SurfaceDepthSample surfaceDepthSample,
        double minSurfaceAverageDepth,
        double minSurfaceDeepFraction,
        LocalLightSample localLightSample
    ) {
        double requiredOcclusion = Math.max(minOcclusion, LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MIN_OCCLUSION);
        double requiredSurfaceAverageDepth = Math.max(
            minSurfaceAverageDepth,
            LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MIN_SURFACE_AVERAGE_DEPTH
        );
        double requiredSurfaceDeepFraction = Math.max(
            minSurfaceDeepFraction,
            LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MIN_SURFACE_DEEP_FRACTION
        );
        return daytimeOcclusion >= requiredOcclusion
            && surfaceDepthSample.averageDepth() >= requiredSurfaceAverageDepth
            && surfaceDepthSample.deepFraction() >= requiredSurfaceDeepFraction
            && localLightSample.averageCombinedLight() <= LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT
            && localLightSample.averageSkyLight() <= LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT
            && localLightSample.maxSkyLight() <= LIGHT_INVERSION_REGIONAL_LEAK_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT;
    }

    private boolean isLocalPitchBlackOverride(LocalLightSample localLightSample) {
        return localLightSample.averageCombinedLight() <= LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT
            && localLightSample.averageSkyLight() <= LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT
            && localLightSample.maxSkyLight() <= LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT;
    }

    private LightInversionMode inferLightInversionMode(boolean blindnessModeActive, boolean nightVisionModeActive) {
        if (nightVisionModeActive) {
            return LightInversionMode.NIGHT_VISION;
        }
        if (blindnessModeActive) {
            return LightInversionMode.BLINDNESS;
        }
        return LightInversionMode.NONE;
    }

    private LocalLightSample getLocalLightSample(Player player) {
        Location eye = player.getEyeLocation();
        World world = player.getWorld();
        int baseX = eye.getBlockX();
        int baseY = eye.getBlockY();
        int baseZ = eye.getBlockZ();
        int maxCombinedLight = 0;
        int maxSkyLight = 0;
        double combinedLightSum = 0.0;
        double skyLightSum = 0.0;
        int sampleCount = 0;

        for (int x = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x++) {
            for (int z = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z++) {
                Block sampleBlock = world.getBlockAt(baseX + x, baseY, baseZ + z);
                int combinedLight = sampleBlock.getLightLevel();
                int skyLight = sampleBlock.getLightFromSky();
                maxCombinedLight = Math.max(maxCombinedLight, combinedLight);
                maxSkyLight = Math.max(maxSkyLight, skyLight);
                combinedLightSum += combinedLight;
                skyLightSum += skyLight;
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            Block centerBlock = world.getBlockAt(baseX, baseY, baseZ);
            int combinedLight = centerBlock.getLightLevel();
            int skyLight = centerBlock.getLightFromSky();
            return new LocalLightSample(combinedLight, combinedLight, skyLight, skyLight);
        }

        return new LocalLightSample(
            maxCombinedLight,
            combinedLightSum / sampleCount,
            maxSkyLight,
            skyLightSum / sampleCount
        );
    }

    private LightSample getLightSample(Player player) {
        Location eye = player.getEyeLocation();
        World world = player.getWorld();
        int baseX = eye.getBlockX();
        int baseY = eye.getBlockY();
        int baseZ = eye.getBlockZ();
        Block centerBlock = world.getBlockAt(baseX, baseY, baseZ);
        double sampleSum = 0.0;
        double sampleMax = 0.0;
        int sampleCount = 0;

        for (int x = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x++) {
            for (int z = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z++) {
                Block sampleBlock = world.getBlockAt(baseX + x, baseY, baseZ + z);
                double sample = samplePerceivedBrightness(world, sampleBlock);
                sampleSum += sample;
                sampleMax = Math.max(sampleMax, sample);
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            double perceived = samplePerceivedBrightness(world, centerBlock);
            return new LightSample(centerBlock.getLightFromSky(), centerBlock.getLightFromBlocks(), perceived);
        }

        double sampleAverage = sampleSum / sampleCount;
        double perceived = clamp(
            sampleAverage * LIGHT_INVERSION_SAMPLE_AVERAGE_WEIGHT
                + sampleMax * LIGHT_INVERSION_SAMPLE_MAX_WEIGHT,
            0.0,
            1.0
        );
        return new LightSample(centerBlock.getLightFromSky(), centerBlock.getLightFromBlocks(), perceived);
    }

    private double getSunlightBrightness(Player player) {
        Location eye = player.getEyeLocation();
        World world = player.getWorld();
        int baseX = eye.getBlockX();
        int baseY = eye.getBlockY();
        int baseZ = eye.getBlockZ();
        Block centerBlock = world.getBlockAt(baseX, baseY, baseZ);
        double sampleSum = 0.0;
        double sampleMax = 0.0;
        int sampleCount = 0;

        for (int x = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x++) {
            for (int z = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z++) {
                Block sampleBlock = world.getBlockAt(baseX + x, baseY, baseZ + z);
                double sample = sampleSunlightBrightness(world, sampleBlock);
                sampleSum += sample;
                sampleMax = Math.max(sampleMax, sample);
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            return sampleSunlightBrightness(world, centerBlock);
        }

        double sampleAverage = sampleSum / sampleCount;
        return clamp(
            sampleAverage * LIGHT_INVERSION_SAMPLE_AVERAGE_WEIGHT
                + sampleMax * LIGHT_INVERSION_SAMPLE_MAX_WEIGHT,
            0.0,
            1.0
        );
    }

    private double sampleSunlightBrightness(World world, Block block) {
        double skyLight = block.getLightFromSky() / 15.0;

        if (block.getLightFromSky() <= 0) {
            skyLight *= SKY_NO_VIEW_MULTIPLIER;
        }

        long dayTime = world.getTime() % 24000L;
        double sunAngle = ((dayTime - 6000L) % 24000L) / 24000.0 * Math.PI * 2.0;
        double daylightFactor = (Math.cos(sunAngle) + 1.0) * 0.5;
        double skyTimeFactor = MIN_SKY_BRIGHTNESS_FACTOR + daylightFactor * (1.0 - MIN_SKY_BRIGHTNESS_FACTOR);
        skyLight *= skyTimeFactor;

        double weatherFactor = 1.0;
        if (world.hasStorm()) {
            weatherFactor -= STORM_DARKENING_FACTOR;
        }
        if (world.isThundering()) {
            weatherFactor -= THUNDER_DARKENING_FACTOR;
        }
        weatherFactor = clamp(weatherFactor, MIN_WEATHER_FACTOR, 1.0);
        skyLight *= weatherFactor;

        return clamp(skyLight * SKY_CONTRIBUTION_WEIGHT, 0.0, 1.0);
    }

    private double samplePerceivedBrightness(World world, Block block) {
        double skyLight = block.getLightFromSky() / 15.0;
        double blockLight = block.getLightFromBlocks() / 15.0;

        if (block.getLightFromSky() <= 0) {
            skyLight *= SKY_NO_VIEW_MULTIPLIER;
        }

        long dayTime = world.getTime() % 24000L;
        double sunAngle = ((dayTime - 6000L) % 24000L) / 24000.0 * Math.PI * 2.0;
        double daylightFactor = (Math.cos(sunAngle) + 1.0) * 0.5;
        double skyTimeFactor = MIN_SKY_BRIGHTNESS_FACTOR + daylightFactor * (1.0 - MIN_SKY_BRIGHTNESS_FACTOR);
        skyLight *= skyTimeFactor;

        double weatherFactor = 1.0;
        if (world.hasStorm()) {
            weatherFactor -= STORM_DARKENING_FACTOR;
        }
        if (world.isThundering()) {
            weatherFactor -= THUNDER_DARKENING_FACTOR;
        }
        weatherFactor = clamp(weatherFactor, MIN_WEATHER_FACTOR, 1.0);
        skyLight *= weatherFactor;

        double primary = Math.max(skyLight * SKY_CONTRIBUTION_WEIGHT, blockLight * BLOCK_CONTRIBUTION_WEIGHT);
        double secondary = Math.min(skyLight * SKY_CONTRIBUTION_WEIGHT, blockLight * BLOCK_CONTRIBUTION_WEIGHT);
        return clamp(primary + secondary * SECONDARY_LIGHT_WEIGHT, 0.0, 1.0);
    }

    private double moveTowards(double current, double target, double baseStep) {
        double delta = Math.abs(target - current);
        if (delta <= baseStep) {
            return target;
        }

        double adaptiveStep = Math.max(baseStep, delta * 0.40);
        return current + Math.copySign(Math.min(adaptiveStep, delta), target - current);
    }

    private boolean isModManagedPotionEffect(PotionEffect effect) {
        return effect != null
            && effect.isAmbient()
            && !effect.hasParticles()
            && !effect.hasIcon();
    }

    private void removeModManagedPotionEffect(Player player, PotionEffectType type) {
        PotionEffect existing = player.getPotionEffect(type);
        if (!isModManagedPotionEffect(existing)) {
            return;
        }
        player.removePotionEffect(type);
    }

    private void applyOrRefreshPotionEffect(Player player, PotionEffectType type, int amplifier, int durationTicks, int refreshThresholdTicks) {
        PotionEffect existing = player.getPotionEffect(type);
        if (existing != null
            && existing.getAmplifier() == amplifier
            && existing.getDuration() > refreshThresholdTicks) {
            return;
        }

        if (existing != null && !isModManagedPotionEffect(existing)) {
            return;
        }

        if (existing != null) {
            player.removePotionEffect(type);
        }

        player.addPotionEffect(new PotionEffect(
            type,
            durationTicks,
            amplifier,
            true,
            false,
            false
        ));
    }

    private static double clamp(double value, double min, double max) {
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    private static String fmt(double value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private record LightDebugSnapshot(
        boolean realDarkness,
        String failReason,
        long dayTime,
        boolean hasNightVisionEffect,
        int nightVisionDuration,
        boolean hasBlindnessEffect,
        int blindnessDuration,
        boolean blindnessDecision,
        int darknessCandidateSteps,
        int requiredDarknessSteps,
        int brightnessCandidateSteps,
        int requiredBrightnessSteps,
        boolean suppressBlindnessSwitch,
        LightInversionMode activeMode,
        LightInversionMode desiredMode,
        long holdRemainingTicks,
        double nextStrength,
        double blindnessThreshold,
        boolean forceBlindness,
        boolean regionalDaylightBright,
        double daytimeOcclusion,
        double minOcclusion,
        double surfaceAverageDepth,
        double minSurfaceAverageDepth,
        double surfaceDeepFraction,
        double minSurfaceDeepFraction,
        double regionalAverageSky,
        double maxRegionalAverageSky,
        double regionalBrightFraction,
        double maxRegionalBrightFraction,
        double localAverageCombined,
        double maxLocalAverageCombined,
        int localMaxSky,
        int maxLocalMaxSky,
        double localAverageSky,
        double maxLocalAverageSky
    ) {
        private String summaryLine() {
            return "[HI dbg] dark=" + realDarkness
                + " reason=" + failReason
                + " t=" + dayTime
                + " fxNV=" + hasNightVisionEffect + "(" + nightVisionDuration + ")"
                + " fxBL=" + hasBlindnessEffect + "(" + blindnessDuration + ")"
                + " blDecision=" + blindnessDecision
                + " darkSteps=" + darknessCandidateSteps + "/" + requiredDarknessSteps
                + " brightSteps=" + brightnessCandidateSteps + "/" + requiredBrightnessSteps
                + " holdNV=" + suppressBlindnessSwitch
                + " mode=" + activeMode + "->" + desiredMode
                + " hold=" + holdRemainingTicks
                + " occ=" + fmt(daytimeOcclusion) + "/" + fmt(minOcclusion)
                + " surf=" + fmt(surfaceAverageDepth) + "/" + fmt(minSurfaceAverageDepth)
                + " deep=" + fmt(surfaceDeepFraction) + "/" + fmt(minSurfaceDeepFraction)
                + " regBr=" + fmt(regionalBrightFraction) + "/" + fmt(maxRegionalBrightFraction);
        }

        private List<String> detailLines() {
            return List.of(
                "[HI dbg] dark=" + realDarkness + " reason=" + failReason + " dayTime=" + dayTime
                    + " fxNV=" + hasNightVisionEffect + "(" + nightVisionDuration + ")"
                    + " fxBL=" + hasBlindnessEffect + "(" + blindnessDuration + ")"
                    + " blDecision=" + blindnessDecision
                    + " darkSteps=" + darknessCandidateSteps + "/" + requiredDarknessSteps
                    + " brightSteps=" + brightnessCandidateSteps + "/" + requiredBrightnessSteps
                    + " holdNV=" + suppressBlindnessSwitch
                    + " mode=" + activeMode + "->" + desiredMode
                    + " hold=" + holdRemainingTicks,
                "[HI dbg] blindStrength=" + fmt(nextStrength) + " threshold(min)=" + fmt(blindnessThreshold)
                    + " forceBlind=" + forceBlindness + " regionalDayBright=" + regionalDaylightBright,
                "[HI dbg] occlusion=" + fmt(daytimeOcclusion) + " threshold(min)=" + fmt(minOcclusion),
                "[HI dbg] surfaceAvgDepth=" + fmt(surfaceAverageDepth) + " threshold(min)=" + fmt(minSurfaceAverageDepth)
                    + " surfaceDeepFraction=" + fmt(surfaceDeepFraction) + " threshold(min)=" + fmt(minSurfaceDeepFraction),
                "[HI dbg] regionalAvgSky=" + fmt(regionalAverageSky) + " threshold(max)=" + fmt(maxRegionalAverageSky)
                    + " regionalBrightFraction=" + fmt(regionalBrightFraction) + " threshold(max)=" + fmt(maxRegionalBrightFraction),
                "[HI dbg] localAvgCombined=" + fmt(localAverageCombined) + " threshold(max)=" + fmt(maxLocalAverageCombined)
                    + " localMaxSky=" + localMaxSky + " threshold(max)=" + maxLocalMaxSky
                    + " localAvgSky=" + fmt(localAverageSky) + " threshold(max)=" + fmt(maxLocalAverageSky)
            );
        }
    }

    private record LightSample(int skyLight, int blockLight, double perceivedBrightness) {
    }

    private record LocalLightSample(int maxCombinedLight, double averageCombinedLight, int maxSkyLight, double averageSkyLight) {
    }

    private record RegionalSkySample(double averageSkyLight, double brightFraction) {
    }

    private record SurfaceDepthSample(double averageDepth, double deepFraction) {
    }

    private enum LightInversionMode {
        NONE,
        BLINDNESS,
        NIGHT_VISION
    }
}
