package dev.extrahardmode.feature;

import dev.extrahardmode.ExtraHardModeMod;
import dev.extrahardmode.api.EhmApi;
import dev.extrahardmode.config.ConfigManager;
import dev.extrahardmode.config.PlayerSettings;
import dev.extrahardmode.config.WorldConfig;
import dev.extrahardmode.network.ClientboundFoodCravingPayload;
import dev.extrahardmode.player.EhmAttachments;
import dev.extrahardmode.player.FoodHistory;
import dev.extrahardmode.task.WeightCheckTask;
import dev.extrahardmode.world.WorldGate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Extra exhaustion while the player is doing anything, paused only when AFK.
 * Variety bonus on a new food in the last 7 eaten, repeat-food penalty,
 * no saturation-fast regen, slow regen 1 HP / 15s.
 */
public final class Hunger implements FeatureModule {
    public static final Identifier ID = ExtraHardModeMod.id("hunger");

    /**
     * Last sampled pose. 26.2 snaps {@code xOld} to the current pos when movement
     * packets are applied, so {@code getX() - xOld} is 0 on dedicated servers.
     */
    private static final Map<UUID, Pose> LAST_POSE = new ConcurrentHashMap<>();

    private static final Map<UUID, Long> LAST_ACTIVITY_TICK = new ConcurrentHashMap<>();
    /** Game time of the last pose sample, so a second sample in the same tick does not hide movement. */
    private static final Map<UUID, Long> LAST_SAMPLED_TICK = new ConcurrentHashMap<>();
    /** Hunger and saturation from just before this meal, captured before vanilla adds the food. */
    private static final Map<UUID, MealStart> MEAL_START = new ConcurrentHashMap<>();
    /** Last craving packet, so a tick does not send the same meals again. */
    private static final Map<UUID, CravingSync> CRAVING_SYNC = new ConcurrentHashMap<>();
    /**
     * After a join, send the snapshot again for a few seconds. The first packet can
     * arrive before the client stores it, and a matching cache would never retry.
     */
    private static final Map<UUID, CravingRetry> CRAVING_RETRY = new ConcurrentHashMap<>();
    private static final int CRAVING_RETRY_EVERY = 20;
    private static final int CRAVING_RETRY_FOR = 100;

    private record CravingSync(boolean active, int wellFed, List<String> history) {}

    private record CravingRetry(long until, long nextSend) {}

    private record Pose(double x, double y, double z, float yaw, float pitch) {}

    private record MealStart(int hunger, float saturation) {}

    @Override
    public Identifier id() {
        return ID;
    }

    @Override
    public void bootstrap(FeatureBus bus) {
        bus.listen(ServerPlayConnectionEvents.DISCONNECT, ID, (handler, server) -> clear(handler.player.getUUID()));
        bus.listen(ServerLivingEntityEvents.AFTER_DEATH, ID, Hunger::onDeath);
        bus.listen(PlayerBlockBreakEvents.AFTER, ID, (level, player, pos, state, blockEntity) -> noteActivity(player));
        bus.listen(UseBlockCallback.EVENT, ID, (player, level, hand, hit) -> {
            noteActivity(player);
            return InteractionResult.PASS;
        });
        bus.listen(UseItemCallback.EVENT, ID, (player, level, hand) -> {
            noteActivity(player);
            return InteractionResult.PASS;
        });
        bus.listen(AttackEntityCallback.EVENT, ID, (player, level, hand, entity, hit) -> {
            noteActivity(player);
            return InteractionResult.PASS;
        });
    }

    @Override
    public void serverTick(ServerLevel level) {
        long tick = level.getGameTime();
        for (ServerPlayer player : level.players()) {
            sampleActivity(player, tick);
            applyExtraExhaustion(player, tick);
            WellFed.maintain(player);
            sendFoodCraving(player);
        }
    }

