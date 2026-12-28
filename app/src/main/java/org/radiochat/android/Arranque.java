package org.radiochat.android;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

/**
 * El móvil acaba de encenderse. Android no deja usar el micrófono a lo que arranca solo, pero sí abrir la pantalla a quien tiene el
 * permiso «Mostrar sobre otras apps» (hasta Android 9 no hace falta); y con la pantalla a la vista, la radio se enciende como siempre (MainActivity.onResume).
 */
public final class Arranque extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()) || !RadioChat.app().estacion.valor("arranque").equals("1") || !RadioChat.app().quiereRadio()) return;
        Log.i("RadioChat", "el móvil se ha encendido");
        Avisos.toca(c);                             // por si no se abre: algunas marcas lo impiden. Se quita al encender la radio
        if (Build.VERSION.SDK_INT < 29 || Settings.canDrawOverlays(c)) c.startActivity(new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }
}
