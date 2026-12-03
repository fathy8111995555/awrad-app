package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Handler;
import android.os.Looper;
import android.text.SpannableStringBuilder;
import android.text.method.LinkMovementMethod;
import android.text.style.BackgroundColorSpan;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * المدقق الإملائي على الصفحة الحالية (Fathy 42595362 / 42596502) — أداة مشرف من قائمة النجمة.
 * يفحص نص الصفحة الظاهر فقط عبر LanguageTool (يحتاج إنترنت، دفعات ضمن حد ٢٠ ألف حرف).
 * الكلمات المعلَّمة حمراء وبجانبها قوس أخضر فيه التصحيح: ضغطة القوس تعتمده فورًا،
 * وضغطة الكلمة تعرض قبل/بعد وتعتمد كل ملاحظة على حدة بضغطة من فتحي — لا يوجد
 * تصحيح جماعي إطلاقًا. فرق التشكيل وحده يُعلَّم بالتركوازي وتصحيحه إزالة تشكيل
 * الكلمة فقط. النص الديني (قرآن/أذكار) يُطابَق حرفيًا ضد مصادر التطبيق عبر Verify
 * ولا يُقترح له إلا نص المصدر؛ ما لا مصدر له يُحسب «غير موثّق».
 * النثر العام يُفحص عبر Gemini (مفتاح يلصقه فتحي داخل التطبيق) أو LanguageTool بديلًا.
 * على صفحات القراءة يبقى التصحيح عرضًا مؤقتًا حتى «إنهاء الجلسة»: حينها يقترح حفظ
 * التصحيحات المعتمدة في النسخة ونشرها (شاشة النشر) لتصل المستخدمين على الإصدارات الأخرى.
 * صفحة الأدوات (index.html) تشغّل نفس الفحص داخلها عبر awSpellPage() في spell_page.js.
 */
public final class SpellScan {

    private SpellScan() {
    }

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final int CHUNK = 18000;

    private static final class Seg {
        TextView tv;
        int off; // داخل نص العنصر
        int gstart;
        int len;
    }

    private static final class Mark {
        TextView tv;
        int start;
        int end;
        int brEnd; // نهاية قوس التصحيح المدرج بعد الكلمة (== end حين لا قوس)
        final int origStart;
        final int origEnd;
        final String orig;
        final ArrayList<String> reps;
        final String msg;
        boolean applied;
        boolean religious;
        boolean tsh; // فرق تشكيل فقط: التصحيح إزالة تشكيل الكلمة لا شيء آخر
        String appliedVal;
        Object[] spans;
        Object[] brSpans;

        Mark(TextView t, int s, int e, String o, ArrayList<String> r, String m) {
            tv = t; start = s; end = e; brEnd = e; origStart = s; origEnd = e; orig = o; reps = r; msg = m;
        }

        Mark rel() {
            religious = true;
            return this;
        }

        Mark tash() {
            tsh = true;
            return this;
        }

        void removeSpans(SpannableStringBuilder b) {
            if (spans == null) {
                return;
            }
            for (Object sp : spans) {
                b.removeSpan(sp);
            }
            spans = null;
        }

        void removeBrSpans(SpannableStringBuilder b) {
            if (brSpans == null) {
                return;
            }
            for (Object sp : brSpans) {
                b.removeSpan(sp);
            }
            brSpans = null;
        }
    }

    private static ArrayList<Mark> marks = new ArrayList<Mark>();
    private static final Map<TextView, CharSequence> origs = new HashMap<TextView, CharSequence>();
    private static final Map<TextView, SpannableStringBuilder> builders = new HashMap<TextView, SpannableStringBuilder>();
    private static LinearLayout bar;
    private static TextView stat;
    private static TextView undoBtn;

    public static void run(Activity a) {
        try {
            if (a instanceof QuranActivity
                    || (a instanceof PageActivity && ((PageActivity) a).surahNumberForSpell() != 0)) {
                Toast.makeText(a, "المدقق لا يعمل على صفحات المصحف", Toast.LENGTH_SHORT).show();
                return;
            }
            if (a instanceof NotebookActivity) {
                ((NotebookActivity) a).runSpellCheck();
                return;
            }
            if (ToolsActivity.webAvailable(a)) {
                ToolsActivity.runWeb("try{awSpellPage()}catch(e){}");
                return;
            }
            if (!(a instanceof PageActivity) && !(a instanceof JihadActivity) && !(a instanceof IrshadActivity)) {
                Toast.makeText(a, "افتح صفحة أولًا", Toast.LENGTH_SHORT).show();
                return;
            }
            nativeRun(a, false);
        } catch (Throwable e) {
            Data.log("spell: " + e);
        }
    }

