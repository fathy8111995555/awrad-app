package com.fathyoman.awrad;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;

/** ميزان الأسماء والأعداد: حساب الجُمّل الكبير وتوافق أسماء الله الحسنى.
 *  توافق عددي فقط، بلا دلالة روحية. القائمة: التسعة والتسعون برواية الترمذي. */
final class NameScale {

    private NameScale() {
    }

    static final String[] NAMES = {
            "الله", "الرحمن", "الرحيم", "الملك", "القدوس", "السلام", "المؤمن", "المهيمن", "العزيز",
            "الجبار", "المتكبر", "الخالق", "البارئ", "المصور", "الغفار", "القهار", "الوهاب", "الرزاق",
            "الفتاح", "العليم", "القابض", "الباسط", "الخافض", "الرافع", "المعز", "المذل", "السميع",
            "البصير", "الحكم", "العدل", "اللطيف", "الخبير", "الحليم", "العظيم", "الغفور", "الشكور",
            "العلي", "الكبير", "الحفيظ", "المقيت", "الحسيب", "الجليل", "الكريم", "الرقيب", "المجيب",
            "الواسع", "الحكيم", "الودود", "المجيد", "الباعث", "الشهيد", "الحق", "الوكيل", "القوي",
            "المتين", "الولي", "الحميد", "المحصي", "المبدئ", "المعيد", "المحيي", "المميت", "الحي",
            "القيوم", "الواجد", "الماجد", "الواحد", "الصمد", "القادر", "المقتدر", "المقدم", "المؤخر",
            "الأول", "الآخر", "الظاهر", "الباطن", "الوالي", "المتعالي", "البر", "التواب", "المنتقم",
            "العفو", "الرؤوف", "مالك الملك", "ذو الجلال والإكرام", "المقسط", "الجامع", "الغني", "المغني",
            "المانع", "الضار", "النافع", "النور", "الهادي", "البديع", "الباقي", "الوارث", "الرشيد",
            "الصبور"
    };

    private static final HashMap<Character, Integer> VAL = new HashMap<Character, Integer>();

    private static void put(String chars, int v) {
        for (int i = 0; i < chars.length(); i++) {
            VAL.put(chars.charAt(i), v);
        }
    }

    static {
        put("اأإآ", 1);
        put("ب", 2);
        put("ج", 3);
        put("د", 4);
        put("هة", 5);
        put("وؤ", 6);
        put("ز", 7);
        put("ح", 8);
        put("ط", 9);
        put("يى", 10);
        put("ك", 20);
        put("ل", 30);
        put("م", 40);
        put("ن", 50);
        put("س", 60);
        put("ع", 70);
        put("ف", 80);
        put("ص", 90);
        put("ق", 100);
        put("ر", 200);
        put("ش", 300);
        put("ت", 400);
        put("ث", 500);
        put("خ", 600);
        put("ذ", 700);
        put("ض", 800);
        put("ظ", 900);
        put("غ", 1000);
        put("ئ", 10);
        put("ء", 1);
    }

    /** حرف وقيمته، مع بيان إن كان الحرف معروفًا. */
    static final class Letter {
        final char ch;
        final int value;
        final boolean known;

        Letter(char ch, int value, boolean known) {
            this.ch = ch;
            this.value = value;
            this.known = known;
        }
    }

    /** اسم من الأسماء التسعة والتسعين مع صورته الحسابية وقيمته. */
    static final class GodName {
        final int id;
        final String original;
        final String calc;
        final int value;

        GodName(int id, String original, String calc, int value) {
            this.id = id;
            this.original = original;
            this.calc = calc;
            this.value = value;
        }
    }

    /** الاسم المدخل بعد التنظيف. */
    static final class Prepared {
        final String original;
        final String used;
        final ArrayList<Letter> letters = new ArrayList<Letter>();
        int total;
        String unknown = "";

        Prepared(String original, String used) {
            this.original = original;
            this.used = used;
        }
    }

    /** نتيجة البحث: الأسماء مرتبة بال قيمة ثم بالترتيب، والتركيبات لكل عدد أسماء. */
    static final class Result {
        GodName[] names;
        final ArrayList<ArrayList<int[]>> byK = new ArrayList<ArrayList<int[]>>();

        ArrayList<int[]> of(int k) {
            return byK.get(k);
        }
    }

