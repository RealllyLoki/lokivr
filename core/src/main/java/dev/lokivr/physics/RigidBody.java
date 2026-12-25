package dev.lokivr.physics;

import dev.lokivr.tracking.Vec3;

/**
 * Tiny fixed-step rigid body for grabbed props, tennis balls and thrown items.
 * Not a physics engine: just enough for feel, and cheap enough to run for 64
 * objects at 120 Hz.
 */
public final class RigidBody {

    public Vec3 position;
    public Vec3 velocity = Vec3.ZERO;
    public double radius = 0.25;
    public double gravity = -18.0;      // blocks/s^2, matches MC's feel
    public double drag = 0.02;
    public double restitution = 0.45;
    public boolean resting;

    public RigidBody(Vec3 position) { this.position = position; }

    public void step(double dt) {
        if (resting) return;
        velocity = velocity.add(new Vec3(0, gravity * dt, 0));
        velocity = velocity.mul(1 - drag);
        position = position.add(velocity.mul(dt));
    }

    /** Bounce off a horizontal surface at height y. */
    public void collideFloor(double y) {
        if (position.y() - radius <= y) {
            position = new Vec3(position.x(), y + radius, position.z());
            velocity = new Vec3(velocity.x(), -velocity.y() * restitution, velocity.z());
            if (Math.abs(velocity.y()) < 0.4) { velocity = new Vec3(velocity.x() * 0.9, 0, velocity.z() * 0.9); }
            resting = velocity.length() < 0.05;
        }
    }
}
