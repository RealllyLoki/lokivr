package dev.lokivr.net;

import dev.lokivr.tracking.TrackingFrame;
import dev.lokivr.tracking.Vec3;

/**
 * Transport-neutral tracking packet. Transports decode their own wire format
 * into this and nothing else.
 */
public final class FramePacket {

    public final long seq;
    public final TrackingFrame frame;
    public final Source source;

    public enum Source { OPENXR, MEDIAPIPE, CUSTOM }

    public FramePacket(long seq, TrackingFrame frame, Source source) {
        this.seq = seq;
        this.frame = frame;
        this.source = source;
    }

    /** Compact binary layout (UDP): 4-byte magic "LKV1", seq, ts, 33*3 f32 pos,
     *  33*4 f32 rot, 33 f32 conf, 6 f32 hands+head, 2 f32 yaw/pitch, 1 byte grips. */
    public static final int MAGIC = 0x4C4B5631;
}
