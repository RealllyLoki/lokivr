package dev.lokivr.mc;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.screen.CharacterMirrorWidget;
import dev.lokivr.render.HotbarArmAtlas;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

/**
 * HUD layer: side character mirror, hotbar arm chips, and the mini-game score line.
 * Everything is optional and toggled from the settings screen.
 */
public final class LokiHud {

    private LokiHud() {}

    public static void register() {
        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            if (mc.currentScreen != null && !(mc.currentScreen instanceof dev.lokivr.mc.screen.QuestHomeScreen)) {
                return;   // keep the HUD out of every menu
            }

            // side mirror (spec 6)
            if (LokiCore.config().mirrorVisible && LokiCore.state().vrEnabled()) {
                CharacterMirrorWidget.renderRightSide(ctx, ctx.getScaledWindowWidth(), 22);
            }

            // hotbar arm chips: R / L / B / - under slots 1-9
            if (LokiCore.state().vrEnabled()) {
                HotbarArmAtlas atlas = new HotbarArmAtlas(LokiCore.config());
                int slotW = 20;
                int total = 9 * slotW;
                int startX = ctx.getScaledWindowWidth() / 2 - total / 2;
                int y = ctx.getScaledWindowHeight() - 20;
                for (int i = 0; i < 9; i++) {
                    String mark = switch (atlas.armForSlot(i)) {
                        case RIGHT -> "R";
                        case LEFT -> "L";
                        case BOTH -> "B";
                        case NONE -> "-";
                    };
                    ctx.drawText(mc.textRenderer, Text.literal(mark),
                            startX + i * slotW + 8, y, LokiCore.themes().muted(), true);
                }
            }

            // Backrooms round timer + chaser state, only while a round is running
            var backrooms = LokiCore.backrooms();
            if (backrooms.phase() == dev.lokivr.backrooms.BackroomsWorld.Phase.RUNNING) {
                ctx.drawText(mc.textRenderer,
                        Text.translatable("lokivr.backrooms.hud",
                                String.format("%.0f", backrooms.elapsed()),
                                Text.translatable("lokivr.chaser." + backrooms.chaser().state().name().toLowerCase(java.util.Locale.ROOT))),
                        6, 6, LokiCore.themes().foreground(), true);
            }
        });
    }
}
