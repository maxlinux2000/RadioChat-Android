package org.radiochat.android.nucleo;

/** La radio, vista por la estación. */
public interface Aire {
    /** Empieza a transmitir y vuelve enseguida. */
    void emite(String linea, String nombre);
    boolean emitiendo();
    boolean ocupado();
    /** Reloj de pared, en ms. */
    long ahora();
}
