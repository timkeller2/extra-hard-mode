package dev.extrahardmode.feature;

import java.util.Random;

/**
 * Crop maturity duration. {@code 100} is vanilla speed, {@code 200} takes twice as long,
 * {@code 50} is twice as fast. Default Tougher is {@code 300}.
 */
public final class CropGrowthRules {
    public static final int VANILLA_DURATION_PERCENT = 100;
    public static final int DEFAULT_DURATION_PERCENT = 300;
    /**
     * Fastest allowed duration after season and soil. 100 is vanilla speed;
     * good soil cannot make plants grow faster than vanilla.
     */
    public static final int MIN_DURATION_PERCENT = VANILLA_DURATION_PERCENT;
    /** Sugar cane random ticks fire 1/10 as often as vanilla. */
    public static final int SUGAR_CANE_DURATION_PERCENT = 1000;
    /** Nether wart random ticks fire 1/20 as often as vanilla. */
    public static final int NETHER_WART_DURATION_PERCENT = 2000;
    /** Nether wart at this age or older keeps its harvest. Younger plants drop nothing. */
    public static final int NETHER_WART_RIPE_AGE = 3;
    /** Cocoa random ticks fire 1/20 as often as vanilla. */
    public static final int COCOA_DURATION_PERCENT = 2000;
    /** Sweet berry bush random ticks fire 1/20 as often as vanilla. Growth and fruit share that tick. */
    public static final int BERRY_BUSH_DURATION_PERCENT = 2000;
    /** Ripe cocoa drops 1 or 2 beans before a hoe bonus. */
    public static final int COCOA_BEAN_MIN = 1;
    public static final int COCOA_BEAN_MAX = 2;
    /** Hoe quality for an extra ripe cocoa bean. Iron and lesser hoes are 0. */
    public static final int COCOA_HOE_IRON = 0;
    public static final int COCOA_HOE_DIAMOND = 10;
    public static final int COCOA_HOE_GOLD = 20;
    public static final int COCOA_HOE_NETHERITE = 30;
    /** Each Efficiency level adds this much cocoa hoe quality. */
    public static final int COCOA_EFFICIENCY_PER_LEVEL = 2;
    /** Taken off the extra-bean chance for each other pod on the same logs. */
    public static final int COCOA_OTHER_POD_PERCENT = 2;
    /** Added for each jungle log in that tree, before the cap. */
    public static final int COCOA_JUNGLE_LOG_PERCENT = 2;
    /** Jungle-log bonus stops here. Other pods can still take the total below it. */
    public static final int COCOA_JUNGLE_LOG_PERCENT_CAP = 20;
    /** Connected-log search stops after this many blocks. */
    public static final int COCOA_TREE_SCAN_LIMIT = 256;
    /** Sapling random ticks fire 1/10 as often as vanilla. */
    public static final int TREE_DURATION_PERCENT = 1000;
    /** Leaf loot keeps this percent of sapling counts (50 = half). */
    public static final int SAPLING_DROP_KEEP_PERCENT = 50;
    /**
     * A sapling that would still drop then fails this many percent per point of
     * crop loss. Loss 50 is 100%, so none drop.
     */
    public static final int SAPLING_WITHHOLD_PER_LOSS = 2;
    /** Pumpkin and melon fruit attempts fire 1/10 as often as vanilla. */
    public static final int STEM_FRUIT_DURATION_PERCENT = 1000;
    /** Extra chance the vine becomes a weed after each fruit, starting at 0%. */
    public static final int STEM_VINE_DEATH_PERCENT_PER_FRUIT = 5;
    public static final String MELON_SEEDS_ID = "minecraft:melon_seeds";
    public static final String PUMPKIN_SEEDS_ID = "minecraft:pumpkin_seeds";
    /** Vanilla wait after a full composter before bone meal is ready, in ticks. */
    public static final int VANILLA_COMPOSTER_READY_DELAY = 20;
    /** Ready-to-harvest wait is vanilla × this (fill rate is unchanged). */
    public static final int COMPOSTER_SPEED_DIVISOR = 200;
    /** Soil crop-loss modifier = this − (hoe quality × {@link #HOE_SOIL_PER_QUALITY}). */
    public static final int HOE_SOIL_BASE = 10;
    public static final int HOE_SOIL_PER_QUALITY = 5;
    /** Added to the quality used for that target, once per Efficiency level. */
    public static final double EFFICIENCY_TARGET_QUALITY_PER_LEVEL = 0.25;
    /** Added to the soil modifier when a crop is harvested without a hoe. */
    public static final int HAND_HARVEST_SOIL_INCREASE = 5;
    /** Added when the same crop is planted again on a plot. */
    public static final int SAME_CROP_REPLANT_INCREASE = 5;
    /** Durability a hoe pays to harvest a crop vanilla would break for free. */
    public static final int HOE_INSTANT_HARVEST_DAMAGE = 1;
    /** Hoe till/harvest step when the stored modifier improves (gets better). */
    public static final int HOE_WORK_STEP = 3;
    /** Shown soil modifier gained when bone meal is used on a plant. */
    public static final int BONE_MEAL_SOIL_IMPROVE = 5;
    /** Worse-direction hoe step is 1/10 of the gap, clamped to these. */
    public static final int HOE_WORK_STEP_WORSE_MIN = 1;
    public static final int HOE_WORK_STEP_WORSE_MAX = 4;
    /** Negative hoe targets (diamond/gold/netherite) are multiplied by this. */
    public static final int HOE_SOIL_GOOD_FACTOR = 2;
    /** First till: 1d10 subtracted from the water score, within this Chebyshev range. */
    public static final int FIRST_TILL_DIE = 10;
    public static final int FIRST_TILL_WATER_RANGE = 2;
    /** Water sources add this much, then each source past it subtracts one, down to 0. */
    public static final int FIRST_TILL_WATER_PEAK = 30;
    /** Shown first-till bonus per hoe quality point. Wood/stone 0 … netherite 10. */
    public static final int FIRST_TILL_HOE_BONUS_PER_QUALITY = 2;
    /** Vanilla sugar cane AGE when a new segment is placed. */
    public static final int SUGAR_CANE_GROW_AGE = 15;
    /** Hoe look-at HUD: green at or above 0, red below. */
    public static final int SOIL_LOOK_COLOR_GOOD = 0xFF00FF00;
    public static final int SOIL_LOOK_COLOR_BAD = 0xFFFF0000;
    /** One bone-meal use on a glow berry vine segment, in game ticks. Three minutes. */
    public static final int GLOW_BERRY_MEAL_COOLDOWN_TICKS = 20 * 60 * 3;
    /** Crosshair timer while a glow berry segment is waiting for bone meal. */
    public static final int GLOW_BERRY_MEAL_LOOK_COLOR = 0xFFFFC14A;

