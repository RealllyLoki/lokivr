package dev.lokivr.mc;

import dev.lokivr.core.LokiCore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * Shared drawing helpers for every LokiVR screen.
 *
 * All colours come from ThemeManager, so the three themes (including the
 * black/white Noir theme) are applied in exactly one place. Nothing here holds a
 * literal user-facing string: every label is a translation key.
 */
public final class LokiUi {

    public static final Identifier PANEL_GLASS = Identifier.of("lokivr", "textures/gui/panel_horizon.png");
    public static final Identifier PANEL_MONO  = Identifier.of("lokivr", "textures/gui/panel_monochrome.png");
    public static final Identifier PANEL_AMBER = Identifier.of("lokivr", "textures/gui/panel_amber.png");
    public static final Identifier BADGE        = Identifier.of("lokivr", "textures/item/vr_badge.png");

    private LokiUi() {}

    public static Text t(String key, Object... args) { return Text.translatable(key, args); }

    public static Identifier panelForCurrentTheme() {
        return switch (LokiCore.themes().current()) {
            case MONOCHROME -> PANEL_MONO;
            case BACKROOMS_AMBER -> PANEL_AMBER;
            case HORIZON_GLASS -> PANEL_GLASS;
        };
    }

    /** The Quest "glass" window: blurred panel + hairline border + accent line. */
    public static void glassPanel(DrawContext ctx, int x, int y, int w, int h, int radius) {
        var themes = LokiCore.themes();
        ctx.fill(x + 2, y + 2, x + w + 2, y + h + 2, 0x55000000);      // drop shadow
        ctx.fill(x, y, x + w, y + h, withAlpha(themes.background(), 0xF0));
        ctx.drawBorder(x, y, w, h, themes.accent());
        ctx.fill(x + 1, y + 1, x + w - 1, y + 2, withAlpha(themes.accent2(), 0x90));
    }

    /** A dock tile: icon + label underneath, with a hover glow. */
    public static void dockTile(DrawContext ctx, TextRenderer font, int x, int y, int size,
                                Identifier icon, String labelKey, boolean hovered) {
        var themes = LokiCore.themes();
        int bg = hovered ? withAlpha(themes.accent(), 0x60) : withAlpha(themes.surface(), 0xE0);
        ctx.fill(x, y, x + size, y + size, bg);
        ctx.drawBorder(x, y, size, size, hovered ? themes.accent() : themes.muted());
        if (icon != null) {
            ctx.drawTexture(RenderLayer::getGuiTextured, icon, x + 4, y + 4, 0, 0,
                    size - 8, size - 8, size - 8, size - 8);
        }
        Text label = t(labelKey);
        int tw = font.getWidth(label);
        ctx.drawText(font, label, x + size / 2 - tw / 2, y + size + 3, themes.foreground(), false);
    }

    /** Small pill used for VR: ON / VR: OFF and the theme name. */
    public static void pill(DrawContext ctx, TextRenderer font, int x, int y, Text label, boolean on) {
        var themes = LokiCore.themes();
        int w = font.getWidth(label) + 12;
        int bg = on ? withAlpha(themes.accent(), 0xC0) : withAlpha(themes.surface(), 0xC0);
        ctx.fill(x, y, x + w, y + 14, bg);
        ctx.drawBorder(x, y, w, 14, on ? themes.accent() : themes.muted());
        ctx.drawText(font, label, x + 6, y + 3, on ? themes.background() : themes.muted(), false);
    }

    /** The VR badge next to a nameplate / friend row. */
    public static void vrBadge(DrawContext ctx, int x, int y, int size) {
        ctx.drawTexture(RenderLayer::getGuiTextured, BADGE, x, y, 0, 0, size, size, size, size);
    }

    public static int withAlpha(int argb, int alpha) {
        return (alpha << 24) | (argb & 0x00FFFFFF);
    }

    /** Screen-space helper: is the cursor inside this rect? */
    public static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    /** Opens a URL through the current version adapter, falling back to vanilla. */
    public static void openUrl(MinecraftClient mc, String url) {
        var adapter = dev.lokivr.api.VersionAdapters.current();
        if (adapter != null && adapter.openLink(mc.currentScreen, url)) return;
        // 1.21.11: ConfirmLinkScreen is the vanilla way to open an external URL safely
        net.minecraft.client.gui.screen.ConfirmLinkScreen.open(mc.currentScreen, url);
    }
}
