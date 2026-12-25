package dev.lokivr.mc;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

/**
 * VR badge rendering entrypoint (spec 5/9).
 *
 * Two consumers:
 *   - the nameplate mixin (world space, next to a player's name)
 *   - the HUD (tab list / scoreboard rows), handled here
 *
 * The badge is a 10x10 chip from assets/lokivr/textures/item/vr_badge.png.
 */
public final class LokiBadgeRenderer {

    private LokiBadgeRenderer() {}

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            var client = net.minecraft.client.MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden) return;

            // Show our own VR state in the top-right corner as a persistent chip.
            int x = ctx.getScaledWindowWidth() - 46;
            int y = 6;
            LokiUi.pill(ctx, client.textRenderer, x, y,
                    LokiUi.t(dev.lokivr.core.LokiCore.state().vrEnabled()
                            ? "lokivr.hud.vr_on" : "lokivr.hud.vr_off"),
                    dev.lokivr.core.LokiCore.state().vrEnabled());
        });
    }
}
