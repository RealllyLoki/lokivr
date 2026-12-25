package dev.lokivr.net;

import dev.lokivr.tracking.TrackingFrame;
import dev.lokivr.tracking.Vec3;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Binary codec for UDP (low latency) and a JSON path for the WebSocket bridge
 * (easy to produce from a Python/MediaPipe script).
 */
public final class FrameCodec {
    private FrameCodec() {}

    public static FramePacket decodeBinary(byte[] data, int length) {
        ByteBuffer b = ByteBuffer.wrap(data, 0, length).order(ByteOrder.LITTLE_ENDIAN);
        if (b.getInt() != FramePacket.MAGIC) throw new IllegalArgumentException("bad magic");
        long seq = b.getLong();
        long ts = b.getLong();

        int n = TrackingFrame.JOINT_COUNT;
        float[] pos = new float[n * 3];
        float[] rot = new float[n * 4];
        float[] conf = new float[n];
        for (int i = 0; i < pos.length; i++) pos[i] = b.getFloat();
        for (int i = 0; i < rot.length; i++) rot[i] = b.getFloat();
        for (int i = 0; i < conf.length; i++) conf[i] = b.getFloat();

        Vec3 lh = new Vec3(b.getFloat(), b.getFloat(), b.getFloat());
        Vec3 rh = new Vec3(b.getFloat(), b.getFloat(), b.getFloat());
        Vec3 head = new Vec3(b.getFloat(), b.getFloat(), b.getFloat());
        float yaw = b.getFloat(), pitch = b.getFloat();
        int flags = b.get();
        return new FramePacket(seq,
                new TrackingFrame(ts, pos, rot, conf, lh, rh, head, yaw, pitch,
                        (flags & 1) != 0, (flags & 2) != 0),
                FramePacket.Source.CUSTOM);
    }

    public static byte[] encodeBinary(long seq, TrackingFrame f) {
        ByteBuffer b = ByteBuffer.allocate(4 + 8 + 8 + 33 * 3 * 4 + 33 * 4 * 4 + 33 * 4 + 9 * 4 + 2 * 4 + 1)
                .order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(FramePacket.MAGIC).putLong(seq).putLong(f.timestampMs);
        for (float v : f.positions) b.putFloat(v);
        for (float v : f.rotations) b.putFloat(v);
        for (float v : f.confidence) b.putFloat(v);
        b.putFloat((float) f.leftHand.x()).putFloat((float) f.leftHand.y()).putFloat((float) f.leftHand.z());
        b.putFloat((float) f.rightHand.x()).putFloat((float) f.rightHand.y()).putFloat((float) f.rightHand.z());
        b.putFloat((float) f.headPosition.x()).putFloat((float) f.headPosition.y()).putFloat((float) f.headPosition.z());
        b.putFloat(f.headYaw).putFloat(f.headPitch);
        b.put((byte) ((f.leftGrip ? 1 : 0) | (f.rightGrip ? 2 : 0)));
        return b.array();
    }

    /**
     * Minimal JSON frame from the bridge:
     * {"seq":1,"ts":123,"left":[x,y,z],"right":[x,y,z],"head":[x,y,z],
     *  "yaw":0.1,"pitch":-0.2,"lgrip":true,"rgrip":false,"joints":[[x,y,z],...]}
     */
    @SuppressWarnings("unchecked")
    public static FramePacket decodeJson(String text) {
        var m = dev.lokivr.util.Json.parseObject(text);
        int n = TrackingFrame.JOINT_COUNT;
        float[] pos = new float[n * 3];
        float[] rot = new float[n * 4];
        float[] conf = new float[n];
        for (int i = 0; i < n; i++) rot[i * 4 + 3] = 1f;

        if (m.get("joints") instanceof java.util.List<?> jl) {
            for (int i = 0; i < Math.min(jl.size(), n); i++) {
                if (jl.get(i) instanceof java.util.List<?> c && c.size() >= 3) {
                    pos[i * 3]     = ((Number) c.get(0)).floatValue();
                    pos[i * 3 + 1] = ((Number) c.get(1)).floatValue();
                    pos[i * 3 + 2] = ((Number) c.get(2)).floatValue();
                    conf[i] = 1f;
                }
            }
        }
        return new FramePacket(
                num(m.get("seq")),
                new TrackingFrame(num(m.get("ts")), pos, rot, conf,
                        vec(m.get("left")), vec(m.get("right")), vec(m.get("head")),
                        (float) dbl(m.get("yaw")), (float) dbl(m.get("pitch")),
                        Boolean.TRUE.equals(m.get("lgrip")), Boolean.TRUE.equals(m.get("rgrip"))),
                FramePacket.Source.MEDIAPIPE);
    }

    private static long num(Object o) { return o instanceof Number n ? n.longValue() : 0L; }
    private static double dbl(Object o) { return o instanceof Number n ? n.doubleValue() : 0.0; }

    @SuppressWarnings("unchecked")
    private static Vec3 vec(Object o) {
        if (o instanceof java.util.List<?> l && l.size() >= 3) {
            return new Vec3(((Number) l.get(0)).doubleValue(),
                    ((Number) l.get(1)).doubleValue(),
                    ((Number) l.get(2)).doubleValue());
        }
        return Vec3.ZERO;
    }
}
