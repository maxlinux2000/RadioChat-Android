package org.radiochat.android.nucleo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.Executors;

/** La app en el navegador del ordenador, con otras estaciones simuladas. bash pc/prueba.sh Simulador [PUERTO] [NOMBRE] */
public class Simulador {
    static final List<String> cola = new ArrayList<>();
    static boolean encendida = true;
    static volatile int db = -52, volumen = 40;
    static void suelta(String j) { synchronized (cola) { cola.add(j); cola.notifyAll(); } }

    public static void main(String[] a) throws Exception {
        int puerto = a.length > 0 ? Integer.parseInt(a[0]) : 8095;
        Canal c = new Canal(System.nanoTime()); c.t = System.currentTimeMillis();
        Canal.Punto yo = c.new Punto(); c.puntos.add(yo);
        Memoria m = a.length > 1 ? new Memoria("nombre", a[1], "zona", "IN80DK", "grupos", "@MADRID") : new Memoria();
        yo.e = new Estacion(m, yo, new Estacion.Oyente() { public void cambio(String j) { suelta(j); } public void llega(Mensaje x) { } }, new Random());
        Canal.Punto r = c.nueva("30CERRO1", "repetidor", "1", "mando", "ABCDEFGH23456789", "zona", "IN80CS", "info", "Repetidor del cerro, 1200 m"), luz = c.nueva("30LUZ7", "zona", "IN80DJ", "info", "Walkie en la terraza"), rio = c.nueva("30RIO3", "zona", "IN80BM", "info", "En el valle"), app = c.nueva(null);
        c.unen(yo, r); c.unen(yo, luz); c.unen(luz, r); c.unen(rio, r); c.unen(yo, app);
        new Thread(() -> {
            Random z = new Random(); int k = 0; long prox = c.t + 60000;
            String[] v = {"Aquí todo tranquilo por el valle", "¿Alguien sube mañana al cerro?", "Os recibo muy bien por el repetidor 👍", "Me quedo a la escucha"};
            while (true) {
                synchronized (Simulador.class) {
                    if (c.t < System.currentTimeMillis()) {
                        c.pasa(100);
                        if (c.t > prox) { prox = c.t + 90000; if (k == 1) app.emite("hola, uso la app Rattlegram", "PACO"); else rio.e.manda("TODOS", v[k % v.length]); k++; }
                        for (Canal.Punto p : Arrays.asList(luz, rio)) for (Mensaje x : p.llegados) if (x.otro.equals(x.autor) && !x.leido && !x.texto.contains(": ")) { x.leido = true; p.e.manda(x.autor, x.texto.endsWith("?") ? "Sí, te copio bien" : "Recibido, gracias"); }
                        continue;
                    }
                }
                try { Thread.sleep(20); } catch (InterruptedException e) { return; }
            }
        }).start();
        String shim = "<script>window.App={orden(o,a,b){const x=new XMLHttpRequest();x.open('POST','/pide?'+new URLSearchParams({o,a,b}),false);x.send();return x.responseText},idioma:()=>new URLSearchParams(location.search).get('idioma')||(()=>{const x=new XMLHttpRequest();x.open('GET','/valor?idioma',false);x.send();return x.responseText})()||navigator.language.slice(0,2),version:()=>'PC',ahorro:()=>true,clave:o=>{const x=new XMLHttpRequest();x.open('GET','/clave?'+o,false);x.send();return x.responseText},encima:()=>false,inicio:()=>false};"
                + "addEventListener('load',async()=>{let n=-1;for(;;){try{const d=await(await fetch('/cambios?n='+n)).json();n=d.n;d.v.forEach(llega)}catch{await new Promise(r=>setTimeout(r,1000))}}})</script>";
        HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", puerto), 0);
        s.setExecutor(Executors.newCachedThreadPool());
        s.createContext("/", h -> {
            String p = h.getRequestURI().getPath(); if (p.equals("/")) p = "/index.html";
            Path f = Paths.get("app/src/main/assets/web" + p).normalize();
            if (!f.startsWith("app/src/main/assets/web") || !Files.exists(f)) { h.sendResponseHeaders(404, -1); return; }
            byte[] b = Files.readAllBytes(f);
            if (p.equals("/index.html")) b = new String(b, StandardCharsets.UTF_8).replace("<script src=\"textos.js\">", shim + "<script src=\"textos.js\">").getBytes(StandardCharsets.UTF_8);
            manda(h, b, p.endsWith("html") ? "text/html; charset=utf-8" : p.endsWith("css") ? "text/css" : p.endsWith("js") ? "text/javascript; charset=utf-8" : "image/webp");
        });
        s.createContext("/mapa/", h -> {
            try (InputStream i = new java.util.zip.GZIPInputStream(Files.newInputStream(Paths.get("app/src/main/assets/mapa", Paths.get(h.getRequestURI().getPath()).getFileName() + ".z")))) {
                ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[65536]; for (int n; (n = i.read(b)) > 0; ) o.write(b, 0, n);
                manda(h, o.toByteArray(), "application/octet-stream");
            }
        });
        s.createContext("/clave", h -> manda(h, yo.e.clave(h.getRequestURI().getQuery()).getBytes(StandardCharsets.UTF_8), "text/plain"));
        s.createContext("/valor", h -> manda(h, yo.e.valor(h.getRequestURI().getQuery()).getBytes(StandardCharsets.UTF_8), "text/plain"));
        s.createContext("/pide", h -> {
            Map<String, String> q = new HashMap<>();
            for (String x : h.getRequestURI().getRawQuery().split("&")) { String[] v = x.split("=", 2); q.put(v[0], URLDecoder.decode(v[1], "UTF-8")); }
            String res = "", A = q.get("a"), B = q.get("b");
            synchronized (Simulador.class) {
                try {
                    switch (q.get("o")) {
                        case "lista": suelta(yo.e.todo()); break;
                        case "manda": yo.e.manda(A, B); break;
                        case "apunta": yo.e.apunta(A); break;
                        case "borranota": yo.e.borraNota(Long.parseLong(A)); break;
                        case "historial": suelta(yo.e.historial(A)); break;
                        case "leido": yo.e.leido(A); break;
                        case "reintenta": yo.e.reintenta(Long.parseLong(A)); break;
                        case "cancela": yo.e.cancela(Long.parseLong(A)); break;
                        case "vacia": yo.e.vacia(A); break;
                        case "nota": yo.e.anota(A, B); break;
                        case "olvida": yo.e.olvida(A); break;
                        case "ajusta": yo.e.ajusta(A, B); break;
                        case "ordena": yo.e.ordena(A, B); break;
                        case "llave": yo.e.llave(A, B); break;
                        case "mando": yo.e.mando(A.equals("1")); break;
                        case "reanuda": yo.e.reanuda(); break;
                        case "anuncia": yo.e.anunciate(); break;
                        case "calla": yo.e.calla(); break;
                        case "pausa": yo.e.pausa(A.equals("1")); break;
                        case "volumen": volumen = Integer.parseInt(A.isEmpty() ? "80" : A); break;
                        case "tono": System.out.println("tono " + A + " % " + B + " ms"); break;
                        case "simdb": db = Integer.parseInt(A); break;
                        case "lugar": suelta("{\"t\":\"zona\",\"zona\":\"IN80DK\"}"); break;
                        case "seguir": yo.e.ajusta("seguir", "1"); break;
                        case "exacta": new Thread(() -> { try { Thread.sleep(700); suelta("{\"t\":\"posicion\",\"grid\":\"" + Grid.de(40.4168, -3.7038, 6) + "\",\"m\":1800}"); Thread.sleep(1500); suelta("{\"t\":\"posicion\",\"grid\":\"" + Grid.de(40.4168, -3.7038, 10) + "\",\"m\":8}"); } catch (InterruptedException e) { } }).start(); break;
                        case "enciende": encendida = true; break;
                        case "apaga": encendida = false; break;
                        default:
                    }
                } catch (Aviso x) { res = x.json(); }
            }
            manda(h, res.getBytes(StandardCharsets.UTF_8), "text/plain; charset=utf-8");
        });
        s.createContext("/cambios", h -> {
            int n = Integer.parseInt(h.getRequestURI().getQuery().split("=")[1]);
            String j;
            synchronized (cola) {
                if (n < 0) n = Math.max(0, cola.size() - 3);
                try { if (cola.size() == n) cola.wait(400); } catch (InterruptedException e) { return; }
                List<String> v = new ArrayList<>(cola.subList(n, cola.size()));
                v.add("{\"t\":\"radio\",\"encendida\":" + encendida + ",\"error\":\"\",\"db\":" + (db + new Random().nextInt(4)) + ",\"volumen\":" + volumen + ",\"cable\":true,\"entradas\":[{\"clave\":\"15|x\",\"tipo\":\"mic\",\"nombre\":\"x\"},{\"clave\":\"22|USB Audio\",\"tipo\":\"usb\",\"nombre\":\"USB Audio\"}],\"salidas\":[{\"clave\":\"2|x\",\"tipo\":\"altavoz\",\"nombre\":\"x\"}]}");
                j = "{\"n\":" + cola.size() + ",\"v\":" + Json.lista(v) + "}";
            }
            manda(h, j.getBytes(StandardCharsets.UTF_8), "application/json");
        });
        s.start();
        System.out.println("RadioChat para Android, simulado: http://127.0.0.1:" + puerto + "/   (Ctrl+C para acabar)");
    }

    static void manda(HttpExchange h, byte[] b, String tipo) throws IOException {
        h.getResponseHeaders().set("Content-Type", tipo); h.getResponseHeaders().set("Cache-Control", "no-store");
        h.sendResponseHeaders(200, b.length == 0 ? -1 : b.length); try (OutputStream o = h.getResponseBody()) { o.write(b); }
    }
}
