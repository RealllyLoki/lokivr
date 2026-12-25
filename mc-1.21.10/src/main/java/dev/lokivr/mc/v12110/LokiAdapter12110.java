package dev.lokivr.mc.v12110;

import dev.lokivr.api.VersionAdapter;
import dev.lokivr.core.RuntimeState;
import dev.lokivr.tracking.TrackingFrame;
import dev.lokivr.tracking.Vec3;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmLinkScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.util.Identifier;

/**
 * Adapter for Minecraft 1.21.10.
 *
 * Diff against the 1.21.11 adapter (that is the whole point of this architecture):
 *   - 1.21.10 still has GuiRenderer separate from InGameHud in some code paths;
 *     we only use the public HUD option, so nothing else changes.
 *   - ConfirmLinkScreen.open(Screen, String) exists in both.
 *   - SelectWorldScreen(Screen) exists in both.
 * => the two files are ~identical today. When a version diverges, only the
 *    differing methods get touched here, and mc-common never notices.
 */
public final class LokiAdapter12110 implements VersionAdapter {

    @Override
    public String minecraftVersion() { return "1.21.10"; }

    @Override
    public void applyVrState(RuntimeState state, Object minecraftClient) {
        if (!(minecraftClient instanceof MinecraftClient mc)) return;
        if (mc.isInSingleplayer()) {
            dev.lokivr.core.LokiCore.config().vrEnabled = state.vrEnabled();
            dev.lokivr.core.LokiCore.config().save();
        }
    }

    @Override
    public void renderSkeleton(Object poseStack, int width, int height, TrackingFrame frame, float partialTick) {
        if (!(poseStack instanceof DrawContext ctx)) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;
        int color = 0xFF5ADCFF;

        drawBone(ctx, cx, cy - 30, cx, cy + 10, color);
        Vec3 lh = frame.leftHand, rh = frame.rightHand;
        drawBone(ctx, cx - 14, cy - 22, cx - 14 + (int) (lh.x() * 18), cy - 22 + (int) (lh.y() * 18), color);
        drawBone(ctx, cx + 14, cy - 22, cx + 14 + (int) (rh.x() * 18), cy - 22 + (int) (rh.y() * 18), color);
        drawBone(ctx, cx, cy + 10, cx - 10, cy + 34, color);
        drawBone(ctx, cx, cy + 10, cx + 10, cy + 34, color);
    }

    private static void drawBone(DrawContext ctx, int x0, int y0, int x1, int y1, int color) {
        int steps = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= steps; i++) {
            double f = steps == 0 ? 0 : (double) i / steps;
            int x = (int) (x0 + (x1 - x0) * f);
            int y = (int) (y0 + (y1 - y0) * f);
            ctx.fill(x, y, x + 1, y + 1, color);
        }
    }

    @Override
    public void renderBadge(Object matrixStack, String playerName, double x, double y, double scale) {
        if (!(matrixStack instanceof DrawContext ctx)) return;
        Identifier badge = Identifier.of("lokivr", "textures/item/vr_badge.png");
        int s = (int) (10 * scale);
        ctx.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured,
                badge, (int) x, (int) y, 0, 0, s, s, s, s);
    }

    @Override
    public boolean openLink(Object parentScreen, String url) {
        Screen parent = parentScreen instanceof Screen s ? s : null;
        try {
            ConfirmLinkScreen.open(parent, url);
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public boolean openSelectWorld(Object parentScreen) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Screen parent = parentScreen instanceof Screen s ? s : null;
        mc.setScreen(new SelectWorldScreen(parent));
        return true;
    }

    @Override
    public void setHotbarHidden(Object inGameHud, boolean hidden) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (inGameHud instanceof InGameHud) mc.options.hudHidden = hidden;
    }
}
