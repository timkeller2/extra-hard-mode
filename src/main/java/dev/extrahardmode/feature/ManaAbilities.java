package dev.extrahardmode.feature;

import dev.extrahardmode.ExtraHardModeMod;
import dev.extrahardmode.config.ConfigManager;
import dev.extrahardmode.module.TutorialCounts;
import dev.extrahardmode.network.ClientboundAbilityDurationsPayload;
import dev.extrahardmode.network.ClientboundAbilityReadyPayload;
import dev.extrahardmode.network.ClientboundFlightPayload;
import dev.extrahardmode.network.ClientboundPowerMinePayload;
import dev.extrahardmode.player.EhmAttachments;
import dev.extrahardmode.tag.EhmTags;
import dev.extrahardmode.world.WorldGate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Abilities;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.PlayerTeam;

/** Mana abilities: heal, iron heart, lightning, flight, let it grow, power mining, detect ore, slow, sense evil, magic melee, master builder, empower, battery, amethyst shield, write tome, read tome, restore life. */
public final class ManaAbilities implements FeatureModule {
    public static final Identifier ID = ExtraHardModeMod.id("mana_abilities");
    /** Look range for Amethyst Shield when the click itself did not land on a character. */
    private static final double LAPIS_SHIELD_LOOK_RANGE = 5.0;
    /** Victims whose harmful effects are skipped until this server tick's level tick ends. */
    private static final Set<UUID> AMETHYST_WARD = new HashSet<>();
    private static final int LAPIS_SILENT = 0;
    private static final int LAPIS_CANCEL = 1;
    private static final int LAPIS_EXPIRE = 2;
    private static final int LAPIS_BROKE = 3;
    private static final Map<UUID, Identifier> SLOWED = new ConcurrentHashMap<>();
    /** Players whose Sense Evil outline was on the duration bar, so expiry can clear the icon once. */
    private static final Set<UUID> SENSE_OUTLINE_VISIBLE = ConcurrentHashMap.newKeySet();
    /** The right-click that can pair with the next one. Same-tick repeats keep the first answer. */
    private static final Map<UUID, CastArm> CAST_CLICKS = new ConcurrentHashMap<>();
    /** A lone compass click, sent after the double-click window closes. */
    private static final Map<UUID, CompassGlance> COMPASS_GLANCE = new ConcurrentHashMap<>();
    /** Last stored mana seen by the Battery reserve watcher. Absent means this player has not been seen yet. */
    private static final Map<UUID, Double> LAST_BATTERY_MANA = new ConcurrentHashMap<>();
    /** Players whose mana fell under half and who may still start Battery from the reserve slot. */
    private static final Set<UUID> BATTERY_RESERVE_ARM = ConcurrentHashMap.newKeySet();

    private record CastArm(long tick, String itemId, boolean accepted) {}

    private record CompassGlance(long tick, Component message) {}

    @Override
    public Identifier id() {
        return ID;
    }

    @Override
    public void bootstrap(FeatureBus bus) {
        bus.listen(AttackEntityCallback.EVENT, ID, ManaAbilities::onAttackEntity);
        bus.listen(UseItemCallback.EVENT, ID, ManaAbilities::onUseItem);
        bus.listen(UseBlockCallback.EVENT, ID, ManaAbilities::onUseBlock);
        bus.listen(UseEntityCallback.EVENT, ID, ManaAbilities::onUseEntity);
        bus.listen(ServerLivingEntityEvents.AFTER_DEATH, ID, ManaAbilities::onDeath);
        bus.listen(ServerPlayConnectionEvents.DISCONNECT, ID, (handler, server) -> {
            if (handler.player instanceof ServerPlayer player) {
                endOutgoingLapisShield(player, LAPIS_SILENT);
                endLapisShieldOn(player, LAPIS_SILENT);
                SENSE_OUTLINE_VISIBLE.remove(player.getUUID());
                CAST_CLICKS.remove(player.getUUID());
                COMPASS_GLANCE.remove(player.getUUID());
                LAST_BATTERY_MANA.remove(player.getUUID());
                BATTERY_RESERVE_ARM.remove(player.getUUID());
            }
        });
    }

