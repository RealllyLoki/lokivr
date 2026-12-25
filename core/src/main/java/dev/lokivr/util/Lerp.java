package dev.lokivr.util;

/** Small maths helpers shared by the engine (no MC types). */
public final class Lerp {
    private Lerp() {}

    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }
    public static float lerp(float a, float b, float t)     { return a + (b - a) * t; }
    public static double clamp(double v, double lo, double hi) { return v < lo ? lo : Math.min(v, hi); }
    public static float clamp(float v, float lo, float hi)     { return v < lo ? lo : Math.min(v, hi); }
    public static double clamp01(double v) { return clamp(v, 0, 1); }

    /** Frame-rate independent exponential smoothing. */
    public static double damp(double current, double target, double lambda, double dt) {
        return lerp(current, target, 1.0 - Math.exp(-lambda * dt));
    }

    public static double easeOutCubic(double t) {
        double u = 1 - clamp01(t);
        return 1 - u * u * u;
    }

    public static double easeInOutQuad(double t) {
        t = clamp01(t);
        return t < 0.5 ? 2 * t * t : 1 - Math.pow(-2 * t + 2, 2) / 2;
    }
}
