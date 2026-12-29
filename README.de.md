<p align="center"><img src="docs/icono.svg" width="110" alt="RadioChat"></p>
<h1 align="center">RadioChat für Android</h1>
<p align="center">Chatten per Funkgerät, ohne Netz und ohne Internet.</p>

<p align="center">
  <a href="README.md"><img src="docs/banderas/es.svg" width="24" alt=""> Español</a> &nbsp;·&nbsp;
  <a href="README.en.md"><img src="docs/banderas/en.svg" width="24" alt=""> English</a> &nbsp;·&nbsp;
  <a href="README.fr.md"><img src="docs/banderas/fr.svg" width="24" alt=""> Français</a> &nbsp;·&nbsp;
  <a href="README.it.md"><img src="docs/banderas/it.svg" width="24" alt=""> Italiano</a> &nbsp;·&nbsp;
  <a href="README.de.md"><img src="docs/banderas/de.svg" width="24" alt=""> <b>Deutsch</b></a>
</p>

<p align="center"><a href="../../releases/latest"><b>⬇ APK herunterladen</b></a> &nbsp; <a href="../../actions/workflows/apk.yml"><img src="../../actions/workflows/apk.yml/badge.svg" alt="APK"></a></p>

![Bildschirme von RadioChat](docs/img/app.de.webp)

Du schreibst, und das Telefon sendet den Text als Ton von einer Sekunde über dein Handfunkgerät. Andere Telefone und Computer mit RadioChat empfangen ihn, bestätigen ihn und bringen ihn zu denen, die dich nicht direkt hören.

