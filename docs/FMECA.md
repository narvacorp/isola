# Avvocato del diavolo, premortem e FMECA (21/12/2026)

Analisi statica di Codex Astra sul commit `d082581`, poi verifiche sul Motorola. Le righe di codice citate sono quelle di allora.

## Esito delle correzioni

| Guasto | RPN | Stato |
|---|---:|---|
| Ricerca locale che finisce sul web | 384 | Corretto: serve il tasto "Cerca su Google" |
| La X cancella la notifica di sistema | 294 | Corretto e provato; una voce nascosta torna libera quando la notifica finisce |
| Dati personali nel backup nel cloud | 270 | Corretto: esclusi; restano nel passaggio a un telefono nuovo |
| Widget orfani dopo un'aggiunta interrotta | 216 | Corretto: riconciliazione all'avvio; non provato |
| Attività promossa davanti a una chiamata | 196 | Corretto, con test |
| Ascolto dei widget fallito in silenzio | 192 | Corretto: tre nuovi tentativi e registro |
| Notizie vecchie non segnalate | 175 | Corretto |
| Vista di un widget disinstallato | 168 | Corretto: eliminata alla ripresa; non provato con una disinstallazione vera |
| Risposta alla conversazione sbagliata | 162 | Corretto: senza identità certa si apre l'app |
| Icone delle notifiche sul thread principale | 150 | Rinviato (I-40) |
| Widget e preferenze incoerenti | 147 | Corretto: prima si salva, poi si elimina |
| Icone sparite durante un aggiornamento | 120 | Corretto; componente rinominato rinviato (I-41) |
| Arresto ripetuto all'avvio | 100 | Corretto: home di emergenza, provata con arresti forzati |
| Preferenze illeggibili o corrotte | 96 | In parte: errore visibile; copia recuperabile rinviata (I-42) |
| Isola tagliata con caratteri grandi | 72 | Corretto: la scheda cresce con il testo; da provare dal vivo |
| Catalogo app vuoto dopo il riavvio | 54 | Corretto: nuovi tentativi; da provare con un riavvio vero |
| Discover aperto per sbaglio | 54 | Corretto: conta lo spostamento netto; provato |
| Prima dello sblocco (Direct Boot) | 20 | Limite accettato |

## Analisi originale


**Verdetto: non lo imposterei ancora come Home predefinita dell’unico telefono personale.** Il rischio principale è la capacità di recuperare da un guasto mentre Isola è già il launcher di sistema.

Ho esaminato `docs/decisioni.md`, `docs/BACKLOG.md` e tutto `app/src/main`, comprese le modifiche intervenute durante l’analisi. Riferimento finale `d082581`.

**Audit precedente.** Ho verificato direttamente le modifiche introdotte da `343155e` e mantenute nel codice attuale. Sono presenti la rivalidazione del destinatario, l’azzeramento della bozza, la protezione delle preferenze, il ricalcolo transazionale della Home, lo scambio degli slot, la separazione dei profili, l’esclusione dal backup delle statistiche, la gestione dei callback hardware e la priorità delle notifiche persistenti. Restano alcuni limiti descritti sotto. Il rapporto numerato originale non è nel repository, quindi non posso certificare la corrispondenza puntuale 1, 2, 5–12.

### A) Avvocato del diavolo — le cinque obiezioni

1. **Manca una Home di emergenza.** Un errore riproducibile durante la composizione iniziale può ripresentarsi a ogni pressione di Home. Nessuna modalità di recupero esclude automaticamente widget e personalizzazioni.
2. **L’Island altera il comportamento delle notifiche.** La X promette di togliere dalla Island, ma richiede la cancellazione della notifica Android. Inoltre un’attività promossa può precedere una chiamata entrante.
3. **La privacy supera quanto suggerisce l’interfaccia.** Una ricerca locale senza risultati può finire sul web premendo Invio. Promemoria, città e disposizione delle app rimangono eleggibili per il backup Android.
4. **Il costo energetico e di manutenzione cresce con le funzioni.** Listener, elaborazione delle icone, widget esterni, RSS e meteo convivono nello stesso processo. La misura di zero fotogrammi del prototipo non certifica il consumo della versione attuale.
5. **Si rinuncia a comportamenti consolidati di Motorola.** Barra di stato sostitutiva, API interne per tendina e fotocamera, Discover esterno, orientamento bloccato e Island a dimensioni fisse richiedono manutenzione e penalizzano alcune esigenze di accessibilità.

### B) Premortem — 21 marzo 2027

