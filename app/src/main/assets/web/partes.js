/* Mensajes largos en partes: «(1/3 K7) texto». Aquí se juntan para verlos como uno. Se parten en nucleo/partes.py y en Partes.java.
   Es el mismo archivo en RadioChat y en RadioChat para Android. */
"use strict";
const Partes=(()=>{const RE=/^\(([1-9])\/([2-9]) ([0-9A-Z]{2})\)( ?)([\s\S]*)$/,MAX=9,SITIO=108,B=new TextEncoder(),peso=s=>B.encode(s).length;
/* de peor a mejor: lo que se dice de un mensaje largo es lo de su parte más atrasada */
const ORDEN=["enviando","fallo","cancelado","espera","cola","camino","guardado","enviado","entregado","recibido"];
const lee=t=>{const x=RE.exec(t);return x&&{k:+x[1],de:+x[2],id:x[3],pega:x[4],texto:x[5]}};
/* cuántas partes hacen falta: 1 si cabe en un mensaje, 0 si es demasiado largo. corto: lo que cabe en uno, en caracteres y octetos */
function cuenta(t,octetos=1e9){if([...t].length<=128&&peso(t)<=octetos)return 1;let n=0;while(t){let c=0,p=0;for(const x of t){p+=peso(x);if(p>SITIO)break;c+=x.length}
  if(c<t.length){const e=t.lastIndexOf(" ",c);if(e>c/2){t=t.slice(e+1);n++;continue}while(c>1&&/[ \n]/.test(t[c-1]))c--}t=t.slice(c);n++}return n>MAX?0:n}
const seg=h=>h>1e11?h/1000:h;                                      // el móvil cuenta en milésimas
function junta(ms){const r=[],abiertos=new Map();for(const m of ms){const p=lee(m.texto);if(!p){r.push(m);continue}
  const c=[m.mio?1:0,m.autor,p.id,p.de].join("|");let g=abiertos.get(c),ya=g?.v[p.k];
  if(ya&&ya.m.texto===m.texto&&!m.mio)continue;                    // la misma parte otra vez
  if(!g||ya||Math.abs(seg(m.hora)-seg(g.hora))>4*86400){g={hora:m.hora,v:{},de:p.de,i:r.length,m};abiertos.set(c,g);r.push(null)}
  g.v[p.k]={...p,m};g.fin=Math.max(g.fin||0,m.hora);
  const v=[],faltan=[];for(let k=1;k<=g.de;k++)g.v[k]?v.push(g.v[k]):faltan.push(k);
  let t="",antes=0;for(const x of v){if(x.k>antes+1)t+=(t?" ":"")+"[…] ";else if(t)t+=x.pega;t+=x.texto;antes=x.k}if(antes<g.de)t+=" […]";
  const q=v.map(x=>x.m),peor=q.reduce((a,b)=>ORDEN.indexOf(b.estado)<ORDEN.indexOf(a.estado)?b:a);
  r[g.i]={...g.m,texto:t.trim(),estado:peor.estado,via:peor.via,repite:q.every(x=>x.repite),leido:q.every(x=>x.leido),partes:{de:g.de,id:p.id,faltan,ms:q,fin:g.fin,hechas:q.filter(x=>["enviado","camino","guardado","entregado"].includes(x.estado)).length}}}
 return r}
/* lo que se le dice al que escribió para que repita las que faltan */
const pide=m=>`PARTE? ${m.partes.id} ${m.partes.faltan.join(",")}`;
/* mientras siguen llegando no se da ninguna por perdida */
const espera=m=>m.partes.faltan.length&&Date.now()/1000-seg(m.partes.fin)<180;
return{lee,cuenta,junta,pide,espera}})();
