package org.radiochat.android;

import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;
import android.util.Log;

/** Mantiene la radio encendida con la pantalla apagada o en otra app. Mientras funciona hay un aviso fijo. */
public final class ServicioRadio extends Service {
    static final String PARA = "org.radiochat.android.PARA";
    private PowerManager.WakeLock despierto;

    /** Solo desde la pantalla: Android no deja usar el micrófono a un servicio que arranca en segundo plano. */
    static void enciende(Context c) { c.startForegroundService(new Intent(c, ServicioRadio.class)); }
    static void apaga(Context c) { c.stopService(new Intent(c, ServicioRadio.class)); }

    @Override
    public int onStartCommand(Intent i, int marcas, int id) {
        try {
            if (Build.VERSION.SDK_INT >= 30) startForeground(Avisos.FIJO, Avisos.fijo(this), ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE);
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
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        RadioChat.app().audio.apaga();
        if (despierto != null) despierto.release();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent i) { return null; }
}
