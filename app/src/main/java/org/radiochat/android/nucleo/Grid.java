package org.radiochat.android.nucleo;

/** Localizador Maidenhead. 6 caracteres: unos 5 x 7 km; 8: 460 x 700 m; 10: 19 x 30 m (a la altura de España). */
public final class Grid {
    public static String de(double lat, double lon, int n) {
        double x = Math.max(0, Math.min(359.9999999, lon + 180)) / 20, y = Math.max(0, Math.min(179.9999999, lat + 90)) / 10;
        int[] partes = {18, 10, 24, 10, 24};
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < n / 2; i++) {
            int a = Math.min(partes[i] - 1, (int) (x + 1e-9)), b = Math.min(partes[i] - 1, (int) (y + 1e-9));
            char base = partes[i] == 10 ? '0' : 'A';
            s.append((char) (base + a)).append((char) (base + b));
            if (i + 1 < partes.length) { x = Math.max(0, x - a) * partes[i + 1]; y = Math.max(0, y - b) * partes[i + 1]; }
        }
        return s.toString();
    }

    /** Los caracteres que tienen sentido con ese margen de error, en metros. */
    public static int cifras(double metros) { return metros <= 100 ? 10 : metros <= 700 ? 8 : 6; }

    /** ¿Se ha salido de esa zona de 6? Con un poco de margen, para no estar cambiando sin parar en el borde. */
    public static boolean fuera(String zona, double lat, double lon) {
        if (!zona.matches("[A-R]{2}\\d\\d[A-X]{2}")) return true;
        double an = 1 / 12.0, al = 1 / 24.0, margen = 0.06;
        double x = (zona.charAt(0) - 'A') * 20 - 180 + (zona.charAt(2) - '0') * 2 + (zona.charAt(4) - 'A') * an;
        double y = (zona.charAt(1) - 'A') * 10 - 90 + (zona.charAt(3) - '0') + (zona.charAt(5) - 'A') * al;
        return lon < x - an * margen || lon > x + an * (1 + margen) || lat < y - al * margen || lat > y + al * (1 + margen);
    }

    private Grid() { }
}
