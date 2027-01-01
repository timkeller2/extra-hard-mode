package dev.extrahardmode.feature;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntUnaryOperator;

/**
 * Mana ability power, range, and cooldown. Minecraft-free for JUnit.
 */
public final class AbilityRules {
    public static final String HEAL = "heal";
    public static final String IRON_HEART = "iron_heart";
    /** Retired. Saved uses, lessons, and cooldowns fold into {@link #MAGIC_ARROW}. */
    public static final String FIRE_BOLT = "fire_bolt";
    public static final String MAGIC_ARROW = "magic_arrow";
    public static final String FLIGHT = "flight";
    public static final String GROW = "grow";
    /** Retired. Saved lessons and practice are dropped. Night Vision potions replace it. */
    public static final String LIGHT = "light";
    public static final String POWER_MINE = "power_mine";
    public static final String DETECT_ORE = "detect_ore";
    public static final String SLOW = "slow";
    public static final String SENSE_EVIL = "sense_evil";
    public static final String SMITE_EVIL = "smite_evil";
    public static final String MASTER_BUILDER = "master_builder";
    /** Retired. Saved lessons and practice are dropped. A diamond casts Restore Life. */
    public static final String DIAMOND_SKIN = "diamond_skin";
    public static final String EMPOWER = "empower";
    public static final String BATTERY = "battery";
    public static final String LAPIS_SHIELD = "lapis_shield";
    public static final String WRITE_TOME = "write_tome";
    public static final String READ_TOME = "read_tome";
    public static final String RESTORE_LIFE = "restore_life";
    public static final int MANA_COST = 1;
    /**
     * Unit mana for Restore Life. A cast multiplies this by the square root of the price level, rounded down.
     * Battery uses {@link #MANA_COST} the same way. Empower and focus bonuses are not part of that level.
     */
    public static final int RESTORE_LIFE_MANA_COST = 1;
    /** Diamond price before the target's lives and the caster's Restore Life level. */
    public static final int RESTORE_LIFE_DIAMOND_BASE = 17;
    /** Lowest diamond price for Restore Life. */
    public static final int RESTORE_LIFE_DIAMOND_MIN = 3;
    public static final String RESTORE_LIFE_NO_LIVES = "This world has no lives to restore.";
    public static final String RESTORE_LIFE_UNAVAILABLE = "Restore Life is not available.";
    public static final String RESTORE_LIFE_AT_CAP = "%s has %s lives. Restore Life needs fewer than %s.";
    public static final String RESTORE_LIFE_MANA_NEED = "Restore Life needs 1 mana.";
    public static final String RESTORE_LIFE_DIAMONDS = "Restore Life needs %s diamonds. You have %s.";
    public static final int DETECT_ORE_MANA_COST = 1;
    /** Learned Magic Melee spends a quarter mana. Practice spends {@link #MANA_COST}. */
    public static final double SMITE_EVIL_MANA_COST = 0.25;
    public static final double HEAL_BASE_RANGE = 2.0;
    /** Blue sparkle on the heal recipient. */
    public static final int HEAL_SPARKLE_TICKS = 120;
    /** Silver sparkle on the Iron Heart recipient. */
    public static final int IRON_HEART_SPARKLE_TICKS = 60;
    public static final int IRON_HEART_SECONDS_PER_POWER = 60;
    /** Honey bottle in the main inventory (not a bundle) adds this to Healing power. */
    public static final int HONEY_HEAL_BONUS = 4;
    public static final String HONEY_BOTTLE_ID = "minecraft:honey_bottle";
    /** Hotbar + main inventory slots; excludes armor, offhand, and bundle contents. */
    public static final int MAIN_INVENTORY_SLOTS = 36;
    /**
     * Upper-left cell of the backpack, the first slot after the hotbar.
     * Hotbar slots are 0–8, so this cell is never the item in hand.
     */
    public static final int BATTERY_RESERVE_SLOT = 9;
    /** Duration HUDs warn this many ticks before expiry unless the ability can auto-renew. */
    public static final int DURATION_WARN_TICKS = 15 * 20;
    public static final double FIRE_BASE_RANGE = 16.0;
    /** How strongly a magic arrow steers toward its target each tick (0–1). */
    public static final double FIRE_BOLT_HOMING = 0.4;
    public static final double FIRE_BOLT_SPEED = 1.5;
    public static final int FLIGHT_SECONDS_PER_POWER = 6;
    /** Creative default fly speed is 0.05 (~10.9 m/s). Walking is ~4.3 m/s → ~0.02. */
    public static final float WALKING_FLY_SPEED = 0.02F;
    /** Flight is this fraction of the walking-scaled speed. */
    public static final float FLIGHT_SPEED_FACTOR = 0.7F;
    /** Ability power at which flight reaches {@link #FLIGHT_SPEED_FACTOR} of walking speed. */
    public static final double FLIGHT_WALKING_POWER = 10.0;
    /** Small hop on takeoff. */
    public static final double FLIGHT_LAUNCH_Y = 0.35;
    public static final int COOLDOWN_BASE_TICKS = 2400;
    /** 3 seconds, in ticks, removed per point of mana level plus skill. */
    public static final int COOLDOWN_REDUCE_PER_POINT_TICKS = 60;
    public static final int COOLDOWN_MIN_TICKS = 20;
    /** Extra catalyst in hand when two are consumed. */
    public static final int CATALYST_BONUS = 2;
    /**
     * More than this many nether quartz in hand doubles Lightning. The levels added are capped at
     * the square root of that stack, rounded down, and that many quartz are consumed.
     */
    public static final int MISSILE_STORM_HAND = 3;
    /** Charcoal in the hotbar or backpack adds this to Lightning and is spent one at a time. */
    public static final int CHARCOAL_ARROW_BONUS = 2;
    /** Phantom membrane in the hotbar or backpack adds this to Flight and is spent one at a time. */
    public static final int FLIGHT_MEMBRANE_BONUS = 3;
    /** Added to skill and item bonuses. Worlds override this with {@code abilities.levelOffset}. */
    public static final int DEFAULT_LEVEL_OFFSET = -2;
    /** Effective level is never below this. */
    public static final double MIN_POWER = 0.0;
    /** A cast below this level practices. */
    public static final double PRACTICE_LEVEL = 1.0;
    public static final String PAPER_ID = "minecraft:paper";
    public static final String IRON_INGOT_ID = "minecraft:iron_ingot";
    public static final String FEATHER_ID = "minecraft:feather";
    /** Nether quartz item, not the quartz block. The block casts Battery. */
    public static final String NETHER_QUARTZ_ID = "minecraft:quartz";
    public static final String CHARCOAL_ID = "minecraft:charcoal";
    public static final String PHANTOM_MEMBRANE_ID = "minecraft:phantom_membrane";
    public static final String COMPASS_ID = "minecraft:compass";
    public static final String STRING_ID = "minecraft:string";
    public static final String WOODEN_HOE_ID = "minecraft:wooden_hoe";
    public static final String STONE_HOE_ID = "minecraft:stone_hoe";
    public static final String COPPER_HOE_ID = "minecraft:copper_hoe";
    public static final String IRON_HOE_ID = "minecraft:iron_hoe";
    public static final String DIAMOND_HOE_ID = "minecraft:diamond_hoe";
    public static final String GOLDEN_HOE_ID = "minecraft:golden_hoe";
    public static final String NETHERITE_HOE_ID = "minecraft:netherite_hoe";
    public static final String SPIDER_EYE_ID = "minecraft:spider_eye";
    public static final String GOLDEN_SWORD_ID = "minecraft:golden_sword";
    public static final String HEAVY_GOLDEN_SWORD_ID = "tougher:heavy_golden_sword";
    /** Clay brick item, not the bricks block and not stone bricks. */
    public static final String BRICK_ID = "minecraft:brick";
    /** Master Builder lasts this many seconds per point of effective ability level. */
    public static final int MASTER_BUILDER_SECONDS_PER_POWER = 30;
    /** Diamond item, not the diamond block. The item casts Restore Life. */
    public static final String DIAMOND_ID = "minecraft:diamond";
    public static final String GLOWSTONE_DUST_ID = "minecraft:glowstone_dust";
    /** Empower lasts this many seconds per point of effective ability level, and at least {@link #EMPOWER_MIN_SECONDS}. */
    public static final int EMPOWER_SECONDS_PER_POWER = 30;
    public static final int EMPOWER_MIN_SECONDS = 30;
    public static final String QUARTZ_BLOCK_ID = "minecraft:quartz_block";
    /** Battery lasts this many seconds per point of effective ability level, and at least {@link #BATTERY_MIN_SECONDS}. */
    public static final int BATTERY_SECONDS_PER_POWER = 120;
    public static final int BATTERY_MIN_SECONDS = 120;
    public static final String LAPIS_LAZULI_ID = "minecraft:lapis_lazuli";
    public static final String AMETHYST_SHARD_ID = "minecraft:amethyst_shard";
    public static final String BOOK_ID = "minecraft:book";
    /** Amethyst Shield lasts this many seconds per point of effective ability level. */
    public static final int LAPIS_SHIELD_SECONDS_PER_POWER = 20;
    /** Distance at which Sense Evil reports a rough range: 250 × ability level. */
    public static final double SENSE_EVIL_RANGE_PER_POWER = 250.0;
    public static final int SENSE_EVIL_SPARKLE_TICKS = 120;
    /** Wise-teacher marks and nearby hostiles stay outlined this many seconds per point of effective Sense Evil level. */
    public static final int SENSE_OUTLINE_SECONDS_PER_POWER = 60;
    /** Hostile mobs within this many blocks per point of effective Sense Evil level are outlined. */
    public static final double SENSE_HOSTILE_BLOCKS_PER_POWER = 8.0;
    public static final int GROW_RANGE = 2;
    public static final int GROW_HOE_DAMAGE = 3;
    public static final int POWER_MINE_SECONDS_PER_POWER = 12;
    /** Added to the rounded ability level before the ore's difficulty is subtracted. */
    public static final int DETECT_ORE_BASE_RANGE = 0;
    public static final int DETECT_ORE_RANGE_PER_POWER = 1;
    /** First search this many blocks above and below the player before looking farther up or down. */
    public static final int DETECT_ORE_LEVEL_BAND = 2;
    public static final double SLOW_BASE = 0.20;
    public static final double SLOW_PER_POWER = 0.05;
    public static final double SLOW_MAX = 0.80;
    public static final double SLOW_TOUGH_HEALTH = 100.0;
    public static final int SLOW_SECONDS_PER_POWER = 6;
    /** Blocks the web travels per tick. */
    public static final double SLOW_WEB_SPEED = 1.0;
    private static final int[][] ORE_NEIGHBORS = {
        {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
    };
    public static final List<String> ABILITY_IDS =
            List.of(
                    HEAL,
                    IRON_HEART,
                    MAGIC_ARROW,
                    FLIGHT,
                    GROW,
                    POWER_MINE,
                    DETECT_ORE,
                    SLOW,
                    SENSE_EVIL,
                    SMITE_EVIL,
                    MASTER_BUILDER,
                    EMPOWER,
                    BATTERY,
                    LAPIS_SHIELD,
                    WRITE_TOME,
                    READ_TOME,
                    RESTORE_LIFE);

    private AbilityRules() {}

    /** Catalyst item → ability id. Empty hand and other items return null. */
    public static String abilityForItem(String itemId) {
        if (PAPER_ID.equals(itemId)) {
            return HEAL;
        }
        if (IRON_INGOT_ID.equals(itemId)) {
            return IRON_HEART;
        }
        if (FEATHER_ID.equals(itemId)) {
            return FLIGHT;
        }
        if (NETHER_QUARTZ_ID.equals(itemId)) {
            return MAGIC_ARROW;
        }
        if (isGrowHoe(itemId)) {
            return GROW;
        }
        if (isPowerPickaxe(itemId)) {
            return POWER_MINE;
        }
        if (COMPASS_ID.equals(itemId)) {
            return DETECT_ORE;
        }
        if (STRING_ID.equals(itemId)) {
            return SLOW;
        }
        if (SPIDER_EYE_ID.equals(itemId)) {
            return SENSE_EVIL;
        }
        if (isSmiteSword(itemId)) {
            return SMITE_EVIL;
        }
        if (BRICK_ID.equals(itemId)) {
            return MASTER_BUILDER;
        }
        if (DIAMOND_ID.equals(itemId)) {
            return RESTORE_LIFE;
        }
        if (GLOWSTONE_DUST_ID.equals(itemId)) {
            return EMPOWER;
        }
        if (QUARTZ_BLOCK_ID.equals(itemId)) {
            return BATTERY;
        }
        if (AMETHYST_SHARD_ID.equals(itemId)) {
            return LAPIS_SHIELD;
        }
        if (BOOK_ID.equals(itemId)) {
            return WRITE_TOME;
        }
        return null;
    }

    /** A normal golden sword or a heavy golden sword. Both cast Magic Melee. */
    public static boolean isSmiteSword(String itemId) {
        return GOLDEN_SWORD_ID.equals(itemId) || HEAVY_GOLDEN_SWORD_ID.equals(itemId);
    }

    public static boolean isGrowHoe(String itemId) {
        return itemId != null && itemId.endsWith("_hoe");
    }

    public static boolean isPowerPickaxe(String itemId) {
        return itemId != null && itemId.endsWith("_pickaxe");
    }

    /**
     * Extra ability level from tool material. Wooden/stone 0, copper 1, iron 2,
     * diamond 3, gold 4, netherite 5. Unknown tools count as 0.
     */
    public static int materialBonus(String itemId) {
        if (itemId == null) {
            return 0;
        }
        int slash = itemId.indexOf(':');
        String path = slash >= 0 ? itemId.substring(slash + 1) : itemId;
        if (path.startsWith("copper_")) {
            return 1;
        }
        if (path.startsWith("iron_")) {
            return 2;
        }
        if (path.startsWith("diamond_")) {
            return 3;
        }
        if (path.startsWith("golden_") || path.startsWith("gold_")) {
            return 4;
        }
        if (path.startsWith("netherite_")) {
            return 5;
        }
        return 0;
    }

    public static int growHoeBonus(String itemId) {
        return materialBonus(itemId);
    }

    /** Thirty seconds. A held golden item counts as one mana level after this long. */
    public static final int GOLD_BONUS_TICKS = 600;
    /** Armor waits are this many times the held-item wait: 90 seconds, then 180, 360, and 720. */
    public static final int GOLD_ARMOR_TIME_FACTOR = 3;
    /** Half a second of golden shimmer when a gold bonus starts. */
    public static final int GOLD_SHIMMER_TICKS = 10;

    /** Gold ingots, nuggets, blocks, and ore. These are gold itself, not a golden item. */
    public static boolean isGoldItself(String itemId) {
        String path = itemPath(itemId);
        return path.equals("gold_ingot")
                || path.equals("gold_nugget")
                || path.equals("gold_block")
                || path.equals("raw_gold")
                || path.equals("gold_ore")
                || path.equals("deepslate_gold_ore")
                || path.equals("nether_gold_ore");
    }

    /** A crafted golden item, such as a golden hoe. Not gold itself. */
    public static boolean isHeldGoldenItem(String itemId) {
        String path = itemPath(itemId);
        return path.startsWith("golden_")
                || path.equals("heavy_golden_sword")
                || path.equals("heavy_golden_axe");
    }

    public static boolean isGoldArmor(String itemId) {
        String path = itemPath(itemId);
        return path.equals("golden_helmet")
                || path.equals("golden_chestplate")
                || path.equals("golden_leggings")
                || path.equals("golden_boots");
    }

    /** Ready gold points. Each point is one mana level, not ability power. */
    public static int goldAbilityBonus(int readyArmorPieces, boolean readyHeldItem) {
        return Math.max(0, readyArmorPieces) + (readyHeldItem ? 1 : 0);
    }

    /** One line per newly active point: {@code Mana level +1 (+total)}. */
    public static List<String> goldBonusMessages(int previousShown, int readyNow) {
        List<String> messages = new ArrayList<>();
        int from = Math.max(0, previousShown);
        int to = Math.max(0, readyNow);
        for (int total = from + 1; total <= to; total++) {
            messages.add("Mana level +1 (+" + total + ")");
        }
        return messages;
    }

    public static boolean goldWornLongEnough(long equippedAt, long now) {
        return goldWornLongEnough(equippedAt, now, GOLD_BONUS_TICKS);
    }

    /**
     * Extra wait before the next gold-armor mana level, in ticks. The first piece is
     * 90 seconds, then 180, 360, and 720. Four pieces put on together take 1350 seconds.
     */
    public static int goldArmorStepTicks(int pieceNumber) {
        if (pieceNumber <= 0) {
            return 0;
        }
        int n = Math.min(pieceNumber, 4);
        return GOLD_BONUS_TICKS * GOLD_ARMOR_TIME_FACTOR << (n - 1);
    }

    /** Wear time, in ticks, before that many gold armor pieces all count. */
    public static int goldArmorDelayTicks(int pieceCount) {
        int total = 0;
        for (int piece = 1; piece <= pieceCount; piece++) {
            total += goldArmorStepTicks(piece);
        }
        return total;
    }

    static boolean goldWornLongEnough(long equippedAt, long now, int ticks) {
        return equippedAt >= 0 && now >= equippedAt && now - equippedAt >= ticks;
    }

    /**
     * Keep wear timers for slots that still hold the same qualifying item.
     * A changed or removed item drops out immediately. {@code nowIds} maps slot to the current item id.
     */
    public static Map<String, String> updateGoldWear(Map<String, String> previous, Map<String, String> nowIds, long now) {
        Map<String, String> next = new HashMap<>();
        if (nowIds == null) {
            return next;
        }
        Map<String, String> prior = previous == null ? Map.of() : previous;
        for (Map.Entry<String, String> entry : nowIds.entrySet()) {
            String itemId = entry.getValue();
            if (itemId == null || itemId.isEmpty()) {
                continue;
            }
            long since = goldWearSince(prior.get(entry.getKey()), itemId);
            if (since < 0) {
                since = now;
            }
            next.put(entry.getKey(), itemId + "|" + since);
        }
        return next;
    }

    /**
     * Armor pieces and one hand bonus that have been worn or held long enough.
     * Armor points arrive one at a time: 90 seconds, then 180, 360, and 720 more.
     * The next wait starts once the previous point is in and that many pieces are on.
     */
    public static int readyGoldBonus(Map<String, String> state, long now) {
        if (state == null || state.isEmpty()) {
            return 0;
        }
        List<Long> armorSince = new ArrayList<>();
        boolean hand = false;
        for (Map.Entry<String, String> entry : state.entrySet()) {
            String itemId = goldWearItem(entry.getValue());
            long since = goldWearSince(entry.getValue(), itemId);
            if ("main".equals(entry.getKey()) || "off".equals(entry.getKey())) {
                if (goldWornLongEnough(since, now)) {
                    hand = true;
                }
                continue;
            }
            if (since >= 0) {
                armorSince.add(since);
            }
        }
        armorSince.sort(Long::compareTo);
        int armor = 0;
        long levelReachedAt = Long.MIN_VALUE;
        for (int i = 0; i < armorSince.size(); i++) {
            long since = armorSince.get(i);
            if (since > now) {
                break;
            }
            long start = Math.max(levelReachedAt, since);
            long completes = start + goldArmorStepTicks(i + 1);
            if (now < completes) {
                break;
            }
            armor++;
            levelReachedAt = completes;
        }
        return goldAbilityBonus(armor, hand);
    }

    static long goldWearSince(String record, String itemId) {
        if (record == null || itemId == null || itemId.isEmpty()) {
            return -1L;
        }
        int split = record.lastIndexOf('|');
        if (split <= 0 || !record.substring(0, split).equals(itemId)) {
            return -1L;
        }
        try {
            return Long.parseLong(record.substring(split + 1));
        } catch (NumberFormatException ignored) {
            return -1L;
        }
    }

    static String goldWearItem(String record) {
        if (record == null) {
            return "";
        }
        int split = record.lastIndexOf('|');
        return split <= 0 ? "" : record.substring(0, split);
    }

    private static String itemPath(String itemId) {
        if (itemId == null || itemId.isEmpty()) {
            return "";
        }
        int slash = itemId.indexOf(':');
        return slash >= 0 ? itemId.substring(slash + 1) : itemId;
    }

    public static int pickaxeBonus(String itemId) {
        return materialBonus(itemId);
    }

    public static String growHoeBonusLabel(int hoeBonus) {
        return materialBonusLabel(hoeBonus);
    }

    public static String materialBonusLabel(int bonus) {
        int value = Math.max(0, bonus);
        if (value <= 0) {
            return "";
        }
        return "+" + value;
    }

    public static String nameKey(String ability) {
        if (ability == null || ability.isEmpty()) {
            return null;
        }
        return "tougher.ability." + ability;
    }

    public static String nameFallback(String ability) {
        if (ability == null) {
            return "this ability";
        }
        return switch (ability) {
            case HEAL -> "Healing";
            case IRON_HEART -> "Iron Heart";
            case MAGIC_ARROW -> "Lightning";
            case FLIGHT -> "Flight";
            case GROW -> "Let it grow";
            case POWER_MINE -> "Power mining";
            case DETECT_ORE -> "Detect ore";
            case SLOW -> "Slow";
            case SENSE_EVIL -> "Sense Evil";
            case SMITE_EVIL -> "Magic Melee";
            case MASTER_BUILDER -> "Master Builder";
            case EMPOWER -> "Empower";
            case BATTERY -> "Battery";
            case LAPIS_SHIELD -> "Amethyst Shield";
            case WRITE_TOME -> "Write Tome of the Wise";
            case READ_TOME -> "Read Tome of the Wise";
            case RESTORE_LIFE -> "Restore Life";
            default -> "this ability";
        };
    }

    /** Short line a wise teacher says about the ability. */
    public static String teacherFlavor(String ability) {
        if (ability == null) {
            return "There is a lesson here, if you can pay for it.";
        }
        return switch (ability) {
            case HEAL -> "Mercy is a craft. I can put it in your hands.";
            case IRON_HEART -> "There is a second heart, if you ask the iron to remember you.";
            case MAGIC_ARROW -> "Nether quartz can be taught to call lightning, and charcoal still remembers the fire.";
            case FLIGHT -> "The sky is only heavy if you agree that it is.";
            case GROW -> "Green things listen, if you speak with a hoe.";
            case POWER_MINE -> "Stone yields to a pick that has been properly introduced.";
            case DETECT_ORE -> "The ground is talkative, if you hold a compass still.";
            case SLOW -> "Haste is a habit. String can interrupt it.";
            case SENSE_EVIL -> "Large hungers leave a smell on the wind.";
            case SMITE_EVIL -> "A golden sword, heavy or not, is a polite way to end a monster.";
            case MASTER_BUILDER -> "Stone will hold for a while, even where the ground does not agree.";
            case EMPOWER -> "Glowstone will lend its light to the next working.";
            case BATTERY -> "A block of quartz will hold a charge for your mana.";
            case LAPIS_SHIELD -> "Amethyst can stand in the air between a body and the blow.";
            case WRITE_TOME -> "Experience can be set down in a book, and carried.";
            case READ_TOME -> "A careful reading gives back only a share of what was written down.";
            case RESTORE_LIFE -> "A life can be handed back, if the diamonds agree to the price.";
            default -> "There is a lesson here, if you can pay for it.";
        };
    }

    /** How to cast the ability, told after the lesson. */
    public static String teacherInstruction(String ability) {
        if (ability == null) {
            return "";
        }
        return switch (ability) {
            case HEAL ->
                "Hold paper and double-right-click an injured person, or yourself if you are hurt. It costs 1 mana times the square root of its level, rounded down.";
            case IRON_HEART ->
                "Hold an iron ingot and double-right-click. Double-right-click again with an ingot to cancel your own.";
            case MAGIC_ARROW ->
                "Hold nether quartz and double-right-click. One bolt per level strikes a hostile in range, and each deals that much magic damage. Lightning runs from you to each target. More than 3 quartz doubles the level, up to the square root of the quartz in hand. Charcoal in your inventory adds +2 and makes the strike burn. It costs 1 mana times the square root of its level, rounded down.";
            case FLIGHT -> "Hold a feather and double-right-click. Jump to rise, sneak in the air to descend, and sneak on a block to stop.";
            case GROW -> "Hold any hoe and double-right-click a plant. It costs 1 mana times the square root of its level, rounded down, and some hoe durability.";
            case POWER_MINE -> "Hold any pickaxe and double-right-click. Hardened stone stops eating extra durability for a while.";
            case DETECT_ORE ->
                "Hold a compass and double-right-click. You turn toward the best ore you are skilled enough to sense, preferring ore within 2 blocks of your height.";
            case SLOW -> "Hold string and double-right-click. A web flies out and bursts on a creature or a solid block.";
            case SENSE_EVIL ->
                "Double-right-click a spider eye. Hold the click to eat it instead. You turn toward a living biome boss, if one is out.";
            case SMITE_EVIL ->
                "Hold a golden sword or a heavy golden sword and double-right-click a hostile in reach. It costs 1/4 mana times the square root of its level, rounded down. Below 1, practice spends 1 mana and the normal cooldown.";
            case MASTER_BUILDER ->
                "Hold a clay brick and double-right-click. Double-right-click again to cancel. It costs 1 mana times the square root of its level, rounded down.";
            case EMPOWER ->
                "Hold glowstone dust and double-right-click. Double-right-click again to cancel. It costs 1 mana times the square root of its level, rounded down.";
            case BATTERY ->
                "Hold a quartz block and double-right-click in the air. Double-right-click again to cancel. It costs 1 mana times the square root of its level, rounded down. With at least 1 mana, a short pool casts the highest level that mana can pay. It renews until mana reaches your level and spends a quartz block and that mana.";
            case LAPIS_SHIELD ->
                "Hold an amethyst shard and double-right-click a creature, or yourself if none is targeted. It costs 1 mana times the square root of its level, rounded down. It runs until it ends. A second click does not cancel it.";
            case WRITE_TOME ->
                "Hold a book at experience level 7 or higher and double-right-click. It costs 1 mana times the square root of its level, rounded down. Two or more books add +2. Three, four, or five books make 2, 3, or 4 tomes and split the experience. More than five still uses five and makes 4.";
            case READ_TOME ->
                "Hold a tome that holds experience and double-right-click. It costs 1 mana times the square root of its level, rounded down, and returns 80% of what was saved, plus 2% per ability level.";
            case RESTORE_LIFE ->
                "Hold a diamond and double-right-click in the air, on a block, or on a player. It costs 1 mana times the square root of its level, rounded down, and diamonds from your inventory. With at least 1 mana, a short pool casts the highest level that mana can pay. Two or more in hand add +2.";
            default -> "";
        };
    }

    public static String lockedFallback(String ability) {
        return "Gain more mana levels to unlock " + nameFallback(ability) + "...";
    }

    public static String helpKey(String ability) {
        if (ability == null || ability.isEmpty()) {
            return null;
        }
        return "tougher.ability." + ability + ".help";
    }

    /** Chat topics for {@code /tougher ability help <name>}. */
    public static List<String> abilityTopics() {
        return List.of(
                "healing",
                "iron heart",
                "lightning",
                "flight",
                "grow",
                "power mine",
                "detect ore",
                "slow",
                "sense evil",
                "magic melee",
                "master builder",
                "empower",
                "battery",
                "amethyst shield",
                "write tome",
                "read tome",
                "restore life");
    }

    public static String abilityByTopic(String topic) {
        if (topic == null || topic.isBlank()) {
            return null;
        }
        String key = topic.trim().toLowerCase(java.util.Locale.ROOT).replace('-', ' ').replace('_', ' ');
        while (key.contains("  ")) {
            key = key.replace("  ", " ");
        }
        return switch (key) {
            case "heal", "healing" -> HEAL;
            case "iron heart", "ironheart" -> IRON_HEART;
            case "fire bolt", "firebolt", "magic arrow", "magicarrow", "missile storm", "missilestorm", "lightning" ->
                    MAGIC_ARROW;
            case "flight" -> FLIGHT;
            case "grow", "let it grow", "letitgrow" -> GROW;
            case "power mine", "power mining", "powermine" -> POWER_MINE;
            case "detect ore", "detectore" -> DETECT_ORE;
            case "slow" -> SLOW;
            case "sense evil", "senseevil" -> SENSE_EVIL;
            case "smite", "smite evil", "smiteevil", "magic melee", "magicmelee" -> SMITE_EVIL;
            case "master builder", "masterbuilder" -> MASTER_BUILDER;
            case "empower", "glowstone", "glowstone dust" -> EMPOWER;
            case "battery" -> BATTERY;
            case "amethyst shield", "amethystshield", "amethyst", "lapis shield", "lapisshield", "lapus shield",
                    "lapusshield", "lapus" -> LAPIS_SHIELD;
            case "book", "write tome", "write tome of the wise", "writetome" -> WRITE_TOME;
            case "read tome", "read tome of the wise", "readtome", "tome" -> READ_TOME;
            case "restore life", "restorelife", "restore", "diamond" -> RESTORE_LIFE;
            default -> null;
        };
    }

    /**
     * Short chat lines for one ability. Each line is its own message so it fits
     * in chat. {@link #helpFallback} joins them.
     */
    public static List<String> helpParts(String ability) {
        if (ability == null) {
            return null;
        }
        return switch (ability) {
            case HEAL -> List.of(
                    "Healing: Double-right-click an injured teammate within 2 + ability level blocks while holding paper.",
                    "Healing: If no teammate is targeted and you are injured, you heal yourself instead.",
                    "Healing: Costs 1 mana times the square root of its level, rounded down.",
                    "Healing: A honey bottle in your main inventory (not a bundle) is consumed for +4, bottle included, with or without mana.",
                    "Healing: If you have no mana, a honey bottle still lets you heal, even with no mana levels.",
                    "Healing: The recipient sparkles blue for 6 seconds, and the healing is spread across that sparkle. One paper is consumed. Two in hand consume both and add +2.");
            case IRON_HEART -> List.of(
                    "Iron Heart: Double-right-click while holding an iron ingot. Raises maximum health by ability level for ability level minutes.",
                    "Iron Heart: Costs 1 mana times the square root of its level, rounded down.",
                    "Iron Heart: If another player is targeted within 2 + ability level blocks, they receive the buff instead.",
                    "Iron Heart: Double-right-click again with an iron ingot to cancel your own; you cannot cancel another player's Iron Heart.",
                    "Iron Heart: The recipient sparkles silver for 3 seconds. One ingot is consumed. Two in hand consume both and add +2.",
                    "Iron Heart: If it ends and you still have mana, the scaled cost is spent and it continues, and you gain skill as if you cast it again.",
                    "Iron Heart: A renew spends an ingot only when you are holding one, and that one adds +2.");
            case MAGIC_ARROW -> List.of(
                    "Lightning: Double-right-click while holding nether quartz. One bolt per level, rounded down, and each deals that much magic damage.",
                    "Lightning: Costs 1 mana times the square root of its level, rounded down.",
                    "Lightning: Magic damage ignores armor. Skeletons do not deflect it. Witches resist it. Range scales with level.",
                    "Lightning: A bolt of lightning runs from you to each hostile it strikes, and every player can see it.",
                    "Lightning: One hostile can be hit more than once. Bolts spread so a strike does not overkill while another target can take it.",
                    "Lightning: Charcoal in your hotbar or inventory, not a bundle, adds +2. One charcoal is consumed, and the bolt burns.",
                    "Lightning: One nether quartz is consumed. Two or three consume two and add +2.",
                    "Lightning: More than 3 nether quartz doubles your level, adding at most the square root of that quartz, rounded down. You consume that many, so 4 quartz still costs 2.");
            case FLIGHT -> List.of(
                    "Flight: Double-right-click while holding a feather. Jump to rise, sneak in the air to descend, and sneak on a block to stop.",
                    "Flight: Costs 1 mana times the square root of its level, rounded down.",
                    "Flight: Speed scales with ability level and reaches 70% of walking speed at 10.",
                    "Flight: One feather is consumed. Two in hand consume both and add +2.",
                    "Flight: If it ends and you still have mana, the scaled cost is spent and it continues, and you gain skill as if you cast it again.",
                    "Flight: A renew spends a feather only when you are holding one, and that one adds +2.",
                    "Flight: A phantom membrane in your hotbar or inventory, not a bundle, adds +3. One is consumed, and each renew consumes another to keep that +3.");
            case GROW -> List.of(
                    "Let it grow: Double-right-click a plant while holding any hoe to grow it by your ability level in stages.",
                    "Let it grow: Leftover stages go to the nearest plant within 2 blocks. Double-right-click also still grows random plants around you.",
                    "Let it grow: Costs 1 mana times the square root of its level, rounded down, and 3 durability.",
                    "Let it grow: Unbreaking can skip that wear with the same chance as tilling. Does not replace tilling.",
                    "Let it grow: Each plant grown improves that soil's shown crop-loss modifier by 3.",
                    "Let it grow: Random growth is one plant within 2 blocks by 1 stage, repeated (ability level + hoe bonus) times.",
                    "Let it grow: Hoe bonus: wood/stone 0, copper +1, iron +2, diamond +3, gold +4, netherite +5.");
            case POWER_MINE -> List.of(
                    "Power mining: Double-right-click while holding any pickaxe. Costs 1 mana times the square root of its level, rounded down.",
                    "Power mining: For (ability level × 12) seconds, Tougher extra pickaxe wear on hardened stone is suspended. Ends when the timer expires.",
                    "Power mining: Pickaxe bonus: wood/stone 0, copper +1, iron +2, diamond +3, gold +4, netherite +5.");
            case DETECT_ORE -> List.of(
                    "Detect ore: Double-right-click while holding a compass. The compass is kept. Costs 1 mana times the square root of its level, rounded down. Nether quartz is not required.",
                    "Detect ore: One right-click says the biome you are in and the direction you face.",
                    "Detect ore: The largest nether quartz stack in your hotbar or inventory, not a bundle, adds the square root of its count, rounded. That many quartz are consumed from that stack.",
                    "Detect ore: That bonus and the quartz spent are capped at your skill, rounded down. Skill 4 spends at most 4 quartz.",
                    "Detect ore: Ores within 2 blocks of your height come first, then farther up or down, out to your rounded ability level minus the ore difficulty, through walls.",
                    "Detect ore: It tells you the ore and approximate distance. You only sense ores at or below your ability level.",
                    "Detect ore: coal 1, quartz 2, copper 3, iron 4, redstone 6, lapis 7, gold 8, emerald 9, diamond 11, ancient debris 13.");
            case SLOW -> List.of(
                    "Slow: Double-right-click while holding string. Costs 1 mana times the square root of its level, rounded down. Throws a web up to (ability level × 2 + 4) blocks.",
                    "Slow: It bursts on a creature or a solid block and slows creatures within (ability level) blocks of the landing.",
                    "Slow: The slow is 20% + 5% per ability level (max 80%) for (ability level × 6) seconds.",
                    "Slow: Above 100 health, both the slow and the duration are multiplied by 100 divided by that health.",
                    "Slow: It does not affect you, or any player closer to you than the hit. One string is consumed. Two in hand consume both and add +2.");
            case SENSE_EVIL -> List.of(
                    "Sense Evil: Double-right-click a spider eye to cast. Hold the click to eat it instead. Costs 1 mana times the square root of its level, rounded down.",
                    "Sense Evil: If a biome boss is spawned, you turn toward the nearest one and sparkle with a creepy aura for 6 seconds.",
                    "Sense Evil: If it is within 250 × ability level blocks, you also learn the rough distance.",
                    "Sense Evil: If none are spawned, you sparkle as with Healing. One spider eye is consumed. Two in hand consume both and add +2.",
                    "Sense Evil: Wise-teacher marks give off a red mist and a white outline through blocks for 1 minute times your ability level.",
                    "Sense Evil: Hostile mobs within 8 blocks times your ability level are outlined through solid blocks for 1 minute times that level.",
                    "Sense Evil: The outline time shows as a spider eye with your other ability durations.",
                    "Sense Evil: It says whether a biome boss can appear here. In a full chunk at Y=48 or above, it also says the alliance has cleared the area.");
            case SMITE_EVIL -> List.of(
                    "Magic Melee: Double-right-click while holding a golden sword or a heavy golden sword.",
                    "Magic Melee: A real cast costs 1/4 mana times the square root of its level, rounded down, and has no cooldown.",
                    "Magic Melee: Each step of that multiplier costs 1/4 mana, so 1/4 mana reaches level 3 and 1/2 mana reaches level 8.",
                    "Magic Melee: Below 1 it is practice. That spends 1 mana, starts the normal cooldown, gains one use, and does not strike.",
                    "Magic Melee: It strikes a hostile mob you are targeting, up to your ability level in blocks, with a normal melee attack from that sword.",
                    "Magic Melee: If that mob is not a hostile in reach, it does not choose another target.",
                    "Magic Melee: The strike includes enchantments, durability, and attack cooldown.",
                    "Magic Melee: With at least 1 mana, the crosshair turns gold on a hostile mob within that reach.",
                    "Magic Melee: A gold beam of light runs from you to that mob, and every player can see it.");
            case MASTER_BUILDER -> List.of(
                    "Master Builder: Double-right-click while holding a clay brick. Costs 1 mana times the square root of its level, rounded down. Lasts 30 seconds times your ability level.",
                    "Master Builder: While it lasts, you can place solid blocks in the air, and block reach increases by your ability level. Torch rules still apply.",
                    "Master Builder: Double-right-click again with a clay brick to cancel. If it ends and you still have mana, it spends the scaled mana and continues.",
                    "Master Builder: One brick is consumed. Two in hand consume both and add +2. Continuing gains skill as if you cast it again.",
                    "Master Builder: A renew spends a brick only when you are holding one, and that one adds +2.");
            case EMPOWER -> List.of(
                    "Empower: Double-right-click while holding glowstone dust. Lasts 30 seconds per ability level, and at least 30 seconds.",
                    "Empower: Costs 1 mana times the square root of its level, rounded down.",
                    "Empower: While it lasts, each later mana ability cast gains extra level equal to the square root of Empower's level.",
                    "Empower: Double-right-click again with glowstone dust to cancel.",
                    "Empower: One dust is consumed. Two in hand consume both and add +2.");
            case BATTERY -> List.of(
                    "Battery: Double-right-click in the air while holding a quartz block. Costs 1 mana times the square root of its level, rounded down.",
                    "Battery: With at least 1 mana, a short pool casts the highest level that mana can pay. 1 mana reaches level 3, and 2 mana reaches level 8.",
                    "Battery: Lasts 2 minutes per ability level, and at least 2 minutes.",
                    "Battery: While it lasts, mana regeneration is multiplied by 1 plus the square root of your ability level.",
                    "Battery: Double-right-click in the air again with a quartz block to cancel. It ends when your mana reaches your mana level.",
                    "Battery: It continues only while mana is below your level, you can pay that mana, and a quartz block is in hand. One block is consumed. Two in hand consume both and add +2.",
                    "Battery: When your hand is not a quartz block, a stack in the upper-left inventory slot continues it and spends 1 block.",
                    "Battery: When Battery is off and mana falls below half your mana level, that stack starts it and spends 1 block.",
                    "Battery: Continuing gains skill as if you cast it again.");
            case LAPIS_SHIELD -> List.of(
                    "Amethyst Shield: Double-right-click while holding an amethyst shard. A targeted character gets the shield. Otherwise it shields you.",
                    "Amethyst Shield: Costs 1 mana times the square root of its level, rounded down.",
                    "Amethyst Shield: It lasts 20 seconds times your ability level. A force field stays around that character until it ends.",
                    "Amethyst Shield: Damage up to that level is absorbed before armor or health. A hit within that level also skips harmful effects, such as poison.",
                    "Amethyst Shield: Amethyst, lapis, and each 20 seconds left pay for the block. One kind costs 1 per 3 points, two kinds 1 per 5, and all three 1 per 7, rounded up.",
                    "Amethyst Shield: Each block also shortens the shield by 10 seconds. Twenty seconds of duration fuel takes 30 seconds.",
                    "Amethyst Shield: The cost alternates those fuels, largest amount first. Items come from your hotbar or inventory, not a bundle, armor, or the offhand.",
                    "Amethyst Shield: If you cannot pay, the hit lands and the shield ends. It runs until it ends. A second click does not cancel it.",
                    "Amethyst Shield: One shard is consumed to cast. Two in hand consume both and add +2. One lapis lazuli in your hotbar or inventory is also consumed and adds another +2.");
            case WRITE_TOME -> List.of(
                    "Write Tome of the Wise: Double-right-click while holding a book at experience level 7 or higher. Costs 1 mana times the square root of its level, rounded down.",
                    "Write Tome of the Wise: Above level 30 and at 30 or below, it saves 80% plus 2% per ability level. Below 10 some is lost, and above 10 some is gained.",
                    "Write Tome of the Wise: Above level 30 only the excess is saved, and you return to exactly level 30. At level 30 or below, all experience is saved and you return to level 0.",
                    "Write Tome of the Wise: The tome names you and the experience it holds. That amount is stored on the book.",
                    "Write Tome of the Wise: One book makes one tome. Two or more add +2. Three, four, or five books make 2, 3, or 4 tomes and split the saved experience.",
                    "Write Tome of the Wise: More than five books still uses five, adds +2, and makes 4 tomes. One of those books is the +2 bonus.");
            case READ_TOME -> List.of(
                    "Read Tome of the Wise: Double-right-click a tome that holds experience, at any level. Below 1 the tome is kept.",
                    "Read Tome of the Wise: Costs 1 mana times the square root of its level, rounded down, and the tome.",
                    "Read Tome of the Wise: You gain 80% of the saved experience, plus 2% per ability level, above or below level 30. Sneak and right-click to open it instead.");
            case RESTORE_LIFE -> List.of(
                    "Restore Life: Double-right-click while holding a diamond, in the air, on a block, or on a player.",
                    "Restore Life: It targets a friendly player within 2 plus ability level blocks, the way Healing does, and otherwise you.",
                    "Restore Life: It gives one life. The target must have fewer lives than player.death.lives. Lives must be on, and Restore Life Available starts on.",
                    "Restore Life: If that life would still leave them below -6, they are set to -6.",
                    "Restore Life: It costs 1 mana times the square root of its level, rounded down.",
                    "Restore Life: With at least 1 mana, a short pool casts the highest level that mana can pay. 1 mana reaches level 3, and 2 mana reaches level 8.",
                    "Restore Life: Diamonds in your hotbar or inventory cost 17 minus their lives minus the level you cast, rounded down, and at least 3.",
                    "Restore Life: A missing requirement spends nothing and says what is required. Below 1, practice spends the 1 mana and keeps the diamonds.",
                    "Restore Life: Two or more diamonds in hand add +2. The price includes the diamonds in your hand.",
                    "Restore Life: After the life is given, the message says how many lives are still needed for full lives, and the total when it is above 0.");
            default -> null;
        };
    }

    public static List<String> helpKeys(String ability) {
        List<String> parts = helpParts(ability);
        if (parts == null) {
            return List.of();
        }
        String base = helpKey(ability);
        List<String> keys = new ArrayList<>(parts.size());
        for (int i = 0; i < parts.size(); i++) {
            keys.add(i == 0 ? base : base + "." + (i + 1));
        }
        return keys;
    }

    public static String helpFallback(String ability) {
        List<String> parts = helpParts(ability);
        if (parts == null) {
            return null;
        }
        return String.join(" ", parts);
    }

    public static final String INDEX_HELP_KEY = "tougher.ability.index.help";
    public static final String POWER_HELP_KEY = "tougher.ability.power.help";

    public static List<String> powerHelpLines() {
        return List.of(
                "Base power: skill, the square root of times you have used that ability, plus item bonuses, minus 2. Effective level is at least 0.",
                "A cast consumes one catalyst. Two in hand consume both for +2. One consumed catalyst adds nothing. Swords, hoes, and pickaxes are kept.",
                "A renew spends no catalyst unless you are holding it. Holding it spends one and adds +2.",
                "Gold armor adds 1 mana level after 90 seconds, then 180, 360, and 720 seconds more. Four pieces put on together reach +4 in 1350 seconds. A piece that comes off loses its bonus.",
                "A golden item held for 30 seconds, such as a golden hoe, adds 1 more mana level. Gold ingots, nuggets, and blocks do not.",
                "Below 1 the cast is practice: mana and focus are spent, the cooldown starts, and you gain one use. Read Tome keeps the tome.",
                "Redstone dust in the offhand adds half your skill, up to the square root of that stack rounded down. Success consumes that bonus, rounded down. Practice keeps the dust.",
                "Redstone dust in the offhand does not place when you right-click.",
                "Each cast costs its mana times the square root of its level, rounded down, without Empower or focus bonuses. Level 3 costs 1, level 8 costs 2, and level 35 costs 5.");
    }

    public static List<String> powerHelpKeys() {
        return List.of(
                POWER_HELP_KEY,
                "tougher.ability.power.help.2",
                "tougher.ability.power.help.3",
                "tougher.ability.power.help.4",
                "tougher.ability.power.help.5",
                "tougher.ability.power.help.6",
                "tougher.ability.power.help.7",
                "tougher.ability.power.help.8",
                "tougher.ability.power.help.9");
    }

    public static String powerHelpFallback() {
        return String.join(" ", powerHelpLines());
    }

    public static String indexHelpFallback() {
        return String.join(" ", indexHelpLines());
    }

    public static List<String> indexHelpKeys() {
        return List.of(
                INDEX_HELP_KEY,
                "tougher.ability.index.heal",
                "tougher.ability.index.iron_heart",
                "tougher.ability.index.flight",
                "tougher.ability.index.magic_arrow",
                "tougher.ability.index.grow",
                "tougher.ability.index.power_mine",
                "tougher.ability.index.detect_ore",
                "tougher.ability.index.slow",
                "tougher.ability.index.sense_evil",
                "tougher.ability.index.smite_evil",
                "tougher.ability.index.master_builder",
                "tougher.ability.index.redstone",
                "tougher.ability.index.battery",
                "tougher.ability.index.lapis_shield",
                "tougher.ability.index.write_tome",
                "tougher.ability.index.read_tome",
                "tougher.ability.index.restore_life",
                "tougher.ability.index.unlock",
                "tougher.ability.index.unlock.2",
                "tougher.ability.index.restore_life_keep",
                "tougher.ability.index.redstone_offhand",
                "tougher.ability.index.redstone_offhand_place",
                "tougher.ability.index.wise",
                "tougher.ability.index.wise.cap",
                "tougher.ability.index.wise.2",
                "tougher.ability.index.topic");
    }

    public static List<String> indexHelpLines() {
        return List.of(
                "Mana abilities — hold the item and press ? for details:",
                "Paper: Healing",
                "Iron ingot: Iron Heart",
                "Feather: Flight",
                "Nether quartz: Lightning",
                "Any hoe: Let it grow",
                "Any pickaxe: Power mining",
                "Compass: Detect ore",
                "String: Slow",
                "Spider eye: Sense Evil",
                "Golden sword or heavy golden sword: Magic Melee",
                "Clay brick: Master Builder",
                "Glowstone dust: Empower",
                "Quartz block: Battery",
                "Amethyst shard: Amethyst Shield",
                "Book: Write Tome of the Wise",
                "Tome: Read Tome of the Wise",
                "Diamond: Restore Life",
                "Every ability's level is its skill plus item bonuses, minus 2, and at least 0.",
                "Below 1 the cast is practice: mana and focus are spent, the cooldown starts, and you gain one use. Read Tome keeps the tome.",
                "Restore Life: a missing requirement spends nothing. Below 1, practice spends 1 mana and keeps the diamonds.",
                "Redstone dust in the offhand adds half your skill, up to the square root of that stack rounded down. Success consumes that bonus, rounded down. Practice keeps the dust.",
                "Redstone dust in the offhand does not place when you right-click.",
                "Hold a focus and he teaches that ability for half the house points in uses. At 24 points, 30 emeralds from inventory or either hand; each point above takes 2 off, down to free.",
                "Hold emeralds and he picks an ability at random for the house points. A ready hunt offers the lesson, and teaching gives the hunt. He names what to hold only then.",
                "Hold redstone blocks. He takes that hand stack only. The first gift takes 1, then up to 2, 3, and so on. Mana learning grows by the square root of the blocks he takes.",
                "Type /tougher ability help <name> for one ability.");
    }

    /** Growth applications: rounded ability level + hoe bonus, at least 1. */
    public static int growTimes(int manaLevel, int uses) {
        return growTimes(manaLevel, uses, 0);
    }

    public static int growTimes(int manaLevel, int uses, int hoeBonus) {
        return Math.max(1, (int) Math.round(power(manaLevel, uses, hoeBonus)));
    }

    /**
     * Unbreaking is rolled once, like a single hoe till. If that use would have
     * taken durability, the full {@link #GROW_HOE_DAMAGE} is applied; otherwise
     * none.
     */
    public static int growHoeDamageTaken(int unbreakingLevel, IntUnaryOperator nextIntExclusive) {
        int useTaken = HardenedBudget.applyUnbreaking(1, unbreakingLevel, nextIntExclusive);
        return useTaken > 0 ? GROW_HOE_DAMAGE : 0;
    }

    /**
     * Distinct random picks, without replacement. Each application targets a
     * different plant so one crop is not grown {@code times} stages.
     */
    public static <T> List<T> pickDistinctRandom(
            List<T> candidates, int times, IntUnaryOperator nextIntExclusive) {
        List<T> pool = new ArrayList<>(candidates);
        List<T> picked = new ArrayList<>();
        int n = Math.min(Math.max(0, times), pool.size());
        for (int i = 0; i < n; i++) {
            picked.add(pool.remove(nextIntExclusive.applyAsInt(pool.size())));
        }
        return picked;
    }

    /**
     * Index of the nearest other point to {@code (x,y,z)}, or -1. Points with
     * {@code skip[i]} true are ignored.
     */
    public static int nearestOtherIndex(
            int x, int y, int z, int[] xs, int[] ys, int[] zs, boolean[] skip) {
        if (xs == null || ys == null || zs == null) {
            return -1;
        }
        int n = Math.min(xs.length, Math.min(ys.length, zs.length));
        int best = -1;
        long bestDist = Long.MAX_VALUE;
        for (int i = 0; i < n; i++) {
            if (skip != null && i < skip.length && skip[i]) {
                continue;
            }
            if (xs[i] == x && ys[i] == y && zs[i] == z) {
                continue;
            }
            long dx = (long) xs[i] - x;
            long dy = (long) ys[i] - y;
            long dz = (long) zs[i] - z;
            long dist = dx * dx + dy * dy + dz * dz;
            if (best < 0 || dist < bestDist) {
                best = i;
                bestDist = dist;
            }
        }
        return best;
    }

    /** Mana a practice cast spends. Magic Melee practice spends a full point. */
    public static double practiceManaCost(String ability) {
        if (SMITE_EVIL.equals(ability)) {
            return MANA_COST;
        }
        return manaCost(ability);
    }

    public static double manaCost(String ability) {
        if (SMITE_EVIL.equals(ability)) {
            return SMITE_EVIL_MANA_COST;
        }
        if (DETECT_ORE.equals(ability)) {
            return DETECT_ORE_MANA_COST;
        }
        if (RESTORE_LIFE.equals(ability)) {
            return RESTORE_LIFE_MANA_COST;
        }
        return MANA_COST;
    }

    /** Every mana ability multiplies {@link #manaCost} by the square root of its price level, rounded down. */
    public static boolean manaScalesWithLevel(String ability) {
        return ability != null && !ability.isEmpty();
    }

    /**
     * Mana multiplier for a scaled cast: the square root of the level, rounded down, and at least 1.
     * Level 3 costs 1. Level 8 costs 2. Level 35 costs 5. A level below 1 still costs 1, so practice is not free.
     */
    public static int levelCostMultiplier(double level) {
        if (Double.isNaN(level) || level <= 0.0) {
            return 1;
        }
        int steps = (int) Math.floor(Math.sqrt(level) + 1.0e-9);
        return Math.max(1, steps);
    }

    /** Unit mana times {@link #levelCostMultiplier}. */
    public static double castManaCost(double unit, double level) {
        if (Double.isNaN(unit) || unit <= 0.0) {
            return 0.0;
        }
        return unit * levelCostMultiplier(level);
    }

    /**
     * Mana a real cast spends: the ability's mana times the square root of {@code level}, rounded down.
     * Pass the price level, without Empower, redstone, or focus bonuses.
     * Magic Melee's mana is 1/4, so each step of that multiplier costs 1/4. Practice uses {@link #practiceManaCost}.
     */
    public static double scaledManaCost(String ability, double level) {
        if (!manaScalesWithLevel(ability)) {
            return manaCost(ability);
        }
        return castManaCost(manaCost(ability), level);
    }

    /**
     * Price level mana can pay. The full level when mana pays {@link #scaledManaCost}.
     * Otherwise the highest level that mana can pay: one unit reaches 3, and two reach 8.
     * A level below 1 stays practice and is not raised. Below one unit of mana, the result is negative.
     * Pass the price level. {@link #castEffect} keeps Empower and focus bonuses on the effect.
     */
    public static double castLevel(String ability, double desired, double mana) {
        if (!manaScalesWithLevel(ability)) {
            return desired;
        }
        return affordableCastLevel(manaCost(ability), desired, mana);
    }

    /**
     * Highest price level {@code mana} can pay at {@code unit} mana per square-root step, rounded down.
     * A level below {@link #PRACTICE_LEVEL} is unchanged when mana covers one unit.
     */
    public static double affordableCastLevel(double unit, double desired, double mana) {
        if (Double.isNaN(unit) || unit <= 0.0) {
            return desired;
        }
        if (Double.isNaN(desired) || Double.isNaN(mana)) {
            return -1.0;
        }
        if (desired < PRACTICE_LEVEL) {
            return mana + 1.0e-9 >= unit ? desired : -1.0;
        }
        if (mana + 1.0e-9 >= castManaCost(unit, desired)) {
            return desired;
        }
        if (mana + 1.0e-9 < unit) {
            return -1.0;
        }
        double paidExact = Math.floor(mana / unit + 1.0e-9);
        if (paidExact < 1.0) {
            return -1.0;
        }
        if (paidExact > 1_000_000.0) {
            return desired;
        }
        int paid = (int) paidExact;
        long steps = (long) paid + 1L;
        double cap = (double) (steps * steps - 1L);
        if (cap < 1.0) {
            return -1.0;
        }
        if (cap + 1.0e-9 >= desired) {
            return desired;
        }
        return cap;
    }

    /**
     * Effect level when {@code priceLevel} sets the mana cost and {@code effect} already includes bonuses.
     * A short pool lowers the price level and keeps the bonus. An effect below 1 is unchanged.
     * Below one unit of mana the result is negative.
     */
    public static double castEffect(double priceLevel, double effect, double unit, double mana) {
        if (Double.isNaN(effect)) {
            return -1.0;
        }
        if (effect < PRACTICE_LEVEL) {
            return effect;
        }
        double price = Double.isNaN(priceLevel) ? 0.0 : priceLevel;
        double paid = affordableCastLevel(unit, Math.max(0.0, price), mana);
        if (paid < 0.0) {
            return -1.0;
        }
        if (price < PRACTICE_LEVEL) {
            return effect;
        }
        if (paid + 1.0e-9 >= price) {
            return effect;
        }
        return paid + (effect - price);
    }

    /**
     * Mana spent for a real cast priced at {@code priceLevel}. Bonuses are not part of that level.
     * A short pool charges the lowered price level. Below one unit, the full price is returned so a renewal can refuse it.
     */
    public static double pricedManaCost(String ability, double priceLevel, double mana) {
        double unit = manaCost(ability);
        double price = Double.isNaN(priceLevel) ? 0.0 : Math.max(0.0, priceLevel);
        if (price < PRACTICE_LEVEL) {
            return castManaCost(unit, price);
        }
        double paid = affordableCastLevel(unit, price, mana);
        if (paid < 0.0 || paid + 1.0e-9 >= price) {
            return castManaCost(unit, price);
        }
        return castManaCost(unit, paid);
    }

    public static boolean hasManaToUse(double currentMana) {
        return hasManaToUse(null, currentMana);
    }

    public static boolean hasManaToUse(String ability, double currentMana) {
        return currentMana >= manaCost(ability);
    }

    /** Healing may be cast with a honey bottle instead of mana, including at mana level 0. */
    public static boolean honeyWaivesHealMana(boolean hasHoneyBottle) {
        return hasHoneyBottle;
    }

    public static boolean hasManaToHeal(double currentMana, boolean hasHoneyBottle) {
        return hasManaToUse(HEAL, currentMana) || honeyWaivesHealMana(hasHoneyBottle);
    }

    /** Overlay hints for held catalysts start only after the first mana level. */
    public static boolean showsAbilityHints(int manaLevel) {
        return manaLevel > 0;
    }

    public static double skill(int uses) {
        return Math.sqrt(Math.max(0, uses));
    }

    /**
     * Fresh cast of a consumable catalyst. One held item is spent. Two or more
     * spend two. Tools and weapons are not passed through here.
     */
    public static int catalystConsumeCount(int stackCount) {
        if (stackCount <= 0) {
            return 0;
        }
        return stackCount == 1 ? 1 : 2;
    }

    /** +{@link #CATALYST_BONUS} only when a fresh cast spends two catalysts. */
    public static int catalystBonus(int stackCount) {
        return stackCount >= 2 ? CATALYST_BONUS : 0;
    }

    /** The backpack reserve spends one quartz block and adds no catalyst bonus. */
    public static int batteryReserveConsumeCount(int stackCount) {
        return stackCount >= 1 ? 1 : 0;
    }

    /**
     * Timer renew prefers a quartz block in hand. The reserve is used only when the hand is not one.
     * A held stack still spends two for +2. The reserve always spends one and adds nothing.
     */
    public static int batteryRenewConsumeCount(boolean handIsQuartzBlock, int handCount, int reserveCount) {
        if (handIsQuartzBlock) {
            return catalystConsumeCount(handCount);
        }
        return batteryReserveConsumeCount(reserveCount);
    }

    /** +2 only when the renew spends a held stack. The reserve adds nothing. */
    public static int batteryRenewBonus(boolean handIsQuartzBlock, int handCount) {
        return handIsQuartzBlock ? catalystBonus(handCount) : 0;
    }

    /** True when stored mana is under half the mana level. A level of 0 is never under half. */
    public static boolean belowHalfMana(double mana, int manaLevel) {
        if (manaLevel <= 0) {
            return false;
        }
        return mana + 1.0e-9 < manaLevel / 2.0;
    }

    /** True when mana crossed from at least half the mana level to under that half. */
    public static boolean fellBelowHalfMana(double previous, double current, int manaLevel) {
        if (manaLevel <= 0) {
            return false;
        }
        double half = manaLevel / 2.0;
        return previous + 1.0e-9 >= half && current + 1.0e-9 < half;
    }

    /** Auto-renew spends one held catalyst, and that one grants {@link #CATALYST_BONUS}. */
    public static int renewConsumeCount(int stackCount) {
        return stackCount >= 1 ? 1 : 0;
    }

    public static int renewCatalystBonus(int stackCount) {
        return stackCount >= 1 ? CATALYST_BONUS : 0;
    }

    public static boolean isLearned(Collection<String> learned, String ability) {
        return ability != null && learned != null && learned.contains(ability);
    }

    public record AbilitySkill(String id, String name, int uses, double skill) {}

    /** Learned abilities in catalog order, with skill {@code sqrt(uses)}. */
    public static List<AbilitySkill> playerSkills(Map<String, Integer> usesByAbility) {
        List<AbilitySkill> skills = new ArrayList<>();
        Map<String, Integer> uses = usesByAbility == null ? Map.of() : usesByAbility;
        for (String ability : ABILITY_IDS) {
            int count = uses.getOrDefault(ability, 0);
            if (count <= 0) {
                continue;
            }
            skills.add(new AbilitySkill(ability, nameFallback(ability), count, skill(count)));
        }
        return skills;
    }

    /**
     * Extra ability level from held supplies: extra catalyst in hand, hoe/pickaxe
     * material, the largest hotbar or backpack nether quartz stack for Detect ore,
     * charcoal in that same inventory for Lightning, and a phantom membrane there for Flight.
     * {@code quartzStack} is that one stack's count, not a sum and not a bundle.
     */
    public static int supplyBonus(
            String ability, String heldItemId, int heldCount, boolean redstone, int quartzStack) {
        return supplyBonus(ability, heldItemId, heldCount, redstone, quartzStack, false);
    }

    public static int supplyBonus(
            String ability,
            String heldItemId,
            int heldCount,
            boolean redstone,
            int quartzStack,
            boolean charcoal) {
        return supplyBonus(ability, heldItemId, heldCount, redstone, quartzStack, charcoal, false);
    }

    public static int supplyBonus(
            String ability,
            String heldItemId,
            int heldCount,
            boolean redstone,
            int quartzStack,
            boolean charcoal,
            boolean membrane) {
        return supplyBonus(ability, heldItemId, heldCount, redstone, quartzStack, charcoal, membrane, Integer.MAX_VALUE);
    }

    /**
     * {@code detectOreUses} caps the Detect ore quartz bonus at that skill, rounded down.
     * Other abilities ignore it. The shorter overloads pass a cap that does not bind.
     */
    public static int supplyBonus(
            String ability,
            String heldItemId,
            int heldCount,
            boolean redstone,
            int quartzStack,
            boolean charcoal,
            boolean membrane,
            int detectOreUses) {
        if (ability == null) {
            return 0;
        }
        int bonus = DETECT_ORE.equals(ability) ? detectOreQuartzBonus(quartzStack, detectOreUses) : 0;
        if (MAGIC_ARROW.equals(ability)) {
            bonus += charcoalArrowBonus(charcoal);
        }
        if (FLIGHT.equals(ability)) {
            bonus += flightMembraneBonus(membrane);
        }
        if (!ability.equals(abilityForItem(heldItemId))) {
            return bonus;
        }
        if (GROW.equals(ability)) {
            return bonus + growHoeBonus(heldItemId);
        }
        if (POWER_MINE.equals(ability)) {
            return bonus + pickaxeBonus(heldItemId);
        }
        if (DETECT_ORE.equals(ability) || SMITE_EVIL.equals(ability)) {
            return bonus;
        }
        if (MAGIC_ARROW.equals(ability) && heldCount > MISSILE_STORM_HAND) {
            return bonus;
        }
        return bonus + catalystBonus(heldCount);
    }

    /** Ability level before item bonuses: skill, {@code sqrt(uses)}. */
    public static double basePower(int uses) {
        return skill(uses);
    }

    /** {@link #basePower} plus optional consumed-item / hoe bonus. */
    public static double power(int manaLevel, int uses, int itemBonus) {
        return Math.max(0.0, basePower(uses)) + Math.max(0, itemBonus);
    }

    /** +2 when the hotbar or backpack holds charcoal. Bundles, armor, and the offhand do not count. */
    public static int charcoalArrowBonus(boolean hasCharcoal) {
        return hasCharcoal ? CHARCOAL_ARROW_BONUS : 0;
    }

    /** +3 when the hotbar or backpack holds a phantom membrane. Bundles, armor, and the offhand do not count. */
    public static int flightMembraneBonus(boolean hasMembrane) {
        return hasMembrane ? FLIGHT_MEMBRANE_BONUS : 0;
    }

    /** +2 when the hotbar or backpack holds lapis lazuli for an Amethyst Shield cast. One lapis is spent. */
    public static int lapisCastBonus(boolean hasLapis) {
        return hasLapis ? CATALYST_BONUS : 0;
    }

    /** Saved Fire bolt practice becomes Magic Arrow practice. */
    public static Map<String, Integer> foldFireBoltUses(Map<String, Integer> uses) {
        if (uses == null || !uses.containsKey(FIRE_BOLT)) {
            return uses == null ? Map.of() : uses;
        }
        Map<String, Integer> next = new HashMap<>(uses);
        int moved = Math.max(0, next.remove(FIRE_BOLT));
        if (moved > 0) {
            next.merge(MAGIC_ARROW, moved, Integer::sum);
        }
        return next;
    }

    /** Replaces a saved Fire bolt lesson with Magic Arrow and drops the duplicate. */
    public static List<String> foldFireBoltList(List<String> ids) {
        if (ids == null || !ids.contains(FIRE_BOLT)) {
            return ids == null ? List.of() : ids;
        }
        List<String> next = new ArrayList<>();
        for (String id : ids) {
            String ability = FIRE_BOLT.equals(id) ? MAGIC_ARROW : id;
            if (!next.contains(ability)) {
                next.add(ability);
            }
        }
        return next;
    }

    /** The later of the two cooldowns remains. */
    public static Map<String, Long> foldFireBoltLastUse(Map<String, Long> lastUse) {
        if (lastUse == null || !lastUse.containsKey(FIRE_BOLT)) {
            return lastUse == null ? Map.of() : lastUse;
        }
        Map<String, Long> next = new HashMap<>(lastUse);
        long fire = next.remove(FIRE_BOLT);
        long arrow = next.getOrDefault(MAGIC_ARROW, -1L);
        long kept = Math.max(arrow, fire);
        if (kept >= 0L) {
            next.put(MAGIC_ARROW, kept);
        }
        return next;
    }

    /** A wise teacher who offered Fire bolt now offers Lightning. Let there be light and Diamond Skin are retired. */
    public static String storedWiseAbility(String stored) {
        if (FIRE_BOLT.equals(stored)) {
            return MAGIC_ARROW;
        }
        if (LIGHT.equals(stored) || DIAMOND_SKIN.equals(stored)) {
            return "";
        }
        return stored;
    }

    /** Drops a retired ability from saved practice. */
    public static Map<String, Integer> dropAbilityUses(Map<String, Integer> uses, String retired) {
        if (uses == null || retired == null || !uses.containsKey(retired)) {
            return uses == null ? Map.of() : uses;
        }
        Map<String, Integer> next = new HashMap<>(uses);
        next.remove(retired);
        return next;
    }

    /** Drops a retired ability from a saved lesson list. */
    public static List<String> dropAbilityList(List<String> ids, String retired) {
        if (ids == null || retired == null || !ids.contains(retired)) {
            return ids == null ? List.of() : ids;
        }
        List<String> next = new ArrayList<>();
        for (String id : ids) {
            if (!retired.equals(id)) {
                next.add(id);
            }
        }
        return next;
    }

    /** Drops a retired ability's cooldown. */
    public static Map<String, Long> dropAbilityLastUse(Map<String, Long> lastUse, String retired) {
        if (lastUse == null || retired == null || !lastUse.containsKey(retired)) {
            return lastUse == null ? Map.of() : lastUse;
        }
        Map<String, Long> next = new HashMap<>(lastUse);
        next.remove(retired);
        return next;
    }

    /**
     * Effective level: skill plus item bonuses plus the world offset, floored at {@link #MIN_POWER}.
     * Mana level is not added. Empower's extra level is applied by the caller after this.
     */
    public static double power(String ability, int uses, int itemBonus, int levelOffset) {
        return power(ability, uses, itemBonus, levelOffset, 0);
    }

    /**
     * Same level, with offhand redstone added to skill before item bonuses and the offset.
     * {@code offhandRedstone} is that one stack. Zero leaves skill unchanged.
     */
    public static double power(String ability, int uses, int itemBonus, int levelOffset, int offhandRedstone) {
        double base = skill(uses) + redstoneSkillBoost(uses, offhandRedstone);
        return Math.max(MIN_POWER, base + Math.max(0, itemBonus) + levelOffset);
    }

    /** Floor of the square root of one offhand redstone stack. Zero when the stack is empty. */
    public static int redstoneDustCap(int stackCount) {
        if (stackCount <= 0) {
            return 0;
        }
        return (int) Math.floor(Math.sqrt(stackCount));
    }

    /**
     * Added to skill before item bonuses and the level offset.
     * Half of skill, and no more than {@link #redstoneDustCap(int)}.
     */
    public static double redstoneSkillBoost(int uses, int offhandCount) {
        int cap = redstoneDustCap(offhandCount);
        if (cap <= 0) {
            return 0.0;
        }
        return Math.min(skill(uses) * 0.5, cap);
    }

    /** Dust taken from the offhand when a cast succeeds. The bonus, rounded down. */
    public static int redstoneDustToConsume(int uses, int offhandCount) {
        double boost = redstoneSkillBoost(uses, offhandCount);
        if (!(boost > 0.0) || Double.isNaN(boost)) {
            return 0;
        }
        return (int) Math.floor(boost);
    }

    /** True when this level spends the cast and gains a use without taking effect. */
    public static boolean practices(String ability, double level) {
        return level < PRACTICE_LEVEL;
    }

    /**
     * Practices still needed after {@code uses} before skill plus the world offset
     * can cast with no redstone, catalyst, or Empower.
     * Zero means the next cast can succeed with no buffs.
     */
    public static int practicesUntilUnbuffed(String ability, int uses, int levelOffset) {
        int current = Math.max(0, uses);
        if (!practices(ability, unbuffedPower(ability, current, levelOffset))) {
            return 0;
        }
        double need = PRACTICE_LEVEL;
        double skillNeed = need - levelOffset;
        int target = current;
        if (skillNeed > 0.0) {
            double squared = skillNeed * skillNeed;
            if (squared >= Integer.MAX_VALUE) {
                target = Integer.MAX_VALUE;
            } else {
                target = (int) Math.ceil(squared - 1.0e-9);
            }
        }
        if (target < current) {
            target = current;
        }
        while (target < Integer.MAX_VALUE && practices(ability, unbuffedPower(ability, target, levelOffset))) {
            target++;
        }
        while (target > current && !practices(ability, unbuffedPower(ability, target - 1, levelOffset))) {
            target--;
        }
        long left = (long) target - current;
        if (left <= 0L) {
            return 0;
        }
        if (left > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        return (int) left;
    }

    /** Skill plus the world offset. Redstone, catalysts, and Empower are not included. */
    private static double unbuffedPower(String ability, int uses, int levelOffset) {
        return power(ability, uses, 0, levelOffset, 0);
    }

    /**
     * A write that would store nothing says so, except below the practice line.
     * Practice still spends the mana and the book and gains a use.
     */
    public static boolean writeTomeRefuses(int savedXp, int tomeParts, double level) {
        if (practices(WRITE_TOME, level)) {
            return false;
        }
        return savedXp <= 0 || tomeParts <= 0;
    }

    public static String powerLabel(double power) {
        double value = Math.max(0.0, power);
        if (Math.abs(value - Math.round(value)) < 1.0E-6) {
            return Long.toString(Math.round(value));
        }
        return String.format(java.util.Locale.ROOT, "%.1f", value);
    }

    public static boolean isMainInventorySlot(int slot) {
        return slot >= 0 && slot < MAIN_INVENTORY_SLOTS;
    }

    public static boolean autoRenews(String ability) {
        return FLIGHT.equals(ability)
                || IRON_HEART.equals(ability)
                || MASTER_BUILDER.equals(ability)
                || BATTERY.equals(ability);
    }

    /**
     * Diamonds Restore Life takes from the hotbar and backpack.
     * 17 minus the target's lives, minus the caster's effective level rounded down, and at least 3.
     */
    public static int restoreLifeDiamonds(int targetLives, double effectiveLevel) {
        int fromLevel = (int) Math.floor(Math.max(0.0, effectiveLevel));
        return Math.max(RESTORE_LIFE_DIAMOND_MIN, RESTORE_LIFE_DIAMOND_BASE - targetLives - fromLevel);
    }

    public static double healRange(double power) {
        return HEAL_BASE_RANGE + Math.max(0.0, power);
    }

    /** Other-player range: 2 + ability level. */
    public static double ironHeartRange(double power) {
        return healRange(power);
    }

    /** Extra max health (health points) equal to ability level. */
    public static float ironHeartHealth(double power) {
        return (float) Math.max(0.0, power);
    }

    /** Duration in ticks: ability level minutes. */
    public static int ironHeartDurationTicks(double power) {
        return Math.max(0, (int) Math.round(Math.max(0.0, power) * IRON_HEART_SECONDS_PER_POWER * 20.0));
    }

    /** Duration in ticks: 30 seconds per point of effective ability level. */
    public static int masterBuilderDurationTicks(double power) {
        return Math.max(0, (int) Math.round(Math.max(0.0, power) * MASTER_BUILDER_SECONDS_PER_POWER * 20.0));
    }

    /** Duration in ticks: 30 seconds per ability level, and at least 30 seconds. */
    public static int empowerDurationTicks(double power) {
        int ticks = (int) Math.round(Math.max(0.0, power) * EMPOWER_SECONDS_PER_POWER * 20.0);
        return Math.max(EMPOWER_MIN_SECONDS * 20, ticks);
    }

    /** Extra effective level on later casts while Empower is active. */
    public static double empowerCastBonus(double empowerLevel) {
        if (empowerLevel <= 0.0) {
            return 0.0;
        }
        return Math.sqrt(empowerLevel);
    }

    /** Duration in ticks: 2 minutes per ability level, and at least 2 minutes. */
    public static int batteryDurationTicks(double power) {
        int ticks = (int) Math.round(Math.max(0.0, power) * BATTERY_SECONDS_PER_POWER * 20.0);
        return Math.max(BATTERY_MIN_SECONDS * 20, ticks);
    }

    /** Duration in ticks: 20 seconds per ability level. */
    public static int lapisShieldDurationTicks(double power) {
        return Math.max(0, (int) Math.round(Math.max(0.0, power) * LAPIS_SHIELD_SECONDS_PER_POWER * 20.0));
    }

    /** Ticks a Sense Evil cast keeps marks and nearby hostiles outlined: 1 minute per effective level. */
    public static int senseMarkOutlineTicks(double power) {
        return Math.max(0, (int) Math.round(Math.max(0.0, power) * SENSE_OUTLINE_SECONDS_PER_POWER * 20.0));
    }

    /** Reach of the Sense Evil hostile outline: 8 blocks per effective level. */
    public static double senseHostileRange(double power) {
        return SENSE_HOSTILE_BLOCKS_PER_POWER * Math.max(0.0, power);
    }

    /** True when a hostile this far away, as a squared distance, is inside {@link #senseHostileRange}. */
    public static boolean senseHostileInRange(double distanceSquared, double power) {
        if (distanceSquared < 0.0) {
            return false;
        }
        double range = senseHostileRange(power);
        return range > 0.0 && distanceSquared <= range * range;
    }

    /**
     * Mana regen multiplier while Battery lasts: {@code 1 + sqrt(level)}.
     * Effective level is at least 1, so a non-positive level still multiplies by 2.
     */
    public static double batteryRegenMultiplier(double power) {
        return 1.0 + Math.sqrt(Math.max(1.0, power));
    }

    public static double fireRange(double power) {
        return FIRE_BASE_RANGE + Math.max(0.0, power) * 2.0;
    }

    /**
     * Levels added for a Lightning cast when the hand holds more than {@link #MISSILE_STORM_HAND}
     * nether quartz. That added amount is the base level, rounded down, and at most the square root of the
     * stack, rounded down. Two or three quartz keep the ordinary catalyst bonus instead.
     */
    public static int missileStormArrowBonus(double baseLevel, int heldArrows) {
        if (heldArrows <= MISSILE_STORM_HAND || !(baseLevel > 0.0)) {
            return 0;
        }
        int cap = (int) Math.floor(Math.sqrt(heldArrows));
        int doubling = (int) Math.floor(baseLevel);
        if (cap <= 0 || doubling <= 0) {
            return 0;
        }
        return Math.min(doubling, cap);
    }

    /** Nether quartz spent by one Lightning cast. Four quartz still costs 2 when the bonus is 2. */
    public static int missileStormArrowsToConsume(double baseLevel, int heldArrows) {
        if (heldArrows <= 0) {
            return 0;
        }
        if (heldArrows <= MISSILE_STORM_HAND) {
            return catalystConsumeCount(heldArrows);
        }
        int bonus = missileStormArrowBonus(baseLevel, heldArrows);
        return bonus <= 0 ? 1 : Math.min(heldArrows, bonus);
    }

    /** Effective level after the Lightning quartz bonus. Other abilities are unchanged. */
    public static double missileStormLevel(double baseLevel, int heldArrows) {
        return baseLevel + missileStormArrowBonus(baseLevel, heldArrows);
    }

    /** Shots in the volley, and the magic damage of each one: the effective level, rounded down. */
    public static int projectileDamage(double power) {
        return Math.max(0, (int) Math.floor(Math.max(0.0, power)));
    }

    /** Seconds a charcoal-fed Lightning bolt burns its target. This stays the rounded ability level. */
    public static int projectileBurnSeconds(double power) {
        return Math.max(0, (int) Math.round(Math.max(0.0, power)));
    }

    /**
     * One target index per shot. A nearer aim score is preferred. A shot goes to a hostile that can
     * take the whole hit, then to one that is still alive, then stacks on the nearest living hostile.
     */
    public static int[] assignMissileShots(int shots, int damage, double[] health, double[] aimScore) {
        if (shots <= 0 || health == null || health.length == 0) {
            return new int[0];
        }
        int hit = Math.max(0, damage);
        double[] left = new double[health.length];
        for (int i = 0; i < health.length; i++) {
            left[i] = health[i];
        }
        int[] assigned = new int[shots];
        for (int shot = 0; shot < shots; shot++) {
            int pick = missileCandidate(health, left, aimScore, hit, true);
            if (pick < 0) {
                pick = missileCandidate(health, left, aimScore, hit, false);
            }
            if (pick < 0) {
                pick = missileCandidate(health, null, aimScore, hit, false);
            }
            assigned[shot] = pick;
            if (pick >= 0 && hit > 0) {
                left[pick] -= hit;
            }
        }
        return assigned;
    }

    /**
     * Lowest aim score among living hostiles. {@code requireFull} keeps a target whose remaining
     * health can absorb {@code hit}. Otherwise any remaining health above 0 qualifies. A null
     * {@code left} uses the original health, so a later shot may stack after the target is spent.
     */
    private static int missileCandidate(
            double[] health, double[] left, double[] aimScore, int hit, boolean requireFull) {
        int best = -1;
        double bestAim = 0.0;
        for (int i = 0; i < health.length; i++) {
            if (!(health[i] > 0.0)) {
                continue;
            }
            double pool = left == null ? health[i] : left[i];
            if (left == null) {
                if (!(pool > 0.0)) {
                    continue;
                }
            } else if (requireFull) {
                if (pool < hit) {
                    continue;
                }
            } else if (!(pool > 0.0)) {
                continue;
            }
            double score = aimScore == null || i >= aimScore.length ? 0.0 : aimScore[i];
            if (best < 0 || score < bestAim) {
                best = i;
                bestAim = score;
            }
        }
        return best;
    }

    /**
     * Index of the point nearest the aim ray {@code origin + t * look} with
     * {@code 0 ≤ t ≤ range}. Behind the origin or past range is ignored. -1 if none.
     */
    public static int nearestAlongAim(
            double ox,
            double oy,
            double oz,
            double dx,
            double dy,
            double dz,
            double range,
            double[] xs,
            double[] ys,
            double[] zs) {
        if (xs == null || ys == null || zs == null) {
            return -1;
        }
        int n = Math.min(xs.length, Math.min(ys.length, zs.length));
        double lookLen = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (n <= 0 || lookLen < 1.0e-9 || range <= 0.0) {
            return -1;
        }
        double lx = dx / lookLen;
        double ly = dy / lookLen;
        double lz = dz / lookLen;
        int best = -1;
        double bestOff = Double.POSITIVE_INFINITY;
        double bestT = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            double px = xs[i] - ox;
            double py = ys[i] - oy;
            double pz = zs[i] - oz;
            double t = px * lx + py * ly + pz * lz;
            if (t < 0.0 || t > range) {
                continue;
            }
            double offx = xs[i] - (ox + lx * t);
            double offy = ys[i] - (oy + ly * t);
            double offz = zs[i] - (oz + lz * t);
            double off = offx * offx + offy * offy + offz * offz;
            if (off < bestOff || (off == bestOff && t < bestT)) {
                best = i;
                bestOff = off;
                bestT = t;
            }
        }
        return best;
    }

    /**
     * New velocity steering toward {@code (tx,ty,tz)}, keeping speed. {@code homing}
     * is 0–1 how much of the direction comes from the target.
     */
    public static double[] seekDelta(
            double px,
            double py,
            double pz,
            double vx,
            double vy,
            double vz,
            double tx,
            double ty,
            double tz,
            double homing) {
        double dx = tx - px;
        double dy = ty - py;
        double dz = tz - pz;
        double tlen = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (tlen < 1.0e-6) {
            return new double[] {vx, vy, vz};
        }
        dx /= tlen;
        dy /= tlen;
        dz /= tlen;
        double speed = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (speed < 0.05) {
            speed = FIRE_BOLT_SPEED;
        }
        double nx = vx;
        double ny = vy;
        double nz = vz;
        double nlen = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nlen < 1.0e-6) {
            nx = dx;
            ny = dy;
            nz = dz;
        } else {
            nx /= nlen;
            ny /= nlen;
            nz /= nlen;
        }
        double blend = Math.min(1.0, Math.max(0.0, homing));
        double hx = nx * (1.0 - blend) + dx * blend;
        double hy = ny * (1.0 - blend) + dy * blend;
        double hz = nz * (1.0 - blend) + dz * blend;
        double hlen = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (hlen < 1.0e-6) {
            return new double[] {vx, vy, vz};
        }
        double scale = speed / hlen;
        return new double[] {hx * scale, hy * scale, hz * scale};
    }

