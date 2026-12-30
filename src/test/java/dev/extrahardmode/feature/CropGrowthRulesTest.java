package dev.extrahardmode.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

class CropGrowthRulesTest {
    @Test
    void vanillaDurationAlwaysAllowsTheTick() {
        Random random = new Random(1L);
        for (int i = 0; i < 20; i++) {
            assertTrue(CropGrowthRules.allowVanillaRandomTick(100, random));
            assertEquals(0, CropGrowthRules.extraRandomTicks(100, random));
        }
    }

    @Test
    void tripleDurationIsOneInThree() {
        Random random = new Random(2L);
        int allowed = 0;
        for (int i = 0; i < 3000; i++) {
            if (CropGrowthRules.allowVanillaRandomTick(300, random)) {
                allowed++;
            }
        }
        assertTrue(allowed > 800 && allowed < 1200, "got " + allowed);
        assertEquals(0, CropGrowthRules.extraRandomTicks(300, new Random(3L)));
    }

    @Test
    void halfDurationAddsOneExtraPass() {
        assertTrue(CropGrowthRules.allowVanillaRandomTick(50, new Random(4L)));
        assertEquals(1, CropGrowthRules.extraRandomTicks(50, new Random(4L)));
    }

    @Test
    void zeroDurationIsTreatedAsAtLeastOne() {
        assertEquals(1, CropGrowthRules.clampDurationPercent(0));
        assertTrue(CropGrowthRules.allowVanillaRandomTick(0, new Random(0L)));
    }

    @Test
    void sugarCaneDurationIsTenTimesVanilla() {
        assertEquals(1000, CropGrowthRules.SUGAR_CANE_DURATION_PERCENT);
        Random random = new Random(5L);
        int allowed = 0;
        for (int i = 0; i < 10_000; i++) {
            if (CropGrowthRules.allowVanillaRandomTick(CropGrowthRules.SUGAR_CANE_DURATION_PERCENT, random)) {
                allowed++;
            }
        }
        assertTrue(allowed > 800 && allowed < 1200, "got " + allowed);
    }

    @Test
    void cocoaDurationIsTwentyTimesVanilla() {
        assertEquals(2000, CropGrowthRules.COCOA_DURATION_PERCENT);
        Random random = new Random(7L);
        int allowed = 0;
        for (int i = 0; i < 20_000; i++) {
            if (CropGrowthRules.allowVanillaRandomTick(CropGrowthRules.COCOA_DURATION_PERCENT, random)) {
                allowed++;
            }
        }
        assertTrue(allowed > 800 && allowed < 1200, "got " + allowed);
    }

    @Test
    void ripeCocoaDropsOneOrTwoAndAHoeMayAddOne() {
        assertEquals(1, CropGrowthRules.ripeCocoaBeans(0, false, 30, 0));
        assertEquals(2, CropGrowthRules.ripeCocoaBeans(1, false, 30, 0));
        assertEquals(2, CropGrowthRules.ripeCocoaBeans(0, true, 10, 9));
        assertEquals(1, CropGrowthRules.ripeCocoaBeans(0, true, 10, 10));
        assertEquals(3, CropGrowthRules.ripeCocoaBeans(1, true, 30, 29));
        assertEquals(2, CropGrowthRules.ripeCocoaBeans(1, true, 0, 0));
        assertEquals(0, CropGrowthRules.cocoaHoeQuality("minecraft:iron_hoe", 0));
        assertEquals(0, CropGrowthRules.cocoaHoeQuality("minecraft:wooden_hoe", 0));
        assertEquals(0, CropGrowthRules.cocoaHoeQuality("minecraft:stone_hoe", 0));
        assertEquals(0, CropGrowthRules.cocoaHoeQuality("minecraft:copper_hoe", 0));
        assertEquals(10, CropGrowthRules.cocoaHoeQuality("minecraft:diamond_hoe", 0));
        assertEquals(20, CropGrowthRules.cocoaHoeQuality("minecraft:golden_hoe", 0));
        assertEquals(30, CropGrowthRules.cocoaHoeQuality("minecraft:netherite_hoe", 0));
        assertEquals(12, CropGrowthRules.cocoaHoeQuality("minecraft:diamond_hoe", 1));
        assertEquals(40, CropGrowthRules.cocoaHoeQuality("minecraft:netherite_hoe", 5));
        assertEquals(4, CropGrowthRules.cocoaHoeQuality("minecraft:iron_hoe", 2));
        assertFalse(CropGrowthRules.cocoaHoeAddsBean(0, 0));
        assertTrue(CropGrowthRules.cocoaHoeAddsBean(0, 1));
        assertFalse(CropGrowthRules.cocoaHoeAddsBean(10, 10));
        assertEquals(0, CropGrowthRules.cocoaTreeModifier(0, 0));
        assertEquals(2, CropGrowthRules.cocoaTreeModifier(0, 1));
        assertEquals(20, CropGrowthRules.cocoaTreeModifier(0, 10));
        assertEquals(20, CropGrowthRules.cocoaTreeModifier(0, 11));
        assertEquals(-2, CropGrowthRules.cocoaTreeModifier(1, 0));
        assertEquals(0, CropGrowthRules.cocoaTreeModifier(1, 1));
        assertEquals(14, CropGrowthRules.cocoaTreeModifier(3, 10));
        assertEquals(4, CropGrowthRules.cocoaTreeModifier(-3, 2));
        assertEquals(2, CropGrowthRules.ripeCocoaBeans(0, true, 10, 29, 20));
        assertEquals(1, CropGrowthRules.ripeCocoaBeans(0, true, 10, 30, 20));
        assertEquals(2, CropGrowthRules.ripeCocoaBeans(0, false, 30, 19, 20));
        assertEquals(1, CropGrowthRules.ripeCocoaBeans(0, false, 0, 0, 0));
        assertEquals(1, CropGrowthRules.ripeCocoaBeans(0, true, 10, 0, -10));
        assertEquals(2, CropGrowthRules.ripeCocoaBeans(1, true, 10, 0, -10));
    }

