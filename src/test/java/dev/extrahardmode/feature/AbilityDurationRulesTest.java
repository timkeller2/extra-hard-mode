package dev.extrahardmode.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AbilityDurationRulesTest {
    @Test
    void warnOnlyInLastFifteenSecondsWithoutAutoContinue() {
        assertEquals(300, AbilityDurationRules.WARN_TICKS);
        assertFalse(AbilityDurationRules.warn(301, false));
        assertTrue(AbilityDurationRules.warn(300, false));
        assertTrue(AbilityDurationRules.warn(1, false));
        assertFalse(AbilityDurationRules.warn(0, false));
        assertFalse(AbilityDurationRules.warn(1, true));
        assertFalse(AbilityDurationRules.warn(300, true));
    }

    @Test
    void alphaFadesOnlyWhenWarning() {
        assertEquals(1.0F, AbilityDurationRules.alpha(400, false), 1e-6);
        assertEquals(1.0F, AbilityDurationRules.alpha(10, true), 1e-6);
        assertEquals(1.0F, AbilityDurationRules.alpha(300, false), 1e-6);
        assertTrue(AbilityDurationRules.alpha(1, false) < 0.3F);
        float mid = AbilityDurationRules.alpha(150, false);
        assertTrue(mid > 0.25F && mid < 1.0F);
    }

    @Test
    void blinksWhenWarning() {
        assertTrue(AbilityDurationRules.visible(400, false, 0L));
        assertTrue(AbilityDurationRules.visible(10, true, 7L));
        assertTrue(AbilityDurationRules.visible(20, false, 0L));
        assertFalse(AbilityDurationRules.visible(20, false, 4L));
        assertFalse(AbilityDurationRules.visible(0, false, 0L));
    }

    @Test
    void argbKeepsRgbAndAppliesAlpha() {
        assertEquals(0xFF00FF00, AbilityDurationRules.argb(0x00FF00, 1.0F));
        assertEquals(0x4000FF00, AbilityDurationRules.argb(0x00FF00, 0.25F));
    }

    @Test
    void durationHudSitsBottomLeftWithIconWidthBars() {
        assertEquals(16, AbilityDurationRules.ICON_SIZE);
        assertEquals(16, AbilityDurationRules.BAR_WIDTH);
        assertEquals(8, AbilityDurationRules.originX());
        assertEquals(240 - 8 - AbilityDurationRules.columnHeight(), AbilityDurationRules.originY(240));
        assertEquals(8, AbilityDurationRules.iconX(8, 0));
        assertEquals(28, AbilityDurationRules.iconX(8, 1));
        assertEquals(16 + 1, AbilityDurationRules.barY(0));
        assertEquals(14, AbilityDurationRules.innerBarWidth());
        assertEquals(14, AbilityDurationRules.filledWidth(100, 100));
        assertEquals(7, AbilityDurationRules.filledWidth(50, 100));
        assertEquals(1, AbilityDurationRules.filledWidth(1, 100));
        assertEquals(0, AbilityDurationRules.filledWidth(0, 100));
    }

    @Test
    void durationIconShowsTheCurrentEffect() {
        assertEquals("+3", AbilityDurationRules.effectLabel(AbilityRules.EMPOWER, 9));
        assertEquals("+2", AbilityDurationRules.effectLabel(AbilityRules.EMPOWER, 4));
        assertEquals("+3", AbilityDurationRules.effectLabel(AbilityRules.EMPOWER, 8));
        assertEquals("+1", AbilityDurationRules.effectLabel(AbilityRules.EMPOWER, 2));
        assertEquals("", AbilityDurationRules.effectLabel(AbilityRules.EMPOWER, 0));

        assertEquals("+3", AbilityDurationRules.effectLabel(AbilityRules.IRON_HEART, 3));
        assertEquals("+3", AbilityDurationRules.effectLabel(AbilityRules.IRON_HEART, 3.4));
        assertEquals("+4", AbilityDurationRules.effectLabel(AbilityRules.IRON_HEART, 3.5));
        assertEquals("", AbilityDurationRules.effectLabel(AbilityRules.IRON_HEART, 0.4));

        assertEquals("7", AbilityDurationRules.effectLabel(AbilityRules.LAPIS_SHIELD, 7));
        assertEquals("7", AbilityDurationRules.effectLabel(AbilityRules.LAPIS_SHIELD, 7.4));
        assertEquals("3", AbilityDurationRules.effectLabel(AbilityRules.LAPIS_SHIELD, 2.5));
        assertEquals("", AbilityDurationRules.effectLabel(AbilityRules.LAPIS_SHIELD, 0));

        assertEquals("x4", AbilityDurationRules.effectLabel(AbilityRules.BATTERY, 9));
        assertEquals("x3", AbilityDurationRules.effectLabel(AbilityRules.BATTERY, 4));
        assertEquals("x2", AbilityDurationRules.effectLabel(AbilityRules.BATTERY, 1));
        assertEquals("x2", AbilityDurationRules.effectLabel(AbilityRules.BATTERY, 2));
        assertEquals("x3", AbilityDurationRules.effectLabel(AbilityRules.BATTERY, 3));

        assertEquals("70%", AbilityDurationRules.effectLabel(AbilityRules.FLIGHT, AbilityRules.flightSpeed(10)));
        assertEquals("35%", AbilityDurationRules.effectLabel(AbilityRules.FLIGHT, AbilityRules.flightSpeed(5)));
        assertEquals("7%", AbilityDurationRules.effectLabel(AbilityRules.FLIGHT, AbilityRules.flightSpeed(1)));
        assertEquals("70%", AbilityDurationRules.effectLabel(AbilityRules.FLIGHT, AbilityRules.flightSpeed(20)));
        assertEquals("", AbilityDurationRules.effectLabel(AbilityRules.FLIGHT, 0));

        assertEquals("+9", AbilityDurationRules.effectLabel(AbilityRules.MASTER_BUILDER, 9));
        assertEquals("+3", AbilityDurationRules.effectLabel(AbilityRules.MASTER_BUILDER, 3.2));

        assertEquals("8", AbilityDurationRules.effectLabel(AbilityRules.SENSE_EVIL, 1));
        assertEquals("72", AbilityDurationRules.effectLabel(AbilityRules.SENSE_EVIL, 9));

        assertEquals("", AbilityDurationRules.effectLabel(AbilityRules.POWER_MINE, 9));
        assertEquals("", AbilityDurationRules.effectLabel(null, 9));
        assertEquals("", AbilityDurationRules.effectLabel(AbilityRules.EMPOWER, Double.NaN));
    }
}