    public static int flightDurationTicks(double power) {
        return Math.max(1, (int) Math.round(Math.max(0.0, power) * FLIGHT_SECONDS_PER_POWER * 20.0));
    }

    public static int powerMineDurationTicks(double power) {
        return Math.max(1, (int) Math.round(Math.max(0.0, power) * POWER_MINE_SECONDS_PER_POWER * 20.0));
    }

    /** Rounded ability level used for detect-ore range and ore-tier gating. */
    public static int detectOreSkill(double power) {
        return Math.max(0, (int) Math.round(Math.max(0.0, power)));
    }

    /**
     * Cube reach for one ore: rounded ability level, minus that ore's difficulty.
     * Never negative.
     */
    public static int detectOreRange(double power, int difficulty) {
        int range = DETECT_ORE_BASE_RANGE
                + DETECT_ORE_RANGE_PER_POWER * detectOreSkill(power)
                - Math.max(0, difficulty);
        return Math.max(0, range);
    }

    /** Farthest cube in a scan: coal, the easiest ore, when the player can sense it. */
    public static int detectOreScanRange(double power) {
        if (detectOreSkill(power) < 1) {
            return 0;
        }
        return detectOreRange(power, 1);
    }

    /** True when a block is inside the detect-ore cube of {@code range}. */
    public static boolean withinDetectOreReach(int px, int py, int pz, int x, int y, int z, int range) {
        return Math.abs(x - px) <= range && Math.abs(y - py) <= range && Math.abs(z - pz) <= range;
    }

