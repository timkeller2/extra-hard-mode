package dev.extrahardmode.feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Player-facing Tougher help text. Minecraft-free so JUnit can cover it.
 *
 * <p>Each line is one chat message. Minecraft cannot scroll inside a message
 * and only keeps about 100 wrapped lines, so a line stays short and a subject
 * is its own topic.
 */
public final class EhmHelp {
    /** About three wrapped lines at a narrower-than-default chat width. */
    public static final int MAX_LINE_CHARS = 180;

    public static final String HOMES_HELP_PREFIX = "tougher.help.homes.";
    public static final String COMMANDS_KEY = "tougher.command.help";
    public static final String COMMANDS_FALLBACK =
            "Staff (operator): /tougher version|enabled [world]|reload|debug|bypass|set <module> <bool>|areas <count>|enable|disable (/ehm still works)";
    public static final String UNKNOWN_TOPIC_KEY = "tougher.help.unknown";
    public static final String UNKNOWN_TOPIC_FALLBACK =
            "Unknown help topic '%s'. Type /tougher help for the topic list.";
    public static final String UNKNOWN_ABILITY_KEY = "tougher.ability.unknown";
    public static final String UNKNOWN_ABILITY_FALLBACK =
            "Unknown ability '%s'. Type /tougher ability help for the list.";

    private EhmHelp() {}

    /** One chat page: translation keys aligned with fallback lines. */
    public record Page(List<String> keys, List<String> lines) {
        public Page {
            keys = List.copyOf(keys);
            lines = List.copyOf(lines);
        }

        public static Page of(String keyPrefix, List<String> lines) {
            List<String> keys = new ArrayList<>(lines.size());
            for (int i = 0; i < lines.size(); i++) {
                keys.add(keyPrefix + (i + 1));
            }
            return new Page(keys, lines);
        }

        public static Page concat(Page... pages) {
            List<String> keys = new ArrayList<>();
            List<String> lines = new ArrayList<>();
            for (Page page : pages) {
                if (page == null) {
                    continue;
                }
                keys.addAll(page.keys);
                lines.addAll(page.lines);
            }
            return new Page(keys, lines);
        }
    }

    public static List<String> topicSuggestions() {
        List<String> topics = new ArrayList<>();
        topics.addAll(List.of(
                "mining",
                "building",
                "torches",
                "hunger",
                "farming",
                "crops",
                "animals",
                "seasons",
                "soil",
                "processing",
                "combat",
                "armor",
                "weapons",
                "enchanting",
                "mana",
                "abilities",
                "achievements",
                "homes",
                "rooms",
                "furnishings",
                "residents",
                "shops",
                "bounties",
                "portals",
                "inventory"));
        topics.addAll(AbilityRules.abilityTopics());
        return List.copyOf(topics);
    }

    /** {@code /tougher} and {@code /tougher help}: the topic list, not every rule. */
    public static Page overview() {
        return Page.of(
                "tougher.help.overview.",
                List.of(
                        "Tougher — harder survival. Type /tougher help <topic>, or /tougher ability help.",
                        "Topics: mining, building, torches, hunger, farming, combat, armor, weapons, enchanting, mana, abilities, achievements, homes, portals, inventory.",
                        "Farming subjects: crops, animals, seasons, soil, processing.",
                        "Home subjects: rooms, furnishings, residents, shops, bounties. Checklist: /tougher help homes.",
                        "Mana abilities: /tougher ability help, or /tougher ability help <name>. /tougher me lists your skills.",
                        "Staff (operator): /tougher commands."));
    }

    /**
     * A help topic, or one mana ability when {@code topic} names one
     * ({@code healing}, {@code fire bolt}, {@code ability slow}).
     */
    public static Page resolve(String topic) {
        if (topic == null || topic.isBlank()) {
            return null;
        }
        String key = normalize(topic);
        if (key.startsWith("ability ")) {
            key = key.substring("ability ".length()).trim();
        }
        String ability = AbilityRules.abilityByTopic(key);
        if (ability != null) {
            return abilityPage(ability);
        }
        return subject(key);
    }

    public static Page abilityIndex() {
        return Page.concat(
                new Page(AbilityRules.powerHelpKeys(), AbilityRules.powerHelpLines()),
                new Page(AbilityRules.indexHelpKeys(), AbilityRules.indexHelpLines()));
    }

    public static Page abilityPage(String ability) {
        List<String> parts = AbilityRules.helpParts(ability);
        if (parts == null || parts.isEmpty()) {
            return null;
        }
        return Page.concat(
                new Page(AbilityRules.powerHelpKeys(), AbilityRules.powerHelpLines()),
                new Page(AbilityRules.helpKeys(ability), parts));
    }

    /** Every subject, for tests. {@code /tougher} does not send this. */
    public static List<String> featureHelpLines() {
        return featureHelp().lines();
    }

    public static List<String> featureHelpKeys() {
        return featureHelp().keys();
    }

    public static List<String> abilityHelpLines() {
        return abilityIndex().lines();
    }

    public static List<String> abilityHelpKeys() {
        return abilityIndex().keys();
    }

    public static List<String> homesHelpLines() {
        return homes().lines();
    }

    public static List<String> homesHelpKeys() {
        return homes().keys();
    }

    private static Page featureHelp() {
        return Page.concat(
                overview(),
                mining(),
                building(),
                inventory(),
                torches(),
                hunger(),
                crops(),
                animals(),
                seasons(),
                soil(),
                processing(),
                combat(),
                armor(),
                weapons(),
                enchanting(),
                mana(),
                abilities(),
                achievements(),
                portals(),
                homes());
    }

