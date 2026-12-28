package org.radiochat.android.nucleo;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * La estación: mensajes, agenda, rutas, confirmaciones y repetidor. No sabe nada de Android ni de audio.
 *
 * Sigue PROTOCOLO.md, igual que modos/rattlegram en RadioChat para ordenador: lo que se cambie aquí hay que cambiarlo allí.
 * Todo avanza en tic(), que hay que llamar unas diez veces por segundo.
 */
public final class Estacion {
    public static final String TODOS = "TODOS", NOTAS = "#NOTAS";        // la segunda es la conversación con uno mismo: nunca se transmite
    static final long MIN = 60_000, HORA = 60 * MIN, VIGENCIA = HORA;
    static final int INTENTOS = 4, SALTOS = 3, ENCARGOS = 50, POR_REPETIR = 12;
    private static final String CIFRAS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ", HUECO = "123456789";
    private static final Pattern NOMBRE = Pattern.compile("[A-Z0-9/]{3,9}"),
            PARA = Pattern.compile("(?:([A-Z0-9/]{3,9})>)?(@?[A-Za-z0-9/]{2,10}): ?(.+)", Pattern.DOTALL),
            AUTOR = Pattern.compile("([A-Z0-9/]{3,9})([>»]) ?(.+)", Pattern.DOTALL),
            REF = Pattern.compile("(.*)\\s#([0-9A-Z]{2})", Pattern.DOTALL),
            VALE = Pattern.compile("(✓✓?) #([0-9A-Z]{2})(?: ([A-Z0-9/]{3,9}))?"),
            ZONA = Pattern.compile("[A-R]{2}\\d\\d[A-X]{2}"),
            ANUNCIO = Pattern.compile("QTH (-|[A-R]{2}\\d\\d[A-X]{2})( RPT)?(?: HEARING ([A-Z0-9/ ]+))?"),
            GRUPO = Pattern.compile("@[A-Z0-9][A-Z0-9/]{1,7}");

    /** Recibe todo lo que cambia, en JSON, para la pantalla; y los mensajes nuevos, para las notificaciones. */
    public interface Oyente {
        void cambio(String json);
        void llega(Mensaje m);
        /** Carga en %, con un + detrás si está enchufado; "" si no se sabe. Va en la respuesta al mando a distancia. */
        default String bateria() { return ""; }
    }

    private final Almacen almacen;
    private final Aire aire;
    private final Oyente oyente;
    private final Random azar;
    private final Map<Long, Mensaje> mensajes = new TreeMap<>();
    private final Map<Long, Mensaje> pendientes = new TreeMap<>();
    private final Map<String, Contacto> contactos = new LinkedHashMap<>();
    private final Map<String, String> cfg = new HashMap<>();
    private final Map<String, Map<String, Integer>> enlaces = new HashMap<>();      // vecina -> {estación: intermediarios}
    private final Map<String, Long> enlazada = new HashMap<>();                     // vecina -> cuándo lo dijo
    private final Map<String, Long> fallos = new HashMap<>(), ultimas = new HashMap<>(), repetidos = new HashMap<>();
    private final Set<String> copias = new HashSet<>();
    private final Map<String, ArrayDeque<Long>> contestadas = new HashMap<>();
    private final LinkedHashSet<String> vales = new LinkedHashSet<>();              // confirmaciones por dar
    private long siguiente = 1, oidoEn, reservado, libreDesde, anuncioEn = -1, anuncioUlt;
    private boolean eco, transmitia, pausada;
    private Trabajo trabajo;
    private String antesEstado = "", antesContactos = "";
    private long repaso;

    /** Lo que se está transmitiendo, desde que se busca hueco hasta que se confirma. */
    private final class Trabajo {
        Mensaje m;                                  // null: un anuncio
        String linea, hacia;
        boolean confirma, enAntena, alAire, repaso;
        int intento;
        long desde, margen, tope, limite;

        void buscaHueco(long t) {
            // el azar, mayor en cada reintento, evita que dos que chocaron vuelvan a chocar
            desde = Math.max(t, oidoEn + espera()) + (long) (azar.nextDouble() * (600 + 6000 * intento));
            margen = 600 + (long) (azar.nextDouble() * 1200);
            tope = desde + 30_000;
            enAntena = alAire = false;
        }
    }

    public Estacion(Almacen almacen, Aire aire, Oyente oyente, Random azar) {
        this.almacen = almacen; this.aire = aire; this.oyente = oyente; this.azar = azar;
        cfg.putAll(almacen.ajustes());
        for (Contacto c : almacen.contactos()) contactos.put(c.indicativo, c);
        for (Mensaje m : almacen.mensajes()) {
            if (m.estado.equals("enviando")) m.estado = "cola";
            mensajes.put(m.n, m);
            if (m.pendiente()) pendientes.put(m.n, m);
            siguiente = Math.max(siguiente, m.n + 1);
        }
        long t = aire.ahora();
        libreDesde = t;
        programaAnuncio(t + 15_000 + azar.nextInt(30_000));
    }

    // ---------------------------------------------------------------- ajustes
    private String ajuste(String k, String d) { String v = cfg.get(k); return v == null ? d : v; }
    private int numero(String k, int d) { try { return Integer.parseInt(ajuste(k, "" + d)); } catch (NumberFormatException e) { return d; } }
    private boolean si(String k, boolean d) { return numero(k, d ? 1 : 0) != 0; }

    public String yo() { return ajuste("nombre", ""); }
    public synchronized int previo() { return numero("previo", 600); }
    public synchronized double nivel() { return numero("nivel", 80) / 100.0; }
    public synchronized String valor(String k) { return ajuste(k, ""); }
    private long espera() { return numero("espera", 1500); }
    private boolean reenvio() { return si("reenvio", true) && !parado(); }
    private boolean repetidor() { return si("repetidor", false) && !parado(); }
    private long largo(String k) { try { return Long.parseLong(ajuste(k, "0")); } catch (NumberFormatException e) { return 0; } }
    /** Parado desde el mando a distancia: 0 no, -1 hasta nueva orden, o hasta qué hora. */
    private boolean parado() { long h = largo("parado"); return h < 0 || h > aire.ahora(); }
    private void apuntaAjuste(String k, String v) { cfg.put(k, v); almacen.ajusta(k, v); }
    private List<String> grupos() { String g = ajuste("grupos", ""); return g.isEmpty() ? new ArrayList<>() : Arrays.asList(g.split(" ")); }

    static boolean indicativo(String c) {
        boolean forma = c.contains("/") ? c.length() <= 9 && c.matches("[A-Z0-9]+/[A-Z0-9]+") : c.matches("[A-Z0-9]{3,9}");
        return forma && c.matches(".*[A-Z].*") && c.matches(".*[0-9].*");
    }