    /** True when {@code oreY} is within {@link #DETECT_ORE_LEVEL_BAND} of the player's block height. */
    public static boolean inDetectOreLevelBand(int oreY, int playerY) {
        return Math.abs(oreY - playerY) <= DETECT_ORE_LEVEL_BAND;
    }

    /** How far the web flies: ability level × 2 + 4 blocks. */
    public static double slowProjectileRange(double power) {
        return Math.max(0.0, power) * 2.0 + 4.0;
    }

    /** Burst radius around the landing: the ability level, in blocks. */
    public static double slowBlastRadius(double power) {
        return Math.max(0.0, power);
    }

    /**
     * Full effect at {@link #SLOW_TOUGH_HEALTH} or below. Above that, both the
     * speed penalty and the duration scale by {@code 100 / health}.
     */
    public static double slowHealthFactor(double maxHealth) {
        if (!(maxHealth > SLOW_TOUGH_HEALTH)) {
            return 1.0;
        }
        return SLOW_TOUGH_HEALTH / maxHealth;
    }

    /**
     * Caster is never slowed. Another player is skipped when they are closer to
     * the caster than the hit. Mobs are not skipped for distance.
     */
    public static boolean slowAffects(
            boolean caster, boolean player, double distanceFromCaster, double targetDistanceFromCaster) {
        if (caster) {
            return false;
        }
        return !player || distanceFromCaster >= targetDistanceFromCaster;
    }

