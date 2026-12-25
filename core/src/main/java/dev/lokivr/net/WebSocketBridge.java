package dev.lokivr.net;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicLong;

/**
 * WebSocket transport (MediaPipe Pose + Hands on the Quest, or a desktop script).
 *
 * Uses java.net.http.WebSocket - JDK 11+, so no Netty/OkHttp in the mod jar.
 * Text frames carry JSON; binary frames carry the compact UDP layout.
 */
public final class WebSocketBridge implements Runnable, WebSocket.Listener {

    private final String url;
    private final ProtocolHub hub;
    private final AtomicLong seq = new AtomicLong();
    private final StringBuilder textBuffer = new StringBuilder();
    private volatile boolean running;
    private WebSocket socket;

    public WebSocketBridge(String url, ProtocolHub hub) {
        this.url = url;
        this.hub = hub;
    }

    public void start() {
        running = true;
        Thread t = new Thread(this, "LokiVR-WS");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        try { if (socket != null) socket.sendClose(WebSocket.NORMAL_CLOSURE, "bye"); } catch (Exception ignored) { }
    }

    @Override
    public void run() {
        while (running) {
            try {
                socket = HttpClient.newHttpClient().newWebSocketBuilder()
                        .buildAsync(URI.create(url), this)
                        .join();
                // keep the thread alive while the socket lives
                while (running && !socket.isOutputClosed()) Thread.sleep(200);
            } catch (Exception e) {
                try { Thread.sleep(2000); } catch (InterruptedException ie) { return; }
            }
        }
    }

    @Override
    public void onOpen(WebSocket webSocket) { webSocket.request(1); }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        textBuffer.append(data);
        if (last) {
            try { hub.push(FrameCodec.decodeJson(textBuffer.toString())); } catch (Exception ignored) { }
            textBuffer.setLength(0);
        }
        webSocket.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onBinary(WebSocket webSocket, java.nio.ByteBuffer data, boolean last) {
        byte[] arr = new byte[data.remaining()];
        data.get(arr);
        try { hub.push(FrameCodec.decodeBinary(arr, arr.length)); } catch (Exception ignored) { }
        webSocket.request(1);
        return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) { /* reconnect loop handles it */ }
}
