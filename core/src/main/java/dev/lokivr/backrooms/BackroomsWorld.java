package dev.lokivr.backrooms;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.tracking.Vec3;

/**
 * One Backrooms round: layout + chaser + director + score.
 * The MC side asks this class what to do and mirrors it into the world.
 */
public final class BackroomsWorld {

    public enum Phase { IDLE, RUNNING, CAUGHT, ESCAPED }

    private final LokiConfig cfg;

    private RoomGraph graph;
    private ChaserEntity chaser;
    private final ChaseDirector director;
    private Phase phase = Phase.IDLE;
    private long seed;
    private int round;
    private double elapsed;

    public BackroomsWorld(LokiConfig cfg) {
        this.cfg = cfg;
        this.director = new ChaseDirector(cfg);
    }

    public Phase phase() { return phase; }
    public RoomGraph graph() { return graph; }
    public ChaserEntity chaser() { return chaser; }
    public ChaseDirector director() { return director; }
    public long seed() { return seed; }
    public int round() { return round; }
    public double elapsed() { return elapsed; }

    public void start(long requestedSeed) {
        this.seed = requestedSeed != 0 ? requestedSeed : System.nanoTime();
        this.round++;
        this.elapsed = 0;
        this.graph = RoomGraph.generate(seed, 96, 96,
                cfg.backrooms.corridorWidth, cfg.backrooms.roomSizeMin,
                cfg.backrooms.roomSizeMax, cfg.backrooms.loopChancePercent);

        int[] far = graph.farCell(new dev.lokivr.util.Noise.Lcg(seed), 40);
        this.chaser = new ChaserEntity(cfg, graph, far[0], far[1]);
        this.director.reset();
        this.phase = Phase.RUNNING;
    }

    /**
     * @return true the frame the round ended (caught or escaped)
     */
    public boolean tick(Vec3 playerPos, Vec3 playerVel, double dt) {
        if (phase != Phase.RUNNING) return false;
        elapsed += dt;

        boolean caught = chaser.tick(playerPos, playerVel, dt);
        director.tick(chaser, dt);

        if (caught) {
            phase = Phase.CAUGHT;
            return true;
        }
        int px = (int) Math.floor(playerPos.x()), pz = (int) Math.floor(playerPos.z());
        if (graph.at(px, pz) == RoomGraph.EXIT) {
            phase = Phase.ESCAPED;
            return true;
        }
        return false;
    }

    /** Round reset after a death (spec: standart respawn/round sıfırlama). */
    public void restart() {
        if (phase != Phase.CAUGHT) return;
        chaser.reset(graph.spawnX + 20, graph.spawnZ + 20);
        director.reset();
        elapsed = 0;
        phase = Phase.RUNNING;
    }

    public void stop() { phase = Phase.IDLE; }
}
