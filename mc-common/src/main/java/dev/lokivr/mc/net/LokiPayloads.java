package dev.lokivr.mc.net;

import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/**
 * Custom payload ids.
 *
 * NOTE 1.21.11: CustomPayload + CustomPayload.Id is the 1.20.5+ API and is
 * unchanged in 1.21.11. The old `PacketByteBuf` channel is gone; every payload
 * carries its own PacketCodec and is registered through PayloadTypeRegistry
 * (see LokiServerNet.register()).
 */
public final class LokiPayloads {
    private LokiPayloads() {}

    public static final Identifier HELLO_ID    = Identifier.of("lokivr", "hello");
    public static final Identifier BADGE_ID    = Identifier.of("lokivr", "badge");
    public static final Identifier FRIEND_ID   = Identifier.of("lokivr", "friend");
    public static final Identifier MINIGAME_ID = Identifier.of("lokivr", "minigame");
    public static final Identifier POSE_ID     = Identifier.of("lokivr", "pose");

    public static CustomPayload.Id<BadgePayload> badgeId() { return new CustomPayload.Id<>(BADGE_ID); }
}