    public synchronized void ajusta(String k, String v) {
        v = v.trim();
        switch (k) {
            case "nombre":
                v = v.toUpperCase(Locale.ROOT);
                if (!indicativo(v)) throw new Aviso("El nombre debe tener de 3 a 9 letras y cifras, por ejemplo 30XYZ123");
                break;
            case "zona":
                v = v.toUpperCase(Locale.ROOT);
                if (!v.isEmpty() && !ZONA.matcher(v).matches()) throw new Aviso("La zona debe tener 6 caracteres, por ejemplo IN80DK");
                break;
            case "info":
                if (v.length() > 100) throw new Aviso("El texto de INFO admite 100 caracteres como máximo");
                break;
            case "grupos":
                LinkedHashSet<String> g = new LinkedHashSet<>();
                for (String x : v.toUpperCase(Locale.ROOT).split("[\\s,]+")) {
                    if (x.isEmpty()) continue;
                    if (!x.startsWith("@")) x = "@" + x;
                    if (!GRUPO.matcher(x).matches()) throw new Aviso("Grupo no válido: {n}. Usa de 2 a 8 letras o cifras, por ejemplo @MADRID", x);
                    g.add(x);
                }
                v = Json.une(" ", g);
                break;
            case "nivel": case "volumen": v = tope(v, 5, 100); break;
            case "previo": v = tope(v, 0, 2000); break;
            case "espera": v = tope(v, 0, 5000); break;
            case "anuncio": v = tope(v, 0, 240); if (!v.equals("0") && Integer.parseInt(v) < 5) v = "5"; break;
            case "reenvio": case "repetidor": case "contesta": case "seguir": case "asistente": case "arranque": v = tope(v, 0, 1); break;
            case "entrada": case "salida": break;
            case "idioma": if (!v.matches("|es|en|fr|it|de")) throw new Aviso("Hay una opción no válida"); break;
            case "avisos": if (!v.equals("no") && !v.equals("mio")) v = "todo"; break;
            default: throw new Aviso("Hay una opción no válida");
        }
        boolean mudanza = k.equals("zona") && !v.equals(ajuste("zona", ""));
        boolean primera = k.equals("nombre") && yo().isEmpty();
        apuntaAjuste(k, v);
        if (k.equals("repetidor") && v.equals("1")) apuntaAjuste("parado", "0");
        if (primera || k.equals("repetidor") || k.equals("nombre")) programaAnuncio(aire.ahora() + 5000);
        // que los demás sepan dónde se está ahora; en coche se cambia de zona cada pocos minutos
        if (mudanza && numero("anuncio", 15) > 0) programaAnuncio(Math.max(aire.ahora(), anuncioUlt + 5 * MIN) + 5000 + azar.nextInt(20_000));
        avisaCfg();
    }

    private void avisaCfg() { oyente.cambio("{\"t\":\"cfg\",\"cfg\":" + cfgJson() + "}"); }

    private static String tope(String v, int a, int b) {
        try { return "" + Math.max(a, Math.min(b, Integer.parseInt(v))); } catch (NumberFormatException e) { throw new Aviso("Hay un número no válido"); }
    }

    // ---------------------------------------------------------------- recepción
    public synchronized void oido(Modem.Rafaga r) {
        long t = aire.ahora();
        if (r.texto == null) {                      // el canal está ocupado hasta que acabe
            reservado = Math.max(reservado, t + Modem.MS);
            return;
        }
        oidoEn = t;
        reservado = 0;
        String de = r.nombre, texto = r.texto.trim();
        if (yo().isEmpty() || de.equals(yo()) || !NOMBRE.matcher(de).matches()) return;
        if (texto.isEmpty()) { apunta(de, r, false, null); return; }
        Matcher a = ANUNCIO.matcher(texto);
        if (a.matches()) { anuncio(de, r, a); return; }

        String via = null, para = null;
        Matcher p = PARA.matcher(texto);
        if (p.matches()) {
            String q = p.group(2).toUpperCase(Locale.ROOT);
            if (p.group(1) != null || q.equals(yo()) || GRUPO.matcher(q).matches() || indicativo(q) || contactos.containsKey(q)) {
                via = p.group(1); para = q; texto = p.group(3);
            }
        }
        if (para == null) {                         // quien escribe a mano: «30XYZ9 me copias»
            String[] v = texto.split(" ", 2);
            if (v.length == 2 && !v[1].trim().isEmpty() && v[0].replaceAll("[,.:;]+$", "").equalsIgnoreCase(yo())) {
                para = yo(); texto = v[1].trim();
            }
        }
        Matcher vale = VALE.matcher(texto), f = REF.matcher(texto);
        boolean esVale = para != null && vale.matches();
        String ref = null;
        if (!esVale && para != null && f.matches()) { ref = f.group(2); texto = f.group(1); }
        apunta(de, r, esVale || ref != null, null);
        if (esVale) {
            if (para.equals(yo())) confirmado(de, vale.group(1).equals("✓✓"), vale.group(2), vale.group(3));
            return;
        }
        Matcher m = AUTOR.matcher(texto);
        String autor = de, marca = "";
        if (m.matches()) { autor = m.group(1); marca = m.group(2); texto = m.group(3); }
        if (autor.equals(yo())) return;             // nuestro, repetido por otro
        if (marca.equals("»")) aprende(de, autor);
        boolean mio = yo().equals(para);
        if (yo().equals(via) && !mio) { encargo(de, para, autor, marca, texto, ref); return; }
        if (para == null || para.startsWith("@")) repite(autor, marca, para, texto);
        if (para != null && !mio && !grupos().contains(para)) return;
        if (ref != null && mio && (via == null || via.equals(yo()))) vale(de + ": ✓ #" + ref);
        if (repetido(autor, marca, para, texto, ref)) return;
        Mensaje n = new Mensaje();
        n.clase = Mensaje.OIDO; n.otro = mio ? autor : para == null ? TODOS : para; n.autor = autor; n.texto = texto; n.hora = t;
        n.estado = "recibido"; n.snr = r.snr; n.via = marca.isEmpty() ? "" : de; n.ref = ref == null ? -1 : Integer.parseInt(ref, 36);
        Matcher o = Mando.FIRMADO.matcher(texto);
        String responde = null;
        if (mio && o.matches()) {                   // «auto» en uno recibido: la firma vale
            boolean vuelta = o.group(1).startsWith("OK ") || o.group(1).startsWith("NO ");
            if (vuelta) n.auto = respuesta(autor, o);
            else if (n.auto = !ajuste("mando", "").isEmpty() && Mando.vale(ajuste("mando", ""), "O", autor, yo(), o)) responde = obedece(autor, o);
        }
        nuevo(n);
        llega(n);
        if (responde != null) escribe(autor, Mando.firma(ajuste("mando", ""), "R", yo(), autor, responde, Long.parseLong(o.group(2), 36)), true);
        else if (mio && !pide(autor, texto) && !marca.equals(">")) contesta(autor, texto, r);
    }

    /** Para la notificación: de un mensaje largo se avisa al llegar la primera parte y cuando está entero, con lo que haya. */
    private void llega(Mensaje n) {
        Matcher m = Partes.PARTE.matcher(n.texto);
        if (!m.matches()) { oyente.llega(n); return; }
        int de = Integer.parseInt(m.group(2)), hay = 0;
        if (Integer.parseInt(m.group(1)) > de) { oyente.llega(n); return; }
        Matcher[] v = new Matcher[de];
        for (Mensaje x : mensajes.values()) {
            if (x.clase != Mensaje.OIDO || !x.autor.equals(n.autor) || n.hora - x.hora > 4 * 24 * HORA) continue;
            Matcher p = Partes.PARTE.matcher(x.texto);
            if (p.matches() && p.group(2).equals(m.group(2)) && p.group(3).equals(m.group(3)) && Integer.parseInt(p.group(1)) <= de) v[Integer.parseInt(p.group(1)) - 1] = p;
        }
        for (Matcher p : v) if (p != null) hay++;
        if (hay > 1 && hay < de) return;
        Mensaje c = new Mensaje();
        c.n = n.n; c.clase = n.clase; c.otro = n.otro; c.autor = n.autor; c.hora = n.hora; c.estado = n.estado; c.texto = Partes.junta(v);
        oyente.llega(c);
    }

