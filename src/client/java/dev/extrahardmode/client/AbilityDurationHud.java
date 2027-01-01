package dev.extrahardmode.client;

import dev.extrahardmode.ExtraHardModeMod;
import dev.extrahardmode.feature.AbilityDurationRules;
import dev.extrahardmode.feature.AbilityRules;
import dev.extrahardmode.network.ClientboundAbilityDurationsPayload;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix3x2fStack;

/** Bottom-left duration icons with a short bar under each active timed ability. */
public final class AbilityDurationHud {
    public static final net.minecraft.resources.Identifier ELEMENT_ID = ExtraHardModeMod.id("ability_durations");
    /** Effect text on the icon, half the normal HUD font, same scale as a cooldown. */
    static final float EFFECT_TEXT_SCALE = 0.5F;
    static final int EFFECT_TEXT_COLOR = 0xFFFFFF;

    private AbilityDurationHud() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR, ELEMENT_ID, AbilityDurationHud::extract);
    }

    static void extract(GuiGraphicsExtractor graphics) {
        ClientboundAbilityDurationsPayload payload = ExtraHardModeClient.lastDurations();
        if (payload == null || payload.effects().isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.isSpectator() || minecraft.font == null) {
            return;
        }
        long time = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        int originX = AbilityDurationRules.originX();
        int originY = AbilityDurationRules.originY(graphics.guiHeight());
        int index = 0;
        for (ClientboundAbilityDurationsPayload.Entry effect : payload.effects()) {
            if (effect.remainingTicks() <= 0 || effect.maxTicks() <= 0) {
                continue;
            }
            drawBar(graphics, minecraft.font, effect, AbilityDurationRules.iconX(originX, index), originY, time);
            index++;
        }
    }

    static void drawBar(
            GuiGraphicsExtractor graphics,
            Font font,
            ClientboundAbilityDurationsPayload.Entry effect,
            int x,
            int y,
            long time) {
        boolean auto = effect.autoContinue();
        float alpha = AbilityDurationRules.alpha(effect.remainingTicks(), auto);
        boolean showFill = AbilityDurationRules.visible(effect.remainingTicks(), auto, time);
        int barY = AbilityDurationRules.barY(y);
        int barBottom = barY + AbilityDurationRules.BAR_HEIGHT + 2 * AbilityDurationRules.BAR_OUTLINE;
        int innerLeft = x + AbilityDurationRules.BAR_OUTLINE;
        int innerTop = barY + AbilityDurationRules.BAR_OUTLINE;
        int innerRight = x + AbilityDurationRules.BAR_WIDTH - AbilityDurationRules.BAR_OUTLINE;
        int innerBottom = barY + AbilityDurationRules.BAR_OUTLINE + AbilityDurationRules.BAR_HEIGHT;
        int filled = AbilityDurationRules.filledWidth(effect.remainingTicks(), effect.maxTicks());
        graphics.item(icon(effect.ability()), x, y);
        drawEffect(graphics, font, effect.label(), x, y);
        graphics.fill(
                x,
                barY,
                x + AbilityDurationRules.BAR_WIDTH,
                barBottom,
                AbilityDurationRules.argb(0x000000, alpha));
        graphics.fill(
                innerLeft,
                innerTop,
                innerRight,
                innerBottom,
                AbilityDurationRules.argb(trackRgb(effect.ability()), alpha));
        if (showFill && filled > 0) {
            graphics.fill(
                    innerLeft,
                    innerTop,
                    innerLeft + filled,
                    innerBottom,
                    AbilityDurationRules.argb(fillRgb(effect.ability()), alpha));
        }
    }

    /** White effect text along the bottom of the icon. */
    static void drawEffect(GuiGraphicsExtractor graphics, Font font, String text, int iconX, int iconY) {
        if (text == null || text.isEmpty() || font == null) {
            return;
        }
        float width = font.width(text) * EFFECT_TEXT_SCALE;
        float height = font.lineHeight * EFFECT_TEXT_SCALE;
        float x = iconX + AbilityDurationRules.ICON_SIZE - width;
        if (width > AbilityDurationRules.ICON_SIZE) {
            x = iconX;
        }
        float y = iconY + AbilityDurationRules.ICON_SIZE - height;
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        try {
            pose.translate(x, y);
            pose.scale(EFFECT_TEXT_SCALE, EFFECT_TEXT_SCALE);
            graphics.text(font, text, 0, 0, EFFECT_TEXT_COLOR, true);
        } finally {
            pose.popMatrix();
        }
    }

    static int trackRgb(String ability) {
        if (AbilityRules.POWER_MINE.equals(ability)) {
            return 0x1A2430;
        }
        if (AbilityRules.IRON_HEART.equals(ability)) {
            return 0x22262C;
        }
        if (AbilityRules.MASTER_BUILDER.equals(ability)) {
            return 0x2A2824;
        }
        if (AbilityRules.EMPOWER.equals(ability)) {
            return 0x2A2210;
        }
        if (AbilityRules.BATTERY.equals(ability)) {
            return 0x24282C;
        }
        if (AbilityRules.LAPIS_SHIELD.equals(ability)) {
            return 0x1A1024;
        }
        if (AbilityRules.SENSE_EVIL.equals(ability)) {
            return 0x241428;
        }
        return 0x2A2418;
    }

    static int fillRgb(String ability) {
        if (AbilityRules.POWER_MINE.equals(ability)) {
            return 0x6EC1E4;
        }
        if (AbilityRules.IRON_HEART.equals(ability)) {
            return 0xC5CDD6;
        }
        if (AbilityRules.MASTER_BUILDER.equals(ability)) {
            return 0xC4B8A0;
        }
        if (AbilityRules.EMPOWER.equals(ability)) {
            return 0xF0C14A;
        }
        if (AbilityRules.BATTERY.equals(ability)) {
            return 0xF2F0EA;
        }
        if (AbilityRules.LAPIS_SHIELD.equals(ability)) {
            return 0x9B5DE5;
        }
        if (AbilityRules.SENSE_EVIL.equals(ability)) {
            return 0xC45BD0;
        }
        return 0xE8D56A;
    }

    static ItemStack icon(String ability) {
        if (AbilityRules.POWER_MINE.equals(ability)) {
            return new ItemStack(Items.IRON_PICKAXE);
        }
        if (AbilityRules.IRON_HEART.equals(ability)) {
            return new ItemStack(Items.IRON_INGOT);
        }
        if (AbilityRules.MASTER_BUILDER.equals(ability)) {
            return new ItemStack(Items.BRICK);
        }
        if (AbilityRules.EMPOWER.equals(ability)) {
            return new ItemStack(Items.GLOWSTONE_DUST);
        }
        if (AbilityRules.BATTERY.equals(ability)) {
            return new ItemStack(Items.QUARTZ_BLOCK);
        }
        if (AbilityRules.LAPIS_SHIELD.equals(ability)) {
            return new ItemStack(Items.AMETHYST_SHARD);
        }
        if (AbilityRules.SENSE_EVIL.equals(ability)) {
            return new ItemStack(Items.SPIDER_EYE);
        }
        return new ItemStack(Items.FEATHER);
    }
}
