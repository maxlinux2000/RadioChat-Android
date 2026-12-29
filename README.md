<p align="center"><img src="docs/icono.svg" width="110" alt="RadioChat"></p>
<h1 align="center">RadioChat para Android</h1>
<p align="center">Un chat por walkie, sin cobertura ni Internet.</p>

<p align="center">
  <a href="README.md"><img src="docs/banderas/es.svg" width="24" alt=""> <b>Español</b></a> &nbsp;·&nbsp;
  <a href="README.en.md"><img src="docs/banderas/en.svg" width="24" alt=""> English</a> &nbsp;·&nbsp;
  <a href="README.fr.md"><img src="docs/banderas/fr.svg" width="24" alt=""> Français</a> &nbsp;·&nbsp;
  <a href="README.it.md"><img src="docs/banderas/it.svg" width="24" alt=""> Italiano</a> &nbsp;·&nbsp;
  <a href="README.de.md"><img src="docs/banderas/de.svg" width="24" alt=""> Deutsch</a>
</p>

<p align="center"><a href="../../releases/latest"><b>⬇ Descargar el APK</b></a> &nbsp; <a href="../../actions/workflows/apk.yml"><img src="../../actions/workflows/apk.yml/badge.svg" alt="APK"></a></p>

![Pantallas de RadioChat](docs/img/app.es.webp)

Escribes, y el teléfono transmite el texto como un sonido de un segundo por tu walkie. Los demás teléfonos y ordenadores con RadioChat lo
reciben, lo confirman y lo llevan a quien no os oye directamente.

