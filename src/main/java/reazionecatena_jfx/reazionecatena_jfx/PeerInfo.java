package reazionecatena_jfx.reazionecatena_jfx;

import java.util.Objects;

public class PeerInfo {
    private final String nickname;
    private final String ipAddress;
    private final int tcpPort;
    private long lastSeenTimestamp;

    public PeerInfo(String nickname, String ipAddress, int tcpPort) {
        this.nickname = nickname;
        this.ipAddress = ipAddress;
        this.tcpPort = tcpPort;
        this.lastSeenTimestamp = System.currentTimeMillis();
    }

    public String getNickname() { return nickname; }
    public String getIpAddress() { return ipAddress; }
    public int getTcpPort() { return tcpPort; }
    public long getLastSeenTimestamp() { return lastSeenTimestamp; }

    public void updateLastSeen() {
        this.lastSeenTimestamp = System.currentTimeMillis();
    }

    @Override
    public String toString() {
        return nickname + " (" + ipAddress + ")";
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PeerInfo peerInfo = (PeerInfo) o;
        return tcpPort == peerInfo.tcpPort && Objects.equals(ipAddress, peerInfo.ipAddress);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ipAddress, tcpPort);
    }
}