package org.radiochat.android.nucleo;

import java.util.*;

/** La lógica de la red, sin audio y con el tiempo acelerado. */
public class PruebaRed {
    static int mal;
    static void ok(String que, boolean bien, Object... x) { System.out.println((bien ? "OK   " : "MAL  ") + que + " " + (x.length == 0 ? "" : Arrays.toString(x))); if (!bien) mal++; }
    static Mensaje ultimo(Canal.Punto p, String texto) { for (Mensaje m : p.llegados) if (m.texto.equals(texto)) return m; return null; }
    static String estado(Canal.Punto p, String texto) { String r = ""; for (Mensaje m : p.e.verMensajes()) if (m.clase == Mensaje.MIO && m.texto.equals(texto)) r = m.estado; return r; }
    static long veces(Canal.Punto p, String texto) { return p.llegados.stream().filter(m -> m.texto.equals(texto)).count(); }

    static void directo() {
        Canal c = new Canal(1); Canal.Punto a = c.nueva("30A1", "zona", "IN80DK"), b = c.nueva("30B1", "info", "En casa"), app = c.nueva(null);
        c.unen(a, b); c.unen(a, app); c.unen(b, app);
        a.e.manda("30B1", "hola ¿qué tal? 😀"); double s = c.hasta(() -> estado(a, "hola ¿qué tal? 😀").equals("entregado"), 60);
        ok("directo", s > 0 && ultimo(b, "hola ¿qué tal? 😀").otro.equals("30A1"), s);
        a.e.manda("30B1", "INFO?"); ok("INFO?", c.hasta(() -> ultimo(a, "INFO: En casa") != null, 60) > 0);
        c.pasa(20000); app.emite("30B1, me lees?", "PACO"); ok("la app a mano", c.hasta(() -> ultimo(b, "me lees?") != null && ultimo(b, "me lees?").otro.equals("PACO"), 10) > 0);
        b.e.manda("PACO", "sí"); ok("contestar a la app, una vez y sin #", c.hasta(() -> estado(b, "sí").equals("enviado"), 30) > 0 && b.dicho.contains("PACO: sí"));
        c.pasa(10000); app.emite("buenas a todos", "ANONYMOUS"); c.pasa(10000); ok("para todos", ultimo(a, "buenas a todos").otro.equals("TODOS") && ultimo(b, "buenas a todos") != null);
        app.emite("Nota: esto no es para NOTA", "PACO"); c.pasa(5000); ok("«Nota: …» no es una estación", ultimo(a, "Nota: esto no es para NOTA") != null);
        app.emite("", "30PING"); c.pasa(5000); ok("ping", a.e.verAnuncio().contains("30PING"), a.e.verAnuncio());
        String largo = String.join("", Collections.nCopies(2000, "ñ")); boolean no = false; try { a.e.manda("30B1", largo); } catch (Aviso e) { no = true; } ok("no deja mandar lo que no cabe", no, a.e.sitio("30B1"), a.e.sitio("TODOS"));
        String justo = String.join("", Collections.nCopies(a.e.sitio("30B1"), "x")); a.e.manda("30B1", justo); ok("lo más largo", c.hasta(() -> estado(a, justo).equals("entregado"), 60) > 0);
        c.pasa(3 * 3600_000); long n = a.dicho.stream().filter(x -> x.startsWith("QTH")).count(); ok("anuncios en 3 horas", n >= 11 && n <= 20, n);
        c.separa(a, b); a.e.manda("30B1", "¿sigues ahí?"); c.pasa(120000); ok("si no contesta, espera", estado(a, "¿sigues ahí?").equals("espera"), estado(a, "¿sigues ahí?")); c.unen(a, b); ok("y sale al volver a oírlo", c.hasta(() -> estado(a, "¿sigues ahí?").equals("entregado"), 1800) > 0);
    }

    static String junto(Canal.Punto p, String autor) {
        Map<Integer, java.util.regex.Matcher> v = new TreeMap<>(); int de = 0;
        for (Mensaje m : p.e.verMensajes()) { java.util.regex.Matcher x = Partes.PARTE.matcher(m.texto); if (m.clase == Mensaje.OIDO && m.autor.equals(autor) && x.matches()) { v.put(Integer.parseInt(x.group(1)), x); de = Integer.parseInt(x.group(2)); } }
        java.util.regex.Matcher[] w = new java.util.regex.Matcher[de]; v.forEach((k, x) -> w[k - 1] = x); return Partes.junta(w);
    }

