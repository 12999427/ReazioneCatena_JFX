package reazionecatena_jfx.reazionecatena_jfx.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import reazionecatena_jfx.reazionecatena_jfx.NetworkMessage;
import reazionecatena_jfx.reazionecatena_jfx.logic.GameEngine;
import reazionecatena_jfx.reazionecatena_jfx.logic.GuessCommand;

import java.util.ArrayList;
import java.util.List;

public class GameController {
    private static final String WORDS_KEY = "words";
    private static final String COMMAND_KEY = "command";

    @FXML private Label localScoreLabel;
    @FXML private Label opponentScoreLabel;
    @FXML private Label turnLabel;
    @FXML private VBox chainBox;
    @FXML private RadioButton topRadio;
    @FXML private RadioButton bottomRadio;
    @FXML private TextField guessField;
    @FXML private Button sendButton;
    @FXML private Label resultLabel;

    private SceneManager manager;
    private String opponent;
    private GameEngine.Player localPlayer;
    private GameEngine engine;

    void init(SceneManager manager, String opponent, boolean host) {
        this.manager = manager;
        this.opponent = opponent;
        this.localPlayer = host ? GameEngine.Player.HOST : GameEngine.Player.GUEST;

        if (host) {
            ArrayList<String> words = new ArrayList<>(manager.getChainRepository().getRandomChain().getParole());
            engine = new GameEngine(words);
            manager.getNetwork().sendMessage(
                    new NetworkMessage(NetworkMessage.Type.GAME_START, manager.getNickname())
                            .put(WORDS_KEY, words));
        }
        refresh();
    }

    @FXML
    private void onSend() {
        String guess = guessField.getText().trim();
        if (guess.isEmpty() || !isMyTurn()) {
            return;
        }
        GameEngine.Direction direction = topRadio.isSelected()
                ? GameEngine.Direction.TOP : GameEngine.Direction.BOTTOM;
        GuessCommand command = new GuessCommand(localPlayer, direction, guess);

        GameEngine.GuessResult result = command.execute(engine);
        manager.getNetwork().sendMessage(
                new NetworkMessage(NetworkMessage.Type.GUESS_WORD, manager.getNickname())
                        .put(COMMAND_KEY, command));
        guessField.clear();
        resultLabel.setText(result == GameEngine.GuessResult.CORRECT
                ? "Esatto! Tocca ancora a te." : "Sbagliato, passa il turno.");
        afterGuess();
    }

    @SuppressWarnings("unchecked")
    void handleMessage(NetworkMessage message) {
        if (message.getType() == NetworkMessage.Type.GAME_START && engine == null) {
            engine = new GameEngine((List<String>) message.get(WORDS_KEY));
            refresh();
        } else if (message.getType() == NetworkMessage.Type.GUESS_WORD && engine != null) {
            GuessCommand command = (GuessCommand) message.get(COMMAND_KEY);
            if (command.getPlayer() == localPlayer || command.getPlayer() != engine.getCurrentPlayer()) {
                return; // tentativo fuori turno
            }
            GameEngine.GuessResult result = command.execute(engine);
            resultLabel.setText(opponent + " ha provato \"" + command.getGuess() + "\": "
                    + (result == GameEngine.GuessResult.CORRECT ? "esatto!" : "sbagliato."));
            afterGuess();
        }
    }

    private void afterGuess() {
        if (engine.isGameOver()) {
            manager.showGameOver(engine, localPlayer, opponent);
        } else {
            refresh();
        }
    }

    private boolean isMyTurn() {
        return engine != null && !engine.isGameOver() && engine.getCurrentPlayer() == localPlayer;
    }

    private void refresh() {
        boolean myTurn = isMyTurn();
        GameEngine.Player other = localPlayer == GameEngine.Player.HOST
                ? GameEngine.Player.GUEST : GameEngine.Player.HOST;

        localScoreLabel.setText(manager.getNickname() + ": " + (engine == null ? 0 : engine.getScore(localPlayer)));
        opponentScoreLabel.setText(opponent + ": " + (engine == null ? 0 : engine.getScore(other)));
        turnLabel.setText(engine == null ? "In attesa della catena..." : myTurn ? "Tocca a te" : "Turno avversario");

        topRadio.setDisable(!myTurn);
        bottomRadio.setDisable(!myTurn);
        guessField.setDisable(!myTurn);
        sendButton.setDisable(!myTurn);

        chainBox.getChildren().clear();
        if (engine == null) {
            return;
        }
        for (int i = 0; i < GameEngine.WORD_COUNT; i++) {
            Label word = new Label(engine.getMaskedWord(i));
            String state = engine.isSolved(i) ? "solved" : engine.isActive(i) ? "active" : "locked";
            word.getStyleClass().addAll("word", state);
            word.setMaxWidth(Double.MAX_VALUE);
            chainBox.getChildren().add(word);
        }
        if (myTurn) {
            guessField.requestFocus();
        }
    }
}
