package dev.extrahardmode.task;

import dev.extrahardmode.ExtraHardModeMod;
import dev.extrahardmode.api.EhmApi;
import dev.extrahardmode.config.ConfigManager;
import dev.extrahardmode.config.PlayerSettings;
import dev.extrahardmode.config.WorldConfig;
import dev.extrahardmode.player.EhmAttachments;
import dev.extrahardmode.player.WeightFormula;
import dev.extrahardmode.player.WeightItemRules;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Every 20 ticks: if the player is in deep water and over the weight limit, or in a 1-wide
 * waterfall, roll drownRate plus the extra weight times overencumbranceAdds and shove them
 * downward. Breath is left alone. A rate of 0 never pulls.
 * Water only one block deep does not roll.
 */
public final class WeightCheckTask {
    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private WeightCheckTask() {}

    public static void run(ServerLevel level, WorldConfig world) {
        PlayerSettings settings = world.player();
        if (!settings.weightEnable()) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            check(level, player, settings);
        }
    }

    static void check(ServerLevel level, ServerPlayer player, PlayerSettings settings) {
        if (EhmApi.playerBypasses(player) || player.isSpectator() || player.isPassenger()) {
            return;
        }
        double weight = inventoryWeight(player, settings);
        player.setAttached(EhmAttachments.EHM_WEIGHT_CACHE, weight);
        if (ConfigManager.global().debug()) {
            ExtraHardModeMod.LOGGER.debug("EHM weight {}/{} for {}", weight, settings.maxPoints(), player.getScoreboardName());
        }

        boolean inWater = player.isInWater();
        boolean waterfall = settings.blockWaterfalls() && isOneWideWaterColumn(level, player.blockPosition());
        if (!inWater && !waterfall) {
            return;
        }
        boolean over = weight > settings.maxPoints();
        if (!over && !waterfall) {
            return;
        }
        if (onlyOneBlockDeep(level, player)) {
            return;
        }
        double effective = over ? weight : settings.maxPoints();
        int rate = WeightFormula.drownRatePercent(
                effective, settings.maxPoints(), settings.drownRate(), settings.overencumbranceAdds());
        if (rate <= 0 || player.getRandom().nextInt(100) >= rate) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, Math.min(motion.y, -0.5), motion.z);
        ((dev.extrahardmode.mixin.EntityHurtAccess) player).tougher$markHurt();
    }

    public static double inventoryWeight(Player player, PlayerSettings settings) {
        return inventoryWeight(player, settings.armorPiece(), settings.stack(), settings.tool());
    }

    /** Same count the swim check uses. The client passes the synced piece weights. */
    public static double inventoryWeight(Player player, double armorPiece, double stackWeight, double toolWeight) {
        double total = 0.0;
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            total += pieceContribution(player.getItemBySlot(slot), armorPiece);
        }
        Inventory inventory = player.getInventory();
        for (ItemStack stack : inventory.getNonEquipmentItems()) {
            total += carriedContribution(stack, stackWeight, toolWeight);
        }
        total += carriedContribution(player.getOffhandItem(), stackWeight, toolWeight);
        return total;
    }

    /** A worn piece uses the armor weight, then the item multiplier. */
    static double pieceContribution(ItemStack stack, double armorPiece) {
        if (stack == null || stack.isEmpty()) {
            return 0.0;
        }
        return WeightItemRules.contribution(armorPiece, itemId(stack));
    }

    /** A tool uses the tool weight. Anything else uses its share of a full stack. */
    static double carriedContribution(ItemStack stack, double stackWeight, double toolWeight) {
        if (stack == null || stack.isEmpty()) {
            return 0.0;
        }
        double base = isTool(stack)
                ? toolWeight
                : stackWeight * stack.getCount() / (double) Math.max(1, stack.getMaxStackSize());
        return WeightItemRules.contribution(base, itemId(stack));
    }

    static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    static boolean isTool(ItemStack stack) {
        if (stack.is(ItemTags.PICKAXES)
                || stack.is(ItemTags.AXES)
                || stack.is(ItemTags.SWORDS)
                || stack.is(ItemTags.SHOVELS)
                || stack.is(ItemTags.HOES)
                || stack.is(ItemTags.SPEARS)) {
            return true;
        }
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        return path.endsWith("_axe")
                || path.endsWith("_shovel")
                || path.endsWith("_sword")
                || path.endsWith("_hoe")
                || path.endsWith("_bucket")
                || path.equals("bucket")
                || path.equals("bow")
                || path.equals("crossbow")
                || path.equals("fishing_rod")
                || path.equals("clock")
                || path.equals("compass")
                || path.equals("flint_and_steel");
    }

    /** True when every water block the player touches is a single-block column. */
    static boolean onlyOneBlockDeep(ServerLevel level, ServerPlayer player) {
        net.minecraft.world.phys.AABB box = player.getBoundingBox();
        int minX = net.minecraft.util.Mth.floor(box.minX);
        int maxX = net.minecraft.util.Mth.floor(box.maxX);
        int minY = net.minecraft.util.Mth.floor(box.minY);
        int maxY = net.minecraft.util.Mth.floor(box.maxY);
        int minZ = net.minecraft.util.Mth.floor(box.minZ);
        int maxZ = net.minecraft.util.Mth.floor(box.maxZ);
        boolean sawWater = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    pos.set(x, y, z);
                    if (!level.getFluidState(pos).is(FluidTags.WATER)) {
                        continue;
                    }
                    sawWater = true;
                    boolean above = level.getFluidState(pos.set(x, y + 1, z)).is(FluidTags.WATER);
                    boolean below = level.getFluidState(pos.set(x, y - 1, z)).is(FluidTags.WATER);
                    if (!WeightFormula.oneBlockDeepWater(true, above, below)) {
                        return false;
                    }
                }
            }
        }
        return sawWater;
    }

    static boolean isOneWideWaterColumn(ServerLevel level, BlockPos pos) {
        if (!level.getFluidState(pos).is(FluidTags.WATER)) {
            return false;
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            if (level.getFluidState(pos.relative(direction)).is(FluidTags.WATER)) {
                return false;
            }
        }
        return level.getFluidState(pos.above()).is(FluidTags.WATER)
                || level.getFluidState(pos.below()).is(FluidTags.WATER);
    }
}
