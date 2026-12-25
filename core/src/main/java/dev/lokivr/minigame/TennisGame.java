package dev.lokivr.minigame;

import dev.lokivr.physics.RigidBody;
import dev.lokivr.tracking.Vec3;

/**
 * Tennis: a ball with real physics, a racket plane per player.
 * Hit = ball crosses the racket plane while moving toward it.
 */
public final class TennisGame {

    public final MatchState match = new MatchState(MatchState.Kind.TENNIS);

    private final RigidBody ball = new RigidBody(new Vec3(0, 1.2, 0));
    private double serveCooldown = 1.5;
    public String serverName = "";
    public String receiverName = "";

    public Vec3 ballPosition() { return ball.position; }

    public void serve(String player, Vec3 from) {
        if (serveCooldown > 0) return;
        ball.position = from;
        ball.velocity = new Vec3(0, 2.5, 9.0);
        ball.resting = false;
        serverName = player;
        serveCooldown = 1.5;
    }

    /**
     * @param hitter        who swung
     * @param racketCenter  hand position
     * @param racketNormal  hand forward vector
     * @return true if the ball was hit
     */
    public boolean swing(String hitter, Vec3 racketCenter, Vec3 racketNormal) {
        Vec3 toBall = ball.position.sub(racketCenter);
        double distanceToPlane = Math.abs(toBall.dot(racketNormal));
        if (distanceToPlane > 0.55 || toBall.length() > 1.9) return false;

        // reflect the ball away from the racket, plus the swing speed
        Vec3 dir = toBall.normalize().add(racketNormal.mul(0.6)).normalize();
        ball.velocity = dir.mul(14.0);
        ball.resting = false;
        serverName = hitter;
        return true;
    }

    public void tick(double dt) {
        serveCooldown = Math.max(0, serveCooldown - dt);
        match.roundTime += dt;
        ball.step(dt);
        ball.collideFloor(0);

        // ball out of the court -> point to the other side
        if (Math.abs(ball.position.z()) > 12 || Math.abs(ball.position.x()) > 6) {
            String winner = serverName.equals(receiverName) ? serverName : receiverName;
            match.addPoint(winner.isEmpty() ? "?" : winner);
            ball.position = new Vec3(0, 1.2, 0);
            ball.velocity = Vec3.ZERO;
            serveCooldown = 1.5;
        }
        if (match.roundTime > match.roundLimitSeconds) {
            match.addPoint(serverName);
        }
    }
}
