/* Un sitio al que ir, mandado por radio: «🧭 A IN80DK50NA 1243M ANT 5M». Es el mismo archivo en RadioChat y en RadioChat para Android. */
"use strict";
const Punto=(()=>{const RE=/^🧭 ([AB]) ([A-R]{2}\d\d[A-X]{2}\d\d[A-X]{2})(?: (\d{1,4})M)?(?: ANT (\d{1,3})M)?$/;
return{lee(t){const x=RE.exec(t);return x&&{letra:x[1],zona:x[2],alt:x[3]&&+x[3],ant:x[4]&&+x[4]}},
 escribe:(l,zona,alt,ant)=>`🧭 ${l} ${zona}`+(alt!=null?` ${Math.round(alt)}M`:"")+(ant?` ANT ${Math.round(ant)}M`:""),
 titulo:p=>_("Ir al punto {l}",{l:p.letra}),
 detalle:p=>[p.alt!=null?_("terreno a {n} m",{n:p.alt}):"",p.ant?_("antena a {n} m del suelo",{n:p.ant}):""].filter(Boolean).join(" · ")}})();
