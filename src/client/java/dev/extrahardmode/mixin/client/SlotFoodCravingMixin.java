package dev.extrahardmode.mixin.client;

import dev.extrahardmode.client.FoodCravingOutline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Craving mark on the item icon, after that slot's hover frame. */
@Mixin(SlotWidget.class)
public abstract class SlotFoodCravingMixin {
    @Shadow
    private ItemStack overrideItemStack;

    @Shadow
    public abstract Slot slot();

    @Inject(method = "extractWidgetRenderState", at = @At("TAIL"))
    private void tougher$foodCravingOutline(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ItemStack shown = this.overrideItemStack != null ? this.overrideItemStack : this.slot().getItem();
        // getX and getY live on AbstractWidget. The icon sits one pixel inside the widget.
        AbstractWidget widget = (AbstractWidget) (Object) this;
        FoodCravingOutline.drawOnItem(graphics, shown, widget.getX() + 1, widget.getY() + 1);
    }
}