    @Test
    void berryBushDurationIsTwentyTimesVanilla() {
        assertEquals(2000, CropGrowthRules.BERRY_BUSH_DURATION_PERCENT);
        Random random = new Random(9L);
        int allowed = 0;
        for (int i = 0; i < 20_000; i++) {
            if (CropGrowthRules.allowVanillaRandomTick(CropGrowthRules.BERRY_BUSH_DURATION_PERCENT, random)) {
                allowed++;
            }
        }
        assertTrue(allowed > 800 && allowed < 1200, "got " + allowed);
    }

    @Test
    void glowBerryBonemealFailsAtTheCropLossPercent() {
        assertEquals(0, CropGrowthRules.glowBerryFruitFailPercent(0.0));
        assertEquals(13, CropGrowthRules.glowBerryFruitFailPercent(12.5));
        assertEquals(25, CropGrowthRules.glowBerryFruitFailPercent(25.0));
        assertEquals(100, CropGrowthRules.glowBerryFruitFailPercent(100.0));
        assertEquals(100, CropGrowthRules.glowBerryFruitFailPercent(140.0));
        assertFalse(CropGrowthRules.glowBerryBonemealFails(0, 0));
        assertTrue(CropGrowthRules.glowBerryBonemealFails(100, 99));
        assertTrue(CropGrowthRules.glowBerryBonemealFails(25, 0));
        assertTrue(CropGrowthRules.glowBerryBonemealFails(25, 24));
        assertFalse(CropGrowthRules.glowBerryBonemealFails(25, 25));
        assertFalse(CropGrowthRules.glowBerryBonemealFails(25, 99));
        assertEquals(20 * 60 * 3, CropGrowthRules.GLOW_BERRY_MEAL_COOLDOWN_TICKS);
        assertEquals(0, CropGrowthRules.glowBerryMealRemaining(100, -1));
        assertEquals(3600, CropGrowthRules.glowBerryMealRemaining(0, 0));
        assertEquals(1, CropGrowthRules.glowBerryMealRemaining(3599, 0));
        assertEquals(0, CropGrowthRules.glowBerryMealRemaining(3600, 0));
        assertEquals(0, CropGrowthRules.glowBerryMealRemaining(10, 20));
        assertEquals("3m", CropGrowthRules.glowBerryMealLabel(3600));
        assertEquals("3m", CropGrowthRules.glowBerryMealLabel(3581));
        assertEquals("2m 59s", CropGrowthRules.glowBerryMealLabel(3580));
        assertEquals("2m 15s", CropGrowthRules.glowBerryMealLabel(20 * 135));
        assertEquals("45s", CropGrowthRules.glowBerryMealLabel(20 * 45));
        assertEquals("1s", CropGrowthRules.glowBerryMealLabel(1));
        assertEquals("1s", CropGrowthRules.glowBerryMealLabel(20));
        assertEquals("2s", CropGrowthRules.glowBerryMealLabel(21));
    }