    static void largos() {
        String t = "Aquí va un mensaje largo, con acentos y emojis 😀, que no cabe en una sola ráfaga de la radio. ".repeat(4).trim(), url = "https://ejemplo.org/" + "a1b2c3".repeat(50);
        for (String x : new String[]{t, url, "ñ".repeat(400), "uno\ndos ".repeat(40).trim()}) { StringBuilder b = new StringBuilder(); boolean bien = true; for (String p : Partes.trocea(x, "K7")) { java.util.regex.Matcher m = Partes.PARTE.matcher(p.trim()); bien &= m.matches() && p.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 117; b.append(b.length() > 0 ? m.group(4) : "").append(m.group(5)); } ok("partir y juntar", bien && b.toString().equals(x)); }
        Canal c = new Canal(31); Canal.Punto a = c.nueva("30A1"), r = c.nueva("30R1", "repetidor", "1"), b = c.nueva("30B1"); c.unen(a, r); c.unen(r, b); c.pasa(15 * 60_000);
        a.e.manda("30B1", t); ok("largo, por un repetidor", c.hasta(() -> junto(b, "30A1").equals(t), 300) > 0 && c.hasta(() -> a.e.verMensajes().stream().filter(m -> m.clase == Mensaje.MIO).allMatch(m -> m.estado.equals("entregado")), 120) > 0, junto(b, "30A1").length(), b.llegados.size());
        ok("se avisa al empezar y al acabar", b.llegados.size() == 2 && b.llegados.get(1).texto.equals(t), b.llegados.size());
        // para todos, y a uno le falta la segunda parte
        Canal d = new Canal(32); Canal.Punto p = d.nueva("30P1"), q = d.nueva("30Q1"); d.unen(p, q); p.e.manda("TODOS", t); d.hasta(() -> !junto(q, "30P1").isEmpty(), 60); d.separa(p, q); d.hasta(() -> p.dicho.stream().anyMatch(x -> x.startsWith("(2/")), 60); d.hasta(() -> p.desde < 0, 5); d.unen(p, q); d.pasa(120_000);
        String f = junto(q, "30P1"), id = p.dicho.stream().filter(x -> x.startsWith("(1/")).findFirst().get().substring(5, 7); ok("falta la segunda", f.contains("[…]") && !f.startsWith("[…]"), f); long antes = p.dicho.stream().filter(x -> x.startsWith("(")).count();
        q.e.manda("30P1", "PARTE? " + id + " 2"); ok("se pide y se repite solo esa", d.hasta(() -> junto(q, "30P1").equals(t), 120) > 0 && p.dicho.stream().filter(x -> x.startsWith("(")).count() == antes + 1);
        long n = p.dicho.size(); p.e.apunta("nota ".repeat(500)); d.pasa(30_000); ok("las notas no se transmiten", p.dicho.stream().skip(n).noneMatch(x -> x.contains("nota")) && p.e.verMensajes().stream().anyMatch(m -> m.otro.equals(Estacion.NOTAS) && m.estado.equals("nota")));
    }

    static void copia() {
        try {
            Canal c = new Canal(41); String k = "ABCDEFGH23456789", k2 = "ZZZZEFGH23456789"; Canal.Punto a = c.nueva("30A1", "zona", "IN80DK", "mando", k, "mando_n", "500", "llave:30R1", k2, "llave_n:30R1", "900"), b = c.nueva("30B1"); c.unen(a, b);
            a.e.manda("30B1", "hola \"tú\" \\ 😀\nadiós"); c.pasa(30_000); c.separa(a, b); a.e.manda("30B1", "sin salir"); a.e.apunta("una nota"); a.e.anota("30B1", "el vecino"); c.pasa(1000);
            java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream(); a.e.exporta(o, "1"); byte[] z = o.toByteArray();
            Canal d = new Canal(42); Canal.Punto n = d.nueva(null, "x", "y"); Memoria m = new Memoria("mando_n", "700"); Canal.Punto p = d.new Punto(); p.e = new Estacion(m, p, new Estacion.Oyente() { public void cambio(String j) { } public void llega(Mensaje x) { } }, new Random(1));
            int v = p.e.importa(new java.io.ByteArrayInputStream(z)); d.pasa(1000);
            ok("copia: mensajes", v == 3 && p.e.verMensajes().stream().anyMatch(x -> x.texto.equals("hola \"tú\" \\ 😀\nadiós") && x.estado.equals("entregado")), v);
            ok("lo pendiente queda cancelado", p.e.verMensajes().stream().filter(x -> x.texto.equals("sin salir")).allMatch(x -> x.estado.equals("cancelado")));
            ok("ajustes, claves y contadores", p.e.yo().equals("30A1") && p.e.valor("mando").equals(k) && p.e.valor("mando_n").equals("700") && p.e.clave("30R1").equals(k2) && p.e.valor("llave_n:30R1").equals("900") && m.c.get("30B1").nota.equals("el vecino"));
            ok("dos veces no duplica", p.e.importa(new java.io.ByteArrayInputStream(z)) == 0 && p.e.verMensajes().size() == 3);
            boolean no = false; try { p.e.importa(new java.io.ByteArrayInputStream("esto no es".getBytes())); } catch (Aviso e) { no = true; } ok("otro archivo, no", no);
        } catch (java.io.IOException e) { ok("copia", false, e); }
    }

