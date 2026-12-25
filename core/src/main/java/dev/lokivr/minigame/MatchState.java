package dev.lokivr.minigame;

import java.util.LinkedHashMap;
import java.util.Map;

/** Shared score/round state for Tennis and Boxing. */
public final class MatchState {

    public enum Kind { TENNIS, BOXING }

    public final Kind kind;
    public final Map<String, Integer> scores = new LinkedHashMap<>();
    public int round = 1;
    public int roundsToWin = 3;
    public double roundTime;
    public double roundLimitSeconds = 90;
    public String serverName = "";
    public String receiverName = "";
    public boolean finished;

    public MatchState(Kind kind) { this.kind = kind; }

    public void addPoint(String player) {
        scores.merge(player, 1, Integer::sum);
        round++;
        roundTime = 0;
        finished = scores.values().stream().anyMatch(s -> s >= roundsToWin);
    }

    public String leader() {
        return scores.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey).orElse("");
    }
}