    /** «PARTE? K7 2,3»: a esa estación le faltan partes de un mensaje largo nuestro. Se repiten solo esas. */
    private boolean pide(String de, String texto) {
        Matcher p = Partes.PIDE.matcher(texto.toUpperCase(Locale.ROOT));
        if (!p.matches()) return false;
        if (sobra(de)) return true;
        List<String> cuales = Arrays.asList(p.group(2).split(","));
        for (Mensaje m : new ArrayList<>(mensajes.values())) {
            if (m.clase != Mensaje.MIO || aire.ahora() - m.hora > 72 * HORA || !(m.otro.equals(de) || m.otro.equals(TODOS) || m.otro.startsWith("@"))) continue;
            Matcher x = Partes.PARTE.matcher(m.texto);
            if (x.matches() && x.group(3).equals(p.group(1)) && cuales.contains(x.group(1))) reintenta(m.n);
        }
        return true;
    }

    // ---------------------------------------------------------------- mando a distancia
    /** Cumple una orden con la firma ya comprobada. Devuelve lo que hay que contestar, o null para callar. */
    private String obedece(String de, Matcher o) {
        long n = Long.parseLong(o.group(2), 36), ultimo = largo("mando_n");
        if (n == ultimo) return null;               // la misma otra vez: ya se contestó
        if (n < ultimo) return sobra("mando|" + de) ? null : "NO VIEJA " + Mando.numero(ultimo);
        apuntaAjuste("mando_n", "" + n);
        String q = o.group(1);
        if (!Mando.ORDEN.matcher(q).matches() || q.startsWith("BRG")) return "NO ORDEN";
        String horas = "";
        if (q.equals("RPT ON")) { apuntaAjuste("repetidor", "1"); apuntaAjuste("parado", "0"); }
        else if (q.startsWith("RPT OFF")) {
            horas = q.substring(7);
            apuntaAjuste("parado", horas.isEmpty() ? "-1" : "" + (aire.ahora() + Long.parseLong(horas.substring(1, horas.length() - 1)) * HORA));
        }
        if (!q.equals("ESTADO")) { avisaCfg(); programaAnuncio(aire.ahora() + MIN); }
        else if (parado() && largo("parado") > 0) horas = " " + Math.max(1, Math.min(99, (largo("parado") - aire.ahora() + HORA / 2) / HORA)) + "H";
        String b = oyente.bateria();
        return "OK RPT " + (repetidor() ? "ON" : "OFF" + horas) + (b.isEmpty() ? "" : " BAT " + b);
    }

    /** Contestación a una orden nuestra. Solo vale la de la última que se le mandó. */
    private boolean respuesta(String de, Matcher o) {
        String clave = ajuste("llave:" + de, "");
        if (clave.isEmpty() || Long.parseLong(o.group(2), 36) != largo("llave_n:" + de) || !Mando.vale(clave, "R", de, yo(), o)) return false;
        String q = o.group(1);
        if (q.startsWith("NO VIEJA ")) {            // otro mando con el reloj adelantado: la siguiente pasará por delante
            try { apuntaAjuste("llave_n:" + de, "" + Math.max(largo("llave_n:" + de), Long.parseLong(q.substring(9), 36))); } catch (NumberFormatException e) { return false; }
        }
        return true;
    }

    /** Manda una orden a una estación de la que se tiene la clave. */
    public synchronized long ordena(String otro, String orden) {
        String clave = ajuste("llave:" + otro, "");
        if (clave.isEmpty()) throw new Aviso("Falta la clave de esa estación");
        if (!Mando.ORDEN.matcher(orden).matches()) throw new Aviso("Hay una opción no válida");
        // la hora sirve de contador: crece siempre, también si se manda desde varios sitios
        long n = Math.max(largo("llave_n:" + otro) + 1, aire.ahora() / 1000);
        long m = escribe(otro, Mando.firma(clave, "O", yo(), otro, orden, n), false);
        apuntaAjuste("llave_n:" + otro, "" + n);
        return m;
    }

    /** La clave de una estación: de otra, para mandarle; de la propia, para obedecer. Vacía: se olvida. */
    public synchronized void llave(String otro, String clave) {
        String c = clave.trim().isEmpty() ? "" : Mando.limpia(clave);
        if (c == null) throw new Aviso("La clave son 16 letras y cifras, sin I, O, 0 ni 1");
        if (otro.equals(yo()) && !c.isEmpty()) { obedecera(c); return; }
        if (!NOMBRE.matcher(otro).matches() || otro.equals(yo())) throw new Aviso("Nombre de estación no válido, por ejemplo 30XYZ123");
        if (!c.equals(ajuste("llave:" + otro, ""))) apuntaAjuste("llave_n:" + otro, "0");
        apuntaAjuste("llave:" + otro, c);
        avisaCfg();
    }

    /** Obedecer o no órdenes a distancia. Al activarlo se estrena clave. */
    public synchronized void mando(boolean si) { obedecera(si ? Mando.nueva(azar) : ""); }

    private void obedecera(String clave) {
        if (!clave.equals(ajuste("mando", ""))) apuntaAjuste("mando_n", "0");      // con la misma, las órdenes ya usadas siguen sin valer
        apuntaAjuste("mando", clave);
        avisaCfg();
    }

    /** La clave guardada de otra estación, para enseñarla en un QR. */
    public synchronized String clave(String otro) { return ajuste("llave:" + otro, ""); }

    /** Para las notificaciones: una orden, sin el número ni el código. */
    public static String legible(String texto) {
        Matcher m = Mando.FIRMADO.matcher(texto);
        return m.matches() ? "MANDO " + m.group(1) : texto;
    }

    public synchronized boolean repite() { return repetidor(); }

    /** Vuelve a repetir sin esperar al mando. */
    public synchronized void reanuda() {
        apuntaAjuste("parado", "0");
        programaAnuncio(aire.ahora() + 5000);
        avisaCfg();
    }

    private boolean repetido(String autor, String marca, String para, String texto, String ref) {
        long t = aire.ahora();
        if (ref != null) {
            int x = Integer.parseInt(ref, 36);
            for (Mensaje m : mensajes.values())
                if (m.clase == Mensaje.OIDO && m.ref == x && m.autor.equals(autor) && m.texto.equals(texto) && t - m.hora < 8 * 24 * HORA) return true;
            return false;
        }
        String k = autor + "|" + para + "|" + corto(texto);
        limpia(ultimas, t, 10 * MIN);
        Long antes = ultimas.put(k, t);
        boolean copia = copias.contains(k);
        if (marca.isEmpty()) copias.remove(k); else copias.add(k);
        copias.retainAll(ultimas.keySet());
        // una copia de un repetidor vale lo mismo que el original; dos originales separados son dos mensajes
        return antes != null && (!marca.isEmpty() || t - antes < (copia ? MIN : MIN / 2));
    }

    private static String corto(String s) { return s.substring(0, s.offsetByCodePoints(0, Math.min(60, s.codePointCount(0, s.length())))); }
    private static void limpia(Map<String, Long> m, long t, long vida) { for (Iterator<Long> i = m.values().iterator(); i.hasNext(); ) if (t - i.next() > vida) i.remove(); }

    private void apunta(String ind, Modem.Rafaga r, boolean radiochat, String zona) {
        long t = aire.ahora();
        Contacto c = contacto(ind);
        boolean nueva = t - c.oido >= VIGENCIA;
        c.oido = t; c.snr = r.snr; c.radiochat |= radiochat;
        if (zona != null) c.zona = zona;
        fallos.remove(ind);
        almacen.guarda(c);
        if (nueva && indicativo(ind)) novedad();
    }

    private Contacto contacto(String i) {
        Contacto c = contactos.get(i);
        if (c == null) contactos.put(i, c = new Contacto(i));
        return c;
    }

