# Isola: com'è fatto

Una Home per Android con una pillola attorno alla fotocamera che mostra messaggi, chiamate, musica e avanzamenti.

## Schema

![Schema](schemi/architettura.svg)

`schemi/architettura.html` è la versione da esplorare, `schemi/architettura.svg` quella modificabile. L'originale è `schemi/architettura.json`: si cambia quello e si rigenera con Archify, stessa cartella:

```sh
node ~/tools/archify/bin/archify.mjs finalize architecture architettura.json architettura.html --quality standard --no-update-notice
node ~/tools/archify/bin/archify.mjs export-svg architecture architettura.json architettura.svg --theme light
```

## Come nasce quello che vedi nella pillola

1. Un'app mostra un normale avviso di Android.
2. `IsolaNotificationListener` ne riconosce il tipo: chiamata, messaggio, avanzamento, conto alla rovescia, avviso.
3. `IslandFeed` decide che cosa viene prima.
4. `DynamicIsland` disegna la pillola, gli occhi e la scheda con i pulsanti dell'app.

## Gli occhi

Prima il contenuto: con musica, timer, batteria e messaggi la pillola mostra quelli e gli occhi non ci sono. Restano quando non c'è altro, oppure quando sono loro l'indicatore.

| Che cosa succede | Che cosa fanno | Dove |
|---|---|---|
| Nulla | Palpebre, sguardo che segue il dito. Dopo un paio di minuti dormono e non si disegna più nulla | `IslandEyes.kt` |
| Un avanzamento | Stanno fermi e si riempiono come bicchieri, una goccia a ogni passo | `IslandEyes.kt`, `Water` |
| Un metronomo | Saltano a tempo | `Pulse` in `EyeMood.kt` |
| La Home resta ferma | Un aeroplanino dopo 10 secondi, uno yo-yo dopo 60, poi basta | `IslandPlay.kt` |
| Un'icona trascinata | Scendono in una pillola piccola e la accompagnano. Se nasce una cartella si avvicinano fra loro | `IslandTrip.kt` |
| Primo sguardo del mattino | Si svegliano un occhio per volta | `IslandScenes.kt` |
| Torcia accesa | Strizzano gli occhi, poi occhiali da sole finché resta accesa | `EyeStage.steady` |
| Pagina delle notizie | Occhiali da vista finché ci resti | `EyeStage.steady` |
| Ricerca che dura più di un secondo | Una lente passa da un occhio all'altro, una volta | `EyeScene.SEARCH` |
| Ricerca a vuoto | Berretto da investigatore e lente, poi via | `EyeScene.NOT_FOUND` |
| Quattro tocchi di fila sulla pillola a riposo | Occhiali, baffi e naso finto. Il naso è la fotocamera | `EyeStage.answers` |

Un accessorio per volta (`IslandProps.kt`): quello del momento passa davanti a quello che dura. Da fermi non costano nulla. Durante una chiamata o una registrazione non compaiono.

Regole: niente permessi per farli muovere, niente reazioni a ogni tocco, mai palpebre verso il naso. Non ricevono tocchi. Con le animazioni di sistema spente restano aperti e fermi, con il risparmio energetico non giocano.

## Farsi vedere bene in Isola

Non serve nulla di speciale, bastano gli strumenti normali di Android. Vale per le nostre app e per quelle degli altri.

| Che cosa fa l'app | Che cosa mostra Isola |
|---|---|
| Avviso con barra di avanzamento (`setProgress`) | Avanzamento nella pillola |
| Avviso con tempo che scorre (`setUsesChronometer`) | Tempo nella pillola |
| Sveglia (`CATEGORY_ALARM`) | Scheda della sveglia |
| Servizio in attesa (`CATEGORY_SERVICE`, permanente) | Nulla: non è una notizia |
| Pulsanti dell'avviso | Gli stessi, nella scheda |
| Extra `org.narvacorp.live.bpm`, `.beats`, `.start` (primo battito, `elapsedRealtime`) | Occhi a tempo |
| Extra `org.narvacorp.live.done` vero, sull'avviso finale | Un sorriso |
| Scorciatoie Android | Menu della pressione lunga |
| `android:appCategory` | Pagina giusta, se l'app non è già nel catalogo |

## Dove si trova

| Parte | Dove |
|---|---|
| Home, pagine, menu | `ui/screens`, `ui/components` |
| Pillola | `ui/island`, `launcher/IslandFeed.kt`, `launcher/IsolaNotificationListener.kt` |
| App, categorie, ricerca, scorciatoie | `launcher/apps`, `launcher/InstalledAppsRepository.kt` |
| Meteo, notizie, concentrazione | `launcher/live` |
| Preferenze, copie, annulla | `launcher/LauncherPreferencesRepository.kt`, `LayoutHistory.kt`, `ConfigBackup.kt` |
| Home di emergenza dopo blocchi ripetuti | `launcher/SafeStart.kt`, `RecoveryHome.kt` |

## Permessi e dati

Nessun permesso è obbligatorio. Notifiche, uso delle app e disposizione restano sul telefono. Internet serve solo per meteo (Open-Meteo riceve la città) e notizie (Google News riceve l'argomento). Codici e importi sono coperti nella pillola, ma il riconoscimento può sbagliare.

## Che cosa espone il pacchetto

Esame del 30/12/2026 su la beta 1.0 pubblica, aperto e letto con REA (`audit-release-exposure`) più una ricerca nostra di indirizzi, email, nomi, chiavi e percorsi del PC. Il programma non è stato avviato.

- Nessuna chiave, password, email personale o percorso del computer.
- Due immagini di sfondo portano la firma che le dichiara generate con l'AI: non contiene dati personali.
- Non valutato da REA: manifesto Android (serve JADX, non installato) e protezioni delle librerie native. I permessi qui sopra sono letti dal pacchetto con `aapt2`.
- «Non trovato» vale per quello che è stato cercato: non è una revisione di sicurezza.

## Se cambia, cosa rifare

| Se cambia | Rifare |
|---|---|
| Riconoscimento degli avvisi (`classify`) | `LiveNotificationTest` e una prova con un'app vera |
| Catalogo delle categorie | `AppCatalogTest` |
| Occhi | `LivingEyesTest`, poi a vista: riempimento, trascinamento, pillola con la musica |
| Dati salvati | Lettura di una configurazione vecchia (`ConfigBackupTest`, `KeyMigrationTest`) |
| Un testo | 26 lingue, controllate da `LocalizedResourcesTest` |
| Posizione della pillola | Foro al centro e agli angoli, tacca, schermo pieno |

## Costruire e provare

Vedi il README. `:app:testDebugUnitTest` per le prove, `:app:assemblePersonal` per la versione da usare.

Lavori aperti: [BACKLOG.md](BACKLOG.md). Storia: [LOGBOOK.md](LOGBOOK.md). Rischi: [FMECA.md](FMECA.md). Decisioni: [decisioni.md](decisioni.md).
