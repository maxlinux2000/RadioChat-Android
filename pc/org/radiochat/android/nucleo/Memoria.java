package org.radiochat.android.nucleo;

import java.util.*;

/** Almacén en memoria para las pruebas y el simulador. */
public class Memoria implements Almacen {
    final Map<Long, Mensaje> m = new TreeMap<>();
    final Map<String, Contacto> c = new LinkedHashMap<>();
    final Map<String, String> a = new HashMap<>();
    Memoria(String... kv) { for (int i = 0; i < kv.length; i += 2) a.put(kv[i], kv[i + 1]); }
    public List<Mensaje> mensajes() { return new ArrayList<>(m.values()); }
    public List<Contacto> contactos() { return new ArrayList<>(c.values()); }
    public Map<String, String> ajustes() { return a; }
    public void guarda(Mensaje x) { m.put(x.n, x); }
    public void borra(Mensaje x) { m.remove(x.n); }
    public void guarda(Contacto x) { c.put(x.indicativo, x); }
    public void borra(Contacto x) { c.remove(x.indicativo); }
    public void ajusta(String k, String v) { a.put(k, v); }
    public void lote(Runnable r) { r.run(); }
}
