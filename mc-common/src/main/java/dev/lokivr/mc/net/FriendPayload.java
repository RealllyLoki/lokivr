package dev.lokivr.mc.net;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

import java.util.UUID;

/**
 * Friend system messages, both directions.
 * action: 0=request, 1=accept, 2=decline, 3=remove, 4=presence, 5=invite
 */
public record FriendPayload(int action, UUID subject, String name, String extra) implements CustomPayload {

    public static final int REQUEST = 0, ACCEPT = 1, DECLINE = 2, REMOVE = 3, PRESENCE = 4, INVITE = 5;

    public static final CustomPayload.Id<FriendPayload> ID = new CustomPayload.Id<>(LokiPayloads.FRIEND_ID);

    public static final PacketCodec<PacketByteBuf, FriendPayload> CODEC = PacketCodec.of(
            (v, buf) -> {
                buf.writeVarInt(v.action);
                buf.writeUuid(v.subject);
                buf.writeString(v.name, 32);
                buf.writeString(v.extra == null ? "" : v.extra, 128);
            },
            buf -> new FriendPayload(buf.readVarInt(), buf.readUuid(),
                    buf.readString(32), buf.readString(128)));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
}
