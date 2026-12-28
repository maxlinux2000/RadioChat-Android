package org.radiochat.android;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import org.radiochat.android.nucleo.Aviso;
import org.radiochat.android.nucleo.Grid;

/** El GPS: seguir la zona mientras se viaja, y tomar la posición exacta para mandarla. Todo en el hilo principal. */
final class Posicion {
    interface Oyente { void posicion(String grid, int metros); }

    private static final long CADA = 60_000, FRESCA = 20_000;
    private static final float DISTANCIA = 300;
    private final RadioChat app;
    private final LocationManager gestor;
    private boolean siguiendo;
    private Oyente oyente;
    private float mejor;

    /** En Android 8 a 10 hay que definir los cuatro métodos. */
    private abstract static class Escucha implements LocationListener {
        @Override public void onStatusChanged(String p, int e, Bundle b) { }
        @Override public void onProviderEnabled(String p) { }
        @Override public void onProviderDisabled(String p) { }
    }

    private final LocationListener viaje = new Escucha() {
        @Override public void onLocationChanged(Location l) {
            if (l.getAccuracy() > 2000 || !Grid.fuera(app.estacion.valor("zona"), l.getLatitude(), l.getLongitude())) return;
            app.estacion.ajusta("zona", Grid.de(l.getLatitude(), l.getLongitude(), 6));
        }
    };

    private final LocationListener exacta = new Escucha() {
        @Override public void onLocationChanged(Location l) {
            if (oyente == null || (mejor > 0 && l.getAccuracy() > mejor * 1.5f)) return;
            mejor = l.getAccuracy();
            oyente.posicion(Grid.de(l.getLatitude(), l.getLongitude(), Grid.cifras(l.getAccuracy())), Math.round(l.getAccuracy()));
        }
    };

    Posicion(RadioChat a) {
        app = a;
        gestor = (LocationManager) a.getSystemService(Context.LOCATION_SERVICE);
    }

    static boolean permitida(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    boolean toca() { return app.estacion.valor("seguir").equals("1") && permitida(app); }

    @SuppressLint("MissingPermission")
    private boolean pide(LocationListener o, long cada, float distancia) {
        boolean alguno = false;
        for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER}) {
            try {
                if (!gestor.getAllProviders().contains(p)) continue;
                gestor.requestLocationUpdates(p, cada, distancia, o, Looper.getMainLooper());
                alguno |= gestor.isProviderEnabled(p);
            } catch (RuntimeException e) {          // con el permiso aproximado, algunos Android no dan el GPS
                Log.w("RadioChat", "sin " + p + ": " + e.getMessage());
            }
        }
        return alguno;
    }

    /** Se llama al encender la radio y cada vez que cambia el ajuste. */
    void sigue(boolean si) {
        if (si == siguiendo) return;
        siguiendo = si;
        if (si) pide(viaje, CADA, DISTANCIA); else gestor.removeUpdates(viaje);
    }

    @SuppressLint("MissingPermission")
    void exacta(Oyente o) {
        deja();
        oyente = o;
        for (String p : gestor.getProviders(true)) {
            Location l = gestor.getLastKnownLocation(p);
            if (l != null && SystemClock.elapsedRealtimeNanos() - l.getElapsedRealtimeNanos() < FRESCA * 1_000_000) exacta.onLocationChanged(l);
        }
        if (!pide(exacta, 1000, 0)) {
            deja();
            throw new Aviso("No se sabe dónde estás. Activa la ubicación del teléfono y prueba otra vez");
        }
    }

    interface Andando { void aqui(Location l); }
    private Andando andando;
    private long conGps;

    private final LocationListener camino = new Escucha() {
        @Override public void onLocationChanged(Location l) {
            boolean gps = LocationManager.GPS_PROVIDER.equals(l.getProvider());
            // la de la red da saltos de cientos de metros: solo mientras no haya GPS
            if (andando == null || (!gps && SystemClock.elapsedRealtime() - conGps < 15_000)) return;
            if (gps) conGps = SystemClock.elapsedRealtime();
            andando.aqui(l);
        }
    };

    /** Dónde se está, cada segundo, para la brújula. */
    void anda(Andando a) {
        paraAndar();
        andando = a;
        conGps = -20_000;
        if (!pide(camino, 1000, 0)) {
            paraAndar();
            throw new Aviso("No se sabe dónde estás. Activa la ubicación del teléfono y prueba otra vez");
        }
    }

    void paraAndar() {
        gestor.removeUpdates(camino);
        andando = null;
    }

    void deja() {
        gestor.removeUpdates(exacta);
        oyente = null;
        mejor = 0;
    }
}
