package dev.lokivr.core;

import dev.lokivr.backrooms.BackroomsWorld;
import dev.lokivr.config.LokiConfig;
import dev.lokivr.media.PhotoLibrary;
import dev.lokivr.minigame.MinigameManager;
import dev.lokivr.net.ProtocolHub;
import dev.lokivr.social.FriendRegistry;
import dev.lokivr.theme.ThemeManager;
import dev.lokivr.tracking.TrackingService;

/**
 * Service locator + lifecycle for the pure-Java engine.
 *
 * Why a locator and not DI? Because Minecraft mods get constructed by the mod
 * loader in an order we do not control, and a static hub is the only thing that
 * reliably survives classloader quirks on both client and (dedicated) server.
 *
 * Everything reachable from here is Minecraft-free. That is deliberate: the
 * whole gameplay simulation can be unit-tested headless (see core/src/test).
 */
public final class LokiCore {
    public static final String MOD_ID = "lokivr";
    public static final String VERSION = "0.1.0";

    private static LokiConfig config;
    private static RuntimeState state;
    private static ThemeManager themes;
    private static TrackingService tracking;
    private static ProtocolHub protocol;
    private static FriendRegistry friends;
    private static PhotoLibrary photos;
    private static MinigameManager minigames;
    private static BackroomsWorld backrooms;

    private static boolean initialized;

    private LokiCore() {}

    public static synchronized void init() {
        if (initialized) return;
        initialized = true;

        config   = LokiConfig.loadOrCreate();
        state    = new RuntimeState();
        themes   = new ThemeManager(config.theme);
        protocol = new ProtocolHub();
        tracking = new TrackingService(protocol, config.tracking);
        friends  = new FriendRegistry();
        friends.setPath(config.configPath.resolveSibling("friends.json"));
        friends.load();
        photos   = new PhotoLibrary(config.media);
        minigames = new MinigameManager();
        backrooms = new BackroomsWorld(config.backrooms);

        // Apply persisted theme once, before any screen renders.
        themes.setImmediate(config.theme);
    }

    // ---------------------------------------------------------------- accessors
    public static LokiConfig config()        { return config; }
    public static RuntimeState state()       { return state; }
    public static ThemeManager themes()      { return themes; }
    public static TrackingService tracking() { return tracking; }
    public static ProtocolHub protocol()     { return protocol; }
    public static FriendRegistry friends()   { return friends; }
    public static PhotoLibrary media()       { return photos; }
    public static MinigameManager minigames(){ return minigames; }
    public static BackroomsWorld backrooms() { return backrooms; }

    /** Called once per client tick from LokiVrClient. dt is in seconds. */
    public static void tickTracking(double dt) {
        protocol.pump();
        tracking.tick(dt);
        minigames.tick(dt);
        themes.tick(dt);          // smooth theme cross-fade (250 ms)
        state.tick(dt);
    }

    /** Called by the MC side once it has a media directory and a PNG writer. */
    public static void attachMedia(java.nio.file.Path mediaDir, dev.lokivr.media.PhotoStorage storage) {
        photos.attach(mediaDir, storage);
    }

    /** Called by the MC side when a capture is ready (pixels from the framebuffer). */
    public static void snapFromClient(int width, int height, int[] argb, String source) {
        photos.add(source, width, height, argb);
    }

    public static void saveAll() {
        config.save();
        friends.save();
        photos.saveIndex();
    }
}
