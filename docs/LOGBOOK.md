# Logbook

## 2026-12-21: dal prototipo al launcher vero

- **Punto di partenza** (build di prova, a riposo, isola chiusa): 404 fotogrammi in 5 s, circa 18% di un core, 284 MB. Musica, meteo, risposte e chiamate simulate.
- **Primo passo** (`fe02e0e`): 0 fotogrammi in 5 s a riposo; Island spostata sul foro.
- **Sera:** integrate le correzioni del primo audit; contatori, forma delle icone, notizie, widget 3B Meteo. Avvocato del diavolo, premortem e FMECA in `FMECA.md`: 15 guasti corretti (uno con una parte rinviata), 1 in parte, 1 rinviato, 1 accettato.
- **Isola launcher predefinito.** Provati sul Motorola: tasto e gesto Home, Indietro, recenti, processo ucciso, arresti ripetuti, timer con comandi dalla Island. Dopo due arresti Android chiede quale Home usare; scegliendo Isola compare la home di emergenza, da cui si torna anche al launcher Motorola.
- **Misure** (build `personal`, a riposo, con widget e notifiche): 0 fotogrammi in 5 s; memoria 132-207 MB secondo il momento, 144 a regime (138 prima di widget e notizie); 60 ms per ricomparire dopo la chiusura del processo.
- **Aggiornando Isola mentre e sullo schermo** Android mostra per un momento la home Motorola: basta premere Home.
- **Non ancora provati:** riavvio reale con primo sblocco, chiamata vera, risposta a un messaggio vero, consumo su una giornata.
- **Ultimo giro della sera:** ricerca con tastiera pronta, comandi ("batteria", "timer 10"), calcolatrice; Island con piu attivita; app recenti nelle Raccolte; salvataggio e ripristino della configurazione. Provati sul Motorola. Corretto un difetto: scorrendo la Island con tre attivita, la terza non compariva mai. Il resto e nel backlog.
- **Sfondo e aspetto:** scelta dello sfondo dal menu della home (tre sfondi o una foto, copiata dentro Isola); icone in tinta provate e tolte, non piacevano; Raccolta modificabile dal menu di ogni app. Provati sul Motorola con una immagine di prova, poi rimossa.
- **Sfondo di notte:** si attenua quando il telefono passa al tema scuro (tramonto-alba), come fa Motorola; icone e widget restano a piena luminosita. Si spegne dalle impostazioni.
- **Cartelle:** icona sopra icona crea la cartella, sopra una cartella ci entra; nome modificabile, uscita dal menu dell'app, scioglimento. Provando e emerso che il trascinamento in home non era mai partito, perche l'icona consumava il gesto: corretto con `HoldAndDrag.kt`; il menu dell'app ora si apre al rilascio.
