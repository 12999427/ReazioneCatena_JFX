package reazionecatena_jfx.reazionecatena_jfx;

import javafx.application.Platform;

import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LanDiscoveryService {
    private static final int UDP_PORT = 8888;
    private static final String PROTOCOL_PREFIX = "RAC_DISCOVERY:"; // Reazione A Catena
    private static final long PEER_TIMEOUT_MS = 5000;

    private final String localNickname;
    private final int localTcpPort;
    private final NetworkListener listener;
    private final Map<String, PeerInfo> discoveredPeers = new ConcurrentHashMap<>();

    private volatile boolean running = false;
    private volatile boolean inGame = false;
    private DatagramSocket udpSocket;

    public LanDiscoveryService(String localNickname, int localTcpPort, NetworkListener listener) {
        this.localNickname = localNickname;
        this.localTcpPort = localTcpPort;
        this.listener = listener;
    }

    public void start() {
        running = true;
        try {
            // Permette a più istanze sullo stesso PC di ascoltare sulla stessa porta UDP (utile per testare in locale!)
            udpSocket = new DatagramSocket(null);
            udpSocket.setReuseAddress(true);
            udpSocket.bind(new InetSocketAddress(UDP_PORT));
            udpSocket.setBroadcast(true);

            Thread broadcasterThread = new Thread(this::broadcastLoop, "UDP-Broadcaster");
            broadcasterThread.setDaemon(true);
            broadcasterThread.start();

            Thread listenerThread = new Thread(this::listenLoop, "UDP-Listener");
            listenerThread.setDaemon(true);
            listenerThread.start();

        } catch (SocketException e) {
            e.printStackTrace();
        }
    }

    public void setInGame(boolean inGame) {
        this.inGame = inGame;
    }

    public void stop() {
        running = false;
        if (udpSocket != null && !udpSocket.isClosed()) {
            udpSocket.close();
        }
    }

    private void broadcastLoop() {
        while (running) {
            try {
                // Se siamo già in partita, non ci annunciamo più come disponibili
                if (!inGame) {
                    String payload = PROTOCOL_PREFIX + localNickname + ":" + localTcpPort;
                    byte[] data = payload.getBytes(StandardCharsets.UTF_8);

                    // Invia all'indirizzo broadcast generale della LAN
                    DatagramPacket packet = new DatagramPacket(
                            data, data.length, InetAddress.getByName("255.255.255.255"), UDP_PORT
                    );
                    udpSocket.send(packet);
                }

                cleanExpiredPeers();
                Thread.sleep(1500); // Annuncio ogni 1.5 secondi
            } catch (Exception e) {
                if (running) e.printStackTrace();
            }
        }
    }

    private void listenLoop() {
        byte[] buffer = new byte[1024];
        while (running) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                udpSocket.receive(packet);

                String message = new String(packet.getData(), 0, packet.getLength(), StandardCharsets.UTF_8);
                if (message.startsWith(PROTOCOL_PREFIX)) {
                    String[] parts = message.split(":");
                    if (parts.length == 3) {
                        String peerNick = parts[1];
                        int peerTcpPort = Integer.parseInt(parts[2]);
                        String peerIp = packet.getAddress().getHostAddress();

                        // Ignora i nostri stessi pacchetti broadcast
                        if (isLocalAddress(packet.getAddress()) && peerTcpPort == localTcpPort) {
                            continue;
                        }

                        String peerKey = peerIp + ":" + peerTcpPort;
                        PeerInfo existing = discoveredPeers.get(peerKey);
                        if (existing == null) {
                            discoveredPeers.put(peerKey, new PeerInfo(peerNick, peerIp, peerTcpPort));
                            notifyUi();
                        } else {
                            existing.updateLastSeen();
                        }
                    }
                }
            } catch (Exception e) {
                if (running) e.printStackTrace();
            }
        }
    }

    private void cleanExpiredPeers() {
        long now = System.currentTimeMillis();
        boolean changed = false;
        Iterator<Map.Entry<String, PeerInfo>> it = discoveredPeers.entrySet().iterator();
        while (it.hasNext()) {
            if (now - it.next().getValue().getLastSeenTimestamp() > PEER_TIMEOUT_MS) {
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            notifyUi();
        }
    }

    private void notifyUi() {
        Platform.runLater(() -> listener.onPeerListUpdated(new ArrayList<>(discoveredPeers.values())));
    }

    private boolean isLocalAddress(InetAddress addr) {
        if (addr.isAnyLocalAddress() || addr.isLoopbackAddress()) return true;
        try {
            return NetworkInterface.getByInetAddress(addr) != null;
        } catch (SocketException e) {
            return false;
        }
    }
}