    static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(entity instanceof ServerPlayer player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!WorldGate.isModuleActive(level, ID)) {
            return;
        }
        WellFed.forget(player);
        sendFoodCraving(player);
    }

    /** Movement packets, swings, and other player actions. */
    public static void noteActivity(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(serverPlayer.level() instanceof ServerLevel level)) {
            return;
        }
        LAST_ACTIVITY_TICK.put(serverPlayer.getUUID(), level.getGameTime());
    }

    public static void noteMovement(Player player, double dx, double dy, double dz) {
        if (HungerRules.isMoving(dx, dy, dz)) {
            noteActivity(player);
        }
    }

    /** Record movement, look, and keys. A second call in the same tick does nothing. */
    public static void observeActivity(ServerPlayer player) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        sampleActivity(player, level.getGameTime());
    }

    /**
     * True after {@code hunger.afkTimeoutSeconds} with no movement, look, or action.
     * A timeout of 0 is never AFK. No recorded activity is AFK.
     */
    public static boolean isAfk(ServerPlayer player) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return false;
        }
        int timeoutTicks = HungerRules.activityTimeoutTicks(ConfigManager.world(level).afkTimeoutSeconds());
        return HungerRules.isAfk(level.getGameTime(), LAST_ACTIVITY_TICK.get(player.getUUID()), timeoutTicks);
    }

    private static void sampleActivity(ServerPlayer player, long tick) {
        Long sampled = LAST_SAMPLED_TICK.put(player.getUUID(), tick);
        if (sampled != null && sampled.longValue() == tick) {
            return;
        }
        Pose now = new Pose(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        Pose last = LAST_POSE.put(player.getUUID(), now);
        if (last != null
                && (HungerRules.isMoving(now.x() - last.x(), now.y() - last.y(), now.z() - last.z())
                        || HungerRules.isLooking(
                                HungerRules.wrapDegrees(now.yaw() - last.yaw()),
                                now.pitch() - last.pitch()))) {
            LAST_ACTIVITY_TICK.put(player.getUUID(), tick);
            return;
        }
        Input input = player.getLastClientInput();
        if (input != null
                && HungerRules.hasControlInput(
                        input.forward(),
                        input.backward(),
                        input.left(),
                        input.right(),
                        input.jump(),
                        input.shift(),
                        input.sprint())) {
            LAST_ACTIVITY_TICK.put(player.getUUID(), tick);
        }
    }

    private static void applyExtraExhaustion(ServerPlayer player, long tick) {
        if (!(player.level() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL
                || player.isSpectator()
                || EhmApi.playerBypasses(player)) {
            return;
        }
        int timeoutTicks = HungerRules.activityTimeoutTicks(ConfigManager.world(level).afkTimeoutSeconds());
        if (HungerRules.isAfk(tick, LAST_ACTIVITY_TICK.get(player.getUUID()), timeoutTicks)) {
            return;
        }
        float exhaustion = HungerRules.exhaustionPerTick(ConfigManager.world(level).movingExhaustionPerSecond());
        exhaustion *= HungerRules.swimSaturationMultiplier(isSwimming(player), isFastSwimming(player));
        if (exhaustion > 0.0F) {
            player.causeFoodExhaustion(exhaustion);
        }
    }

    /**
     * Extra saturation drain from weight above the limit. The players module and weight
     * setting both have to be on. Bypass and spectator stay at 1. Well Fed is applied separately.
     */
    public static float overweightSaturationMultiplier(ServerPlayer player) {
        if (player == null || !(player.level() instanceof ServerLevel level)) {
            return 1.0F;
        }
        if (!WorldGate.isModuleActive(level, Players.ID)
                || EhmApi.playerBypasses(player)
                || player.isSpectator()) {
            return 1.0F;
        }
        PlayerSettings settings = ConfigManager.world(level).player();
        if (!settings.weightEnable()) {
            return 1.0F;
        }
        double weight = WeightCheckTask.inventoryWeight(player, settings);
        return HungerRules.overweightSaturationMultiplier(weight, settings.maxPoints());
    }

    /** Off the ground in water. Standing on the bottom stays at the land rate. */
    static boolean isSwimming(ServerPlayer player) {
        if (player.isPassenger() || player.onGround()) {
            return false;
        }
        return player.isInWater()
                || player.isUnderWater()
                || player.isEyeInFluid(FluidTags.WATER);
    }

    /** The sprint-swim pose. It still counts while the player brushes the ground. */
    static boolean isFastSwimming(ServerPlayer player) {
        return !player.isPassenger() && player.isSwimming();
    }

    private static void clear(UUID id) {
        LAST_POSE.remove(id);
        LAST_ACTIVITY_TICK.remove(id);
        LAST_SAMPLED_TICK.remove(id);
        MEAL_START.remove(id);
        CRAVING_SYNC.remove(id);
        CRAVING_RETRY.remove(id);
    }

    /** Keep resending the meal snapshot for a few seconds so a rejoin cannot drop it. */
    public static void onJoin(ServerPlayer player) {
        if (player != null) {
            long time = now(player);
            CRAVING_RETRY.put(player.getUUID(), new CravingRetry(time + CRAVING_RETRY_FOR, time));
        }
        sendFoodCraving(player);
    }

    /** Client asked because it has no snapshot. Sends even when the cache matches. */
    public static void resendFoodCraving(ServerPlayer player) {
        if (player == null) {
            return;
        }
        CRAVING_SYNC.remove(player.getUUID());
        sendFoodCraving(player);
    }

    /** Call at the start of eating, before hunger and saturation change. */
    public static void rememberMeal(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        FoodData food = serverPlayer.getFoodData();
        MEAL_START.put(serverPlayer.getUUID(), new MealStart(food.getFoodLevel(), food.getSaturationLevel()));
    }

    public static boolean overridesRegen(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return false;
        }
        Level level = serverPlayer.level();
        if (!(level instanceof ServerLevel serverLevel) || !WorldGate.isModuleActive(serverLevel, ID)) {
            return false;
        }
        if (EhmApi.playerBypasses(serverPlayer) || serverPlayer.isSpectator()) {
            return false;
        }
        return ConfigManager.world(serverLevel).disableFastSaturationRegen();
    }

    /** How much hunger this player can hold before eating is refused. */
    public static int edibleUntil(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return WellFedRules.foodMax(WellFed.level(serverPlayer));
        }
        return ClientFoodCap.lookup.cap(player);
    }

    public static int slowRegenTicks(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(serverPlayer.level() instanceof ServerLevel level)) {
            return HungerRules.VANILLA_SLOW_REGEN_TICKS;
        }
        if (!overridesRegen(serverPlayer)) {
            return HungerRules.VANILLA_SLOW_REGEN_TICKS;
        }
        return WellFedRules.regenTicks(ConfigManager.world(level).slowRegenTicks(), WellFed.level(serverPlayer));
    }

    public static void onFoodEaten(Player player, ItemStack stack) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        MealStart mealStart = MEAL_START.remove(serverPlayer.getUUID());
        if (!(serverPlayer.level() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (EhmApi.playerBypasses(serverPlayer) || serverPlayer.isSpectator()) {
            return;
        }
        noteActivity(serverPlayer);
        String foodId = itemId(stack);
        if (foodId == null) {
            return;
        }
        WorldConfig config = ConfigManager.world(level);
        int historySize = Math.max(1, config.foodHistorySize());
        List<String> recent = serverPlayer.getAttachedOrElse(EhmAttachments.EHM_FOOD_HISTORY, List.of());
        boolean novel = FoodHistory.isNovelInLast(recent, foodId, historySize);
        List<String> updated = FoodHistory.record(recent, foodId, WellFedRules.HISTORY_CAP);
        serverPlayer.setAttached(EhmAttachments.EHM_FOOD_HISTORY, updated);
        int wellFed = WellFed.update(serverPlayer, updated);
        int maxFood = WellFedRules.foodMax(wellFed);
        if (novel) {
            applyVarietyBonus(serverPlayer.getFoodData(), maxFood);
            celebrateVariety(serverPlayer, level);
        }
        if (FoodHistory.lastAreAllDifferent(updated, HungerRules.DEFAULT_FOOD_HISTORY)) {
            applyUniqueWindowBonus(serverPlayer.getFoodData(), maxFood);
            celebrateUniqueWindow(serverPlayer, level);
        }
        int count = FoodHistory.countInLast(updated, foodId, WellFedRules.penaltyWindow(wellFed));
        int penalty = WellFedRules.repeatPenalty(count, wellFed);
        if (penalty > 0) {
            applyRepeatPenalty(serverPlayer.getFoodData(), penalty, maxFood, mealStart);
            warnRepeatFood(serverPlayer, level, stack, foodId, count);
        }
        WellFed.clampFood(serverPlayer, maxFood);
        Achievements.sendMana(serverPlayer);
        sendFoodCraving(serverPlayer);
    }

    static void applyUniqueWindowBonus(FoodData food, int maxFood) {
        int level = HungerRules.foodAfterUniqueWindowBonus(food.getFoodLevel(), maxFood, true);
        float saturation = HungerRules.saturationAfterUniqueWindowBonus(level, food.getSaturationLevel(), maxFood, true);
        food.setFoodLevel(level);
        food.setSaturation(saturation);
    }

    static void celebrateUniqueWindow(ServerPlayer player, ServerLevel level) {
        int xp = HungerRules.uniqueWindowExperience(true);
        if (xp > 0) {
            player.giveExperiencePoints(xp);
        }
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.food_unique_window",
                "You ate seven different foods! Extra +1 hunger and saturation, and 3 experience."));
        level.playSound(
                null,
                player.blockPosition(),
                SoundEvents.PLAYER_LEVELUP,
                SoundSource.PLAYERS,
                0.4F,
                1.6F);
    }

    static void applyRepeatPenalty(FoodData food, int penalty, int maxFood, MealStart mealStart) {
        int level;
        float saturation;
        if (mealStart == null) {
            level = HungerRules.foodAfterRepeatPenalty(food.getFoodLevel(), penalty, maxFood);
            saturation = HungerRules.saturationAfterRepeatPenalty(level, food.getSaturationLevel(), penalty);
        } else {
            level = HungerRules.foodAfterRepeatPenalty(
                    food.getFoodLevel(), penalty, maxFood, mealStart.hunger());
            saturation = HungerRules.saturationAfterRepeatPenalty(
                    level, food.getSaturationLevel(), penalty, mealStart.saturation());
        }
        food.setFoodLevel(level);
        food.setSaturation(saturation);
    }

    static void warnRepeatFood(
            ServerPlayer player, ServerLevel level, ItemStack stack, String foodId, int streak) {
        Component name = foodDisplayName(stack, foodId);
        if (streak >= HungerRules.SICK_STREAK) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.food_sick", "You are getting sick of %s!", name));
            level.playSound(
                    null, player.blockPosition(), SoundEvents.PIGLIN_ANGRY, SoundSource.PLAYERS, 0.8F, 1.0F);
            return;
        }
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.food_tired",
                "You are getting tired of %s. Try changing it up.",
                name));
        level.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1.0F);
    }

    static Component foodDisplayName(ItemStack stack, String foodId) {
        if (stack != null && !stack.isEmpty()) {
            return stack.getHoverName();
        }
        Identifier id = foodId == null ? null : Identifier.tryParse(foodId);
        if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
            return new ItemStack(BuiltInRegistries.ITEM.getValue(id)).getHoverName();
        }
        return Component.literal(foodId == null ? "food" : foodId);
    }

    static void celebrateVariety(ServerPlayer player, ServerLevel level) {
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.food_variety", "You appreciate the food variety! +1 bonus"));
        level.playSound(
                null,
                player.blockPosition(),
                SoundEvents.EXPERIENCE_ORB_PICKUP,
                SoundSource.PLAYERS,
                0.7F,
                1.4F);
        level.sendParticles(
                ParticleTypes.HEART,
                player.getX(),
                player.getY() + player.getBbHeight() * 0.7,
                player.getZ(),
                6,
                0.4,
                0.25,
                0.4,
                0.02);
        level.sendParticles(
                ParticleTypes.HAPPY_VILLAGER,
                player.getX(),
                player.getY() + player.getBbHeight() * 0.5,
                player.getZ(),
                4,
                0.3,
                0.2,
                0.3,
                0.02);
    }

    static void applyVarietyBonus(FoodData food, int maxFood) {
        int level = food.getFoodLevel();
        float saturation = food.getSaturationLevel();
        if (level >= maxFood) {
            food.setSaturation(HungerRules.saturationAfterVarietyBonus(level, saturation, maxFood, true));
        } else {
            food.setFoodLevel(HungerRules.foodAfterVarietyBonus(level, maxFood, true));
        }
    }

    /** Meal history for the food outlines. Hidden for spectators and players who bypass hunger. */
    public static void sendFoodCraving(ServerPlayer player) {
        if (player == null) {
            return;
        }
        boolean active = player.level() instanceof ServerLevel level
                && WorldGate.isModuleActive(level, ID)
                && !EhmApi.playerBypasses(player)
                && !player.isSpectator();
        List<String> history = active
                ? player.getAttachedOrElse(EhmAttachments.EHM_FOOD_HISTORY, List.of())
                : List.of();
        int wellFed = active ? WellFed.level(player) : 0;
        List<String> meals = history == null || history.isEmpty() ? List.of() : List.copyOf(history);
        CravingSync next = new CravingSync(active, wellFed, meals);
        long time = now(player);
        boolean retryDue = retryDue(player.getUUID(), time);
        if (!retryDue && next.equals(CRAVING_SYNC.get(player.getUUID()))) {
            return;
        }
        if (!ServerPlayNetworking.canSend(player, ClientboundFoodCravingPayload.TYPE)) {
            return;
        }
        CRAVING_SYNC.put(player.getUUID(), next);
        ServerPlayNetworking.send(player, ClientboundFoodCravingPayload.of(active, wellFed, meals));
        advanceRetry(player.getUUID(), time);
    }

    private static long now(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || level.getServer() == null) {
            return 0L;
        }
        ServerLevel overworld = level.getServer().overworld();
        return overworld == null ? level.getGameTime() : overworld.getGameTime();
    }

    private static boolean retryDue(UUID id, long time) {
        CravingRetry retry = CRAVING_RETRY.get(id);
        if (retry == null) {
            return false;
        }
        if (time > retry.until) {
            CRAVING_RETRY.remove(id);
            return false;
        }
        return time >= retry.nextSend;
    }

    private static void advanceRetry(UUID id, long time) {
        CravingRetry retry = CRAVING_RETRY.get(id);
        if (retry == null) {
            return;
        }
        long next = time + CRAVING_RETRY_EVERY;
        if (next > retry.until) {
            CRAVING_RETRY.remove(id);
        } else {
            CRAVING_RETRY.put(id, new CravingRetry(retry.until, next));
        }
    }

    public static String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return null;
        }
        return stack.typeHolder()
                .unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse(null);
    }
}
