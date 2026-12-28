package dev.extrahardmode.feature;

import dev.extrahardmode.ExtraHardModeMod;
import dev.extrahardmode.config.ConfigManager;
import dev.extrahardmode.module.TutorialCounts;
import dev.extrahardmode.network.ClientboundAchievementFloatPayload;
import dev.extrahardmode.network.ClientboundAchievementScorePayload;
import dev.extrahardmode.network.ClientboundCreditsPayload;
import dev.extrahardmode.network.ClientboundManaLearningPayload;
import dev.extrahardmode.network.ClientboundManaPayload;
import dev.extrahardmode.player.EhmAttachments;
import dev.extrahardmode.world.AchievementClaimData;
import dev.extrahardmode.world.AchievementVictoryData;
import dev.extrahardmode.world.WorldGate;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Per-block builder and per-hostile slayer achievements, plus mana regen.
 */
public final class Achievements implements FeatureModule {
    public static final Identifier ID = ExtraHardModeMod.id("achievements");

    @Override
    public Identifier id() {
        return ID;
    }

    @Override
    public void bootstrap(FeatureBus bus) {
        bus.listen(PlayerBlockBreakEvents.AFTER, ID, Achievements::onBreak);
        bus.listen(ServerLivingEntityEvents.AFTER_DEATH, ID, Achievements::onDeath);
    }

