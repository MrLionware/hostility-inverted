package com.calebrubiano.hostilityinverted;

import net.minecraft.block.BlockState;
import net.minecraft.block.BedBlock;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.ai.brain.MemoryModuleType;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.WitchEntity;
import net.minecraft.entity.passive.IronGolemEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.registry.tag.DamageTypeTags;
import net.minecraft.world.Heightmap;
import net.minecraft.world.LightType;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class HostilityInvertedMod implements ModInitializer {
    private static final String ILLAGER_ALLY_TAG = "hostility_inverted_ally";
    private static final String LIGHT_INVERSION_BLINDNESS_TAG = "hostility_inverted_light_blindness";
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
    private static final int PASSIVE_PATH_REFRESH_INTERVAL_TICKS = 10;
    private static final int SUNLIGHT_BURN_SECONDS = 8;
    private static final long SUNLIGHT_BURN_FIRE_DAMAGE_INTERVAL_TICKS = 12L;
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
    private static final double MIN_WEATHER_FACTOR = 0.35;
    private static final double RAIN_DARKENING_FACTOR = 0.35;
    private static final double THUNDER_DARKENING_FACTOR = 0.45;
    private static final double PASSIVE_AGGRO_RANGE = 20.0;
    private static final double PASSIVE_AGGRO_RANGE_SQUARED = PASSIVE_AGGRO_RANGE * PASSIVE_AGGRO_RANGE;
    private static final double PASSIVE_ATTACK_RANGE_SQUARED = 4.0;
    private static final float PASSIVE_MIN_DAMAGE = 0.75F;
    private static final float PASSIVE_MAX_DAMAGE = 16.0F;
    private static final double PASSIVE_CHASE_SPEED_MULTIPLIER = 1.0;
    private static final double VILLAGER_CHASE_SPEED_MULTIPLIER = 0.55;
    private static final double VILLAGER_FEAR_SCAN_RANGE = 24.0;

    private static final double ALLY_RAID_RADIUS = 32.0;
    private static final double ALLY_RAID_RADIUS_SQUARED = ALLY_RAID_RADIUS * ALLY_RAID_RADIUS;
    private static final double ALLY_DEFENDER_SCAN_RADIUS = ALLY_RAID_RADIUS * 2.0;

    private static final Item[] WITCH_BASIC_REWARDS = new Item[] {
        Items.REDSTONE,
        Items.GLOWSTONE_DUST,
        Items.GUNPOWDER,
        Items.FERMENTED_SPIDER_EYE,
        Items.SUGAR
    };
    private static final EntityType<?>[] DAYTIME_PASSIVE_BOOST_TYPES = new EntityType[] {
        EntityType.SHEEP,
        EntityType.COW,
        EntityType.PIG,
        EntityType.CHICKEN,
        EntityType.RABBIT
    };
    private static final Map<UUID, Double> LIGHT_INVERSION_STRENGTHS = new HashMap<>();
    private static final Map<UUID, Long> LIGHT_INVERSION_DEBUG_LAST_TICKS = new HashMap<>();
    private static final Map<UUID, Integer> LIGHT_INVERSION_DARKNESS_CANDIDATE_STEPS = new HashMap<>();
    private static final Map<UUID, Integer> LIGHT_INVERSION_BRIGHTNESS_CANDIDATE_STEPS = new HashMap<>();
    private static final Map<UUID, LightInversionMode> LIGHT_INVERSION_ACTIVE_MODES = new HashMap<>();
    private static final Map<UUID, Long> LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS = new HashMap<>();
    private static final Map<UUID, Long> SUNLIGHT_BURN_LAST_DAMAGE_TICKS = new HashMap<>();
    private static final Map<UUID, PendingInvertedSleepWake> PENDING_INVERTED_SLEEP_WAKES = new HashMap<>();

    @Override
    public void onInitialize() {
        UseEntityCallback.EVENT.register(HostilityInvertedMod::onUseEntity);
        UseBlockCallback.EVENT.register(HostilityInvertedMod::onUseBlock);
        ServerTickEvents.END_WORLD_TICK.register(HostilityInvertedMod::onWorldTick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
            literal("hostilityinverted")
                .then(literal("debuglight")
                    .then(literal("on")
                        .executes(context -> executeDebugLightToggle(context.getSource(), true, null))
                        .then(argument("player", EntityArgumentType.player())
                            .executes(context -> executeDebugLightToggle(context.getSource(), true, EntityArgumentType.getPlayer(context, "player")))))
                    .then(literal("off")
                        .executes(context -> executeDebugLightToggle(context.getSource(), false, null))
                        .then(argument("player", EntityArgumentType.player())
                            .executes(context -> executeDebugLightToggle(context.getSource(), false, EntityArgumentType.getPlayer(context, "player")))))
                    .then(literal("once")
                        .executes(context -> executeDebugLightSnapshot(context.getSource(), null))
                        .then(argument("player", EntityArgumentType.player())
                            .executes(context -> executeDebugLightSnapshot(context.getSource(), EntityArgumentType.getPlayer(context, "player"))))))
        ));
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(HostilityInvertedMod::allowLivingDamage);
        ServerLivingEntityEvents.AFTER_DAMAGE.register(HostilityInvertedMod::afterLivingDamage);
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof MobEntity mob && isInvertedHostileMob(mob)) {
                sanitizeLoadedHostileMob(mob);
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> clearTrackedPlayerState(handler.player.getUuid()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> clearRuntimeCaches());
    }

    private static ActionResult onUseEntity(PlayerEntity player, World world, Hand hand, Entity entity, net.minecraft.util.hit.EntityHitResult hitResult) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }

        if (!(entity instanceof PillagerEntity) && !(entity instanceof WitchEntity)) {
            return ActionResult.PASS;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        ItemStack payment = player.getStackInHand(hand);

        if (payment.isOf(Items.OMINOUS_BOTTLE)) {
            joinIllagers(player, payment);
            return ActionResult.CONSUME;
        }

        if (payment.isEmpty() && player.isSneaking()) {
            leaveIllagers(player);
            return ActionResult.CONSUME;
        }

        if (payment.isOf(Items.EMERALD_BLOCK)) {
            completePremiumTrade(player, entity, payment);
            return ActionResult.CONSUME;
        }

        if (payment.isOf(Items.EMERALD)) {
            completeBasicTrade(player, entity, payment);
            return ActionResult.CONSUME;
        }

        player.sendMessage(Text.literal("Bring Emeralds to trade. Use an Ominous Bottle to join the illagers."), true);
        return ActionResult.SUCCESS;
    }

    private static ActionResult onUseBlock(PlayerEntity player, World world, Hand hand, BlockHitResult hitResult) {
        if (hand != Hand.MAIN_HAND) {
            return ActionResult.PASS;
        }

        BlockState state = world.getBlockState(hitResult.getBlockPos());
        if (!(state.getBlock() instanceof BedBlock)) {
            return ActionResult.PASS;
        }

        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }

        if (!(world instanceof ServerWorld serverWorld) || serverWorld.getRegistryKey() != World.OVERWORLD) {
            return ActionResult.PASS;
        }

        if (!isSurvivalPlayer(player)) {
            return ActionResult.PASS;
        }

        long dayTime = Math.floorMod(serverWorld.getTimeOfDay(), 24000L);
        if (dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_START) {
            player.sendMessage(Text.literal("You can only sleep during the day."), true);
            return ActionResult.CONSUME;
        }

        var sleepResult = player.trySleep(hitResult.getBlockPos());
        if (sleepResult.left().isPresent()) {
            PlayerEntity.SleepFailureReason failureReason = sleepResult.left().get();
            boolean isNonTimeFailure = failureReason == PlayerEntity.SleepFailureReason.TOO_FAR_AWAY
                || failureReason == PlayerEntity.SleepFailureReason.OBSTRUCTED
                || failureReason == PlayerEntity.SleepFailureReason.NOT_SAFE;
            if (!isNonTimeFailure
                && player instanceof ServerPlayerEntity serverPlayer
                && serverPlayer.isAlive()
                && !serverPlayer.isSleeping()
                && shouldAllowInvertedDaySleep(serverPlayer)) {
                serverPlayer.sleep(hitResult.getBlockPos());
                serverWorld.updateSleepingPlayers();
                queuePendingInvertedSleepWake(serverPlayer, serverWorld);
                return ActionResult.CONSUME;
            }

            Text failureMessage = failureReason.message();
            if (failureMessage != null) {
                player.sendMessage(failureMessage, true);
            }
            return ActionResult.CONSUME;
        }

        queuePendingInvertedSleepWake(player, serverWorld);
        return ActionResult.CONSUME;
    }

    public static boolean shouldAllowInvertedDaySleep(ServerPlayerEntity player) {
        if (!isSurvivalPlayer(player)) {
            return false;
        }

        ServerWorld world = player.getEntityWorld();
        if (world.getRegistryKey() != World.OVERWORLD) {
            return false;
        }

        long dayTime = Math.floorMod(world.getTimeOfDay(), 24000L);
        return dayTime < LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_START;
    }

    private static void queuePendingInvertedSleepWake(PlayerEntity player, ServerWorld world) {
        PENDING_INVERTED_SLEEP_WAKES.put(
            player.getUuid(),
            new PendingInvertedSleepWake(world.getRegistryKey(), world.getTime() + INVERTED_SLEEP_ANIMATION_TICKS)
        );
    }

    private static void completeBasicTrade(PlayerEntity player, Entity trader, ItemStack payment) {
        consume(payment, player, 1);

        ItemStack reward;
        if (trader instanceof PillagerEntity) {
            reward = new ItemStack(Items.ARROW, 16);
            player.sendMessage(Text.literal("Pillager deal: 1 Emerald for 16 Arrows."), true);
        } else {
            Item rewardItem = WITCH_BASIC_REWARDS[player.getRandom().nextInt(WITCH_BASIC_REWARDS.length)];
            reward = new ItemStack(rewardItem, 3);
            player.sendMessage(Text.literal("Witch deal: 1 Emerald for brewing supplies."), true);
        }

        player.getInventory().offerOrDrop(reward);
    }

    private static void completePremiumTrade(PlayerEntity player, Entity trader, ItemStack payment) {
        consume(payment, player, 1);

        if (trader instanceof PillagerEntity) {
            player.getInventory().offerOrDrop(new ItemStack(Items.CROSSBOW, 1));
            player.getInventory().offerOrDrop(new ItemStack(Items.ARROW, 32));
            player.sendMessage(Text.literal("Elite pillager deal: Emerald Block for a Crossbow bundle."), true);
            return;
        }

        player.getInventory().offerOrDrop(new ItemStack(Items.EXPERIENCE_BOTTLE, 4));
        player.getInventory().offerOrDrop(new ItemStack(Items.ENDER_PEARL, 2));
        player.sendMessage(Text.literal("Elite witch deal: Emerald Block for dark arcane supplies."), true);
    }

    private static void joinIllagers(PlayerEntity player, ItemStack bottleStack) {
        if (isIllagerAlly(player)) {
            player.sendMessage(Text.literal("You are already sworn to the illagers."), true);
            return;
        }

        player.addCommandTag(ILLAGER_ALLY_TAG);
        consume(bottleStack, player, 1);
        player.sendMessage(Text.literal("You swore loyalty to the illagers. They will raid villages with you."), false);
    }

    private static void leaveIllagers(PlayerEntity player) {
        if (!isIllagerAlly(player)) {
            player.sendMessage(Text.literal("You are not allied with the illagers."), true);
            return;
        }

        player.removeCommandTag(ILLAGER_ALLY_TAG);
        player.sendMessage(Text.literal("You abandoned the illager pact."), false);
    }

    private static void consume(ItemStack stack, PlayerEntity player, int amount) {
        if (!player.isCreative()) {
            stack.decrement(amount);
        }
    }

    private static boolean isIllagerAlly(PlayerEntity player) {
        return player.getCommandTags().contains(ILLAGER_ALLY_TAG);
    }

    private static int executeDebugLightToggle(ServerCommandSource source, boolean enabled, ServerPlayerEntity explicitTarget) {
        ServerPlayerEntity target = resolveCommandTarget(source, explicitTarget);
        if (target == null) {
            return 0;
        }

        if (enabled) {
            target.addCommandTag(LIGHT_INVERSION_DEBUG_TAG);
            source.sendFeedback(() -> Text.literal("Light debug enabled for " + target.getName().getString()), false);
        } else {
            target.removeCommandTag(LIGHT_INVERSION_DEBUG_TAG);
            LIGHT_INVERSION_DEBUG_LAST_TICKS.remove(target.getUuid());
            source.sendFeedback(() -> Text.literal("Light debug disabled for " + target.getName().getString()), false);
        }
        return 1;
    }

    private static int executeDebugLightSnapshot(ServerCommandSource source, ServerPlayerEntity explicitTarget) {
        ServerPlayerEntity target = resolveCommandTarget(source, explicitTarget);
        if (target == null) {
            return 0;
        }
        ServerWorld world = target.getCommandSource().getWorld();
        LightDebugSnapshot snapshot = createLightDebugSnapshot(world, target);
        for (String line : snapshot.detailLines()) {
            source.sendFeedback(() -> Text.literal(line), false);
        }
        return 1;
    }

    private static ServerPlayerEntity resolveCommandTarget(ServerCommandSource source, ServerPlayerEntity explicitTarget) {
        if (explicitTarget != null) {
            return explicitTarget;
        }

        Entity executor = source.getEntity();
        if (executor instanceof ServerPlayerEntity player) {
            return player;
        }

        source.sendError(Text.literal("Specify a player when running from console."));
        return null;
    }

    private static void onWorldTick(ServerWorld world) {
        processPendingInvertedSleepWakeups(world);
        applySunlightBurning(world);
        if (world.getTime() % PASSIVE_DAY_SPAWN_BOOST_INTERVAL_TICKS == 0) {
            runDaytimePassiveSpawnBoost(world);
        }
        if (world.getTime() % PASSIVE_UPDATE_INTERVAL_TICKS == 0) {
            updateNearbyMobBehavior(world);
        }
        if (world.getTime() % RAID_UPDATE_INTERVAL_TICKS == 0) {
            runIllagerAllyRaidLogic(world);
        }
        if (world.getTime() % LIGHT_INVERSION_UPDATE_INTERVAL_TICKS == 0) {
            applyLightInversion(world);
        }
    }

    private static void processPendingInvertedSleepWakeups(ServerWorld world) {
        if (PENDING_INVERTED_SLEEP_WAKES.isEmpty()) {
            return;
        }

        long tick = world.getTime();
        List<UUID> completed = new ArrayList<>();
        for (Map.Entry<UUID, PendingInvertedSleepWake> entry : PENDING_INVERTED_SLEEP_WAKES.entrySet()) {
            PendingInvertedSleepWake pending = entry.getValue();
            if (!pending.worldKey().equals(world.getRegistryKey())) {
                continue;
            }
            if (tick < pending.wakeTick()) {
                continue;
            }

            ServerPlayerEntity player = world.getServer().getPlayerManager().getPlayer(entry.getKey());
            if (player == null || player.getEntityWorld() != world || !player.isAlive()) {
                completed.add(entry.getKey());
                continue;
            }

            if (player.isSleeping()) {
                player.wakeUp(false, true);
            }

            setWorldToNextNight(world);
            player.sendMessage(Text.literal("You slept through the day. Night has fallen."), true);
            completed.add(entry.getKey());
        }

        for (UUID playerId : completed) {
            PENDING_INVERTED_SLEEP_WAKES.remove(playerId);
        }
    }

    private static void setWorldToNextNight(ServerWorld world) {
        long dayTime = Math.floorMod(world.getTimeOfDay(), 24000L);
        long worldTime = world.getTimeOfDay();
        long nextNightTime = worldTime - dayTime + LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START;
        if (nextNightTime <= worldTime) {
            nextNightTime += 24000L;
        }
        world.setTimeOfDay(nextNightTime);
    }

    private static void applySunlightBurning(ServerWorld world) {
        for (PlayerEntity player : world.getPlayers()) {
            if (!isSurvivalPlayer(player) || !player.isAlive()) {
                clearSunlightBurning(player);
                continue;
            }
            tryBurnPlayerInSunlight(world, player);
        }
    }

    private static void tryBurnPlayerInSunlight(ServerWorld world, PlayerEntity player) {
        BlockPos eyePos = BlockPos.ofFloored(player.getEyePos());
        LocalLightSample localLightSample = sampleLocalCombinedLight(world, eyePos);
        if (!isSunlightBurnExposure(world, player, eyePos, localLightSample)) {
            clearSunlightBurning(player);
            return;
        }
        ItemStack helmet = player.getEquippedStack(EquipmentSlot.HEAD);
        if (isSunProtectiveHelmet(helmet)) {
            if (helmet.isDamageable()) {
                helmet.setDamage(helmet.getDamage() + player.getRandom().nextInt(2));
                if (helmet.getDamage() >= helmet.getMaxDamage()) {
                    player.sendEquipmentBreakStatus(helmet.getItem(), EquipmentSlot.HEAD);
                    player.equipStack(EquipmentSlot.HEAD, ItemStack.EMPTY);
                }
            }
            clearSunlightBurning(player);
            return;
        }

        player.setOnFireFor(SUNLIGHT_BURN_SECONDS);
        player.addCommandTag(SUNLIGHT_BURN_TAG);
    }

    private static boolean isSunProtectiveHelmet(ItemStack helmet) {
        return helmet.isOf(Items.DIAMOND_HELMET) || helmet.isOf(Items.NETHERITE_HELMET);
    }

    private static boolean isSunlightBurnExposure(ServerWorld world, PlayerEntity player, BlockPos eyePos) {
        LocalLightSample localLightSample = sampleLocalCombinedLight(world, eyePos);
        return isSunlightBurnExposure(world, player, eyePos, localLightSample);
    }

    private static boolean isSunlightBurnExposure(
        ServerWorld world,
        PlayerEntity player,
        BlockPos eyePos,
        LocalLightSample localLightSample
    ) {
        long dayTime = Math.floorMod(world.getTimeOfDay(), 24000L);
        if (dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START) {
            return false;
        }
        if (player.isTouchingWaterOrRain()) {
            return false;
        }
        if (!world.isSkyVisible(eyePos)) {
            return false;
        }
        return isLocalSkyBrightForBlindness(localLightSample, false);
    }

    private static void clearSunlightBurning(PlayerEntity player) {
        SUNLIGHT_BURN_LAST_DAMAGE_TICKS.remove(player.getUuid());
        if (!player.getCommandTags().contains(SUNLIGHT_BURN_TAG)) {
            return;
        }
        player.removeCommandTag(SUNLIGHT_BURN_TAG);
        if (player.isOnFire()) {
            player.extinguish();
        }
    }

    private static void runDaytimePassiveSpawnBoost(ServerWorld world) {
        if (world.getRegistryKey() != World.OVERWORLD) {
            return;
        }

        long dayTime = Math.floorMod(world.getTimeOfDay(), 24000L);
        if (dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START) {
            return;
        }

        List<PlayerEntity> survivalPlayers = collectSurvivalPlayers(world);
        if (survivalPlayers.isEmpty()) {
            return;
        }

        for (PlayerEntity player : survivalPlayers) {
            int nearbyConvertedPassives = world.getEntitiesByClass(
                MobEntity.class,
                player.getBoundingBox().expand(PASSIVE_DAY_SPAWN_MAX_DISTANCE),
                mob -> !mob.isAiDisabled() && isConvertedPassive(mob)
            ).size();
            if (nearbyConvertedPassives >= PASSIVE_DAY_SPAWN_MAX_NEARBY) {
                continue;
            }

            for (int attempt = 0; attempt < PASSIVE_DAY_SPAWN_ATTEMPTS_PER_PLAYER; attempt++) {
                BlockPos spawnPos = findDaytimePassiveSpawnPos(world, player);
                if (spawnPos == null) {
                    continue;
                }

                if (trySpawnDaytimePassiveMob(world, spawnPos)) {
                    break;
                }
            }
        }
    }

    private static BlockPos findDaytimePassiveSpawnPos(ServerWorld world, PlayerEntity player) {
        for (int i = 0; i < PASSIVE_DAY_SPAWN_POSITION_TRIES; i++) {
            double angle = world.random.nextDouble() * (Math.PI * 2.0);
            int distance = PASSIVE_DAY_SPAWN_MIN_DISTANCE
                + world.random.nextInt(PASSIVE_DAY_SPAWN_MAX_DISTANCE - PASSIVE_DAY_SPAWN_MIN_DISTANCE + 1);
            int x = MathHelper.floor(player.getX() + Math.cos(angle) * distance);
            int z = MathHelper.floor(player.getZ() + Math.sin(angle) * distance);

            BlockPos surface = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, new BlockPos(x, player.getBlockY(), z));
            BlockPos below = surface.down();
            if (!world.getWorldBorder().contains(surface)) {
                continue;
            }
            if (!world.getBlockState(below).isIn(BlockTags.ANIMALS_SPAWNABLE_ON)) {
                continue;
            }
            if (!world.getBlockState(surface).isAir() || !world.getBlockState(surface.up()).isAir()) {
                continue;
            }
            return surface;
        }
        return null;
    }

    private static boolean trySpawnDaytimePassiveMob(ServerWorld world, BlockPos spawnPos) {
        EntityType<?> type = DAYTIME_PASSIVE_BOOST_TYPES[world.random.nextInt(DAYTIME_PASSIVE_BOOST_TYPES.length)];
        Entity spawned = type.create(world, SpawnReason.NATURAL);
        if (!(spawned instanceof MobEntity mob)) {
            return false;
        }
        if (isOriginalHostileMob(mob) || mob instanceof VillagerEntity || mob instanceof IronGolemEntity) {
            mob.discard();
            return false;
        }

        mob.refreshPositionAndAngles(spawnPos, world.random.nextFloat() * 360.0F, 0.0F);
        return world.spawnEntity(mob);
    }

    private static void updateNearbyMobBehavior(ServerWorld world) {
        List<PlayerEntity> survivalPlayers = collectSurvivalPlayers(world);
        if (survivalPlayers.isEmpty()) {
            return;
        }

        Set<MobEntity> nearbyPassiveMobs = new HashSet<>();
        Set<MobEntity> hostileMobsAggroedToPlayers = new HashSet<>();

        for (PlayerEntity player : survivalPlayers) {
            Box nearby = player.getBoundingBox().expand(PASSIVE_AGGRO_RANGE);

            nearbyPassiveMobs.addAll(world.getEntitiesByClass(
                MobEntity.class,
                nearby,
                mob -> !mob.isAiDisabled() && isConvertedPassive(mob)
            ));

            hostileMobsAggroedToPlayers.addAll(world.getEntitiesByClass(
                MobEntity.class,
                nearby,
                mob -> !mob.isAiDisabled()
                    && isInvertedHostileMob(mob)
                    && ((mob.getTarget() instanceof PlayerEntity target && isSurvivalPlayer(target))
                    || (mob.getAttacker() instanceof PlayerEntity attacker && isSurvivalPlayer(attacker)))
            ));
        }

        for (MobEntity hostileMob : hostileMobsAggroedToPlayers) {
            pacifyHostileMob(hostileMob);
        }

        for (MobEntity passiveMob : nearbyPassiveMobs) {
            PlayerEntity closestPlayer = findClosestSurvivalPlayerInRange(passiveMob, survivalPlayers);
            if (closestPlayer != null) {
                forcePassiveMobAggression(world, passiveMob, closestPlayer);
            }
        }
    }

    public static boolean isOriginalHostileMob(MobEntity mob) {
        return mob.getType().getSpawnGroup() == SpawnGroup.MONSTER || mob instanceof Monster;
    }

    public static boolean isInvertedHostileMob(MobEntity mob) {
        if (!isOriginalHostileMob(mob)) {
            return false;
        }
        if (isProvokedHostileMob(mob)) {
            return false;
        }
        EntityType<?> type = mob.getType();
        return type != EntityType.WARDEN
            && type != EntityType.WITHER
            && type != EntityType.ENDER_DRAGON;
    }

    private static boolean isProvokedHostileMob(MobEntity mob) {
        return mob.getCommandTags().contains(PROVOKED_HOSTILE_TAG);
    }

    private static boolean isConvertedPassive(MobEntity mob) {
        return !isOriginalHostileMob(mob);
    }

    private static void sanitizeLoadedHostileMob(MobEntity mob) {
        if (mob.getTarget() instanceof PlayerEntity || mob.getAttacker() instanceof PlayerEntity) {
            pacifyHostileMob(mob);
        }
    }

    private static void pacifyHostileMob(MobEntity mob) {
        LivingEntity target = mob.getTarget();
        LivingEntity attacker = mob.getAttacker();
        boolean hasVillageDefenderTarget = target != null && isVillageDefender(target);
        LivingEntity fallbackVillageDefenderTarget = hasVillageDefenderTarget ? null : findClosestVillageDefenderTarget(mob);

        if (mob instanceof CreeperEntity creeper && !hasVillageDefenderTarget) {
            creeper.setFuseSpeed(-1);
        }

        if (!hasVillageDefenderTarget && fallbackVillageDefenderTarget != null) {
            mob.setTarget(fallbackVillageDefenderTarget);
            hasVillageDefenderTarget = true;
        }

        if (!hasVillageDefenderTarget) {
            mob.setTarget(null);
            clearHostileBrainMemories(mob);
        }
        if (attacker != null && !isVillageDefender(attacker)) {
            mob.setAttacker(null);
        }

        mob.setAttacking(false);

        if (!hasVillageDefenderTarget && mob instanceof PathAwareEntity pathAwareEntity) {
            pathAwareEntity.getNavigation().stop();
        }
    }

    private static void clearHostileBrainMemories(MobEntity mob) {
        mob.getBrain().forget(MemoryModuleType.ATTACK_TARGET);
        mob.getBrain().forget(MemoryModuleType.ANGRY_AT);
        mob.getBrain().forget(MemoryModuleType.HURT_BY_ENTITY);
    }

    private static boolean allowLivingDamage(LivingEntity entity, DamageSource source, float amount) {
        if (!(entity instanceof PlayerEntity player)) {
            return true;
        }

        if (isSunlightBurnFireDamage(player, source) && !allowSunlightFireDamageTick(player)) {
            return false;
        }

        return !isHostileSource(source);
    }

    private static void afterLivingDamage(
        LivingEntity entity,
        DamageSource source,
        float baseDamageTaken,
        float damageTaken,
        boolean blocked
    ) {
        if (!(entity instanceof MobEntity mob) || damageTaken <= 0.0F) {
            return;
        }

        PlayerEntity attacker = resolvePlayerAttacker(source);
        if (attacker == null || !isInvertedHostileMob(mob)) {
            return;
        }

        markHostileAsProvoked(mob, attacker);
    }

    private static PlayerEntity resolvePlayerAttacker(DamageSource source) {
        if (source.getAttacker() instanceof PlayerEntity playerAttacker) {
            return playerAttacker;
        }
        if (source.getSource() instanceof PlayerEntity playerSource) {
            return playerSource;
        }
        return null;
    }

    private static void markHostileAsProvoked(MobEntity mob, PlayerEntity attacker) {
        mob.addCommandTag(PROVOKED_HOSTILE_TAG);
        mob.setTarget(attacker);
        mob.setAttacker(attacker);
        mob.setAttacking(true);
        if (mob instanceof PathAwareEntity pathAwareEntity) {
            pathAwareEntity.getNavigation().startMovingTo(attacker, 1.0);
        }
    }

    private static boolean isSunlightBurnFireDamage(PlayerEntity player, DamageSource source) {
        return player.getCommandTags().contains(SUNLIGHT_BURN_TAG) && source.isIn(DamageTypeTags.IS_FIRE);
    }

    private static boolean allowSunlightFireDamageTick(PlayerEntity player) {
        UUID playerId = player.getUuid();
        long tick = player.getEntityWorld().getTime();
        Long lastDamageTick = SUNLIGHT_BURN_LAST_DAMAGE_TICKS.get(playerId);
        if (lastDamageTick != null && tick - lastDamageTick < SUNLIGHT_BURN_FIRE_DAMAGE_INTERVAL_TICKS) {
            return false;
        }
        SUNLIGHT_BURN_LAST_DAMAGE_TICKS.put(playerId, tick);
        return true;
    }

    private static boolean isHostileSource(DamageSource source) {
        return isHostileSourceEntity(source.getAttacker()) || isHostileSourceEntity(source.getSource());
    }

    private static boolean isHostileSourceEntity(Entity entity) {
        return entity instanceof MobEntity mob && isInvertedHostileMob(mob);
    }

    private static void forcePassiveMobAggression(ServerWorld world, MobEntity mob, PlayerEntity player) {
        if (!isSurvivalPlayer(player)) {
            return;
        }

        if (mob instanceof VillagerEntity villager && shouldPreserveVillagerFear(world, villager)) {
            if (villager.getTarget() instanceof PlayerEntity) {
                villager.setTarget(null);
            }
            if (villager.getAttacker() instanceof PlayerEntity) {
                villager.setAttacker(null);
            }
            if (villager instanceof PathAwareEntity villagerPathAwareEntity) {
                villagerPathAwareEntity.getNavigation().stop();
            }
            villager.getBrain().forget(MemoryModuleType.ATTACK_TARGET);
            villager.getBrain().forget(MemoryModuleType.ANGRY_AT);
            villager.setAttacking(false);
            return;
        }

        boolean targetChanged = mob.getTarget() != player;
        if (targetChanged) {
            mob.setTarget(player);
        }

        if (mob instanceof PathAwareEntity pathAwareEntity
            && (targetChanged || shouldRefreshPassivePathing(mob))) {
            pathAwareEntity.getNavigation().startMovingTo(player, getPassiveChaseSpeedMultiplier(mob));
        }

        if (isPassiveAttackTick(mob)
            && mob.squaredDistanceTo(player) <= PASSIVE_ATTACK_RANGE_SQUARED) {
            float attackDamage = calculatePassiveMobDamage(mob);
            player.damage(world, world.getDamageSources().mobAttack(mob), attackDamage);
            mob.swingHand(Hand.MAIN_HAND);
        }
    }

    private static float calculatePassiveMobDamage(MobEntity mob) {
        EntityAttributeInstance attackDamageAttribute = mob.getAttributeInstance(EntityAttributes.ATTACK_DAMAGE);
        double baseDamage = attackDamageAttribute != null ? attackDamageAttribute.getValue() : getFallbackBaseDamage(mob);

        double equipmentBonus = mob.getMainHandStack().isEmpty() ? 0.0 : 0.8;
        double speedBonus = Math.max(0.0, mob.getMovementSpeed() - 0.1) * 2.0;
        double groupMultiplier = getSpawnGroupDamageMultiplier(mob.getType().getSpawnGroup());
        double variance = 0.9 + mob.getRandom().nextDouble() * 0.2;

        double totalDamage = (baseDamage + equipmentBonus + speedBonus) * groupMultiplier * variance;
        return MathHelper.clamp((float) totalDamage, PASSIVE_MIN_DAMAGE, PASSIVE_MAX_DAMAGE);
    }

    private static double getFallbackBaseDamage(MobEntity mob) {
        double healthComponent = mob.getMaxHealth() * 0.08;
        double sizeComponent = mob.getWidth() * 1.2 + mob.getHeight() * 0.3;
        double massComponent = Math.sqrt(Math.max(0.1, mob.getWidth() * mob.getHeight())) * 0.45;
        return 0.6 + healthComponent + sizeComponent + massComponent;
    }

    private static double getSpawnGroupDamageMultiplier(SpawnGroup group) {
        return switch (group) {
            case AMBIENT -> 0.7;
            case WATER_AMBIENT -> 0.65;
            case WATER_CREATURE -> 0.8;
            case UNDERGROUND_WATER_CREATURE -> 0.85;
            case AXOLOTLS -> 0.9;
            default -> 1.0;
        };
    }

    private static boolean isPassiveAttackTick(MobEntity mob) {
        if (PASSIVE_ATTACK_INTERVAL_TICKS <= PASSIVE_UPDATE_INTERVAL_TICKS) {
            return true;
        }

        int updatesPerAttack = Math.max(1, PASSIVE_ATTACK_INTERVAL_TICKS / PASSIVE_UPDATE_INTERVAL_TICKS);
        return (mob.age / PASSIVE_UPDATE_INTERVAL_TICKS) % updatesPerAttack == 0;
    }

    private static boolean shouldRefreshPassivePathing(MobEntity mob) {
        if (PASSIVE_PATH_REFRESH_INTERVAL_TICKS <= PASSIVE_UPDATE_INTERVAL_TICKS) {
            return true;
        }

        int updatesPerPathRefresh = Math.max(1, PASSIVE_PATH_REFRESH_INTERVAL_TICKS / PASSIVE_UPDATE_INTERVAL_TICKS);
        return (mob.age / PASSIVE_UPDATE_INTERVAL_TICKS) % updatesPerPathRefresh == 0;
    }

    private static double getPassiveChaseSpeedMultiplier(MobEntity mob) {
        if (mob instanceof VillagerEntity) {
            return VILLAGER_CHASE_SPEED_MULTIPLIER;
        }
        return PASSIVE_CHASE_SPEED_MULTIPLIER;
    }

    private static boolean shouldPreserveVillagerFear(ServerWorld world, VillagerEntity villager) {
        return findClosestOriginalHostileForFear(world, villager) != null;
    }

    private static MobEntity findClosestOriginalHostileForFear(ServerWorld world, VillagerEntity villager) {
        Box fearScan = villager.getBoundingBox().expand(VILLAGER_FEAR_SCAN_RANGE);
        MobEntity closest = null;
        double closestDistance = VILLAGER_FEAR_SCAN_RANGE * VILLAGER_FEAR_SCAN_RANGE;

        for (MobEntity mob : world.getEntitiesByClass(
            MobEntity.class,
            fearScan,
            candidate -> candidate != villager
                && !candidate.isAiDisabled()
                && candidate.isAlive()
                && isOriginalHostileMob(candidate)
        )) {
            double distance = villager.squaredDistanceTo(mob);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = mob;
            }
        }

        return closest;
    }

    public static LivingEntity findClosestVillageDefenderTarget(MobEntity mob) {
        Box fearScan = mob.getBoundingBox().expand(VILLAGER_FEAR_SCAN_RANGE);
        LivingEntity closest = null;
        double closestDistance = VILLAGER_FEAR_SCAN_RANGE * VILLAGER_FEAR_SCAN_RANGE;
        for (LivingEntity entity : mob.getEntityWorld().getEntitiesByClass(
            LivingEntity.class,
            fearScan,
            candidate -> candidate != mob && candidate.isAlive() && isVillageDefender(candidate)
        )) {
            double distance = mob.squaredDistanceTo(entity);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = entity;
            }
        }
        return closest;
    }

    private static boolean isSurvivalPlayer(PlayerEntity player) {
        return !player.isCreative() && !player.isSpectator();
    }

    private static List<PlayerEntity> collectSurvivalPlayers(ServerWorld world) {
        List<PlayerEntity> players = new ArrayList<>();
        for (PlayerEntity player : world.getPlayers()) {
            if (isSurvivalPlayer(player)) {
                players.add(player);
            }
        }
        return players;
    }

    private static PlayerEntity findClosestSurvivalPlayerInRange(MobEntity mob, List<PlayerEntity> players) {
        PlayerEntity closest = null;
        double closestDistance = PASSIVE_AGGRO_RANGE_SQUARED;

        for (PlayerEntity player : players) {
            double distance = mob.squaredDistanceTo(player);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = player;
            }
        }

        return closest;
    }

    private static void runIllagerAllyRaidLogic(ServerWorld world) {
        Set<MobEntity> nearbyRaiders = new HashSet<>();
        Set<LivingEntity> nearbyDefenders = new HashSet<>();

        for (PlayerEntity player : world.getPlayers()) {
            if (!isIllagerAlly(player)) {
                continue;
            }

            Box raidBox = player.getBoundingBox().expand(ALLY_RAID_RADIUS);
            nearbyRaiders.addAll(world.getEntitiesByClass(
                MobEntity.class,
                raidBox,
                mob -> !mob.isAiDisabled() && isInvertedHostileMob(mob)
            ));

            Box defenderScanBox = player.getBoundingBox().expand(ALLY_DEFENDER_SCAN_RADIUS);
            nearbyDefenders.addAll(world.getEntitiesByClass(
                LivingEntity.class,
                defenderScanBox,
                HostilityInvertedMod::isVillageDefender
            ));
        }

        if (nearbyRaiders.isEmpty() || nearbyDefenders.isEmpty()) {
            return;
        }

        for (MobEntity raider : nearbyRaiders) {
            LivingEntity raidTarget = findClosestVillageDefender(raider, nearbyDefenders);
            if (raidTarget != null && raider.getTarget() != raidTarget) {
                raider.setTarget(raidTarget);
            }
        }
    }

    private static LivingEntity findClosestVillageDefender(MobEntity raider, Set<LivingEntity> defenders) {
        LivingEntity closest = null;
        double closestDistance = ALLY_RAID_RADIUS_SQUARED;

        for (LivingEntity defender : defenders) {
            double distance = raider.squaredDistanceTo(defender);
            if (distance <= closestDistance) {
                closestDistance = distance;
                closest = defender;
            }
        }

        return closest;
    }

    private static boolean isVillageDefender(LivingEntity entity) {
        return entity instanceof VillagerEntity || entity instanceof IronGolemEntity;
    }

    private static void applyLightInversion(ServerWorld world) {
        for (PlayerEntity player : world.getPlayers()) {
            if (!isSurvivalPlayer(player)) {
                clearTrackedPlayerState(player.getUuid());
                player.removeCommandTag(LIGHT_INVERSION_BLINDNESS_TAG);
                removeModManagedEffect(player, StatusEffects.BLINDNESS);
                removeModManagedEffect(player, StatusEffects.DARKNESS);
                removeModManagedEffect(player, StatusEffects.NIGHT_VISION);
                continue;
            }

            invertPlayerLightExperience(world, player);
        }
    }

    private static void invertPlayerLightExperience(ServerWorld world, PlayerEntity player) {
        UUID playerId = player.getUuid();
        BlockPos eyePos = BlockPos.ofFloored(player.getEyePos());
        LocalLightSample localLightSample = sampleLocalCombinedLight(world, eyePos);
        double targetStrength = calculateSunlightBrightness(world, player);
        double currentStrength = LIGHT_INVERSION_STRENGTHS.getOrDefault(playerId, targetStrength);
        double nextStrength = moveTowards(currentStrength, targetStrength, LIGHT_INVERSION_STRENGTH_STEP);
        LIGHT_INVERSION_STRENGTHS.put(playerId, nextStrength);
        StatusEffectInstance nightVisionEffect = player.getStatusEffect(StatusEffects.NIGHT_VISION);
        StatusEffectInstance blindnessEffect = player.getStatusEffect(StatusEffects.BLINDNESS);
        boolean hasManagedNightVisionEffect = isModManagedEffect(nightVisionEffect);
        boolean hasManagedBlindnessEffect = isModManagedEffect(blindnessEffect);
        boolean blindnessTagActive = player.getCommandTags().contains(LIGHT_INVERSION_BLINDNESS_TAG);
        LightInversionMode currentMode = LIGHT_INVERSION_ACTIVE_MODES.getOrDefault(
            playerId,
            inferLightInversionMode(blindnessTagActive || hasManagedBlindnessEffect, hasManagedNightVisionEffect)
        );
        boolean blindnessModeActive = currentMode == LightInversionMode.BLINDNESS || blindnessTagActive || hasManagedBlindnessEffect;
        double blindnessThreshold = blindnessModeActive
            ? LIGHT_INVERSION_MILD_BLINDNESS_EXIT_STRENGTH
            : LIGHT_INVERSION_MILD_BLINDNESS_MIN_STRENGTH;
        boolean forceBlindness = isRealBrightness(targetStrength, blindnessModeActive);
        boolean forceBlindnessFromSunlightExposure = isSunlightBurnExposure(world, player, eyePos, localLightSample);
        boolean nightVisionModeActive = currentMode == LightInversionMode.NIGHT_VISION || hasManagedNightVisionEffect;
        long dayTime = Math.floorMod(world.getTimeOfDay(), 24000L);
        boolean nightTimeVision = isNightTimeForNightVision(dayTime, nightVisionModeActive);
        boolean regionalDaylightBright = false;
        if (!nightTimeVision && nextStrength < blindnessThreshold && !forceBlindness) {
            regionalDaylightBright = isRegionalDaylightBright(
                dayTime,
                sampleRegionalSkyLight(world, eyePos),
                blindnessModeActive
            );
        }
        boolean localSkyBrightForBlindness = !nightVisionModeActive
            && isLocalSkyBrightForBlindness(localLightSample, blindnessModeActive);

        boolean blindnessDecision = forceBlindnessFromSunlightExposure
            || (!nightTimeVision
                && (nextStrength >= blindnessThreshold || forceBlindness || regionalDaylightBright || localSkyBrightForBlindness));
        int brightnessCandidateSteps = LIGHT_INVERSION_BRIGHTNESS_CANDIDATE_STEPS.getOrDefault(playerId, 0);
        brightnessCandidateSteps = blindnessDecision ? brightnessCandidateSteps + 1 : 0;
        LIGHT_INVERSION_BRIGHTNESS_CANDIDATE_STEPS.put(playerId, brightnessCandidateSteps);
        boolean suppressBlindnessSwitch = nightVisionModeActive
            && blindnessDecision
            && !forceBlindnessFromSunlightExposure
            && brightnessCandidateSteps < LIGHT_INVERSION_BRIGHTNESS_CONFIRM_FROM_NIGHT_VISION_STEPS;
        boolean realDarkness = isRealDarkness(world, eyePos, localLightSample, nightVisionModeActive, dayTime);
        int darknessCandidateSteps = LIGHT_INVERSION_DARKNESS_CANDIDATE_STEPS.getOrDefault(playerId, 0);
        darknessCandidateSteps = realDarkness ? darknessCandidateSteps + 1 : 0;
        LIGHT_INVERSION_DARKNESS_CANDIDATE_STEPS.put(playerId, darknessCandidateSteps);
        int requiredDarknessSteps = nightVisionModeActive
            ? LIGHT_INVERSION_DARKNESS_CONFIRM_EXIT_STEPS
            : LIGHT_INVERSION_DARKNESS_CONFIRM_ENTER_STEPS;
        boolean nightVisionConfirmed = realDarkness && darknessCandidateSteps >= requiredDarknessSteps;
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
            LIGHT_INVERSION_DARKNESS_CANDIDATE_STEPS.put(playerId, 0);
        }

        long currentTick = world.getTime();
        long holdUntilTick = LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS.getOrDefault(playerId, 0L);
        boolean holdActive = currentMode != LightInversionMode.NONE && currentTick < holdUntilTick;
        boolean bypassHoldForSunlight = forceBlindnessFromSunlightExposure && desiredMode == LightInversionMode.BLINDNESS;
        if (holdActive && desiredMode != currentMode && !bypassHoldForSunlight) {
            desiredMode = currentMode;
        }

        if (desiredMode != currentMode) {
            currentMode = desiredMode;
            if (currentMode == LightInversionMode.NONE) {
                LIGHT_INVERSION_ACTIVE_MODES.remove(playerId);
                LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS.remove(playerId);
            } else {
                LIGHT_INVERSION_ACTIVE_MODES.put(playerId, currentMode);
                LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS.put(playerId, currentTick + LIGHT_INVERSION_MODE_HOLD_TICKS);
            }
        } else if (currentMode == LightInversionMode.NONE) {
            LIGHT_INVERSION_ACTIVE_MODES.remove(playerId);
            LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS.remove(playerId);
        }

        if (currentMode == LightInversionMode.NIGHT_VISION) {
            player.removeCommandTag(LIGHT_INVERSION_BLINDNESS_TAG);
            applyOrRefreshEffect(
                player,
                StatusEffects.NIGHT_VISION,
                0,
                LIGHT_INVERSION_NIGHT_VISION_DURATION_TICKS,
                LIGHT_INVERSION_NIGHT_VISION_REFRESH_THRESHOLD_TICKS
            );
            removeModManagedEffect(player, StatusEffects.BLINDNESS);
            removeModManagedEffect(player, StatusEffects.DARKNESS);
            emitPeriodicLightDebug(world, player);
            return;
        }

        if (currentMode == LightInversionMode.BLINDNESS) {
            player.addCommandTag(LIGHT_INVERSION_BLINDNESS_TAG);
            StatusEffectInstance managedBlindnessEffect = hasManagedBlindnessEffect ? blindnessEffect : null;
            int blindnessAmplifier = nextStrength >= LIGHT_INVERSION_STRONG_BLINDNESS_MIN_STRENGTH
                || targetStrength >= LIGHT_INVERSION_STRONG_BLINDNESS_MIN_STRENGTH
                ? 1
                : 0;
            if (!blindnessDecision && managedBlindnessEffect != null) {
                blindnessAmplifier = managedBlindnessEffect.getAmplifier();
            }
            applyOrRefreshEffect(
                player,
                StatusEffects.BLINDNESS,
                blindnessAmplifier,
                LIGHT_INVERSION_BLINDNESS_DURATION_TICKS,
                LIGHT_INVERSION_BLINDNESS_REFRESH_THRESHOLD_TICKS
            );
            removeModManagedEffect(player, StatusEffects.DARKNESS);
            removeModManagedEffect(player, StatusEffects.NIGHT_VISION);
            emitPeriodicLightDebug(world, player);
            return;
        }

        player.removeCommandTag(LIGHT_INVERSION_BLINDNESS_TAG);
        removeModManagedEffect(player, StatusEffects.NIGHT_VISION);
        removeModManagedEffect(player, StatusEffects.BLINDNESS);
        removeModManagedEffect(player, StatusEffects.DARKNESS);
        emitPeriodicLightDebug(world, player);
    }

    private static boolean isRealDarkness(ServerWorld world, BlockPos eyePos, LocalLightSample localLightSample, boolean nightVisionModeActive, long dayTime) {
        if (isNightTimeForNightVision(dayTime, nightVisionModeActive)) {
            return true;
        }

        if (isLocalPitchBlackOverride(localLightSample)) {
            return true;
        }

        double daytimeOcclusion = sampleDaytimeOcclusion(world, eyePos);
        double minOcclusion = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_OCCLUSION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_OCCLUSION;
        if (daytimeOcclusion < minOcclusion) {
            return false;
        }

        SurfaceDepthSample surfaceDepthSample = sampleSurfaceDepth(world, eyePos);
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

        RegionalSkySample regionalSkySample = sampleRegionalSkyLight(world, eyePos);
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

    private static void emitPeriodicLightDebug(ServerWorld world, PlayerEntity player) {
        if (!player.getCommandTags().contains(LIGHT_INVERSION_DEBUG_TAG)) {
            LIGHT_INVERSION_DEBUG_LAST_TICKS.remove(player.getUuid());
            return;
        }

        long tick = world.getTime();
        Long lastTick = LIGHT_INVERSION_DEBUG_LAST_TICKS.get(player.getUuid());
        if (lastTick != null && tick - lastTick < LIGHT_INVERSION_DEBUG_INTERVAL_TICKS) {
            return;
        }
        LIGHT_INVERSION_DEBUG_LAST_TICKS.put(player.getUuid(), tick);

        LightDebugSnapshot snapshot = createLightDebugSnapshot(world, player);
        player.sendMessage(Text.literal(snapshot.summaryLine()), true);
    }

    private static LightDebugSnapshot createLightDebugSnapshot(ServerWorld world, PlayerEntity player) {
        BlockPos eyePos = BlockPos.ofFloored(player.getEyePos());
        LocalLightSample localLightSample = sampleLocalCombinedLight(world, eyePos);
        StatusEffectInstance nightVisionEffect = player.getStatusEffect(StatusEffects.NIGHT_VISION);
        StatusEffectInstance blindnessEffect = player.getStatusEffect(StatusEffects.BLINDNESS);
        boolean hasNightVisionEffect = isModManagedEffect(nightVisionEffect);
        int nightVisionDuration = hasNightVisionEffect ? nightVisionEffect.getDuration() : 0;
        boolean hasBlindnessEffect = isModManagedEffect(blindnessEffect);
        int blindnessDuration = hasBlindnessEffect ? blindnessEffect.getDuration() : 0;
        boolean blindnessTagActive = player.getCommandTags().contains(LIGHT_INVERSION_BLINDNESS_TAG);
        LightInversionMode activeMode = LIGHT_INVERSION_ACTIVE_MODES.getOrDefault(
            player.getUuid(),
            inferLightInversionMode(blindnessTagActive || hasBlindnessEffect, hasNightVisionEffect)
        );
        boolean blindnessModeActive = activeMode == LightInversionMode.BLINDNESS || blindnessTagActive || hasBlindnessEffect;
        boolean nightVisionModeActive = activeMode == LightInversionMode.NIGHT_VISION || hasNightVisionEffect;
        long dayTime = Math.floorMod(world.getTimeOfDay(), 24000L);
        boolean nightTimeVision = isNightTimeForNightVision(dayTime, nightVisionModeActive);
        int darknessCandidateSteps = LIGHT_INVERSION_DARKNESS_CANDIDATE_STEPS.getOrDefault(player.getUuid(), 0);
        int requiredDarknessSteps = nightVisionModeActive
            ? LIGHT_INVERSION_DARKNESS_CONFIRM_EXIT_STEPS
            : LIGHT_INVERSION_DARKNESS_CONFIRM_ENTER_STEPS;
        int brightnessCandidateSteps = LIGHT_INVERSION_BRIGHTNESS_CANDIDATE_STEPS.getOrDefault(player.getUuid(), 0);
        int requiredBrightnessSteps = LIGHT_INVERSION_BRIGHTNESS_CONFIRM_FROM_NIGHT_VISION_STEPS;
        double targetStrength = calculateSunlightBrightness(world, player);
        double currentStrength = LIGHT_INVERSION_STRENGTHS.getOrDefault(player.getUuid(), targetStrength);
        double nextStrength = moveTowards(currentStrength, targetStrength, LIGHT_INVERSION_STRENGTH_STEP);
        double blindnessThreshold = blindnessModeActive
            ? LIGHT_INVERSION_MILD_BLINDNESS_EXIT_STRENGTH
            : LIGHT_INVERSION_MILD_BLINDNESS_MIN_STRENGTH;
        boolean forceBlindness = isRealBrightness(targetStrength, blindnessModeActive);
        boolean forceBlindnessFromSunlightExposure = isSunlightBurnExposure(world, player, eyePos, localLightSample);

        double daytimeOcclusion = sampleDaytimeOcclusion(world, eyePos);
        double minOcclusion = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_OCCLUSION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_OCCLUSION;
        boolean occlusionPass = daytimeOcclusion >= minOcclusion;

        SurfaceDepthSample surfaceDepthSample = sampleSurfaceDepth(world, eyePos);
        double minSurfaceAverageDepth = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_AVERAGE_DEPTH
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_AVERAGE_DEPTH;
        double minSurfaceDeepFraction = nightVisionModeActive
            ? LIGHT_INVERSION_DAYTIME_DARKNESS_EXIT_MIN_SURFACE_DEEP_FRACTION
            : LIGHT_INVERSION_DAYTIME_DARKNESS_ENTER_MIN_SURFACE_DEEP_FRACTION;
        boolean surfaceAveragePass = surfaceDepthSample.averageDepth() >= minSurfaceAverageDepth;

        RegionalSkySample regionalSkySample = sampleRegionalSkyLight(world, eyePos);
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
            && brightnessCandidateSteps < requiredBrightnessSteps;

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
        boolean nightVisionConfirmed = realDarkness && darknessCandidateSteps >= requiredDarknessSteps;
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
            : Math.max(0L, LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS.getOrDefault(player.getUuid(), 0L) - world.getTime());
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
            darknessCandidateSteps,
            requiredDarknessSteps,
            brightnessCandidateSteps,
            requiredBrightnessSteps,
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

    private static double sampleDaytimeOcclusion(ServerWorld world, BlockPos eyePos) {
        BlockPos.Mutable scanPos = eyePos.mutableCopy();
        double occlusionSum = 0.0;
        int columnCount = 0;

        for (int x = -LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; x <= LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; x++) {
            for (int z = -LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; z <= LIGHT_INVERSION_DAYTIME_DARKNESS_OCCLUSION_RADIUS; z++) {
                occlusionSum += sampleDaytimeColumnOcclusion(world, eyePos.getX() + x, eyePos.getY(), eyePos.getZ() + z, scanPos);
                columnCount++;
            }
        }

        if (columnCount == 0) {
            return 0.0;
        }

        return occlusionSum / columnCount;
    }

    private static double sampleDaytimeColumnOcclusion(ServerWorld world, int x, int y, int z, BlockPos.Mutable scanPos) {
        double occlusion = 0.0;

        for (int depth = 0; depth <= LIGHT_INVERSION_DAYTIME_DARKNESS_SKY_SCAN_DEPTH; depth++) {
            scanPos.set(x, y + depth, z);
            if (world.getLightLevel(LightType.SKY, scanPos) >= LIGHT_INVERSION_DAYTIME_BRIGHT_SKY_LIGHT_LEVEL
                && world.isSkyVisible(scanPos)) {
                break;
            }

            occlusion += getDaytimeBlockOcclusion(world, scanPos);
        }

        return occlusion;
    }

    private static SurfaceDepthSample sampleSurfaceDepth(ServerWorld world, BlockPos centerPos) {
        double depthSum = 0.0;
        int sampleCount = 0;
        int deepCount = 0;

        for (int x = -LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; x <= LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; x += LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_STEP) {
            for (int z = -LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; z <= LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_RADIUS; z += LIGHT_INVERSION_DAYTIME_SURFACE_SAMPLE_STEP) {
                int surfaceY = world.getTopY(
                    Heightmap.Type.MOTION_BLOCKING_NO_LEAVES,
                    centerPos.getX() + x,
                    centerPos.getZ() + z
                ) - 1;
                int depth = Math.max(0, surfaceY - centerPos.getY());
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

    private static RegionalSkySample sampleRegionalSkyLight(ServerWorld world, BlockPos centerPos) {
        BlockPos.Mutable scanPos = centerPos.mutableCopy();
        double skyLightSum = 0.0;
        int sampleCount = 0;
        int brightCount = 0;

        for (int x = -LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; x <= LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; x++) {
            for (int z = -LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; z <= LIGHT_INVERSION_DAYTIME_REGIONAL_SKY_SAMPLE_RADIUS; z++) {
                scanPos.set(centerPos.getX() + x, centerPos.getY(), centerPos.getZ() + z);
                int skyLight = world.getLightLevel(LightType.SKY, scanPos);
                skyLightSum += skyLight;
                if (skyLight >= LIGHT_INVERSION_DAYTIME_REGIONAL_BRIGHT_SKY_LIGHT_LEVEL) {
                    brightCount++;
                }
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            int skyLight = world.getLightLevel(LightType.SKY, centerPos);
            double brightFraction = skyLight >= LIGHT_INVERSION_DAYTIME_REGIONAL_BRIGHT_SKY_LIGHT_LEVEL ? 1.0 : 0.0;
            return new RegionalSkySample(skyLight, brightFraction);
        }

        return new RegionalSkySample(skyLightSum / sampleCount, brightCount / (double) sampleCount);
    }

    private static double getDaytimeBlockOcclusion(ServerWorld world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.isAir()) {
            return 0.0;
        }

        double opacity = MathHelper.clamp(state.getOpacity() / 15.0, 0.0, 1.0);
        if (opacity <= 0.0) {
            return 0.0;
        }

        if (state.isIn(BlockTags.LEAVES)) {
            return opacity * LIGHT_INVERSION_LEAF_OCCLUSION_WEIGHT;
        }

        return opacity;
    }

    private static boolean isNightTimeForNightVision(long dayTime, boolean nightVisionModeActive) {
        if (nightVisionModeActive) {
            return dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_START
                || dayTime <= LIGHT_INVERSION_NIGHT_VISION_TIME_EXIT_END;
        }

        return dayTime >= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_START
            && dayTime <= LIGHT_INVERSION_NIGHT_VISION_TIME_ENTER_END;
    }

    private static boolean isRealBrightness(double sunlightBrightness, boolean blindnessModeActive) {
        double threshold = blindnessModeActive
            ? LIGHT_INVERSION_BLINDNESS_FORCE_EXIT_SUNLIGHT
            : LIGHT_INVERSION_BLINDNESS_FORCE_ENTER_SUNLIGHT;
        return sunlightBrightness >= threshold;
    }

    private static boolean isRegionalDaylightBright(long dayTime, RegionalSkySample regionalSkySample, boolean blindnessModeActive) {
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

    private static boolean isLocalSkyBrightForBlindness(LocalLightSample localLightSample, boolean blindnessModeActive) {
        double minAverageSky = blindnessModeActive
            ? LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_EXIT_MIN_AVERAGE_SKY_LIGHT
            : LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_ENTER_MIN_AVERAGE_SKY_LIGHT;
        int minMaxSky = blindnessModeActive
            ? LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_EXIT_MIN_MAX_SKY_LIGHT
            : LIGHT_INVERSION_LOCAL_SKY_BLINDNESS_ENTER_MIN_MAX_SKY_LIGHT;
        return localLightSample.averageSkyLight() >= minAverageSky
            && localLightSample.maxSkyLight() >= minMaxSky;
    }

    private static boolean canRelaxSurfaceDeepFractionThreshold(RegionalSkySample regionalSkySample, LocalLightSample localLightSample) {
        return regionalSkySample.averageSkyLight() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_REGIONAL_AVERAGE_SKY_LIGHT
            && regionalSkySample.brightFraction() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_REGIONAL_BRIGHT_FRACTION
            && localLightSample.averageSkyLight() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_LOCAL_AVERAGE_SKY_LIGHT
            && localLightSample.maxSkyLight() <= LIGHT_INVERSION_DAYTIME_DARKNESS_RELAX_MAX_LOCAL_MAX_SKY_LIGHT;
    }

    private static boolean isHardDarknessOverride(double daytimeOcclusion, RegionalSkySample regionalSkySample, LocalLightSample localLightSample) {
        return daytimeOcclusion >= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MIN_OCCLUSION
            && regionalSkySample.averageSkyLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_REGIONAL_AVERAGE_SKY_LIGHT
            && regionalSkySample.brightFraction() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_REGIONAL_BRIGHT_FRACTION
            && localLightSample.averageSkyLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT
            && localLightSample.maxSkyLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT
            && localLightSample.averageCombinedLight() <= LIGHT_INVERSION_HARD_DARKNESS_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT;
    }

    private static boolean isRegionalLeakOverride(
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

    private static boolean isLocalPitchBlackOverride(LocalLightSample localLightSample) {
        return localLightSample.averageCombinedLight() <= LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_AVERAGE_COMBINED_LIGHT
            && localLightSample.averageSkyLight() <= LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_AVERAGE_SKY_LIGHT
            && localLightSample.maxSkyLight() <= LIGHT_INVERSION_LOCAL_PITCH_BLACK_OVERRIDE_MAX_LOCAL_MAX_SKY_LIGHT;
    }

    private static LightInversionMode inferLightInversionMode(boolean blindnessModeActive, boolean nightVisionModeActive) {
        if (nightVisionModeActive) {
            return LightInversionMode.NIGHT_VISION;
        }
        if (blindnessModeActive) {
            return LightInversionMode.BLINDNESS;
        }
        return LightInversionMode.NONE;
    }

    private static LocalLightSample sampleLocalCombinedLight(ServerWorld world, BlockPos centerPos) {
        BlockPos.Mutable samplePos = centerPos.mutableCopy();
        int maxCombinedLight = 0;
        int maxSkyLight = 0;
        double combinedLightSum = 0.0;
        double skyLightSum = 0.0;
        int sampleCount = 0;

        for (int x = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x++) {
            for (int z = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z++) {
                samplePos.set(centerPos.getX() + x, centerPos.getY(), centerPos.getZ() + z);
                int combinedLight = world.getLightLevel(samplePos);
                int skyLight = world.getLightLevel(LightType.SKY, samplePos);
                maxCombinedLight = Math.max(maxCombinedLight, combinedLight);
                maxSkyLight = Math.max(maxSkyLight, skyLight);
                combinedLightSum += combinedLight;
                skyLightSum += skyLight;
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            int combinedLight = world.getLightLevel(centerPos);
            int skyLight = world.getLightLevel(LightType.SKY, centerPos);
            return new LocalLightSample(combinedLight, combinedLight, skyLight, skyLight);
        }

        return new LocalLightSample(
            maxCombinedLight,
            combinedLightSum / sampleCount,
            maxSkyLight,
            skyLightSum / sampleCount
        );
    }

    private static double calculateSunlightBrightness(ServerWorld world, PlayerEntity player) {
        BlockPos eyePos = BlockPos.ofFloored(player.getEyePos());
        BlockPos.Mutable samplePos = eyePos.mutableCopy();
        double sampleSum = 0.0;
        double sampleMax = 0.0;
        int sampleCount = 0;

        for (int x = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; x++) {
            for (int z = -LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z <= LIGHT_INVERSION_SAMPLE_RADIUS_BLOCKS; z++) {
                samplePos.set(eyePos.getX() + x, eyePos.getY(), eyePos.getZ() + z);
                double sample = sampleSunlightBrightness(world, samplePos);
                sampleSum += sample;
                sampleMax = Math.max(sampleMax, sample);
                sampleCount++;
            }
        }

        if (sampleCount == 0) {
            return sampleSunlightBrightness(world, eyePos);
        }

        double sampleAverage = sampleSum / sampleCount;
        return MathHelper.clamp(
            sampleAverage * LIGHT_INVERSION_SAMPLE_AVERAGE_WEIGHT
                + sampleMax * LIGHT_INVERSION_SAMPLE_MAX_WEIGHT,
            0.0,
            1.0
        );
    }

    private static double sampleSunlightBrightness(ServerWorld world, BlockPos pos) {
        double skyLight = world.getLightLevel(LightType.SKY, pos) / 15.0;

        if (!world.isSkyVisible(pos)) {
            skyLight *= SKY_NO_VIEW_MULTIPLIER;
        }

        long dayTime = world.getTimeOfDay() % 24000L;
        double sunAngle = ((dayTime - 6000L) % 24000L) / 24000.0 * Math.PI * 2.0;
        double daylightFactor = (Math.cos(sunAngle) + 1.0) * 0.5;
        double skyTimeFactor = MIN_SKY_BRIGHTNESS_FACTOR + daylightFactor * (1.0 - MIN_SKY_BRIGHTNESS_FACTOR);
        skyLight *= skyTimeFactor;

        double weatherFactor = 1.0
            - (world.getRainGradient(1.0f) * RAIN_DARKENING_FACTOR)
            - (world.getThunderGradient(1.0f) * THUNDER_DARKENING_FACTOR);
        skyLight *= MathHelper.clamp(weatherFactor, MIN_WEATHER_FACTOR, 1.0);

        return MathHelper.clamp(skyLight * SKY_CONTRIBUTION_WEIGHT, 0.0, 1.0);
    }

    private static double moveTowards(double current, double target, double baseStep) {
        double delta = Math.abs(target - current);
        if (delta <= baseStep) {
            return target;
        }

        double adaptiveStep = Math.max(baseStep, delta * 0.40);
        return current + Math.copySign(Math.min(adaptiveStep, delta), target - current);
    }

    private static boolean isModManagedEffect(StatusEffectInstance effect) {
        return effect != null
            && effect.isAmbient()
            && !effect.shouldShowParticles()
            && !effect.shouldShowIcon();
    }

    private static void removeModManagedEffect(
        PlayerEntity player,
        RegistryEntry<net.minecraft.entity.effect.StatusEffect> effect
    ) {
        StatusEffectInstance existing = player.getStatusEffect(effect);
        if (!isModManagedEffect(existing)) {
            return;
        }
        player.removeStatusEffect(effect);
    }

    private static void applyOrRefreshEffect(PlayerEntity player, RegistryEntry<net.minecraft.entity.effect.StatusEffect> effect, int amplifier, int durationTicks, int refreshThresholdTicks) {
        StatusEffectInstance existing = player.getStatusEffect(effect);
        if (existing != null
            && existing.getAmplifier() == amplifier
            && existing.getDuration() > refreshThresholdTicks) {
            return;
        }

        player.addStatusEffect(new StatusEffectInstance(
            effect,
            durationTicks,
            amplifier,
            true,
            false,
            false
        ));
    }

    private static void clearTrackedPlayerState(UUID playerId) {
        LIGHT_INVERSION_STRENGTHS.remove(playerId);
        LIGHT_INVERSION_DEBUG_LAST_TICKS.remove(playerId);
        LIGHT_INVERSION_DARKNESS_CANDIDATE_STEPS.remove(playerId);
        LIGHT_INVERSION_BRIGHTNESS_CANDIDATE_STEPS.remove(playerId);
        LIGHT_INVERSION_ACTIVE_MODES.remove(playerId);
        LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS.remove(playerId);
        SUNLIGHT_BURN_LAST_DAMAGE_TICKS.remove(playerId);
        PENDING_INVERTED_SLEEP_WAKES.remove(playerId);
    }

    private static void clearRuntimeCaches() {
        LIGHT_INVERSION_STRENGTHS.clear();
        LIGHT_INVERSION_DEBUG_LAST_TICKS.clear();
        LIGHT_INVERSION_DARKNESS_CANDIDATE_STEPS.clear();
        LIGHT_INVERSION_BRIGHTNESS_CANDIDATE_STEPS.clear();
        LIGHT_INVERSION_ACTIVE_MODES.clear();
        LIGHT_INVERSION_MODE_HOLD_UNTIL_TICKS.clear();
        SUNLIGHT_BURN_LAST_DAMAGE_TICKS.clear();
        PENDING_INVERTED_SLEEP_WAKES.clear();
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

    private record LocalLightSample(int maxCombinedLight, double averageCombinedLight, int maxSkyLight, double averageSkyLight) {
    }

    private record RegionalSkySample(double averageSkyLight, double brightFraction) {
    }

    private record SurfaceDepthSample(double averageDepth, double deepFraction) {
    }

    private record PendingInvertedSleepWake(net.minecraft.registry.RegistryKey<World> worldKey, long wakeTick) {
    }

    private enum LightInversionMode {
        NONE,
        BLINDNESS,
        NIGHT_VISION
    }
}
