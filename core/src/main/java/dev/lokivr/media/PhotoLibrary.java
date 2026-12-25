package dev.lokivr.media;

import dev.lokivr.config.LokiConfig;
import dev.lokivr.util.Json;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Photo library for the Quest shell (spec 4): take a photo in-game, then use it
 * as the shell wallpaper / gallery slot, or delete it.
 *
 * Pixel writing is delegated to {@link PhotoStorage} so this class stays
 * Minecraft-free and unit-testable.
 */
public final class PhotoLibrary {

    private final LokiConfig.Media cfg;
    private final List<PhotoEntry> photos = new ArrayList<>();
    private PhotoStorage storage;
    private Path index;
    private String wallpaper = "";

    public PhotoLibrary(LokiConfig.Media cfg) {
        this.cfg = cfg;
        this.wallpaper = cfg.wallpaperSlot;
    }

    public void attach(Path mediaDir, PhotoStorage storage) {
        this.storage = storage;
        this.index = mediaDir.resolve("photos.json");
        loadIndex();
    }

    public List<PhotoEntry> photos() {
        List<PhotoEntry> copy = new ArrayList<>(photos);
        copy.sort(Comparator.comparingLong((PhotoEntry p) -> p.takenAtMs).reversed());
        return copy;
    }

    public String wallpaper() { return wallpaper; }

    public void setWallpaper(String fileName) {
        this.wallpaper = fileName == null ? "" : fileName;
        cfg.wallpaperSlot = this.wallpaper;
        saveIndex();
    }

    /**
     * Registers a freshly captured frame.
     * @return the new entry, or null if storage is not attached / quota reached
     */
    public PhotoEntry add(String source, int width, int height, int[] argb) {
        if (storage == null) return null;
        if (photos.size() >= cfg.maxPhotos) {
            // oldest out - the library is a gallery, not an archive
            PhotoEntry oldest = photos.stream()
                    .min(Comparator.comparingLong(p -> p.takenAtMs)).orElse(null);
            if (oldest != null) remove(oldest.id);
        }
        String name = "photo_" + System.currentTimeMillis() + ".png";
        String written = storage.writePng(name, width, height, argb);
        if (written == null) return null;

        PhotoEntry e = new PhotoEntry(UUID.randomUUID(), written, System.currentTimeMillis(),
                width, height, source);
        photos.add(e);
        if (wallpaper.isEmpty()) wallpaper = written;
        saveIndex();
        return e;
    }

    public boolean remove(UUID id) {
        PhotoEntry e = photos.stream().filter(p -> p.id.equals(id)).findFirst().orElse(null);
        if (e == null) return false;
        photos.remove(e);
        if (wallpaper.equals(e.fileName)) wallpaper = photos.isEmpty() ? "" : photos.get(0).fileName;
        saveIndex();
        return true;
    }

    // ------------------------------------------------------------ persistence
    public void saveIndex() {
        if (index == null) return;
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("wallpaper", wallpaper);
        List<Object> list = new ArrayList<>();
        for (PhotoEntry p : photos) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", p.id.toString());
            m.put("file", p.fileName);
            m.put("takenAt", p.takenAtMs);
            m.put("w", p.width);
            m.put("h", p.height);
            m.put("source", p.source);
            list.add(m);
        }
        root.put("photos", list);
        try {
            Files.createDirectories(index.getParent());
            Files.writeString(index, Json.write(root), StandardCharsets.UTF_8);
        } catch (IOException ignored) { }
    }

    @SuppressWarnings("unchecked")
    private void loadIndex() {
        photos.clear();
        try {
            if (index == null || !Files.exists(index)) return;
            Map<String, Object> root = Json.parseObject(Files.readString(index, StandardCharsets.UTF_8));
            wallpaper = String.valueOf(root.getOrDefault("wallpaper", ""));
            if (root.get("photos") instanceof List<?> l) {
                for (Object o : l) {
                    if (!(o instanceof Map<?, ?> m)) continue;
                    Map<String, Object> mm = (Map<String, Object>) m;
                    photos.add(new PhotoEntry(
                            UUID.fromString(String.valueOf(mm.get("id"))),
                            String.valueOf(mm.get("file")),
                            mm.get("takenAt") instanceof Number n ? n.longValue() : 0,
                            mm.get("w") instanceof Number n ? n.intValue() : 0,
                            mm.get("h") instanceof Number n ? n.intValue() : 0,
                            String.valueOf(mm.get("source"))));
                }
            }
        } catch (Exception ignored) { }
    }
}