    @Override
    public void serverTick(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            Hunger.observeActivity(player);
            if ((level.getGameTime() + player.getId()) % AchievementRules.TICKS_PER_MINUTE == 0) {
                tickMana(player);
            }
            onSneakEdge(player);
        }
    }

    public static void sendMana(ServerPlayer player) {
        ServerPlayNetworking.send(
                player,
                new ClientboundManaPayload(
                        manaLevel(player),
                        (float) currentMana(player),
                        WellFed.level(player),
                        Enchanting.displayAbility(player)));
        ServerPlayNetworking.send(
                player, new ClientboundManaLearningPayload(manaLearningTotal(player), storedManaLevel(player)));
    }

    public static void onPlaced(BlockPlaceContext context, Block block) {
        if (!(context.getLevel() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (!(context.getPlayer() instanceof ServerPlayer player) || skipPlayer(player)) {
            return;
        }
        String key = blockKey(block);
        if (key == null) {
            return;
        }
        int count = AchievementRules.increment(countOf(player, EhmAttachments.EHM_BLOCK_PLACE_COUNTS, key));
        putCount(player, EhmAttachments.EHM_BLOCK_PLACE_COUNTS, key, count);
        player.setAttached(EhmAttachments.EHM_LAST_PLACED_BLOCK, key);
        grantNewTiers(
                player,
                count,
                key,
                EhmAttachments.EHM_BLOCK_AWARDED,
                AchievementRules.builderThresholds(key),
                true,
                block.getName());
    }

    /** Rising edge of sneak while a placeable block is held. The first seen state does not count. */
    static void onSneakEdge(ServerPlayer player) {
        if (player == null || skipPlayer(player)) {
            return;
        }
        boolean sneaking = player.isShiftKeyDown();
        Boolean was = player.getAttached(EhmAttachments.EHM_WAS_SNEAKING);
        player.setAttached(EhmAttachments.EHM_WAS_SNEAKING, sneaking);
        if (was == null) {
            return;
        }
        Block block = heldPlaceable(player);
        if (!AchievementFloatRules.showPlacementCount(was, sneaking, block != null)) {
            return;
        }
        String key = blockKey(block);
        if (key == null) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double ahead = AchievementFloatRules.SNEAK_AHEAD_BLOCKS;
        floatRemaining(
                player,
                countOf(player, EhmAttachments.EHM_BLOCK_PLACE_COUNTS, key),
                key,
                EhmAttachments.EHM_BLOCK_AWARDED,
                AchievementRules.builderThresholds(key),
                eye.x + look.x * ahead,
                eye.y + look.y * ahead,
                eye.z + look.z * ahead);
    }

    /** Main hand, or the offhand when the main hand is not a placeable block. */
    static Block heldPlaceable(Player player) {
        if (player == null) {
            return null;
        }
        Block main = blockOf(player.getMainHandItem());
        if (main != null) {
            return main;
        }
        return blockOf(player.getOffhandItem());
    }

    private static Block blockOf(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !(stack.getItem() instanceof BlockItem blockItem)) {
            return null;
        }
        Block block = blockItem.getBlock();
        return blockKey(block) == null ? null : block;
    }

    static void onBreak(
            net.minecraft.world.level.Level level,
            Player player,
            net.minecraft.core.BlockPos pos,
            net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        if (!(level instanceof ServerLevel serverLevel)
                || !WorldGate.isModuleActive(serverLevel, ID)
                || !(player instanceof ServerPlayer serverPlayer)
                || skipPlayer(serverPlayer)) {
            return;
        }
        String key = blockKey(state.getBlock());
        if (key == null) {
            return;
        }
        int count = countOf(serverPlayer, EhmAttachments.EHM_BLOCK_PLACE_COUNTS, key);
        int next = AchievementRules.maybeDecrement(
                count, serverLevel.getRandom().nextInt(100), AchievementRules.BREAK_DECREMENT_PERCENT);
        if (next != count) {
            putCount(serverPlayer, EhmAttachments.EHM_BLOCK_PLACE_COUNTS, key, next);
        }
    }

    static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(entity.level() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (!(entity instanceof Enemy) || entity instanceof Player) {
            return;
        }
        Entity attacker = source.getEntity();
        if (!(attacker instanceof ServerPlayer player) || skipPlayer(player)) {
            return;
        }
        Identifier typeId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());
        if (typeId == null) {
            return;
        }
        String key = typeId.toString();
        int count = AchievementRules.increment(countOf(player, EhmAttachments.EHM_KILL_COUNTS, key));
        putCount(player, EhmAttachments.EHM_KILL_COUNTS, key, count);
        grantNewTiers(
                player,
                count,
                key,
                EhmAttachments.EHM_KILL_AWARDED,
                AchievementRules.SLAYER_THRESHOLDS,
                false,
                entity.getType().getDescription());
        floatRemaining(
                player,
                count,
                key,
                EhmAttachments.EHM_KILL_AWARDED,
                AchievementRules.SLAYER_THRESHOLDS,
                entity.getX(),
                entity.getY() + entity.getBbHeight() + 0.15,
                entity.getZ());
    }

    static void floatRemaining(
            ServerPlayer player,
            int count,
            String key,
            AttachmentType<Map<String, Integer>> awardedType,
            int[] thresholds,
            double x,
            double y,
            double z) {
        int next = AchievementRules.nextTarget(count, thresholds, countOf(player, awardedType, key));
        int remaining = AchievementFloatRules.remaining(next, count);
        if (remaining <= 0) {
            return;
        }
        ServerPlayNetworking.send(player, new ClientboundAchievementFloatPayload(x, y, z, remaining));
    }

    static void tickMana(ServerPlayer player) {
        if (!WorldGate.isModuleActive(player.level(), ID) || skipPlayer(player) || Hunger.isAfk(player)) {
            return;
        }
        int level = manaLevel(player);
        double cap = AchievementRules.manaCap(level);
        Double stored = player.getAttachedOrElse(EhmAttachments.EHM_MANA_CURRENT, 0.0);
        double current = AchievementRules.clampMana(stored == null ? 0.0 : stored, cap);
        double rate = AchievementRules.regenPerMinute(
                level, current, ManaAbilities.batteryRegenMultiplier(player));
        double saturation = player.getFoodData().getSaturationLevel();
        double next = AchievementRules.addMana(
                current, level, AchievementRules.withSaturationRegen(rate, saturation));
        if (stored == null || next != stored) {
            player.setAttached(EhmAttachments.EHM_MANA_CURRENT, next);
            sendMana(player);
        }
    }

    static void grantNewTiers(
            ServerPlayer player,
            int count,
            String key,
            net.fabricmc.fabric.api.attachment.v1.AttachmentType<Map<String, Integer>> awardedType,
            int[] thresholds,
            boolean builder,
            Component subject) {
        int already = countOf(player, awardedType, key);
        int awarded = AchievementRules.awardedAfter(already, count, thresholds);
        if (awarded <= already) {
            return;
        }
        boolean competitive = ConfigManager.world(player.level()).competitiveAchievements();
        AchievementClaimData claims = AchievementClaimData.of(player.level());
        int grantedThrough = already;
        for (int i = already; i < awarded; i++) {
            String claimKey = AchievementRules.claimKey(builder, key, i);
            boolean first = claims.tryClaim(claimKey);
            grantedThrough = i + 1;
            announce(player, builder, subject);
            celebrate(player);
            boolean firstClaim = competitive && first;
            giveReward(player, firstClaim, i, thresholds.length);
        }
        if (grantedThrough != already) {
            putCount(player, awardedType, key, grantedThrough);
            sendVictoryHud(player);
            declareVictory(player);
        }
    }

    /** Sends the top-left counter, then crowns a player who already has enough. */
    public static void onPlayerJoin(ServerPlayer player) {
        sendVictoryHud(player);
        declareVictory(player);
    }

    static void sendVictoryHud(ServerPlayer player) {
        if (player == null) {
            return;
        }
        int goal = victoryGoal(player.level());
        int earned = earnedAchievements(player);
        ServerPlayNetworking.send(player, new ClientboundAchievementScorePayload(earned, goal));
    }

    static void declareVictory(ServerPlayer player) {
        if (player == null || skipPlayer(player)) {
            return;
        }
        ServerLevel level = player.level();
        int goal = victoryGoal(level);
        int earned = earnedAchievements(player);
        AchievementVictoryData data = AchievementVictoryData.of(level);
        if (!AchievementRules.declaresVictory(earned, goal, data.won())) {
            return;
        }
        if (!data.tryWin(player.getUUID().toString())) {
            return;
        }
        Component message = Component.translatableWithFallback(
                "tougher.chat.achievement_victory",
                "%s has won the game with %s achievements!",
                player.getName(),
                Component.literal(Integer.toString(earned)));
        level.getServer().getPlayerList().broadcastSystemMessage(message, false);
        for (int i = 0; i < AchievementRules.VICTORY_FIREWORKS; i++) {
            celebrate(player);
        }
        for (ServerPlayer online : level.getServer().getPlayerList().getPlayers()) {
            ServerPlayNetworking.send(online, ClientboundCreditsPayload.INSTANCE);
        }
    }

    static int victoryGoal(ServerLevel level) {
        if (level == null) {
            return 0;
        }
        ServerLevel overworld = level.getServer().overworld();
        boolean active = WorldGate.isModuleActive(overworld, ID) || WorldGate.isModuleActive(level, ID);
        if (!active) {
            return 0;
        }
        return Math.max(0, ConfigManager.world(overworld).achievementVictory());
    }

    static int earnedAchievements(ServerPlayer player) {
        return AchievementRules.earnedAchievements(
                player.getAttachedOrElse(EhmAttachments.EHM_BLOCK_AWARDED, Map.of()),
                player.getAttachedOrElse(EhmAttachments.EHM_KILL_AWARDED, Map.of()));
    }

    static void announce(ServerPlayer player, boolean builder, Component subject) {
        Component message = builder
                ? Component.translatableWithFallback(
                        "tougher.chat.builder",
                        "%s has achieved the %s builder achievement!",
                        player.getName(),
                        subject)
                : Component.translatableWithFallback(
                        "tougher.chat.slayer",
                        "%s has gained the %s slayer achievement!",
                        player.getName(),
                        subject);
        player.level().getServer().getPlayerList().broadcastSystemMessage(message, false);
    }

    static void celebrate(ServerPlayer player) {
        RandomSource random = player.getRandom();
        DyeColor color = DyeColor.values()[random.nextInt(DyeColor.values().length)];
        IntArrayList colors = new IntArrayList();
        colors.add(FireworkExplosion.defaultFireworkTint(color));
        FireworkExplosion burst = new FireworkExplosion(
                FireworkExplosion.Shape.STAR, colors, new IntArrayList(), true, true);
        ItemStack rocket = new ItemStack(Items.FIREWORK_ROCKET);
        rocket.set(DataComponents.FIREWORKS, new Fireworks(1, List.of(burst)));
        player.level()
                .addFreshEntity(new FireworkRocketEntity(
                        player.level(), player.getX(), player.getY() + 1.0, player.getZ(), rocket));
    }

    static void giveReward(ServerPlayer player, boolean firstClaim, int tierIndex, int tierCount) {
        player.giveExperiencePoints(AchievementRules.rewardExperience(firstClaim));
        int emeralds = AchievementRules.rewardEmeralds(tierIndex, tierCount);
        if (emeralds > 0) {
            player.getInventory()
                    .placeItemBackInInventory(new ItemStack(Items.EMERALD, emeralds), Prediction.SERVER_ONLY);
        }
        if (!AchievementRules.manaFromExperience(player.experienceLevel, player.getRandom().nextInt(100))) {
            return;
        }
        int faces = manaDieFaces(player);
        if (faces <= 0) {
            return;
        }
        int die = player.getRandom().nextInt(faces) + 1;
        if (AchievementRules.manaDieBeatsBaseLevel(storedManaLevel(player), die)) {
            grantMana(player, 1);
        }
    }

    /** Configured base plus redstone gifts. The inventory crystal shows this number. */
    static double manaLearningTotal(ServerPlayer player) {
        if (player == null) {
            return 0.0;
        }
        int base = 0;
        if (player.level() instanceof ServerLevel level) {
            base = ConfigManager.world(level).manaLearningCapacity();
        }
        Double earned = player.getAttachedOrElse(EhmAttachments.EHM_MANA_LEARNING, 0.0);
        return AchievementRules.manaLearningTotal(base, earned == null ? 0.0 : earned);
    }

    /** Configured base plus redstone gifts, rounded down. Zero faces cannot grant a mana level. */
    static int manaDieFaces(ServerPlayer player) {
        double total = manaLearningTotal(player);
        if (total < 1.0) {
            return 0;
        }
        return (int) Math.floor(total);
    }

    public static void grantMana(ServerPlayer player, int levels) {
        if (levels <= 0) {
            return;
        }
        player.setAttached(EhmAttachments.EHM_MANA_LEVEL, storedManaLevel(player) + levels);
        sendMana(player);
        announceMana(player);
    }

    /** Adds or removes current mana without changing the permanent mana level. */
    public static void shiftMana(ServerPlayer player, int delta) {
        int level = manaLevel(player);
        double cap = AchievementRules.manaCap(level);
        double next = AchievementRules.clampMana(currentMana(player) + delta, cap);
        player.setAttached(EhmAttachments.EHM_MANA_CURRENT, next);
        sendMana(player);
    }

    static void announceMana(ServerPlayer player) {
        Component message = Component.translatableWithFallback(
                "tougher.chat.mana_grow",
                "%s grows in special abilities to level %s!",
                player.getName(),
                Component.literal(String.valueOf(storedManaLevel(player))));
        player.level().getServer().getPlayerList().broadcastSystemMessage(message, false);
    }

    static boolean skipPlayer(Player player) {
        return player.isSpectator() || player.isCreative();
    }

    public static int sendClosest(ServerPlayer player, Consumer<Component> send) {
        List<AchievementRules.Progress> closest = AchievementRules.closest(
                player.getAttachedOrElse(EhmAttachments.EHM_BLOCK_PLACE_COUNTS, Map.of()),
                player.getAttachedOrElse(EhmAttachments.EHM_KILL_COUNTS, Map.of()),
                player.getAttachedOrElse(EhmAttachments.EHM_BLOCK_AWARDED, Map.of()),
                player.getAttachedOrElse(EhmAttachments.EHM_KILL_AWARDED, Map.of()),
                AchievementRules.CLOSEST_LIST_LIMIT);
        AchievementRules.Progress last = lastPlacedOf(player);
        if (closest.isEmpty() && last == null) {
            send.accept(Component.translatableWithFallback(
                    "tougher.command.achieve.empty",
                    "You have no in-progress achievements yet. Place blocks or defeat monsters to start them."));
            return 0;
        }
        send.accept(Component.translatableWithFallback(
                "tougher.command.achieve.paragraph",
                "Closest achievements: %s",
                joinProgress(closest, last)));
        return closest.size() + (last == null ? 0 : 1);
    }

    static AchievementRules.Progress lastPlacedOf(ServerPlayer player) {
        String id = player.getAttachedOrElse(EhmAttachments.EHM_LAST_PLACED_BLOCK, "");
        if (id == null || id.isEmpty()) {
            return null;
        }
        return AchievementRules.achieveLastPlaced(
                id,
                countOf(player, EhmAttachments.EHM_BLOCK_PLACE_COUNTS, id),
                countOf(player, EhmAttachments.EHM_BLOCK_AWARDED, id));
    }

    static Component joinProgress(List<AchievementRules.Progress> closest, AchievementRules.Progress lastPlaced) {
        var list = Component.empty();
        boolean first = true;
        for (AchievementRules.Progress progress : closest) {
            if (!first) {
                list.append("; ");
            }
            first = false;
            list.append(progressLine(progress, false));
        }
        if (lastPlaced != null) {
            if (!first) {
                list.append("; ");
            }
            list.append(progressLine(lastPlaced, true));
        }
        return list;
    }

    static Component progressLine(AchievementRules.Progress progress, boolean lastPlaced) {
        Component name = displayName(progress);
        Component count = Component.literal(Integer.toString(progress.count()));
        Component next = Component.literal(Integer.toString(progress.nextTarget()));
        if (lastPlaced) {
            return Component.translatableWithFallback(
                    "tougher.command.achieve.last_placed",
                    "Last placed %s: %s / %s",
                    name,
                    count,
                    next);
        }
        return Component.translatableWithFallback(
                "tougher.command.achieve.line", "%s: %s / %s", name, count, next);
    }

    public static Component displayName(AchievementRules.Progress progress) {
        String pretty = AchievementRules.prettyId(progress.id());
        Identifier id = Identifier.tryParse(progress.id());
        if (id == null) {
            return Component.literal(pretty);
        }
        if (progress.builder()) {
            if (!BuiltInRegistries.BLOCK.containsKey(id)) {
                return Component.literal(pretty);
            }
            return BuiltInRegistries.BLOCK.getValue(id).getName();
        }
        if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) {
            return Component.literal(pretty);
        }
        return BuiltInRegistries.ENTITY_TYPE.getValue(id).getDescription();
    }

    static String blockKey(Block block) {
        if (block == null || block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.VOID_AIR) {
            return null;
        }
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null ? null : id.toString();
    }

    static int countOf(
            ServerPlayer player,
            net.fabricmc.fabric.api.attachment.v1.AttachmentType<Map<String, Integer>> type,
            String key) {
        Map<String, Integer> map = player.getAttachedOrElse(type, Map.of());
        return map.getOrDefault(key, 0);
    }

    static void putCount(
            ServerPlayer player,
            net.fabricmc.fabric.api.attachment.v1.AttachmentType<Map<String, Integer>> type,
            String key,
            int value) {
        Map<String, Integer> map = TutorialCounts.mutableCopy(player.getAttachedOrElse(type, Map.of()));
        if (value <= 0) {
            map.remove(key);
        } else {
            map.put(key, value);
        }
        player.setAttached(type, map);
    }

    static int storedManaLevel(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_MANA_LEVEL, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    /** Permanent mana, Well Fed, and ready golden equipment. Gold's share leaves when that gear does. */
    public static int manaLevel(ServerPlayer player) {
        return storedManaLevel(player) + WellFedRules.manaBonus(WellFed.level(player)) + readyGoldLevels(player);
    }

    /** Ready gold armor and a held golden item. Reads the wear record; it does not start the timer. */
    static int readyGoldLevels(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return 0;
        }
        return AbilityRules.readyGoldBonus(
                player.getAttachedOrElse(EhmAttachments.EHM_GOLD_WEAR, Map.of()), level.getGameTime());
    }

    static double currentMana(ServerPlayer player) {
        Double value = player.getAttachedOrElse(EhmAttachments.EHM_MANA_CURRENT, 0.0);
        double stored = value == null ? 0.0 : value;
        return AchievementRules.clampMana(stored, AchievementRules.manaCap(manaLevel(player)));
    }
}
