package dev.lokivr.render;

import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Runtime fallback texture generator (spec 2).
 *
 * The rule is: never a missing (pink/black) texture. If a texture is absent from
 * the jar, we synthesise it here, deterministically, from its name.
 *
 * This mirrors tools/gen_textures.py closely enough that the runtime fallback and
 * the build-time art look like the same art direction (same palettes, same shapes).
 */
public final class TextureGenerator {

    private static final Map<String, Supplier<BufferedImage>> RECIPES = new HashMap<>();

    private TextureGenerator() {}

    static {
        RECIPES.put("vr_badge", () -> badge(0xFF0B0F1A, 0xFF5AA9FF));
        RECIPES.put("vr_badge_monochrome", () -> badge(0xFF000000, 0xFFF5F5F5));
        RECIPES.put("vr_badge_horizon", () -> badge(0xFF0B0F1A, 0xFF5AA9FF));
        RECIPES.put("vr_badge_amber", () -> badge(0xFF1A1508, 0xFFF2D675));
        RECIPES.put("backrooms_wall", () -> noise(64, 0xC4AD5E, 12, "backrooms_wall"));
        RECIPES.put("backrooms_floor", () -> noise(64, 0x807660, 16, "backrooms_floor"));
        RECIPES.put("chaser", TextureGenerator::chaser);
        RECIPES.put("skeleton_joint", () -> dot(8, 0xFF5ADCFF));
    }

    /** True if we know how to synthesise this texture name (without extension). */
    public static boolean canGenerate(String name) {
        return RECIPES.containsKey(strip(name));
    }

    /**
     * @param name texture name or path, e.g. "gui/vr_badge" or "vr_badge.png"
     * @return never null: an unknown name gets a themed checker, not magenta
     */
    public static BufferedImage generate(String name) {
        String key = strip(name);
        Supplier<BufferedImage> s = RECIPES.get(key);
        if (s != null) return s.get();

        // generic fallback: a soft themed panel with a corner mark so it is obvious
        // in-game that this is generated, but still looks intentional.
        if (key.startsWith("icon_")) return dockIcon(key);
        if (key.startsWith("panel_") || key.startsWith("tablet_")) return panel(key);
        return noise(16, 0x2A3348, 8, key);
    }

    // ------------------------------------------------------------- recipes
    private static BufferedImage badge(int bg, int fg) {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        fillRounded(img, 1, 1, 30, 30, 7, (bg & 0x00FFFFFF) | 0xDC000000);
        outlineRounded(img, 1, 1, 30, 30, 7, fg);
        // V
        line(img, 7, 8, 11, 23, fg);
        line(img, 11, 23, 15, 8, fg);
        // R
        line(img, 18, 8, 18, 23, fg);
        line(img, 18, 8, 25, 8, fg);
        line(img, 25, 8, 25, 15, fg);
        line(img, 18, 15, 25, 15, fg);
        line(img, 22, 15, 27, 23, fg);
        return img;
    }

    private static BufferedImage chaser() {
        BufferedImage img = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        fillEllipse(img, 18, 4, 46, 34, 0xFF12100E);
        fillRect(img, 22, 30, 42, 62, 0xFF12100E);
        fillEllipse(img, 24, 16, 30, 22, 0xFFFFECA0);
        fillEllipse(img, 34, 16, 40, 22, 0xFFFFECA0);
        return img;
    }

