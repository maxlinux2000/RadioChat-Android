/* Asistente de volúmenes. Cuatro pasos: preparar el walkie, volumen del walkie, volumen del móvil y prueba con otra estación.
   Mientras está abierto la estación no transmite por su cuenta (salvo en el último paso): estropearía las medidas. */
"use strict";
const Guia=(()=>{
const NIVELES=[8,12,18,27,40,60,80,100],BAJO=-34,ALTO=-6;      // % de la señal; picos en dB entre los que la entrada va bien
let caja,paso=0,vive=0,bien=0,nivel=0,pico=-100,prueba=null;
const abierta=()=>!!caja&&!caja.hidden,espera=ms=>new Promise(r=>setTimeout(r,ms));
const P=(t,c)=>el("p",c||"",t),B=(t,f,c)=>{const b=el("button",c||"",t);b.type="button";b.onclick=f;return b},fila=(...x)=>{const d=el("div","botones");d.append(...x);return d};
function crea(){caja=el("div");caja.id="guia";caja.innerHTML='<header class="cab"><button class="ic" data-g="atras"><svg><use href="#i-atras"/></svg></button><div class="quien"><h1></h1><p></p></div></header><div class="g-pasos" aria-hidden="true"><i></i><i></i><i></i><i></i></div><div class="g-cuerpo" aria-live="polite"></div><footer></footer>';document.body.append(caja);caja.querySelector("[data-g=atras]").onclick=atras;caja.querySelector("[data-g=atras]").setAttribute("aria-label",_("Volver"))}
function abre(){if(!caja)crea();caja.hidden=false;orden("rapido",1);ve(0)}
function cierra(){vive++;caja.hidden=true;orden("calla");orden("rapido",0);orden("pausa",0);prueba=null}
function atras(){if(paso)ve(paso-1);else cierra()}
/* al volver a la app, la pausa se ha quitado sola */
function vuelve(){if(abierta()){orden("rapido",1);orden("pausa",paso<3?1:0)}}
function ve(p){vive++;paso=p;prueba=null;orden("calla");orden("pausa",p<3?1:0);[...caja.querySelectorAll(".g-pasos i")].forEach((e,i)=>e.classList.toggle("si",i<=p));caja.querySelector("h1").textContent=[_("Prepara el walkie"),_("Del walkie al móvil"),_("Del móvil al walkie"),_("Prueba con otra estación")][p];caja.querySelector(".quien p").textContent=_("Paso {n} de 4",{n:p+1});[prepara,entrada,salida,lejos][p]()}
const cuerpo=(...x)=>{const c=caja.querySelector(".g-cuerpo");c.replaceChildren(...x.filter(Boolean));c.scrollTop=0},pie=(...x)=>caja.querySelector("footer").replaceChildren(...x);

function prepara(){const l=el("ol"),r=S.radio;for(const t of[_("Activa el VOX con la sensibilidad más alta. En el menú suele llamarse VOX; en unos modelos el número mayor es el más sensible y en otros el menor."),_("Quita el roger beep, el pitido de las teclas y la doble escucha."),_("Pon el mismo canal que los demás, y el mismo subtono (CTCSS o DCS) o ninguno."),_("Para las pruebas, usa potencia baja y separa los walkies unos metros."),_("En el móvil, activa «No molestar».")])l.append(el("li","",t));
 cuerpo(l,P(r.cable?_("Conectado por cable."):_("Sin cable: pon el micrófono del walkie junto al altavoz del móvil, y el altavoz del walkie junto al micrófono del móvil. No los muevas durante el ajuste."),"g-aviso"));
 pie(B(_("Ahora no"),cierra),B(_("Siguiente"),()=>{if(S.radio.encendida===false){orden("enciende");return tostada(_("Enciende la radio y vuelve a pulsar Siguiente"))}ve(1)},"fuerte"))}

function entrada(){bien=0;pico=-100;const m=el("div","g-medidor"),z=el("b"),i=el("i"),t=P(_("Esperando sonido"),"g-estado");z.style.left=pos(BAJO)+"%";z.style.width=pos(ALTO)-pos(BAJO)+"%";m.append(z,i);
 cuerpo(P(_("Mantén pulsado el botón MONI del walkie: se oye un soplido fuerte. Si no lo tiene, pide a alguien que hable por otro walkie.")),P(_("Mientras suena, gira el volumen del walkie hasta que la barra se quede en la zona verde.")),m,t,P(_("Apunta en qué posición queda el mando: si lo mueves, habrá que repetirlo."),"nota"));
 pie(B(_("Atrás"),atras),B(_("Siguiente"),()=>ve(2),"fuerte"))}
const pos=d=>Math.max(0,Math.min(100,(d+70)/70*100));
/* llega diez veces por segundo mientras el asistente está abierto */
function radio(r){if(!abierta()||paso!==1||!caja.querySelector(".g-medidor"))return;pico=Math.max(r.db,pico-1.5);const e=caja.querySelector(".g-estado"),v=pico>ALTO?"alto":pico<BAJO?"bajo":"bien";caja.querySelector(".g-medidor i").style.left=pos(pico)+"%";
 bien=v==="bien"?bien+1:0;e.className="g-estado "+(bien>12?"bien":v==="bien"?"":v);
 e.textContent=!r.encendida?_("La radio está apagada"):r.error?_(r.error):pico<-62?_("No entra nada. ¿Está abierto el walkie? Revisa el cable y sube el volumen"):v==="alto"?_("Demasiado fuerte: baja el volumen del walkie"):v==="bajo"?_("Flojo: sube el volumen del walkie"):bien>12?_("Perfecto. Déjalo ahí"):_("Bien, mantenlo un momento")}

function salida(){const t=P(_("El móvil va a emitir pitidos cada vez más fuertes. Mira la luz de transmisión del walkie y pulsa el botón en cuanto se encienda."));cuerpo(t,P(_("Se pondrá el volumen multimedia al 80 %. Con auriculares puestos, quítatelos."),"nota"));pie(B(_("Atrás"),atras),B(_("Empezar"),()=>sube(80),"fuerte"))}
async function sube(vol){const yo=++vive,e=P("","g-estado"),b=B(_("¡Se ha encendido!"),()=>{if(yo!==vive)return;const n=nivel;vive++;orden("calla");setTimeout(()=>confirma(Math.min(100,Math.round(n*1.8/5)*5||5)),1200)},"g-gordo");
 cuerpo(P(_("Pulsa en cuanto se encienda la luz de transmisión.")),b,e);pie(B(_("Parar"),()=>ve(2)));orden("volumen",vol);await espera(700);
 for(let i=0;i<NIVELES.length;i++){if(yo!==vive)return;nivel=NIVELES[i];e.textContent=_("Pitido {n} de {m}",{n:i+1,m:NIVELES.length});if(!orden("tono",nivel,1200))return ve(2);await espera(3400)}      // el VOX tiene que soltar entre uno y otro
 if(yo!==vive)return;if(vol<100)return sube(100);
 cuerpo(P(_("No se ha encendido con ningún volumen."),"g-estado alto"),lista([_("Comprueba que el VOX está activado y en la sensibilidad más alta."),S.radio.cable?_("Con cable, comprueba que es para micrófono y altavoz (PTT por VOX) y que está bien metido por los dos lados."):_("Acerca más el altavoz del móvil al micrófono del walkie."),_("Algunos walkies tienen un VOX poco sensible. Prueba con otro, o con un adaptador de audio USB.")]));pie(B(_("Atrás"),()=>ve(1)),B(_("Repetir"),()=>sube(100),"fuerte"))}
const lista=v=>{const l=el("ul");for(const t of v)l.append(el("li","",t));return l};
async function confirma(n){const yo=++vive;nivel=n;cuerpo(P(_("Ahora, un pitido de 3 segundos con el volumen elegido: {n} %.",{n})),P(_("¿Se ha encendido enseguida y ha aguantado hasta el final?"),"g-estado"));
 pie(B(_("No"),()=>{if(nivel>=100){tostada(_("Ya está al máximo. Sube la sensibilidad del VOX."));return confirma(100)}confirma(Math.min(100,nivel+Math.max(5,Math.round(nivel*.4/5)*5)))}),B(_("Repetir"),()=>confirma(nivel)),B(_("Sí"),()=>{orden("ajusta","nivel",nivel);orden("ajusta","volumen",S.radio.volumen||80);orden("ajusta","asistente",1);ve(3)},"fuerte"));
 await espera(300);if(yo===vive)orden("tono",nivel,3000)}

function lejos(){prueba=null;pinta()}
function pinta(){if(!abierta()||paso!==3)return;const v=[...S.ct.values()].filter(c=>c.directa&&c.radiochat&&c.i!==S.cfg.nombre).sort((a,b)=>b.oido-a.oido),fin=B(_("Terminar"),()=>{cierra();tostada(_("Volúmenes ajustados. Puedes repetirlo en Ajustes."))},"fuerte");
 if(!prueba){cuerpo(P(_("Los volúmenes ya están guardados. Falta ver que otra estación te oye y que tú la oyes.")),...(v.length?[P(_("Elige con quién probar:")),...v.slice(0,6).map(c=>B(c.i+(c.nota?" · "+c.nota:"")+" · "+como(c),()=>empieza(c.i),"g-op"))]:[P(_("Aún no se oye a nadie con RadioChat."),"g-estado"),P(_("Enciende RadioChat en otro móvil u ordenador con su walkie y pulsa allí «Anunciarme ahora». Aparecerá aquí."))]),fila(B(_("Anunciarme ahora"),()=>orden("anuncia"))));return pie(B(_("Atrás"),atras),fin)}
 const ms=[...S.ms.values()],m=S.ms.get(prueba.n),r=ms.find(x=>!x.mio&&x.autor===prueba.i&&x.n>prueba.n&&/^SNR: /.test(x.texto)),c=S.ct.get(prueba.i),x=[P(_("Prueba con {e}",{e:prueba.i}),"g-titulo")];
 if(r){prueba.fin=true;x.push(P(_("¡Funciona en los dos sentidos!"),"g-estado bien"),P(_("Te oye con {n}.",{n:r.texto.slice(5)})+" "+(c?_("La oyes con {n} dB.",{n:db(c.snr)}):"")))}
 else if(m&&["espera","fallo","cancelado"].includes(m.estado)){prueba.fin=true;const p=+S.cfg.previo;x.push(P(_("No ha contestado."),"g-estado alto"),lista([_("Si allí no llega nada, puede que se pierda el principio: el VOX tarda en abrir. Prueba con más tono previo."),_("Si allí sí llega, sube allí «Espera antes de contestar» o repite este asistente en el otro.")]),fila(...(p<1500?[B(_("Probar con {n} ms de tono previo",{n:p+300}),()=>{const i=prueba.i;orden("cancela",prueba.n);if(orden("ajusta","previo",p+300))empieza(i)},"fuerte")]:[])))}
 else x.push(P(m?.estado==="entregado"?_("Te ha oído. Esperando su respuesta"):_("Preguntando con qué señal te oye"),"g-estado"),P(_("Puede tardar hasta un minuto."),"nota"));
 cuerpo(...x);pie(B(_("Atrás"),()=>{prueba=null;pinta()}),...(prueba.fin?[B(_("Repetir"),()=>empieza(prueba.i))]:[]),fin)}
function empieza(i){if(!orden("manda",i,"SNR?"))return;prueba={i,n:0};
 const yo=++vive;let k=0;const busca=()=>{if(yo!==vive||!prueba)return;const m=[...S.ms.values()].filter(x=>x.mio&&x.otro===i&&x.texto==="SNR?").pop();if(m&&["cola","enviando"].includes(m.estado)){prueba.n=m.n;pinta()}else if(k++<20)setTimeout(busca,100)};pinta();busca()}
return{abre,cierra,abierta,atras,vuelve,radio,cambio:()=>{if(abierta()&&paso===3)pinta()}}})();
