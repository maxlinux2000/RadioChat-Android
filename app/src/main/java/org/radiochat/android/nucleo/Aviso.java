package org.radiochat.android.nucleo;

/** Algo que contar a la persona. El texto está en español y la pantalla lo traduce. */
public final class Aviso extends RuntimeException {
    public final String dato;

    public Aviso(String texto) { this(texto, ""); }
    public Aviso(String texto, String dato) { super(texto); this.dato = dato; }

    public String json() { return "{\"t\":\"error\",\"texto\":" + Json.q(getMessage()) + ",\"n\":" + Json.q(dato) + "}"; }
}