    @Test
    void unripeNetherWartDropsNothing() {
        assertEquals(3, CropGrowthRules.NETHER_WART_RIPE_AGE);
        assertFalse(CropGrowthRules.netherWartKeepsDrop(0, CropGrowthRules.NETHER_WART_RIPE_AGE));
        assertFalse(CropGrowthRules.netherWartKeepsDrop(1, CropGrowthRules.NETHER_WART_RIPE_AGE));
        assertFalse(CropGrowthRules.netherWartKeepsDrop(2, CropGrowthRules.NETHER_WART_RIPE_AGE));
        assertTrue(CropGrowthRules.netherWartKeepsDrop(3, CropGrowthRules.NETHER_WART_RIPE_AGE));
    }

    @Test
    void soulSandReleasesWhenTheRollBeatsCropLoss() {
        assertTrue(CropGrowthRules.soulSandReleases(0.0, 1));
        assertTrue(CropGrowthRules.soulSandReleases(0.0, 100));
        assertFalse(CropGrowthRules.soulSandReleases(25.0, 25));
        assertTrue(CropGrowthRules.soulSandReleases(25.0, 26));
        assertFalse(CropGrowthRules.soulSandReleases(75.0, 75));
        assertTrue(CropGrowthRules.soulSandReleases(75.0, 76));
        assertFalse(CropGrowthRules.soulSandReleases(100.0, 100));
        assertTrue(CropGrowthRules.soulSandReleases(99.0, 100));
        assertFalse(CropGrowthRules.soulSandReleases(0.0, 0));
        assertFalse(CropGrowthRules.soulSandReleases(0.0, 101));
        assertFalse(CropGrowthRules.soulSandReleases(Double.NaN, 50));
    }

    @Test
    void netherWartDurationIsTwentyTimesVanilla() {
        assertEquals(2000, CropGrowthRules.NETHER_WART_DURATION_PERCENT);
        Random random = new Random(6L);
        int allowed = 0;
        for (int i = 0; i < 20_000; i++) {
            if (CropGrowthRules.allowVanillaRandomTick(CropGrowthRules.NETHER_WART_DURATION_PERCENT, random)) {
                allowed++;
            }
        }
        assertTrue(allowed > 800 && allowed < 1200, "got " + allowed);
    }

    @Test
    void treeDurationIsTenTimesVanilla() {
        assertEquals(1000, CropGrowthRules.TREE_DURATION_PERCENT);
        Random random = new Random(8L);
        int allowed = 0;
        for (int i = 0; i < 10_000; i++) {
            if (CropGrowthRules.allowVanillaRandomTick(CropGrowthRules.TREE_DURATION_PERCENT, random)) {
                allowed++;
            }
        }
        assertTrue(allowed > 800 && allowed < 1200, "got " + allowed);
    }

    @Test
    void saplingDropsKeepHalfOnAverage() {
        assertEquals(50, CropGrowthRules.SAPLING_DROP_KEEP_PERCENT);
        assertEquals(0, CropGrowthRules.scaledDropCount(0, 50, new Random(1L)));
        assertEquals(1, CropGrowthRules.scaledDropCount(2, 50, new Random(1L)));
        assertEquals(2, CropGrowthRules.scaledDropCount(2, 100, new Random(1L)));
        assertEquals(0, CropGrowthRules.scaledDropCount(5, 0, new Random(1L)));
        Random random = new Random(9L);
        int kept = 0;
        for (int i = 0; i < 10_000; i++) {
            kept += CropGrowthRules.scaledDropCount(1, 50, random);
        }
        assertTrue(kept > 4500 && kept < 5500, "got " + kept);
    }

    @Test
    void saplingsFailAtTwiceTheCropLossRate() {
        assertEquals(2, CropGrowthRules.SAPLING_WITHHOLD_PER_LOSS);
        assertEquals(0, CropGrowthRules.saplingWithholdPercent(0.0));
        assertEquals(0, CropGrowthRules.saplingWithholdPercent(-4.0));
        assertEquals(50, CropGrowthRules.saplingWithholdPercent(25.0));
        assertEquals(25, CropGrowthRules.saplingWithholdPercent(12.5));
        assertEquals(100, CropGrowthRules.saplingWithholdPercent(50.0));
        assertEquals(100, CropGrowthRules.saplingWithholdPercent(75.0));
        assertEquals(4, CropGrowthRules.saplingsAfterCropLoss(4, 0.0, new Random(1L)));
        assertEquals(0, CropGrowthRules.saplingsAfterCropLoss(5, 50.0, new Random(1L)));
        assertEquals(0, CropGrowthRules.saplingsAfterCropLoss(3, 80.0, new Random(1L)));
        Random random = new Random(11L);
        int kept = 0;
        for (int i = 0; i < 10_000; i++) {
            kept += CropGrowthRules.saplingsAfterCropLoss(1, 25.0, random);
        }
        assertTrue(kept > 4500 && kept < 5500, "got " + kept);
    }

