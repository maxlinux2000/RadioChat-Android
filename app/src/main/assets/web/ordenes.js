/* Las órdenes del mando a distancia, dichas para personas. Es el mismo archivo en RadioChat y en RadioChat para Android. */
"use strict";
const Ordenes=(()=>{
const RE=/^MANDO ([A-Z0-9][A-Z0-9 +]{1,60}) ([0-9A-Z]{6,8}) ([A-HJ-NP-Z2-9]{8})$/;
const HORAS=[1,2,4,8,12,24];
function orden(q){const h=/^RPT OFF (\d+)H$/.exec(q);return h?_("Apagar el repetidor {n} h",{n:h[1]}):{"RPT ON":_("Encender el repetidor"),"RPT OFF":_("Apagar el repetidor"),"BRG ON":_("Abrir el puente"),"BRG OFF":_("Cerrar el puente"),ESTADO:_("Preguntar cómo está")}[q]||q}
/* «OK RPT OFF 8H BRG ON BAT 82+» */
function estado(q){const r=/^OK RPT (ON|OFF)(?: (\d+)H)?(?: BRG (ON|OFF))?(?: BAT (\d+)(\+)?)?$/.exec(q);return r&&{on:r[1]==="ON",horas:+r[2]||0,puente:r[3]&&r[3]==="ON",bat:r[4]&&+r[4],carga:!!r[5]}}
const cuenta=e=>[e.on?_("Repetidor encendido"):e.horas?_("Repetidor apagado {n} h más",{n:e.horas}):_("Repetidor apagado"),e.puente==null?"":e.puente?_("puente abierto"):_("puente cerrado"),e.bat==null?"":e.carga?_("batería {n} %, cargando",{n:e.bat}):_("batería {n} %",{n:e.bat})].filter(Boolean).join(" · ");
/* null si el mensaje no es del mando; si lo es, qué dice y si su firma vale */
function lee(m){const x=RE.exec(m.texto);if(!x)return null;const q=x[1],vuelta=/^(OK|NO) /.test(q),vale=!!(m.mio||m.auto);
 if(!vale)return{vuelta,vale,texto:vuelta?_("Respuesta con un código que no vale: no hagas caso"):_("Orden rechazada: el código no vale")};
 if(!vuelta)return{vuelta,vale,orden:q,texto:orden(q)};
 const e=estado(q);return{vuelta,vale,estado:e,texto:e?cuenta(e):q.startsWith("NO VIEJA")?_("No se ha hecho: ya había una orden posterior. Mándala otra vez"):_("No se ha hecho: esa estación no sabe hacerlo")}}
/* lo último que se sabe de una estación: su último estado, y la orden que aún no ha contestado */
function sabe(ms,i){const r={};for(const m of ms){if(m.otro!==i)continue;const o=lee(m);if(!o||!o.vale)continue;if(m.mio&&o.orden)r.pide=m;else if(!m.mio&&o.vuelta){r.pide=null;r.dice=o.texto;r.hora=m.hora;if(o.estado)r.estado=o.estado}}return r}
const bonita=c=>c.match(/.{4}/g)?.join("-")||"",enlace=(i,c)=>`radiochat://mando/${i}/${c}`;
return{lee,sabe,orden,bonita,enlace,HORAS}})();