    private CropGrowthRules() {}

    public static int clampDurationPercent(int durationPercent) {
        return Math.max(1, durationPercent);
    }

    /**
     * Quality for the ripe-cocoa hoe bonus. Iron is 0, diamond 10, gold 20,
     * netherite 30. Wood, stone, copper, and any other hoe are 0. Each Efficiency
     * level adds {@link #COCOA_EFFICIENCY_PER_LEVEL}.
     */
    public static int cocoaHoeQuality(String itemId, int efficiencyLevel) {
        String path = itemId == null ? "" : itemId;
        int slash = path.lastIndexOf(':');
        if (slash >= 0) {
            path = path.substring(slash + 1);
        }
        int base =
                switch (path) {
                    case "diamond_hoe" -> COCOA_HOE_DIAMOND;
                    case "golden_hoe" -> COCOA_HOE_GOLD;
                    case "netherite_hoe" -> COCOA_HOE_NETHERITE;
                    default -> COCOA_HOE_IRON;
                };
        return base + Math.max(0, efficiencyLevel) * COCOA_EFFICIENCY_PER_LEVEL;
    }

    /**
     * Extra-bean chance from the tree. Each other pod subtracts
     * {@link #COCOA_OTHER_POD_PERCENT}. Each jungle log adds
     * {@link #COCOA_JUNGLE_LOG_PERCENT}, up to {@link #COCOA_JUNGLE_LOG_PERCENT_CAP}.
     */
    public static int cocoaTreeModifier(int otherPods, int jungleLogs) {
        int logs = Math.max(0, jungleLogs);
        int pods = Math.max(0, otherPods);
        int logBonus = Math.min(COCOA_JUNGLE_LOG_PERCENT_CAP, logs * COCOA_JUNGLE_LOG_PERCENT);
        return logBonus - pods * COCOA_OTHER_POD_PERCENT;
    }

