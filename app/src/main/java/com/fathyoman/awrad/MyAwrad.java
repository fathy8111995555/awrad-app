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
        try {
            JSONArray a = new JSONArray(prefs().getString("items", "[]"));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.optJSONObject(i);
                if (o != null) {
                    out.add(o);
                }
            }
        } catch (Exception ignored) {
        }
        return out;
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
