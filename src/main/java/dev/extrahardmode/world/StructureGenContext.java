package dev.extrahardmode.world;

import dev.extrahardmode.mixin.StructureManagerAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.StructureManager;

/**
 * The structure manager for the chunk currently being generated on this thread.
 * Kept outside the mixin package so chunk generation can call it.
 */
public final class StructureGenContext {
    private static final ThreadLocal<StructureManager> MANAGER = new ThreadLocal<>();

    private StructureGenContext() {}

    public static void set(StructureManager manager) {
        MANAGER.set(manager);
    }

    public static void clear() {
        MANAGER.remove();
    }

    public static ServerLevel level() {
        StructureManager manager = MANAGER.get();
        if (manager == null) {
            return null;
        }
        return serverLevel(((StructureManagerAccess) manager).tougher$level());
    }

    private static ServerLevel serverLevel(LevelAccessor world) {
        if (world instanceof ServerLevel server) {
            return server;
        }
        if (world instanceof WorldGenRegion region) {
            return region.getLevel();
        }
        return null;
    }
}
