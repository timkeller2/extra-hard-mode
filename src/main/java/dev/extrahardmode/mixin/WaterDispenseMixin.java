package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.Water;
import dev.extrahardmode.world.WorldGate;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.material.Fluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DispenserBlock.class)
public abstract class WaterDispenseMixin {
    @Inject(method = "getDispenseMethods", at = @At("RETURN"), cancellable = true)
    private void ehm$wrapWaterBucket(
            ServerLevel level, ItemStack stack, CallbackInfoReturnable<List<DispenseBehavior>> cir) {
        if (!WorldGate.isModuleActive(level, Water.ID)) {
            return;
        }
        Fluid fluid = Water.fluidOfBucket(stack.getItem());
        if (fluid == null || !Water.restricts(level, fluid)) {
            return;
        }
        List<DispenseBehavior> original = cir.getReturnValue();
        if (original == null || original.isEmpty()) {
            return;
        }
        List<DispenseBehavior> wrapped = new ArrayList<>(original.size());
        for (DispenseBehavior behavior : original) {
            wrapped.add(new MarkAfterEmpty(behavior, fluid));
        }
        cir.setReturnValue(List.copyOf(wrapped));
    }

    /**
     * After a bucket empties, mark a source this world does not allow. A dropped bucket is not a placement.
     */
    private static final class MarkAfterEmpty implements DispenseBehavior {
        private final DispenseBehavior inner;
        private final Fluid fluid;

        private MarkAfterEmpty(DispenseBehavior inner, Fluid fluid) {
            this.inner = inner;
            this.fluid = fluid;
        }

        @Override
        public DispenseResult execute(BlockSource source, ItemStack item) {
            DispenseResult result = inner.execute(source, item);
            if (inner instanceof DropItemDispenseBehavior || !(result instanceof DispenseResult.Success success)) {
                return result;
            }
            ItemStack remaining = success.remaining();
            if (!remaining.isEmpty() && !remaining.is(Items.BUCKET)) {
                return result;
            }
            ServerLevel world = source.level();
            Direction facing = source.state().getValue(DispenserBlock.FACING);
            BlockPos target = source.pos().relative(facing);
            if (!Water.allowsContainedSource(world, target, fluid)) {
                Water.mark(world, target);
            }
            return result;
        }

        @Override
        public com.mojang.serialization.MapCodec<? extends DispenseBehavior> codec() {
            throw new UnsupportedOperationException("Tougher water dispense wrapper is not serialized");
        }
    }
}
