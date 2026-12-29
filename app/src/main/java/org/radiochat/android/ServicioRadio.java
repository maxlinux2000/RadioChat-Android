package org.radiochat.android;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

/** Mantiene la radio encendida con la pantalla apagada o en otra app, hasta que se cierra la ventana. Mientras funciona hay un aviso fijo. */
public final class ServicioRadio extends Service {
    static final String PARA = "org.radiochat.android.PARA";
    private PowerManager.WakeLock despierto;

    /** Solo desde la pantalla: Android no deja usar el micrófono a un servicio que arranca en segundo plano. */
    static void enciende(Context c) {
        Intent i = new Intent(c, ServicioRadio.class);
        if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i); else c.startService(i);
    }
    static void apaga(Context c) { c.stopService(new Intent(c, ServicioRadio.class)); }

    @Override
    public int onStartCommand(Intent i, int marcas, int id) {
        try {
            // «location» solo si se sigue la posición: sin ella Android no la da con la pantalla apagada
            int tipo = ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE | (RadioChat.app().posicion.toca() ? ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION : 0);
            if (Build.VERSION.SDK_INT >= 30) startForeground(Avisos.FIJO, Avisos.fijo(this), tipo);
            else startForeground(Avisos.FIJO, Avisos.fijo(this));
        } catch (RuntimeException e) {
            Log.e("RadioChat", "no se puede escuchar en segundo plano", e);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (i != null && PARA.equals(i.getAction())) { stopSelf(); return START_NOT_STICKY; }
        if (despierto == null) {
            despierto = ((PowerManager) getSystemService(POWER_SERVICE)).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "RadioChat:radio");
            despierto.acquire();
        }
        RadioChat.app().audio.enciende();
        Avisos.quitaToca(this);
        RadioChat.app().posicion.sigue(RadioChat.app().posicion.toca());
        return START_NOT_STICKY;
    }

    /** Se ha quitado la app de la lista de recientes: que no siga transmitiendo sola. Al volver a abrirla se enciende otra vez. */
    @Override
    public void onTaskRemoved(Intent i) {
        Log.i("RadioChat", "ventana cerrada: se apaga la radio");
        stopSelf();
    }

    @Override
    public void onDestroy() {
        RadioChat.app().audio.apaga();
        RadioChat.app().posicion.sigue(false);
        if (despierto != null) despierto.release();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
