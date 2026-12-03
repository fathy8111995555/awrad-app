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
            String calc = keep ? c : stripAl(c);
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
}