    @Override
    public void onWorldUnload(ServerLevel level) {
        SlowWeb.discardLevel(level);
        if (level.getServer() == null) {
            return;
        }
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            String dim = player.getAttachedOrElse(EhmAttachments.EHM_LIGHT_DIM, "");
            if (level.dimension().identifier().toString().equals(dim)) {
                clearPlayerLight(player);
            }
        }
    }

    @Override
    public void serverTick(ServerLevel level) {
        AMETHYST_WARD.clear();
        for (ServerPlayer player : level.players()) {
            tickGoldWear(player);
            tickGoldShimmer(player);
            tickEmpower(player);
            tickBattery(player);
            watchBatteryReserve(player);
            tickLapisShield(player);
            tickFlight(player);
            tickPowerMine(player);
            tickPlayerLight(player);
            tickAbilityHint(player);
            tickHealSparkle(player);
            tickManaSparkle(player);
            tickIronHeart(player);
            tickIronHeartSparkle(player);
            tickMasterBuilder(player);
            tickSenseSparkle(player);
            tickSenseOutlineHud(player);
            tickCompassGlance(player);
            maybeSendAbilityDurations(player);
            syncStrongCastHud(player, false);
        }
        SlowWeb.tick(level);
        tickSlow(level);
    }

    public static InteractionResult onAttackEntity(
            Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hit) {
        return InteractionResult.PASS;
    }

    static InteractionResult onUseItem(Player player, Level level, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer serverPlayer
                && level instanceof ServerLevel serverLevel
                && WorldGate.isModuleActive(serverLevel, ID)
                && !targetingUsableBlock(serverPlayer)) {
            if (abilityClick(serverPlayer, false)) {
                if (serverPlayer.getMainHandItem().is(Items.COMPASS)) {
                    cancelCompassGlance(serverPlayer);
                }
                if (serverPlayer.getMainHandItem().is(ItemTags.PICKAXES)) {
                    tryPowerMine(serverPlayer);
                } else if (serverPlayer.getMainHandItem().is(Items.COMPASS) && tryDetectOre(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.PAPER) && tryHeal(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.IRON_INGOT) && tryIronHeart(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.FEATHER) && tryFlight(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.QUARTZ) && tryMagicArrow(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.STRING) && trySlow(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.SPIDER_EYE) && castSenseEvilUnlessEating(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (isSmiteSword(serverPlayer.getMainHandItem()) && trySmiteEvil(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.BRICK) && tryMasterBuilder(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.GLOWSTONE_DUST) && tryEmpower(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.QUARTZ_BLOCK) && tryBattery(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.DIAMOND) && tryRestoreLife(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.AMETHYST_SHARD) && tryLapisShield(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (tryReadTome(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.BOOK) && tryWriteTome(serverPlayer)) {
                    return InteractionResult.FAIL;
                }
            } else if (holdsAbilityGesture(serverPlayer, false)) {
                rememberCompassGlance(serverPlayer);
                return InteractionResult.FAIL;
            }
        }
        skipGrowAfterUse(player, level, hand);
        return InteractionResult.PASS;
    }

    static InteractionResult onUseBlock(
            Player player, Level level, InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer serverPlayer
                && level instanceof ServerLevel serverLevel
                && WorldGate.isModuleActive(serverLevel, ID)
                && serverPlayer.getItemInHand(hand).is(ItemTags.HOES)
                && GrowPlants.isPlant(serverLevel, hit.getBlockPos())) {
            if (!castClick(serverPlayer)) {
                return InteractionResult.FAIL;
            }
            if (tryGrowFocused(serverPlayer, hit.getBlockPos())) {
                return InteractionResult.FAIL;
            }
        }
        if (hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer serverPlayer
                && level instanceof ServerLevel serverLevel
                && WorldGate.isModuleActive(serverLevel, ID)
                && skipsManaAbilityUse(serverPlayer, hit.getBlockPos())) {
            skipGrowAfterUse(player, level, hand);
            return InteractionResult.PASS;
        }
        if (hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer serverPlayer
                && level instanceof ServerLevel serverLevel
                && WorldGate.isModuleActive(serverLevel, ID)) {
            if (abilityClick(serverPlayer, true)) {
                if (serverPlayer.getMainHandItem().is(Items.COMPASS)) {
                    cancelCompassGlance(serverPlayer);
                }
                if (serverPlayer.getMainHandItem().is(ItemTags.PICKAXES)) {
                    tryPowerMine(serverPlayer);
                } else if (serverPlayer.getMainHandItem().is(Items.COMPASS) && tryDetectOre(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.PAPER) && tryHeal(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.IRON_INGOT) && tryIronHeart(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.FEATHER) && tryFlight(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.QUARTZ) && tryMagicArrow(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.STRING) && trySlow(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.SPIDER_EYE) && castSenseEvilUnlessEating(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (isSmiteSword(serverPlayer.getMainHandItem()) && trySmiteEvil(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.GLOWSTONE_DUST) && tryEmpower(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.DIAMOND) && tryRestoreLife(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.AMETHYST_SHARD) && tryLapisShield(serverPlayer, null)) {
                    return InteractionResult.FAIL;
                } else if (tryReadTome(serverPlayer)) {
                    return InteractionResult.FAIL;
                } else if (serverPlayer.getMainHandItem().is(Items.BOOK) && tryWriteTome(serverPlayer)) {
                    return InteractionResult.FAIL;
                }
            } else if (holdsAbilityGesture(serverPlayer, true)) {
                rememberCompassGlance(serverPlayer);
                return InteractionResult.FAIL;
            }
        }
        skipGrowAfterUse(player, level, hand);
        return InteractionResult.PASS;
    }

    static InteractionResult onUseEntity(
            Player player, Level level, InteractionHand hand, Entity entity, EntityHitResult hit) {
        if (hand == InteractionHand.MAIN_HAND
                && player instanceof ServerPlayer serverPlayer
                && level instanceof ServerLevel serverLevel
                && WorldGate.isModuleActive(serverLevel, ID)
                && entityGesture(serverPlayer, entity)) {
            if (!castClick(serverPlayer)) {
                return InteractionResult.FAIL;
            }
            if (serverPlayer.getMainHandItem().is(Items.PAPER)
                    && tryHeal(serverPlayer, entity instanceof LivingEntity living ? living : null)) {
                return InteractionResult.FAIL;
            }
            if (serverPlayer.getMainHandItem().is(Items.DIAMOND)
                    && tryRestoreLife(serverPlayer, entity instanceof LivingEntity living ? living : null)) {
                return InteractionResult.FAIL;
            }
            if (serverPlayer.getMainHandItem().is(Items.IRON_INGOT)
                    && entity instanceof ServerPlayer
                    && tryIronHeart(serverPlayer, entity instanceof LivingEntity living ? living : null)) {
                return InteractionResult.FAIL;
            }
            if (serverPlayer.getMainHandItem().is(Items.QUARTZ)
                    && tryMagicArrow(serverPlayer, entity instanceof LivingEntity living ? living : null)) {
                return InteractionResult.FAIL;
            }
            if (isSmiteSword(serverPlayer.getMainHandItem())
                    && entity instanceof LivingEntity living
                    && trySmiteEvil(serverPlayer, living)) {
                return InteractionResult.FAIL;
            }
            if (serverPlayer.getMainHandItem().is(Items.AMETHYST_SHARD)
                    && tryLapisShield(serverPlayer, entity instanceof LivingEntity living ? living : null)) {
                return InteractionResult.FAIL;
            }
            if (tryReadTome(serverPlayer)) {
                return InteractionResult.FAIL;
            }
            if (serverPlayer.getMainHandItem().is(Items.BOOK) && tryWriteTome(serverPlayer)) {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }

    static void skipGrowAfterUse(Player player, Level level, InteractionHand hand) {
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        if (!WorldGate.isModuleActive(serverLevel, ID)) {
            return;
        }
        if (serverPlayer.getItemInHand(hand).is(ItemTags.HOES)) {
            markHandled(serverPlayer);
        }
    }

    static boolean tryFlight(ServerPlayer player) {
        if (!player.getMainHandItem().is(Items.FEATHER) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (isFlying(player)) {
            markHandled(player);
            return true;
        }
        if (blockedByCooldownOrMana(player, AbilityRules.FLIGHT, "tougher.ability.flight", "Flight")) {
            return true;
        }
        boolean membrane = InventorySearch.hasOneMain(player, Items.PHANTOM_MEMBRANE);
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount())
                + AbilityRules.flightMembraneBonus(membrane);
        double desired = abilityPower(player, AbilityRules.FLIGHT, bonus);
        if (practiceInstead(player, AbilityRules.FLIGHT, Items.FEATHER, desired)) {
            return true;
        }
        double power = paidLevel(player, AbilityRules.FLIGHT, desired);
        if (power < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        if (membrane) {
            InventorySearch.consumeOneMain(player, Items.PHANTOM_MEMBRANE);
        }
        spendCast(player, Items.FEATHER, AbilityRules.FLIGHT, power);
        startFlight(player, power);
        castEffect(player, SoundEvents.PHANTOM_FLAP, ParticleTypes.CLOUD, ParticleTypes.END_ROD);
        tellAbilityUse(player, AbilityRules.FLIGHT, power);
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.flight_start",
                "Jump to rise, sneak in the air to descend. Sneak on a block to stop flying."));
        markHandled(player);
        return true;
    }

    static boolean tryHeal(ServerPlayer player, LivingEntity clicked) {
        if (!player.getMainHandItem().is(Items.PAPER) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        boolean honey = InventorySearch.hasOneMain(player, Items.HONEY_BOTTLE);
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount())
                + (honey ? AbilityRules.HONEY_HEAL_BONUS : 0);
        double power = abilityPower(player, AbilityRules.HEAL, bonus);
        ServerPlayer target = healTarget(player, clicked, AbilityRules.healRange(power));
        if (target == null) {
            return false;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.HEAL, "tougher.ability.heal", "Healing", honey)) {
            return true;
        }
        if (practiceInstead(player, AbilityRules.HEAL, Items.PAPER, power)) {
            return true;
        }
        double manaNow = Achievements.currentMana(player);
        boolean honeyKeepsLevel = honey && manaNow + 1.0e-9 < AbilityRules.manaCost(AbilityRules.HEAL);
        double castPower = honeyKeepsLevel ? power : paidLevel(player, AbilityRules.HEAL, power);
        if (!honeyKeepsLevel && castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        ServerPlayer paidTarget = healTarget(player, clicked, AbilityRules.healRange(castPower));
        if (paidTarget == null) {
            return false;
        }
        if (honey) {
            InventorySearch.consumeOneMain(player, Items.HONEY_BOTTLE);
        }
        spendCast(player, Items.PAPER, AbilityRules.HEAL, castPower);
        startHealSparkle(paidTarget, (float) castPower);
        tellAbilityUse(player, AbilityRules.HEAL, castPower);
        return true;
    }

    static boolean tryRestoreLife(ServerPlayer player, LivingEntity clicked) {
        if (!player.getMainHandItem().is(Items.DIAMOND) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount());
        double desired = abilityPower(player, AbilityRules.RESTORE_LIFE, bonus);
        if (restoreLifeCooling(player)) {
            return true;
        }
        double manaNow = Achievements.currentMana(player);
        double power = paidLevel(player, AbilityRules.RESTORE_LIFE, desired);
        double rangeLevel = power < 0.0 ? desired : power;
        ServerPlayer target = restoreLifeTarget(player, clicked, AbilityRules.healRange(Math.max(0.0, rangeLevel)));
        if (target == null) {
            return false;
        }
        if (power < 0.0) {
            restoreLifeBlocked(player, target, desired);
            return true;
        }
        if (restoreLifeBlocked(player, target, power)) {
            return true;
        }
        // The price spends diamonds, including the one in hand. Two or more still add +2.
        // Practice keeps those diamonds. A short mana pool already lowered power to what it can pay.
        if (practiceInstead(player, AbilityRules.RESTORE_LIFE, null, power)) {
            return true;
        }
        int lives = Lives.livesOf(target);
        int need = AbilityRules.restoreLifeDiamonds(lives, power);
        if (!InventorySearch.consumeMain(player, Items.DIAMOND, need)) {
            int have = InventorySearch.countMain(player, Items.DIAMOND);
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.restore_life_diamonds",
                    AbilityRules.RESTORE_LIFE_DIAMONDS,
                    Component.literal(Integer.toString(need)),
                    Component.literal(Integer.toString(have))));
            markHandled(player);
            return true;
        }
        spend(
                player,
                null,
                AbilityRules.RESTORE_LIFE,
                AbilityRules.pricedManaCost(
                        AbilityRules.RESTORE_LIFE, manaPriceLevel(player, AbilityRules.RESTORE_LIFE), manaNow));
        int before = Lives.livesOf(target);
        Lives.grantLife(target);
        castEffect(target, SoundEvents.AMETHYST_BLOCK_CHIME, ParticleTypes.END_ROD, null);
        boolean gained = Lives.livesOf(target) > before;
        tellAbilityUse(player, AbilityRules.RESTORE_LIFE, power, gained ? Lives.recoveryStatus(target, player) : null);
        if (gained && !player.getUUID().equals(target.getUUID())) {
            target.sendSystemMessage(Lives.recoveryStatus(target, target));
        }
        return true;
    }

    /** Cooldown only. A short mana pool is reported with the other Restore Life requirements. */
    static boolean restoreLifeCooling(ServerPlayer player) {
        tickGoldWear(player);
        ServerLevel overworld = player.level().getServer().overworld();
        long now = overworld.getGameTime();
        int remaining = AbilityRules.remainingCooldownTicks(
                now,
                lastUse(player, AbilityRules.RESTORE_LIFE),
                AbilityRules.cooldownTicks(
                        AbilityRules.RESTORE_LIFE, Achievements.manaLevel(player), uses(player, AbilityRules.RESTORE_LIFE)));
        if (remaining <= 0) {
            return false;
        }
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.ability_cooldown",
                "%s is ready in %s.",
                abilityName(AbilityRules.RESTORE_LIFE),
                AbilityRules.cooldownLabel(remaining)));
        markHandled(player);
        return true;
    }

    /**
     * Hard requirements. Any miss spends nothing. Lives off is the only line.
     * The other misses are all reported.
     */
    static boolean restoreLifeBlocked(ServerPlayer player, ServerPlayer target, double power) {
        if (!Lives.systemOn(player)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.restore_life_off", AbilityRules.RESTORE_LIFE_NO_LIVES));
            markHandled(player);
            return true;
        }
        boolean blocked = false;
        if (!Lives.restoreAvailable(player)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.restore_life_unavailable", AbilityRules.RESTORE_LIFE_UNAVAILABLE));
            blocked = true;
        }
        int configured = Lives.configuredLives(player);
        int lives = Lives.livesOf(target);
        if (!LivesRules.canRestore(lives, configured)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.restore_life_cap",
                    AbilityRules.RESTORE_LIFE_AT_CAP,
                    target.getName(),
                    Component.literal(Integer.toString(lives)),
                    Component.literal(Integer.toString(configured))));
            blocked = true;
        }
        if (!AbilityRules.hasManaToUse(AbilityRules.RESTORE_LIFE, Achievements.currentMana(player))) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.restore_life_mana", AbilityRules.RESTORE_LIFE_MANA_NEED));
            blocked = true;
        }
        int need = AbilityRules.restoreLifeDiamonds(lives, power);
        int have = InventorySearch.countMain(player, Items.DIAMOND);
        if (have < need) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.restore_life_diamonds",
                    AbilityRules.RESTORE_LIFE_DIAMONDS,
                    Component.literal(Integer.toString(need)),
                    Component.literal(Integer.toString(have))));
            blocked = true;
        }
        if (blocked) {
            markHandled(player);
        }
        return blocked;
    }

    static boolean tryIronHeart(ServerPlayer player, LivingEntity clicked) {
        if (!player.getMainHandItem().is(Items.IRON_INGOT) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (remainingIronHeartBuff(player) > 0) {
            cancelIronHeart(player);
            markHandled(player);
            return true;
        }
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount());
        double power = abilityPower(player, AbilityRules.IRON_HEART, bonus);
        ServerPlayer target = ironHeartTarget(player, clicked, AbilityRules.ironHeartRange(power));
        if (blockedByCooldownOrMana(
                player, AbilityRules.IRON_HEART, "tougher.ability.iron_heart", "Iron Heart")) {
            return true;
        }
        if (practiceInstead(player, AbilityRules.IRON_HEART, Items.IRON_INGOT, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.IRON_HEART, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        ServerPlayer paidTarget = ironHeartTarget(player, clicked, AbilityRules.ironHeartRange(castPower));
        int duration = AbilityRules.ironHeartDurationTicks(castPower);
        float health = AbilityRules.ironHeartHealth(castPower);
        if (duration <= 0 || health <= 0.0F) {
            return false;
        }
        spendCast(player, Items.IRON_INGOT, AbilityRules.IRON_HEART, castPower);
        startIronHeartLock(player, duration);
        applyIronHeartBuff(player, paidTarget, health, duration);
        startIronHeartSparkle(paidTarget);
        tellAbilityUse(player, AbilityRules.IRON_HEART, castPower);
        return true;
    }

    /** Blue sparkle with no healing. Leaves a heal already in progress on its own clock. */
    static void startHealSparkle(ServerPlayer target) {
        ServerLevel level = (ServerLevel) target.level();
        long now = level.getGameTime();
        Long existing = target.getAttachedOrElse(EhmAttachments.EHM_HEAL_SPARKLE_UNTIL, -1L);
        float owed = target.getAttachedOrElse(EhmAttachments.EHM_HEAL_REMAINING, 0.0F);
        if (owed <= 0.0F || existing == null || existing <= now) {
            target.setAttached(EhmAttachments.EHM_HEAL_SPARKLE_UNTIL, now + AbilityRules.HEAL_SPARKLE_TICKS);
        }
        spawnHealSparkle(target, level);
    }

    /** Adds this cast to the health still owed and spreads it across a fresh sparkle. */
    static void startHealSparkle(ServerPlayer target, float amount) {
        ServerLevel level = (ServerLevel) target.level();
        float owed = target.getAttachedOrElse(EhmAttachments.EHM_HEAL_REMAINING, 0.0F);
        if (owed < 0.0F) {
            owed = 0.0F;
        }
        target.setAttached(EhmAttachments.EHM_HEAL_REMAINING, owed + Math.max(0.0F, amount));
        target.setAttached(
                EhmAttachments.EHM_HEAL_SPARKLE_UNTIL, level.getGameTime() + AbilityRules.HEAL_SPARKLE_TICKS);
        spawnHealSparkle(target, level);
    }

    static void tickHealSparkle(ServerPlayer player) {
        Long until = player.getAttachedOrElse(EhmAttachments.EHM_HEAL_SPARKLE_UNTIL, -1L);
        float remaining = player.getAttachedOrElse(EhmAttachments.EHM_HEAL_REMAINING, 0.0F);
        if ((until == null || until < 0L) && remaining <= 0.0F) {
            return;
        }
        if (!player.isAlive()) {
            clearHealSparkle(player);
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        long ticksLeft = until == null ? 0L : until - level.getGameTime();
        if (ticksLeft <= 0L) {
            if (remaining > 0.0F) {
                player.heal(remaining);
            }
            clearHealSparkle(player);
            return;
        }
        HealSparkleRules.Slice slice = HealSparkleRules.slice(remaining, ticksLeft);
        if (slice.apply() > 0.0F) {
            player.heal(slice.apply());
        }
        player.setAttached(EhmAttachments.EHM_HEAL_REMAINING, slice.remaining());
        spawnHealSparkle(player, level);
    }

    private static void clearHealSparkle(ServerPlayer player) {
        player.setAttached(EhmAttachments.EHM_HEAL_SPARKLE_UNTIL, -1L);
        player.setAttached(EhmAttachments.EHM_HEAL_REMAINING, 0.0F);
    }

    /**
     * A short blue shimmer while current mana is above 3. Everyone nearby sees one sparkle
     * per whole point, spread across a second or two, then nothing for 30 to 60 seconds.
     */
    static void tickManaSparkle(ServerPlayer player) {
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        if (level.getServer() == null) {
            return;
        }
        long now = abilityNow(player);
        long until = player.getAttachedOrElse(EhmAttachments.EHM_MANA_SPARKLE_UNTIL, -1L);
        if (until > now) {
            int total = player.getAttachedOrElse(EhmAttachments.EHM_MANA_SPARKLE_TOTAL, 0);
            int burst = player.getAttachedOrElse(EhmAttachments.EHM_MANA_SPARKLE_BURST, 0);
            int index = (int) (now - (until - burst));
            int count = ManaSparkleRules.sparklesOnTick(total, burst, index);
            if (count > 0 && ManaSparkleRules.sparkleCount(Achievements.currentMana(player)) > 0) {
                spawnManaSparkle(player, level, count);
            }
            return;
        }
        if (until >= 0L) {
            player.setAttached(EhmAttachments.EHM_MANA_SPARKLE_UNTIL, -1L);
        }
        long next = player.getAttachedOrElse(EhmAttachments.EHM_MANA_SPARKLE_NEXT, 0L);
        if (next <= 0L || next > now) {
            if (next <= 0L) {
                player.setAttached(
                        EhmAttachments.EHM_MANA_SPARKLE_NEXT, now + ManaSparkleRules.gapTicks(level.getRandom().nextInt()));
            }
            return;
        }
        int wait = ManaSparkleRules.gapTicks(level.getRandom().nextInt());
        int total = ManaSparkleRules.sparkleCount(Achievements.currentMana(player));
        if (total <= 0) {
            player.setAttached(EhmAttachments.EHM_MANA_SPARKLE_NEXT, now + wait);
            return;
        }
        int burst = ManaSparkleRules.burstTicks(level.getRandom().nextInt());
        player.setAttached(EhmAttachments.EHM_MANA_SPARKLE_TOTAL, total);
        player.setAttached(EhmAttachments.EHM_MANA_SPARKLE_BURST, burst);
        player.setAttached(EhmAttachments.EHM_MANA_SPARKLE_UNTIL, now + burst);
        player.setAttached(EhmAttachments.EHM_MANA_SPARKLE_NEXT, now + burst + wait);
        int first = ManaSparkleRules.sparklesOnTick(total, burst, 0);
        if (first > 0) {
            spawnManaSparkle(player, level, first);
        }
    }

    /** Same blue motes as Healing, visible to nearby players, and only {@code count} of them. */
    static void spawnManaSparkle(ServerPlayer target, ServerLevel level, int count) {
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() * 0.6;
        double z = target.getZ();
        level.sendParticles(ParticleTypes.GLOW, x, y, z, count, 0.28, 0.4, 0.28, 0.0);
        level.sendParticles(
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.3F, 0.55F, 1.0F),
                x,
                y,
                z,
                count,
                0.22,
                0.32,
                0.22,
                0.0);
    }

    static void spawnHealSparkle(ServerPlayer target, ServerLevel level) {
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() * 0.6;
        double z = target.getZ();
        level.sendParticles(ParticleTypes.GLOW, x, y, z, 3, 0.35, 0.45, 0.35, 0.0);
        level.sendParticles(
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.3F, 0.55F, 1.0F),
                x,
                y,
                z,
                2,
                0.3,
                0.4,
                0.3,
                0.0);
    }

    static boolean isIronHeartLocked(ServerPlayer player) {
        return remainingIronHeartLock(player) > 0;
    }

    static int remainingIronHeartLock(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_IRON_HEART_LOCK, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    static int remainingIronHeartBuff(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_IRON_HEART_REMAINING, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    static void startIronHeartLock(ServerPlayer player, int duration) {
        player.setAttached(EhmAttachments.EHM_IRON_HEART_LOCK, duration);
    }

    static void applyIronHeartBuff(ServerPlayer caster, ServerPlayer target, float health, int duration) {
        caster.setAttached(EhmAttachments.EHM_IRON_HEART_TARGET, target.getUUID());
        target.setAttached(EhmAttachments.EHM_IRON_HEART_CASTER, caster.getUUID());
        target.setAttached(EhmAttachments.EHM_IRON_HEART_REMAINING, duration);
        target.setAttached(EhmAttachments.EHM_IRON_HEART_BAR_MAX, duration);
        target.setAttached(EhmAttachments.EHM_IRON_HEART_AMOUNT, health);
        AttributeInstance max = target.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) {
            max.addOrUpdateTransientModifier(new AttributeModifier(
                    ExtraHardModeMod.IRON_HEART, health, AttributeModifier.Operation.ADD_VALUE));
        }
        sendAbilityDurations(target);
        if (target != caster) {
            sendAbilityDurations(caster);
        }
    }

    static void cancelIronHeart(ServerPlayer player) {
        if (remainingIronHeartBuff(player) <= 0) {
            return;
        }
        clearIronHeartBuff(player, false);
        sendAbilityDurations(player);
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.iron_heart_cancel", "You cancel Iron Heart."));
    }

    static void clearIronHeartBuff(ServerPlayer player, boolean message) {
        boolean had = remainingIronHeartBuff(player) > 0;
        UUID casterId = player.getAttached(EhmAttachments.EHM_IRON_HEART_CASTER);
        player.setAttached(EhmAttachments.EHM_IRON_HEART_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_IRON_HEART_AMOUNT, 0.0F);
        player.setAttached(EhmAttachments.EHM_IRON_HEART_BAR_MAX, 0);
        player.setAttached(EhmAttachments.EHM_IRON_HEART_CASTER, null);
        if (casterId != null && player.level().getServer() != null) {
            ServerPlayer caster = player.level().getServer().getPlayerList().getPlayer(casterId);
            UUID currentTarget = caster == null ? null : caster.getAttached(EhmAttachments.EHM_IRON_HEART_TARGET);
            if (caster != null && player.getUUID().equals(currentTarget)) {
                caster.setAttached(EhmAttachments.EHM_IRON_HEART_TARGET, null);
                caster.setAttached(EhmAttachments.EHM_IRON_HEART_LOCK, 0);
            }
        }
        AttributeInstance max = player.getAttribute(Attributes.MAX_HEALTH);
        if (max != null) {
            max.removeModifier(ExtraHardModeMod.IRON_HEART);
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        if (message && had) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.iron_heart_end", "Your Iron Heart fades."));
        }
    }

    static void tickIronHeart(ServerPlayer player) {
        int lock = remainingIronHeartLock(player);
        if (lock > 0) {
            player.setAttached(EhmAttachments.EHM_IRON_HEART_LOCK, lock - 1);
        }
        int remaining = remainingIronHeartBuff(player);
        if (remaining <= 0) {
            return;
        }
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            clearIronHeartBuff(player, false);
            sendAbilityDurations(player);
            return;
        }
        remaining--;
        if (remaining > 0) {
            player.setAttached(EhmAttachments.EHM_IRON_HEART_REMAINING, remaining);
            return;
        }
        ServerPlayer caster = ironHeartCaster(player);
        if (tryRenewIronHeart(caster != null ? caster : player, player)) {
            return;
        }
        clearIronHeartBuff(player, true);
        sendAbilityDurations(player);
    }

    static ServerPlayer ironHeartCaster(ServerPlayer recipient) {
        UUID id = recipient.getAttached(EhmAttachments.EHM_IRON_HEART_CASTER);
        if (id == null) {
            return recipient;
        }
        if (id.equals(recipient.getUUID())) {
            return recipient;
        }
        var server = recipient.level().getServer();
        if (server == null) {
            return recipient;
        }
        ServerPlayer caster = server.getPlayerList().getPlayer(id);
        return caster != null ? caster : recipient;
    }

    static boolean tryRenewIronHeart(ServerPlayer caster, ServerPlayer target) {
        if (caster == null || target == null || !caster.isAlive() || Achievements.skipPlayer(caster)) {
            return false;
        }
        int bonus = renewCatalystBonus(caster, Items.IRON_INGOT);
        double desired = abilityPower(caster, AbilityRules.IRON_HEART, bonus);
        double power = payRenew(caster, AbilityRules.IRON_HEART, desired);
        int duration = AbilityRules.ironHeartDurationTicks(power);
        float health = AbilityRules.ironHeartHealth(power);
        if (power < AbilityRules.PRACTICE_LEVEL || duration <= 0 || health <= 0.0F) {
            return false;
        }
        recordAbilityUse(caster, AbilityRules.IRON_HEART);
        consumeRenewCatalyst(caster, Items.IRON_INGOT);
        startIronHeartLock(caster, duration);
        applyIronHeartBuff(caster, target, health, duration);
        startIronHeartSparkle(target);
        tellAbilityUse(caster, AbilityRules.IRON_HEART, power);
        return true;
    }

    public static boolean masterBuilderActive(ServerPlayer player) {
        return remainingMasterBuilder(player) > 0;
    }

    static int remainingMasterBuilder(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_MASTER_BUILDER_REMAINING, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    /**
     * Right-click with a clay brick. A usable block such as a chest still skips the cast.
     * A second click cancels. Renewal spends mana, and one brick only while it is in hand.
     */
    static boolean tryMasterBuilder(ServerPlayer player) {
        if (!player.getMainHandItem().is(Items.BRICK) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (masterBuilderActive(player)) {
            cancelMasterBuilder(player);
            markHandled(player);
            return true;
        }
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount());
        double power = abilityPower(player, AbilityRules.MASTER_BUILDER, bonus);
        if (blockedByCooldownOrMana(
                player, AbilityRules.MASTER_BUILDER, "tougher.ability.master_builder", "Master Builder")) {
            return true;
        }
        if (practiceInstead(player, AbilityRules.MASTER_BUILDER, Items.BRICK, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.MASTER_BUILDER, power);
        int duration = AbilityRules.masterBuilderDurationTicks(castPower);
        if (castPower < AbilityRules.PRACTICE_LEVEL || duration <= 0) {
            return false;
        }
        spendCast(player, Items.BRICK, AbilityRules.MASTER_BUILDER, castPower);
        startMasterBuilder(player, duration, castPower);
        castMasterBuilder(player);
        tellAbilityUse(player, AbilityRules.MASTER_BUILDER, castPower);
        return true;
    }

    static void startMasterBuilder(ServerPlayer player, int duration, double power) {
        player.setAttached(EhmAttachments.EHM_MASTER_BUILDER_REMAINING, duration);
        player.setAttached(EhmAttachments.EHM_MASTER_BUILDER_BAR_MAX, duration);
        player.setAttached(EhmAttachments.EHM_MASTER_BUILDER_POWER, (float) power);
        applyMasterBuilderReach(player);
        sendAbilityDurations(player);
    }

    static void applyMasterBuilderReach(ServerPlayer player) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance reach =
                player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE);
        if (reach == null) {
            return;
        }
        float power = player.getAttachedOrElse(EhmAttachments.EHM_MASTER_BUILDER_POWER, 0.0F);
        if (power <= 0.0F) {
            reach.removeModifier(ExtraHardModeMod.MASTER_BUILDER_REACH);
            return;
        }
        reach.addOrUpdateTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                ExtraHardModeMod.MASTER_BUILDER_REACH,
                power,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
    }

    static void clearMasterBuilderReach(ServerPlayer player) {
        net.minecraft.world.entity.ai.attributes.AttributeInstance reach =
                player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE);
        if (reach != null) {
            reach.removeModifier(ExtraHardModeMod.MASTER_BUILDER_REACH);
        }
    }

    static void cancelMasterBuilder(ServerPlayer player) {
        if (!masterBuilderActive(player)) {
            return;
        }
        clearMasterBuilder(player, false);
        sendAbilityDurations(player);
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.master_builder_cancel", "You cancel Master Builder."));
    }

    static void clearMasterBuilder(ServerPlayer player, boolean message) {
        boolean had = masterBuilderActive(player);
        player.setAttached(EhmAttachments.EHM_MASTER_BUILDER_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_MASTER_BUILDER_BAR_MAX, 0);
        player.setAttached(EhmAttachments.EHM_MASTER_BUILDER_POWER, 0.0F);
        clearMasterBuilderReach(player);
        if (message && had) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.master_builder_end", "Master Builder ends."));
        }
    }

    static void tickMasterBuilder(ServerPlayer player) {
        int remaining = remainingMasterBuilder(player);
        if (remaining <= 0) {
            return;
        }
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            clearMasterBuilder(player, false);
            sendAbilityDurations(player);
            return;
        }
        remaining--;
        if (remaining > 0) {
            player.setAttached(EhmAttachments.EHM_MASTER_BUILDER_REMAINING, remaining);
            applyMasterBuilderReach(player);
            return;
        }
        if (tryRenewMasterBuilder(player)) {
            return;
        }
        clearMasterBuilder(player, true);
        sendAbilityDurations(player);
    }

    static boolean tryRenewMasterBuilder(ServerPlayer player) {
        if (player == null || !player.isAlive() || Achievements.skipPlayer(player)) {
            return false;
        }
        int bonus = renewCatalystBonus(player, Items.BRICK);
        double desired = abilityPower(player, AbilityRules.MASTER_BUILDER, bonus);
        double power = payRenew(player, AbilityRules.MASTER_BUILDER, desired);
        int duration = AbilityRules.masterBuilderDurationTicks(power);
        if (power < AbilityRules.PRACTICE_LEVEL || duration <= 0) {
            return false;
        }
        recordAbilityUse(player, AbilityRules.MASTER_BUILDER);
        consumeRenewCatalyst(player, Items.BRICK);
        startMasterBuilder(player, duration, power);
        castMasterBuilder(player);
        tellAbilityUse(player, AbilityRules.MASTER_BUILDER, power);
        return true;
    }

    static void castMasterBuilder(ServerPlayer player) {
        castEffect(player, SoundEvents.AMETHYST_BLOCK_CHIME, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.END_ROD);
    }

    public static boolean empowerActive(ServerPlayer player) {
        return remainingEmpower(player) > 0;
    }

    static int remainingEmpower(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_EMPOWER_REMAINING, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    static double empowerLevel(ServerPlayer player) {
        if (!empowerActive(player)) {
            return 0.0;
        }
        Float value = player.getAttachedOrElse(EhmAttachments.EHM_EMPOWER_POWER, 0.0F);
        return value == null ? 0.0 : Math.max(0.0, value);
    }

    /**
     * Double-right-click glowstone dust. A second click cancels. It does not renew.
     */
    static boolean tryEmpower(ServerPlayer player) {
        if (!player.getMainHandItem().is(Items.GLOWSTONE_DUST) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (empowerActive(player)) {
            cancelEmpower(player);
            markHandled(player);
            return true;
        }
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount());
        double power = abilityPower(player, AbilityRules.EMPOWER, bonus);
        int duration = AbilityRules.empowerDurationTicks(power);
        if (duration <= 0) {
            return false;
        }
        if (blockedByCooldownOrMana(player, AbilityRules.EMPOWER, "tougher.ability.empower", "Empower")) {
            return true;
        }
        if (practiceInstead(player, AbilityRules.EMPOWER, Items.GLOWSTONE_DUST, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.EMPOWER, power);
        int castDuration = AbilityRules.empowerDurationTicks(castPower);
        if (castPower < AbilityRules.PRACTICE_LEVEL || castDuration <= 0) {
            return false;
        }
        spendCast(player, Items.GLOWSTONE_DUST, AbilityRules.EMPOWER, castPower);
        startEmpower(player, castPower, castDuration);
        castEmpower(player);
        tellAbilityUse(player, AbilityRules.EMPOWER, castPower);
        return true;
    }

    static void startEmpower(ServerPlayer player, double power, int duration) {
        player.setAttached(EhmAttachments.EHM_EMPOWER_REMAINING, duration);
        player.setAttached(EhmAttachments.EHM_EMPOWER_BAR_MAX, duration);
        player.setAttached(EhmAttachments.EHM_EMPOWER_POWER, (float) Math.max(0.0, power));
        sendAbilityDurations(player);
    }

    static void cancelEmpower(ServerPlayer player) {
        if (!empowerActive(player)) {
            return;
        }
        clearEmpower(player, false);
        sendAbilityDurations(player);
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.empower_cancel", "You cancel Empower."));
    }

    static void clearEmpower(ServerPlayer player, boolean message) {
        boolean had = empowerActive(player);
        player.setAttached(EhmAttachments.EHM_EMPOWER_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_EMPOWER_BAR_MAX, 0);
        player.setAttached(EhmAttachments.EHM_EMPOWER_POWER, 0.0F);
        if (message && had) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.empower_end", "Empower ends."));
        }
    }

    static void tickEmpower(ServerPlayer player) {
        int remaining = remainingEmpower(player);
        if (remaining <= 0) {
            return;
        }
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            clearEmpower(player, false);
            sendAbilityDurations(player);
            return;
        }
        remaining--;
        if (remaining > 0) {
            player.setAttached(EhmAttachments.EHM_EMPOWER_REMAINING, remaining);
            return;
        }
        clearEmpower(player, true);
        sendAbilityDurations(player);
    }

    static void castEmpower(ServerPlayer player) {
        castEffect(
                player,
                SoundEvents.AMETHYST_BLOCK_CHIME,
                ParticleTypes.CRIT,
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 1.0F, 0.82F, 0.35F));
    }

    public static boolean batteryActive(ServerPlayer player) {
        return remainingBattery(player) > 0;
    }

    static int remainingBattery(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_BATTERY_REMAINING, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    static double batteryLevel(ServerPlayer player) {
        if (!batteryActive(player)) {
            return 0.0;
        }
        Float value = player.getAttachedOrElse(EhmAttachments.EHM_BATTERY_POWER, 0.0F);
        return value == null ? 0.0 : Math.max(0.0, value);
    }

    /** Regen multiplier for this player. Inactive Battery stays at 1. */
    public static double batteryRegenMultiplier(ServerPlayer player) {
        if (player == null || !batteryActive(player)) {
            return 1.0;
        }
        return AbilityRules.batteryRegenMultiplier(batteryLevel(player));
    }

    /**
     * Air use of a quartz block. A click that can place the block never reaches this.
     * A second air click cancels. The cast spends the block and mana scaled by the cast level.
     * A short pool casts the highest level that mana can pay. Below 1 mana, nothing is spent.
     * While mana is below the player's mana level it renews from a quartz block in hand,
     * or from the upper-left inventory slot when the hand is not a quartz block.
     */
    static boolean tryBattery(ServerPlayer player) {
        if (!player.getMainHandItem().is(Items.QUARTZ_BLOCK) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (batteryActive(player)) {
            cancelBattery(player);
            markHandled(player);
            return true;
        }
        if (batteryReachedLevel(player)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.battery_level", "Your mana has reached your level."));
            markHandled(player);
            return true;
        }
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount());
        double desired = abilityPower(player, AbilityRules.BATTERY, bonus);
        if (blockedByCooldownOrMana(player, AbilityRules.BATTERY, "tougher.ability.battery", "Battery")) {
            return true;
        }
        if (practiceInstead(player, AbilityRules.BATTERY, Items.QUARTZ_BLOCK, desired)) {
            return true;
        }
        double manaNow = Achievements.currentMana(player);
        double power = paidLevel(player, AbilityRules.BATTERY, desired);
        int duration = AbilityRules.batteryDurationTicks(power);
        if (power < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        spend(
                player,
                Items.QUARTZ_BLOCK,
                AbilityRules.BATTERY,
                AbilityRules.pricedManaCost(
                        AbilityRules.BATTERY, manaPriceLevel(player, AbilityRules.BATTERY), manaNow));
        startBattery(player, power, duration);
        castBattery(player);
        tellAbilityUse(player, AbilityRules.BATTERY, power);
        return true;
    }

    static void startBattery(ServerPlayer player, double power, int duration) {
        player.setAttached(EhmAttachments.EHM_BATTERY_REMAINING, duration);
        player.setAttached(EhmAttachments.EHM_BATTERY_BAR_MAX, duration);
        player.setAttached(EhmAttachments.EHM_BATTERY_POWER, (float) Math.max(0.0, power));
        sendAbilityDurations(player);
    }

    static void cancelBattery(ServerPlayer player) {
        if (!batteryActive(player)) {
            return;
        }
        clearBattery(player, false);
        sendAbilityDurations(player);
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.battery_cancel", "You cancel Battery."));
    }

    static void clearBattery(ServerPlayer player, boolean message) {
        boolean had = batteryActive(player);
        player.setAttached(EhmAttachments.EHM_BATTERY_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_BATTERY_BAR_MAX, 0);
        player.setAttached(EhmAttachments.EHM_BATTERY_POWER, 0.0F);
        if (message && had) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.battery_end", "Battery ends."));
        }
    }

    static void tickBattery(ServerPlayer player) {
        int remaining = remainingBattery(player);
        if (remaining <= 0) {
            return;
        }
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            clearBattery(player, false);
            sendAbilityDurations(player);
            return;
        }
        if (batteryReachedLevel(player)) {
            clearBattery(player, false);
            sendAbilityDurations(player);
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.battery_level", "Your mana has reached your level."));
            return;
        }
        remaining--;
        if (remaining > 0) {
            player.setAttached(EhmAttachments.EHM_BATTERY_REMAINING, remaining);
            return;
        }
        if (tryRenewBattery(player)) {
            return;
        }
        clearBattery(player, true);
        sendAbilityDurations(player);
    }

    /**
     * Continues Battery when mana is still below the player's level.
     * A quartz block in hand uses the fresh-cast rule: one spends one, and two or more spend two for +2.
     * When the hand is not a quartz block, the upper-left inventory slot spends one and adds nothing.
     * The renew spends the same scaled mana as a cast. Below 1 mana the battery ends and nothing is spent.
     * A short pool renews at the highest level that mana can pay. A renew does not start the cooldown.
     */
    static boolean tryRenewBattery(ServerPlayer player) {
        if (player == null || !player.isAlive() || Achievements.skipPlayer(player) || batteryReachedLevel(player)) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        boolean fromHand = held.is(Items.QUARTZ_BLOCK);
        ItemStack stack = fromHand ? held : batteryReserve(player);
        if (stack == null || !stack.is(Items.QUARTZ_BLOCK)) {
            return false;
        }
        int handCount = fromHand ? stack.getCount() : 0;
        int reserveCount = fromHand ? 0 : stack.getCount();
        int take = AbilityRules.batteryRenewConsumeCount(fromHand, handCount, reserveCount);
        if (take <= 0 || stack.getCount() < take) {
            return false;
        }
        return payAndStartBattery(
                player, stack, take, AbilityRules.batteryRenewBonus(fromHand, handCount), false, !fromHand);
    }

    /** Upper-left backpack cell. Empty when that slot is missing. */
    static ItemStack batteryReserve(ServerPlayer player) {
        if (player == null) {
            return ItemStack.EMPTY;
        }
        var inventory = player.getInventory();
        if (inventory.getContainerSize() <= AbilityRules.BATTERY_RESERVE_SLOT) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = inventory.getItem(AbilityRules.BATTERY_RESERVE_SLOT);
        return stack == null ? ItemStack.EMPTY : stack;
    }

    /**
     * Pays scaled mana, spends {@code take} from {@code stack}, and starts Battery.
     * The last block taken from the reserve clears that slot. Practice, a negative level,
     * and unaffordable mana spend nothing. Only an automatic start stamps the cooldown.
     */
    static boolean payAndStartBattery(
            ServerPlayer player,
            ItemStack stack,
            int take,
            int bonus,
            boolean stampCooldown,
            boolean fromReserve) {
        if (player == null || stack == null || stack.isEmpty() || take <= 0 || stack.getCount() < take) {
            return false;
        }
        double desired = abilityPower(player, AbilityRules.BATTERY, bonus);
        double manaNow = Achievements.currentMana(player);
        double price = manaPriceLevel(player, AbilityRules.BATTERY);
        double power = paidLevel(player, AbilityRules.BATTERY, desired);
        int duration = AbilityRules.batteryDurationTicks(power);
        double cost = AbilityRules.pricedManaCost(AbilityRules.BATTERY, price, manaNow);
        if (AbilityRules.practices(AbilityRules.BATTERY, power) || power < 0.0 || manaNow + 1.0e-9 < cost) {
            return false;
        }
        player.setAttached(EhmAttachments.EHM_MANA_CURRENT, Math.max(0.0, manaNow - cost));
        Achievements.sendMana(player);
        stack.shrink(take);
        if (fromReserve && stack.isEmpty()) {
            player.getInventory().setItem(AbilityRules.BATTERY_RESERVE_SLOT, ItemStack.EMPTY);
        }
        recordAbilityUse(player, AbilityRules.BATTERY);
        if (stampCooldown) {
            putLong(
                    player,
                    EhmAttachments.EHM_ABILITY_LAST_USE,
                    AbilityRules.BATTERY,
                    player.level().getServer().overworld().getGameTime());
        }
        startBattery(player, power, duration);
        castBattery(player);
        tellAbilityUse(player, AbilityRules.BATTERY, power);
        return true;
    }

    /**
     * Starts Battery from the upper-left inventory slot when mana falls under half the mana level.
     * The first sighting is not a fall. While Battery is on, a stored arm is cleared, so a cancel
     * or a failed renew does not start it again until mana rises to half and falls.
     * An armed episode retries until the cast works, mana returns to half, or the cast would only practice.
     */
    static void watchBatteryReserve(ServerPlayer player) {
        if (player == null || !player.isAlive()) {
            return;
        }
        UUID id = player.getUUID();
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            LAST_BATTERY_MANA.remove(id);
            BATTERY_RESERVE_ARM.remove(id);
            return;
        }
        double current = Achievements.currentMana(player);
        Double previous = LAST_BATTERY_MANA.put(id, current);
        if (previous == null) {
            return;
        }
        if (batteryActive(player)) {
            BATTERY_RESERVE_ARM.remove(id);
            return;
        }
        int manaLevel = Achievements.manaLevel(player);
        if (AbilityRules.fellBelowHalfMana(previous, current, manaLevel)) {
            BATTERY_RESERVE_ARM.add(id);
        }
        if (!BATTERY_RESERVE_ARM.contains(id)) {
            return;
        }
        if (!AbilityRules.belowHalfMana(current, manaLevel)) {
            BATTERY_RESERVE_ARM.remove(id);
            return;
        }
        if (startBatteryFromReserve(player)) {
            BATTERY_RESERVE_ARM.remove(id);
        }
    }

    /**
     * Automatic Battery from the reserve slot. An empty slot, a running cooldown, or unaffordable
     * mana leaves the episode armed and says nothing. A practice level ends the episode and spends nothing.
     * Returns true when the episode should stop.
     */
    static boolean startBatteryFromReserve(ServerPlayer player) {
        if (AbilityRules.practices(AbilityRules.BATTERY, abilityPower(player, AbilityRules.BATTERY, 0))) {
            return true;
        }
        ItemStack reserve = batteryReserve(player);
        if (reserve == null || !reserve.is(Items.QUARTZ_BLOCK)) {
            return false;
        }
        int take = AbilityRules.batteryReserveConsumeCount(reserve.getCount());
        if (take <= 0 || reserve.getCount() < take) {
            return false;
        }
        ServerLevel overworld = player.level().getServer().overworld();
        long now = overworld.getGameTime();
        int remaining = AbilityRules.remainingCooldownTicks(
                now,
                lastUse(player, AbilityRules.BATTERY),
                AbilityRules.cooldownTicks(
                        AbilityRules.BATTERY, Achievements.manaLevel(player), uses(player, AbilityRules.BATTERY)));
        if (remaining > 0) {
            return false;
        }
        return payAndStartBattery(player, reserve, take, 0, true, true);
    }

    /** True when a timer renew can spend a quartz block from the hand or the reserve slot. */
    static boolean batteryHoldsRenewSource(ServerPlayer player) {
        if (player == null || batteryReachedLevel(player)) {
            return false;
        }
        if (player.getMainHandItem().is(Items.QUARTZ_BLOCK)) {
            return true;
        }
        return batteryReserve(player).is(Items.QUARTZ_BLOCK);
    }

    static boolean batteryReachedLevel(ServerPlayer player) {
        if (player == null) {
            return true;
        }
        return AchievementRules.manaReachedLevel(Achievements.currentMana(player), Achievements.manaLevel(player));
    }

    static void castBattery(ServerPlayer player) {
        castEffect(
                player,
                SoundEvents.AMETHYST_BLOCK_CHIME,
                ParticleTypes.END_ROD,
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.93F, 0.95F, 0.90F));
    }

    /**
     * Right-click with an amethyst shard. The targeted living character gets the shield.
     * With none targeted, the caster does. An active shield keeps running. It does not renew.
     * One lapis lazuli in the hotbar or backpack adds +2 and is spent after the cast succeeds.
     */
    static boolean tryLapisShield(ServerPlayer player, LivingEntity clicked) {
        if (!player.getMainHandItem().is(Items.AMETHYST_SHARD) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (player.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET) != null) {
            if (outgoingLapisTicks(player) > 0) {
                markHandled(player);
                return true;
            }
            endOutgoingLapisShield(player, LAPIS_SILENT);
        }
        boolean lapisBonus = InventorySearch.hasOneMain(player, Items.LAPIS_LAZULI);
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount())
                + AbilityRules.lapisCastBonus(lapisBonus);
        double power = abilityPower(player, AbilityRules.LAPIS_SHIELD, bonus);
        LivingEntity target = lapisShieldTarget(player, clicked);
        if (shieldedByOther(target, player)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.lapis_shield_busy", "That character already has an Amethyst Shield."));
            markHandled(player);
            return true;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.LAPIS_SHIELD, "tougher.ability.lapis_shield", "Amethyst Shield")) {
            return true;
        }
        if (practiceInstead(player, AbilityRules.LAPIS_SHIELD, Items.AMETHYST_SHARD, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.LAPIS_SHIELD, power);
        int duration = AbilityRules.lapisShieldDurationTicks(castPower);
        if (castPower < AbilityRules.PRACTICE_LEVEL || duration <= 0) {
            return false;
        }
        spendCast(player, Items.AMETHYST_SHARD, AbilityRules.LAPIS_SHIELD, castPower);
        if (lapisBonus) {
            InventorySearch.consumeOneMain(player, Items.LAPIS_LAZULI);
        }
        startLapisShield(player, target, castPower, duration);
        tellAbilityUse(player, AbilityRules.LAPIS_SHIELD, castPower);
        return true;
    }

    static LivingEntity lapisShieldTarget(ServerPlayer caster, LivingEntity clicked) {
        if (isLapisTarget(clicked)) {
            return clicked;
        }
        EntityHitResult hit = raycast(caster, LAPIS_SHIELD_LOOK_RANGE);
        if (hit != null && hit.getEntity() instanceof LivingEntity living && isLapisTarget(living)) {
            return living;
        }
        return caster;
    }

    static boolean isLapisTarget(LivingEntity target) {
        return target != null && target.isAlive() && !(target instanceof ArmorStand);
    }

    static boolean shieldedByOther(LivingEntity target, ServerPlayer caster) {
        if (target == null || caster == null) {
            return false;
        }
        UUID owner = target.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER);
        if (owner == null || owner.equals(caster.getUUID())) {
            return false;
        }
        return incomingLapisTicks(target) > 0;
    }

    static void startLapisShield(ServerPlayer caster, LivingEntity target, double power, int duration) {
        long until = abilityNow(caster) + duration;
        float stored = (float) Math.max(0.0, power);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET, target.getUUID());
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET_PLAYER, target instanceof ServerPlayer);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, until);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_BAR_MAX, duration);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_POWER, stored);
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER, caster.getUUID());
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, until);
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_BAR_MAX, duration);
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_POWER, stored);
        sendAbilityDurations(caster);
        if (target instanceof ServerPlayer shielded && shielded != caster) {
            sendAbilityDurations(shielded);
        }
        spawnLapisBubble(target);
        if (target.level() instanceof ServerLevel level) {
            level.playSound(
                    null,
                    target.blockPosition(),
                    SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS,
                    0.9F,
                    1.35F);
        }
    }

    static void endOutgoingLapisShield(ServerPlayer caster, int kind) {
        if (caster == null) {
            return;
        }
        UUID targetId = caster.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET);
        if (targetId == null) {
            return;
        }
        LivingEntity target = findLiving(caster.level().getServer(), targetId);
        if (target != null && caster.getUUID().equals(target.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER))) {
            clearLapisTargetFields(target);
            if (target instanceof ServerPlayer shielded && shielded != caster) {
                sendAbilityDurations(shielded);
                if (kind != LAPIS_SILENT) {
                    tellLapis(shielded, LAPIS_EXPIRE);
                }
            }
        }
        clearLapisCasterFields(caster);
        sendAbilityDurations(caster);
        tellLapis(caster, kind);
    }

    static void endLapisShieldOn(LivingEntity target, int kind) {
        if (target == null) {
            return;
        }
        UUID casterId = target.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER);
        if (casterId == null) {
            return;
        }
        clearLapisTargetFields(target);
        boolean self = target.getUUID().equals(casterId);
        if (target instanceof ServerPlayer shielded) {
            sendAbilityDurations(shielded);
            if (!self && kind != LAPIS_SILENT) {
                tellLapis(shielded, LAPIS_EXPIRE);
            }
        }
        MinecraftServer server = target.level() instanceof ServerLevel level ? level.getServer() : null;
        ServerPlayer caster = server == null ? null : server.getPlayerList().getPlayer(casterId);
        if (caster != null && target.getUUID().equals(caster.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET))) {
            clearLapisCasterFields(caster);
            sendAbilityDurations(caster);
            tellLapis(caster, kind);
        } else if (self && target instanceof ServerPlayer shielded) {
            tellLapis(shielded, kind);
        }
    }

    static void clearLapisCasterFields(ServerPlayer caster) {
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET, null);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET_PLAYER, Boolean.FALSE);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, -1L);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_BAR_MAX, 0);
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_POWER, 0.0F);
    }

    static void clearLapisTargetFields(LivingEntity target) {
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER, null);
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, -1L);
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_BAR_MAX, 0);
        target.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_POWER, 0.0F);
    }

    static void tickLapisShield(ServerPlayer player) {
        UUID targetId = player.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET);
        if (targetId == null) {
            if (player.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER) != null && incomingLapisTicks(player) <= 0) {
                endLapisShieldOn(player, LAPIS_SILENT);
            }
            return;
        }
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            endOutgoingLapisShield(player, LAPIS_SILENT);
            return;
        }
        if (outgoingLapisTicks(player) <= 0) {
            endOutgoingLapisShield(player, LAPIS_EXPIRE);
            return;
        }
        LivingEntity target = findLiving(player.level().getServer(), targetId);
        if (target == null) {
            if (Boolean.TRUE.equals(player.getAttachedOrElse(EhmAttachments.EHM_LAPIS_SHIELD_TARGET_PLAYER, Boolean.FALSE))) {
                endOutgoingLapisShield(player, LAPIS_EXPIRE);
            }
            return;
        }
        if (!target.isAlive()) {
            endOutgoingLapisShield(player, LAPIS_SILENT);
            return;
        }
        if (abilityNow(player) % 4L == 0L) {
            spawnLapisBubble(target);
        }
    }

    /**
     * Damage left after Amethyst Shield, before helmet, armor, and health.
     * Amethyst, lapis, and each 20 seconds left pay for the points blocked. A paid block
     * also shortens the shield by 10 seconds, so 20 seconds of duration fuel takes 30
     * seconds. A short payment blocks nothing and drops the shield. A paid hit that
     * fits under the level also skips harmful effects that arrive with that hit.
     */
    public static float absorbLapisShield(LivingEntity victim, ServerLevel level, DamageSource source, float damage) {
        if (victim == null || level == null || damage < 0.0F) {
            return damage;
        }
        if (!WorldGate.isModuleActive(level, ID)) {
            releaseAmethystWard(victim);
            return damage;
        }
        UUID ownerId = victim.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER);
        if (ownerId == null) {
            releaseAmethystWard(victim);
            return damage;
        }
        if (incomingLapisTicks(victim) <= 0) {
            if (damage > 0.0F) {
                endLapisShieldOn(victim, LAPIS_SILENT);
            }
            releaseAmethystWard(victim);
            return damage;
        }
        Float stored = victim.getAttachedOrElse(EhmAttachments.EHM_LAPIS_SHIELD_POWER, 0.0F);
        float power = stored == null ? 0.0F : stored;
        MinecraftServer server = level.getServer();
        ServerPlayer caster = server == null ? null : server.getPlayerList().getPlayer(ownerId);
        if (caster == null
                || !caster.isAlive()
                || Achievements.skipPlayer(caster)
                || !victim.getUUID().equals(caster.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET))) {
            if (damage > 0.0F) {
                endLapisShieldOn(victim, LAPIS_SILENT);
            }
            releaseAmethystWard(victim);
            return damage;
        }
        if (!(damage > 0.0F)) {
            if (LapisShieldRules.blocksHarmfulEffects(damage, power)) {
                wardAmethyst(victim);
            }
            return damage;
        }
        float absorbed = LapisShieldRules.absorb(damage, power);
        if (!(absorbed > 0.0F)) {
            releaseAmethystWard(victim);
            return damage;
        }
        LapisShieldRules.Payment payment = LapisShieldRules.plan(
                absorbed,
                InventorySearch.countMain(caster, Items.AMETHYST_SHARD),
                InventorySearch.countMain(caster, Items.LAPIS_LAZULI),
                LapisShieldRules.durationMinutes(outgoingLapisTicks(caster)));
        if (payment == null || !payAmethystShield(caster, victim, payment)) {
            releaseAmethystWard(victim);
            endLapisShieldOn(victim, LAPIS_BROKE);
            return damage;
        }
        if (LapisShieldRules.blocksHarmfulEffects(damage, power)) {
            wardAmethyst(victim);
        } else {
            releaseAmethystWard(victim);
        }
        spawnLapisHit(victim);
        return LapisShieldRules.damageAfterAbsorb(damage, absorbed);
    }

    /** True while this character's harmful effects from a full block should be skipped. */
    public static boolean amethystWards(LivingEntity entity) {
        return entity != null && AMETHYST_WARD.contains(entity.getUUID());
    }

    static void wardAmethyst(LivingEntity entity) {
        if (entity != null) {
            AMETHYST_WARD.add(entity.getUUID());
        }
    }

    static void releaseAmethystWard(LivingEntity entity) {
        if (entity != null) {
            AMETHYST_WARD.remove(entity.getUUID());
        }
    }

    /**
     * Spends the planned fuels, then 10 seconds of shield time. Checks every kind
     * before taking the first, so a short kind leaves the rest.
     */
    static boolean payAmethystShield(ServerPlayer caster, LivingEntity victim, LapisShieldRules.Payment payment) {
        if (caster == null || payment == null || payment.total() <= 0) {
            return false;
        }
        if (payment.amethyst() > 0
                && InventorySearch.countMain(caster, Items.AMETHYST_SHARD) < payment.amethyst()) {
            return false;
        }
        if (payment.lapis() > 0 && InventorySearch.countMain(caster, Items.LAPIS_LAZULI) < payment.lapis()) {
            return false;
        }
        if (payment.minutes() > 0
                && LapisShieldRules.durationUnits(LapisShieldRules.durationMinutes(outgoingLapisTicks(caster)))
                        < payment.minutes()) {
            return false;
        }
        if (payment.amethyst() > 0
                && !InventorySearch.consumeMain(caster, Items.AMETHYST_SHARD, payment.amethyst())) {
            return false;
        }
        if (payment.lapis() > 0 && !InventorySearch.consumeMain(caster, Items.LAPIS_LAZULI, payment.lapis())) {
            return false;
        }
        if (!shortenLapisShield(caster, victim, LapisShieldRules.absorbDurationTicks(payment.minutes()))) {
            return false;
        }
        return true;
    }

    /**
     * Takes this many ticks off the caster and the shielded character. The fuel
     * duration units and the extra 10 seconds are one cut. No time left ends the shield.
     */
    static boolean shortenLapisShield(ServerPlayer caster, LivingEntity victim, long ticks) {
        if (caster == null || ticks <= 0L) {
            return false;
        }
        Long until = caster.getAttachedOrElse(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, -1L);
        if (until == null || until < 0L) {
            return false;
        }
        long next = until - ticks;
        long now = abilityNow(caster);
        if (ticksUntil(next, now) <= 0) {
            if (victim != null) {
                endLapisShieldOn(victim, LAPIS_EXPIRE);
            } else {
                endOutgoingLapisShield(caster, LAPIS_EXPIRE);
            }
            return true;
        }
        caster.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, next);
        if (victim != null) {
            victim.setAttached(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, next);
        }
        sendAbilityDurations(caster);
        if (victim instanceof ServerPlayer shielded && shielded != caster) {
            sendAbilityDurations(shielded);
        }
        return true;
    }

    static void spawnLapisBubble(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        double rx = target.getBbWidth() * 0.5 + 0.35;
        double ry = target.getBbHeight() * 0.5 + 0.15;
        double cx = target.getX();
        double cy = target.getY() + target.getBbHeight() * 0.5;
        double cz = target.getZ();
        double spin = (level.getGameTime() % 40L) * (Math.PI * 2.0 / 40.0);
        var purple = ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.62F, 0.36F, 0.95F);
        int points = 8;
        for (int i = 0; i < points; i++) {
            double angle = spin + (Math.PI * 2.0 * i) / points;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            level.sendParticles(purple, cx + rx * cos, cy, cz + rx * sin, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, cx + rx * cos, cy + ry * sin, cz, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    static void spawnLapisHit(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() * 0.5;
        double z = target.getZ();
        SoundEvents.AMETHYST_BLOCK.hitSound().ifPresent(sound -> level.playSound(
                null, target.blockPosition(), sound, SoundSource.PLAYERS, 0.7F, 1.6F));
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 10, 0.4, 0.45, 0.4, 0.04);
        level.sendParticles(
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.78F, 0.48F, 1.0F),
                x,
                y,
                z,
                6,
                0.35,
                0.4,
                0.35,
                0.0);
    }

    static long abilityNow(ServerPlayer player) {
        return player.level().getServer().overworld().getGameTime();
    }

    static int ticksUntil(long until, long now) {
        if (until <= now) {
            return 0;
        }
        long left = until - now;
        return left > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) left;
    }

    static int outgoingLapisTicks(ServerPlayer player) {
        if (player == null || player.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_TARGET) == null) {
            return 0;
        }
        if (player.level().getServer() == null) {
            return 0;
        }
        Long until = player.getAttachedOrElse(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, -1L);
        return ticksUntil(until == null ? -1L : until, abilityNow(player));
    }

    static int incomingLapisTicks(LivingEntity entity) {
        if (entity == null || entity.getAttached(EhmAttachments.EHM_LAPIS_SHIELD_CASTER) == null) {
            return 0;
        }
        if (!(entity.level() instanceof ServerLevel level) || level.getServer() == null) {
            return 0;
        }
        Long until = entity.getAttachedOrElse(EhmAttachments.EHM_LAPIS_SHIELD_UNTIL, -1L);
        return ticksUntil(until == null ? -1L : until, level.getServer().overworld().getGameTime());
    }

    static int lapisHudTicks(ServerPlayer player) {
        int outgoing = outgoingLapisTicks(player);
        if (outgoing > 0) {
            return outgoing;
        }
        return incomingLapisTicks(player);
    }

    static LivingEntity findLiving(MinecraftServer server, UUID id) {
        if (server == null || id == null) {
            return null;
        }
        ServerPlayer online = server.getPlayerList().getPlayer(id);
        if (online != null) {
            return online;
        }
        for (ServerLevel world : server.getAllLevels()) {
            Entity found = world.getEntity(id);
            if (found instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }

    static void tellLapis(ServerPlayer player, int kind) {
        if (player == null || kind == LAPIS_SILENT) {
            return;
        }
        if (kind == LAPIS_CANCEL) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.lapis_shield_cancel", "You cancel Amethyst Shield."));
            return;
        }
        if (kind == LAPIS_BROKE) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.lapis_shield_broke",
                    "Amethyst Shield ends. Not enough amethyst, lapis, or time."));
            return;
        }
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.lapis_shield_end", "Amethyst Shield ends."));
    }

    static void startIronHeartSparkle(ServerPlayer target) {
        ServerLevel level = (ServerLevel) target.level();
        target.setAttached(
                EhmAttachments.EHM_IRON_HEART_SPARKLE_UNTIL,
                level.getGameTime() + AbilityRules.IRON_HEART_SPARKLE_TICKS);
        spawnIronHeartSparkle(target, level);
    }

    static void tickIronHeartSparkle(ServerPlayer player) {
        Long until = player.getAttachedOrElse(EhmAttachments.EHM_IRON_HEART_SPARKLE_UNTIL, -1L);
        if (until == null || until < 0L) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        if (!player.isAlive() || until <= level.getGameTime()) {
            player.setAttached(EhmAttachments.EHM_IRON_HEART_SPARKLE_UNTIL, -1L);
            return;
        }
        spawnIronHeartSparkle(player, level);
    }

    static void spawnIronHeartSparkle(ServerPlayer target, ServerLevel level) {
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() * 0.6;
        double z = target.getZ();
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 3, 0.35, 0.45, 0.35, 0.01);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, y, z, 4, 0.3, 0.4, 0.3, 0.02);
        level.sendParticles(
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.85F, 0.9F, 0.95F),
                x,
                y,
                z,
                2,
                0.3,
                0.4,
                0.3,
                0.0);
    }

    static boolean tryMagicArrow(ServerPlayer player, LivingEntity clicked) {
        if (!player.getMainHandItem().is(Items.QUARTZ) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        boolean charcoal = InventorySearch.hasOneMain(player, Items.CHARCOAL);
        int held = player.getMainHandItem().getCount();
        int bonus = AbilityRules.charcoalArrowBonus(charcoal);
        if (held <= AbilityRules.MISSILE_STORM_HAND) {
            bonus += AbilityRules.catalystBonus(held);
        }
        double base = abilityPower(player, AbilityRules.MAGIC_ARROW, bonus);
        double power = AbilityRules.missileStormLevel(base, held);
        double range = AbilityRules.fireRange(power);
        List<LivingEntity> hostiles = missileTargets(player, clicked, range);
        if (hostiles.isEmpty()) {
            return false;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.MAGIC_ARROW, "tougher.ability.magic_arrow", "Lightning")) {
            return true;
        }
        if (AbilityRules.practices(AbilityRules.MAGIC_ARROW, power)) {
            consumeMissileArrows(player, base);
            spend(player, null, AbilityRules.MAGIC_ARROW);
            tellPractice(player, AbilityRules.MAGIC_ARROW);
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.MAGIC_ARROW, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        List<LivingEntity> paidHostiles = missileTargets(player, clicked, AbilityRules.fireRange(castPower));
        if (paidHostiles.isEmpty()) {
            return false;
        }
        hurlMissileStorm(player, castPower, paidHostiles, charcoal);
        player.level().playSound(
                null,
                player.getX(),
                player.getY(),
                player.getZ(),
                SoundEvents.LIGHTNING_BOLT_THUNDER,
                SoundSource.WEATHER,
                4.0F,
                1.0F);
        consumeMissileArrows(player, base);
        spendCast(player, null, AbilityRules.MAGIC_ARROW, castPower);
        if (charcoal) {
            InventorySearch.consumeOneMain(player, Items.CHARCOAL);
        }
        tellAbilityUse(player, AbilityRules.MAGIC_ARROW, castPower);
        return true;
    }

    static boolean trySmiteEvil(ServerPlayer player, LivingEntity clicked) {
        if (!isSmiteSword(player.getMainHandItem()) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        int bonus = 0;
        double power = abilityPower(player, AbilityRules.SMITE_EVIL, bonus);
        if (AbilityRules.practices(AbilityRules.SMITE_EVIL, power)) {
            return practiceMagicMelee(player);
        }
        if (fireTarget(player, clicked, AbilityRules.smiteRange(power)) == null) {
            return false;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.SMITE_EVIL, "tougher.ability.smite_evil", "Magic Melee")) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.SMITE_EVIL, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        LivingEntity target = fireTarget(player, clicked, AbilityRules.smiteRange(castPower));
        if (target == null) {
            return false;
        }
        spendCast(player, null, AbilityRules.SMITE_EVIL, castPower);
        Vec3 from = player.getEyePosition();
        Vec3 to = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ());
        player.attack(target);
        showGoldBeam((ServerLevel) player.level(), from, to);
        tellAbilityUse(player, AbilityRules.SMITE_EVIL, castPower);
        return true;
    }

    static boolean tryGrow(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(ItemTags.HOES)) {
            return false;
        }
        ServerLevel level = (ServerLevel) player.level();
        BlockPos origin = player.blockPosition();
        if (GrowPlants.findGrowable(level, origin, AbilityRules.GROW_RANGE).isEmpty()) {
            return false;
        }
        if (blockedByCooldownOrMana(player, AbilityRules.GROW, "tougher.ability.grow", "Let it grow")) {
            return true;
        }
        int hoeBonus = AbilityRules.growHoeBonus(heldItemId(held));
        double power = abilityPower(player, AbilityRules.GROW, hoeBonus);
        if (practiceInstead(player, AbilityRules.GROW, null, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.GROW, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        int times = Math.max(1, (int) Math.round(castPower));
        if (GrowPlants.apply(level, origin, AbilityRules.GROW_RANGE, times) <= 0) {
            return false;
        }
        return finishGrow(player, castPower);
    }

    /**
     * Double-right-click a plant: grow it by ability level stages (overflow to the
     * nearest plant within 2 blocks), and still apply the random scatter.
     */
    static boolean tryGrowFocused(ServerPlayer player, BlockPos target) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(ItemTags.HOES) || Achievements.skipPlayer(player)) {
            return false;
        }
        ServerLevel level = (ServerLevel) player.level();
        BlockPos origin = player.blockPosition();
        boolean canTarget = GrowPlants.canGrow(level, target)
                || GrowPlants.nearestGrowable(level, target, AbilityRules.GROW_RANGE, Set.of(target))
                        != null;
        boolean canScatter = !GrowPlants.findGrowable(level, origin, AbilityRules.GROW_RANGE).isEmpty();
        if (!canTarget && !canScatter) {
            return false;
        }
        if (blockedByCooldownOrMana(player, AbilityRules.GROW, "tougher.ability.grow", "Let it grow")) {
            return true;
        }
        int hoeBonus = AbilityRules.growHoeBonus(heldItemId(held));
        double power = abilityPower(player, AbilityRules.GROW, hoeBonus);
        if (practiceInstead(player, AbilityRules.GROW, null, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.GROW, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        int times = Math.max(1, (int) Math.round(castPower));
        Set<BlockPos> focused = new HashSet<>();
        int grown = GrowPlants.applyFocused(level, target, AbilityRules.GROW_RANGE, times, focused);
        grown += GrowPlants.apply(level, origin, AbilityRules.GROW_RANGE, times, focused);
        if (grown <= 0) {
            return false;
        }
        return finishGrow(player, castPower);
    }

    static boolean finishGrow(ServerPlayer player, double power) {
        spendCast(player, null, AbilityRules.GROW, power);
        castEffect(player, SoundEvents.BONE_MEAL_USE, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.COMPOSTER);
        ItemStack hoe = player.getMainHandItem();
        if (hoe.is(ItemTags.HOES) && hoe.isDamageableItem()) {
            hurtGrowHoe(player, hoe);
        }
        tellAbilityUse(player, AbilityRules.GROW, power);
        return true;
    }

    /**
     * One Unbreaking roll, same as tilling once. Skip the whole ability cost
     * when that roll would have skipped 1 durability; otherwise take all 3.
     */
    static void hurtGrowHoe(ServerPlayer player, ItemStack hoe) {
        if (!hoe.isDamageableItem() || player.hasInfiniteMaterials()) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        int useTaken = EnchantmentHelper.processDurabilityChange(level, hoe, 1);
        if (useTaken <= 0) {
            return;
        }
        applyGrowHoeDamage(player, hoe, AbilityRules.GROW_HOE_DAMAGE);
    }

    static void applyGrowHoeDamage(ServerPlayer player, ItemStack hoe, int amount) {
        if (amount <= 0) {
            return;
        }
        int newDamage = hoe.getDamageValue() + amount;
        CriteriaTriggers.ITEM_DURABILITY_CHANGED.trigger(player, hoe, newDamage);
        hoe.setDamageValue(newDamage);
        if (hoe.isBroken()) {
            Item item = hoe.getItem();
            hoe.shrink(1);
            player.onEquippedItemBroken(new ItemStack(item), EquipmentSlot.MAINHAND);
        }
    }

    static boolean tryPowerMine(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(ItemTags.PICKAXES) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (isPowerMining(player)) {
            markHandled(player);
            return true;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.POWER_MINE, "tougher.ability.power_mine", "Power mining")) {
            return true;
        }
        int bonus = AbilityRules.pickaxeBonus(heldItemId(held));
        double power = abilityPower(player, AbilityRules.POWER_MINE, bonus);
        if (practiceInstead(player, AbilityRules.POWER_MINE, null, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.POWER_MINE, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        int duration = AbilityRules.powerMineDurationTicks(castPower);
        spendCast(player, null, AbilityRules.POWER_MINE, castPower);
        player.setAttached(EhmAttachments.EHM_POWER_MINE_REMAINING, duration);
        player.setAttached(EhmAttachments.EHM_POWER_MINE_BAR_MAX, duration);
        player.setAttached(EhmAttachments.EHM_POWER_MINE_ITEM, heldItemId(held));
        sendPowerMine(player);
        sendAbilityDurations(player);
        castEffect(player, SoundEvents.AMETHYST_BLOCK_CHIME, ParticleTypes.CRIT, ParticleTypes.ELECTRIC_SPARK);
        tellAbilityUse(player, AbilityRules.POWER_MINE, castPower);
        return true;
    }

    static void tickPowerMine(ServerPlayer player) {
        if (!isPowerMining(player)) {
            return;
        }
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            stopPowerMine(player, true);
            return;
        }
        int remaining = remainingPowerMine(player) - 1;
        if (remaining > 0) {
            player.setAttached(EhmAttachments.EHM_POWER_MINE_REMAINING, remaining);
            if (remaining % 5 == 0) {
                sendPowerMine(player);
            }
            return;
        }
        stopPowerMine(player, true);
    }

    static void stopPowerMine(ServerPlayer player, boolean message) {
        boolean wasActive = isPowerMining(player);
        player.setAttached(EhmAttachments.EHM_POWER_MINE_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_POWER_MINE_BAR_MAX, 0);
        player.setAttached(EhmAttachments.EHM_POWER_MINE_ITEM, "");
        sendPowerMineInactive(player);
        sendAbilityDurations(player);
        if (message && wasActive) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.power_mine_end", "Power mining ended."));
        }
    }

    static boolean tryDetectOre(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(Items.COMPASS) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (DetectOre.targetingLodestone(player)) {
            return false;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.DETECT_ORE, "tougher.ability.detect_ore", "Detect ore")) {
            return true;
        }
        int quartzStack = InventorySearch.largestMainStack(player, Items.QUARTZ);
        int detectUses = uses(player, AbilityRules.DETECT_ORE);
        int bonus = AbilityRules.detectOreQuartzBonus(quartzStack, detectUses);
        double power = abilityPower(player, AbilityRules.DETECT_ORE, bonus);
        if (practiceInstead(player, AbilityRules.DETECT_ORE, null, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.DETECT_ORE, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        int range = AbilityRules.detectOreScanRange(castPower);
        AbilityRules.OreDeposit best = DetectOre.findBest(player, range, castPower);
        InventorySearch.consumeLargestMainStack(
                player, Items.QUARTZ, AbilityRules.detectOreQuartzConsumeCount(quartzStack, detectUses));
        spendCast(player, null, AbilityRules.DETECT_ORE, castPower);
        castEffect(player, SoundEvents.AMETHYST_BLOCK_RESONATE, ParticleTypes.ENCHANT, ParticleTypes.END_ROD);
        tellAbilityUse(player, AbilityRules.DETECT_ORE, castPower);
        if (best == null) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.detect_ore_none", "The compass finds no ore nearby."));
        } else {
            DetectOre.lookAt(player, best);
            int blocks = AbilityRules.depositDistanceBlocks(best);
            String family = AbilityRules.oreFamilyLabel(best.family());
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.detect_ore_found",
                    AbilityRules.detectOreFoundFallback(family, blocks),
                    Component.literal(family),
                    Component.literal(Integer.toString(blocks))));
        }
        return true;
    }

    static boolean trySlow(ServerPlayer player) {
        if (!player.getMainHandItem().is(Items.STRING) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (blockedByCooldownOrMana(player, AbilityRules.SLOW, "tougher.ability.slow", "Slow")) {
            return true;
        }
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount());
        double power = abilityPower(player, AbilityRules.SLOW, bonus);
        if (practiceInstead(player, AbilityRules.SLOW, Items.STRING, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.SLOW, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        spendCast(player, Items.STRING, AbilityRules.SLOW, castPower);
        SlowWeb.launch(player, castPower);
        SoundEvents.COBWEB.placeSound().ifPresent(sound -> castEffect(
                player, sound.value(), ParticleTypes.ITEM_COBWEB, ParticleTypes.WHITE_ASH));
        tellAbilityUse(player, AbilityRules.SLOW, castPower);
        return true;
    }

    /**
     * A spider eye that can be eaten is left for vanilla. Releasing that eat within the click window
     * casts. A player who cannot eat, because they are not hungry, casts on the press.
     */
    static boolean castSenseEvilUnlessEating(ServerPlayer player) {
        if (!SenseEvilUseRules.castOnPress(canEatSpiderEye(player))) {
            return false;
        }
        if (!castClick(player)) {
            return false;
        }
        return trySenseEvil(player);
    }

    /** Called when a main-hand spider eye eat is released early. A finished eat does not come here. */
    public static void onSpiderEyeReleased(ServerPlayer player, int heldTicks) {
        if (player == null) {
            return;
        }
        if (!canEatSpiderEye(player) || !SenseEvilUseRules.castOnRelease(true, heldTicks)) {
            if (canEatSpiderEye(player)) {
                CAST_CLICKS.remove(player.getUUID());
            }
            return;
        }
        if (!player.getMainHandItem().is(Items.SPIDER_EYE) || !castClick(player)) {
            return;
        }
        trySenseEvil(player);
    }

    /** One compass click names the biome and facing once the double-click window closes. */
    static void rememberCompassGlance(ServerPlayer player) {
        if (player == null || !player.getMainHandItem().is(Items.COMPASS) || DetectOre.targetingLodestone(player)) {
            return;
        }
        long tick = player.level().getGameTime();
        CompassGlance prior = COMPASS_GLANCE.get(player.getUUID());
        if (prior != null && prior.tick == tick) {
            return;
        }
        COMPASS_GLANCE.put(player.getUUID(), new CompassGlance(tick, compassPlaceMessage(player)));
    }

    static void cancelCompassGlance(ServerPlayer player) {
        if (player != null) {
            COMPASS_GLANCE.remove(player.getUUID());
        }
    }

    static void tickCompassGlance(ServerPlayer player) {
        CompassGlance glance = COMPASS_GLANCE.get(player.getUUID());
        if (glance == null || player.level().getGameTime() <= glance.tick + AbilityClickRules.DOUBLE_CLICK_TICKS) {
            return;
        }
        COMPASS_GLANCE.remove(player.getUUID(), glance);
        player.sendSystemMessage(glance.message);
    }

    static Component compassPlaceMessage(ServerPlayer player) {
        MutableComponent message = Component.translatableWithFallback(
                "tougher.message.compass_place",
                "You are in the %s facing %s.",
                Exploration.biomeName(player.level().getBiome(player.blockPosition())),
                Component.literal(CompassRules.facingName(player.getYRot())));
        if (Exploration.homeHereWouldEarn(player)) {
            message.append(" ")
                    .append(Component.translatableWithFallback(
                            "tougher.message.compass_no_residence", "No residence."));
        }
        return message;
    }

    /**
     * True on the second right-click of the same held item within half a second.
     * A second callback from the same press stays on that answer and does not cast by itself.
     */
    static boolean castClick(ServerPlayer player) {
        long tick = player.level().getGameTime();
        String itemId = heldItemId(player.getMainHandItem());
        CastArm previous = CAST_CLICKS.get(player.getUUID());
        if (previous != null && previous.tick == tick) {
            return previous.accepted;
        }
        boolean accepted = AbilityClickRules.completes(
                previous == null ? null : new AbilityClickRules.Press(previous.tick, previous.itemId), tick, itemId);
        CAST_CLICKS.put(player.getUUID(), new CastArm(tick, itemId, accepted));
        return accepted;
    }

    /** True when this press is the second half of a double-right-click for an ability in this hand. */
    static boolean abilityClick(ServerPlayer player, boolean block) {
        return holdsAbilityGesture(player, block) && castClick(player);
    }

    /**
     * A catalyst that casts from this click. A lodestone compass, a spider eye the player can eat,
     * and a sneaked tome stay with vanilla. Quartz blocks and bricks still place onto blocks.
     */
    static boolean holdsAbilityGesture(ServerPlayer player, boolean block) {
        if (player == null) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        if (held.is(Items.COMPASS) && DetectOre.targetingLodestone(player)) {
            return false;
        }
        if (held.is(Items.SPIDER_EYE) && canEatSpiderEye(player)) {
            return false;
        }
        if (player.isSecondaryUseActive() && tomeXp(held) > 0) {
            return false;
        }
        if (block && (held.is(Items.QUARTZ_BLOCK) || held.is(Items.BRICK))) {
            return false;
        }
        return held.is(ItemTags.PICKAXES)
                || held.is(Items.COMPASS)
                || held.is(Items.PAPER)
                || held.is(Items.IRON_INGOT)
                || held.is(Items.FEATHER)
                || held.is(Items.QUARTZ)
                || held.is(Items.STRING)
                || held.is(Items.SPIDER_EYE)
                || isSmiteSword(held)
                || held.is(Items.BRICK)
                || held.is(Items.DIAMOND)
                || held.is(Items.GLOWSTONE_DUST)
                || held.is(Items.QUARTZ_BLOCK)
                || held.is(Items.AMETHYST_SHARD)
                || held.is(Items.BOOK)
                || tomeXp(held) > 0;
    }

    /** Entity clicks that cast. Iron Heart only when the target is another player. */
    static boolean entityGesture(ServerPlayer player, Entity entity) {
        if (player == null) {
            return false;
        }
        ItemStack held = player.getMainHandItem();
        if (player.isSecondaryUseActive() && tomeXp(held) > 0) {
            return false;
        }
        if (held.is(Items.PAPER)
                || held.is(Items.DIAMOND)
                || held.is(Items.QUARTZ)
                || isSmiteSword(held)
                || held.is(Items.AMETHYST_SHARD)
                || held.is(Items.BOOK)
                || tomeXp(held) > 0) {
            return true;
        }
        return held.is(Items.IRON_INGOT) && entity instanceof ServerPlayer;
    }

    static boolean canEatSpiderEye(ServerPlayer player) {
        if (player == null) {
            return false;
        }
        ItemStack stack = player.getMainHandItem();
        if (stack == null || stack.isEmpty() || !stack.is(Items.SPIDER_EYE)) {
            return false;
        }
        Consumable consumable = stack.get(DataComponents.CONSUMABLE);
        return consumable != null && consumable.canConsume(player, stack);
    }

    static boolean trySenseEvil(ServerPlayer player) {
        if (!player.getMainHandItem().is(Items.SPIDER_EYE) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.SENSE_EVIL, "tougher.ability.sense_evil", "Sense Evil")) {
            return true;
        }
        int bonus = AbilityRules.catalystBonus(player.getMainHandItem().getCount());
        double power = abilityPower(player, AbilityRules.SENSE_EVIL, bonus);
        if (practiceInstead(player, AbilityRules.SENSE_EVIL, Items.SPIDER_EYE, power)) {
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.SENSE_EVIL, power);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        spendCast(player, Items.SPIDER_EYE, AbilityRules.SENSE_EVIL, castPower);
        tellAbilityUse(player, AbilityRules.SENSE_EVIL, castPower);
        player.setAttached(
                EhmAttachments.EHM_MARK_OUTLINE_UNTIL,
                abilityNow(player) + AbilityRules.senseMarkOutlineTicks(castPower));
        player.setAttached(EhmAttachments.EHM_SENSE_OUTLINE_POWER, castPower);
        SENSE_OUTLINE_VISIBLE.add(player.getUUID());
        sendAbilityDurations(player);
        WiseLessons.refreshMist(player);
        WiseLessons.outlineHostiles(player);
        tellSenseEvilArea(player);
        if (!BiomeBosses.anySpawned(player.level().getServer())) {
            startHealSparkle(player);
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.sense_evil_none", AbilityRules.senseEvilNoneFallback()));
            return true;
        }
        startCreepySparkle(player);
        Entity nearest = BiomeBosses.nearestBoss(player);
        if (nearest != null && nearest.level() == player.level()) {
            lookAt(player, nearest.getX(), nearest.getY() + nearest.getBbHeight() * 0.5, nearest.getZ());
            double distance = Math.sqrt(player.distanceToSqr(nearest));
            if (AbilityRules.senseEvilShowsDistance(distance, castPower)) {
                player.sendSystemMessage(Component.translatableWithFallback(
                        "tougher.message.sense_evil_found_near",
                        AbilityRules.senseEvilFoundNearFallback(AbilityRules.roughBlocks(distance)),
                        Component.literal(Integer.toString(AbilityRules.roughBlocks(distance)))));
                return true;
            }
        } else if (nearest != null) {
            lookAt(player, nearest.getX(), nearest.getY() + nearest.getBbHeight() * 0.5, nearest.getZ());
        }
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.sense_evil_found", AbilityRules.senseEvilFoundFallback()));
        return true;
    }

    /** Area verdict first, then the alliance line when this chunk is already full. */
    static void tellSenseEvilArea(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        BlockPos pos = player.blockPosition();
        boolean allows = BiomeBosses.areaAllowsBoss(level, pos);
        if (allows) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.sense_evil_area_risk", AbilityRules.senseEvilAreaRiskFallback()));
        } else {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.sense_evil_area_safe", AbilityRules.senseEvilAreaSafeFallback()));
        }
        if (ChunkClear.peaceful(level, pos)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.sense_evil_cleared", AbilityRules.senseEvilClearedFallback()));
        }
    }

    static void lookAt(ServerPlayer player, double x, double y, double z) {
        Vec3 eye = player.getEyePosition();
        float yaw = AbilityRules.lookYaw(x - eye.x, z - eye.z);
        float pitch = AbilityRules.lookPitch(x - eye.x, y - eye.y, z - eye.z);
        ServerLevel level = (ServerLevel) player.level();
        player.teleportTo(level, player.getX(), player.getY(), player.getZ(), Set.of(), yaw, pitch, true);
    }

    static void startCreepySparkle(ServerPlayer target) {
        ServerLevel level = (ServerLevel) target.level();
        target.setAttached(
                EhmAttachments.EHM_SENSE_SPARKLE_UNTIL, level.getGameTime() + AbilityRules.SENSE_EVIL_SPARKLE_TICKS);
        spawnCreepySparkle(target, level);
    }

    static void tickSenseSparkle(ServerPlayer player) {
        Long until = player.getAttachedOrElse(EhmAttachments.EHM_SENSE_SPARKLE_UNTIL, -1L);
        if (until == null || until < 0L) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        if (!player.isAlive() || until <= level.getGameTime()) {
            player.setAttached(EhmAttachments.EHM_SENSE_SPARKLE_UNTIL, -1L);
            return;
        }
        spawnCreepySparkle(player, level);
    }

    /** Clears the duration icon the tick the outline ends. Later ticks do not send again. */
    static void tickSenseOutlineHud(ServerPlayer player) {
        if (player == null) {
            return;
        }
        boolean active = remainingSenseOutline(player) > 0;
        if (active) {
            SENSE_OUTLINE_VISIBLE.add(player.getUUID());
            return;
        }
        if (SENSE_OUTLINE_VISIBLE.remove(player.getUUID())) {
            sendAbilityDurations(player);
        }
    }

    static int remainingSenseOutline(ServerPlayer player) {
        if (player == null || player.level().getServer() == null) {
            return 0;
        }
        Long until = player.getAttachedOrElse(EhmAttachments.EHM_MARK_OUTLINE_UNTIL, -1L);
        return SenseEvilUseRules.remainingTicks(until == null ? -1L : until, abilityNow(player));
    }

    static int senseOutlineBarMax(ServerPlayer player, int remaining) {
        Double power = player.getAttachedOrElse(EhmAttachments.EHM_SENSE_OUTLINE_POWER, 0.0);
        int duration = AbilityRules.senseMarkOutlineTicks(power == null ? 0.0 : power);
        return SenseEvilUseRules.barMax(remaining, duration);
    }

    static void spawnCreepySparkle(ServerPlayer target, ServerLevel level) {
        double x = target.getX();
        double y = target.getY() + target.getBbHeight() * 0.6;
        double z = target.getZ();
        level.sendParticles(ParticleTypes.SOUL, x, y, z, 4, 0.35, 0.5, 0.35, 0.01);
        level.sendParticles(ParticleTypes.WITCH, x, y, z, 3, 0.3, 0.4, 0.3, 0.0);
        level.sendParticles(
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.45F, 0.05F, 0.55F),
                x,
                y,
                z,
                2,
                0.3,
                0.4,
                0.3,
                0.0);
    }

    /** Ends a glow that was already running. The ability can no longer be cast. */
    static void tickPlayerLight(ServerPlayer player) {
        Long packed = player.getAttachedOrElse(EhmAttachments.EHM_LIGHT_POS, Long.MIN_VALUE);
        boolean placed = packed != null && packed != Long.MIN_VALUE;
        if (remainingPlayerLight(player) <= 0 && !placed) {
            return;
        }
        boolean tell = remainingPlayerLight(player) > 0;
        stopPlayerLight(player);
        if (tell) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.light_end", "Your light fades."));
        }
    }

    static int remainingPlayerLight(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_LIGHT_REMAINING, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    static void stopPlayerLight(ServerPlayer player) {
        player.setAttached(EhmAttachments.EHM_LIGHT_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_LIGHT_BAR_MAX, 0);
        clearPlayerLight(player);
        sendAbilityDurations(player);
    }

    public static void clearPlayerLight(ServerPlayer player) {
        if (player == null) {
            return;
        }
        Long packed = player.getAttachedOrElse(EhmAttachments.EHM_LIGHT_POS, Long.MIN_VALUE);
        String dim = player.getAttachedOrElse(EhmAttachments.EHM_LIGHT_DIM, "");
        player.setAttached(EhmAttachments.EHM_LIGHT_POS, Long.MIN_VALUE);
        player.setAttached(EhmAttachments.EHM_LIGHT_DIM, "");
        if (packed == null || packed == Long.MIN_VALUE) {
            return;
        }
        Identifier dimId = dim == null || dim.isEmpty() ? null : Identifier.tryParse(dim);
        ServerLevel level = player.level() instanceof ServerLevel current ? current : null;
        var server = player.level().getServer();
        if (dimId != null && server != null) {
            for (ServerLevel candidate : server.getAllLevels()) {
                if (candidate.dimension().identifier().equals(dimId)) {
                    level = candidate;
                    break;
                }
            }
        }
        if (level != null) {
            removeOurLight(level, BlockPos.of(packed));
        }
    }

    static void removeOurLight(ServerLevel level, BlockPos pos) {
        BlockState current = level.getBlockState(pos);
        if (!current.is(Blocks.LIGHT)) {
            return;
        }
        if (current.hasProperty(LightBlock.WATERLOGGED) && current.getValue(LightBlock.WATERLOGGED)) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 3);
        } else {
            level.removeBlock(pos, false);
        }
    }

    static void applySlow(LivingEntity target, double power, int durationTicks, ServerLevel level) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        double amount = AbilityRules.slowAmount(power, target.getMaxHealth());
        if (amount <= 0.0) {
            return;
        }
        speed.addOrUpdateTransientModifier(new AttributeModifier(
                ExtraHardModeMod.ABILITY_SLOW, -amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        target.setAttached(EhmAttachments.EHM_SLOW_UNTIL, level.getGameTime() + durationTicks);
        SLOWED.put(target.getUUID(), level.dimension().identifier());
        SlowWeb.showOn(target, level);
    }

    static void clearSlow(LivingEntity target) {
        AttributeInstance speed = target.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(ExtraHardModeMod.ABILITY_SLOW);
        }
        target.setAttached(EhmAttachments.EHM_SLOW_UNTIL, -1L);
        SLOWED.remove(target.getUUID());
        SlowWeb.clearFrom(target);
    }

    static void tickSlow(ServerLevel level) {
        if (SLOWED.isEmpty()) {
            return;
        }
        Identifier dim = level.dimension().identifier();
        long now = level.getGameTime();
        Iterator<Map.Entry<UUID, Identifier>> it = SLOWED.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Identifier> entry = it.next();
            if (!dim.equals(entry.getValue())) {
                continue;
            }
            Entity entity = level.getEntityInAnyDimension(entry.getKey());
            if (!(entity instanceof LivingEntity living) || !living.isAlive() || living.level() != level) {
                if (entity instanceof LivingEntity dead) {
                    clearSlow(dead);
                } else {
                    SlowWeb.discard(entry.getKey(), level);
                    it.remove();
                }
                continue;
            }
            Long until = living.getAttachedOrElse(EhmAttachments.EHM_SLOW_UNTIL, -1L);
            if (until == null || until < 0L || until <= now) {
                clearSlow(living);
                continue;
            }
            SlowWeb.showOn(living, level);
        }
    }

    public static int supplyBonus(ServerPlayer player, String ability) {
        ItemStack held = player.getMainHandItem();
        int bonus = AbilityRules.supplyBonus(
                ability,
                heldItemId(held),
                held.getCount(),
                false,
                InventorySearch.largestMainStack(player, Items.QUARTZ),
                InventorySearch.hasOneMain(player, Items.CHARCOAL),
                InventorySearch.hasOneMain(player, Items.PHANTOM_MEMBRANE),
                uses(player, AbilityRules.DETECT_ORE));
        if (AbilityRules.LAPIS_SHIELD.equals(ability)) {
            bonus += AbilityRules.lapisCastBonus(InventorySearch.hasOneMain(player, Items.LAPIS_LAZULI));
        }
        return bonus;
    }

    public static String meLineValue(ServerPlayer player, AbilityRules.AbilitySkill skill) {
        int bonus = supplyBonus(player, skill.id());
        double effective = abilityPower(player, skill.id(), bonus);
        if (AbilityRules.MAGIC_ARROW.equals(skill.id()) && player.getMainHandItem().is(Items.QUARTZ)) {
            effective = AbilityRules.missileStormLevel(effective, player.getMainHandItem().getCount());
        }
        return AbilityRules.powerLabel(skill.skill()) + " (" + AbilityRules.powerLabel(effective) + ")";
    }

    /** Mana level, then used abilities with skill (effective). */
    public static int sendMeReport(ServerPlayer player, Consumer<Component> send) {
        int manaLevel = Achievements.manaLevel(player);
        Component mana = Component.literal(Integer.toString(manaLevel));
        var skills = AbilityRules.playerSkills(usesMap(player));
        if (skills.isEmpty()) {
            send.accept(Component.translatableWithFallback(
                    "tougher.command.me.paragraph_empty",
                    "Mana level: %s. You have not used any mana abilities yet.",
                    mana));
            Enchanting.report(player, send);
            return 0;
        }
        var list = Component.empty();
        boolean first = true;
        for (AbilityRules.AbilitySkill skill : skills) {
            if (!first) {
                list.append("; ");
            }
            first = false;
            Component name = Component.translatableWithFallback(AbilityRules.nameKey(skill.id()), skill.name());
            list.append(Component.translatableWithFallback(
                    "tougher.command.me.line",
                    "%s: %s",
                    name,
                    Component.literal(meLineValue(player, skill))));
        }
        send.accept(Component.translatableWithFallback(
                "tougher.command.me.paragraph",
                "Mana level: %s. Your mana abilities: %s",
                mana,
                list));
        Enchanting.report(player, send);
        return skills.size();
    }

    static boolean hasItem(ServerPlayer player, net.minecraft.world.item.Item item) {
        return InventorySearch.has(player, item);
    }

    static boolean hasItem(ServerPlayer player, java.util.function.Predicate<ItemStack> match) {
        return InventorySearch.has(player, match);
    }

    static boolean consumeOne(ServerPlayer player, java.util.function.Predicate<ItemStack> match) {
        return InventorySearch.consumeOne(player, match);
    }

    public static boolean isPowerMining(ServerPlayer player) {
        return remainingPowerMine(player) > 0;
    }

    static int remainingPowerMine(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_POWER_MINE_REMAINING, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    public static void sendPowerMine(ServerPlayer player) {
        int remaining = remainingPowerMine(player);
        int max = Math.max(remaining, player.getAttachedOrElse(EhmAttachments.EHM_POWER_MINE_BAR_MAX, 0));
        ServerPlayNetworking.send(player, new ClientboundPowerMinePayload(remaining, max));
    }

    public static void sendPowerMineInactive(ServerPlayer player) {
        ServerPlayNetworking.send(player, ClientboundPowerMinePayload.INACTIVE);
    }

    static void onDeath(LivingEntity entity, net.minecraft.world.damagesource.DamageSource source) {
        if (entity instanceof ServerPlayer player) {
            if (isFlying(player)) {
                stopFlight(player, false);
            }
            if (isPowerMining(player)) {
                stopPowerMine(player, false);
            }
            stopPlayerLight(player);
            player.setAttached(EhmAttachments.EHM_IRON_HEART_LOCK, 0);
            clearIronHeartBuff(player, false);
            clearMasterBuilder(player, false);
            clearEmpower(player, false);
            clearBattery(player, false);
            endOutgoingLapisShield(player, LAPIS_SILENT);
            sendAbilityDurations(player);
        }
        endLapisShieldOn(entity, LAPIS_SILENT);
        if (SLOWED.containsKey(entity.getUUID())) {
            clearSlow(entity);
        }
    }

    static void tickFlight(ServerPlayer player) {
        if (!isFlying(player)) {
            return;
        }
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive(player.level(), ID)) {
            stopFlight(player, false);
            return;
        }
        if (AbilityRules.flightStops(player.isShiftKeyDown(), player.onGround())) {
            stopFlight(player, false);
            return;
        }
        Abilities kept = player.getAbilities();
        if (!kept.mayfly || !kept.flying) {
            Float speed = player.getAttached(EhmAttachments.EHM_FLIGHT_SPEED);
            applyFlightAbilities(player, speed == null ? AbilityRules.flightSpeed(1) : speed);
        }
        int remaining = remainingFlight(player) - 1;
        if (remaining > 0) {
            player.setAttached(EhmAttachments.EHM_FLIGHT_REMAINING, remaining);
            if (remaining % 5 == 0) {
                sendFlight(player);
            }
            return;
        }
        if (Achievements.currentMana(player) + 1.0e-9 >= AbilityRules.manaCost(AbilityRules.FLIGHT)) {
            boolean membrane = InventorySearch.hasOneMain(player, Items.PHANTOM_MEMBRANE);
            int bonus = renewCatalystBonus(player, Items.FEATHER) + AbilityRules.flightMembraneBonus(membrane);
            double desired = abilityPower(player, AbilityRules.FLIGHT, bonus);
            double power = payRenew(player, AbilityRules.FLIGHT, desired);
            if (power < AbilityRules.PRACTICE_LEVEL) {
                stopFlight(player, false);
                return;
            }
            consumeRenewCatalyst(player, Items.FEATHER);
            if (membrane) {
                InventorySearch.consumeOneMain(player, Items.PHANTOM_MEMBRANE);
            }
            recordAbilityUse(player, AbilityRules.FLIGHT);
            int extra = AbilityRules.flightDurationTicks(power);
            float speed = AbilityRules.flightSpeed(power);
            player.setAttached(EhmAttachments.EHM_FLIGHT_REMAINING, extra);
            player.setAttached(EhmAttachments.EHM_FLIGHT_BAR_MAX, extra);
            player.setAttached(EhmAttachments.EHM_FLIGHT_SPEED, speed);
            applyFlightAbilities(player, speed);
            sendFlight(player);
            sendAbilityDurations(player);
            castEffect(player, SoundEvents.PHANTOM_FLAP, ParticleTypes.CLOUD, ParticleTypes.END_ROD);
            tellAbilityUse(player, AbilityRules.FLIGHT, power);
            return;
        }
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.flight_fall", "You are out of mana and fall."));
        stopFlight(player, false);
    }

    static void startFlight(ServerPlayer player, double power) {
        int duration = AbilityRules.flightDurationTicks(power);
        player.setAttached(EhmAttachments.EHM_FLIGHT_ACTIVE, Boolean.TRUE);
        player.setAttached(EhmAttachments.EHM_FLIGHT_REMAINING, duration);
        player.setAttached(EhmAttachments.EHM_FLIGHT_BAR_MAX, duration);
        player.setAttached(EhmAttachments.EHM_FLIGHT_SAVED_SPEED, player.getAbilities().getFlyingSpeed());
        player.setAttached(EhmAttachments.EHM_FLIGHT_SPEED, AbilityRules.flightSpeed(power));
        applyFlightAbilities(player, AbilityRules.flightSpeed(power));
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, AbilityRules.flightLaunchY(motion.y), motion.z);
        player.setOnGround(false);
        ((dev.extrahardmode.mixin.EntityHurtAccess) player).tougher$markHurt();
        sendFlight(player);
        sendAbilityDurations(player);
    }

    static void stopFlight(ServerPlayer player, boolean silent) {
        if (!isFlying(player) && remainingFlight(player) <= 0) {
            sendFlightInactive(player);
            sendAbilityDurations(player);
            return;
        }
        player.setAttached(EhmAttachments.EHM_FLIGHT_ACTIVE, Boolean.FALSE);
        player.setAttached(EhmAttachments.EHM_FLIGHT_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_FLIGHT_BAR_MAX, 0);
        Abilities abilities = player.getAbilities();
        abilities.flying = false;
        if (!player.isCreative() && !player.isSpectator()) {
            abilities.mayfly = false;
        }
        Float saved = player.getAttached(EhmAttachments.EHM_FLIGHT_SAVED_SPEED);
        abilities.setFlyingSpeed(saved == null ? 0.05F : saved);
        player.onUpdateAbilities();
        putLong(
                player,
                EhmAttachments.EHM_ABILITY_LAST_USE,
                AbilityRules.FLIGHT,
                player.level().getServer().overworld().getGameTime());
        sendFlightInactive(player);
        sendAbilityDurations(player);
    }

    static void applyFlightAbilities(ServerPlayer player, float speed) {
        Abilities abilities = player.getAbilities();
        abilities.mayfly = true;
        abilities.flying = true;
        abilities.setFlyingSpeed(Math.max(0.001F, speed));
        player.onUpdateAbilities();
    }

    static void tickAbilityHint(ServerPlayer player) {
        if (Achievements.skipPlayer(player) || !WorldGate.isModuleActive((ServerLevel) player.level(), ID)) {
            return;
        }
        if (!AbilityRules.showsAbilityHints(Achievements.manaLevel(player))) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        String ability = abilityForHeld(held);
        if (ability == null) {
            return;
        }
        if (held.is(Items.FEATHER) && isFlying(player)) {
            return;
        }
        if (held.is(Items.IRON_INGOT) && remainingIronHeartBuff(player) > 0) {
            player.sendOverlayMessage(Component.translatableWithFallback(
                    "tougher.message.ability_hint_iron_heart_off",
                    "Double-right-click to cancel %s...",
                    abilityName(ability)));
            return;
        }
        if (held.is(Items.BRICK) && masterBuilderActive(player)) {
            player.sendOverlayMessage(Component.translatableWithFallback(
                    "tougher.message.ability_hint_iron_heart_off",
                    "Double-right-click to cancel %s...",
                    abilityName(ability)));
            return;
        }
        if (held.is(Items.GLOWSTONE_DUST) && empowerActive(player)) {
            player.sendOverlayMessage(Component.translatableWithFallback(
                    "tougher.message.ability_hint_iron_heart_off",
                    "Double-right-click to cancel %s...",
                    abilityName(ability)));
            return;
        }
        if (held.is(Items.QUARTZ_BLOCK) && batteryActive(player)) {
            player.sendOverlayMessage(Component.translatableWithFallback(
                    "tougher.message.ability_hint_iron_heart_off",
                    "Double-right-click to cancel %s...",
                    abilityName(ability)));
            return;
        }
        if (held.is(Items.AMETHYST_SHARD) && outgoingLapisTicks(player) > 0) {
            return;
        }
        if (!AbilityRules.hasManaToUse(ability, Achievements.currentMana(player))) {
            return;
        }
        int hoeBonus = 0;
        if (held.is(ItemTags.HOES)) {
            hoeBonus += AbilityRules.growHoeBonus(heldItemId(held));
        } else if (held.is(ItemTags.PICKAXES)) {
            if (isPowerMining(player)) {
                return;
            }
            hoeBonus += AbilityRules.pickaxeBonus(heldItemId(held));
        } else if (held.is(Items.COMPASS)) {
            hoeBonus += AbilityRules.detectOreQuartzBonus(
                    InventorySearch.largestMainStack(player, Items.QUARTZ),
                    uses(player, AbilityRules.DETECT_ORE));
        } else if (held.is(Items.QUARTZ)) {
            boolean charcoal = InventorySearch.hasOneMain(player, Items.CHARCOAL);
            int count = held.getCount();
            if (count > AbilityRules.MISSILE_STORM_HAND) {
                double base = abilityPower(
                        player, AbilityRules.MAGIC_ARROW, AbilityRules.charcoalArrowBonus(charcoal));
                hoeBonus += AbilityRules.missileStormArrowBonus(base, count);
                hoeBonus += AbilityRules.charcoalArrowBonus(charcoal);
            } else {
                hoeBonus += AbilityRules.catalystBonus(count);
                hoeBonus += AbilityRules.charcoalArrowBonus(charcoal);
            }
        } else if (held.is(Items.AMETHYST_SHARD)) {
            hoeBonus += AbilityRules.catalystBonus(held.getCount());
            hoeBonus += AbilityRules.lapisCastBonus(InventorySearch.hasOneMain(player, Items.LAPIS_LAZULI));
        } else if (held.is(Items.STRING)
                || held.is(Items.IRON_INGOT)
                || held.is(Items.BRICK)
                || held.is(Items.DIAMOND)
                || held.is(Items.GLOWSTONE_DUST)
                || held.is(Items.QUARTZ_BLOCK)
                || held.is(Items.PAPER)
                || held.is(Items.SPIDER_EYE)
                || held.is(Items.BOOK)) {
            hoeBonus += AbilityRules.catalystBonus(held.getCount());
        } else if (held.is(Items.FEATHER)) {
            hoeBonus += AbilityRules.catalystBonus(held.getCount());
            hoeBonus += AbilityRules.flightMembraneBonus(
                    InventorySearch.hasOneMain(player, Items.PHANTOM_MEMBRANE));
        }
        Component abilityName = abilityName(ability);
        if (held.is(ItemTags.HOES)) {
            if (hoeBonus > 0) {
                player.sendOverlayMessage(Component.translatableWithFallback(
                        "tougher.message.ability_hint_air_bonus",
                        "Double-right-click a plant to activate %s... (+%s)",
                        abilityName,
                        Component.literal(Integer.toString(hoeBonus))));
            } else {
                player.sendOverlayMessage(Component.translatableWithFallback(
                        "tougher.message.ability_hint_air",
                        "Double-right-click a plant to activate %s...",
                        abilityName));
            }
            return;
        }
        if (held.is(ItemTags.PICKAXES)
                || held.is(Items.COMPASS)
                || held.is(Items.PAPER)
                || held.is(Items.IRON_INGOT)
                || held.is(Items.FEATHER)
                || held.is(Items.QUARTZ)
                || held.is(Items.STRING)
                || isSmiteSword(held)
                || held.is(Items.BRICK)
                || held.is(Items.DIAMOND)
                || held.is(Items.GLOWSTONE_DUST)
                || held.is(Items.QUARTZ_BLOCK)
                || held.is(Items.AMETHYST_SHARD)
                || held.is(Items.SPIDER_EYE)
                || held.is(Items.BOOK)
                || tomeXp(held) > 0) {
            if (hoeBonus > 0) {
                player.sendOverlayMessage(Component.translatableWithFallback(
                        "tougher.message.ability_hint_right_bonus",
                        "Double-right-click to activate %s... (+%s)",
                        abilityName,
                        Component.literal(Integer.toString(hoeBonus))));
            } else {
                player.sendOverlayMessage(Component.translatableWithFallback(
                        "tougher.message.ability_hint_right",
                        "Double-right-click to activate %s...",
                        abilityName));
            }
            return;
        }
        if (hoeBonus > 0) {
            player.sendOverlayMessage(Component.translatableWithFallback(
                    "tougher.message.ability_hint_bonus",
                    "Left click to activate %s... (+%s)",
                    abilityName,
                    Component.literal(Integer.toString(hoeBonus))));
            return;
        }
        player.sendOverlayMessage(Component.translatableWithFallback(
                "tougher.message.ability_hint", "Left click to activate %s...", abilityName));
    }

    static String heldItemId(ItemStack held) {
        if (held == null || held.isEmpty()) {
            return "";
        }
        return held.typeHolder()
                .unwrapKey()
                .map(key -> key.identifier().toString())
                .orElse("");
    }

    static void castEffect(ServerPlayer player, SoundEvent sound, ParticleOptions primary, ParticleOptions secondary) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 0.8F, 1.0F);
        double x = player.getX();
        double y = player.getY() + player.getBbHeight() * 0.6;
        double z = player.getZ();
        level.sendParticles(primary, x, y, z, 8, 0.35, 0.45, 0.35, 0.02);
        if (secondary != null) {
            level.sendParticles(secondary, x, y, z, 6, 0.3, 0.4, 0.3, 0.0);
        }
    }

    static void tellAbilityUse(ServerPlayer player, String ability, double power) {
        tellAbilityUse(player, ability, power, null);
    }

    static void tellAbilityUse(ServerPlayer player, String ability, double power, Component extra) {
        payOffhandRedstone(player, ability);
        MutableComponent message = Component.translatableWithFallback(
                "tougher.message.ability_use",
                "You are using the %s ability at level %s!",
                Component.translatableWithFallback(AbilityRules.nameKey(ability), AbilityRules.nameFallback(ability)),
                Component.literal(AbilityRules.powerLabel(power)));
        if (extra != null) {
            message.append(Component.literal(" ")).append(extra);
        }
        player.sendSystemMessage(message);
    }

    /**
     * A successful cast spends offhand redstone. {@code recordAbilityUse} has already
     * counted this cast, so the price uses the count from before it. Practice does not come here.
     */
    static void payOffhandRedstone(ServerPlayer player, String ability) {
        if (player == null || ability == null) {
            return;
        }
        ItemStack off = player.getOffhandItem();
        if (off == null || !off.is(Items.REDSTONE)) {
            return;
        }
        int previous = Math.max(0, uses(player, ability) - 1);
        int take = AbilityRules.redstoneDustToConsume(previous, off.getCount());
        if (take <= 0) {
            return;
        }
        off.shrink(Math.min(take, off.getCount()));
    }

    static void consumeManaAndHeld(ServerPlayer player, net.minecraft.world.item.Item consumed) {
        tryConsumeHeld(player, consumed);
        player.setAttached(
                EhmAttachments.EHM_MANA_CURRENT,
                Math.max(0.0, Achievements.currentMana(player) - AbilityRules.MANA_COST));
        Achievements.sendMana(player);
    }

    /**
     * Fresh cast. One held catalyst is spent. Two or more spend two, which is what
     * grants the +2. Tools and weapons are not passed in.
     */
    static void tryConsumeHeld(ServerPlayer player, net.minecraft.world.item.Item consumed) {
        if (consumed == null) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.is(consumed)) {
            return;
        }
        int take = AbilityRules.catalystConsumeCount(held.getCount());
        if (take > 0) {
            held.shrink(take);
        }
    }

    /** +2 when a renew will spend one catalyst that is still in the main hand. */
    static int renewCatalystBonus(ServerPlayer player, net.minecraft.world.item.Item catalyst) {
        if (player == null || catalyst == null) {
            return 0;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.is(catalyst)) {
            return 0;
        }
        return AbilityRules.renewCatalystBonus(held.getCount());
    }

    /** Spends one held catalyst on a renew. Does nothing when that item is not in hand. */
    static void consumeRenewCatalyst(ServerPlayer player, net.minecraft.world.item.Item catalyst) {
        if (player == null || catalyst == null) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (!held.is(catalyst)) {
            return;
        }
        int take = AbilityRules.renewConsumeCount(held.getCount());
        if (take > 0) {
            held.shrink(take);
        }
    }

    public static void sendFlight(ServerPlayer player) {
        int remaining = remainingFlight(player);
        int max = Math.max(remaining, player.getAttachedOrElse(EhmAttachments.EHM_FLIGHT_BAR_MAX, 0));
        ServerPlayNetworking.send(player, new ClientboundFlightPayload(remaining, max));
    }

    public static void sendFlightInactive(ServerPlayer player) {
        ServerPlayNetworking.send(player, ClientboundFlightPayload.INACTIVE);
    }

    static void maybeSendAbilityDurations(ServerPlayer player) {
        if (shouldPushDurations(player)) {
            sendAbilityDurations(player);
        }
    }

    static boolean shouldPushDurations(ServerPlayer player) {
        int flight = remainingFlight(player);
        int mine = remainingPowerMine(player);
        int heart = remainingIronHeartBuff(player);
        int builder = remainingMasterBuilder(player);
        int empower = remainingEmpower(player);
        int battery = remainingBattery(player);
        int lapis = lapisHudTicks(player);
        int sense = remainingSenseOutline(player);
        int warn = AbilityDurationRules.WARN_TICKS;
        return inDurationWindow(flight, warn)
                || inDurationWindow(mine, warn)
                || inDurationWindow(heart, warn)
                || inDurationWindow(builder, warn)
                || inDurationWindow(empower, warn)
                || inDurationWindow(battery, warn)
                || inDurationWindow(lapis, warn)
                || inDurationWindow(sense, warn);
    }

    static boolean inDurationWindow(int remaining, int warn) {
        return remaining > 0 && (remaining <= warn || remaining % 5 == 0);
    }

    public static void sendAbilityDurations(ServerPlayer player) {
        List<ClientboundAbilityDurationsPayload.Entry> effects = new ArrayList<>();
        addDuration(
                effects,
                AbilityRules.FLIGHT,
                remainingFlight(player),
                player.getAttachedOrElse(EhmAttachments.EHM_FLIGHT_BAR_MAX, 0),
                AbilityRules.autoRenews(AbilityRules.FLIGHT)
                        && AbilityRules.hasManaToUse(AbilityRules.FLIGHT, Achievements.currentMana(player)),
                player);
        addDuration(
                effects,
                AbilityRules.POWER_MINE,
                remainingPowerMine(player),
                player.getAttachedOrElse(EhmAttachments.EHM_POWER_MINE_BAR_MAX, 0),
                false,
                player);
        int heart = remainingIronHeartBuff(player);
        if (heart > 0) {
            ServerPlayer caster = ironHeartCaster(player);
            boolean auto = AbilityRules.autoRenews(AbilityRules.IRON_HEART)
                    && AbilityRules.hasManaToUse(AbilityRules.IRON_HEART, Achievements.currentMana(caster));
            addDuration(
                    effects,
                    AbilityRules.IRON_HEART,
                    heart,
                    player.getAttachedOrElse(EhmAttachments.EHM_IRON_HEART_BAR_MAX, 0),
                    auto,
                    player);
        }
        addDuration(
                effects,
                AbilityRules.MASTER_BUILDER,
                remainingMasterBuilder(player),
                player.getAttachedOrElse(EhmAttachments.EHM_MASTER_BUILDER_BAR_MAX, 0),
                AbilityRules.autoRenews(AbilityRules.MASTER_BUILDER)
                        && AbilityRules.hasManaToUse(
                                AbilityRules.MASTER_BUILDER, Achievements.currentMana(player)),
                player);
        addDuration(
                effects,
                AbilityRules.EMPOWER,
                remainingEmpower(player),
                player.getAttachedOrElse(EhmAttachments.EHM_EMPOWER_BAR_MAX, 0),
                AbilityRules.autoRenews(AbilityRules.EMPOWER)
                        && AbilityRules.hasManaToUse(AbilityRules.EMPOWER, Achievements.currentMana(player)),
                player);
        addDuration(
                effects,
                AbilityRules.BATTERY,
                remainingBattery(player),
                player.getAttachedOrElse(EhmAttachments.EHM_BATTERY_BAR_MAX, 0),
                AbilityRules.autoRenews(AbilityRules.BATTERY) && batteryHoldsRenewSource(player),
                player);
        addDuration(
                effects,
                AbilityRules.LAPIS_SHIELD,
                lapisHudTicks(player),
                player.getAttachedOrElse(EhmAttachments.EHM_LAPIS_SHIELD_BAR_MAX, 0),
                false,
                player);
        int sense = remainingSenseOutline(player);
        addDuration(
                effects,
                AbilityRules.SENSE_EVIL,
                sense,
                senseOutlineBarMax(player, sense),
                false,
                player);
        ServerPlayNetworking.send(
                player,
                effects.isEmpty()
                        ? ClientboundAbilityDurationsPayload.INACTIVE
                        : new ClientboundAbilityDurationsPayload(effects));
    }

    static void addDuration(
            List<ClientboundAbilityDurationsPayload.Entry> effects,
            String ability,
            int remaining,
            int max,
            boolean autoContinue,
            ServerPlayer player) {
        if (remaining <= 0 || max <= 0) {
            return;
        }
        effects.add(new ClientboundAbilityDurationsPayload.Entry(
                ability, remaining, max, autoContinue, durationEffectLabel(player, ability)));
    }

    /** Stored magnitude of this cast. Flight is fly speed. The others are the stored power or health. */
    static double durationMagnitude(ServerPlayer player, String ability) {
        if (player == null || ability == null) {
            return 0.0;
        }
        if (AbilityRules.FLIGHT.equals(ability)) {
            Float speed = player.getAttachedOrElse(EhmAttachments.EHM_FLIGHT_SPEED, 0.0F);
            return speed == null ? 0.0 : speed;
        }
        if (AbilityRules.IRON_HEART.equals(ability)) {
            Float amount = player.getAttachedOrElse(EhmAttachments.EHM_IRON_HEART_AMOUNT, 0.0F);
            return amount == null ? 0.0 : amount;
        }
        if (AbilityRules.MASTER_BUILDER.equals(ability)) {
            Float power = player.getAttachedOrElse(EhmAttachments.EHM_MASTER_BUILDER_POWER, 0.0F);
            return power == null ? 0.0 : power;
        }
        if (AbilityRules.EMPOWER.equals(ability)) {
            Float power = player.getAttachedOrElse(EhmAttachments.EHM_EMPOWER_POWER, 0.0F);
            return power == null ? 0.0 : power;
        }
        if (AbilityRules.BATTERY.equals(ability)) {
            Float power = player.getAttachedOrElse(EhmAttachments.EHM_BATTERY_POWER, 0.0F);
            return power == null ? 0.0 : power;
        }
        if (AbilityRules.LAPIS_SHIELD.equals(ability)) {
            Float power = player.getAttachedOrElse(EhmAttachments.EHM_LAPIS_SHIELD_POWER, 0.0F);
            return power == null ? 0.0 : power;
        }
        if (AbilityRules.SENSE_EVIL.equals(ability)) {
            Double power = player.getAttachedOrElse(EhmAttachments.EHM_SENSE_OUTLINE_POWER, 0.0);
            return power == null ? 0.0 : power;
        }
        return 0.0;
    }

    static String durationEffectLabel(ServerPlayer player, String ability) {
        return AbilityDurationRules.effectLabel(ability, durationMagnitude(player, ability));
    }

    public static void onJoin(ServerPlayer player) {
        if (isFlying(player) && remainingFlight(player) > 0) {
            Float speed = player.getAttached(EhmAttachments.EHM_FLIGHT_SPEED);
            applyFlightAbilities(player, speed == null ? 0.05F : speed);
            sendFlight(player);
        } else if (isFlying(player)) {
            stopFlight(player, true);
        } else {
            sendFlightInactive(player);
        }
        if (isPowerMining(player)) {
            sendPowerMine(player);
        } else {
            sendPowerMineInactive(player);
        }
        if (remainingIronHeartBuff(player) > 0) {
            Float amount = player.getAttachedOrElse(EhmAttachments.EHM_IRON_HEART_AMOUNT, 0.0F);
            if (amount != null && amount > 0.0F) {
                AttributeInstance max = player.getAttribute(Attributes.MAX_HEALTH);
                if (max != null) {
                    max.addOrUpdateTransientModifier(new AttributeModifier(
                            ExtraHardModeMod.IRON_HEART, amount, AttributeModifier.Operation.ADD_VALUE));
                }
            }
        }
        sendAbilityDurations(player);
        syncStrongCastHud(player, true);
    }

    private static final Map<UUID, String> STRONG_CAST_SENT = new ConcurrentHashMap<>();

    public static void clearStrongCastHud(ServerPlayer player) {
        if (player != null) {
            STRONG_CAST_SENT.remove(player.getUUID());
        }
    }

    static void syncStrongCastHud(ServerPlayer player, boolean force) {
        List<AbilityReadyRules.HudIcon> casts = List.of();
        if (!Achievements.skipPlayer(player) && WorldGate.isModuleActive(player.level(), ID)) {
            long now = 0L;
            if (player.level().getServer() != null) {
                now = player.level().getServer().overworld().getGameTime();
            }
            Map<String, Long> lastUse = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_LAST_USE, Map.of());
            casts = AbilityReadyRules.hudIcons(
                    Achievements.manaLevel(player),
                    usesMap(player),
                    learnedSet(player),
                    0, // manaLevel already includes ready gold
                    supplyStacks(player),
                    InventorySearch.hasOneMain(player, Items.HONEY_BOTTLE),
                    now,
                    lastUse == null ? Map.of() : lastUse,
                    holdingBook(player),
                    abilityForHeld(player.getMainHandItem()),
                    activeAbilities(player),
                    empowerActive(player) ? AbilityRules.empowerCastBonus(empowerLevel(player)) : 0.0,
                    levelOffset(player),
                    offhandRedstoneCount(player));
        }
        String key = hudIconKey(casts);
        if (!force && key.equals(STRONG_CAST_SENT.get(player.getUUID()))) {
            return;
        }
        STRONG_CAST_SENT.put(player.getUUID(), key);
        List<ClientboundAbilityReadyPayload.Entry> entries = new ArrayList<>();
        for (AbilityReadyRules.HudIcon icon : casts) {
            int size = AbilityReadyRules.hudIconPixels(icon.level(), true);
            int level = AbilityReadyRules.hudLevelNumber(icon.level());
            if (size <= 0) {
                continue;
            }
            entries.add(new ClientboundAbilityReadyPayload.Entry(
                    icon.ability(), size, level, icon.learned(), icon.cooldownSeconds(), (float) icon.level()));
        }
        ServerPlayNetworking.send(
                player,
                entries.isEmpty() ? ClientboundAbilityReadyPayload.EMPTY : new ClientboundAbilityReadyPayload(entries));
    }

    static boolean holdingBook(ServerPlayer player) {
        return AbilityReadyRules.isBook(heldItemId(player.getMainHandItem()))
                || AbilityReadyRules.isBook(heldItemId(player.getOffhandItem()));
    }

    static java.util.Set<String> activeAbilities(ServerPlayer player) {
        java.util.Set<String> active = new java.util.HashSet<>();
        if (remainingFlight(player) > 0) {
            active.add(AbilityRules.FLIGHT);
        }
        if (remainingPowerMine(player) > 0) {
            active.add(AbilityRules.POWER_MINE);
        }
        if (remainingIronHeartBuff(player) > 0) {
            active.add(AbilityRules.IRON_HEART);
        }
        if (remainingMasterBuilder(player) > 0) {
            active.add(AbilityRules.MASTER_BUILDER);
        }
        if (remainingEmpower(player) > 0) {
            active.add(AbilityRules.EMPOWER);
        }
        if (remainingBattery(player) > 0) {
            active.add(AbilityRules.BATTERY);
        }
        if (lapisHudTicks(player) > 0) {
            active.add(AbilityRules.LAPIS_SHIELD);
        }
        if (remainingSenseOutline(player) > 0) {
            active.add(AbilityRules.SENSE_EVIL);
        }
        return active;
    }

    static String hudIconKey(List<AbilityReadyRules.HudIcon> icons) {
        StringBuilder key = new StringBuilder();
        for (AbilityReadyRules.HudIcon icon : icons) {
            key.append(icon.ability())
                    .append(':')
                    .append(AbilityReadyRules.hudIconPixels(icon.level(), true))
                    .append(':')
                    .append(AbilityReadyRules.hudLevelNumber(icon.level()))
                    .append(':')
                    .append(Math.round(icon.level() * 1000.0))
                    .append(':')
                    .append(icon.learned())
                    .append(':')
                    .append(icon.cooldownSeconds())
                    .append(';');
        }
        return key.toString();
    }

    static List<AbilityReadyRules.SupplyStack> supplyStacks(ServerPlayer player) {
        List<AbilityReadyRules.SupplyStack> stacks = new ArrayList<>();
        var inventory = player.getInventory();
        int main = Math.min(AbilityRules.MAIN_INVENTORY_SLOTS, inventory.getContainerSize());
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            collectSupply(inventory.getItem(slot), stacks, false, slot < main);
        }
        return stacks;
    }

    /**
     * Nether quartz, charcoal, phantom membranes, and lapis lazuli count only in the hotbar or backpack.
     * Any of those in a bundle, worn as armor, or held in the offhand is left out.
     * Other supplies still count from the whole inventory, including bundles.
     */
    static void collectSupply(
            ItemStack stack,
            List<AbilityReadyRules.SupplyStack> out,
            boolean insideBundle,
            boolean mainInventory) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        String id = heldItemId(stack);
        boolean mainOnly = AbilityReadyRules.QUARTZ_ID.equals(id)
                || AbilityRules.CHARCOAL_ID.equals(id)
                || AbilityRules.PHANTOM_MEMBRANE_ID.equals(id)
                || AbilityRules.LAPIS_LAZULI_ID.equals(id);
        if (!id.isEmpty()
                && AbilityReadyRules.countsForAbilitySupply(id, insideBundle)
                && (!mainOnly || (mainInventory && !insideBundle))) {
            out.add(new AbilityReadyRules.SupplyStack(id, stack.getCount()));
        }
        BundleContents contents = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (contents == null || contents.isEmpty()) {
            return;
        }
        for (ItemStackTemplate template : contents.items()) {
            collectSupply(template.create(), out, true, mainInventory);
        }
    }

    static boolean isFlying(ServerPlayer player) {
        return Boolean.TRUE.equals(player.getAttachedOrElse(EhmAttachments.EHM_FLIGHT_ACTIVE, Boolean.FALSE));
    }

    static int remainingFlight(ServerPlayer player) {
        Integer value = player.getAttachedOrElse(EhmAttachments.EHM_FLIGHT_REMAINING, 0);
        return value == null ? 0 : Math.max(0, value);
    }

    /**
     * A plain book at experience level 7 or higher. One book makes one tome. Two or more
     * add +2, and each further book makes another tome, up to four tomes from five books.
     * The saved experience is split across those tomes. Above level 30 only the excess is
     * banked and the player returns to level 30. At level 30 or below, all experience is
     * banked and the player returns to 0.
     */
    static boolean tryWriteTome(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(Items.BOOK) || Achievements.skipPlayer(player)) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        if (!TomeRules.canWrite(player.experienceLevel)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.tome_level", "You must be at least experience level 7."));
            markHandled(player);
            return true;
        }
        int heldCount = held.getCount();
        int bonus = AbilityRules.catalystBonus(heldCount);
        double power = abilityPower(player, AbilityRules.WRITE_TOME, bonus);
        int visible = TomeRules.totalXp(player.experienceLevel, player.experienceProgress);
        int keptLevel = TomeRules.levelAfterWrite(player.experienceLevel);
        int saved = TomeRules.share(TomeRules.bankedXp(player.experienceLevel, visible), power);
        int[] parts = TomeRules.split(saved, TomeRules.tomeCount(heldCount));
        if (AbilityRules.writeTomeRefuses(saved, parts.length, power)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.tome_empty", "That would save no experience."));
            markHandled(player);
            return true;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.WRITE_TOME, "tougher.ability.write_tome", "Write Tome of the Wise")) {
            return true;
        }
        if (AbilityRules.practices(AbilityRules.WRITE_TOME, power)) {
            held.shrink(TomeRules.booksConsumed(heldCount));
            spend(player, null, AbilityRules.WRITE_TOME);
            tellPractice(player, AbilityRules.WRITE_TOME);
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.WRITE_TOME, power);
        int castSaved = TomeRules.share(TomeRules.bankedXp(player.experienceLevel, visible), castPower);
        int[] castParts = TomeRules.split(castSaved, TomeRules.tomeCount(heldCount));
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        if (AbilityRules.writeTomeRefuses(castSaved, castParts.length, castPower)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.tome_empty", "That would save no experience."));
            markHandled(player);
            return true;
        }
        String author = player.getScoreboardName();
        held.shrink(TomeRules.booksConsumed(heldCount));
        spendCast(player, null, AbilityRules.WRITE_TOME, castPower);
        int written = 0;
        for (int part : castParts) {
            if (part <= 0) {
                continue;
            }
            giveTome(player, writtenTome(author, part));
            written++;
        }
        dropToKeptLevel(player, keptLevel);
        castTome(player);
        tellAbilityUse(player, AbilityRules.WRITE_TOME, castPower);
        if (written <= 1) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.tome_write",
                    "The tome holds %s experience.",
                    Component.literal(Integer.toString(castSaved))));
        } else {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.tome_write_many",
                    "The tomes hold %s experience.",
                    Component.literal(TomeRules.amountList(castParts))));
        }
        return true;
    }

    /**
     * A written book that stores experience. A real read spends the tome and mana scaled
     * by the level cast, and grants 80% of the stored experience, plus 2% per ability level.
     * Sneak opens the book instead.
     */
    static boolean tryReadTome(ServerPlayer player) {
        ItemStack held = player.getMainHandItem();
        int saved = tomeXp(held);
        if (saved <= 0 || Achievements.skipPlayer(player) || player.isSecondaryUseActive()) {
            return false;
        }
        if (alreadyHandled(player, (ServerLevel) player.level())) {
            return true;
        }
        double power = abilityPower(player, AbilityRules.READ_TOME, 0);
        int grant = TomeRules.share(saved, power);
        if (!AbilityRules.practices(AbilityRules.READ_TOME, power) && grant <= 0) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.tome_small",
                    "That tome's experience is too small to read at this level."));
            markHandled(player);
            return true;
        }
        if (blockedByCooldownOrMana(
                player, AbilityRules.READ_TOME, "tougher.ability.read_tome", "Read Tome of the Wise")) {
            return true;
        }
        if (AbilityRules.practices(AbilityRules.READ_TOME, power)) {
            spend(player, null, AbilityRules.READ_TOME);
            tellPractice(player, AbilityRules.READ_TOME);
            return true;
        }
        double castPower = paidLevel(player, AbilityRules.READ_TOME, power);
        int castGrant = TomeRules.share(saved, castPower);
        if (castPower < AbilityRules.PRACTICE_LEVEL) {
            return false;
        }
        if (castGrant <= 0) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.tome_small",
                    "That tome's experience is too small to read at this level."));
            markHandled(player);
            return true;
        }
        held.shrink(1);
        spendCast(player, null, AbilityRules.READ_TOME, castPower);
        player.giveExperiencePoints(castGrant);
        castTome(player);
        tellAbilityUse(player, AbilityRules.READ_TOME, castPower);
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.tome_read",
                "The tome grants %s experience.",
                Component.literal(Integer.toString(castGrant))));
        return true;
    }

    static ItemStack writtenTome(String author, int xp) {
        String who = TomeRules.authorName(author);
        ItemStack stack = new ItemStack(Items.WRITTEN_BOOK);
        Component page = Component.literal(TomeRules.note(who, xp));
        stack.set(
                DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(
                        Filterable.passThrough(TomeRules.TITLE),
                        who,
                        0,
                        java.util.List.of(Filterable.passThrough(page)),
                        true));
        CompoundTag tag = new CompoundTag();
        tag.putInt(TomeRules.XP_KEY, Math.max(0, xp));
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
        stack.set(DataComponents.LORE, new ItemLore(java.util.List.of(page)));
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(TomeRules.TITLE));
        return stack;
    }

    static int tomeXp(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !stack.is(Items.WRITTEN_BOOK)) {
            return 0;
        }
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) {
            return 0;
        }
        return Math.max(0, data.copyTag().getIntOr(TomeRules.XP_KEY, 0));
    }

    /** Leaves the player at exactly {@code keptLevel} with an empty bar. */
    static void dropToKeptLevel(ServerPlayer player, int keptLevel) {
        int target = Math.max(0, keptLevel);
        int kept = TomeRules.xpToReachLevel(target);
        int visible = TomeRules.totalXp(player.experienceLevel, player.experienceProgress);
        int excess = Math.max(0, visible - kept);
        if (excess > 0) {
            player.giveExperiencePoints(-excess);
        }
        int after = TomeRules.totalXp(player.experienceLevel, player.experienceProgress);
        if (player.experienceLevel != target || player.experienceProgress != 0.0F || after != kept) {
            player.totalExperience = Math.max(0, player.totalExperience - (after - kept));
            player.setExperienceLevels(target);
            player.setExperiencePoints(0);
        }
    }

    static void giveTome(ServerPlayer player, ItemStack stack) {
        if (!player.addItem(stack)) {
            ItemEntity dropped = player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
            if (dropped != null) {
                dropped.setNoPickUpDelay();
            }
        }
    }

    static void castTome(ServerPlayer player) {
        castEffect(
                player,
                SoundEvents.ENCHANTMENT_TABLE_USE,
                ParticleTypes.ENCHANT,
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 0.55F, 0.35F, 0.85F));
    }

    public static boolean isSmiteSword(ItemStack stack) {
        return AbilityRules.isSmiteSword(heldItemId(stack));
    }

    static String abilityForHeld(ItemStack held) {
        if (held == null || held.isEmpty()) {
            return null;
        }
        if (held.is(Items.FEATHER)) {
            return AbilityRules.FLIGHT;
        }
        if (held.is(Items.PAPER)) {
            return AbilityRules.HEAL;
        }
        if (held.is(Items.IRON_INGOT)) {
            return AbilityRules.IRON_HEART;
        }
        if (held.is(Items.QUARTZ)) {
            return AbilityRules.MAGIC_ARROW;
        }
        if (held.is(ItemTags.HOES)) {
            return AbilityRules.GROW;
        }
        if (held.is(ItemTags.PICKAXES)) {
            return AbilityRules.POWER_MINE;
        }
        if (held.is(Items.COMPASS)) {
            return AbilityRules.DETECT_ORE;
        }
        if (held.is(Items.STRING)) {
            return AbilityRules.SLOW;
        }
        if (held.is(Items.SPIDER_EYE)) {
            return AbilityRules.SENSE_EVIL;
        }
        if (isSmiteSword(held)) {
            return AbilityRules.SMITE_EVIL;
        }
        if (held.is(Items.BRICK)) {
            return AbilityRules.MASTER_BUILDER;
        }
        if (held.is(Items.DIAMOND)) {
            return AbilityRules.RESTORE_LIFE;
        }
        if (held.is(Items.GLOWSTONE_DUST)) {
            return AbilityRules.EMPOWER;
        }
        if (held.is(Items.QUARTZ_BLOCK)) {
            return AbilityRules.BATTERY;
        }
        if (held.is(Items.AMETHYST_SHARD)) {
            return AbilityRules.LAPIS_SHIELD;
        }
        if (held.is(Items.BOOK)) {
            return AbilityRules.WRITE_TOME;
        }
        if (tomeXp(held) > 0) {
            return AbilityRules.READ_TOME;
        }
        return null;
    }

    static Component abilityName(String ability) {
        return Component.translatableWithFallback(AbilityRules.nameKey(ability), AbilityRules.nameFallback(ability));
    }

    static boolean blockedByCooldownOrMana(ServerPlayer player, String ability, String nameKey, String fallback) {
        return blockedByCooldownOrMana(player, ability, nameKey, fallback, false);
    }

    static boolean blockedByCooldownOrMana(
            ServerPlayer player, String ability, String nameKey, String fallback, boolean honeyHeal) {
        tickGoldWear(player);
        ServerLevel overworld = player.level().getServer().overworld();
        long now = overworld.getGameTime();
        int remaining = AbilityRules.remainingCooldownTicks(
                now,
                lastUse(player, ability),
                AbilityRules.cooldownTicks(ability, Achievements.manaLevel(player), uses(player, ability)));
        if (remaining > 0) {
            Component name = Component.translatableWithFallback(nameKey, fallback);
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.ability_cooldown",
                    "%s is ready in %s.",
                    name,
                    AbilityRules.cooldownLabel(remaining)));
            markHandled(player);
            return true;
        }
        boolean enoughMana = AbilityRules.HEAL.equals(ability)
                ? AbilityRules.hasManaToHeal(Achievements.currentMana(player), honeyHeal)
                : AbilityRules.hasManaToUse(ability, Achievements.currentMana(player));
        if (!enoughMana) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.ability_no_mana", "You need mana to do that."));
            markHandled(player);
            return true;
        }
        return false;
    }

    static void tellPractice(ServerPlayer player, String ability) {
        Component name = abilityName(ability);
        int left = AbilityRules.practicesUntilUnbuffed(ability, uses(player, ability), levelOffset(player));
        if (left <= 0) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.ability_practice_ready",
                    "You practice the %s ability... You can use it with no buffs.",
                    name));
            return;
        }
        if (left == 1) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.ability_practice_one",
                    "You practice the %s ability... 1 practice until you can use it with no buffs.",
                    name));
            return;
        }
        player.sendSystemMessage(Component.translatableWithFallback(
                "tougher.message.ability_practice",
                "You practice the %s ability... %s practices until you can use it with no buffs.",
                name,
                Integer.toString(left)));
    }

    /** Spends mana and focus, starts the cooldown, and gains one use when the level is too low to take effect. */
    static boolean practiceInstead(
            ServerPlayer player, String ability, net.minecraft.world.item.Item consumed, double power) {
        if (!AbilityRules.practices(ability, power)) {
            return false;
        }
        spend(player, consumed, ability, AbilityRules.practiceManaCost(ability));
        tellPractice(player, ability);
        return true;
    }

    /**
     * Below level 1, Magic Melee practices without a target. It spends one mana and
     * the standard cooldown. A learned cast still costs a quarter mana and has no cooldown.
     */
    static boolean practiceMagicMelee(ServerPlayer player) {
        String ability = AbilityRules.SMITE_EVIL;
        ServerLevel overworld = player.level().getServer().overworld();
        long now = overworld.getGameTime();
        int cooldown = AbilityRules.cooldownTicks(Achievements.manaLevel(player), uses(player, ability));
        int remaining = AbilityRules.remainingCooldownTicks(now, lastUse(player, ability), cooldown);
        if (remaining > 0) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.ability_cooldown",
                    "%s is ready in %s.",
                    abilityName(ability),
                    AbilityRules.cooldownLabel(remaining)));
            markHandled(player);
            return true;
        }
        if (Achievements.currentMana(player) < AbilityRules.practiceManaCost(ability)) {
            player.sendSystemMessage(Component.translatableWithFallback(
                    "tougher.message.ability_no_mana", "You need mana to do that."));
            markHandled(player);
            return true;
        }
        spend(player, null, ability, AbilityRules.practiceManaCost(ability));
        tellPractice(player, ability);
        return true;
    }

    /** Skill plus the world offset. Empower, redstone, and focus bonuses are not included. */
    static double manaPriceLevel(ServerPlayer player, String ability) {
        return AbilityRules.power(ability, uses(player, ability), 0, levelOffset(player), 0);
    }

    /**
     * Effect level after a short mana pool. Bonuses stay on the effect.
     * The price uses {@link #manaPriceLevel}. A practice effect is left unchanged.
     */
    static double paidLevel(ServerPlayer player, String ability, double effect) {
        if (player == null || AbilityRules.practices(ability, effect)) {
            return effect;
        }
        return AbilityRules.castEffect(
                manaPriceLevel(player, ability),
                effect,
                AbilityRules.manaCost(ability),
                Achievements.currentMana(player));
    }

    /**
     * Spends the mana for the unbuffed price, records the use, and starts the cooldown.
     * {@code level} is the effect. A practice effect spends the practice cost.
     */
    static void spendCast(ServerPlayer player, net.minecraft.world.item.Item consumed, String ability, double level) {
        if (AbilityRules.practices(ability, level)) {
            spend(player, consumed, ability, AbilityRules.practiceManaCost(ability));
            return;
        }
        double mana = Achievements.currentMana(player);
        spend(player, consumed, ability, AbilityRules.pricedManaCost(ability, manaPriceLevel(player, ability), mana));
    }

    /**
     * Pays a renewal at the price level mana can buy and returns the effect level.
     * Bonuses stay on the effect. Negative when the renewal should end. Practice does not renew.
     */
    static double payRenew(ServerPlayer player, String ability, double desired) {
        if (player == null || AbilityRules.practices(ability, desired)) {
            return -1.0;
        }
        double mana = Achievements.currentMana(player);
        double price = manaPriceLevel(player, ability);
        double effect = AbilityRules.castEffect(price, desired, AbilityRules.manaCost(ability), mana);
        if (effect < AbilityRules.PRACTICE_LEVEL) {
            return -1.0;
        }
        double cost = AbilityRules.pricedManaCost(ability, price, mana);
        if (mana + 1.0e-9 < cost) {
            return -1.0;
        }
        player.setAttached(EhmAttachments.EHM_MANA_CURRENT, Math.max(0.0, mana - cost));
        Achievements.sendMana(player);
        return effect;
    }

    static void spend(ServerPlayer player, net.minecraft.world.item.Item consumed, String ability) {
        spend(player, consumed, ability, AbilityRules.manaCost(ability));
    }

    static void spend(
            ServerPlayer player, net.minecraft.world.item.Item consumed, String ability, double cost) {
        tryConsumeHeld(player, consumed);
        double current = Math.max(0.0, Achievements.currentMana(player) - cost);
        player.setAttached(EhmAttachments.EHM_MANA_CURRENT, current);
        Achievements.sendMana(player);
        recordAbilityUse(player, ability);
        putLong(
                player,
                EhmAttachments.EHM_ABILITY_LAST_USE,
                ability,
                player.level().getServer().overworld().getGameTime());
        markHandled(player);
    }

    static void consumeMissileArrows(ServerPlayer player, double baseLevel) {
        ItemStack held = player.getMainHandItem();
        if (!held.is(Items.QUARTZ)) {
            return;
        }
        int take = AbilityRules.missileStormArrowsToConsume(baseLevel, held.getCount());
        if (take > 0) {
            held.shrink(Math.min(take, held.getCount()));
        }
    }

    static void hurlMissileStorm(ServerPlayer player, double power, List<LivingEntity> hostiles, boolean burn) {
        int shots = AbilityRules.projectileDamage(power);
        if (shots <= 0 || hostiles == null || hostiles.isEmpty()) {
            return;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double[] health = new double[hostiles.size()];
        double[] aim = new double[hostiles.size()];
        for (int i = 0; i < hostiles.size(); i++) {
            LivingEntity living = hostiles.get(i);
            health[i] = living.getHealth();
            aim[i] = aimScore(eye, look, living);
        }
        int[] plan = AbilityRules.assignMissileShots(shots, shots, health, aim);
        int damage = AbilityRules.projectileDamage(power);
        int burnSeconds = burn ? AbilityRules.projectileBurnSeconds(power) : 0;
        for (int shot = 0; shot < plan.length; shot++) {
            int index = plan[shot];
            if (index < 0 || index >= hostiles.size()) {
                continue;
            }
            strikeLightning(player, hostiles.get(index), damage, burnSeconds, shot);
        }
    }

    /** Magic damage, then a bolt from the caster to that target. Every player in the level is sent the bolt. */
    static void strikeLightning(ServerPlayer player, LivingEntity target, int damage, int burnSeconds, int salt) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 from = player.getEyePosition();
        Vec3 to = new Vec3(target.getX(), target.getY() + target.getBbHeight() * 0.55, target.getZ());
        showLightning(level, from, to, salt * 31 + target.getId());
        if (target.isAlive() && damage > 0) {
            target.setInvulnerableTime(0);
            target.hurtServer(level, level.damageSources().indirectMagic(player, player), damage);
        }
        if (burnSeconds > 0 && target.isAlive()) {
            target.igniteForSeconds(burnSeconds);
        }
        level.playSound(
                null, to.x, to.y, to.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.WEATHER, 1.0F, 1.0F);
    }

    /** A straight gold beam from the caster to that target. Every player in the level is sent it. */
    static void showGoldBeam(ServerLevel level, Vec3 from, Vec3 to) {
        double[][] points = GoldBeamRules.points(from.x, from.y, from.z, to.x, to.y, to.z);
        DustParticleOptions gold = new DustParticleOptions(GoldBeamRules.COLOR, GoldBeamRules.SCALE);
        for (int i = 0; i < points.length; i++) {
            broadcastParticle(level, gold, points[i][0], points[i][1], points[i][2]);
            if ((i & 1) == 0) {
                broadcastParticle(level, ParticleTypes.END_ROD, points[i][0], points[i][1], points[i][2]);
            }
        }
        double[] end = points[points.length - 1];
        broadcastParticle(level, gold, end[0], end[1], end[2]);
        broadcastParticle(level, ParticleTypes.END_ROD, end[0], end[1], end[2]);
    }

    static void showLightning(ServerLevel level, Vec3 from, Vec3 to, int salt) {
        double[][] points = LightningBoltRules.points(from.x, from.y, from.z, to.x, to.y, to.z, salt);
        for (int i = 0; i < points.length; i++) {
            broadcastParticle(level, ParticleTypes.ELECTRIC_SPARK, points[i][0], points[i][1], points[i][2]);
            if ((i & 1) == 0) {
                broadcastParticle(level, ParticleTypes.END_ROD, points[i][0], points[i][1], points[i][2]);
            }
        }
        double[] end = points[points.length - 1];
        broadcastParticle(level, ParticleTypes.ELECTRIC_SPARK, end[0], end[1], end[2]);
        broadcastParticle(level, ParticleTypes.END_ROD, end[0], end[1], end[2]);
    }

    /** Sends one particle to every player in this level, including players far from the bolt. */
    static void broadcastParticle(ServerLevel level, ParticleOptions particle, double x, double y, double z) {
        ClientboundLevelParticlesPacket packet = new ClientboundLevelParticlesPacket(
                particle, true, true, x, y, z, 0.0F, 0.0F, 0.0F, 0.0F, 1);
        for (ServerPlayer viewer : level.players()) {
            viewer.connection.send(packet);
        }
    }

    static List<LivingEntity> missileTargets(ServerPlayer caster, LivingEntity clicked, double range) {
        if (range <= 0.0) {
            return List.of();
        }
        ServerLevel level = (ServerLevel) caster.level();
        Vec3 eye = caster.getEyePosition();
        AABB box = caster.getBoundingBox().inflate(range);
        List<LivingEntity> found = new ArrayList<>(level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                living -> isMissileTarget(caster, living) && eye.distanceTo(living.getEyePosition()) <= range));
        if (clicked != null
                && isMissileTarget(caster, clicked)
                && eye.distanceTo(clicked.getEyePosition()) <= range
                && !found.contains(clicked)) {
            found.add(clicked);
        }
        return found;
    }

    static boolean isMissileTarget(ServerPlayer caster, LivingEntity target) {
        return target != caster && target.isAlive() && target instanceof Enemy && !(target instanceof Player);
    }

    /** Perpendicular distance from the look ray. Creatures behind the caster sort last. */
    static double aimScore(Vec3 start, Vec3 look, LivingEntity target) {
        Vec3 eye = target.getEyePosition();
        double dx = eye.x - start.x;
        double dy = eye.y - start.y;
        double dz = eye.z - start.z;
        double lookLen = look.length();
        if (lookLen < 1.0e-6) {
            return dx * dx + dy * dy + dz * dz;
        }
        double lx = look.x / lookLen;
        double ly = look.y / lookLen;
        double lz = look.z / lookLen;
        double t = dx * lx + dy * ly + dz * lz;
        double offx = dx - lx * t;
        double offy = dy - ly * t;
        double offz = dz - lz * t;
        double off = offx * offx + offy * offy + offz * offz;
        return t < 0.0 ? off + 1_000_000.0 : off;
    }

    static void tagSeeker(Entity bolt, double power, LivingEntity target, int burnSeconds) {
        bolt.setAttached(EhmAttachments.EHM_FIREBOLT_POWER, AbilityRules.projectileDamage(power));
        bolt.setAttached(EhmAttachments.EHM_FIREBOLT_BURN, Math.max(0, burnSeconds));
        if (target != null) {
            bolt.setAttached(EhmAttachments.EHM_FIREBOLT_TARGET, target.getUUID());
        }
    }

    public static void steerSeeker(Entity bolt) {
        Integer power = bolt.getAttached(EhmAttachments.EHM_FIREBOLT_POWER);
        if (power == null || !(bolt.level() instanceof ServerLevel level)) {
            return;
        }
        UUID id = bolt.getAttached(EhmAttachments.EHM_FIREBOLT_TARGET);
        if (id == null) {
            return;
        }
        Entity entity = level.getEntity(id);
        if (!(entity instanceof LivingEntity living) || !living.isAlive()) {
            return;
        }
        Vec3 pos = bolt.position();
        Vec3 motion = bolt.getDeltaMovement();
        Vec3 aim = living.getEyePosition();
        double[] next = AbilityRules.seekDelta(
                pos.x,
                pos.y,
                pos.z,
                motion.x,
                motion.y,
                motion.z,
                aim.x,
                aim.y,
                aim.z,
                AbilityRules.FIRE_BOLT_HOMING);
        bolt.setDeltaMovement(next[0], next[1], next[2]);
    }

    static ServerPlayer healTarget(ServerPlayer caster, LivingEntity clicked, double range) {
        if (clicked instanceof ServerPlayer player && isHealable(caster, player, range)) {
            return player;
        }
        EntityHitResult hit = raycast(caster, range);
        if (hit != null && hit.getEntity() instanceof ServerPlayer player && isHealable(caster, player, range)) {
            return player;
        }
        if (isSelfHealable(caster)) {
            return caster;
        }
        return null;
    }

    static ServerPlayer ironHeartTarget(ServerPlayer caster, LivingEntity clicked, double range) {
        if (clicked instanceof ServerPlayer player && isIronHeartable(caster, player, range)) {
            return player;
        }
        EntityHitResult hit = raycast(caster, range);
        if (hit != null && hit.getEntity() instanceof ServerPlayer player && isIronHeartable(caster, player, range)) {
            return player;
        }
        return caster;
    }

    /** Clicked friendly player, else the one under the crosshair, else the caster. */
    static ServerPlayer restoreLifeTarget(ServerPlayer caster, LivingEntity clicked, double range) {
        if (clicked instanceof ServerPlayer player && isRestoreLifeTarget(caster, player, range)) {
            return player;
        }
        EntityHitResult hit = raycast(caster, range);
        if (hit != null && hit.getEntity() instanceof ServerPlayer player && isRestoreLifeTarget(caster, player, range)) {
            return player;
        }
        if (caster.isAlive()) {
            return caster;
        }
        return null;
    }

    static boolean isRestoreLifeTarget(ServerPlayer caster, ServerPlayer target, double range) {
        if (target == caster || !target.isAlive()) {
            return false;
        }
        if (caster.distanceTo(target) > range) {
            return false;
        }
        return friendly(caster, target);
    }

    static boolean isIronHeartable(ServerPlayer caster, ServerPlayer target, double range) {
        if (target == caster || Achievements.skipPlayer(target) || !target.isAlive()) {
            return false;
        }
        if (remainingIronHeartBuff(target) > 0) {
            return false;
        }
        if (caster.distanceTo(target) > range) {
            return false;
        }
        return friendly(caster, target);
    }

    /**
     * The hostile actually targeted, when it is in reach. A click that is not that
     * hostile does not search further. An air cast uses only the look-ray hit.
     */
    static LivingEntity fireTarget(ServerPlayer caster, LivingEntity clicked, double range) {
        if (clicked != null) {
            if (isMissileTarget(caster, clicked) && caster.distanceTo(clicked) <= range) {
                return clicked;
            }
            return null;
        }
        EntityHitResult hit = raycast(caster, range);
        if (hit != null && hit.getEntity() instanceof LivingEntity living && isMissileTarget(caster, living)) {
            return living;
        }
        return null;
    }

    static boolean isHealable(ServerPlayer caster, ServerPlayer target, double range) {
        if (target == caster || Achievements.skipPlayer(target) || !target.isAlive()) {
            return false;
        }
        if (target.getHealth() >= target.getMaxHealth()) {
            return false;
        }
        if (caster.distanceTo(target) > range) {
            return false;
        }
        return friendly(caster, target);
    }

    static boolean isSelfHealable(ServerPlayer caster) {
        return caster.isAlive() && caster.getHealth() < caster.getMaxHealth();
    }

    static boolean friendly(ServerPlayer caster, ServerPlayer target) {
        PlayerTeam casterTeam = caster.getTeam();
        PlayerTeam targetTeam = target.getTeam();
        if (casterTeam != null && targetTeam != null && casterTeam != targetTeam) {
            return false;
        }
        return true;
    }

    /** First living creature the look hits before a block, within {@code range}. */
    public static EntityHitResult raycast(Entity player, double range) {
        Vec3 start = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 end = start.add(look.scale(range));
        BlockHitResult block = player.level()
                .clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 clipEnd = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        AABB box = player.getBoundingBox().expandTowards(clipEnd.subtract(start)).inflate(1.0);
        return ProjectileUtil.getEntityHitResult(
                player,
                start,
                clipEnd,
                box,
                entity -> entity instanceof LivingEntity living && living.isAlive() && living != player,
                range * range);
    }

    static boolean targetingUsableBlock(ServerPlayer player) {
        if (player.isSecondaryUseActive()) {
            return false;
        }
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getViewVector(1.0F).scale(player.blockInteractionRange()));
        BlockHitResult hit = player.level()
                .clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.BLOCK && skipsManaAbilityUse(player, hit.getBlockPos());
    }

    static boolean skipsManaAbilityUse(ServerPlayer player, BlockPos pos) {
        if (player.isSecondaryUseActive()) {
            return false;
        }
        Level level = player.level();
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return false;
        }
        if (state.getMenuProvider(level, pos) != null) {
            return true;
        }
        return state.is(EhmTags.SKIPS_MANA_ABILITY_USE);
    }

    static boolean alreadyHandled(ServerPlayer player, ServerLevel level) {
        Long tick = player.getAttached(EhmAttachments.EHM_ABILITY_HANDLED_TICK);
        return tick != null && tick == level.getGameTime();
    }

    static void markHandled(ServerPlayer player) {
        player.setAttached(EhmAttachments.EHM_ABILITY_HANDLED_TICK, player.level().getGameTime());
    }

    static int uses(ServerPlayer player, String ability) {
        return usesMap(player).getOrDefault(ability, 0);
    }

    static Map<String, Integer> usesMap(ServerPlayer player) {
        foldRetiredFireBolt(player);
        return player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_USES, Map.of());
    }

    /** Moves a saved Fire bolt record onto Lightning and drops Let there be light and Diamond Skin. */
    static void foldRetiredFireBolt(ServerPlayer player) {
        if (player == null) {
            return;
        }
        clearRetiredDiamondSkin(player);
        Map<String, Integer> uses = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_USES, Map.of());
        List<String> learned = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_LEARNED, List.of());
        List<String> taught = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_TAUGHT, List.of());
        Map<String, Long> lastUse = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_LAST_USE, Map.of());
        boolean usesHit = uses != null && uses.containsKey(AbilityRules.FIRE_BOLT);
        boolean learnedHit = learned != null && learned.contains(AbilityRules.FIRE_BOLT);
        boolean taughtHit = taught != null && taught.contains(AbilityRules.FIRE_BOLT);
        boolean lastHit = lastUse != null && lastUse.containsKey(AbilityRules.FIRE_BOLT);
        boolean lightUses = uses != null && uses.containsKey(AbilityRules.LIGHT);
        boolean lightLearned = learned != null && learned.contains(AbilityRules.LIGHT);
        boolean lightTaught = taught != null && taught.contains(AbilityRules.LIGHT);
        boolean lightLast = lastUse != null && lastUse.containsKey(AbilityRules.LIGHT);
        boolean skinUses = uses != null && uses.containsKey(AbilityRules.DIAMOND_SKIN);
        boolean skinLearned = learned != null && learned.contains(AbilityRules.DIAMOND_SKIN);
        boolean skinTaught = taught != null && taught.contains(AbilityRules.DIAMOND_SKIN);
        boolean skinLast = lastUse != null && lastUse.containsKey(AbilityRules.DIAMOND_SKIN);
        if (!usesHit && !learnedHit && !taughtHit && !lastHit
                && !lightUses && !lightLearned && !lightTaught && !lightLast
                && !skinUses && !skinLearned && !skinTaught && !skinLast) {
            return;
        }
        if (usesHit) {
            uses = AbilityRules.foldFireBoltUses(uses);
            player.setAttached(EhmAttachments.EHM_ABILITY_USES, uses);
        }
        if (lightUses) {
            uses = AbilityRules.dropAbilityUses(uses, AbilityRules.LIGHT);
            player.setAttached(EhmAttachments.EHM_ABILITY_USES, uses);
        }
        if (skinUses) {
            uses = AbilityRules.dropAbilityUses(uses, AbilityRules.DIAMOND_SKIN);
            player.setAttached(EhmAttachments.EHM_ABILITY_USES, uses);
        }
        if (learnedHit) {
            learned = AbilityRules.foldFireBoltList(learned);
            player.setAttached(EhmAttachments.EHM_ABILITY_LEARNED, learned);
        }
        if (lightLearned) {
            learned = AbilityRules.dropAbilityList(learned, AbilityRules.LIGHT);
            player.setAttached(EhmAttachments.EHM_ABILITY_LEARNED, learned);
        }
        if (skinLearned) {
            learned = AbilityRules.dropAbilityList(learned, AbilityRules.DIAMOND_SKIN);
            player.setAttached(EhmAttachments.EHM_ABILITY_LEARNED, learned);
        }
        if (taughtHit) {
            taught = AbilityRules.foldFireBoltList(taught);
            player.setAttached(EhmAttachments.EHM_ABILITY_TAUGHT, taught);
        }
        if (lightTaught) {
            taught = AbilityRules.dropAbilityList(taught, AbilityRules.LIGHT);
            player.setAttached(EhmAttachments.EHM_ABILITY_TAUGHT, taught);
        }
        if (skinTaught) {
            taught = AbilityRules.dropAbilityList(taught, AbilityRules.DIAMOND_SKIN);
            player.setAttached(EhmAttachments.EHM_ABILITY_TAUGHT, taught);
        }
        if (lastHit) {
            lastUse = AbilityRules.foldFireBoltLastUse(lastUse);
            player.setAttached(EhmAttachments.EHM_ABILITY_LAST_USE, lastUse);
        }
        if (lightLast) {
            lastUse = AbilityRules.dropAbilityLastUse(lastUse, AbilityRules.LIGHT);
            player.setAttached(EhmAttachments.EHM_ABILITY_LAST_USE, lastUse);
        }
        if (skinLast) {
            lastUse = AbilityRules.dropAbilityLastUse(lastUse, AbilityRules.DIAMOND_SKIN);
            player.setAttached(EhmAttachments.EHM_ABILITY_LAST_USE, lastUse);
        }
    }

    /** An active Diamond Skin from an older save ends. The attachments stay registered so that save loads. */
    static void clearRetiredDiamondSkin(ServerPlayer player) {
        Integer remaining = player.getAttachedOrElse(EhmAttachments.EHM_DIAMOND_SKIN_REMAINING, 0);
        Integer bar = player.getAttachedOrElse(EhmAttachments.EHM_DIAMOND_SKIN_BAR_MAX, 0);
        Float power = player.getAttachedOrElse(EhmAttachments.EHM_DIAMOND_SKIN_POWER, 0.0F);
        Long sparkle = player.getAttachedOrElse(EhmAttachments.EHM_DIAMOND_SKIN_SPARKLE_UNTIL, -1L);
        boolean active = (remaining != null && remaining != 0)
                || (bar != null && bar != 0)
                || (power != null && power != 0.0F)
                || (sparkle != null && sparkle >= 0L);
        if (!active) {
            return;
        }
        player.setAttached(EhmAttachments.EHM_DIAMOND_SKIN_REMAINING, 0);
        player.setAttached(EhmAttachments.EHM_DIAMOND_SKIN_BAR_MAX, 0);
        player.setAttached(EhmAttachments.EHM_DIAMOND_SKIN_POWER, 0.0F);
        player.setAttached(EhmAttachments.EHM_DIAMOND_SKIN_SPARKLE_UNTIL, -1L);
    }

    static int levelOffset(ServerPlayer player) {
        if (player != null && player.level() instanceof ServerLevel level) {
            return ConfigManager.world(level).abilityLevelOffset();
        }
        return AbilityRules.DEFAULT_LEVEL_OFFSET;
    }

    static int offhandRedstoneCount(ServerPlayer player) {
        if (player == null) {
            return 0;
        }
        ItemStack off = player.getOffhandItem();
        if (off == null || !off.is(Items.REDSTONE)) {
            return 0;
        }
        return Math.max(0, off.getCount());
    }

    static double abilityPower(ServerPlayer player, String ability, int itemBonus) {
        tickGoldWear(player);
        double power = AbilityRules.power(
                ability,
                uses(player, ability),
                Math.max(0, itemBonus),
                levelOffset(player),
                offhandRedstoneCount(player));
        if (empowerActive(player)) {
            power += AbilityRules.empowerCastBonus(empowerLevel(player));
        }
        return power;
    }

    static void tickGoldWear(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level) || !WorldGate.isModuleActive(level, ID)) {
            return;
        }
        Map<String, String> now = new HashMap<>();
        putGoldSlot(now, "head", player.getItemBySlot(EquipmentSlot.HEAD), true);
        putGoldSlot(now, "chest", player.getItemBySlot(EquipmentSlot.CHEST), true);
        putGoldSlot(now, "legs", player.getItemBySlot(EquipmentSlot.LEGS), true);
        putGoldSlot(now, "feet", player.getItemBySlot(EquipmentSlot.FEET), true);
        putGoldSlot(now, "main", player.getMainHandItem(), false);
        putGoldSlot(now, "off", player.getOffhandItem(), false);
        Map<String, String> previous = player.getAttachedOrElse(EhmAttachments.EHM_GOLD_WEAR, Map.of());
        long gameTime = level.getGameTime();
        Map<String, String> next = AbilityRules.updateGoldWear(previous, now, gameTime);
        if (!next.equals(previous)) {
            player.setAttached(EhmAttachments.EHM_GOLD_WEAR, next);
        }
        int ready = AbilityRules.readyGoldBonus(next, gameTime);
        int shown = Math.max(0, player.getAttachedOrElse(EhmAttachments.EHM_GOLD_BONUS_SHOWN, 0));
        if (ready == shown) {
            return;
        }
        player.setAttached(EhmAttachments.EHM_GOLD_BONUS_SHOWN, ready);
        Achievements.sendMana(player);
        List<String> messages = AbilityRules.goldBonusMessages(shown, ready);
        if (messages.isEmpty()) {
            return;
        }
        player.setAttached(EhmAttachments.EHM_GOLD_SHIMMER_UNTIL, gameTime + AbilityRules.GOLD_SHIMMER_TICKS);
        spawnGoldShimmer(player, level);
        for (String message : messages) {
            player.sendSystemMessage(Component.translatableWithFallback("tougher.message.gold_ability", message));
        }
    }

    static void tickGoldShimmer(ServerPlayer player) {
        Long until = player.getAttachedOrElse(EhmAttachments.EHM_GOLD_SHIMMER_UNTIL, -1L);
        if (until == null || until < 0L || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!player.isAlive() || until <= level.getGameTime()) {
            player.setAttached(EhmAttachments.EHM_GOLD_SHIMMER_UNTIL, -1L);
            return;
        }
        spawnGoldShimmer(player, level);
    }

    static void spawnGoldShimmer(ServerPlayer player, ServerLevel level) {
        double x = player.getX();
        double y = player.getY() + player.getBbHeight() * 0.6;
        double z = player.getZ();
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 4, 0.3, 0.45, 0.3, 0.01);
        level.sendParticles(ParticleTypes.WAX_ON, x, y, z, 6, 0.35, 0.5, 0.35, 0.0);
        level.sendParticles(
                ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, 1.0F, 0.84F, 0.25F),
                x,
                y,
                z,
                4,
                0.3,
                0.45,
                0.3,
                0.0);
    }

    private static void putGoldSlot(Map<String, String> slots, String slot, ItemStack stack, boolean armor) {
        String id = heldItemId(stack);
        if (armor ? AbilityRules.isGoldArmor(id) : AbilityRules.isHeldGoldenItem(id)) {
            slots.put(slot, id);
        }
    }

    /**
     * A wise teacher teaches this ability once.
     * False when it was already taught or is not a real ability.
     */
    public static boolean teachAbility(ServerPlayer player, String ability) {
        return teachAbility(player, ability, 0);
    }

    /**
     * Adds the uses from a wise-teacher lesson. The same ability can be taught again.
     */
    public static void grantWiseUses(ServerPlayer player, String ability, int practicedUses) {
        if (player == null || ability == null || !AbilityRules.ABILITY_IDS.contains(ability)) {
            return;
        }
        int extra = Math.max(0, practicedUses);
        if (extra <= 0) {
            return;
        }
        putInt(player, EhmAttachments.EHM_ABILITY_USES, ability, uses(player, ability) + extra);
    }

    /**
     * A wise teacher teaches this ability once.
     * {@code practicedUses} is added as if the player had cast it that many times.
     */
    public static boolean teachAbility(ServerPlayer player, String ability, int practicedUses) {
        if (player == null || !AbilityRules.ABILITY_IDS.contains(ability)) {
            return false;
        }
        if (taughtByWise(player, ability)) {
            return false;
        }
        List<String> taught = new ArrayList<>(player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_TAUGHT, List.of()));
        taught.add(ability);
        player.setAttached(EhmAttachments.EHM_ABILITY_TAUGHT, taught);
        int extra = Math.max(0, practicedUses);
        if (extra > 0) {
            putInt(player, EhmAttachments.EHM_ABILITY_USES, ability, uses(player, ability) + extra);
        }
        return true;
    }

    public static boolean taughtByWise(ServerPlayer player, String ability) {
        return AbilityRules.isLearned(taughtSet(player), ability);
    }

    public static boolean knowsAbility(ServerPlayer player, String ability) {
        return player != null && uses(player, ability) > 0;
    }

    static void recordAbilityUse(ServerPlayer player, String ability) {
        putInt(player, EhmAttachments.EHM_ABILITY_USES, ability, uses(player, ability) + 1);
    }

    static void ensureLearnedMigrated(ServerPlayer player) {
        if (Boolean.TRUE.equals(player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_LEARNED_MIGRATED, Boolean.FALSE))) {
            return;
        }
        List<String> learned = new ArrayList<>();
        Map<String, Integer> uses = usesMap(player);
        for (String ability : AbilityRules.ABILITY_IDS) {
            if (uses.getOrDefault(ability, 0) > 0) {
                learned.add(ability);
            }
        }
        player.setAttached(EhmAttachments.EHM_ABILITY_LEARNED, learned);
        player.setAttached(EhmAttachments.EHM_ABILITY_LEARNED_MIGRATED, Boolean.TRUE);
    }

    static Set<String> taughtSet(ServerPlayer player) {
        foldRetiredFireBolt(player);
        List<String> taught = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_TAUGHT, List.of());
        if (taught == null || taught.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(taught);
    }

    static Set<String> learnedSet(ServerPlayer player) {
        foldRetiredFireBolt(player);
        ensureLearnedMigrated(player);
        List<String> learned = player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_LEARNED, List.of());
        if (learned == null || learned.isEmpty()) {
            return Set.of();
        }
        return Set.copyOf(learned);
    }

    static long lastUse(ServerPlayer player, String ability) {
        foldRetiredFireBolt(player);
        return player.getAttachedOrElse(EhmAttachments.EHM_ABILITY_LAST_USE, Map.of()).getOrDefault(ability, -1L);
    }

    static void putInt(
            ServerPlayer player,
            net.fabricmc.fabric.api.attachment.v1.AttachmentType<Map<String, Integer>> type,
            String key,
            int value) {
        Map<String, Integer> map = TutorialCounts.mutableCopy(player.getAttachedOrElse(type, Map.of()));
        map.put(key, value);
        player.setAttached(type, map);
    }

    static void putLong(
            ServerPlayer player,
            net.fabricmc.fabric.api.attachment.v1.AttachmentType<Map<String, Long>> type,
            String key,
            long value) {
        Map<String, Long> stored = player.getAttachedOrElse(type, Map.of());
        Map<String, Long> map = stored == null || stored.isEmpty() ? new java.util.HashMap<>() : new java.util.HashMap<>(stored);
        map.put(key, value);
        player.setAttached(type, map);
    }
}
