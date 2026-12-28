package org.radiochat.android.nucleo;

/** Un mensaje de una conversación, o un trabajo de la red: uno que llevamos para otro o que repetimos. */
public final class Mensaje {
    public static final int MIO = 0, OIDO = 1, PASO = 2, REPITE = 3;
    public long n, hora, ultimo;
    public int clase, ref = -1, snr, intentos;
    public String otro = "", autor = "", texto = "", via = "", previo = "";
    /** cola, enviando, enviado, camino, entregado, espera, fallo, cancelado, hecho, recibido o nota. */
    public String estado = "cola";
    public boolean leido, auto;
    int repasos;                                    // veces que se ha preguntado si llegó; no se guarda

    boolean pendiente() { return estado.equals("cola") || estado.equals("espera") || estado.equals("camino") || estado.equals("enviando"); }

    String json() {
        return "{\"n\":" + n + ",\"mio\":" + (clase == MIO) + ",\"otro\":" + Json.q(otro) + ",\"autor\":" + Json.q(autor) + ",\"texto\":" + Json.q(texto)
                + ",\"hora\":" + hora + ",\"estado\":" + Json.q(estado) + ",\"via\":" + Json.q(via) + ",\"snr\":" + snr + ",\"leido\":" + leido
                + ",\"auto\":" + auto + "}";
    }
}