    private static Page subject(String key) {
        return switch (key) {
            case "mining" -> mining();
            case "building", "build" -> building();
            case "inventory", "stacking", "auto-stack", "autostack" -> inventory();
            case "torches", "torch", "campfire", "campfires" -> torches();
            case "hunger", "food" -> hunger();
            case "crops", "crop", "plants", "trees" -> crops();
            case "animals", "animal", "livestock", "grazing", "overgrazing" -> animals();
            case "seasons", "season" -> seasons();
            case "soil" -> soil();
            case "processing", "compost", "composters", "furnace", "furnaces" -> processing();
            case "farming", "farm" -> Page.concat(crops(), animals(), seasons(), soil(), processing());
            case "combat", "mobs", "shields", "bosses" -> combat();
            case "armor" -> armor();
            case "weapons", "weapon" -> weapons();
            case "enchanting", "enchant", "enchantment", "enchantments" -> enchanting();
            case "mana" -> mana();
            case "abilities", "ability" -> abilities();
            case "achievements", "achievement", "achieve" -> achievements();
            case "portals", "portal" -> portals();
            case "homes", "home", "residence", "residences" -> homes();
            case "rooms", "room" -> Page.of("tougher.help.rooms.", InhabitantRules.homesRoomLines());
            case "furnishings", "furnishing", "furniture" ->
                Page.of("tougher.help.furnishings.", InhabitantRules.homesFurnishingLines());
            case "residents", "resident" ->
                Page.of("tougher.help.residents.", InhabitantRules.homesResidentLines());
            case "shops", "shop" -> Page.of("tougher.help.shops.", InhabitantRules.homesShopLines());
            case "bounties", "bounty" -> Page.of("tougher.help.bounties.", InhabitantRules.homesBountyLines());
            default -> null;
        };
    }

    private static Page mining() {
        return Page.of(
                "tougher.help.mining.",
                List.of(
                        "Mining: Stone and deepslate need an iron or better pickaxe. Breaking coal or ore softens only the blocks around it. That fall can keep going out to 50 blocks.",
                        "Mining: Dirt and cobble fall when nothing is under them, and that collapse stops at 50 blocks too.",
                        "Mining: Wood, stone, and copper tools last one-third as long."));
    }

    private static Page building() {
        return Page.of(
                "tougher.help.building.",
                List.of(
                        "Building: You cannot place a solid block while in the air, even from the edge of a block.",
                        "Building: Master Builder suspends that limit while it runs and adds its level to your block reach. Double-right-click a clay brick to cast it.",
                        "Building: You cannot carry a torch, lantern, or glowstone in your off hand.",
                        "Building: Bucketed water and lava are not sources, except in a sealed 1x1x1 hole or receptacle that does not touch a source.",
                        "Building: A boat that falls more than 3 blocks with you in it breaks and drops nothing.",
                        "Building: Torches and campfires have their own topic. Type /tougher help torches.",
                        "Building: Breaking a block that is on fire sets you on fire, the same as putting that fire out by hand.",
                        "Building: Sneak with a compass to point it at your bed or respawn anchor. With none set, it still points at world spawn.",
                        "Building: One right-click with a compass says the biome and the direction you face, then No residence. if a home here can earn experience. The second click casts Detect ore.",
                        "Building: Using a bed in the Nether or the End does nothing. You do not sleep, and the bed stays. It does not explode.",
                        "Building: Breaking a bed destroys it and drops nothing: no bed, wool, or planks.",
                        "Building: A lodestone is crafted with an iron block in the middle, surrounded by chiseled stone bricks.",
                        "Building: A copper chest you place is yours for 90 Minecraft days. Only you can open it, pick it up, break it, or change a sign on it. Opening it starts the 90 days again.",
                        "Building: A sign on that chest names other players, one on each line. They can use it as you can, and opening it starts the 90 days again.",
                        "Building: Anyone else who looks at the chest sees how many days remain until it is public.",
                        "Building: A second copper chest joins another only when you own that one. Sneak to place yours beside a chest you do not own.",
                        "Building: Pistons and explosions cannot empty or move a locked copper chest. Waxed and weathered chests keep the lock.",
                        "Building: A copper golem you summon can use a copper chest you placed. The chest that summon makes is yours. Other copper golems ignore a chest someone else placed.",
                        "Building: A hopper you place is yours for 90 Minecraft days. Only you can open it, pick it up, break it, or change a sign on it. Opening it starts the 90 days again.",
                        "Building: A sign on that hopper names other players, one on each line. They can use it as you can, and opening it starts the 90 days again.",
                        "Building: Anyone else who looks at the hopper sees how many days remain until it is public.",
                        "Building: A hopper you own can pull from and put items into a container you own, or one nobody owns. Another player's locked chest or hopper stays closed to it.",
                        "Building: A redstone block on a lodestone is used up, by hand or from a dispenser. That chunk and the 8 around it stay active for 1 real hour, up to 24. Off or paused, time stops.",
                        "Building: The lodestone must be in a valid residence of at least 12 points. Each point over 12 adds 5 minutes. 15 points lasts 75 minutes, and 22 lasts 110."));
    }

