/* La pantalla de RadioChat. Habla con la app por App.orden() y recibe los cambios en llega(). */
"use strict";
traduce(document.body);
const $=i=>document.getElementById(i),TODOS="TODOS",NOTAS="#NOTAS";
const S={cfg:{},ms:new Map(),ct:new Map(),radio:{},estado:{},pag:"chats",otro:null,borrador:{},vistos:0};
const el=(t,c,x)=>{const e=document.createElement(t);if(c)e.className=c;if(x!=null)e.textContent=x;return e};
const grupo=i=>i.startsWith("@"),difusion=i=>i===TODOS||grupo(i),nombre=i=>i===TODOS?_("Todos"):i===NOTAS?_("Mis notas"):i,db=n=>(n>0?"+":"")+n;
const orden=(o,a="",b="")=>{const r=App.orden(o,String(a),String(b));if(r){aviso(JSON.parse(r));return false}return true};
const aviso=d=>tostada(_(d.texto,{n:d.n}));
let reloj;function tostada(t){const e=$("tostada");e.textContent=t;e.hidden=false;clearTimeout(reloj);reloj=setTimeout(()=>e.hidden=true,5000)}
function avatar(e,i){let h=7;for(const c of i)h=(h*31+c.charCodeAt(0))>>>0;e.style.background=i===TODOS?"#126a63":`hsl(${h*137%360} 42% 38%)`;if(i===NOTAS)e.style.background="#7a5a10";if(i===TODOS||i===NOTAS)e.innerHTML=`<svg><use href="#i-${i===TODOS?"todos":"notas"}"/></svg>`;else e.textContent=grupo(i)?i.slice(1,4):i.split("/")[0].slice(-3)}
const color=i=>{let h=7;for(const c of i)h=(h*31+c.charCodeAt(0))>>>0;return`hsl(${h*137%360} 55% ${matchMedia("(prefers-color-scheme:dark)").matches?72:34}%)`};
const hora=t=>new Date(t).toLocaleTimeString(LOC,{hour:"2-digit",minute:"2-digit"});
const dia=t=>{const d=new Date(t),h=new Date(),a=new Date();a.setDate(a.getDate()-1);return d.toDateString()===h.toDateString()?_("Hoy"):d.toDateString()===a.toDateString()?_("Ayer"):d.toLocaleDateString(LOC,{day:"numeric",month:"long"})};
const cuando=t=>dia(t)===_("Hoy")?hora(t):new Date(t).toLocaleDateString(LOC,{day:"numeric",month:"short"});
const hace=t=>{const s=(Date.now()-t)/1000;return s<60?_("ahora mismo"):s<3600?_("hace {n} min",{n:Math.floor(s/60)}):s<86400?_("hace {n} h",{n:Math.floor(s/3600)}):_("el {fecha}",{fecha:cuando(t)})};
function km(z){const c=z=>{if(!/^[A-R]{2}\d\d[A-X]{2}$/.test(z||""))return null;const v=[...z].map(x=>x.charCodeAt(0));return[(v[0]-65)*20+(v[2]-48)*2+(v[4]-64.5)/12-180,(v[1]-65)*10+(v[3]-48)+(v[5]-64.5)/24-90]},a=c(S.cfg.zona),b=c(z);if(!a||!b)return"";
 const r=Math.PI/180,h=Math.sin((b[1]-a[1])*r/2)**2+Math.cos(a[1]*r)*Math.cos(b[1]*r)*Math.sin((b[0]-a[0])*r/2)**2,k=12742*Math.asin(Math.sqrt(h));return k<5?_("a menos de 5 km"):_("a unos {n} km",{n:Math.round(k)})}
const como=c=>!c?_("Aún no se la ha oído"):c.directa?_("oída {cuando}",{cuando:hace(c.oido)}):c.via?_("llega por {e}",{e:c.via}):c.oido?_("oída {cuando}",{cuando:hace(c.oido)}):_("Aún no se la ha oído");

/* ---- lista de conversaciones */
function conversas(){const r=new Map([[TODOS,{i:TODOS,n:0,t:0}],[NOTAS,{i:NOTAS,n:0,t:0}],...(S.cfg.grupos||"").split(" ").filter(Boolean).map(g=>[g,{i:g,n:0,t:0}])]);
 for(const m of S.ms.values()){const c=r.get(m.otro)||{i:m.otro,n:0,t:0};c.u=m;c.t=m.hora;if(!m.mio&&!m.leido)c.n++;r.set(m.otro,c)}return r}
