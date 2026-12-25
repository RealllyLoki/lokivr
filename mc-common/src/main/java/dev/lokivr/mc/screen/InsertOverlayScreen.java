package dev.lokivr.mc.screen;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import dev.lokivr.mc.LokiVrClient;
import dev.lokivr.render.TextureManifest;
import dev.lokivr.tracking.TrackingFrame;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

/**
 * The Insert overlay (spec 4/8): camera + skeleton preview at the bottom of the
 * screen, with a compact settings strip on the right.
 *
 * It is a real Screen (so key handling and mouse work) but it renders the world
 * behind it untouched, which is what makes it feel like an overlay and not a menu.
 */
public class InsertOverlayScreen extends Screen {

    private final Screen parent;
    private int anim;   // 0..1 slide-in

    public InsertOverlayScreen(Screen parent) {
        super(Text.translatable("lokivr.insert.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        LokiCore.state().setInsertOverlayOpen(true);
        // Make sure our textures are actually in the jar; if one is missing the
        // generator supplies it at runtime instead of a magenta square.
        TextureManifest manifest = TextureManifest.loadFromClasspath();
        if (!manifest.entries().isEmpty()) {
            LokiVrClient.LOG.debug("[LokiVR] {} textures declared", manifest.entries().size());
        }
    }

    @Override
    public void removed() {
        LokiCore.state().setInsertOverlayOpen(false);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        anim = Math.min(10, anim + 1);
        double ease = dev.lokivr.util.Lerp.easeOutCubic(anim / 10.0);

        LokiConfig cfg = LokiCore.config();
        int previewH = (int) (this.height * cfg.overlayHeightFraction);
        int previewW = (int) (previewH * 16.0 / 9.0);
        int previewX = 16;
        int previewY = (int) (this.height - previewH - 16 * ease);

        // camera / skeleton preview window
        LokiUi.glassPanel(ctx, previewX, previewY, previewW, previewH, 10);
        if (cfg.showCameraFeed) {
            ctx.drawText(this.textRenderer, LokiUi.t("lokivr.insert.camera"),
                    previewX + 8, previewY + 6, LokiCore.themes().muted(), false);
        }
        TrackingFrame frame = LokiCore.tracking().interpolate(this.client == null ? 0 : this.client.getTickDelta());
        var adapter = dev.lokivr.api.VersionAdapters.current();
        if (cfg.showSkeleton && adapter != null) {
            adapter.renderSkeleton(ctx, previewW - 16, previewH - 28, frame, delta);
        }

        // signal chip: stale tracking is shown honestly, not hidden
        boolean stale = LokiCore.tracking().stale();
        LokiUi.pill(ctx, this.textRenderer, previewX + previewW - 96, previewY + 6,
                LokiUi.t(stale ? "lokivr.insert.signal_lost" : "lokivr.insert.signal_ok"), !stale);

        // right-hand compact settings strip
        int stripX = previewX + previewW + 12;
        int stripW = Math.min(220, this.width - stripX - 16);
        int stripY = previewY;
        LokiUi.glassPanel(ctx, stripX, stripY, stripW, previewH, 10);
        int y = stripY + 8;
        ctx.drawText(this.textRenderer, this.title, stripX + 8, y, LokiCore.themes().foreground(), false);
        y += 16;

        y = toggleRow(ctx, stripX, y, stripW, "lokivr.settings.show_skeleton", cfg.showSkeleton);
        y = toggleRow(ctx, stripX, y, stripW, "lokivr.settings.show_joints", cfg.showJoints);
        y = toggleRow(ctx, stripX, y, stripW, "lokivr.settings.show_bones", cfg.showBones);
        y = toggleRow(ctx, stripX, y, stripW, "lokivr.settings.grab_enabled", cfg.grabEnabled);
        y = toggleRow(ctx, stripX, y, stripW, "lokivr.settings.gorilla_enabled", cfg.gorillaEnabled);
        y = toggleRow(ctx, stripX, y, stripW, "lokivr.settings.horror_shake", cfg.horrorShake);

        ctx.drawText(this.textRenderer,
                LokiUi.t("lokivr.insert.hint_home"), stripX + 8, stripY + previewH - 16,
                LokiCore.themes().muted(), false);

        super.render(ctx, mouseX, mouseY, delta);
    }

    /** One clickable On/Off row. Returns the next y. */
    private int toggleRow(DrawContext ctx, int x, int y, int w, String key, boolean value) {
        Text label = Text.translatable(key).append(Text.literal(": "))
                .append(Text.translatable(value ? "lokivr.common.on" : "lokivr.common.off"));
        ctx.fill(x + 6, y, x + w - 6, y + 14, LokiUi.withAlpha(LokiCore.themes().surface(), 0x80));
        ctx.drawText(this.textRenderer, label, x + 10, y + 3,
                value ? LokiCore.themes().foreground() : LokiCore.themes().muted(), false);
        return y + 16;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        LokiConfig cfg = LokiCore.config();
        int previewH = (int) (this.height * cfg.overlayHeightFraction);
        int previewW = (int) (previewH * 16.0 / 9.0);
        int stripX = 16 + previewW + 12;
        int stripW = Math.min(220, this.width - stripX - 16);
        int stripY = this.height - previewH - 16;

        int[] rows = new int[]{-1, -1, -1, -1, -1, -1};
        int y = stripY + 24;
        for (int i = 0; i < rows.length; i++) {
            if (LokiUi.inside(mouseX, mouseY, stripX + 6, y, stripW - 12, 14)) {
                switch (i) {
                    case 0 -> cfg.showSkeleton = !cfg.showSkeleton;
                    case 1 -> cfg.showJoints = !cfg.showJoints;
                    case 2 -> cfg.showBones = !cfg.showBones;
                    case 3 -> cfg.grabEnabled = !cfg.grabEnabled;
                    case 4 -> cfg.gorillaEnabled = !cfg.gorillaEnabled;
                    case 5 -> cfg.horrorShake = !cfg.horrorShake;
                    default -> { }
                }
                cfg.save();
                return true;
            }
            y += 16;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        LokiCore.config().save();
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
