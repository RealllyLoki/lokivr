package dev.lokivr.physics;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.tracking.TrackingService;
import dev.lokivr.tracking.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Grab & throw (spec 5).
 *
 * Design notes:
 *  - The grabbed object is NOT teleported to the hand each frame; it chases the
 *    hand with a critically-damped spring. Teleporting feels like the object is
 *    welded to you and kills the illusion of mass.
 *  - Throw velocity is the hand velocity at the moment of release, scaled by
 *    throwPower, so a flick throws far and a slow release drops.
 */
public final class GrabThrowSystem {

    private final LokiConfig cfg;
    private final TrackingService tracking;
    private final List<Grabbable> world = new ArrayList<>();

    private Grabbable held;
    private boolean heldByLeftHand;
    private Vec3 holdOffset = Vec3.ZERO;

    public GrabThrowSystem(LokiConfig cfg, TrackingService tracking) {
        this.cfg = cfg;
        this.tracking = tracking;
    }

    public void setCandidates(List<Grabbable> candidates) {
        world.clear();
        world.addAll(candidates);
    }

    public Grabbable held() { return held; }
    public boolean isHolding() { return held != null; }
    public boolean heldByLeftHand() { return heldByLeftHand; }

    /** Try to grab whatever is nearest to that hand, within grabReach. */
    public boolean tryGrab(boolean left) {
        if (!cfg.grabEnabled || held != null) return false;
        Vec3 hand = left ? tracking.latest().leftHand : tracking.latest().rightHand;

        Grabbable best = null;
        double bestDist = cfg.grabReach;
        for (Grabbable g : world) {
            if (!g.canGrab() || !permitted(g)) continue;
            double d = g.position().sub(hand).length() - g.boundingRadius();
            if (d < bestDist) { bestDist = d; best = g; }
        }
        if (best == null) return false;

        held = best;
        heldByLeftHand = left;
        holdOffset = best.position().sub(hand);
        return true;
    }

    /** Release; if the hand was moving, throw. */
    public void release(boolean left) {
        if (held == null) return;
        Vec3 v = tracking.handVelocity(left, 3).mul(cfg.throwPower).clampLength(cfg.maxThrowSpeed);
        held.applyImpulse(v);
        held = null;
    }

    /** Per-tick: move the held object toward the hand with a spring. */
    public void tick(double dt) {
        if (held == null) return;
        Vec3 hand = heldByLeftHand ? tracking.latest().leftHand : tracking.latest().rightHand;
        Vec3 target = hand.add(holdOffset);
        double k = 1.0 - dev.lokivr.util.Lerp.clamp01(cfg.grabSmoothing);
        Vec3 next = held.position().lerp(target, 1.0 - k);
        held.setPosition(next);
    }

    private boolean permitted(Grabbable g) {
        return switch (g.kind()) {
            case PLAYER -> cfg.allowGrabPlayers;
            case ENTITY -> cfg.allowGrabEntities;
            case BLOCK, PROP -> cfg.allowGrabBlocks;
        };
    }
}