    /**
     * Ripe cocoa beans. {@code coin} even is 1 and odd is 2. One more bean drops
     * when {@code roll} (0–99) is less than hoe quality plus {@code treeModifier}.
     * A harvest without a hoe uses only the tree.
     */
    public static int ripeCocoaBeans(int coin, boolean hoe, int quality, int roll) {
        return ripeCocoaBeans(coin, hoe, quality, roll, 0);
    }

    public static int ripeCocoaBeans(int coin, boolean hoe, int quality, int roll, int treeModifier) {
        int count = COCOA_BEAN_MIN + Math.floorMod(coin, COCOA_BEAN_MAX - COCOA_BEAN_MIN + 1);
        int chance = treeModifier + (hoe ? quality : 0);
        if (cocoaHoeAddsBean(roll, chance)) {
            count++;
        }
        return count;
    }

    /** A d100 of 0–99 succeeds when it is less than {@code quality}. */
    public static boolean cocoaHoeAddsBean(int roll, int quality) {
        if (quality <= 0) {
            return false;
        }
        if (quality >= 100) {
            return true;
        }
        return roll < quality;
    }

    /**
     * Ripe nether wart keeps the harvest. A younger plant drops no nether wart.
     * {@code ripeAge} is the block's maximum age.
     */
    public static boolean netherWartKeepsDrop(int age, int ripeAge) {
        return age >= ripeAge;
    }

    /**
     * Harvesting nether wart on soul sand, or breaking or placing soul sand, frees the
     * soul when a d100 of 1–100 is higher than the current crop loss percent.
     * 0% always frees. 100% never does.
     * A roll outside 1–100, or a loss that is not a number, does not.
     */
    public static boolean soulSandReleases(double cropLossPercent, int roll) {
        if (Double.isNaN(cropLossPercent) || roll < 1 || roll > 100) {
            return false;
        }
        return roll > cropLossPercent;
    }

    /** When duration ≥ 100, this many vanilla randomTicks should run (0 or 1). */
    public static boolean allowVanillaRandomTick(int durationPercent, Random random) {
        int duration = clampDurationPercent(durationPercent);
        if (duration <= VANILLA_DURATION_PERCENT) {
            return true;
        }
        return random.nextInt(duration) < VANILLA_DURATION_PERCENT;
    }

    /**
     * Extra {@code randomTick} passes after the vanilla one when duration &lt; 100.
     * Duration 50 → one extra pass (2×).
     */
    public static int extraRandomTicks(int durationPercent, Random random) {
        int duration = clampDurationPercent(durationPercent);
        if (duration >= VANILLA_DURATION_PERCENT) {
            return 0;
        }
        double factor = (double) VANILLA_DURATION_PERCENT / (double) duration;
        int extra = (int) Math.floor(factor) - 1;
        double frac = factor - Math.floor(factor);
        if (frac > 0.0 && random.nextDouble() < frac) {
            extra++;
        }
        return Math.max(0, extra);
    }

    public static int composterReadyDelay(int vanillaDelay) {
        int delay = Math.max(1, vanillaDelay);
        return delay * COMPOSTER_SPEED_DIVISOR;
    }

    /**
     * Chance the pumpkin/melon vine dies after this fruit appears. 0% on the
     * first fruit, then +5% per fruit already grown, capped at 100%.
     */
    public static int stemVineDeathChancePercent(int fruitsAlreadyGrown) {
        return Math.min(100, Math.max(0, fruitsAlreadyGrown) * STEM_VINE_DEATH_PERCENT_PER_FRUIT);
    }

