package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.BossAttackTempo;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An engaged biome boss starts its next ranged shot after half the usual wait. */
@Mixin(RangedAttackGoal.class)
public abstract class BossRangedAttackMixin {
    @Shadow
    private Mob mob;

    @Shadow
    private int attackTime;

    @Unique
    private int tougher$seenAttackWait = Integer.MIN_VALUE;

    @Inject(method = "tick", at = @At("RETURN"))
    private void tougher$halveFreshRangedWait(CallbackInfo ci) {
        int current = this.attackTime;
        this.attackTime = BossAttackTempo.afterTick(this.mob, this.tougher$seenAttackWait, current);
        this.tougher$seenAttackWait = this.attackTime;
    }
}