    static void repetidor() {
        // cuatro valles y un alto: los de los valles solo oyen al repetidor
        Canal c = new Canal(2); Canal.Punto r = c.nueva("30RPT1", "repetidor", "1"), app = c.nueva(null); List<Canal.Punto> v = new ArrayList<>();
        for (int i = 1; i <= 4; i++) { Canal.Punto p = c.nueva("30V" + i); c.unen(p, r); v.add(p); } c.unen(app, r);
        c.pasa(15 * 60_000); ok("todos saben llegar a todos", v.stream().allMatch(p -> p.e.verAlcance().size() == 3), v.get(0).e.verAlcance().keySet());
        v.get(0).e.manda("30V3", "de valle a valle"); double s = c.hasta(() -> estado(v.get(0), "de valle a valle").equals("entregado"), 90); ok("dirigido por el repetidor", s > 0 && ultimo(v.get(2), "de valle a valle").via.equals("30RPT1"), s);
        ok("y no lo ven los demás", veces(v.get(1), "de valle a valle") == 0);
        v.get(1).e.manda("TODOS", "¿quién hay?"); c.pasa(30000); ok("para todos, repetido una vez", veces(v.get(0), "¿quién hay?") == 1 && veces(v.get(3), "¿quién hay?") == 1 && veces(r, "¿quién hay?") == 1, r.dicho.stream().filter(x -> x.contains("quién hay")).count());
        app.emite("hola desde la app", "PACO"); c.pasa(20000); ok("la app original, repetida", veces(v.get(0), "hola desde la app") == 1 && ultimo(v.get(0), "hola desde la app").autor.equals("PACO"));
        v.get(0).e.manda("30DESC9", "¿hay alguien?"); c.pasa(60000); ok("a un desconocido, el repetidor se hace cargo", estado(v.get(0), "¿hay alguien?").equals("camino"));
        Canal.Punto d = c.nueva("30DESC9"); c.unen(d, r); ok("y se lo da cuando aparece", c.hasta(() -> estado(v.get(0), "¿hay alguien?").equals("entregado"), 1200) > 0);
        long n = c.rafagas; c.pasa(3600_000); ok("una hora sin tráfico: pocas ráfagas", c.rafagas - n < 60, c.rafagas - n);
    }

    /** Un puente a otra radio se ofrece a llevar un mensaje que no iba por él, y avisa mucho después. */
    static void puente() {
        Canal c = new Canal(4); Canal.Punto a = c.nueva("30A1"), p = c.nueva(null); c.unen(a, p);
        a.e.manda("30CB1", "para la CB"); c.hasta(() -> a.dicho.size() > 0 && a.dicho.get(a.dicho.size() - 1).startsWith("30CB1:"), 90); String l = a.dicho.get(a.dicho.size() - 1), ref = l.substring(l.length() - 3);
        c.pasa(4000); p.emite("30A1: ✓ " + ref, "30P1"); c.pasa(4000); ok("un puente se ofrece a llevarlo", estado(a, "para la CB").equals("camino"), l);
        c.pasa(80000); p.emite("30A1: ✓✓ " + ref + " 30CB1", "30P1"); c.pasa(4000); ok("y avisa cuando llega", estado(a, "para la CB").equals("entregado"));
        a.e.manda("30CB2", "sin primer aviso"); c.pasa(90000); l = a.dicho.stream().filter(x -> x.contains("sin primer aviso")).findFirst().get(); p.emite("30A1: ✓✓ " + l.substring(l.length() - 3) + " 30CB2", "30P1"); c.pasa(4000); ok("vale el ✓✓ aunque se perdiera el ✓", estado(a, "sin primer aviso").equals("entregado"));
    }

