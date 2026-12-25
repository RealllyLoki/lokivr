package dev.lokivr.media;

import java.util.UUID;

/** One photo taken from the mod (screen/camera/scene snapshot). */
public final class PhotoEntry {

    public final UUID id;
    public final String fileName;
    public final long takenAtMs;
    public final int width;
    public final int height;
    public final String source;     // "screen" | "camera" | "quest"
    public String caption = "";

    public PhotoEntry(UUID id, String fileName, long takenAtMs, int width, int height, String source) {
        this.id = id;
        this.fileName = fileName;
        this.takenAtMs = takenAtMs;
        this.width = width;
        this.height = height;
        this.source = source;
    }
}
