# Decisioni

**2026-12-21**

1. **Niente dati simulati.** Se una fonte manca, la schermata lo dice. Nessun messaggio di successo senza esito reale.
2. **Niente "pulizia RAM".** Chiudere le app in background peggiora batteria e velocità. Isola ottimizza sé stessa e porta alle schermate di sistema utili.
3. **Barra di stato di Isola sulla home.** Con quella di sistema visibile Android intercetta i tocchi in alto e la Island non risponde (verificato sul telefono). Interruttore per tornare indietro.
4. **Centro della Island** letto dal contorno della fotocamera pubblicato dal sistema (`config_frontBuiltInDisplayCutoutProtection`): il ritaglio dichiarato alle app non è centrato sul foro.
5. **Timer affidato all'app Orologio:** suona anche a launcher chiuso.
6. **Meteo da Open-Meteo**, solo per la città scelta a mano: nessun permesso di posizione.
7. **App più usate** dall'Accesso ai dati di utilizzo, concesso a mano; i dati restano sul telefono. Aggiornamento al massimo ogni 12 ore, chi resta non cambia posto.
8. **Ruoli:** Claude guida e verifica; Codex Sol implementa pacchetti delimitati; Codex Astra fa gli audit impegnativi (fino al 31/12/2026); Sonnet e Haiku per test e lavori meccanici.
9. **Applicazione e firme di AI Studio** invariate: la build quotidiana è il tipo `personal`.
10. **Tendina delle notifiche con lo scorrimento in giù:** Android non offre un'API pubblica ai launcher; si usa la chiamata interna comunemente usata, con messaggio di ripiego se manca. Codex la sconsiglia: tenuta perché il gesto è essenziale e il ripiego non rompe nulla.
11. **Centro del foro da risorsa interna:** stesso compromesso. Senza la risorsa si usa il ritaglio pubblico.
12. **Discover non si incorpora.** Provato dal telefono: il collegamento al servizio e rifiutato e la schermata richiede `SYSTEM_APPLICATION_OVERLAY`, permesso delle sole app di sistema. Motorola e Xiaomi lo hanno perche preinstallati. Restano Google News e lo scorrimento che apre l'app Google.
13. **Due isole che si completano.** Quella Motorola (`LiveContentExpand`, dentro SystemUI) copre tutte le altre app; Isola copre la home, dove la barra di sistema e nascosta. Nessun doppione e nessun servizio di accessibilita.
14. **La X toglie solo dalla Island.** L'avviso originale resta nella tendina.
15. **Risposta rapida solo con identita certa** della conversazione; altrimenti si apre l'app.
16. **Home di emergenza dopo due avvii falliti** in tre minuti: due, perche dopo il secondo Android mostra gia il proprio blocco.
17. **Schermata solo in verticale:** in orizzontale il foro e di lato. Rivedere con I-29. Da Android 16 i tablet possono ignorare il blocco: l'orizzontale su schermo grande e provato e usabile.
18. **Vecchie chiavi di home e barra:** nessuna migrazione aggiuntiva; l'unico telefono in uso e gia convertito.
19. **Cartelle come caselle fissate:** la classifica d'uso non le sposta e le app al loro interno non occupano altre caselle. Home e cartelle si salvano insieme.
20. **Banner e Island mai insieme:** Isola non puo spegnere il banner di un'altra app, quindi gli cede il passo per 6 secondi e poi mostra solo la pillola. Nessuna notifica viene rinviata o cancellata.
21. **Comandi della Island con doppio tocco sulla home**, oltre al tocco lungo sulla pillola: con la barra di stato di sistema visibile Android trattiene i tocchi in alto.
22. **Focus:** il ritorno alla normalita si salva prima di zittire il telefono, con due avvisi di fine indipendenti e nuovi tentativi se il servizio notifiche e scollegato.
23. **Tolto il tema chiaro:** testo bianco su superfici chiare, illeggibile in quasi tutte le pagine. Da rifare per intero, se servira.
24. **Cronologia nella stessa scrittura della disposizione:** due modifiche ravvicinate non si possono mescolare. Resta sul telefono, fuori dal file di configurazione.
25. **Eliminare una pagina non elimina i suoi widget:** passano nella pagina dei widget. Lo stesso vale per annullamento e ripristino da file.
26. **Codici e importi coperti solo nella Island:** la notifica originale non si tocca. Il riconoscimento usa parole chiave: puo sbagliare, non e una protezione assoluta.
27. **Espressione degli occhi** decisa sul telefono con poche parole ed emoji del messaggio; niente si salva o esce.
28. **Island e fotocamera:** foro o notch centrale abbracciati, fori laterali ignorati con la pillola al centro, notch largo aggirato da sotto. Le regolazioni a mano si sommano, ma lo spazio della fotocamera resta sempre vuoto e la pillola sempre nello schermo.
29. **Regolazioni della Island solo su questo telefono:** fuori dal file di configurazione e dal trasferimento.
30. **La guida legge lo stato vero dei consensi,** mai un appunto salvato. Gli appunti stanno fuori da ogni copia di sicurezza, cosi su un telefono nuovo la guida riparte. Chi aggiorna non la rivede.
31. **«Isola e la Home?» si chiede al ruolo di sistema:** la risoluzione dell'intent, senza vedere gli altri launcher, rispondeva sempre di si.
32. **Consenso tolto:** un solo avviso in Home; chiudendolo non torna piu.
33. **Ordine dei widget separato dai widget:** i numeri di quelli di altre app non escono dal telefono, dove indicherebbero widget diversi.
