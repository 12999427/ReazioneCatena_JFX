1. Modulo Dati & JSON (Package model + resources)
   File src/main/resources/catene.json: Creare l'archivio delle catene di parole (array di oggetti con id e lista di 7 parole, dove la prima e l'ultima sono fisse e le 5 centrali sono da indovinare).
   pom.xml: Aggiungere la dipendenza Maven per Gson (com.google.code.gson:gson) per poter leggere il JSON.
   WordChain.java: Classe modello che mappa una singola catena letta dal file JSON.
   ChainRepository.java: Classe che carica catene.json all'avvio e fornisce un metodo per estrarre una catena casuale (getRandomChain()).
2. Motore di Gioco (Package model o logic)
   GameEngine.java: Gestisce tutta la logica pura della partita (indipendente da rete e grafica):
   Stato della catena (parole già indovinate, lettere svelate per ciascuna parola, indici delle due frontiere attive TOP e BOTTOM).
   Validazione del tentativo (submitGuess): controllo della parola (case-insensitive), avanzamento della frontiera e assegnazione punti se esatta, oppure svelamento di una lettera aggiuntiva e passaggio del turno se sbagliata.
   Bonus finale al completamento dell'ultima parola mancante e verifica fine partita.
3. Interfaccia Grafica & Controller JavaFX (Package controller + resources/*.fxml)
   Schermata Lobby (lobby-view.fxml + LobbyController):
   Input per inserire il proprio nickname e avviare la rete (GameConnectionHandler.startNetwork()).
   ListView<PeerInfo> collegata a onPeerListUpdated per mostrare i giocatori liberi in LAN.
   Pulsante "Sfida" (sendInvite) e gestione del popup di conferma quando arriva un invito (onInviteReceived).
   Schermata Tavolo da Gioco (game-view.fxml + GameController):
   Visualizzazione verticale della catena di 7 parole (parole risolte, parole attive con lettere iniziali + trattini, parole bloccate).
   Selettore della direzione (tentativo dall'alto o dal basso), campo di testo per scrivere la parola e pulsante di invio.
   Pannello punteggi dei due giocatori e indicatore del turno attivo ("Tocca a te" / "Turno avversario").
   Collegamento con la rete: l'host pesca la catena da ChainRepository e la invia in GAME_START; ad ogni tentativo si invia GUESS_WORD e si aggiorna GameEngine su entrambi i PC.
   Schermata Fine Partita (gameover-view.fxml + GameOverController):
   Mostra la catena svelata per intero, il vincitore, i punteggi finali e il pulsante per tornare alla lobby.
   Gestione Cambio Scene (SceneManager o in HelloApplication):
   Utility per passare pulitamente da Lobby -> Gioco -> Fine Partita sullo stesso Stage, assicurandosi di chiamare network.shutdownAll() alla chiusura della finestra (stop()).