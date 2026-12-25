package dev.lokivr.mc.net;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.UUID;

/**
 * Server -> client: "this player has LokiVR active".
 *
 * Kept deliberately tiny (17 bytes): sent on join and on change, the client
 * caches it in a concurrent map for the nameplate / TAB badge.
 */
public record BadgePayload(UUID player, boolean vr) implements CustomPayload {

    public static final CustomPayload.Id<BadgePayload> ID = LokiPayloads.badgeId();

    public static final PacketCodec<PacketByteBuf, BadgePayload> CODEC = PacketCodec.of(
            (value, buf) -> { buf.writeUuid(value.player); buf.writeBoolean(value.vr); },
            buf -> new BadgePayload(buf.readUuid(), buf.readBoolean()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
}
