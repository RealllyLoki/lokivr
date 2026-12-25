package dev.lokivr.mc.v12111;

import dev.lokivr.api.VersionAdapter;
import dev.lokivr.core.RuntimeState;
import dev.lokivr.tracking.TrackingFrame;
import dev.lokivr.tracking.Vec3;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ConfirmLinkScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;

/**
 * Adapter for Minecraft 1.21.11.
 *
 * This is the ONLY file that has to be rewritten when Minecraft changes. It is
 * deliberately tiny and dumb: it translates the engine's intents into whatever
 * 1.21.11's API happens to look like today.
 *
 * Registered through META-INF/services/dev.lokivr.api.VersionAdapter.
 *
 * --- 1.21.11 specifics this file absorbs -------------------------------------
 *  · DrawContext.fill/drawTexture/drawBorder (1.20.5+ rendering stack)
 *  · ConfirmLinkScreen.open(Screen, String) for external links
 *  · GuiRenderer -> InGameHud (the HUD class is still InGameHud in 1.21.11)
 *  · SelectWorldScreen(Screen parent)
 * ---------------------------------------------------------------------------
 */
public final class LokiAdapter12111 implements VersionAdapter {

    @Override
    public String minecraftVersion() { return "1.21.11"; }

    @Override
    public void applyVrState(RuntimeState state, Object minecraftClient) {
        if (!(minecraftClient instanceof MinecraftClient mc)) return;
        // In singleplayer the toggle is persisted in our own config; in multiplayer
        // RuntimeState already forces it ON (see VrStateMixin).
        if (mc.isInSingleplayer()) {
            dev.lokivr.core.LokiCore.config().vrEnabled = state.vrEnabled();
            dev.lokivr.core.LokiCore.config().save();
        }
    }

    @Override
    public void renderSkeleton(Object poseStack, int width, int height, TrackingFrame frame, float partialTick) {
        if (!(poseStack instanceof DrawContext ctx)) return;
        // NOTE: the overlay draws in SCREEN space. The bones below are a schematic
        // projection of the 33-joint rig; the real 3D version lives in the render
        // pass (docs/ARCHITECTURE.md section 4).
        int cx = ctx.getScaledWindowWidth() / 2;
        int cy = ctx.getScaledWindowHeight() / 2;

        int color = 0xFF5ADCFF;
        // spine
        drawBone(ctx, cx, cy - 30, cx, cy + 10, color);
        // arms (left/right hand positions drive the shoulder->hand line)
        Vec3 lh = frame.leftHand, rh = frame.rightHand;
        drawBone(ctx, cx - 14, cy - 22, cx - 14 + (int) (lh.x() * 18), cy - 22 + (int) (lh.y() * 18), color);
        drawBone(ctx, cx + 14, cy - 22, cx + 14 + (int) (rh.x() * 18), cy - 22 + (int) (rh.y() * 18), color);
        // legs
        drawBone(ctx, cx, cy + 10, cx - 10, cy + 34, color);
        drawBone(ctx, cx, cy + 10, cx + 10, cy + 34, color);
        // joints
        for (int i = 0; i < TrackingFrame.JOINT_COUNT; i += 4) {
            Vec3 p = frame.joint(i);
            if (frame.confidence(i) <= 0.1f) continue;
            ctx.fill(cx + (int) (p.x() * 20) - 1, cy + (int) (p.y() * 20) - 1,
                    cx + (int) (p.x() * 20) + 1, cy + (int) (p.y() * 20) + 1, color);
        }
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
        // The nameplate path is handled by NameplateBadgeMixin (text append), which is
        // cheaper and version-stable. This method exists for screens that want the
        // chip drawn at a fixed spot.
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
        Screen parent = parentScreen instanceof Screen s ? s : new TitleScreen();
        mc.setScreen(new SelectWorldScreen(parent));
        return true;
    }

    @Override
    public void setHotbarHidden(Object inGameHud, boolean hidden) {
        // 1.21.11: the hotbar is drawn inside InGameHud.render; there is no public
        // field to flip. We hide it via the vanilla option so behaviour stays consistent.
        MinecraftClient mc = MinecraftClient.getInstance();
        if (inGameHud instanceof InGameHud) {
            mc.options.hudHidden = hidden;
        }
    }
}
