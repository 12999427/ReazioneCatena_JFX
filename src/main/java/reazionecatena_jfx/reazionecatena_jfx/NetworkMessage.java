package reazionecatena_jfx.reazionecatena_jfx;

import java.io.Serializable;
import java.util.HashMap;

public class NetworkMessage implements Serializable {

    public enum Type {
        // Fase 1: Handshake a 3 passaggi
        INVITE_REQUEST,     // A -> B: "Vuoi giocare?"
        INVITE_ACCEPT,      // B -> A: "Sì, accetto"
        INVITE_DECLINE,     // B -> A: "No, rifiuto"
        GAME_START,         // A -> B: "Perfetto, iniziamo! Ecco i dati iniziali"

        // Fase 2: Gameplay Reazione a Catena
        GUESS_WORD,         // Giocatore attivo -> Avversario: invia il tentativo
        GUESS_RESULT,       // Ricevente/Validatore -> Avversario: esito (esatta/sbagliata, punti, nuova lettera)
        PASS_TURN,          // Passaggio turno dopo errore
        CHAIN_COMPLETED,    // Fine catena + bonus
        DISCONNECT          // Abbandono partita
    }

    private final Type type;
    private final String senderNickname;
    private final HashMap<String, Object> payload;

    public NetworkMessage(Type type, String senderNickname) {
        this.type = type;
        this.senderNickname = senderNickname;
        this.payload = new HashMap<>();
    }

    public NetworkMessage put(String key, Object value) {
        this.payload.put(key, value);
        return this;
    }

    public Type getType() { return type; }
    public String getSenderNickname() { return senderNickname; }

    public Object get(String key) {
        return payload.get(key);
    }
}