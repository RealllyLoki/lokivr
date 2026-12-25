package dev.lokivr.render;

import dev.lokivr.util.Json;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reads assets/lokivr/textures/textures.json (written by tools/gen_textures.py)
 * so the runtime knows which textures are expected and can regenerate any that
 * are missing from the jar (e.g. after a bad merge).
 */
public final class TextureManifest {

    private final Map<String, Entry> entries = new LinkedHashMap<>();

    public record Entry(String path, int width, int height, boolean generated) {}

    @SuppressWarnings("unchecked")
    public static TextureManifest loadFromClasspath() {
        TextureManifest m = new TextureManifest();
        try (InputStream in = TextureManifest.class.getResourceAsStream(
                "/assets/lokivr/textures/textures.json")) {
            if (in == null) return m;
            String text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            Map<String, Object> root = Json.parseObject(text);
            if (root.get("files") instanceof Map<?, ?> files) {
                for (Map.Entry<?, ?> e : files.entrySet()) {
                    Map<String, Object> v = (Map<String, Object>) e.getValue();
                    m.entries.put(String.valueOf(e.getKey()), new Entry(
                            String.valueOf(e.getKey()),
                            v.get("w") instanceof Number n ? n.intValue() : 16,
                            v.get("h") instanceof Number n ? n.intValue() : 16,
                            Boolean.TRUE.equals(v.get("generated"))));
                }
            }
        } catch (Exception ignored) {
            // missing manifest just means nothing to validate
        }
        return m;
    }

    public Map<String, Entry> entries() { return entries; }

    public boolean expects(String relativePath) { return entries.containsKey(relativePath); }
}
