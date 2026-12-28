package org.radiochat.android.nucleo;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** Copia de seguridad: un .zip que se abre aquí y en RadioChat de ordenador. El formato está descrito en nucleo/copia.py. */
final class Copia {
    static final int FORMATO = 1, TOPE = 200 << 20;
    static final Set<String> QUIETOS = new HashSet<>(Arrays.asList("recibido", "enviado", "entregado", "fallo", "cancelado", "nota"));

    static void escribe(OutputStream s, Map<String, String> archivos) throws IOException {
        ZipOutputStream z = new ZipOutputStream(s);
        for (Map.Entry<String, String> e : archivos.entrySet()) {
            z.putNextEntry(new ZipEntry(e.getKey() + ".json"));
            z.write(e.getValue().getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        z.finish();
        z.flush();
    }

    /** {nombre sin .json: contenido}. La imagen de fondo del ordenador se salta: aquí no se usa. */
    static Map<String, Object> lee(InputStream s) throws IOException {
        Map<String, Object> r = new HashMap<>();
        try (ZipInputStream z = new ZipInputStream(s)) {
            byte[] b = new byte[65536];
            long total = 0;
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                boolean vale = e.getName().matches("(copia|mensajes|agenda|comun|ajustes)\\.json");
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                for (int n; (n = z.read(b)) > 0; ) {
                    if ((total += n) > TOPE) throw mala();
                    if (vale) o.write(b, 0, n);
                }
                if (vale) r.put(e.getName().replace(".json", ""), Json.lee(new String(o.toByteArray(), StandardCharsets.UTF_8)));
            }
        } catch (IllegalArgumentException e) { throw mala(); }
        Object c = r.get("copia");
        if (!(c instanceof Map) || !(r.get("mensajes") instanceof List) || !(r.get("agenda") instanceof List) || !(r.get("comun") instanceof Map) || !(r.get("ajustes") instanceof Map)) throw mala();
        if (numero((Map<?, ?>) c, "formato") > FORMATO) throw new Aviso("Esa copia es de una versión más nueva de RadioChat. Actualiza este programa");
        String p = texto((Map<?, ?>) c, "programa");
        if (!p.equals("android") && !p.equals("ordenador")) throw mala();
        return r;
    }

    static Aviso mala() { return new Aviso("Ese archivo no es una copia de RadioChat, o está dañado"); }
    static String texto(Map<?, ?> m, String k) { Object o = m.get(k); return o instanceof String ? (String) o : ""; }
    /** También vale para sí y no: el ordenador guarda 1 y 0. */
    static double numero(Map<?, ?> m, String k) { Object o = m.get(k); return o instanceof Double ? (Double) o : o == Boolean.TRUE ? 1 : 0; }

    private Copia() { }
}