    @Test
    void stemFruitDurationIsTenTimesVanilla() {
        assertEquals(1000, CropGrowthRules.STEM_FRUIT_DURATION_PERCENT);
        Random random = new Random(6L);
        int allowed = 0;
        for (int i = 0; i < 10_000; i++) {
            if (CropGrowthRules.allowVanillaRandomTick(CropGrowthRules.STEM_FRUIT_DURATION_PERCENT, random)) {
                allowed++;
            }
        }
        assertTrue(allowed > 800 && allowed < 1200, "got " + allowed);
    }

    @Test
    void stemVineWeedChanceStartsAtZeroAndRisesFivePercentPerFruit() {
        assertEquals(0, CropGrowthRules.stemVineDeathChancePercent(0));
        assertEquals(5, CropGrowthRules.stemVineDeathChancePercent(1));
        assertEquals(10, CropGrowthRules.stemVineDeathChancePercent(2));
        assertEquals(100, CropGrowthRules.stemVineDeathChancePercent(20));
        assertEquals(100, CropGrowthRules.stemVineDeathChancePercent(21));
        assertFalse(CropGrowthRules.stemVineDies(0, new Random(1L)));
        assertTrue(CropGrowthRules.stemVineDies(20, new Random(1L)));
        Random random = new Random(7L);
        int died = 0;
        for (int i = 0; i < 10_000; i++) {
            if (CropGrowthRules.stemVineDies(1, random)) {
                died++;
            }
        }
        assertTrue(died > 350 && died < 650, "got " + died);
    }

    @Test
    void pumpkinAndMelonVinesDropNoSeeds() {
        assertTrue(CropGrowthRules.isStemSeedItemId("minecraft:melon_seeds"));
        assertTrue(CropGrowthRules.isStemSeedItemId("minecraft:pumpkin_seeds"));
        assertFalse(CropGrowthRules.isStemSeedItemId("minecraft:wheat_seeds"));
        assertFalse(CropGrowthRules.isStemSeedItemId("minecraft:pumpkin"));
        assertFalse(CropGrowthRules.isStemSeedItemId(null));
    }

    @Test
    void seasonalLossRisesFromTheMinimumToTheMaximum() {
        assertEquals(25, CropGrowthRules.DEFAULT_MIN_CROP_LOSS);
        assertEquals(75, CropGrowthRules.DEFAULT_MAX_CROP_LOSS);
        assertEquals(1.0, CropGrowthRules.SEASON_STEP_PERCENT, 1e-9);
        assertEquals(0L, CropGrowthRules.dayIndex(0));
        assertEquals(0L, CropGrowthRules.dayIndex(23999));
        assertEquals(1L, CropGrowthRules.dayIndex(24000));
        assertEquals(25.0, CropGrowthRules.seasonalLossRate(25, 0), 1e-9);
        assertEquals(26.0, CropGrowthRules.seasonalLossRate(25, 1), 1e-9);
        assertEquals(75.0, CropGrowthRules.seasonalLossRate(25, 50), 1e-9);
        assertEquals(74.0, CropGrowthRules.seasonalLossRate(25, 51), 1e-9);
        assertEquals(26.0, CropGrowthRules.seasonalLossRate(25, 99), 1e-9);
        assertEquals(25.0, CropGrowthRules.seasonalLossRate(25, 100), 1e-9);
        assertEquals(75.0, CropGrowthRules.seasonalLossRate(40, 50, true), 1e-9);
        assertEquals(40.0, CropGrowthRules.seasonalLossRate(40, 50, false), 1e-9);
        assertEquals(0.0, CropGrowthRules.seasonalLossRate(0, 40, false), 1e-9);
        assertEquals(25.0, CropGrowthRules.seasonalLossRate(0, 0, true, 25, 75), 1e-9);
        assertEquals(10.0, CropGrowthRules.seasonalLossRate(25, 0, true, 10, 40), 1e-9);
        assertEquals(40.0, CropGrowthRules.seasonalLossRate(25, 30, true, 10, 40), 1e-9);
        assertEquals(39.0, CropGrowthRules.seasonalLossRate(25, 31, true, 10, 40), 1e-9);
        assertEquals(10.0, CropGrowthRules.seasonalLossRate(25, 60, true, 10, 40), 1e-9);
        assertEquals(25.0, CropGrowthRules.seasonalLossRate(25, 0, true, 75, 25), 1e-9);
        assertEquals(40.0, CropGrowthRules.seasonalLossRate(25, 10, true, 40, 40), 1e-9);
        assertEquals(0.0, CropGrowthRules.seasonalLossRate(25, 0, true, -10, 250), 1e-9);
        assertEquals(100.0, CropGrowthRules.seasonalLossRate(25, 100, true, -10, 250), 1e-9);
        assertEquals("26", CropGrowthRules.lossRateLabel(26.0));
        assertEquals("12.5", CropGrowthRules.lossRateLabel(12.5));
        assertEquals(60.0, CropGrowthRules.BEE_INACTIVE_LOSS_RATE, 1e-9);
        assertFalse(CropGrowthRules.beesInactive(60.0));
        assertTrue(CropGrowthRules.beesInactive(61.0));
        assertFalse(CropGrowthRules.beesInactive(CropGrowthRules.seasonalLossRate(25, 35)));
        assertTrue(CropGrowthRules.beesInactive(CropGrowthRules.seasonalLossRate(25, 36)));
        assertTrue(CropGrowthRules.beesInactive(CropGrowthRules.seasonalLossRate(25, 50)));
        assertTrue(CropGrowthRules.beesInactive(CropGrowthRules.seasonalLossRate(25, 64)));
        assertFalse(CropGrowthRules.beesInactive(CropGrowthRules.seasonalLossRate(25, 65)));
    }

