package dev.lokivr.mc;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.screen.InsertOverlayScreen;
import dev.lokivr.mc.screen.QuestHomeScreen;
import dev.lokivr.mc.screen.VrSettingsScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Client entrypoint.
 *
 * fabric.mod.json lists BOTH entrypoints:
 *   "main"   -> dev.lokivr.mc.LokiVrMod            (server + client, does nothing but register packets)
 *   "client" -> dev.lokivr.mc.LokiVrClient         (this class)
 *
 * IMPORTANT for Modrinth: the mod is marked "client_only" in the environment,
 * but the *same jar* is safe on servers because LokiVrMod never touches client
 * classes. That is what lets a vanilla server accept players who run LokiVR.
 */
public final class LokiVrClient implements ClientModInitializer {
    public static final String MOD_ID = "lokivr";
    public static final Logger LOG = LoggerFactory.getLogger("LokiVR");

    private static boolean initialized;

    @Override
    public void onInitializeClient() {
        LokiCore.init();                 // config, themes, texture manifest, protocol hub
        LokiKeys.register();
        LokiKeys.insertMenu   = KeyBindingHelper.registerKeyBinding(LokiKeys.insertMenu);
        LokiKeys.homeMenu     = KeyBindingHelper.registerKeyBinding(LokiKeys.homeMenu);
        LokiKeys.toggleVr     = KeyBindingHelper.registerKeyBinding(LokiKeys.toggleVr);
        LokiKeys.snapPhoto    = KeyBindingHelper.registerKeyBinding(LokiKeys.snapPhoto);
        LokiKeys.leftTrigger  = KeyBindingHelper.registerKeyBinding(LokiKeys.leftTrigger);
        LokiKeys.rightTrigger = KeyBindingHelper.registerKeyBinding(LokiKeys.rightTrigger);

        LokiCore.tracking().start();          // opens the configured transport
        LokiCapture.ensureAttached(MinecraftClient.getInstance());
        LokiClientNet.register();
        LokiBadgeRenderer.register();
        LokiHud.register();

        ClientTickEvents.END_CLIENT_TICK.register(LokiVrClient::onEndTick);
        initialized = true;
        LOG.info("[LokiVR] client ready (theme={}, vr={})",
                LokiCore.config().theme, LokiCore.state().vrEnabled());
    }

    private static void onEndTick(MinecraftClient mc) {
        if (!initialized || mc.player == null) return;

        // Tracking data must be pushed every tick regardless of which screen is open,
        // so the skeleton preview keeps moving inside the Insert overlay.
        LokiCore.tickTracking(mc.getLastFrameDuration() / 20.0);

        while (LokiKeys.insertMenu.wasPressed()) {
            toggleInsertOverlay(mc);
        }
        while (LokiKeys.homeMenu.wasPressed()) {
            openHome(mc);
        }
        while (LokiKeys.toggleVr.wasPressed()) {
            LokiCore.state().toggleVr();
            // Singleplayer only: the mixin VrStateMixin mirrors this into the game options.
            if (mc.isInSingleplayer()) LokiCore.state().applySingleplayerOverrides(mc);
        }
        while (LokiKeys.snapPhoto.wasPressed()) {
            LokiCapture.take("screen");   // captured at the end of this frame
        }
    }

    private static void toggleInsertOverlay(MinecraftClient mc) {
        if (mc.currentScreen instanceof InsertOverlayScreen overlay) {
            overlay.close();
            return;
        }
        // Insert must also work while the Quest shell is open (spec 6).
        mc.setScreen(new InsertOverlayScreen(mc.currentScreen));
    }

    private static void openHome(MinecraftClient mc) {
        if (mc.currentScreen instanceof QuestHomeScreen) {
            mc.setScreen(null);
            return;
        }
        // Home is a *shell*: we remember where the player came from so that
        // "MC" in the dock can drop them right back.
        mc.setScreen(new QuestHomeScreen(mc.currentScreen));
    }

    /** Used by the dock's "MC" tile and by the settings screen's back button. */
    public static void openSettings(MinecraftClient mc) {
        mc.setScreen(new VrSettingsScreen(mc.currentScreen));
    }
}
