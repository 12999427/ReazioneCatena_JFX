package reazionecatena_jfx.reazionecatena_jfx.controller;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.stage.Stage;
import reazionecatena_jfx.reazionecatena_jfx.GameConnectionHandler;
import reazionecatena_jfx.reazionecatena_jfx.ReazioneCatenaApplication;
import reazionecatena_jfx.reazionecatena_jfx.NetworkListener;
import reazionecatena_jfx.reazionecatena_jfx.NetworkMessage;
import reazionecatena_jfx.reazionecatena_jfx.PeerInfo;
import reazionecatena_jfx.reazionecatena_jfx.logic.GameEngine;
import reazionecatena_jfx.reazionecatena_jfx.model.ChainRepository;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Cambia schermata sullo stesso Stage e inoltra gli eventi di rete
 * al controller visibile. Tutti i metodi girano sul thread JavaFX.
 */
public class SceneManager implements NetworkListener {
    private final Stage stage;
    private final ChainRepository chainRepository = new ChainRepository();

    private GameConnectionHandler network;
    private String nickname;
    private List<PeerInfo> peers = new ArrayList<>();

    // Controller della schermata visibile (null se non e' quella attiva)
    private LobbyController lobby;
    private GameController game;

    public SceneManager(Stage stage) {
        this.stage = stage;
    }

    public void startNetwork(String nickname) {
        if (network != null) {
            return;
        }
        this.nickname = nickname;
        network = new GameConnectionHandler(nickname, this);
        network.startNetwork();
    }

    public void shutdown() {
        if (network != null) {
            network.shutdownAll();
        }
    }

    public GameConnectionHandler getNetwork() {
        return network;
    }

    public String getNickname() {
        return nickname;
    }

    public List<PeerInfo> getPeers() {
        return peers;
    }

    public ChainRepository getChainRepository() {
        return chainRepository;
    }

    // --- Cambio scene ---

    public void showLobby() {
        game = null;
        lobby = load("lobby-view.fxml").getController();
        lobby.init(this);
    }

    private void showGame(String opponent, boolean host) {
        lobby = null;
        game = load("game-view.fxml").getController();
        game.init(this, opponent, host);
    }

    public void showGameOver(GameEngine engine, GameEngine.Player localPlayer, String opponent) {
        game = null;
        GameOverController controller = load("gameover-view.fxml").getController();
        controller.init(this, engine, localPlayer, opponent);
    }

    private FXMLLoader load(String fxml) {
        try {
            FXMLLoader loader = new FXMLLoader(ReazioneCatenaApplication.class.getResource(fxml));
            Parent root = loader.load();
            if (stage.getScene() == null) {
                stage.setScene(new Scene(root, 520, 680));
            } else {
                stage.getScene().setRoot(root);
            }
            return loader;
        } catch (IOException e) {
            throw new UncheckedIOException("Impossibile caricare " + fxml, e);
        }
    }

    // --- Eventi di rete ---

    @Override
    public void onPeerListUpdated(List<PeerInfo> activePeers) {
        peers = activePeers;
        if (lobby != null) {
            lobby.updatePeers(activePeers);
        }
    }

    @Override
    public void onInviteReceived(String challengerNickname, String challengerIp) {
        if (lobby != null) {
            lobby.askInvite(challengerNickname, challengerIp);
        } else {
            network.declinePendingInvite();
        }
    }

    @Override
    public void onMatchStarted(String opponentNickname, boolean isHost) {
        if (lobby != null) {
            lobby.closeInvite();
        }
        showGame(opponentNickname, isHost);
    }

    @Override
    public void onInviteDeclined(String opponentNickname) {
        if (lobby != null) {
            lobby.inviteEnded(opponentNickname + " ha rifiutato la sfida.");
        }
    }

    @Override
    public void onGameMessageReceived(NetworkMessage message) {
        if (game != null) {
            game.handleMessage(message);
        }
    }

    @Override
    public void onConnectionLost(String reason) {
        if (lobby != null) {
            lobby.closeInvite();
            lobby.inviteEnded(reason);
        } else if (game != null) {
            showLobby();
            Alert alert = new Alert(Alert.AlertType.WARNING, reason);
            alert.initOwner(stage);
            alert.setHeaderText("Partita interrotta");
            alert.show();
        }
        // Nella schermata di fine partita la disconnessione non ha effetti.
    }
}
