package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.UnsafeBeds;
import dev.extrahardmode.world.WorldGate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A bed click in the Nether or the End does not sleep, explode, or remove the bed. */
@Mixin(AbstractBedBlock.class)
public abstract class UnsafeBedMixin {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void tougher$ignoreNetherAndEndSleep(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hit,
            CallbackInfoReturnable<InteractionResult> cir) {
        if (!(level instanceof ServerLevel server) || !WorldGate.isActive(server)) {
            return;
        }
        if (!UnsafeBeds.refusesSleep(level)) {
            return;
        }
        cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
    }
}