| Causa del ritorno a Motorola | Segnale precoce | Prevenzione |
|---|---|---|
| 1. Widget meteo congelato o scomparso | L’ora del widget resta indietro dopo il ritorno alla Home | Verificare ascolto, provider e ID a ogni ripresa |
| 2. Notifiche perse o chiamate poco visibili | Dopo una X sparisce anche l’avviso nella tendina | Scarto locale e precedenza assoluta alle chiamate |
| 3. Home vuota dopo riavvio o aggiornamento | Icone assenti che ricompaiono soltanto riaprendo Isola | Nuovo caricamento automatico e Home minima |
| 4. Gesti quotidiani frustranti | Google si apre involontariamente, tendina difficile da raggiungere | Rendere il gesto facoltativo e verificare le alternative |
| 5. Consumo o fluidità peggiori nel tempo | Scatti durante raffiche di notifiche o apertura delle notizie | Misurare il consumo reale e limitare il lavoro sul thread principale |
| 6. Personalizzazione poco affidabile | Applicazioni dichiarate aggiunte ma assenti, configurazioni perse | Confermare gli esiti effettivi ed esportare la configurazione |

### C) FMECA

G = gravità, P = probabilità stimata, R = difficoltà di rilevazione, 10 = invisibile. **RPN = G × P × R.** Punteggi comparativi di audit statico, senza frequenze sperimentali.
Abbreviazioni dei file Kotlin: VM = `LauncherViewModel`, PR = `LauncherPreferencesRepository`, NL = `IsolaNotificationListener`, SW = `SystemWidgets`, SB = `SystemWidgetBoard`, IA = `InstalledAppsRepository`, MA = `MainActivity`.

| Funzione | Modo di guasto | Effetto | Causa, file:riga | G | P | R | RPN | Azione minima |
|---|---|---|---|---:|---:|---:|---:|---|
| Ricerca locale | Invio senza risultati avvia ricerca web | Testo privato trasmesso al gestore della ricerca | `AppDrawerSheet:303–310`, `VM:689–697` | 8 | 6 | 8 | **384** | Web solo con comando esplicito |
| Notifiche | X cancella anche nel sistema | Perdita dell’avviso originale | `DynamicIslandCards:101–102`, `VM:416–422`, `NL:169–172` | 7 | 7 | 6 | **294** | Nascondere solo localmente |
| Backup | Preferenze incluse nel backup | Esportazione potenziale di promemoria, città e app | `AndroidManifest.xml:39–41`, `data_extraction_rules.xml:7–20`, `PR:45–56` | 6 | 5 | 9 | **270** | Esclusioni esplicite dei dati sensibili |
| Widget, processo ucciso | Perdita ID in configurazione | ID allocato senza widget recuperabile | `AndroidManifest.xml:53`, `SW:35–49,62,85–90` | 6 | 4 | 9 | **216** | Persistenza del pending e riconciliazione ID |
| Chiamate | Attività promossa precede chiamata entrante | Chiamata relegata a elemento secondario | `IslandFeed:35–42`, `VM:405–414` | 7 | 4 | 7 | **196** | Chiamata entrante prima della promozione |
| Widget, ripresa | `startListening` fallisce silenziosamente | Widget apparentemente valido ma fermo | `SW:52–53`, `MA:169–177` | 6 | 4 | 8 | **192** | Registrare errore, ritentare e segnalarlo |
| Notizie | Aggiornamento fallito con cache presente | Titoli obsoleti senza segnalazione | `VM:524–531`, `NewsFeed:64–83` | 5 | 5 | 7 | **175** | Mostrare errore e ora ultimo aggiornamento |
| Widget, provider rimosso | Vista conservata dopo disinstallazione | Contenuto vecchio e memoria trattenuta | `SW:33,98–107,123–125` | 6 | 4 | 7 | **168** | Gestire `onAppWidgetRemoved` e invalidare cache |
| Risposte rapide | Identità indistinguibile se il mittente riutilizza intent e metadati | Possibile risposta alla conversazione errata | `NL:57–75,176–191,376–390` | 9 | 2 | 9 | **162** | Aprire l’app quando manca un’identità affidabile |
| Notifiche, prestazioni | Caricamento icone sincrono a ogni evento | Scatti della Home e lavoro anche fuori schermata | `NL:226–231,352–368` | 5 | 5 | 6 | **150** | Cache e decodifica fuori dal thread principale |
| Widget, salvataggio | Eliminazione host prima della conferma DataStore, aggiunta senza controllo esito | Configurazione incoerente, perdita orologio/meteo | `MA:370`, `VM:896–915` | 7 | 3 | 7 | **147** | Confermare scrittura e compensare i fallimenti |
| Aggiornamento app | Rimozione temporanea trattata come definitiva, componente rinominato irrisolto | Icone mancanti o dock incompleto | `IA:132–138`, `KeyMigration:5–11`, `MA:243–245` | 5 | 6 | 4 | **120** | Gestire `replacing` e rimappare per pacchetto/profilo |
| Home, RemoteViews | Eccezione non intercettata nella creazione o nel ridimensionamento | Crash ripetibile al caricamento del widget | `SW:104–116`, `SB:64–72` | 10 | 2 | 5 | **100** | Isolare il widget, segnaposto e avvio protetto |
| DataStore | Lettura persistentemente fallita o file corrotto | Home provvisoria indefinita oppure configurazione azzerata | `PR:22–24,59–66`, `VM:269–273` | 8 | 3 | 4 | **96** | Stato degradato visibile e copia recuperabile |
| Island, accessibilità | Altezze fisse con caratteri grandi | Testo e comandi compressi o tagliati | `DynamicIsland:131–139,349–356`, `DynamicIslandCards:208–233` | 8 | 3 | 3 | **72** | Altezza adattiva e contenuto scorrevole |
| Avvio e riavvio | Prima scansione fallita senza nuovo tentativo | Catalogo vuoto e inizializzazione sospesa | `IA:72–99,197–206`, `VM:210–220,269–273` | 9 | 2 | 3 | **54** | Gestire `error`, riprovare e offrire Impostazioni |
| Discover | Accumulo positivo del trascinamento senza sottrarre il ritorno | Apertura involontaria dell’app Google | `MA:309–321`, `VM:731–734` | 3 | 6 | 3 | **54** | Spostamento netto e reset su annullamento |
| Direct Boot | Activity non disponibile prima del primo sblocco | Isola non opera in quella fase | `AndroidManifest.xml:38–64`, `PR:22–24` | 2 | 10 | 1 | **20** | Verificare transizione allo sblocco sul Motorola |

