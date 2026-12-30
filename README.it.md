<p align="center"><img src="docs/img/banner.jpg" alt="Isola, la Home Android con una pillola che prende vita"></p>

<p align="center">
  <b>Una Home per Android bella da guardare e semplice da usare.</b><br>
  Android 10 o successivo · Nessuna pubblicità · Nessun account · I tuoi dati restano sul telefono
</p>

<p align="center"><img src="docs/img/pillola.gif" width="560" alt="Arriva un messaggio: la pillola apre gli occhi, mostra due cuori e si apre con un tocco"></p>

Arriva un messaggio e lo spazio attorno alla fotocamera si sveglia: due occhi, un cuore se te lo meriti, e con un tocco leggi tutto.

**[Sito](https://narvacorp.org/it/isola/)** · **[La storia di come è nata](https://narvacorp.org/it/narvalog/isola/)** · **[Scarica la beta](https://github.com/narvacorp/isola/releases)**

<sub>[Read this in English](README.md)</sub>

## Cosa fa

- **La pillola** mostra messaggi, chiamate, musica e timer mentre sei sulla Home. Un tocco la apre. Ha due occhi che reagiscono a quello che succede: si riempiono mentre scarichi un file, ti accompagnano quando sposti un'icona e lasciano il posto a copertina e tempo quando ascolti musica. Si adatta a fori, notch e schermi interi, e puoi spostarla e ridimensionarla.
- **La Home si riempie da sola** con le app che usi di più. Se preferisci, scegli tu: icone, cartelle, barra in basso e pagine.
- **Widget** di Isola e delle altre app nella stessa pagina, nell'ordine che vuoi.
- **La ricerca** trova app, apre le impostazioni ("wifi"), avvia timer ("timer 10") e fa i conti.
- **Comandi rapidi**: torcia, silenzio, timer, appunti, concentrazione, respiro.
- **Funziona insieme ad [AutoDusk](https://github.com/narvacorp/autodusk)**, la nostra app per chi si addormenta davanti a un video: il suo conto alla rovescia e la sua sveglia compaiono nella pillola, senza configurare niente.
- **Leggera**: quando la Home è ferma non disegna e non calcola nulla.

## Uno sguardo

<p align="center">
  <img src="docs/img/home.jpg" width="200" alt="La Home con meteo, orologio e app">
  <img src="docs/img/messaggio.jpg" width="200" alt="Un messaggio aperto nella pillola">
  <img src="docs/img/comandi.jpg" width="200" alt="I comandi rapidi">
  <img src="docs/img/guida.jpg" width="200" alt="La configurazione guidata">
</p>

<p align="center"><sub>Immagini da un telefono di prova, con dati inventati.</sub></p>

## I quattro gesti

| Gesto | Cosa succede |
|---|---|
| Scorri in su | Tutte le app e la ricerca |
| Scorri in giù | Le notifiche |
| Tieni premuto su un punto vuoto | Cambi widget, sfondo e opzioni |
| Due tocchi su un punto vuoto | I comandi rapidi |

## Installazione

Serve un telefono o un tablet con Android 10 o successivo.

1. Scarica il file `.apk` dalla pagina [Versioni](https://github.com/narvacorp/isola/releases).
2. Aprilo sul telefono e, se Android lo chiede, consenti l'installazione da quella app.
3. Apri Isola e segui la guida.

È una **beta**, firmata con una chiave di prova. Quando arriverà la firma definitiva bisognerà disinstallarla e rimetterla: prima salva la disposizione da **Opzioni > Salva la configurazione**. Se preferisci, puoi [compilarla dal codice](#per-chi-sviluppa).

Al primo avvio una guida ti accompagna, un passo alla volta. Puoi saltare tutto e riprendere da **Opzioni > Configurazione guidata**.

**Per tornare alla Home di prima:** Opzioni > Launcher predefinito > Cambia, oppure disinstalla Isola come una qualunque app.

**Se Android dice «impostazione con limitazioni»:** apri Impostazioni > App > Isola, tocca i tre puntini in alto e scegli «Consenti impostazioni con limitazioni». Capita con le app non installate da un negozio.

## Cosa ti chiede, e perché

Nessuno di questi consensi è obbligatorio.

| Consenso | A cosa serve | Se dici di no |
|---|---|---|
| App Home predefinita | Il tasto Home apre Isola | La apri come una normale app |
| Accesso alle notifiche | Messaggi, chiamate e musica nella pillola, numeri sulle icone | La pillola mostra batteria e comandi |
| Accesso ai dati di utilizzo | Mettere in Home le app che usi di più | Le scegli tu |
| Città | Il meteo | Il riquadro resta vuoto |

Isola non chiede posizione, contatti, fotocamera, microfono né accesso ai file.

## I tuoi dati

- Notifiche, abitudini d'uso e disposizione **restano sul telefono**. Non ci sono account, pubblicità o statistiche.
- Isola contatta Internet solo per il meteo (Open-Meteo riceve la città che cerchi) e per le notizie (Google News riceve l'argomento o la ricerca).
- Codici usa e getta e importi vengono coperti nella pillola. Il riconoscimento è automatico e può sbagliare: non è una garanzia.

## Limiti noti

- La pillola si vede solo sulla Home, non sopra le altre app.
- Il flusso Discover di Google non si può inserire in una Home di terze parti. Al suo posto ci sono Google News e un gesto che apre l'app Google.
- I widget delle altre app non rientrano nel salvataggio della configurazione: su un telefono nuovo vanno aggiunti di nuovo.
- Provata a fondo su un Motorola edge 60 con Android 17. Android 15 e vari tipi di foro e notch sono stati provati solo su emulatore.
- Isola parla 26 lingue europee e segue quella del telefono. I testi originali sono in italiano. Gli altri sono tradotti con l'intelligenza artificiale e non ancora riletti da madrelingua: le correzioni sono benvenute.
- I comandi scritti nella ricerca ("timer 10") e il riconoscimento di codici e importi funzionano in italiano e in inglese.
- Le notizie arrivano dall'edizione di Google News della tua lingua. Dove non esiste (croato, danese, estone, finlandese, irlandese, maltese) sono in inglese.

## Per chi sviluppa

Kotlin e Jetpack Compose. La strada più semplice è aprire la cartella con Android Studio. Da riga di comando servono JDK 17 o successivo e l'SDK di Android, indicato dalla variabile `ANDROID_HOME`.

```sh
# Una volta sola: la chiave di prova con cui si firma, che non sta nel repository
keytool -genkeypair -keystore debug.keystore -storepass android -keypass android \
  -alias androiddebugkey -keyalg RSA -validity 10000 -dname "CN=Android Debug"

sh gradlew :app:assemblePersonal        # versione ottimizzata per l'uso quotidiano
sh gradlew :app:testDebugUnitTest       # controlli automatici
```

L'app pronta è in `app/build/outputs/apk/personal/`.

- [Decisioni](docs/decisioni.md): perché certe cose sono fatte così.
- [Lista delle attività](docs/BACKLOG.md) e [diario di lavoro](docs/LOGBOOK.md).
- [Analisi dei guasti](docs/FMECA.md).

## Licenza

Isola è software libero, distribuito con licenza [GPL-3.0](LICENSE): puoi usarla, studiarla e modificarla; se la ridistribuisci, il codice deve restare aperto. Nessuna garanzia.

I caratteri Inter, Space Grotesk e JetBrains Mono appartengono ai rispettivi autori e seguono la SIL Open Font License.

Isola è un progetto indipendente, non legato a Google, Apple o Motorola.
