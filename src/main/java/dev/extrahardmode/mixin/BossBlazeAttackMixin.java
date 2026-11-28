package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.BossAttackTempo;
import net.minecraft.world.entity.monster.Blaze;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An engaged blaze boss halves a freshly assigned fireball or melee wait. */
@Mixin(targets = "net.minecraft.world.entity.monster.Blaze$BlazeAttackGoal")
public abstract class BossBlazeAttackMixin {
    @Shadow
    private Blaze blaze;

    @Shadow
    private int attackTime;

    @Unique
    private int tougher$seenAttackWait = Integer.MIN_VALUE;

    @Inject(method = "tick", at = @At("RETURN"))
    private void tougher$halveFreshBlazeWait(CallbackInfo ci) {
        int current = this.attackTime;
        this.attackTime = BossAttackTempo.afterTick(this.blaze, this.tougher$seenAttackWait, current);
        this.tougher$seenAttackWait = this.attackTime;
    }
}
