package org.radiochat.android.nucleo;

import java.util.*;

/** Un canal de walkies con reloj propio: una hora se simula en un momento. Con VOX que tarda en soltar y con choques. */
class Canal {
    static final int PREVIO = 600, CUELGUE = 1200;
    long t = 1_800_000_000_000L;
    final Random azar;
    final List<Punto> puntos = new ArrayList<>();
    double pierde;                                  // probabilidad de que una ráfaga no se entienda
    boolean habla;
    int rafagas, choques;
    Canal(long semilla) { azar = new Random(semilla); }

    class Punto implements Aire {
        final Set<Punto> oye = new HashSet<>();
        Estacion e; String linea, nombre; long desde = -1, hasta = -1, portadora = -1; boolean sinc; final Set<Punto> mal = new HashSet<>();
        final List<Mensaje> llegados = new ArrayList<>();
        final List<String> dicho = new ArrayList<>();
        public void emite(String l, String n) {
            linea = l; nombre = n; desde = t; hasta = t + PREVIO + Modem.MS; portadora = hasta + CUELGUE; rafagas++; dicho.add(l);
            if (l.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > Modem.BYTES) throw new AssertionError("no cabe: " + l);
            if (habla) System.out.printf("   %7.1f %s: %s%n", (t % 10_000_000) / 1000.0, n, l);
        }
        public boolean emitiendo() { return t < hasta; }
        public boolean ocupado() { for (Punto p : oye) if (t < p.hasta) return true; return false; }
        public long ahora() { return t; }
    }

    Punto nueva(String nombre, String... kv) {
        Punto p = new Punto();
        List<String> l = new ArrayList<>(Arrays.asList(kv)); if (nombre != null) { l.add("nombre"); l.add(nombre); }
        if (nombre != null) p.e = new Estacion(new Memoria(l.toArray(new String[0])), p, new Estacion.Oyente() {
            public void cambio(String j) { }
            public void llega(Mensaje m) { p.llegados.add(m); }
        }, new Random(azar.nextLong()));
        puntos.add(p); return p;
    }
    void unen(Punto a, Punto b) { a.oye.add(b); b.oye.add(a); }
    void separa(Punto a, Punto b) { a.oye.remove(b); b.oye.remove(a); }

    void pasa(long ms) {
        for (long fin = t + ms; t < fin; t += 100) {
            for (Punto p : puntos) if (p.desde >= 0) {
                for (Punto q : puntos) if (q.oye.contains(p)) {
                    boolean sordo = t < q.portadora, tapada = false;
                    for (Punto o : q.oye) if (o != p && t < o.portadora) tapada = true;
                    if (t >= p.desde + PREVIO && (sordo || tapada)) { if (p.mal.add(q) && !sordo) choques++; }
                }
                if (t >= p.desde + PREVIO + 200 && !p.sinc) { p.sinc = true; for (Punto q : puntos) if (q.e != null && q.oye.contains(p) && !p.mal.contains(q)) q.e.oido(new Modem.Rafaga(p.nombre, null, 0, 0)); }
                if (t >= p.hasta) {
                    for (Punto q : puntos) if (q.e != null && q.oye.contains(p) && !p.mal.contains(q) && azar.nextDouble() >= pierde) q.e.oido(new Modem.Rafaga(p.nombre, p.linea, 9, 0));
                    p.desde = -1; p.mal.clear(); p.sinc = false;
                }
            }
            for (Punto p : puntos) if (p.e != null) p.e.tic();
        }
    }
    interface Cond { boolean ok(); }
    /** Segundos hasta que se cumple, o -1. */
    double hasta(Cond c, double s) { long t0 = t; while (t - t0 < s * 1000) { if (c.ok()) return (t - t0) / 1000.0; pasa(100); } return -1; }
}
