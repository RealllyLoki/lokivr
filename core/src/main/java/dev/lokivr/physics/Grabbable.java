package dev.lokivr.physics;

import dev.lokivr.tracking.Vec3;

/**
 * Anything the player can hold. Implemented by the MC-side entity wrapper and by
 * the mini-game props, so the grab code never needs to know what it is holding.
 */
public interface Grabbable {

    enum Kind { PROP, ENTITY, PLAYER, BLOCK }

    Kind kind();

    Vec3 position();

    void setPosition(Vec3 pos);

    /** Applies a throw impulse. Called once, on release. */
    void applyImpulse(Vec3 impulse);

    /** Half-size used for the reach test. */
    default double boundingRadius() { return 0.4; }

    /** Whether this specific object may be grabbed right now (permissions, states). */
    default boolean canGrab() { return true; }
}