    // ---------------------------------------------------------------- red
    private void anuncio(String de, Modem.Rafaga r, Matcher a) {
        long t = aire.ahora();
        apunta(de, r, true, a.group(1).equals("-") ? null : a.group(1));
        Contacto c = contacto(de);
        c.repetidor = a.group(2) != null ? t : 0;
        almacen.guarda(c);
        Set<String> antes = alcance().keySet();
        Map<String, Integer> l = new HashMap<>();
        String[] niveles = a.group(3) == null ? new String[0] : a.group(3).split("\\bVIA\\b");
        for (int k = 0; k < Math.min(SALTOS, niveles.length); k++)
            for (String i : niveles[k].trim().split(" +"))
                if (indicativo(i) && !i.equals(yo()) && !i.equals(de) && !l.containsKey(i)) {
                    l.put(i, k + 1);
                    Contacto x = contacto(i);
                    x.sabida = t; x.por = de;
                    almacen.guarda(x);
                }
        enlaces.put(de, l);
        enlazada.put(de, t);
        if (!antes.containsAll(alcance().keySet())) novedad();
    }

    /** Quien trae un mensaje de otra sabe volver hasta ella. */
    private void aprende(String de, String autor) {
        if (!indicativo(autor) || vecinas().containsKey(autor) || enlacesDe(de).containsKey(autor)) return;
        Map<String, Integer> l = new HashMap<>(enlacesDe(de));
        l.put(autor, 1);
        enlaces.put(de, l);
        enlazada.put(de, aire.ahora());
        Contacto c = contacto(autor);
        c.sabida = aire.ahora(); c.por = de;
        almacen.guarda(c);
    }

    /** Estaciones oídas directamente en la última hora. */
    private Map<String, Contacto> vecinas() {
        long t = aire.ahora();
        Map<String, Contacto> v = new LinkedHashMap<>();
        for (Contacto c : contactos.values()) if (c.oido > 0 && t - c.oido < VIGENCIA && !c.indicativo.equals(yo())) v.put(c.indicativo, c);
        return v;
    }

    private Map<String, Integer> enlacesDe(String v) {
        Long h = enlazada.get(v);
        return h == null || aire.ahora() - h >= VIGENCIA ? new HashMap<>() : enlaces.get(v);
    }

    /** {estación: {intermediarios, por quién}} de las que no se oyen directamente. */
    private Map<String, Object[]> alcance() {
        Map<String, Contacto> vec = vecinas();
        Map<String, Object[]> r = new TreeMap<>();
        for (Contacto v : vec.values())
            for (Map.Entry<String, Integer> e : enlacesDe(v.indicativo).entrySet()) {
                String i = e.getKey();
                if (vec.containsKey(i) || i.equals(yo())) continue;
                Object[] a = r.get(i);
                if (a == null || e.getValue() < (int) a[0] || (e.getValue() == (int) a[0] && v.snr > vec.get((String) a[1]).snr))
                    r.put(i, new Object[]{e.getValue(), v.indicativo});
            }
        return r;
    }

    /** A quién transmitirlo para que llegue. null si no se sabe; solo pasa con los encargos (propio = false). */
    private String ruta(String destino, Collection<String> vetadas, boolean propio) {
        long t = aire.ahora();
        Map<String, Contacto> sirve = vecinas();
        for (Iterator<String> k = sirve.keySet().iterator(); k.hasNext(); ) {
            String i = k.next();
            if (vetadas.contains(i) || (fallos.containsKey(i) && t - fallos.get(i) < 10 * MIN)) k.remove();
        }
        if (sirve.containsKey(destino)) return destino;
        Contacto mejor = null;
        int saltos = SALTOS + 1;
        for (Contacto c : sirve.values()) {
            Integer s = enlacesDe(c.indicativo).get(destino);
            if (s != null && (s < saltos || (s == saltos && mejor != null && c.snr > mejor.snr))) { mejor = c; saltos = s; }
        }
        if (mejor != null) return mejor.indicativo;
        if (!propio) return repetidor() && !vetadas.contains(destino) ? destino : null;
        for (Contacto c : sirve.values()) if (t - c.repetidor < VIGENCIA && (mejor == null || c.snr > mejor.snr)) mejor = c;
        return mejor == null ? destino : mejor.indicativo;
    }

    /** Nos piden que llevemos un mensaje a otra estación. */
    private void encargo(String de, String para, String autor, String marca, String texto, String ref) {
        if (ref == null || !reenvio()) return;
        int x = Integer.parseInt(ref, 36), n = 0;
        Mensaje hay = null;
        String lleva = recorta(autor + (marca.isEmpty() ? "»" : marca) + " ", texto, para);
        for (Mensaje m : mensajes.values()) {
            if (m.clase != Mensaje.PASO) continue;
            if (m.ref == x && m.otro.equals(para) && m.autor.equals(autor) && m.texto.equals(lleva) && !m.estado.equals("fallo")) hay = m;
            if (m.estado.equals("cola") || m.estado.equals("espera")) n++;
        }
        if (hay != null) {                          // no oyó la confirmación
            if (hay.previo.equals(de)) vale(hay.estado.equals("hecho") ? de + ": ✓✓ #" + ref + " " + para : de + ": ✓ #" + ref);
            return;
        }
        if (n >= ENCARGOS || ruta(para, Arrays.asList(autor, de), false) == null) return;
        Mensaje m = new Mensaje();
        m.clase = Mensaje.PASO; m.otro = para; m.autor = autor; m.previo = de; m.ref = x; m.hora = aire.ahora(); m.texto = lleva;
        nuevo(m);
        vale(de + ": ✓ #" + ref);
    }

    /** Repetidor: lo que se oye para todos sale otra vez, una sola. */
    private void repite(String autor, String marca, String para, String texto) {
        if (!repetidor()) return;
        long t = aire.ahora();
        String k = autor + "|" + para + "|" + corto(texto);
        limpia(repetidos, t, 10 * MIN);
        Long antes = repetidos.get(k);
        if (antes != null && (!marca.isEmpty() || t - antes < MIN)) return;
        int n = 0;
        for (Mensaje m : pendientes.values()) if (m.clase == Mensaje.REPITE) n++;
        if (n >= POR_REPETIR) return;
        repetidos.put(k, t);
        Mensaje m = new Mensaje();
        m.clase = Mensaje.REPITE; m.otro = para == null ? TODOS : para; m.autor = autor; m.hora = t;
        m.texto = recorta(autor + (marca.isEmpty() ? "»" : marca) + " ", texto, m.otro);
        nuevo(m);
    }

    private void confirmado(String de, boolean doble, String ref, String destino) {
        Trabajo j = trabajo;
        int x = Integer.parseInt(ref, 36);
        // vale el ✓ de cualquiera: un puente o un repetidor puede ofrecerse a llevar lo que no iba por él
        if (j != null && j.m != null && j.confirma && j.m.ref == x && (destino == null || destino.equals(j.m.otro)) && (j.enAntena || j.intento > 0)) {
            trabajo = null;
            if (j.m.clase == Mensaje.MIO) j.m.via = de.equals(j.m.otro) ? "" : de;
            if (doble || de.equals(j.m.otro)) llevado(j.m); else pon(j.m, "camino");
        } else if (doble && destino != null) {      // lo que otra estación se encargó de llevar ha llegado
            Mensaje f = null;
            for (Mensaje m : pendientes.values()) if (m.clase != Mensaje.REPITE && m.ref == x && m.otro.equals(destino)) f = m;
            if (f != null) llevado(f);
        }
    }

