package dev.lokivr.mc.screen;

import dev.lokivr.core.LokiCore;
import dev.lokivr.core.RuntimeState;
import dev.lokivr.mc.LokiUi;
import dev.lokivr.mc.LokiVrClient;
import dev.lokivr.media.PhotoEntry;
import dev.lokivr.social.FriendEntry;
import dev.lokivr.theme.Theme;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * The Meta-Quest-style home shell (spec 3/6).
 *
 * Layout: a wide glass main window (wallpaper photo, friend strip, theme
 * selector) with a floating dock underneath: YouTube, Google, MC, Tennis, Boxing,
 * Photo, Friends, Theme, Settings.
 *
 * It is a *shell*: it remembers where it was opened from, so the MC tile can drop
 * the player back exactly where they were.
 */
public class QuestHomeScreen extends Screen {

    private static final int DOCK = 44;
    private static final int DOCK_GAP = 8;

    private final Screen parent;
    private int panelX, panelY, panelW, panelH;
    private int dockX, dockY, dockW;
    private int openAnim;      // 0..1 smooth open

    private final DockEntry[] entries = new DockEntry[]{
            new DockEntry("youtube", "lokivr.dock.youtube"),
            new DockEntry("google", "lokivr.dock.google"),
            new DockEntry("mc", "lokivr.dock.mc"),
            new DockEntry("tennis", "lokivr.dock.tennis"),
            new DockEntry("boxing", "lokivr.dock.boxing"),
            new DockEntry("photo", "lokivr.dock.photo"),
            new DockEntry("friends", "lokivr.dock.friends"),
            new DockEntry("theme", "lokivr.dock.theme"),
            new DockEntry("settings", "lokivr.dock.settings"),
    };

    private record DockEntry(String icon, String labelKey) {}

    public QuestHomeScreen(Screen parent) {
        super(Text.translatable("lokivr.quest.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelW = Math.min(this.width - 80, 520);
        panelH = Math.min(this.height - 140, 260);
        panelX = (this.width - panelW) / 2;
        panelY = 24;

        dockW = entries.length * DOCK + (entries.length - 1) * DOCK_GAP;
        dockX = (this.width - dockW) / 2;
        dockY = panelY + panelH + 18;

        LokiCore.state().setQuestShellOpen(true);
    }

    @Override
    public void removed() {
        LokiCore.state().setQuestShellOpen(false);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        openAnim = Math.min(1, openAnim + 6);

        // dim the world behind the shell (Vivecraft-ish depth cue)
        ctx.fill(0, 0, this.width, this.height, 0x66000000);

        renderMainWindow(ctx, mouseX, mouseY);
        renderDock(ctx, mouseX, mouseY);

        // VR status pill + theme pill in the corners
        RuntimeState st = LokiCore.state();
        LokiUi.pill(ctx, this.textRenderer, 12, 12,
                LokiUi.t(st.vrEnabled() ? "lokivr.hud.vr_on" : "lokivr.hud.vr_off"), st.vrEnabled());
        LokiUi.pill(ctx, this.textRenderer, this.width - 12 - this.textRenderer.getWidth(
                        LokiUi.t(LokiCore.themes().current().translationKey)) - 12, 12,
                LokiUi.t(LokiCore.themes().current().translationKey), true);

        ctx.drawCenteredTextWithShadow(this.textRenderer,
                LokiUi.t("lokivr.quest.hint"), this.width / 2, this.height - 14, 0xFF9AA6BF);

        super.render(ctx, mouseX, mouseY, delta);
    }

    private void renderMainWindow(DrawContext ctx, int mouseX, int mouseY) {
        LokiUi.glassPanel(ctx, panelX, panelY, panelW, panelH, 16);

        ctx.drawText(this.textRenderer, LokiUi.t("lokivr.quest.title"),
                panelX + 14, panelY + 12, LokiCore.themes().foreground(), false);

        // left column: wallpaper photo (spec 4 - photo used inside the Quest UI)
        int photoW = panelW / 2 - 20;
        int photoH = panelH - 60;
        int photoX = panelX + 14, photoY = panelY + 36;
        ctx.fill(photoX, photoY, photoX + photoW, photoY + photoH,
                LokiUi.withAlpha(LokiCore.themes().surface(), 0xE0));
        ctx.drawBorder(photoX, photoY, photoW, photoH, LokiCore.themes().muted());
        String wallpaper = LokiCore.media().wallpaper();
        if (wallpaper.isEmpty()) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, LokiUi.t("lokivr.quest.no_photo"),
                    photoX + photoW / 2, photoY + photoH / 2 - 4, LokiCore.themes().muted());
        } else {
            // The photo itself is drawn by the photo widget (lazy texture load).
            PhotoWidget.renderPhoto(ctx, wallpaper, photoX + 2, photoY + 2, photoW - 4, photoH - 4);
        }

        // right column: friend strip + theme selector summary
        int rx = panelX + panelW / 2 + 6;
        ctx.drawText(this.textRenderer, LokiUi.t("lokivr.friends.title"),
                rx, panelY + 36, LokiCore.themes().accent(), false);
        List<FriendEntry> friends = List.copyOf(LokiCore.friends().all());
        int rowY = panelY + 52;
        int shown = 0;
        for (FriendEntry f : friends) {
            if (shown++ >= 6) break;
            ctx.drawText(this.textRenderer, Text.literal(f.name), rx, rowY, LokiCore.themes().foreground(), false);
            ctx.drawText(this.textRenderer, LokiUi.t(f.statusKey()), rx + 90, rowY,
                    f.online ? LokiCore.themes().accent2() : LokiCore.themes().muted(), false);
            if (f.vrEnabled) LokiUi.vrBadge(ctx, rx + 150, rowY - 2, 10);
            rowY += 14;
        }
        if (friends.isEmpty()) {
            ctx.drawText(this.textRenderer, LokiUi.t("lokivr.friends.empty"),
                    rx, rowY, LokiCore.themes().muted(), false);
        }
    }