function marcas(m){const e=el("span","v"),x={cola:"🕓",enviando:"↑",espera:"🕓",enviado:"✓",camino:"✓",entregado:"✓✓",fallo:"!",cancelado:"×"}[m.estado]||"";if(x==="🕓"){e.className="";e.innerHTML='<svg viewBox="0 0 16 16" style="width:13px;height:13px;stroke-width:1.6;display:inline;vertical-align:-2px"><path d="M8 1.500a6.500 6.500 0 1 1 0 13 6.500 6.500 0 0 1 0-13zM8 4.500V8l2.500 1.500"/></svg>'}else e.textContent=x;
 if(m.estado==="entregado")e.classList.add("ok");if(m.estado==="fallo")e.classList.add("mal");e.setAttribute("aria-label",decir(m));return e}
const decir=m=>({cola:_("En cola"),enviando:_("Transmitiendo"),espera:_("En espera de oírla"),enviado:_("Transmitido"),camino:_("En camino por {e}",{e:m.via}),entregado:m.via?_("Entregado por {e}",{e:m.via}):_("Entregado"),fallo:_("No entregado"),cancelado:_("Cancelado")}[m.estado]||"");
function fila(i,u,p,t,n){const b=el("button","fila"),a=el("span","av"),d=el("div"),l=el("div","n"),q=el("div","p"),c=S.ct.get(i);avatar(a,i);b.dataset.i=i;l.append(el("b","",nombre(i)));if(c?.nota)l.append(el("i","",c.nota));if(c?.repetidor)l.append(el("span","tag",_("repetidor")));if(t)l.append(el("time","",t));if(u?.mio&&u.estado!=="nota")q.append(marcas(u));q.append(el("span","t",p));if(n)q.append(el("b","globo",n));d.append(l,q);b.append(a,d);return b}
function pintaChats(){const f=$("filtro").value.trim().toUpperCase(),g=Buscador.llano(f),v=[...conversas().values()].filter(c=>!f||c.i.includes(f)||(S.ct.get(c.i)?.nota||"").toUpperCase().includes(f)||[...S.ms.values()].some(m=>m.otro===c.i&&Buscador.llano(m.texto).includes(g))||Buscador.llano(nombre(c.i)).includes(g)).sort((a,b)=>b.t-a.t);
 $("chats").replaceChildren(...v.map(c=>fila(c.i,c.u,c.u?(difusion(c.i)&&!c.u.mio?c.u.autor+": ":"")+(Ordenes.lee(c.u)?.texto||(Punto.lee(c.u.texto)?"🧭 "+Punto.titulo(Punto.lee(c.u.texto)):Partes.lee(c.u.texto)?.texto||c.u.texto)):c.i===NOTAS?_("Solo para ti: no se transmite"):c.i===TODOS?_("Mensajes para quien esté a la escucha"):_("Mensajes para el grupo"),c.u?cuando(c.t):"",c.n)));
 if(!v.length)$("chats").append(el("p","vacio",_("Nada coincide.")));const n=[...S.ms.values()].filter(m=>!m.mio&&!m.leido).length;$("sinleer").hidden=!n;$("sinleer").textContent=n}
function pintaGente(){const v=[...S.ct.values()].filter(c=>c.i!==S.cfg.nombre).sort((a,b)=>b.oido-a.oido),g=[[_("Se oyen aquí"),v.filter(c=>c.directa)],[_("A través de otras"),v.filter(c=>!c.directa&&c.via)],[_("Sin conexión ahora"),v.filter(c=>!c.directa&&!c.via)]].filter(x=>x[1].length);
 $("gente").replaceChildren(...g.flatMap(([t,l])=>[el("div","grupo",t),...l.map(c=>fila(c.i,null,[km(c.zona),como(c),c.directa?_("señal {n} dB",{n:db(c.snr)}):""].filter(Boolean).join(" · ")))]));
 if(!g.length)$("gente").append(el("p","vacio",_("Aquí saldrán las estaciones que se oigan y las que se alcancen a través de otras.")))}

