# Funzionamento di GameEngine

## 1. Struttura

Il package `reazionecatena_jfx.reazionecatena_jfx.logic` contiene il motore
della partita. La logica è indipendente da JavaFX, dalla rete e dal caricamento
del JSON.

| Classe | Responsabilità |
| --- | --- |
| `GameEngine` | Gestisce stato, tentativi, turni, punteggi e fine partita. |
| `GuessCommand` | Rappresenta un tentativo con giocatore, direzione e parola. |
| `ScoringStrategy` | Definisce i punti assegnati a una risposta corretta. |

## 2. Creazione della partita

Il costruttore riceve una lista di esattamente sette parole, tutte valorizzate.
La lista viene copiata e gli spazi iniziali e finali delle parole sono rimossi.

```java
import java.util.Arrays;
import reazionecatena_jfx.reazionecatena_jfx.logic.GameEngine;
import reazionecatena_jfx.reazionecatena_jfx.logic.GuessCommand;

GameEngine engine = new GameEngine(Arrays.asList(
    "CARTA", "CREDITO", "BANCA", "CONTO", "CORRENTE", "ELETTRICA", "ENERGIA"
));
```

Gli indici della catena vanno da 0 a 6. All'inizio l'host ha il turno ed
entrambi i giocatori hanno zero punti.

| Indice | Visualizzazione | Stato |
| --- | --- | --- |
| 0 | CARTA | Risolta, parola iniziale |
| 1 | C------ | Attiva TOP |
| 2 | ----- | Bloccata |
| 3 | ----- | Bloccata |
| 4 | -------- | Bloccata |
| 5 | E-------- | Attiva BOTTOM |
| 6 | ENERGIA | Risolta, parola finale |

La frontiera TOP si sposta verso il basso, mentre BOTTOM si sposta verso
l'alto. Quando coincidono, entrambe le direzioni puntano alla stessa parola
e condividono le lettere svelate.

## 3. Invio di un tentativo

```java
GameEngine.GuessResult result = engine.submitGuess(
    GameEngine.Player.HOST,
    GameEngine.Direction.TOP,
    "credito"
);
```

| Valore restituito | Effetto sul motore |
| --- | --- |
| `GuessResult.CORRECT` | Risolve la parola, assegna i punti, avanza la frontiera e mantiene il turno del giocatore. |
| `GuessResult.INCORRECT` | Svela una lettera aggiuntiva della parola scelta, assegna zero punti e passa il turno all'avversario. |

Il confronto ignora maiuscole, minuscole e spazi ai bordi del tentativo.
Le lettere svelate hanno come limite la lunghezza della parola. Anche quando
tutte le lettere sono visibili, occorre inviare la risposta esatta per risolverla.

Nell'esempio il risultato è `CORRECT`, il punteggio dell'host diventa 10
e la frontiera TOP passa all'indice 2. La parola BANCA viene mostrata come
`B----`.

La successiva risposta sbagliata produce invece questo risultato.

```java
GameEngine.GuessResult wrong = engine.submitGuess(
    GameEngine.Player.HOST, GameEngine.Direction.TOP, "MELA"
);
// INCORRECT
// engine.getMaskedWord(2) -> "BA---"
// engine.getCurrentPlayer() -> GUEST
```

### Errori di utilizzo

| Condizione | Eccezione |
| --- | --- |
| Partita terminata o giocatore fuori turno | `IllegalStateException` |
| Tentativo nullo o vuoto | `IllegalArgumentException` |
| Giocatore o direzione null | `NullPointerException` |
| Catena di dimensione diversa da 7 o con parole nulle/vuote | `IllegalArgumentException` |
| Lista o strategia null | `NullPointerException` |
| Indice della parola fuori da 0 a 6, nei metodi che leggono parole o lettere | `IndexOutOfBoundsException` |

`isActive(index)` restituisce false anche per un indice fuori intervallo.
Un tentativo rifiutato con un'eccezione di validazione lascia lo stato invariato.

## 4. Design pattern

### Strategy

`ScoringStrategy` è un'interfaccia funzionale. Il motore le delega il calcolo
dei punti per ogni risposta esatta, passando il booleano `finalWord`.
Il valore è true quando resta una sola parola da risolvere.

La strategia predefinita assegna 10 punti per parola e 20 punti aggiuntivi
per l'ultima parola. Per una partita con regole diverse si può fornire una lambda.

