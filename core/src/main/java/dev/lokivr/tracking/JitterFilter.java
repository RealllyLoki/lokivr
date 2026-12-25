package dev.lokivr.tracking;

/**
 * One-Euro filter (Casiez et al. 2012).
 *
 * Chosen over a plain lerp because a fixed smoothing either lags fast swings
 * (bad for throwing) or jitters at rest (bad for the skeleton preview). One-Euro
 * adapts the cutoff to the signal speed: slow = heavy smoothing, fast = almost none.
 */
public final class JitterFilter {

    private final double minCutoff;
    private final double beta;
    private final double dCutoff;

    private double prevValue;
    private double prevDeriv;
    private boolean primed;

    public JitterFilter(double minCutoffHz, double beta) {
        this(minCutoffHz, beta, 1.0);
    }

    public JitterFilter(double minCutoffHz, double beta, double dCutoffHz) {
        this.minCutoff = Math.max(1e-4, minCutoffHz);
        this.beta = beta;
        this.dCutoff = Math.max(1e-4, dCutoffHz);
    }

    public double filter(double value, double dt) {
        if (!primed) { primed = true; prevValue = value; return value; }
        dt = Math.max(1e-5, dt);

        double rawDeriv = (value - prevValue) / dt;
        double aD = alpha(dt, dCutoff);
        double deriv = aD * rawDeriv + (1 - aD) * prevDeriv;
        prevDeriv = deriv;

        double cutoff = minCutoff + beta * Math.abs(deriv);
        double a = alpha(dt, cutoff);
        double out = a * value + (1 - a) * prevValue;
        prevValue = out;
        return out;
    }

    public void reset() { primed = false; prevDeriv = 0; }

    private static double alpha(double dt, double cutoff) {
        double tau = 1.0 / (2 * Math.PI * cutoff);
        return 1.0 / (1.0 + tau / dt);
    }

    /** Filters a whole Vec3 through three independent channels. */
    public static final class Vec3Filter {
        private final JitterFilter fx, fy, fz;

        public Vec3Filter(double minCutoff, double beta) {
            fx = new JitterFilter(minCutoff, beta);
            fy = new JitterFilter(minCutoff, beta);
            fz = new JitterFilter(minCutoff, beta);
        }

        public Vec3 filter(Vec3 v, double dt) {
            return new Vec3(fx.filter(v.x(), dt), fy.filter(v.y(), dt), fz.filter(v.z(), dt));
        }

        public void reset() { fx.reset(); fy.reset(); fz.reset(); }
    }
}
