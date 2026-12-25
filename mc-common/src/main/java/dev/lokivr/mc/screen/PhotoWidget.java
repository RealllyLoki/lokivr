package dev.lokivr.mc.screen;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.LokiUi;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Draws a photo taken in-game inside the Quest shell (spec 4).
 *
 * Photos live on disk (config/lokivr/photos). They are loaded lazily into a
 * NativeImageBackedTexture the first time they are drawn, and cached by file name.
 * A missing/corrupt file shows the themed placeholder, never a crash.
 */
public final class PhotoWidget {

    private static final Map<String, Identifier> CACHE = new ConcurrentHashMap<>();
    private static final Identifier MISSING = Identifier.of("lokivr", "textures/gui/panel_horizon.png");

    private PhotoWidget() {}

    public static void renderPhoto(DrawContext ctx, String fileName, int x, int y, int w, int h) {
        Identifier id = texture(fileName);
        if (id == null) {
            ctx.drawBorder(x, y, w, h, LokiCore.themes().muted());
            return;
        }
        // Fit (letterbox) instead of stretch: photos keep their aspect ratio.
        ctx.drawTexture(net.minecraft.client.render.RenderLayer::getGuiTextured, id,
                x, y, 0, 0, w, h, w, h);
    }

    private static Identifier texture(String fileName) {
        Identifier cached = CACHE.get(fileName);
        if (cached != null) return cached;

        Path dir = LokiCore.config().mediaDir;
        Path file = dir.resolve(fileName);
        if (!Files.exists(file)) return null;

        try (InputStream in = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(in);
            NativeImageBackedTexture tex = new NativeImageBackedTexture(
                    () -> "lokivr_photo_" + fileName, image);
            Identifier id = Identifier.of("lokivr", "photos/" + sanitize(fileName));
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
            CACHE.put(fileName, id);
            return id;
        } catch (Exception e) {
            return null;   // corrupt photo -> placeholder, never a crash
        }
    }

    private static String sanitize(String name) {
        return name.replaceAll("[^a-zA-Z0-9._-]", "_").toLowerCase();
    }

    public static void invalidate(String fileName) { CACHE.remove(fileName); }
    public static void clear() { CACHE.clear(); }
}