    public static int slowDurationTicks(double power) {
        return Math.max(0, (int) Math.round(Math.max(0.0, power) * SLOW_SECONDS_PER_POWER * 20.0));
    }

    /** Unscaled duration times {@link #slowHealthFactor}. */
    public static int slowDurationTicks(double power, double maxHealth) {
        int base = slowDurationTicks(power);
        if (base <= 0) {
            return 0;
        }
        return Math.max(0, (int) Math.round(base * slowHealthFactor(maxHealth)));
    }

    /**
     * Movement-speed reduction from 0 to {@link #SLOW_MAX}, then scaled by
     * {@link #slowHealthFactor} when max health is above 100.
     */
    public static double slowAmount(double power, double maxHealth) {
        double amount = SLOW_BASE + SLOW_PER_POWER * Math.max(0.0, power);
        if (amount > SLOW_MAX) {
            amount = SLOW_MAX;
        }
        return amount * slowHealthFactor(maxHealth);
    }

    /**
     * Rounded square root of one nether quartz stack, before the skill cap.
     * Zero when there is no stack. {@code stackCount} is the largest hotbar or
     * backpack stack, not a sum and not items inside a bundle.
     */
    public static int detectOreQuartzBonus(int stackCount) {
        if (stackCount <= 0) {
            return 0;
        }
        return (int) Math.round(Math.sqrt(stackCount));
    }

