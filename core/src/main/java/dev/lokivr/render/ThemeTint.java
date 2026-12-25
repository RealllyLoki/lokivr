package dev.lokivr.render;

/**
 * Applies a theme to an already-loaded texture, at runtime, without regenerating
 * PNGs: the Siyah-Beyaz theme needs every icon grayscaled, the amber theme needs a
 * warm multiply. Done on int[] pixels so it is cheap enough for a 64px icon.
 */
public final class ThemeTint {
    private ThemeTint() {}

    public static int[] apply(int[] argb, boolean grayscale, int tintColor, double tintStrength) {
        int tr = (tintColor >> 16) & 0xFF, tg = (tintColor >> 8) & 0xFF, tb = tintColor & 0xFF;
        int[] out = new int[argb.length];
        for (int i = 0; i < argb.length; i++) {
            int c = argb[i];
            int a = (c >>> 24) & 0xFF;
            int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
            if (grayscale) {
                int l = (int) (0.2126 * r + 0.7152 * g + 0.0722 * b);
                r = g = b = l;
            }
            if (tintStrength > 0) {
                r = (int) (r * (1 - tintStrength) + r * (tr / 255.0) * tintStrength);
                g = (int) (g * (1 - tintStrength) + g * (tg / 255.0) * tintStrength);
                b = (int) (b * (1 - tintStrength) + b * (tb / 255.0) * tintStrength);
            }
            out[i] = (a << 24) | (r << 16) | (g << 8) | b;
        }
        return out;
    }
}
