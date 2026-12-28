package dev.extrahardmode.mixin.client;

import dev.extrahardmode.client.FoodCravingOutline;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Craving line on the default filled-slot tooltip. */
@Mixin(targets = "net.minecraft.client.gui.components.inventory.SlotWidget$TooltipProvider$WithDefaultFilledSlot")
public abstract class SlotTooltipFoodCravingMixin {
    @Redirect(
            method = "forFilledSlot",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/screens/Screen;getTooltipFromItem(Lnet/minecraft/client/Minecraft;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"))
    private List<Component> tougher$cravingTooltip(Minecraft minecraft, ItemStack stack) {
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(minecraft, stack));
        Component line = FoodCravingOutline.tooltip(stack);
        if (line != null) {
            lines.add(line);
        }
        return lines;
    }
}