    @Test
    void legacySeasonStillFallsToHalfThenRisesToTriple() {
        assertEquals(3, CropGrowthRules.SEASON_MAX_MULTIPLIER);
        assertEquals(25.0, CropGrowthRules.legacySeasonalLossRate(25, 0, true), 1e-9);
        assertEquals(13.0, CropGrowthRules.legacySeasonalLossRate(25, 12, true), 1e-9);
        assertEquals(75.0, CropGrowthRules.legacySeasonalLossRate(25, 12 + 62, true), 1e-9);
        assertEquals(25.0, CropGrowthRules.legacySeasonalLossRate(25, 74, false), 1e-9);
    }

    @Test
    void seasonalMeatReduceScalesWithLoss() {
        assertEquals(0, CropGrowthRules.largeAnimalMeatReduce(25.0));
        assertEquals(0, CropGrowthRules.largeAnimalMeatReduce(35.0));
        assertEquals(1, CropGrowthRules.largeAnimalMeatReduce(36.0));
        assertEquals(1, CropGrowthRules.largeAnimalMeatReduce(60.0));
        assertEquals(2, CropGrowthRules.largeAnimalMeatReduce(61.0));
        assertEquals(0, CropGrowthRules.chickenMeatReduce(60.0));
        assertEquals(1, CropGrowthRules.chickenMeatReduce(61.0));
        assertEquals(0, CropGrowthRules.MEAT_DROP_MIN);
        assertEquals(0, CropGrowthRules.reducedMeatCount(0, 2));
        assertEquals(0, CropGrowthRules.reducedMeatCount(1, 1));
        assertEquals(0, CropGrowthRules.reducedMeatCount(1, 2));
        assertEquals(0, CropGrowthRules.reducedMeatCount(2, 2));
        assertEquals(2, CropGrowthRules.reducedMeatCount(3, 1));
        int[] stacks = {1, 3};
        CropGrowthRules.reduceStackCounts(stacks, 2);
        assertEquals(1, stacks[0]);
        assertEquals(1, stacks[1]);
        int[] one = {1};
        CropGrowthRules.reduceStackCounts(one, 2);
        assertEquals(0, one[0]);
    }

    @Test
    void seasonalDurationMatchesLossRatio() {
        assertEquals(300, CropGrowthRules.seasonalDurationPercent(300, 25, 0, 25, 75));
        assertEquals(312, CropGrowthRules.seasonalDurationPercent(300, 25, 1, 25, 75));
        assertEquals(900, CropGrowthRules.seasonalDurationPercent(300, 25, 50, 25, 75));
        assertEquals(1000, CropGrowthRules.seasonalDurationPercent(1000, 25, 0, 25, 75));
        assertEquals(3000, CropGrowthRules.seasonalDurationPercent(1000, 25, 50, 25, 75));
        assertEquals(300, CropGrowthRules.durationPercent(300, 25, 25, 0));
        assertEquals(420, CropGrowthRules.durationPercent(300, 25, 25, 10));
        assertEquals(120, CropGrowthRules.durationPercent(300, 25, 25, -15));
        assertEquals(156, CropGrowthRules.durationPercent(300, 25, 13, 0));
        assertEquals(300, CropGrowthRules.durationPercent(300, 25, 13, 12));
        assertEquals(100, CropGrowthRules.MIN_DURATION_PERCENT);
        assertEquals(100, CropGrowthRules.durationPercent(300, 25, 25, -20));
        assertEquals(100, CropGrowthRules.durationPercent(300, 25, 25, -100));
        assertEquals(100, CropGrowthRules.durationPercent(300, 25, 15, -35));
        assertEquals(100, CropGrowthRules.durationPercent(300, 25, 15, -15));
    }

