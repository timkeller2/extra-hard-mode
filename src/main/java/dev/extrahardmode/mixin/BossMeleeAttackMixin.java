package dev.extrahardmode.mixin;

import dev.extrahardmode.feature.BossAttackTempo;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An engaged biome boss waits half as long after a melee swing. */
@Mixin(MeleeAttackGoal.class)
public abstract class BossMeleeAttackMixin {
    @Shadow
    protected PathfinderMob mob;

    @Shadow
    private int ticksUntilNextAttack;

    @Unique
    private int tougher$seenAttackWait = Integer.MIN_VALUE;

    @Inject(method = "tick", at = @At("RETURN"))
    private void tougher$halveFreshMeleeWait(CallbackInfo ci) {
        int current = this.ticksUntilNextAttack;
        this.ticksUntilNextAttack = BossAttackTempo.afterTick(this.mob, this.tougher$seenAttackWait, current);
        this.tougher$seenAttackWait = this.ticksUntilNextAttack;
    }
}
