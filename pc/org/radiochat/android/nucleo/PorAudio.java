package org.radiochat.android.nucleo;

import java.io.*;
import java.net.Socket;
import java.util.Random;

/** Una estación con el módem de verdad, cuyo audio va por un socket. La usa prueba_interop.py. PorAudio PUERTO clave valor... */
public class PorAudio {
    public static void main(String[] a) throws Exception {
        Socket s = new Socket("127.0.0.1", Integer.parseInt(a[0]));
        s.setTcpNoDelay(true);
        DataInputStream ent = new DataInputStream(new BufferedInputStream(s.getInputStream()));
        DataOutputStream sal = new DataOutputStream(new BufferedOutputStream(s.getOutputStream()));
        Escucha esc = new Escucha(); Modem mod = new Modem();
        boolean[] tx = {false};
        Aire aire = new Aire() {
            public void emite(String linea, String nombre) {
                short[] x = Modem.modula(linea, nombre, 600, 0.5);
                tx[0] = true;
                try { synchronized (sal) { sal.writeInt(x.length); for (short v : x) sal.writeShort(v); sal.flush(); } } catch (IOException e) { throw new RuntimeException(e); }
            }
            public boolean emitiendo() { return tx[0]; }
            public boolean ocupado() { return esc.ocupado(); }
            public long ahora() { return System.currentTimeMillis(); }
        };
        String[] kv = java.util.Arrays.copyOfRange(a, 1, a.length);
        Estacion e = new Estacion(new Memoria(kv), aire, new Estacion.Oyente() {
            public void cambio(String j) { synchronized (System.out) { System.out.println(j); System.out.flush(); } }
            public void llega(Mensaje m) { }
            public String bateria() { return "82+"; }
        }, new Random());
        Thread t = new Thread(() -> {
            try (BufferedReader r = new BufferedReader(new InputStreamReader(System.in, "UTF-8"))) {
                for (String l; (l = r.readLine()) != null; ) { String[] v = l.split("\t"); if (v[0].equals("manda")) e.manda(v[1], v[2]); else if (v[0].equals("ordena")) e.ordena(v[1], v[2]); else if (v[0].equals("llave")) e.llave(v[1], v[2]); else if (v[0].equals("apunta")) e.apunta(v[1]); else if (v[0].equals("exporta")) { try (OutputStream o = new FileOutputStream(v[1])) { e.exporta(o, "prueba"); } System.out.println("{\"t\":\"copia\"}"); } else if (v[0].equals("importa")) { try (InputStream o = new FileInputStream(v[1])) { System.out.println("{\"t\":\"copia\",\"n\":" + e.importa(o) + "}"); } } else e.anunciate(); }
            } catch (IOException x) { x.printStackTrace(); }
            System.exit(0);
        });
        t.start();
        int cuenta = 0;
        while (true) {
            int n = ent.readInt();
            if (n == 0) { tx[0] = false; continue; }
            short[] x = new short[n * 4];
            for (int i = 0; i < n; i++) { short v = ent.readShort(); for (int k = 0; k < 4; k++) x[i * 4 + k] = v; }
            short[] y = esc.baja(x, x.length);
            if (!tx[0]) mod.alimenta(y, n, e::oido);
            e.tic();
        }
    }
}