    private static Page inventory() {
        return Page.of(
                "tougher.help.inventory.",
                List.of(
                        "Inventory: Press G, or the Auto-stack key in Controls, to put main-inventory stacks into chests within 12 blocks that already hold that item and still have room.",
                        "Inventory: Each stack you move flies from you to that chest.",
                        "Inventory: Chests, trapped chests, and copper chests you can open are used. A double chest counts as one chest.",
                        "Inventory: Alt-click a slot in your main inventory or in a chest to leave that slot out. A yellow outline marks it.",
                        "Inventory: Alt-double-click a main-inventory slot or a chest slot to toggle every slot in that inventory. The hotbar, offhand, and equipment stay put.",
                        "Inventory: A chest keeps those left-out slots for everyone who opens it. Breaking the chest clears them. Your own left-out slots stay with you after you die."));
    }

    private static Page torches() {
        return Page.of(
                "tougher.help.torches.",
                List.of(
                        "Torches: Placed torches need airflow and a firm block, and campfires also need airflow.",
                        "Torches: Placed torches burn out after 7 Minecraft days (set burn days to 0 to keep them) and dim after 2 days.",
                        "Torches: Light is 14 − (days burning − 2). Copper torches last twice as long.",
                        "Torches: Copper lanterns below Y=0 lose 1 light for every 5 blocks below. Y=-5 is 1 lower. Y=0 and above stay full.",
                        "Torches: Right-click a torch with coal or charcoal to add 40 days (80 on a copper torch). One item is consumed. That does not make it permanent.",
                        "Torches: Look at a torch, copper torch, or campfire to see remaining time (Permanent if it never burns out).",
                        "Torches: Redstone torches are permanent. They do not burn out, dim, or show a duration.",
                        "Torches: Breaking a torch with less than 3 days left destroys it. Permanent torches still drop.",
                        "Torches: Permanent torches stay full-bright.",
                        "Torches: Placed campfires also burn out after 7 days and disappear, unless they pull a log from a chest within 12 blocks.",
                        "Torches: Pulling that log adds 7 more days."));
    }

    private static Page hunger() {
        return Page.of(
                "tougher.help.hunger.",
                List.of(
                        "Hunger: Your hunger drops while you move or act, not while AFK.",
                        "Hunger: Swimming drains saturation twice as fast, and sprint-swimming four times as fast. Hunger follows once saturation is gone.",
                        "Hunger: Each point of weight over your limit raises saturation loss by 2%.",
                        "Hunger: Deep water pulls you down once a second. Each point over your limit is a 5% chance, up to 100%. At the limit it is 0. Water one block deep does not pull.",
                        "Hunger: Worn armor is 2 each. A tool is 0.5. A full stack is 1. Heavy weapons and armor weigh 50% more. Leather armor weighs half. Chainmail weighs 75%.",
                        "Hunger: A food not in your last 7 eaten gives +1 hunger, or +1 saturation if you are already full.",
                        "Hunger: Seven different foods in the last 7 meals gives an extra +1 hunger and saturation and 3 experience.",
                        "Hunger: A slice of cake counts as its own food.",
                        "Hunger: The same food 5 times in the last 7 meals restores less; 7 of the last 7 restores even less. A meal still gives at least 1 hunger, and saturation does not fall.",
                        "Hunger: Foods in an inventory or chest, including inside a bundle or a shop, show a small mark in the top right. The hotbar and a stack on the cursor do too.",
                        "Hunger: A black X means very sick of it, and a brown down mark means sick of it.",
                        "Hunger: A brown number is how many meals ago you ate a food from your last 7.",
                        "Hunger: A yellow number is how many meals ago you last ate that food.",
                        "Hunger: It is a slight craving when eating it weakens the Well Fed run, and within grace when the repeat still fits.",
                        "Hunger: A green minus maintains the Well Fed run. It is the oldest meal of that run, and that food appears only once.",
                        "Hunger: Above the offhand, a mana crystal shows Mana as your base mana level over your learning capacity, like 3/7, when that capacity is above 0.",
                        "Hunger: A chicken above that shows your Well Fed level when it is above 0.",
                        "Hunger: An enchantment table above that shows your enchanting skill.",
                        "Hunger: A green up mark is a craving. Those meals have dropped out of the variety run, and eating them builds that run back up.",
                        "Hunger: Black and brown follow that same-food penalty, including the extra repeats Well Fed allows.",
                        "Hunger: After those seven, every 2 more different meals raise Well Fed by one. Nine in a row is Well Fed 1.",
                        "Hunger: Dying clears your meal history, so Well Fed starts over.",
                        "Hunger: Well Fed allows that many repeats in a longer window. Each repeat pushes the oldest meal out of the variety run.",
                        "Hunger: The same-food penalty waits one extra repeat per Well Fed level.",
                        "Hunger: Saturation loss falls 1% per Well Fed level, up to 30%.",
                        "Hunger: Every Well Fed level adds 1 health and 1 hunger, even past 5. They arrive filled.",
                        "Hunger: Every 3 Well Fed levels add 1 mana level, rounded down. Well Fed 3 is +1. It does not arrive filled.",
                        "Hunger: Every 8 Well Fed levels add 1 melee damage, rounded down. Well Fed 8 is +1.",
                        "Hunger: Food regen is 1 second faster per 3 Well Fed levels, rounded down, never faster than every 5 seconds.",
                        "Hunger: Those bonuses leave when Well Fed drops. Eating does not restore mana.",
                        "Hunger: The locator bar is off until you eat a golden carrot. It stays on until your saturation is gone. Another player sees you only while their bar is on too.",
                        "Hunger: A yellow outline on the hunger icons shows your saturation, including the extra icons from Well Fed."));
    }

