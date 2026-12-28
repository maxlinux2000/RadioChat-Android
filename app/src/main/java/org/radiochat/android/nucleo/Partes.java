package org.radiochat.android.nucleo;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Mensajes largos, en partes, como los SMS: «(1/3 K7) texto». Igual que nucleo/partes.py; está descrito en PROTOCOLO.md. */
final class Partes {
    static final int MAX = 9, BYTES = 117;
    static final Pattern PARTE = Pattern.compile("\\(([1-9])/([2-9]) ([0-9A-Z]{2})\\)( ?)(.*)", Pattern.DOTALL),
            PIDE = Pattern.compile("PARTE\\? ([0-9A-Z]{2}) ([1-9](?:,[1-9])*)");

    private static int bytes(String s) { return s.getBytes(StandardCharsets.UTF_8).length; }

    /** Los textos que hay que mandar, o null si es demasiado largo. Un espacio tras el paréntesis: se cortó entre palabras. */
    static List<String> trocea(String texto, String id) {
        int sitio = BYTES - 9;
        List<String> v = new ArrayList<>();
        String pega = " ";
        while (!texto.isEmpty()) {
            int n = 0, b = 0;
            while (n < texto.length()) {
                int c = texto.codePointAt(n), m = Character.charCount(c);
                b += bytes(texto.substring(n, n + m));
                if (b > sitio) break;
                n += m;
            }
            if (n < texto.length()) {
                int e = texto.lastIndexOf(' ', n);
                if (e > n / 2) { v.add(pega + texto.substring(0, e)); texto = texto.substring(e + 1); pega = " "; continue; }
                while (n > 1 && (texto.charAt(n - 1) == ' ' || texto.charAt(n - 1) == '\n')) n--;      // un hueco en el borde se perdería
            }
            v.add(pega + texto.substring(0, n));
            texto = texto.substring(n);
            pega = "";
        }
        if (v.size() > MAX) return null;
        for (int i = 0; i < v.size(); i++) v.set(i, "(" + (i + 1) + "/" + v.size() + " " + id + ")" + v.get(i));
        return v;
    }

    /** El texto entero con las partes que haya, en su orden (null donde falte una). */
    static String junta(Matcher[] v) {
        StringBuilder b = new StringBuilder();
        boolean hueco = false;
        for (Matcher m : v) {
            if (m == null) { if (!hueco) b.append(b.length() > 0 ? " […]" : "[…]"); hueco = true; continue; }
            if (b.length() > 0) b.append(hueco ? " " : m.group(4));
            b.append(m.group(5));
            hueco = false;
        }
        return b.toString();
    }

    private Partes() { }
}
