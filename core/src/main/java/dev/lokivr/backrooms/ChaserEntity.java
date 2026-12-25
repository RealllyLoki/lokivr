package dev.lokivr.backrooms;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.tracking.Vec3;
import dev.lokivr.util.Lerp;

import java.util.List;

/**
 * The chaser: a state machine with sight, hearing and a pathfinder over the
 * generated Backrooms grid.
 *
 * IDLE -> PATROL -> SUSPICIOUS -> HUNT -> CATCH -> (round reset)
 */
public final class ChaserEntity {

    public enum State { IDLE, PATROL, SUSPICIOUS, HUNT, CATCH }

    private final LokiConfig cfg;
    private final RoomGraph graph;

    private double x, z;
    private State state = State.PATROL;
    private double suspicion;          // 0..1
    private double catchCooldown;
    private List<int[]> currentPath;
    private int pathIndex;
    private double repathTimer;

    public ChaserEntity(LokiConfig cfg, RoomGraph graph, int startX, int startZ) {
        this.cfg = cfg;
        this.graph = graph;
        this.x = startX + 0.5;
        this.z = startZ + 0.5;
    }

    public double x() { return x; }
    public double z() { return z; }
    public State state() { return state; }
    public double suspicion() { return suspicion; }
    public boolean hasCaught() { return state == State.CATCH; }

    /**
     * @param playerPos player position
     * @param playerVel player velocity (for the noise model: running is louder)
     * @param dt seconds
     * @return true the frame the player is caught (fire the fail/respawn flow once)
     */
    public boolean tick(Vec3 playerPos, Vec3 playerVel, double dt) {
        if (catchCooldown > 0) { catchCooldown -= dt; if (state == State.CATCH) state = State.PATROL; }

        double dx = playerPos.x() - x, dz = playerPos.z() - z;
        double dist = Math.hypot(dx, dz);

        // --- perception -------------------------------------------------
        boolean inSight = dist <= cfg.chaserSightRange && angleOk(dx, dz, playerPos);
        double noise = playerVel.length() * 0.15;      // running is audible
        double gain = inSight ? 1.4 : (noise > 0.5 ? 0.35 * noise : 0);
        suspicion = Lerp.clamp01(suspicion + gain * dt - (inSight ? 0 : 0.25 * dt));

        state = switch (state) {
            case CATCH -> State.CATCH;
            case HUNT -> suspicion > 0.15 ? State.HUNT : State.SUSPICIOUS;
            case SUSPICIOUS -> suspicion > 0.75 ? State.HUNT : (suspicion < 0.1 ? State.PATROL : State.SUSPICIOUS);
            default -> suspicion > 0.4 ? State.SUSPICIOUS : State.PATROL;
        };

        // --- movement ---------------------------------------------------
        double speed = switch (state) {
            case HUNT -> cfg.chaserSpeed * 1.55;
            case SUSPICIOUS -> cfg.chaserSpeed * 0.85;
            case CATCH -> 0;
            default -> cfg.chaserSpeed * 0.45;
        };

        repathTimer -= dt;
        if (repathTimer <= 0 || currentPath == null) {
            repathTimer = state == State.HUNT ? 0.35 : 1.6;
            int tx, tz;
            if (state == State.HUNT || state == State.SUSPICIOUS) {
                tx = (int) Math.floor(playerPos.x());
                tz = (int) Math.floor(playerPos.z());
            } else {
                int[] c = graph.farCell(new dev.lokivr.util.Noise.Lcg(System.nanoTime()), 6);
                tx = c[0]; tz = c[1];
            }
            currentPath = graph.path((int) Math.floor(x), (int) Math.floor(z), tx, tz);
            pathIndex = 0;
        }

        if (currentPath != null && pathIndex < currentPath.size() && speed > 0) {
            int[] target = currentPath.get(pathIndex);
            double txp = target[0] + 0.5, tzp = target[1] + 0.5;
            double vx = txp - x, vz = tzp - z;
            double len = Math.hypot(vx, vz);
            if (len < 0.08) {
                pathIndex++;
            } else {
                x += (vx / len) * speed * dt;
                z += (vz / len) * speed * dt;
            }
        }

        // --- catch ------------------------------------------------------
        if (dist < 1.1 && catchCooldown <= 0) {
            state = State.CATCH;
            catchCooldown = 3.0;
            suspicion = 0;
            return true;
        }
        return false;
    }

    private boolean angleOk(double dx, double dz, Vec3 playerPos) {
        // The chaser "looks" along its current path direction; if it has no path,
        // it sees everywhere within range (Backrooms rules are not fair).
        if (currentPath == null || pathIndex >= currentPath.size()) return true;
        int[] t = currentPath.get(pathIndex);
        double fx = (t[0] + 0.5) - x, fz = (t[1] + 0.5) - z;
        double fl = Math.hypot(fx, fz);
        if (fl < 1e-4) return true;
        double dot = (dx * fx + dz * fz) / (Math.hypot(dx, dz) * fl);
        double cosHalf = Math.cos(Math.toRadians(cfg.chaserSightAngle / 2.0));
        return dot >= cosHalf;
    }

    public void reset(int startX, int startZ) {
        x = startX + 0.5; z = startZ + 0.5;
        state = State.PATROL;
        suspicion = 0;
        currentPath = null;
        pathIndex = 0;
        repathTimer = 0;
        catchCooldown = 0;
    }
}