/* ---- conversación */
function pintaCab(){const i=S.otro,c=S.ct.get(i);if(!i)return;avatar($("c-av"),i);$("c-nom").textContent=nombre(i)+(c?.nota?" · "+c.nota:"");$("c-menu").hidden=false;$("c-det").textContent=i===NOTAS?_("Solo para ti: no se transmite"):i===TODOS?_("Lo recibe quien esté a la escucha"):grupo(i)?_("Lo reciben las estaciones de este grupo"):[como(c),c?km(c.zona):"",c?.directa&&!c.radiochat?_("usa la app Rattlegram, sin ✓✓"):""].filter(Boolean).join(" · ")}
let J=[];const delHilo=n=>J.find(m=>m.n===n)||S.ms.get(n);
function pintaHilo(baja){const h=$("hilo"),abajo=baja||h.scrollHeight-h.scrollTop-h.clientHeight<90,v=J=Partes.junta([...S.ms.values()].filter(m=>m.otro===S.otro)),f=document.createDocumentFragment();let d="",au=null;
 for(const m of v){if(dia(m.hora)!==d){d=dia(m.hora);f.append(el("div","dia",d));au=null}
  const quien=m.mio?"":m.autor+m.via,b=el("div","m"+(m.mio?" mio":"")+(quien===au?" sigue":"")),s=el("small");b.dataset.n=m.n;
  if(!m.mio&&difusion(S.otro)&&quien!==au){const a=el("span","a",m.autor);a.style.color=color(m.autor);b.append(a)}au=quien;ponTexto(b,m);
  if(m.partes?.faltan.length&&!m.mio){const q=m.partes.faltan;b.append(el("span","falta",Partes.espera(m)?_("Recibidas {a} de {b} partes",{a:m.partes.ms.length,b:m.partes.de}):_(q.length>1?"Faltan las partes {n}":"Falta la parte {n}",{n:q.join(", ")})+". "+_("Toca para pedirlas.")))}
  s.append((m.auto&&m.mio?_("Automático")+" · ":"")+(!m.mio&&m.via?_("por {e}",{e:m.via})+" · ":m.mio&&["camino","espera","fallo","cancelado"].includes(m.estado)?decir(m)+" · ":"")+(m.mio&&m.partes&&!["enviado","entregado"].includes(m.estado)?_("{a} de {b} partes",{a:m.partes.hechas,b:m.partes.de})+" · ":"")+hora(m.hora)+" ");if(m.mio&&m.estado!=="nota")s.append(marcas(m));if(m.estado==="fallo")s.classList.add("mal");b.append(s);f.append(b)}
 if(!v.length)f.append(el("p","vacio",S.otro===NOTAS?_("Guarda aquí lo que quieras. No se transmite."):S.otro===TODOS?_("Saluda a quien esté cerca."):_("Escribe el primer mensaje.")));h.replaceChildren(f);Buscador.marca();if(abajo&&!Buscador.abierto())h.scrollTop=h.scrollHeight}
