package org.radiochat.android;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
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
import android.view.View;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;
import org.radiochat.android.nucleo.Aviso;
import org.radiochat.android.nucleo.Estacion;

/** La pantalla: una página propia (assets/web) que habla con la estación. No carga nada de Internet: la app ni siquiera tiene permiso. */
public final class MainActivity extends Activity implements RadioChat.Pantalla {
    private static final String PAGINA = "file:///android_asset/web/index.html";
    private static final int MICRO = 1, LUGAR = 2;
    private RadioChat app;
    private WebView web;
    private boolean lista, visible;
    private volatile String abierta = "";
    private String porAbrir = "";

    @Override
    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        app = (RadioChat) getApplication();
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
        web.loadUrl(PAGINA);
        web.requestFocus();
        mira(getIntent());
        new Thread(() -> Log.i("RadioChat", AudioRadio.comprueba() ? "módem correcto" : "EL MÓDEM NO FUNCIONA")).start();
    }

    @Override
    protected void onNewIntent(Intent i) { super.onNewIntent(i); mira(i); }

    private void mira(Intent i) {
        String o = i.getStringExtra(Avisos.OTRO), t = Intent.ACTION_SEND.equals(i.getAction()) ? i.getStringExtra(Intent.EXTRA_TEXT) : null;
        if (t != null) porAbrir = "comparte(" + JSONObject.quote(t) + ")";
        else if (o != null && !o.isEmpty()) porAbrir = "abre(" + JSONObject.quote(o) + ")";
        abrePendiente();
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
        if (!app.audio.encendida() && !app.estacion.yo().isEmpty() && puedeOir() && getPreferences(MODE_PRIVATE).getBoolean("encendida", true)) ServicioRadio.enciende(this);
    }

    @Override
    protected void onStop() {
        visible = false;
        app.principal.removeCallbacks(nivel);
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
            app.principal.postDelayed(this, 300);
        }
    };

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        web.evaluateJavascript("atras()", r -> { if (!"true".equals(r)) moveTaskToBack(true); });
    }

    @Override public void cambio(String json) { if (lista && visible) web.evaluateJavascript("llega(" + json + ")", null); }
    @Override public boolean mirando(String otro) { return visible && abierta.equals(otro); }

    // ---------------------------------------------------------------- permisos
    private boolean tiene(String p) { return checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED; }
    private boolean puedeOir() { return tiene(Manifest.permission.RECORD_AUDIO); }

    private void enciende() {
        getPreferences(MODE_PRIVATE).edit().putBoolean("encendida", true).apply();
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
        } else if (que == LUGAR && tiene(Manifest.permission.ACCESS_COARSE_LOCATION)) lugar();
    }

    @SuppressLint("MissingPermission")
    private void lugar() {
        if (!tiene(Manifest.permission.ACCESS_COARSE_LOCATION)) { requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, LUGAR); return; }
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
        double x = l.getLongitude() + 180, y = l.getLatitude() + 90;
        cambio("{\"t\":\"zona\",\"zona\":\"" + (char) ('A' + (int) (x / 20)) + (char) ('A' + (int) (y / 10)) + (int) (x % 20 / 2) + (int) (y % 10)
                + (char) ('A' + (int) (x % 2 * 12)) + (char) ('A' + (int) (y % 1 * 24)) + "\"}");
    }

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
                        if (a.equals("repetidor") && app.audio.encendida()) runOnUiThread(() -> ServicioRadio.enciende(MainActivity.this));      // renueva el aviso fijo
                        break;
                    case "anuncia": radio(); e.anunciate(); break;
                    case "prueba": radio(); app.audio.prueba(); break;
                    case "calla": e.calla(); app.audio.calla(); break;
                    case "enciende": runOnUiThread(MainActivity.this::enciende); break;
                    case "apaga": getPreferences(MODE_PRIVATE).edit().putBoolean("encendida", false).apply(); ServicioRadio.apaga(app); break;
                    case "volumen": app.audio.volumen(); break;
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

        private void radio() { if (!app.audio.encendida()) throw new Aviso("La radio está apagada"); }

        @JavascriptInterface public String idioma() { return getResources().getConfiguration().getLocales().get(0).getLanguage().toLowerCase(Locale.ROOT); }
        @JavascriptInterface public String version() { return BuildConfig.VERSION_NAME; }
        @JavascriptInterface public boolean ahorro() { return !((PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName()); }
    }
}
