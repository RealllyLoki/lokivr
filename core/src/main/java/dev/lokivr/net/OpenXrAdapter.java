package dev.lokivr.net;

/**
 * OpenXR transport stub.
 *
 * Real OpenXR needs a native loader (LWJGL OpenXR bindings) and an xrInstance.
 * The class exists so the architecture is complete and the config value "openxr"
 * is honest: it reports NONE until a native binding is added, instead of silently
 * pretending to track. See docs/OPENXR.md for the binding plan.
 */
public final class OpenXrAdapter {

    private final ProtocolHub hub;
    private volatile boolean available;

    public OpenXrAdapter(ProtocolHub hub) {
        this.hub = hub;
    }

    public void start() {
        // available = tryLoadOpenXr();
        available = false;
    }

    public void stop() { available = false; }

    public boolean available() { return available; }

    /** Called by the native binding callback once per predicted display time. */
    public void onPose(FramePacket packet) { hub.push(packet); }
}
