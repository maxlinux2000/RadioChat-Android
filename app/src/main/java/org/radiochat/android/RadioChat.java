package org.radiochat.android;

import android.app.Application;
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

    @Override
    public void cambio(String json) {
        principal.post(() -> { if (pantalla != null) pantalla.cambio(json); });
    }

    @Override
    public void llega(Mensaje m) {
        principal.post(() -> { if (pantalla == null || !pantalla.mirando(m.otro)) Avisos.mensaje(this, m); });
    }
}
