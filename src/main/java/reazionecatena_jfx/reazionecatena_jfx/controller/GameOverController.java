package reazionecatena_jfx.reazionecatena_jfx.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import reazionecatena_jfx.reazionecatena_jfx.logic.GameEngine;

public class GameOverController {
    @FXML private Label winnerLabel;
    @FXML private Label scoreLabel;
    @FXML private VBox chainBox;

    private SceneManager manager;

    void init(SceneManager manager, GameEngine engine, GameEngine.Player localPlayer, String opponent) {
        this.manager = manager;
        GameEngine.Player other = localPlayer == GameEngine.Player.HOST
                ? GameEngine.Player.GUEST : GameEngine.Player.HOST;

        winnerLabel.setText(engine.getWinner()
                .map(winner -> winner == localPlayer ? "Hai vinto!" : "Ha vinto " + opponent)
                .orElse("Pareggio!"));
        scoreLabel.setText(manager.getNickname() + " " + engine.getScore(localPlayer)
                + "  -  " + engine.getScore(other) + " " + opponent);

        for (String word : engine.getWords()) {
            Label label = new Label(word.toUpperCase());
            label.getStyleClass().addAll("word", "solved");
            label.setMaxWidth(Double.MAX_VALUE);
            chainBox.getChildren().add(label);
        }
    }

    @FXML
    private void onBackToLobby() {
        manager.getNetwork().closeActiveConnection();
        manager.showLobby();
    }
}
