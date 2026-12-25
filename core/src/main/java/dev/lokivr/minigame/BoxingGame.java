package dev.lokivr.minigame;

import dev.lokivr.tracking.Vec3;

/**
 * Boxing: a punch lands when the fist crosses the opponent's guard sphere above
 * punchThreshold m/s. Blocking raises your guard sphere in front of the face.
 */
public final class BoxingGame {

    public final MatchState match = new MatchState(MatchState.Kind.BOXING);

    private final String[] fighters = new String[2];
    private final Vec3[] head = {new Vec3(0, 1.6, 0), new Vec3(0, 1.6, 3)};
    private final boolean[] blocking = new boolean[2];
    private final double[] hitCooldown = {0, 0};
    public double punchThreshold = 4.2;
    public double healthPerPlayer = 100;
    private final double[] health = {100, 100};

    public void setFighters(String a, String b) { fighters[0] = a; fighters[1] = b; }
    public void setHead(int index, Vec3 pos) { head[index] = pos; }
    public void setBlocking(int index, boolean b) { blocking[index] = b; }
    public double health(int index) { return health[index]; }

    /** @return true if the punch connected */
    public boolean punch(int attacker, Vec3 fist, Vec3 fistVelocity) {
        int target = 1 - attacker;
        if (hitCooldown[attacker] > 0) return false;
        if (fistVelocity.length() < punchThreshold) return false;
        if (fist.sub(head[target]).length() > 0.9) return false;

        hitCooldown[attacker] = 0.35;
        double damage = blocking[target] ? 4 : 11;
        health[target] = Math.max(0, health[target] - damage);
        if (health[target] <= 0) {
            match.addPoint(fighters[attacker]);
            health[0] = health[1] = healthPerPlayer;
        }
        return true;
    }

    public void tick(double dt) {
        match.roundTime += dt;
        for (int i = 0; i < 2; i++) hitCooldown[i] = Math.max(0, hitCooldown[i] - dt);
        if (match.roundTime > match.roundLimitSeconds) {
            int winner = health[0] >= health[1] ? 0 : 1;
            match.addPoint(fighters[winner]);
            health[0] = health[1] = healthPerPlayer;
        }
    }
}
