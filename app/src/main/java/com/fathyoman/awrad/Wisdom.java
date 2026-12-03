package com.fathyoman.awrad;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * حكمة اليوم (feature-list section 1). The daily line comes from the app's
 * own shipped texts - the content Fathy already verified - never typed in by
 * hand and never fetched. Picking is deterministic per day, and the card
 * names the source page and opens it on tap.
 */
public final class Wisdom {

    /** One picked line: text, its page id, and the page's display label. */
    public static class Pick {
        public String text = "";
        public String pageId = "";
        public String label = "";
    }

    private Wisdom() {
    }

    public static Pick today() {
        Pick out = new Pick();
        try {
            List<String[]> lines = new ArrayList<>();
            JSONArray ids = Data.pageIds();
            for (int i = 0; i < ids.length(); i++) {
                String pid = ids.optString(i);
                JSONObject page = Data.page(pid);
                if (page == null) {
                    continue;
                }
                JSONArray texts = page.optJSONArray("texts");
                if (texts == null) {
                    continue;
                }
                for (int j = 0; j < texts.length(); j++) {
                    String t = Data.text(pid, j);
                    if (t == null) {
                        continue;
                    }
                    collect(lines, pid, t);
                }
            }
            if (lines.isEmpty()) {
                return out;
            }
            // deterministic daily pick
            java.util.Calendar g = java.util.Calendar.getInstance();
            int dayKey = g.get(java.util.Calendar.YEAR) * 1000
                    + g.get(java.util.Calendar.DAY_OF_YEAR);
            String[] row = lines.get(dayKey % lines.size());
            out.pageId = row[0];
            out.text = row[1];
            out.label = Data.pageTitle(row[0]);
        } catch (Throwable e) {
            Data.log("wisdom: " + e);
        }
        return out;
    }

    /** Splits a block into candidate wisdom lines (sentence-ish, readable length). */
    private static void collect(List<String[]> out, String pid, String block) {
        String[] parts = block.split("(?<=[.!؟?])|\\n");
        for (String p : parts) {
            String s = p.trim();
            if (s.length() >= 40 && s.length() <= 160) {
                out.add(new String[]{pid, s});
            }
        }
    }
}
