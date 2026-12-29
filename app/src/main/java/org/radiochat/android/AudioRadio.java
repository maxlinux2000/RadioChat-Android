package org.radiochat.android;

import android.annotation.SuppressLint;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioDeviceCallback;
import android.media.AudioDeviceInfo;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioRecord;
import android.media.AudioTrack;
import android.media.MediaRecorder;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.radiochat.android.nucleo.Aire;
import org.radiochat.android.nucleo.Escucha;
import org.radiochat.android.nucleo.Estacion;
import org.radiochat.android.nucleo.Modem;

/** El walkie: lo que entra por el micrófono o el cable, y lo que sale. El VOX del walkie hace de PTT. */
final class AudioRadio implements Aire {
    private static final String LOG = "RadioChat";
    private static final int FS = 48000, TROZO = FS / 25;
    // de cable, por orden de preferencia; si no hay ninguno, el altavoz y el micrófono del teléfono
    private static final int[] CABLES = {AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES};

    private final Context contexto;
    private final AudioManager gestor;
    Estacion estacion;
    private volatile Thread hilo;
    private volatile boolean emitiendo, corta, reabre;
    private volatile String error = "";
    private volatile int db = -100, pico = -200;     // el de ahora, y el mayor desde la última vez que se miró
    private final Escucha escucha = new Escucha();
    private final Modem modem = new Modem();

