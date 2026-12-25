package dev.lokivr.theme;

/**
 * ARGB colours per theme. Values match tools/gen_textures.py so build-time art
 * and runtime UI never disagree.
 */
public record ThemePalette(
        int background,
        int surface,
        int foreground,
        int muted,
        int accent,
        int accentSecondary,
        boolean grayscale
) {
    public static ThemePalette of(Theme t) {
        return switch (t) {
            case MONOCHROME -> new ThemePalette(
                    0xFF000000, 0xFF1A1A1A, 0xFFF5F5F5, 0xFF8A8A8A,
                    0xFFFFFFFF, 0xFFBDBDBD, true);
            case HORIZON_GLASS -> new ThemePalette(
                    0xFF0B0F1A, 0xFF1B2540, 0xFFEAF1FF, 0xFF8CA0C4,
                    0xFF5AA9FF, 0xFFA96BFF, false);
            case BACKROOMS_AMBER -> new ThemePalette(
                    0xFF1A1508, 0xFF4A3A12, 0xFFF2D675, 0xFFB79A4E,
                    0xFFC9A227, 0xFFF0C24A, false);
        };
    }

    /** Converts an arbitrary colour to the theme's treatment (greyscale for noir). */
    public int adapt(int argb) {
        if (!grayscale) return argb;
        int a = (argb >>> 24) & 0xFF;
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        int l = (int) (0.2126 * r + 0.7152 * g + 0.0722 * b);
        return (a << 24) | (l << 16) | (l << 8) | l;
    }
}
