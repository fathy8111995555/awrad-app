package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * أورادي: awrad the user writes for himself (own wird, own recitations, things to
 * keep, read or memorize). Stored in SharedPreferences "awrad_mine" (key "items",
 * an ordered JSON array), outside the content / overlay folders, so no update,
 * content pack or restore-content ever touches it. Part of backup / restore.
 */
public final class MyAwrad {

    private MyAwrad() {
    }

    private static SharedPreferences prefs() {
        return Extras.app().getSharedPreferences("awrad_mine", Context.MODE_PRIVATE);
    }

    public static List<JSONObject> all() {
        List<JSONObject> out = new ArrayList<JSONObject>();
        boolean rolled = false;
        try {
            String today = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                    .format(new java.util.Date());
            JSONArray a = new JSONArray(prefs().getString("items", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) {
                    /* ورد «كل يوم»: العدّاد يبدأ من صفر مع كل يوم جديد */
                    if (o.optBoolean("daily", false) && !today.equals(o.optString("day", ""))) {
                        o.put("day", today);
                        o.put("count", 0);
                        rolled = true;
                    }
                    out.add(o);
                }
            }
        } catch (Exception ignored) {
        }
        if (rolled) {
            put(out);
        }
        return out;
    }

    /** مرة واحدة أم كل يوم، وتذكير اختياري بوقت. remindH < 0 = بدون تذكير. */
    public static void setSchedule(String id, boolean daily, int remindH, int remindM) {
        if (id == null) {
            return;
        }
        List<JSONObject> list = all();
        try {
            for (JSONObject o : list) {
                if (id.equals(o.optString("id"))) {
                    o.put("daily", daily);
                    o.put("day", new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                            .format(new java.util.Date()));
                    o.put("remindH", remindH);
                    o.put("remindM", remindM);
                    put(list);
                    syncReminder(o);
                    return;
                }
            }
        } catch (Exception ignored) {
        }
    }

    /** التذكير يستخدم نظام التنبيهات الموجود (Extras.putNotif)، مفتاحه myawrad:id. */
    private static void syncReminder(JSONObject o) {
        try {
            String nid = "myawrad:" + o.optString("id");
            int h = o.optInt("remindH", -1);
            if (h < 0) {
                if (Extras.notif(nid) != null) {
                    Extras.removeNotif(nid);
                }
                return;
            }
            String title = o.optString("title", "").trim();
            if (title.length() == 0) {
                title = "وردي";
            }
            String text = o.optString("body", "").trim();
            if (text.length() > 120) {
                text = text.substring(0, 120);
            }
            if (text.length() == 0) {
                text = "حان وقت وردك";
            }
            Extras.putNotif(Extras.makeNotif(nid, title, text, "clock", 0, h, o.optInt("remindM", 0), ""));
        } catch (Exception ignored) {
        }
    }

    private static void put(List<JSONObject> list) {
        JSONArray a = new JSONArray();
        for (JSONObject o : list) {
            a.put(o);
        }
        prefs().edit().putString("items", a.toString()).apply();
    }

    public static int total() {
        return all().size();
    }

    public static JSONObject get(String id) {
        for (JSONObject o : all()) {
            if (id.equals(o.optString("id"))) {
                return o;
            }
        }
        return null;
    }

    public static String create(String title, String body, int target) {
        List<JSONObject> list = all();
        String id = "m" + System.currentTimeMillis();
        try {
            JSONObject o = new JSONObject();
            o.put("id", id);
            o.put("title", title == null ? "" : title.trim());
            o.put("body", body == null ? "" : body.trim());
            o.put("target", Math.max(0, target));
            o.put("count", 0);
            o.put("updated", System.currentTimeMillis());
            list.add(o);
            put(list);
        } catch (Exception e) {
            return null;
        }
        return id;
    }

    public static void update(String id, String title, String body, int target) {
        List<JSONObject> list = all();
        try {
            for (JSONObject o : list) {
                if (id.equals(o.optString("id"))) {
                    o.put("title", title == null ? "" : title.trim());
                    o.put("body", body == null ? "" : body.trim());
                    o.put("target", Math.max(0, target));
                    o.put("updated", System.currentTimeMillis());
                }
            }
            put(list);
        } catch (Exception ignored) {
        }
    }

    public static int setCount(String id, int count) {
        List<JSONObject> list = all();
        try {
            for (JSONObject o : list) {
                if (id.equals(o.optString("id"))) {
                    o.put("count", Math.max(0, count));
                    put(list);
                    return o.optInt("count");
                }
            }
        } catch (Exception ignored) {
        }
        return 0;
    }

    public static void delete(String id) {
        try {
            if (Extras.notif("myawrad:" + id) != null) {
                Extras.removeNotif("myawrad:" + id);
            }
        } catch (Exception ignored) {
        }
        List<JSONObject> list = all();
        for (int i = 0; i < list.size(); i++) {
            if (id.equals(list.get(i).optString("id"))) {
                list.remove(i);
                break;
            }
        }
        put(list);
    }

    /** dir = -1 up, +1 down. */
    public static void move(String id, int dir) {
        List<JSONObject> list = all();
        for (int i = 0; i < list.size(); i++) {
            if (id.equals(list.get(i).optString("id"))) {
                int j = i + dir;
                if (j >= 0 && j < list.size()) {
                    JSONObject t = list.get(i);
                    list.set(i, list.get(j));
                    list.set(j, t);
                    put(list);
                }
                return;
            }
        }
    }
}