    private void renderDock(DrawContext ctx, int mouseX, int mouseY) {
        LokiUi.glassPanel(ctx, dockX - 8, dockY - 8, dockW + 16, DOCK + 28, 18);
        for (int i = 0; i < entries.length; i++) {
            DockEntry e = entries[i];
            int x = dockX + i * (DOCK + DOCK_GAP);
            boolean hovered = LokiUi.inside(mouseX, mouseY, x, dockY, DOCK, DOCK);
            Identifier icon = Identifier.of("lokivr",
                    "textures/gui/icon_" + e.icon() + "_" + LokiCore.themes().current().id + ".png");
            LokiUi.dockTile(ctx, this.textRenderer, x, dockY, DOCK, icon, e.labelKey(), hovered);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < entries.length; i++) {
            int x = dockX + i * (DOCK + DOCK_GAP);
            if (LokiUi.inside(mouseX, mouseY, x, dockY, DOCK, DOCK)) {
                activate(entries[i].icon());
                return true;
            }
        }
        // clicking the wallpaper opens the photo picker
        if (LokiUi.inside(mouseX, mouseY, panelX + 14, panelY + 36, panelW / 2 - 20, panelH - 60)) {
            activate("photo");
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void activate(String id) {
        if (this.client == null) return;
        switch (id) {
            case "youtube" -> LokiUi.openUrl(this.client, "https://www.youtube.com");
            case "google" -> LokiUi.openUrl(this.client, "https://www.google.com");
            case "mc" -> this.close();   // back to the world / previous screen
            case "tennis" -> this.client.setScreen(new MinigameLobbyScreen(this, MinigameLobbyScreen.Kind.TENNIS));
            case "boxing" -> this.client.setScreen(new MinigameLobbyScreen(this, MinigameLobbyScreen.Kind.BOXING));
            case "photo" -> this.client.setScreen(new PhotoGalleryScreen(this));
            case "friends" -> this.client.setScreen(new FriendsScreen(this));
            case "theme" -> LokiCore.themes().request(LokiCore.themes().current().next(),
                    LokiCore.config().themeFadeMs);
            case "settings" -> this.client.setScreen(new VrSettingsScreen(this));
            default -> { }
        }
        // persist the theme choice immediately (theme tile)
        if ("theme".equals(id)) {
            LokiCore.config().theme = LokiCore.themes().current().id;
            LokiCore.config().save();
        }
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }

    @Override
    public boolean shouldPause() { return false; }
}
