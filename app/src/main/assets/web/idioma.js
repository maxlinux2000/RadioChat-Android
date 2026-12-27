/* Idioma de la página. El español es el original y la clave de cada traducción. */
"use strict";
const IDIOMA=(()=>{const i=App.idioma();return i==="es"||TEXTOS[i]?i:"en"})(),LOC={es:"es-ES",en:"en-GB",fr:"fr-FR",it:"it-IT",de:"de-DE"}[IDIOMA],T=TEXTOS[IDIOMA]||{};
const _=(k,d)=>{const s=T[k]??k;return d?s.replace(/\{(\w+)\}/g,(m,n)=>d[n]??m):s};
document.documentElement.lang=LOC;
/* Traduce lo que ya está escrito en el HTML */
function traduce(r){const w=document.createTreeWalker(r,NodeFilter.SHOW_TEXT);for(let n;n=w.nextNode();){const x=n.data.trim();if(x&&T[x]&&n.parentNode.nodeName!=="SCRIPT")n.data=n.data.replace(x,()=>T[x])}
 for(const e of r.querySelectorAll("[placeholder],[aria-label]"))for(const a of["placeholder","aria-label"]){const x=e.getAttribute(a);if(x&&T[x])e.setAttribute(a,T[x])}}
/* mapa.js es el mismo que en RadioChat para ordenador; esto es lo que espera encontrar */
const Idioma={html:traduce,loc:LOC,indice:["es","en","fr","it","de"].indexOf(IDIOMA)},Tema={oscuro:()=>matchMedia("(prefers-color-scheme:dark)").matches};
matchMedia("(prefers-color-scheme:dark)").addEventListener("change",()=>dispatchEvent(new Event("tema")));
window.MAPA_DATOS=location.protocol==="file:"?"https://radiochat.local/mapa/":"/mapa/";
