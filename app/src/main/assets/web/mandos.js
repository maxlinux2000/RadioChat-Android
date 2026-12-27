/* Mando a distancia y arranque con el móvil: las hojas que se abren desde Radio, Ajustes y la ficha de una estación. */
"use strict";
const Mandos=(()=>{
let ve=null;                                         // hoja abierta, para repintarla cuando cambie algo
const P=(t,c)=>el("p",c||"nota",t),llaves=()=>(S.cfg.llaves||"").split(" ").filter(Boolean),puede=i=>llaves().includes(i);
const B=(t,f,c)=>{const b=el("button",c||"",t);b.type="button";b.onclick=f;return b},fila=(...x)=>{const d=el("div","botones");d.append(...x);return d};
const interruptor=(t,a,si,f)=>{const l=el("label","si"),s=el("span","",t),c=el("input");c.type="checkbox";c.checked=si;c.onchange=()=>f(c.checked,c);if(a)s.append(el("em","",a));l.append(s,c);return l};
const luego=f=>setTimeout(f);                        // la hoja de la que se viene se está cerrando
function muestra(q){ve=q;q();$("hoja").addEventListener("close",()=>{if(!$("hoja").open)ve=null},{once:true})}
const codigo=(i,c)=>{const d=el("div","codigo");d.append(QR.dibuja(Ordenes.enlace(i,c)),el("b","",Ordenes.bonita(c)));return d};
const parada=()=>{const h=+S.cfg.parado||0;return!h?"":h<0?_("Parado desde el mando: no repite ni reenvía."):_("Parado desde el mando hasta {h}: no repite ni reenvía.",{h:cuando(h)})};
function pinta(){const t=parada();$("r-parado").hidden=!t;$("r-parado").firstChild.textContent=t;$("i-arranque").checked=S.cfg.arranque==="1";$("i-como").hidden=S.cfg.arranque!=="1"||App.encima()||App.inicio();$("i-inicio").textContent=App.inicio()?_("Dejar de ser la pantalla de inicio"):_("Usar como pantalla de inicio");$("i-inicio").hidden=S.cfg.arranque!=="1"&&!App.inicio();if(ve&&$("hoja").open&&!$("hoja").querySelector("input:not([type=checkbox])"))ve()}

function lista(){const si=!!S.cfg.mando;hoja(_("Mando a distancia"),P(_("Enciende y apaga por radio los repetidores tuyos que estén lejos. Las órdenes van en claro, con un código que solo vale una vez.")),
  ...llaves().map(i=>{const s=Ordenes.sabe(S.ms.values(),i),b=el("button","op dos");b.type="button";b.append(el("b","",i+(S.ct.get(i)?.nota?" · "+S.ct.get(i).nota:"")),el("small","",s.dice||_("Aún no se sabe cómo está.")));b.onclick=()=>muestra(()=>una(i));return b}),
  fila(B(_("Escanear QR"),()=>{cierraHoja();orden("escanea")},"fuerte"),B(_("Escribir una clave"),()=>{cierraHoja();luego(escribe)})),
  el("h3","",_("Este teléfono")),interruptor(_("Obedecer órdenes a distancia"),_("Quien tenga la clave podrá parar y reanudar el modo repetidor."),si,x=>orden("mando",+x)),
  ...(si?[fila(B(_("Enseñar mi clave"),()=>muestra(mia)),B(_("Cambiar la clave"),()=>{cierraHoja();confirma(_("La clave de ahora dejará de valer. ¿Cambiarla?"),_("Cambiar"),()=>{orden("mando",1);luego(()=>muestra(mia))})}))]:[]))}
function mia(){hoja(_("Clave de {e}",{e:S.cfg.nombre}),codigo(S.cfg.nombre,S.cfg.mando),P(_("Escanéala con el móvil desde el que quieras mandar, o escríbela en RadioChat del ordenador, en Mando. No se la enseñes a nadie más.")),fila(B(_("Volver"),()=>muestra(lista))))}

function una(i){const s=Ordenes.sabe(S.ms.values(),i),di=x=>()=>{if(orden("ordena",i,x)&&S.radio.encendida===false)tostada(_("Saldrá cuando enciendas la radio"))},p=s.pide,x=p&&Ordenes.lee(p).texto,l=el("select");
 l.setAttribute("aria-label",_("Apagar durante"));l.append(new Option(_("Apagar durante…"),""),...Ordenes.HORAS.map(n=>new Option(_("{n} h",{n}),n)));l.onchange=()=>{if(l.value)di(`RPT OFF ${l.value}H`)()};
 hoja(_("Mando de {e}",{e:i}),P(s.dice?`${s.dice} (${hace(s.hora)})`:_("Aún no se sabe cómo está."),"g-titulo"),
  ...(p?[P(["fallo","cancelado"].includes(p.estado)?_("{orden}: no ha llegado.",{orden:x}):p.estado==="entregado"?Date.now()-p.hora>180000?_("{orden}: ha llegado, pero no contesta. Comprueba que tenga la misma clave.",{orden:x}):_("{orden}: ha llegado, esperando respuesta…",{orden:x}):_("{orden}: enviando…",{orden:x}),"nota pide")]:[]),
  fila(B(_("Encender"),di("RPT ON"),"fuerte"),B(_("Apagar"),di("RPT OFF")),B(_("Cómo está"),di("ESTADO"))),l,
  ...(s.estado?.puente!=null?[fila(B(s.estado.puente?_("Cerrar el puente"):_("Abrir el puente"),di(s.estado.puente?"BRG OFF":"BRG ON")))]:[]),
  op(_("Ver la conversación"),()=>{if(S.otro!==i)abre(i)}),op(_("Enseñar el QR a otro móvil"),()=>luego(()=>muestra(()=>hoja(_("Clave de {e}",{e:i}),codigo(i,App.clave(i)),P(_("Quien la escanee podrá mandarle igual que tú.")))))),
  op(_("Olvidar la clave"),()=>confirma(_("¿Olvidar la clave de {e}?",{e:i}),_("Olvidar"),()=>orden("llave",i,"")),"mal"))}

function escribe(i=""){const n=el("input","may"),c=el("input","may"),g=el("form"),a=(t,x)=>{const l=el("label","",t);l.append(x);return l};n.value=i;n.placeholder="30XYZ123";n.maxLength=9;c.placeholder="ABCD-EFGH-JKLM-NPQR";c.maxLength=24;for(const x of[n,c]){x.autocomplete="off";x.spellcheck=false}
 g.append(a(_("Estación"),n),a(_("Clave"),c),P(_("Si escribes el nombre de este teléfono, será la clave que obedezca.")),fila(B(_("Guardar"),()=>g.requestSubmit(),"fuerte")));g.onsubmit=e=>{e.preventDefault();const q=n.value.trim().toUpperCase();if(!c.value.trim())return c.focus();if(orden("llave",q,c.value)){cierraHoja();luego(()=>muestra(q===S.cfg.nombre?lista:()=>una(q)))}};hoja(_("Escribir una clave"),g);(i?c:n).focus()}
/* de un QR: siempre se pregunta, porque también puede abrirlo un enlace de una web */
function recibe(i,c){i=i.toUpperCase();const mio=S.cfg.nombre,cierra=f=>()=>{cierraHoja();luego(f)};
 const obedece=()=>{if(i!==S.cfg.nombre&&!orden("ajusta","nombre",i))return empieza();if(!orden("llave",i,c))return empieza();if(!mio)orden("enciende");tostada(_("Hecho: {e} acepta órdenes de quien tenga esa clave",{e:i}));muestra(lista)};
 const manda=()=>{if(orden("llave",i,c))muestra(()=>una(i))},cancela=B(_("Cancelar"),cierra(empieza));cierraHoja();
 luego(()=>{if(i===mio)return hoja(_("¿Dejar que controlen este móvil?"),P(_("Quien tenga la clave de este QR podrá parar y reanudar el modo repetidor.")),...(S.cfg.mando&&S.cfg.mando!==c.toUpperCase()?[P(_("Sustituye a la clave que ya tenía."))]:[]),fila(B(_("Aceptar"),cierra(obedece),"fuerte"),cancela));
  hoja(_("Este QR es para {e}",{e:i}),P(mio?_("Este móvil se llama {e}. ¿Qué quieres hacer?",{e:mio}):_("Este móvil aún no tiene nombre. ¿Qué quieres hacer?")),B(_("Llamarlo {e} y dejar que lo controlen",{e:i}),cierra(obedece),"op"),...(mio?[B(_("Controlar {e} desde este móvil",{e:i}),cierra(manda),"op")]:[]),fila(cancela))})}

function arranque(si,c){if(!si)return void orden("ajusta","arranque",0);if(!orden("ajusta","arranque",1)){c.checked=false;return}}
return{abre:()=>muestra(lista),una:i=>muestra(()=>una(i)),recibe,pinta,puede,arranque}})();
