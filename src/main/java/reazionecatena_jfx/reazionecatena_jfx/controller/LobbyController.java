package reazionecatena_jfx.reazionecatena_jfx.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import reazionecatena_jfx.reazionecatena_jfx.PeerInfo;

import java.util.List;

public class LobbyController {
    private static final int MAX_NICKNAME = 16;

    @FXML private TextField nicknameField;
    @FXML private Button startButton;
    @FXML private ListView<PeerInfo> peerList;
    @FXML private Button challengeButton;
    @FXML private Label statusLabel;

    private SceneManager manager;
    private Alert inviteAlert;
    private boolean waiting;

    void init(SceneManager manager) {
        this.manager = manager;
        peerList.getSelectionModel().selectedItemProperty()
                .addListener((obs, old, selected) -> refreshButtons());
        if (manager.getNetwork() != null) {
            nicknameField.setText(manager.getNickname());
            statusLabel.setText("Scegli un avversario.");
        }
        updatePeers(manager.getPeers());
    }

    @FXML
    private void onStart() {
        String nickname = nicknameField.getText().trim();
        // ':' e' il separatore del protocollo di discovery
        if (nickname.isEmpty() || nickname.length() > MAX_NICKNAME || nickname.contains(":")) {
            statusLabel.setText("Nickname da 1 a " + MAX_NICKNAME + " caratteri, senza ':'.");
            return;
        }
        manager.startNetwork(nickname);
        statusLabel.setText("Rete avviata, cerco giocatori...");
        refreshButtons();
    }

    @FXML
    private void onChallenge() {
        PeerInfo peer = peerList.getSelectionModel().getSelectedItem();
        if (peer == null) {
            return;
        }
        waiting = true;
        refreshButtons();
        statusLabel.setText("In attesa della risposta di " + peer.getNickname() + "...");
        manager.getNetwork().sendInvite(peer);
    }

    void updatePeers(List<PeerInfo> peers) {
        PeerInfo selected = peerList.getSelectionModel().getSelectedItem();
        peerList.getItems().setAll(peers);
        if (selected != null && peers.contains(selected)) {
            peerList.getSelectionModel().select(selected);
        }
        refreshButtons();
    }

    void askInvite(String challenger, String ip) {
        ButtonType accept = new ButtonType("Accetta", ButtonBar.ButtonData.OK_DONE);
        ButtonType decline = new ButtonType("Rifiuta", ButtonBar.ButtonData.CANCEL_CLOSE);
        inviteAlert = new Alert(Alert.AlertType.CONFIRMATION,
                challenger + " (" + ip + ") ti ha sfidato!", accept, decline);
        inviteAlert.initOwner(peerList.getScene().getWindow());
        inviteAlert.setHeaderText("Nuova sfida");
        inviteAlert.setOnHidden(event -> {
            if (inviteAlert == null) {
                return; // chiuso dal programma, non dall'utente
            }
            boolean accepted = inviteAlert.getResult() == accept;
            inviteAlert = null;
            if (accepted) {
                waiting = true;
                refreshButtons();
                manager.getNetwork().acceptPendingInvite();
            } else {
                manager.getNetwork().declinePendingInvite();
            }
        });
        inviteAlert.show();
    }

    void closeInvite() {
        if (inviteAlert != null) {
            Alert alert = inviteAlert;
            inviteAlert = null;
            alert.close();
        }
    }

    void inviteEnded(String message) {
        waiting = false;
        statusLabel.setText(message);
        refreshButtons();
    }

    private void refreshButtons() {
        boolean online = manager.getNetwork() != null;
        nicknameField.setDisable(online);
        startButton.setDisable(online);
        challengeButton.setDisable(!online || waiting
                || peerList.getSelectionModel().getSelectedItem() == null);
    }
}
