package dev.lokivr.mc;

import dev.lokivr.mc.net.BadgePayload;
import dev.lokivr.mc.net.FriendPayload;
import dev.lokivr.mc.net.MinigamePayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Server side: payload registry + the badge/friend relay.
 *
 * Registered from LokiVrMod, which never touches a client class, so a dedicated
 * server can host LokiVR players even with this jar installed server-side.
 */
public final class LokiServerNet {

    private LokiServerNet() {}

    public static void register() {
        // S2C
        PayloadTypeRegistry.playS2C().register(BadgePayload.ID, BadgePayload.CODEC);
        PayloadTypeRegistry.playS2C().register(FriendPayload.ID, FriendPayload.CODEC);
        PayloadTypeRegistry.playS2C().register(MinigamePayload.ID, MinigamePayload.CODEC);

        // C2S
        PayloadTypeRegistry.playC2S().register(FriendPayload.ID, FriendPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(MinigamePayload.ID, MinigamePayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(FriendPayload.ID, (payload, context) ->
                context.server().execute(() -> handleFriend(context.player(), payload)));

        // "hello" travels as a MinigamePayload with type 9 (see LokiClientNet.sendHello)
        ServerPlayNetworking.registerGlobalReceiver(MinigamePayload.ID, (payload, context) -> {
            if (payload.type() != 9) return;
            context.server().execute(() -> broadcastBadge(context.server(), context.player(), true));
        });
    }

    public static void broadcastBadge(MinecraftServer server, ServerPlayerEntity player, boolean vr) {
        BadgePayload payload = new BadgePayload(player.getUuid(), vr);
        for (ServerPlayerEntity target : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(target, payload);
        }
    }

    private static void handleFriend(ServerPlayerEntity from, FriendPayload p) {
        // Validation lives here: same server, not self, and only the actions a client may start.
        ServerPlayerEntity target = from.server.getPlayerManager().getPlayer(p.name());
        if (target == null || target == from) return;
        ServerPlayNetworking.send(target, new FriendPayload(
                p.action(), from.getUuid(), from.getName().getString(), "vr"));
    }
}
