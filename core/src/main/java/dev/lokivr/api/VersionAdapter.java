package dev.lokivr.api;

import dev.lokivr.core.RuntimeState;
import dev.lokivr.tracking.TrackingFrame;

/**
 * SPI between version-agnostic code (mc-common) and a concrete Minecraft version.
 *
 * EVERY method takes Object instead of a Minecraft type on purpose: mc-common must
 * compile against 1.21.10 AND 1.21.11 (and later 26.1), so it cannot name a symbol
 * that may be renamed. The adapter module casts internally.
 *
 * Register an implementation with META-INF/services/dev.lokivr.api.VersionAdapter.
 */
public interface VersionAdapter {

    /** e.g. "1.21.11" */
    String minecraftVersion();

    /** Writes the VR: ON/OFF flag into the world/options. Object = MinecraftClient. */
    void applyVrState(RuntimeState state, Object minecraftClient);

    /**
     * Draws the tracked skeleton (Insert overlay preview).
     * Object poseStack, int screenWidth/Height, TrackingFrame latest sample.
     */
    void renderSkeleton(Object poseStack, int width, int height, TrackingFrame frame, float partialTick);

    /** Draws the small VR chip next to a player's nameplate. Object = MatrixStack. */
    void renderBadge(Object matrixStack, String playerName, double x, double y, double scale);

    /** Opens a URL (YouTube / Google tiles). Object = Screen parent. Returns false if unsupported. */
    boolean openLink(Object parentScreen, String url);

    /** Jumps to the vanilla SelectWorldScreen. Object = Screen parent. */
    boolean openSelectWorld(Object parentScreen);

    /** Hides the vanilla hotbar while the tablet is open. Object = GuiRenderer/InGameHud. */
    void setHotbarHidden(Object inGameHud, boolean hidden);
}