    /** Detect ore skill, {@code sqrt(uses)}, rounded down. This caps the quartz bonus and the quartz spent. */
    public static int detectOreQuartzCap(int uses) {
        if (uses <= 0) {
            return 0;
        }
        return (int) Math.floor(skill(uses));
    }

    /**
     * {@link #detectOreQuartzBonus(int)} capped at {@link #detectOreQuartzCap(int)}.
     * A real cast consumes this many from that stack.
     */
    public static int detectOreQuartzBonus(int stackCount, int uses) {
        return Math.min(detectOreQuartzBonus(stackCount), detectOreQuartzCap(uses));
    }

    /** Same count as {@link #detectOreQuartzBonus(int, int)}. */
    public static int detectOreQuartzConsumeCount(int stackCount, int uses) {
        return detectOreQuartzBonus(stackCount, uses);
    }

    /** Uncapped stack term. Casts use {@link #detectOreQuartzConsumeCount(int, int)}. */
    public static int detectOreQuartzConsumeCount(int stackCount) {
        return detectOreQuartzBonus(stackCount);
    }

    /** {@code stackCount} is the largest main-inventory nether quartz stack, capped by skill. */
    public static int detectOreItemBonus(int stackCount, int uses) {
        return detectOreQuartzBonus(stackCount, uses);
    }

