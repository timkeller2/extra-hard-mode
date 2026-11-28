package dev.extrahardmode.feature;

import dev.extrahardmode.config.ConfigManager;
import dev.extrahardmode.world.WorldGate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.LevelData;

/** Stops a village structure from starting near world spawn. */
public final class VillageSpawn {
    private VillageSpawn() {}

    public static boolean isVillage(Holder<Structure> holder) {
        if (holder == null) {
            return false;
        }
        if (holder.is(StructureTags.VILLAGE)) {
            return true;
        }
        return holder.unwrapKey()
                .map(key -> key.identifier().getPath().startsWith("village_"))
                .orElse(false);
    }

    public static boolean blocks(ServerLevel level, ChunkPos chunk) {
        if (level == null || chunk == null || !WorldGate.isActive(level)) {
            return false;
        }
        int clearance = ConfigManager.world(level).villageSpawnClearance();
        if (!VillageSpawnRules.enabled(clearance)) {
            return false;
        }
        LevelData.RespawnData respawn = level.getServer().getRespawnData();
        if (respawn == null || !respawn.dimension().equals(level.dimension())) {
            return false;
        }
        BlockPos spawn = respawn.pos();
        return VillageSpawnRules.withinClearance(spawn.getX(), spawn.getZ(), chunk.x(), chunk.z(), clearance);
    }
}
