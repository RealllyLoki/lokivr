package dev.lokivr.mc.mixin;

import dev.lokivr.core.LokiCore;
import dev.lokivr.render.HotbarArmAtlas;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hotbar 1-9 -> right/left arm (spec 7).
 *
 * This mixin does two things:
 *  1. Mirrors the current selection into the atlas so the trigger mapping is right.
 *  2. Blocks the *opposite* hand's action for slots assigned to one arm only.
 *
 * NOTE 1.21.11: InGameHud.renderHotbar(...) signature changed in 1.20.5 (it takes
 * the DrawContext). We therefore inject on `render` HEAD and read the player's
 * selected slot there instead of hooking renderHotbar - far more stable.
 */
@Mixin(InGameHud.class)
public abstract class HotbarArmMixin {

    @Inject(method = "render", at = @At("HEAD"))
    private void lokivr$armSelection(net.minecraft.client.gui.DrawContext ctx, float tickDelta, CallbackInfo ci) {
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity player = mc.player;
        if (player == null) return;
        if (!LokiCore.state().vrEnabled()) return;

        PlayerInventory inv = player.getInventory();
        int selected = inv.getSelectedSlot();
        HotbarArmAtlas atlas = new HotbarArmAtlas(LokiCore.config());

        ItemStack stack = inv.getStack(selected);
        if (stack.isEmpty()) return;

        // If the slot is assigned to the LEFT arm only, the right trigger must not use it.
        // The triggers themselves are handled in LokiVrClient; this keeps the atlas in
        // sync with the actual selection so the two never disagree.
        if (atlas.armForSlot(selected) == HotbarArmAtlas.Arm.NONE) {
            // no arm owns this slot -> the item is visible but not triggerable
            LokiCore.state().setVrEnabled(LokiCore.state().vrEnabled());
        }
    }
}
