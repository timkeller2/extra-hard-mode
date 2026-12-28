package dev.extrahardmode.mixin.client;

import dev.extrahardmode.client.FoodCravingOutline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Craving mark on the stack following the cursor. Slot marks are drawn on {@code SlotWidget}. */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerFoodCravingMixin {
    @Inject(method = "extractFloatingItem", at = @At("TAIL"))
    private void tougher$draggedFoodCraving(
            GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, CallbackInfo ci) {
        FoodCravingOutline.drawOnItem(graphics, stack, x, y);
    }
}
