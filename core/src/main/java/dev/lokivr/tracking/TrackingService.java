package dev.lokivr.tracking;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.net.FramePacket;
import dev.lokivr.net.ProtocolHub;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Turns raw transport frames into a clean, smoothed TrackingFrame per render tick.
 *
 * Pipeline: raw -> One-Euro jitter filter -> smoothing damp -> history (velocity).
 * History is what grab & throw and Gorilla Tag read: they need hand VELOCITY,
 * not just position.
 */
public final class TrackingService {

    private static final int HISTORY = 8;   // ~130 ms at 60 Hz

    private final ProtocolHub hub;
    private final LokiConfig.Tracking cfg;

    private final JitterFilter.Vec3Filter leftFilter;
    private final JitterFilter.Vec3Filter rightFilter;
    private final JitterFilter.Vec3Filter headFilter;

    private final Deque<HandSample> leftHistory = new ArrayDeque<>();
    private final Deque<HandSample> rightHistory = new ArrayDeque<>();

    private TrackingFrame latest = TrackingFrame.neutral(0);
    private TrackingFrame previous = latest;
    private boolean stale = true;
    private double timeSinceLastPacket;

    public TrackingService(ProtocolHub hub, LokiConfig.Tracking cfg) {
        this.hub = hub;
        this.cfg = cfg;
        this.leftFilter  = new JitterFilter.Vec3Filter(cfg.minCutoff, cfg.beta);
        this.rightFilter = new JitterFilter.Vec3Filter(cfg.minCutoff, cfg.beta);
        this.headFilter  = new JitterFilter.Vec3Filter(cfg.minCutoff, cfg.beta);
    }

    public void start() { hub.start(cfg); }
    public void stop()  { hub.stop(); }

    public TrackingFrame latest()   { return latest; }
    public TrackingFrame previous() { return previous; }
    public boolean stale()          { return stale; }

    /** Interpolated frame for rendering between ticks. */
    public TrackingFrame interpolate(float partialTick) {
        if (previous == null || latest == null) return latest;
        double t = dev.lokivr.util.Lerp.clamp01(partialTick);
        return latest.withHands(
                previous.leftHand.lerp(latest.leftHand, t),
                previous.rightHand.lerp(latest.rightHand, t),
                latest.leftGrip, latest.rightGrip);
    }

    public void tick(double dtSeconds) {
        FramePacket p = hub.latest();
        if (p == null) {
            stale = true;
            return;
        }

        long now = System.currentTimeMillis();
        stale = now - p.frame.timestampMs > cfg.staleAfterMs && now - p.frame.timestampMs > 0;
        timeSinceLastPacket += dtSeconds;

        TrackingFrame raw = p.frame;
        double dt = Math.max(1.0 / 240.0, dtSeconds);

        Vec3 lh = leftFilter.filter(raw.leftHand, dt);
        Vec3 rh = rightFilter.filter(raw.rightHand, dt);
        Vec3 hd = headFilter.filter(raw.headPosition, dt);

        // extra damping for the slow "smooth damping" slider
        if (cfg.smoothDamping > 0) {
            double k = 1.0 / (1.0 + cfg.smoothDamping * 8.0);
            lh = latest.leftHand.lerp(lh, 1 - k);
            rh = latest.rightHand.lerp(rh, 1 - k);
        }

        previous = latest;
        latest = raw.withHands(lh, rh, raw.leftGrip, raw.rightGrip);

        pushHistory(leftHistory, new HandSample(lh, now / 1000.0, raw.leftGrip));
        pushHistory(rightHistory, new HandSample(rh, now / 1000.0, raw.rightGrip));
    }

    /** Hand velocity in blocks/second, derived from the history buffer. */
    public Vec3 handVelocity(boolean left, int samplesBack) {
        Deque<HandSample> h = left ? leftHistory : rightHistory;
        if (h.size() < 2) return Vec3.ZERO;
        HandSample newest = h.peekLast();
        HandSample older = newest;
        int i = 0;
        for (HandSample s : h) {
            if (i++ == Math.max(0, h.size() - 1 - samplesBack)) { older = s; break; }
        }
        double dt = newest.timeSeconds() - older.timeSeconds();
        if (dt < 1e-4) return Vec3.ZERO;
        return newest.position().sub(older.position()).mul(1 / dt);
    }

    /** How long since a packet arrived, in seconds (drives the "signal lost" chip). */
    public double silenceSeconds() { return timeSinceLastPacket; }

    public void reset() {
        leftFilter.reset(); rightFilter.reset(); headFilter.reset();
        leftHistory.clear(); rightHistory.clear();
        latest = TrackingFrame.neutral(System.currentTimeMillis());
        previous = latest;
        stale = true;
        timeSinceLastPacket = 0;
    }

    private static void pushHistory(Deque<HandSample> d, HandSample s) {
        d.addLast(s);
        while (d.size() > HISTORY) d.removeFirst();
    }
}