    static String clean(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 0x064B && c <= 0x065F) || c == 0x0670 || (c >= 0x06D6 && c <= 0x06ED)
                    || c == 0x0640) {
                continue;
            }
            if (c == 'أ' || c == 'إ' || c == 'آ' || c == 'ٱ') {
                c = 'ا';
            }
            if (Character.isWhitespace(c)) {
                continue;
            }
            b.append(c);
        }
        return b.toString();
    }

    /** حذف «ال» التعريف من بداية الاسم فقط. */
    static String stripAl(String c) {
        return c.startsWith("ال") && c.length() > 2 ? c.substring(2) : c;
    }

    /** اسم المستخدم: يُنظّف فقط، ولا تُحذف منه «ال» التعريف. */
    static Prepared prepareName(String name) {
        return prepare(name, true);
    }

    static Prepared prepare(String name, boolean keep) {
        String cleaned = clean(name);
        String used = keep ? cleaned : stripAl(cleaned);
        Prepared p = new Prepared(name == null ? "" : name, used);
        StringBuilder unk = new StringBuilder();
        for (int i = 0; i < used.length(); i++) {
            char ch = used.charAt(i);
            Integer v = VAL.get(ch);
            boolean known = v != null;
            int value = known ? v : 0;
            p.letters.add(new Letter(ch, value, known));
            p.total += value;
            if (!known) {
                unk.append(ch);
            }
        }
        p.unknown = unk.toString();
        return p;
    }

    static GodName[] godNames(boolean keep) {
        GodName[] out = new GodName[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) {
            String c = clean(NAMES[i]);
            String calc = (keep || c.equals("الله")) ? c : stripAl(c);
            int v = 0;
            for (int j = 0; j < calc.length(); j++) {
                Integer x = VAL.get(calc.charAt(j));
                v += x == null ? 0 : x;
            }
            out[i] = new GodName(i + 1, NAMES[i], calc, v);
        }
        return out;
    }

    /** بحث بالتقليم: تركيبات من k اسم (1..5) بلا تكرار اسم، وبلا تركيبة مكررة. */
    static Result search(int target, boolean keep, int maxK) {
        Result r = new Result();
        GodName[] names = godNames(keep);
        GodName[] sorted = names.clone();
        Arrays.sort(sorted, new Comparator<GodName>() {
            @Override
            public int compare(GodName a, GodName b) {
                if (a.value != b.value) {
                    return a.value < b.value ? -1 : 1;
                }
                return a.id - b.id;
            }
        });
        r.names = sorted;
        for (int k = 0; k <= maxK; k++) {
            r.byK.add(new ArrayList<int[]>());
        }
        for (int k = 1; k <= maxK; k++) {
            rec(sorted, 0, k, target, new int[k], 0, r.byK.get(k));
        }
        return r;
    }

    private static void rec(GodName[] names, int start, int k, int left, int[] picked, int depth,
            ArrayList<int[]> sink) {
        if (depth == k) {
            if (left == 0) {
                sink.add(picked.clone());
            }
            return;
        }
        for (int i = start; i < names.length; i++) {
            int v = names[i].value;
            if (v > left) {
                break;
            }
            picked[depth] = i;
            rec(names, i + 1, k, left - v, picked, depth + 1, sink);
        }
    }

    /** التركيبة المختارة لصفحة الورد: أقل عدد أسماء، وأول تركيبة بترتيب القائمة. */
    static final class Match {
        final String[] names;
        final int[] values;
        final int total;

        Match(String[] names, int[] values, int total) {
            this.names = names;
            this.values = values;
            this.total = total;
        }
    }

    private static volatile Match cache;
    private static volatile String cacheFor = "";

    static Match cached(String username) {
        String u = username == null ? "" : username;
        return u.equals(cacheFor) ? cache : null;
    }

    /** يحسب مرة واحدة لكل اسم في الخلفية، ثم ينادي ready. */
    static void ensure(final String username, final Runnable ready) {
        final String u = username == null ? "" : username;
        if (u.equals(cacheFor)) {
            if (ready != null) {
                ready.run();
            }
            return;
        }
        cacheFor = u;
        new Thread(new Runnable() {
            @Override
            public void run() {
                Match m = best(u);
                cache = m;
                if (ready != null) {
                    ready.run();
                }
            }
        }, "name-scale").start();
    }

    static Match best(String username) {
        Prepared p = prepareName(username);
        if (p.total <= 0) {
            return null;
        }
        Result r = search(p.total, false, 5);
        for (int k = 1; k <= 5; k++) {
            java.util.List<int[]> list = r.of(k);
            if (list == null || list.isEmpty()) {
                continue;
            }
            int[] best = null;
            for (int[] c : list) {
                if (best == null || before(r.names, c, best)) {
                    best = c;
                }
            }
            String[] names = new String[best.length];
            int[] values = new int[best.length];
            for (int i = 0; i < best.length; i++) {
                names[i] = r.names[best[i]].original;
                values[i] = r.names[best[i]].value;
            }
            return new Match(names, values, p.total);
        }
        return null;
    }

    private static boolean before(GodName[] names, int[] a, int[] b) {
        for (int i = 0; i < a.length && i < b.length; i++) {
            int ia = names[a[i]].id;
            int ib = names[b[i]].id;
            if (ia != ib) {
                return ia < ib;
            }
        }
        return false;
    }

    /** اختبارات مرجعية تُكتب في السجل (تُنادى من الصفحة عند طلب nstest). */
    static void selfTest() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                log("الله strip", godNames(false)[0].value, 66);
                log("الله keep", godNames(true)[0].value, 66);
                int v35 = 0;
                for (GodName g : godNames(false)) {
                    if (g.value == 35) {
                        v35++;
                    }
                }
                log("names with value 35", v35, 0);
                ref("محمد", 92, "الوهاب (14) + الحكيم (78)");
                ref("رمضان", 1091, "الملك (90) + الضار (1001)");
                ref("علي رمضان", 1201, "الرحمن (298) + القابض (903)");
                ref("فتحي", 498, "الجبار (206) + الرؤوف (292)");
            }
        }, "name-scale-test").start();
    }

    private static void ref(String name, int wantTotal, String wantCombo) {
        Prepared p = prepareName(name);
        Match m = best(name);
        StringBuilder b = new StringBuilder();
        if (m != null) {
            for (int i = 0; i < m.names.length; i++) {
                if (i > 0) {
                    b.append(" + ");
                }
                b.append(m.names[i]).append(" (").append(m.values[i]).append(")");
            }
        }
        boolean ok = p.total == wantTotal && wantCombo.equals(b.toString());
        Data.log("nstest " + name + " total=" + p.total + " combo=" + b + (ok ? " OK" : " FAIL want=" + wantCombo));
    }

    private static void log(String label, int got, int want) {
        Data.log("nstest " + label + " got=" + got + " want=" + want + (got == want ? " OK" : " FAIL"));
    }
}
