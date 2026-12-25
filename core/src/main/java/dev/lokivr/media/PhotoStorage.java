package dev.lokivr.media;

/** Where a photo's pixels go. The MC side supplies the actual PNG writer. */
public interface PhotoStorage {

    /**
     * @param argb pixels, row-major, width*height
     * @return the file name written, or null on failure
     */
    String writePng(String preferredName, int width, int height, int[] argb);
}