/* Una posición viaja como texto: un localizador de 8 o 10 caracteres. En la página se ve como un enlace al mapa */
const RE_POS=/(?:📍\s*)?\b([A-R]{2}\d\d[A-X]{2}\d\d(?:[A-X]{2})?)\b/,posDe=t=>RE_POS.exec(t)?.[1];
function ponTexto(b,m){const o=Ordenes.lee(m);if(o)return b.append(el("span",o.vale?"orden":"orden mal",o.texto));const w=Punto.lee(m.texto);if(w){const p=el("button","pos ir","🧭 "+Punto.titulo(w));p.type="button";return b.append(p,el("small","ir-d",Punto.detalle(w)||w.zona))}const x=RE_POS.exec(m.texto);if(!x)return b.append(m.texto);const p=el("button","pos");p.type="button";p.innerHTML='<svg><use href="#i-chincheta"/></svg>';p.append(x[1]);b.append(m.texto.slice(0,x.index),p,m.texto.slice(x.index+x[0].length))}
const verPos=m=>Punto.lee(m.texto)?mapa({destino:{zona:posDe(m.texto),titulo:Punto.titulo(Punto.lee(m.texto))}}):mapa({punto:{i:m.autor,zona:posDe(m.texto),hora:m.hora}});
function leido(){let n=0;for(const m of S.ms.values())if(m.otro===S.otro&&!m.mio&&!m.leido){m.leido=true;n++}if(n){orden("leido",S.otro);pintaChats()}}
function buscaHilo(){Buscador.abre({hilo:$("hilo"),antes:$("hilo"),dentro:".m",pinta:()=>pintaHilo(),alAbrir:()=>orden("historial",S.otro)})}
function abre(i){cierraHoja();if(i!==S.otro)Buscador.cierra();S.otro=i;$("pos").hidden=i===NOTAS;$("chat").hidden=false;$("texto").value=S.borrador[i]||"";orden("abierta",i);pintaCab();pintaHilo(true);leido();mide()}
function cierraChat(){Buscador.cierra();S.borrador[S.otro]=$("texto").value;S.otro=null;$("chat").hidden=true;orden("abierta","");$("texto").blur();pintaChats()}
/* ---- mapa */
/* elegir la zona a mano deja de seguir la posición: si no, se cambiaría sola al rato */
const dejaSeguir=()=>S.cfg.seguir==="1"&&orden("ajusta","seguir",0),ponZona=z=>{dejaSeguir();return orden("ajusta","zona",z)};
let punto=null;
function enMapa(){const v=[...S.ct.values()].filter(c=>c.i!==S.cfg.nombre).map(c=>punto?.i===c.i?{...c,zona:punto.zona,hora:punto.hora}:c),mia=!!punto&&punto.i===S.cfg.nombre;if(punto&&!mia&&!v.some(c=>c.i===punto.i))v.push(punto);const z=v.filter(c=>Mapa.casilla(c.zona||""));return{yo:S.cfg.nombre,zona:mia?punto.zona:S.cfg.zona,sinzona:v.length-z.length,estaciones:z.map(c=>({nombre:c.i,nota:c.nota,zona:c.zona,clase:c.directa?"directa":c.via?"indirecta":"sin",vias:c.via?[[c.via]]:[],detalle:[c.hora?_("Posición enviada a las {h}",{h:cuando(c.hora)}):"",como(S.ct.get(c.i)),c.directa?_("señal {n} dB",{n:db(c.snr)}):"",c.repetidor?_("RadioChat, como repetidor"):""].filter(Boolean)}))}}
async function mapa(x){cierraHoja();punto=x?.punto||null;const f=x?.destino,p=f?Mapa.centro(f.zona):punto&&Mapa.centro(punto.zona);if(f)x={capa:(cx,xy,et)=>{const[a,b]=xy(...p);cx.beginPath();cx.arc(a,b,9,0,7);cx.fillStyle="#6b3fa0";cx.fill();cx.lineWidth=3;cx.strokeStyle="#fff";cx.stroke();et(f.titulo,a+13,b,"#6b3fa0","#fff")}};if(punto)x={ver:punto.i};await Mapa.abre({...enMapa(),copia:t=>orden("copia",t),abre:i=>{if(S.otro!==i)abre(i)},pon:ponZona,ir:(zona,i)=>Brujula.abre({zona,titulo:i?_("Ir hacia {e}",{e:i}):_("Ir a {z}",{z:zona}),de:""}),...x});if(p)Mapa._va(p[0],p[1],14);console.log("mapa listo, lugares: "+Mapa.listo())}
function botonCable(){tostada(_("El cable ha hecho saltar el botón de los auriculares. Baja el volumen del walkie o aléjalo de la otra emisora."))}
function atras(){if(Brujula.abierta()&&!Mapa.abierto()){Brujula.cierra();return true}if(Mapa.abierto()){Mapa.cierra();return true}if($("hoja").open){cierraHoja();return true}if(Buscador.abierto()){Buscador.cierra();return true}if(Guia.abierta()){Guia.atras();return true}if(S.otro){cierraChat();return true}if(!$("filtro").hidden){$("filtro").value="";$("filtro").hidden=true;pintaChats();return true}if(S.pag!=="chats"){pagina("chats");return true}return false}
function comparte(t){S.borrador[TODOS]=t;pagina("chats");eligeDestino(t)}
function vuelve(){Brujula.vuelve();Mandos.pinta();Guia.vuelve();if(S.otro)leido()}
/* lo que cabe: 170 bytes menos el nombre, el destino y el sitio para quien lo lleve */
const B=new TextEncoder(),bytes=s=>B.encode(s).length,sitio=i=>170-bytes(i===TODOS?`${S.cfg.nombre}» `:`${grupo(i)?"":"123456789>"}${i}: ${S.cfg.nombre}»  #00`);
function mide(){const t=$("texto"),v=t.value.trim(),q=sitio(S.otro)-bytes(v),a=$("aire"),nota=S.otro===NOTAS,p=q<0?Partes.cuenta(v,1):1,k=[...v].length;t.style.height="auto";t.style.height=Math.min(132,t.scrollHeight)+"px";a.className=!p&&!nota?"mal":"";a.textContent=nota?"":!p?_("Demasiado largo: caben unas 900 letras"):p>1?_("{n} letras, en {p} partes",{n:k,p})+" · "+_("unos {s} s de radio",{s:Math.round(p*7)}):q<40?_("Quedan {n}",{n:q}):"";$("enviar").disabled=!v||!nota&&!p}