    public static boolean stemVineDies(int fruitsAlreadyGrown, Random random) {
        int chance = stemVineDeathChancePercent(fruitsAlreadyGrown);
        if (chance <= 0) {
            return false;
        }
        if (chance >= 100) {
            return true;
        }
        return random.nextInt(100) < chance;
    }

    public static boolean isStemSeedItemId(String itemId) {
        return MELON_SEEDS_ID.equals(itemId) || PUMPKIN_SEEDS_ID.equals(itemId);
    }

    /**
     * Expected {@code count * keepPercent / 100} items. Remainder is a chance
     * of one extra, so a single sapling is kept half the time at 50%.
     */
    public static int scaledDropCount(int count, int keepPercent, Random random) {
        int n = Math.max(0, count);
        int keep = Math.clamp(keepPercent, 0, 100);
        if (n == 0 || keep >= 100) {
            return n;
        }
        if (keep <= 0) {
            return 0;
        }
        int whole = (n * keep) / 100;
        int rem = (n * keep) % 100;
        if (rem > 0 && random.nextInt(100) < rem) {
            whole++;
        }
        return whole;
    }

    /**
     * Percent chance a sapling that would drop does not. Twice the crop loss
     * rate, and 100 once that rate reaches 50.
     */
    public static int saplingWithholdPercent(double cropLoss) {
        if (!(cropLoss > 0.0)) {
            return 0;
        }
        long percent = Math.round(cropLoss * SAPLING_WITHHOLD_PER_LOSS);
        if (percent >= 100L) {
            return 100;
        }
        return (int) percent;
    }

    /**
     * Each sapling in {@code count} is kept unless it fails
     * {@link #saplingWithholdPercent(double)}.
     */
    public static int saplingsAfterCropLoss(int count, double cropLoss, Random random) {
        int n = Math.max(0, count);
        int fail = saplingWithholdPercent(cropLoss);
        if (n == 0 || fail <= 0) {
            return n;
        }
        if (fail >= 100) {
            return 0;
        }
        int kept = 0;
        for (int i = 0; i < n; i++) {
            if (random.nextInt(100) >= fail) {
                kept++;
            }
        }
        return kept;
    }

    public static final long TICKS_PER_DAY = 24000L;
    /** Loss and growth swing 1 percentage point per Minecraft day. */
    public static final double SEASON_STEP_PERCENT = 1.0;
    /** Low end of the seasonal crop-loss cycle when the config does not say otherwise. */
    public static final int DEFAULT_MIN_CROP_LOSS = 25;
    /** High end of the seasonal crop-loss cycle when the config does not say otherwise. */
    public static final int DEFAULT_MAX_CROP_LOSS = 75;
    /** Older servers swing up to this many times the base loss. 25 becomes 75. */
    public static final int SEASON_MAX_MULTIPLIER = 3;
    /** Bees stay in hive while seasonal loss is strictly above this. */
    public static final double BEE_INACTIVE_LOSS_RATE = 60.0;
    /** Cows, sheep, and pigs drop 1 less meat while seasonal loss is strictly above this. */
    public static final double LARGE_ANIMAL_MEAT_LOSS_RATE = 35.0;
    public static final int LARGE_ANIMAL_MEAT_REDUCE_MID = 1;
    public static final int LARGE_ANIMAL_MEAT_REDUCE_HARSH = 2;
    public static final int CHICKEN_MEAT_REDUCE_HARSH = 1;
    public static final int MEAT_DROP_MIN = 0;

    public static long dayIndex(long dayTime) {
        if (dayTime < 0L) {
            return 0L;
        }
        return dayTime / TICKS_PER_DAY;
    }

    /**
     * Seasonal crop-death percent. Starts at {@link #DEFAULT_MIN_CROP_LOSS} and rises
     * 1 per day to {@link #DEFAULT_MAX_CROP_LOSS}, then falls back, and repeats.
     */
    public static double seasonalLossRate(double normalLoss, long dayIndex) {
        return seasonalLossRate(normalLoss, dayIndex, true);
    }

