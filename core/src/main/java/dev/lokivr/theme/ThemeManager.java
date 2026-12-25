package dev.lokivr.theme;

import dev.lokivr.util.Lerp;

/**
 * Holds the active theme and cross-fades between themes.
 *
 * Cross-fade is done on the ARGB components, so a 250 ms switch looks like a
 * dissolve rather than a hard cut. Screens call {@link #blended()} every frame.
 */
public final class ThemeManager {

    private Theme current;
    private Theme previous;
    private double fade = 1.0;          // 1.0 = fully on current
    private double fadeSeconds = 0.25;

    public ThemeManager(String initialId) {
        this.current = Theme.byId(initialId);
        this.previous = this.current;
    }

    public Theme current() { return current; }

    /** Instant switch (config load, first frame). */
    public void setImmediate(String id) {
        current = Theme.byId(id);
        previous = current;
        fade = 1.0;
    }

    /** Smooth switch - what the theme selector in the Quest shell calls. */
    public void request(Theme next, double fadeMs) {
        if (next == current) return;
        previous = current;
        current = next;
        fadeSeconds = Math.max(0.0, fadeMs / 1000.0);
        fade = fadeSeconds <= 0 ? 1.0 : 0.0;
    }

    public void tick(double dt) {
        if (fade < 1.0) fade = Math.min(1.0, fade + dt / Math.max(0.001, fadeSeconds));
    }

    /** True while a theme transition is running (screens skip expensive effects). */
    public boolean isTransitioning() { return fade < 1.0; }

    public int background() { return blend(ThemePalette.of(previous).background(), ThemePalette.of(current).background()); }
    public int surface()    { return blend(ThemePalette.of(previous).surface(),    ThemePalette.of(current).surface()); }
    public int foreground() { return blend(ThemePalette.of(previous).foreground(), ThemePalette.of(current).foreground()); }
    public int muted()      { return blend(ThemePalette.of(previous).muted(),      ThemePalette.of(current).muted()); }
    public int accent()     { return blend(ThemePalette.of(previous).accent(),     ThemePalette.of(current).accent()); }
    public int accent2()    { return blend(ThemePalette.of(previous).accentSecondary(), ThemePalette.of(current).accentSecondary()); }

    /** Adapts a fixed colour (e.g. a photo frame) to the active theme. */
    public int adapt(int argb) { return ThemePalette.of(current).adapt(argb); }

    private int blend(int a, int b) {
        double t = Lerp.easeOutCubic(fade);
        int aa = (a >>> 24) & 0xFF, ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return ((int) Lerp.lerp(aa, ba, t) << 24)
                | ((int) Lerp.lerp(ar, br, t) << 16)
                | ((int) Lerp.lerp(ag, bg, t) << 8)
                | (int) Lerp.lerp(ab, bb, t);
    }
}