    private void llevado(Mensaje m) {
        if (m.clase == Mensaje.PASO) {
            pon(m, "hecho");
            vale(m.previo + ": ✓✓ #" + ref(m.ref) + " " + m.otro);
        } else pon(m, "entregado");
    }

    private void vale(String linea) { vales.add(linea); }
    private static String ref(int n) { return "" + CIFRAS.charAt(n / 36 % 36) + CIFRAS.charAt(n % 36); }

    private void contesta(String de, String texto, Modem.Rafaga r) {
        String q = texto.toUpperCase(Locale.ROOT);
        if (!si("contesta", true) || !(q.equals("INFO?") || q.equals("SNR?") || q.equals("HEARING?") || q.equals("GRID?"))) return;
        if (sobra(de)) return;
        String s;
        if (q.equals("INFO?")) s = "INFO: " + ajuste("info", "");
        else if (q.equals("GRID?")) s = "GRID: " + ajuste("zona", "");
        else if (q.equals("SNR?")) s = "SNR: " + (r.snr >= 0 ? "+" : "") + r.snr + " dB";
        else {
            List<String> v = new ArrayList<>(oye());
            v.remove(de);
            s = "HEARING: " + Json.une(", ", v.subList(0, Math.min(10, v.size())));
        }
        if (s.endsWith(": ")) s += "-";
        escribe(de, s, true);
    }

    /** Nadie puede tener la radio saturada: 4 respuestas automáticas por minuto. */
    private boolean sobra(String de) {
        long t = aire.ahora();
        ArrayDeque<Long> h = contestadas.get(de);
        if (h == null) contestadas.put(de, h = new ArrayDeque<>());
        while (!h.isEmpty() && t - h.peek() > MIN) h.poll();
        if (h.size() >= 4) return true;
        h.add(t);
        return false;
    }

    // ---------------------------------------------------------------- envío
    private static String linea(String otro, String texto, String ref, String hacia) {
        if (otro.equals(TODOS)) return texto;
        return (hacia == null || hacia.equals(otro) ? "" : hacia + ">") + otro + ": " + texto + (ref == null ? "" : " #" + ref);
    }
    private static int bytes(String s) { return s.getBytes(StandardCharsets.UTF_8).length; }
    private static String hueco(String otro) { return otro.equals(TODOS) || otro.startsWith("@") ? null : HUECO; }

    /** Bytes que quedan para el texto. Tiene que caber también cuando lo lleve otra estación. */
    public synchronized int sitio(String otro) { return Modem.BYTES - bytes(linea(otro, yo() + "» ", "00", hueco(otro))); }

    private static String recorta(String delante, String texto, String otro) {
        int hay = Modem.BYTES - bytes(linea(otro, delante, "00", hueco(otro)));
        if (bytes(texto) <= hay) return delante + texto;
        StringBuilder b = new StringBuilder(texto);
        while (bytes(b.toString()) > hay - 3) b.setLength(b.offsetByCodePoints(b.length(), -1));
        return delante + b + "…";
    }

    /** Lo que escribe la persona. Devuelve el número del mensaje. */
    public synchronized long manda(String otro, String texto) { return escribe(otro, texto, false); }

    private long escribe(String otro, String texto, boolean auto) {
        otro = otro.trim().toUpperCase(Locale.ROOT);
        texto = texto.trim();
        if (yo().isEmpty()) throw new Aviso("Primero ponle nombre a tu estación");
        if (otro.equals(yo())) throw new Aviso("Ese es el nombre de tu propia estación");
        if (!otro.equals(TODOS) && !GRUPO.matcher(otro).matches() && !NOMBRE.matcher(otro).matches()) throw new Aviso("Nombre de estación o de grupo no válido");
        if (texto.isEmpty()) throw new Aviso("Escribe algo");
        if (auto) texto = recorta(yo() + "» ", texto, otro).substring(yo().length() + 2);
        if (bytes(texto) > sitio(otro)) {
            List<String> v = Partes.trocea(texto, ref(azar.nextInt(1296)));
            if (v == null) throw new Aviso("El mensaje es demasiado largo: caben unas 900 letras. Mándalo en dos veces");
            long n = 0;
            for (String x : v) n = encola(otro, x, false);
            return n;
        }
        return encola(otro, texto, auto);
    }

    private long encola(String otro, String texto, boolean auto) {
        Mensaje m = new Mensaje();
        m.clase = Mensaje.MIO; m.otro = otro; m.autor = yo(); m.texto = texto; m.hora = aire.ahora(); m.ref = azar.nextInt(1296); m.auto = auto;
        nuevo(m);
        return m.n;
    }

    /** Una nota en la conversación con uno mismo. No se transmite. */
    public synchronized void apunta(String texto) {
        texto = texto.trim();
        if (texto.isEmpty() || texto.length() > 10_000) throw new Aviso("La nota debe tener entre 1 y {n} caracteres", "10000");
        Mensaje m = new Mensaje();
        m.clase = Mensaje.MIO; m.otro = NOTAS; m.autor = yo(); m.texto = texto; m.hora = aire.ahora(); m.estado = "nota";
        nuevo(m);
    }

    public synchronized void borraNota(long n) {
        Mensaje m = mensajes.get(n);
        if (m == null || !m.otro.equals(NOTAS)) return;
        mensajes.remove(n);
        almacen.borra(m);
        oyente.cambio("{\"t\":\"borrado\",\"n\":" + n + "}");
    }

    /** La conversación entera, para buscar en ella: a la pantalla solo van los últimos mensajes. */
    public synchronized String historial(String otro) {
        List<String> v = new ArrayList<>();
        for (Mensaje m : mensajes.values()) if (m.clase <= Mensaje.OIDO && m.otro.equals(otro)) v.add(m.json());
        return "{\"t\":\"historial\",\"otro\":" + Json.q(otro) + ",\"mensajes\":" + Json.lista(v) + "}";
    }

    // ---------------------------------------------------------------- copia de seguridad
    private static String num(double x) { return x == Math.rint(x) && Math.abs(x) < 1e15 ? "" + (long) x : "" + x; }

    public synchronized Map<String, String> copia(String version) {
        List<String> ms = new ArrayList<>(), ag = new ArrayList<>(), ll = new ArrayList<>(), aj = new ArrayList<>();
        for (Mensaje m : mensajes.values()) if (m.clase <= Mensaje.OIDO)
            ms.add("{\"otro\":" + Json.q(m.otro) + ",\"mio\":" + (m.clase == Mensaje.MIO ? 1 : 0) + ",\"texto\":" + Json.q(m.texto) + ",\"hora\":" + num(m.hora / 1000.0) + ",\"estado\":" + Json.q(m.estado)
                    + ",\"snr\":" + m.snr + ",\"autor\":" + Json.q(m.autor) + ",\"via\":" + (m.via.isEmpty() ? "null" : Json.q(m.via)) + ",\"leido\":" + (m.leido ? 1 : 0) + ",\"auto\":" + (m.auto ? 1 : 0)
                    + ",\"red\":\"rattlegram\",\"modo\":\"ratt\"}");
        for (Contacto c : contactos.values())
            ag.add("{\"indicativo\":" + Json.q(c.indicativo) + ",\"localizador\":" + (c.zona.isEmpty() ? "null" : Json.q(c.zona)) + ",\"oido\":" + (c.oido > 0 ? num(c.oido / 1000.0) : "null") + ",\"snr\":" + c.snr
                    + ",\"nota\":" + Json.q(c.nota) + ",\"red\":\"rattlegram\"}");
        for (Map.Entry<String, String> e : cfg.entrySet()) {
            aj.add(Json.q(e.getKey()) + ":" + Json.q(e.getValue()));
            if (e.getKey().startsWith("llave:") && !e.getValue().isEmpty()) {
                String i = e.getKey().substring(6);
                ll.add(Json.q(i) + ":{\"clave\":" + Json.q(e.getValue()) + ",\"n\":" + largo("llave_n:" + i) + "}");
            }
        }
        Map<String, String> r = new LinkedHashMap<>();
        r.put("copia", "{\"programa\":\"android\",\"version\":" + Json.q(version) + ",\"fecha\":" + num(aire.ahora() / 1000.0) + ",\"formato\":" + Copia.FORMATO + "}");
        r.put("mensajes", Json.lista(ms));
        r.put("agenda", Json.lista(ag));
        r.put("comun", "{\"nombre\":" + Json.q(yo()) + ",\"localizador\":" + Json.q(ajuste("zona", "")) + ",\"info\":" + Json.q(ajuste("info", "")) + ",\"grupos\":" + Json.q(ajuste("grupos", ""))
                + ",\"mando\":" + Json.q(ajuste("mando", "")) + ",\"mando_n\":" + largo("mando_n") + ",\"llaves\":{" + Json.une(",", ll) + "}}");
        r.put("ajustes", "{" + Json.une(",", aj) + "}");
        return r;
    }

