"""El núcleo de Android contra RadioChat para ordenador, con audio simulado y VOX. Uso: prueba_interop.py CARPETA_DE_RADIOCHAT"""
import asyncio, json, os, pathlib, sys, tempfile, time
import numpy as np
AQUI = pathlib.Path(__file__).resolve().parent.parent; sys.path.insert(0, sys.argv[1])
from nucleo.audio import CanalSimulado, Diezmador
from nucleo.estacion import Estacion, valida_config
MAL, K = [], "ABCDEFGH23456789"
def ok(que, bien, *x):
    print("OK  " if bien else "MAL ", que, *x, flush=True); MAL.append(que) if not bien else None
async def hasta(f, s):
    t = time.time()
    while time.time() - t < s:
        r = f()
        if r: return r
        await asyncio.sleep(.1)
class Android:
    async def nace(s, punto, nombre, **k):
        s.m, s.ct = {}, []; s.punto = punto; listo = asyncio.get_running_loop().create_future()
        async def llega(r, w): listo.set_result((r, w))
        srv = await asyncio.start_server(llega, "127.0.0.1", 0)
        kv = [str(x) for p in dict(nombre=nombre, zona="IN80DK", anuncio=0, **k).items() for x in p]
        s.p = await asyncio.create_subprocess_exec("java", "-Dfile.encoding=UTF-8", "-Dstdout.encoding=UTF-8", f"-Djava.library.path={AQUI}/construye", "-cp", f"{AQUI}/construye/pc", "org.radiochat.android.nucleo.PorAudio",
            str(srv.sockets[0].getsockname()[1]), *kv, stdin=-1, stdout=-1, limit=2 ** 24, env={k: v for k, v in os.environ.items() if "JAVA" not in k})
        s.r, s.w = await listo; asyncio.create_task(s.lee()); asyncio.create_task(s.emite())
        def entra(x):
            y = (np.clip(x, -1, 1) * 32767).astype(">i2"); s.w.write(len(y).to_bytes(4, "big") + y.tobytes())
        await punto.abre(entra); return s
    async def emite(s):
        while True:
            try: n = int.from_bytes(await s.r.readexactly(4), "big")
            except asyncio.IncompleteReadError: return
            x = np.frombuffer(await s.r.readexactly(2 * n), ">i2").astype("f4") / 32768
            await s.punto.emite(Diezmador()(np.pad(x, (0, -n % 4)))); s.w.write(bytes(4))
    async def lee(s):
        while l := await s.p.stdout.readline():
            d = json.loads(l)
            if d["t"] == "mensaje": s.m[d["m"]["n"]] = d["m"]
            elif d["t"] == "contactos": s.ct = d["v"]
    def di(s, *v): s.p.stdin.write(("\t".join(v) + "\n").encode())
    def msj(s, **k): return [m for m in s.m.values() if all(m[a] == b for a, b in k.items())]
def msj(e, q="1=1"): return [dict(f) for f in e.bd.execute(f"select * from mensajes where {q} order by n")]
async def main():
    async def pc(punto, n, **k):
        e = Estacion(tempfile.mkdtemp(), lambda d: None, punto); e.cfg = valida_config(dict(indicativo=n, red="rattlegram", anuncio_min=0, localizador="IN80DK", simulado=1, previo_ms=600, info="Soy el PC", modos={"rattlegram": k})); await e.arranca(); return e
    for quien, rep in (("ordenador", "pc"), ("Android", "an")):
        c = CanalSimulado(20, vox=1.2); r = await pc(c.punto(), "30RPT1", repetidor=1) if rep == "pc" else await Android().nace(c.punto(), "30RPT1", repetidor=1, mando=K)
        a = await Android().nace(c.punto(), "30AND1", info="Soy el móvil"); p = await pc(c.punto(), "30PC1")
        c.enlaces[1][2] = c.enlaces[2][1] = None              # el móvil y el ordenador solo oyen al repetidor
        an = (lambda x: x.di("anuncia") if isinstance(x, Android) else x.anunciate()); await asyncio.sleep(1)
        for x in (a, p, r): an(x); await asyncio.sleep(5)
        ok(f"repetidor en {quien}: el móvil sabe llegar al PC", any(k["i"] == "30PC1" and k.get("via") == "30RPT1" for k in a.ct), [(k["i"], k.get("via")) for k in a.ct]); ok("y el PC al móvil", "30AND1" in p.modos["rattlegram"]._alcance())
        t = time.time(); a.di("manda", "30PC1", "desde el móvil ✓ 😀"); m = await hasta(lambda: msj(p, "mio=0 and tipo='msg'"), 40); ok("móvil → PC", m and m[0]["texto"] == "desde el móvil ✓ 😀" and m[0]["autor"] == "30AND1", f"{time.time() - t:.0f} s"); ok("✓✓", await hasta(lambda: a.msj(estado="entregado"), 40), f"{time.time() - t:.0f} s")
        t = time.time(); p.manda("30AND1", "desde el PC"); ok("PC → móvil", await hasta(lambda: a.msj(texto="desde el PC", autor="30PC1", via="30RPT1"), 40)); ok("✓✓", await hasta(lambda: msj(p, "mio=1 and estado='entregado'"), 40), f"{time.time() - t:.0f} s")
        a.di("manda", "TODOS", "hola a todos"); ok("para todos, repetido", await hasta(lambda: msj(p, "otro='TODOS' and autor='30AND1'"), 25))
        await asyncio.sleep(5); p.manda("TODOS", "y yo también"); ok("y al revés", await hasta(lambda: a.msj(otro="TODOS", autor="30PC1"), 25))
        await asyncio.sleep(5); a.di("manda", "30PC1", "INFO?"); ok("INFO?", await hasta(lambda: a.msj(texto="INFO: Soy el PC"), 60))
        await asyncio.sleep(5)
        if rep == "pc":
            r.mando._pon(mando=K); a.di("llave", "30RPT1", K); a.di("ordena", "30RPT1", "RPT OFF 8H"); ok("mando: el móvil apaga el del ordenador", await hasta(lambda: [m for m in a.m.values() if m["auto"] and not m["mio"] and "OK RPT OFF 8H" in m["texto"]], 60) and r.mando.parado)
            a.di("ordena", "30RPT1", "RPT ON"); ok("y lo enciende", await hasta(lambda: [m for m in a.m.values() if m["auto"] and not m["mio"] and "OK RPT ON" in m["texto"]], 60) and r.mando.repite())
        else:
            p.mando.llave("30RPT1", K); p.mando.ordena("30RPT1", "RPT OFF"); ok("mando: el ordenador apaga el móvil", await hasta(lambda: msj(p, "mio=0 and auto=1 and texto like 'MANDO OK RPT OFF BAT 82+ %'"), 60), [m["texto"] for m in msj(p, "texto like 'MANDO%'")])
            await asyncio.sleep(5); p.mando.ordena("30RPT1", "RPT ON"); ok("y lo enciende", await hasta(lambda: msj(p, "mio=0 and auto=1 and texto like 'MANDO OK RPT ON BAT%'"), 60))
        for x in (a, r, p): x.p.kill() if isinstance(x, Android) else await x.para()
        c.cierra()
asyncio.run(main()); print("FALLAN: " + ", ".join(MAL) if MAL else "TODO BIEN"); os._exit(bool(MAL))