    private static Page crops() {
        return Page.of(
                "tougher.help.crops.",
                List.of(
                        "Crops: Crops grow slowly. Sugar cane is 1/10 vanilla speed. Cocoa beans grow at 1/20. Sweet berry bushes grow and fruit at 1/20. Nether wart grows at 1/20 vanilla speed.",
                        "Crops: Breaking unripe nether wart drops nothing. Ripe nether wart still drops. A d100 above crop loss frees a spirit and turns soul sand into sand on break, place, or harvest.",
                        "Crops: When a one-block cane would grow a second segment, it may become a weed at the current crop loss rate plus the soil under the cane.",
                        "Crops: Trees take 10 times as long to grow. Leaves drop half as many saplings.",
                        "Crops: Each sapling that would drop has twice the crop loss rate as a percent chance not to. At 50% loss or higher, none drop.",
                        "Crops: Pumpkins and melons fruit at 1/10 vanilla rate. After each fruit the vine may become a weed, starting at 0% and rising 5% per fruit.",
                        "Crops: Broken pumpkin and melon vines drop no seeds. Shearing a full hive gives 1 honeycomb. Right-click a hive or nest with a clock to see that hive's honey production.",
                        "Crops: Looking at a clock in an item frame shows the loss rate, bees staying in, and a hive's honey when the frame hangs on that hive.",
                        "Crops: A bee fills a hive or nest at farming.beeHoneyPercent, default 20, plus the square root of each flower type within 29 blocks, stored once a day, up to 100. 0 never fills.",
                        "Crops: Each other hive or nest within 30 blocks subtracts 10 from that rate, and it stays at least 4.",
                        "Crops: A ripe cocoa pod drops 1 or 2 beans. One more on a d100 under hoe quality plus the tree: iron 0, diamond 10, gold 20, netherite 30, plus 2 per Efficiency. Other hoes are 0.",
                        "Crops: Each other pod on that tree is -2%. Each jungle log in the tree is +2%, up to +20%."));
    }

    private static Page animals() {
        return Page.of(
                "tougher.help.animals.",
                List.of(
                        "Animals: Animals wait 6 times as long to breed again. Chickens lay eggs 6 times as slowly.",
                        "Animals: farming.grassGrowthPercent -1 is 40 minus half the loss, never below 0. 0 never spreads. A positive number is that percent. A fence, gate, door, wall does not stop it.",
                        "Animals: Livestock overgraze by eating grass they can walk to within 6 blocks and turning that block into dirt. Bees do not.",
                        "Animals: About 9 grass blocks keep a cow, pig, sheep, or other large animal fed. About 4 keep a chicken or rabbit fed.",
                        "Animals: Sheep overgraze too, and wait 6 times as long to eat grass and regrow their wool. farming.sheepWoolGrazeMultiplier of 1 is the usual wool wait.",
                        "Animals: No grass in reach: 33% eat short grass, then breeding food, from a chest or barrel within 20 blocks. If neither is left, a second 33% starves them and they drop no meat.",
                        "Animals: Milking a cow or mooshroom blocks another milking for 1 Minecraft day. Looking shows the time left. Bucket is not used. It eats once. Its usual eat chances stay the same.",
                        "Animals: Villages do not generate within 1000 blocks of world spawn. villages.spawnClearance sets that distance, and 0 turns it off. A village already in the world stays.",
                        "Animals: Villagers take 8 times as long to restock. Novice fletchers buy 32 flint per emerald. 8 or more villagers in a 3x3x3 take damage. Named villagers and residents are spared.",
                        "Animals: An unemployed villager cannot take a job once that job has the rounded-up eighth of the villagers within 64 blocks.",
                        "Animals: Breaking or picking up a villager's work block turns that villager into a nitwit. A nitwit cannot take a job.",
                        "Animals: When a villager dies, loaded villagers within 64 blocks mourn for 3 Minecraft days and will not trade. Another death adds 3 days to the time they have left.",
                        "Animals: A librarian book cannot exceed that librarian's rank. Higher ranks may also sell earlier enchantments, up to that rank."));
    }

    private static Page seasons() {
        return Page.of(
                "tougher.help.seasons.",
                List.of(
                        "Seasons: By default crop loss and growth follow a season. Loss rises 1% per day from the minimum to the maximum, then falls back.",
                        "Seasons: Those bounds are farming.minCropLoss and farming.maxCropLoss, default 25 and 75. Turn changing seasons off to keep the base crop loss rate instead.",
                        "Seasons: Growth speed scales by that seasonal loss plus the soil modifier of the plant's own plot, never faster than vanilla.",
                        "Seasons: Ripe food crops and second-segment sugar cane die at that seasonal loss plus the plot's soil modifier.",
                        "Seasons: For example, 51% loss and −25 soil is 26%. Let it grow never causes that death.",
                        "Seasons: When the loss rate is above 35%, cows, sheep, and pigs drop 1 less meat. When above 60%, those animals drop 2 less, chickens drop 1 less, and bees stay in their hives.",
                        "Seasons: Above 60% loss, the air turns blighted."));
    }

