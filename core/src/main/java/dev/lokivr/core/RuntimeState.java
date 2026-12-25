package dev.lokivr.core;

/**
 * Volatile, per-session state that is NOT persisted.
 *
 * Singleplayer VR: OFF / VR: ON lives here. In multiplayer it is forced ON
 * (see applySingleplayerOverrides) because the "VR: OFF" toggle is only
 * meaningful for the local single-player world, exactly as the spec asks.
 */
public final class RuntimeState {

    private boolean vrEnabled = true;
    private boolean questShellOpen;
    private boolean insertOverlayOpen;
    private boolean tabletOpen;
    private boolean mirrorVisible = true;

    private double vrBadgePulse;      // 0..1 animation for the badge glow
    private double vrToggleBlend;     // 0..1 smooth VR: ON <-> OFF indicator fade

    public boolean vrEnabled() { return vrEnabled; }
    public void setVrEnabled(boolean v) { this.vrEnabled = v; }

    public void toggleVr() { vrEnabled = !vrEnabled; }

    public boolean questShellOpen() { return questShellOpen; }
    public void setQuestShellOpen(boolean b) { this.questShellOpen = b; }

    public boolean insertOverlayOpen() { return insertOverlayOpen; }
    public void setInsertOverlayOpen(boolean b) { this.insertOverlayOpen = b; }

    public boolean tabletOpen() { return tabletOpen; }
    public void setTabletOpen(boolean b) { this.tabletOpen = b; }

    public boolean mirrorVisible() { return mirrorVisible; }
    public void setMirrorVisible(boolean b) { this.mirrorVisible = b; }

    public double vrToggleBlend() { return vrToggleBlend; }

    /**
     * Mirrors the toggle into the vanilla world so that other systems
     * (e.g. the inventory tablet's auto-open, or the HUD) can react.
     * Implemented per-version in the adapter via VrStateAdapter.
     */
    public void applySingleplayerOverrides(Object minecraftClient) {
        dev.lokivr.api.VersionAdapter adapter = dev.lokivr.api.VersionAdapters.current();
        if (adapter != null) adapter.applyVrState(this, minecraftClient);
    }

    public void tick(double dt) {
        vrBadgePulse = (vrBadgePulse + dt * 0.5) % 1.0;
        double target = vrEnabled ? 1.0 : 0.0;
        vrToggleBlend += (target - vrToggleBlend) * Math.min(1.0, dt * 8.0);
    }
}
