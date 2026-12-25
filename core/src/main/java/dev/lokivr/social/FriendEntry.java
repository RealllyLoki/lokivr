package dev.lokivr.social;

import java.util.UUID;

/** One friend row in the Quest shell's friend list. */
public final class FriendEntry {

    public final UUID uuid;
    public String name;
    public boolean online;
    public boolean vrEnabled;
    public long lastSeenMs;
    public String currentServer = "";
    public boolean requestPending;
    public boolean incoming;

    public FriendEntry(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public String statusKey() {
        if (requestPending) return incoming ? "lokivr.friends.incoming" : "lokivr.friends.outgoing";
        if (!online) return "lokivr.friends.offline";
        return vrEnabled ? "lokivr.friends.vr_on" : "lokivr.friends.vr_off";
    }
}