    private static Page soil() {
        return Page.of(
                "tougher.help.soil.",
                List.of(
                        "Soil: Unworked soil starts at 0. Look at farmland, a crop, or sugar cane to see that plot's shown soil modifier.",
                        "Soil: It is a small percent, green when at or above 0, red when below 0; positive is good, for example 13%.",
                        "Soil: The first till adds water sources within 2, up to 30. Past 30, each extra source subtracts 1 from 30, down to 0.",
                        "Soil: A 1d10 is then subtracted, and twice the hoe quality is added: wood/stone 0, copper 2, iron 4, diamond 6, gold 8, netherite 10.",
                        "Soil: Later tilling or harvesting with a hoe moves that shown value toward the hoe's target.",
                        "Soil: Hoe targets: wood/stone −10, copper −5, iron 0, diamond +10, gold +20, netherite +30.",
                        "Soil: Each Efficiency level adds 0.25 to that target's hoe quality: wood/stone 0, copper 1, iron 2, diamond 3, gold 4, netherite 5.",
                        "Soil: If that would make the plot worse, the step is 1/10 of the gap to the target (at least 1, at most 4).",
                        "Soil: If it would improve the plot, the step is 3. Harvesting by any other means subtracts 5. Planting the same crop again on a plot subtracts 5.",
                        "Soil: Harvesting sugar cane updates the soil under the cane the same way.",
                        "Soil: Let it grow adds 3 to each plant. Bone meal on a plant adds 5. Bone meal on a glow berry vine fails to fruit at the current crop loss percent. A clock shows the loss rate.",
                        "Soil: Each glow berry vine segment accepts bone meal once every 3 minutes. A segment on cooldown shows the time left, and bone meal is not used."));
    }

    private static Page processing() {
        return Page.of(
                "tougher.help.processing.",
                List.of(
                        "Farming: Composters fill normally but take much longer to finish. Composters do the same for bone meal, using the same XP as smelting iron.",
                        "Farming: Hopper output from furnaces stores cooking XP in the destination chest at 50% extra; taking those items grants it."));
    }

    private static Page combat() {
        return Page.of(
                "tougher.help.combat.",
                List.of(
                        "Combat: Mobs hit harder. Skeletons ignore arrows.",
                        "Combat: Your first 8 kills from one monster spawner drop loot and experience. Later kills from that spawner drop nothing. Each player has their own 8. monsters.spawnerLootKills.",
                        "Combat: Trial spawners always drop loot and experience. Monster spawners ignore unnatural floors. Natural mobs on those floors still drop nothing.",
                        "Combat: Skeleton and bogged special shots only happen based on how far they spawned from world spawn: 1% per 10 blocks.",
                        "Combat: Those special shots always happen at 1000 blocks or farther.",
                        "Combat: Zombies vary ±20% in speed (faster hit softer and look smaller, slower hit harder and look larger).",
                        "Combat: Zombies can rise again. Shields absorb 100% of a blocked hit and last one-third as long.",
                        "Combat: A zombie that rises from its head has half its health, 30% more damage, and 20% more speed. Its hands sparkle red.",
                        "Combat: Creepers may drop live TNT. TNT sets fire to 20% of the blocks it hits, rounded.",
                        "Combat: Within 5 blocks, an enderman teleports you to it every 3 seconds when it cannot path to you or you are in a space only 2 blocks tall.",
                        "Combat: explosions.tnt.firePercent changes that share. Set it to 0 to leave TNT blasts unlit.",
                        "Combat: Strong biome bosses can appear far from spawn.",
                        "Combat: The same biome boss family can appear again 500 blocks or more from every earlier spawn of that family.",
                        "Combat: Bosses do not spawn within 80 blocks of a player or a chest.",
                        "Combat: Brood mothers chase when hit. Every 2.5 seconds they spit for half damage and a brief blind.",
                        "Combat: A biome boss breaks blocks in its way at the speed of 3 diamond pickaxes times the boss number.",
                        "Combat: In a fight, a biome boss moves 50% faster, follows farther, and attacks twice as often.",
                        "Combat: Every 2 seconds in a fight, a biome boss jumps 4 blocks high and up to 4 blocks toward you.",
                        "Combat: Below half health, it fires a green ray every 5 seconds. A hit pulls you toward the boss at 3 blocks a second for 5 seconds.",
                        "Combat: A biome boss stuck in a wall teleports to the nearest open spot and keeps fighting.",
                        "Combat: Killing an overworld biome boss summons, within 16 blocks, a vex, a witch, a skeleton, a creeper, a zombie, a phantom, an enderman, and a zombified piglin.",
                        "Combat: The zombie, skeleton, and phantom ignore sunlight. The enderman starts angry. Later bosses repeat the group, up to 4 times, and minion health matches the boss number.",
                        "Combat: Each minion targets a random survival player within 64 blocks of the dead boss, splitting the group across them.",
                        "Combat: Each defeated boss makes the next 30% harder and richer. The third is a world event.",
                        "Combat: The seventh rolls the Minecraft credits, and you can keep playing.",
                        "Combat: Below Y=48, a visited cave may spawn an extra hostile in light 11. Every 20 blocks you are deeper adds 1. Chance falls by 5% times that block's light.",
                        "Combat: 20 hostile kills by players anywhere in one chunk stop hostile spawns at Y=48 and above. Neutral and friendly mobs still spawn. monsters.chunkClearKills of -1 is off.",
                        "Combat: Players in that chunk, or within 48 blocks of the mob, gain 25 experience and an emerald.",
                        "Combat: Each time that many kills land again, one uncleared chunk around it is cleared: north, east, south, west, then northeast, northwest, southeast, and southwest.",
                        "Combat: Continuing in that chunk can clear nine chunks in all. Players within 48 blocks of the killer gain the same reward.",
                        "Combat: When that chunk or an adjacent chunk is first cleared, a large shield rises there and a sound plays.",
                        "Combat: The message says more area is being cleared by the alliance and how many areas have been cleared.",
                        "Combat: monsters.chunkClearGoal starts at 0, which leaves the win off. Above 0, the message says that many out of the goal. The total counts every dimension.",
                        "Combat: The last area says You Won! Fireworks play, the credits scroll a few seconds later, and you can keep playing.",
                        "Combat: An operator sets that goal with /tougher areas. 0 turns that win off.",
                        "Combat: A small diamond in the corner shows while you are in a cleared chunk. Its tooltip says the alliance holds this ground.",
                        "Combat: Below Y=0 in the overworld, hostile mobs can spawn in block light of 1 per 15 blocks down. Y=-15 allows 1. Y=-30 allows 2.",
                        "Combat: Within 64 blocks, a biome boss shows a health bar with its name.",
                        "Combat: player.death.lives starts at -1, which leaves this off. 0 or above is on. Each player starts with that many lives. Each death spends one, down to -7.",
                        "Combat: At -7 a death spends nothing more. A restore that would still leave the count below -6 sets it to -6.",
                        "Combat: At 0 lives, base health stays 10 hearts. Below 0 it is 20 plus 2 for each life, and at least 6, which is 3 hearts.",
                        "Combat: On death, a count above -1 says how many lives remain. Below 0 it says you are down that many hearts.",
                        "Combat: Restore Life Available starts on, as player.death.restoreLifeAvailable. It applies only while lives are on.",
                        "Combat: Past level 32, a missing life returns. It costs 250 experience plus 250 for each life below full, and at most the experience you have.",
                        "Combat: After that, or after Restore Life, the message says how many lives are still needed for full lives, and the total when it is above 0.",
                        "Combat: While lives are on, you come back at full health, a full hunger bar, and full saturation. The usual limit on those does not apply."));
    }

