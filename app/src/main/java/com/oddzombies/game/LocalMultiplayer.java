package com.oddzombies.game;

import android.os.Handler;
import android.os.Looper;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Best-effort one-peer LAN discovery and UDP position sync for trusted local Wi-Fi/hotspot games. */
public final class LocalMultiplayer {
    public interface Listener {
        void onStatus(String status);
        void onRemotePlayer(float x, float y, int hp, boolean visible);
    }

    private static final int PORT = 47621;
    private static final long PEER_TIMEOUT_MS = 5000L;
    private final Listener listener;
    private final Handler main = new Handler(Looper.getMainLooper());
    // Host needs one blocking receive worker and one independent state-broadcast worker.
    private final ExecutorService io = Executors.newFixedThreadPool(2);
    private final Map<String, Peer> peers = new ConcurrentHashMap<>();
    private volatile boolean running;
    private volatile boolean host;
    private volatile DatagramSocket socket;
    private volatile InetAddress hostAddress;
    private volatile float localX, localY;
    private volatile int localHp = 100;
    private volatile float remoteX = 480, remoteY = 280;
    private volatile int remoteHp = 100;
    private volatile long lastRemoteAt;

    private static final class Peer {
        final InetAddress address;
        final int port;
        volatile long lastSeen;
        Peer(InetAddress address, int port) {
            this.address = address;
            this.port = port;
            this.lastSeen = System.currentTimeMillis();
        }
    }

    public LocalMultiplayer(Listener listener) { this.listener = listener; }

    public synchronized void startHost() {
        stopSocketOnly();
        host = true;
        running = true;
        io.execute(() -> {
            try {
                DatagramSocket s = new DatagramSocket(null);
                s.setReuseAddress(true);
                s.bind(new InetSocketAddress(PORT));
                s.setBroadcast(true);
                s.setSoTimeout(1000);
                socket = s;
                status("HOST READY • waiting for player");
                byte[] buffer = new byte[512];
                while (running && host && !s.isClosed()) {
                    try {
                        DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                        s.receive(packet);
                        String message = new String(packet.getData(), packet.getOffset(),
                                packet.getLength(), StandardCharsets.UTF_8);
                        String key = packet.getAddress().getHostAddress() + ":" + packet.getPort();
                        if ("ODD_DISCOVER".equals(message)) {
                            send(s, "ODD_HOST|" + PORT, packet.getAddress(), packet.getPort());
                        } else if (message.startsWith("JOIN|")) {
                            peers.put(key, new Peer(packet.getAddress(), packet.getPort()));
                            status("PLAYER CONNECTED");
                            send(s, "WELCOME", packet.getAddress(), packet.getPort());
                        } else if (message.startsWith("POS|")) {
                            Peer peer = peers.get(key);
                            if (peer != null) {
                                peer.lastSeen = System.currentTimeMillis();
                                parsePosition(message);
                            }
                        }
                    } catch (SocketTimeoutException ignored) {
                        removeStalePeers();
                    }
                }
            } catch (Exception ex) {
                if (running) status("HOST ERROR • " + ex.getClass().getSimpleName());
            }
        });
        io.execute(this::hostBroadcastLoop);
    }

    private void hostBroadcastLoop() {
        while (running && host) {
            try {
                DatagramSocket s = socket;
                if (s != null && !s.isClosed()) {
                    String state = "STATE|" + localX + "|" + localY + "|" + localHp;
                    long now = System.currentTimeMillis();
                    for (Peer peer : peers.values()) {
                        if (now - peer.lastSeen <= PEER_TIMEOUT_MS) {
                            send(s, state, peer.address, peer.port);
                        }
                    }
                }
                Thread.sleep(100);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception ignored) {
                // A transient UDP send failure must not kill the broadcast worker.
            }
        }
    }

