package dev.lokivr.mc.net;

import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;

/**
 * Mini-game intents + snapshots (Tennis / Boxing).
 * type: 0=serve, 1=swing, 2=punch, 3=snapshot, 4=join, 5=leave, 9=hello
 */
public record MinigamePayload(int type, String matchId, int side,
                              float x, float y, float z,
                              float nx, float ny, float nz,
                              int scoreA, int scoreB) implements CustomPayload {

    public static final CustomPayload.Id<MinigamePayload> ID = new CustomPayload.Id<>(LokiPayloads.MINIGAME_ID);

    public static final PacketCodec<PacketByteBuf, MinigamePayload> CODEC = PacketCodec.of(
            (v, buf) -> {
                buf.writeByte(v.type);
                buf.writeString(v.matchId, 48);
                buf.writeByte(v.side);
                buf.writeFloat(v.x); buf.writeFloat(v.y); buf.writeFloat(v.z);
                buf.writeFloat(v.nx); buf.writeFloat(v.ny); buf.writeFloat(v.nz);
                buf.writeVarInt(v.scoreA); buf.writeVarInt(v.scoreB);
            },
            buf -> new MinigamePayload(buf.readByte(), buf.readString(48), buf.readByte(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readVarInt(), buf.readVarInt()));

    @Override
    public CustomPayload.Id<? extends CustomPayload> getId() { return ID; }
}