```java
GameEngine customEngine = new GameEngine(
    engine.getWords(),
    finalWord -> finalWord ? 50 : 5
);
```

In questo esempio le risposte corrette valgono 5 punti e l'ultima vale
50 punti totali. Le risposte sbagliate valgono sempre zero. Una strategia
deve restituire un intero non negativo, essere deterministica e priva
di effetti collaterali. Un punteggio negativo produce `IllegalStateException`;
un totale che supera la capacità di un int produce `ArithmeticException`.
Il calcolo avviene prima della modifica dello stato della partita.

### Command

`GuessCommand` racchiude i dati di un tentativo in un oggetto immutabile.
Può essere creato dal controller e passato al motore locale o remoto.

```java
GuessCommand command = new GuessCommand(
    GameEngine.Player.HOST,
    GameEngine.Direction.TOP,
    "CREDITO"
);
GameEngine.GuessResult result = command.execute(engine);
```

L'esempio va eseguito su una partita appena inizializzata. `execute(engine)`
richiama `submitGuess` e restituisce lo stesso enum `GuessResult`.
I getter `getPlayer()`, `getDirection()` e `getGuess()` restituiscono
rispettivamente `Player`, `Direction` e `String`.

Il comando implementa `Serializable` e può quindi essere incluso in futuro
nel payload di un `NetworkMessage`. Il controller deve applicare ogni comando
una sola volta per motore, nello stesso ordine su entrambi i PC. Il comando
non gestisce la trasmissione né il rilevamento dei duplicati.

## 5. Metodi pubblici e valori restituiti

| Metodo | Tipo restituito | Significato |
| --- | --- | --- |
| `submitGuess(player, direction, guess)` | `GuessResult` | Esito del tentativo, CORRECT o INCORRECT. |
| `isGameOver()` | `boolean` | True quando tutte le cinque parole centrali sono state risolte. |
| `getTopIndex()` | `int` | Indice della frontiera superiore, -1 a partita conclusa. |
| `getBottomIndex()` | `int` | Indice della frontiera inferiore, -1 a partita conclusa. |
| `isSolved(index)` | `boolean` | True se la parola è stata risolta o è uno dei due estremi. |
| `isActive(index)` | `boolean` | True se la parola appartiene a una delle frontiere attive. |
| `getRevealedLetters(index)` | `int` | Numero di caratteri visibili della parola. |
| `getMaskedWord(index)` | `String` | Parola completa se risolta, altrimenti lettere visibili e trattini. |
| `getCurrentPlayer()` | `Player` | Giocatore di turno (HOST o GUEST). Dopo la fine conserva l'ultimo giocatore attivo. |
| `getScore(player)` | `int` | Punteggio del giocatore indicato. |
| `getWords()` | `List<String>` | Tutte le parole originali, in una lista non modificabile. |
| `getWinner()` | `Optional<Player>` | Vincitore presente a fine partita; vuoto durante la partita o in caso di pareggio. |

Per aggiornare la futura interfaccia si può interrogare il motore dopo ogni
tentativo. Gli stati grafici si distinguono verificando prima `isSolved`,
poi `isActive`, e usando `getMaskedWord` per il testo visualizzato.

## 6. Fine partita

La partita finisce quando TOP supera BOTTOM. L'ultima risposta corretta
riceve 30 punti totali con la strategia predefinita. Il massimo punteggio
ottenibile con le regole standard è 70 punti.

```java
if (engine.isGameOver()) {
    int hostPoints = engine.getScore(GameEngine.Player.HOST);
    int guestPoints = engine.getScore(GameEngine.Player.GUEST);
    String winner = engine.getWinner()
        .map(Enum::name)
        .orElse("Pareggio");

    System.out.println(winner);
    System.out.println(hostPoints + " - " + guestPoints);
    System.out.println(engine.getWords());
}
```

## 7. Collegamento con gli altri moduli

L'host dovrà fornire le sette parole al motore e inviare la stessa catena al
guest. I due motori dovranno usare la stessa strategia di punteggio e gli
stessi ruoli HOST/GUEST, indipendentemente da chi sta usando il PC locale.

Ogni tentativo dovrà essere applicato in ordine su entrambe le istanze.
Dopo l'applicazione si possono leggere punteggi, lettere visibili, frontiere
e turno per aggiornare la schermata. Le chiamate che modificano lo stato
devono avvenire in sequenza, per esempio sul thread JavaFX.