/* ---- hojas que suben desde abajo */
const cierraHoja=()=>$("hoja").open&&$("hoja").close();
function hoja(t,...x){const h=$("hoja");h.replaceChildren(...(t?[el("h2","",t)]:[]),...x);if(!h.open)h.showModal()}
const op=(t,f,c)=>{const b=el("button","op"+(c?" "+c:""),t);b.type="button";b.onclick=()=>{cierraHoja();f()};return b};
function pide(t,valor,f,boton,ayuda){const i=el("input"),b=el("button","fuerte",boton),d=el("div","botones"),g=el("form");i.value=valor;d.append(b);g.append(i);if(ayuda)g.append(el("p","nota",ayuda));g.append(d);g.onsubmit=e=>{e.preventDefault();if(f(i.value.trim())!==false)cierraHoja()};hoja(t,g);i.focus();return i}
function eligeDestino(texto){const v=[...S.ct.values()].filter(c=>c.i!==S.cfg.nombre&&(c.directa||c.via)).slice(0,8),va=i=>{if(texto)S.borrador[i]=texto;abre(i)},i=pide(texto?_("¿A quién?"):_("Mensaje nuevo"),"",x=>{x=x.toUpperCase();if(!/^(@[A-Z0-9][A-Z0-9/]{1,7}|[A-Z0-9/]{3,9})$/.test(x)||x===S.cfg.nombre){tostada(_("Nombre de estación o de grupo no válido"));return false}setTimeout(()=>va(x))},_("Escribir"));i.placeholder="30XYZ123, @MADRID";i.className="may";i.maxLength=9;$("hoja").append(op(_("Todos"),()=>va(TODOS)),...v.map(c=>op(c.i+(c.nota?" · "+c.nota:""),()=>va(c.i))))}
function ficha(i){const c=S.ct.get(i),d=el("dl"),p=(a,b)=>b&&d.append(el("dt","",a),el("dd","",b));if(c){p(_("Conexión"),como(c)+(c.saltos?` (${_(c.saltos===1?"1 intermediario":"{n} intermediarios",{n:c.saltos})})`:""));p(_("Señal"),c.oido?db(c.snr)+" dB":"");p(_("Zona"),c.zona&&c.zona+(km(c.zona)?", "+km(c.zona):""));p(_("Usa"),c.oido?c.repetidor?_("RadioChat, como repetidor"):c.radiochat?"RadioChat":"Rattlegram":"");p(_("Nota"),c.nota)}
 if(i===NOTAS)return hoja(nombre(i),el("p","nota",_("Solo para ti: no se transmite")),op(_("Borrar todas las notas"),()=>confirma(_("¿Borrar los mensajes con {e}?",{e:nombre(i)}),_("Borrar"),()=>{orden("vacia",i);if(S.otro)cierraChat()}),"mal"));
 hoja(nombre(i),d,...(difusion(i)?[]:[["INFO?",_("Preguntar por su texto de información")],["SNR?",_("Preguntar con qué señal me oye")],["HEARING?",_("Preguntar a quién oye")]].map(([q,t])=>op(t,()=>{if(orden("manda",i,q)&&S.otro!==i)abre(i)}))),
  ...(difusion(i)?[]:[op(_("Pedir los avisos del tiempo aquí"),()=>setTimeout(()=>pidePos(i,true)))]),
  ...(Mandos.puede(i)?[op(_("Mando a distancia"),()=>setTimeout(()=>Mandos.una(i)))]:[]),
  ...(Mapa.casilla(c?.zona||"")?[op(_("Ver en el mapa"),()=>mapa({ver:i}))]:[]),
  ...(difusion(i)?[]:[op(_("Poner una nota"),()=>setTimeout(()=>pide(_("Nota de {e}",{e:i}),c?.nota||"",x=>orden("nota",i,x),_("Guardar"),_("Solo la ves tú. No se transmite.")).maxLength=60))]),
  op(_("Borrar la conversación"),()=>confirma(_("¿Borrar los mensajes con {e}?",{e:nombre(i)}),_("Borrar"),()=>{orden("vacia",i);if(S.otro)cierraChat()}),"mal"),...(c?[op(_("Quitar de la agenda"),()=>{orden("olvida",i);if(S.otro)cierraChat()},"mal")]:[]))}
