package dev.lokivr.tracking;

/**
 * One immutable pose snapshot: 33 skeleton joints (MediaPipe/OpenXR index order)
 * plus the two hand tips. Positions are in world space, metres.
 */
public final class TrackingFrame {

    public static final int JOINT_COUNT = 33;

    public final long timestampMs;
    /** x,y,z per joint -> length JOINT_COUNT*3 */
    public final float[] positions;
    /** quaternion x,y,z,w per joint -> length JOINT_COUNT*4 */
    public final float[] rotations;
    /** 0..1 per joint, 0 = not tracked this frame */
    public final float[] confidence;

    public final Vec3 leftHand;
    public final Vec3 rightHand;
    public final Vec3 headPosition;
    public final float headYaw;
    public final float headPitch;
    public final boolean leftGrip;
    public final boolean rightGrip;

    public TrackingFrame(long timestampMs, float[] positions, float[] rotations, float[] confidence,
                         Vec3 leftHand, Vec3 rightHand, Vec3 headPosition,
                         float headYaw, float headPitch, boolean leftGrip, boolean rightGrip) {
        this.timestampMs = timestampMs;
        this.positions = positions;
        this.rotations = rotations;
        this.confidence = confidence;
        this.leftHand = leftHand;
        this.rightHand = rightHand;
        this.headPosition = headPosition;
        this.headYaw = headYaw;
        this.headPitch = headPitch;
        this.leftGrip = leftGrip;
        this.rightGrip = rightGrip;
    }

    public static TrackingFrame neutral(long ts) {
        float[] p = new float[JOINT_COUNT * 3];
        float[] r = new float[JOINT_COUNT * 4];
        float[] c = new float[JOINT_COUNT];
        for (int i = 0; i < JOINT_COUNT; i++) r[i * 4 + 3] = 1f;   // identity quat
        return new TrackingFrame(ts, p, r, c, new Vec3(0, 0, 0), new Vec3(0, 0, 0),
                new Vec3(0, 1.6, 0), 0, 0, false, false);
    }

    public Vec3 joint(int index) {
        int i = index * 3;
        return new Vec3(positions[i], positions[i + 1], positions[i + 2]);
    }

    public float confidence(int index) { return confidence[index]; }

    /** Convenience: a copy with the hands replaced (used by the jitter filter). */
    public TrackingFrame withHands(Vec3 left, Vec3 right, boolean lg, boolean rg) {
        return new TrackingFrame(timestampMs, positions, rotations, confidence,
                left, right, headPosition, headYaw, headPitch, lg, rg);
    }
}
