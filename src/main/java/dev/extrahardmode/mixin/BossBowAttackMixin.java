package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.BossAttackTempo;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An engaged biome boss nocks the next arrow after half the usual wait. */
@Mixin(RangedBowAttackGoal.class)
public abstract class BossBowAttackMixin {
    @Shadow
    private Monster mob;

    @Shadow
    private int attackTime;

    @Unique
    private int tougher$seenAttackWait = Integer.MIN_VALUE;

    @Inject(method = "tick", at = @At("RETURN"))
    private void tougher$halveFreshBowWait(CallbackInfo ci) {
        int current = this.attackTime;
        this.attackTime = BossAttackTempo.afterTick(this.mob, this.tougher$seenAttackWait, current);
        this.tougher$seenAttackWait = this.attackTime;
    }
}
