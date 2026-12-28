package dev.extrahardmode.mixin;

import dev.extrahardmode.world.StructureGenContext;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A village does not start within the configured distance of world spawn.
 *
 * <p>{@code StructureSet.tryGenerateStructure} no longer receives the {@link StructureManager}.
 * Generation still runs on this thread, so the manager is published for that call only.
 */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
    @Inject(method = "createStructuresForSets", at = @At("HEAD"))
    private void tougher$rememberStructureManager(
            List<Holder<StructureSet>> sets,
            HolderGetter.Provider registries,
            ChunkGeneratorStructureState state,
            StructureManager manager,
            ChunkAccess chunk,
            StructureTemplateManager templates,
            ResourceKey<Level> dimension,
            CallbackInfoReturnable<ChunkAccess> callback) {
        StructureGenContext.set(manager);
    }

    @Inject(method = "createStructuresForSets", at = @At("RETURN"))
    private void tougher$forgetStructureManager(
            List<Holder<StructureSet>> sets,
            HolderGetter.Provider registries,
            ChunkGeneratorStructureState state,
            StructureManager manager,
            ChunkAccess chunk,
            StructureTemplateManager templates,
            ResourceKey<Level> dimension,
            CallbackInfoReturnable<ChunkAccess> callback) {
        StructureGenContext.clear();
    }
}
