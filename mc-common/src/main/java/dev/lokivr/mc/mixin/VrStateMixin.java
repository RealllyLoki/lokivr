package dev.lokivr.mc.mixin;

import dev.lokivr.core.LokiCore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.GameOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Singleplayer VR: ON / VR: OFF (spec 6).
 *
 * We hook the *tick* of MinecraftClient rather than the render loop, because the
 * state must be correct before the HUD renders and must keep ticking while a
 * screen is open. In multiplayer the flag is forced ON: the spec's toggle is a
 * singleplayer feature.
 *
 * NOTE 1.21.11: MinecraftClient.tick() is still `private void tick()`. It is the
 * stable target across 1.21.10/1.21.11. If a future version renames it, only this
 * mixin needs touching - everything else goes through RuntimeState.
 */
@Mixin(MinecraftClient.class)
public abstract class VrStateMixin {

    @Inject(method = "tick", at = @At("TAIL"))
    private void lokivr$syncVrState(CallbackInfo ci) {
        MinecraftClient mc = (MinecraftClient) (Object) this;
        if (mc.player == null) return;

        var state = LokiCore.state();
        if (mc.getCurrentServerEntry() != null && !state.vrEnabled()) {
            // Multiplayer: the VR toggle is not available -> force ON.
            state.setVrEnabled(true);
        }

        GameOptions options = mc.options;
        // 1.21.11 keeps a persisted per-world flag; we store ours in config instead
        // of poking a vanilla field, so a mod update can never corrupt options.txt.
        if (mc.isInSingleplayer()) {
            LokiCore.config().vrEnabled = state.vrEnabled();
        }
    }
}
