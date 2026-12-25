package dev.lokivr.social;

import dev.lokivr.util.Json;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The player's social graph (spec 4).
 *
 * Persisted to config/lokivr/friends.json so the list survives restarts even when
 * the friend is offline. The server (LokiServerNet) is the authority on who is
 * actually online and whether a request is legitimate.
 */
public final class FriendRegistry {

    private static final int MAX_FRIENDS = 200;

    private final Map<UUID, FriendEntry> friends = new LinkedHashMap<>();
    private final List<FriendRequest> requests = new ArrayList<>();
    private Path path = Path.of("config", "lokivr", "friends.json");

    public void setPath(Path p) { this.path = p; }

    public Collection<FriendEntry> all() { return friends.values(); }
    public List<FriendRequest> requests() { return requests; }
    public FriendEntry get(UUID id) { return friends.get(id); }
    public boolean isFriend(UUID id) { return friends.containsKey(id); }
    public int onlineCount() {
        return (int) friends.values().stream().filter(f -> f.online).count();
    }

    // -------------------------------------------------------------- mutations
    public boolean sendRequest(UUID target, String name) {
        if (target == null || friends.containsKey(target) || friends.size() >= MAX_FRIENDS) return false;
        if (requests.stream().anyMatch(r -> r.to().equals(target) && !r.incoming())) return false;
        requests.add(new FriendRequest(null, "me", target, name, System.currentTimeMillis(), false));
        return true;
    }

    /** Called when the server tells us someone wants to be our friend. */
    public void receiveRequest(UUID from, String name) {
        if (friends.containsKey(from)) return;
        if (requests.stream().anyMatch(r -> r.from() != null && r.from().equals(from) && r.incoming())) return;
        requests.add(new FriendRequest(from, name, null, "me", System.currentTimeMillis(), true));
    }

    public boolean accept(UUID from) {
        FriendRequest req = requests.stream()
                .filter(r -> r.incoming() && from.equals(r.from()))
                .findFirst().orElse(null);
        if (req == null) return false;
        requests.remove(req);
        friends.put(from, new FriendEntry(from, req.fromName()));
        return true;
    }

    public boolean decline(UUID from) {
        return requests.removeIf(r -> r.incoming() && from.equals(r.from()));
    }

    public boolean remove(UUID id) {
        return friends.remove(id) != null;
    }

    /** Server push: presence + VR badge state. */
    public void updatePresence(UUID id, String name, boolean online, boolean vrEnabled, String server) {
        FriendEntry e = friends.get(id);
        if (e == null) return;
        e.name = name;
        e.online = online;
        e.vrEnabled = vrEnabled;
        e.currentServer = server == null ? "" : server;
        e.lastSeenMs = System.currentTimeMillis();
    }

    // ------------------------------------------------------------ persistence
    public void save() {
        Map<String, Object> root = new LinkedHashMap<>();
        List<Object> list = new ArrayList<>();
        for (FriendEntry f : friends.values()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("uuid", f.uuid.toString());
            m.put("name", f.name);
            m.put("lastSeen", f.lastSeenMs);
            list.add(m);
        }
        root.put("friends", list);
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, Json.write(root), StandardCharsets.UTF_8);
        } catch (IOException ignored) { }
    }

    @SuppressWarnings("unchecked")
    public void load() {
        try {
            if (!Files.exists(path)) return;
            Map<String, Object> root = Json.parseObject(Files.readString(path, StandardCharsets.UTF_8));
            if (root.get("friends") instanceof List<?> l) {
                for (Object o : l) {
                    if (!(o instanceof Map<?, ?> m)) continue;
                    Map<String, Object> mm = (Map<String, Object>) m;
                    UUID id = UUID.fromString(String.valueOf(mm.get("uuid")));
                    FriendEntry e = new FriendEntry(id, String.valueOf(mm.get("name")));
                    if (mm.get("lastSeen") instanceof Number n) e.lastSeenMs = n.longValue();
                    friends.put(id, e);
                }
            }
        } catch (Exception ignored) {
            // a corrupt friend list must never block the game
        }
    }
}
