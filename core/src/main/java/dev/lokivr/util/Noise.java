package dev.lokivr.util;

/**
 * Deterministic value noise + a seeded LCG. No dependencies, same output on
 * every JVM, so a Backrooms seed produces the identical maze for all players.
 */
public final class Noise {
    private Noise() {}

    public static final class Lcg {
        private long state;
        public Lcg(long seed) { this.state = seed == 0 ? 0x9E3779B97F4A7C15L : seed; }
        public long nextLong() {
            state = state * 6364136223846793005L + 1442695040888963407L;
            return state;
        }
        public int nextInt(int bound) { return (int) Math.floorMod(nextLong(), (long) bound); }
        public double nextDouble() { return (nextLong() >>> 11) * 0x1.0p-53; }
        public boolean chance(int percent) { return nextInt(100) < percent; }
    }

    public static double value2(long seed, double x, double y) {
        long h = hash(seed, (long) Math.floor(x), (long) Math.floor(y));
        return (h >>> 11) * 0x1.0p-53;
    }

    public static double smooth2(long seed, double x, double y) {
        double x0 = Math.floor(x), y0 = Math.floor(y);
        double fx = x - x0, fy = y - y0;
        double u = fx * fx * (3 - 2 * fx);
        double v = fy * fy * (3 - 2 * fy);
        double a = value2(seed, x0, y0), b = value2(seed, x0 + 1, y0);
        double c = value2(seed, x0, y0 + 1), d = value2(seed, x0 + 1, y0 + 1);
        return Lerp.lerp(Lerp.lerp(a, b, u), Lerp.lerp(c, d, u), v);
    }

    private static long hash(long seed, long x, long y) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33; h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33; h *= 0xc4ceb9fe1a85ec53L;
        return h ^ (h >>> 33);
    }
}
