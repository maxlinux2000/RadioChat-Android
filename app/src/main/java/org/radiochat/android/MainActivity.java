package org.radiochat.android;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.util.Log;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowInsets;
import android.webkit.ConsoleMessage;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import org.json.JSONObject;
import org.radiochat.android.nucleo.Aviso;
import org.radiochat.android.nucleo.Estacion;
import org.radiochat.android.nucleo.Grid;
import org.radiochat.android.nucleo.Json;

/** La pantalla: una página propia (assets/web) que habla con la estación. No carga nada de Internet: la app ni siquiera tiene permiso. */
public final class MainActivity extends Activity implements RadioChat.Pantalla {
    private static final String PAGINA = "file:///android_asset/web/index.html";
    private static final int MICRO = 1, LUGAR = 2, SEGUIR = 3, EXACTA = 4, QR = 5, ANDAR = 6, GUARDA = 7, RECUPERA = 8;
    private RadioChat app;
    private WebView web;
    private long avisoCable;
    private boolean lista, visible;
    private volatile int cada = 300;                // ms entre medidas del nivel; el asistente las quiere más seguidas
    private volatile String abierta = "";
    private String porAbrir = "";
    private Brujula brujula;
    private boolean preguntada;                     // si se ha pedido ya la ubicación exacta

