package com.fathyoman.awrad;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/**
 * Content for the «إرشاد» page (Fathy 42694639): ordered stages for the new
 * murid. Loaded from assets/text/irshad/irshad.json, which tools/gen_irshad.py
 * builds by cutting quotes programmatically from the app's own page files —
 * nothing religious is typed in code. Stage/task labels are organizational.
 */
final class IrshadContent {

    static final class Quote {
        String page;
        String pageTitle;
        String text;
    }

    static final class Task {
        String label;
        boolean count;   // false = تم اليوم, true = عدّاد يومي بهدف
        int target;      // اليومي لمهام العد
        int days;        // عدد الأيام المطلوبة لإتمام المهمة
    }

    static final class Link {
        String page;     // page id, or null
        boolean jihad;   // true = opens JihadActivity
        String title;
    }

    static final class Stage {
        String title;
        Quote[] quotes;
        Task[] tasks;
        Link[] links;
    }

    private IrshadContent() {
    }

    private static Stage[] cache;

    static synchronized Stage[] stages(Context c) {
        if (cache != null) {
            return cache;
        }
        Stage[] out = new Stage[0];
        try {
            InputStream in = c.getAssets().open("text/irshad/irshad.json");
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                sb.append(line).append('\n');
            }
            br.close();
            JSONArray arr = new JSONObject(sb.toString()).getJSONArray("stages");
            out = new Stage[arr.length()];
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Stage s = new Stage();
                s.title = o.optString("title", "المرحلة " + (i + 1));
                JSONArray qa = o.optJSONArray("quotes");
                s.quotes = new Quote[qa == null ? 0 : qa.length()];
                for (int k = 0; k < s.quotes.length; k++) {
                    JSONObject q = qa.getJSONObject(k);
                    Quote qq = new Quote();
                    qq.page = q.optString("page", "");
                    qq.pageTitle = q.optString("pageTitle", "");
                    qq.text = q.optString("text", "");
                    s.quotes[k] = qq;
                }
                JSONArray ta = o.optJSONArray("tasks");
                s.tasks = new Task[ta == null ? 0 : ta.length()];
                for (int k = 0; k < s.tasks.length; k++) {
                    JSONObject t = ta.getJSONObject(k);
                    Task tt = new Task();
                    tt.label = t.optString("label", "");
                    tt.count = "count".equals(t.optString("kind", "check"));
                    tt.target = t.optInt("target", 0);
                    tt.days = Math.max(1, t.optInt("days", 1));
                    s.tasks[k] = tt;
                }
                JSONArray la = o.optJSONArray("links");
                s.links = new Link[la == null ? 0 : la.length()];
                for (int k = 0; k < s.links.length; k++) {
                    JSONObject l = la.getJSONObject(k);
                    Link ll = new Link();
                    ll.page = l.optString("page", null);
                    ll.jihad = "jihad".equals(l.optString("activity", ""));
                    ll.title = l.optString("title", "");
                    s.links[k] = ll;
                }
                out[i] = s;
            }
        } catch (Throwable e) {
            Data.log("irshad content: " + e);
        }
        cache = out;
        return out;
    }

    static int count(Context c) {
        return stages(c).length;
    }

    static Stage stage(Context c, int i) {
        Stage[] s = stages(c);
        return i >= 0 && i < s.length ? s[i] : new Stage();
    }
}
