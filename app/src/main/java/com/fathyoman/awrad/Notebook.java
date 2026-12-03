package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * المفكرة الروحانية (feature-list section 10): private spiritual notebook.
 * Categories: خواطر، فوائد الأوراد، دروس مستفادة، ملاحظات يومية، متابعة
 * السلوك، أهداف روحانية، محاسبة النفس، ورؤى وأحلام (kept in a private
 * category). Search across everything, optional PIN lock (hash stored,
 * never the PIN itself), and export of the whole notebook as a UTF-8 text
 * file the user picks via SAF.
 *
 * Notes live in SharedPreferences "awrad_notebook" (index key "notes");
 * the PIN hash under "pin". The ruya category and the PIN gate together
 * cover "تسجيل الرؤى والأحلام بصورة خاصة".
 */
public final class Notebook {

    public static final class Cat {
        public final String key;
        public final String label;
        public final boolean priv;

        Cat(String k, String l, boolean p) {
            key = k;
            label = l;
            priv = p;
        }
    }

    public static final Cat[] CATS = {
            new Cat("khatirah", "خواطر", false),
            new Cat("faida", "فوائد الأوراد", false),
            new Cat("dars", "دروس مستفادة", false),
            new Cat("yawmi", "ملاحظات يومية", false),
            new Cat("suluk", "متابعة السلوك", false),
            new Cat("hadaf", "أهداف روحانية", false),
            new Cat("muhasaba", "محاسبة النفس", false),
            new Cat("ruya", "رؤى وأحلام", true),
    };

    private Notebook() {
    }

    private static SharedPreferences prefs() {
        return Extras.app().getSharedPreferences("awrad_notebook", Context.MODE_PRIVATE);
    }

    public static String catLabel(String key) {
        for (Cat c : CATS) {
            if (c.key.equals(key)) {
                return c.label;
            }
        }
        return CATS[0].label;
    }

    // ------------------------------------------------------------------ PIN

    public static boolean hasPin() {
        return !prefs().getString("pin", "").isEmpty();
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(("awrad-nb:" + s).getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static void setPin(String pin) {
        prefs().edit().putString("pin", sha256(pin)).apply();
    }

    public static void clearPin() {
        prefs().edit().remove("pin").apply();
    }

    public static boolean checkPin(String pin) {
        return sha256(pin).equals(prefs().getString("pin", ""));
    }

    // ------------------------------------------------------------------ notes

    private static JSONObject index() {
        try {
            return new JSONObject(prefs().getString("notes", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void putIndex(JSONObject o) {
        prefs().edit().putString("notes", o.toString()).apply();
    }

    /** All notes, most recently updated first. */
    public static List<JSONObject> notes() {
        List<JSONObject> out = new ArrayList<JSONObject>();
        JSONObject idx = index();
        JSONArray names = idx.names();
        if (names == null) {
            return out;
        }
        for (int i = 0; i < names.length(); i++) {
            JSONObject n = idx.optJSONObject(names.optString(i));
            if (n != null) {
                out.add(n);
            }
        }
        java.util.Collections.sort(out, new java.util.Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject a, JSONObject b) {
                boolean pa = a.has("pos"), pb = b.has("pos");
                if (pa && pb) {
                    return Integer.compare(a.optInt("pos"), b.optInt("pos"));
                }
                if (pa != pb) {
                    return pa ? -1 : 1;
                }
                return Long.compare(b.optLong("updated"), a.optLong("updated"));
            }
        });
        return out;
    }

    public static List<JSONObject> notesIn(String cat) {
        List<JSONObject> out = new ArrayList<JSONObject>();
        for (JSONObject n : notes()) {
            if (cat.equals(n.optString("cat"))) {
                out.add(n);
            }
        }
        return out;
    }

    public static int count(String cat) {
        return notesIn(cat).size();
    }

    public static int total() {
        return notes().size();
    }

    public static JSONObject note(String id) {
        return index().optJSONObject(id);
    }

    public static String create(String cat, String title, String body) {
        String id = "n" + System.currentTimeMillis();
        try {
            JSONObject n = new JSONObject();
            n.put("id", id);
            n.put("cat", cat == null ? CATS[0].key : cat);
            n.put("title", title == null ? "" : title.trim());
            n.put("body", body == null ? "" : body.trim());
            n.put("created", System.currentTimeMillis());
            n.put("updated", System.currentTimeMillis());
            JSONObject idx = index();
            idx.put(id, n);
            putIndex(idx);
        } catch (Exception e) {
            return null;
        }
        return id;
    }

    public static void update(String id, String title, String body) {
        JSONObject n = note(id);
        if (n == null) {
            return;
        }
        try {
            n.put("title", title == null ? "" : title.trim());
            n.put("body", body == null ? "" : body.trim());
            n.put("updated", System.currentTimeMillis());
            save(n);
        } catch (Exception ignored) {
        }
    }

    public static void save(JSONObject n) {
        try {
            JSONObject idx = index();
            idx.put(n.getString("id"), n);
            putIndex(idx);
        } catch (Exception ignored) {
        }
    }

    /** Manual order: dir = -1 up, +1 down (all notes get a stored position). */
    public static void move(String id, int dir) {
        List<JSONObject> list = notes();
        for (int i = 0; i < list.size(); i++) {
            if (id.equals(list.get(i).optString("id"))) {
                int j = i + dir;
                if (j < 0 || j >= list.size()) {
                    return;
                }
                JSONObject t = list.get(i);
                list.set(i, list.get(j));
                list.set(j, t);
                try {
                    JSONObject idx = index();
                    for (int k = 0; k < list.size(); k++) {
                        JSONObject o = list.get(k);
                        o.put("pos", k);
                        idx.put(o.getString("id"), o);
                    }
                    putIndex(idx);
                } catch (Exception ignored) {
                }
                return;
            }
        }
    }

    public static void delete(String id) {
        JSONObject idx = index();
        idx.remove(id);
        putIndex(idx);
    }

    // ------------------------------------------------------------------ search / export

    public static List<JSONObject> search(String query) {
        List<JSONObject> out = new ArrayList<JSONObject>();
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            return out;
        }
        for (JSONObject n : notes()) {
            if (n.optString("title").contains(q) || n.optString("body").contains(q)) {
                out.add(n);
            }
        }
        return out;
    }

    /** The whole notebook as a readable UTF-8 text document. */
    public static String exportText() {
        StringBuilder sb = new StringBuilder();
        sb.append("المفكرة الروحانية\n");
        sb.append("==================\n\n");
        for (Cat c : CATS) {
            List<JSONObject> list = notesIn(c.key);
            if (list.isEmpty()) {
                continue;
            }
            sb.append("== ").append(c.label).append(" ==\n\n");
            for (JSONObject n : list) {
                String title = n.optString("title");
                if (!title.isEmpty()) {
                    sb.append("* ").append(title).append('\n');
                }
                sb.append(n.optString("body")).append('\n');
                java.text.SimpleDateFormat df = new java.text.SimpleDateFormat(
                        "yyyy-MM-dd", java.util.Locale.US);
                sb.append("  (").append(df.format(new java.util.Date(n.optLong("created")))).append(")\n\n");
            }
        }
        return sb.toString();
    }
}
