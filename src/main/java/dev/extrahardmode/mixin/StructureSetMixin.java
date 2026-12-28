package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.VillageSpawn;
import dev.extrahardmode.world.StructureGenContext;
import dev.extrahardmode.world.WorldGate;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A village does not start within the configured distance of world spawn. */
@Mixin(StructureSet.class)
abstract class StructureSetMixin {
    @Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
    private static void tougher$blockVillageNearSpawn(
            Holder<Structure> structure,
            ChunkGenerator generator,
            HolderGetter.Provider registries,
            RandomState randomState,
            StructureTemplateManager templates,
            long seed,
            ChunkPos chunkPos,
            LevelHeightAccessor heightAccessor,
            ResourceKey<Level> dimension,
            Climate.Sampler sampler,
            CallbackInfoReturnable<StructureStart> callback) {
        if (structure == null || dimension == null) {
            return;
        }
        ServerLevel level = StructureGenContext.level();
        if (level == null || !dimension.equals(level.dimension()) || !WorldGate.isActive(level)) {
            return;
        }
        if (VillageSpawn.isVillage(structure) && VillageSpawn.blocks(level, chunkPos)) {
            callback.setReturnValue(null);
        }
    }
}
