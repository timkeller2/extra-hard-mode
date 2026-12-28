package dev.extrahardmode.feature;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A bed click in the Nether or the End does not sleep, explode, or remove the bed. */
public final class UnsafeBeds {
    private UnsafeBeds() {}

    public static boolean refusesSleep(Level level) {
        if (level == null) {
            return false;
        }
        ResourceKey<Level> dimension = level.dimension();
        return dimension != null && refusesSleep(dimension.identifier().toString());
    }

    /** {@code minecraft:the_nether} and {@code minecraft:the_end}. */
    public static boolean refusesSleep(String dimensionId) {
        return "minecraft:the_nether".equals(dimensionId) || "minecraft:the_end".equals(dimensionId);
    }
}