function confirma(t,b,f){setTimeout(()=>{const d=el("div","botones"),s=el("button","fuerte",b),n=el("button","",_("Cancelar"));s.onclick=()=>{cierraHoja();f()};n.onclick=cierraHoja;d.append(s,n);hoja(t,d)})}
function menuMensaje(n){const m=delHilo(n);if(!m)return;const v=[op(_("Copiar"),()=>orden("copia",m.texto)&&tostada(_("Copiado")))],q=posDe(m.texto),todas=(o,e)=>()=>{for(const x of m.partes?m.partes.ms.filter(x=>e.includes(x.estado)):[m])orden(o,x.n)};
 if(m.partes?.faltan.length&&!m.mio)v.unshift(op(_("Pedir lo que falta"),()=>orden("manda",m.autor,Partes.pide(m))&&tostada(_("Pedido a {e}",{e:m.autor}))));
 if(m.estado!=="nota")v.push(op(_("Guardar en mis notas"),()=>orden("apunta",(m.mio?"":m.autor+": ")+m.texto)&&tostada(_("Guardado en tus notas"))));
 v.push(op(_("Enviar a otra estación…"),()=>setTimeout(()=>eligeDestino(m.texto))));if(m.estado==="nota")v.push(op(_("Borrar la nota"),()=>confirma(_("¿Borrar esta nota?"),_("Borrar"),()=>orden("borranota",n)),"mal"));if(q)v.unshift(op(_("Ir con la brújula"),()=>setTimeout(()=>Brujula.mensaje(m))),op(_("Ver en el mapa"),()=>verPos(m)),op(_("Abrir en otra app de mapas"),()=>orden("geo",Mapa.centro(q).map(x=>x.toFixed(5)).join(","),m.autor)));if(m.mio&&["espera","fallo","cancelado","enviado"].includes(m.estado))v.push(op(m.estado==="enviado"?_("Repetir"):_("Intentar ahora"),todas("reintenta",m.estado==="enviado"?["enviado"]:["espera","fallo","cancelado"])));if(m.mio&&["cola","espera"].includes(m.estado))v.push(op(_("Cancelar el envío"),todas("cancela",["cola","espera"]),"mal"));if(!m.mio&&difusion(m.otro))v.push(op(_("Responder a {e}",{e:m.autor}),()=>abre(m.autor)));
 hoja("",el("p","nota",[dia(m.hora)+", "+hora(m.hora),m.estado==="nota"?"":m.mio?decir(m):_("señal {n} dB",{n:db(m.snr)})].filter(Boolean).join(" · ")),...v)}
/* un QR que no es de RadioChat: se enseña y la persona decide. No se abre ningún enlace */
function otroQR(t){cierraHoja();setTimeout(()=>{orden("copia",t);hoja(_("Texto del QR"),el("p","qr-texto",t),el("p","nota",_("Copiado en el portapapeles.")+([...t].length>128&&Partes.cuenta(t,133)>1?" "+_("Por radio irá en {p} partes.",{p:Partes.cuenta(t,133)}):!Partes.cuenta(t,133)?" "+_("Es demasiado largo para enviarlo por radio."):"")),...(Partes.cuenta(t,133)?[op(_("Enviar por radio…"),()=>setTimeout(()=>eligeDestino(t)))]:[]),op(_("Guardar en mis notas"),()=>orden("apunta",t)&&tostada(_("Guardado en tus notas"))))})}

/* mandar dónde se está: el GPS va afinando y se manda lo que haya al pulsar Enviar */
let gps=null;
function pidePos(i=S.otro,meteo){const g=el("p","exacta","…"),t=el("p","nota",_("Buscando el GPS. Al aire libre tarda unos segundos.")),b=el("button","fuerte",_("Enviar")),d=el("div","botones");b.disabled=true;gps=null;d.append(b);b.onclick=()=>{if(gps&&orden("manda",i,meteo?`METEO? ${gps.grid}`:`📍 ${gps.grid}`+(gps.m>50?` ±${gps.m} m`:""))){cierraHoja();if(meteo&&S.otro!==i)abre(i)}};
 hoja(meteo?_("Avisos del tiempo aquí"):_("Enviar mi posición"),g,t,...(meteo?[el("p","nota",_("Contesta el ordenador de esa estación, si tiene mcp-meteo e Internet. Puede tardar un par de minutos."))]:[]),el("p","nota",difusion(i)?_("Va en claro: la verá cualquiera que esté a la escucha."):_("Va para {e}, pero en claro: puede leerla cualquiera en la frecuencia.",{e:i})),d);
 S.pos=p=>{gps=p;g.textContent=p.grid;t.textContent=_("Precisión: unos {n} m.",{n:p.m})+(p.m>100?" "+_("Espera a que mejore, o sal al aire libre."):"");b.disabled=false};orden("exacta")}
$("hoja").addEventListener("close",()=>{if(S.pos){S.pos=null;orden("deja")}});