    @Test
    void composterReadyWaitIsTwoHundredTimesVanilla() {
        assertEquals(20, CropGrowthRules.VANILLA_COMPOSTER_READY_DELAY);
        assertEquals(200, CropGrowthRules.COMPOSTER_SPEED_DIVISOR);
        assertEquals(4000, CropGrowthRules.composterReadyDelay(20));
        assertEquals(200, CropGrowthRules.composterReadyDelay(1));
    }

    @Test
    void hoeSoilModifierUsesLetItGrowQuality() {
        assertEquals(10, CropGrowthRules.hoeSoilModifier(0));
        assertEquals(5, CropGrowthRules.hoeSoilModifier(1));
        assertEquals(0, CropGrowthRules.hoeSoilModifier(2));
        assertEquals(-10, CropGrowthRules.hoeSoilModifier(3));
        assertEquals(-20, CropGrowthRules.hoeSoilModifier(4));
        assertEquals(-30, CropGrowthRules.hoeSoilModifier(5));
        assertEquals(2, CropGrowthRules.HOE_SOIL_GOOD_FACTOR);
        assertEquals(10, CropGrowthRules.hoeSoilModifier(AbilityRules.growHoeBonus("minecraft:wooden_hoe")));
        assertEquals(-10, CropGrowthRules.hoeSoilModifier(AbilityRules.growHoeBonus("minecraft:diamond_hoe")));
        assertEquals(-20, CropGrowthRules.hoeSoilModifier(AbilityRules.growHoeBonus("minecraft:golden_hoe")));
        assertTrue(CropGrowthRules.chargeHoeForInstantHarvest(true, 0.0F));
        assertFalse(CropGrowthRules.chargeHoeForInstantHarvest(true, 0.2F));
        assertFalse(CropGrowthRules.chargeHoeForInstantHarvest(false, 0.0F));
        assertEquals(1, CropGrowthRules.HOE_INSTANT_HARVEST_DAMAGE);
        assertEquals(-30, CropGrowthRules.hoeSoilModifier(AbilityRules.growHoeBonus("minecraft:netherite_hoe")));
        assertEquals(0.25, CropGrowthRules.EFFICIENCY_TARGET_QUALITY_PER_LEVEL, 0.0);
        assertEquals(0.0, CropGrowthRules.targetHoeQuality(0, 0), 0.0);
        assertEquals(0.25, CropGrowthRules.targetHoeQuality(0, 1), 0.0);
        assertEquals(5.0, CropGrowthRules.targetHoeQuality(5, 0), 0.0);
        assertEquals(6.25, CropGrowthRules.targetHoeQuality(5, 5), 0.0);
        assertEquals(0.0, CropGrowthRules.targetHoeQuality(-3, -1), 0.0);
        assertEquals(9, CropGrowthRules.hoeSoilModifier(CropGrowthRules.targetHoeQuality(0, 1)));
        assertEquals(4, CropGrowthRules.hoeSoilModifier(CropGrowthRules.targetHoeQuality(0, 5)));
        assertEquals(-32, CropGrowthRules.hoeSoilModifier(CropGrowthRules.targetHoeQuality(5, 1)));
        assertEquals(10, CropGrowthRules.afterHandHarvest(5));
        assertEquals(-10, CropGrowthRules.afterHandHarvest(-15));
        assertEquals(5, CropGrowthRules.HAND_HARVEST_SOIL_INCREASE);
        assertEquals("-10", CropGrowthRules.modifierLabel(10));
        assertEquals("0", CropGrowthRules.modifierLabel(0));
        assertEquals("+15", CropGrowthRules.modifierLabel(-15));
        assertEquals(15, CropGrowthRules.displayedModifier(-15));
        assertEquals(-13, CropGrowthRules.afterHandHarvest(-18));
        assertEquals(-5, CropGrowthRules.displayedDelta(-13, -18));
        assertEquals("13%", CropGrowthRules.percentLabel(13));
        assertTrue(CropGrowthRules.showsSoilLook(""));
        assertTrue(CropGrowthRules.showsSoilLook(null));
        assertTrue(CropGrowthRules.showsSoilLook("minecraft:wooden_hoe"));
        assertTrue(CropGrowthRules.showsSoilLook("minecraft:bone_meal"));
        assertTrue(CropGrowthRules.showsSoilLook("minecraft:wheat_seeds"));
        assertTrue(CropGrowthRules.showsSoilLook("minecraft:potato"));
        assertTrue(CropGrowthRules.showsSoilLook("minecraft:carrot"));
        assertTrue(CropGrowthRules.showsSoilLook("minecraft:nether_wart"));
        assertFalse(CropGrowthRules.showsSoilLook("minecraft:stick"));
        assertFalse(CropGrowthRules.showsSoilLook("minecraft:diamond"));
        assertEquals(CropGrowthRules.SOIL_LOOK_COLOR_GOOD, CropGrowthRules.soilLookColor(13));
        assertEquals(CropGrowthRules.SOIL_LOOK_COLOR_GOOD, CropGrowthRules.soilLookColor(0));
        assertEquals(CropGrowthRules.SOIL_LOOK_COLOR_BAD, CropGrowthRules.soilLookColor(-1));
        assertEquals(CropGrowthRules.SOIL_LOOK_COLOR_BAD, CropGrowthRules.soilLookColor(-13));
        assertEquals("-5%", CropGrowthRules.signedPercentLabel(-5));
        assertEquals("+5%", CropGrowthRules.signedPercentLabel(5));
        assertEquals("0%", CropGrowthRules.signedPercentLabel(0));
        assertEquals(5, CropGrowthRules.SAME_CROP_REPLANT_INCREASE);
        assertEquals(-13, CropGrowthRules.afterSameCropReplant(-18));
        assertTrue(CropGrowthRules.isSameCrop("minecraft:wheat", "minecraft:wheat"));
        assertFalse(CropGrowthRules.isSameCrop("minecraft:wheat", "minecraft:carrots"));
        assertFalse(CropGrowthRules.isSameCrop(null, "minecraft:wheat"));
        assertFalse(CropGrowthRules.isSameCrop("minecraft:wheat", ""));
        assertTrue(CropGrowthRules.modifierChangeIsGood(0, null));
        assertTrue(CropGrowthRules.modifierChangeIsGood(-5, null));
        assertFalse(CropGrowthRules.modifierChangeIsGood(5, null));
        assertTrue(CropGrowthRules.modifierChangeIsGood(-3, 0));
        assertTrue(CropGrowthRules.modifierChangeIsGood(5, 5));
        assertFalse(CropGrowthRules.modifierChangeIsGood(-13, -18));
        assertEquals("13% (-5%)", CropGrowthRules.modifierChangeLabel(-13, -18));
        assertEquals("3% (+3%)", CropGrowthRules.modifierChangeLabel(-3, 0));
        assertEquals("-5% (-5%)", CropGrowthRules.modifierChangeLabel(5, 0));
        assertEquals("0% (0%)", CropGrowthRules.modifierChangeLabel(0, 0));
        assertTrue(CropGrowthRules.modifierIsPenalty(1));
        assertFalse(CropGrowthRules.modifierIsPenalty(0));
        assertFalse(CropGrowthRules.modifierIsPenalty(-5));
        assertEquals(0, CropGrowthRules.waterSourceScore(0));
        assertEquals(12, CropGrowthRules.waterSourceScore(12));
        assertEquals(30, CropGrowthRules.waterSourceScore(30));
        assertEquals(29, CropGrowthRules.waterSourceScore(31));
        assertEquals(15, CropGrowthRules.waterSourceScore(45));
        assertEquals(0, CropGrowthRules.waterSourceScore(60));
        assertEquals(0, CropGrowthRules.waterSourceScore(100));
        assertEquals(0, CropGrowthRules.waterSourceScore(140));
        assertEquals(0, CropGrowthRules.waterSourceScore(-4));
        assertEquals(7, CropGrowthRules.firstTillModifier(7, 0, 0));
        assertEquals(-3, CropGrowthRules.firstTillModifier(7, 10, 0));
        assertEquals(1 - 20, CropGrowthRules.firstTillModifier(1, 40, 0));
        assertEquals(1, CropGrowthRules.firstTillModifier(0, 0, 0));
        assertEquals(10, CropGrowthRules.firstTillModifier(99, 0, 0));
        assertEquals(7 - 4, CropGrowthRules.firstTillModifier(7, 0, 2));
        assertEquals(1 - 10 - 10, CropGrowthRules.firstTillModifier(1, 50, 5));
        assertEquals(10, CropGrowthRules.firstTillModifier(10, 60, 0));
        assertEquals(30, CropGrowthRules.FIRST_TILL_WATER_PEAK);
        assertEquals(2, CropGrowthRules.FIRST_TILL_HOE_BONUS_PER_QUALITY);
        assertEquals(-3, CropGrowthRules.afterGrowWork(0));
        assertEquals(-8, CropGrowthRules.afterGrowWork(-5));
        assertEquals(7, CropGrowthRules.afterGrowWork(10));
        assertEquals(3, CropGrowthRules.HOE_WORK_STEP);
        assertEquals(-5, CropGrowthRules.afterBoneMeal(0));
        assertEquals(-10, CropGrowthRules.afterBoneMeal(-5));
        assertEquals(5, CropGrowthRules.afterBoneMeal(10));
        assertEquals(5, CropGrowthRules.BONE_MEAL_SOIL_IMPROVE);
        assertEquals(1, CropGrowthRules.HOE_WORK_STEP_WORSE_MIN);
        assertEquals(4, CropGrowthRules.HOE_WORK_STEP_WORSE_MAX);
        assertEquals(1, CropGrowthRules.hoeWorkStep(0, 10));
        assertEquals(1, CropGrowthRules.hoeWorkStep(5, 10));
        assertEquals(3, CropGrowthRules.hoeWorkStep(-20, 10));
        assertEquals(4, CropGrowthRules.hoeWorkStep(-30, 10));
        assertEquals(3, CropGrowthRules.hoeWorkStep(10, 0));
        assertEquals(1, CropGrowthRules.afterHoeWork(0, 0));
        assertEquals(6, CropGrowthRules.afterHoeWork(5, 0));
        assertEquals(10, CropGrowthRules.afterHoeWork(10, 0));
        assertEquals(9, CropGrowthRules.afterHoeWork(8, 0));
        assertEquals(10, CropGrowthRules.afterHoeWork(9, 0));
        assertEquals(-17, CropGrowthRules.afterHoeWork(-20, 0));
        assertEquals(-26, CropGrowthRules.afterHoeWork(-30, 0));
        assertEquals(-3, CropGrowthRules.afterHoeWork(0, 5));
        assertEquals(-8, CropGrowthRules.afterHoeWork(-5, 5));
        assertEquals(-18, CropGrowthRules.afterHoeWork(-15, 5));
        assertEquals(-30, CropGrowthRules.afterHoeWork(-30, 5));
        assertEquals(0, CropGrowthRules.afterHoeWork(0, 2));
        assertEquals(2, CropGrowthRules.afterHoeWork(5, 2));
        assertEquals(-4, CropGrowthRules.afterHoeWork(-5, 2));
        assertEquals(7, CropGrowthRules.afterHoeWork(10, 1));
        assertEquals(1, CropGrowthRules.afterHoeWork(0, 1));
        assertEquals(-12, CropGrowthRules.afterHoeWork(-15, 0));
        assertEquals(0, CropGrowthRules.stepToward(0, 0, 5));
    }

