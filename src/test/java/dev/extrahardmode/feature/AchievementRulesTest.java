package dev.extrahardmode.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AchievementRulesTest {
    @Test
    void builderTiersUnlockOnce() {
        assertEquals(0, AchievementRules.awardedAfter(0, 255, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(1, AchievementRules.awardedAfter(0, 256, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(2, AchievementRules.awardedAfter(0, 512, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(3, AchievementRules.awardedAfter(0, 1024, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(1, AchievementRules.awardedAfter(1, 256, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(1, AchievementRules.awardedAfter(1, 100, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(2, AchievementRules.awardedAfter(1, 512, AchievementRules.BUILDER_THRESHOLDS));
    }

    @Test
    void colorBlocksAwardOnceAtSixtyFour() {
        for (String id : List.of(
                "minecraft:white_wool",
                "minecraft:blue_wool",
                "minecraft:light_gray_wool",
                "minecraft:orange_carpet",
                "minecraft:black_carpet",
                "minecraft:white_wool_slab",
                "minecraft:light_blue_wool_slab",
                "minecraft:orange_wool_stairs",
                "minecraft:pink_wool_stairs",
                "minecraft:glass",
                "minecraft:tinted_glass",
                "minecraft:glass_pane",
                "minecraft:white_stained_glass",
                "minecraft:light_blue_stained_glass",
                "minecraft:black_stained_glass_pane",
                "minecraft:terracotta",
                "minecraft:white_terracotta",
                "minecraft:orange_glazed_terracotta",
                "minecraft:white_concrete",
                "minecraft:cyan_concrete_powder",
                "minecraft:red_concrete_slab",
                "minecraft:lime_concrete_stairs")) {
            int[] thresholds = AchievementRules.builderThresholds(id);
            assertEquals(AchievementRules.COLOR_BUILDER_THRESHOLDS, thresholds);
            assertEquals(0, AchievementRules.awardedAfter(0, 63, thresholds));
            assertEquals(1, AchievementRules.awardedAfter(0, 64, thresholds));
            assertEquals(1, AchievementRules.awardedAfter(0, 1024, thresholds));
            assertEquals(1, AchievementRules.awardedAfter(1, 1024, thresholds));
            assertEquals(64, AchievementRules.nextTarget(10, thresholds, 0));
            assertEquals(0, AchievementRules.nextTarget(80, thresholds, 1));
        }
        for (String id : List.of(
                "minecraft:oak_planks",
                "minecraft:stone",
                "minecraft:white_bed",
                "minecraft:white_banner",
                "minecraft:white_candle",
                "minecraft:white_shulker_box",
                "minecraft:spyglass",
                "minecraft:emerald_glass",
                "minecraft:badlands_terracotta",
                "minecraft:oak_slab",
                "minecraft:smooth_stone_slab",
                "minecraft:oak_stairs",
                "minecraft:stone_brick_stairs",
                "minecraft:moss_carpet",
                "minecraft:pale_moss_carpet")) {
            assertEquals(AchievementRules.BUILDER_THRESHOLDS, AchievementRules.builderThresholds(id));
        }
        Map<String, Integer> builders = new LinkedHashMap<>();
        builders.put("minecraft:white_wool", 10);
        builders.put("minecraft:red_wool", 40);
        builders.put("minecraft:oak_planks", 200);
        builders.put("minecraft:oak_stairs", 100);
        builders.put("minecraft:white_wool_stairs", 20);
        List<AchievementRules.Progress> closest = AchievementRules.closest(builders, Map.of(), 15);
        assertEquals(64, progress(closest, "minecraft:white_wool").nextTarget());
        assertEquals(64, progress(closest, "minecraft:red_wool").nextTarget());
        assertEquals(64, progress(closest, "minecraft:white_wool_stairs").nextTarget());
        assertEquals(256, progress(closest, "minecraft:oak_planks").nextTarget());
        assertEquals(256, progress(closest, "minecraft:oak_stairs").nextTarget());
        assertEquals(
                64, AchievementRules.lastPlaced("minecraft:white_wool", 20, 0).nextTarget());
        assertEquals(
                64, AchievementRules.lastPlaced("minecraft:orange_carpet", 64, 1).nextTarget());
        assertEquals(null, AchievementRules.achieveLastPlaced("minecraft:orange_carpet", 64, 1));
        assertEquals(null, AchievementRules.achieveLastPlaced("minecraft:orange_carpet", 10, 1));
        assertEquals(null, AchievementRules.achieveLastPlaced("minecraft:white_wool", 80, 0));
        assertEquals(
                64, AchievementRules.achieveLastPlaced("minecraft:red_wool", 63, 0).nextTarget());
        assertTrue(AchievementRules.finishedSingleTier("minecraft:blue_wool", 64, 0));
        assertTrue(AchievementRules.finishedSingleTier("minecraft:blue_wool", 10, 1));
        assertFalse(AchievementRules.finishedSingleTier("minecraft:blue_wool", 63, 0));
        assertFalse(AchievementRules.finishedSingleTier("minecraft:oak_planks", 256, 1));
        Map<String, Integer> finishedWool = new LinkedHashMap<>();
        finishedWool.put("minecraft:white_wool", 80);
        finishedWool.put("minecraft:oak_planks", 200);
        List<AchievementRules.Progress> upcoming = AchievementRules.closest(finishedWool, Map.of(), 15);
        assertEquals(1, upcoming.size());
        assertEquals("minecraft:oak_planks", upcoming.get(0).id());
        assertTrue(AchievementRules.closest(
                        Map.of("minecraft:blue_wool", 64),
                        Map.of(),
                        Map.of("minecraft:blue_wool", 1),
                        Map.of(),
                        15)
                .isEmpty());
    }

    private static AchievementRules.Progress progress(List<AchievementRules.Progress> tracks, String id) {
        return tracks.stream().filter(track -> id.equals(track.id())).findFirst().orElseThrow();
    }

    @Test
    void slayerTiers() {
        assertEquals(0, AchievementRules.awardedAfter(0, 24, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(1, AchievementRules.awardedAfter(0, 25, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(2, AchievementRules.awardedAfter(0, 50, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(2, AchievementRules.awardedAfter(0, 99, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(3, AchievementRules.awardedAfter(0, 100, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(3, AchievementRules.awardedAfter(0, 174, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(4, AchievementRules.awardedAfter(0, 175, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(5, AchievementRules.awardedAfter(0, 275, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(6, AchievementRules.awardedAfter(0, 425, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(6, AchievementRules.awardedAfter(0, 599, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(7, AchievementRules.awardedAfter(0, 600, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(1, AchievementRules.awardedAfter(1, 25, AchievementRules.SLAYER_THRESHOLDS));
    }

    @Test
    void breakDecrementSeventyFivePercentNotBelowZero() {
        assertEquals(0, AchievementRules.maybeDecrement(0, 0, 75));
        assertEquals(4, AchievementRules.maybeDecrement(5, 0, 75));
        assertEquals(5, AchievementRules.maybeDecrement(5, 75, 75));
        assertEquals(4, AchievementRules.maybeDecrement(5, 74, 75));
    }

    @Test
    void manaRegenPerLevelPerMinute() {
        assertEquals(0.0, AchievementRules.regenPerMinute(0, 0.0), 1e-9);
        assertEquals(0.0, AchievementRules.regenPerMinute(0, 5.0, 2.0), 1e-9);
        assertEquals(0.005, AchievementRules.regenPerMinute(1, 0.0), 1e-9);
        assertEquals(0.01, AchievementRules.regenPerMinute(1, 0.0, 2.0), 1e-9);
        assertEquals(0.01, AchievementRules.regenPerMinute(1, 1.0), 1e-9);
        assertEquals(0.025, AchievementRules.regenPerMinute(2, 3.0), 1e-9);
        assertEquals(0.10, AchievementRules.regenPerMinute(20, 0.0), 1e-9);
        assertEquals(0.20, AchievementRules.regenPerMinute(20, 20.0), 1e-9);
        assertEquals(0.40, AchievementRules.regenPerMinute(20, 20.0, 2.0), 1e-9);
        assertEquals(0.015, AchievementRules.regenPerMinute(1, 0.0, 3.0), 1e-9);
        assertEquals(0.0, AchievementRules.regenPerMinute(0, 0.0, 7.0), 1e-9);
        assertEquals(0.5, AchievementRules.addMana(0.0, 2, 0.5), 1e-9);
        assertEquals(1.025, AchievementRules.addMana(0.95, 1, 0.15), 1e-9);
        assertEquals(1.0125, AchievementRules.addMana(1.0, 1, 0.05), 1e-9);
        assertEquals(2.1, AchievementRules.addMana(1.9, 2, 0.5), 1e-9);
        assertEquals(20.9, AchievementRules.addMana(19.9, 2, 4.0), 1e-9);
        assertEquals(20.25, AchievementRules.addMana(20.0, 8, 1.0), 1e-9);
        assertEquals(40.0, AchievementRules.addMana(39.0, 2, 8.0), 1e-9);
        assertEquals(25.0, AchievementRules.clampMana(25.0), 1e-9);
        assertEquals(40.0, AchievementRules.clampMana(50.0), 1e-9);
        assertEquals(40.0, AchievementRules.manaCap(1), 1e-9);
        assertEquals(40.0, AchievementRules.manaCap(40), 1e-9);
        assertEquals(45.0, AchievementRules.manaCap(45), 1e-9);
        assertTrue(AchievementRules.manaFull(40.0, 10));
        assertFalse(AchievementRules.manaFull(39.9, 10));
        assertTrue(AchievementRules.manaFull(45.0, 45));
        assertFalse(AchievementRules.manaFull(44.0, 45));
        assertTrue(AchievementRules.manaReachedLevel(8.0, 8));
        assertFalse(AchievementRules.manaReachedLevel(7.9, 8));
        assertTrue(AchievementRules.manaReachedLevel(40.0, 8));
        assertTrue(AchievementRules.manaReachedLevel(0.0, 0));
        assertFalse(AchievementRules.manaReachedLevel(0.0, 1));
        assertEquals(2.0, AbilityRules.batteryRegenMultiplier(0), 1e-9);
        assertEquals(2.0, AbilityRules.batteryRegenMultiplier(1), 1e-9);
        assertEquals(1.0 + Math.sqrt(2.0), AbilityRules.batteryRegenMultiplier(2), 1e-9);
        assertEquals(1.0 + Math.sqrt(4.5), AbilityRules.batteryRegenMultiplier(4.5), 1e-9);
        assertEquals(1.0, AchievementRules.saturationRegenMultiplier(0.0), 1e-9);
        assertEquals(1.0, AchievementRules.saturationRegenMultiplier(-2.0), 1e-9);
        assertEquals(1.5, AchievementRules.saturationRegenMultiplier(10.0), 1e-9);
        assertEquals(2.0, AchievementRules.saturationRegenMultiplier(20.0), 1e-9);
        assertEquals(2.5, AchievementRules.saturationRegenMultiplier(30.0), 1e-9);
        assertEquals(0.01, AchievementRules.withSaturationRegen(0.01, 0.0), 1e-9);
        assertEquals(0.02, AchievementRules.withSaturationRegen(0.01, 20.0), 1e-9);
        assertEquals(0.025, AchievementRules.withSaturationRegen(0.01, 30.0), 1e-9);
        assertEquals(0.02, AchievementRules.addMana(0.0, 1, AchievementRules.withSaturationRegen(0.01, 20.0)), 1e-9);
        assertEquals(1.025, AchievementRules.addMana(1.0, 1, AchievementRules.withSaturationRegen(0.05, 20.0)), 1e-9);
    }

    @Test
    void achievementRewardUsesExperienceLevelChance() {
        assertEquals(75, AchievementRules.REWARD_EXPERIENCE_POINTS);
        assertEquals(25, AchievementRules.FIRST_CLAIM_BONUS_EXPERIENCE);
        assertEquals(75, AchievementRules.rewardExperience(false));
        assertEquals(100, AchievementRules.rewardExperience(true));
        assertEquals(2, AchievementRules.SINGLE_TIER_EMERALDS);
        assertEquals(2, AchievementRules.rewardEmeralds(0, 1));
        assertEquals(0, AchievementRules.rewardEmeralds(1, 1));
        assertEquals(1, AchievementRules.rewardEmeralds(0, 3));
        assertEquals(2, AchievementRules.rewardEmeralds(1, 3));
        assertEquals(3, AchievementRules.rewardEmeralds(2, 3));
        assertEquals(7, AchievementRules.rewardEmeralds(6, AchievementRules.SLAYER_THRESHOLDS.length));
        assertEquals(0, AchievementRules.rewardEmeralds(-1, 3));
        assertEquals(0, AchievementRules.rewardEmeralds(3, 3));
        assertEquals(0, AchievementRules.manaChancePercent(0));
        assertEquals(15, AchievementRules.manaChancePercent(15));
        assertEquals(100, AchievementRules.manaChancePercent(100));
        assertEquals(100, AchievementRules.manaChancePercent(250));
        assertFalse(AchievementRules.manaFromExperience(0, 0));
        assertTrue(AchievementRules.manaFromExperience(1, 0));
        assertFalse(AchievementRules.manaFromExperience(1, 1));
        assertTrue(AchievementRules.manaFromExperience(15, 14));
        assertFalse(AchievementRules.manaFromExperience(15, 15));
        assertTrue(AchievementRules.manaFromExperience(100, 99));
        assertEquals(0, AchievementRules.DEFAULT_MANA_LEARNING_CAPACITY);
        assertEquals(0, AchievementRules.manaDieFaces(0, 0));
        assertEquals(0, AchievementRules.manaDieFaces(0, 0.9));
        assertEquals(1, AchievementRules.manaDieFaces(0, 1));
        assertEquals(1, AchievementRules.manaDieFaces(0, 1.9));
        assertEquals(20, AchievementRules.manaDieFaces(20, 0));
        assertEquals(22, AchievementRules.manaDieFaces(20, 2.2));
        assertEquals(2, AchievementRules.manaDieFaces(-3, 2.2));
        assertEquals(0, AchievementRules.manaDieFaces(0, Double.NaN));
        assertEquals(0.0, AchievementRules.manaLearningTotal(0, 0.0));
        assertEquals(0.9, AchievementRules.manaLearningTotal(0, 0.9));
        assertEquals(20.0 + 2.2, AchievementRules.manaLearningTotal(20, 2.2));
        assertEquals(2.2, AchievementRules.manaLearningTotal(-3, 2.2));
        assertEquals(0.0, AchievementRules.manaLearningTotal(0, Double.NaN));
        assertTrue(AchievementRules.manaDieBeatsBaseLevel(0, 1));
        assertFalse(AchievementRules.manaDieBeatsBaseLevel(1, 1));
        assertTrue(AchievementRules.manaDieBeatsBaseLevel(1, 2));
        assertTrue(AchievementRules.manaDieBeatsBaseLevel(19, 20));
        assertFalse(AchievementRules.manaDieBeatsBaseLevel(20, 20));
        assertFalse(AchievementRules.manaDieBeatsBaseLevel(5, 5));
        assertTrue(AchievementRules.manaDieBeatsBaseLevel(5, 6));
    }

    @Test
    void nextTargetIsTheUpcomingThreshold() {
        assertEquals(256, AchievementRules.nextTarget(0, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(256, AchievementRules.nextTarget(1, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(256, AchievementRules.nextTarget(255, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(256, AchievementRules.nextTarget(256, AchievementRules.BUILDER_THRESHOLDS));
        assertEquals(25, AchievementRules.nextTarget(1, AchievementRules.SLAYER_THRESHOLDS));
        assertEquals(512, AchievementRules.nextTarget(250, AchievementRules.BUILDER_THRESHOLDS, 1));
        assertEquals(256, AchievementRules.nextTarget(250, AchievementRules.BUILDER_THRESHOLDS, 0));
        assertEquals(1024, AchievementRules.nextTarget(200, AchievementRules.BUILDER_THRESHOLDS, 2));
        assertEquals(0, AchievementRules.nextTarget(200, AchievementRules.BUILDER_THRESHOLDS, 3));
        assertEquals(50, AchievementRules.nextTarget(10, AchievementRules.SLAYER_THRESHOLDS, 1));
        assertEquals(175, AchievementRules.nextTarget(100, AchievementRules.SLAYER_THRESHOLDS, 3));
        assertEquals(600, AchievementRules.nextTarget(500, AchievementRules.SLAYER_THRESHOLDS, 6));
        assertEquals(0, AchievementRules.nextTarget(600, AchievementRules.SLAYER_THRESHOLDS, 7));
    }

    @Test
    void closestListsInProgressByRemaining() {
        Map<String, Integer> builders = new LinkedHashMap<>();
        builders.put("minecraft:oak_planks", 200);
        builders.put("minecraft:dirt", 0);
        builders.put("minecraft:stone", 1024);
        Map<String, Integer> slayers = Map.of("minecraft:zombie", 23, "minecraft:creeper", 49);
        List<AchievementRules.Progress> closest = AchievementRules.closest(
                builders,
                slayers,
                Map.of("minecraft:stone", 3),
                Map.of("minecraft:creeper", 1),
                AchievementRules.CLOSEST_LIST_LIMIT);
        assertEquals(3, closest.size());
        assertEquals("minecraft:creeper", closest.get(0).id());
        assertEquals(49, closest.get(0).count());
        assertEquals(50, closest.get(0).nextTarget());
        assertEquals("minecraft:zombie", closest.get(1).id());
        assertEquals(23, closest.get(1).count());
        assertEquals(25, closest.get(1).nextTarget());
        assertEquals("minecraft:oak_planks", closest.get(2).id());
        assertEquals(256, closest.get(2).nextTarget());
        assertTrue(AchievementRules.closest(Map.of(), Map.of(), 15).isEmpty());
        assertEquals("oak planks", AchievementRules.prettyId("minecraft:oak_planks"));
    }

    @Test
    void closestHonorsLimit() {
        Map<String, Integer> builders = new LinkedHashMap<>();
        for (int i = 0; i < 20; i++) {
            builders.put("minecraft:block_" + i, 250);
        }
        List<AchievementRules.Progress> closest =
                AchievementRules.closest(builders, Map.of(), AchievementRules.CLOSEST_LIST_LIMIT);
        assertEquals(5, closest.size());
        assertEquals(6, closest.get(0).remaining());
        assertEquals(5, AchievementRules.BUILDER_LIST_LIMIT);
    }

    @Test
    void closestMixesAtMostThreeSlayerTracks() {
        Map<String, Integer> builders = new LinkedHashMap<>();
        for (int i = 0; i < 12; i++) {
            builders.put("minecraft:block_" + i, 200);
        }
        Map<String, Integer> slayers = new LinkedHashMap<>();
        for (int i = 0; i < 10; i++) {
            slayers.put("minecraft:mob_" + i, 11);
        }
        List<AchievementRules.Progress> closest =
                AchievementRules.closest(builders, slayers, AchievementRules.CLOSEST_LIST_LIMIT);
        assertEquals(8, closest.size());
        long slayerCount = closest.stream().filter(progress -> !progress.builder()).count();
        long builderCount = closest.stream().filter(AchievementRules.Progress::builder).count();
        assertEquals(3, slayerCount);
        assertEquals(5, builderCount);
        assertEquals(3, AchievementRules.closest(Map.of(), slayers, 15).size());
    }

    @Test
    void closestWatchShowsNearestSlayerThenThreeBuilders() {
        Map<String, Integer> builders = new LinkedHashMap<>();
        builders.put("minecraft:oak_planks", 250);
        builders.put("minecraft:dirt", 200);
        builders.put("minecraft:stone", 100);
        builders.put("minecraft:cobblestone", 240);
        builders.put("minecraft:gravel", 90);
        builders.put("minecraft:sand", 10);
        Map<String, Integer> slayers = new LinkedHashMap<>();
        slayers.put("minecraft:zombie", 24);
        slayers.put("minecraft:creeper", 10);
        List<AchievementRules.Progress> watch = AchievementRules.closestWatch(builders, slayers);
        assertEquals(6, watch.size());
        assertFalse(watch.get(0).builder());
        assertEquals("minecraft:zombie", watch.get(0).id());
        assertEquals(25, watch.get(0).nextTarget());
        assertEquals("minecraft:oak_planks", watch.get(1).id());
        assertEquals("minecraft:cobblestone", watch.get(2).id());
        assertEquals("minecraft:dirt", watch.get(3).id());
        assertEquals("minecraft:stone", watch.get(4).id());
        assertEquals("minecraft:gravel", watch.get(5).id());
        assertEquals(1, AchievementRules.WATCH_SLAYER_LIMIT);
        assertEquals(5, AchievementRules.WATCH_BUILDER_LIMIT);
        assertEquals(5, AchievementRules.BUILDER_LIST_LIMIT);
        assertTrue(AchievementRules.closestWatch(Map.of(), Map.of()).isEmpty());
        List<AchievementRules.Progress> buildersOnly = AchievementRules.closestWatch(builders, Map.of());
        assertEquals(5, buildersOnly.size());
        assertTrue(buildersOnly.stream().allMatch(AchievementRules.Progress::builder));
        List<AchievementRules.Progress> slayerOnly = AchievementRules.closestWatch(Map.of(), slayers);
        assertEquals(1, slayerOnly.size());
        assertEquals("minecraft:zombie", slayerOnly.get(0).id());
    }

    @Test
    void closestWatchKeepsSlayerFirstEvenWhenABuilderIsCloser() {
        Map<String, Integer> builders = Map.of("minecraft:oak_planks", 255);
        Map<String, Integer> slayers = Map.of("minecraft:zombie", 1);
        List<AchievementRules.Progress> watch = AchievementRules.closestWatch(builders, slayers);
        assertEquals(2, watch.size());
        assertEquals("minecraft:zombie", watch.get(0).id());
        assertEquals(24, watch.get(0).remaining());
        assertEquals("minecraft:oak_planks", watch.get(1).id());
        assertEquals(1, watch.get(1).remaining());
        List<AchievementRules.Progress> awarded = AchievementRules.closestWatch(
                builders, slayers, Map.of(), Map.of("minecraft:zombie", AchievementRules.SLAYER_THRESHOLDS.length));
        assertEquals(1, awarded.size());
        assertTrue(awarded.get(0).builder());
    }

    @Test
    void closestUsesUnawardedTierAfterCountDrops() {
        Map<String, Integer> builders = Map.of("minecraft:oak_planks", 250);
        Map<String, Integer> awarded = Map.of("minecraft:oak_planks", 1);
        List<AchievementRules.Progress> dropped =
                AchievementRules.closest(builders, Map.of(), awarded, Map.of(), 15);
        assertEquals(1, dropped.size());
        assertEquals(512, dropped.get(0).nextTarget());
        assertEquals(262, dropped.get(0).remaining());
        List<AchievementRules.Progress> unearned =
                AchievementRules.closest(builders, Map.of(), Map.of(), Map.of(), 15);
        assertEquals(256, unearned.get(0).nextTarget());
        assertEquals(6, unearned.get(0).remaining());
        assertTrue(AchievementRules.closest(builders, Map.of(), Map.of("minecraft:oak_planks", 3), Map.of(), 15)
                .isEmpty());
    }

    @Test
    void lastPlacedReportsCurrentOrFinalThreshold() {
        AchievementRules.Progress early = AchievementRules.lastPlaced("minecraft:oak_planks", 200, 0);
        assertEquals("minecraft:oak_planks", early.id());
        assertTrue(early.builder());
        assertEquals(200, early.count());
        assertEquals(256, early.nextTarget());
        AchievementRules.Progress mid = AchievementRules.lastPlaced("minecraft:oak_planks", 300, 1);
        assertEquals(512, mid.nextTarget());
        AchievementRules.Progress done = AchievementRules.lastPlaced("minecraft:oak_planks", 1024, 3);
        assertEquals(1024, done.count());
        assertEquals(1024, done.nextTarget());
        assertEquals(0, done.remaining());
        assertEquals(null, AchievementRules.lastPlaced("", 10, 0));
        assertEquals(null, AchievementRules.lastPlaced(null, 10, 0));
    }

    @Test
    void firstClaimDoesNotHideTiersFromOthers() {
        assertEquals("b:minecraft:oak_planks:0", AchievementRules.claimKey(true, "minecraft:oak_planks", 0));
        assertEquals("s:minecraft:zombie:1", AchievementRules.claimKey(false, "minecraft:zombie", 1));
        var claimed = Set.of(AchievementRules.claimKey(true, "minecraft:oak_planks", 0));
        assertEquals(
                256,
                AchievementRules.nextTarget(
                        200, AchievementRules.BUILDER_THRESHOLDS, 0, claimed, true, "minecraft:oak_planks"));
        assertEquals(256, AchievementRules.nextTarget(200, AchievementRules.BUILDER_THRESHOLDS, 0));
        Map<String, Integer> builders = Map.of("minecraft:oak_planks", 200, "minecraft:dirt", 100);
        List<AchievementRules.Progress> closest = AchievementRules.closest(
                builders, Map.of(), Map.of(), Map.of(), 15, claimed);
        assertEquals(2, closest.size());
        assertEquals("minecraft:oak_planks", closest.get(0).id());
        assertEquals(256, closest.get(0).nextTarget());
        assertEquals("minecraft:dirt", closest.get(1).id());
        assertEquals(256, closest.get(1).nextTarget());
        var allOak = Set.of(
                AchievementRules.claimKey(true, "minecraft:oak_planks", 0),
                AchievementRules.claimKey(true, "minecraft:oak_planks", 1),
                AchievementRules.claimKey(true, "minecraft:oak_planks", 2));
        List<AchievementRules.Progress> stillListed =
                AchievementRules.closest(Map.of("minecraft:oak_planks", 200), Map.of(), Map.of(), Map.of(), 15, allOak);
        assertEquals(1, stillListed.size());
        assertEquals(256, stillListed.get(0).nextTarget());
        assertEquals(
                256, AchievementRules.lastPlaced("minecraft:oak_planks", 200, 0, claimed).nextTarget());
    }

    @Test
    void victoryCountsTiersAndDeclaresTheFirstTime() {
        assertFalse(AchievementRules.victoryEnabled(0));
        assertFalse(AchievementRules.declaresVictory(12, 0, false));
        assertFalse(AchievementRules.declaresVictory(3, 10, false));
        assertTrue(AchievementRules.declaresVictory(10, 10, false));
        assertTrue(AchievementRules.declaresVictory(11, 10, false));
        assertFalse(AchievementRules.declaresVictory(11, 10, true));
        assertEquals(0, AchievementRules.earnedAchievements(null, null));
        assertEquals(4, AchievementRules.earnedAchievements(Map.of("minecraft:oak_planks", 3, "minecraft:glass", 1), Map.of()));
        assertEquals(
                6,
                AchievementRules.earnedAchievements(
                        Map.of("minecraft:glass", 1, "skip", 0, "negative", -2),
                        Map.of("minecraft:zombie", 2, "minecraft:spider", 3)));
        assertEquals("12/40", AchievementRules.victoryProgress(12, 40));
        assertEquals("0/1", AchievementRules.victoryProgress(-4, 1));
        assertEquals(5, AchievementRules.VICTORY_FIREWORKS);
    }
}
