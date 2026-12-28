package dev.extrahardmode.mixin.client;

import dev.extrahardmode.client.AutoStackClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.lwjgl.sdl.SDLMouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Yellow outline on excluded slots, and Alt-click to toggle one or a whole inventory. */
@Mixin(AbstractContainerScreen.class)
public abstract class AutoStackScreenMixin {
    @Shadow
    protected AbstractContainerMenu menu;

    @Shadow
    protected int leftPos;

    @Shadow
    protected int topPos;

    @Shadow
    protected SlotWidget getHoveredSlot() {
        return null;
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void tougher$autoStackExclude(
            MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        // 26.3 numbers buttons the SDL way. The left button is 1, so a check for 0 never runs.
        if (event == null || event.button() != SDLMouse.SDL_BUTTON_LEFT || !altDown(event)) {
            return;
        }
        SlotWidget hovered = this.getHoveredSlot();
        if (AutoStackClient.tryToggle(hovered == null ? null : hovered.slot(), doubleClick)) {
            cir.setReturnValue(true);
        }
    }

    /**
     * The hover frame is drawn with each slot widget. This runs after every widget,
     * in screen space, so the yellow ring stays above that frame.
     */
    @Inject(method = "extractSlots", at = @At("TAIL"))
    private void tougher$autoStackOutline(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        // Slot widgets draw in screen space, after the container pose is popped.
        AutoStackClient.drawExcluded(graphics, this.menu.slots, this.leftPos, this.topPos);
    }

    /** The click's modifier bit can miss Alt. The live key state still has it. */
    private static boolean altDown(MouseButtonEvent event) {
        return event.hasAltDown() || Minecraft.getInstance().hasAltDown();
    }
}
