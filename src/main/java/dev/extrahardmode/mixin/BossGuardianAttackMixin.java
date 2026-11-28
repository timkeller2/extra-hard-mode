package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.BossAttackTempo;
import net.minecraft.world.entity.monster.Guardian;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An engaged guardian boss charges its beam about twice as fast. */
@Mixin(targets = "net.minecraft.world.entity.monster.Guardian$GuardianAttackGoal")
public abstract class BossGuardianAttackMixin {
    @Shadow
    private Guardian guardian;

    @Shadow
    private int attackTime;

    @Inject(method = "tick", at = @At("RETURN"))
    private void tougher$chargeBeamFaster(CallbackInfo ci) {
        if (!BossAttackTempo.applies(this.guardian)) {
            return;
        }
        this.attackTime = BossAttackTempo.guardianCharge(this.attackTime);
    }
}
