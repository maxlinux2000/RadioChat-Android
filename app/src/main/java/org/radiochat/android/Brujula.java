package org.radiochat.android;

import android.content.Context;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.location.Location;
import android.view.Surface;

/** Hacia dónde apunta el móvil, en grados desde el norte verdadero. Sin sensor magnético no hay rumbo: queda el del GPS al andar. */
final class Brujula implements SensorEventListener {
    interface Oyente { void rumbo(float grados, boolean fiable); }

    private final SensorManager gestor;
    private Oyente oyente;
    private int giro;
    private float declinacion;
    private boolean fiable = true;
    private long ultimo;
    private final float[] r = new float[9], q = new float[9], o = new float[3];

    Brujula(Context c) { gestor = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE); }

    private Sensor sensor() {
        Sensor s = gestor.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        return s != null ? s : gestor.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR);      // sin giroscopio
    }

    boolean hay() { return sensor() != null; }

    void empieza(int rotacion, Oyente n) {
        para();
        giro = rotacion;
        Sensor s = sensor();
        if (s == null) return;
        oyente = n;
        gestor.registerListener(this, s, SensorManager.SENSOR_DELAY_UI);
        Sensor m = gestor.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);                       // solo para saber si está descalibrada
        if (m != null) gestor.registerListener(this, m, SensorManager.SENSOR_DELAY_NORMAL);
    }

    void para() { gestor.unregisterListener(this); oyente = null; }

    void lugar(Location l) { declinacion = new GeomagneticField((float) l.getLatitude(), (float) l.getLongitude(), (float) l.getAltitude(), System.currentTimeMillis()).getDeclination(); }

    @Override
    public void onSensorChanged(SensorEvent e) {
        if (oyente == null || e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD || e.timestamp - ultimo < 90_000_000) return;
        ultimo = e.timestamp;
        SensorManager.getRotationMatrixFromVector(r, e.values);
        int x = SensorManager.AXIS_X, y = SensorManager.AXIS_Y;
        if (giro == Surface.ROTATION_90) { x = SensorManager.AXIS_Y; y = SensorManager.AXIS_MINUS_X; }
        else if (giro == Surface.ROTATION_180) { x = SensorManager.AXIS_MINUS_X; y = SensorManager.AXIS_MINUS_Y; }
        else if (giro == Surface.ROTATION_270) { x = SensorManager.AXIS_MINUS_Y; y = SensorManager.AXIS_X; }
        SensorManager.remapCoordinateSystem(r, x, y, q);
        // tumbado cuenta hacia dónde va el borde de arriba; de pie, hacia dónde mira su espalda
        double g = Math.abs(q[8]) > 0.6 ? Math.atan2(q[1], q[4]) : Math.atan2(-q[2], -q[5]);
        oyente.rumbo((float) ((Math.toDegrees(g) + declinacion + 720) % 360), fiable);
    }

    @Override
    public void onAccuracyChanged(Sensor s, int a) { if (s.getType() == Sensor.TYPE_MAGNETIC_FIELD) fiable = a >= SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM; }
}
