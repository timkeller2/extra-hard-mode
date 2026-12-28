package dev.extrahardmode.mixin.client;

import dev.extrahardmode.client.FoodCravingOutline;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Trade-list icons and their hover tooltip do not go through a container slot. */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.MerchantScreen$TradeOfferButton")
public abstract class MerchantOfferFoodCravingMixin {
    @Shadow
    private MerchantOffer offer;

    @Inject(method = "extractContents", at = @At("TAIL"))
    private void tougher$shopFoodMarks(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (graphics == null || this.offer == null) {
            return;
        }
        // getX and getY live on AbstractWidget, not on the trade button itself.
        AbstractWidget widget = (AbstractWidget) (Object) this;
        int y = widget.getY() + 1;
        int x = widget.getX();
        FoodCravingOutline.drawOnItem(graphics, this.offer.getCostA(), x + 5, y);
        ItemStack costB = this.offer.getCostB();
        if (costB != null && !costB.isEmpty()) {
            FoodCravingOutline.drawOnItem(graphics, costB, x + 35, y);
        }
        FoodCravingOutline.drawOnItem(graphics, this.offer.getResult(), x + 68, y);
    }

    @Redirect(
            method = "extractTooltip",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;II)V"))
    private void tougher$shopFoodTooltip(GuiGraphicsExtractor graphics, Font font, ItemStack stack, int mouseX, int mouseY) {
        FoodCravingOutline.showTooltip(graphics, font, stack, mouseX, mouseY);
    }
}
