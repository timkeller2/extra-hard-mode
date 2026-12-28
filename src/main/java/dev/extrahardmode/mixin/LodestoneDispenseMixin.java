package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.LodestoneChunks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DispenserBlock.class)
public abstract class LodestoneDispenseMixin {
    /** Try lodestone fuel before the block is dropped in front of the dispenser. */
    @Inject(method = "getDispenseMethods", at = @At("RETURN"), cancellable = true)
    private void ehm$lodestoneFuel(
            ServerLevel level, ItemStack stack, CallbackInfoReturnable<List<DispenseBehavior>> cir) {
        if (!stack.is(Items.REDSTONE_BLOCK)) {
            return;
        }
        List<DispenseBehavior> methods = new ArrayList<>();
        methods.add(LodestoneChunks.FUEL_DISPENSE);
        List<DispenseBehavior> original = cir.getReturnValue();
        if (original != null) {
            methods.addAll(original);
        }
        cir.setReturnValue(List.copyOf(methods));
    }
}
