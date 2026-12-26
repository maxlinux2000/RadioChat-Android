package org.radiochat.android.nucleo;

/** Audio de 48 kHz -> 12 kHz para el módem, y medida del nivel para saber si el canal está ocupado. */
public final class Escucha {
    private static final int L = 97;
    private final float[] h = new float[L], cola = new float[L];
    private int p, fase;
    private short[] salida = new short[1024];
    // paso alto en 500 Hz y paso bajo en 2500 Hz
    private double a1, b1, a2, b2, suma;
    private int cuenta;
    private double nivel, pico;
    private final double[] minimos = new double[30];
    private int bloques;

    public Escucha() {
        double s = 0;
        for (int i = 0; i < L; i++) {
            double n = i - 48, t = n * 0.2 * Math.PI;
            h[i] = (float) ((n == 0 ? 1 : Math.sin(t) / t) * (0.54 - 0.46 * Math.cos(2 * Math.PI * i / (L - 1))));
            s += h[i];
        }
        for (int i = 0; i < L; i++) h[i] = (float) (h[i] / s);
        java.util.Arrays.fill(minimos, 1);
    }

    /** Devuelve el audio a 12 kHz: valen las n / 4 primeras muestras, hasta la siguiente llamada. */
    public short[] baja(short[] x, int n) {
        if (salida.length < n / 4 + 1) salida = new short[n / 4 + 1];
        int k = 0;
        for (int i = 0; i < n; i++) {
            cola[p] = x[i];
            p = (p + 1) % L;
            if (++fase < 4) continue;
            fase = 0;
            float s = 0;
            for (int j = 0, q = p; j < L; j++) {
                s += h[j] * cola[q];
                if (++q == L) q = 0;
            }
            salida[k++] = (short) Math.max(-32768, Math.min(32767, Math.round(s)));
            mide(s / 32768);
        }
        return salida;
    }

    private void mide(double x) {
        a1 += 0.23 * (x - a1); b1 = x - a1;
        a2 += 0.73 * (b1 - a2); b2 = a2;
        suma += b2 * b2;
        pico = Math.max(pico, Math.abs(x));
        if (++cuenta < 960) return;                 // cada 80 ms
        double e = suma / cuenta + 1e-12;
        nivel = e < nivel ? 0.25 * nivel + 0.75 * e : nivel == 0 ? e : 0.6 * nivel + 0.4 * e;      // suelta deprisa: tras una ráfaga el walkie se queda en silencio
        int s = bloques / 12 % 30;                  // mínimo de los últimos 30 s
        minimos[s] = bloques++ % 12 == 0 ? nivel : Math.min(minimos[s], nivel);
        suma = cuenta = 0;
    }

    public boolean ocupado() {
        double m = 1;
        for (double v : minimos) m = Math.min(m, v);
        return nivel > 4 * m && nivel > 1e-7;
    }

    /** Pico en dB desde la última vez que se preguntó. */
    public int db() {
        int d = (int) Math.round(20 * Math.log10(pico + 1e-5));
        pico = 0;
        return d;
    }
}
