package org.radiochat.android.nucleo;

/** Una estación de la agenda. */
public final class Contacto {
    public String indicativo = "", zona = "", nota = "", por = "";
    public long oido, sabida, repetidor;            // cuándo se la oyó, se supo de ella por otra, se anunció como repetidor
    public int snr;
    public boolean radiochat;                       // confirma lo que recibe; la app Rattlegram original no

    public Contacto() { }
    public Contacto(String i) { indicativo = i; }
}
