package com.fathyoman.awrad;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * مطابقة المصدر: يتحقق من أي اقتباس قرآني أو ذكر معروف داخل نص، حرفًا حرفًا
 * بالتشكيل، ضد مصادر التطبيق نفسها (quran/quran.txt.gz وملفات tools/*.js).
 * لا يولّد أي نص: التصحيح المعروض هو نص المصدر كما هو. ما لا مصدر له يُحسب
 * "غير موثّق" ولا يُقترح له شيء. محلي بالكامل، بلا إنترنت.
 */
public final class Verify {
    private Verify() {
    }

    public static final class Fix {
        public int start, end;
        public String wrong, right, source;
    }

    public static final class Result {
        public final ArrayList<Fix> fixes = new ArrayList<Fix>();
        public final ArrayList<int[]> spans = new ArrayList<int[]>(); // نطاقات موثقة [بدء، نهاية) بالأحرف
        public int verifiedWords;
        public int unverifiedWords;
    }

    private static final class Entry {
        String[] nw; // كلمات مطبّعة
        String[] ow; // كلمات أصلية
        int[] oc;    // إزاحة بداية كل كلمة في النص الأصلي للمصدر
        String label;
    }

    private static ArrayList<Entry> corpus;
    private static Map<String, ArrayList<int[]>> shingle; // ٤ كلمات -> [(مدخل، كلمة)]
    private static boolean tried;

    // ------------------------------------------------------------------ corpus

    private static synchronized void build(Context c) {
        if (corpus != null || tried) {
            return;
        }
        tried = true;
        corpus = new ArrayList<Entry>();
        shingle = new HashMap<String, ArrayList<int[]>>();
        try {
            Quran.init(c);
        } catch (Throwable ignored) {
        }
        // 1) المصحف: نص التطبيق نفسه
        try {
            InputStream in = c.getAssets().open("quran/quran.txt.gz");
            BufferedReader br = new BufferedReader(new InputStreamReader(new GZIPInputStream(in), "UTF-8"));
            String ln;
            while ((ln = br.readLine()) != null) {
                String[] p = ln.split("\\|", 3);
                if (p.length != 3) {
                    continue;
                }
                int s, a;
                try {
                    s = Integer.parseInt(p[0].trim());
                    a = Integer.parseInt(p[1].trim());
                } catch (NumberFormatException e) {
                    continue;
                }
                String label = "المصحف · " + Quran.surahName(s) + " " + AwWidgets.ar(a);
                addEntry(p[2], label);
            }
            br.close();
        } catch (Throwable e) {
            // بلا مصحف لا مطابقة قرآنية
        }
        // 2) الأذكار
        addJsEntries(c, "tools/adhkar_data.js", "AWP_ADHKAR", "أذكار التطبيق");
        addJsEntries(c, "tools/istikhara_data.js", "AW_ISTIKHARA", "دعاء الاستخارة (متن التطبيق)");
        addJsEntries(c, "tools/tahajjud_data.js", "AW_TAHAJJUD", "دعاء التهجد (متن التطبيق)");
        // الفهرس
        for (int e = 0; e < corpus.size(); e++) {
            Entry en = corpus.get(e);
            for (int w = 0; w + 4 <= en.nw.length; w++) {
                String k = key(en.nw, w);
                ArrayList<int[]> l = shingle.get(k);
                if (l == null) {
                    l = new ArrayList<int[]>();
                    shingle.put(k, l);
                }
                if (l.size() < 64) {
                    l.add(new int[]{e, w});
                }
            }
        }
    }

    private static void addJsEntries(Context c, String file, String var, String labelBase) {
        try {
            InputStream in = c.getAssets().open(file);
            byte[] b = new byte[in.available()];
            int n = 0;
            while (n < b.length) {
                int r = in.read(b, n, b.length - n);
                if (r < 0) {
                    break;
                }
                n += r;
            }
            in.close();
            String s = new String(b, 0, n, "UTF-8");
            int eq = s.indexOf('=');
            if (eq < 0) {
                return;
            }
            String js = s.substring(eq + 1).trim();
            if (js.endsWith(";")) {
                js = js.substring(0, js.length() - 1);
            }
            if (js.startsWith("[")) {
                JSONArray arr = new JSONArray(js);
                for (int i = 0; i < arr.length(); i++) {
                    Object o = arr.opt(i);
                    if (o instanceof JSONObject) {
                        JSONObject d = (JSONObject) o;
                        String t = d.optString("text");
                        if (t.length() > 0) {
                            String src = d.optString("source");
                            addEntry(t, "أذكار التطبيق".equals(labelBase) && src.length() > 0
                                    ? labelBase + " · " + src : labelBase);
                        }
                    } else if (o instanceof String && ((String) o).trim().length() > 0) {
                        addEntry((String) o, labelBase);
                    }
                }
            } else if (js.startsWith("\"")) {
                addEntry(new JSONArray("[" + js + "]").getString(0), labelBase);
            }
        } catch (Throwable e) {
            // ملف اختياري
        }
    }

    private static void addEntry(String text, String label) {
        String[][] w = words(text);
        if (w == null || w[0].length < 4) {
            return;
        }
        Entry e = new Entry();
        e.nw = w[0];
        e.ow = w[1];
        e.oc = new int[w[0].length];
        for (int i = 0; i < e.oc.length; i++) {
            e.oc[i] = Integer.parseInt(w[2][i]);
        }
        e.label = label;
        corpus.add(e);
    }

    private static String key(String[] w, int i) {
        return w[i] + '\u0001' + w[i + 1] + '\u0001' + w[i + 2] + '\u0001' + w[i + 3];
    }

    /** يعيد [كلمات مطبّعة، كلمات أصلية، إزاحات] أو null. */
    private static String[][] words(String s) {
        StringBuilder nb = new StringBuilder(s.length());
        int[] map = new int[s.length() + 1]; // موضع مطبّع -> موضع أصلي
        int ni = 0;
        boolean lastSpace = true;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            char n = norm(c);
            if (n == 0) {
                continue;
            }
            if (n == ' ') {
                if (!lastSpace) {
                    nb.append(' ');
                    map[ni++] = i;
                    lastSpace = true;
                }
            } else {
                nb.append(n);
                map[ni++] = i;
                lastSpace = false;
            }
        }
        map[ni] = s.length();
        String norm = nb.toString();
        String[] nw = norm.trim().split(" ");
        if (nw.length == 0 || nw[0].isEmpty()) {
            return null;
        }
        String[] ow = new String[nw.length];
        String[] oc = new String[nw.length];
        int pos = 0;
        for (int i = 0; i < nw.length; i++) {
            int idx = norm.indexOf(nw[i], pos);
            int oStart = map[idx];
            int oEnd = map[idx + nw[i].length()];
            ow[i] = s.substring(oStart, oEnd);
            oc[i] = String.valueOf(oStart);
            pos = idx + nw[i].length();
        }
        return new String[][]{nw, ow, oc};
    }

    private static char norm(char c) {
        if (c == 'ـ' || (c >= 'ً' && c <= 'ْ') || c == 'ٰ'
                || (c >= 'ۖ' && c <= 'ۭ')) {
            return 0; // تشكيل وتطويل ورموز قرآنية
        }
        switch (c) {
            case 'أ':
            case 'إ':
            case 'آ':
            case 'ٱ':
                return 'ا';
            case 'ى':
                return 'ي';
            case 'ة':
                return 'ه';
            default:
                break;
        }
        if ((c >= 'ء' && c <= 'غ') || (c >= 'ف' && c <= 'ي') || (c >= 'ٮ' && c <= 'ۓ')) {
            return c;
        }
        return ' ';
    }

    // ------------------------------------------------------------------ check

    public static Result check(Context c, String text) {
        Result r = new Result();
        try {
            build(c);
            if (corpus == null || corpus.isEmpty() || text == null) {
                return r;
            }
            String[][] w = words(text);
            if (w == null) {
                return r;
            }
            String[] pw = w[0];
            String[] ow = w[1];
            int[] po = new int[pw.length];
            for (int i = 0; i < po.length; i++) {
                po[i] = Integer.parseInt(w[2][i]);
            }
            int n = pw.length;
            // نطاقات المطابقة
            ArrayList<int[]> spans = new ArrayList<int[]>(); // ps,pe,cs,entry
            HashSet<String> seen = new HashSet<String>();
            for (int i = 0; i + 4 <= n; i++) {
                ArrayList<int[]> hits = shingle.get(key(pw, i));
                if (hits == null) {
                    continue;
                }
                for (int[] h : hits) {
                    Entry e = corpus.get(h[0]);
                    int ps = i, cs = h[1];
                    while (ps - 1 >= 0 && cs - 1 >= 0 && pw[ps - 1].equals(e.nw[cs - 1])) {
                        ps--;
                        cs--;
                    }
                    int pe = i + 4, ce = h[1] + 4;
                    while (pe < n && ce < e.nw.length && pw[pe].equals(e.nw[ce])) {
                        pe++;
                        ce++;
                    }
                    if (pe - ps >= 6 && seen.add(ps + ":" + pe + ":" + h[0])) {
                        spans.add(new int[]{ps, pe, cs, h[0]});
                    }
                }
            }
            // اختيار غير متداخل (الأطول أولًا)
            Collections.sort(spans, new Comparator<int[]>() {
                @Override
                public int compare(int[] a, int[] b) {
                    return (b[1] - b[0]) - (a[1] - a[0]);
                }
            });
            boolean[] used = new boolean[n];
            ArrayList<int[]> sel = new ArrayList<int[]>();
            for (int[] sp : spans) {
                boolean free = true;
                for (int k = sp[0]; k < sp[1]; k++) {
                    if (used[k]) {
                        free = false;
                        break;
                    }
                }
                if (free) {
                    for (int k = sp[0]; k < sp[1]; k++) {
                        used[k] = true;
                    }
                    sel.add(sp);
                }
            }
            Collections.sort(sel, new Comparator<int[]>() {
                @Override
                public int compare(int[] a, int[] b) {
                    return a[0] - b[0];
                }
            });
            // دمج المتجاور على نفس المدخل (فجوة حتى ٣ كلمات = مواضع الاختلاف)
            ArrayList<int[]> merged = new ArrayList<int[]>();
            for (int[] sp : sel) {
                if (!merged.isEmpty()) {
                    int[] last = merged.get(merged.size() - 1);
                    int gapP = sp[0] - last[1], gapC = sp[2] - (last[2] + (last[1] - last[0]));
                    if (sp[3] == last[3] && gapP >= 0 && gapP <= 3 && gapC == gapP) {
                        last[1] = sp[1];
                        continue;
                    }
                }
                merged.add(new int[]{sp[0], sp[1], sp[2], sp[3]});
            }
            // استخراج الفروق
            for (int[] m : merged) {
                Entry e = corpus.get(m[3]);
                int pe = m[1], ps = m[0], cs = m[2];
                int clen = pe - ps;
                if (cs + clen > e.nw.length) {
                    continue;
                }
                int charStart = po[ps];
                int charEnd = po[pe - 1] + ow[pe - 1].length();
                r.spans.add(new int[]{charStart, charEnd});
                r.verifiedWords += clen;
                int i = 0;
                while (i < clen) {
                    if (!ow[ps + i].equals(e.ow[cs + i])) {
                        int j = i;
                        while (j + 1 < clen && !ow[ps + j + 1].equals(e.ow[cs + j + 1])) {
                            j++;
                        }
                        // مجموعة اختلاف متتالية: قبل = كلمات الصفحة، بعد = كلمات المصدر
                        Fix f = new Fix();
                        f.start = po[ps + i];
                        f.end = po[ps + j] + ow[ps + j].length();
                        f.wrong = text.substring(f.start, f.end);
                        StringBuilder right = new StringBuilder();
                        for (int k = i; k <= j; k++) {
                            if (right.length() > 0) {
                                right.append(' ');
                            }
                            right.append(e.ow[cs + k]);
                        }
                        f.right = right.toString();
                        f.source = e.label;
                        r.fixes.add(f);
                        i = j + 1;
                    } else {
                        i++;
                    }
                }
            }
            r.unverifiedWords = n - r.verifiedWords;
            // ترتيب الفروق وإزالة التكرار
            Collections.sort(r.fixes, new Comparator<Fix>() {
                @Override
                public int compare(Fix a, Fix b) {
                    return a.start - b.start;
                }
            });
            ArrayList<Fix> dedup = new ArrayList<Fix>();
            int lastEnd = -1;
            for (Fix f : r.fixes) {
                if (f.start >= lastEnd) {
                    dedup.add(f);
                    lastEnd = f.end;
                }
            }
            r.fixes.clear();
            r.fixes.addAll(dedup);
        } catch (Throwable t) {
            // أي خلل = بلا نتائج، لا حجب
            r.fixes.clear();
        }
        return r;
    }

    /** نسخة من النص تُستبدل فيها أحرف النطاقات الموثقة بمسافات (للفحص النثري فقط). */
    public static String mask(String text, Result r) {
        char[] ch = text.toCharArray();
        for (int[] sp : r.spans) {
            for (int i = Math.max(0, sp[0]); i < Math.min(ch.length, sp[1]); i++) {
                if (ch[i] != '\n') {
                    ch[i] = ' ';
                }
            }
        }
        return new String(ch);
    }
}