    static void posicion() {
        ok("localizadores", Grid.de(40.4168, -3.7038, 6).equals("IN80DK") && Grid.de(40.4168, -3.7038, 10).startsWith("IN80DK") && Grid.de(-33.8568, 151.2153, 6).equals("QF56OD") && Grid.de(90, 180, 10).equals("RR99XX99XX") && Grid.de(-90, -180, 10).equals("AA00AA00AA"), Grid.de(40.4168, -3.7038, 10));
        double peor = 0; Random z = new Random(5); for (int i = 0; i < 20000; i++) { double a = z.nextDouble() * 170 - 85, b = z.nextDouble() * 360 - 180; String g = Grid.de(a, b, 10); double la = (g.charAt(1) - 'A') * 10 - 90 + (g.charAt(3) - '0') + (g.charAt(5) - 'A') / 24.0 + (g.charAt(7) - '0') / 240.0 + (g.charAt(9) - 'A' + .5) / 5760, lo = (g.charAt(0) - 'A') * 20 - 180 + (g.charAt(2) - '0') * 2 + (g.charAt(4) - 'A') / 12.0 + (g.charAt(6) - '0') / 120.0 + (g.charAt(8) - 'A' + .5) / 2880; peor = Math.max(peor, Math.hypot((la - a) * 111195, (lo - b) * 111195 * Math.cos(Math.toRadians(a)))); }
        ok("con 10 caracteres, error máximo en metros", peor < 25, Math.round(peor));
        ok("en el borde no va y viene", !Grid.fuera("IN80DK", 40.4168, -3.7500 + 0.0833 + 0.003) && Grid.fuera("IN80DK", 40.4168, -3.60) && Grid.fuera("", 40, -3));
        Canal c = new Canal(9); Canal.Punto a = c.nueva("30A1", "zona", "IN80DK"), b = c.nueva("30B1"); c.unen(a, b); c.pasa(6 * 60_000); a.dicho.clear(); a.e.ajusta("zona", "IN80EK"); c.pasa(6 * 60_000);
        ok("al cambiar de zona se anuncia", a.dicho.stream().anyMatch(x -> x.startsWith("QTH IN80EK")), a.dicho);
        a.dicho.clear(); for (int i = 0; i < 20; i++) { a.e.ajusta("zona", i % 2 == 0 ? "IN80DK" : "IN80EK"); c.pasa(60_000); } long n = a.dicho.stream().filter(x -> x.startsWith("QTH")).count(); ok("pero no más de una vez cada 5 minutos", n >= 3 && n <= 5, n);
    }

    static void dosRepetidores() {
        Canal c = new Canal(3); Canal.Punto r1 = c.nueva("30R1", "repetidor", "1"), r2 = c.nueva("30R2", "repetidor", "1"), a = c.nueva("30A1"), b = c.nueva("30B1"), m = c.nueva("30M1");
        c.unen(r1, r2); c.unen(a, r1); c.unen(b, r2); c.unen(m, r1); c.unen(m, r2); c.pasa(15 * 60_000);
        a.e.manda("TODOS", "de punta a punta"); c.pasa(60000); long n = c.puntos.stream().flatMap(p -> p.dicho.stream()).filter(x -> x.contains("de punta a punta")).count();
        ok("dos repetidores: llega, sin bucles ni repetidos", veces(b, "de punta a punta") == 1 && veces(m, "de punta a punta") == 1 && n == 3, n);
        a.e.manda("30B1", "por los dos"); double s = c.hasta(() -> estado(a, "por los dos").equals("entregado"), 120); ok("dirigido por los dos", s > 0 && veces(b, "por los dos") == 1, s);
    }