    // ------------------------------------------------------------------ native pages

    private static void nativeRun(final Activity a, final boolean withProse) {
        closeBar(a);
        final ArrayList<Seg> segs = new ArrayList<Seg>();
        ViewGroup root = (ViewGroup) a.findViewById(android.R.id.content);
        collect(root, segs);
        StringBuilder all = new StringBuilder();
        int off = 0;
        for (Seg s : segs) {
            s.gstart = off;
            off += s.len + 1;
            all.append(s.tv.getText().toString(), s.off, s.off + s.len).append('\n');
        }
        if (all.toString().trim().length() == 0) {
            Toast.makeText(a, "لا نص ظاهرًا في هذه الصفحة", Toast.LENGTH_SHORT).show();
            return;
        }
        ConnectivityManager cm = (ConnectivityManager) a.getSystemService(Activity.CONNECTIVITY_SERVICE);
        NetworkInfo ni = cm == null ? null : cm.getActiveNetworkInfo();
        final boolean online = ni != null && ni.isConnected();
        showBar(a, withProse ? "جارٍ إرسال نص الصفحة للفحص النثري…" : "جارٍ الفحص المحلي (بلا شبكة)…");
        final String full = all.toString();
        new Thread(new Runnable() {
            @Override
            public void run() {
                final ArrayList<Mark> found = new ArrayList<Mark>();
                final int[] skippedT = {0};
                final int[] unverified = {0};
                String err = null;
                try {
                    // 1) مطابقة المصدر محليًا: قرآن وأذكار حرفيًا ضد مصادر التطبيق
                    Verify.Result vr = Verify.check(a, full);
                    unverified[0] = vr.unverifiedWords;
                    for (Verify.Fix f : vr.fixes) {
                        Seg seg = segOf(segs, f.start, f.end);
                        if (seg == null) {
                            continue;
                        }
                        ArrayList<String> reps = new ArrayList<String>();
                        int local = (f.start - seg.gstart) + seg.off;
                        if (stripTash(f.wrong).equals(stripTash(f.right)) && !f.wrong.equals(f.right)) {
                            // فرق تشكيل فقط: التصحيح إزالة تشكيل الكلمة الموجودة، لا اعتماد تشكيل المصدر
                            reps.add(stripTash(f.wrong));
                            found.add(new Mark(seg.tv, local, local + (f.end - f.start), f.wrong, reps,
                                    "فرق تشكيل — المصدر: " + f.source).rel().tash());
                        } else {
                            reps.add(f.right);
                            found.add(new Mark(seg.tv, local, local + (f.end - f.start), f.wrong, reps,
                                    "نص " + f.source).rel());
                        }
                    }
                    // 2) النثر العام فقط (بعد إخفاء الموثّق) عبر الأقوى المتاح
                    if (online && withProse) {
                        String masked = Verify.mask(full, vr);
                        if (masked.trim().length() > 1) {
                            ArrayList<Mark> prose = proseScan(a, masked, segs, skippedT);
                            found.addAll(prose);
                        }
                    }
                    // ترتيب حسب الموضع
                    java.util.Collections.sort(found, new java.util.Comparator<Mark>() {
                        @Override
                        public int compare(Mark x, Mark y) {
                            return x.tv == y.tv ? x.start - y.start : 0;
                        }
                    });
                } catch (Throwable e) {
                    err = String.valueOf(e);
                }
                final String ferr = err;
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        if (ferr != null && found.isEmpty()) {
                            setStat("تعذر الفحص");
                            return;
                        }
                        marks = found;
                        int rel = 0, tshN = 0;
                        for (Mark m : marks) {
                            if (m.religious) {
                                rel++;
                            }
                            if (m.tsh) {
                                tshN++;
                            }
                        }
                        if (marks.isEmpty()) {
                            setStat("انتهى الفحص: لا ملاحظات — النص سليم ✔"
                                    + statTail(unverified[0], skippedT[0], online, withProse));
                            return;
                        }
                        applyMarks();
                        String msg = "انتهى الفحص: " + arN(marks.size()) + " ملاحظة";
                        if (rel > 0) {
                            msg += " (منها " + arN(rel) + " اختلاف عن نص المصدر";
                            if (tshN > 0) {
                                msg += "، منها " + arN(tshN) + " فرق تشكيل تصحيحه إزالة التشكيل";
                            }
                            msg += ")";
                        }
                        msg += " — اضغط القوس الأخضر بجانب الكلمة لتصحيحها فورًا، أو الكلمة نفسها لعرض قبل/بعد";
                        setStat(msg + statTail(unverified[0], skippedT[0], online, withProse));
                    }
                });
            }
        }).start();
    }

    private static String statTail(int unverified, int skippedT, boolean online, boolean withProse) {
        String t = "";
        if (unverified > 0) {
            t += " · " + arN(unverified) + " كلمة غير موثّقة تحتاج مراجعتك";
        }
        if (skippedT > 0) {
            t += " · تجاهلنا " + arN(skippedT) + " فرق تشكيل";
        }
        if (!withProse) {
            t += " · فحص محلي بلا شبكة (مطابقة المصدر فقط) — الفحص النثري عبر الإنترنت بزر منفصل";
        } else if (!online) {
            t += " · لا اتصال: لم يُرسل شيء، فُحصت المطابقة مع المصدر فقط";
        }
        return t;
    }

    private static Seg segOf(ArrayList<Seg> segs, int g, int g2) {
        for (Seg s : segs) {
            if (g >= s.gstart && g2 <= s.gstart + s.len) {
                return s;
            }
        }
        return null;
    }

    /** فحص النثر: Gemini بمفتاح يلصقه فتحي داخل التطبيق، وإلا LanguageTool. */
    private static ArrayList<Mark> proseScan(Activity a, String masked, ArrayList<Seg> segs, int[] skippedT) {
        ArrayList<Mark> out = new ArrayList<Mark>();
        String key = geminiKey(a);
        ArrayList<long[]> ranges = new ArrayList<long[]>();
        int clen = 0, base = 0;
        for (Seg s : segs) {
            if (clen + s.len > CHUNK && clen > 0) {
                ranges.add(new long[]{base, clen});
                base += clen;
                clen = 0;
            }
            clen += s.len + 1;
        }
        if (clen > 0) {
            ranges.add(new long[]{base, clen});
        }
        boolean geminiFailed = false;
        for (long[] r : ranges) {
            String piece = masked.substring((int) r[0], Math.min(masked.length(), (int) (r[0] + r[1])));
            if (piece.trim().length() < 2) {
                continue;
            }
            try {
                if (key.length() > 0 && !geminiFailed) {
                    try {
                        gemini(piece, key, (int) r[0], masked, segs, out);
                    } catch (Throwable g) {
                        geminiFailed = true;
                    }
                }
                if (key.length() == 0 || geminiFailed) {
                    JSONArray ms = check(piece);
                    for (int i = 0; i < ms.length(); i++) {
                        JSONObject m = ms.optJSONObject(i);
                        if (m == null) {
                            continue;
                        }
                        int mo = m.optInt("offset", -1), ml = m.optInt("length", 0);
                        if (mo < 0 || ml <= 0) {
                            continue;
                        }
                        int g = (int) r[0] + mo, g2 = g + ml;
                        Seg seg = segOf(segs, g, g2);
                        if (seg == null) {
                            continue;
                        }
                        String orig = masked.substring(g, g2);
                        ArrayList<String> reps = new ArrayList<String>();
                        JSONArray rr = m.optJSONArray("replacements");
                        if (rr != null) {
                            for (int k = 0; k < rr.length() && reps.size() < 4; k++) {
                                String v = rr.optJSONObject(k) == null ? "" : rr.optJSONObject(k).optString("value");
                                if (v.length() > 0) {
                                    reps.add(v);
                                }
                            }
                        }
                        if (!reps.isEmpty() && tashkeelOnly(orig, reps)) {
                            skippedT[0]++;
                            continue;
                        }
                        int local = (g - seg.gstart) + seg.off;
                        out.add(new Mark(seg.tv, local, local + ml, orig, reps, m.optString("message")));
                    }
                }
            } catch (Throwable e) {
                // دفعة فاشلة لا توقف الباقي
            }
        }
        if (geminiFailed) {
            final Activity act = a;
            MAIN.post(new Runnable() {
                @Override
                public void run() {
                    Toast.makeText(act, "تعذر فحص Gemini — استُخدم LanguageTool بديلًا (راجع المفتاح من زر «مفتاح»)", Toast.LENGTH_LONG).show();
                }
            });
        }
        return out;
    }

    static String geminiKey(Context c) {
        return c.getSharedPreferences("awrad_spell", Context.MODE_PRIVATE).getString("gemini_key", "").trim();
    }

    /** Gemini: اقتراحات إملائية/نحوية فقط، JSON، بلا إعادة صياغة. */
    private static void gemini(String piece, String key, int base, String masked, ArrayList<Seg> segs, ArrayList<Mark> out) throws Exception {
        JSONObject part = new JSONObject();
        part.put("text", "أنت مدقق إملائي ونحوي عربي. مهمتك: رصد الأخطاء الإملائية وأخطاء النقل فقط "
                + "(الهمزات، التاء المربوطة والهاء، الألف المقصورة، الحروف المكررة أو الناقصة، المسافات، أخطاء التشكيل الواضحة). "
                + "لا تُعد صياغة أي عبارة سليمة، ولا تقترح تحسين أسلوب، ولا تُعلّق على المعنى. "
                + "أعِد JSON فقط: مصفوفة عناصر كل عنصر {\"wrong\": النص الخاطئ كما ورد حرفيًا, \"right\": التصحيح, \"reason\": سبب قصير}. "
                + "يجب أن تظهر wrong حرفيًا في النص. إن لم تجد خطأً أعِد []. النص:\n" + piece);
        JSONObject content = new JSONObject();
        content.put("parts", new JSONArray().put(part));
        JSONObject gen = new JSONObject();
        gen.put("responseMimeType", "application/json");
        gen.put("temperature", 0);
        JSONObject body = new JSONObject();
        body.put("contents", new JSONArray().put(content));
        body.put("generationConfig", gen);
        HttpURLConnection c = (HttpURLConnection) new URL(
                "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                        + URLEncoder.encode(key, "UTF-8")).openConnection();
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setConnectTimeout(15000);
        c.setReadTimeout(45000);
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
        byte[] bb = body.toString().getBytes("UTF-8");
        OutputStream os = c.getOutputStream();
        os.write(bb);
        os.close();
        int code = c.getResponseCode();
        BufferedReader rd = new BufferedReader(new InputStreamReader(
                code >= 400 ? c.getErrorStream() : c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String ln;
        while ((ln = rd.readLine()) != null) {
            sb.append(ln);
        }
        rd.close();
        c.disconnect();
        if (code >= 400) {
            throw new Exception("gemini " + code);
        }
        JSONObject j = new JSONObject(sb.toString());
        JSONArray cands = j.optJSONArray("candidates");
        if (cands == null || cands.length() == 0) {
            return;
        }
        JSONObject cont = cands.optJSONObject(0) != null ? cands.optJSONObject(0).optJSONObject("content") : null;
        JSONArray parts = cont != null ? cont.optJSONArray("parts") : null;
        String txt = parts != null && parts.length() > 0 && parts.optJSONObject(0) != null
                ? parts.optJSONObject(0).optString("text") : "";
        if (txt.length() == 0) {
            return;
        }
        JSONArray items = new JSONArray(txt.substring(txt.indexOf('['), txt.lastIndexOf(']') + 1));
        int cursor = 0;
        for (int i = 0; i < items.length(); i++) {
            JSONObject it = items.optJSONObject(i);
            if (it == null) {
                continue;
            }
            String wrong = it.optString("wrong"), right = it.optString("right"), reason = it.optString("reason");
            if (wrong.length() == 0 || right.length() == 0 || wrong.equals(right)) {
                continue;
            }
            int at = piece.indexOf(wrong, cursor);
            if (at < 0) {
                at = piece.indexOf(wrong);
            }
            if (at < 0) {
                continue;
            }
            cursor = at + wrong.length();
            int g = base + at, g2 = g + wrong.length();
            Seg seg = segOf(segs, g, g2);
            if (seg == null) {
                continue;
            }
            if (masked.substring(g, g2).trim().length() == 0) {
                continue; // سقط في نطاق موثّق مُخفى
            }
            ArrayList<String> reps = new ArrayList<String>();
            reps.add(right);
            int local = (g - seg.gstart) + seg.off;
            out.add(new Mark(seg.tv, local, local + wrong.length(), masked.substring(g, g2), reps,
                    reason.length() > 0 ? reason : "اقتراح Gemini"));
        }
    }

    private static void keyDialog(final Activity a) {
        final android.widget.EditText ed = new android.widget.EditText(a);
        ed.setHint("الصق مفتاح Gemini هنا");
        ed.setTextDirection(View.TEXT_DIRECTION_LTR);
        String cur = geminiKey(a);
        new ImgBuilder(a)
                .setTitle("مفتاح Gemini للفحص النثري")
                .setMessage(cur.length() > 0
                        ? "يوجد مفتاح محفوظ (ينتهي بـ …" + cur.substring(Math.max(0, cur.length() - 4)) + "). المفتاح يبقى على جهازك ويُرسل فقط مع نص الفحص إلى Google."
                        : "بلا مفتاح يُستخدم LanguageTool (أبسط). أنشئ مفتاحًا مجانيًا من Google AI Studio والصقه هنا؛ لا يُرسل إلا نص الفحص النثري، ولا يغادر أي نص ديني موثّق الجهازَ له.")
                .setView(ed)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String v = ed.getText().toString().trim();
                        if (v.length() > 0) {
                            a.getSharedPreferences("awrad_spell", Context.MODE_PRIVATE).edit().putString("gemini_key", v).apply();
                            Toast.makeText(a, "حُفظ المفتاح", Toast.LENGTH_SHORT).show();
                        }
                    }
                })
                .setNeutralButton("مسح المفتاح", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        a.getSharedPreferences("awrad_spell", Context.MODE_PRIVATE).edit().remove("gemini_key").apply();
                        Toast.makeText(a, "حُذف المفتاح؛ سيُستخدم LanguageTool", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static JSONArray check(String text) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL("https://api.languagetool.org/v2/check").openConnection();
        c.setRequestMethod("POST");
        c.setDoOutput(true);
        c.setConnectTimeout(15000);
        c.setReadTimeout(30000);
        c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        byte[] body = ("language=ar&text=" + URLEncoder.encode(text, "UTF-8")).getBytes("UTF-8");
        OutputStream os = c.getOutputStream();
        os.write(body);
        os.close();
        BufferedReader rd = new BufferedReader(new InputStreamReader(
                c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream(), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String ln;
        while ((ln = rd.readLine()) != null) {
            sb.append(ln);
        }
        rd.close();
        c.disconnect();
        JSONObject j = new JSONObject(sb.toString());
        JSONArray ms = j.optJSONArray("matches");
        return ms == null ? new JSONArray() : ms;
    }

    private static void collect(View v, ArrayList<Seg> out) {
        if (v == null || !v.isShown()) {
            return;
        }
        Object tag = v.getTag();
        if ("starfab".equals(tag) || "spbar".equals(tag)) {
            return;
        }
        if (v instanceof TextView) {
            TextView tv = (TextView) v;
            if (tv instanceof android.widget.Button || tv instanceof android.widget.EditText) {
                return;
            }
            // كتل نصوص الصفحة قابلة للضغط (تحرير/سرد) لكنها موسومة لتُفحص
            if (tv.isClickable() && !"awrad_block".equals(tv.getTag())) {
                return;
            }
            String t = tv.getText().toString();
            if (t.trim().length() < 2) {
                return;
            }
            int p = 0;
            while (p < t.length()) {
                int l = Math.min(8000, t.length() - p);
                Seg s = new Seg();
                s.tv = tv;
                s.off = p;
                s.len = l;
                out.add(s);
                p += l;
            }
            return;
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                collect(g.getChildAt(i), out);
            }
        }
    }

    private static void applyMarks() {
        origs.clear();
        builders.clear();
        for (Mark m : marks) {
            if (!origs.containsKey(m.tv)) {
                origs.put(m.tv, m.tv.getText());
                builders.put(m.tv, new SpannableStringBuilder(m.tv.getText()));
            }
        }
        // لكل عنصر: علّم الكلمة ثم أدرج قوسًا أخضر بجانبها فيه التصحيح؛ ضغطة القوس تطبقه فورًا
        ArrayList<Mark> sorted = new ArrayList<Mark>(marks);
        java.util.Collections.sort(sorted, new java.util.Comparator<Mark>() {
            @Override
            public int compare(Mark x, Mark y) {
                return x.start - y.start;
            }
        });
        final Map<TextView, Integer> deltas = new HashMap<TextView, Integer>();
        for (final Mark m : sorted) {
            SpannableStringBuilder b = builders.get(m.tv);
            Integer d0 = deltas.get(m.tv);
            int d = d0 == null ? 0 : d0;
            final int s = m.start + d, e = m.end + d;
            m.start = s;
            m.end = e;
            int fg = m.tsh ? 0xFF00897B : 0xFFE53935;
            int bg = m.tsh ? 0x3300897B : 0x33E53935;
            ClickableSpan click = new ClickableSpan() {
                @Override
                public void onClick(View w) {
                    suggest(m);
                }
            };
            Object[] spans = {
                    new ForegroundColorSpan(fg),
                    new BackgroundColorSpan(bg),
                    new StyleSpan(Typeface.BOLD),
                    click};
            m.spans = spans;
            for (Object sp : spans) {
                b.setSpan(sp, s, e, 0);
            }
            if (!m.reps.isEmpty()) {
                final String right = m.reps.get(0);
                String br = " [" + right + "]";
                b.insert(e, br);
                ClickableSpan brClick = new ClickableSpan() {
                    @Override
                    public void onClick(View w) {
                        applyOne(m, right);
                        if (undoBtn != null) {
                            undoBtn.setVisibility(View.VISIBLE);
                        }
                        remainingStat();
                    }
                };
                Object[] bs = {
                        new ForegroundColorSpan(0xFF2E7D32),
                        new StyleSpan(Typeface.BOLD),
                        brClick};
                m.brSpans = bs;
                for (Object sp : bs) {
                    b.setSpan(sp, e, e + br.length(), 0);
                }
                m.brEnd = e + br.length();
                deltas.put(m.tv, d + br.length());
            } else {
                m.brEnd = e;
            }
        }
        for (Map.Entry<TextView, SpannableStringBuilder> e2 : builders.entrySet()) {
            e2.getKey().setText(e2.getValue(), TextView.BufferType.SPANNABLE);
            e2.getKey().setMovementMethod(LinkMovementMethod.getInstance());
        }
    }

    private static void remainingStat() {
        int left = 0;
        for (Mark m : marks) {
            if (!m.applied) {
                left++;
            }
        }
        setStat(left == 0 ? "اعتمدتَ كل الملاحظات — «إنهاء الجلسة» يقترح حفظها ونشرها"
                : "باقي الملاحظات " + arN(left) + " — القوس الأخضر يصحح بضغطة، والكلمة تعرض قبل/بعد");
    }

    private static void suggest(final Mark m) {
        if (m.applied) {
            return;
        }
        final Activity a = m.tv.getContext() instanceof Activity ? (Activity) m.tv.getContext() : null;
        if (a == null) {
            return;
        }
        if (m.religious && m.tsh) {
            // فرق تشكيل موثّق: التصحيح إزالة تشكيل هذه الكلمة فقط، بضغطة من فتحي
            String stripped = m.reps.isEmpty() ? "" : m.reps.get(0);
            new ImgBuilder(a).setTitle("تصحيح تشكيل")
                    .setMessage("الموجود: «" + m.orig + "»\nالتصحيح (إزالة التشكيل فقط): «" + stripped + "»\n\n"
                            + (m.msg == null ? "" : m.msg)
                            + "\nلا يتغير أي حرف آخر، ولا يُطبَّق إلا بضغطتك.")
                    .setPositiveButton("اعتمد", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            applyOne(m, m.reps.isEmpty() ? "" : m.reps.get(0));
                            if (undoBtn != null) {
                                undoBtn.setVisibility(View.VISIBLE);
                            }
                            remainingStat();
                        }
                    })
                    .setNegativeButton("تجاهل", null)
                    .show();
            return;
        }
        if (m.religious) {
            // اختلاف عن مصدر التطبيق: قبل/بعد من نص المصدر، اعتماد فردي فقط
            String src = m.msg == null ? "" : m.msg;
            String right = m.reps.isEmpty() ? "" : m.reps.get(0);
            StringBuilder msg = new StringBuilder("قبل: «").append(m.orig).append("»");
            if (right.length() > 0) {
                msg.append("\nبعد: «").append(right).append("»");
            } else {
                msg.append("\nبعد: (حذف)");
            }
            msg.append("\n\n").append(src).append("\nالتصحيح المقترح منقول حرفيًا من المصدر، ولا يُطبَّق إلا بضغطتك.");
            new ImgBuilder(a).setTitle("مطابقة المصدر")
                    .setMessage(msg.toString())
                    .setPositiveButton("اعتمد", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            applyOne(m, m.reps.isEmpty() ? "" : m.reps.get(0));
                            if (undoBtn != null) {
                                undoBtn.setVisibility(View.VISIBLE);
                            }
                        }
                    })
                    .setNegativeButton("تجاهل", null)
                    .show();
            return;
        }
        StringBuilder msg = new StringBuilder("الكلمة: ").append(m.orig);
        if (m.msg != null && m.msg.length() > 0) {
            msg.append("\n").append(m.msg);
        }
        if (m.reps.isEmpty()) {
            new ImgBuilder(a).setMessage(msg.toString())
                    .setPositiveButton("حسنًا", null).show();
            return;
        }
        final String[] opts = m.reps.toArray(new String[0]);
        new ImgBuilder(a).setMessage(msg.toString())
                .setItems(opts, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        applyOne(m, opts[w]);
                        if (undoBtn != null) {
                            undoBtn.setVisibility(View.VISIBLE);
                        }
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static void applyOne(Mark m, String value) {
        if (m.applied) {
            return;
        }
        SpannableStringBuilder b = builders.get(m.tv);
        if (b == null) {
            return;
        }
        m.removeSpans(b);
        m.removeBrSpans(b);
        int brLen = m.brEnd - m.end;
        if (brLen > 0) {
            b.delete(m.end, m.brEnd);
        }
        int len = m.end - m.start;
        b.replace(m.start, m.end, value);
        int delta = (value.length() - len) - brLen;
        for (Mark o : marks) {
            if (o != m && o.tv == m.tv && o.start > m.start) {
                o.start += delta;
                o.end += delta;
                o.brEnd += delta;
            }
        }
        m.end = m.start + value.length();
        m.brEnd = m.end;
        b.setSpan(new ForegroundColorSpan(0xFF2E7D32), m.start, m.end, 0);
        b.setSpan(new StyleSpan(Typeface.BOLD), m.start, m.end, 0);
        m.applied = true;
        m.appliedVal = value;
        m.tv.setText(b, TextView.BufferType.SPANNABLE);
    }

    private static void undo(final Activity a) {
        for (Mark m : marks) {
            m.applied = false;
            m.start = m.origStart;
            m.end = m.origEnd;
            m.brEnd = m.origEnd;
        }
        for (Map.Entry<TextView, CharSequence> e : origs.entrySet()) {
            e.getKey().setText(e.getValue());
            e.getKey().setMovementMethod(null);
        }
        if (!marks.isEmpty()) {
            applyMarks();
        }
        setStat("تم التراجع عن التصحيح");
    }

    private static void closeBar(Activity a) {
        for (Map.Entry<TextView, CharSequence> e : origs.entrySet()) {
            e.getKey().setText(e.getValue());
            e.getKey().setMovementMethod(null);
        }
        origs.clear();
        builders.clear();
        marks = new ArrayList<Mark>();
        if (bar != null && bar.getParent() instanceof ViewGroup) {
            ((ViewGroup) bar.getParent()).removeView(bar);
        }
        bar = null;
        stat = null;
        undoBtn = null;
    }

    /** «إنهاء الجلسة»: بعد تصحيحات معتمدة يقترح الحفظ والنشر حتى يصل التحديث باقي المستخدمين. */
    private static void endSession(final Activity a) {
        int applied = 0;
        for (Mark m : marks) {
            if (m.applied) {
                applied++;
            }
        }
        if (applied == 0) {
            closeBar(a);
            return;
        }
        if (!(a instanceof PageActivity)) {
            new ImgBuilder(a).setTitle("إنهاء جلسة التدقيق")
                    .setMessage("اعتمدتَ " + arN(applied)
                            + " تصحيحًا في هذه الجلسة. على هذه الصفحة التصحيح عرض مؤقت على الشاشة: لا يُحفظ ولا يُنشر.")
                    .setPositiveButton("إنهاء", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            closeBar(a);
                        }
                    })
                    .show();
            return;
        }
        new ImgBuilder(a).setTitle("إنهاء جلسة التدقيق")
                .setMessage("اعتمدتَ " + arN(applied)
                        + " تصحيحًا في هذه الجلسة. التصحيحات الآن على شاشتك فقط؛ احفظها في نسختك ثم انشرها "
                        + "حتى يصل التحديث إلى المستخدمين على الإصدارات الأخرى.")
                .setPositiveButton("حفظ ونشر", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        persistAll(a);
                        closeBar(a);
                        a.startActivity(new Intent(a, PublishActivity.class));
                    }
                })
                .setNeutralButton("حفظ فقط", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        persistAll(a);
                        closeBar(a);
                    }
                })
                .setNegativeButton("إنهاء دون حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        closeBar(a);
                    }
                })
                .show();
    }

    /** يحفظ التصحيحات المعتمدة في نصوص الصفحة (overlay) كي يحمّلها النشر. */
    private static void persistAll(Activity a) {
        PageActivity pa = (PageActivity) a;
        String pid = pa.spellPageId();
        HashMap<Integer, ArrayList<Mark>> byBlock = new HashMap<Integer, ArrayList<Mark>>();
        HashMap<Mark, Integer> tvOff = new HashMap<Mark, Integer>();
        int noBlock = 0;
        for (Mark m : marks) {
            if (!m.applied || m.appliedVal == null) {
                continue;
            }
            int[] bo = pa.spellBlockOf(m.tv);
            if (bo == null) {
                noBlock++;
                continue;
            }
            ArrayList<Mark> l = byBlock.get(bo[0]);
            if (l == null) {
                l = new ArrayList<Mark>();
                byBlock.put(bo[0], l);
            }
            l.add(m);
            tvOff.put(m, bo[1]);
        }
        int saved = 0, failed = noBlock;
        for (Map.Entry<Integer, ArrayList<Mark>> e : byBlock.entrySet()) {
            String base = Data.text(pid, e.getKey());
            if (base == null) {
                failed += e.getValue().size();
                continue;
            }
            StringBuilder sb = new StringBuilder(base);
            ArrayList<Mark> l = e.getValue();
            java.util.Collections.sort(l, new java.util.Comparator<Mark>() {
                @Override
                public int compare(Mark x, Mark y) {
                    return y.origStart - x.origStart; // من النهاية حتى لا تتحرك الإزاحات
                }
            });
            int appliedHere = 0;
            for (Mark m : l) {
                int s = tvOff.get(m) + m.origStart;
                int en = s + (m.origEnd - m.origStart);
                if (s < 0 || en > sb.length() || !sb.substring(s, en).equals(m.orig)) {
                    failed++; // النص المحفوظ لا يطابق ما فُحص — لا تخمين
                    continue;
                }
                sb.replace(s, en, m.appliedVal);
                appliedHere++;
                saved++;
            }
            if (appliedHere > 0) {
                pa.spellPersistBlock(e.getKey(), sb.toString());
            }
        }
        Toast.makeText(a, "حُفظت " + arN(saved) + " تصحيحًا في نسختك"
                + (failed > 0 ? " · تعذر حفظ " + arN(failed) : ""), Toast.LENGTH_LONG).show();
    }

    private static void showBar(final Activity a, String msg) {
        FrameLayout content = (FrameLayout) a.findViewById(android.R.id.content);
        bar = new LinearLayout(a);
        bar.setTag("spbar");
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF01E293B);
        bg.setCornerRadius(Ui.dp(a, 14));
        bg.setStroke(Ui.dp(a, 1), 0xFF475569);
        bar.setBackground(bg);
        int pad = Ui.dp(a, 10);
        bar.setPadding(pad, pad, pad, pad);

        stat = Ui.text(a, msg, 12.5f, 0xFFE2E8F0);
        bar.addView(stat, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        undoBtn = barBtn(a, "تراجع", 0xFF475569);
        undoBtn.setVisibility(View.GONE);
        undoBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                undo(a);
            }
        });
        bar.addView(undoBtn);

        final boolean gem = geminiKey(a).length() > 0;
        final String svc = gem ? "Gemini" : "LanguageTool";
        TextView net = barBtn(a, "فحص نثري عبر " + svc + " (يُرسل نص الصفحة)", 0xFF78350F);
        net.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new ImgBuilder(a)
                        .setTitle("إرسال نص الصفحة إلى " + svc)
                        .setMessage("سيُرسل نص هذه الصفحة (بعد حجب المقاطع الموثّقة من القرآن والأذكار) عبر الإنترنت إلى خدمة "
                                + (gem ? "Gemini التابعة لـ Google بمفتاحك" : "LanguageTool العامة (api.languagetool.org)")
                                + "، على دفعات كل واحدة أقل من ٢٠ ألف حرف. الفحص المحلي لا يرسل شيئًا. هل توافق؟")
                        .setPositiveButton("أوافق وأرسل", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                nativeRun(a, true);
                            }
                        })
                        .setNegativeButton("لا، ابقَ محليًا", null)
                        .show();
            }
        });
        bar.addView(net);

        TextView key = barBtn(a, "مفتاح", 0xFF475569);
        key.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                keyDialog(a);
            }
        });
        bar.addView(key);

        TextView x = barBtn(a, "إنهاء الجلسة", 0xFF334155);
        x.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                endSession(a);
            }
        });
        bar.addView(x);

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.BOTTOM;
        int m = Ui.dp(a, 8);
        lp.setMargins(m, m, m, m);
        content.addView(bar, lp);
    }

    private static TextView barBtn(Activity a, String label, int color) {
        TextView b = Ui.textImg(a, label, 13f, 0xFFFFFFFF);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(color);
        bg.setCornerRadius(Ui.dp(a, 10));
        b.setBackground(bg);
        b.setGravity(Gravity.CENTER);
        int hp = Ui.dp(a, 12), vp = Ui.dp(a, 7);
        b.setPadding(hp, vp, hp, vp);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(a, 4), 0, 0, 0);
        b.setLayoutParams(lp);
        return b;
    }

    private static void setStat(String s) {
        if (stat != null) {
            stat.setText(s);
        }
    }

    private static String arN(int n) {
        return String.valueOf(n)
                .replace('0', '٠').replace('1', '١').replace('2', '٢').replace('3', '٣')
                .replace('4', '٤').replace('5', '٥').replace('6', '٦').replace('7', '٧')
                .replace('8', '٨').replace('9', '٩');
    }

    private static String stripTash(String s) {
        return s == null ? "" : s.replaceAll("[\\u0640\\u064B-\\u0652\\u0670]", "");
    }

    private static boolean tashkeelOnly(String orig, ArrayList<String> reps) {
        for (String r : reps) {
            if (!stripTash(r).equals(stripTash(orig))) {
                return false;
            }
        }
        return true;
    }
}
