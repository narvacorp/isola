# Logbook

## 2026-12-21: dal prototipo al launcher vero

- **Punto di partenza** (build di prova, a riposo, isola chiusa): 404 fotogrammi in 5 s, circa 18% di un core, 284 MB. Musica, meteo, risposte e chiamate simulate.
- **Primo passo**: 0 fotogrammi in 5 s a riposo; Island spostata sul foro.
- **Sera:** integrate le correzioni del primo audit; contatori, forma delle icone, notizie, widget 3B Meteo. Avvocato del diavolo, premortem e FMECA in `FMECA.md`: 15 guasti corretti (uno con una parte rinviata), 1 in parte, 1 rinviato, 1 accettato.
- **Isola launcher predefinito.** Provati sul Motorola: tasto e gesto Home, Indietro, recenti, processo ucciso, arresti ripetuti, timer con comandi dalla Island. Dopo due arresti Android chiede quale Home usare; scegliendo Isola compare la home di emergenza, da cui si torna anche al launcher Motorola.
- **Misure** (build `personal`, a riposo, con widget e notifiche): 0 fotogrammi in 5 s; memoria 132-207 MB secondo il momento, 144 a regime (138 prima di widget e notizie); 60 ms per ricomparire dopo la chiusura del processo.
- **Aggiornando Isola mentre e sullo schermo** Android mostra per un momento la home Motorola: basta premere Home.
- **Non ancora provati:** riavvio reale con primo sblocco, chiamata vera, risposta a un messaggio vero, consumo su una giornata.
- **Ultimo giro della sera:** ricerca con tastiera pronta, comandi ("batteria", "timer 10"), calcolatrice; Island con piu attivita; app recenti nelle Raccolte; salvataggio e ripristino della configurazione. Provati sul Motorola. Corretto un difetto: scorrendo la Island con tre attivita, la terza non compariva mai. Il resto e nel backlog.
- **Sfondo e aspetto:** scelta dello sfondo dal menu della home (tre sfondi o una foto, copiata dentro Isola); icone in tinta provate e tolte, non piacevano; Raccolta modificabile dal menu di ogni app. Provati sul Motorola con una immagine di prova, poi rimossa.
- **Sfondo di notte:** si attenua quando il telefono passa al tema scuro (tramonto-alba), come fa Motorola; icone e widget restano a piena luminosita. Si spegne dalle impostazioni.
- **Cartelle:** icona sopra icona crea la cartella, sopra una cartella ci entra; nome modificabile, uscita dal menu dell'app, scioglimento. Provando e emerso che il trascinamento in home non era mai partito, perche l'icona consumava il gesto: corretto con `HoldAndDrag.kt`; il menu dell'app ora si apre al rilascio.

## 2026-12-22, mattina: review esterna e Island viva

- **Review di Muse e ChatGPT valutata:** era sul commit iniziale; i rilievi ancora aperti sono corretti o nel backlog (I-43 e seguenti), con un controllo di Codex prima e uno dopo. Gli otto difetti del secondo controllo sono corretti.
- **Provati sul Motorola** con una piccola app di prova, poi disinstallata: banner vero seguito dalla pillola, risposta reale a un messaggio (un solo invio anche con doppio tocco), occhi all'arrivo, comandi rapidi, Non disturbare acceso e spento, focus terminato da solo, respiro, metronomo, moneta, appunto, widget aggiunti, riordinati e tolti in Tool AI, strumenti rapidi modificati e ripristinati.
- **Secondo giro (8:13-8:45):** codici e importi coperti, annullamento delle ultime 12 modifiche, pagine create dall'utente, avvisi regolabili per app, occhi ridisegnati (sorriso, cuori, risata, curiosita, sorpresa, sonno). Sei difetti trovati da Codex e corretti.
- **Provati sul Motorola nel secondo giro:** codice coperto nella scheda, pagina creata e riempita, annullamento, espressioni degli occhi. Le scelte «Solo pillola» e «Mai» sono verificate solo nei test e nel menu, non con un messaggio vero.
- **Prima chiamata vera:** banner di Android e scheda della Island insieme. Corretto: finche il banner squilla la Island resta una pillola. Provato con una chiamata simulata, da confermare con una vera.
- **Occhi anche durante l'uso:** al ritorno sulla home e al cambio pagina, al massimo ogni 45 secondi, nel colore dello sfondo.
- **Prima giornata d'uso (8:58-20:26):** circa 10 ore a batteria. Isola 12 mAh di processore su circa 1.370 stimati (0,9%), di cui 4 a schermo spento. Riavvio riuscito: riparte da sola, notifiche comprese, 11 ore e mezza senza crash. Memoria 219-239 MB contro 176 al mattino: una sola schermata aperta, nessun segno di perdita, da ricontrollare dopo piu giorni. A riposo 0 fotogrammi e 0 processore in 15 secondi.
- **Ancora da provare:** chiamata vera dopo la correzione, memoria dopo piu giorni, pioggia e neve, promemoria acqua, fine del focus con Isola chiusa.

