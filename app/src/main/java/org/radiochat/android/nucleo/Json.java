package org.radiochat.android.nucleo;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Json {
    static String q(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 32 || c == 0x2028 || c == 0x2029) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        return b.append('"').toString();
    }

    /** Como String.join, que Android 6 y 7 no tienen. */
    public static String une(String entre, Iterable<String> v) {
        StringBuilder b = new StringBuilder();
        for (Iterator<String> i = v.iterator(); i.hasNext(); ) b.append(i.next()).append(i.hasNext() ? entre : "");
        return b.toString();
    }

    static String lista(Iterable<String> v) {
        StringBuilder b = new StringBuilder("[");
        for (Iterator<String> i = v.iterator(); i.hasNext(); ) b.append(i.next()).append(i.hasNext() ? "," : "");
        return b.append(']').toString();
    }

    /** Lee JSON: Map, List, String, Double, Boolean o null. Lanza IllegalArgumentException si no lo es. */
    static Object lee(String s) {
        Json j = new Json(s);
        Object o = j.valor(0);
        j.blanco();
        if (j.i != s.length()) throw new IllegalArgumentException("sobra texto");
        return o;
    }

    private final String s;
    private int i;
    private Json(String s) { this.s = s; }
    private void blanco() { while (i < s.length() && s.charAt(i) <= ' ') i++; }
    private char mira() { blanco(); if (i >= s.length()) throw new IllegalArgumentException("incompleto"); return s.charAt(i); }
    private void pide(char c) { if (mira() != c) throw new IllegalArgumentException("se esperaba " + c); i++; }

    private Object valor(int hondo) {
        if (hondo > 50) throw new IllegalArgumentException("demasiado hondo");
        char c = mira();
        if (c == '"') return texto();
        if (c == '{') {
            Map<String, Object> m = new LinkedHashMap<>();
            i++;
            if (mira() == '}') { i++; return m; }
            for (;;) {
                if (mira() != '"') throw new IllegalArgumentException("falta un nombre");
                String k = texto();
                pide(':');
                m.put(k, valor(hondo + 1));
                if (mira() == '}') { i++; return m; }
                pide(',');
            }
        }
        if (c == '[') {
            List<Object> v = new ArrayList<>();
            i++;
            if (mira() == ']') { i++; return v; }
            for (;;) {
                v.add(valor(hondo + 1));
                if (mira() == ']') { i++; return v; }
                pide(',');
            }
        }
        for (Object[] x : new Object[][]{{"true", true}, {"false", false}, {"null", null}}) if (s.startsWith((String) x[0], i)) { i += ((String) x[0]).length(); return x[1]; }
        int a = i;
        while (i < s.length() && "+-.eE0123456789".indexOf(s.charAt(i)) >= 0) i++;
        return Double.parseDouble(s.substring(a, i));       // NumberFormatException es una IllegalArgumentException
    }

    private String texto() {
        StringBuilder b = new StringBuilder();
        for (i++; ; i++) {
            if (i >= s.length()) throw new IllegalArgumentException("texto sin acabar");
            char c = s.charAt(i);
            if (c == '"') { i++; return b.toString(); }
            if (c != '\\') { b.append(c); continue; }
            if (++i >= s.length()) throw new IllegalArgumentException("texto sin acabar");
            c = s.charAt(i);
            int k = "bfnrt".indexOf(c);
            if (c == 'u') {
                if (i + 4 >= s.length()) throw new IllegalArgumentException("texto sin acabar");
                b.append((char) Integer.parseInt(s.substring(i + 1, i + 5), 16));
                i += 4;
            } else b.append(k >= 0 ? "\b\f\n\r\t".charAt(k) : c);
        }
    }
}