    private static Page armor() {
        return Page.of(
                "tougher.help.armor.",
                List.of(
                        "Armor: Heavy copper, iron, diamond, and netherite armor add extra hearts (5 / 10 / 20 / 30 for a full set).",
                        "Armor: Those pieces last twice as long as the matching vanilla pieces.",
                        "Armor: Healing and food regen fill every heart, not just the first ten.",
                        "Armor: Unarmored, leather, and chainmail move 10% faster than usual. A full set of copper, iron, or gold slows that pace by 10%. Diamond and netherite slow it by 5%.",
                        "Armor: Heavy armor slows 5% more than its material for a full set. Each worn piece applies one quarter of that amount.",
                        "Armor: Keys: player.armor.copperIronGoldSlowdownPercent, diamondSlowdownPercent, leatherChainmailSlowdownPercent, heavyExtraSlowdownPercent."));
    }

    private static Page weapons() {
        return Page.of(
                "tougher.help.weapons.",
                List.of(
                        "Weapons: Heavy swords and axes of copper, iron, gold, and diamond use the normal recipe with blocks instead of ingots.",
                        "Weapons: Iron, gold, and diamond last three times as long and deal 2 more damage. Heavy copper lasts half again as long and deals 1 more.",
                        "Weapons: Heavy swords and axes swing 10% slower. Repair them with those blocks.",
                        "Weapons: Smith the heavy diamond sword or axe with a netherite upgrade template and a netherite ingot. That ingot repairs it.",
                        "Weapons: A heavy golden sword casts Magic Melee, the same as a golden sword.",
                        "Weapons: A slain biome boss can drop an enchanted heavy sword or axe. The chance starts at 25% and rises as that boss is richer.",
                        "Weapons: A fishing rod loses three times the durability. Unbreaking that prevents a point also prevents the extra loss on that point."));
    }

    private static Page enchanting() {
        return Page.of(
                "tougher.help.enchanting.",
                List.of(
                        "Enchanting: At an enchantment table, you can only take a requirement level at or below your enchanting skill. It starts at 3.",
                        "Enchanting: A requirement within 3 of that skill rolls a d40. A roll lower than your skill does not raise it.",
                        "Enchanting: An enchantment table above Well Fed shows it. Anvils and villager books do not.",
                        "Enchanting: modules.tougher.enchanting starts on. /tougher set enchanting false turns off the table limit and the inventory icon."));
    }

    private static Page mana() {
        return Page.of(
                "tougher.help.mana.",
                List.of(
                        "Mana: Cyan crystals. You regen (mana level + current mana) / 200 per minute.",
                        "Mana: Above 3 mana, blue sparkles show for a second or two every 30 to 60 seconds. One sparkle appears for each point of mana.",
                        "Mana: Each point of saturation adds 5% to your mana regen. Twenty points doubles it, and thirty points adds 150%.",
                        "Mana: That bonus does not consume saturation.",
                        "Mana: You do not regenerate mana while AFK.",
                        "Mana: Past your level you regen at 1/4 speed. The ceiling of 40 mana rises when Well Fed or ready gold pushes your level past 40. Achievements can raise your mana level.",
                        "Mana: Crystals fill in eighths. A faint mark shows the eighths you reach in about ten minutes. It grows when you are well fed or Battery is on, and shrinks past your mana level."));
    }

