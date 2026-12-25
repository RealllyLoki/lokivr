package dev.lokivr.physics;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.tracking.TrackingService;
import dev.lokivr.tracking.Vec3;

/**
 * Gorilla Tag style locomotion (spec 5).
 *
 * The player has no stick input: you move by pushing the world away with your
 * hands. We integrate the *downward/into-surface* component of each hand's
 * velocity while it is in contact with a surface.
 *
 * The result is expressed as a per-tick delta the mixin applies to the player,
 * so vanilla movement, collisions and anti-cheat all keep working.
 */
public final class GorillaMovement {

    private final LokiConfig cfg;
    private final TrackingService tracking;

    private Vec3 velocity = Vec3.ZERO;
    private Vec3 pendingDelta = Vec3.ZERO;
    private boolean leftContact;
    private boolean rightContact;

    public GorillaMovement(LokiConfig cfg, TrackingService tracking) {
        this.cfg = cfg;
        this.tracking = tracking;
    }

    public void setContact(boolean left, boolean right) {
        this.leftContact = left;
        this.rightContact = right;
    }

    public Vec3 velocity() { return velocity; }
    public Vec3 consumeDelta() {
        Vec3 d = pendingDelta;
        pendingDelta = Vec3.ZERO;
        return d;
    }

    /**
     * @param surfaceNormal normal of the surface each hand touches (or null)
     */
    public void tick(double dt, Vec3 leftNormal, Vec3 rightNormal) {
        if (!cfg.gorillaEnabled) return;

        Vec3 push = Vec3.ZERO;
        if (leftContact && leftNormal != null)  push = push.add(pushFrom(tracking.handVelocity(true, 2), leftNormal));
        if (rightContact && rightNormal != null) push = push.add(pushFrom(tracking.handVelocity(false, 2), rightNormal));

        if (push.length() > 1e-4) {
            velocity = velocity.add(push.mul(cfg.pushStrength * dt));
            velocity = new Vec3(velocity.x(), velocity.y() + cfg.jumpBoost * push.length() * dt, velocity.z());
        }

        velocity = velocity.mul(Math.max(0, 1 - cfg.friction * dt));
        if (velocity.y() < 0 && (leftContact || rightContact)) {
            velocity = new Vec3(velocity.x(), velocity.y() * (1 - cfg.climbFactor), velocity.z());
        }
        velocity = velocity.clampLength(cfg.maxSpeed);

        pendingDelta = velocity.mul(dt);
    }

    private static Vec3 pushFrom(Vec3 handVel, Vec3 normal) {
        double into = handVel.dot(normal);
        if (into >= 0) return Vec3.ZERO;           // moving away from the surface
        return normal.mul(into);                    // push opposite the normal
    }

    public void reset() {
        velocity = Vec3.ZERO;
        pendingDelta = Vec3.ZERO;
    }
}