**Precisazioni tecniche**
- `stateNotNeeded=true` consente ad Android di omettere il salvataggio dello stato. Il registro di `pending` da solo non garantisce il recupero. [Documentazione Activity](https://developer.android.com/guide/topics/manifest/activity-element)
- Android gestisce già il cambio di provider e diversi errori di inflazione e layout delle RemoteViews. Restano scoperti gli errori esterni a queste protezioni. Non ho dimostrato una perdita permanente di memoria dell’Activity. [AppWidgetHost](https://developer.android.com/reference/android/appwidget/AppWidgetHost) e [sorgente AOSP](https://android.googlesource.com/platform/frameworks/base/+/refs/heads/main/core/java/android/appwidget/AppWidgetHostView.java)
- Il rischio residuo delle risposte dipende dal comportamento dell’app mittente, che può sostituire gli extra dello stesso [PendingIntent](https://developer.android.com/reference/android/app/PendingIntent). La rivalidazione introdotta è comunque sostanziale.
- Il [Direct Boot](https://developer.android.com/privacy-and-security/direct-boot) è un limite previsto. Non deduco un blocco del telefono. Il blocco verticale introdotto da `d082581` riduce il rischio in orizzontale, lasciando irrisolta l’adattabilità.
- Le esclusioni delle statistiche sono corrette. Il restante DataStore ricade nelle regole ordinarie di [Auto Backup](https://developer.android.com/identity/data/autobackup).

### D) Correzioni

**PRIMA di impostarlo predefinito**
- Home di recupero senza widget esterni, con accesso diretto alle impostazioni del launcher.
- Recupero automatico del catalogo app e gestione visibile degli errori DataStore.
- Riconciliazione ID widget, gestione provider rimossi, errori di ascolto e salvataggi.
- X esclusivamente locale, chiamate prioritarie e risposte prudenti nei casi ambigui.
- Ricerca web esplicita e protezione dei dati personali nel backup.
- Collaudo della build `personal` sul Motorola con riavvio, primo sblocco, processo ucciso, aggiornamento/disinstallazione widget, chiamate e ritorno alla Home Motorola.

**Rinviabili**
- Discover, indicazione di obsolescenza delle notizie, ottimizzazione RSS e orientamento orizzontale.
- Esportazione completa, rimappatura automatica delle app rinominate e ottimizzazioni delle icone.
- Adattamento ai caratteri grandi soltanto se la dimensione effettivamente utilizzata supera il collaudo.

**Limiti della verifica.** Nessuna modifica, compilazione, esecuzione Gradle o prova sul telefono. Restano da misurare consumi, memoria, tempi di ripresa e comportamento effettivo di Android 17 Motorola, 3B Meteo e applicazioni di messaggistica.