## 2026-12-22, sera: verso la 1.0

- **Fatti:** Island su ogni schermo con regolazione dal vivo, prima configurazione guidata, ordine unico di pagine e widget, README.
- **Difetti trovati provando:** Isola si credeva sempre la Home predefinita; diventando la Home la guida ripartiva da capo; le misure del ritaglio si leggevano una volta sola; su Android 7 la barra di sistema si sovrapponeva a quella di Isola. Tutti corretti, come i sette rilievi di Codex.
- **Provati su emulatore:** Android 15 con foro d'angolo a destra e a sinistra, notch, bordi curvi, nessun ritaglio; tablet in verticale e in orizzontale; Android 7; guida completa, rifiuto, consenso revocato, blocco «impostazioni con limitazioni» simulato.
- **Provati sul Motorola:** aggiornamento senza perdere nulla e senza rivedere la guida, regolazione dal vivo, 0 fotogrammi e 0 processore in 10 secondi a riposo.
- **Cronologia controllata:** nessuna chiave, password o dato personale nei file.
- **Ancora da provare:** altri telefoni veri, persona che non conosce l'app, chiamata vera dopo la correzione, memoria dopo piu giorni (l'aggiornamento di stasera ha azzerato il conteggio), pioggia e neve, promemoria acqua, fine del focus con Isola chiusa.

## 2026-12-24: Isola multilingua e prima beta pubblica

- **Testi in risorse:** inglese predefinito, italiano originale, altre 24 lingue europee tradotte con l'AI. Un controllo automatico verifica chiavi, segnaposto e plurali; nessun madrelingua le ha ancora rilette.
- **Compatibilità:** gli identificativi salvati non cambiano. Configurazioni e file esportati prima di oggi si leggono ancora (coperto dai test).
- **Notizie:** edizione di Google News della lingua scelta, inglese dove non esiste. Le testate italiane sono proposte solo in italiano.
- **Nomi:** nei testi «Dynamic Island» è diventato «Island», perché il primo è un marchio di Apple.
- **Android 10 minimo:** Isola non si installa piu su Android 7, 8 e 9 (decisione dell'utente). Tre chiamate non protette sui sistemi vecchi corrette durante il controllo.

## 2026-12-30: versione 1.1.1, accessori sopra la pillola

- **Accessori:** non vengono più ritagliati. Li disegna un livello sopra la pillola (`IslandGear`), con le stesse misure degli occhi. Il manico della lente va verso l'esterno, il naso finto gira tutto attorno alla fotocamera e il ponte degli occhiali le passa sopra.
- **Ritmo:** animazioni degli occhi circa una volta e mezzo più lente. Il metronomo resta a tempo e lo sguardo segue il dito come prima.
- **Prove:** prove e lint puliti. Visti su emulatore con un foro simulato di 28 dp: lente, berretto, occhiali da sole, naso finto.
- **Ancora da provare:** il foro vero di un telefono.

## 2026-12-30: versione 1.1, gli occhi prendono vita

- **Occhi:** si riempiono d'acqua con un avanzamento, saltano a tempo, scendono ad accompagnare l'icona trascinata, giocano quando la Home è ferma, si svegliano al mattino, si abbagliano con la torcia, cercano anche loro quando la ricerca è a vuoto. Tolte le palpebre inclinate, sembravano cattivi. Sorriso ridisegnato, senza guance.
- **Accessori:** lente quando si cerca, berretto da investigatore quando non si trova, occhiali da sole con la torcia, da vista con le notizie, naso finto e baffi a chi insiste a toccarli. Mai con musica, avanzamenti, chiamate o registrazioni.
- **Batteria:** chi chiudeva la scheda della batteria non la vedeva più fino al riavvio. Corretto.
- **Musica, timer e batteria:** la pillola è tutta per loro. A destra della copertina c'è il tempo che manca.
- **Impostazioni** divise in cinque sezioni. Colori di grafite e comandi neutri, carattere Space Grotesk.
- **App riconosciute dal loro nome di categoria**, scorciatoie delle app nel menu della pressione lunga.
- **Trovati in revisione e corretti:** un'animazione interrotta fermava gli occhi per sempre; il sorriso arrivava anche se l'avviso veniva tolto a mano; scritture da destra a sinistra.
- **Prove:** 126 su 126, lint pulito. Visti su emulatore Android: accessori, acqua, giochi, trascinamento, cartella, ricerca, mattino, torcia, musica.
- **Ancora da provare:** consumo di una giornata con gli occhi nuovi, lettore musicale vero, trascinamento nella barra in basso.
