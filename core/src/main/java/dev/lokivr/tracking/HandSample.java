package dev.lokivr.tracking;

/** Ring-buffer entry: hand position + time, used to derive velocity for throws. */
public record HandSample(Vec3 position, double timeSeconds, boolean gripping) {}
