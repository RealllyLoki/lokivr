package dev.lokivr.api;

import java.util.Iterator;
import java.util.ServiceLoader;

/**
 * ServiceLoader-backed lookup, with a safe fallback so a missing/forgotten
 * adapter degrades instead of crashing the game.
 */
public final class VersionAdapters {
    private static VersionAdapter cached;
    private static boolean looked;

    private VersionAdapters() {}

    public static VersionAdapter current() {
        if (!looked) {
            looked = true;
            try {
                Iterator<VersionAdapter> it = ServiceLoader.load(VersionAdapter.class).iterator();
                if (it.hasNext()) cached = it.next();
            } catch (Throwable t) {
                cached = null;   // never let a broken adapter kill the client
            }
        }
        return cached;
    }

    /** Test/DI hook. */
    public static void override(VersionAdapter adapter) {
        looked = true;
        cached = adapter;
    }

    public static boolean available() {
        return current() != null;
    }
}
