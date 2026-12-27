/* Dibuja un código QR con la clave del mando a distancia. Es el mismo archivo en RadioChat y en RadioChat para Android.
   Solo hace lo que hace falta: versión 4 (33 × 33), corrección M, hasta 62 caracteres sin acentos. */
"use strict";
const QR=(()=>{
const N=33,EXP=[],LOG=[];for(let i=0,x=1;i<255;i++){EXP[i]=x;LOG[x]=i;x=x<<1^(x>127?285:0)}
const por=(a,b)=>a&&b?EXP[(LOG[a]+LOG[b])%255]:0;
function correccion(d,n){let g=[1];for(let i=0;i<n;i++){const h=[...g,0];g.forEach((c,k)=>h[k+1]^=por(c,EXP[i]));g=h}
 const r=[...d,...Array(n).fill(0)];for(let i=0;i<d.length;i++){const c=r[i];if(c)g.forEach((x,k)=>r[i+k]^=por(x,c))}return r.slice(d.length)}
const MASCARA=[(f,c)=>(f+c)%2,(f,c)=>f%2,(f,c)=>c%3,(f,c)=>(f+c)%3,(f,c)=>((f>>1)+(c/3|0))%2,(f,c)=>f*c%2+f*c%3,(f,c)=>(f*c%2+f*c%3)%2,(f,c)=>((f+c)%2+f*c%3)%2];
/* cuadros oscuros, como matriz de filas */
function matriz(t){if(t.length>62)throw Error("QR: demasiado largo");
 let b="0100"+t.length.toString(2).padStart(8,"0")+[...t].map(c=>c.charCodeAt(0).toString(2).padStart(8,"0")).join("")+"0000";b=b.slice(0,512);while(b.length%8)b+="0";
 const d=b.match(/.{8}/g).map(x=>parseInt(x,2));for(let i=0;d.length<64;i++)d.push(i%2?17:236);
 const A=d.slice(0,32),B=d.slice(32),a=correccion(A,18),z=correccion(B,18),v=[];for(let i=0;i<32;i++)v.push(A[i],B[i]);for(let i=0;i<18;i++)v.push(a[i],z[i]);
 const bits=v.map(x=>x.toString(2).padStart(8,"0")).join("")+"0000000",m=[...Array(N)].map(()=>Array(N).fill(0)),fijo=m.map(f=>f.slice()),pon=(f,c,x)=>{if(f>=0&&c>=0&&f<N&&c<N){m[f][c]=x?1:0;fijo[f][c]=1}};
 for(let i=0;i<N;i++){pon(6,i,!(i%2));pon(i,6,!(i%2))}
 for(const[f,c]of[[3,3],[3,N-4],[N-4,3]])for(let y=-4;y<5;y++)for(let x=-4;x<5;x++){const r=Math.max(Math.abs(x),Math.abs(y));pon(f+y,c+x,r!==2&&r!==4)}
 for(let y=-2;y<3;y++)for(let x=-2;x<3;x++)pon(26+y,26+x,Math.max(Math.abs(x),Math.abs(y))!==1);
 const formato=(k,m0=m)=>{let r=k;for(let i=0;i<10;i++)r=r<<1^(r>>9)*1335;const q=(k<<10|r)^21522,s=i=>q>>i&1,p=(f,c,x)=>{m0[f][c]=x;fijo[f][c]=1};
  for(let i=0;i<6;i++)p(i,8,s(i));p(7,8,s(6));p(8,8,s(7));p(8,7,s(8));for(let i=9;i<15;i++)p(8,14-i,s(i));for(let i=0;i<8;i++)p(8,N-1-i,s(i));for(let i=8;i<15;i++)p(N-15+i,8,s(i));p(N-8,8,1)};
 formato(0);let n=0;for(let c=N-1;c>0;c-=2){if(c===6)c=5;for(let k=0;k<N;k++)for(const x of[c,c-1]){const f=(c+1)&2?k:N-1-k;if(!fijo[f][x])m[f][x]=+bits[n++]}}
 let mejor,puntos=1e9;MASCARA.forEach((g,k)=>{const q=m.map((r,f)=>r.map((x,c)=>fijo[f][c]?x:x^(g(f,c)?0:1)));formato(k,q);const p=pena(q);if(p<puntos){puntos=p;mejor=q}});return mejor}
/* cuanto menos se parezca a los dibujos fijos, mejor se lee */
function pena(q){let p=0,n=0;for(const v of[q,q[0].map((_,c)=>q.map(f=>f[c]))])for(const f of v){const s=f.join("");for(const x of s.match(/0{5,}|1{5,}/g)||[])p+=x.length-2;for(let i=0;i<=N-11;i++){const x=s.substr(i,11);if(x==="10111010000"||x==="00001011101")p+=40}}
 for(let f=0;f<N;f++)for(let c=0;c<N;c++){n+=q[f][c];if(f&&c&&q[f][c]===q[f-1][c]&&q[f][c]===q[f][c-1]&&q[f][c]===q[f-1][c-1])p+=3}return p+Math.floor(Math.abs(n/N/N-.5)*20)*10}
/* siempre negro sobre blanco, también con el tema oscuro: muchas cámaras no leen lo contrario */
function dibuja(t){const l=N+8,s=document.createElementNS("http://www.w3.org/2000/svg","svg");s.setAttribute("viewBox",`0 0 ${l} ${l}`);s.setAttribute("role","img");s.setAttribute("class","qr");s.setAttribute("shape-rendering","crispEdges");
 s.innerHTML=`<path fill="#fff" d="M0 0h${l}v${l}H0z"/><path d="${matriz(t).map((f,y)=>f.map((x,c)=>x?`M${c+4} ${y+4}h1v1h-1z`:"").join("")).join("")}"/>`;return s}
return{matriz,dibuja}})();
if(typeof module!=="undefined")module.exports=QR;
