package org.radiochat.android.nucleo;

import java.nio.charset.StandardCharsets;

/** El módem de Rattlegram: audio a 12 kHz -> ráfagas, y texto -> audio a 48 kHz. */
public final class Modem {
    public static final int BYTES = 170;
    public static final int MS = 1260;              // lo que dura una ráfaga, con el silencio del final
    private static final int CENTRO = 1500, TROZO = 1440 * 12000 / 8000 / 8;

    static { System.loadLibrary("radiochat"); }

    /** Lo oído. texto == null: solo se sabe que ha empezado una ráfaga; "": saludo sin mensaje. */
    public static final class Rafaga {
        public final String nombre, texto;
        public final int snr, desvio;

        public Rafaga(String nombre, String texto, int snr, int desvio) {
            this.nombre = nombre; this.texto = texto; this.snr = snr; this.desvio = desvio;
        }
    }

    public interface Oyente { void oido(Rafaga r); }

    private long r = crea();
    private final short[] trozo = new short[TROZO];
    private int lleno;

    /** Audio a 12 kHz, en trozos de cualquier tamaño. */
    public synchronized void alimenta(short[] x, int n, Oyente o) {
        for (int i = 0; i < n; i++) {
            trozo[lleno++] = x[i];
            if (lleno < TROZO) continue;
            lleno = 0;
            int s = r == 0 ? 0 : oye(r, trozo, TROZO);
            if (s != 1 && s != 2) continue;
            String texto = s == 2 ? new String(mensaje(r), StandardCharsets.UTF_8) : modo(r) == 0 ? "" : null;
            // el módem solo tiene letras, cifras y espacio: EA4ABC/P viaja como «EA4ABC P»
            String quien = new String(nombre(r), StandardCharsets.US_ASCII).trim().replace(' ', '/');
            o.oido(new Rafaga(quien, texto, snr(s == 2 ? errores(r) : 0), Math.round(hz(r) - CENTRO)));
        }
    }

    public synchronized void reinicia() { cierra(); r = crea(); lleno = 0; }

    public synchronized void cierra() { if (r != 0) borra(r); r = 0; }

    /** previo: ms de tono antes de la ráfaga, para que abra el VOX. nivel: de 0 a 1. */
    public static short[] modula(String texto, String nombre, int previo, double nivel) {
        short[] y = emite(texto.getBytes(StandardCharsets.UTF_8), nombre.replace('/', ' ').getBytes(StandardCharsets.US_ASCII), CENTRO);
        int pico = 1, t = previo * 48;
        for (short v : y) pico = Math.max(pico, Math.abs(v));
        short[] x = new short[t + y.length];
        for (int i = 0; i < t; i++)
            x[i] = (short) (32767 * nivel * Math.min(1, Math.min(i, t - 1 - i) / 480.0) * Math.sin(2 * Math.PI * CENTRO * i / 48000));
        for (int i = 0; i < y.length; i++) x[t + i] = (short) (32767 * nivel * y[i] / pico);
        return x;
    }

    /** Señal en 2500 Hz deducida de los bits corregidos (de 2048). Sin ninguno, la señal es esa o mejor. */
    static int snr(int errores) {
        double q = Math.min(0.45, Math.max(errores, 0.3) / 2048), a = 0, b = 6;
        for (int i = 0; i < 40; i++) {              // x tal que la cola de la normal vale q
            double m = (a + b) / 2;
            if (cola(m) > q) a = m; else b = m;
        }
        return (int) Math.round(20 * Math.log10(Math.max(a, 1e-3)) + 10 * Math.log10(1600 / 2500.0));
    }

    private static double cola(double x) {          // Abramowitz y Stegun 26.2.17
        double t = 1 / (1 + 0.2316419 * x);
        return Math.exp(-x * x / 2) / Math.sqrt(2 * Math.PI)
                * t * (0.319381530 + t * (-0.356563782 + t * (1.781477937 + t * (-1.821255978 + t * 1.330274429))));
    }

    private static native long crea();
    private static native void borra(long r);
    private static native int oye(long r, short[] x, int n);
    private static native byte[] nombre(long r);
    private static native byte[] mensaje(long r);
    private static native int modo(long r);
    private static native int errores(long r);
    private static native float hz(long r);
    private static native short[] emite(byte[] mensaje, byte[] nombre, int hz);
}
