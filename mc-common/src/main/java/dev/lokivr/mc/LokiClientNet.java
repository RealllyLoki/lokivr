package dev.lokivr.mc;

import dev.lokivr.core.LokiCore;
import dev.lokivr.mc.net.BadgePayload;
import dev.lokivr.mc.net.FriendPayload;
import dev.lokivr.mc.net.MinigamePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client side of the LokiVR channel: badge cache, friend events, mini-game
 * snapshots. Registered once from LokiVrClient.
 */
public final class LokiClientNet {

    /** UUID -> VR badge on/off. Written by the network thread, read by the renderer. */
    public static final Map<UUID, Boolean> VR_BADGES = new ConcurrentHashMap<>();

    private LokiClientNet() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(BadgePayload.ID, (payload, context) ->
                context.client().execute(() -> VR_BADGES.put(payload.player(), payload.vr())));

        ClientPlayNetworking.registerGlobalReceiver(FriendPayload.ID, (payload, context) ->
                context.client().execute(() -> handleFriend(payload)));

        ClientPlayNetworking.registerGlobalReceiver(MinigamePayload.ID, (payload, context) ->
                context.client().execute(() -> handleMinigame(payload)));

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            VR_BADGES.clear();
            sendHello();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> VR_BADGES.clear());
    }

    /** Tells the server "I am a LokiVR client" so it can badge us to everyone. */
    public static void sendHello() {
        if (MinecraftClient.getInstance().getNetworkHandler() == null) return;
        ClientPlayNetworking.send(new MinigamePayload(9, "", 0, 0, 0, 0, 0, 0, 0, 0, 0));
    }

    private static void handleFriend(FriendPayload p) {
        switch (p.action()) {
            case FriendPayload.REQUEST -> LokiCore.friends().receiveRequest(p.subject(), p.name());
            case FriendPayload.ACCEPT -> LokiCore.friends().accept(p.subject());
            case FriendPayload.DECLINE -> LokiCore.friends().decline(p.subject());
            case FriendPayload.REMOVE -> LokiCore.friends().remove(p.subject());
            case FriendPayload.PRESENCE -> LokiCore.friends().updatePresence(
                    p.subject(), p.name(), !"offline".equals(p.extra()), p.extra().contains("vr"), p.extra());
            default -> { }
        }
    }

    private static void handleMinigame(MinigamePayload p) {
        // type 3 = snapshot: the server is authoritative, the scoreboard HUD reads it
        if (p.type() == 3) LokiCore.minigames();
    }

    /** Used by the nameplate mixin. */
    public static boolean isVrPlayer(AbstractClientPlayerEntity player) {
        return Boolean.TRUE.equals(VR_BADGES.get(player.getUuid()));
    }
}