- **✓ y ✓✓** como en cualquier chat, con reintentos. Si alguien está fuera de alcance, el mensaje espera.
- **Red:** los mensajes pasan de estación en estación. Con el **modo repetidor**, un teléfono con su walkie en un sitio alto da servicio a todos.
- **Sigue escuchando** con la pantalla apagada, avisa y deja contestar desde la notificación.
- **Se apaga** con el botón rojo ⏻ de arriba, desde la notificación o al cerrar la ventana en la lista de recientes. Al volver a abrir la app tras cerrar la ventana, se enciende sola.
- Se entiende con RadioChat para ordenador (0.12.0 o posterior) y con la app [Rattlegram](https://github.com/aicodix/rattlegram) original, que no confirma.
- **Tu posición** en un toque: se manda como un localizador de 10 caracteres (`IN80DK50NA`), que son unos 20 × 30 m. Y puede **seguir tu zona**
  mientras viajas.
- **Mensajes largos** en partes, como los SMS; **mis notas**, que nunca se transmiten; **buscador** en cada conversación; **copia de seguridad**, que se abre
  también en el ordenador; y lector de **cualquier QR**.
- **Avisos del tiempo:** pide por radio los avisos oficiales de AEMET para donde estás. Contesta el RadioChat de un ordenador con mcp-meteo.
- **Mapa** del mundo sin conexión, con las estaciones, sus distancias y la cuadrícula de zonas.
- Sin anuncios, sin cuentas y sin permiso de Internet. Cinco idiomas, tema claro y oscuro.

> **Todo va en claro** y la app **transmite sola** (se anuncia, confirma y reenvía). En PMR446 muchos países no admiten datos, ni estaciones
> fijas o repetidores. Consulta tu normativa antes de usarla, sobre todo antes de dejar un repetidor funcionando.

## Empezar
1. Instala el APK (Android 6 o posterior). En Android 5 no funciona. En Android 6 y 7 puede pedir una vez que actualices «Android System WebView» o Chrome, con Internet. El teléfono pedirá permiso para instalar apps de esa procedencia.
2. Ponle un nombre a tu estación y acepta el permiso del micrófono: es por donde entra el walkie.
3. Pon el walkie en **VOX**, con sensibilidad alta y sin roger beep.
4. Une el teléfono y el walkie con un cable de audio, o acércalos: altavoz con micrófono.
5. Sigue el **asistente de volúmenes**: mide lo que entra, busca el volumen con el que salta el VOX y lo prueba con otra estación. Puedes
   repetirlo en **Ajustes** o en **Radio**.

Para probar sin walkies bastan dos teléfonos cerca, por el altavoz.

| Si pasa esto | Prueba |
|---|---|
| Al otro lado no llega nada, pero se oye el tono | Sube «Tono previo» a 800 o 1000 ms |
| Llegan los mensajes, pero no los ✓✓ | Sube «Espera antes de contestar» a 2500 ms |
| Se abre el asistente de voz al recibir | El cable hace saltar el «botón de los auriculares». Baja el volumen del walkie, aléjalo de la otra emisora y deja RadioChat a la vista. Con la pantalla apagada la app no puede evitarlo: inhabilita la app «Google» |
| El walkie transmite solo | Son sonidos del teléfono: activa «No molestar» |
| Deja de recibir con la pantalla apagada | Ajustes → Quitar el ahorro de batería |

## Un repetidor
Un teléfono viejo, enchufado, con su walkie y en un sitio alto. Actívalo en **Radio → Modo repetidor**. Repite una vez lo que oye para todos y para
los grupos, lleva los mensajes dirigidos y guarda hasta 72 horas los de quien no está. Con uno por zona basta: más de uno a la vista gasta canal.

Para **que arranque solo** al encender el móvil: *Ajustes → Arrancar con el móvil*. El móvil no puede tener PIN ni patrón, y hay que darle a la app el permiso «Mostrar
sobre otras apps» o usarla como pantalla de inicio, que es lo más seguro en un móvil dedicado. Pruébalo reiniciando antes de dejarlo en el monte: cada marca pone
sus trabas. Si se queda sin batería, casi ningún móvil se enciende solo al volver la corriente.

**Brújula.** Si alguien te manda un punto o su posición, ábrelo en el chat y elige la brújula: una flecha dice hacia dónde ir y cuánto falta, en línea recta. No calcula caminos. El imán del altavoz
del walkie la desvía: sepáralos.

**Mando a distancia** (*Radio → Mando a distancia*): apaga, enciende y pregunta por radio cómo está el repetidor y cuánta batería le queda. RadioChat para ordenador crea la
clave y enseña un QR; escanéalo con el móvil del repetidor y con el que vaya a mandar. Las órdenes van en claro, con un código que solo vale una vez.

## Compilar
`bash empaqueta/compila.sh`, con un JDK 17 o posterior y el SDK de Android. En GitHub lo hace `.github/workflows/apk.yml`, que además lo prueba en
un emulador. Para que cada versión se instale encima de la anterior necesitas tu propia firma: `bash empaqueta/crea_firma.sh`.
```
git tag v0.9.2 && git push origin v0.9.2
```

## Por dentro
`nucleo/` red y módem, en Java sin nada de Android · `assets/web/` pantalla · `cpp/` módem · `pc/` pruebas en el ordenador:
```
bash pc/prueba.sh                              la red, con el tiempo acelerado
bash pc/prueba.sh Simulador                    la app en el navegador, con estaciones simuladas
python3 pc/prueba_interop.py ../radiochat      contra RadioChat para ordenador, por audio
```
El protocolo está en [PROTOCOLO.md](PROTOCOLO.md) y es el mismo en los dos programas: un cambio hay que hacerlo en ambos.

## Estado y licencia
Versión experimental, probada en simulación. Licencia [GPL-3.0](LICENSE). El módem es de [Rattlegram](https://github.com/aicodix/rattlegram), de Ahmet Inan,
con su licencia en `app/src/main/cpp/rattlegram/LICENSE`. QR: [ZXing](https://github.com/zxing/zxing) (Apache 2.0, `app/src/main/java/com/google/zxing/LICENSE`).
Mapa: Natural Earth y [GeoNames](https://www.geonames.org) (CC BY 4.0).
