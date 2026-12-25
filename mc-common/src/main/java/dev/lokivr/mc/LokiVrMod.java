package dev.lokivr.mc;

import dev.lokivr.core.LokiCore;
import net.fabricmc.api.ModInitializer;

/**
 * Common (both sides) entrypoint.
 *
 * Nothing in here touches client-only classes, so the SAME jar can be dropped
 * into a server's mods folder. On a vanilla server the mod is simply absent and
 * players still get local VR; the only lost feature is the badge / friend sync
 * for other players (see docs/ARCHITECTURE.md, "graceful degradation").
 */
public final class LokiVrMod implements ModInitializer {
    @Override
    public void onInitialize() {
        LokiCore.init();

        // Server side of the friend/badge/minigame channel.
        // This is the ONLY networking call here; everything else is client-only,
        // which is what keeps this jar safe on a dedicated server.
        LokiServerNet.register();
    }
}