    /** Muchos mensajes con pérdidas: ni se pierden sin avisar, ni llegan dos veces, ni se atasca. */
    static void trajin() {
        int total = 0, entregados = 0, dobles = 0, perdidos = 0;
        for (int k = 0; k < 6; k++) {
            Canal c = new Canal(100 + k); c.pierde = 0.1; Canal.Punto r = c.nueva("30RPT1", "repetidor", "1"); List<Canal.Punto> v = new ArrayList<>();
            for (int i = 1; i <= 5; i++) { Canal.Punto p = c.nueva("30V" + i); c.unen(p, r); if (i > 1 && i % 2 == 0) c.unen(p, v.get(i - 2)); v.add(p); }
            c.pasa(15 * 60_000); Random z = new Random(k); List<Object[]> l = new ArrayList<>();
            for (int i = 0; i < 25; i++) { int a = z.nextInt(5), b = (a + 1 + z.nextInt(4)) % 5; String t = "mensaje " + k + "-" + i; v.get(a).e.manda("30V" + (b + 1), t); l.add(new Object[]{a, b, t}); c.pasa(20000 + z.nextInt(60000)); }
            c.pasa(3 * 3600_000);
            for (Object[] x : l) { total++; long n = veces(v.get((int) x[1]), (String) x[2]); if (n > 1) dobles++; if (n == 0) { perdidos++; for (Canal.Punto p : c.puntos) for (Mensaje m : p.e.verMensajes()) if (m.texto.endsWith((String) x[2])) System.out.println("     perdido: " + p.e.yo() + " " + m.json() + " " + m.previo + " ref " + m.ref); for (Canal.Punto p : c.puntos) for (String q : p.dicho) if (q.contains(x[2] + " ")) System.out.println("     dijo " + p.e.yo() + ": " + q); } if (estado(v.get((int) x[0]), (String) x[2]).equals("entregado")) entregados++; }
        }
        ok("150 mensajes con un 10 % de ráfagas perdidas", dobles == 0 && perdidos == 0, "llegan " + (total - perdidos), "con ✓✓ " + entregados, "dobles " + dobles);
    }

    static boolean hay(Canal.Punto p, String trozo) { return p.llegados.stream().anyMatch(m -> m.auto && m.texto.contains(trozo)); }

