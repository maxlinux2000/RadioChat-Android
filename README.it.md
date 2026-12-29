<p align="center"><img src="docs/icono.svg" width="110" alt="RadioChat"></p>
<h1 align="center">RadioChat per Android</h1>
<p align="center">Una chat via walkie-talkie, senza copertura né Internet.</p>

<p align="center">
  <a href="README.md"><img src="docs/banderas/es.svg" width="24" alt=""> Español</a> &nbsp;·&nbsp;
  <a href="README.en.md"><img src="docs/banderas/en.svg" width="24" alt=""> English</a> &nbsp;·&nbsp;
  <a href="README.fr.md"><img src="docs/banderas/fr.svg" width="24" alt=""> Français</a> &nbsp;·&nbsp;
  <a href="README.it.md"><img src="docs/banderas/it.svg" width="24" alt=""> <b>Italiano</b></a> &nbsp;·&nbsp;
  <a href="README.de.md"><img src="docs/banderas/de.svg" width="24" alt=""> Deutsch</a>
</p>

<p align="center"><a href="../../releases/latest"><b>⬇ Scarica l'APK</b></a> &nbsp; <a href="../../actions/workflows/apk.yml"><img src="../../actions/workflows/apk.yml/badge.svg" alt="APK"></a></p>

![Schermate di RadioChat](docs/img/app.it.webp)

Scrivi, e il telefono trasmette il testo dal tuo walkie-talkie come un suono di un secondo. Gli altri telefoni e computer con RadioChat lo ricevono, lo confermano e lo portano a chi non ti sente direttamente.

- **✓ e ✓✓** come in ogni chat, con ripetizioni. Se qualcuno è fuori portata, il messaggio aspetta.
- **Rete:** i messaggi passano di stazione in stazione. In **modo ripetitore**, un telefono con il suo walkie-talkie in un posto alto serve tutti.
- **Continua ad ascoltare** a schermo spento, avvisa e permette di rispondere dalla notifica.
- **Si spegne** con il pulsante rosso ⏻ in alto, dalla notifica o chiudendo la finestra nell'elenco delle app recenti. Se hai chiuso la finestra, si riaccende quando apri l'app.
- Compatibile con RadioChat per computer e con l'app [Rattlegram](https://github.com/aicodix/rattlegram) originale, che non conferma.
- **La tua posizione** con un tocco, inviata come localizzatore di 10 caratteri (`IN80DK50NA`), circa 20 × 30 m. Può anche **seguire la tua zona**
  mentre viaggi.
- **Messaggi lunghi** in parti, come gli SMS; **le mie note**, mai trasmesse; **ricerca** in ogni conversazione; **backup**, che si apre anche sul computer; e
  lettore di **qualsiasi QR**.
- **Avvisi meteo:** chiedi via radio gli avvisi ufficiali AEMET (Spagna) dove ti trovi. Risponde un computer con RadioChat e mcp-meteo.
- **Mappa** del mondo senza connessione, con le stazioni, le distanze e la griglia delle zone.
- Senza pubblicità, senza account e senza permesso Internet. Cinque lingue, tema chiaro e scuro.

> **Tutto viaggia in chiaro** e l'app **trasmette da sola** (si annuncia, conferma e inoltra). In PMR446 molti Paesi non ammettono dati, né stazioni fisse o ripetitori. Controlla le tue norme, soprattutto prima di lasciare un ripetitore in funzione.

## Per iniziare
1. Installa l'APK (Android 6 o successivo). Su Android 6 e 7 può chiedere una volta di aggiornare «Android System WebView» o Chrome, con Internet. Il telefono chiederà il permesso di installare app da quella fonte.
2. Dai un nome alla tua stazione e accetta il permesso per il microfono: è da lì che entra il walkie-talkie.
3. Metti il walkie-talkie in **VOX**, sensibilità alta, senza roger beep.
4. Unisci telefono e walkie-talkie con un cavo audio, o avvicinali: altoparlante contro microfono.
5. Segui la **procedura guidata volumi**: misura ciò che entra, trova il volume che fa scattare il VOX e lo prova con un'altra stazione. Puoi ripeterla da **Impostazioni** o **Radio**.

Per provare senza walkie-talkie bastano due telefoni vicini, con l'altoparlante.

| Se succede questo | Prova |
|---|---|
| Non arriva nulla, ma si sente il tono | Alza il tono iniziale a 800 o 1000 ms |
| I messaggi arrivano, ma non i ✓✓ | Alza «Attesa prima di rispondere» a 2500 ms |
| Si apre l'assistente vocale in ricezione | Il cavo fa scattare il «pulsante delle cuffie». Abbassa il volume del walkie-talkie, allontanalo dall'altra radio e tieni RadioChat sullo schermo. A schermo spento l'app non può evitarlo: disattiva l'app «Google» |
| Il walkie-talkie trasmette da solo | Sono i suoni del telefono: attiva «Non disturbare» |
| Non riceve più a schermo spento | Impostazioni → Disattiva il risparmio batteria |

## Un ripetitore
Un vecchio telefono, collegato alla corrente, con il suo walkie-talkie in un posto alto. Attivalo in **Radio → Modo ripetitore**. Ripete una volta ciò che sente per tutti e per i gruppi, porta i messaggi indirizzati e conserva fino a 72 ore quelli degli assenti. Ne basta uno per zona.

Perché **parta da solo** all'accensione del telefono: *Impostazioni → Avvia con il telefono*. Il telefono non può avere PIN né sequenza, e l'app ha bisogno del permesso «Mostra sopra altre app» o di essere la schermata Home, la scelta più sicura per un telefono dedicato. Provalo con un riavvio prima di lasciarlo in montagna: ogni marca mette i suoi ostacoli. Se la batteria si scarica, quasi nessun telefono si riaccende da solo quando torna la corrente.

**Bussola.** Se qualcuno ti manda un punto o la sua posizione, aprilo nella chat e scegli la bussola: una freccia dice dove andare e quanto manca, in linea retta. Non calcola percorsi. Il magnete dell'altoparlante della radio la devia: tienili lontani.

**Telecomando** (*Radio → Telecomando*): spegni e accendi il ripetitore via radio, chiedi come sta e quanta batteria ha. RadioChat per computer crea la chiave e mostra un QR; scansionalo con il telefono del ripetitore e con quello da cui comanderai. Gli ordini viaggiano in chiaro, con un codice che vale una sola volta.

## Compilare
`bash empaqueta/compila.sh`, con un JDK 17 o successivo e l'SDK di Android. Su GitHub lo fa `.github/workflows/apk.yml`, che lo prova anche in un emulatore. Perché ogni versione si installi sopra la precedente serve la tua firma: `bash empaqueta/crea_firma.sh`. Il protocollo è descritto in [PROTOCOLO.md](PROTOCOLO.md) (in spagnolo).

## Stato e licenza
Versione sperimentale, provata in simulazione. [GPL-3.0](LICENSE). Il modem è di [Rattlegram](https://github.com/aicodix/rattlegram), di Ahmet Inan, con la sua licenza in `app/src/main/cpp/rattlegram/LICENSE`. QR: [ZXing](https://github.com/zxing/zxing) (Apache 2.0, `app/src/main/java/com/google/zxing/LICENSE`).
Mappa: Natural Earth e [GeoNames](https://www.geonames.org) (CC BY 4.0).
