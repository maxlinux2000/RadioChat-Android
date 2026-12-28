/* Mapa mundial con cuadrícula Maidenhead. Todo sale de /mapa/: no usa Internet.
   Costas, fronteras, ríos y carreteras: Natural Earth (dominio público). Poblaciones: GeoNames (CC BY 4.0). */
"use strict";
/* los navegadores anteriores a 2022, como los de algunos Android 6 y 7, no saben hacer rectángulos redondeados */
CanvasRenderingContext2D.prototype.roundRect||(CanvasRenderingContext2D.prototype.roundRect=function(x,y,w,h,r){r=Math.min(+r||0,w/2,h/2);this.moveTo(x+r,y);this.arcTo(x+w,y,x+w,y+h,r);this.arcTo(x+w,y+h,x,y+h,r);this.arcTo(x,y+h,x,y,r);this.arcTo(x,y,x+w,y,r);this.closePath()});
const Mapa=(()=>{
const A=65,L=n=>String.fromCharCode(A+n);
// niveles: ancho y alto de la casilla en grados
const NIVEL=[[20,10],[2,1],[1/12,1/24],[1/120,1/240],[1/2880,1/5760]];
const lim=(v,a,b)=>Math.min(b,Math.max(a,v));
const X=lon=>(lon+180)/360,Y=lat=>{const s=Math.sin(lim(lat,-85.05,85.05)*Math.PI/180);return .5-Math.log((1+s)/(1-s))/(4*Math.PI)};
const LON=x=>x*360-180,LAT=y=>Math.atan(Math.sinh(Math.PI*(1-2*y)))*180/Math.PI;
/* Localizador de un punto con 2, 4, 6, 8 o 10 caracteres */
function loc(lat,lon,n=6){let x=(((lon+180)%360)+360)%360,y=lim(lat+90,0,179.999999),s=L(Math.floor(x/20))+L(Math.floor(y/10));
 x%=20;y%=10;if(n>2)s+=Math.floor(x/2)+""+Math.floor(y);x%=2;y%=1;if(n>4)s+=L(Math.floor(x*12+1e-9))+L(Math.floor(y*24+1e-9));
 x=(x*12)%1;y=(y*24)%1;if(n>6)s+=Math.min(9,Math.floor(x*10+1e-7))+""+Math.min(9,Math.floor(y*10+1e-7));if(n>8){x=(x*10)%1;y=(y*10)%1;s+=L(Math.min(23,Math.floor(x*24+1e-6)))+L(Math.min(23,Math.floor(y*24+1e-6)))}return s}
/* Casilla de un localizador: {lat,lon: esquina suroeste, an, al} */
function casilla(g){g=g.toUpperCase();if(!/^[A-R]{2}(\d{2}([A-X]{2}(\d{2}([A-X]{2})?)?)?)?$/.test(g))return null;const c=i=>g.charCodeAt(i)-A;
 let lon=c(0)*20-180,lat=c(1)*10-90,k=0;if(g.length>2){lon+=+g[2]*2;lat+=+g[3];k=1}if(g.length>4){lon+=c(4)/12;lat+=c(5)/24;k=2}if(g.length>6){lon+=+g[6]/120;lat+=+g[7]/240;k=3}if(g.length>8){lon+=c(8)/2880;lat+=c(9)/5760;k=4}
 return{lat,lon,an:NIVEL[k][0],al:NIVEL[k][1]}}
const centro=g=>{const c=casilla(g);return c&&[c.lat+c.al/2,c.lon+c.an/2]};
function rumbo([a,b],[c,d]){const r=Math.PI/180;a*=r;b*=r;c*=r;d*=r;const h=Math.sin((c-a)/2)**2+Math.cos(a)*Math.cos(c)*Math.sin((d-b)/2)**2;
 const g=Math.atan2(Math.sin(d-b)*Math.cos(c),Math.cos(a)*Math.sin(c)-Math.sin(a)*Math.cos(c)*Math.cos(d-b))/r;return[12742*Math.asin(Math.min(1,Math.sqrt(h))),(g+360)%360]}
const PUNTOS=_("N,NE,E,SE,S,SO,O,NO").split(",");
const grados=x=>Math.abs(x).toLocaleString(Idioma.loc,{minimumFractionDigits:3,maximumFractionDigits:3});
const dist=k=>k<10?k.toLocaleString(Idioma.loc,{maximumFractionDigits:1}):Math.round(k).toLocaleString(Idioma.loc);

let D=null,carga=null,lugares=[],paises=[],caja,cv,cx,W=0,H=0,px=1,v={x:X(-3.7),y:Y(40.4),z:5},pide=0,o={},sel=null,verGrid=true,hits=[],oscuro=false;
const esc=()=>256*2**v.z,ex=x=>(x-v.x)*esc()+W/2,ey=y=>(y-v.y)*esc()+H/2;

function lee(b){const u=new Uint8Array(b);if(String.fromCharCode(...u.subarray(0,4))!=="RCM1")throw Error(_("datos de mapa no válidos"));let p=4;
 const vi=()=>{let r=0,s=1,c;do{c=u[p++];r+=(c&127)*s;s*=128}while(c&128);return r},zz=()=>{const n=vi();return n&1?-(n+1)/2:n/2};
 const n=vi(),capas=[];for(let i=0;i<n;i++){vi();const m=vi(),P=[];for(let j=0;j<m;j++){const nivel=vi(),na=vi(),r=[];let a=9,b2=9,c=-9,d=-9;
  for(let k=0;k<na;k++){const q=vi(),f=new Float64Array(q*2);let x=0,y=0;for(let t=0;t<q;t++){x+=zz();y+=zz();const X1=X(x/2000),Y1=Y(y/2000);f[2*t]=X1;f[2*t+1]=Y1;if(X1<a)a=X1;if(X1>c)c=X1;if(Y1<b2)b2=Y1;if(Y1>d)d=Y1}r.push(f)}
  P.push({nivel,r,a,b:b2,c,d})}capas.push(P)}return capas}
async function datos(){const[m,t]=await Promise.all(["mundo.bin","lugares.txt"].map(async f=>{const r=await fetch((window.MAPA_DATOS||"/mapa/")+f);if(!r.ok)throw Error(_("faltan los datos del mapa"));return f.endsWith("bin")?r.arrayBuffer():r.text()}));
 const l=t.split("\n");paises=JSON.parse(l[0]).map(([n,a,b,k])=>({n:n[Idioma.indice],x:X(b),y:Y(a),k}));
 lugares=l.slice(1).filter(Boolean).map(s=>{const[n,a,b,h,c]=s.split("\t");return{n,lat:a/1000,lon:b/1000,x:X(b/1000),y:Y(a/1000),h:+h,c:+c}});D=lee(m)}

function traza(P,rellena,filtro,k){const s=esc(),dx=W/2-(v.x-k)*s,dy=H/2-v.y*s;cx.beginPath();
 for(const q of P){if(filtro&&!filtro(q))continue;const a=q.a*s+dx,b=q.b*s+dy,c=q.c*s+dx,d=q.d*s+dy;if(c<0||a>W||d<0||b>H||(rellena&&c-a<.7&&d-b<.7))continue;
  for(const f of q.r){let ux=1e9,uy=1e9;const n=f.length;for(let i=0;i<n;i+=2){const x=f[i]*s+dx,y=f[i+1]*s+dy;if(i===0){cx.moveTo(x,y);ux=x;uy=y}
   else if(Math.abs(x-ux)+Math.abs(y-uy)>.8||i===n-2){cx.lineTo(x,y);ux=x;uy=y}}if(rellena)cx.closePath()}}}

const col=()=>oscuro?{mar:"#0d1b22",tierra:"#1c2927",borde:"#51635f",prov:"#33433f",agua:"#142a35",rio:"#23495a",urb:"#2b3b38",v0:"#6b5a35",v1:"#4a463a",v2:"#38413e",txt:"#dfe9e6",halo:"#101a19",pais:"#90a5a0",grid:"#ff7a66"}
 :{mar:"#bcd9e4",tierra:"#f5f4ec",borde:"#8a8f98",prov:"#cfd0cf",agua:"#bcd9e4",rio:"#8fbdd0",urb:"#e4ddd2",v0:"#e2a55a",v1:"#e3cf9b",v2:"#e2ded2",txt:"#23302d",halo:"#ffffff",pais:"#6a6377",grid:"#d2331f"};

function pinta(){pide=0;if(!caja||caja.hidden)return;const c=col(),z=v.z,s=esc();cx.setTransform(px,0,0,px,0,0);cx.fillStyle=c.mar;cx.fillRect(0,0,W,H);hits=[];
 const k0=Math.floor(v.x-W/2/s),k1=Math.floor(v.x+W/2/s),K=[];for(let k=k0;k<=k1;k++)K.push(k);
 if(D){const[p50,p10,lag,urb,rio,prov,via]=D,P=z<4.6?p50:p10;cx.lineJoin="round";
  for(const k of K){traza(P,1,null,k);cx.fillStyle=c.tierra;cx.fill("evenodd");
   if(z>=6.5){cx.globalAlpha=lim((z-6.5)*1.2,0,1);traza(urb,1,null,k);cx.fillStyle=c.urb;cx.fill();cx.globalAlpha=1}
   if(z>=3){traza(lag,1,q=>q.nivel<=z-2,k);cx.fillStyle=c.agua;cx.fill()}
   if(z>=4){traza(rio,0,q=>q.nivel<=z,k);cx.strokeStyle=c.rio;cx.lineWidth=lim((z-3)*.3,.5,1.8);cx.stroke()}
   if(z>=5){traza(prov,0,null,k);cx.strokeStyle=c.prov;cx.lineWidth=1;cx.stroke()}
   for(const n of[2,1,0])if(z>=[5.3,6.6,7.6][n]){traza(via,0,q=>q.nivel===n,k);cx.strokeStyle=c["v"+n];cx.lineWidth=lim((z-4.5)*[.55,.4,.3][n],.6,[3.2,2.4,1.8][n]);cx.stroke()}
   if(k===0)o.fondo?.(cx,{v,W,H,s,ex,ey});traza(P,0,null,k);cx.strokeStyle=c.borde;cx.lineWidth=lim(z*.17,.5,1.2);cx.stroke()}
 }
 if(verGrid)cuadricula(c);if(D)rotulos(c,K);estaciones(c,K);o.capa?.(cx,(la,lo)=>[ex(X(lo)),ey(Y(la))],etiqueta);
 $m("nivel").textContent="Zoom "+z.toLocaleString(Idioma.loc,{minimumFractionDigits:1,maximumFractionDigits:1})}

function texto(t,x,y,f,color,halo){cx.font=f;cx.lineWidth=3;cx.strokeStyle=halo;cx.strokeText(t,x,y);cx.fillStyle=color;cx.fillText(t,x,y)}
function rotulos(c,K){const z=v.z,s=esc(),puestos=[],F='system-ui,"Segoe UI",Roboto,sans-serif';
 const cabe=(x,y,w,h)=>{if(x+w<0||x>W||y+h<0||y>H)return false;for(const r of puestos)if(x<r[0]+r[2]&&x+w>r[0]&&y<r[1]+r[3]&&y+h>r[1])return false;puestos.push([x,y,w,h]);return true};
 cx.textBaseline="middle";cx.textAlign="center";
 if(z<6.8)for(const p of paises)if(p.k<=z*1.15)for(const k of K){const x=ex(p.x+k),y=ey(p.y);if(x<-80||x>W+80||y<0||y>H)continue;const f=`600 ${lim(9+z*.9,11,15)}px ${F}`;cx.font=f;const w=cx.measureText(p.n).width;if(cabe(x-w/2,y-8,w,16))texto(p.n,x,y,f,c.pais,c.halo)}
 // población mínima que se rotula en cada zoom; la lista va de más a menos habitantes
 const min=z<4?4e6/2**Math.max(0,z-2):2.2e6/3.1**(z-4),cap=Math.max(0,Math.min(H,W)>0?W*H/9000:0);let n=0;
 const xa=v.x-W/2/s,xb=v.x+W/2/s,ya=v.y-H/2/s,yb=v.y+H/2/s;cx.textAlign="left";if(z>=3)for(const l of lugares){if(l.h<min&&!(l.c&&z>4.2)){if(l.h<min/50)break;continue}if(l.y<ya||l.y>yb)continue;
  for(const k of K){const lx=l.x+k;if(lx<xa||lx>xb)continue;const x=ex(lx),y=ey(l.y),t=l.h>1e6?14:l.h>1e5?13:l.h>1e4?12:11,f=`${l.h>1e6||l.c?600:400} ${t}px ${F}`;cx.font=f;const w=cx.measureText(l.n).width;
   if(cabe(x-4,y-t*.7,w+12,t*1.4)){cx.beginPath();cx.arc(x,y,l.h>1e5?2.6:1.9,0,7);cx.fillStyle=c.txt;cx.fill();texto(l.n,x+6,y,f,c.txt,c.halo);n++}}if(n>cap)break}}

function cuadricula(c){const s=esc(),porGrado=s/360;let k=0;while(k<3&&NIVEL[k+1][0]*porGrado>=(k?42:36))k++;
 const oeste=LON(v.x-W/2/s),este=LON(v.x+W/2/s),norte=LAT(Math.max(0,v.y-H/2/s)),sur=LAT(Math.min(1,v.y+H/2/s));cx.strokeStyle=c.grid;
 for(let j=0;j<=k;j++){const[a,b]=NIVEL[j];cx.globalAlpha=j===k?.55:.8;cx.lineWidth=j===k?(j?.8:1.2):j===k-1?1.8:2.4;cx.beginPath();
  const y0=lim(ey(0),0,H),y1=lim(ey(1),0,H);
  for(let i=Math.ceil((oeste+180)/a-1e-9);i*a-180<=este;i++){const x=ex(X(i*a-180));cx.moveTo(x,y0);cx.lineTo(x,y1)}
  for(let i=Math.max(0,Math.ceil((sur+90)/b-1e-9));i*b-90<=norte&&i*b<=180;i++){const y=ey(Y(i*b-90));cx.moveTo(0,y);cx.lineTo(W,y)}cx.stroke()}
 const nombra=(k,t,alfa,esquina)=>{const[a,b]=NIVEL[k],an=a*porGrado,corto=k>1&&t*(2+2*k)*.64>an-6;cx.font=`700 ${t}px ui-monospace,Menlo,Consolas,monospace`;cx.globalAlpha=alfa;cx.lineWidth=2.5;cx.strokeStyle=c.halo;cx.fillStyle=c.grid;
  cx.textAlign=esquina?"left":"center";cx.textBaseline=esquina?"top":"middle";
  for(let i=Math.floor((oeste+180)/a);i*a-180<este;i++)for(let j=Math.max(0,Math.floor((sur+90)/b));j*b-90<norte&&j*b<180;j++){
   const y0=ey(Y(j*b-90+b)),y1=ey(Y(j*b-90));if(y1-y0<t)continue;let g=loc(j*b-90+b/2,i*a-180+a/2,2+2*k);if(corto)g=g.slice(-2);
   const x=ex(X(i*a-180+(esquina?0:a/2)))+(esquina?3:0),y=esquina?y0+3:(y0+y1)/2;cx.strokeText(g,x,y);cx.fillText(g,x,y)}};
 const an=NIVEL[k][0]*porGrado;
 if(k>1){nombra(k-1,lim(NIVEL[k-1][0]*porGrado/9,22,64),.28);nombra(k,lim(an/6.5,10,15),.8,true)}
 else nombra(k,lim(an/(k?4.4:3.2),10,k?17:30),.75);cx.globalAlpha=1}

function cuadro(g,k,relleno,linea,grosor){const q=casilla(g);if(!q)return;const x=ex(X(q.lon)+k),y=ey(Y(q.lat+q.al)),w=ex(X(q.lon+q.an)+k)-x,h=ey(Y(q.lat))-y;if(x>W||x+w<0||y>H||y+h<0)return;if(relleno){cx.fillStyle=relleno;cx.fillRect(x,y,w,h)}if(linea){cx.strokeStyle=linea;cx.lineWidth=grosor;cx.strokeRect(x,y,w,h)}}
function estaciones(c,K){const yo=o.zona&&centro(o.zona),lista=[...(o.estaciones||[])].sort((a,b)=>ORD[a.clase]-ORD[b.clase]),est=getComputedStyle(document.body),ac=est.getPropertyValue("--acento").trim(),le=est.getPropertyValue("--lejos").trim(),color=e=>({directa:ac,indirecta:le})[e.clase]||(oscuro?"#7d8d89":"#77827f"),sitio=new Map(lista.map(e=>[e.nombre,centro(e.zona)]));
 const cuadros=new Set(lista.filter(e=>e.clase==="directa").map(e=>e.zona.slice(0,4)));for(const k of K){for(const g of cuadros)cuadro(g,k,oscuro?"#4fb8ab2e":"#126a6326");if(sel)cuadro(sel,k,oscuro?"#ffffff22":"#00000014",c.txt,2)}
 const pila={};
 for(const k of K){const raya=(a,b,co,trazo)=>{cx.beginPath();cx.moveTo(ex(X(a[1])+k),ey(Y(a[0])));cx.lineTo(ex(X(b[1])+k),ey(Y(b[0])));cx.setLineDash(trazo);cx.strokeStyle=co;cx.globalAlpha=.6;cx.lineWidth=1.6;cx.stroke();cx.setLineDash([]);cx.globalAlpha=1};
  for(const e of lista){const p=sitio.get(e.nombre);if(yo&&e.clase==="directa")raya(yo,p,ac,[]);if(e.clase==="indirecta")for(const[w]of e.vias)if(sitio.has(w))raya(sitio.get(w),p,le,[6,5])}
  for(const e of lista){const[la,lo]=centro(e.zona),x=ex(X(lo)+k),p=e.zona+k,y=ey(Y(la))+(pila[p]=(pila[p]??-1)+1)*22;if(x<-90||x>W+90||y<-20||y>H+20)continue;const co=color(e);
   cx.beginPath();if(e.clase==="indirecta"){cx.moveTo(x,y-9);cx.lineTo(x+9,y);cx.lineTo(x,y+9);cx.lineTo(x-9,y);cx.closePath()}else cx.arc(x,y,e.clase==="sin"?5:7,0,7);cx.fillStyle=e.zona.length<6?c.halo:co;cx.fill();cx.lineWidth=2.5;cx.strokeStyle=e.zona.length<6?co:c.halo;cx.stroke();etiqueta(e.nombre,x+11,y,co,oscuro?"#0c1513":"#fff");hits.push([x-10,y-11,cx.measureText(e.nombre).width+34,22,e])}
  if(yo){const x=ex(X(yo[1])+k),y=ey(Y(yo[0]));cx.beginPath();for(let i=0;i<10;i++){const r=i%2?4.5:11,a=-Math.PI/2+i*Math.PI/5;cx.lineTo(x+r*Math.cos(a),y+r*Math.sin(a))}cx.closePath();cx.lineWidth=3;cx.strokeStyle=c.halo;cx.stroke();cx.fillStyle="#d9480f";cx.fill();if(!lista.some(e=>e.zona===o.zona))etiqueta(o.yo||_("Tú"),x+13,y,"#b93c0b","#fff")}}}
function etiqueta(t,x,y,fondo,tinta){cx.font="600 12px ui-monospace,Menlo,Consolas,monospace";cx.textAlign="left";cx.textBaseline="middle";const w=cx.measureText(t).width;cx.fillStyle=fondo;cx.beginPath();cx.roundRect(x,y-9,w+10,18,5);cx.fill();cx.fillStyle=tinta;cx.fillText(t,x+5,y+.5)}

const ORD={sin:0,indirecta:1,directa:2};
function leyenda(){const l=$m("ley"),e=o.estaciones||[],n=c=>e.filter(x=>x.clase===c).length,f=[];
 const p=(svg,t)=>{const x=document.createElement("p");x.innerHTML=svg?`<svg viewBox="0 0 26 14">${svg}</svg>`:"";x.append(t);f.push(x)};
 if(n("directa"))p('<path d="M0 7h26" stroke="var(--acento)" stroke-width="1.6"/><circle cx="13" cy="7" r="5" fill="var(--acento)"/>',_("Directa: {n}",{n:n("directa")}));
 if(n("indirecta"))p('<path d="M0 7h26" stroke="var(--lejos)" stroke-width="1.6" stroke-dasharray="4 3"/><path d="M13 1l6 6-6 6-6-6z" fill="var(--lejos)"/>',_("Indirecta: {n}",{n:n("indirecta")}));
 if(n("sin"))p('<circle cx="13" cy="7" r="4" fill="#808b88"/>',_("Sin conexión ahora: {n}",{n:n("sin")}));
 if(o.sinzona)p("",_("{n} sin zona conocida",{n:o.sinzona}));l.replaceChildren(...f);l.hidden=!f.length||!!o.elige||!$m("ficha").hidden&&W<620}
const repinta=()=>{if(!pide)pide=requestAnimationFrame(pinta)};
function ajusta(){v.z=lim(v.z,Math.log2(Math.max(W/2,H)/256),15);v.x-=Math.floor(v.x);const h=H/2/esc();v.y=h>=.5?.5:lim(v.y,h,1-h);repinta()}
function zoom(d,x=W/2,y=H/2){const a=v.x+(x-W/2)/esc(),b=v.y+(y-H/2)/esc();v.z+=d;v.z=lim(v.z,Math.log2(Math.max(W/2,H)/256),15);v.x=a-(x-W/2)/esc();v.y=b-(y-H/2)/esc();ajusta()}
function va(lat,lon,z){v={x:X(lon),y:Y(lat),z};ajusta()}
function encuadra(P,der=0,aba=0){if(!P.length)return;const xs=P.map(p=>X(p[1])),ys=P.map(p=>Y(p[0])),a=Math.min(...xs),b=Math.max(...xs),c=Math.min(...ys),d=Math.max(...ys);v.x=(a+b)/2;v.y=(c+d)/2;v.z=Math.min(10,Math.log2(Math.min((W-der)*.7/Math.max(b-a,1e-9),(H-aba)*.6/Math.max(d-c,1e-9))/256));v.x+=der/2/esc();v.y+=aba/2/esc();ajusta()}
function tamano(){if(!caja||caja.hidden)return;px=devicePixelRatio||1;W=caja.clientWidth;H=caja.clientHeight;cv.width=W*px;cv.height=H*px;ajusta()}

const $m=n=>caja.querySelector(`[data-m=${n}]`);
function cerca(lat,lon){let b=null,m=1e9;const q=Math.cos(lat*Math.PI/180);for(const l of lugares){const d=(l.lat-lat)**2+((l.lon-lon)*q)**2;if(d<m){m=d;b=l}}return b&&Math.sqrt(m)*111<60?b:null}
function ficha(g,e){sel=e?null:g;const f=$m("ficha"),p=centro(g),yo=o.zona&&centro(o.zona),t=(c,x)=>{const n=document.createElement("p");if(c)n.className=c;n.textContent=x;return n},bot=(x,fn,c)=>{const b=document.createElement("button");b.textContent=x;if(c)b.className=c;b.onclick=fn;return b};
 f.replaceChildren(t("ind m-g",e?e.nombre:g));if(e?.nota)f.append(t("",e.nota));if(e)f.append(t("",g.length<6?_("Zona {z} (aproximada)",{z:g}):_("Zona {z}",{z:g})));
 const l=cerca(...p);if(l&&g.length>4)f.append(t("",e?_("Cerca de {l}",{l:l.n}):_("Casilla cerca de {l}",{l:l.n})));
 if(yo&&g!==o.zona){const[k,r]=rumbo(yo,p);f.append(t("",_("A {d} km, rumbo {r}",{d:dist(k),r:`${Math.round(r)}° ${PUNTOS[Math.round(r/45)%8]}`})))}else if(g===o.zona)f.append(t("",_("Es tu zona")));
 for(const x of e?.detalle||[])f.append(t("",x));const d=document.createElement("div");d.className="m-b";
 if(e)d.append(bot(_("Abrir conversación"),()=>{cierra();o.abre(e.nombre)},"fuerte"));else if(g.length>=6&&g.slice(0,6)!==o.zona)d.append(bot(o.elige?_("Elegir esta zona"):_("Usar como mi zona"),()=>{const z=g.slice(0,6);if(o.elige){cierra();o.elige(z)}else{o.pon(z);o.zona=z;ficha(z)}},"fuerte"));
 if(o.ir&&g.length>=8)d.append(bot(_("Ir con la brújula"),()=>{cierra();o.ir(g,e?.nombre)}));
 d.append(bot(_("Cerrar"),()=>{sel=null;f.hidden=true;leyenda();repinta()}));f.append(d);f.hidden=false;leyenda();repinta()}
function toca(x,y){{const b=v.y+(y-H/2)/esc();if(b>=0&&b<=1&&o.toque?.(LAT(b),LON(v.x+(x-W/2)/esc())))return}for(const h of[...hits].reverse())if(x>=h[0]&&x<=h[0]+h[2]&&y>=h[1]&&y<=h[1]+h[3])return ficha(h[4].zona,h[4]);
 const b=v.y+(y-H/2)/esc();if(b<0||b>1)return;ficha(loc(LAT(b),LON(v.x+(x-W/2)/esc()),v.z>=12.2?8:6))}
const plano=s=>s.normalize("NFD").replace(/[\u0300-\u036f]/g,"").toLowerCase();
function busca(ir){const t=$m("busca").value.trim(),r=$m("res"),out=[];r.replaceChildren();if(!t){r.hidden=true;return}
 const c=casilla(t);if(c)out.push([t.toUpperCase(),_("Localizador"),()=>{const g=t.toUpperCase();va(c.lat+c.al/2,c.lon+c.an/2,[3.5,7.2,11.6,14.6,15][g.length/2-1]);if(g.length>=6)ficha(g);else{sel=g;repinta()}}]);
 const q=plano(t);for(const e of o.estaciones||[])if(plano(e.nombre+" "+(e.nota||"")).includes(q))out.push([e.nombre,_("Estación"),()=>{const p=centro(e.zona);va(p[0],p[1],9);ficha(e.zona,e)}]);
 if(q.length>1){const ini=[],med=[];for(const l of lugares){const n=l.p??=plano(l.n);if(n.startsWith(q))ini.push(l);else if(med.length<6&&n.includes(q))med.push(l);if(ini.length>7)break}
  for(const l of[...ini,...med].slice(0,8)){const g=loc(l.lat,l.lon);out.push([l.n,g,()=>{va(l.lat,l.lon,10.5);ficha(g)}])}}
 for(const[a,b,f]of out.slice(0,9)){const n=document.createElement("button"),s=document.createElement("span");n.type="button";n.textContent=a;s.textContent=b;n.append(s);n.onclick=()=>{r.hidden=true;$m("busca").value="";f()};r.append(n)}
 if(!out.length){const n=document.createElement("p");n.textContent=_("Sin resultados");r.append(n)}r.hidden=false;if(ir&&out.length)r.firstChild.click()}

function monta(){caja=document.createElement("div");caja.id="mapa";caja.hidden=true;caja.setAttribute("role","dialog");caja.setAttribute("aria-label",_("Mapa de localizadores"));
 caja.innerHTML=`<canvas tabindex="0" aria-label="Mapa. Flechas para moverse, más y menos para acercar"></canvas>
 <div class="m-sup"><div class="m-bus"><input data-m="busca" type="search" placeholder="Localizador, estación o lugar" aria-label="Buscar localizador, estación o lugar" autocomplete="off" spellcheck="false"><div data-m="res" hidden></div></div><button data-m="cierra" class="m-bt">Cerrar mapa</button></div>
 <div class="m-izq"><button data-m="mas" aria-label="Acercar">+</button><button data-m="menos" aria-label="Alejar">−</button><button data-m="mundo">Mundo</button><button data-m="yo">Mi zona</button><button data-m="est">Estaciones</button><button data-m="grid" aria-pressed="true">Cuadrícula</button><button data-m="llena">Pantalla completa</button></div>
 <div data-m="ley" class="m-ley" hidden></div><div data-m="ficha" class="m-ficha" hidden></div><div class="m-pie"><span data-m="cur"></span><span data-m="nivel"></span><span>Natural Earth · GeoNames</span></div><p data-m="esp" class="m-esp">Cargando el mapa…</p>`;Idioma.html(caja);
 document.body.append(caja);cv=caja.querySelector("canvas");cx=cv.getContext("2d");
 $m("mas").onclick=()=>zoom(1);$m("menos").onclick=()=>zoom(-1);$m("mundo").onclick=()=>{v={x:.5,y:.45,z:0};ajusta()};$m("cierra").onclick=cierra;
 $m("yo").onclick=()=>{const p=o.zona&&centro(o.zona);if(p)va(p[0],p[1],9.5)};$m("est").onclick=()=>encuadra([...(o.estaciones||[]).map(e=>centro(e.zona)),...(o.zona?[centro(o.zona)]:[])]);
 $m("grid").onclick=()=>{verGrid=!verGrid;$m("grid").setAttribute("aria-pressed",verGrid);repinta()};
 $m("llena").onclick=()=>document.fullscreenElement?document.exitFullscreen():caja.requestFullscreen().catch(()=>{});
 document.addEventListener("fullscreenchange",()=>{$m("llena").textContent=document.fullscreenElement?_("Salir de pantalla completa"):_("Pantalla completa");tamano()});
 if(!document.fullscreenEnabled)$m("llena").hidden=true;
 $m("busca").oninput=()=>busca();$m("busca").onkeydown=e=>{if(e.key==="Enter")busca(true)};
 const D2=new Map();let mov=0,pin=0;
 let agarrado=null;const aqui=e=>[LAT(lim(v.y+(e.offsetY-H/2)/esc(),0,1)),((LON(v.x+(e.offsetX-W/2)/esc())+540)%360+360)%360-180];
 cv.onpointerdown=e=>{if(e.button)return;agarrado=!D2.size&&o.agarra?.(e.offsetX,e.offsetY,(la,lo)=>[ex(X(lo)),ey(Y(la))])||null;cv.setPointerCapture(e.pointerId);D2.set(e.pointerId,[e.offsetX,e.offsetY]);if(D2.size===1)mov=0;pin=0;$m("res").hidden=true;caja.querySelector(".m-menu")?.remove();cv.focus({preventScroll:true})};
 cv.onpointermove=e=>{const lat=LAT(lim(v.y+(e.offsetY-H/2)/esc(),0,1)),lon=((LON(v.x+(e.offsetX-W/2)/esc())+540)%360+360)%360-180;$m("cur").textContent=`${loc(lat,lon,v.z>=12.2?8:6)}  ${grados(lat)}° ${PUNTOS[lat<0?4:0]}, ${grados(lon)}° ${PUNTOS[lon<0?6:2]}`;
  const a=D2.get(e.pointerId);if(!a){cv.style.cursor=o.agarra?.(e.offsetX,e.offsetY,(la,lo)=>[ex(X(lo)),ey(Y(la))])?"move":"";return}const n=[e.offsetX,e.offsetY];if(D2.size===1){mov+=Math.abs(n[0]-a[0])+Math.abs(n[1]-a[1]);if(mov>4&&agarrado)agarrado.mueve(...aqui(e));else if(mov>4){v.x-=(n[0]-a[0])/esc();v.y-=(n[1]-a[1])/esc();ajusta()}}D2.set(e.pointerId,n);
  if(D2.size===2){agarrado=null;mov=99;const[p,q]=[...D2.values()],d=Math.hypot(p[0]-q[0],p[1]-q[1]);if(pin)zoom(Math.log2(d/pin),(p[0]+q[0])/2,(p[1]+q[1])/2);pin=d}};
 cv.onpointerup=e=>{if(!D2.has(e.pointerId))return;if(agarrado&&mov>4)agarrado.suelta(...aqui(e));agarrado=null;if(D2.size===1&&mov<=4)toca(e.offsetX,e.offsetY);D2.delete(e.pointerId);pin=0};cv.oncontextmenu=e=>{e.preventDefault();D2.clear();pin=0;agarrado=null;menuSitio(e.offsetX,e.offsetY,aqui(e))};
 cv.onpointercancel=e=>{agarrado=null;D2.delete(e.pointerId);pin=0};
 cv.ondblclick=e=>zoom(1,e.offsetX,e.offsetY);cv.addEventListener("wheel",e=>{e.preventDefault();zoom(lim(-e.deltaY*(e.deltaMode?.06:.0025),-1,1),e.offsetX,e.offsetY)},{passive:false});
 cv.onkeydown=e=>{const p=80/esc(),k={ArrowLeft:()=>v.x-=p,ArrowRight:()=>v.x+=p,ArrowUp:()=>v.y-=p,ArrowDown:()=>v.y+=p,"+":()=>zoom(.5),"=":()=>zoom(.5),"-":()=>zoom(-.5)}[e.key];if(k){e.preventDefault();k();ajusta()}};
 caja.addEventListener("keydown",e=>{if(e.key==="Escape"&&!document.fullscreenElement){e.stopPropagation();if(!$m("res").hidden)$m("res").hidden=true;else cierra()}});
 new ResizeObserver(tamano).observe(caja);oscuro=Tema.oscuro();addEventListener("tema",()=>{oscuro=Tema.oscuro();repinta()})}
/* botón derecho, o pulsación larga: copiar la posición de ese sitio */
function menuSitio(x,y,[la,lo]){caja.querySelector(".m-menu")?.remove();const m=document.createElement("div");m.className="m-menu";m.setAttribute("role","menu");
 for(const[n,t]of[[_("Copiar GPS"),la.toFixed(5)+", "+lo.toFixed(5)],[_("Copiar localizador"),loc(la,lo,10)]]){const b=document.createElement("button"),s=document.createElement("span");b.type="button";b.setAttribute("role","menuitem");s.textContent=t;b.append(n,s);b.onclick=async()=>{b.disabled=true;try{o.copia?o.copia(t):await navigator.clipboard.writeText(t)}catch{const a=document.createElement("textarea");a.value=t;caja.append(a);a.select();document.execCommand("copy");a.remove()}s.textContent=_("Copiado");setTimeout(()=>m.remove(),700)};m.append(b)}
 m.onkeydown=e=>{const b=[...m.children],i=b.indexOf(document.activeElement);if(e.key==="Escape"){e.stopPropagation();m.remove();cv.focus()}else if(e.key==="ArrowDown"||e.key==="ArrowUp"){e.preventDefault();b[1-i].focus()}};
 caja.append(m);m.style.left=Math.max(4,Math.min(x,W-m.offsetWidth-6))+"px";m.style.top=Math.max(4,Math.min(y,H-m.offsetHeight-6))+"px";m.firstChild.focus()}
let antes;
function cierra(){caja.querySelector(".m-menu")?.remove();o.alCerrar?.();if(document.fullscreenElement)document.exitFullscreen();caja.hidden=true;antes?.focus?.()}
/* op: yo, zona, estaciones [{nombre,nota,zona,clase: directa|indirecta|sin,vias,detalle}], ver: nombre, abre(nombre), pon(zona), elige(zona) */
async function abre(op){const primera=!caja;if(primera)monta();antes=document.activeElement;o=op;sel=null;$m("ficha").hidden=true;caja.hidden=false;tamano();leyenda();
 const p=o.zona&&centro(o.zona);if(primera&&p)va(p[0],p[1],7.4);else if(o.elige&&p)va(p[0],p[1],10.5);const ve=o.ver&&(o.estaciones||[]).find(e=>e.nombre===o.ver);if(ve){const q=centro(ve.zona);va(q[0],q[1],ve.zona.length>6?14:9)}cv.focus({preventScroll:true});
 if(!D){try{await(carga??=datos());$m("esp").hidden=true}catch(e){carga=null;$m("esp").textContent=_("No se pudo cargar el mapa: {e}",{e:e.message})}}if(ve)ficha(ve.zona,ve);repinta()}
/* op, además: agarra(x,y,xy) devuelve {mueve(lat,lon), suelta(lat,lon)} si hay algo que arrastrar; copia(texto); fondo(cx,vista) y capa(cx,xy,etiqueta) dibujan debajo y encima; toque(lat,lon) se queda el toque si devuelve algo; ir(zona,nombre) */
return{abre,cierra,repinta,esquinas:()=>[[LAT(Math.max(0,v.y-H/2/esc())),LON(v.x-W/2/esc())],[LAT(Math.min(1,v.y+H/2/esc())),LON(v.x+W/2/esc())]],caja:()=>caja,encuadra,abierto:()=>!!caja&&!caja.hidden,listo:()=>D?lugares.length:0,actualiza:x=>{if(caja&&!caja.hidden){Object.assign(o,x);leyenda();repinta()}},loc,casilla,centro,rumbo,_v:()=>v,_va:va}})();