    @Override
    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        app = (RadioChat) getApplication();
        brujula = new Brujula(this);
        View arriba = new View(this), abajo = new View(this);
        arriba.setBackgroundColor(getColor(R.color.cabecera));
        abajo.setBackgroundColor(getColor(R.color.panel));
        web = new WebView(this);
        web.setBackgroundColor(getColor(R.color.panel));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setAllowContentAccess(false);
        web.getSettings().setTextZoom(Math.round(100 * getResources().getConfiguration().fontScale));
        web.setOverScrollMode(View.OVER_SCROLL_NEVER);
        web.addJavascriptInterface(new Puente(), "App");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if ("https".equals(r.getUrl().getScheme())) startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl()));      // en el navegador
                return true;
            }

            /** Los datos del mapa van comprimidos dentro de la app. La dirección es inventada: nunca sale del teléfono. */
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                if (!"radiochat.local".equals(r.getUrl().getHost())) return null;
                Map<String, String> h = new HashMap<>();
                h.put("Access-Control-Allow-Origin", "*");
                try {
                    return new WebResourceResponse("application/octet-stream", null, 200, "OK", h, new GZIPInputStream(getAssets().open("mapa/" + r.getUrl().getLastPathSegment() + ".z"), 65536));
                } catch (IOException e) {
                    Log.e("RadioChat", "mapa", e);
                    return new WebResourceResponse("text/plain", "utf-8", 404, "Not found", h, new ByteArrayInputStream(new byte[0]));
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                Log.println(m.messageLevel() == ConsoleMessage.MessageLevel.ERROR ? Log.ERROR : Log.INFO, "RadioChat", "página: " + m.message() + " (" + m.sourceId() + ":" + m.lineNumber() + ")");
                return true;
            }
        });
        LinearLayout raiz = new LinearLayout(this);
        raiz.setOrientation(LinearLayout.VERTICAL);
        raiz.addView(arriba, new LinearLayout.LayoutParams(-1, 0));
        raiz.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
        raiz.addView(abajo, new LinearLayout.LayoutParams(-1, 0));
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            raiz.setOnApplyWindowInsetsListener((v, i) -> {
                Insets s = i.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout()), t = i.getInsets(WindowInsets.Type.ime());
                arriba.getLayoutParams().height = s.top;
                abajo.getLayoutParams().height = Math.max(s.bottom, t.bottom);
                raiz.setPadding(s.left, 0, s.right, 0);
                raiz.requestLayout();
                return WindowInsets.CONSUMED;
            });
        }
        setContentView(raiz);
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);      // los botones del móvil cambian el volumen con que se transmite
        web.loadUrl(PAGINA);
        web.requestFocus();
        encima(app.estacion.valor("arranque").equals("1") && !app.audio.encendida());
        mira(getIntent());
        new Thread(() -> Log.i("RadioChat", AudioRadio.comprueba() ? "módem correcto" : "EL MÓDEM NO FUNCIONA")).start();
    }

    @Override
    protected void onNewIntent(Intent i) { super.onNewIntent(i); mira(i); }

    private void mira(Intent i) {
        String o = i.getStringExtra(Avisos.OTRO), t = Intent.ACTION_SEND.equals(i.getAction()) ? i.getStringExtra(Intent.EXTRA_TEXT) : null;
        Uri u = i.getData();
        if (u != null && "radiochat".equals(u.getScheme())) { clave(u); i.setData(null); }
        else if (t != null) porAbrir = "comparte(" + JSONObject.quote(t) + ")";
        else if ("mapa".equals(i.getStringExtra("ver"))) porAbrir = "mapa()";
        else if ("guia".equals(i.getStringExtra("ver"))) porAbrir = "Guia.abre()";
        else if (o != null && !o.isEmpty()) porAbrir = "abre(" + JSONObject.quote(o) + ")";
        abrePendiente();
    }

    /** Se acaba de encender el móvil: hay que verse aunque esté puesto el bloqueo de deslizar, o la radio no podría arrancar. */
    @SuppressWarnings("deprecation")
    private void encima(boolean si) {
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(si); setTurnScreenOn(si); return; }
        int m = android.view.WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | android.view.WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON;
        if (si) getWindow().addFlags(m); else getWindow().clearFlags(m);
    }

    /** radiochat://mando/ESTACIÓN/CLAVE, de un QR. La página pregunta antes de guardarla: un enlace también puede venir de una web. */
    private void clave(Uri u) {
        List<String> p = u.getPathSegments();
        if (!"mando".equals(u.getHost()) || p.size() < 2) { cambio(new Aviso("Ese código no es de RadioChat").json()); return; }
        // el nombre puede llevar una barra (EA4ABC/P): la clave es siempre lo último
        porAbrir = "Mandos.recibe(" + JSONObject.quote(Json.une("/", p.subList(0, p.size() - 1))) + "," + JSONObject.quote(p.get(p.size() - 1)) + ")";
    }

    @Override
    protected void onActivityResult(int que, int como, Intent i) {
        if (que == GUARDA || que == RECUPERA) { if (como == RESULT_OK && i != null && i.getData() != null) copia(que == GUARDA, i.getData()); return; }
        if (que != QR) return;
        if (como == RESULT_OK && i != null && i.hasExtra("texto")) { porAbrir = "otroQR(" + JSONObject.quote(i.getStringExtra("texto")) + ")"; abrePendiente(); return; }
        if (como == RESULT_OK && i != null && i.getData() != null) { clave(i.getData()); abrePendiente(); }
        else if (como == RESULT_FIRST_USER) cambio(new Aviso("Sin permiso para la cámara no se puede escanear. Puedes escribir la clave").json());
    }

    /** Copia de seguridad, en el archivo que ha elegido la persona. En otro hilo: puede tardar. */
    private void copia(boolean guarda, Uri u) {
        new Thread(() -> {
            String j;
            try {
                if (guarda) {
                    try (java.io.OutputStream s = getContentResolver().openOutputStream(u, "wt")) { app.estacion.exporta(s, BuildConfig.VERSION_NAME); }
                    j = "{\"t\":\"copia\",\"guardada\":true}";
                } else {
                    try (java.io.InputStream s = getContentResolver().openInputStream(u)) { j = "{\"t\":\"copia\",\"n\":" + app.estacion.importa(s) + "}"; }
                }
            } catch (Aviso x) {
                j = x.json();
            } catch (Exception x) {
                Log.e("RadioChat", "copia", x);
                j = new Aviso("Algo ha fallado: {n}", String.valueOf(x.getMessage())).json();
            }
            String k = j;
            runOnUiThread(() -> { if (lista) web.evaluateJavascript("llega(" + k + ")", null); });
        }).start();
    }

    private void elige(boolean guarda) {
        Intent i = new Intent(guarda ? Intent.ACTION_CREATE_DOCUMENT : Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(guarda ? "application/zip" : "*/*");
        if (guarda) i.putExtra(Intent.EXTRA_TITLE, "RadioChat-copia-" + new java.text.SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new java.util.Date()) + ".zip");
        try { startActivityForResult(i, guarda ? GUARDA : RECUPERA); }
        catch (android.content.ActivityNotFoundException x) { cambio(new Aviso("Este móvil no tiene un selector de archivos").json()); }
    }

    private ComponentName alias() { return new ComponentName(this, "org.radiochat.android.Inicio"); }
    private boolean esInicio() { return getPackageManager().getComponentEnabledSetting(alias()) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED; }

    /** Pantalla de inicio: Android la abre él mismo al encender el móvil. */
    private void inicio(boolean si) {
        getPackageManager().setComponentEnabledSetting(alias(), si ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED : PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP);
        if (si) startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
    }

    private void abrePendiente() {
        if (lista && !porAbrir.isEmpty()) { web.evaluateJavascript(porAbrir, null); porAbrir = ""; }
    }

    @Override
    protected void onStart() {
        super.onStart();
        visible = true;
        app.pantalla = this;
        if (lista) { cambio(app.estacion.todo()); web.evaluateJavascript("vuelve()", null); }
        app.principal.post(nivel);
    }

    @Override
    protected void onResume() {                     // aquí, y no antes: Android exige que la pantalla ya esté a la vista
        super.onResume();
        if (!app.audio.encendida() && !app.estacion.yo().isEmpty() && puedeOir() && app.quiereRadio()) ServicioRadio.enciende(this);
    }

    @Override
    protected void onStop() {
        visible = false;
        encima(false);
        app.principal.removeCallbacks(nivel);
        app.posicion.deja();
        brujula(false);
        app.estacion.pausa(false);                  // que nadie se quede en pausa por salir a medias del asistente
        cada = 300;
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        if (app.pantalla == this) app.pantalla = null;
        web.destroy();
        super.onDestroy();
    }

    private final Runnable nivel = new Runnable() {
        @Override public void run() {
            cambio(app.audio.json());
            app.principal.postDelayed(this, cada);
        }
    };

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        web.evaluateJavascript("atras()", r -> { if (!"true".equals(r)) moveTaskToBack(true); });
    }

    /**
     * El botón de los auriculares es solo una bajada de tensión en el micrófono: el audio del walkie, o la radiofrecuencia que coge el cable,
     * pueden parecer pulsaciones. Sin esto, una larga abre el asistente de voz. Solo llegan aquí con la app a la vista y la pantalla encendida.
     */
    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (!delCable(e)) return super.dispatchKeyEvent(e);
        if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
            Log.w("RadioChat", "Pulsación falsa del cable: " + KeyEvent.keyCodeToString(e.getKeyCode()));
            if (lista && System.currentTimeMillis() - avisoCable > 60_000) {
                avisoCable = System.currentTimeMillis();
                web.evaluateJavascript("botonCable()", null);
            }
        }
        return true;
    }

    private static boolean delCable(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_HEADSETHOOK: case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE: case KeyEvent.KEYCODE_VOICE_ASSIST: return true;
            case KeyEvent.KEYCODE_VOLUME_UP: case KeyEvent.KEYCODE_VOLUME_DOWN:      // los del propio teléfono sí valen
                InputDevice d = e.getDevice();
                String n = d == null ? "" : d.getName().toLowerCase(Locale.ROOT);
                return n.contains("headset") || n.contains("jack");
            default: return false;
        }
    }

    @Override public void cambio(String json) { if (lista && visible) web.evaluateJavascript("llega(" + json + ")", null); }
    @Override public boolean mirando(String otro) { return visible && abierta.equals(otro); }

    // ---------------------------------------------------------------- permisos
    private boolean tiene(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
    private boolean puedeOir() { return tiene(Manifest.permission.RECORD_AUDIO); }

    private void enciende() {
        app.quiereRadio(true);
        List<String> v = new ArrayList<>();
        if (!puedeOir()) v.add(Manifest.permission.RECORD_AUDIO);
        if (Build.VERSION.SDK_INT >= 33 && !tiene(Manifest.permission.POST_NOTIFICATIONS)) v.add(Manifest.permission.POST_NOTIFICATIONS);
        if (v.isEmpty()) ServicioRadio.enciende(this); else requestPermissions(v.toArray(new String[0]), MICRO);
    }

    @Override
    public void onRequestPermissionsResult(int que, String[] p, int[] r) {
        if (que == MICRO) {
            if (puedeOir()) ServicioRadio.enciende(this);
            else {
                cambio(new Aviso("Sin permiso para el micrófono no se puede recibir").json());
                if (!shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        } else if (!Posicion.permitida(this)) {
            cambio(new Aviso("Sin permiso para la ubicación no se puede saber dónde estás").json());
            if (que == EXACTA) web.evaluateJavascript("cierraHoja()", null);
            if (que == ANDAR) web.evaluateJavascript("Brujula.cierra()", null);
        } else if (que == LUGAR) lugar();
        else if (que == SEGUIR) sigue();
        else if (que == EXACTA) exacta();
        else if (que == ANDAR) brujula(true);
    }

    @SuppressLint("MissingPermission")
    private void lugar() {
        if (!Posicion.permitida(this)) { pideLugar(LUGAR); return; }
        LocationManager g = (LocationManager) getSystemService(LOCATION_SERVICE);
        String con = null;
        Location l = null;
        for (String p : g.getProviders(true)) {
            Location x = g.getLastKnownLocation(p);
            if (x != null && (l == null || x.getTime() > l.getTime())) l = x;
            if (con == null || p.equals(LocationManager.NETWORK_PROVIDER)) con = p;
        }
        if (l == null && con != null && !con.equals(LocationManager.PASSIVE_PROVIDER) && Build.VERSION.SDK_INT >= 30) {
            g.getCurrentLocation(con, null, getMainExecutor(), this::zona);
            return;
        }
        zona(l);
    }

    private void zona(Location l) {
        if (l == null) { cambio(new Aviso("No se sabe dónde estás. Activa la ubicación del teléfono y prueba otra vez").json()); return; }
        cambio("{\"t\":\"zona\",\"zona\":\"" + Grid.de(l.getLatitude(), l.getLongitude(), 6) + "\"}");
    }

    private void pideLugar(int para) {
        requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, para);
    }

    /** Seguir la zona mientras se viaja. */
    private void sigue() {
        if (!Posicion.permitida(this)) { pideLugar(SEGUIR); return; }
        app.estacion.ajusta("seguir", "1");
        renueva();
        lugar();                                    // la de ahora, sin esperar al primer movimiento
    }

    /** El servicio tiene que volver a decir qué usa: el micrófono, y la ubicación si toca. */
    private void renueva() { if (app.audio.encendida()) ServicioRadio.enciende(this); }

    /** Posición exacta, para mandarla. Va afinando hasta que la página dice que pare. */
    private void exacta() {
        if (!tiene(Manifest.permission.ACCESS_FINE_LOCATION) && !preguntada) { preguntada = true; pideLugar(EXACTA); return; }
        if (!Posicion.permitida(this)) { pideLugar(EXACTA); return; }
        try {
            app.posicion.exacta((g, m) -> cambio("{\"t\":\"posicion\",\"grid\":\"" + g + "\",\"m\":" + m + "}"));
        } catch (Aviso e) {
            cambio(e.json());
            web.evaluateJavascript("cierraHoja()", null);
        }
    }

    /** Brújula hacia un punto: rumbo del móvil y posición, solo mientras está en pantalla. */
    private void brujula(boolean si) {
        brujula.para();
        app.posicion.paraAndar();
        if (si) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        else { getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); return; }
        if (!tiene(Manifest.permission.ACCESS_FINE_LOCATION) && !preguntada) { preguntada = true; pideLugar(ANDAR); return; }
        if (!Posicion.permitida(this)) { pideLugar(ANDAR); return; }
        cambio("{\"t\":\"brujula\",\"hay\":" + brujula.hay() + "}");
        brujula.empieza(giro(), (g, f) -> cambio(String.format(Locale.US, "{\"t\":\"rumbo\",\"g\":%.1f,\"fiable\":%b}", g, f)));
        try {
            app.posicion.anda(l -> {
                brujula.lugar(l);
                cambio(String.format(Locale.US, "{\"t\":\"gps\",\"lat\":%.6f,\"lon\":%.6f,\"m\":%d,\"v\":%.1f,\"g\":%s}", l.getLatitude(), l.getLongitude(), Math.round(l.getAccuracy()),
                        l.getSpeed(), l.hasBearing() ? String.format(Locale.US, "%.0f", l.getBearing()) : "null"));
            });
        } catch (Aviso e) {
            cambio(e.json());
            web.evaluateJavascript("Brujula.cierra()", null);
        }
    }

    @SuppressWarnings("deprecation")
    private int giro() { return getWindowManager().getDefaultDisplay().getRotation(); }

    @Override
    public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (lista) web.evaluateJavascript("Brujula.vuelve()", null); }

    // ---------------------------------------------------------------- órdenes de la página
    private final class Puente {
        /** Devuelve "" o un aviso en JSON. Corre en un hilo del navegador. */
        @JavascriptInterface
        public String orden(String o, String a, String b) {
            Estacion e = app.estacion;
            try {
                switch (o) {
                    case "lista": runOnUiThread(() -> { lista = true; cambio(e.todo()); abrePendiente(); }); break;
                    case "manda": e.manda(a, b); break;
                    case "apunta": e.apunta(a); break;
                    case "borranota": e.borraNota(Long.parseLong(a)); break;
                    case "historial": { String h = e.historial(a); runOnUiThread(() -> cambio(h)); break; }
                    case "guarda": runOnUiThread(() -> elige(true)); break;
                    case "recupera": runOnUiThread(() -> elige(false)); break;
                    case "leido": e.leido(a); Avisos.quita(app, a); break;
                    case "abierta": abierta = a; break;
                    case "reintenta": e.reintenta(Long.parseLong(a)); break;
                    case "cancela": e.cancela(Long.parseLong(a)); break;
                    case "vacia": e.vacia(a); break;
                    case "nota": e.anota(a, b); break;
                    case "olvida": e.olvida(a); break;
                    case "ajusta":
                        e.ajusta(a, b);
                        if (a.equals("entrada") || a.equals("salida")) app.audio.reabre();
                        if (a.equals("repetidor") || a.equals("seguir")) runOnUiThread(MainActivity.this::renueva);
                        break;
                    case "ordena": e.ordena(a, b); break;
                    case "llave": e.llave(a, b); break;
                    case "mando": e.mando(a.equals("1")); break;
                    case "reanuda": e.reanuda(); break;
                    case "escanea": runOnUiThread(() -> startActivityForResult(new Intent(MainActivity.this, Escaner.class), QR)); break;
                    case "encima": startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()))); break;
                    case "inicio": runOnUiThread(() -> MainActivity.this.inicio(a.equals("1"))); break;
                    case "anuncia": radio(); e.anunciate(); break;
                    case "prueba": radio(); app.audio.prueba(); break;
                    case "calla": e.calla(); app.audio.calla(); break;
                    case "enciende": runOnUiThread(MainActivity.this::enciende); break;
                    case "apaga": app.quiereRadio(false); ServicioRadio.apaga(app); break;
                    case "volumen": app.audio.volumen(Integer.parseInt(a.isEmpty() ? vol(e) : a)); break;
                    case "tono": radio(); app.audio.tono(Integer.parseInt(a) / 100.0, Math.min(5000, Integer.parseInt(b))); break;
                    case "pausa": e.pausa(a.equals("1")); break;
                    case "rapido": cada = a.equals("1") ? 100 : 300; break;
                    case "seguir": runOnUiThread(MainActivity.this::sigue); break;
                    case "exacta": runOnUiThread(MainActivity.this::exacta); break;
                    case "deja": runOnUiThread(app.posicion::deja); break;
                    case "brujula": runOnUiThread(() -> MainActivity.this.brujula(a.equals("1"))); break;
                    case "vibra": vibra(); break;
                    case "geo":
                        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + a + "?q=" + a + "(" + Uri.encode(b) + ")"))); }
                        catch (android.content.ActivityNotFoundException x) { throw new Aviso("No hay ninguna app de mapas instalada"); }
                        break;
                    case "lugar": runOnUiThread(MainActivity.this::lugar); break;
                    case "copia": ((ClipboardManager) getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("RadioChat", a)); break;
                    case "bateria": startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)); break;
                    default: throw new Aviso("Hay una opción no válida");
                }
                return "";
            } catch (Aviso x) {
                return x.json();
            } catch (RuntimeException x) {
                Log.e("RadioChat", "orden " + o, x);
                return new Aviso("Algo ha fallado: {n}", String.valueOf(x.getMessage())).json();
            }
        }

        @SuppressWarnings("deprecation")
        private void vibra() {
            android.os.Vibrator v = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);
            long[] t = {0, 300, 150, 300};
            if (v == null) return;
            if (Build.VERSION.SDK_INT >= 26) v.vibrate(android.os.VibrationEffect.createWaveform(t, -1)); else v.vibrate(t, -1);
        }
        private String vol(Estacion e) { return e.valor("volumen").isEmpty() ? "80" : e.valor("volumen"); }
        private void radio() { if (!app.audio.encendida()) throw new Aviso("La radio está apagada"); }

        @JavascriptInterface public String idioma() { String i = app.estacion.valor("idioma"); return !i.isEmpty() ? i : suyo().getLanguage().toLowerCase(Locale.ROOT); }
        @SuppressWarnings("deprecation")
        private Locale suyo() { android.content.res.Configuration c = getResources().getConfiguration(); return Build.VERSION.SDK_INT >= 24 ? c.getLocales().get(0) : c.locale; }
        /** La página no funciona con un navegador interno tan viejo: se abre su ficha en la tienda. En Android 7 a 9 suele ser Chrome. */
        @JavascriptInterface
        public void actualiza() {
            String p = Build.VERSION.SDK_INT >= 24 ? "com.android.chrome" : "com.google.android.webview";
            for (String u : new String[]{"market://details?id=" + p, "https://play.google.com/store/apps/details?id=" + p})
                try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); return; }
                catch (android.content.ActivityNotFoundException x) { Log.w("RadioChat", "no se abre " + u); }
        }
        @JavascriptInterface public String clave(String otro) { return app.estacion.clave(otro); }
        @JavascriptInterface public boolean encima() { return Settings.canDrawOverlays(MainActivity.this); }
        @JavascriptInterface public boolean inicio() { return esInicio(); }
        @JavascriptInterface public String version() { return BuildConfig.VERSION_NAME; }
        @JavascriptInterface public boolean ahorro() { return !((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()); }
    }
}
