package reazionecatena_jfx.reazionecatena_jfx.logic;

/**
 * Strategy: definisce il punteggio da assegnare per una risposta corretta.
 * La strategia deve essere deterministica e restituire punti non negativi.
 */
@FunctionalInterface
public interface ScoringStrategy {

    int pointsForCorrectGuess(boolean finalWord);
}
