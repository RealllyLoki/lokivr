package dev.lokivr.net;

import dev.lokivr.config.LokiConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Fan-in point for every tracking transport.
 *
 * Transports (WebSocket bridge / UDP / OpenXR) push raw frames onto a lock-free
 * queue from their own threads; the render thread drains it in {@link #pump()}.
 * No locks are held while rendering - that is the whole point of this class.
 */
public final class ProtocolHub {

    public enum Transport { OPENXR, WEBSOCKET, UDP, NONE }

    private final ConcurrentLinkedQueue<FramePacket> inbound = new ConcurrentLinkedQueue<>();
    private final List<FrameListener> listeners = new ArrayList<>();

    private volatile Transport active = Transport.NONE;
    private volatile long lastPacketMs;
    private volatile long droppedFrames;
    private FramePacket latest;

    public interface FrameListener {
        void onFrame(FramePacket packet);
    }

    public void start(LokiConfig.Tracking cfg) {
        stop();
        active = switch (cfg.transport.toLowerCase()) {
            case "openxr" -> Transport.OPENXR;
            case "udp" -> Transport.UDP;
            case "websocket" -> Transport.WEBSOCKET;
            default -> Transport.NONE;
        };
        switch (active) {
            case WEBSOCKET -> new WebSocketBridge(cfg.wsUrl, this).start();
            case UDP -> new UdpListener(cfg.bindAddress, cfg.udpPort, this).start();
            case OPENXR -> new OpenXrAdapter(this).start();
            default -> { }
        }
    }

    public void stop() {
        active = Transport.NONE;
    }

    /** Called by any transport thread. Must stay cheap and non-blocking. */
    public void push(FramePacket packet) {
        if (inbound.size() > 512) {          // backpressure: drop oldest
            inbound.poll();
            droppedFrames++;
        }
        inbound.add(packet);
    }

    /** Render thread: drain and keep the newest frame. */
    public void pump() {
        FramePacket p;
        while ((p = inbound.poll()) != null) {
            latest = p;
            lastPacketMs = System.currentTimeMillis();
            for (FrameListener l : listeners) l.onFrame(p);
        }
    }

    public FramePacket latest() { return latest; }
    public Transport active() { return active; }
    public long droppedFrames() { return droppedFrames; }

    public boolean isStale(int staleAfterMs) {
        return latest == null || System.currentTimeMillis() - lastPacketMs > staleAfterMs;
    }

    public void addListener(FrameListener l) { listeners.add(l); }
    public void removeListener(FrameListener l) { listeners.remove(l); }
}
