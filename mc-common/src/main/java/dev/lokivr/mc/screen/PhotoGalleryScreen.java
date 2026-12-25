package dev.lokivr.mc.screen;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import dev.lokivr.media.PhotoEntry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Gallery for photos taken from the mod (spec 4).
 * Click a photo to make it the Quest shell wallpaper, or delete it.
 */
public class PhotoGalleryScreen extends Screen {

    private static final int TILE = 84;
    private final Screen parent;

    public PhotoGalleryScreen(Screen parent) {
        super(Text.translatable("lokivr.photos.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.translatable("lokivr.photos.snap"), b -> {
            if (this.client != null) snap();
            clearAndInit();
        }).dimensions(this.width / 2 - 150, this.height - 32, 140, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(this.width / 2 + 10, this.height - 32, 140, 20).build());
    }

    private void snap() {
        // The actual framebuffer capture happens in the client helper so this screen
        // stays a pure UI class.
        dev.lokivr.mc.LokiCapture.take("quest");
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, this.width, this.height, LokiUi.withAlpha(LokiCore.themes().background(), 0xE8));
        ctx.drawCenteredTextWithShadow(this.textRenderer, this.title, this.width / 2, 16,
                LokiCore.themes().foreground());

        List<PhotoEntry> photos = LokiCore.media().photos();
        int cols = Math.max(1, (this.width - 40) / (TILE + 8));
        for (int i = 0; i < photos.size(); i++) {
            PhotoEntry p = photos.get(i);
            int x = 20 + (i % cols) * (TILE + 8);
            int y = 40 + (i / cols) * (TILE + 8);
            boolean selected = p.fileName.equals(LokiCore.media().wallpaper());
            ctx.drawBorder(x - 1, y - 1, TILE + 2, TILE + 2,
                    selected ? LokiCore.themes().accent() : LokiCore.themes().muted());
            PhotoWidget.renderPhoto(ctx, p.fileName, x, y, TILE, TILE);
            if (selected) {
                ctx.drawText(this.textRenderer, LokiUi.t("lokivr.photos.active"),
                        x + 2, y + TILE - 12, LokiCore.themes().accent(), false);
            }
        }
        if (photos.isEmpty()) {
            ctx.drawCenteredTextWithShadow(this.textRenderer, LokiUi.t("lokivr.photos.empty"),
                    this.width / 2, this.height / 2, LokiCore.themes().muted());
        }
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<PhotoEntry> photos = LokiCore.media().photos();
        int cols = Math.max(1, (this.width - 40) / (TILE + 8));
        for (int i = 0; i < photos.size(); i++) {
            int x = 20 + (i % cols) * (TILE + 8);
            int y = 40 + (i / cols) * (TILE + 8);
            if (LokiUi.inside(mouseX, mouseY, x, y, TILE, TILE)) {
                PhotoEntry p = photos.get(i);
                if (button == 1) {          // right click = delete (with the list staying in sync)
                    LokiCore.media().remove(p.id);
                    PhotoWidget.invalidate(p.fileName);
                } else {
                    LokiCore.media().setWallpaper(p.fileName);
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        if (this.client != null) this.client.setScreen(parent);
    }
}
