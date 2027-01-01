package wc;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Короткое описание каждой функции. */
public class Desc {
    private static final Map<String, String> TEXT = new HashMap<String, String>();
    private static final Map<String, List<String>> WRAPPED = new HashMap<String, List<String>>();

    static {
        try {
            BufferedReader in = new BufferedReader(new InputStreamReader(Desc.class.getResourceAsStream("/assets/waterclient/desc.txt"), "UTF-8"));
            for (String s; (s = in.readLine()) != null; ) {
                int bar = s.indexOf('|');
                if (bar > 0) TEXT.put(s.substring(0, bar), s.substring(bar + 1));
            }
            in.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String of(String name) {
        String s = TEXT.get(name);
        return s == null ? "" : s;
    }

    /** Описание, разбитое на строки под ширину карточки. */
    public static List<String> lines(String name) {
        List<String> out = WRAPPED.get(name);
        if (out != null) return out;
        out = new ArrayList<String>();
        String row = "";
        for (String word : of(name).split(" ")) {
            String next = row.isEmpty() ? word : row + " " + word;
            if (!row.isEmpty() && Gfx.width(next, 7.5f, false) > 112) {
                out.add(row);
                row = word;
            } else {
                row = next;
            }
        }
        if (!row.isEmpty()) out.add(row);
        WRAPPED.put(name, out);
        return out;
    }
}
