package reazionecatena_jfx.reazionecatena_jfx.logic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class GameEngine {

    public enum Direction {
        TOP, BOTTOM
    }

    public enum Player {
        HOST, GUEST
    }

    public enum GuessResult {
        CORRECT, INCORRECT
    }

    public static final int WORD_COUNT = 7;
    public static final int POINTS_PER_WORD = 10;
    public static final int FINAL_BONUS = 20;

    private final List<String> words;
    private final ScoringStrategy scoringStrategy;
    private final boolean[] solved = new boolean[WORD_COUNT];
    private final int[] revealedLetters = new int[WORD_COUNT];

    private int topIndex = 1;
    private int bottomIndex = WORD_COUNT - 2;
    private int hostScore;
    private int guestScore;
    private Player currentPlayer = Player.HOST;

    public GameEngine(List<String> words) {
        this(words, finalWord -> POINTS_PER_WORD + (finalWord ? FINAL_BONUS : 0));
    }

    public GameEngine(List<String> words, ScoringStrategy scoringStrategy) {
        this.scoringStrategy = Objects.requireNonNull(scoringStrategy, "Strategia mancante");
        Objects.requireNonNull(words, "La catena non puo' essere nulla");
        if (words.size() != WORD_COUNT) {
            throw new IllegalArgumentException("La catena deve contenere sette parole");
        }

        List<String> copy = new ArrayList<>(WORD_COUNT);
        for (String word : words) {
            if (word == null || word.trim().isEmpty()) {
                throw new IllegalArgumentException("Le parole non possono essere vuote");
            }
            copy.add(word.trim());
        }
        this.words = Collections.unmodifiableList(copy);

        // Le due parole agli estremi sono sempre visibili.
        solveWord(0);
        solveWord(WORD_COUNT - 1);
        revealFrontiers();
    }

    /**
     * Applica un tentativo del giocatore attivo. Un errore svela una lettera
     * e cede il turno; una risposta esatta mantiene il turno.
     */
    public GuessResult submitGuess(Player player, Direction direction, String guess) {
        Objects.requireNonNull(player, "Giocatore mancante");
        Objects.requireNonNull(direction, "Direzione mancante");
        if (isGameOver()) {
            throw new IllegalStateException("La partita e' terminata");
        }
        if (player != currentPlayer) {
            throw new IllegalStateException("Non e' il turno di questo giocatore");
        }
        if (guess == null || guess.trim().isEmpty()) {
            throw new IllegalArgumentException("Inserire una parola");
        }

        int index = direction == Direction.TOP ? topIndex : bottomIndex;
        String word = words.get(index);
        if (!word.equalsIgnoreCase(guess.trim())) {
            revealedLetters[index] = Math.min(revealedLetters[index] + 1, word.length());
            currentPlayer = player == Player.HOST ? Player.GUEST : Player.HOST;
            return GuessResult.INCORRECT;
        }

        int points = scoringStrategy.pointsForCorrectGuess(topIndex == bottomIndex);
        if (points < 0) {
            throw new IllegalStateException("La strategia ha restituito punti negativi");
        }
        int newScore = Math.addExact(getScore(player), points);

        solveWord(index);
        if (direction == Direction.TOP) {
            topIndex++;
        } else {
            bottomIndex--;
        }

        if (!isGameOver()) {
            revealFrontiers();
        }

        if (player == Player.HOST) {
            hostScore = newScore;
        } else {
            guestScore = newScore;
        }
        return GuessResult.CORRECT;
    }

    private void solveWord(int index) {
        solved[index] = true;
        revealedLetters[index] = words.get(index).length();
    }

    private void revealFrontiers() {
        // Se le frontiere coincidono, condividono le lettere gia' svelate.
        revealedLetters[topIndex] = Math.max(1, revealedLetters[topIndex]);
        revealedLetters[bottomIndex] = Math.max(1, revealedLetters[bottomIndex]);
    }

    public boolean isGameOver() {
        return topIndex > bottomIndex;
    }

    public int getTopIndex() {
        return isGameOver() ? -1 : topIndex;
    }

    public int getBottomIndex() {
        return isGameOver() ? -1 : bottomIndex;
    }

    public boolean isSolved(int index) {
        return solved[index];
    }

    public boolean isActive(int index) {
        return !isGameOver() && (index == topIndex || index == bottomIndex);
    }

    public int getRevealedLetters(int index) {
        return revealedLetters[index];
    }

    /**
     * Restituisce la parola completa se risolta, altrimenti le lettere
     * iniziali visibili seguite da un trattino per ogni lettera nascosta.
     */
    public String getMaskedWord(int index) {
        String word = words.get(index);
        StringBuilder display = new StringBuilder(word.substring(0, revealedLetters[index]));
        for (int i = revealedLetters[index]; i < word.length(); i++) {
            display.append('-');
        }
        return display.toString();
    }

    public Player getCurrentPlayer() {
        return currentPlayer;
    }

    public int getScore(Player player) {
        Objects.requireNonNull(player, "Giocatore mancante");
        return player == Player.HOST ? hostScore : guestScore;
    }

    public List<String> getWords() {
        return words;
    }

    /**
     * Il vincitore e' disponibile a fine partita; un Optional vuoto
     * a partita terminata indica un pareggio.
     */
    public Optional<Player> getWinner() {
        if (!isGameOver() || hostScore == guestScore) {
            return Optional.empty();
        }
        return Optional.of(hostScore > guestScore ? Player.HOST : Player.GUEST);
    }
}

