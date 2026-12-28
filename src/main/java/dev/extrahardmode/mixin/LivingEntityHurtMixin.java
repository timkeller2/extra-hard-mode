package dev.extrahardmode.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import dev.extrahardmode.feature.Inhabitants;
import dev.extrahardmode.feature.ManaAbilities;
import dev.extrahardmode.feature.Players;
import dev.extrahardmode.feature.ResidentDefense;
import dev.extrahardmode.world.WorldGate;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityHurtMixin {
    @Shadow
    public int damageCooldownTime;

    @Shadow
    protected float lastHurt;

    @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float tougher$scaleEnvironmentalDamage(float amount, ServerLevel level, DamageSource source) {
        if (!WorldGate.isModuleActive(level, Players.ID)) {
            return amount;
        }
        if (!((Object) this instanceof ServerPlayer player)) {
            return amount;
        }
        return Players.scaleIncomingDamage(player, source, amount);
    }

    /**
     * Amethyst Shield reduces the hit after a held shield, and before freeze, helmet, armor, and health.
     *
     * <p>The held-shield subtraction is stored only when {@code applyItemBlocking} returns a value.
     * A normal hit never executes that store. The freeze tag test is the next instruction that always runs.
     * It is the second {@code DamageSource.is} in this method. The first is fire immunity, before the shield.
     */
    @Inject(
            method = "hurtServer",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z",
                            ordinal = 1))
    private void tougher$lapisShield(
            ServerLevel level,
            DamageSource source,
            float amount,
            CallbackInfoReturnable<Boolean> callback,
            @Local(ordinal = 0) LocalFloatRef damage) {
        if (this.damageCooldownTime > 10
                && damage.get() <= this.lastHurt
                && (source == null || !source.is(DamageTypeTags.BYPASSES_COOLDOWN))) {
            return;
        }
        damage.set(ManaAbilities.absorbLapisShield((LivingEntity) (Object) this, level, source, damage.get()));
    }

    @Inject(method = "hurtServer", at = @At("HEAD"))
    private void tougher$rememberResidentHealth(
            ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof Villager villager && Inhabitants.isInhabitant(villager)) {
            ResidentDefense.noteHit(
                    villager, source.getEntity() instanceof LivingEntity attacker ? attacker : null);
        }
    }

    /**
     * {@code applyItemBlocking} returns the damage the shield soaked, or empty when it did not block.
     * Tougher keeps a configured share of that amount.
     */
    @Inject(method = "applyItemBlocking", at = @At("RETURN"), cancellable = true)
    private void tougher$partialShieldAbsorb(
            ServerLevel level, DamageSource source, float amount, CallbackInfoReturnable<Optional<Float>> cir) {
        Optional<Float> blocked = cir.getReturnValue();
        if (blocked == null || blocked.isEmpty() || blocked.get() <= 0.0F) {
            return;
        }
        LivingEntity entity = (LivingEntity) (Object) this;
        cir.setReturnValue(Optional.of(Players.scaleBlockedDamage(entity, level, blocked.get())));
    }

    /**
     * A full Amethyst Shield block skips harmful effects that the attack would add after the hit.
     * Beneficial effects still land. The ward lasts until this level's tick ends.
     */
    @Inject(
            method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at = @At("HEAD"),
            cancellable = true)
    private void tougher$blockHarmfulAfterAmethyst(
            MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (tougher$harmful(effect) && ManaAbilities.amethystWards((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(
            method = "forceAddEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true)
    private void tougher$blockForcedHarmfulAfterAmethyst(
            MobEffectInstance effect, Entity source, CallbackInfo ci) {
        if (tougher$harmful(effect) && ManaAbilities.amethystWards((LivingEntity) (Object) this)) {
            ci.cancel();
        }
    }

    private static boolean tougher$harmful(MobEffectInstance effect) {
        return effect != null
                && effect.getEffect() != null
                && effect.getEffect().value() != null
                && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }
}
