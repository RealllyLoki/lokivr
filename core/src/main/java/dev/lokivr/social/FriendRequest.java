package dev.lokivr.social;

import java.util.UUID;

/** A pending friend request, either incoming or outgoing. */
public record FriendRequest(UUID from, String fromName, UUID to, String toName, long sentAtMs, boolean incoming) {}
