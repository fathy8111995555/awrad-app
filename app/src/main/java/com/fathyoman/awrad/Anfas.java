package com.fathyoman.awrad;

import android.content.Context;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;

/**
 * جهاد النفس: loads Fathy's own final text, shipped byte-verbatim at
 * assets/text/jihad/nafs.txt (his file, 42664050-42664064), and splits it into
 * the intro and the seven stations, each with شرح / صفات / ذكر / معنى الذكر /
 * توجيه. No wording is written or corrected here: the slices come straight
 * from the file. The only presentational step is clean(), which drops the
 * chat-copy decoration his file carries (leading '#' and '*' markers, stray
 * zero-width spaces, trailing asterisks) without touching a single letter of
 * the text itself.
 */
final class Anfas {

    static final class Soul {
        String heading = "";  // «المقام الأول: …»
        String name = "";     // the part after the colon
        String desc = "";     // الشرح: start of the station until صفاتها
        String sifat = "";    // الصفات
        String dhikrSec = ""; // الذكر المخصص + كيف يعالجها
        String meaning = "";  // معنى الذكر
        String guide = "";    // التوجيه (الدعاء)
        String dhikr = "";    // the short name inside (…) on the الذكر المخصص line
    }

    private static String intro;
    private static Soul[] souls;
    private static String[][][] adds;   // per soul: [title, src, body][] from additions.json
    private static String[][] dreams;   // per soul: [src, body] or null
    private static String busiri;       // Fathy's six Burda verses (42685362), verbatim

    static synchronized String intro(Context c) {
        load(c);
        return intro == null ? "" : intro;
    }

    static synchronized Soul soul(Context c, int i) {
        load(c);
        if (souls == null || i < 0 || i >= souls.length) {
            return new Soul();
        }
        return souls[i];
    }

    static synchronized int count(Context c) {
        load(c);
        return souls == null ? 0 : souls.length;
    }

    /** Researcher-file additions (Fathy 42667038): [title, source, body] rows, verbatim. */
    static synchronized String[][] adds(Context c, int i) {
        load(c);
        if (adds == null || i < 0 || i >= adds.length || adds[i] == null) {
            return new String[0][];
        }
        return adds[i];
    }

    /** The six Burda verses on the nafs, one بيت per line with both شطرين. */
    static synchronized String busiri(Context c) {
        load(c);
        return busiri == null ? "" : busiri;
    }

    /** Dream signs ([source, body]) or null; shown under علامات المنام, never a gate. */
    static synchronized String[] dreams(Context c, int i) {
        load(c);
        if (dreams == null || i < 0 || i >= dreams.length) {
            return null;
        }
        return dreams[i];
    }

    private static void load(Context c) {
        if (souls != null) {
            return;
        }
        try {
            InputStream in = c.getAssets().open("text/jihad/nafs.txt");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            ArrayList<String> lines = new ArrayList<String>();
            String ln;
            while ((ln = r.readLine()) != null) {
                String s = clean(ln);
                if (s.length() > 0) {
                    lines.add(s);
                }
            }
            r.close();
            parse(lines);
            loadAdds(c);
            busiri = readAsset(c, "text/jihad/busiri.txt");
        } catch (Throwable e) {
            Data.log("anfas parse: " + e);
            souls = new Soul[0];
            intro = "";
        }
    }

    /** Strips the file's copy decoration only: leading # and * bullets, stray
     *  zero-width spaces, trailing asterisks. Text letters are never touched. */
    private static String clean(String l) {
        String s = l.replace("\u200b", "").trim();
        while (s.startsWith("#") || s.startsWith("*")) {
            s = s.substring(1).trim();
        }
        while (s.endsWith("*")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }

    private static String readAsset(Context c, String path) {
        try {
            InputStream in = c.getAssets().open(path);
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String ln;
            while ((ln = r.readLine()) != null) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(ln);
            }
            r.close();
            return sb.toString();
        } catch (Throwable e) {
            Data.log("anfas asset: " + e);
            return "";
        }
    }

