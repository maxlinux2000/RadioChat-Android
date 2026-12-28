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
si nadie lo conoce, un repetidor. Nunca de vuelta por donde vino. Si una vecina no confirma tras 4 intentos, cada vez más espaciados, se prueba con otra.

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

**Mensajes largos.** Lo que no cabe en un mensaje va en partes, como los SMS: `(1/3 K7) texto`. Son la parte, cuántas hay y dos letras o cifras
que las reúnen; de 2 a 9 partes de 117 bytes como mucho. Tras el paréntesis va un espacio si se cortó entre palabras, y nada si se cortó una por la
mitad. Cada parte es un mensaje normal, con su `#ref` y su ✓, así que pasa por repetidores y puentes, y las versiones anteriores la leen tal cual.
Quien recibe las junta por autor, letras y número de partes, lleguen en el orden que lleguen. Si a los 3 minutos falta alguna, la persona puede
pedirla: `PARTE? K7 2,3` al autor, que repite solo esas, a quien iban al principio.

**Avisos del tiempo.** `METEO? IN80DK50NA`, dirigido a un ordenador con mcp-meteo, con un localizador de 6, 8 o 10 caracteres. Contesta uno de tres:
`METEO: NARANJA costeros, Costa-Ampurdán, hasta 08:59. AEMET 28/12 00:15` (el más grave y, si caben, los demás), `METEO: sin avisos oficiales…` o
`METEO: NO SE SABE…`. Sin fecha, la hora es del día del dato. Los avisos a todos llevan el mismo texto.

**Mando a distancia.** Órdenes en claro para un repetidor propio, firmadas con una clave de 16 letras y cifras que comparten las dos
estaciones y que nunca se transmite. Son mensajes dirigidos normales: se confirman y pasan por otros repetidores.

| Texto | Significado |
|---|---|
| `MANDO RPT ON 4TQ1Z8 7KQWM9XA` | Repetir y llevar mensajes de otros |
| `MANDO RPT OFF …`, `MANDO RPT OFF 8H …` | Dejar de hacerlo, hasta nueva orden o durante 1 a 99 horas |
| `MANDO BRG ON …`, `MANDO BRG OFF …` | Abrir o cerrar el puente entre dos radios |
| `MANDO ESTADO …` | Preguntar cómo está |
| `MANDO OK RPT OFF 8H BRG ON BAT 82+ …` | Contestación: cómo ha quedado. `BRG` y `BAT` solo si los hay; `+`, enchufado |
| `MANDO NO VIEJA 4TQ1ZB …` | No se ha hecho: ya se cumplió una con número mayor, que es ese |
| `MANDO NO ORDEN …` | No se ha hecho: no sabe hacerlo |

- Al final van siempre el **número** y el **código**. El número, en base 36 con 6 cifras como mínimo, es la hora de quien manda en segundos
  desde 1970, o el último que usó más uno si es mayor. La contestación lleva el de la orden.
- El código son los primeros 40 bits de HMAC-SHA256, con la clave, de `TIPO|QUIÉN ESCRIBE|A QUIÉN|TEXTO|NÚMERO`, escritos de 5 en 5 bits con
  `ABCDEFGHJKLMNPQRSTUVWXYZ23456789`. TIPO es `O` en las órdenes y `R` en las contestaciones. Ejemplo, con la clave `ABCDEFGH23456789`:
  `O|30A1|30RPT1|RPT OFF 8H|TRO8W0` da `6SFKHHME`.
- Quien obedece guarda el último número cumplido y solo acepta uno mayor: una orden oída por radio no se puede volver a usar. Con un código
  que no vale, no contesta. Quien manda solo da por buena la contestación a su última orden.
- Una orden que no llega en 10 minutos se tira, también en los repetidores por los que pasa.
- Lo que no evita: que alguien tape una orden mientras la graba y la emita más tarde, si no se ha mandado otra después.
- **QR:** `radiochat://mando/ESTACIÓN/CLAVE`. Para la propia ESTACIÓN es la clave que obedece; para las demás, la que usan para mandarle.

**Punto al que ir.** `🧭 A IN80DK50NA 1243M ANT 5M`: letra (A o B), localizador de 10 caracteres y, si se saben, altura del terreno en
metros y altura de la antena sobre el suelo. Es un mensaje normal, y quien no lo entienda ve el localizador. El sitio es el centro de la casilla,
de unos 20 × 30 m. No dice dónde está quien lo manda: no hay que cambiar su zona.