/* ---- radio y ajustes */
function pagina(p){S.pag=p;for(const x of["chats","gente","radio","ajustes"])$("p-"+x).hidden=x!==p;for(const b of $("pie").children)b.setAttribute("aria-selected",b.dataset.p===p);$("titulo").textContent={chats:"RadioChat",gente:_("Estaciones"),radio:_("Radio"),ajustes:_("Ajustes")}[p];$("buscar").hidden=p!=="chats";$("ver-mapa").hidden=p!=="gente";if(p==="gente")pintaGente();if(p==="ajustes")$("ahorro").hidden=!App.ahorro();pintaRadio()}
function pintaRadio(){const r=S.radio,e=S.estado,on=r.encendida,c=$("canal"),t=!on?_("Apagada"):r.error?_("Sin micrófono"):{tx:_("Transmitiendo"),ocupado:_("Canal ocupado"),libre:_("Canal libre")}[e.canal]||"";c.className="canal "+(on&&!r.error?e.canal:"off");c.textContent=t;const w=$("power"),v=on===false;w.className="ic power"+(v?" off":"");w.dataset.o=v?"enciende":"apaga";w.title=v?_("Encender"):_("Apagar");w.setAttribute("aria-label",w.title);$("apagada").hidden=on!==false||S.pag==="radio";
 if(S.pag!=="radio")return;$("r-estado").textContent=t;$("r-detalle").textContent=r.error?_(r.error):on?_("Sigue funcionando con la pantalla apagada o en otra app. Se apaga al cerrar la ventana."):_("No se recibe ni se transmite nada.");const b=$("r-boton");b.textContent=on?_("Apagar"):_("Encender");b.dataset.o=on?"apaga":"enciende";
 $("r-nivel").style.width=(on?Math.max(2,Math.min(100,(r.db+70)/70*100)):0)+"%";$("r-db").textContent=!on?"":r.db>-3?_("Entra demasiado fuerte: baja el volumen del walkie"):r.db<-75?_("No entra nada: revisa el cable"):_("Entrada: {n} dB",{n:r.db});
 $("r-volumen").textContent=r.volumen==null?"":_("Volumen multimedia del teléfono: {n} %.",{n:r.volumen})+" "+(S.cfg.asistente==="1"&&Math.abs(r.volumen-S.cfg.volumen)>7?_("Lo ajustaste al {n} %.",{n:S.cfg.volumen}):S.cfg.asistente!=="1"&&r.volumen<50?_("Puede ser poco para abrir el VOX."):"");$("r-ajusta").hidden=r.volumen==null||Math.abs(r.volumen-S.cfg.volumen)<=7;$("r-calla").hidden=e.canal!=="tx";
 $("r-red").textContent=_("Últimas 24 horas: {a} repetidos, {b} llevados, {c} guardados.",{a:e.repite||0,b:e.lleva||0,c:e.guarda||0});
 const N={mic:_("Micrófono del teléfono"),altavoz:_("Altavoz del teléfono"),cable:_("Cable de auriculares"),usb:"USB"};
 for(const[k,l]of[["entrada",r.entradas||[]],["salida",r.salidas||[]]]){const s=$(k),v=[["",_("Automático: el cable si está puesto")],...l.map(d=>[d.clave,N[d.tipo]+(d.tipo==="usb"?": "+d.nombre:"")])],y=S.cfg[k]||"";if(y&&!v.some(x=>x[0]===y))v.push([y,_("{n} (no conectado)",{n:y.split("|")[1]})]);const f=JSON.stringify(v);if(s.dataset.f!==f){s.dataset.f=f;s.replaceChildren(...v.map(([a,b])=>new Option(b,a)))}if(document.activeElement!==s)s.value=y}}
function pintaCfg(){for(const e of document.querySelectorAll("[data-k]"))if((e.type==="checkbox"||e!==document.activeElement)&&e.dataset.k in S.cfg){const v=S.cfg[e.dataset.k];if(e.type==="checkbox")e.checked=v==="1";else e.value=v}}
function empieza(){if(S.cfg.nombre||$("hoja").open)return;const i=pide(_("¿Cómo se llama tu estación?"),"",x=>{if(!orden("ajusta","nombre",x))return false;orden("enciende");Guia.abre()},_("Empezar"),_("De 3 a 9 letras y cifras, por ejemplo 30XYZ123. Es lo que ven los demás. Después se pedirá permiso para el micrófono: es por donde entra el walkie."));i.placeholder="30XYZ123";i.className="may";i.maxLength=9;$("hoja").oncancel=e=>{if(!S.cfg.nombre)e.preventDefault()}}

function llega(d){switch(d.t){
 case"todo":S.cfg=d.cfg;S.ms=new Map(d.mensajes.map(m=>[m.n,m]));S.ct=new Map(d.contactos.map(c=>[c.i,c]));pintaCfg();pintaChats();if(S.pag==="gente")pintaGente();if(S.otro){pintaCab();pintaHilo()}Mandos.pinta();empieza();break;
 case"cfg":S.cfg=d.cfg;pintaCfg();pintaChats();Mandos.pinta();break;
 case"mensaje":{const nuevo=!S.ms.has(d.m.n);S.ms.set(d.m.n,d.m);if(S.otro===d.m.otro){pintaHilo(nuevo&&d.m.mio);leido()}pintaChats();Guia.cambio();Mandos.pinta();break}
 case"historial":{const v=[...S.ms.values()];for(const m of d.mensajes)if(!S.ms.has(m.n))v.push(m);v.sort((a,b)=>a.n-b.n);S.ms=new Map(v.map(m=>[m.n,m]));if(d.otro===S.otro)pintaHilo();break}
 case"borrado":S.ms.delete(d.n);if(S.otro)pintaHilo();pintaChats();break;
 case"copia":tostada(d.guardada?_("Copia guardada"):_("Copia recuperada: {n} mensajes nuevos.",{n:d.n}));break;
 case"rumbo":case"gps":case"brujula":Brujula.llega(d);break;
 case"contactos":S.ct=new Map(d.v.map(c=>[c.i,c]));if(S.pag==="gente")pintaGente();pintaCab();pintaChats();Mapa.actualiza(enMapa());Guia.cambio();break;
 case"estado":S.estado=d;pintaRadio();break;
 case"radio":S.radio=d;pintaRadio();Guia.radio(d);break;
 case"posicion":S.pos?.(d);break;
 case"zona":orden("ajusta","zona",d.zona);tostada(_("Tu zona es {z}",{z:d.zona}));break;
 case"error":aviso(d)}}