    /** Mando a distancia, a través de un repetidor, con intentos de engañarlo. */
    static void mando() {
        ok("firma igual que en el ordenador", Mando.firma("ABCDEFGH23456789", "O", "30A1", "30RPT1", "RPT OFF 8H", 1_800_000_000L).equals("MANDO RPT OFF 8H TRO8W0 6SFKHHME"), Mando.firma("ABCDEFGH23456789", "O", "30A1", "30RPT1", "RPT OFF 8H", 1_800_000_000L));
        ok("clave", Mando.limpia("abcd-efgh 2345-6789").equals("ABCDEFGH23456789") && Mando.limpia("ABCD") == null && Mando.limpia("ABCDEFGH2345678O") == null && Mando.limpia(Mando.nueva(new Random())) != null);
        String k = "ABCDEFGH23456789";
        Canal c = new Canal(21); Canal.Punto r = c.nueva("30RPT1", "repetidor", "1", "mando", k), a = c.nueva("30A1"), b = c.nueva("30B1"), malo = c.nueva(null); c.unen(a, r); c.unen(b, r); c.unen(malo, r); c.unen(malo, a); c.pasa(5 * 60_000);
        boolean no = false; try { a.e.ordena("30RPT1", "ESTADO"); } catch (Aviso e) { no = true; } ok("sin clave no se puede mandar", no);
        a.e.llave("30RPT1", "abcd-efgh-2345-6789"); a.e.ordena("30RPT1", "ESTADO"); ok("estado", c.hasta(() -> hay(a, "MANDO OK RPT ON "), 60) > 0);
        c.pasa(20000); a.e.ordena("30RPT1", "RPT OFF"); ok("apagar", c.hasta(() -> hay(a, "MANDO OK RPT OFF "), 60) > 0);
        String vieja = a.dicho.stream().filter(x -> x.contains("MANDO RPT OFF")).findFirst().get();
        c.pasa(20000); r.dicho.clear(); b.e.manda("TODOS", "nadie me repite"); c.pasa(60000); ok("apagado: no repite", veces(a, "nadie me repite") == 0 && veces(r, "nadie me repite") == 1);
        b.e.manda("30A1", "ni me lleva"); c.pasa(90000); ok("ni se compromete a llevar", r.dicho.stream().noneMatch(x -> x.contains("✓") || x.contains("ni me lleva")), r.dicho);
        a.e.ordena("30RPT1", "RPT ON"); ok("encender", c.hasta(() -> r.dicho.stream().anyMatch(x -> x.contains("MANDO OK RPT ON")), 60) > 0); c.pasa(120000);
        b.e.manda("TODOS", "ahora sí"); c.pasa(30000); ok("encendido: repite", veces(a, "ahora sí") == 1);
        // repetir por radio la orden de apagar que se oyó antes, igual y con otra referencia
        malo.emite(vieja, "30A1"); c.pasa(20000); malo.emite(vieja.substring(0, vieja.length() - 2) + "ZZ", "30A1"); c.pasa(30000); ok("una orden usada no vale otra vez", r.e.verAnuncio().contains(" RPT"), r.dicho.get(r.dicho.size() - 1));
        malo.emite("30RPT1: " + Mando.firma("BBBBBBBB22222222", "O", "30A1", "30RPT1", "RPT OFF", c.t / 1000 + 99) + " #AB", "30A1"); c.pasa(20000); ok("con otra clave, tampoco", r.e.verAnuncio().contains(" RPT") && !r.llegados.get(r.llegados.size() - 1).auto);
        malo.emite("30RPT1: " + Mando.firma(k, "O", "30A1", "30OTRO1", "RPT OFF", c.t / 1000 + 99) + " #AC", "30A1"); c.pasa(20000); ok("ni la que era para otra estación", r.e.verAnuncio().contains(" RPT"));
        int n = r.dicho.size(); malo.emite("30RPT1: " + Mando.firma(k, "O", "30A1", "30RPT1", "RPT OFF", c.t / 1000 + 99) + " #AD", "30B1"); c.pasa(20000); ok("ni con el nombre de otro", r.e.verAnuncio().contains(" RPT"));
        malo.emite("30A1: " + Mando.firma(k, "O", "30RPT1", "30A1", "OK RPT OFF", c.t / 1000) + " #AE", "30RPT1"); c.pasa(9000); ok("una respuesta falsa se nota", !a.llegados.get(a.llegados.size() - 1).auto, a.llegados.get(a.llegados.size() - 1).texto);
        c.pasa(120000); a.e.ordena("30RPT1", "RPT OFF 2H"); ok("apagar 2 horas", c.hasta(() -> hay(a, "RPT OFF 2H "), 60) > 0); c.pasa(100 * 60_000); ok("a los 100 minutos sigue apagado", !r.e.verAnuncio().contains(" RPT")); a.e.ordena("30RPT1", "ESTADO"); c.hasta(() -> hay(a, "RPT OFF 1H"), 60); c.pasa(25 * 60_000); ok("y vuelve solo", r.e.verAnuncio().contains(" RPT") && r.dicho.stream().skip(n).anyMatch(x -> x.contains(" RPT ")));
        // dos mandos, uno con la hora adelantada
        b.e.llave("30RPT1", k); b.e.ordena("30RPT1", "ESTADO"); c.pasa(30000);
        malo.emite("30RPT1: " + Mando.firma(k, "O", "30Z1", "30RPT1", "ESTADO", c.t / 1000 + 500_000) + " #AF", "30Z1"); c.pasa(20000); a.e.ordena("30RPT1", "RPT OFF"); ok("si va por detrás, se lo dice", c.hasta(() -> hay(a, "NO VIEJA"), 60) > 0); c.pasa(20000); a.e.ordena("30RPT1", "RPT OFF 9H"); ok("y la siguiente ya vale", c.hasta(() -> hay(a, "OK RPT OFF 9H"), 60) > 0);
        c.pasa(20000); a.e.ordena("30RPT1", "BRG ON"); ok("lo que no sabe hacer, lo dice", c.hasta(() -> hay(a, "NO ORDEN"), 60) > 0);
        c.separa(a, r); c.pasa(20000); a.e.ordena("30RPT1", "RPT ON"); c.pasa(20 * 60_000); c.unen(a, r); c.pasa(20 * 60_000); ok("una orden atrasada no se manda", !r.e.verAnuncio().contains(" RPT") && a.e.verMensajes().stream().filter(m -> m.texto.contains("MANDO RPT ON")).reduce((x, y) -> y).get().estado.equals("fallo"));
        // a través de otro repetidor
        Canal d = new Canal(22); Canal.Punto r1 = d.nueva("30R1", "repetidor", "1"), r2 = d.nueva("30R2", "repetidor", "1", "mando", k), p = d.nueva("30P1"); d.unen(p, r1); d.unen(r1, r2); d.pasa(15 * 60_000); p.e.llave("30R2", k); p.e.ordena("30R2", "RPT OFF 12H"); ok("a dos saltos", d.hasta(() -> hay(p, "OK RPT OFF 12H"), 120) > 0);
        ok("la clave ajena no sale hacia la pantalla", p.e.todo().contains("\"llaves\":\"30R2\"") && !p.e.todo().contains(k));
    }

    public static void main(String[] a) { directo(); largos(); copia(); mando(); repetidor(); dosRepetidores(); puente(); posicion(); trajin(); System.out.println(mal == 0 ? "TODO BIEN" : "FALLAN " + mal); System.exit(mal); }
}
