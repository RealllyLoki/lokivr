package dev.lokivr.minigame;

import dev.lokivr.tracking.Vec3;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Owns the running mini-games. Server-authoritative: the server ticks the games
 * and pushes snapshots at 20 Hz; clients only send intents (swing / punch / serve).
 */
public final class MinigameManager {

    public enum Kind { TENNIS, BOXING }

    private final Map<String, TennisGame> tennis = new LinkedHashMap<>();
    private final Map<String, BoxingGame> boxing = new LinkedHashMap<>();

    public TennisGame tennis(String matchId) {
        return tennis.computeIfAbsent(matchId, k -> new TennisGame());
    }

    public BoxingGame boxing(String matchId) {
        return boxing.computeIfAbsent(matchId, k -> new BoxingGame());
    }

    public void end(String matchId) {
        tennis.remove(matchId);
        boxing.remove(matchId);
    }

    public void tick(double dt) {
        tennis.values().forEach(g -> g.tick(dt));
        boxing.values().forEach(g -> g.tick(dt));
    }

    // ---- intents (called from the network layer, both sides) --------------
    public void onSwing(String matchId, String player, Vec3 center, Vec3 normal) {
        tennis(matchId).swing(player, center, normal);
    }

    public void onPunch(String matchId, int side, Vec3 fist, Vec3 velocity) {
        boxing(matchId).punch(side, fist, velocity);
    }
}