    public void exporta(java.io.OutputStream s, String version) throws java.io.IOException { Copia.escribe(s, copia(version)); }

    /** Suma los mensajes y la agenda de una copia. Lo que estaba sin salir queda cancelado: no puede ponerse a transmitir solo. */
    public int importa(java.io.InputStream s) throws java.io.IOException {
        Map<String, Object> d = Copia.lee(s);
        int[] n = {0};
        synchronized (this) {
            calla();
            try { almacen.lote(() -> n[0] = une(d)); }
            catch (ClassCastException | IllegalArgumentException e) { throw Copia.mala(); }
            avisaCfg();
        }
        oyente.cambio(todo());
        return n[0];
    }

    private int une(Map<String, Object> d) {
        Map<?, ?> x = (Map<?, ?>) d.get("comun"), aj = (Map<?, ?>) d.get("ajustes");
        boolean propia = Copia.texto((Map<?, ?>) d.get("copia"), "programa").equals("android");
        Set<String> hay = new HashSet<>();
        for (Mensaje m : mensajes.values()) if (m.clase <= Mensaje.OIDO) hay.add(m.clase + "|" + m.otro + "|" + m.hora / 1000 + "|" + m.texto);
        List<Mensaje> v = new ArrayList<>(mensajes.values());
        int nuevos = 0;
        for (Object o : (List<?>) d.get("mensajes")) {
            Map<?, ?> f = (Map<?, ?>) o;
            Mensaje m = new Mensaje();
            m.clase = Copia.numero(f, "mio") != 0 ? Mensaje.MIO : Mensaje.OIDO;
            m.otro = Copia.texto(f, "otro"); m.texto = Copia.texto(f, "texto"); m.autor = Copia.texto(f, "autor"); m.via = Copia.texto(f, "via");
            m.hora = Math.round(Copia.numero(f, "hora") * 1000); m.snr = (int) Copia.numero(f, "snr"); m.leido = Copia.numero(f, "leido") != 0; m.auto = Copia.numero(f, "auto") != 0;
            m.estado = Copia.texto(f, "estado");
            if (m.estado.equals("guardado")) m.estado = "enviado";
            if (!Copia.QUIETOS.contains(m.estado)) m.estado = m.clase == Mensaje.MIO ? "cancelado" : "recibido";
            if (m.otro.isEmpty() || m.otro.length() > 20 || m.hora <= 0 || !hay.add(m.clase + "|" + m.otro + "|" + m.hora / 1000 + "|" + m.texto)) continue;
            v.add(m);
            nuevos++;
        }
        for (Object o : (List<?>) d.get("agenda")) {
            Map<?, ?> f = (Map<?, ?>) o;
            String i = Copia.texto(f, "indicativo").toUpperCase(Locale.ROOT), z = Copia.texto(f, "localizador").toUpperCase(Locale.ROOT);
            if (!NOMBRE.matcher(i).matches() || i.equals(yo())) continue;
            boolean nueva = !contactos.containsKey(i);
            Contacto c = contacto(i);
            if (nueva) { c.zona = z.length() >= 6 && ZONA.matcher(z.substring(0, 6)).matches() ? z.substring(0, 6) : ""; c.oido = Math.round(Copia.numero(f, "oido") * 1000); c.snr = (int) Copia.numero(f, "snr"); }
            if (c.nota.isEmpty()) { String t = Copia.texto(f, "nota"); c.nota = t.substring(0, Math.min(60, t.length())); }
            almacen.guarda(c);
        }
        // los mensajes van por número: se vuelven a numerar por su hora
        if (nuevos > 0) {
            for (Mensaje m : mensajes.values()) almacen.borra(m);
            Collections.sort(v, (a, b) -> Long.compare(a.hora, b.hora));
            v = v.subList(Math.max(0, v.size() - 6000), v.size());
            mensajes.clear(); pendientes.clear();
            siguiente = 1;
            for (Mensaje m : v) { m.n = siguiente++; mensajes.put(m.n, m); if (m.pendiente()) pendientes.put(m.n, m); almacen.guarda(m); }
        }
        // ajustes: de una copia de Android, todos; de una de ordenador, lo común si aquí falta. Los números del mando nunca van hacia atrás
        if (propia) {
            for (Map.Entry<?, ?> e : aj.entrySet()) {
                String k = (String) e.getKey();
                if (k.matches("mando|mando_n|parado|llave:.*|llave_n:.*")) continue;
                try { ajusta(k, (String) e.getValue()); } catch (Aviso a) { /* de otra versión: se queda como estaba */ }
            }
        } else if (yo().isEmpty()) {
            for (String[] k : new String[][]{{"nombre", "nombre"}, {"zona", "localizador"}, {"info", "info"}, {"grupos", "grupos"}})
                try { if (!Copia.texto(x, k[1]).isEmpty()) ajusta(k[0], Copia.texto(x, k[1])); } catch (Aviso a) { /* no vale aquí */ }
        }
        String c = Mando.limpia(Copia.texto(x, "mando"));
        if (c != null && !c.isEmpty() && (propia || ajuste("mando", "").isEmpty())) {
            apuntaAjuste("mando", c);
            apuntaAjuste("mando_n", "" + Math.max(largo("mando_n"), (long) Copia.numero(x, "mando_n")));
        }
        Object ll = x.get("llaves");
        if (ll instanceof Map) for (Map.Entry<?, ?> e : ((Map<?, ?>) ll).entrySet()) {
            String i = (String) e.getKey(), k = Mando.limpia(Copia.texto((Map<?, ?>) e.getValue(), "clave"));
            if (k == null || k.isEmpty() || !NOMBRE.matcher(i).matches() || i.equals(yo())) continue;
            apuntaAjuste("llave:" + i, k);
            apuntaAjuste("llave_n:" + i, "" + Math.max(largo("llave_n:" + i), (long) Copia.numero((Map<?, ?>) e.getValue(), "n")));
        }
        return nuevos;
    }

    public synchronized void reintenta(long n) {
        Mensaje m = mensajes.get(n);
        if (m == null || m.clase != Mensaje.MIO || !(m.estado.equals("espera") || m.estado.equals("fallo") || m.estado.equals("cancelado") || m.estado.equals("enviado"))) return;
        m.ultimo = 0; m.hora = aire.ahora();
        fallos.remove(m.otro);
        pon(m, "cola");
    }