    /**
     * {@code changingSeasons} false always returns the base rate. True swings between
     * the default minimum and maximum.
     */
    public static double seasonalLossRate(double normalLoss, long dayIndex, boolean changingSeasons) {
        return seasonalLossRate(
                normalLoss, dayIndex, changingSeasons, DEFAULT_MIN_CROP_LOSS, DEFAULT_MAX_CROP_LOSS);
    }

    /**
     * {@code changingSeasons} false always returns the base rate. True rises 1 per day
     * from {@code minCropLoss} to {@code maxCropLoss}, then falls back, and repeats.
     * Ends outside 0–100 are clamped. A minimum above the maximum swaps the ends.
     */
    public static double seasonalLossRate(
            double normalLoss, long dayIndex, boolean changingSeasons, int minCropLoss, int maxCropLoss) {
        double normal = Math.max(0.0, normalLoss);
        if (!changingSeasons) {
            return Math.min(100.0, normal);
        }
        int min = clampLossChance(minCropLoss);
        int max = clampLossChance(maxCropLoss);
        if (min > max) {
            int swap = min;
            min = max;
            max = swap;
        }
        long day = Math.max(0L, dayIndex);
        long swing = (long) max - min;
        if (swing <= 0L) {
            return min;
        }
        long period = swing * 2L;
        long pos = day % period;
        if (pos <= swing) {
            return min + pos;
        }
        return max - (pos - swing);
    }

    /**
     * Crop-loss cycle used by servers that still derive the ends from the base rate:
     * start at that rate, fall to half, rise to {@link #SEASON_MAX_MULTIPLIER} times it.
     */
    public static double legacySeasonalLossRate(double normalLoss, long dayIndex, boolean changingSeasons) {
        double normal = Math.max(0.0, normalLoss);
        if (!changingSeasons) {
            return Math.min(100.0, normal);
        }
        if (normal == 0.0) {
            return 0.0;
        }
        int start = Math.max(0, (int) Math.round(normal));
        int max = Math.min(100, Math.max(start, start * SEASON_MAX_MULTIPLIER));
        int min = Math.max(0, (int) Math.round(normal / 2.0));
        if (min > max) {
            min = max;
        }
        long day = Math.max(0L, dayIndex);
        long firstDown = start - min;
        if (day <= firstDown) {
            return start - day;
        }
        long after = day - firstDown;
        long swing = max - min;
        if (swing <= 0L) {
            return min;
        }
        long period = swing * 2L;
        long pos = after % period;
        if (pos <= swing) {
            return min + pos;
        }
        return max - (pos - swing);
    }

    /**
     * Crop duration scaled so its ratio to the configured duration matches
     * seasonal loss / normal loss. Higher duration is slower growth.
     */
    public static int seasonalDurationPercent(
            int baseDurationPercent, double normalLoss, long dayIndex, int minCropLoss, int maxCropLoss) {
        return durationPercent(
                baseDurationPercent,
                normalLoss,
                seasonalLossRate(normalLoss, dayIndex, true, minCropLoss, maxCropLoss),
                0);
    }

    /**
     * Duration using seasonal crop loss plus the plant's soil modifier
     * (stored; shown modifier is the negation). Positive stored modifier (worse
     * soil) slows growth; negative speeds it. Never faster than
     * {@link #MIN_DURATION_PERCENT}.
     */
    public static int durationPercent(
            int baseDurationPercent, double normalLoss, double seasonalLoss, int soilModifier) {
        double normal = Math.max(0.0, normalLoss);
        double loss = Math.max(0.0, seasonalLoss + soilModifier);
        double factor = normal <= 0.0 ? 1.0 : loss / normal;
        int duration = (int) Math.round(baseDurationPercent * factor);
        return Math.max(MIN_DURATION_PERCENT, clampDurationPercent(duration));
    }

    public static boolean beesInactive(double seasonalLoss) {
        return seasonalLoss > BEE_INACTIVE_LOSS_RATE;
    }

