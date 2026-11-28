package dev.extrahardmode.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VillageSpawnRulesTest {
    @Test
    void defaultClearanceIsOneThousandAndZeroIsOff() {
        assertEquals(1000, VillageSpawnRules.DEFAULT_CLEARANCE);
        assertTrue(VillageSpawnRules.enabled(1000));
        assertFalse(VillageSpawnRules.enabled(0));
        assertFalse(VillageSpawnRules.enabled(-1));
        assertFalse(VillageSpawnRules.withinClearance(0, 0, 0, 0, 0));
        assertFalse(VillageSpawnRules.withinClearance(0, 0, 0, 0, -5));
    }

    @Test
    void chunkCenterOnTheCircleIsInside() {
        assertTrue(VillageSpawnRules.withinClearance(0, 8, 62, 0, 1000));
        assertFalse(VillageSpawnRules.withinClearance(0, 8, 63, 0, 1000));
        assertTrue(VillageSpawnRules.withinClearance(0, 8, 0, 0, 1000));
        assertTrue(VillageSpawnRules.withinClearance(0, 0, 0, 49, 800));
        assertFalse(VillageSpawnRules.withinClearance(0, 0, 0, 50, 800));
    }
}