$("pie").onclick=e=>{const p=e.target.closest("button")?.dataset.p;if(p==="mapa")mapa();else if(p)pagina(p)};
$("c-busca").onclick=buscaHilo;$("recupera").onclick=()=>confirma(_("Se añadirán los mensajes y la agenda de la copia, y se pondrán sus ajustes y claves. ¿Seguir?"),_("Elegir el archivo"),()=>orden("recupera"));
$("chats").onclick=$("gente").onclick=e=>{const i=e.target.closest(".fila")?.dataset.i;if(!i)return;if(S.pag==="gente"&&e.target.closest(".av"))ficha(i);else abre(i)};
$("ver-mapa").onclick=()=>mapa();$("elige-mapa").onclick=()=>mapa({elige:ponZona});$("pos").onclick=()=>pidePos();$("nuevo").onclick=()=>eligeDestino();$("buscar").onclick=()=>{$("filtro").hidden=!$("filtro").hidden;if($("filtro").hidden){$("filtro").value="";pintaChats()}else{$("p-chats").scrollTop=0;$("filtro").focus()}};$("filtro").oninput=pintaChats;$("canal").onclick=()=>pagina("radio");
$("atras").onclick=cierraChat;$("c-menu").onclick=$("c-av").onclick=()=>ficha(S.otro);$("hilo").onclick=e=>{const m=e.target.closest(".m");if(e.target.closest(".ir"))return Brujula.mensaje(delHilo(+m.dataset.n));if(e.target.closest(".pos"))return verPos(delHilo(+m.dataset.n));if(m&&!getSelection().toString())menuMensaje(+m.dataset.n)};
$("texto").oninput=mide;$("texto").onfocus=()=>setTimeout(()=>$("hilo").scrollTop=1e9,250);$("enviar").onpointerdown=e=>e.preventDefault();
$("escribe").onsubmit=e=>{e.preventDefault();const t=$("texto").value.trim();if(t&&(S.otro===NOTAS?orden("apunta",t):orden("manda",S.otro,t))){$("texto").value="";S.borrador[S.otro]="";mide();if(S.otro!==NOTAS&&S.radio.encendida===false)tostada(_("Saldrá cuando enciendas la radio"))}};
document.addEventListener("click",e=>{const b=e.target.closest("[data-o]");if(b&&orden(b.dataset.o)&&b.id==="power"&&b.dataset.o==="apaga")tostada(_("Radio apagada: no recibe ni transmite"));if(e.target.closest("[data-guia]"))Guia.abre();if(e.target.closest("[data-mando]"))Mandos.abre()});
$("i-arranque").onchange=e=>Mandos.arranque(e.target.checked,e.target);$("i-inicio").onclick=()=>{orden("inicio",App.inicio()?0:1);setTimeout(Mandos.pinta,300)};
document.addEventListener("change",e=>{const k=e.target.dataset?.k;if(!k)return;if(k==="seguir"&&e.target.checked){e.target.checked=false;return void orden("seguir")}if(k==="zona")dejaSeguir();const pon=()=>{if(!orden("ajusta",k,e.target.type==="checkbox"?+e.target.checked:e.target.value))setTimeout(()=>{e.target.blur();pintaCfg()});else if(k==="idioma")location.reload()};
 if(k==="repetidor"&&e.target.checked){e.target.checked=false;confirma(_("El modo repetidor transmite solo todo lo que oye. ¿Lo activas?"),_("Activar"),()=>{e.target.checked=true;pon()})}else pon()});
$("hoja").onclick=e=>{if(e.target===$("hoja")&&S.cfg.nombre)cierraHoja()};
$("version").textContent="RadioChat "+App.version();setInterval(()=>{pintaCab();if(S.pag==="gente")pintaGente()},30000);pagina("chats");orden("lista");
