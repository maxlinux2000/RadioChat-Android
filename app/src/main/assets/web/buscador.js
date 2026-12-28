/* Buscador de una conversación: sin distinguir mayúsculas ni acentos, resalta lo encontrado y salta de uno a otro.
   Es el mismo archivo en RadioChat y en RadioChat para Android. */
"use strict";
const Buscador=(()=>{let caja,hilo,inp,num,q="",marcas=[],k=-1,op;
/* sin acentos y en minúsculas, letra por letra: así las posiciones no cambian */
const llano=s=>s.replace(/[^\x00-\x7f]/g,c=>{const b=c.normalize("NFD")[0].toLowerCase();return b.length===1?b:c}).toLowerCase();
function monta(){caja=document.createElement("form");caja.className="buscador";caja.setAttribute("role","search");inp=document.createElement("input");inp.type="search";inp.placeholder=_("Buscar en esta conversación");inp.setAttribute("aria-label",inp.placeholder);inp.autocomplete="off";inp.spellcheck=false;num=document.createElement("span");num.setAttribute("role","status");
 const b=(t,n,f)=>{const x=document.createElement("button");x.type="button";x.textContent=t;x.setAttribute("aria-label",n);x.title=n;x.onclick=f;return x};
 caja.append(inp,num,b("↑",_("Anterior"),()=>salta(-1)),b("↓",_("Siguiente"),()=>salta(1)),b("✕",_("Cerrar el buscador"),cierra));
 inp.oninput=()=>{q=llano(inp.value.trim());k=-1;op.pinta();if(marcas.length)salta(0)};caja.onsubmit=e=>{e.preventDefault();salta(-1)};inp.onkeydown=e=>{if(e.key==="Escape"){e.stopPropagation();cierra()}else if(e.key==="ArrowDown"){e.preventDefault();salta(1)}else if(e.key==="ArrowUp"){e.preventDefault();salta(-1)}}}
/* se empieza por lo más reciente, que está abajo */
function salta(d){if(!marcas.length)return;marcas[k]?.classList.remove("esta");k=k<0?marcas.length-1:(k+d+marcas.length)%marcas.length;marcas[k].classList.add("esta");marcas[k].scrollIntoView({block:"center"});cuenta()}
function cuenta(){num.textContent=!q?"":marcas.length?_("{n} de {m}",{n:marcas.length-k,m:marcas.length}):_("Nada")}
/* hay que llamarlo cada vez que se vuelve a pintar la conversación */
function marca(){marcas=[];if(!abierto()||!q)return caja&&cuenta();const w=document.createTreeWalker(hilo,NodeFilter.SHOW_TEXT,{acceptNode:n=>n.parentNode.closest(op.dentro)&&!n.parentNode.closest("small")?NodeFilter.FILTER_ACCEPT:NodeFilter.FILTER_REJECT}),v=[];while(w.nextNode())v.push(w.currentNode);
 for(let n of v){let i;while((i=llano(n.data).indexOf(q))>=0){const m=n.splitText(i);n=m.splitText(q.length);const e=document.createElement("mark");m.replaceWith(e);e.append(m);marcas.push(e)}}
 if(k>=marcas.length)k=marcas.length-1;marcas[k]?.classList.add("esta");cuenta()}
const abierto=()=>!!caja&&caja.isConnected;
/* o: hilo, antes: delante de qué va, dentro: selector de los mensajes, pinta(), alAbrir() */
function abre(o){op=o;hilo=o.hilo;if(!caja)monta();if(!abierto())o.antes.before(caja);inp.focus();inp.select();o.alAbrir?.()}
function cierra(){if(!abierto())return;caja.remove();inp.value=q="";k=-1;op.pinta()}
return{abre,cierra,marca,abierto,llano}})();
