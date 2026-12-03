package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * Tasbeeh counters (feature-list section 4). Multiple named counters, each
 * with a target, an up/down mode and a saved position, so counting resumes
 * after the app closes. Sessions and day totals feed the stats screen and
 * the export. All local.
 */
public final class Tasbeeh {

    private static Context ctx;

    private Tasbeeh() {
    }

    public static void init(Context c) {
        if (c != null) {
            ctx = c.getApplicationContext();
            ensureDefaults();
        }
    }

    private static SharedPreferences prefs() {
        return ctx.getSharedPreferences("awrad_tasbeeh", Context.MODE_PRIVATE);
    }

    private static JSONObject store() {
        try {
            return new JSONObject(prefs().getString("counters", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void save(JSONObject o) {
        prefs().edit().putString("counters", o.toString()).apply();
    }

    public static void ensureDefaults() {
        JSONObject o = store();
        if (o.length() > 0) {
            return;
        }
        try {
            add(o, "سبحان الله", 33);
            add(o, "الحمد لله", 33);
            add(o, "الله أكبر", 34);
            add(o, "لا إله إلا الله", 100);
            add(o, "أستغفر الله", 100);
            add(o, "اللهم صل على محمد", 100);
            save(o);
        } catch (Exception ignored) {
        }
    }

    private static void add(JSONObject o, String name, int target) throws Exception {
        JSONObject c = new JSONObject();
        c.put("name", name);
        c.put("target", target);
        c.put("count", 0);
        c.put("rounds", 0);
        c.put("down", false);
        o.put("c" + System.nanoTime(), c);
    }

    public static List<JSONObject> all() {
        JSONObject o = store();
        List<JSONObject> out = new ArrayList<>();
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            JSONObject c = o.optJSONObject(it.next());
            if (c != null) {
                out.add(c);
            }
        }
        return out;
    }

    public static JSONObject find(String id) {
        return store().optJSONObject(id);
    }

    public static List<String> ids() {
        JSONObject o = store();
        List<String> out = new ArrayList<>();
        java.util.Iterator<String> it = o.keys();
        while (it.hasNext()) {
            out.add(it.next());
        }
        return out;
    }

    public static String create(String name, int target) {
        JSONObject o = store();
        try {
            JSONObject c = new JSONObject();
            c.put("name", name);
            c.put("target", Math.max(1, target));
            c.put("count", 0);
            c.put("rounds", 0);
            c.put("down", false);
            String id = "c" + System.currentTimeMillis();
            o.put(id, c);
            save(o);
            return id;
        } catch (Exception e) {
            return "";
        }
    }

    public static void remove(String id) {
        JSONObject o = store();
        o.remove(id);
        save(o);
    }

    public static void rename(String id, String name) {
        JSONObject o = store();
        JSONObject c = o.optJSONObject(id);
        try {
            if (c != null) {
                c.put("name", name);
                save(o);
            }
        } catch (Exception ignored) {
        }
    }

    public static void setTarget(String id, int target) {
        JSONObject o = store();
        JSONObject c = o.optJSONObject(id);
        try {
            if (c != null) {
                c.put("target", Math.max(1, target));
                save(o);
            }
        } catch (Exception ignored) {
        }
    }

    public static void setDown(String id, boolean down) {
        JSONObject o = store();
        JSONObject c = o.optJSONObject(id);
        try {
            if (c != null) {
                c.put("down", down);
                save(o);
            }
        } catch (Exception ignored) {
        }
    }

    public static void reset(String id) {
        JSONObject o = store();
        JSONObject c = o.optJSONObject(id);
        try {
            if (c != null) {
                c.put("count", 0);
                c.put("rounds", 0);
                save(o);
            }
        } catch (Exception ignored) {
        }
    }

    /**
     * One tap. Up mode counts to the target then wraps and counts a round;
     * down mode counts down from the target to zero the same way. Returns the
     * counter after the tap; doneFlag is set when a round completed.
     */
    public static JSONObject tap(String id, boolean[] doneFlag) {
        JSONObject o = store();
        JSONObject c = o.optJSONObject(id);
        if (c == null) {
            return null;
        }
        try {
            int count = c.optInt("count", 0);
            int target = Math.max(1, c.optInt("target", 33));
            boolean down = c.optBoolean("down", false);
            boolean done = false;
            if (down) {
                if (count <= 0) {
                    count = target;
                }
                count--;
                if (count <= 0) {
                    done = true;
                    c.put("rounds", c.optInt("rounds", 0) + 1);
                    count = target;
                }
            } else {
                count++;
                if (count >= target) {
                    done = true;
                    c.put("rounds", c.optInt("rounds", 0) + 1);
                    count = 0;
                }
            }
            c.put("count", count);
            doneFlag[0] = done;
            save(o);
            recordTap();
        } catch (Exception ignored) {
        }
        return c;
    }

    // ---------------------------------------------------------- stats

    private static String dayKey(Calendar cal) {
        return cal.get(Calendar.YEAR) + "-" + (cal.get(Calendar.MONTH) + 1) + "-"
                + cal.get(Calendar.DAY_OF_MONTH);
    }

    private static void recordTap() {
        JSONObject days;
        try {
            days = new JSONObject(prefs().getString("days", "{}"));
        } catch (Exception e) {
            days = new JSONObject();
        }
        String key = dayKey(Calendar.getInstance());
        try {
            days.put(key, days.optInt(key, 0) + 1);
        } catch (Exception ignored) {
        }
        prefs().edit().putString("days", days.toString()).apply();
    }

    public static int today() {
        try {
            return new JSONObject(prefs().getString("days", "{}"))
                    .optInt(dayKey(Calendar.getInstance()), 0);
        } catch (Exception e) {
            return 0;
        }
    }

    /** Taps in the last n days (including today). */
    public static int lastDays(int n) {
        try {
            JSONObject days = new JSONObject(prefs().getString("days", "{}"));
            int sum = 0;
            Calendar cal = Calendar.getInstance();
            for (int i = 0; i < n; i++) {
                sum += days.optInt(dayKey(cal), 0);
                cal.add(Calendar.DAY_OF_MONTH, -1);
            }
            return sum;
        } catch (Exception e) {
            return 0;
        }
    }

    public static int grandTotal() {
        try {
            JSONObject days = new JSONObject(prefs().getString("days", "{}"));
            int sum = 0;
            java.util.Iterator<String> it = days.keys();
            while (it.hasNext()) {
                sum += days.optInt(it.next(), 0);
            }
            return sum;
        } catch (Exception e) {
            return 0;
        }
    }

    // ---------------------------------------------------------- sessions log

    public static void logSession(String name, int taps, long millis) {
        try {
            JSONArray log = new JSONArray(prefs().getString("sessions", "[]"));
            JSONObject s = new JSONObject();
            s.put("name", name);
            s.put("taps", taps);
            s.put("ms", millis);
            s.put("at", System.currentTimeMillis());
            log.put(s);
            while (log.length() > 200) {
                JSONArray trimmed = new JSONArray();
                for (int i = log.length() - 200; i < log.length(); i++) {
                    trimmed.put(log.get(i));
                }
                log = trimmed;
            }
            prefs().edit().putString("sessions", log.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static JSONArray sessions() {
        try {
            return new JSONArray(prefs().getString("sessions", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    /** Stats as shareable plain text (تصدير إحصائيات التسبيح). */
    public static String exportStats() {
        StringBuilder b = new StringBuilder();
        b.append("إحصائيات التسبيح - ").append(Hijri.todayLine()).append("\n\n");
        b.append("اليوم: ").append(today()).append("\n");
        b.append("آخر ٧ أيام: ").append(lastDays(7)).append("\n");
        b.append("آخر ٣٠ يومًا: ").append(lastDays(30)).append("\n");
        b.append("الإجمالي: ").append(grandTotal()).append("\n\nالعدادات:\n");
        for (JSONObject c : all()) {
            b.append("- ").append(c.optString("name")).append(": ")
                    .append(c.optInt("count")).append(" / ").append(c.optInt("target"))
                    .append(" (جولات: ").append(c.optInt("rounds")).append(")\n");
        }
        return b.toString();
    }

    // ---------------------------------------------------------- feedback prefs

    public static boolean vibrate() {
        return prefs().getBoolean("vibrate", true);
    }

    public static void setVibrate(boolean on) {
        prefs().edit().putBoolean("vibrate", on).apply();
    }

    public static boolean sound() {
        return prefs().getBoolean("sound", false);
    }

    public static void setSound(boolean on) {
        prefs().edit().putBoolean("sound", on).apply();
    }

    /** Ring style index (تغيير شكل السبحة). */
    public static int style() {
        return prefs().getInt("style", 0);
    }

    public static void setStyle(int s) {
        prefs().edit().putInt("style", s).apply();
    }
}