    public synchronized void cancela(long n) {
        Mensaje m = mensajes.get(n);
        if (m != null && m.clase == Mensaje.MIO && (m.estado.equals("cola") || m.estado.equals("espera"))) pon(m, "cancelado");
    }

    /** Botón de anunciarse. */
    public synchronized void anunciate() {
        if (yo().isEmpty()) throw new Aviso("Primero ponle nombre a tu estación");
        anuncioEn = 0;
    }

    private void programaAnuncio(long cuando) { if (anuncioEn < 0 || cuando < anuncioEn) anuncioEn = cuando; }

    private void novedad() {                        // que los demás sepan que se llega a ella por aquí
        if (!reenvio() || numero("anuncio", 15) == 0) return;
        eco = true;
        programaAnuncio(Math.max(aire.ahora(), anuncioUlt + 5 * MIN) + 15_000 + azar.nextInt(45_000));
    }

    private List<String> oye() {
        List<Contacto> v = new ArrayList<>(vecinas().values());
        Collections.sort(v, (a, b) -> b.snr - a.snr);
        List<String> r = new ArrayList<>();
        for (Contacto c : v) if (indicativo(c.indicativo)) r.add(c.indicativo);
        return r;
    }

    private String lineaAnuncio() {
        String z = ajuste("zona", "");
        StringBuilder t = new StringBuilder("QTH ").append(z.isEmpty() ? "-" : z).append(repetidor() ? " RPT" : "");
        if (!reenvio()) return t.toString();
        List<List<String>> niveles = new ArrayList<>();
        niveles.add(oye());
        for (int i = 1; i < SALTOS; i++) niveles.add(new ArrayList<>());
        for (Map.Entry<String, Object[]> e : alcance().entrySet()) if ((int) e.getValue()[0] < SALTOS) niveles.get((int) e.getValue()[0]).add(e.getKey());
        while (!niveles.isEmpty() && niveles.get(niveles.size() - 1).isEmpty()) niveles.remove(niveles.size() - 1);
        for (int k = 0; k < niveles.size(); k++) {
            t.append(k == 0 ? " HEARING" : " VIA");
            for (String i : niveles.get(k)) if (t.length() + i.length() < Modem.BYTES - 10) t.append(' ').append(i);
        }
        return t.toString();
    }

    // ---------------------------------------------------------------- turnos
    public synchronized void tic() {
        long t = aire.ahora();
        if (t - repaso > 500) {
            repaso = t;
            avisaCambios();
            long h = largo("parado");
            if (h > 0 && h <= t) reanuda();         // acabó la parada que se pidió por horas
        }
        if (aire.emitiendo()) { transmitia = true; return; }
        if (transmitia) {
            transmitia = false;
            libreDesde = t;
            if (trabajo != null && trabajo.alAire) acaba(trabajo, t);
        }
        boolean ocupado = aire.ocupado();
        if (ocupado || t < reservado) libreDesde = t;
        if (yo().isEmpty() || pausada) return;
        if (!vales.isEmpty()) {                     // cuando el VOX del otro haya soltado
            if (t >= oidoEn + espera() && t >= reservado) {
                String v = vales.iterator().next();
                vales.remove(v);
                emite(v);
            }
            return;
        }
        if (trabajo == null) trabajo = busca(t);
        Trabajo j = trabajo;
        if (j == null) return;
        if (j.enAntena) {                           // esperando el ✓
            if (t < j.limite || t < reservado) return;
            j.intento++;
            if (j.intento < INTENTOS) { j.buscaHueco(t); return; }
            fallos.put(j.hacia, t);
            trabajo = null;
            if (j.repaso) { pon(j.m, "camino"); return; }
            String otra = ruta(j.m.otro, vetadas(j.m), j.m.clase == Mensaje.MIO);
            pon(j.m, otra != null && !otra.equals(j.m.otro) && !otra.equals(j.hacia) ? "cola" : "espera");
            return;
        }
        if (t < j.desde || t < reservado || (t - libreDesde <= j.margen && t < j.tope)) return;
        if (j.m != null) pon(j.m, "enviando");
        j.alAire = true;
        emite(j.linea);
    }

    private void emite(String linea) { aire.emite(linea, yo()); transmitia = true; }

    private void acaba(Trabajo j, long t) {
        j.alAire = false;
        if (j.m == null) {
            trabajo = null;
            anuncioUlt = t;
            int cada = numero("anuncio", 15);
            // dos que no se oyen entre sí pueden haber chocado: tras una novedad se repite una vez
            if (cada > 0) programaAnuncio(t + (eco ? (long) (5 * MIN * (1 + 1.5 * azar.nextDouble())) : (long) (cada * MIN * (0.9 + 0.2 * azar.nextDouble()))));
            eco = false;
            return;
        }
        j.m.ultimo = t;
        j.m.intentos++;
        if (!j.confirma) {
            trabajo = null;
            pon(j.m, j.m.clase == Mensaje.MIO ? "enviado" : "hecho");
            return;
        }
        j.enAntena = true;
        j.limite = t + espera() + previo() + Modem.MS + 3000;
        almacen.guarda(j.m);
    }

    private static Collection<String> vetadas(Mensaje m) { return m.clase == Mensaje.PASO ? Arrays.asList(m.autor, m.previo) : new ArrayList<>(); }

    private Trabajo busca(long t) {
        if (anuncioEn >= 0 && t >= anuncioEn) {
            boolean manual = anuncioEn == 0;
            anuncioEn = -1;
            if (manual || numero("anuncio", 15) > 0) {
                Trabajo j = new Trabajo();
                j.linea = lineaAnuncio();
                j.buscaHueco(t);
                return j;
            }
        }
        for (Mensaje m : new ArrayList<>(pendientes.values())) {
            // una orden atrasada haría algo que ya no se quiere
            if (t - m.hora > 72 * HORA || (t - m.hora > Mando.VIDA && Mando.LLEVADO.matcher(m.texto).matches()) || (m.clase == Mensaje.REPITE && t - m.hora > 3 * MIN)) { pon(m, "fallo"); continue; }
            if (m.clase >= Mensaje.PASO && parado()) continue;       // se queda guardado hasta que se reanude
            // en camino y sin noticias: el ✓✓ pudo perderse. Se le repite a quien lo lleva, que contesta si ya llegó
            boolean repaso = m.estado.equals("camino") && m.clase == Mensaje.MIO && !m.via.isEmpty() && m.repasos < 2 && t - m.ultimo > (m.repasos + 1) * 90_000L
                    && vecinas().containsKey(m.via);
            boolean toca = repaso || m.estado.equals("cola") || (m.estado.equals("espera") && t - m.ultimo > MIN && lista(m, t));
            if (!toca) continue;
            boolean difusion = m.otro.equals(TODOS) || m.otro.startsWith("@");
            if (m.ultimo == 0) fallos.remove(m.otro);       // primer intento, o la persona pide probar ya
            String hacia = repaso ? m.via : difusion ? m.otro : ruta(m.otro, vetadas(m), m.clase == Mensaje.MIO);
            if (hacia == null) { m.ultimo = t; pon(m, "espera"); continue; }
            Contacto c = vecinas().get(hacia);
            Trabajo j = new Trabajo();
            j.m = m;
            j.hacia = hacia;
            if (j.repaso = repaso) m.repasos++;
            // a quien usa la app original no se le pide confirmación: no la daría, y se le repetiría el mensaje sin motivo
            j.confirma = !difusion && (c == null || c.radiochat);
            j.linea = linea(m.otro, m.texto, j.confirma ? ref(m.ref) : null, difusion ? null : hacia);
            j.buscaHueco(t);
            return j;
        }
        return null;
    }

