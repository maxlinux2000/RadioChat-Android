<p align="center"><img src="docs/icono.svg" width="110" alt="RadioChat"></p>
<h1 align="center">RadioChat pour Android</h1>
<p align="center">Une messagerie par talkie, sans réseau ni Internet.</p>

<p align="center">
  <a href="README.md"><img src="docs/banderas/es.svg" width="24" alt=""> Español</a> &nbsp;·&nbsp;
  <a href="README.en.md"><img src="docs/banderas/en.svg" width="24" alt=""> English</a> &nbsp;·&nbsp;
  <a href="README.fr.md"><img src="docs/banderas/fr.svg" width="24" alt=""> <b>Français</b></a> &nbsp;·&nbsp;
  <a href="README.it.md"><img src="docs/banderas/it.svg" width="24" alt=""> Italiano</a> &nbsp;·&nbsp;
  <a href="README.de.md"><img src="docs/banderas/de.svg" width="24" alt=""> Deutsch</a>
</p>

<p align="center"><a href="../../releases/latest"><b>⬇ Télécharger l'APK</b></a> &nbsp; <a href="../../actions/workflows/apk.yml"><img src="../../actions/workflows/apk.yml/badge.svg" alt="APK"></a></p>

![Écrans de RadioChat](docs/img/app.fr.webp)

Vous écrivez, et le téléphone émet le texte par votre talkie sous forme d'un son d'une seconde. Les autres téléphones et ordinateurs avec RadioChat le reçoivent, le confirment et le portent à qui ne vous entend pas directement.

- **✓ et ✓✓** comme dans toute messagerie, avec répétitions. Si quelqu'un est hors de portée, le message attend.
- **Réseau :** les messages passent de station en station. En **mode répéteur**, un téléphone avec son talkie sur un point haut sert à tous.
- **Continue d'écouter** écran éteint, prévient et permet de répondre depuis la notification.
- **S'éteint** avec le bouton rouge ⏻ en haut, depuis la notification ou en fermant la fenêtre dans la liste des apps récentes. Après une fermeture de fenêtre, elle se rallume à l'ouverture de l'app.
- Compatible avec RadioChat pour ordinateur et avec l'application [Rattlegram](https://github.com/aicodix/rattlegram) d'origine, qui ne confirme pas.
- **Votre position** en un geste, envoyée sous forme de localisateur à 10 caractères (`IN80DK50NA`), environ 20 × 30 m. Elle peut aussi **suivre
  votre zone** en voyage.
- **Messages longs** en parties, comme les SMS ; **mes notes**, jamais émises ; **recherche** dans chaque conversation ; **sauvegarde**, lisible aussi sur
  l'ordinateur ; et lecteur de **tout code QR**.
- **Alertes météo :** demandez par radio les alertes officielles d'AEMET (Espagne) là où vous êtes. Un ordinateur avec RadioChat et mcp-meteo répond.
- **Carte** du monde hors ligne, avec les stations, leurs distances et la grille des zones.
- Sans publicité, sans compte et sans accès à Internet. Cinq langues, thème clair et sombre.

> **Tout est émis en clair** et l'application **émet toute seule** (elle s'annonce, confirme et relaie). En PMR446, beaucoup de pays n'autorisent ni les données, ni les stations fixes ou les relais. Vérifiez vos règles, surtout avant de laisser un répéteur en marche.

## Commencer
1. Installez l'APK (Android 6 ou ultérieur). Sur Android 6 et 7, il peut demander une fois de mettre à jour « Android System WebView » ou Chrome, avec Internet. Le téléphone demandera l'autorisation d'installer des applications de cette source.
2. Donnez un nom à votre station et acceptez l'accès au micro : c'est par là qu'entre le talkie.
3. Mettez le talkie en **VOX**, sensibilité élevée, sans roger beep.
4. Reliez téléphone et talkie par un câble audio, ou rapprochez-les : haut-parleur contre micro.
5. Suivez l'**assistant de volume** : il mesure ce qui entre, cherche le volume qui déclenche le VOX et l'essaie avec une autre station. À refaire quand vous voulez depuis **Réglages** ou **Radio**.

Pour essayer sans talkies, deux téléphones côte à côte suffisent, par le haut-parleur.

| Si ceci arrive | Essayez |
|---|---|
| Rien n'arrive, mais on entend la tonalité | Montez la tonalité préalable à 800 ou 1000 ms |
| Les messages arrivent, mais pas les ✓✓ | Montez « Attente avant de répondre » à 2500 ms |
| L'assistant vocal s'ouvre à la réception | Le câble déclenche le « bouton du casque ». Baissez le volume du talkie, éloignez-le de l'autre radio et gardez RadioChat à l'écran. Écran éteint, l'app ne peut pas l'éviter : désactivez l'app « Google » |
| Le talkie émet tout seul | Ce sont les sons du téléphone : activez « Ne pas déranger » |
| Il ne reçoit plus écran éteint | Réglages → Désactiver l'économie de batterie |

## Un répéteur
Un vieux téléphone, branché, avec son talkie sur un point haut. Activez-le dans **Radio → Mode répéteur**. Il répète une fois ce qu'il entend pour tous et pour les groupes, porte les messages adressés et garde jusqu'à 72 heures ceux des absents. Un par zone suffit.

Pour qu'il **démarre tout seul** à l'allumage du téléphone : *Réglages → Démarrer avec le téléphone*. Le téléphone ne doit avoir ni code PIN ni schéma, et l'appli a besoin de l'autorisation « Afficher par-dessus les autres applis » ou d'être l'écran d'accueil, le plus sûr pour un téléphone dédié. Essayez en le redémarrant avant de le laisser en hauteur : chaque marque a ses obstacles. Si la batterie se vide, presque aucun téléphone ne se rallume seul au retour du courant.

**Boussole.** Quand on vous envoie un point ou une position, ouvrez-le dans la discussion et choisissez la boussole : une flèche indique la direction et la distance, en ligne droite. Elle ne calcule pas d'itinéraire. L'aimant du haut-parleur du talkie la fausse : éloignez-les.

**Télécommande** (*Radio → Télécommande*) : éteignez et allumez le répéteur par radio, demandez son état et sa batterie. RadioChat pour ordinateur crée la clé et montre un QR ; scannez-le avec le téléphone du répéteur et avec celui qui commandera. Les ordres passent en clair, avec un code qui ne sert qu'une fois.

## Compiler
`bash empaqueta/compila.sh`, avec un JDK 17 ou ultérieur et le SDK Android. Sur GitHub, `.github/workflows/apk.yml` s'en charge et teste dans un émulateur. Pour que chaque version s'installe par-dessus la précédente, il faut votre propre signature : `bash empaqueta/crea_firma.sh`. Le protocole est décrit dans [PROTOCOLO.md](PROTOCOLO.md) (en espagnol).

## État et licence
Version expérimentale, testée en simulation. [GPL-3.0](LICENSE). Le modem vient de [Rattlegram](https://github.com/aicodix/rattlegram), d'Ahmet Inan, avec sa licence dans `app/src/main/cpp/rattlegram/LICENSE`. QR: [ZXing](https://github.com/zxing/zxing) (Apache 2.0, `app/src/main/java/com/google/zxing/LICENSE`).
Carte : Natural Earth et [GeoNames](https://www.geonames.org) (CC BY 4.0).
