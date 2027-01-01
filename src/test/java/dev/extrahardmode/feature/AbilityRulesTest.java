package dev.extrahardmode.feature;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AbilityRulesTest {
    @Test
    void skillIsSquareRootOfUses() {
        assertEquals(0.0, AbilityRules.skill(0), 1e-9);
        assertEquals(2.0, AbilityRules.skill(4), 1e-9);
        assertEquals(3.0, AbilityRules.skill(9), 1e-9);
    }

    @Test
    void powerIsSkillPlusItemBonus() {
        assertEquals(0.0, AbilityRules.power(0, 0, 0), 1e-9);
        assertEquals(0.0, AbilityRules.power(7, 0, 0), 1e-9);
        assertEquals(2.0, AbilityRules.power(1, 4, 0), 1e-9);
        assertEquals(3.0, AbilityRules.power(1, 9, 0), 1e-9);
        assertEquals(1.0, AbilityRules.power(1, 0, 1), 1e-9);
        assertEquals(3.0, AbilityRules.power(1, 4, 1), 1e-9);
        assertEquals(0.0, AbilityRules.basePower(0), 1e-9);
        assertEquals(2.0, AbilityRules.basePower(4), 1e-9);
    }

    @Test
    void catalystItemsMapToAbilities() {
        assertEquals(AbilityRules.HEAL, AbilityRules.abilityForItem("minecraft:paper"));
        assertEquals(AbilityRules.IRON_HEART, AbilityRules.abilityForItem("minecraft:iron_ingot"));
        assertEquals(AbilityRules.FLIGHT, AbilityRules.abilityForItem("minecraft:feather"));
        assertEquals(AbilityRules.MAGIC_ARROW, AbilityRules.abilityForItem("minecraft:quartz"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:arrow"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:charcoal"));
        assertEquals(AbilityRules.GROW, AbilityRules.abilityForItem("minecraft:wooden_hoe"));
        assertEquals(AbilityRules.GROW, AbilityRules.abilityForItem("minecraft:stone_hoe"));
        assertEquals(AbilityRules.GROW, AbilityRules.abilityForItem("minecraft:copper_hoe"));
        assertEquals(AbilityRules.GROW, AbilityRules.abilityForItem("minecraft:iron_hoe"));
        assertEquals(AbilityRules.GROW, AbilityRules.abilityForItem("minecraft:golden_hoe"));
        assertEquals(AbilityRules.GROW, AbilityRules.abilityForItem("minecraft:diamond_hoe"));
        assertEquals(AbilityRules.GROW, AbilityRules.abilityForItem("minecraft:netherite_hoe"));
        assertEquals(AbilityRules.POWER_MINE, AbilityRules.abilityForItem("minecraft:wooden_pickaxe"));
        assertEquals(AbilityRules.POWER_MINE, AbilityRules.abilityForItem("minecraft:iron_pickaxe"));
        assertEquals(AbilityRules.POWER_MINE, AbilityRules.abilityForItem("minecraft:golden_pickaxe"));
        assertEquals(AbilityRules.POWER_MINE, AbilityRules.abilityForItem("minecraft:netherite_pickaxe"));
        assertEquals(AbilityRules.DETECT_ORE, AbilityRules.abilityForItem("minecraft:compass"));
        assertEquals(AbilityRules.SLOW, AbilityRules.abilityForItem("minecraft:string"));
        assertEquals(AbilityRules.SENSE_EVIL, AbilityRules.abilityForItem("minecraft:spider_eye"));
        assertEquals(AbilityRules.SMITE_EVIL, AbilityRules.abilityForItem("minecraft:golden_sword"));
        assertEquals(AbilityRules.SMITE_EVIL, AbilityRules.abilityForItem("tougher:heavy_golden_sword"));
        assertEquals(null, AbilityRules.abilityForItem("tougher:heavy_golden_axe"));
        assertEquals(null, AbilityRules.abilityForItem("tougher:heavy_iron_sword"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:iron_sword"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:coal"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:torch"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:soul_torch"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:redstone_torch"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:redstone"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:glowstone"));
        assertEquals(AbilityRules.EMPOWER, AbilityRules.abilityForItem("minecraft:glowstone_dust"));
        assertEquals(AbilityRules.MAGIC_ARROW, AbilityRules.abilityForItem("minecraft:quartz"));
        assertEquals(AbilityRules.BATTERY, AbilityRules.abilityForItem("minecraft:quartz_block"));
        assertEquals(AbilityRules.LAPIS_SHIELD, AbilityRules.abilityForItem("minecraft:amethyst_shard"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:lapis_lazuli"));
        assertEquals(AbilityRules.WRITE_TOME, AbilityRules.abilityForItem("minecraft:book"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:written_book"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:enchanted_book"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:lapis_block"));
        assertEquals(null, AbilityRules.abilityForItem(null));
        assertEquals(null, AbilityRules.abilityForItem(""));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:air"));
        assertEquals(AbilityRules.MASTER_BUILDER, AbilityRules.abilityForItem("minecraft:brick"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:stone_bricks"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:bricks"));
        assertEquals(AbilityRules.RESTORE_LIFE, AbilityRules.abilityForItem("minecraft:diamond"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:diamond_block"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:stick"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:spectral_arrow"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:tipped_arrow"));
        assertEquals(AbilityRules.MAGIC_ARROW, AbilityRules.abilityForItem("minecraft:quartz"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:arrow"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:charcoal"));
        assertEquals(null, AbilityRules.abilityForItem("minecraft:coal_block"));
    }

    @Test
    void abilityHelpTextExistsForEveryCatalyst() {
        assertEquals(AbilityRules.HEAL, AbilityRules.abilityForItem("minecraft:paper"));
        for (String item : new String[] {
            "minecraft:paper",
            "minecraft:iron_ingot",
            "minecraft:feather",
            "minecraft:quartz",
            "minecraft:wooden_hoe",
            "minecraft:golden_hoe",
            "minecraft:iron_pickaxe",
            "minecraft:compass",
            "minecraft:string",
            "minecraft:spider_eye",
            "minecraft:golden_sword",
            "tougher:heavy_golden_sword",
            "minecraft:glowstone_dust",
            "minecraft:quartz_block",
            "minecraft:diamond",
            "minecraft:amethyst_shard",
            "minecraft:book"
        }) {
            String ability = AbilityRules.abilityForItem(item);
            String help = AbilityRules.helpFallback(ability);
            assertTrue(help != null && !help.isBlank(), item);
            assertEquals("tougher.ability." + ability + ".help", AbilityRules.helpKey(ability));
        }
        String healHelp = AbilityRules.helpFallback(AbilityRules.HEAL);
        assertTrue(healHelp.contains("heal yourself"));
        assertTrue(healHelp.contains("Double-right-click"));
        assertTrue(healHelp.contains("sparkles blue"));
        assertTrue(healHelp.contains("spread across that sparkle"));
        assertTrue(healHelp.contains("2 + ability level"));
        assertTrue(healHelp.contains("honey bottle"));
        assertTrue(healHelp.contains("bottle included"));
        assertTrue(healHelp.contains("+4"));
        assertTrue(healHelp.contains("no mana levels"));
        assertEquals(120, AbilityRules.HEAL_SPARKLE_TICKS);
        assertEquals(4, AbilityRules.HONEY_HEAL_BONUS);
        assertTrue(AbilityRules.honeyWaivesHealMana(true));
        assertFalse(AbilityRules.honeyWaivesHealMana(false));
        assertTrue(AbilityRules.hasManaToHeal(0.0, true));
        assertFalse(AbilityRules.hasManaToHeal(0.0, false));
        assertTrue(AbilityRules.hasManaToHeal(1.0, false));
        assertEquals(36, AbilityRules.MAIN_INVENTORY_SLOTS);
        assertTrue(AbilityRules.isMainInventorySlot(0));
        assertTrue(AbilityRules.isMainInventorySlot(35));
        assertFalse(AbilityRules.isMainInventorySlot(36));
        assertFalse(AbilityRules.isMainInventorySlot(-1));
        String ironHelp = AbilityRules.helpFallback(AbilityRules.IRON_HEART);
        assertTrue(ironHelp.contains("iron ingot"));
        assertTrue(ironHelp.contains("maximum health"));
        assertTrue(ironHelp.contains("minutes"));
        assertTrue(ironHelp.contains("cancel your own"));
        assertTrue(ironHelp.contains("cannot cancel another"));
        assertTrue(ironHelp.contains("silver"));
        assertTrue(ironHelp.contains("still have mana"));
        assertTrue(ironHelp.contains("gain skill"));
        assertEquals(60, AbilityRules.IRON_HEART_SPARKLE_TICKS);
        assertTrue(AbilityRules.helpFallback(AbilityRules.GROW).contains("Double-right-click a plant"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.GROW).contains("improves that soil"));
        String magicHelp = AbilityRules.helpFallback(AbilityRules.MAGIC_ARROW);
        assertTrue(magicHelp.contains("Double-right-click"));
        assertTrue(magicHelp.contains("nether quartz"));
        assertTrue(magicHelp.contains("charcoal"));
        assertTrue(magicHelp.contains("not a bundle"));
        assertTrue(magicHelp.contains("adds +2"));
        assertTrue(magicHelp.contains("the bolt burns"));
        assertTrue(magicHelp.contains("One bolt per level"));
        assertTrue(magicHelp.contains("magic damage"));
        assertTrue(magicHelp.contains("ignores armor"));
        assertTrue(magicHelp.contains("do not deflect"));
        assertTrue(magicHelp.contains("Witches resist"));
        assertTrue(magicHelp.contains("every player can see it"));
        assertTrue(magicHelp.contains("more than once"));
        assertTrue(magicHelp.contains("overkill"));
        assertTrue(magicHelp.contains("More than 3"));
        assertTrue(magicHelp.contains("square root"));
        assertTrue(magicHelp.contains("4 quartz still costs 2"));
        assertTrue(magicHelp.contains("Two or three"));
        assertFalse(magicHelp.contains("10 seconds"));
        assertFalse(magicHelp.contains("minus skill"));
        assertFalse(magicHelp.contains("3 times"));
        assertFalse(magicHelp.contains("Every 3 ability levels"));
        assertFalse(magicHelp.contains("mana level"));
        assertFalse(magicHelp.contains("Fire bolt"));
        String flightHelp = AbilityRules.helpFallback(AbilityRules.FLIGHT);
        assertTrue(flightHelp.contains("sneak on a block"));
        assertTrue(flightHelp.contains("Double-right-click"));
        assertTrue(flightHelp.contains("gain skill"));
        assertTrue(flightHelp.contains("phantom membrane"));
        assertTrue(flightHelp.contains("not a bundle"));
        assertTrue(flightHelp.contains("adds +3"));
        assertTrue(flightHelp.contains("each renew consumes another"));
        assertEquals(3, AbilityRules.FLIGHT_MEMBRANE_BONUS);
        assertEquals(0, AbilityRules.flightMembraneBonus(false));
        assertEquals(3, AbilityRules.flightMembraneBonus(true));
        assertTrue(AbilityRules.autoRenews(AbilityRules.FLIGHT));
        assertFalse(AbilityRules.autoRenews(AbilityRules.LIGHT));
        assertTrue(AbilityRules.autoRenews(AbilityRules.IRON_HEART));
        assertTrue(AbilityRules.autoRenews(AbilityRules.MASTER_BUILDER));
        assertFalse(AbilityRules.autoRenews(AbilityRules.DIAMOND_SKIN));
        assertFalse(AbilityRules.autoRenews(AbilityRules.EMPOWER));
        assertTrue(AbilityRules.autoRenews(AbilityRules.BATTERY));
        assertFalse(AbilityRules.autoRenews(AbilityRules.LAPIS_SHIELD));
        assertFalse(AbilityRules.autoRenews(AbilityRules.WRITE_TOME));
        assertFalse(AbilityRules.autoRenews(AbilityRules.READ_TOME));
        assertFalse(AbilityRules.autoRenews(AbilityRules.POWER_MINE));
        assertFalse(AbilityRules.autoRenews(AbilityRules.HEAL));
        assertTrue(AbilityRules.helpFallback(AbilityRules.POWER_MINE).contains("pickaxe"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("compass"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("nether quartz"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("not required"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("square root"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("not a bundle"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("from that stack"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("capped at your skill"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("Skill 4 spends at most 4 quartz"));
        assertFalse(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("1 nether quartz"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("Costs 1 mana"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("approximate distance"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("coal 1"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("diamond 11"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("ancient debris 13"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.DETECT_ORE).contains("rounded ability level minus the ore difficulty"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.SLOW).contains("Double-right-click"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.SLOW).contains("string"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.SLOW).contains("20%"));
        String senseHelp = AbilityRules.helpFallback(AbilityRules.SENSE_EVIL);
        assertTrue(senseHelp.contains("spider eye"));
        assertTrue(senseHelp.contains("Double-right-click"));
        assertTrue(senseHelp.contains("Hold the click to eat it instead"));
        assertTrue(senseHelp.contains("other ability durations"));
        assertTrue(AbilityRules.teacherInstruction(AbilityRules.SENSE_EVIL).contains("Hold the click to eat it instead"));
        assertTrue(senseHelp.contains("250"));
        assertTrue(senseHelp.contains("biome boss"));
        assertEquals(120, AbilityRules.SENSE_EVIL_SPARKLE_TICKS);
        assertTrue(senseHelp.contains("1 minute times your ability level"));
        assertTrue(senseHelp.contains("white outline through blocks"));
        assertTrue(senseHelp.contains("8 blocks times your ability level"));
        assertTrue(senseHelp.contains("through solid blocks"));
        assertEquals(0.0, AbilityRules.senseHostileRange(0), 1e-9);
        assertEquals(8.0, AbilityRules.senseHostileRange(1), 1e-9);
        assertEquals(16.0, AbilityRules.senseHostileRange(2), 1e-9);
        assertEquals(19.2, AbilityRules.senseHostileRange(2.4), 1e-9);
        assertTrue(AbilityRules.senseHostileInRange(0.0, 1));
        assertTrue(AbilityRules.senseHostileInRange(64.0, 1));
        assertFalse(AbilityRules.senseHostileInRange(64.01, 1));
        assertFalse(AbilityRules.senseHostileInRange(0.0, 0));
        assertFalse(AbilityRules.senseHostileInRange(-1.0, 2));
        assertEquals(0, AbilityRules.senseMarkOutlineTicks(0));
        assertEquals(1200, AbilityRules.senseMarkOutlineTicks(1));
        assertEquals(2400, AbilityRules.senseMarkOutlineTicks(2));
        assertEquals(2880, AbilityRules.senseMarkOutlineTicks(2.4));
        String smiteHelp = AbilityRules.helpFallback(AbilityRules.SMITE_EVIL);
        assertTrue(smiteHelp.contains("golden sword"));
        assertTrue(smiteHelp.contains("heavy golden sword"));
        assertTrue(smiteHelp.contains("Double-right-click"));
        assertTrue(smiteHelp.contains("1/4 mana"));
        assertTrue(smiteHelp.contains("at least 1 mana"));
        assertTrue(smiteHelp.contains("crosshair turns gold"));
        assertTrue(smiteHelp.contains("hostile"));
        assertTrue(smiteHelp.contains("does not choose another"));
        assertTrue(smiteHelp.contains("gold beam"));
        assertFalse(smiteHelp.contains("Undead"));
        assertFalse(smiteHelp.contains("flash of light"));
        assertEquals(5.0, AbilityRules.smiteRange(5), 1e-9);
        assertEquals(0.0, AbilityRules.smiteRange(0), 1e-9);
        assertEquals(0, AbilityRules.cooldownTicks(AbilityRules.SMITE_EVIL, 10, 9));
        assertEquals(0, AbilityRules.cooldownTicks(AbilityRules.SMITE_EVIL, 0, 0, 1.0));
        assertEquals(
                AbilityRules.cooldownTicks(0, 0),
                AbilityRules.cooldownTicks(AbilityRules.SMITE_EVIL, 0, 0, 0.0));
        assertEquals(
                AbilityRules.cooldownTicks(1, 4),
                AbilityRules.cooldownTicks(AbilityRules.SMITE_EVIL, 1, 4, 0.99));
        assertEquals(1.0, AbilityRules.practiceManaCost(AbilityRules.SMITE_EVIL), 1e-9);
        assertEquals(1.0, AbilityRules.practiceManaCost(AbilityRules.HEAL), 1e-9);
        assertTrue(smiteHelp.contains("practice"));
        assertTrue(smiteHelp.contains("spends 1 mana"));
        assertTrue(smiteHelp.contains("normal cooldown"));
        assertTrue(smiteHelp.contains("does not strike"));
        assertEquals(AbilityRules.SMITE_EVIL, AbilityRules.abilityByTopic("magic melee"));
        assertEquals(AbilityRules.SMITE_EVIL, AbilityRules.abilityByTopic("magicmelee"));
        assertEquals(AbilityRules.SMITE_EVIL, AbilityRules.abilityByTopic("smite evil"));
        assertTrue(AbilityRules.abilityTopics().contains("magic melee"));
        assertEquals(null, AbilityRules.helpFallback(AbilityRules.LIGHT));
        String powerHelp = AbilityRules.powerHelpFallback();
        assertTrue(powerHelp.contains("skill"));
        assertTrue(powerHelp.contains("square root"));
        assertTrue(powerHelp.contains("Effective level is at least 0."));
        assertFalse(powerHelp.contains("1/3 mana level"));
        assertFalse(powerHelp.contains("used more times than your mana level"));
        assertFalse(powerHelp.contains("also add your mana level"));
        assertTrue(powerHelp.contains("Below 1 the cast is practice"));
        assertFalse(AbilityRules.indexHelpFallback().contains("Charcoal: Fire bolt"));
        assertFalse(AbilityRules.indexHelpFallback().contains("Fire bolt"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Nether quartz: Lightning"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Iron ingot: Iron Heart"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Glowstone dust"));
        assertEquals(null, AbilityRules.helpFallback(null));
        assertEquals(null, AbilityRules.helpFallback("unknown"));
        assertEquals(AbilityRules.indexHelpLines().size(), AbilityRules.indexHelpKeys().size());
        assertEquals(AbilityRules.powerHelpLines().size(), AbilityRules.powerHelpKeys().size());
        assertTrue(AbilityRules.indexHelpLines().size() > 15);
        assertEquals(AbilityRules.HEAL, AbilityRules.abilityByTopic("healing"));
        assertEquals(AbilityRules.IRON_HEART, AbilityRules.abilityByTopic("Iron Heart"));
        assertEquals(AbilityRules.MAGIC_ARROW, AbilityRules.abilityByTopic("fire-bolt"));
        assertEquals(AbilityRules.MAGIC_ARROW, AbilityRules.abilityByTopic("firebolt"));
        assertEquals(null, AbilityRules.abilityByTopic("let there be light"));
        assertEquals(null, AbilityRules.abilityByTopic("light"));
        assertEquals(AbilityRules.EMPOWER, AbilityRules.abilityByTopic("empower"));
        assertEquals(AbilityRules.EMPOWER, AbilityRules.abilityByTopic("glowstone dust"));
        assertEquals(null, AbilityRules.abilityByTopic("redstone"));
        assertEquals(AbilityRules.BATTERY, AbilityRules.abilityByTopic("battery"));
        assertEquals(AbilityRules.LAPIS_SHIELD, AbilityRules.abilityByTopic("amethyst shield"));
        assertEquals(AbilityRules.LAPIS_SHIELD, AbilityRules.abilityByTopic("amethyst"));
        assertEquals(AbilityRules.LAPIS_SHIELD, AbilityRules.abilityByTopic("lapis shield"));
        assertEquals(AbilityRules.LAPIS_SHIELD, AbilityRules.abilityByTopic("lapus"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("before armor"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("1 per 3"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("1 per 5"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("1 per 7"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("rounded up"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("20 seconds times your ability level"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("10 seconds"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("Twenty seconds of duration fuel takes 30 seconds"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("not a bundle"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("harmful effects"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("adds another +2"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("does not cancel"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("runs until it ends"));
        assertFalse(AbilityRules.helpFallback(AbilityRules.LAPIS_SHIELD).contains("to cancel"));
        assertTrue(AbilityRules.teacherInstruction(AbilityRules.LAPIS_SHIELD).contains("does not cancel"));
        assertFalse(AbilityRules.teacherInstruction(AbilityRules.LAPIS_SHIELD).contains("again to cancel"));
        assertEquals(2, AbilityRules.lapisCastBonus(true));
        assertEquals(0, AbilityRules.lapisCastBonus(false));
        assertEquals(400, AbilityRules.lapisShieldDurationTicks(1));
        assertEquals(800, AbilityRules.lapisShieldDurationTicks(2));
        assertEquals(1000, AbilityRules.lapisShieldDurationTicks(2.5));
        assertEquals(0, AbilityRules.lapisShieldDurationTicks(0));
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.LAPIS_SHIELD), 1e-9);
        assertEquals(AbilityRules.WRITE_TOME, AbilityRules.abilityByTopic("write tome"));
        assertEquals(AbilityRules.WRITE_TOME, AbilityRules.abilityByTopic("book"));
        assertEquals(AbilityRules.READ_TOME, AbilityRules.abilityByTopic("read tome"));
        assertEquals(AbilityRules.READ_TOME, AbilityRules.abilityByTopic("tome"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("Above level 30 and at 30 or below"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("80% plus 2% per ability level"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("exactly level 30"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("return to level 0"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("stored on the book"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("experience level 7 or higher"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("Two or more add +2"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("make 2, 3, or 4 tomes"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.WRITE_TOME).contains("makes 4 tomes"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.READ_TOME).contains("80% of the saved experience"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.READ_TOME).contains("plus 2% per ability level"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.READ_TOME).contains("above or below level 30"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.READ_TOME).contains("Sneak and right-click"));
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.WRITE_TOME), 1e-9);
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.READ_TOME), 1e-9);
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.RESTORE_LIFE), 1e-9);
        assertEquals(AbilityRules.WRITE_TOME, AbilityRules.ABILITY_IDS.get(AbilityRules.ABILITY_IDS.size() - 3));
        assertEquals(AbilityRules.READ_TOME, AbilityRules.ABILITY_IDS.get(AbilityRules.ABILITY_IDS.size() - 2));
        assertEquals(AbilityRules.RESTORE_LIFE, AbilityRules.ABILITY_IDS.getLast());
        assertEquals(17, AbilityRules.restoreLifeDiamonds(0, 0));
        assertEquals(13, AbilityRules.restoreLifeDiamonds(0, 4));
        assertEquals(12, AbilityRules.restoreLifeDiamonds(0, 5));
        assertEquals(12, AbilityRules.restoreLifeDiamonds(0, 5.9));
        assertEquals(3, AbilityRules.restoreLifeDiamonds(14, 0));
        assertEquals(19, AbilityRules.restoreLifeDiamonds(-2, 0));
        assertEquals(11, AbilityRules.restoreLifeDiamonds(5, 1));
        assertEquals(3, AbilityRules.restoreLifeDiamonds(0, 40));
        assertEquals(
                "Restore Life needs " + AbilityRules.RESTORE_LIFE_MANA_COST + " mana.",
                AbilityRules.RESTORE_LIFE_MANA_NEED);
        assertEquals(AbilityRules.RESTORE_LIFE, AbilityRules.abilityByTopic("restore life"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("the square root of its level, rounded down"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("1 mana reaches level 3"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("2 mana reaches level 8"));
        assertFalse(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("4 mana"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.BATTERY).contains("the square root of its level, rounded down"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.BATTERY).contains("1 mana reaches level 3"));
        assertFalse(AbilityRules.helpFallback(AbilityRules.BATTERY).contains("no mana"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("at least 3"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("holding a diamond"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("keeps the diamonds"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("Two or more diamonds in hand add +2"));
        assertFalse(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("diamond block"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("still needed for full lives"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("below -6"));
        assertFalse(AbilityRules.helpFallback(AbilityRules.RESTORE_LIFE).contains("consumed"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Diamond: Restore Life"));
        assertFalse(AbilityRules.indexHelpFallback().contains("Diamond block"));
        assertEquals(AbilityRules.RESTORE_LIFE, AbilityRules.abilityByTopic("diamond"));
        assertEquals(null, AbilityRules.abilityByTopic("diamond block"));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.RESTORE_LIFE, "minecraft:diamond", 2, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.RESTORE_LIFE, "minecraft:diamond", 1, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.RESTORE_LIFE, "minecraft:diamond_block", 2, false, 0));
        assertEquals(null, AbilityRules.abilityByTopic("mining"));
        for (String line : AbilityRules.indexHelpLines()) {
            assertTrue(line.length() <= EhmHelp.MAX_LINE_CHARS, line);
        }
        for (String line : AbilityRules.powerHelpLines()) {
            assertTrue(line.length() <= EhmHelp.MAX_LINE_CHARS, line);
        }
        for (String ability : AbilityRules.ABILITY_IDS) {
            for (String line : AbilityRules.helpParts(ability)) {
                assertTrue(line.length() <= EhmHelp.MAX_LINE_CHARS, line);
            }
        }
        assertTrue(AbilityRules.indexHelpFallback().contains("Paper: Healing"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Any hoe: Let it grow"));
        assertFalse(AbilityRules.indexHelpFallback().contains("Let there be light"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Any pickaxe: Power mining"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Compass: Detect ore"));
        assertTrue(AbilityRules.indexHelpFallback().contains("String: Slow"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Spider eye: Sense Evil"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Golden sword or heavy golden sword: Magic Melee"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Clay brick: Master Builder"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Glowstone dust: Empower"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Quartz block: Battery"));
        assertTrue(AbilityRules.indexHelpFallback().contains("minus 2, and at least 0"));
        assertFalse(AbilityRules.indexHelpFallback().contains("Diamond Skin"));
        assertTrue(AbilityRules.indexHelpFallback().contains("Read Tome keeps the tome"));
        assertTrue(AbilityRules.indexHelpFallback().contains("half your skill"));
        assertTrue(AbilityRules.powerHelpFallback().contains("Practice keeps the dust"));
        assertTrue(AbilityRules.helpFallback(AbilityRules.READ_TOME).contains("Below 1 the tome is kept"));
        assertEquals("Healing", AbilityRules.nameFallback(AbilityRules.HEAL));
        assertEquals("Iron Heart", AbilityRules.nameFallback(AbilityRules.IRON_HEART));
        assertEquals("this ability", AbilityRules.nameFallback(AbilityRules.FIRE_BOLT));
        assertEquals("Lightning", AbilityRules.nameFallback(AbilityRules.MAGIC_ARROW));
        assertEquals("Flight", AbilityRules.nameFallback(AbilityRules.FLIGHT));
        assertEquals("Let it grow", AbilityRules.nameFallback(AbilityRules.GROW));
        assertEquals("Power mining", AbilityRules.nameFallback(AbilityRules.POWER_MINE));
        assertEquals("Detect ore", AbilityRules.nameFallback(AbilityRules.DETECT_ORE));
        assertEquals("Slow", AbilityRules.nameFallback(AbilityRules.SLOW));
        assertEquals("Sense Evil", AbilityRules.nameFallback(AbilityRules.SENSE_EVIL));
        assertEquals("Magic Melee", AbilityRules.nameFallback(AbilityRules.SMITE_EVIL));
        assertEquals("Master Builder", AbilityRules.nameFallback(AbilityRules.MASTER_BUILDER));
        assertEquals("this ability", AbilityRules.nameFallback(AbilityRules.DIAMOND_SKIN));
        assertEquals("Empower", AbilityRules.nameFallback(AbilityRules.EMPOWER));
        assertEquals("Battery", AbilityRules.nameFallback(AbilityRules.BATTERY));
        assertEquals("Write Tome of the Wise", AbilityRules.nameFallback(AbilityRules.WRITE_TOME));
        assertEquals("Read Tome of the Wise", AbilityRules.nameFallback(AbilityRules.READ_TOME));
        assertEquals("Restore Life", AbilityRules.nameFallback(AbilityRules.RESTORE_LIFE));
        assertEquals("this ability", AbilityRules.nameFallback(AbilityRules.LIGHT));
        assertEquals("tougher.ability.detect_ore", AbilityRules.nameKey(AbilityRules.DETECT_ORE));
        assertTrue(AbilityRules.lockedFallback(AbilityRules.HEAL).contains("Healing"));
        assertTrue(AbilityRules.lockedFallback(AbilityRules.DETECT_ORE).contains("Detect ore"));
        assertFalse(AbilityRules.lockedFallback(AbilityRules.FLIGHT).contains("this ability"));
    }

    @Test
    void lowLevelCastsPractice() {
        assertEquals(-2, AbilityRules.DEFAULT_LEVEL_OFFSET);
        assertEquals(0.0, AbilityRules.power(AbilityRules.HEAL, 0, 0, -2), 1e-9);
        assertEquals(0.0, AbilityRules.power(AbilityRules.HEAL, 1, 0, -2), 1e-9);
        assertEquals(0.0, AbilityRules.power(AbilityRules.HEAL, 4, 0, -2), 1e-9);
        assertEquals(1.0, AbilityRules.power(AbilityRules.HEAL, 9, 0, -2), 1e-9);
        assertEquals(3.0, AbilityRules.power(AbilityRules.FLIGHT, 1, 4, -2), 1e-9);
        assertEquals(0.0, AbilityRules.power(AbilityRules.MAGIC_ARROW, 0, 0, -9), 1e-9);
        assertTrue(AbilityRules.practices(AbilityRules.HEAL, 0.0));
        assertTrue(AbilityRules.practices(AbilityRules.HEAL, 0.99));
        assertFalse(AbilityRules.practices(AbilityRules.HEAL, 1.0));
        assertFalse(AbilityRules.writeTomeRefuses(0, 0, 0.0));
        assertFalse(AbilityRules.writeTomeRefuses(0, 0, 0.99));
        assertFalse(AbilityRules.writeTomeRefuses(40, 1, 0.0));
        assertTrue(AbilityRules.writeTomeRefuses(0, 0, 1.0));
        assertTrue(AbilityRules.writeTomeRefuses(0, 1, 4.0));
        assertTrue(AbilityRules.writeTomeRefuses(40, 0, 4.0));
        assertFalse(AbilityRules.writeTomeRefuses(40, 1, 1.0));
        assertEquals(9, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 0, -2));
        assertEquals(1, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 8, -2));
        assertEquals(0, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 9, -2));
        assertEquals(1, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 0, 0));
        assertEquals(0, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 1, 0));
        assertEquals(4, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 0, -1));
        assertEquals(1, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 3, -1));
        assertEquals(0, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 4, -1));
        assertEquals(0, AbilityRules.practicesUntilUnbuffed(AbilityRules.HEAL, 0, 1));
    }

    @Test
    void offhandRedstoneBoostsSkillBeforeOffset() {
        assertEquals(0, AbilityRules.redstoneDustCap(0));
        assertEquals(1, AbilityRules.redstoneDustCap(1));
        assertEquals(1, AbilityRules.redstoneDustCap(3));
        assertEquals(2, AbilityRules.redstoneDustCap(4));
        assertEquals(2, AbilityRules.redstoneDustCap(8));
        assertEquals(3, AbilityRules.redstoneDustCap(10));
        assertEquals(8, AbilityRules.redstoneDustCap(64));
        assertEquals(0.0, AbilityRules.redstoneSkillBoost(0, 64), 1e-9);
        assertEquals(0, AbilityRules.redstoneDustToConsume(0, 64));
        assertEquals(0.5, AbilityRules.redstoneSkillBoost(1, 4), 1e-9);
        assertEquals(0, AbilityRules.redstoneDustToConsume(1, 4));
        assertEquals(1.0, AbilityRules.redstoneSkillBoost(16, 1), 1e-9);
        assertEquals(1, AbilityRules.redstoneDustToConsume(16, 1));
        assertEquals(2.0, AbilityRules.redstoneSkillBoost(16, 9), 1e-9);
        assertEquals(2, AbilityRules.redstoneDustToConsume(16, 9));
        assertEquals(2.0, AbilityRules.redstoneSkillBoost(16, 16), 1e-9);
        assertEquals(4, AbilityRules.redstoneDustCap(16));
        assertEquals(2, AbilityRules.redstoneDustToConsume(16, 16));
        assertEquals(2.0, AbilityRules.redstoneSkillBoost(16, 64), 1e-9);
        assertEquals(2, AbilityRules.redstoneDustToConsume(16, 64));
        assertEquals(2.5, AbilityRules.redstoneSkillBoost(25, 64), 1e-9);
        assertEquals(2, AbilityRules.redstoneDustToConsume(25, 64));
        assertEquals(0.0, AbilityRules.power(AbilityRules.HEAL, 4, 0, -2), 1e-9);
        assertEquals(1.0, AbilityRules.power(AbilityRules.HEAL, 4, 0, -2, 1), 1e-9);
        assertEquals(1.0, AbilityRules.power(AbilityRules.HEAL, 9, 0, -2), 1e-9);
        assertEquals(2.0, AbilityRules.power(AbilityRules.HEAL, 9, 0, -2, 1), 1e-9);
        assertEquals(12.0, AbilityRules.power(AbilityRules.HEAL, 100, 0, -2, 16), 1e-9);
    }

    @Test
    void playerSkillsListsLearnedAbilitiesInCatalogOrder() {
        assertTrue(AbilityRules.playerSkills(Map.of()).isEmpty());
        assertTrue(AbilityRules.playerSkills(null).isEmpty());
        var skills = AbilityRules.playerSkills(
                Map.of(AbilityRules.FLIGHT, 4, AbilityRules.HEAL, 9, AbilityRules.GROW, 0));
        assertEquals(2, skills.size());
        assertEquals(AbilityRules.HEAL, skills.get(0).id());
        assertEquals("Healing", skills.get(0).name());
        assertEquals(9, skills.get(0).uses());
        assertEquals(3.0, skills.get(0).skill(), 1e-9);
        assertEquals(AbilityRules.FLIGHT, skills.get(1).id());
        assertEquals(4, skills.get(1).uses());
        assertEquals(2.0, skills.get(1).skill(), 1e-9);
        assertEquals("3", AbilityRules.powerLabel(skills.get(0).skill()));
    }

    @Test
    void supplyBonusAddsHeldCatalystAndTools() {
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.HEAL, "minecraft:stick", 1, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.HEAL, "minecraft:stick", 1, true, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.HEAL, "minecraft:paper", 1, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.HEAL, "minecraft:paper", 8, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.HEAL, "minecraft:paper", 8, true, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.HEAL, "minecraft:paper", 1, true, 9));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.HEAL, "minecraft:redstone", 8, true, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.GROW, "minecraft:iron_hoe", 1, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.GROW, "minecraft:iron_hoe", 1, true, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.GROW, "minecraft:paper", 8, true, 0));
        assertEquals(5, AbilityRules.supplyBonus(AbilityRules.POWER_MINE, "minecraft:netherite_pickaxe", 1, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.DETECT_ORE, "minecraft:compass", 1, false, 0));
        assertEquals(1, AbilityRules.supplyBonus(AbilityRules.DETECT_ORE, "minecraft:compass", 1, false, 1));
        assertEquals(1, AbilityRules.supplyBonus(AbilityRules.DETECT_ORE, "minecraft:compass", 1, false, 2));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.DETECT_ORE, "minecraft:compass", 1, true, 3));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.DETECT_ORE, "minecraft:stick", 1, false, 4));
        assertEquals(3, AbilityRules.supplyBonus(AbilityRules.DETECT_ORE, "minecraft:compass", 1, false, 8));
        assertEquals(8, AbilityRules.supplyBonus(AbilityRules.DETECT_ORE, "minecraft:compass", 1, false, 64));
        assertEquals(4, AbilityRules.supplyBonus(
                AbilityRules.DETECT_ORE, "minecraft:compass", 1, false, 64, false, false, 16));
        assertEquals(0, AbilityRules.supplyBonus(
                AbilityRules.DETECT_ORE, "minecraft:compass", 1, false, 64, false, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.LIGHT, "minecraft:coal", 4, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.IRON_HEART, "minecraft:iron_ingot", 2, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.IRON_HEART, "minecraft:iron_ingot", 2, true, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.IRON_HEART, "minecraft:iron_ingot", 1, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:quartz", 1, false, 0, true));
        assertEquals(4, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:quartz", 2, false, 0, true));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:stick", 1, false, 0, true));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:quartz", 1, false, 0, false));
        assertEquals(0, AbilityRules.charcoalArrowBonus(false));
        assertEquals(2, AbilityRules.charcoalArrowBonus(true));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.FLIGHT, "minecraft:feather", 1, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.FLIGHT, "minecraft:feather", 2, false, 0));
        assertEquals(3, AbilityRules.supplyBonus(AbilityRules.FLIGHT, "minecraft:feather", 1, false, 0, false, true));
        assertEquals(5, AbilityRules.supplyBonus(AbilityRules.FLIGHT, "minecraft:feather", 2, false, 0, false, true));
        assertEquals(3, AbilityRules.supplyBonus(AbilityRules.FLIGHT, "minecraft:stick", 1, false, 0, false, true));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.FLIGHT, "minecraft:feather", 1, false, 0, false, false));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.SMITE_EVIL, "minecraft:golden_sword", 1, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.SMITE_EVIL, "minecraft:golden_sword", 2, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.SMITE_EVIL, "tougher:heavy_golden_sword", 1, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.SMITE_EVIL, "minecraft:golden_sword", 1, true, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:quartz", 2, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:quartz", 3, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:quartz", 4, false, 0, false));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.MAGIC_ARROW, "minecraft:quartz", 4, false, 0, true));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.MASTER_BUILDER, "minecraft:brick", 2, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.MASTER_BUILDER, "minecraft:brick", 1, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.MASTER_BUILDER, "minecraft:brick", 3, true, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.MASTER_BUILDER, "minecraft:stone_bricks", 2, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.DIAMOND_SKIN, "minecraft:diamond", 2, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.EMPOWER, "minecraft:glowstone_dust", 2, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.EMPOWER, "minecraft:glowstone_dust", 1, true, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.EMPOWER, "minecraft:redstone", 2, false, 0));
        assertEquals(2, AbilityRules.supplyBonus(AbilityRules.BATTERY, "minecraft:quartz_block", 2, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(AbilityRules.BATTERY, "minecraft:quartz_block", 1, false, 0));
        assertEquals(0, AbilityRules.supplyBonus(null, "minecraft:coal", 4, true, 9));
        assertFalse(AbilityRules.isHeldGoldenItem("minecraft:gold_ingot"));
        assertFalse(AbilityRules.isHeldGoldenItem("minecraft:gold_block"));
        assertFalse(AbilityRules.isHeldGoldenItem("minecraft:gold_nugget"));
        assertTrue(AbilityRules.isHeldGoldenItem("minecraft:golden_hoe"));
        assertTrue(AbilityRules.isHeldGoldenItem("minecraft:golden_sword"));
        assertTrue(AbilityRules.isHeldGoldenItem("tougher:heavy_golden_sword"));
        assertTrue(AbilityRules.isHeldGoldenItem("tougher:heavy_golden_axe"));
        assertFalse(AbilityRules.isHeldGoldenItem("tougher:heavy_iron_sword"));
        assertTrue(AbilityRules.isGoldArmor("minecraft:golden_chestplate"));
        assertFalse(AbilityRules.isGoldArmor("minecraft:golden_hoe"));
        assertEquals(0, AbilityRules.goldAbilityBonus(0, false));
        assertEquals(1, AbilityRules.goldAbilityBonus(0, true));
        assertEquals(4, AbilityRules.goldAbilityBonus(4, false));
        assertEquals(5, AbilityRules.goldAbilityBonus(4, true));
        Map<String, String> worn = AbilityRules.updateGoldWear(
                Map.of(), Map.of("head", "minecraft:golden_helmet", "main", "minecraft:golden_hoe"), 0L);
        assertEquals(0, AbilityRules.readyGoldBonus(worn, 599L));
        assertEquals(1, AbilityRules.readyGoldBonus(worn, 600L));
        assertEquals(1, AbilityRules.readyGoldBonus(worn, 1799L));
        assertEquals(2, AbilityRules.readyGoldBonus(worn, 1800L));
        Map<String, String> removed = AbilityRules.updateGoldWear(worn, Map.of("head", "minecraft:golden_helmet"), 700L);
        assertEquals(0, AbilityRules.readyGoldBonus(removed, 700L));
        Map<String, String> swapped = AbilityRules.updateGoldWear(
                worn, Map.of("head", "minecraft:golden_helmet", "main", "minecraft:golden_sword"), 700L);
        assertEquals(0, AbilityRules.readyGoldBonus(swapped, 700L));
        assertEquals(1, AbilityRules.readyGoldBonus(swapped, 1300L));
        assertEquals(2, AbilityRules.readyGoldBonus(swapped, 1800L));
        assertEquals(1800, AbilityRules.goldArmorStepTicks(1));
        assertEquals(3600, AbilityRules.goldArmorStepTicks(2));
        assertEquals(7200, AbilityRules.goldArmorStepTicks(3));
        assertEquals(14400, AbilityRules.goldArmorStepTicks(4));
        assertEquals(27000, AbilityRules.goldArmorDelayTicks(4));
        Map<String, String> fullSet = AbilityRules.updateGoldWear(
                Map.of(),
                Map.of(
                        "head", "minecraft:golden_helmet",
                        "chest", "minecraft:golden_chestplate",
                        "legs", "minecraft:golden_leggings",
                        "feet", "minecraft:golden_boots"),
                0L);
        assertEquals(0, AbilityRules.readyGoldBonus(fullSet, 1799L));
        assertEquals(1, AbilityRules.readyGoldBonus(fullSet, 1800L));
        assertEquals(1, AbilityRules.readyGoldBonus(fullSet, 5399L));
        assertEquals(2, AbilityRules.readyGoldBonus(fullSet, 5400L));
        assertEquals(2, AbilityRules.readyGoldBonus(fullSet, 12599L));
        assertEquals(3, AbilityRules.readyGoldBonus(fullSet, 12600L));
        assertEquals(3, AbilityRules.readyGoldBonus(fullSet, 26999L));
        assertEquals(4, AbilityRules.readyGoldBonus(fullSet, 27000L));
        Map<String, String> three = AbilityRules.updateGoldWear(
                Map.of(),
                Map.of(
                        "head", "minecraft:golden_helmet",
                        "chest", "minecraft:golden_chestplate",
                        "legs", "minecraft:golden_leggings"),
                0L);
        Map<String, String> fourthLater = AbilityRules.updateGoldWear(
                three, Map.of(
                        "head", "minecraft:golden_helmet",
                        "chest", "minecraft:golden_chestplate",
                        "legs", "minecraft:golden_leggings",
                        "feet", "minecraft:golden_boots"),
                13_000L);
        assertEquals(3, AbilityRules.readyGoldBonus(fourthLater, 13_000L));
        assertEquals(3, AbilityRules.readyGoldBonus(fourthLater, 27_399L));
        assertEquals(4, AbilityRules.readyGoldBonus(fourthLater, 27_400L));
        assertEquals(List.of(), AbilityRules.goldBonusMessages(2, 2));
        assertEquals(List.of(), AbilityRules.goldBonusMessages(3, 1));
        assertEquals(List.of("Mana level +1 (+1)"), AbilityRules.goldBonusMessages(0, 1));
        assertEquals(
                List.of("Mana level +1 (+2)", "Mana level +1 (+3)"),
                AbilityRules.goldBonusMessages(1, 3));
        assertEquals(10, AbilityRules.GOLD_SHIMMER_TICKS);
    }

    @Test
    void hintRequiresEnoughMana() {
        assertFalse(AbilityRules.hasManaToUse(0.0));
        assertFalse(AbilityRules.hasManaToUse(0.9));
        assertTrue(AbilityRules.hasManaToUse(1.0));
        assertTrue(AbilityRules.hasManaToUse(3.0));
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.HEAL), 1e-9);
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.DETECT_ORE), 1e-9);
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.DIAMOND_SKIN), 1e-9);
        assertEquals(1.0, AbilityRules.manaCost(AbilityRules.BATTERY), 1e-9);
        assertFalse(AbilityRules.hasManaToUse(AbilityRules.BATTERY, 0.0));
        assertTrue(AbilityRules.hasManaToUse(AbilityRules.BATTERY, 1.0));
        assertFalse(AbilityRules.hasManaToUse(AbilityRules.RESTORE_LIFE, 0.9));
        assertTrue(AbilityRules.hasManaToUse(AbilityRules.RESTORE_LIFE, 1.0));
        assertEquals(0.25, AbilityRules.manaCost(AbilityRules.SMITE_EVIL), 1e-9);
        assertTrue(AbilityRules.hasManaToUse(AbilityRules.SMITE_EVIL, 0.25));
        assertFalse(AbilityRules.hasManaToUse(AbilityRules.SMITE_EVIL, 0.24));
        assertTrue(AbilityRules.hasManaToUse(AbilityRules.DETECT_ORE, 1.0));
        assertTrue(AbilityRules.hasManaToUse(AbilityRules.DETECT_ORE, 2.0));
        assertTrue(AbilityRules.hasManaToUse(AbilityRules.HEAL, 1.0));
        assertFalse(AbilityRules.hasManaToUse(AbilityRules.HEAL, 0.0));
        assertTrue(AbilityRules.hasManaToHeal(0.0, true));
        assertFalse(AbilityRules.showsAbilityHints(0));
        assertTrue(AbilityRules.showsAbilityHints(1));
        assertTrue(AbilityRules.showsAbilityHints(4));
        assertEquals(1, AbilityRules.levelCostMultiplier(0.2));
        assertEquals(1, AbilityRules.levelCostMultiplier(1));
        assertEquals(1, AbilityRules.levelCostMultiplier(3));
        assertEquals(2, AbilityRules.levelCostMultiplier(4));
        assertEquals(2, AbilityRules.levelCostMultiplier(6));
        assertEquals(2, AbilityRules.levelCostMultiplier(6.1));
        assertEquals(2, AbilityRules.levelCostMultiplier(8));
        assertEquals(3, AbilityRules.levelCostMultiplier(9));
        assertEquals(3, AbilityRules.levelCostMultiplier(12));
        assertEquals(3, AbilityRules.levelCostMultiplier(12.1));
        assertEquals(5, AbilityRules.levelCostMultiplier(35));
        assertEquals(6, AbilityRules.levelCostMultiplier(36));
        assertEquals(2.0, AbilityRules.scaledManaCost(AbilityRules.RESTORE_LIFE, 6), 1e-9);
        assertEquals(1.0, AbilityRules.scaledManaCost(AbilityRules.HEAL, 3), 1e-9);
        assertEquals(2.0, AbilityRules.scaledManaCost(AbilityRules.BATTERY, 8), 1e-9);
        assertEquals(3.0, AbilityRules.scaledManaCost(AbilityRules.BATTERY, 12), 1e-9);
        assertEquals(3.0, AbilityRules.scaledManaCost(AbilityRules.RESTORE_LIFE, 9), 1e-9);
        assertEquals(3.0, AbilityRules.scaledManaCost(AbilityRules.HEAL, 9), 1e-9);
        assertEquals(5.0, AbilityRules.scaledManaCost(AbilityRules.HEAL, 35), 1e-9);
        assertEquals(3.0, AbilityRules.scaledManaCost(AbilityRules.FLIGHT, 13), 1e-9);
        assertEquals(0.25, AbilityRules.scaledManaCost(AbilityRules.SMITE_EVIL, 3), 1e-9);
        assertEquals(0.5, AbilityRules.scaledManaCost(AbilityRules.SMITE_EVIL, 8), 1e-9);
        assertEquals(0.5, AbilityRules.scaledManaCost(AbilityRules.SMITE_EVIL, 6), 1e-9);
        assertEquals(0.75, AbilityRules.scaledManaCost(AbilityRules.SMITE_EVIL, 12), 1e-9);
        assertEquals(0.75, AbilityRules.scaledManaCost(AbilityRules.SMITE_EVIL, 13), 1e-9);
        assertEquals(1.25, AbilityRules.scaledManaCost(AbilityRules.SMITE_EVIL, 35), 1e-9);
        assertEquals(8.7, AbilityRules.castLevel(AbilityRules.BATTERY, 8.7, 2.0), 1e-9);
        assertEquals(8.0, AbilityRules.castLevel(AbilityRules.BATTERY, 12.0, 2.0), 1e-9);
        assertEquals(8.0, AbilityRules.castLevel(AbilityRules.BATTERY, 13.0, 2.0), 1e-9);
        assertEquals(3.0, AbilityRules.castLevel(AbilityRules.RESTORE_LIFE, 9.0, 1.0), 1e-9);
        assertEquals(3.0, AbilityRules.castLevel(AbilityRules.RESTORE_LIFE, 8.0, 1.0), 1e-9);
        assertEquals(3.0, AbilityRules.castLevel(AbilityRules.HEAL, 3.0, 1.0), 1e-9);
        assertEquals(8.0, AbilityRules.castLevel(AbilityRules.HEAL, 8.0, 2.0), 1e-9);
        assertEquals(35.0, AbilityRules.castLevel(AbilityRules.HEAL, 35.0, 5.0), 1e-9);
        assertEquals(8.0, AbilityRules.castLevel(AbilityRules.HEAL, 35.0, 2.0), 1e-9);
        assertEquals(15.0, AbilityRules.castLevel(AbilityRules.BATTERY, 20.0, 3.0), 1e-9);
        assertEquals(24.0, AbilityRules.castLevel(AbilityRules.BATTERY, 30.0, 4.0), 1e-9);
        assertEquals(0.4, AbilityRules.castLevel(AbilityRules.BATTERY, 0.4, 5.0), 1e-9);
        assertTrue(AbilityRules.castLevel(AbilityRules.RESTORE_LIFE, 8.0, 0.0) < 0.0);
        assertTrue(AbilityRules.castLevel(AbilityRules.BATTERY, 8.0, 0.9) < 0.0);
        assertEquals(3.0, AbilityRules.castLevel(AbilityRules.HEAL, 9.0, 1.0), 1e-9);
        assertEquals(0.4, AbilityRules.castLevel(AbilityRules.HEAL, 0.4, 1.0), 1e-9);
        assertEquals(3.0, AbilityRules.castLevel(AbilityRules.SMITE_EVIL, 9.0, 0.25), 1e-9);
        assertEquals(8.0, AbilityRules.castLevel(AbilityRules.SMITE_EVIL, 9.0, 0.5), 1e-9);
        assertEquals(8.0, AbilityRules.castLevel(AbilityRules.SMITE_EVIL, 8.0, 0.5), 1e-9);
        assertEquals(8.0, AbilityRules.castLevel(AbilityRules.SMITE_EVIL, 13.0, 0.5), 1e-9);
        assertEquals(24.0, AbilityRules.castLevel(AbilityRules.SMITE_EVIL, 30.0, 1.0), 1e-9);
        assertTrue(AbilityRules.castLevel(AbilityRules.HEAL, 9.0, 0.0) < 0.0);
        assertEquals(12.0, AbilityRules.castEffect(8.0, 12.0, 1.0, 2.0), 1e-9);
        assertEquals(2.0, AbilityRules.pricedManaCost(AbilityRules.HEAL, 8.0, 2.0), 1e-9);
        assertEquals(12.0, AbilityRules.castEffect(35.0, 39.0, 1.0, 2.0), 1e-9);
        assertEquals(2.0, AbilityRules.pricedManaCost(AbilityRules.HEAL, 35.0, 2.0), 1e-9);
        assertEquals(5.0, AbilityRules.pricedManaCost(AbilityRules.HEAL, 35.0, 5.0), 1e-9);
        assertEquals(3.5, AbilityRules.castEffect(0.5, 3.5, 1.0, 1.0), 1e-9);
        assertEquals(1.0, AbilityRules.pricedManaCost(AbilityRules.HEAL, 0.5, 1.0), 1e-9);
        assertTrue(AbilityRules.castEffect(0.5, 3.5, 1.0, 0.0) < 0.0);
        assertEquals(0.5, AbilityRules.pricedManaCost(AbilityRules.SMITE_EVIL, 8.0, 0.5), 1e-9);
        assertTrue(AbilityRules.powerHelpFallback().contains("without Empower or focus bonuses"));
        assertTrue(AbilityRules.powerHelpFallback().contains("Level 3 costs 1"));
        assertTrue(AbilityRules.powerHelpFallback().contains("level 35 costs 5"));
        assertEquals(1.0, AbilityRules.practiceManaCost(AbilityRules.RESTORE_LIFE), 1e-9);
        assertEquals(1.0, AbilityRules.practiceManaCost(AbilityRules.BATTERY), 1e-9);
    }

    @Test
    void growTimesIsRoundedAbilityLevelPlusHoeBonus() {
        assertEquals(1, AbilityRules.growTimes(0, 0));
        assertEquals(1, AbilityRules.growTimes(1, 0));
        assertEquals(2, AbilityRules.growTimes(1, 4));
        assertEquals(3, AbilityRules.growTimes(2, 9));
        assertEquals(4, AbilityRules.growTimes(1, 0, 4));
        assertEquals(3, AbilityRules.GROW_HOE_DAMAGE);
        assertEquals(2, AbilityRules.GROW_RANGE);
    }

    @Test
    void growHoeDamageUsesOneUnbreakingRollLikeTilling() {
        assertEquals(3, AbilityRules.growHoeDamageTaken(0, bound -> 0));
        assertEquals(3, AbilityRules.growHoeDamageTaken(0, bound -> 1));
        assertEquals(3, AbilityRules.growHoeDamageTaken(1, bound -> 0));
        assertEquals(0, AbilityRules.growHoeDamageTaken(1, bound -> 1));
        assertEquals(3, AbilityRules.growHoeDamageTaken(3, bound -> 0));
        assertEquals(0, AbilityRules.growHoeDamageTaken(3, bound -> 1));
        assertEquals(0, AbilityRules.growHoeDamageTaken(3, bound -> 2));
    }

    @Test
    void growHoeBonusByMaterial() {
        assertEquals(0, AbilityRules.growHoeBonus("minecraft:wooden_hoe"));
        assertEquals(0, AbilityRules.growHoeBonus("minecraft:stone_hoe"));
        assertEquals(1, AbilityRules.growHoeBonus("minecraft:copper_hoe"));
        assertEquals(2, AbilityRules.growHoeBonus("minecraft:iron_hoe"));
        assertEquals(3, AbilityRules.growHoeBonus("minecraft:diamond_hoe"));
        assertEquals(4, AbilityRules.growHoeBonus("minecraft:golden_hoe"));
        assertEquals(5, AbilityRules.growHoeBonus("minecraft:netherite_hoe"));
        assertEquals(0, AbilityRules.growHoeBonus("minecraft:modded_hoe"));
        assertEquals("", AbilityRules.growHoeBonusLabel(0));
        assertEquals("+2", AbilityRules.growHoeBonusLabel(2));
        assertEquals("+4", AbilityRules.growHoeBonusLabel(4));
        assertEquals(0, AbilityRules.pickaxeBonus("minecraft:wooden_pickaxe"));
        assertEquals(1, AbilityRules.pickaxeBonus("minecraft:copper_pickaxe"));
        assertEquals(2, AbilityRules.pickaxeBonus("minecraft:iron_pickaxe"));
        assertEquals(3, AbilityRules.pickaxeBonus("minecraft:diamond_pickaxe"));
        assertEquals(4, AbilityRules.pickaxeBonus("minecraft:golden_pickaxe"));
        assertEquals(5, AbilityRules.pickaxeBonus("minecraft:netherite_pickaxe"));
        assertEquals(480, AbilityRules.powerMineDurationTicks(2.0));
        assertEquals(240, AbilityRules.powerMineDurationTicks(1.0));
    }

    @Test
    void growPicksDistinctPlantsNotOnePlantManyStages() {
        List<String> plants = List.of("a", "b", "c", "d");
        List<String> picked = AbilityRules.pickDistinctRandom(plants, 3, size -> 0);
        assertEquals(List.of("a", "b", "c"), picked);
        assertEquals(1, AbilityRules.pickDistinctRandom(plants, 1, size -> 2).size());
        assertEquals(4, AbilityRules.pickDistinctRandom(plants, 99, size -> 0).size());
        assertEquals(0, AbilityRules.pickDistinctRandom(List.of(), 5, size -> 0).size());
        assertEquals(Set.copyOf(picked).size(), picked.size(), "the same plant must not be grown twice in one cast");
    }

    @Test
    void nearestOtherPicksClosestNotSelf() {
        int[] xs = {0, 4, 1, 8};
        int[] ys = {0, 0, 0, 0};
        int[] zs = {0, 0, 0, 0};
        assertEquals(2, AbilityRules.nearestOtherIndex(0, 0, 0, xs, ys, zs, null));
        assertEquals(0, AbilityRules.nearestOtherIndex(1, 0, 0, xs, ys, zs, null));
        boolean[] skip = {false, false, true, false};
        assertEquals(1, AbilityRules.nearestOtherIndex(0, 0, 0, xs, ys, zs, skip));
        assertEquals(-1, AbilityRules.nearestOtherIndex(0, 0, 0, new int[] {0}, new int[] {0}, new int[] {0}, null));
    }

    @Test
    void lastCatalystIsKeptAndGivesNoBonus() {
        assertEquals(0, AbilityRules.catalystConsumeCount(0));
        assertEquals(1, AbilityRules.catalystConsumeCount(1));
        assertEquals(2, AbilityRules.catalystConsumeCount(2));
        assertEquals(2, AbilityRules.catalystConsumeCount(5));
        assertEquals(0, AbilityRules.catalystBonus(0));
        assertEquals(0, AbilityRules.catalystBonus(1));
        assertEquals(2, AbilityRules.catalystBonus(2));
        assertEquals(0, AbilityRules.renewConsumeCount(0));
        assertEquals(1, AbilityRules.renewConsumeCount(1));
        assertEquals(1, AbilityRules.renewConsumeCount(4));
        assertEquals(0, AbilityRules.renewCatalystBonus(0));
        assertEquals(2, AbilityRules.renewCatalystBonus(1));
        assertEquals(2, AbilityRules.renewCatalystBonus(4));
        assertEquals(9, AbilityRules.BATTERY_RESERVE_SLOT);
        assertEquals(0, AbilityRules.batteryReserveConsumeCount(0));
        assertEquals(1, AbilityRules.batteryReserveConsumeCount(1));
        assertEquals(1, AbilityRules.batteryReserveConsumeCount(64));
        assertEquals(2, AbilityRules.batteryRenewConsumeCount(true, 3, 64));
        assertEquals(1, AbilityRules.batteryRenewConsumeCount(true, 1, 64));
        assertEquals(1, AbilityRules.batteryRenewConsumeCount(false, 5, 1));
        assertEquals(0, AbilityRules.batteryRenewConsumeCount(false, 5, 0));
        assertEquals(2, AbilityRules.batteryRenewBonus(true, 2));
        assertEquals(0, AbilityRules.batteryRenewBonus(true, 1));
        assertEquals(0, AbilityRules.batteryRenewBonus(false, 64));
        assertFalse(AbilityRules.belowHalfMana(0.0, 0));
        assertFalse(AbilityRules.belowHalfMana(5.0, 10));
        assertTrue(AbilityRules.belowHalfMana(4.999, 10));
        assertFalse(AbilityRules.fellBelowHalfMana(4.0, 3.0, 10));
        assertFalse(AbilityRules.fellBelowHalfMana(5.0, 5.0, 10));
        assertTrue(AbilityRules.fellBelowHalfMana(5.0, 4.999, 10));
        assertTrue(AbilityRules.fellBelowHalfMana(10.0, 0.0, 10));
        assertFalse(AbilityRules.fellBelowHalfMana(1.0, 0.0, 0));
    }

    @Test
    void powerLabelDropsTrailingZero() {
        assertEquals("1", AbilityRules.powerLabel(1.0));
        assertEquals("3", AbilityRules.powerLabel(3.0));
        assertEquals("2.4", AbilityRules.powerLabel(1.0 + Math.sqrt(2.0)));
        assertEquals("0", AbilityRules.powerLabel(0.0));
    }

    @Test
    void healRangeIsTwoPlusAbilityLevel() {
        assertEquals(2.0, AbilityRules.healRange(0), 1e-9);
        assertEquals(3.0, AbilityRules.healRange(1), 1e-9);
        assertEquals(4.0, AbilityRules.healRange(2), 1e-9);
        assertEquals(6.4, AbilityRules.healRange(4.4), 1e-9);
        assertEquals(2.0, AbilityRules.healRange(-3), 1e-9);
        assertEquals(2.0, AbilityRules.HEAL_BASE_RANGE, 1e-9);
        assertEquals(2.0, AbilityRules.ironHeartRange(0), 1e-9);
        assertEquals(4.0, AbilityRules.ironHeartRange(2), 1e-9);
        assertEquals(2.0F, AbilityRules.ironHeartHealth(2), 1e-4F);
        assertEquals(0.0F, AbilityRules.ironHeartHealth(0), 1e-4F);
        assertEquals(1200, AbilityRules.ironHeartDurationTicks(1));
        assertEquals(2400, AbilityRules.ironHeartDurationTicks(2));
        assertEquals(0, AbilityRules.ironHeartDurationTicks(0));
        assertEquals(60, AbilityRules.IRON_HEART_SECONDS_PER_POWER);
        assertEquals(600, AbilityRules.masterBuilderDurationTicks(1));
        assertEquals(1200, AbilityRules.masterBuilderDurationTicks(2));
        assertEquals(1500, AbilityRules.masterBuilderDurationTicks(2.5));
        assertEquals(0, AbilityRules.masterBuilderDurationTicks(0));
        assertEquals(30, AbilityRules.MASTER_BUILDER_SECONDS_PER_POWER);
        assertEquals(null, AbilityRules.abilityByTopic("diamond skin"));
        assertEquals(null, AbilityRules.abilityByTopic("diamondskin"));
        assertEquals(null, AbilityRules.helpFallback(AbilityRules.DIAMOND_SKIN));
        assertFalse(AbilityRules.abilityTopics().contains("diamond skin"));
        assertEquals(AbilityRules.MASTER_BUILDER, AbilityRules.abilityByTopic("master builder"));
        String builderHelp = AbilityRules.helpFallback(AbilityRules.MASTER_BUILDER);
        assertTrue(builderHelp.contains("clay brick"));
        assertTrue(builderHelp.contains("30 seconds"));
        assertTrue(builderHelp.contains("solid blocks in the air"));
        assertTrue(builderHelp.contains("block reach"));
    }

    @Test
    void fireRangeScalesWithPower() {
        assertEquals(16.0, AbilityRules.fireRange(0), 1e-9);
        assertEquals(20.0, AbilityRules.fireRange(2), 1e-9);
        assertEquals(26.0, AbilityRules.fireRange(5), 1e-9);
    }

    @Test
    void flightDurationAndSpeedScaleWithPower() {
        assertEquals(240, AbilityRules.flightDurationTicks(2));
        assertEquals(720, AbilityRules.flightDurationTicks(6));
        assertEquals(0.0014F, AbilityRules.flightSpeed(1), 1e-6F);
        assertEquals(0.007F, AbilityRules.flightSpeed(5), 1e-6F);
        assertEquals(0.014F, AbilityRules.flightSpeed(10), 1e-6F);
        assertEquals(0.014F, AbilityRules.flightSpeed(20), 1e-6F);
        assertEquals(0.7F, AbilityRules.FLIGHT_SPEED_FACTOR, 1e-6F);
        assertFalse(AbilityRules.flightStops(false, true));
        assertFalse(AbilityRules.flightStops(true, false));
        assertTrue(AbilityRules.flightStops(true, true));
        assertEquals(0.35, AbilityRules.flightLaunchY(0.0), 1e-9);
        assertEquals(0.5, AbilityRules.flightLaunchY(0.5), 1e-9);
    }

    @Test
    void cooldownShrinksWithLevelAndSkill() {
        assertEquals(2400, AbilityRules.cooldownTicks(0, 0));
        assertEquals(2340, AbilityRules.cooldownTicks(1, 0));
        assertEquals(60, AbilityRules.cooldownTicks(39, 0));
        assertEquals(20, AbilityRules.cooldownTicks(40, 0));
        assertEquals(20, AbilityRules.cooldownTicks(100, 0));
        assertEquals(2220, AbilityRules.cooldownTicks(1, 4));
        assertEquals(2400, AbilityRules.cooldownTicks(AbilityRules.HEAL, 0, 0));
        assertEquals(2220, AbilityRules.cooldownTicks(AbilityRules.FLIGHT, 1, 4));
        assertEquals(2400, AbilityRules.cooldownTicks(AbilityRules.MAGIC_ARROW, 0, 0));
        assertEquals(2340, AbilityRules.cooldownTicks(AbilityRules.MAGIC_ARROW, 1, 0));
        assertEquals(2220, AbilityRules.cooldownTicks(AbilityRules.MAGIC_ARROW, 1, 4));
        assertEquals(1200, AbilityRules.cooldownTicks(AbilityRules.MAGIC_ARROW, 20, 0));
        assertEquals(20, AbilityRules.cooldownTicks(AbilityRules.MAGIC_ARROW, 40, 0));
        assertEquals(
                AbilityRules.cooldownTicks(20, 100),
                AbilityRules.cooldownTicks(AbilityRules.MAGIC_ARROW, 20, 100));
    }

    @Test
    void nearestAlongAimPicksTheTargetOnTheLookRay() {
        double[] xs = {0.2, 3.0, 0.0};
        double[] ys = {0.0, 0.0, 0.0};
        double[] zs = {8.0, 2.0, -2.0};
        assertEquals(0, AbilityRules.nearestAlongAim(0, 0, 0, 0, 0, 1, 16, xs, ys, zs));
        assertEquals(1, AbilityRules.nearestAlongAim(0, 0, 0, 0, 0, 1, 4, xs, ys, zs));
        assertEquals(-1, AbilityRules.nearestAlongAim(0, 0, 0, 0, 0, 1, 1, xs, ys, zs));
        assertEquals(-1, AbilityRules.nearestAlongAim(0, 0, 0, 0, 0, 1, 16, new double[0], new double[0], new double[0]));
        double[] vx = {0.0};
        double[] vy = {0.0};
        double[] vz = {10.0};
        assertEquals(0, AbilityRules.nearestAlongAim(0, 0, 0, 0, 0, 1, 16, vx, vy, vz));
    }

    @Test
    void seekDeltaSteersTowardTheTarget() {
        double[] next = AbilityRules.seekDelta(0, 0, 0, 0, 0, 1.5, 10, 0, 10, 1.0);
        assertTrue(next[0] > 0.4);
        assertEquals(0.0, next[1], 1e-9);
        assertTrue(next[2] > 0.4);
        double speed = Math.sqrt(next[0] * next[0] + next[1] * next[1] + next[2] * next[2]);
        assertEquals(1.5, speed, 1e-9);
        double[] same = AbilityRules.seekDelta(0, 0, 0, 0, 0, 1.5, 0, 0, 20, 0.0);
        assertEquals(0.0, same[0], 1e-9);
        assertEquals(1.5, same[2], 1e-9);
    }

    @Test
    void lightningDamageAndBurnFollowTheLevel() {
        assertEquals(0, AbilityRules.projectileDamage(0));
        assertEquals(0, AbilityRules.projectileDamage(-2));
        assertEquals(1, AbilityRules.projectileDamage(1));
        assertEquals(2, AbilityRules.projectileDamage(2));
        assertEquals(2, AbilityRules.projectileDamage(2.5));
        assertEquals(5, AbilityRules.projectileDamage(5));
        assertEquals(0, AbilityRules.projectileBurnSeconds(0));
        assertEquals(1, AbilityRules.projectileBurnSeconds(0.6));
        assertEquals(2, AbilityRules.projectileBurnSeconds(1.6));
        assertEquals(3, AbilityRules.projectileBurnSeconds(2.5));
    }

    @Test
    void missileStormBonusMatchesTheArrowsConsumed() {
        assertEquals(2, AbilityRules.missileStormArrowBonus(5, 4));
        assertEquals(0, AbilityRules.missileStormArrowBonus(5, 3));
        assertEquals(3, AbilityRules.missileStormArrowBonus(5, 9));
        assertEquals(2, AbilityRules.missileStormArrowBonus(2, 16));
        assertEquals(4, AbilityRules.missileStormArrowBonus(10, 16));
        assertEquals(1, AbilityRules.missileStormArrowBonus(1, 100));
        assertEquals(0, AbilityRules.missileStormArrowBonus(0, 16));
        assertEquals(0, AbilityRules.missileStormArrowBonus(0.9, 16));
        assertEquals(2, AbilityRules.missileStormArrowsToConsume(5, 4));
        assertEquals(1, AbilityRules.missileStormArrowsToConsume(5, 1));
        assertEquals(2, AbilityRules.missileStormArrowsToConsume(5, 2));
        assertEquals(2, AbilityRules.missileStormArrowsToConsume(5, 3));
        assertEquals(1, AbilityRules.missileStormArrowsToConsume(1, 4));
        assertEquals(3, AbilityRules.missileStormArrowsToConsume(10, 9));
        assertEquals(1, AbilityRules.missileStormArrowsToConsume(0, 4));
        assertEquals(8.0, AbilityRules.missileStormLevel(5, 9), 1e-9);
        assertEquals(5.0, AbilityRules.missileStormLevel(5, 3), 1e-9);
    }

    @Test
    void missileStormSpreadsShotsBeforeItOverkills() {
        assertArrayEquals(new int[] {0, 0, 0, 0}, AbilityRules.assignMissileShots(4, 6, new double[] {20}, new double[] {0}));
        assertArrayEquals(
                new int[] {1, 0},
                AbilityRules.assignMissileShots(2, 6, new double[] {10, 10}, new double[] {1, 0}));
        assertArrayEquals(
                new int[] {1, 0, 1, 0},
                AbilityRules.assignMissileShots(4, 6, new double[] {10, 10}, new double[] {1, 0}));
        assertArrayEquals(
                new int[] {1, 2, 0},
                AbilityRules.assignMissileShots(3, 6, new double[] {7, 7, 7}, new double[] {2, 0, 1}));
        assertArrayEquals(new int[] {0, 0}, AbilityRules.assignMissileShots(2, 6, new double[] {5}, new double[] {0}));
        assertEquals(0, AbilityRules.assignMissileShots(0, 6, new double[] {20}, new double[] {0}).length);
        assertEquals(0, AbilityRules.assignMissileShots(2, 6, new double[0], new double[0]).length);
    }

    @Test
    void fireBoltEffectiveLevelIgnoresManaLevel() {
        assertEquals(0.0, AbilityRules.power(AbilityRules.HEAL, 0, 0, 0), 1e-9);
        assertEquals(0.0, AbilityRules.power(AbilityRules.MAGIC_ARROW, 0, 0, 0), 1e-9);
        assertEquals(1.0, AbilityRules.power(AbilityRules.HEAL, 1, 0, 0), 1e-9);
        assertEquals(1.0, AbilityRules.power(AbilityRules.MAGIC_ARROW, 1, 0, 0), 1e-9);
        assertEquals(2.0, AbilityRules.power(AbilityRules.HEAL, 4, 0, 0), 1e-9);
        assertEquals(2.0, AbilityRules.power(AbilityRules.MAGIC_ARROW, 4, 0, 0), 1e-9);
        assertEquals(0.0, AbilityRules.power(AbilityRules.SMITE_EVIL, 0, 0, -2), 1e-9);
        assertEquals(2.0, AbilityRules.power(AbilityRules.HEAL, 0, 0, 2), 1e-9);
        assertEquals(6.0, AbilityRules.power(AbilityRules.MAGIC_ARROW, 1, 4, 1), 1e-9);
        assertEquals(2.0, AbilityRules.power(AbilityRules.MAGIC_ARROW, 4, 0, 0), 1e-9);
        assertEquals(3.0, AbilityRules.power(AbilityRules.MAGIC_ARROW, 9, 0, 0), 1e-9);
        assertEquals(Map.of(AbilityRules.MAGIC_ARROW, 16), AbilityRules.foldFireBoltUses(
                Map.of(AbilityRules.FIRE_BOLT, 9, AbilityRules.MAGIC_ARROW, 7)));
        assertEquals(Map.of(AbilityRules.MAGIC_ARROW, 4), AbilityRules.foldFireBoltUses(Map.of(AbilityRules.FIRE_BOLT, 4)));
        assertEquals(Map.of(AbilityRules.HEAL, 1), AbilityRules.foldFireBoltUses(Map.of(AbilityRules.HEAL, 1)));
        assertEquals(List.of(AbilityRules.HEAL, AbilityRules.MAGIC_ARROW), AbilityRules.foldFireBoltList(
                List.of(AbilityRules.HEAL, AbilityRules.FIRE_BOLT, AbilityRules.MAGIC_ARROW)));
        assertEquals(List.of(AbilityRules.MAGIC_ARROW), AbilityRules.foldFireBoltList(List.of(AbilityRules.FIRE_BOLT)));
        assertEquals(Map.of(AbilityRules.MAGIC_ARROW, 80L), AbilityRules.foldFireBoltLastUse(
                Map.of(AbilityRules.FIRE_BOLT, 80L, AbilityRules.MAGIC_ARROW, 20L)));
        assertEquals(AbilityRules.MAGIC_ARROW, AbilityRules.storedWiseAbility(AbilityRules.FIRE_BOLT));
        assertEquals(AbilityRules.HEAL, AbilityRules.storedWiseAbility(AbilityRules.HEAL));
        assertEquals("", AbilityRules.storedWiseAbility(AbilityRules.LIGHT));
        assertEquals("", AbilityRules.storedWiseAbility(AbilityRules.DIAMOND_SKIN));
        assertFalse(AbilityRules.ABILITY_IDS.contains(AbilityRules.FIRE_BOLT));
        assertFalse(AbilityRules.ABILITY_IDS.contains(AbilityRules.LIGHT));
        assertFalse(AbilityRules.ABILITY_IDS.contains(AbilityRules.DIAMOND_SKIN));
        assertEquals(Map.of(AbilityRules.HEAL, 1), AbilityRules.dropAbilityUses(
                Map.of(AbilityRules.HEAL, 1, AbilityRules.DIAMOND_SKIN, 4), AbilityRules.DIAMOND_SKIN));
        assertEquals(List.of(AbilityRules.HEAL), AbilityRules.dropAbilityList(
                List.of(AbilityRules.HEAL, AbilityRules.DIAMOND_SKIN), AbilityRules.DIAMOND_SKIN));
        assertEquals(Map.of(AbilityRules.HEAL, 3L), AbilityRules.dropAbilityLastUse(
                Map.of(AbilityRules.HEAL, 3L, AbilityRules.DIAMOND_SKIN, 9L), AbilityRules.DIAMOND_SKIN));
        assertEquals(Map.of(AbilityRules.HEAL, 1), AbilityRules.dropAbilityUses(
                Map.of(AbilityRules.HEAL, 1, AbilityRules.LIGHT, 4), AbilityRules.LIGHT));
        assertEquals(List.of(AbilityRules.HEAL), AbilityRules.dropAbilityList(
                List.of(AbilityRules.HEAL, AbilityRules.LIGHT), AbilityRules.LIGHT));
        assertEquals(Map.of(AbilityRules.HEAL, 3L), AbilityRules.dropAbilityLastUse(
                Map.of(AbilityRules.HEAL, 3L, AbilityRules.LIGHT, 9L), AbilityRules.LIGHT));
        assertEquals(0.0, AbilityRules.MIN_POWER, 1e-9);
        assertEquals(1.0, AbilityRules.PRACTICE_LEVEL, 1e-9);
    }

    @Test
    void detectOreRangeBonusAndLook() {
        assertEquals(0, AbilityRules.detectOreSkill(0));
        assertEquals(1, AbilityRules.detectOreSkill(0.6));
        assertEquals(0, AbilityRules.detectOreSkill(0.4));
        assertEquals(0, AbilityRules.DETECT_ORE_BASE_RANGE);
        assertEquals(0, AbilityRules.detectOreRange(0, 0));
        assertEquals(1, AbilityRules.detectOreRange(1, 0));
        assertEquals(0, AbilityRules.detectOreRange(1, 1));
        assertEquals(4, AbilityRules.detectOreRange(5, 1));
        assertEquals(0, AbilityRules.detectOreRange(5, 9));
        assertEquals(0, AbilityRules.detectOreRange(9, 9));
        assertEquals(8, AbilityRules.detectOreRange(9, 1));
        assertEquals(0, AbilityRules.detectOreScanRange(0));
        assertEquals(0, AbilityRules.detectOreScanRange(0.4));
        assertEquals(0, AbilityRules.detectOreScanRange(0.6));
        assertEquals(4, AbilityRules.detectOreScanRange(5));
        assertTrue(AbilityRules.withinDetectOreReach(0, 0, 0, 4, 0, 0, 4));
        assertFalse(AbilityRules.withinDetectOreReach(0, 0, 0, 5, 0, 0, 4));
        assertEquals(600, AbilityRules.empowerDurationTicks(0));
        assertEquals(600, AbilityRules.empowerDurationTicks(0.5));
        assertEquals(600, AbilityRules.empowerDurationTicks(1));
        assertEquals(1200, AbilityRules.empowerDurationTicks(2));
        assertEquals(0.0, AbilityRules.empowerCastBonus(0), 1e-9);
        assertEquals(0.0, AbilityRules.empowerCastBonus(-1), 1e-9);
        assertEquals(1.0, AbilityRules.empowerCastBonus(1), 1e-9);
        assertEquals(2.0, AbilityRules.empowerCastBonus(4), 1e-9);
        assertEquals(3.0, AbilityRules.empowerCastBonus(9), 1e-9);
        assertEquals(2400, AbilityRules.batteryDurationTicks(0));
        assertEquals(2400, AbilityRules.batteryDurationTicks(0.5));
        assertEquals(2400, AbilityRules.batteryDurationTicks(1));
        assertEquals(4800, AbilityRules.batteryDurationTicks(2));
        assertEquals(2.0, AbilityRules.batteryRegenMultiplier(0), 1e-9);
        assertEquals(2.0, AbilityRules.batteryRegenMultiplier(1), 1e-9);
        assertEquals(2.0, AbilityRules.batteryRegenMultiplier(-1), 1e-9);
        assertEquals(1.0 + Math.sqrt(2.0), AbilityRules.batteryRegenMultiplier(2), 1e-9);
        assertEquals(3.0, AbilityRules.batteryRegenMultiplier(4), 1e-9);
        assertEquals(1.0 + Math.sqrt(4.5), AbilityRules.batteryRegenMultiplier(4.5), 1e-9);
        assertEquals(4.0, AbilityRules.batteryRegenMultiplier(9), 1e-9);
        assertEquals(0, AbilityRules.detectOreQuartzBonus(0));
        assertEquals(0, AbilityRules.detectOreQuartzBonus(-1));
        assertEquals(1, AbilityRules.detectOreQuartzBonus(1));
        assertEquals(1, AbilityRules.detectOreQuartzBonus(2));
        assertEquals(2, AbilityRules.detectOreQuartzBonus(3));
        assertEquals(2, AbilityRules.detectOreQuartzBonus(4));
        assertEquals(2, AbilityRules.detectOreQuartzBonus(6));
        assertEquals(3, AbilityRules.detectOreQuartzBonus(8));
        assertEquals(3, AbilityRules.detectOreQuartzBonus(9));
        assertEquals(8, AbilityRules.detectOreQuartzBonus(64));
        assertEquals(0, AbilityRules.detectOreQuartzConsumeCount(0));
        assertEquals(1, AbilityRules.detectOreQuartzConsumeCount(1));
        assertEquals(1, AbilityRules.detectOreQuartzConsumeCount(2));
        assertEquals(2, AbilityRules.detectOreQuartzConsumeCount(3));
        assertEquals(8, AbilityRules.detectOreQuartzConsumeCount(64));
        assertEquals(AbilityRules.detectOreQuartzBonus(9), AbilityRules.detectOreQuartzConsumeCount(9));
        assertEquals(0, AbilityRules.detectOreQuartzCap(0));
        assertEquals(0, AbilityRules.detectOreQuartzCap(-3));
        assertEquals(1, AbilityRules.detectOreQuartzCap(1));
        assertEquals(1, AbilityRules.detectOreQuartzCap(3));
        assertEquals(4, AbilityRules.detectOreQuartzCap(16));
        assertEquals(6, AbilityRules.detectOreQuartzCap(36));
        assertEquals(0, AbilityRules.detectOreQuartzBonus(64, 0));
        assertEquals(1, AbilityRules.detectOreQuartzBonus(64, 1));
        assertEquals(3, AbilityRules.detectOreQuartzBonus(64, 15));
        assertEquals(4, AbilityRules.detectOreQuartzBonus(64, 16));
        assertEquals(3, AbilityRules.detectOreQuartzBonus(9, 16));
        assertEquals(6, AbilityRules.detectOreQuartzBonus(64, 36));
        assertEquals(8, AbilityRules.detectOreQuartzBonus(64, 64));
        assertEquals(4, AbilityRules.detectOreQuartzConsumeCount(64, 16));
        assertEquals(0, AbilityRules.detectOreQuartzConsumeCount(64, 0));
        assertEquals(AbilityRules.detectOreQuartzBonus(64, 16), AbilityRules.detectOreQuartzConsumeCount(64, 16));
        assertEquals(4, AbilityRules.detectOreItemBonus(64, 16));
        assertEquals(0, AbilityRules.detectOreItemBonus(0));
        assertEquals(1, AbilityRules.detectOreItemBonus(1));
        assertEquals(1, AbilityRules.detectOreItemBonus(2));
        assertEquals(3, AbilityRules.detectOreItemBonus(9));
        assertEquals(0.0, AbilityRules.lookYaw(0, 1), 1e-4);
        assertEquals(90.0, AbilityRules.lookYaw(-1, 0), 1e-4);
        assertEquals(-90.0, AbilityRules.lookYaw(1, 0), 1e-4);
        assertEquals(180.0, Math.abs(AbilityRules.lookYaw(0, -1)), 1e-4);
        assertEquals(90.0, AbilityRules.lookPitch(0, -1, 0), 1e-4);
        assertEquals(-90.0, AbilityRules.lookPitch(0, 1, 0), 1e-4);
        assertEquals(0.0, AbilityRules.lookPitch(0, 0, 1), 1e-4);
    }

    @Test
    void slowScalesRangeDurationAndAmount() {
        assertEquals(4.0, AbilityRules.slowProjectileRange(0), 1e-9);
        assertEquals(6.0, AbilityRules.slowProjectileRange(1), 1e-9);
        assertEquals(8.0, AbilityRules.slowProjectileRange(2), 1e-9);
        assertEquals(0.0, AbilityRules.slowBlastRadius(0), 1e-9);
        assertEquals(1.0, AbilityRules.slowBlastRadius(1), 1e-9);
        assertEquals(2.0, AbilityRules.slowBlastRadius(2), 1e-9);
        assertEquals(1.0, AbilityRules.slowHealthFactor(20), 1e-9);
        assertEquals(1.0, AbilityRules.slowHealthFactor(100), 1e-9);
        assertEquals(0.5, AbilityRules.slowHealthFactor(200), 1e-9);
        assertEquals(0.25, AbilityRules.slowHealthFactor(400), 1e-9);
        assertEquals(0, AbilityRules.slowDurationTicks(0));
        assertEquals(120, AbilityRules.slowDurationTicks(1));
        assertEquals(240, AbilityRules.slowDurationTicks(2));
        assertEquals(120, AbilityRules.slowDurationTicks(1, 100));
        assertEquals(60, AbilityRules.slowDurationTicks(1, 200));
        assertEquals(30, AbilityRules.slowDurationTicks(1, 400));
        assertEquals(0.20, AbilityRules.slowAmount(0, 20), 1e-9);
        assertEquals(0.25, AbilityRules.slowAmount(1, 20), 1e-9);
        assertEquals(0.25, AbilityRules.slowAmount(1, 100), 1e-9);
        assertEquals(0.125, AbilityRules.slowAmount(1, 200), 1e-9);
        assertEquals(0.0625, AbilityRules.slowAmount(1, 400), 1e-9);
        assertEquals(0.25 * 100.0 / 101.0, AbilityRules.slowAmount(1, 101), 1e-9);
        assertEquals(0.80, AbilityRules.slowAmount(12, 20), 1e-9);
        assertEquals(0.80, AbilityRules.slowAmount(20, 20), 1e-9);
        assertEquals(0.40, AbilityRules.slowAmount(12, 200), 1e-9);
        assertFalse(AbilityRules.slowAffects(true, false, 1.0, 5.0));
        assertFalse(AbilityRules.slowAffects(true, true, 0.0, 0.0));
        assertFalse(AbilityRules.slowAffects(false, true, 2.0, 5.0));
        assertTrue(AbilityRules.slowAffects(false, true, 5.0, 5.0));
        assertTrue(AbilityRules.slowAffects(false, true, 6.0, 5.0));
        assertTrue(AbilityRules.slowAffects(false, false, 1.0, 5.0));
        String slowHelp = AbilityRules.helpFallback(AbilityRules.SLOW);
        assertTrue(slowHelp.contains("ability level × 2 + 4"));
        assertTrue(slowHelp.contains("(ability level) blocks"));
        assertTrue(slowHelp.contains("100 divided by that health"));
        assertTrue(slowHelp.contains("closer to you than the hit"));
    }

    @Test
    void detectOreRanksFamiliesAndClusters() {
        assertEquals("iron", AbilityRules.oreFamily("minecraft:iron_ore"));
        assertEquals("iron", AbilityRules.oreFamily("minecraft:deepslate_iron_ore"));
        assertEquals("gold", AbilityRules.oreFamily("minecraft:nether_gold_ore"));
        assertEquals("quartz", AbilityRules.oreFamily("minecraft:nether_quartz_ore"));
        assertEquals("ancient_debris", AbilityRules.oreFamily("minecraft:ancient_debris"));
        assertEquals(130, AbilityRules.oreValue("minecraft:ancient_debris"));
        assertEquals(110, AbilityRules.oreValue("minecraft:diamond_ore"));
        assertEquals(110, AbilityRules.oreValue("minecraft:deepslate_diamond_ore"));
        assertEquals(90, AbilityRules.oreValue("minecraft:emerald_ore"));
        assertEquals(80, AbilityRules.oreValue("minecraft:gold_ore"));
        assertEquals(80, AbilityRules.oreValue("minecraft:nether_gold_ore"));
        assertEquals(70, AbilityRules.oreValue("minecraft:lapis_ore"));
        assertEquals(60, AbilityRules.oreValue("minecraft:redstone_ore"));
        assertEquals(40, AbilityRules.oreValue("minecraft:iron_ore"));
        assertEquals(30, AbilityRules.oreValue("minecraft:copper_ore"));
        assertEquals(20, AbilityRules.oreValue("minecraft:nether_quartz_ore"));
        assertEquals(10, AbilityRules.oreValue("minecraft:coal_ore"));
        assertEquals(0, AbilityRules.oreValue("minecraft:stone"));
        assertEquals(1, AbilityRules.oreDetectLevel("minecraft:coal_ore"));
        assertEquals(2, AbilityRules.oreDetectLevel("minecraft:nether_quartz_ore"));
        assertEquals(3, AbilityRules.oreDetectLevel("minecraft:copper_ore"));
        assertEquals(4, AbilityRules.oreDetectLevel("minecraft:iron_ore"));
        assertEquals(4, AbilityRules.oreDetectLevel("minecraft:deepslate_iron_ore"));
        assertEquals(6, AbilityRules.oreDetectLevel("minecraft:redstone_ore"));
        assertEquals(7, AbilityRules.oreDetectLevel("minecraft:lapis_ore"));
        assertEquals(8, AbilityRules.oreDetectLevel("minecraft:gold_ore"));
        assertEquals(9, AbilityRules.oreDetectLevel("minecraft:emerald_ore"));
        assertEquals(11, AbilityRules.oreDetectLevel("minecraft:diamond_ore"));
        assertEquals(13, AbilityRules.oreDetectLevel("minecraft:ancient_debris"));
        assertEquals(0, AbilityRules.oreDetectLevel("minecraft:stone"));
        assertTrue(AbilityRules.isDetectableOre("minecraft:diamond_ore"));
        assertFalse(AbilityRules.isDetectableOre("minecraft:stone"));
        assertFalse(AbilityRules.canDetectOre("minecraft:coal_ore", 0));
        assertTrue(AbilityRules.canDetectOre("minecraft:coal_ore", 1));
        assertTrue(AbilityRules.canDetectOre("minecraft:iron_ore", 4));
        assertFalse(AbilityRules.canDetectOre("minecraft:redstone_ore", 5.4));
        assertTrue(AbilityRules.canDetectOre("minecraft:redstone_ore", 5.6));
        assertFalse(AbilityRules.canDetectOre("minecraft:diamond_ore", 10.4));
        assertTrue(AbilityRules.canDetectOre("minecraft:diamond_ore", 10.6));
        assertFalse(AbilityRules.canDetectOre("minecraft:ancient_debris", 12.4));
        assertTrue(AbilityRules.canDetectOre("minecraft:ancient_debris", 12.6));
        assertEquals("ancient debris", AbilityRules.oreFamilyLabel("ancient_debris"));
        assertEquals("lapis lazuli", AbilityRules.oreFamilyLabel("lapis"));

        AbilityRules.OreDeposit diamond = new AbilityRules.OreDeposit("diamond", 90, 1, 8, 0, 0, 64);
        AbilityRules.OreDeposit hugeCoal = new AbilityRules.OreDeposit("coal", 10, 999, 1, 0, 0, 1);
        assertTrue(diamond.score() > hugeCoal.score());
        assertEquals(diamond, AbilityRules.bestDeposit(List.of(hugeCoal, diamond)));

        List<AbilityRules.OreSample> mixed = List.of(
                new AbilityRules.OreSample("minecraft:iron_ore", 1, 0, 0),
                new AbilityRules.OreSample("minecraft:deepslate_iron_ore", 2, 0, 0),
                new AbilityRules.OreSample("minecraft:coal_ore", 0, 3, 0),
                new AbilityRules.OreSample("minecraft:diamond_ore", 10, 0, 0));
        AbilityRules.OreDeposit best = AbilityRules.bestDeposit(AbilityRules.clusterDeposits(mixed, 0, 0, 0));
        assertEquals("diamond", best.family());
        assertEquals(1, best.size());
        assertEquals(10, best.lookX());
        List<AbilityRules.OreSample> skilled = mixed.stream()
                .filter(sample -> AbilityRules.canDetectOre(sample.blockId(), 4))
                .toList();
        AbilityRules.OreDeposit skilledBest =
                AbilityRules.bestDeposit(AbilityRules.clusterDeposits(skilled, 0, 0, 0));
        assertEquals("iron", skilledBest.family());
        assertEquals(2, skilledBest.size());

        List<AbilityRules.OreSample> vein = List.of(
                new AbilityRules.OreSample("minecraft:iron_ore", 4, 0, 0),
                new AbilityRules.OreSample("minecraft:iron_ore", 5, 0, 0),
                new AbilityRules.OreSample("minecraft:iron_ore", 6, 0, 0));
        AbilityRules.OreDeposit iron = AbilityRules.bestDeposit(AbilityRules.clusterDeposits(vein, 0, 0, 0));
        assertEquals("iron", iron.family());
        assertEquals(3, iron.size());
        assertEquals(4, iron.lookX());

        List<AbilityRules.OreSample> split = List.of(
                new AbilityRules.OreSample("minecraft:gold_ore", 2, 0, 0),
                new AbilityRules.OreSample("minecraft:gold_ore", 8, 0, 0));
        List<AbilityRules.OreDeposit> golds = AbilityRules.clusterDeposits(split, 0, 0, 0);
        assertEquals(2, golds.size());
        AbilityRules.OreDeposit nearer = AbilityRules.bestDeposit(golds);
        assertEquals(2, nearer.lookX());
        assertTrue(AbilityRules.inDetectOreLevelBand(2, 0));
        assertTrue(AbilityRules.inDetectOreLevelBand(-2, 0));
        assertFalse(AbilityRules.inDetectOreLevelBand(3, 0));
        assertEquals(2, AbilityRules.DETECT_ORE_LEVEL_BAND);
        List<AbilityRules.OreSample> coalAtFeet = List.of(
                new AbilityRules.OreSample("minecraft:coal_ore", 2, 0, 0),
                new AbilityRules.OreSample("minecraft:diamond_ore", 1, 6, 0));
        AbilityRules.OreDeposit atLevel = AbilityRules.bestDepositAtPlayerLevel(coalAtFeet, 0, 0, 0);
        assertEquals("coal", atLevel.family());
        assertEquals(0, atLevel.lookY());
        List<AbilityRules.OreSample> diamondInBand = List.of(
                new AbilityRules.OreSample("minecraft:coal_ore", 4, 0, 0),
                new AbilityRules.OreSample("minecraft:diamond_ore", 3, 2, 0));
        assertEquals("diamond", AbilityRules.bestDepositAtPlayerLevel(diamondInBand, 0, 0, 0).family());
        List<AbilityRules.OreSample> onlyAbove = List.of(
                new AbilityRules.OreSample("minecraft:diamond_ore", 1, 6, 0));
        AbilityRules.OreDeposit above = AbilityRules.bestDepositAtPlayerLevel(onlyAbove, 0, 0, 0);
        assertEquals("diamond", above.family());
        assertEquals(6, above.lookY());
        List<AbilityRules.OreSample> veinAndCeiling = List.of(
                new AbilityRules.OreSample("minecraft:iron_ore", 1, 0, 0),
                new AbilityRules.OreSample("minecraft:iron_ore", 1, 1, 0),
                new AbilityRules.OreSample("minecraft:iron_ore", 1, 2, 0),
                new AbilityRules.OreSample("minecraft:diamond_ore", 1, 5, 0));
        AbilityRules.OreDeposit ironLevel = AbilityRules.bestDepositAtPlayerLevel(veinAndCeiling, 0, 0, 0);
        assertEquals("iron", ironLevel.family());
        assertEquals(3, ironLevel.size());
        List<AbilityRules.OreSample> shifted = List.of(
                new AbilityRules.OreSample("minecraft:coal_ore", 0, 64, 0),
                new AbilityRules.OreSample("minecraft:diamond_ore", 0, 70, 0));
        assertEquals("coal", AbilityRules.bestDepositAtPlayerLevel(shifted, 0, 64, 0).family());
        assertEquals(8, AbilityRules.depositDistanceBlocks(new AbilityRules.OreDeposit("diamond", 90, 1, 8, 0, 0, 64)));
        assertEquals(0, AbilityRules.depositDistanceBlocks(null));
        assertEquals(
                "The compass pulls toward iron (roughly 4 blocks away).",
                AbilityRules.detectOreFoundFallback("iron", 4));
    }

    @Test
    void senseEvilRangeAndMessages() {
        assertEquals(0.0, AbilityRules.senseEvilRange(0), 1e-9);
        assertEquals(250.0, AbilityRules.senseEvilRange(1), 1e-9);
        assertEquals(500.0, AbilityRules.senseEvilRange(2), 1e-9);
        assertEquals(600.0, AbilityRules.senseEvilRange(2.4), 1e-9);
        assertTrue(AbilityRules.senseEvilShowsDistance(250, 1));
        assertTrue(AbilityRules.senseEvilShowsDistance(0, 1));
        assertFalse(AbilityRules.senseEvilShowsDistance(251, 1));
        assertTrue(AbilityRules.senseEvilShowsDistance(500, 2));
        assertFalse(AbilityRules.senseEvilShowsDistance(501, 2));
        assertEquals(120, AbilityRules.roughBlocks(119.6));
        assertEquals(0, AbilityRules.roughBlocks(-3));
        assertEquals(
                "You sense an ominous presence ahead...", AbilityRules.senseEvilFoundFallback());
        assertEquals(
                "You sense an ominous presence ahead... (roughly 120 blocks away)",
                AbilityRules.senseEvilFoundNearFallback(120));
        assertTrue(AbilityRules.senseEvilNoneFallback().contains("do not sense"));
        assertTrue(AbilityRules.senseEvilNoneFallback().contains("More exploring"));
        assertEquals(
                "This area is safe from great evil appearing...", AbilityRules.senseEvilAreaSafeFallback());
        assertEquals(
                "This area could have great evil appear...", AbilityRules.senseEvilAreaRiskFallback());
        assertEquals(
                "This area has been cleared for the alliance!", AbilityRules.senseEvilClearedFallback());
        double[] xs = {10, 0, 100};
        double[] ys = {0, 0, 0};
        double[] zs = {0, 8, 0};
        assertEquals(1, AbilityRules.nearestPointIndex(0, 0, 0, xs, ys, zs));
        assertEquals(0, AbilityRules.nearestPointIndex(9, 0, 0, xs, ys, zs));
        assertEquals(-1, AbilityRules.nearestPointIndex(0, 0, 0, new double[0], new double[0], new double[0]));
    }

    @Test
    void remainingCooldownAndLabel() {
        assertEquals(0, AbilityRules.remainingCooldownTicks(100, -1, 2400));
        assertEquals(0, AbilityRules.remainingCooldownTicks(2500, 0, 2400));
        assertEquals(400, AbilityRules.remainingCooldownTicks(2000, 0, 2400));
        assertEquals("1 second", AbilityRules.cooldownLabel(1));
        assertEquals("1 second", AbilityRules.cooldownLabel(20));
        assertEquals("20 seconds", AbilityRules.cooldownLabel(400));
    }
}
