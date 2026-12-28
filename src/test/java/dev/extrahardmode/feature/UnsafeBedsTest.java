package dev.extrahardmode.feature;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UnsafeBedsTest {
    @Test
    void netherAndEndRefuseSleep() {
        assertTrue(UnsafeBeds.refusesSleep("minecraft:the_nether"));
        assertTrue(UnsafeBeds.refusesSleep("minecraft:the_end"));
        assertFalse(UnsafeBeds.refusesSleep("minecraft:overworld"));
        assertFalse(UnsafeBeds.refusesSleep((String) null));
        assertFalse(UnsafeBeds.refusesSleep(""));
    }
}