    private void removeStalePeers() {
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Peer> entry : peers.entrySet()) {
            if (now - entry.getValue().lastSeen > PEER_TIMEOUT_MS) {
                peers.remove(entry.getKey(), entry.getValue());
            }
        }
        if (peers.isEmpty()) {
            main.post(() -> listener.onRemotePlayer(remoteX, remoteY, remoteHp, false));
            status("HOST READY • waiting for player");
        }
    }

    public synchronized void discoverAndJoin() {
        stopSocketOnly();
        host = false;
        running = true;
        io.execute(() -> {
            try {
                DatagramSocket s = new DatagramSocket();
                s.setBroadcast(true);
                s.setSoTimeout(1200);
                socket = s;
                byte[] hello = "ODD_DISCOVER".getBytes(StandardCharsets.UTF_8);
                InetAddress broadcast = InetAddress.getByName("255.255.255.255");
                status("SEARCHING FOR HOST…");
                DatagramPacket response = new DatagramPacket(new byte[512], 512);
                boolean found = false;
                long deadline = System.currentTimeMillis() + 6500;
                while (running && System.currentTimeMillis() < deadline && !found) {
                    s.send(new DatagramPacket(hello, hello.length, broadcast, PORT));
                    try {
                        response.setLength(512);
                        s.receive(response);
                        String message = new String(response.getData(), response.getOffset(),
                                response.getLength(), StandardCharsets.UTF_8);
                        found = message.startsWith("ODD_HOST|");
                    } catch (SocketTimeoutException ignored) {
                        // Retry discovery to tolerate a dropped broadcast response.
                    }
                }
                if (!found) throw new IllegalStateException("No host found");
                hostAddress = response.getAddress();
                send(s, "JOIN|PLAYER", hostAddress, PORT);
                s.setSoTimeout(2000);
                lastRemoteAt = System.currentTimeMillis();
                status("CONNECTED • " + hostAddress.getHostAddress());
                receiveClientLoop(s);
            } catch (Exception ex) {
                if (running) status("JOIN FAILED • check same hotspot");
            }
        });
    }

    private void receiveClientLoop(DatagramSocket s) {
        byte[] buffer = new byte[512];
        while (running && !host && !s.isClosed()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                s.receive(packet);
                String message = new String(packet.getData(), packet.getOffset(),
                        packet.getLength(), StandardCharsets.UTF_8);
                if (message.startsWith("STATE|")) parsePosition(message);
            } catch (SocketTimeoutException ex) {
                if (System.currentTimeMillis() - lastRemoteAt > PEER_TIMEOUT_MS) {
                    status("CONNECTION LOST");
                    main.post(() -> listener.onRemotePlayer(remoteX, remoteY, remoteHp, false));
                    break;
                }
            } catch (Exception ex) {
                if (running) status("CONNECTION LOST");
                break;
            }
        }
    }

    public void updateLocal(float x, float y, int hp) {
        localX = x;
        localY = y;
        localHp = hp;
        DatagramSocket s = socket;
        InetAddress address = hostAddress;
        if (running && !host && s != null && !s.isClosed() && address != null) {
            try {
                send(s, "POS|" + x + "|" + y + "|" + hp, address, PORT);
            } catch (Exception ignored) {
                // The receive timeout reports a sustained connection loss.
            }
        }
    }

    private void parsePosition(String message) {
        try {
            String[] parts = message.split("\\|");
            if (parts.length < 4) return;
            float x = Float.parseFloat(parts[1]);
            float y = Float.parseFloat(parts[2]);
            int hp = Integer.parseInt(parts[3]);
            if (!Float.isFinite(x) || !Float.isFinite(y) || hp < 0 || hp > 100) return;
            remoteX = x;
            remoteY = y;
            remoteHp = hp;
            lastRemoteAt = System.currentTimeMillis();
            main.post(() -> listener.onRemotePlayer(x, y, hp, true));
        } catch (RuntimeException ignored) {
            // Ignore malformed packets rather than terminating the network loop.
        }
    }

    private void send(DatagramSocket s, String message, InetAddress address, int port) throws Exception {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        s.send(new DatagramPacket(bytes, bytes.length, address, port));
    }

    private void status(String message) {
        main.post(() -> listener.onStatus(message));
    }

    private synchronized void stopSocketOnly() {
        running = false;
        DatagramSocket old = socket;
        socket = null;
        if (old != null) old.close();
        peers.clear();
        main.post(() -> listener.onRemotePlayer(remoteX, remoteY, remoteHp, false));
    }

    /** Stop the current room but keep the executor reusable for a later room. */
    public synchronized void disconnect() {
        stopSocketOnly();
        hostAddress = null;
    }

    public synchronized void close() {
        stopSocketOnly();
        io.shutdownNow();
    }
}
