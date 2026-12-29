<p align="center"><img src="docs/icono.svg" width="110" alt="RadioChat"></p>
<h1 align="center">RadioChat for Android</h1>
<p align="center">Chat over a walkie-talkie, with no coverage and no Internet.</p>

<p align="center">
  <a href="README.md"><img src="docs/banderas/es.svg" width="24" alt=""> Español</a> &nbsp;·&nbsp;
  <a href="README.en.md"><img src="docs/banderas/en.svg" width="24" alt=""> <b>English</b></a> &nbsp;·&nbsp;
  <a href="README.fr.md"><img src="docs/banderas/fr.svg" width="24" alt=""> Français</a> &nbsp;·&nbsp;
  <a href="README.it.md"><img src="docs/banderas/it.svg" width="24" alt=""> Italiano</a> &nbsp;·&nbsp;
  <a href="README.de.md"><img src="docs/banderas/de.svg" width="24" alt=""> Deutsch</a>
</p>

<p align="center"><a href="../../releases/latest"><b>⬇ Download the APK</b></a> &nbsp; <a href="../../actions/workflows/apk.yml"><img src="../../actions/workflows/apk.yml/badge.svg" alt="APK"></a></p>

![RadioChat screens](docs/img/app.en.webp)

You type, and the phone sends the text through your handheld as a one-second sound. Other phones and computers running RadioChat receive it, confirm it and carry it to those who cannot hear you directly.

- **✓ and ✓✓** as in any chat, with retries. If someone is out of range, the message waits.
- **Network:** messages hop from station to station. In **repeater mode**, a phone with its handheld on high ground serves everyone.
- **Keeps listening** with the screen off, notifies you and lets you reply from the notification.
- **Turns off** with the red ⏻ button at the top, from the notification, or by closing the window in the recent apps list. If you closed the window, it turns back on when you open the app.
- Works with RadioChat for computers and with the original [Rattlegram](https://github.com/aicodix/rattlegram) app, which does not confirm.
- **Your position** in one tap, sent as a 10-character locator (`IN80DK50NA`), about 20 × 30 m. It can also **follow your locator** as you travel.
- **Long messages** in parts, like SMS; **my notes**, never transmitted; **search** in each conversation; **backup**, which also opens on the computer; and a
  reader for **any QR code**.
- **Weather alerts:** ask by radio for AEMET's official alerts (Spain) where you are. A computer with RadioChat and mcp-meteo answers.
- **World map** that works offline, with stations, distances and the locator grid.
- No ads, no accounts and no Internet permission. Five languages, light and dark theme.

> **Everything is sent in the clear** and the app **transmits by itself** (it announces, confirms and relays). On PMR446 many countries do not allow data, or base stations and repeaters. Check your rules first, especially before leaving a repeater running.

## Getting started
1. Install the APK (Android 6 or later). On Android 6 and 7 it may ask you once to update “Android System WebView” or Chrome, with Internet access. The phone will ask for permission to install apps from that source.
2. Name your station and accept the microphone permission: that is where the handheld comes in.
3. Set the handheld to **VOX**, high sensitivity, roger beep off.
4. Join phone and handheld with an audio cable, or hold them close: speaker to microphone.
5. Follow the **volume wizard**: it measures what comes in, finds the volume that triggers VOX and tests it with another station. You can repeat it from **Settings** or **Radio**.

To try it without handhelds, two phones side by side are enough, using the speaker.

| If this happens | Try |
|---|---|
| Nothing arrives, but the tone is heard | Raise the lead-in tone to 800 or 1000 ms |
| Messages arrive, but not the ✓✓ | Raise "Wait before replying" to 2500 ms |
| The voice assistant opens while receiving | The cable triggers the "headset button". Turn the handheld's volume down, move it away from the other radio and keep RadioChat on screen. With the screen off the app can't prevent it: disable the "Google" app |
| The handheld transmits by itself | Those are phone sounds: turn on "Do not disturb" |
| It stops receiving with the screen off | Settings → Turn off battery saving |

## A repeater
An old phone, plugged in, with its handheld on high ground. Turn it on in **Radio → Repeater mode**. It repeats once what it hears for everyone and for groups, carries addressed messages and keeps those for absent stations for up to 72 hours. One per area is enough.

To **start by itself** when the phone is switched on: *Settings → Start with the phone*. The phone can't have a PIN or pattern, and the app needs the “Display over other apps” permission or to be the home screen, which is the most reliable choice for a dedicated phone. Test it with a restart before leaving it on the hill: each brand adds its own obstacles. If the battery runs flat, hardly any phone switches itself on when power returns.

**Compass.** When someone sends you a point or their position, open it in the chat and choose the compass: an arrow shows which way to go and how far, in a straight line. It doesn't plan routes. The walkie's speaker magnet throws it off, so keep them apart.

**Remote control** (*Radio → Remote control*): turn the repeater off and on by radio, and ask for its status and battery level. RadioChat for computers creates the key and shows a QR code; scan it with the repeater phone and with the one you'll use as the remote. Commands are sent in the clear, with a code that works only once.

## Building
`bash empaqueta/compila.sh`, with JDK 17 or later and the Android SDK. On GitHub, `.github/workflows/apk.yml` does it and tests it in an emulator. For each version to install over the previous one you need your own signing key: `bash empaqueta/crea_firma.sh`. The protocol is described in [PROTOCOLO.md](PROTOCOLO.md) (in Spanish).

## Status and licence
Experimental, tested in simulation. [GPL-3.0](LICENSE). The modem is from [Rattlegram](https://github.com/aicodix/rattlegram), by Ahmet Inan, under its own licence in `app/src/main/cpp/rattlegram/LICENSE`. QR: [ZXing](https://github.com/zxing/zxing) (Apache 2.0, `app/src/main/java/com/google/zxing/LICENSE`).
Map: Natural Earth and [GeoNames](https://www.geonames.org) (CC BY 4.0).