    private static void loadAdds(Context c) {
        try {
            InputStream in = c.getAssets().open("text/jihad/additions.json");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String ln;
            while ((ln = r.readLine()) != null) {
                sb.append(ln).append('\n');
            }
            r.close();
            org.json.JSONObject j = new org.json.JSONObject(sb.toString());
            org.json.JSONArray arr = j.optJSONArray("souls");
            int n = arr == null ? 0 : arr.length();
            adds = new String[n][][];
            dreams = new String[n][];
            for (int i = 0; i < n; i++) {
                org.json.JSONObject s = arr.optJSONObject(i);
                if (s == null) {
                    continue;
                }
                org.json.JSONArray aa = s.optJSONArray("adds");
                int m = aa == null ? 0 : aa.length();
                String[][] rows = new String[m][];
                for (int k = 0; k < m; k++) {
                    org.json.JSONObject o = aa.optJSONObject(k);
                    if (o != null) {
                        rows[k] = new String[]{o.optString("title"), o.optString("src"),
                                o.optString("body")};
                    }
                }
                adds[i] = rows;
                org.json.JSONObject dr = s.optJSONObject("dreams");
                if (dr != null) {
                    dreams[i] = new String[]{dr.optString("src"), dr.optString("body")};
                }
            }
        } catch (Throwable e) {
            Data.log("anfas adds: " + e);
            adds = new String[0][][];
            dreams = new String[0][];
        }
    }

    private static void parse(ArrayList<String> lines) {
        ArrayList<Integer> heads = new ArrayList<Integer>();
        for (int i = 0; i < lines.size(); i++) {
            String s = lines.get(i);
            if (s.startsWith("المقام") && s.indexOf(':') > 0) {
                heads.add(i);
            }
        }
        StringBuilder in = new StringBuilder();
        int first = heads.isEmpty() ? lines.size() : heads.get(0);
        for (int i = 0; i < first; i++) {
            if (in.length() > 0) {
                in.append('\n');
            }
            in.append(lines.get(i));
        }
        intro = in.toString();

        ArrayList<Soul> out = new ArrayList<Soul>();
        for (int k = 0; k < heads.size(); k++) {
            int a = heads.get(k);
            int b = (k + 1 < heads.size()) ? heads.get(k + 1) : lines.size();
            Soul s = new Soul();
            s.heading = lines.get(a);
            int colon = s.heading.indexOf(':');
            s.name = s.heading.substring(colon + 1).trim();

            int iSifat = -1, iDhikr = -1, iMean = -1, iGuide = -1;
            for (int i = a + 1; i < b; i++) {
                String l = lines.get(i);
                if (iSifat < 0 && l.startsWith("صفاتها")) {
                    iSifat = i;
                }
                if (iDhikr < 0 && l.contains("الذكر المخصص")) {
                    iDhikr = i;
                }
                if (iMean < 0 && l.startsWith("معنى الذكر")) {
                    iMean = i;
                }
                if (iGuide < 0 && l.contains("التوجه القائم")) {
                    iGuide = i;
                }
            }
            s.desc = join(lines, a + 1, end(iSifat, b));
            s.sifat = join(lines, iSifat, firstEnd(new int[]{iDhikr}, b));
            s.dhikrSec = join(lines, iDhikr, firstEnd(new int[]{iMean}, b));
            s.meaning = join(lines, iMean, firstEnd(new int[]{iGuide}, b));
            s.guide = join(lines, iGuide, b);

            // the short dhikr name inside (…) on the الذكر المخصص line
            s.dhikr = "";
            if (iDhikr >= 0) {
                String dl = lines.get(iDhikr);
                int mark = dl.indexOf("الذكر المخصص");
                int o = dl.indexOf('\u0028', mark < 0 ? 0 : mark); // '('
                if (o >= 0) {
                    int cl = dl.indexOf('\u0029', o); // ')'
                    if (cl > o) {
                        s.dhikr = dl.substring(o + 1, cl).trim();
                    }
                }
            }
            out.add(s);
        }
        souls = out.toArray(new Soul[0]);
    }

    private static int end(int idx, int fallback) {
        return idx >= 0 ? idx : fallback;
    }

    private static int firstEnd(int[] idxs, int fallback) {
        int best = -1;
        for (int i : idxs) {
            if (i >= 0 && (best < 0 || i < best)) {
                best = i;
            }
        }
        return best >= 0 ? best : fallback;
    }

    private static String join(ArrayList<String> lines, int from, int to) {
        if (from < 0 || to <= from) {
            return "";
        }
        StringBuilder b = new StringBuilder();
        for (int i = from; i < to && i < lines.size(); i++) {
            if (b.length() > 0) {
                b.append('\n');
            }
            b.append(lines.get(i));
        }
        return b.toString();
    }
}
