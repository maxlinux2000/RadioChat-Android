package org.radiochat.android.nucleo;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.security.GeneralSecurityException;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Mando a distancia: órdenes en claro, firmadas con un código que vale una sola vez. Ver PROTOCOLO.md.
 * Nada va cifrado: el código solo demuestra que quien manda tiene la clave, que nunca se transmite.
 */
final class Mando {
    static final long VIDA = 10 * 60_000;           // una orden que no ha llegado en este tiempo ya no se manda
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";     // sin I, O, 0 ni 1, que se confunden
    static final Pattern FIRMADO = Pattern.compile("MANDO ([A-Z0-9][A-Z0-9 +]{1,60}) ([0-9A-Z]{6,8}) ([A-HJ-NP-Z2-9]{8})"),
            ORDEN = Pattern.compile("(RPT ON|RPT OFF(?: [1-9]\\d?H)?|BRG ON|BRG OFF|ESTADO)"),
            LLEVADO = Pattern.compile("(?:[A-Z0-9/]{3,9}[>»] )?MANDO .+ [0-9A-Z]{6,8} [A-HJ-NP-Z2-9]{8}");

    static String nueva(Random azar) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < 16; i++) b.append(LETRAS.charAt(azar.nextInt(32)));
        return b.toString();
    }

    /** La clave tal como se guarda, o null si no lo es. Admite guiones, espacios y minúsculas. */
    static String limpia(String s) {
        s = s.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        return s.matches("[A-HJ-NP-Z2-9]{16}") ? s : null;
    }

    /** tipo: O una orden, R una respuesta. Van los dos nombres, para que no sirva para otra estación ni de parte de otra. */
    static String codigo(String clave, String tipo, String de, String para, String texto, String numero) {
        try {
            Mac m = Mac.getInstance("HmacSHA256");
            m.init(new SecretKeySpec(clave.getBytes(StandardCharsets.US_ASCII), "HmacSHA256"));
            byte[] h = m.doFinal(Json.une("|", Arrays.asList(tipo, de, para, texto, numero)).getBytes(StandardCharsets.UTF_8));
            long v = 0;
            for (int i = 0; i < 5; i++) v = v << 8 | (h[i] & 255);
            StringBuilder b = new StringBuilder();
            for (int i = 35; i >= 0; i -= 5) b.append(LETRAS.charAt((int) (v >> i & 31)));
            return b.toString();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static String firma(String clave, String tipo, String de, String para, String texto, long numero) {
        String n = numero(numero);
        return "MANDO " + texto + " " + n + " " + codigo(clave, tipo, de, para, texto, n);
    }

    static boolean vale(String clave, String tipo, String de, String para, Matcher m) { return codigo(clave, tipo, de, para, m.group(1), m.group(2)).equals(m.group(3)); }

    static String numero(long n) {
        StringBuilder s = new StringBuilder(Long.toString(n, 36).toUpperCase(Locale.ROOT));
        while (s.length() < 6) s.insert(0, '0');
        return s.toString();
    }

    private Mando() { }
}
