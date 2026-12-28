/* Ir a un sitio en línea recta: hacia dónde y cuánto falta. No calcula caminos: en el monte no los hay. */
"use strict";
const Brujula=(()=>{
let caja,d=null,gps=null,norte=null,fiable=true,hay=true,vuelta=0,llego=false,giroF=0,giroR=0,fallo="",reloj=0;
const $b=n=>caja.querySelector(`[data-b=${n}]`),abierta=()=>!!caja&&!caja.hidden,B=(t,f,c)=>{const b=el("button",c||"",t);b.type="button";b.onclick=f;return b};
function monta(){caja=el("section","brujula");caja.setAttribute("role","dialog");const p=_("N,NE,E,SE,S,SO,O,NO").split(","),r=i=>i*Math.PI/4;
 const raya=[...Array(72)].map((x,i)=>`<path d="M150 ${i%18?i%6?16:12:6}V22" transform="rotate(${i*5} 150 150)" stroke-width="${i%18?1.5:3}"/>`).join("");
 caja.innerHTML=`<header><button type="button" data-b="x" aria-label="${_("Cerrar")}"><svg viewBox="0 0 24 24"><path d="M15 5l-7 7 7 7"/></svg></button><div><h2 data-b="tit"></h2><p data-b="det"></p></div></header>
 <div class="b-c"><svg class="rosa" viewBox="0 0 300 300" aria-hidden="true"><circle cx="150" cy="150" r="146" class="b-aro"/><g data-b="rosa"><g class="b-rayas">${raya}</g>${p.map((t,i)=>`<text x="${150+116*Math.sin(r(i))}" y="${150-116*Math.cos(r(i))}" class="${i?i%2?"b-poco":"":"b-n"}">${t}</text>`).join("")}</g><g data-b="flecha"><path class="b-f" d="M150 38l44 104-44-22-44 22z"/></g><path class="b-frente" d="M150 0l9 14h-18z"/></svg>
 <p data-b="km" class="b-km" role="status"></p><p data-b="gira" class="b-gira"></p><p data-b="gps" class="nota"></p><p data-b="ojo" class="nota b-ojo"></p></div><div class="botones"></div>`;
 document.body.append(caja);$b("x").onclick=cierra}
/* destino: {zona, titulo, detalle, de: quien lo mandó} */
function abre(x){const c=Mapa.centro(x.zona);if(!c)return;if(!caja)monta();cierraHoja();d={...x,p:c};gps=norte=null;llego=false;fallo="";caja.hidden=false;$b("tit").textContent=x.titulo;$b("det").textContent=[x.zona,x.detalle].filter(Boolean).join(" · ");
 caja.querySelector(".botones").replaceChildren(...(x.de?[B(_("Avisar de que he llegado"),avisa,"fuerte")]:[]),B(_("Ver en el mapa"),enMapa));if(!orden("brujula",1)){fallo=_("La brújula no está disponible.")}clearInterval(reloj);reloj=setInterval(pinta,1000);pinta();$b("x").focus()}
function cierra(){if(!abierta())return;caja.hidden=true;clearInterval(reloj);orden("brujula",0);d=null}
/* del teléfono: {t:"rumbo",g,fiable} unas 10 veces por segundo, {t:"gps",lat,lon,m,v,g} cada segundo, {t:"brujula",hay} al empezar */
function llega(x){if(!abierta())return;if(x.t==="rumbo"){norte=x.g;fiable=x.fiable;gira()}else if(x.t==="gps"){gps={...x,t:Date.now()};fallo="";pinta()}else if(x.t==="brujula"){hay=x.hay;fallo=x.error||"";pinta()}}
const viejo=()=>!gps||Date.now()-gps.t>15000,sigue=(antes,g)=>antes+((g-antes)%360+540)%360-180;      // por el camino corto, sin dar la vuelta entera
const frente=()=>norte??(gps&&gps.v>.7&&gps.g!=null?gps.g:null);
function gira(){const f=frente(),r=gps?Mapa.rumbo([gps.lat,gps.lon],d.p)[1]:null;giroR=sigue(giroR,-(f??0));$b("rosa").style.transform=`rotate(${giroR}deg)`;$b("flecha").style.display=r==null||llego?"none":"";if(r!=null){giroF=sigue(giroF,r-(f??0));$b("flecha").style.transform=`rotate(${giroF}deg)`}
 let t="";if(r!=null&&!llego){const q=((r-(f??0))%360+540)%360-180,a=Math.abs(q);t=f==null?"":a<12?_("Sigue recto"):a>150?_("Date la vuelta"):q>0?_("Gira a la derecha"):_("Gira a la izquierda")}if($b("gira").textContent!==t)$b("gira").textContent=t}
function pinta(){if(!abierta())return;if(gps){const[k,r]=Mapa.rumbo([gps.lat,gps.lon],d.p),m=k*1000,cerca=Math.max(20,Math.min(60,gps.m));if(m<cerca&&!llego){llego=true;orden("vibra")}else if(m>cerca*1.8)llego=false;
  const n=m<1000?_("{n} m",{n:Math.round(m<100?m:m/5)*(m<100?1:5)}):_("{n} km",{n:k.toLocaleString(LOC,{maximumFractionDigits:k<10?2:1,minimumFractionDigits:k<10?2:1})}),q=_("N,NE,E,SE,S,SO,O,NO").split(",")[Math.round(r/45)%8];
  $b("km").textContent=llego?_("Has llegado"):n;$b("gps").textContent=(llego?_("El punto está a unos {n}.",{n}):_("Rumbo {r}° {p}.",{r:Math.round(r),p:q}))+" "+_("GPS con ±{n} m de error.",{n:gps.m})+(viejo()?" "+_("Hace rato que no hay GPS: el dato es antiguo."):"");caja.classList.toggle("llego",llego)}
 else{$b("km").textContent="…";$b("gps").textContent=fallo||_("Buscando el GPS. Al aire libre tarda unos segundos.");caja.classList.remove("llego")}
 $b("ojo").textContent=!hay?_("Este móvil no tiene brújula: anda unos pasos y la flecha se orientará sola."):!fiable?_("La brújula no es fiable ahora. Dibuja un ocho en el aire con el móvil y aléjalo del walkie: su altavoz tiene un imán."):_("En línea recta: mira bien por dónde pisas. El imán del walkie puede desviar la brújula.");gira()}
function avisa(){if(!gps||viejo())return tostada(_("Todavía no se sabe dónde estás"));const z=Mapa.loc(gps.lat,gps.lon,gps.m>150?8:10),i=d.de;if(orden("manda",i,`📍 ${z}`+(gps.m>50?` ±${gps.m} m`:"")))tostada(_("Posición enviada a {e}",{e:i}))}
function enMapa(){const x=d;cierra();mapa({destino:x})}
return{abre,cierra,abierta,llega,vuelve:()=>{if(abierta())orden("brujula",1)},mensaje:m=>{const p=Punto.lee(m.texto);if(p)abre({zona:p.zona,titulo:Punto.titulo(p),detalle:Punto.detalle(p),de:m.mio?"":m.autor});else{const z=posDe(m.texto);if(z)abre({zona:z,titulo:_("Ir hacia {e}",{e:m.autor}),de:m.mio?"":m.autor})}}}})();