    private static Page abilities() {
        return Page.of(
                "tougher.help.abilities.",
                List.of(
                        "Abilities: Hold the catalyst and double-right-click within half a second. Let it grow on a plant.",
                        "Abilities: Nether quartz casts Lightning. Charcoal in your inventory adds +2 and the burn, and one is consumed. Iron ingot: Iron Heart. Golden sword: Magic Melee.",
                        "Abilities: A heavy golden sword also casts Magic Melee. It costs 1/4 mana times the square root of its level, rounded down. Below 1, practice spends 1 mana and the normal cooldown.",
                        "Abilities: With at least 1 mana, the Magic Melee crosshair turns gold on a hostile in reach.",
                        "Abilities: Double-right-click a spider eye for Sense Evil. Hold the click to eat it. Hostiles within 8 blocks per level are outlined through solid blocks for 1 minute per level.",
                        "Abilities: A clay brick casts Master Builder. It renews like Iron Heart until you run out of mana.",
                        "Abilities: A diamond double-right-click casts Restore Life. It costs 1 mana times the square root of its level, rounded down. Two in hand add +2. Practice keeps the diamonds.",
                        "Abilities: A cast consumes one catalyst. Two in hand consume both and add +2. Swords, hoes, and pickaxes are not consumed.",
                        "Abilities: A renew spends no catalyst unless you are holding it. Holding it spends one and adds +2.",
                        "Abilities: A phantom membrane in the hotbar or inventory, not a bundle, adds +3 to Flight. One is consumed, and each renew consumes another to keep that +3.",
                        "Abilities: Glowstone dust double-right-clicked casts Empower. It does not renew on its own.",
                        "Abilities: Empower lasts 30 seconds per ability level, at least 30 seconds. Later casts gain the square root of that level.",
                        "Abilities: A quartz block double-right-clicked in the air casts Battery. It costs 1 mana times the square root of its level, rounded down.",
                        "Abilities: With at least 1 mana, a short pool casts the highest level that mana can pay. 1 mana reaches level 3, and 2 mana reaches level 8. Empower and focuses are not counted.",
                        "Abilities: Battery lasts 2 minutes per level. Regen is 1 plus the square root of that level. It stops at your mana level. A renew spends mana and spends 1 block, or 2 from a stack.",
                        "Abilities: When your hand is not a quartz block, the upper-left inventory slot renews Battery and spends 1. Below half your mana level, that stack starts Battery and spends 1.",
                        "Abilities: An amethyst shard casts Amethyst Shield. It lasts 20 seconds per level and absorbs that much damage before armor.",
                        "Abilities: It costs 1 mana times the square root of its level, rounded down.",
                        "Abilities: One fuel kind costs 1 per 3 points blocked, two kinds 1 per 5, and all three 1 per 7, rounded up. Fuels are amethyst, lapis, and each 20 seconds left.",
                        "Abilities: Each block also shortens the shield by 10 seconds. Twenty seconds of duration fuel takes 30 seconds.",
                        "Abilities: The cost alternates those fuels, largest amount first. A full block also stops harmful effects from that hit. If you cannot pay, the hit lands and the shield ends.",
                        "Abilities: One shard is consumed to cast. Two in hand consume both and add +2. One lapis in your hotbar or inventory is also consumed and adds another +2.",
                        "Abilities: From level 7, a book writes a Tome of the Wise. Above 30 it banks the excess and leaves you at 30. At 30 or below it banks everything and leaves you at 0.",
                        "Abilities: Writing costs 1 mana times the square root of its level, rounded down. Reading costs that mana and the tome.",
                        "Abilities: Writing and reading each apply 80% plus 2% per ability level, above or below 30. Below 10 some is lost and above 10 some is gained.",
                        "Abilities: One book makes one tome. Two or more add +2. Three, four, or five books make 2, 3, or 4 tomes and split the experience. More than five still uses five and makes 4.",
                        "Abilities: Every ability's level is its skill plus item bonuses, minus 2, and at least 0.",
                        "Abilities: Below 1 the cast is practice. Mana and focus are spent, the cooldown starts, and you gain one use.",
                        "Abilities: Read Tome practice keeps the tome.",
                        "Abilities: Redstone dust in the offhand adds half your skill, up to the square root of that stack rounded down. Success consumes that bonus, rounded down. Practice keeps the dust.",
                        "Abilities: Redstone dust in the offhand does not place when you right-click.",
                        "Abilities: Hold a focus and a wise teacher teaches that ability for 30 emeralds from your inventory or either hand.",
                        "Abilities: Each house point above 24 lowers that price by 2 emeralds, down to free. He names that count, a focus, or the next redstone gift when a lesson is offered.",
                        "Abilities: A focus gives half the house points in uses, rounded down. Hold emeralds and he picks an ability for the house points.",
                        "Abilities: He offers a lesson when the next hunt is ready, and again when you kill more than half the marks before they vanish.",
                        "Abilities: Teaching a mana skill or deepening your mana learning gives you the hunt, once every 30 Minecraft days.",
                        "Abilities: Hold redstone blocks. He takes that hand stack only. The first gift takes 1, then up to 2, 3, and so on. Mana learning grows by the square root of the blocks he takes.",
                        "Abilities: Redstone blocks he takes shimmer red on you, one second for each block.",
                        "Abilities: A lesson he teaches shimmers green for half a second per use.",
                        "Abilities: Hold an item and press ? for details, or type /tougher ability help <name>.",
                        "Abilities: /tougher me lists your mana level, enchanting skill, and ability skill levels.",
                        "Abilities: Bottom-right icons list abilities above level 2, highest first. Each icon is 5% of normal size times that level, and that level sits on its right at the same scale.",
                        "Abilities: Hold a book to see every one of those icons. Otherwise only an active ability, one on cooldown, or the ability for the item in your hand is shown.",
                        "Abilities: A cooldown puts yellow seconds on the icon. The level number is golden."));
    }

