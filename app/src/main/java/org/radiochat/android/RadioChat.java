package org.radiochat.android;

import android.app.Application;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import java.security.SecureRandom;
import org.radiochat.android.nucleo.Estacion;
import org.radiochat.android.nucleo.Mensaje;

/** Lo que vive mientras vive el proceso: la estación, su base de datos y su audio. */
public final class RadioChat extends Application implements Estacion.Oyente {
    /** La pantalla, si está abierta. Se llama siempre en el hilo principal. */
    interface Pantalla {
        void cambio(String json);
        /** ¿Está a la vista esa conversación? */
        boolean mirando(String otro);
    }

    private static RadioChat app;
    final Handler principal = new Handler(Looper.getMainLooper());
    Estacion estacion;
    AudioRadio audio;
    Posicion posicion;
    Pantalla pantalla;

    static RadioChat app() { return app; }

    @Override
    public void onCreate() {
        super.onCreate();
        app = this;
        audio = new AudioRadio(this);
        estacion = new Estacion(new BaseDatos(this), audio, this, new SecureRandom());
        audio.estacion = estacion;
        posicion = new Posicion(this);
        Avisos.canales(this);
    }

    /** Si la persona la dejó encendida. */
    boolean quiereRadio() { return getSharedPreferences("radio", MODE_PRIVATE).getBoolean("encendida", true); }
    void quiereRadio(boolean si) { getSharedPreferences("radio", MODE_PRIVATE).edit().putBoolean("encendida", si).apply(); }

    @Override
    public String bateria() {
        Intent i = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int n = i == null ? -1 : i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1), d = i == null ? 0 : i.getIntExtra(BatteryManager.EXTRA_SCALE, 0);
        return n < 0 || d <= 0 ? "" : n * 100 / d + (i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 ? "+" : "");
    }

    @Override
    public void cambio(String json) {
        if (json.startsWith("{\"t\":\"cfg\"")) principal.post(() -> { Avisos.canales(this); if (audio.encendida()) Avisos.renueva(this); });      // «repitiendo» o no
        principal.post(() -> { if (pantalla != null) pantalla.cambio(json); });
    }

    @Override
    public void llega(Mensaje m) {
        principal.post(() -> { if (pantalla == null || !pantalla.mirando(m.otro)) Avisos.mensaje(this, m); });
    }
}
