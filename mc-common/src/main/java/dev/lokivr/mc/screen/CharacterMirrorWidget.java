package dev.lokivr.mc.screen;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.text.Text;

/**
 * Side character mirror (spec 6): a live render of the player's own Minecraft
 * character, used both on the HUD (side panel) and inside the Quest shell.
 *
 * Reuses vanilla's InventoryScreen.renderEntityInInventory so the model, skin,
 * cape and pose are exactly what the game shows - no custom renderer to maintain.
 */
public final class CharacterMirrorWidget {

    private static final int W = 96, H = 160;

    private CharacterMirrorWidget() {}

    /** Draws the mirror panel at (x,y). */
    public static void render(DrawContext ctx, int x, int y, double scale) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || !LokiCore.config().mirrorVisible) return;

        int w = (int) (W * scale), h = (int) (H * scale);
        LokiUi.glassPanel(ctx, x, y, w, h, 10);
        ctx.drawText(mc.textRenderer, LokiUi.t("lokivr.mirror.title"), x + 6, y + 5,
                LokiCore.themes().muted(), false);

        // vanilla helper: same signature across 1.21.10 and 1.21.11
        InventoryScreen.renderEntityInInventory(
                ctx,
                x + w / 2,
                y + h - 8,
                (int) (42 * scale),
                (float) (x + w / 2) - (x + w / 2f),
                (float) (y + h / 2) - (y + h / 2f),
                mc.player);

        if (LokiCore.state().vrEnabled()) {
            LokiUi.vrBadge(ctx, x + w - 16, y + 4, 12);
        }
    }

    /** Convenience for screens that want the mirror anchored to their right edge. */
    public static void renderRightSide(DrawContext ctx, int screenWidth, int top) {
        render(ctx, screenWidth - W - 12, top, LokiCore.config().mirrorScale);
    }

    public static Text titleKey() { return Text.translatable("lokivr.mirror.title"); }
}