    private static Page achievements() {
        return Page.of(
                "tougher.help.achievements.",
                List.of(
                        "Achievements: Place many of one block or defeat many of one monster.",
                        "Achievements: Each wool block, wool slab, wool stair, and wool carpet awards once at 64.",
                        "Achievements: Glass, tinted glass, stained glass, and glass panes also award once at 64.",
                        "Achievements: Terracotta, glazed terracotta, concrete, concrete powder, and concrete slabs and stairs also award once at 64.",
                        "Achievements: Other blocks award at 256, then 512, then 1024.",
                        "Achievements: One monster awards at 25, 50, 100, 175, 275, 425, and 600. Those tiers pay 1 through 7 emeralds.",
                        "Achievements: Each achievement gives 75 experience. A three-tier track pays 1, then 2, then 3 emeralds. A single tier of 64 pays 2. Everyone can earn every achievement.",
                        "Achievements: By default the first player to claim one server-wide gets 25 extra experience.",
                        "Achievements: Set achievements.victory above 0 and the first player to earn that many tiers wins.",
                        "Achievements: Fireworks play, the credits scroll, and everyone keeps playing. The top left shows your achievements over that goal.",
                        "Achievements: Your experience level is the percent chance of a mana level. Mana learning, rounded down, is the die. It must roll above your mana level before Well Fed and gold.",
                        "Achievements: /tougher achieve lists the 5 closest builder tracks and at most 3 slayer tracks, plus the last block you placed. A finished single tier is left off.",
                        "Achievements: The first time you visit a biome you gain 50 experience, and 100 more if you are the first player to visit it.",
                        "Achievements: The first habitable home in a biome within 250 blocks gains (house points × 3) experience. One farther than 250 blocks pays again.",
                        "Achievements: The first time you travel 300 blocks from spawn you gain 100 experience.",
                        "Achievements: The small brown number shows kills left. Sneak while holding a placeable block to see placements left. It drifts down and left for 3 seconds and hides when finished."));
    }

    private static Page portals() {
        return Page.of(
                "tougher.help.portals.",
                List.of(
                        "Portals: Lapis under the door, above it, and beside both halves on both sides and the side the door faces. The chest sits on top of that facing column.",
                        "Portals: The largest lapis lazuli stack in the chest picks the link. Two booths with the same count connect.",
                        "Portals: Any door works, including iron. Stand in the doorway and close the open door.",
                        "Portals: Fuel is redstone dust, nether quartz, and amethyst shards. One kind covers 100 blocks per item, rounded up, and at least 1.",
                        "Portals: Two kinds cover 200 blocks per item. All three cover 400. The kinds in the chest set that range.",
                        "Portals: Payment alternates across those kinds, largest stack first. Ties start with nether quartz, then redstone dust, then amethyst shards.",
                        "Portals: A count shared by more than two booths does not link.",
                        "Portals: The booth is remembered when the last lapis block, door, or chest finishes the frame.",
                        "Portals: A trip plays thunder for everyone within 200 blocks of either booth. You are dizzy and nauseous for 10 seconds.",
                        "Portals: Both booths then take 15 seconds to recharge.",
                        "Portals: A nether portal spends the weight you carry, including worn armor. Fuel comes from your inventory and your offhand.",
                        "Portals: Fuel is redstone blocks, quartz blocks, and amethyst blocks. One kind covers 1 point of weight per block, rounded up, and at least 1.",
                        "Portals: Two kinds cover 2 points of weight per block. All three cover 4. The kinds you are carrying set that range.",
                        "Portals: Nether payment alternates those kinds, largest stack first. Ties start with quartz blocks, then redstone blocks, then amethyst blocks.",
                        "Portals: Leaving the overworld rolls a d20. A roll above the world counter, which starts at 0, raises that counter by 1.",
                        "Portals: That counter damages animals within 64 blocks: armadillo, bee, camel, cat, chicken, cow, donkey, fox, frog, goat, horse, and llama.",
                        "Portals: It also damages trader llama, mooshroom, mule, ocelot, panda, parrot, pig, polar bear, rabbit, sheep, skeleton horse, sniffer, strider, turtle, wolf, and happy ghast.",
                        "Portals: What those animals do not lose hits the traveler.",
                        "Portals: When any of those animals are hurt or killed, the portal tells you which ones.",
                        "Portals: A trip with no weight is free. Any nether trip then makes you wait 15 seconds.",
                        "Portals: Everyone on the trip pays their own weight. If anyone cannot pay, or is still waiting, nobody goes and nothing is spent."));
    }

    private static Page homes() {
        return Page.concat(
                Page.of(HOMES_HELP_PREFIX + "intro.", InhabitantRules.homesIntroLines()),
                Page.of("tougher.help.rooms.", InhabitantRules.homesRoomLines()),
                Page.of("tougher.help.furnishings.", InhabitantRules.homesFurnishingLines()),
                Page.of("tougher.help.residents.", InhabitantRules.homesResidentLines()),
                Page.of("tougher.help.shops.", InhabitantRules.homesShopLines()),
                Page.of("tougher.help.bounties.", InhabitantRules.homesBountyLines()));
    }

    private static String normalize(String topic) {
        String key = topic.trim().toLowerCase(Locale.ROOT).replace('-', ' ').replace('_', ' ');
        while (key.contains("  ")) {
            key = key.replace("  ", " ");
        }
        return key;
    }
}
