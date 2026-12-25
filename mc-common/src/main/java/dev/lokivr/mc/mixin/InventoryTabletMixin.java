package dev.lokivr.mc.mixin;

import dev.lokivr.mc.screen.InventoryTabletScreen;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Inventory tablet (spec 6).
 *
 * We draw the tablet *behind* the vanilla slots (afterBackground / before slots)
 * and reset the open animation on close. Nothing is cancelled, so vanilla
 * inventory behaviour is untouched - the tablet is pure chrome.
 *
 * NOTE 1.21.11: HandledScreen.render(DrawContext, int, int, float) is unchanged.
 */
@Mixin(HandledScreen.class)
public abstract class InventoryTabletMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void lokivr$tablet(DrawContext ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!((Object) this instanceof InventoryScreen screen)) return;
        InventoryTabletScreen.renderTablet(screen, ctx, mouseX, mouseY, delta);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void lokivr$closeTablet(CallbackInfo ci) {
        InventoryTabletScreen.onClose();
    }

    @Inject(method = "onMouseClick", at = @At("HEAD"), cancellable = false)
    private void lokivr$slotClick(Slot slot, int slotId, int button, SlotActionType actionType, CallbackInfo ci) {
        // hook point: a shift-click on the tablet's arm strip could reassign a slot
    }
}
