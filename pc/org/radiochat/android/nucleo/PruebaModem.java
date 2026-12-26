package org.radiochat.android.nucleo;

import java.util.*;

/** El módem de verdad, con ruido, volúmenes distintos y audio cortado en trozos. */
public class PruebaModem {
    public static void main(String[] a) {
        int mal = 0; Random z = new Random(1); String t = "30RPT1>30XYZ9: 30ABC1» ¿Qué tal? ✓ 😀 #K7";
        for (double[] c : new double[][]{{0.5, 0}, {0.02, 0.0005}, {0.3, 0.02}, {1, 0.1}}) {
            short[] x = Modem.modula(t, "EA4ABC/P", 600, c[0]), y = new short[x.length + 96000]; Escucha e = new Escucha(); Modem m = new Modem(); List<Modem.Rafaga> v = new ArrayList<>(); boolean ocupado = false;
            for (int i = 0; i < y.length; i++) { double s = z.nextGaussian() * c[1] * 32767; if (i >= 48000 && i - 48000 < x.length) s += x[i - 48000]; y[i] = (short) Math.max(-32768, Math.min(32767, s)); }
            for (int i = 0; i + 1920 <= y.length; i += 1920) { m.alimenta(e.baja(Arrays.copyOfRange(y, i, i + 1920), 1920), 480, v::add); ocupado |= e.ocupado(); }
            boolean ok = v.size() == 2 && v.get(0).texto == null && t.equals(v.get(1).texto) && v.get(1).nombre.equals("EA4ABC/P") && ocupado && !e.ocupado();
            System.out.println((ok ? "OK   " : "MAL  ") + "nivel " + c[0] + ", ruido " + c[1] + (v.size() == 2 ? ", señal " + v.get(1).snr + " dB" : "") + " ocupado " + ocupado); if (!ok) mal++; m.cierra();
        }
        if (Modem.modula(String.join("", Collections.nCopies(170, "x")), "30XYZ1234", 0, 1).length < 48000) mal++;
        System.out.println(mal == 0 ? "TODO BIEN" : "FALLA"); System.exit(mal);
    }
}
