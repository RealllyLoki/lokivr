package dev.lokivr.net;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;

/**
 * UDP transport: lowest latency, best for a local MediaPipe/Python bridge.
 * Runs on its own daemon thread; never throws into the game.
 */
public final class UdpListener implements Runnable {

    private final String bind;
    private final int port;
    private final ProtocolHub hub;
    private volatile boolean running;
    private DatagramSocket socket;

    public UdpListener(String bind, int port, ProtocolHub hub) {
        this.bind = bind;
        this.port = port;
        this.hub = hub;
    }

    public void start() {
        running = true;
        Thread t = new Thread(this, "LokiVR-UDP");
        t.setDaemon(true);
        t.start();
    }

    public void stop() { running = false; }

    @Override
    public void run() {
        try (DatagramSocket s = new DatagramSocket(new InetSocketAddress(bind, port))) {
            socket = s;
            byte[] buf = new byte[4096];
            while (running) {
                DatagramPacket p = new DatagramPacket(buf, buf.length);
                s.receive(p);
                try {
                    hub.push(FrameCodec.decodeBinary(p.getData(), p.getLength()));
                } catch (Exception bad) {
                    // one bad packet must not kill tracking
                }
            }
        } catch (Exception e) {
            running = false;
        }
    }
}