    /** Uncapped stack term. Casts use {@link #detectOreItemBonus(int, int)}. */
    public static int detectOreItemBonus(int stackCount) {
        return detectOreQuartzBonus(stackCount);
    }

    public static double senseEvilRange(double power) {
        return SENSE_EVIL_RANGE_PER_POWER * Math.max(0.0, power);
    }

    /** Melee projection range in blocks: the effective ability level. */
    public static double smiteRange(double power) {
        return Math.max(0.0, power);
    }

    public static boolean senseEvilShowsDistance(double distance, double power) {
        return distance >= 0.0 && distance <= senseEvilRange(power);
    }

    public static int roughBlocks(double distance) {
        return (int) Math.round(Math.max(0.0, distance));
    }

    /** Rounded 3D block distance from the player to the deposit's nearest ore. */
    public static int depositDistanceBlocks(OreDeposit deposit) {
        if (deposit == null) {
            return 0;
        }
        return roughBlocks(Math.sqrt(Math.max(0L, deposit.distSqr())));
    }

    public static String detectOreFoundFallback(String family, int blocks) {
        String name = family == null || family.isEmpty() ? "ore" : family;
        return "The compass pulls toward " + name + " (roughly " + Math.max(0, blocks) + " blocks away).";
    }

    /**
     * Index of the nearest 3D point to {@code (ox,oy,oz)}, or -1 if none.
     */
    public static int nearestPointIndex(
            double ox, double oy, double oz, double[] xs, double[] ys, double[] zs) {
        if (xs == null || ys == null || zs == null) {
            return -1;
        }
        int n = Math.min(xs.length, Math.min(ys.length, zs.length));
        int best = -1;
        double bestDist = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            double dx = xs[i] - ox;
            double dy = ys[i] - oy;
            double dz = zs[i] - oz;
            double dist = dx * dx + dy * dy + dz * dz;
            if (best < 0 || dist < bestDist) {
                best = i;
                bestDist = dist;
            }
        }
        return best;
    }

    public static String senseEvilFoundFallback() {
        return "You sense an ominous presence ahead...";
    }

    public static String senseEvilFoundNearFallback(int blocks) {
        return senseEvilFoundFallback() + " (roughly " + Math.max(0, blocks) + " blocks away)";
    }

    public static String senseEvilNoneFallback() {
        return "You do not sense any powerful evil yet.  More exploring may be necessary...";
    }

    public static String senseEvilAreaSafeFallback() {
        return "This area is safe from great evil appearing...";
    }

    public static String senseEvilAreaRiskFallback() {
        return "This area could have great evil appear...";
    }

    public static String senseEvilClearedFallback() {
        return "This area has been cleared for the alliance!";
    }

    /** Minecraft yaw: 0 looks +Z (south), 90 looks −X (west). */
    public static float lookYaw(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** Minecraft pitch: 0 is horizontal, 90 looks down, −90 looks up. */
    public static float lookPitch(double dx, double dy, double dz) {
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        return (float) Math.toDegrees(Math.atan2(-dy, horizontal));
    }

    /** Family key for ranking: deepslate_iron_ore and iron_ore both become "iron". */
    public static String oreFamily(String blockId) {
        if (blockId == null || blockId.isEmpty()) {
            return "";
        }
        int slash = blockId.indexOf(':');
        String path = slash >= 0 ? blockId.substring(slash + 1) : blockId;
        if (path.startsWith("deepslate_")) {
            path = path.substring("deepslate_".length());
        }
        if ("ancient_debris".equals(path)) {
            return "ancient_debris";
        }
        if ("nether_gold_ore".equals(path)) {
            return "gold";
        }
        if ("nether_quartz_ore".equals(path)) {
            return "quartz";
        }
        if (path.endsWith("_ore")) {
            return path.substring(0, path.length() - 4);
        }
        return "";
    }

    /**
     * Higher is better. Deepslate uses the same family as the stone variant.
     * Type outweighs vein size when scoring deposits.
     */
    /**
     * Minimum rounded Detect ore skill to sense this ore. 0 means not an ore.
     * Coal 1, quartz 2, copper 3, iron 4, redstone 6, lapis 7, gold 8, emerald 9,
     * diamond 11, ancient debris 13.
     */
    public static int oreDetectLevel(String blockId) {
        return switch (oreFamily(blockId)) {
            case "coal" -> 1;
            case "quartz" -> 2;
            case "copper" -> 3;
            case "iron" -> 4;
            case "redstone" -> 6;
            case "lapis" -> 7;
            case "gold" -> 8;
            case "emerald" -> 9;
            case "diamond" -> 11;
            case "ancient_debris" -> 13;
            default -> 0;
        };
    }

    public static int oreValue(String blockId) {
        int level = oreDetectLevel(blockId);
        return level > 0 ? level * 10 : 0;
    }

    public static boolean isDetectableOre(String blockId) {
        return oreDetectLevel(blockId) > 0;
    }

    public static boolean canDetectOre(String blockId, double power) {
        int required = oreDetectLevel(blockId);
        return required > 0 && detectOreSkill(power) >= required;
    }

    public static String oreFamilyLabel(String family) {
        if (family == null || family.isEmpty()) {
            return "ore";
        }
        if ("ancient_debris".equals(family)) {
            return "ancient debris";
        }
        if ("lapis".equals(family)) {
            return "lapis lazuli";
        }
        return family.replace('_', ' ');
    }

    /**
     * Deposit score: ore value dominates, then vein size. {@code look*} is the
     * closest block of the vein to the player.
     */
    public record OreDeposit(String family, int value, int size, int lookX, int lookY, int lookZ, long distSqr) {
        public int score() {
            return value * 1000 + Math.min(Math.max(0, size), 999);
        }
    }

    /** One ore block found in the detect-ore scan. */
    public record OreSample(String blockId, int x, int y, int z) {}

    public static long blockDistSqr(int x1, int y1, int z1, int x2, int y2, int z2) {
        long dx = (long) x1 - x2;
        long dy = (long) y1 - y2;
        long dz = (long) z1 - z2;
        return dx * dx + dy * dy + dz * dz;
    }

    /**
     * Face-adjacent (6-connected) clusters of the same ore family. Deepslate and
     * stone variants of one metal count as one deposit.
     */
    public static List<OreDeposit> clusterDeposits(List<OreSample> samples, int px, int py, int pz) {
        if (samples == null || samples.isEmpty()) {
            return List.of();
        }
        record Cell(int x, int y, int z) {}
        Map<Cell, OreSample> byCell = new HashMap<>();
        for (OreSample sample : samples) {
            if (sample == null || !isDetectableOre(sample.blockId())) {
                continue;
            }
            byCell.putIfAbsent(new Cell(sample.x(), sample.y(), sample.z()), sample);
        }
        Set<Cell> visited = new HashSet<>();
        List<OreDeposit> deposits = new ArrayList<>();
        for (OreSample start : byCell.values()) {
            Cell startCell = new Cell(start.x(), start.y(), start.z());
            if (!visited.add(startCell)) {
                continue;
            }
            String family = oreFamily(start.blockId());
            int value = oreValue(start.blockId());
            int size = 0;
            int lookX = start.x();
            int lookY = start.y();
            int lookZ = start.z();
            long bestDist = blockDistSqr(px, py, pz, start.x(), start.y(), start.z());
            ArrayDeque<Cell> queue = new ArrayDeque<>();
            queue.add(startCell);
            while (!queue.isEmpty()) {
                Cell cell = queue.removeFirst();
                OreSample sample = byCell.get(cell);
                if (sample == null) {
                    continue;
                }
                size++;
                long dist = blockDistSqr(px, py, pz, sample.x(), sample.y(), sample.z());
                if (dist < bestDist) {
                    bestDist = dist;
                    lookX = sample.x();
                    lookY = sample.y();
                    lookZ = sample.z();
                }
                for (int[] delta : ORE_NEIGHBORS) {
                    Cell next = new Cell(cell.x() + delta[0], cell.y() + delta[1], cell.z() + delta[2]);
                    OreSample neighbor = byCell.get(next);
                    if (neighbor == null || !family.equals(oreFamily(neighbor.blockId()))) {
                        continue;
                    }
                    if (visited.add(next)) {
                        queue.add(next);
                    }
                }
            }
            deposits.add(new OreDeposit(family, value, size, lookX, lookY, lookZ, bestDist));
        }
        return deposits;
    }

    /**
     * Best deposit in the scan. Ore within {@link #DETECT_ORE_LEVEL_BAND} blocks of
     * the player's height wins over anything farther up or down. Inside that band,
     * and when the band is empty, {@link #bestDeposit} still picks by value, then size.
     */
    public static OreDeposit bestDepositAtPlayerLevel(List<OreSample> samples, int px, int py, int pz) {
        List<OreSample> nearLevel = new ArrayList<>();
        if (samples != null) {
            for (OreSample sample : samples) {
                if (sample != null && inDetectOreLevelBand(sample.y(), py)) {
                    nearLevel.add(sample);
                }
            }
        }
        OreDeposit atLevel = bestDeposit(clusterDeposits(nearLevel, px, py, pz));
        if (atLevel != null) {
            return atLevel;
        }
        return bestDeposit(clusterDeposits(samples, px, py, pz));
    }

    public static OreDeposit bestDeposit(List<OreDeposit> deposits) {
        if (deposits == null || deposits.isEmpty()) {
            return null;
        }
        OreDeposit best = null;
        for (OreDeposit deposit : deposits) {
            if (deposit == null) {
                continue;
            }
            if (best == null
                    || deposit.score() > best.score()
                    || deposit.score() == best.score() && deposit.distSqr() < best.distSqr()) {
                best = deposit;
            }
        }
        return best;
    }

    /** Sneaking stops flight only while standing on a block. In the air, sneak still descends. */
    public static boolean flightStops(boolean sneaking, boolean onBlock) {
        return sneaking && onBlock;
    }

    public static double flightLaunchY(double currentY) {
        return Math.max(currentY, FLIGHT_LAUNCH_Y);
    }

    public static float flightSpeed(double power) {
        double scale = Math.max(0.0, power) / FLIGHT_WALKING_POWER;
        if (scale > 1.0) {
            scale = 1.0;
        }
        return (float) (WALKING_FLY_SPEED * scale * FLIGHT_SPEED_FACTOR);
    }

    /**
     * 2 minutes minus 3 seconds per (mana level + skill), minimum 1 second.
     * Hits the 1-second floor at combined rating 40.
     */
    public static int cooldownTicks(int manaLevel, int uses) {
        double points = Math.max(0, manaLevel) + skill(uses);
        int ticks = COOLDOWN_BASE_TICKS - (int) Math.round(points * COOLDOWN_REDUCE_PER_POINT_TICKS);
        return Math.max(COOLDOWN_MIN_TICKS, ticks);
    }

    /**
     * Learned Magic Melee has no cooldown. Practice uses {@link #cooldownTicks(int, int)}
     * when {@code power} is below {@link #PRACTICE_LEVEL}. Every other ability ignores {@code power}.
     */
    public static int cooldownTicks(String ability, int manaLevel, int uses, double power) {
        if (SMITE_EVIL.equals(ability)) {
            if (practices(ability, power)) {
                return cooldownTicks(manaLevel, uses);
            }
            return 0;
        }
        return cooldownTicks(ability, manaLevel, uses);
    }

    /** Learned Magic Melee has no cooldown. Every other ability uses {@link #cooldownTicks(int, int)}. */
    public static int cooldownTicks(String ability, int manaLevel, int uses) {
        if (SMITE_EVIL.equals(ability)) {
            return 0;
        }
        return cooldownTicks(manaLevel, uses);
    }

    public static int remainingCooldownTicks(long now, long lastUseTick, int cooldownTicks) {
        if (lastUseTick < 0L || cooldownTicks <= 0) {
            return 0;
        }
        long elapsed = now - lastUseTick;
        if (elapsed >= cooldownTicks) {
            return 0;
        }
        return (int) (cooldownTicks - elapsed);
    }

    public static String cooldownLabel(int remainingTicks) {
        int seconds = Math.max(1, (int) Math.ceil(remainingTicks / 20.0));
        if (seconds == 1) {
            return "1 second";
        }
        return seconds + " seconds";
    }
}
