"""¿Están todos los textos de la app en todos los idiomas? Con --lista, dice los que faltan."""
import json, pathlib, re, sys
R = pathlib.Path(__file__).resolve().parent.parent; W = R / "app/src/main/assets/web"; J = R / "app/src/main/java"
T = json.loads((W / "textos.js").read_text("utf8").removeprefix("const TEXTOS=").rstrip(";\n")) if (W / "textos.js").exists() else {}
html = (W / "index.html").read_text("utf8"); cuerpo = re.sub(r"<(script|style|svg).*?</\1>", "", html[html.index("<body>"):], flags=re.S); js = (W / "app.js").read_text("utf8"); mapa = (W / "mapa.js").read_text("utf8")
plantilla = mapa[mapa.index("caja.innerHTML=`"):mapa.index("`;Idioma.html")]; js += "".join((W / f).read_text("utf8") for f in ("guia.js", "mandos.js", "ordenes.js", "punto.js", "brujula.js", "buscador.js")) + mapa; cuerpo += plantilla[len("caja.innerHTML=`"):]
usa = {x.strip() for x in re.findall(r">([^<>]+)<", cuerpo) if re.search(r"[a-zA-Z]{3}", x)} | set(re.findall(r'(?:placeholder|aria-label)="([^"]+)"', cuerpo))
usa |= {x for x in re.findall(r'_\("([^"]+)"', js)} | {"1 intermediario", "{n} intermediarios"}
for f in J.rglob("*.java"): t = f.read_text("utf8"); usa |= set(re.findall(r'new Aviso\("([^"]+)"', t)) | set(re.findall(r'error = (?:r == null \? )?"([^"]+)"', t))
usa = {x for x in usa if "innerHTML" not in x}
usa -= {"RadioChat", "Español", "English", "Français", "Italiano", "Deutsch", "Radio", "Chats", "30XYZ123", "IN80DK", "@MADRID @SIERRA", "Rattlegram", "Natural Earth · GeoNames"}
mal = 0
for i in ("en", "fr", "it", "de"):
    d = T.get(i, {}); faltan, sobran = usa - d.keys(), d.keys() - usa; mal += len(faltan) + len(sobran)
    mal += (raros := [k for k in d if set(re.findall(r"\{\w\}", k)) != set(re.findall(r"\{\w\}", d[k]))]) != []
    print(i, len(d), "faltan", len(faltan), "sobran", len(sobran), sorted(sobran)[:5], raros)
if "--lista" in sys.argv: print("\n".join(sorted(usa - T.get("en", {}).keys())))
print("FALLA" if mal else "TODO BIEN"); sys.exit(bool(mal))
