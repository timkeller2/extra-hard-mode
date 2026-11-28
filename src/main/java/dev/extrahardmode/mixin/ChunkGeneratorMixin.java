package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.VillageSpawn;
import dev.extrahardmode.world.WorldGate;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A village does not start within the configured distance of world spawn. */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
    private void tougher$blockVillageNearSpawn(
            StructureSet.StructureSelectionEntry entry,
            StructureManager manager,
            RegistryAccess registryAccess,
            RandomState randomState,
            StructureTemplateManager templateManager,
            long seed,
            ChunkAccess chunk,
            ChunkPos chunkPos,
            ResourceKey<Level> dimension,
            Climate.Sampler sampler,
            CallbackInfoReturnable<Boolean> callback) {
        if (entry == null || manager == null) {
            return;
        }
        ServerLevel level = serverLevel(((StructureManagerAccess) manager).tougher$level());
        if (level == null || !WorldGate.isActive(level)) {
            return;
        }
        if (VillageSpawn.isVillage(entry.structure()) && VillageSpawn.blocks(level, chunkPos)) {
            callback.setReturnValue(false);
        }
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
