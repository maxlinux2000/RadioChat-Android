# Red de RadioChat sobre Rattlegram, versión 1

Es la misma en RadioChat (ordenador) y en RadioChat para Android. Cada transmisión es una ráfaga de Rattlegram: hasta 170 bytes
UTF-8, con el nombre de **quien transmite** en la cabecera. Todo es texto legible, sin cifrar; la app original lo muestra tal cual.

| Línea | Significado |
|---|---|
| `hola a todos` | Para quien esté a la escucha. Lo que manda la app original |
| `@MADRID: hola` | Para un grupo |
| `30ABC1: hola #K7` | Para una estación. `#K7` pide confirmación |
| `30RPT1>30ABC1: hola #K7` | Lo mismo, pero le toca a 30RPT1 hacerlo llegar |
| `30ABC1: 30XYZ9» hola #K7` | Reenviado: lo escribió 30XYZ9 |
| `30XYZ9» hola a todos` | Repetido por un repetidor |
| `30XYZ9> hola a todos` | Vino de otra radio (CB, JS8Call…) por un puente. No vuelve a cruzar otro puente |
| `30XYZ9: ✓ #K7` | Recibido. Si lo dice quien no era el destinatario, es que se encarga de llevarlo |
| `30XYZ9: ✓✓ #K7 30ABC1` | Lo que llevaba para 30ABC1 ya está entregado |
| `QTH IN80DK RPT HEARING 30A1 30B1 VIA 30C1 VIA 30D1` | Anuncio |

**Referencia.** Dos cifras o letras (`0-9A-Z`) que elige el autor. No cambia por el camino: autor, destinatario, referencia y texto
identifican el mensaje, y con eso se descartan las copias.

**Anuncio.** `QTH` y la zona (o `-`); `RPT` si es un repetidor; `HEARING` y a quién oye directamente; tras cada `VIA`, a quién llega con
un intermediario más. Como mucho, 3 intermediarios. Vale una hora. Al oír una estación nueva se adelanta el siguiente anuncio.

**Ruta.** Directa si se oye al destinatario; si no, la vecina que llegue con menos intermediarios y, a igualdad, la que mejor se oye;
si nadie lo conoce, un repetidor. Nunca de vuelta por donde vino. Si una vecina no confirma tras 4 intentos, cada vez más espaciados,, se prueba con otra.

**Encargo.** Quien recibe `YO>DEST:` contesta ✓ solo si sabe llegar a DEST (o si es repetidor), y guarda el mensaje hasta 72 horas.
Cuando el siguiente le confirma, si era el destinatario, avisa hacia atrás con ✓✓. Si le repiten uno que ya llevó, contesta otra vez. El autor lo aprovecha: si a
los 90 s no sabe nada, se lo repite (dos veces como mucho), por si se perdió el ✓✓.

**Repetidor.** Transmite una vez, con `AUTOR»`, lo que oye para todos y para cualquier grupo. No repite lo dirigido a una estación,
las confirmaciones, los anuncios ni lo que ya repitió en los últimos 10 minutos. Lo que lleve más de 3 minutos esperando, lo tira.

**VOX.** Nadie contesta hasta pasados 1,5 s del final de una ráfaga: el walkie del otro sigue en transmisión y no oye. Antes de cada
ráfaga va un tono de 0,6 s para abrir el VOX propio. La confirmación se espera 1,5 + 0,6 + 1,3 + 3 s.

**Consultas.** `INFO?`, `SNR?`, `HEARING?` y `GRID?`, dirigidas a una estación, se contestan solas: `INFO: …`, `SNR: +9 dB`…

**Límites.** Los nombres tienen de 3 a 9 letras o cifras. `/` viaja como espacio en la cabecera. En lo dirigido hay que dejar sitio para
el intermediario y el autor: `VIA9CIFRA>DESTINO: AUTOR9CIF» texto #K7` tiene que caber en 170 bytes.

**Camino de vuelta.** Quien trae un mensaje con `AUTOR»` sabe llegar a ese autor: se apunta como un intermediario hasta que se anuncie.

**Posición.** Un localizador de 8 o 10 caracteres dentro de cualquier mensaje: `📍 IN80DK50NA`. Si el error pasa de 50 m, detrás va `±80 m`.
Por JS8Call llega sin el dibujo, y se reconoce igual.
