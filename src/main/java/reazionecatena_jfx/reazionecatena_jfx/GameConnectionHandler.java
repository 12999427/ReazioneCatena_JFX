package reazionecatena_jfx.reazionecatena_jfx;

import javafx.application.Platform;
import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

public class GameConnectionHandler {
    private final String localNickname;
    private final NetworkListener listener;
    private final LanDiscoveryService discoveryService;

    private ServerSocket serverSocket;
    private Socket activeSocket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    private volatile boolean serverRunning = false;
    private volatile boolean matchActive = false;
    private String opponentNickname;

    public GameConnectionHandler(String localNickname, NetworkListener listener) {
        this.localNickname = localNickname;
        this.listener = listener;
        // Passando 0 al ServerSocket, il sistema operativo assegna una porta TCP libera automaticamente.
        // Questo ti permette di aprire due istanze del gioco sullo stesso computer per fare test!
        try {
            this.serverSocket = new ServerSocket(0);
        } catch (IOException e) {
            throw new RuntimeException("Impossibile avviare ServerSocket", e);
        }
        this.discoveryService = new LanDiscoveryService(localNickname, serverSocket.getLocalPort(), listener);
    }

    public void startNetwork() {
        serverRunning = true;
        discoveryService.start();

        Thread acceptThread = new Thread(this::acceptIncomingConnections, "TCP-Server-Accept");
        acceptThread.setDaemon(true);
        acceptThread.start();
    }

    // --- FASE 1: GESTIONE CONNESSIONI E 3-WAY HANDSHAKE ---

    // Lato Ricevente (B): Resta in ascolto di eventuali sfide
    private void acceptIncomingConnections() {
        while (serverRunning) {
            try {
                Socket incoming = serverSocket.accept();
                if (matchActive || (activeSocket != null && !activeSocket.isClosed())) {
                    // Se siamo già in partita o con un invito in corso, rifiuta automaticamente
                    incoming.close();
                    continue;
                }

                setupStreams(incoming);
                NetworkMessage firstMsg = (NetworkMessage) in.readObject();

                if (firstMsg.getType() == NetworkMessage.Type.INVITE_REQUEST) {
                    this.opponentNickname = firstMsg.getSenderNickname();
                    String challengerIp = incoming.getInetAddress().getHostAddress();
                    // Chiede all'utente tramite UI JavaFX se vuole accettare
                    Platform.runLater(() -> listener.onInviteReceived(opponentNickname, challengerIp));
                } else {
                    closeActiveConnection();
                }
            } catch (Exception e) {
                if (serverRunning && !matchActive) {
                    e.printStackTrace();
                    closeActiveConnection(); // libera la connessione fallita
                }
            }
        }
    }

    // Lato Sfidante (A): Clicca su un giocatore nella lista e invia INVITE_REQUEST (Step 1)
    public void sendInvite(PeerInfo targetPeer) {
        new Thread(() -> {
            try {
                Socket socket = new Socket(targetPeer.getIpAddress(), targetPeer.getTcpPort());
                setupStreams(socket);

                // Step 1 Handshake: Invio richiesta
                sendMessage(new NetworkMessage(NetworkMessage.Type.INVITE_REQUEST, localNickname));

                // Attende risposta (Step 2 Handshake)
                NetworkMessage response = (NetworkMessage) in.readObject();
                if (response.getType() == NetworkMessage.Type.INVITE_ACCEPT) {
                    this.opponentNickname = response.getSenderNickname();
                    this.matchActive = true;
                    discoveryService.setInGame(true);

                    // Step 3 Handshake: Conferma avvio partita
                    sendMessage(new NetworkMessage(NetworkMessage.Type.GAME_START, localNickname));

                    Platform.runLater(() -> listener.onMatchStarted(opponentNickname, true));
                    listenToGameMessages(); // Entra nel loop di gioco
                } else {
                    closeActiveConnection();
                    Platform.runLater(() -> listener.onInviteDeclined(targetPeer.getNickname()));
                }
            } catch (Exception e) {
                closeActiveConnection();
                Platform.runLater(() -> listener.onConnectionLost("Impossibile connettersi al giocatore."));
            }
        }, "TCP-Invite-Sender").start();
    }

    // Lato Ricevente (B): L'utente clicca "Accetta" sul popup JavaFX (Step 2)
    public void acceptPendingInvite() {
        new Thread(() -> {
            try {
                // Step 2 Handshake: Invio accettazione
                sendMessage(new NetworkMessage(NetworkMessage.Type.INVITE_ACCEPT, localNickname));

                // Attende Step 3 Handshake (GAME_START)
                NetworkMessage startMsg = (NetworkMessage) in.readObject();
                if (startMsg.getType() == NetworkMessage.Type.GAME_START) {
                    this.matchActive = true;
                    discoveryService.setInGame(true);

                    Platform.runLater(() -> listener.onMatchStarted(opponentNickname, false));
                    listenToGameMessages(); // Entra nel loop di gioco
                }
            } catch (Exception e) {
                closeActiveConnection();
                Platform.runLater(() -> listener.onConnectionLost("Errore durante l'avvio della partita."));
            }
        }, "TCP-Invite-Acceptor").start();
    }

    // Lato Ricevente (B): L'utente clicca "Rifiuta" sul popup JavaFX
    public void declinePendingInvite() {
        new Thread(() -> {
            sendMessage(new NetworkMessage(NetworkMessage.Type.INVITE_DECLINE, localNickname));
            closeActiveConnection();
        }).start();
    }

    // --- FASE 2: SCAMBIO MESSAGGI DURANTE IL GAMEPLAY ---

    private void listenToGameMessages() {
        while (matchActive && activeSocket != null && !activeSocket.isClosed()) {
            try {
                NetworkMessage msg = (NetworkMessage) in.readObject();
                if (msg.getType() == NetworkMessage.Type.DISCONNECT) {
                    handleRemoteDisconnect();
                    break;
                }
                // Passa il messaggio al Controller JavaFX sul thread grafico
                Platform.runLater(() -> listener.onGameMessageReceived(msg));
            } catch (Exception e) {
                if (matchActive) {
                    handleRemoteDisconnect();
                }
                break;
            }
        }
    }

    public synchronized void sendMessage(NetworkMessage message) {
        try {
            if (out != null) {
                out.writeObject(message);
                out.flush();
                out.reset(); // Fondamentale per evitare caching degli oggetti serializzati in Java
            }
        } catch (IOException e) {
            handleRemoteDisconnect();
        }
    }

    private void setupStreams(Socket socket) throws IOException {
        this.activeSocket = socket;
        // L'ordine è fondamentale: prima ObjectOutputStream con flush, poi ObjectInputStream!
        this.out = new ObjectOutputStream(socket.getOutputStream());
        this.out.flush();
        this.in = new ObjectInputStream(socket.getInputStream());
    }

    private void handleRemoteDisconnect() {
        if (!matchActive) return;
        closeActiveConnection();
        Platform.runLater(() -> listener.onConnectionLost("L'avversario si è disconnesso."));
    }

    public void closeActiveConnection() {
        matchActive = false;
        discoveryService.setInGame(false);
        try {
            if (in != null) in.close();
            if (out != null) out.close();
            if (activeSocket != null) activeSocket.close();
        } catch (IOException ignored) {}
    }

    public void shutdownAll() {
        closeActiveConnection();
        serverRunning = false;
        discoveryService.stop();
        try {
            if (serverSocket != null) serverSocket.close();
        } catch (IOException ignored) {}
    }
}
