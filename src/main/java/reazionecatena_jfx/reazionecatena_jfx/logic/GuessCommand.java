package reazionecatena_jfx.reazionecatena_jfx.logic;

import java.io.Serializable;
import java.util.Objects;

/**
 * Command: rappresenta un singolo tentativo, eseguibile su un GameEngine.
 * Gli stessi dati possono essere trasmessi e applicati anche dall'avversario.
 */
public final class GuessCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    private final GameEngine.Player player;
    private final GameEngine.Direction direction;
    private final String guess;

    public GuessCommand(GameEngine.Player player, GameEngine.Direction direction, String guess) {
        this.player = Objects.requireNonNull(player, "Giocatore mancante");
        this.direction = Objects.requireNonNull(direction, "Direzione mancante");
        this.guess = Objects.requireNonNull(guess, "Tentativo mancante");
    }

    public GameEngine.GuessResult execute(GameEngine engine) {
        Objects.requireNonNull(engine, "Motore mancante");
        return engine.submitGuess(player, direction, guess);
    }

    public GameEngine.Player getPlayer() {
        return player;
    }

    public GameEngine.Direction getDirection() {
        return direction;
    }

    public String getGuess() {
        return guess;
    }
}
