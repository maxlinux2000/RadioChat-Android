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
- Compatibile con RadioChat per computer e con l'app [Rattlegram](https://github.com/aicodix/rattlegram) originale, che non conferma.
- Senza pubblicità, senza account e senza permesso Internet. Cinque lingue, tema chiaro e scuro.

> **Tutto viaggia in chiaro** e l'app **trasmette da sola** (si annuncia, conferma e inoltra). In PMR446 molti Paesi non ammettono dati, né stazioni fisse o ripetitori. Controlla le tue norme, soprattutto prima di lasciare un ripetitore in funzione.

## Per iniziare
1. Installa l'APK (Android 8 o successivo). Il telefono chiederà il permesso di installare app da quella fonte.
2. Dai un nome alla tua stazione e accetta il permesso per il microfono: è da lì che entra il walkie-talkie.
3. Metti il walkie-talkie in **VOX**, sensibilità alta, senza roger beep.
4. Unisci telefono e walkie-talkie con un cavo audio, o avvicinali: altoparlante contro microfono.
5. In **Radio**, premi «Trasmetti 2 s di tono». Il walkie-talkie deve andare in trasmissione. Se no, alza il volume.

Per provare senza walkie-talkie bastano due telefoni vicini, con l'altoparlante.

| Se succede questo | Prova |
|---|---|
| Non arriva nulla, ma si sente il tono | Alza il tono iniziale a 800 o 1000 ms |
| I messaggi arrivano, ma non i ✓✓ | Alza «Attesa prima di rispondere» a 2500 ms |
| Il walkie-talkie trasmette da solo | Sono i suoni del telefono: attiva «Non disturbare» |
| Non riceve più a schermo spento | Impostazioni → Disattiva il risparmio batteria |

## Un ripetitore
Un vecchio telefono, collegato alla corrente, con il suo walkie-talkie in un posto alto. Attivalo in **Radio → Modo ripetitore**. Ripete una volta ciò che sente per tutti e per i gruppi, porta i messaggi indirizzati e conserva fino a 72 ore quelli degli assenti. Ne basta uno per zona. Dopo un riavvio del telefono bisogna aprire l'app una volta, perché Android non consente altrimenti il microfono. Per un luogo difficile da raggiungere è meglio un piccolo computer con RadioChat per Linux, che ha lo stesso modo.

## Compilare
`bash empaqueta/compila.sh`, con un JDK 17 o successivo e l'SDK di Android. Su GitHub lo fa `.github/workflows/apk.yml`, che lo prova anche in un emulatore. Perché ogni versione si installi sopra la precedente serve la tua firma: `bash empaqueta/crea_firma.sh`. Il protocollo è descritto in [PROTOCOLO.md](PROTOCOLO.md) (in spagnolo).

## Stato e licenza
Versione sperimentale, provata in simulazione. [GPL-3.0](LICENSE). Il modem è di [Rattlegram](https://github.com/aicodix/rattlegram), di Ahmet Inan, con la sua licenza in `app/src/main/cpp/rattlegram/LICENSE`.
