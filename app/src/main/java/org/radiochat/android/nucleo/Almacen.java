package org.radiochat.android.nucleo;

import java.util.List;
import java.util.Map;

/** Dónde se guarda todo. En el teléfono, SQLite; en las pruebas, memoria. */
public interface Almacen {
    List<Mensaje> mensajes();
    List<Contacto> contactos();
    Map<String, String> ajustes();
    void guarda(Mensaje m);
    void borra(Mensaje m);
    void guarda(Contacto c);
    void borra(Contacto c);
    void ajusta(String clave, String valor);
    /** Muchos cambios de una vez: o se guardan todos o ninguno. */
    void lote(Runnable r);
}
