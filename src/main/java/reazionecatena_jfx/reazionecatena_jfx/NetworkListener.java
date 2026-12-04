package reazionecatena_jfx.reazionecatena_jfx;

import java.util.List;

public interface NetworkListener {
    // Aggiorna la ListView della lobby in JavaFX
    void onPeerListUpdated(List<PeerInfo> activePeers);

    // Qualcuno ci ha inviato una sfida
    void onInviteReceived(String challengerNickname, String challengerIp);

    // L'avversario ha accettato e il 3-way handshake è concluso
    void onMatchStarted(String opponentNickname, boolean isHost);

    // L'avversario ha rifiutato l'invito
    void onInviteDeclined(String opponentNickname);

    // Messaggio di gioco ricevuto durante la partita
    void onGameMessageReceived(NetworkMessage message);

    // Errore o disconnessione improvvisa
    void onConnectionLost(String reason);
}