    public static int largeAnimalMeatReduce(double seasonalLoss) {
        if (seasonalLoss > BEE_INACTIVE_LOSS_RATE) {
            return LARGE_ANIMAL_MEAT_REDUCE_HARSH;
        }
        if (seasonalLoss > LARGE_ANIMAL_MEAT_LOSS_RATE) {
            return LARGE_ANIMAL_MEAT_REDUCE_MID;
        }
        return 0;
    }

    public static int chickenMeatReduce(double seasonalLoss) {
        return seasonalLoss > BEE_INACTIVE_LOSS_RATE ? CHICKEN_MEAT_REDUCE_HARSH : 0;
    }

    /** Meat drops cannot go below {@link #MEAT_DROP_MIN}. */
    public static int reducedMeatCount(int count, int reduce) {
        if (count <= 0) {
            return 0;
        }
        return Math.max(MEAT_DROP_MIN, count - Math.max(0, reduce));
    }

    /**
     * Shrinks stack counts from the end so their sum becomes {@link #reducedMeatCount}.
     * Zeroed entries should be removed by the caller.
     */
    public static void reduceStackCounts(int[] counts, int reduce) {
        if (counts == null || counts.length == 0 || reduce <= 0) {
            return;
        }
        int total = 0;
        for (int count : counts) {
            total += Math.max(0, count);
        }
        int extra = total - reducedMeatCount(total, reduce);
        for (int i = counts.length - 1; i >= 0 && extra > 0; i--) {
            int have = Math.max(0, counts[i]);
            int take = Math.min(have, extra);
            counts[i] = have - take;
            extra -= take;
        }
    }

