package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * جهاد النفس progress store. The bundled text (anfas/s0.txt) states the rule:
 * the murid does not move from one name to the next «إلا إذا تم العدد
 * (100,000 مرة)», so every soul's required count defaults to 100000, taken
 * from that text, and the admin can change it per soul. Daily entries
 * (amount + date) accumulate per soul and survive restarts; the current soul
 * is simply the first one whose total has not reached its required count.
 * Admin text overrides (name/desc/dhikr/guide) sit on top of the bundled
 * wording until the researcher file lands; empty override = bundled text.
 */
final class Jihad {

    private Jihad() {
    }

    static final int DEFAULT_TARGET = 100000; // من نص التطبيق: «إلا إذا تم العدد (100,000 مرة)»

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("awrad_jihad", Context.MODE_PRIVATE);
    }

    // ------------------------------------------------------------ content overrides

    static String name(Context c, int i) {
        String o = sp(c).getString("name_" + i, "");
        return o != null && o.trim().length() > 0 ? o.trim() : Anfas.soul(c, i).name;
    }

    static String desc(Context c, int i) {
        String o = sp(c).getString("desc_" + i, "");
        return o != null && o.trim().length() > 0 ? o.trim() : Anfas.soul(c, i).desc;
    }

    static String sifat(Context c, int i) {
        String o = sp(c).getString("sifat_" + i, "");
        return o != null && o.trim().length() > 0 ? o.trim() : Anfas.soul(c, i).sifat;
    }

    static String dhikrSec(Context c, int i) {
        String o = sp(c).getString("dhikrsec_" + i, "");
        return o != null && o.trim().length() > 0 ? o.trim() : Anfas.soul(c, i).dhikrSec;
    }

    static String meaning(Context c, int i) {
        String o = sp(c).getString("meaning_" + i, "");
        return o != null && o.trim().length() > 0 ? o.trim() : Anfas.soul(c, i).meaning;
    }

    static String guide(Context c, int i) {
        String o = sp(c).getString("guide_" + i, "");
        return o != null && o.trim().length() > 0 ? o.trim() : Anfas.soul(c, i).guide;
    }

    /** The short dhikr name shown big (from the الذكر المخصص line). */
    static String dhikr(Context c, int i) {
        String o = sp(c).getString("dhikr_" + i, "");
        return o != null && o.trim().length() > 0 ? o.trim() : Anfas.soul(c, i).dhikr;
    }

    /** Burda verses (soul 0 / الأمارة); admin-overridable like the other texts. */
    static String busiri(Context c, int i) {
        String o = sp(c).getString("busiri_" + i, "");
        if (o != null && o.trim().length() > 0) {
            return o.trim();
        }
        return i == 0 ? Anfas.busiri(c) : "";
    }

    static void put(Context c, int i, String field, String v) {
        sp(c).edit().putString(field + "_" + i, v == null ? "" : v).apply();
    }

    static String override(Context c, int i, String field) {
        String o = sp(c).getString(field + "_" + i, "");
        return o == null ? "" : o;
    }

    // ------------------------------------------------------------ required count

    static int target(Context c, int i) {
        int t = sp(c).getInt("target_" + i, -1);
        return t >= 0 ? t : DEFAULT_TARGET;
    }

    static void target(Context c, int i, int t) {
        sp(c).edit().putInt("target_" + i, t).apply();
    }

    // ------------------------------------------------------------ entries

    static JSONArray entries(Context c, int i) {
        try {
            return new JSONArray(sp(c).getString("log_" + i, "[]"));
        } catch (Throwable e) {
            return new JSONArray();
        }
    }

    static int total(Context c, int i) {
        JSONArray a = entries(c, i);
        int s = 0;
        for (int k = 0; k < a.length(); k++) {
            JSONObject o = a.optJSONObject(k);
            if (o != null) {
                s += o.optInt("n", 0);
            }
        }
        return s;
    }

    /** Adds one dated entry; returns the new total. */
    static int add(Context c, int i, int n) {
        JSONArray a = entries(c, i);
        try {
            JSONObject o = new JSONObject();
            o.put("n", n);
            o.put("d", new SimpleDateFormat("yyyy/MM/dd", Locale.US).format(new Date()));
            a.put(o);
            sp(c).edit().putString("log_" + i, a.toString()).apply();
        } catch (Throwable e) {
            Data.log("jihad add: " + e);
        }
        return total(c, i);
    }

    static void removeEntry(Context c, int i, int pos) {
        JSONArray a = entries(c, i);
        JSONArray b = new JSONArray();
        for (int k = 0; k < a.length(); k++) {
            if (k != pos) {
                JSONObject o = a.optJSONObject(k);
                if (o != null) {
                    b.put(o);
                }
            }
        }
        sp(c).edit().putString("log_" + i, b.toString()).apply();
    }

    // ------------------------------------------------------------ progression

    static boolean done(Context c, int i) {
        int t = target(c, i);
        return t > 0 && total(c, i) >= t;
    }

    /** First unfinished soul; the page resumes here instead of from the top. */
    static int current(Context c) {
        int manual = sp(c).getInt("cur", -1);
        int n = Anfas.count(c);
        if (manual >= 0 && manual < n) {
            return manual;
        }
        for (int i = 0; i < n; i++) {
            if (!done(c, i)) {
                return i;
            }
        }
        return Math.max(0, n - 1);
    }

    /** Admin-only manual jump (Fathy 42668290): sets the soul the page opens on.
     *  Never touches the logs. */
    static void setCurrent(Context c, int i) {
        sp(c).edit().putInt("cur", i).apply();
    }

    static void clearCurrent(Context c) {
        sp(c).edit().remove("cur").apply();
    }

    /** Regular users: only souls up to the current one open; everything after
     *  is fully locked — no entry, no preview (Fathy 42668290). */
    static boolean unlocked(Context c, int i) {
        return i <= current(c);
    }

    /** Parses user input accepting Arabic-Indic digits; 0 when nothing valid. */
    static int parseCount(String s) {
        if (s == null) {
            return 0;
        }
        StringBuilder b = new StringBuilder();
        for (int k = 0; k < s.length(); k++) {
            char ch = s.charAt(k);
            if (ch >= '0' && ch <= '9') {
                b.append(ch);
            } else if (ch >= '٠' && ch <= '٩') {
                b.append((char) ('0' + (ch - '٠')));
            } else if (ch >= '۰' && ch <= '۹') {
                b.append((char) ('0' + (ch - '۰')));
            }
        }
        if (b.length() == 0 || b.length() > 9) {
            return 0;
        }
        try {
            return Integer.parseInt(b.toString());
        } catch (Throwable e) {
            return 0;
        }
    }
}
