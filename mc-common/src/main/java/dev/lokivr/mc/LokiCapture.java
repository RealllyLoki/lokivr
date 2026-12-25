package dev.lokivr.mc;

import net.minecraft.client.MinecraftClient;

import java.nio.file.Path;

import dev.lokivr.core.LokiCore;

/**
 * Photo capture (spec 4).
 *
 * Minecraft 1.21.11 has no public "give me the framebuffer pixels" API, so we read
 * the main framebuffer with glReadPixels right after a frame is drawn. That is
 * exactly what vanilla's screenshot does internally; we just keep the pixels in
 * memory and hand them to the PhotoLibrary instead of writing Screenshots/.
 *
 * Called from LokiCaptureHook (mixin on GameRenderer.render, TAIL) so the buffer
 * is guaranteed complete.
 */
public final class LokiCapture {

    private static final java.util.concurrent.atomic.AtomicBoolean PENDING =
            new java.util.concurrent.atomic.AtomicBoolean();
    private static String pendingSource = "screen";

    private LokiCapture() {}

    /** Queue a capture for the end of this frame. */
    public static void take(String source) {
        pendingSource = source;
        PENDING.set(true);
    }

    public static boolean isPending() { return PENDING.get(); }

    /** Called by the mixin with the GL framebuffer id. */
    public static void readFramebuffer(int framebufferId, int width, int height) {
        if (!PENDING.compareAndSet(true, false)) return;
        if (width <= 0 || height <= 0) return;

        int[] pixels = new int[width * height];
        try {
            org.lwjgl.opengl.GL11.glBindTexture(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, 0);
            org.lwjgl.opengl.GL11.glReadPixels(0, 0, width, height,
                    org.lwjgl.opengl.GL12.GL_BGRA, org.lwjgl.opengl.GL11.GL_UNSIGNED_BYTE,
                    java.nio.IntBuffer.wrap(pixels));
        } catch (Throwable t) {
            return;   // capture must never crash the game
        }

        // GL origin is bottom-left: flip rows so the photo is the right way up.
        int[] flipped = new int[pixels.length];
        for (int y = 0; y < height; y++) {
            System.arraycopy(pixels, y * width, flipped, (height - 1 - y) * width, width);
        }

        int maxW = LokiCore.config().media.photoMaxWidth;
        if (width > maxW) {
            flipped = downscale(flipped, width, height, maxW);
            width = maxW;
            height = flipped.length / maxW;
        }
        LokiCore.snapFromClient(width, height, flipped, pendingSource);
    }

    private static int[] downscale(int[] src, int sw, int sh, int targetW) {
        double ratio = (double) sw / targetW;
        int tw = targetW;
        int th = (int) (sh / ratio);
        int[] out = new int[tw * th];
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                int sx = (int) (x * ratio), sy = (int) (y * ratio);
                out[y * tw + x] = src[Math.min(sh - 1, sy) * sw + Math.min(sw - 1, sx)];
            }
        }
        return out;
    }

    /** The PNG writer handed to the PhotoLibrary at startup. */
    public static dev.lokivr.media.PhotoStorage storage(Path dir) {
        return (preferredName, width, height, argb) -> {
            try {
                java.nio.file.Files.createDirectories(dir);
                java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(
                        width, height, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                img.setRGB(0, 0, width, height, argb, 0, width);
                java.nio.file.Path out = dir.resolve(preferredName);
                javax.imageio.ImageIO.write(img, "png", out.toFile());
                return preferredName;
            } catch (Exception e) {
                return null;
            }
        };
    }

    public static void ensureAttached(MinecraftClient mc) {
        Path dir = LokiCore.config().mediaDir;
        LokiCore.attachMedia(dir, storage(dir));
    }
}
