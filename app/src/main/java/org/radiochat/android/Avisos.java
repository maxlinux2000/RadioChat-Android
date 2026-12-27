package org.radiochat.android;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Person;
import android.app.RemoteInput;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Build;
import org.radiochat.android.nucleo.Estacion;
import org.radiochat.android.nucleo.Mensaje;

/** Notificaciones. Las de mensajes vibran pero no suenan: el sonido saldría por el walkie y dispararía el VOX. */
final class Avisos {
    static final int FIJO = 1, TOCA = 3;
    static final String OTRO = "otro", TEXTO = "texto";
    private static final String CANAL_FIJO = "radio", CANAL_MENSAJES = "mensajes";

    private static NotificationManager gestor(Context c) { return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE); }

    static void canales(Context c) {
        NotificationChannel f = new NotificationChannel(CANAL_FIJO, c.getString(R.string.canal_radio), NotificationManager.IMPORTANCE_LOW);
        f.setShowBadge(false);
        NotificationChannel m = new NotificationChannel(CANAL_MENSAJES, c.getString(R.string.canal_mensajes), NotificationManager.IMPORTANCE_HIGH);
        m.setSound(null, null);
        m.enableVibration(true);
        gestor(c).createNotificationChannel(f);
        gestor(c).createNotificationChannel(m);
    }

    private static PendingIntent abre(Context c, String otro) {
        Intent i = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra(OTRO, otro);
        return PendingIntent.getActivity(c, otro.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static Notification fijo(Context c) {
        PendingIntent para = PendingIntent.getService(c, 1, new Intent(c, ServicioRadio.class).setAction(ServicioRadio.PARA), PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(c, CANAL_FIJO).setSmallIcon(R.drawable.aviso).setColor(0xff126a63).setContentTitle(c.getString(R.string.escuchando))
                .setContentText(c.getString(RadioChat.app().estacion.repite() ? R.string.escuchando_repetidor : R.string.escuchando_texto))
                .setContentIntent(abre(c, "")).setOngoing(true).setShowWhen(false)
                .addAction(new Notification.Action.Builder((Icon) null, c.getString(R.string.apagar), para).build());
        if (Build.VERSION.SDK_INT >= 31) b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE);
        return b.build();
    }

    static void renueva(Context c) { gestor(c).notify(FIJO, fijo(c)); }

    /** Tras encender el móvil, si la app no ha podido abrirse sola. */
    static void toca(Context c) {
        gestor(c).notify(TOCA, new Notification.Builder(c, CANAL_MENSAJES).setSmallIcon(R.drawable.aviso).setColor(0xff126a63).setAutoCancel(true)
                .setContentTitle(c.getString(R.string.toca)).setContentText(c.getString(R.string.toca_texto)).setContentIntent(abre(c, "")).build());
    }

    static void quitaToca(Context c) { gestor(c).cancel(TOCA); }

    static void mensaje(Context c, Mensaje m) {
        String texto = Estacion.legible(m.texto), cuales = RadioChat.app().estacion.valor("avisos");
        boolean difusion = m.otro.equals(Estacion.TODOS) || m.otro.startsWith("@");
        if (cuales.equals("no") || (cuales.equals("mio") && difusion)) return;
        String titulo = m.otro.equals(Estacion.TODOS) ? c.getString(R.string.todos) : m.otro;
        Intent r = new Intent(c, Contestador.class).putExtra(OTRO, m.otro);
        int marcas = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);      // el sistema añade lo escrito
        PendingIntent contesta = PendingIntent.getBroadcast(c, m.otro.hashCode(), r, marcas);
        Notification.Builder b = new Notification.Builder(c, CANAL_MENSAJES).setSmallIcon(R.drawable.aviso).setColor(0xff126a63).setAutoCancel(true)
                .setCategory(Notification.CATEGORY_MESSAGE).setContentIntent(abre(c, m.otro)).setWhen(m.hora).setShowWhen(true).setContentTitle(titulo)
                .setContentText(difusion ? m.autor + ": " + texto : texto)
                .addAction(new Notification.Action.Builder((Icon) null, c.getString(R.string.responder), contesta)
                        .addRemoteInput(new RemoteInput.Builder(TEXTO).setLabel(c.getString(R.string.mensaje)).build()).setAllowGeneratedReplies(false).build());
        if (Build.VERSION.SDK_INT >= 28) {
            Notification.MessagingStyle s = new Notification.MessagingStyle(new Person.Builder().setName(c.getString(R.string.tu)).build());
            if (difusion) s.setConversationTitle(titulo).setGroupConversation(true);
            b.setStyle(s.addMessage(texto, m.hora, new Person.Builder().setName(m.autor).build()));
        } else b.setStyle(new Notification.BigTextStyle().bigText(difusion ? m.autor + ": " + texto : texto));
        gestor(c).notify(m.otro, 2, b.build());
    }

    static void quita(Context c, String otro) { gestor(c).cancel(otro, 2); }

    private Avisos() { }
}