    AudioRadio(Context c) {
        contexto = c;
        gestor = (AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        gestor.registerAudioDeviceCallback(new AudioDeviceCallback() {
            @Override public void onAudioDevicesAdded(AudioDeviceInfo[] v) { reabre = true; }
            @Override public void onAudioDevicesRemoved(AudioDeviceInfo[] v) { reabre = true; }
        }, null);
    }

    boolean encendida() { return hilo != null; }

    synchronized void enciende() {
        if (hilo != null) return;
        hilo = new Thread(this::corre, "radio");
        hilo.start();
    }

    synchronized void apaga() {
        Thread h = hilo;
        hilo = null;
        calla();
        if (h != null) h.interrupt();
    }

    void reabre() { reabre = true; }

    void calla() { corta = true; }

    // ---------------------------------------------------------------- recepción
    @SuppressLint("MissingPermission")               // el servicio no arranca sin el permiso
    private AudioRecord abre() {
        boolean crudo = "true".equals(gestor.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED));
        int fuente = crudo ? MediaRecorder.AudioSource.UNPROCESSED : MediaRecorder.AudioSource.VOICE_RECOGNITION;      // sin quitarruidos
        int minimo = AudioRecord.getMinBufferSize(FS, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        AudioRecord r = new AudioRecord(fuente, FS, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(minimo, FS * 2));
        if (r.getState() != AudioRecord.STATE_INITIALIZED) { r.release(); return null; }
        AudioDeviceInfo d = elige(AudioManager.GET_DEVICES_INPUTS, estacion.valor("entrada"));
        if (d != null) r.setPreferredDevice(d);
        r.startRecording();
        if (r.getRecordingState() != AudioRecord.RECORDSTATE_RECORDING) { r.release(); return null; }
        return r;
    }

    private void corre() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO);
        short[] x = new short[TROZO];
        AudioRecord r = null;
        long tic = 0;
        boolean sordo = false;
        modem.reinicia();
        while (hilo == Thread.currentThread()) {
            try {
                if (reabre && r != null) { r.release(); r = null; }
                reabre = false;
                if (r == null) {
                    r = abre();
                    error = r == null ? "No se puede usar el micrófono. ¿Lo está usando otra app?" : "";
                }
                int n = r == null ? -1 : r.read(x, 0, x.length);
                if (n < 0) {
                    if (r != null) { r.release(); r = null; }
                    SystemClock.sleep(500);
                } else if (n > 0) {
                    if (emitiendo) { sordo = true; }
                    else {
                        if (sordo) { modem.reinicia(); sordo = false; }
                        short[] y = escucha.baja(x, n);
                        modem.alimenta(y, n / 4, estacion::oido);
                        db = escucha.db();
                        pico = Math.max(pico, db);
                    }
                }
                long t = SystemClock.elapsedRealtime();
                if (t - tic >= 80) { tic = t; estacion.tic(); }
            } catch (RuntimeException e) {
                Log.e(LOG, "fallo de audio", e);
                error = "No se puede usar el micrófono. ¿Lo está usando otra app?";
                if (r != null) { r.release(); r = null; }
                SystemClock.sleep(1000);
            }
        }
        if (r != null) r.release();
        db = -100;
    }

    // ---------------------------------------------------------------- transmisión
    @Override
    public void emite(String linea, String nombre) {
        double nivel = estacion.nivel();
        int previo = estacion.previo();
        suena(() -> Modem.modula(linea, nombre, previo, nivel));
    }

    /** Dos segundos de tono, para ver si salta el VOX. */
    void prueba() { tono(estacion.nivel(), 2000); }

    /** Para el asistente de volúmenes, que prueba varios niveles. */
    void tono(double nivel, int ms) {
        if (emitiendo) return;
        suena(() -> {
            short[] x = new short[FS / 1000 * ms];
            for (int i = 0; i < x.length; i++) x[i] = (short) (32767 * nivel * Math.min(1, Math.min(i, x.length - 1 - i) / 480.0) * Math.sin(2 * Math.PI * 1500 * i / FS));
            return x;
        });
    }

    private interface Audio { short[] hazlo(); }

    private void suena(Audio a) {
        synchronized (this) {                       // si se acaba de apagar, ya no sale nada
            if (hilo == null) return;
            emitiendo = true;
            corta = false;
        }
        new Thread(() -> {
            AudioTrack p = null;
            try {
                short[] x = a.hazlo();
                p = new AudioTrack.Builder()
                        .setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
                        .setAudioFormat(new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(FS).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
                        .setBufferSizeInBytes(x.length * 2).setTransferMode(AudioTrack.MODE_STATIC).build();
                AudioDeviceInfo d = elige(AudioManager.GET_DEVICES_OUTPUTS, estacion.valor("salida"));
                if (d != null) p.setPreferredDevice(d);
                p.write(x, 0, x.length);
                p.play();
                long tope = SystemClock.elapsedRealtime() + x.length * 1000L / FS + 1500;
                while (!corta && p.getPlaybackHeadPosition() < x.length && SystemClock.elapsedRealtime() < tope) SystemClock.sleep(10);
                if (!corta) SystemClock.sleep(60);  // lo que queda en la tarjeta
                p.stop();
            } catch (RuntimeException e) {
                Log.e(LOG, "fallo al transmitir", e);
                error = "No se pudo transmitir";
            } finally {
                if (p != null) p.release();
                emitiendo = false;
            }
        }, "transmite").start();
    }

    @Override public boolean emitiendo() { return emitiendo; }
    @Override public boolean ocupado() { return escucha.ocupado(); }
    @Override public long ahora() { return System.currentTimeMillis(); }

    // ---------------------------------------------------------------- dispositivos
    private static String clave(AudioDeviceInfo d) { return d.getType() + "|" + d.getProductName(); }

    /** El guardado, por su nombre; si no se ha elegido o no está, el cable que haya. null: el del teléfono. */
    private AudioDeviceInfo elige(int sentido, String guardado) {
        AudioDeviceInfo[] v = gestor.getDevices(sentido);
        for (AudioDeviceInfo d : v) if (clave(d).equals(guardado)) return d;
        for (int tipo : CABLES) for (AudioDeviceInfo d : v) if (d.getType() == tipo) return d;
        return null;
    }

    private static String tipo(AudioDeviceInfo d) {
        switch (d.getType()) {
            case AudioDeviceInfo.TYPE_BUILTIN_MIC: return "mic";
            case AudioDeviceInfo.TYPE_BUILTIN_SPEAKER: return "altavoz";
            case AudioDeviceInfo.TYPE_WIRED_HEADSET: case AudioDeviceInfo.TYPE_WIRED_HEADPHONES: return "cable";
            case AudioDeviceInfo.TYPE_USB_DEVICE: case AudioDeviceInfo.TYPE_USB_HEADSET: return "usb";
            default: return "";
        }
    }

    private JSONArray lista(int sentido) throws JSONException {
        JSONArray a = new JSONArray();
        for (AudioDeviceInfo d : gestor.getDevices(sentido))
            if (!tipo(d).isEmpty()) a.put(new JSONObject().put("clave", clave(d)).put("tipo", tipo(d)).put("nombre", d.getProductName().toString()));
        return a;
    }

    private int toma() {
        int p = pico;
        pico = -200;
        return p > -200 ? p : db;
    }

    String json() {
        try {
            AudioDeviceInfo e = elige(AudioManager.GET_DEVICES_INPUTS, estacion.valor("entrada")), s = elige(AudioManager.GET_DEVICES_OUTPUTS, estacion.valor("salida"));
            return new JSONObject().put("t", "radio").put("encendida", encendida()).put("error", error).put("db", toma())
                    .put("volumen", Math.round(100f * gestor.getStreamVolume(AudioManager.STREAM_MUSIC) / gestor.getStreamMaxVolume(AudioManager.STREAM_MUSIC)))
                    .put("cable", e != null && s != null && !tipo(e).equals("mic") && !tipo(s).equals("altavoz"))
                    .put("entradas", lista(AudioManager.GET_DEVICES_INPUTS)).put("salidas", lista(AudioManager.GET_DEVICES_OUTPUTS)).toString();
        } catch (JSONException e) {
            throw new IllegalStateException(e);
        }
    }

    /** El de multimedia, que es por el que se transmite. */
    void volumen(int tanto) {
        gestor.setStreamVolume(AudioManager.STREAM_MUSIC, Math.round(gestor.getStreamMaxVolume(AudioManager.STREAM_MUSIC) * tanto / 100f), AudioManager.FLAG_SHOW_UI);
    }

    /** Transmite y se oye a sí mismo, sin sonido: ¿está bien el módem en este teléfono? */
    static boolean comprueba() {
        short[] x = Modem.modula("hola ✓", "PRUEBA", 100, 0.5), y = new short[x.length + FS];
        System.arraycopy(x, 0, y, FS / 2, x.length);
        boolean[] bien = {false};
        Modem m = new Modem();
        m.alimenta(new Escucha().baja(y, y.length), y.length / 4, r -> bien[0] |= "hola ✓".equals(r.texto) && r.nombre.equals("PRUEBA"));
        m.cierra();
        return bien[0];
    }
}