    public static String lossRateLabel(double lossRate) {
        double value = Math.max(0.0, lossRate);
        if (Math.abs(value - Math.round(value)) < 1.0E-6) {
            return Long.toString(Math.round(value));
        }
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    /**
     * Vanilla skips tool damage when the block's destroy speed is 0. A hoe
     * used to harvest those crops still wears.
     */
    public static boolean chargeHoeForInstantHarvest(boolean hoe, float destroySpeed) {
        return hoe && destroySpeed == 0.0F;
    }

    /**
     * Quality used for {@link #hoeSoilModifier(double)}. Material quality, plus
     * {@link #EFFICIENCY_TARGET_QUALITY_PER_LEVEL} per Efficiency level.
     * First till does not use this.
     */
    public static double targetHoeQuality(int materialQuality, int efficiencyLevel) {
        return Math.max(0, materialQuality)
                + Math.max(0, efficiencyLevel) * EFFICIENCY_TARGET_QUALITY_PER_LEVEL;
    }

    /**
     * Extra crop-loss percent from hoe quality (Let it grow material bonus).
     * Wood/stone 10, copper 5, iron 0, diamond −10, gold −20, netherite −30.
     * Efficiency raises the quality first, via {@link #targetHoeQuality(int, int)}.
     * A fractional quality rounds to the nearest stored percent.
     */
    public static int hoeSoilModifier(double hoeQuality) {
        double quality = Math.max(0.0, hoeQuality);
        double value = HOE_SOIL_BASE - quality * HOE_SOIL_PER_QUALITY;
        if (value < 0.0) {
            value *= HOE_SOIL_GOOD_FACTOR;
        }
        return (int) Math.round(value);
    }

    public static int hoeSoilModifier(int hoeQuality) {
        return hoeSoilModifier((double) hoeQuality);
    }

    public static int afterHandHarvest(int modifier) {
        return modifier + HAND_HARVEST_SOIL_INCREASE;
    }

    public static int afterSameCropReplant(int modifier) {
        return modifier + SAME_CROP_REPLANT_INCREASE;
    }

    public static boolean isSameCrop(String previousId, String plantedId) {
        return plantedId != null && !plantedId.isEmpty() && plantedId.equals(previousId);
    }

    /**
     * Floating-number color: green when the shown value is 0 or improved, red when
     * it got worse. Inspect (no before) uses the current shown value.
     */
    public static boolean modifierChangeIsGood(int storedAfter, Integer storedBefore) {
        if (storedBefore == null) {
            return displayedModifier(storedAfter) >= 0;
        }
        return displayedDelta(storedAfter, storedBefore) >= 0;
    }

    /**
     * Unworked soil is 0. A hoe does not snap to its target; it moves
     * {@link #hoeWorkStep(int, int)} points toward {@link #hoeSoilModifier(int)},
     * and will not overshoot.
     */
    public static int afterHoeWork(int current, int hoeQuality) {
        return afterHoeWork(current, (double) hoeQuality);
    }

    public static int afterHoeWork(int current, double hoeQuality) {
        int target = hoeSoilModifier(hoeQuality);
        return stepToward(current, target, hoeWorkStep(current, target));
    }

    /**
     * Improving (stored drops) uses {@link #HOE_WORK_STEP}. Getting worse uses
     * 1/10 of the gap to the target, clamped to
     * {@link #HOE_WORK_STEP_WORSE_MIN}–{@link #HOE_WORK_STEP_WORSE_MAX}.
     */
    public static int hoeWorkStep(int current, int target) {
        if (target <= current) {
            return HOE_WORK_STEP;
        }
        int tenth = (int) Math.round((target - current) / 10.0);
        return Math.clamp(tenth, HOE_WORK_STEP_WORSE_MIN, HOE_WORK_STEP_WORSE_MAX);
    }

    /**
     * Water sources within range. Counts up to {@link #FIRST_TILL_WATER_PEAK}, then each extra
     * source subtracts one from that peak, and the result does not go below 0.
     */
    public static int waterSourceScore(int sources) {
        int count = Math.max(0, sources);
        if (count <= FIRST_TILL_WATER_PEAK) {
            return count;
        }
        int over = count - FIRST_TILL_WATER_PEAK;
        return Math.max(0, FIRST_TILL_WATER_PEAK - over);
    }

    /**
     * Stored modifier on first till. Shown value is the negation: water score, minus 1d10,
     * plus {@link #FIRST_TILL_HOE_BONUS_PER_QUALITY} per hoe quality point.
     */
    public static int firstTillModifier(int d10, int waterSources, int hoeQuality) {
        int roll = Math.clamp(d10, 1, FIRST_TILL_DIE);
        int hoe = Math.max(0, hoeQuality) * FIRST_TILL_HOE_BONUS_PER_QUALITY;
        return roll - waterSourceScore(waterSources) - hoe;
    }

    /** Let it grow: stored modifier drops by {@link #HOE_WORK_STEP} (shown value rises by 3). */
    public static int afterGrowWork(int current) {
        return current - HOE_WORK_STEP;
    }

    /** Bone meal on a plant: stored modifier drops by {@link #BONE_MEAL_SOIL_IMPROVE} (shown value rises by 5). */
    public static int afterBoneMeal(int current) {
        return current - BONE_MEAL_SOIL_IMPROVE;
    }

    public static int stepToward(int current, int target, int step) {
        int max = Math.max(0, step);
        int delta = target - current;
        if (delta > max) {
            return current + max;
        }
        if (delta < -max) {
            return current - max;
        }
        return target;
    }

    public static int clampLossChance(int chance) {
        return Math.clamp(chance, 0, 100);
    }

    public static int lossChance(double seasonalLoss, int soilModifier) {
        return clampLossChance((int) Math.round(seasonalLoss) + soilModifier);
    }

    /**
     * Fail chance for glow-berry bone meal, as a percent. This is the crop loss rate
     * rounded, with no soil modifier. 0 never fails. 100 always fails.
     */
    public static int glowBerryFruitFailPercent(double cropLossPercent) {
        return clampLossChance((int) Math.round(cropLossPercent));
    }

    /**
     * True when this bone meal produces no glow berries. {@code roll} is 0–99.
     * A roll under {@code failPercent} fails.
     */
    public static boolean glowBerryBonemealFails(int failPercent, int roll) {
        int chance = clampLossChance(failPercent);
        if (chance <= 0) {
            return false;
        }
        if (chance >= 100) {
            return true;
        }
        return Math.floorMod(roll, 100) < chance;
    }

    /**
     * Ticks left before this segment accepts bone meal again.
     * {@code lastUse} below 0 means it has not been used. Time that runs backward is ready.
     */
    public static int glowBerryMealRemaining(long now, long lastUse) {
        if (lastUse < 0L) {
            return 0;
        }
        long elapsed = now - lastUse;
        if (elapsed < 0L || elapsed >= GLOW_BERRY_MEAL_COOLDOWN_TICKS) {
            return 0;
        }
        long left = GLOW_BERRY_MEAL_COOLDOWN_TICKS - elapsed;
        if (left > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) left;
    }

    /** Remaining time rounded up to the next second, such as {@code 3m}, {@code 2m 15s}, or {@code 45s}. */
    public static String glowBerryMealLabel(int remainingTicks) {
        int seconds = Math.max(1, (int) Math.ceil(Math.max(0, remainingTicks) / 20.0));
        int minutes = seconds / 60;
        int rest = seconds % 60;
        if (minutes <= 0) {
            return rest + "s";
        }
        if (rest == 0) {
            return minutes + "m";
        }
        return minutes + "m " + rest + "s";
    }

    public static boolean rollLoss(int chance, Random random) {
        int clamped = clampLossChance(chance);
        if (clamped <= 0) {
            return false;
        }
        if (clamped >= 100) {
            return true;
        }
        return random.nextInt(100) < clamped;
    }

    /** True when a 1-high cane at max age would place a second segment. */
    public static boolean sugarCaneGrowsSecondSegment(int age, boolean airAbove, boolean belowIsCane) {
        return age == SUGAR_CANE_GROW_AGE && airAbove && !belowIsCane;
    }

    /** Positive stored modifiers are a crop-loss penalty (shown negated). */
    public static boolean modifierIsPenalty(int stored) {
        return stored > 0;
    }

    /** Shown to the player: positive is good. */
    public static int displayedModifier(int stored) {
        return -stored;
    }

    /** Displayed change: stored −18 then hand +5 → stored −13 is shown 13 with −5. */
    public static int displayedDelta(int storedAfter, int storedBefore) {
        return displayedModifier(storedAfter) - displayedModifier(storedBefore);
    }

    public static String percentLabel(int displayed) {
        return displayed + "%";
    }

    public static int soilLookColor(int displayed) {
        return displayed < 0 ? SOIL_LOOK_COLOR_BAD : SOIL_LOOK_COLOR_GOOD;
    }

    /** Empty hand, hoes, bone meal, and plantable seeds/seed-crops. */
    public static boolean showsSoilLook(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return true;
        }
        String path = itemId;
        int slash = itemId.indexOf(':');
        if (slash >= 0) {
            path = itemId.substring(slash + 1);
        }
        if ("bone_meal".equals(path) || path.endsWith("_hoe") || "hoe".equals(path)) {
            return true;
        }
        return switch (path) {
            case "wheat_seeds",
                    "pumpkin_seeds",
                    "melon_seeds",
                    "beetroot_seeds",
                    "torchflower_seeds",
                    "pitcher_pod",
                    "potato",
                    "carrot",
                    "nether_wart",
                    "cocoa_beans",
                    "sugar_cane" ->
                true;
            default -> false;
        };
    }

    public static String signedPercentLabel(int displayed) {
        if (displayed > 0) {
            return "+" + displayed + "%";
        }
        return displayed + "%";
    }

    public static String modifierLabel(int stored) {
        int shown = displayedModifier(stored);
        if (shown > 0) {
            return "+" + shown;
        }
        return Integer.toString(shown);
    }

    /** Current shown modifier and, in parentheses, how much it just changed. */
    public static String modifierChangeLabel(int storedAfter, int storedBefore) {
        return percentLabel(displayedModifier(storedAfter))
                + " ("
                + signedPercentLabel(displayedDelta(storedAfter, storedBefore))
                + ")";
    }
}
