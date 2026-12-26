package org.radiochat.android;

import android.app.RemoteInput;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import org.radiochat.android.nucleo.Aviso;

/** Lo que se escribe en la propia notificación. */
public final class Contestador extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Bundle b = RemoteInput.getResultsFromIntent(i);
        String otro = i.getStringExtra(Avisos.OTRO);
        if (b == null || otro == null || b.getCharSequence(Avisos.TEXTO) == null) return;
        try {
            RadioChat.app().estacion.manda(otro, b.getCharSequence(Avisos.TEXTO).toString());
            RadioChat.app().estacion.leido(otro);
        } catch (Aviso e) {
            Log.w("RadioChat", "no se pudo contestar: " + e.getMessage());
        }
        Avisos.quita(c, otro);
    }
}