    private static BufferedImage dot(int size, int argb) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        fillEllipse(img, 0, 0, size - 1, size - 1, argb);
        return img;
    }

    private static BufferedImage panel(String key) {
        int bg = key.endsWith("monochrome") ? 0xFF000000
                : key.endsWith("amber") ? 0xFF1A1508 : 0xFF0B0F1A;
        int fg = key.endsWith("monochrome") ? 0xFFF5F5F5
                : key.endsWith("amber") ? 0xFFF2D675 : 0xFF5AA9FF;
        BufferedImage img = new BufferedImage(256, 180, BufferedImage.TYPE_INT_ARGB);
        fillRounded(img, 0, 0, 255, 179, 14, (bg & 0x00FFFFFF) | 0xF0000000);
        outlineRounded(img, 0, 0, 255, 179, 14, fg);
        return img;
    }

    private static BufferedImage dockIcon(String key) {
        BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        int bg = key.contains("amber") ? 0xFF1A1508 : 0xFF0B0F1A;
        int fg = key.contains("amber") ? 0xFFF2D675 : 0xFF5AA9FF;
        fillRounded(img, 0, 0, 31, 31, 8, (bg & 0x00FFFFFF) | 0xEB000000);
        outlineRounded(img, 0, 0, 31, 31, 8, fg);
        fillEllipse(img, 9, 9, 22, 22, fg);   // generic glyph
        return img;
    }

    private static BufferedImage noise(int size, int base, int variance, String seedName) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        long seed = hash(seedName);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                long h = hash(seed + x * 31L + y * 131L);
                int n = (int) (h % (variance * 2 + 1)) - variance;
                int r = clamp((base >> 16 & 0xFF) + n);
                int g = clamp((base >> 8 & 0xFF) + n);
                int b = clamp((base & 0xFF) + n);
                img.setRGB(x, y, 0xFF000000 | (r << 16) | (g << 8) | b);
            }
        }
        return img;
    }

    // ------------------------------------------------------------ primitives
    private static void fillRounded(BufferedImage img, int x0, int y0, int x1, int y1, int r, int argb) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                if (insideRounded(x, y, x0, y0, x1, y1, r)) img.setRGB(x, y, argb);
            }
        }
    }

    private static void outlineRounded(BufferedImage img, int x0, int y0, int x1, int y1, int r, int argb) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                if (insideRounded(x, y, x0, y0, x1, y1, r) && !insideRounded(x, y, x0 + 1, y0 + 1, x1 - 1, y1 - 1, r - 1)) {
                    img.setRGB(x, y, argb);
                }
            }
        }
    }

    private static boolean insideRounded(int x, int y, int x0, int y0, int x1, int y1, int r) {
        int cx = Math.max(x0 + r, Math.min(x, x1 - r));
        int cy = Math.max(y0 + r, Math.min(y, y1 - r));
        int dx = x - cx, dy = y - cy;
        return dx * dx + dy * dy <= r * r;
    }

    private static void fillRect(BufferedImage img, int x0, int y0, int x1, int y1, int argb) {
        for (int y = Math.max(0, y0); y <= Math.min(img.getHeight() - 1, y1); y++)
            for (int x = Math.max(0, x0); x <= Math.min(img.getWidth() - 1, x1); x++)
                img.setRGB(x, y, argb);
    }

    private static void fillEllipse(BufferedImage img, int x0, int y0, int x1, int y1, int argb) {
        double cx = (x0 + x1) / 2.0, cy = (y0 + y1) / 2.0;
        double rx = Math.max(0.5, (x1 - x0) / 2.0), ry = Math.max(0.5, (y1 - y0) / 2.0);
        for (int y = Math.max(0, y0); y <= Math.min(img.getHeight() - 1, y1); y++)
            for (int x = Math.max(0, x0); x <= Math.min(img.getWidth() - 1, x1); x++) {
                double nx = (x - cx) / rx, ny = (y - cy) / ry;
                if (nx * nx + ny * ny <= 1.0) img.setRGB(x, y, argb);
            }
    }

    private static void line(BufferedImage img, int x0, int y0, int x1, int y1, int argb) {
        int dx = Math.abs(x1 - x0), dy = Math.abs(y1 - y0);
        int sx = x0 < x1 ? 1 : -1, sy = y0 < y1 ? 1 : -1;
        int err = dx - dy;
        while (true) {
            if (x0 >= 0 && y0 >= 0 && x0 < img.getWidth() && y0 < img.getHeight()) img.setRGB(x0, y0, argb);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 > -dy) { err -= dy; x0 += sx; }
            if (e2 < dx) { err += dx; y0 += sy; }
        }
    }

    private static int clamp(int v) { return v < 0 ? 0 : Math.min(255, v); }

    private static long hash(String s) {
        long h = 1125899906842597L;
        for (int i = 0; i < s.length(); i++) h = 31 * h + s.charAt(i);
        return Math.abs(h);
    }

    private static String strip(String name) {
        String n = name.replace('\\', '/');
        int slash = n.lastIndexOf('/');
        if (slash >= 0) n = n.substring(slash + 1);
        if (n.endsWith(".png")) n = n.substring(0, n.length() - 4);
        return n;
    }
}
