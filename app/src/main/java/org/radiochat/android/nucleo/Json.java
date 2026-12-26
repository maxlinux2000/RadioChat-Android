package org.radiochat.android.nucleo;

import java.util.Iterator;

final class Json {
    static String q(String s) {
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') b.append('\\').append(c);
            else if (c < 32 || c == 0x2028 || c == 0x2029) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        return b.append('"').toString();
    }

    static String lista(Iterable<String> v) {
        StringBuilder b = new StringBuilder("[");
        for (Iterator<String> i = v.iterator(); i.hasNext(); ) b.append(i.next()).append(i.hasNext() ? "," : "");
        return b.append(']').toString();
    }

    private Json() { }
}
