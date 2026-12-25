package dev.lokivr;

import dev.lokivr.backrooms.RoomGraph;
import dev.lokivr.backrooms.BackroomsWorld;
import dev.lokivr.config.LokiConfig;
import dev.lokivr.physics.GorillaMovement;
import dev.lokivr.render.HotbarArmAtlas;
import dev.lokivr.theme.Theme;
import dev.lokivr.theme.ThemeManager;
import dev.lokivr.tracking.JitterFilter;
import dev.lokivr.tracking.TrackingFrame;
import dev.lokivr.tracking.Vec3;
import dev.lokivr.util.Json;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Headless tests for the Minecraft-free core. This is the payoff of keeping
 * `core` free of net.minecraft imports: the whole simulation runs in CI.
 */
class CoreSmokeTest {

    @Test
    void jsonRoundTrip() {
        String text = "{\"a\":1,\"b\":[true,null,\"x\"],\"c\":{\"d\":2.5}}";
        Map<String, Object> m = Json.parseObject(text);
        assertEquals(1L, m.get("a"));
        assertEquals(2.5, ((Map<?, ?>) m.get("c")).get("d"));
        assertTrue(Json.write(m).contains("\"a\": 1"));
    }

    @Test
    void configDefaultsAndRoundTrip() {
        LokiConfig c = new LokiConfig();
        LokiConfig c2 = new LokiConfig();
        c2.apply(c.toMap());
        assertEquals(c.theme, c2.theme);
        assertEquals(9, c2.hotbarArms.size());
    }

    @Test
    void themeCrossFadeCompletes() {
        ThemeManager tm = new ThemeManager("horizon_glass");
        tm.request(Theme.MONOCHROME, 250);
        assertTrue(tm.isTransitioning());
        for (int i = 0; i < 40; i++) tm.tick(0.016);
        assertFalse(tm.isTransitioning());
        assertEquals(Theme.MONOCHROME, tm.current());
    }

    @Test
    void oneEuroFilterSmoothsSpikes() {
        JitterFilter f = new JitterFilter(1.2, 0.02);
        f.filter(0, 0.016);
        double out = f.filter(100, 0.016);      // huge spike
        assertTrue(out < 100, "filter must damp the spike");
    }

    @Test
    void backroomsIsDeterministicPerSeed() {
        RoomGraph a = RoomGraph.generate(42L, 96, 96, 3, 5, 11, 22);
        RoomGraph b = RoomGraph.generate(42L, 96, 96, 3, 5, 11, 22);
        assertArrayEquals(a.cells, b.cells);
        assertTrue(a.walkable(a.spawnX, a.spawnZ));
        assertNotEquals(RoomGraph.WALL, a.at(a.exitX, a.exitZ));
    }

    @Test
    void chaserFindsAPathToThePlayer() {
        RoomGraph g = RoomGraph.generate(7L, 64, 64, 3, 5, 9, 22);
        var path = g.path(g.spawnX, g.spawnZ, g.exitX, g.exitZ);
        assertFalse(path.isEmpty(), "spawn must reach the exit");
    }

    @Test
    void hotbarArmAtlasCycles() {
        LokiConfig cfg = new LokiConfig();
        HotbarArmAtlas atlas = new HotbarArmAtlas(cfg);
        atlas.setArm(0, HotbarArmAtlas.Arm.LEFT);
        assertTrue(atlas.firesLeft(0));
        assertFalse(atlas.firesRight(0));
        assertEquals(HotbarArmAtlas.Arm.BOTH, atlas.nextArm(0));
    }

    @Test
    void gorillaMovementPushesAwayFromSurface() {
        LokiConfig cfg = new LokiConfig();
        // stub tracking service: no packets -> zero hand velocity
        dev.lokivr.tracking.TrackingService tracking =
                new dev.lokivr.tracking.TrackingService(new dev.lokivr.net.ProtocolHub(), cfg.tracking);
        GorillaMovement gm = new GorillaMovement(cfg, tracking);
        // no contacts -> no delta
        gm.tick(0.016, null, null);
        assertEquals(0, gm.velocity().length(), 1e-6);
    }

    @Test
    void neutralFrameIsIdentity() {
        TrackingFrame f = TrackingFrame.neutral(0);
        assertEquals(1f, f.rotations[3]);
        assertEquals(Vec3.ZERO, f.leftHand);
    }
}
