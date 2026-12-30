package dev.extrahardmode.feature;

import dev.extrahardmode.ExtraHardModeMod;
import dev.extrahardmode.api.EhmApi;
import dev.extrahardmode.config.ConfigManager;
import dev.extrahardmode.config.WorldConfig;
import dev.extrahardmode.network.EhmNetworking;
import dev.extrahardmode.player.EhmAttachments;
import dev.extrahardmode.world.BeeHoneyData;
import dev.extrahardmode.world.EhmTags;
import dev.extrahardmode.world.FarmlandData;
import dev.extrahardmode.world.StemFruitData;
import dev.extrahardmode.world.WorldGate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import dev.extrahardmode.network.ClientboundGlowBerryLookPayload;
import dev.extrahardmode.network.ClientboundSoilLookPayload;
import dev.extrahardmode.world.GlowBerryMealData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.animal.squid.GlowSquid;
import net.minecraft.world.entity.animal.squid.Squid;
import net.minecraft.world.entity.player.Player;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BeehiveBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class AntiFarming implements FeatureModule {
    public static final Identifier ID = ExtraHardModeMod.id("anti_farming");
    /** Vanilla adult cooldown after a successful breed, in ticks (5 minutes). */
    public static final int VANILLA_BREED_COOLDOWN_TICKS = 6000;
    public static final int DEFAULT_BREED_COOLDOWN_MULTIPLIER = 6;
    /** Vanilla egg timer uses random(this) + this ticks (5–10 minutes). */
    public static final int VANILLA_EGG_LAY_SPAN_TICKS = 6000;
    public static final int DEFAULT_EGG_LAY_TIME_MULTIPLIER = 2;
    public static final int VANILLA_HIVE_HONEYCOMB = 3;
    public static final int DEFAULT_HIVE_HONEYCOMB = 1;
    /** How long the hoe soil-modifier number stays in the world. */
    public static final int FLOAT_TEXT_TICKS = 40;
    public static final float FLOAT_TEXT_SCALE = 0.5F;
    public static final double FLOAT_TEXT_RISE = 0.02;
    public static final int FLOAT_TEXT_GREEN = 0x00FF00;
    public static final int FLOAT_TEXT_RED = 0xFF2020;
    /** How long a freed soul keeps rising after nether wart is harvested. */
    private static final int SOUL_RISE_TICKS = 24;
    /** Blocks the spirit climbs from the top of the sand. */
    private static final double SOUL_RISE_BLOCKS = 2.75;
    private static final List<RisingSoul> RISING_SOULS = new ArrayList<>();

    @Override
    public Identifier id() {
        return ID;
    }

    @Override
    public void bootstrap(FeatureBus bus) {
        bus.listen(UseBlockCallback.EVENT, ID, AntiFarming::onUseBlock);
        bus.listen(UseItemCallback.EVENT, ID, AntiFarming::onUseItem);
        bus.listen(PlayerBlockBreakEvents.BEFORE, ID, AntiFarming::onSoulSandBreak);
        bus.listen(PlayerBlockBreakEvents.AFTER, ID, AntiFarming::onCropBroken);
        bus.listen(ServerLivingEntityEvents.ALLOW_DEATH, ID, AntiFarming::onAllowDeath);
        bus.listen(LootTableEvents.MODIFY_DROPS, ID, AntiFarming::onModifyDrops);
        bus.listen(ServerEntityEvents.ALLOW_LOAD, ID, AntiFarming::onAllowLoad);
    }

    @Override
    public void onWorldUnload(ServerLevel level) {
        Identifier dimension = level.dimension().identifier();
        RISING_SOULS.removeIf(soul -> dimension.equals(soul.dimension()));
    }

    @Override
    public void serverTick(ServerLevel level) {
        tickRisingSouls(level);
        for (ServerPlayer player : level.players()) {
            tickSoilLook(player);
            tickGlowBerryLook(player);
            ClockFrames.tick(player);
        }
    }

    static InteractionResult onUseBlock(Player player, net.minecraft.world.level.Level level, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !WorldGate.isModuleActive(server, ID)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            Long tick = serverPlayer.getAttachedOrElse(EhmAttachments.EHM_ABILITY_HANDLED_TICK, -1L);
            boolean already = tick != null && tick == server.getGameTime();
            tryTellSeason(serverPlayer, server, hand);
            if (!already) {
                tryTellHive(serverPlayer, server, hand, hit.getBlockPos());
            }
            if (EhmApi.playerBypasses(serverPlayer)) {
                return InteractionResult.PASS;
            }
        }
        WorldConfig cfg = ConfigManager.world(server);
        ItemStack stack = player.getItemInHand(hand);
        Item item = stack.getItem();
        BlockPos clicked = hit.getBlockPos();
        Block clickedBlock = server.getBlockState(clicked).getBlock();
        if (cfg.noBonemealOnMushrooms()
                && item == Items.BONE_MEAL
                && (clickedBlock == Blocks.RED_MUSHROOM || clickedBlock == Blocks.BROWN_MUSHROOM)) {
            return InteractionResult.FAIL;
        }
        if (cfg.noFarmNetherWart() && item == Items.NETHER_WART && isNetherWartPlaceAttempt(server, hit)) {
            return InteractionResult.FAIL;
        }
        return InteractionResult.PASS;
    }

    static InteractionResult onUseItem(Player player, net.minecraft.world.level.Level level, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND
                || !(player instanceof ServerPlayer serverPlayer)
                || !(level instanceof ServerLevel server)
                || !WorldGate.isModuleActive(server, ID)) {
            return InteractionResult.PASS;
        }
        tryTellSeason(serverPlayer, server, hand);
        return InteractionResult.PASS;
    }

    static boolean tryTellSeason(ServerPlayer player, ServerLevel level, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().is(Items.CLOCK)) {
            return false;
        }
        Long tick = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_HANDLED_TICK, -1L);
        if (tick != null && tick == level.getGameTime()) {
            return true;
        }
        player.setAttached(EhmAttachments.EHM_ABILITY_HANDLED_TICK, level.getGameTime());
        tellCropLoss(player, level);
        return true;
    }

    /** Crop loss rate, and bees staying in when the loss is high enough. */
    static void tellCropLoss(ServerPlayer player, ServerLevel level) {
        double loss = currentSeasonalLossRate(level);
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.crop_season_loss",
                "The current crop loss rate is %s%%.",
                CropGrowthRules.lossRateLabel(loss)));
        if (CropGrowthRules.beesInactive(loss)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.crop_season_bees",
                    "Bees are staying in their hives."));
        }
    }

    /** Main-hand clock on a hive or nest states that block's honey production. */
    static void tryTellHive(ServerPlayer player, ServerLevel level, InteractionHand hand, BlockPos pos) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().is(Items.CLOCK)) {
            return;
        }
        tellHiveHoney(player, level, pos);
    }

    /** Honey percent for a hive or nest. Other blocks say nothing. */
    static void tellHiveHoney(ServerPlayer player, ServerLevel level, BlockPos pos) {
        if (pos == null || !(level.getBlockState(pos).getBlock() instanceof BeehiveBlock)) {
            return;
        }
        int percent = BeeHoneyData.of(level)
                .reportedRate(level, pos, ConfigManager.world(level).beeHoneyPercent());
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.hive_honey",
                "This hive's honey production is %s%%.",
                Component.literal(Integer.toString(percent))));
    }

    public static long overworldDay(ServerLevel level) {
        return CropGrowthRules.dayIndex(level.getOverworldClockTime());
    }

    public static double currentSeasonalLossRate(ServerLevel level) {
        WorldConfig config = ConfigManager.world(level);
        return CropGrowthRules.seasonalLossRate(
                config.lossRate(),
                overworldDay(level),
                config.changingSeasons(),
                config.minCropLoss(),
                config.maxCropLoss());
    }

    public static int currentSeasonalDurationPercent(ServerLevel level, int baseDurationPercent) {
        return CropGrowthRules.durationPercent(
                baseDurationPercent,
                ConfigManager.world(level).lossRate(),
                currentSeasonalLossRate(level),
                0);
    }

    public static int currentDurationPercent(ServerLevel level, BlockPos pos, int baseDurationPercent) {
        return CropGrowthRules.durationPercent(
                baseDurationPercent,
                ConfigManager.world(level).lossRate(),
                currentSeasonalLossRate(level),
                soilModifier(level, pos));
    }

    static boolean onAllowDeath(
            net.minecraft.world.entity.LivingEntity entity,
            net.minecraft.world.damagesource.DamageSource source,
            float amount) {
        if (!(entity.level() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return true;
        }
        if (ConfigManager.world(level).animalXpNerf() && entity instanceof Animal) {
            entity.skipDropExperience();
        }
        return true;
    }

    static boolean isNetherWartPlaceAttempt(ServerLevel level, BlockHitResult hit) {
        BlockPos clicked = hit.getBlockPos();
        Block clickedBlock = level.getBlockState(clicked).getBlock();
        if (clickedBlock == Blocks.SOUL_SAND) {
            return true;
        }
        BlockPos placed = clicked.relative(hit.getDirection());
        return level.getBlockState(placed.below()).getBlock() == Blocks.SOUL_SAND
                && level.getBlockState(placed).canBeReplaced();
    }

    static void onModifyDrops(
            net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.LootTable> table,
            net.minecraft.world.level.storage.loot.LootContext context,
            java.util.List<ItemStack> drops) {
        ServerLevel level = context.getLevel();
        if (!WorldGate.isModuleActive(level, ID)) {
            return;
        }
        WorldConfig cfg = ConfigManager.world(level);
        Entity entity = context.getOptional(LootContextParams.THIS_ENTITY);
        if (cfg.ironGolemNerf() && entity instanceof IronGolem) {
            drops.clear();
            return;
        }
        if (entity != null) {
            Entity killer = context.getOptional(LootContextParams.LAST_DAMAGE_PLAYER);
            if (!(killer instanceof ServerPlayer player && EhmApi.playerBypasses(player))) {
                reduceSeasonalMeat(entity, drops, currentSeasonalLossRate(level));
            }
        }
        BlockState state = context.getOptional(LootContextParams.BLOCK_STATE);
        if (state != null
                && isFarmHarvestBlock(state.getBlock())
                && !(entity instanceof Player)) {
            net.minecraft.world.phys.Vec3 origin = context.getOptional(LootContextParams.ORIGIN);
            if (origin != null) {
                ItemStack tool = ItemStack.EMPTY;
                Object rawTool = context.getOptional(LootContextParams.TOOL);
                if (rawTool instanceof ItemStack stack) {
                    tool = stack;
                }
                onCropHarvested(level, BlockPos.containing(origin), tool, state.getBlock());
            }
        }
        if (state != null && isStemVine(state.getBlock())) {
            if (entity instanceof ServerPlayer player && EhmApi.playerBypasses(player)) {
                return;
            }
            drops.removeIf(AntiFarming::isSeedResult);
            return;
        }
        if (state != null && state.is(BlockTags.LEAVES)) {
            if (!(entity instanceof ServerPlayer player && EhmApi.playerBypasses(player))) {
                Random rng = new Random(level.getRandom().nextLong());
                drops.removeIf(stack -> {
                    if (!stack.is(ItemTags.SAPLINGS)) {
                        return false;
                    }
                    int keep = CropGrowthRules.scaledDropCount(
                            stack.getCount(), CropGrowthRules.SAPLING_DROP_KEEP_PERCENT, rng);
                    keep = CropGrowthRules.saplingsAfterCropLoss(
                            keep, currentSeasonalLossRate(level), rng);
                    if (keep <= 0) {
                        return true;
                    }
                    stack.setCount(keep);
                    return false;
                });
            }
        }
        if (isHiveHoneycombHarvest(table, state)) {
            if (!(entity instanceof ServerPlayer player && EhmApi.playerBypasses(player))) {
                int want = hiveHoneycombCount(cfg.hiveHoneycombCount());
                drops.removeIf(stack -> {
                    if (stack.getItem() != Items.HONEYCOMB) {
                        return false;
                    }
                    if (want <= 0) {
                        return true;
                    }
                    stack.setCount(want);
                    return false;
                });
            }
        }
        if (cfg.noFarmNetherWart() && state != null && state.getBlock() == Blocks.NETHER_WART) {
            if (entity instanceof ServerPlayer player && EhmApi.playerBypasses(player)) {
                return;
            }
            drops.clear();
            drops.add(new ItemStack(Items.NETHER_WART));
        }
        if (state != null
                && state.getBlock() == Blocks.NETHER_WART
                && state.hasProperty(NetherWartBlock.AGE)
                && !CropGrowthRules.netherWartKeepsDrop(
                        state.getValue(NetherWartBlock.AGE), NetherWartBlock.MAX_AGE)
                && !(entity instanceof ServerPlayer player && EhmApi.playerBypasses(player))) {
            drops.removeIf(stack -> stack.is(Items.NETHER_WART));
        }
        if (state != null
                && state.getBlock() instanceof CocoaBlock
                && state.getValue(CocoaBlock.AGE) >= CocoaBlock.MAX_AGE
                && !(entity instanceof ServerPlayer player && EhmApi.playerBypasses(player))) {
            ItemStack tool = ItemStack.EMPTY;
            Object rawTool = context.getOptional(LootContextParams.TOOL);
            if (rawTool instanceof ItemStack held) {
                tool = held;
            }
            boolean hoe = !tool.isEmpty() && tool.is(ItemTags.HOES);
            int quality = hoe ? CropGrowthRules.cocoaHoeQuality(itemId(tool), efficiencyLevel(level, tool)) : 0;
            int tree = 0;
            net.minecraft.world.phys.Vec3 origin = context.getOptional(LootContextParams.ORIGIN);
            if (origin != null) {
                tree = cocoaTreeModifier(level, BlockPos.containing(origin), state);
            }
            int beans = CropGrowthRules.ripeCocoaBeans(
                    level.getRandom().nextInt(2), hoe, quality, level.getRandom().nextInt(100), tree);
            replaceCocoaBeanCount(drops, beans);
        }
    }

    /**
     * Percent added to the extra-bean roll. Logs that can hold cocoa and touch
     * this pod's log, including above and below, are the tree. Other pods on
     * those logs subtract. Jungle logs add, up to +20%.
     */
    static int cocoaTreeModifier(ServerLevel level, BlockPos podPos, BlockState podState) {
        if (level == null || podPos == null || podState == null || !podState.hasProperty(CocoaBlock.FACING)) {
            return 0;
        }
        BlockPos origin = podPos.relative(podState.getValue(CocoaBlock.FACING));
        if (!level.isLoaded(origin) || !level.getBlockState(origin).is(BlockTags.SUPPORTS_COCOA)) {
            return 0;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        List<BlockPos> logs = new ArrayList<>();
        seen.add(origin);
        queue.add(origin);
        logs.add(origin);
        int jungle = level.getBlockState(origin).is(BlockTags.JUNGLE_LOGS) ? 1 : 0;
        while (!queue.isEmpty() && logs.size() < CropGrowthRules.COCOA_TREE_SCAN_LIMIT) {
            BlockPos current = queue.poll();
            for (Direction direction : Direction.values()) {
                if (logs.size() >= CropGrowthRules.COCOA_TREE_SCAN_LIMIT) {
                    break;
                }
                BlockPos next = current.relative(direction);
                if (!seen.add(next) || !level.isLoaded(next)) {
                    continue;
                }
                BlockState state = level.getBlockState(next);
                if (!state.is(BlockTags.SUPPORTS_COCOA)) {
                    continue;
                }
                logs.add(next);
                queue.add(next);
                if (state.is(BlockTags.JUNGLE_LOGS)) {
                    jungle++;
                }
            }
        }
        int pods = 0;
        for (BlockPos log : logs) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos side = log.relative(direction);
                if (side.equals(podPos) || !level.isLoaded(side)) {
                    continue;
                }
                BlockState sideState = level.getBlockState(side);
                if (!(sideState.getBlock() instanceof CocoaBlock) || !sideState.hasProperty(CocoaBlock.FACING)) {
                    continue;
                }
                if (side.relative(sideState.getValue(CocoaBlock.FACING)).equals(log)) {
                    pods++;
                }
            }
        }
        return CropGrowthRules.cocoaTreeModifier(pods, jungle);
    }

    /** Keep one cocoa-bean stack and set it to {@code count}. Other drops stay. */
    static void replaceCocoaBeanCount(java.util.List<ItemStack> drops, int count) {
        boolean placed = false;
        for (int i = 0; i < drops.size(); ) {
            ItemStack stack = drops.get(i);
            if (!stack.is(Items.COCOA_BEANS)) {
                i++;
                continue;
            }
            if (!placed && count > 0) {
                stack.setCount(count);
                placed = true;
                i++;
            } else {
                drops.remove(i);
            }
        }
    }

    static boolean onAllowLoad(Entity entity, ServerLevel level, EntitySpawnReason reason, boolean alreadyLoaded) {
        if (!WorldGate.isModuleActive(level, ID)) {
            return true;
        }
        if (!ConfigManager.world(level).squidOceanOnly()) {
            return true;
        }
        if (alreadyLoaded || reason == EntitySpawnReason.LOAD || reason == EntitySpawnReason.CHUNK_GENERATION) {
            return true;
        }
        if (entity instanceof GlowSquid || !(entity instanceof Squid)) {
            return true;
        }
        if (reason != EntitySpawnReason.NATURAL) {
            return true;
        }
        return level.getBiome(entity.blockPosition()).is(BiomeTags.IS_OCEAN);
    }

    /** Adult breeding cooldown in ticks. Multiplier 1 is vanilla; 4 is four times as long. */
    public static int breedCooldownTicks(int vanillaTicks, int multiplier) {
        return scaleTicks(vanillaTicks, multiplier);
    }

    /** Chicken egg delay. Multiplier 1 is vanilla; 2 is twice as long. */
    public static int eggLayTime(int vanillaTicks, int multiplier) {
        return scaleTicks(vanillaTicks, multiplier);
    }

    public static int scaleTicks(int vanillaTicks, int multiplier) {
        int ticks = Math.max(0, vanillaTicks);
        int factor = Math.max(1, multiplier);
        long scaled = (long) ticks * (long) factor;
        return scaled > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) scaled;
    }

    /**
     * Original {@code BlockModule.plantDies}: evaluated only at full growth.
     * Dark always dies; desert +50; unwatered +25. No separate needWater toggle.
     * {@code soilModifier} is added to the loss rate (positive is worse).
     */
    public static int deathProbability(int lossRate, int skyLight, boolean desert, boolean infertileDeserts, int moisture) {
        return deathProbability(lossRate, skyLight, desert, infertileDeserts, moisture, 0);
    }

    public static int deathProbability(
            int lossRate, int skyLight, boolean desert, boolean infertileDeserts, int moisture, int soilModifier) {
        if (skyLight < 10) {
            return 100;
        }
        int probability = lossRate + soilModifier;
        if (desert && infertileDeserts) {
            probability += 50;
        }
        if (moisture == 0) {
            probability += 25;
        }
        return CropGrowthRules.clampLossChance(probability);
    }

    public static boolean isWeakFoodCrop(Block block) {
        return block == Blocks.WHEAT
                || block == Blocks.CARROTS
                || block == Blocks.POTATOES
                || block == Blocks.BEETROOTS;
    }

    public static boolean plantDies(ServerLevel level, BlockPos pos, BlockState state) {
        if (!isWeakFoodCrop(state.getBlock())) {
            return false;
        }
        WorldConfig cfg = ConfigManager.world(level);
        if (!cfg.weakCrops()) {
            return false;
        }
        int sky = level.getLightEngine().getLayerListener(net.minecraft.world.level.LightLayer.SKY).getLightValue(pos);
        boolean desert = level.getBiome(pos).is(EhmTags.DESERT_INFERTILE);
        int moisture = 0;
        BlockState below = level.getBlockState(pos.below());
        if (below.getBlock() == Blocks.FARMLAND) {
            moisture = below.getValue(FarmlandBlock.MOISTURE);
        }
        int seasonalLoss = (int) Math.round(currentSeasonalLossRate(level));
        int chance = deathProbability(
                seasonalLoss, sky, desert, cfg.infertileDeserts(), moisture, soilModifier(level, pos));
        return CropGrowthRules.rollLoss(chance, new Random(level.getRandom().nextLong()));
    }

    /** Kill a food crop that just reached full growth. Let it grow does not call this. */
    public static boolean tryKillIfMature(ServerLevel level, BlockPos pos, BlockState state) {
        if (!WorldGate.isModuleActive(level, ID)) {
            return false;
        }
        if (!(state.getBlock() instanceof CropBlock crop) || !shouldBlockCropGrowth(crop, state)) {
            return false;
        }
        if (!plantDies(level, pos, state)) {
            return false;
        }
        killCrop(level, pos);
        return true;
    }

    public static int soilModifier(ServerLevel level, BlockPos cropPos) {
        return FarmlandData.of(level).modifier(soilForPlant(level, cropPos));
    }

    public static void onSoilTilled(ServerLevel level, BlockPos soil, ItemStack hoe) {
        FarmlandData data = FarmlandData.of(level);
        int before = data.modifier(soil);
        int quality = AbilityRules.growHoeBonus(itemId(hoe));
        int modifier;
        if (!data.hasModifier(soil)) {
            int d10 = 1 + level.getRandom().nextInt(CropGrowthRules.FIRST_TILL_DIE);
            modifier = CropGrowthRules.firstTillModifier(
                    d10, countWaterSources(level, soil, CropGrowthRules.FIRST_TILL_WATER_RANGE), quality);
        } else {
            modifier = CropGrowthRules.afterHoeWork(before, targetHoeQuality(level, hoe, quality));
        }
        data.setModifier(soil, modifier);
    }

    /** Material quality plus 0.25 per Efficiency level. First till does not call this. */
    static double targetHoeQuality(ServerLevel level, ItemStack hoe, int materialQuality) {
        return CropGrowthRules.targetHoeQuality(materialQuality, efficiencyLevel(level, hoe));
    }

    static int efficiencyLevel(ServerLevel level, ItemStack hoe) {
        if (hoe == null || hoe.isEmpty()) {
            return 0;
        }
        Holder<Enchantment> efficiency = level.registryAccess()
                .lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.EFFICIENCY);
        return Math.max(0, EnchantmentHelper.getItemEnchantmentLevel(efficiency, hoe));
    }

    static int countWaterSources(ServerLevel level, BlockPos origin, int range) {
        int r = Math.max(0, range);
        int n = 0;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    var fluid = level.getFluidState(origin.offset(dx, dy, dz));
                    if (fluid.isSource() && fluid.is(FluidTags.WATER)) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    public static void onCropHarvested(ServerLevel level, BlockPos cropPos, ItemStack tool) {
        onCropHarvested(level, cropPos, tool, level.getBlockState(cropPos).getBlock());
    }

    public static void onCropHarvested(ServerLevel level, BlockPos cropPos, ItemStack tool, Block harvested) {
        BlockPos soil = soilForPlant(level, cropPos, harvested);
        FarmlandData data = FarmlandData.of(level);
        int before = data.modifier(soil);
        int next;
        boolean hoe = tool != null && !tool.isEmpty() && tool.is(ItemTags.HOES);
        if (hoe) {
            next = CropGrowthRules.afterHoeWork(
                    before, targetHoeQuality(level, tool, AbilityRules.growHoeBonus(itemId(tool))));
        } else {
            next = CropGrowthRules.afterHandHarvest(before);
        }
        data.setModifier(soil, next);
        data.setLastCrop(soil, cropKey(harvested));
    }

    /** A placed soul sand block rolls the same spirit release as a harvest. */
    public static void onSoulSandPlaced(BlockPlaceContext context, Block block) {
        if (block != Blocks.SOUL_SAND
                || !(context.getLevel() instanceof ServerLevel level)
                || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (!(context.getPlayer() instanceof ServerPlayer player)
                || player.isSpectator()
                || EhmApi.playerBypasses(player)) {
            return;
        }
        tryReleaseSoulSand(level, context.getClickedPos());
    }

    public static void onCropPlanted(BlockPlaceContext context, Block block) {
        if (!(context.getLevel() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (context.getPlayer() instanceof ServerPlayer player && EhmApi.playerBypasses(player)) {
            return;
        }
        if (!isPlantedCrop(block)) {
            return;
        }
        BlockPos plant = context.getClickedPos();
        if (block instanceof SugarCaneBlock
                && level.getBlockState(plant.below()).getBlock() instanceof SugarCaneBlock) {
            return;
        }
        BlockPos soil = soilForPlant(level, plant, block);
        String id = cropKey(block);
        FarmlandData data = FarmlandData.of(level);
        if (CropGrowthRules.isSameCrop(data.lastCrop(soil), id)) {
            int before = data.modifier(soil);
            int next = CropGrowthRules.afterSameCropReplant(before);
            data.setModifier(soil, next);
        }
        data.setLastCrop(soil, id);
    }

    public static void onLetItGrow(ServerLevel level, BlockPos plant) {
        if (!WorldGate.isModuleActive(level, ID)) {
            return;
        }
        BlockPos soil = soilForPlant(level, plant);
        FarmlandData data = FarmlandData.of(level);
        int before = data.modifier(soil);
        int next = CropGrowthRules.afterGrowWork(before);
        data.setModifier(soil, next);
    }

    /** Set while a bypassing player is using bone meal, so glow berries still fruit. */
    private static final ThreadLocal<Boolean> BONE_MEAL_BYPASS = new ThreadLocal<>();

    public static void beginBoneMeal(net.minecraft.world.entity.player.Player player) {
        BONE_MEAL_BYPASS.remove();
        if (player instanceof ServerPlayer server && EhmApi.playerBypasses(server)) {
            BONE_MEAL_BYPASS.set(Boolean.TRUE);
        }
    }

    public static void endBoneMeal() {
        BONE_MEAL_BYPASS.remove();
    }

    public static boolean boneMealBypasses() {
        return Boolean.TRUE.equals(BONE_MEAL_BYPASS.get());
    }

    /** True when this segment is still waiting and this use must not consume bone meal. */
    public static boolean glowBerryMealCooling(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || !WorldGate.isModuleActive(level, ID) || boneMealBypasses()) {
            return false;
        }
        return GlowBerryMealData.of(level).remaining(pos, level.getGameTime()) > 0;
    }

    /** Starts the three-minute wait. A fruit that fails still counts as a use. */
    public static void markGlowBerryMeal(ServerLevel level, BlockPos pos) {
        if (level == null || pos == null || !WorldGate.isModuleActive(level, ID) || boneMealBypasses()) {
            return;
        }
        GlowBerryMealData.of(level).mark(pos, level.getGameTime());
    }

    public static void onBoneMeal(ServerLevel level, BlockPos plant) {
        if (!WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (!GrowPlants.isPlant(level, plant)) {
            return;
        }
        BlockPos soil = soilForPlant(level, plant);
        FarmlandData data = FarmlandData.of(level);
        int before = data.modifier(soil);
        int next = CropGrowthRules.afterBoneMeal(before);
        data.setModifier(soil, next);
    }

    static BlockPos soilForPlant(ServerLevel level, BlockPos plant) {
        return soilForPlant(level, plant, level.getBlockState(plant).getBlock());
    }

    static BlockPos soilForPlant(ServerLevel level, BlockPos plant, Block harvested) {
        BlockPos below = plant.below();
        Block column = harvested;
        if (!(column instanceof SugarCaneBlock || column instanceof CactusBlock)) {
            Block standing = level.getBlockState(below).getBlock();
            if (standing instanceof SugarCaneBlock || standing instanceof CactusBlock) {
                column = standing;
            } else {
                return below;
            }
        }
        while (level.getBlockState(below).getBlock() == column) {
            below = below.below();
        }
        return below;
    }

    static void tickSoilLook(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            sendSoilLook(player, null);
            return;
        }
        if (EhmApi.playerBypasses(player)) {
            sendSoilLook(player, null);
            return;
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() == HitResult.Type.MISS) {
            sendSoilLook(player, null);
            return;
        }
        BlockPos soil = soilForLook(level, blockHit.getBlockPos());
        FarmlandData data = FarmlandData.of(level);
        if (!data.hasModifier(soil)) {
            sendSoilLook(player, null);
            return;
        }
        sendSoilLook(player, CropGrowthRules.displayedModifier(data.modifier(soil)));
    }

    static BlockPos soilForLook(ServerLevel level, BlockPos pos) {
        Block block = level.getBlockState(pos).getBlock();
        if (block == Blocks.FARMLAND || isPlantedCrop(block) || isFarmHarvestBlock(block)) {
            if (block == Blocks.FARMLAND) {
                return pos;
            }
            return soilForPlant(level, pos, block);
        }
        return pos;
    }

    static void sendSoilLook(ServerPlayer player, Integer displayed) {
        String key = displayed == null ? "" : Integer.toString(displayed);
        String last = player.getAttachedOrElse(EhmAttachments.EHM_SOIL_LOOK, "");
        if (key.equals(last)) {
            return;
        }
        player.setAttached(EhmAttachments.EHM_SOIL_LOOK, key);
        EhmNetworking.sendSoilLook(
                player,
                displayed == null
                        ? ClientboundSoilLookPayload.HIDDEN
                        : new ClientboundSoilLookPayload(true, displayed));
    }

    static void tickGlowBerryLook(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            sendGlowBerryLook(player, 0);
            return;
        }
        if (EhmApi.playerBypasses(player)) {
            sendGlowBerryLook(player, 0);
            return;
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult blockHit) || blockHit.getType() == HitResult.Type.MISS) {
            sendGlowBerryLook(player, 0);
            return;
        }
        Block looked = level.getBlockState(blockHit.getBlockPos()).getBlock();
        if (!(looked instanceof CaveVines)) {
            sendGlowBerryLook(player, 0);
            return;
        }
        int remaining = GlowBerryMealData.of(level).remaining(blockHit.getBlockPos(), level.getGameTime());
        sendGlowBerryLook(player, remaining);
    }

    static void sendGlowBerryLook(ServerPlayer player, int remainingTicks) {
        String key = remainingTicks > 0 ? CropGrowthRules.glowBerryMealLabel(remainingTicks) : "";
        String last = player.getAttachedOrElse(EhmAttachments.EHM_GLOW_BERRY_LOOK, "");
        if (key.equals(last)) {
            return;
        }
        player.setAttached(EhmAttachments.EHM_GLOW_BERRY_LOOK, key);
        EhmNetworking.sendGlowBerryLook(
                player,
                remainingTicks > 0
                        ? new ClientboundGlowBerryLookPayload(true, remainingTicks)
                        : ClientboundGlowBerryLookPayload.HIDDEN);
    }

    /**
     * A successful roll cancels the break and leaves sand. A miss lets the break finish.
     * Returning true allows the break.
     */
    static boolean onSoulSandBreak(
            net.minecraft.world.level.Level world,
            Player player,
            BlockPos pos,
            BlockState state,
            net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        if (!(world instanceof ServerLevel level)
                || !WorldGate.isModuleActive(level, ID)
                || state.getBlock() != Blocks.SOUL_SAND) {
            return true;
        }
        if (player instanceof ServerPlayer serverPlayer
                && (serverPlayer.isSpectator() || EhmApi.playerBypasses(serverPlayer))) {
            return true;
        }
        return !tryReleaseSoulSand(level, pos);
    }

    static void onCropBroken(
            net.minecraft.world.level.Level world,
            Player player,
            BlockPos pos,
            BlockState state,
            net.minecraft.world.level.block.entity.BlockEntity blockEntity) {
        if (!(world instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        if (player instanceof ServerPlayer serverPlayer && EhmApi.playerBypasses(serverPlayer)) {
            return;
        }
        if (state.getBlock() == Blocks.NETHER_WART) {
            releaseSoulSand(level, pos);
            return;
        }
        if (!isFarmHarvestBlock(state.getBlock())) {
            return;
        }
        ItemStack tool = player.getMainHandItem();
        onCropHarvested(level, pos, tool, state.getBlock());
        if (player instanceof ServerPlayer serverPlayer
                && CropGrowthRules.chargeHoeForInstantHarvest(
                        tool.is(ItemTags.HOES), state.getDestroySpeed(level, pos))) {
            tool.hurtAndBreak(CropGrowthRules.HOE_INSTANT_HARVEST_DAMAGE, serverPlayer, EquipmentSlot.MAINHAND);
        }
    }

    /**
     * A d100 of 1–100 above the clock's crop loss rate frees the soul under this wart.
     * The die starts at 1 so a 0% loss always frees, and 100 never does.
     */
    static void releaseSoulSand(ServerLevel level, BlockPos wartPos) {
        tryReleaseSoulSand(level, wartPos.below());
    }

    /** @return true when this soul sand became sand and the spirit rose */
    static boolean tryReleaseSoulSand(ServerLevel level, BlockPos sand) {
        if (level.getBlockState(sand).getBlock() != Blocks.SOUL_SAND) {
            return false;
        }
        int roll = level.getRandom().nextInt(100) + 1;
        if (!CropGrowthRules.soulSandReleases(currentSeasonalLossRate(level), roll)) {
            return false;
        }
        level.setBlock(sand, Blocks.SAND.defaultBlockState(), Block.UPDATE_ALL);
        level.playSound(
                null,
                sand.getX() + 0.5,
                sand.getY() + 0.5,
                sand.getZ() + 0.5,
                SoundEvents.SOUL_ESCAPE,
                SoundSource.BLOCKS,
                1.0F,
                0.8F);
        RISING_SOULS.add(new RisingSoul(level.dimension().identifier(), sand.immutable(), level.getGameTime()));
        return true;
    }

    static void tickRisingSouls(ServerLevel level) {
        if (RISING_SOULS.isEmpty()) {
            return;
        }
        Identifier dimension = level.dimension().identifier();
        long now = level.getGameTime();
        Iterator<RisingSoul> souls = RISING_SOULS.iterator();
        while (souls.hasNext()) {
            RisingSoul soul = souls.next();
            if (!dimension.equals(soul.dimension())) {
                continue;
            }
            int age = (int) (now - soul.startGameTime());
            if (age < 0 || age >= SOUL_RISE_TICKS) {
                souls.remove();
                continue;
            }
            spawnRisingSoul(level, soul.pos(), age);
        }
    }

    private static void spawnRisingSoul(ServerLevel level, BlockPos sand, int age) {
        double progress = age / (double) (SOUL_RISE_TICKS - 1);
        double x = sand.getX() + 0.5;
        double y = sand.getY() + 1.0 + progress * SOUL_RISE_BLOCKS;
        double z = sand.getZ() + 0.5;
        level.sendParticles(ParticleTypes.SOUL, x, y, z, 3, 0.12, 0.06, 0.12, 0.01);
        if (age > 0) {
            level.sendParticles(ParticleTypes.SOUL, x, y - 0.45, z, 2, 0.08, 0.04, 0.08, 0.005);
        }
        if (age == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, sand.getY() + 1.05, z, 8, 0.18, 0.08, 0.18, 0.02);
        }
    }

    private record RisingSoul(Identifier dimension, BlockPos pos, long startGameTime) {}

    public static boolean isFarmHarvestBlock(Block block) {
        return block instanceof CropBlock
                || block instanceof StemBlock
                || block instanceof AttachedStemBlock
                || block instanceof SugarCaneBlock;
    }

    public static boolean isPlantedCrop(Block block) {
        return block instanceof CropBlock || block instanceof StemBlock || block instanceof SugarCaneBlock;
    }

    static String cropKey(Block block) {
        if (block == null) {
            return "";
        }
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id == null ? "" : id.toString();
    }

    public static boolean sugarCaneWouldGrowSecondSegment(ServerLevel level, BlockPos pos, BlockState state) {
        if (!state.hasProperty(SugarCaneBlock.AGE)) {
            return false;
        }
        int age = state.getValue(SugarCaneBlock.AGE);
        boolean airAbove = level.isEmptyBlock(pos.above());
        boolean belowIsCane = level.getBlockState(pos.below()).getBlock() == Blocks.SUGAR_CANE;
        return CropGrowthRules.sugarCaneGrowsSecondSegment(age, airAbove, belowIsCane);
    }

    public static boolean sugarCaneBecomesWeed(ServerLevel level, BlockPos pos) {
        int chance = CropGrowthRules.lossChance(currentSeasonalLossRate(level), soilModifier(level, pos));
        return CropGrowthRules.rollLoss(chance, new Random(level.getRandom().nextLong()));
    }

    /** Kill a 1-high cane that would place its second segment. Let it grow does not call this. */
    public static boolean tryWeedSugarCaneOnSecondSegment(ServerLevel level, BlockPos pos, BlockState state) {
        if (!WorldGate.isModuleActive(level, ID)) {
            return false;
        }
        if (!sugarCaneWouldGrowSecondSegment(level, pos, state)) {
            return false;
        }
        if (!sugarCaneBecomesWeed(level, pos)) {
            return false;
        }
        killCrop(level, pos);
        return true;
    }

    static String itemId(ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return "";
        }
        return stack.typeHolder()
                .unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse("");
    }

    public static void killCrop(ServerLevel level, BlockPos pos) {
        boolean vine = isStemVine(level.getBlockState(pos).getBlock());
        BlockPos soil = pos.below();
        boolean farmland = level.getBlockState(soil).getBlock() == Blocks.FARMLAND;
        // Replace the plant first so turning farmland to dirt does not pop it as air.
        level.setBlock(pos, Blocks.DEAD_BUSH.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (farmland) {
            level.setBlock(soil, Blocks.DIRT.defaultBlockState(), Block.UPDATE_ALL);
        }
        if (vine) {
            StemFruitData.of(level).remove(pos);
        }
    }

    public static boolean isStemVine(Block block) {
        return block instanceof StemBlock || block instanceof AttachedStemBlock;
    }

    public static void onStemVinePlaced(ServerLevel level, BlockPos pos, BlockState oldState) {
        if (isStemVine(oldState.getBlock())) {
            return;
        }
        StemFruitData.of(level).remove(pos);
    }

    public static void onStemVineRemoved(ServerLevel level, BlockPos pos) {
        if (isStemVine(level.getBlockState(pos).getBlock())) {
            return;
        }
        StemFruitData.of(level).remove(pos);
    }

    /**
     * After a pumpkin or melon appears: first fruit never kills the vine, then
     * +5% weed chance per fruit already grown.
     */
    public static void onStemFruitAppeared(ServerLevel level, BlockPos pos) {
        StemFruitData data = StemFruitData.of(level);
        int grown = data.fruitsGrown(pos);
        if (CropGrowthRules.stemVineDies(grown, new java.util.Random(level.getRandom().nextLong()))) {
            killCrop(level, pos);
            return;
        }
        data.setFruitsGrown(pos, grown + 1);
    }

    public static boolean isSnowCovered(ServerLevel level, BlockPos pos) {
        Block above = level.getBlockState(pos.above()).getBlock();
        return above == Blocks.SNOW || above == Blocks.SNOW_BLOCK;
    }

    public static boolean isInfertileDesert(ServerLevel level, BlockPos pos) {
        return ConfigManager.world(level).infertileDeserts() && level.getBiome(pos).is(EhmTags.DESERT_INFERTILE);
    }

    public static void notifyNoMelonSeeds(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }
        Map<String, Integer> shown = new HashMap<>(
                serverPlayer.getAttachedOrElse(EhmAttachments.EHM_TUTORIAL, Map.of()));
        if (shown.getOrDefault("no_crafting_melon_seeds", 0) > 0) {
            return;
        }
        shown.put("no_crafting_melon_seeds", 1);
        serverPlayer.setAttached(EhmAttachments.EHM_TUTORIAL, shown);
        EhmNetworking.sendToast(serverPlayer, "no_crafting_melon_seeds");
    }

    public static int hiveHoneycombCount(int configured) {
        return Math.clamp(configured, 0, 64);
    }

    static boolean isHiveHoneycombHarvest(
            net.minecraft.core.Holder<net.minecraft.world.level.storage.loot.LootTable> table, BlockState state) {
        if (table.unwrapKey().map(key -> "harvest/beehive".equals(key.identifier().getPath())).orElse(false)) {
            return true;
        }
        return state != null && state.getBlock() instanceof BeehiveBlock;
    }

    public static boolean isSeedResult(ItemStack stack) {
        Item item = stack.getItem();
        return item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS;
    }

    public static boolean shouldBlockCropGrowth(CropBlock crop, BlockState state) {
        return crop.isMaxAge(state) && isWeakFoodCrop(state.getBlock());
    }

    static void reduceSeasonalMeat(Entity entity, java.util.List<ItemStack> drops, double seasonalLoss) {
        int reduce;
        if (entity instanceof AbstractCow || entity instanceof Pig || entity instanceof Sheep) {
            reduce = CropGrowthRules.largeAnimalMeatReduce(seasonalLoss);
        } else if (entity instanceof Chicken) {
            reduce = CropGrowthRules.chickenMeatReduce(seasonalLoss);
        } else {
            return;
        }
        if (reduce <= 0) {
            return;
        }
        reduceMeatDrops(drops, reduce, meatItemsFor(entity));
    }

    static Item[] meatItemsFor(Entity entity) {
        if (entity instanceof AbstractCow) {
            return new Item[] {Items.BEEF, Items.COOKED_BEEF};
        }
        if (entity instanceof Pig) {
            return new Item[] {Items.PORKCHOP, Items.COOKED_PORKCHOP};
        }
        if (entity instanceof Sheep) {
            return new Item[] {Items.MUTTON, Items.COOKED_MUTTON};
        }
        if (entity instanceof Chicken) {
            return new Item[] {Items.CHICKEN, Items.COOKED_CHICKEN};
        }
        return new Item[0];
    }

    static void reduceMeatDrops(java.util.List<ItemStack> drops, int reduce, Item... meats) {
        if (drops == null || meats == null || meats.length == 0 || reduce <= 0) {
            return;
        }
        int[] counts = new int[drops.size()];
        for (int i = 0; i < drops.size(); i++) {
            ItemStack stack = drops.get(i);
            counts[i] = isMeatItem(stack.getItem(), meats) ? stack.getCount() : 0;
        }
        CropGrowthRules.reduceStackCounts(counts, reduce);
        for (int i = drops.size() - 1; i >= 0; i--) {
            if (!isMeatItem(drops.get(i).getItem(), meats)) {
                continue;
            }
            if (counts[i] <= 0) {
                drops.remove(i);
            } else {
                drops.get(i).setCount(counts[i]);
            }
        }
    }

    static boolean isMeatItem(Item item, Item... meats) {
        for (Item meat : meats) {
            if (item == meat) {
                return true;
            }
        }
        return false;
    }
}
