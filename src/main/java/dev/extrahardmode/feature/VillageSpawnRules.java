package dev.extrahardmode.feature;

/**
 * Villages do not start within this horizontal distance of world spawn.
 * Minecraft-free so JUnit can cover the circle.
 */
public final class VillageSpawnRules {
    /** Blocks from world spawn. 0 turns the limit off. */
    public static final int DEFAULT_CLEARANCE = 1000;

    public static final String CONFIG_COMMENT =
            "Horizontal blocks from world spawn where a village does not start. The chunk center is measured. 1000 is the default. 0 turns this off.";

    private VillageSpawnRules() {}

    public static boolean enabled(int clearance) {
        return clearance > 0;
    }

    /**
     * True when the chunk's center block is within {@code clearance} of spawn, ignoring height.
     * The edge counts. A clearance of 0 or less never matches.
     */
    public static boolean withinClearance(int spawnX, int spawnZ, int chunkX, int chunkZ, int clearance) {
        if (!enabled(clearance)) {
            return false;
        }
        long dx = (long) chunkX * 16L + 8L - spawnX;
        long dz = (long) chunkZ * 16L + 8L - spawnZ;
        long reach = clearance;
        return dx * dx + dz * dz <= reach * reach;
    }
}
