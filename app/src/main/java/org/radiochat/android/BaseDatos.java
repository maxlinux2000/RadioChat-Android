package org.radiochat.android;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.radiochat.android.nucleo.Almacen;
import org.radiochat.android.nucleo.Contacto;
import org.radiochat.android.nucleo.Mensaje;

final class BaseDatos extends SQLiteOpenHelper implements Almacen {
    BaseDatos(Context c) { super(c, "radiochat.db", null, 1); setWriteAheadLoggingEnabled(true); }

    @Override
    public void onCreate(SQLiteDatabase d) {
        d.execSQL("create table mensajes(n integer primary key, clase int, otro text, autor text, texto text, hora int, estado text, ref int, snr int, "
                + "via text, previo text, ultimo int, intentos int, leido int, auto int)");
        d.execSQL("create table contactos(indicativo text primary key, zona text, nota text, por text, oido int, sabida int, repetidor int, snr int, radiochat int)");
        d.execSQL("create table ajustes(clave text primary key, valor text)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase d, int de, int a) { }

    @Override
    public List<Mensaje> mensajes() {
        List<Mensaje> v = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("select n,clase,otro,autor,texto,hora,estado,ref,snr,via,previo,ultimo,intentos,leido,auto from mensajes order by n", null)) {
            while (c.moveToNext()) {
                Mensaje m = new Mensaje();
                m.n = c.getLong(0); m.clase = c.getInt(1); m.otro = c.getString(2); m.autor = c.getString(3); m.texto = c.getString(4); m.hora = c.getLong(5);
                m.estado = c.getString(6); m.ref = c.getInt(7); m.snr = c.getInt(8); m.via = c.getString(9); m.previo = c.getString(10); m.ultimo = c.getLong(11);
                m.intentos = c.getInt(12); m.leido = c.getInt(13) != 0; m.auto = c.getInt(14) != 0;
                v.add(m);
            }
        }
        return v;
    }

    @Override
    public List<Contacto> contactos() {
        List<Contacto> v = new ArrayList<>();
        try (Cursor c = getReadableDatabase().rawQuery("select indicativo,zona,nota,por,oido,sabida,repetidor,snr,radiochat from contactos", null)) {
            while (c.moveToNext()) {
                Contacto x = new Contacto(c.getString(0));
                x.zona = c.getString(1); x.nota = c.getString(2); x.por = c.getString(3); x.oido = c.getLong(4); x.sabida = c.getLong(5);
                x.repetidor = c.getLong(6); x.snr = c.getInt(7); x.radiochat = c.getInt(8) != 0;
                v.add(x);
            }
        }
        return v;
    }

    @Override
    public Map<String, String> ajustes() {
        Map<String, String> v = new HashMap<>();
        try (Cursor c = getReadableDatabase().rawQuery("select clave,valor from ajustes", null)) { while (c.moveToNext()) v.put(c.getString(0), c.getString(1)); }
        return v;
    }

    @Override
    public void guarda(Mensaje m) {
        ContentValues v = new ContentValues();
        v.put("n", m.n); v.put("clase", m.clase); v.put("otro", m.otro); v.put("autor", m.autor); v.put("texto", m.texto); v.put("hora", m.hora);
        v.put("estado", m.estado); v.put("ref", m.ref); v.put("snr", m.snr); v.put("via", m.via); v.put("previo", m.previo); v.put("ultimo", m.ultimo);
        v.put("intentos", m.intentos); v.put("leido", m.leido ? 1 : 0); v.put("auto", m.auto ? 1 : 0);
        pon("mensajes", v);
    }

    @Override
    public void guarda(Contacto c) {
        ContentValues v = new ContentValues();
        v.put("indicativo", c.indicativo); v.put("zona", c.zona); v.put("nota", c.nota); v.put("por", c.por); v.put("oido", c.oido); v.put("sabida", c.sabida);
        v.put("repetidor", c.repetidor); v.put("snr", c.snr); v.put("radiochat", c.radiochat ? 1 : 0);
        pon("contactos", v);
    }

    @Override
    public void ajusta(String clave, String valor) {
        ContentValues v = new ContentValues();
        v.put("clave", clave); v.put("valor", valor);
        pon("ajustes", v);
    }

    @Override
    public void lote(Runnable r) {
        SQLiteDatabase d = getWritableDatabase();
        d.beginTransaction();
        try { r.run(); d.setTransactionSuccessful(); } finally { d.endTransaction(); }
    }

    private void pon(String tabla, ContentValues v) { getWritableDatabase().insertWithOnConflict(tabla, null, v, SQLiteDatabase.CONFLICT_REPLACE); }

    @Override
    public void borra(Mensaje m) { getWritableDatabase().delete("mensajes", "n=?", new String[]{"" + m.n}); }

    @Override
    public void borra(Contacto c) { getWritableDatabase().delete("contactos", "indicativo=?", new String[]{c.indicativo}); }
}