    @Test
    void soilModifierChangesLossChance() {
        assertEquals(35, CropGrowthRules.lossChance(25, 10));
        assertEquals(26, CropGrowthRules.lossChance(51, -25));
        assertEquals(10, CropGrowthRules.lossChance(25, -15));
        assertEquals(0, CropGrowthRules.lossChance(5, -15));
        assertEquals(100, CropGrowthRules.lossChance(90, 20));
        assertEquals(28, CropGrowthRules.lossChance(25.4, 3));
    }

    @Test
    void rollLossRespectsChance() {
        assertFalse(CropGrowthRules.rollLoss(0, new Random(1L)));
        assertTrue(CropGrowthRules.rollLoss(100, new Random(1L)));
        int hits = 0;
        Random random = new Random(2L);
        for (int i = 0; i < 200; i++) {
            if (CropGrowthRules.rollLoss(25, random)) {
                hits++;
            }
        }
        assertTrue(hits > 20 && hits < 80, "25% of 200 should land near 50, was " + hits);
    }

    @Test
    void sugarCaneSecondSegmentIsOneHighAtMaxAge() {
        assertTrue(CropGrowthRules.sugarCaneGrowsSecondSegment(15, true, false));
        assertFalse(CropGrowthRules.sugarCaneGrowsSecondSegment(14, true, false));
        assertFalse(CropGrowthRules.sugarCaneGrowsSecondSegment(15, false, false));
        assertFalse(CropGrowthRules.sugarCaneGrowsSecondSegment(15, true, true));
        assertEquals(15, CropGrowthRules.SUGAR_CANE_GROW_AGE);
    }
}