- **✓ und ✓✓** wie in jedem Chat, mit Wiederholungen. Ist jemand außer Reichweite, wartet die Nachricht.
- **Netz:** Nachrichten wandern von Station zu Station. Im **Relaisbetrieb** dient ein Telefon mit Funkgerät an einem hohen Ort allen.
- **Hört weiter zu** bei ausgeschaltetem Bildschirm, benachrichtigt und lässt dich direkt antworten.
- **Geht aus** mit dem roten Knopf ⏻ oben, über die Benachrichtigung oder wenn du das Fenster in der Liste der letzten Apps schließt. Nach dem Schließen des Fensters geht es beim Öffnen der App wieder an.
- Versteht sich mit RadioChat für Computer und mit der ursprünglichen App [Rattlegram](https://github.com/aicodix/rattlegram), die nicht bestätigt.
- **Deine Position** mit einem Tipp, gesendet als 10-stelliger Locator (`IN80DK50NA`), etwa 20 × 30 m. Der Locator kann dir unterwegs auch
  **folgen**.
- **Lange Nachrichten** in Teilen, wie SMS; **meine Notizen**, die nie gesendet werden; **Suche** in jeder Unterhaltung; **Sicherung**, auch am Computer
  lesbar; und Leser für **jeden QR-Code**.
- **Wetterwarnungen:** Frag über Funk die amtlichen AEMET-Warnungen (Spanien) für deinen Standort ab. Ein Computer mit RadioChat und mcp-meteo antwortet.
- **Weltkarte** ohne Internet, mit Stationen, Entfernungen und Locator-Gitter.
- Keine Werbung, kein Konto, keine Internetberechtigung. Fünf Sprachen, helles und dunkles Design.

> **Alles wird unverschlüsselt gesendet**, und die App **sendet von selbst** (sie kündigt sich an, bestätigt und leitet weiter). Auf PMR446 sind in vielen Ländern weder Daten noch Feststationen oder Relais erlaubt. Prüfe die Vorschriften, besonders bevor du ein Relais laufen lässt.

## Loslegen
1. Installiere die APK (Android 6 oder neuer). Unter Android 6 und 7 kann einmalig ein Update von „Android System WebView“ oder Chrome nötig sein, mit Internet. Das Telefon fragt nach der Erlaubnis, Apps aus dieser Quelle zu installieren.
2. Gib deiner Station einen Namen und erlaube das Mikrofon: Darüber kommt das Funkgerät herein.
3. Stelle das Funkgerät auf **VOX**, hohe Empfindlichkeit, ohne Roger-Beep.
4. Verbinde Telefon und Funkgerät mit einem Audiokabel oder halte sie nah zusammen: Lautsprecher an Mikrofon.
5. Folge dem **Lautstärke-Assistenten**: Er misst den Eingang, sucht die Lautstärke, die VOX auslöst, und testet mit einer anderen Station. Wiederholen kannst du ihn unter **Einstellungen** oder **Radio**.

Zum Ausprobieren ohne Funkgeräte genügen zwei Telefone nebeneinander, über den Lautsprecher.

| Wenn das passiert | Versuche |
|---|---|
| Es kommt nichts an, aber der Ton ist zu hören | Vorlaufton auf 800 oder 1000 ms erhöhen |
| Nachrichten kommen an, aber keine ✓✓ | „Wartezeit vor dem Antworten“ auf 2500 ms erhöhen |
| Beim Empfang öffnet sich der Sprachassistent | Das Kabel löst die „Headset-Taste“ aus. Funkgerät leiser stellen, Abstand zum anderen Funkgerät vergrößern und RadioChat im Vordergrund lassen. Bei ausgeschaltetem Bildschirm kann die App das nicht verhindern: die App „Google“ deaktivieren |
| Das Funkgerät sendet von allein | Das sind Töne des Telefons: „Bitte nicht stören“ einschalten |
| Kein Empfang bei ausgeschaltetem Bildschirm | Einstellungen → Energiesparen ausschalten |

## Ein Relais
Ein altes Telefon am Strom, mit Funkgerät an einem hohen Ort. Einschalten unter **Radio → Relaisbetrieb**. Es wiederholt einmal, was es für alle und für Gruppen hört, befördert adressierte Nachrichten und bewahrt die für Abwesende bis zu 72 Stunden auf. Eins pro Gebiet genügt.

Damit er beim Einschalten des Handys **von selbst startet**: *Einstellungen → Mit dem Handy starten*. Das Handy darf weder PIN noch Muster haben, und die App braucht die Berechtigung „Über anderen Apps einblenden“ oder muss der Startbildschirm sein, was bei einem eigenen Handy am sichersten ist. Teste es mit einem Neustart, bevor du es auf dem Berg lässt: Jede Marke hat eigene Hürden. Ist der Akku leer, schaltet sich kaum ein Handy von selbst ein, wenn der Strom zurückkommt.

**Kompass.** Schickt dir jemand einen Punkt oder seine Position, öffne sie im Chat und wähle den Kompass: Ein Pfeil zeigt Richtung und Entfernung in Luftlinie. Routen berechnet er nicht. Der Lautsprechermagnet des Funkgeräts lenkt ihn ab: Halte beide auseinander.

**Fernsteuerung** (*Radio → Fernsteuerung*): Repeater per Funk aus- und einschalten, Zustand und Akkustand abfragen. RadioChat für Computer erstellt den Schlüssel und zeigt einen QR-Code; scanne ihn mit dem Repeater-Handy und mit dem, das steuern soll. Befehle gehen im Klartext, mit einem Code, der nur einmal gilt.

## Bauen
`bash empaqueta/compila.sh`, mit JDK 17 oder neuer und dem Android SDK. Auf GitHub erledigt das `.github/workflows/apk.yml` und testet im Emulator. Damit sich jede Version über die vorige installieren lässt, brauchst du deinen eigenen Signaturschlüssel: `bash empaqueta/crea_firma.sh`. Das Protokoll steht in [PROTOCOLO.md](PROTOCOLO.md) (auf Spanisch).

## Stand und Lizenz
Experimentell, in der Simulation getestet. [GPL-3.0](LICENSE). Das Modem stammt von [Rattlegram](https://github.com/aicodix/rattlegram), von Ahmet Inan, mit eigener Lizenz in `app/src/main/cpp/rattlegram/LICENSE`. QR: [ZXing](https://github.com/zxing/zxing) (Apache 2.0, `app/src/main/java/com/google/zxing/LICENSE`).
Karte: Natural Earth und [GeoNames](https://www.geonames.org) (CC BY 4.0).