    /** ¿Toca volver a intentar uno que estaba en espera? */
    private boolean lista(Mensaje m, long t) {
        String hacia = ruta(m.otro, vetadas(m), m.clase == Mensaje.MIO);
        if (hacia == null) return false;
        if (!hacia.equals(m.otro)) return true;     // hay por quién, y ha vuelto a oírse desde que falló
        Contacto c = contactos.get(m.otro);
        return (c != null && Math.max(c.oido, c.sabida) > m.ultimo) || t - m.ultimo > VIGENCIA;
    }

    /** Mientras se ajustan los volúmenes: se sigue recibiendo, pero no se transmite nada por cuenta propia. */
    public synchronized void pausa(boolean si) {
        pausada = si;
        if (trabajo != null && !trabajo.enAntena && !trabajo.alAire) trabajo.buscaHueco(aire.ahora());
    }

    /** Botón Parar: olvida lo que se estaba transmitiendo. El audio lo corta quien llama. */
    public synchronized void calla() {
        vales.clear();
        if (trabajo != null && trabajo.m != null) {
            Mensaje m = trabajo.m;
            m.ultimo = aire.ahora();
            pon(m, trabajo.repaso ? "camino" : m.clase == Mensaje.MIO ? "cancelado" : m.clase == Mensaje.PASO ? "espera" : "fallo");
        }
        trabajo = null;
    }

    // ---------------------------------------------------------------- mensajes y agenda
    private void nuevo(Mensaje m) {
        m.n = siguiente++;
        mensajes.put(m.n, m);
        if (m.pendiente()) pendientes.put(m.n, m);
        almacen.guarda(m);
        if (m.clase <= Mensaje.OIDO) oyente.cambio("{\"t\":\"mensaje\",\"m\":" + m.json() + "}");
        if (mensajes.size() > 6000) {               // los más viejos se olvidan
            long n = mensajes.keySet().iterator().next();
            pendientes.remove(n);
            almacen.borra(mensajes.remove(n));
        }
    }

    private void pon(Mensaje m, String estado) {
        m.estado = estado;
        if (m.pendiente()) pendientes.put(m.n, m); else pendientes.remove(m.n);
        almacen.guarda(m);
        if (m.clase <= Mensaje.OIDO) oyente.cambio("{\"t\":\"mensaje\",\"m\":" + m.json() + "}");
    }

    public synchronized void leido(String otro) {
        for (Mensaje m : mensajes.values()) if (m.clase == Mensaje.OIDO && !m.leido && m.otro.equals(otro)) { m.leido = true; almacen.guarda(m); }
    }

    public synchronized void vacia(String otro) {
        for (Mensaje m : new ArrayList<>(mensajes.values()))
            if (m.clase <= Mensaje.OIDO && m.otro.equals(otro) && (trabajo == null || trabajo.m != m)) {
                mensajes.remove(m.n); pendientes.remove(m.n); almacen.borra(m);
            }
        oyente.cambio(todo());
    }

    public synchronized void anota(String ind, String nota) {
        ind = ind.trim().toUpperCase(Locale.ROOT);
        nota = nota.trim().replaceAll("\\s+", " ");
        if (!NOMBRE.matcher(ind).matches() || ind.equals(yo())) throw new Aviso("Nombre de estación no válido, por ejemplo 30XYZ123");
        if (nota.length() > 60) throw new Aviso("La nota admite 60 caracteres como máximo");
        Contacto c = contacto(ind);
        c.nota = nota;
        almacen.guarda(c);
        avisaCambios();
    }

    public synchronized void olvida(String ind) {
        Contacto c = contactos.remove(ind);
        if (c != null) almacen.borra(c);
        enlaces.remove(ind);
        enlazada.remove(ind);
        avisaCambios();
    }

    // ---------------------------------------------------------------- para la pantalla
    private void avisaCambios() {
        String c = "{\"t\":\"contactos\",\"v\":" + contactosJson() + "}", e = estadoJson();
        if (!c.equals(antesContactos)) oyente.cambio(antesContactos = c);
        if (!e.equals(antesEstado)) oyente.cambio(antesEstado = e);
    }

    private String contactosJson() {
        long t = aire.ahora();
        Map<String, Object[]> lejos = alcance();
        List<String> v = new ArrayList<>();
        for (Contacto c : contactos.values()) {
            Object[] a = lejos.get(c.indicativo);
            v.add("{\"i\":" + Json.q(c.indicativo) + ",\"zona\":" + Json.q(c.zona) + ",\"nota\":" + Json.q(c.nota) + ",\"oido\":" + c.oido + ",\"snr\":" + c.snr
                    + ",\"directa\":" + (c.oido > 0 && t - c.oido < VIGENCIA) + ",\"radiochat\":" + c.radiochat + ",\"repetidor\":" + (t - c.repetidor < VIGENCIA)
                    + (a == null ? "" : ",\"saltos\":" + a[0] + ",\"via\":" + Json.q((String) a[1])) + "}");
        }
        return Json.lista(v);
    }

    private String estadoJson() {
        long t = aire.ahora();
        int repite = 0, lleva = 0, guarda = 0;
        for (Mensaje m : mensajes.values()) {
            if (t - m.hora > 24 * HORA) continue;
            if (m.clase == Mensaje.REPITE && m.estado.equals("hecho")) repite++;
            if (m.clase == Mensaje.PASO) { if (m.estado.equals("hecho")) lleva++; else if (m.pendiente()) guarda++; }
        }
        return "{\"t\":\"estado\",\"canal\":\"" + (aire.emitiendo() ? "tx" : aire.ocupado() || t < reservado ? "ocupado" : "libre")
                + "\",\"repite\":" + repite + ",\"lleva\":" + lleva + ",\"guarda\":" + guarda + "}";
    }

    private String cfgJson() {
        String[] d = {"nombre", "", "zona", "", "info", "", "grupos", "", "nivel", "80", "previo", "600", "espera", "1500", "anuncio", "15",
                "reenvio", "1", "repetidor", "0", "contesta", "1", "entrada", "", "salida", "", "avisos", "todo", "seguir", "0", "volumen", "80", "asistente", "0",
                "mando", "", "parado", "0", "arranque", "0", "idioma", ""};
        StringBuilder b = new StringBuilder("{");
        for (int i = 0; i < d.length; i += 2) b.append(i > 0 ? "," : "").append(Json.q(d[i])).append(':').append(Json.q(ajuste(d[i], d[i + 1])));
        // de las claves de otras solo se dice cuáles hay
        List<String> v = new ArrayList<>();
        for (Map.Entry<String, String> e : cfg.entrySet()) if (e.getKey().startsWith("llave:") && !e.getValue().isEmpty()) v.add(e.getKey().substring(6));
        return b.append(",\"llaves\":").append(Json.q(Json.une(" ", v))).append('}').toString();
    }

    public synchronized String todo() {
        List<String> v = new ArrayList<>();
        for (Mensaje m : mensajes.values()) if (m.clase <= Mensaje.OIDO) v.add(m.json());
        antesEstado = antesContactos = "";          // que se vuelvan a mandar
        return "{\"t\":\"todo\",\"cfg\":" + cfgJson() + ",\"contactos\":" + contactosJson() + ",\"mensajes\":" + Json.lista(v.subList(Math.max(0, v.size() - 3000), v.size())) + "}";
    }

    /** Lo mismo que oyen los demás en un anuncio; para las pruebas. */
    synchronized String verAnuncio() { return lineaAnuncio(); }
    synchronized List<Mensaje> verMensajes() { return new ArrayList<>(mensajes.values()); }
    synchronized Map<String, Object[]> verAlcance() { return alcance(); }
}
