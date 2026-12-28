package org.radiochat.android;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.Camera;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.view.Gravity;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.TextView;
import java.util.List;
import org.radiochat.android.nucleo.LectorQR;

/** Lee con la cámara un QR: el que enseña otro RadioChat o cualquier otro. No guarda ni manda ninguna imagen. */
@SuppressWarnings("deprecation")                    // la API antigua de la cámara: basta para esto y es mucho más corta
public final class Escaner extends Activity implements SurfaceHolder.Callback, Camera.PreviewCallback {
    private SurfaceView vista;
    private TextView texto;
    private Camera camara;
    private HandlerThread hilo;
    private Handler lector;
    private boolean lista, preguntado;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        FrameLayout caja = new FrameLayout(this);
        caja.setBackgroundColor(Color.BLACK);
        vista = new SurfaceView(this);
        vista.getHolder().addCallback(this);
        texto = new TextView(this);
        texto.setText(Avisos.hablado(this).getString(R.string.escanea));
        texto.setTextColor(Color.WHITE);
        texto.setTextSize(17);
        texto.setGravity(Gravity.CENTER);
        texto.setBackgroundColor(0xb0000000);
        int m = Math.round(20 * getResources().getDisplayMetrics().density);
        texto.setPadding(m, m, m, 3 * m);
        caja.addView(vista, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        caja.addView(texto, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(caja);
    }

    @Override
    protected void onResume() {
        super.onResume();
        hilo = new HandlerThread("lector");
        hilo.start();
        lector = new Handler(hilo.getLooper());
        if (checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) abre();
        else if (!preguntado) { preguntado = true; requestPermissions(new String[]{Manifest.permission.CAMERA}, 1); }
    }

    @Override
    protected void onPause() {
        cierra();
        hilo.quitSafely();
        super.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int que, String[] p, int[] r) {
        // con permiso, onResume abre la cámara al volver
        if (r.length > 0 && r[0] != PackageManager.PERMISSION_GRANTED) { setResult(RESULT_FIRST_USER); finish(); }
    }

    private void abre() {
        if (camara != null || !lista) return;
        try {
            int cual = 0;
            Camera.CameraInfo d = new Camera.CameraInfo();
            for (int i = Camera.getNumberOfCameras() - 1; i >= 0; i--) {
                Camera.getCameraInfo(i, d);
                if (d.facing == Camera.CameraInfo.CAMERA_FACING_BACK) cual = i;
            }
            Camera.getCameraInfo(cual, d);
            camara = Camera.open(cual);
            Camera.Parameters p = camara.getParameters();
            Camera.Size t = null;
            for (Camera.Size s : p.getSupportedPreviewSizes())
                if (t == null || Math.abs(s.width * s.height - 1280 * 720) < Math.abs(t.width * t.height - 1280 * 720)) t = s;
            p.setPreviewSize(t.width, t.height);
            List<String> f = p.getSupportedFocusModes();
            for (String x : new String[]{Camera.Parameters.FOCUS_MODE_CONTINUOUS_PICTURE, Camera.Parameters.FOCUS_MODE_CONTINUOUS_VIDEO, Camera.Parameters.FOCUS_MODE_AUTO})
                if (f != null && f.contains(x)) { p.setFocusMode(x); break; }
            camara.setParameters(p);
            int g = new int[]{0, 90, 180, 270}[getWindowManager().getDefaultDisplay().getRotation() & Surface.ROTATION_270];
            int giro = d.facing == Camera.CameraInfo.CAMERA_FACING_FRONT ? (720 - d.orientation - g) % 360 : (d.orientation - g + 360) % 360;
            camara.setDisplayOrientation(giro);
            // que no se vea estirada
            FrameLayout caja = (FrameLayout) vista.getParent();
            double r = giro % 180 == 0 ? (double) t.width / t.height : (double) t.height / t.width;
            int an = Math.min(caja.getWidth(), (int) (caja.getHeight() * r));
            vista.setLayoutParams(new FrameLayout.LayoutParams(an, (int) (an / r), Gravity.CENTER));
            camara.setPreviewDisplay(vista.getHolder());
            camara.startPreview();
            camara.setOneShotPreviewCallback(this);
        } catch (Exception e) {
            Log.e("RadioChat", "cámara", e);
            cierra();
            texto.setText(Avisos.hablado(this).getString(R.string.sin_camara));
        }
    }

    private void cierra() {
        if (camara == null) return;
        camara.setOneShotPreviewCallback(null);
        camara.stopPreview();
        camara.release();
        camara = null;
    }

    @Override
    public void onPreviewFrame(byte[] d, Camera c) {
        Camera.Size t = c.getParameters().getPreviewSize();
        lector.post(() -> {
            String s = LectorQR.lee(d, t.width, t.height);
            runOnUiThread(() -> {
                if (s != null && s.startsWith("radiochat://")) { setResult(RESULT_OK, new Intent().setData(Uri.parse(s))); finish(); return; }
                if (s != null) { setResult(RESULT_OK, new Intent().putExtra("texto", s)); finish(); return; }      // la página lo enseña antes de hacer nada
                if (camara != null) camara.setOneShotPreviewCallback(this);
            });
        });
    }

    @Override public void surfaceCreated(SurfaceHolder h) { lista = true; if (hilo.isAlive() && checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) abre(); }
    @Override public void surfaceChanged(SurfaceHolder h, int f, int a, int b) { }
    @Override public void surfaceDestroyed(SurfaceHolder h) { lista = false; cierra(); }
}
