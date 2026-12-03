package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

/**
 * شاشة القرآن الكريم: فهرس السور والأجزاء، المصحف (نص عثماني من مصدر موثق،
 * علامات الوقف كما وردت في النص)، البحث في الآيات، التفسير الميسّر لكل آية،
 * المتشابهات، العلامات والملاحظات الشخصية، حفظ موضع القراءة، خطط الختم
 * والحفظ والمراجعة والاختبار الذاتي، وربط الآيات بأوراد التطبيق.
 * كله دون إنترنت.
 */
public class QuranClassicActivity extends Activity {

    private LinearLayout box;
    private int tab; // 0 surahs, 1 ajza, 2 search, 3 plans

    // reader state
    private int surah;
    private int scrollToAyah;
    private boolean testMode;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Extras.init(this);
            Theme.init(this);
            Quran.init(this);
            surah = getIntent().getIntExtra("surah", 0);
            scrollToAyah = getIntent().getIntExtra("ayah", 0);
            tab = getIntent().getIntExtra("tab", 0);
            build();
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح المصحف", 18f, Ui.GOLD));
        }
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        Theme.apply(root);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(column, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        column.addView(header());

        if (surah == 0) {
            column.addView(tabs());
        }

        ScrollView scroll = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 14);
        box.setPadding(pad, Ui.dp(this, 4), pad, Ui.dp(this, 24));
        scroll.addView(box);
        column.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        if (surah > 0) {
            showReader(scroll);
        } else {
            showTab();
        }
    }

    private View header() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(this, 14);
        bar.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 6));

        TextView title = Ui.text(this, surah > 0 ? Quran.surahName(surah) : "المصحف الشريف",
                22f, Theme.text());
        title.setTypeface(Data.typeface());
        bar.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        if (surah > 0) {
            TextView back = Ui.chip(this, "الفهرس", Theme.withAlpha(Theme.accent(), 0x25));
            back.setTextColor(Theme.text());
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    surah = 0;
                    build();
                }
            });
            bar.addView(back);
        }
        return bar;
    }

    private View tabs() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setGravity(Gravity.CENTER);
        row.setPadding(Ui.dp(this, 10), 0, Ui.dp(this, 10), Ui.dp(this, 4));
        row.addView(tabChip(0, "السور"));
        row.addView(tabChip(1, "الأجزاء"));
        row.addView(tabChip(2, "البحث"));
        row.addView(tabChip(3, "خطتي"));
        return row;
    }

    private TextView tabChip(final int which, String label) {
        TextView c = Ui.chip(this, label, tab == which
                ? Theme.withAlpha(Theme.accent(), 0x50) : Theme.withAlpha(Theme.accent(), 0x18));
        c.setTextColor(Theme.text());
        c.setTextSize(13f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
        c.setLayoutParams(lp);
        c.setGravity(Gravity.CENTER);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tab = which;
                build();
            }
        });
        return c;
    }

    private void showTab() {
        box.removeAllViews();
        switch (tab) {
            case 1:
                showAjza();
                break;
            case 2:
                showSearch();
                break;
            case 3:
                showPlans();
                break;
            default:
                showSurahs();
                break;
        }
    }

    // ------------------------------------------------------------- index

    private void continueRow() {
        final int[] pos = Quran.position();
        if (pos == null) {
            return;
        }
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(Theme.goldFrame(this));
        int pad = Ui.dp(this, 16);
        card.setPadding(pad, pad, pad, pad);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(this, 8));
        card.setLayoutParams(lp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.textImg(this, "متابعة القراءة", 16f, Theme.text());
        t.setTypeface(Data.typeface());
        t.setGravity(Gravity.RIGHT);
        col.addView(t);
        TextView m = Ui.text(this, Quran.surahName(pos[0]) + " · آية " + pos[1]
                + " · جزء " + Quran.juzOf(pos[0], pos[1]), 13f, Theme.textDim());
        m.setGravity(Gravity.RIGHT);
        col.addView(m);
        card.addView(col, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView arrow = Ui.text(this, "‹", 24f, Theme.accent());
        card.addView(arrow);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSurah(pos[0], pos[1]);
            }
        });
        Theme.press(card);
        box.addView(card);
    }

    /** Quick strip with the surahs the old web page listed (Fatiha, Dukhan, Rahman, Hadid, Ya-Sin, Fath, Qaf, Saffat, Ra'd). */
    private void pinnedStrip() {
        int[] pins = {1, 44, 55, 57, 36, 48, 50, 37, 13};
        TextView cap = Ui.text(this, "سور مختارة", 13f, Theme.textDim());
        cap.setGravity(Gravity.RIGHT);
        box.addView(cap);
        android.widget.HorizontalScrollView hs = new android.widget.HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout strip = new LinearLayout(this);
        strip.setOrientation(LinearLayout.HORIZONTAL);
        strip.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for (final int sn : pins) {
            TextView c = Ui.chip(this, Quran.surahName(sn), Theme.withAlpha(Theme.accent(), 0x30));
            c.setTextColor(Theme.text());
            c.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSurah(sn, 1);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 10));
            strip.addView(c, lp);
        }
        hs.addView(strip);
        box.addView(hs);
    }

    private void showSurahs() {
        continueRow();
        pinnedStrip();
        for (int s = 1; s <= Quran.SURAHS; s++) {
            box.addView(surahRow(s));
        }
    }

    private View surahRow(final int s) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(Theme.card(this));
        int pad = Ui.dp(this, 14);
        card.setPadding(pad, Ui.dp(this, 10), pad, Ui.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        card.setLayoutParams(lp);

        TextView num = Ui.text(this, String.valueOf(s), 14f, Theme.accent());
        num.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34));
        card.addView(num, nlp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView nm = Ui.text(this, Quran.surahName(s), 16f, Theme.text());
        nm.setTypeface(Data.typeface());
        nm.setGravity(Gravity.RIGHT);
        col.addView(nm);
        TextView mt = Ui.text(this, Quran.surahPlace(s) + " · " + Quran.surahAyat(s) + " آية",
                12f, Theme.textDim());
        mt.setGravity(Gravity.RIGHT);
        col.addView(mt);
        card.addView(col, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSurah(s, 0);
            }
        });
        Theme.press(card);
        return card;
    }

    private void showAjza() {
        continueRow();
        for (int j = 1; j <= Quran.JUZS; j++) {
            final int[] st = Quran.juzStart(j);
            final int jz = j;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
            card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            card.setBackground(Theme.card(this));
            int pad = Ui.dp(this, 14);
            card.setPadding(pad, Ui.dp(this, 10), pad, Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
            card.setLayoutParams(lp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView nm = Ui.text(this, "الجزء " + j, 16f, Theme.text());
            nm.setTypeface(Data.typeface());
            nm.setGravity(Gravity.RIGHT);
            col.addView(nm);
            TextView mt = Ui.text(this, "يبدأ من " + Quran.surahName(st[0]) + " · آية " + st[1],
                    12f, Theme.textDim());
            mt.setGravity(Gravity.RIGHT);
            col.addView(mt);
            card.addView(col, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSurah(st[0], st[1]);
                }
            });
            Theme.press(card);
            box.addView(card);
        }
    }

    private void openSurah(int s, int ayah) {
        Intent i = new Intent(this, QuranClassicActivity.class);
        i.putExtra("surah", s);
        i.putExtra("ayah", ayah);
        startActivity(i);
        Theme.enter(this);
    }

    // ------------------------------------------------------------- search

    private void showSearch() {
        final EditText in = new EditText(this);
        in.setHint("ابحث في الآيات (بدون تشكيل)");
        in.setTextDirection(View.TEXT_DIRECTION_RTL);
        in.setTextColor(Theme.text());
        in.setHintTextColor(Theme.textDim());
        in.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        box.addView(in);

        TextView go = Ui.chip(this, "بحث", Theme.withAlpha(Theme.accent(), 0x35));
        go.setTextColor(Theme.text());
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        glp.setMargins(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        box.addView(go, glp);

        final LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        box.addView(results);

        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                results.removeAllViews();
                List<Quran.Hit> hits = Quran.search(in.getText().toString(), 100);
                if (hits.isEmpty()) {
                    TextView none = Ui.text(QuranClassicActivity.this, "لا نتائج", 14f, Theme.textDim());
                    none.setGravity(Gravity.CENTER);
                    results.addView(none);
                    return;
                }
                TextView count = Ui.text(QuranClassicActivity.this,
                        hits.size() + (hits.size() >= 100 ? "+ نتيجة" : " نتيجة"), 13f, Theme.textDim());
                count.setGravity(Gravity.RIGHT);
                results.addView(count);
                for (final Quran.Hit h : hits) {
                    results.addView(hitRow(h));
                }
            }
        });
    }

    private View hitRow(final Quran.Hit h) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Theme.card(this));
        int pad = Ui.dp(this, 14);
        card.setPadding(pad, Ui.dp(this, 10), pad, Ui.dp(this, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        card.setLayoutParams(lp);

        TextView ref = Ui.text(this, Quran.surahName(h.surah) + " · آية " + h.ayah,
                13f, Theme.accent());
        ref.setGravity(Gravity.RIGHT);
        card.addView(ref);
        TextView txt = Ui.text(this, h.text, 16f, Theme.text());
        txt.setTypeface(Data.typeface());
        txt.setGravity(Gravity.RIGHT);
        card.addView(txt);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openSurah(h.surah, h.ayah);
            }
        });
        Theme.press(card);
        return card;
    }

    // ------------------------------------------------------------- plans

    private void showPlans() {
        // khatma
        TextView kh = Ui.text(this, "خطة الختم", 18f, Theme.text());
        kh.setTypeface(Data.typeface());
        kh.setGravity(Gravity.RIGHT);
        box.addView(kh);

        JSONObject plan = Quran.khatmaPlan();
        int daily = Quran.khatmaDaily();
        int[] pos = Quran.position();
        int done = pos == null ? 0 : Quran.absoluteOf(pos[0], pos[1]);
        TextView khInfo = Ui.text(this,
                plan.optInt("days") < 1 ? "لا خطة بعد. حدد عدد الأيام وسيحسب التطبيق وردك اليومي."
                        : "الخطة: " + plan.optInt("days") + " يومًا · المتبقي اليوم: " + daily
                        + " آية · أتممت " + done + " من " + Quran.AYAT_TOTAL,
                14f, Theme.textDim());
        khInfo.setGravity(Gravity.RIGHT);
        box.addView(khInfo);

        LinearLayout khRow = new LinearLayout(this);
        khRow.setOrientation(LinearLayout.HORIZONTAL);
        khRow.setGravity(Gravity.RIGHT);
        khRow.addView(planChip("٣٠ يومًا (جزء يوميًا)", 30));
        khRow.addView(planChip("٦٠ يومًا", 60));
        khRow.addView(planChip("٩٠ يومًا", 90));
        box.addView(khRow);

        if (plan.optInt("days") >= 1 && daily > 0 && pos != null) {
            int[] target = Quran.fromAbsolute(Math.min(Quran.AYAT_TOTAL, done + daily));
            final int ts = target[0];
            final int ta = target[1];
            TextView today = Ui.chip(this, "ورد اليوم: إلى " + Quran.surahName(ts) + " آية " + ta,
                    Theme.withAlpha(Theme.accent(), 0x35));
            today.setTextColor(Theme.text());
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tlp.setMargins(0, Ui.dp(this, 8), 0, 0);
            box.addView(today, tlp);
            today.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSurah(ts, ta);
                }
            });
        }

        // hifz
        TextView hf = Ui.text(this, "الحفظ والمراجعة", 18f, Theme.text());
        hf.setTypeface(Data.typeface());
        hf.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.setMargins(0, Ui.dp(this, 20), 0, Ui.dp(this, 6));
        box.addView(hf, hlp);

        TextView hfInfo = Ui.text(this, "محفوظك: " + Quran.hifzCount() + " آية", 14f, Theme.textDim());
        hfInfo.setGravity(Gravity.RIGHT);
        box.addView(hfInfo);

        final JSONArray ranges = Quran.hifzRanges();
        for (int i = 0; i < ranges.length(); i++) {
            final JSONObject o = ranges.optJSONObject(i);
            if (o == null) {
                continue;
            }
            final int idx = i;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
            card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            card.setBackground(Theme.card(this));
            int pad = Ui.dp(this, 14);
            card.setPadding(pad, Ui.dp(this, 10), pad, Ui.dp(this, 10));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
            card.setLayoutParams(lp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView nm = Ui.text(this, Quran.surahName(o.optInt("s")) + " · آيات "
                    + o.optInt("a1") + " - " + o.optInt("a2"), 15f, Theme.text());
            nm.setTypeface(Data.typeface());
            nm.setGravity(Gravity.RIGHT);
            col.addView(nm);
            long reviewed = o.optLong("reviewed", 0);
            TextView rv = Ui.text(this, reviewed == 0 ? "لم تُراجَع بعد"
                    : "آخر مراجعة منذ " + ((System.currentTimeMillis() - reviewed) / 86_400_000L) + " يوم",
                    12f, Theme.textDim());
            rv.setGravity(Gravity.RIGHT);
            col.addView(rv);
            card.addView(col, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView test = Ui.chip(this, "اختبر", Theme.withAlpha(Theme.accent(), 0x25));
            test.setTextColor(Theme.text());
            test.setTextSize(12f);
            test.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // self-test: opens the surah in test mode hiding the memorized words
                    Intent it = new Intent(QuranClassicActivity.this, QuranClassicActivity.class);
                    it.putExtra("surah", o.optInt("s"));
                    it.putExtra("ayah", o.optInt("a1"));
                    startActivity(it);
                    Theme.enter(QuranClassicActivity.this);
                    Toast.makeText(QuranClassicActivity.this,
                            "فعّل «اختبار الحفظ» من شاشة القراءة لإخفاء الكلمات",
                            Toast.LENGTH_LONG).show();
                }
            });
            card.addView(test);

            TextView done2 = Ui.chip(this, "راجعتُه", Theme.withAlpha(Theme.accent(), 0x25));
            done2.setTextColor(Theme.text());
            done2.setTextSize(12f);
            done2.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Quran.reviewedHifz(idx);
                    showTab();
                }
            });
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            dlp.setMargins(Ui.dp(this, 4), 0, 0, 0);
            card.addView(done2, dlp);

            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    Quran.removeHifz(idx);
                    showTab();
                    return true;
                }
            });
            box.addView(card);
        }

        TextView hint = Ui.text(this,
                "لإضافة محفوظ: افتح السورة، اضغط الآية الأولى ثم «حفظتُ حتى هنا».",
                13f, Theme.textDim());
        hint.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams h2lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        h2lp.setMargins(0, Ui.dp(this, 8), 0, 0);
        box.addView(hint, h2lp);
    }

    private TextView planChip(String label, final int days) {
        TextView c = Ui.chip(this, label, Theme.withAlpha(Theme.accent(), 0x30));
        c.setTextColor(Theme.text());
        c.setTextSize(13f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), 0);
        c.setLayoutParams(lp);
        c.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Quran.setKhatmaPlan(days, System.currentTimeMillis());
                showTab();
            }
        });
        return c;
    }

    // ------------------------------------------------------------- reader

    private void showReader(final ScrollView scroll) {
        box.removeAllViews();

        TextView meta = Ui.text(this, Quran.surahPlace(surah) + " · " + Quran.surahAyat(surah)
                + " آية · جزء " + Quran.juzOf(surah, 1), 13f, Theme.textDim());
        meta.setGravity(Gravity.CENTER);
        box.addView(meta);

        if (Quran.hasBasmala(surah)) {
            TextView basmala = Ui.text(this, Quran.ayah(1, 1), 24f, Theme.accent());
            basmala.setTypeface(Data.typeface());
            basmala.setGravity(Gravity.CENTER);
            basmala.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 6));
            box.addView(basmala);
        }

        // reader controls
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        TextView test = Ui.chip(this, testMode ? "إظهار الكلمات" : "اختبار الحفظ",
                Theme.withAlpha(Theme.accent(), 0x25));
        test.setTextColor(Theme.text());
        test.setTextSize(12f);
        test.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                testMode = !testMode;
                build();
            }
        });
        controls.addView(test);
        box.addView(controls);

        int n = Quran.surahAyat(surah);
        for (int a = 1; a <= n; a++) {
            final int ayah = a;
            String text = Quran.ayah(surah, a);
            // surah 1 ayah 1 is the basmala itself; other surahs carry it inline in tanzil 1:1 only
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.VERTICAL);
            row.setBackground(Quran.marked(surah, a)
                    ? Theme.goldFrame(this) : null);
            int pad = Ui.dp(this, 8);
            row.setPadding(pad, Ui.dp(this, 4), pad, Ui.dp(this, 4));

            TextView t = Ui.text(this, text + " ﴿" + a + "﴾", 21f, Theme.text());
            t.setTypeface(Data.typeface());
            t.setGravity(Gravity.RIGHT);
            t.setLineSpacing(0, 1.35f);
            if (testMode) {
                t.setText(hideWords(text) + " ﴿" + a + "﴾");
                t.setOnClickListener(new View.OnClickListener() {
                    boolean shown;
                    @Override
                    public void onClick(View v) {
                        TextView tv = (TextView) v;
                        shown = !shown;
                        tv.setText(shown ? Quran.ayah(surah, ayah) + " ﴿" + ayah + "﴾"
                                : hideWords(Quran.ayah(surah, ayah)) + " ﴿" + ayah + "﴾");
                    }
                });
            } else {
                t.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        ayahActions(ayah);
                    }
                });
            }
            row.addView(t);

            String note = Quran.note(surah, a);
            if (note.length() > 0) {
                TextView nt = Ui.text(this, "ملاحظتك: " + note, 13f, Theme.accent());
                nt.setGravity(Gravity.RIGHT);
                row.addView(nt);
            }
            box.addView(row);
        }

        // save the position as the user reads (top of the surah when opened at an ayah)
        Quran.savePosition(surah, Math.max(1, scrollToAyah));

        if (scrollToAyah > 1) {
            final int target = scrollToAyah;
            scroll.post(new Runnable() {
                @Override
                public void run() {
                    // approximate: each ayah row ~ 3 lines; jump near the target
                    int child = Math.min(box.getChildCount() - 1, target + 2);
                    View v = box.getChildAt(Math.max(0, child));
                    if (v != null) {
                        scroll.scrollTo(0, Math.max(0, v.getTop() - Ui.dp(QuranClassicActivity.this, 80)));
                    }
                }
            });
        }
        scrollToAyah = 0;

        // prev/next surah
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setPadding(0, Ui.dp(this, 16), 0, 0);
        if (surah > 1) {
            TextView prev = Ui.chip(this, "‹ " + Quran.surahName(surah - 1),
                    Theme.withAlpha(Theme.accent(), 0x25));
            prev.setTextColor(Theme.text());
            prev.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSurah(surah - 1, 0);
                }
            });
            nav.addView(prev);
        }
        if (surah < Quran.SURAHS) {
            TextView next = Ui.chip(this, Quran.surahName(surah + 1) + " ›",
                    Theme.withAlpha(Theme.accent(), 0x25));
            next.setTextColor(Theme.text());
            LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            nlp.setMargins(Ui.dp(this, 8), 0, 0, 0);
            nav.addView(next, nlp);
            next.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSurah(surah + 1, 0);
                }
            });
        }
        box.addView(nav);
    }

    /** Hides every second word for the memorization self-test. */
    private String hideWords(String text) {
        String[] ws = text.split("\\s+");
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ws.length; i++) {
            if (i % 2 == 1 && ws[i].length() > 1) {
                b.append("﹍﹍");
            } else {
                b.append(ws[i]);
            }
            if (i < ws.length - 1) {
                b.append(' ');
            }
        }
        return b.toString();
    }

    private void ayahActions(final int ayah) {
        Quran.savePosition(surah, ayah);
        String[] items = {
                "التفسير الميسّر",
                Quran.marked(surah, ayah) ? "إزالة العلامة" : "علامة على الآية",
                "ملاحظة شخصية",
                "الآيات المتشابهة",
                "أوراد ذات صلة",
                "حفظتُ حتى هذه الآية",
                "نسخ الآية",
                "مشاركة الآية",
        };
        new ImgBuilder(this)
                .setTitle(Quran.surahName(surah) + " · آية " + ayah)
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        switch (which) {
                            case 0:
                                tafsirDialog(ayah);
                                break;
                            case 1:
                                Quran.toggleMark(surah, ayah);
                                build();
                                break;
                            case 2:
                                noteDialog(ayah);
                                break;
                            case 3:
                                similarDialog(ayah);
                                break;
                            case 4:
                                relatedDialog(ayah);
                                break;
                            case 5:
                                hifzDialog(ayah);
                                break;
                            case 6: {
                                String t = Quran.ayah(surah, ayah) + " ﴿" + ayah + "﴾ ["
                                        + Quran.surahName(surah) + "]";
                                android.content.ClipboardManager cm =
                                        (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                cm.setPrimaryClip(android.content.ClipData.newPlainText("ayah", t));
                                Toast.makeText(QuranClassicActivity.this, "نُسخت الآية", Toast.LENGTH_SHORT).show();
                                break;
                            }
                            case 7: {
                                Intent send = new Intent(Intent.ACTION_SEND);
                                send.setType("text/plain");
                                send.putExtra(Intent.EXTRA_TEXT, Quran.ayah(surah, ayah)
                                        + " ﴿" + ayah + "﴾ [" + Quran.surahName(surah) + "]");
                                startActivity(Intent.createChooser(send, "مشاركة الآية"));
                                break;
                            }
                            default:
                                break;
                        }
                    }
                }).show();
    }

    private void tafsirDialog(int ayah) {
        String tafsir = Quran.tafsir(surah, ayah);
        if (tafsir.length() == 0) {
            tafsir = "التفسير غير متوفر لهذه الآية.";
        }
        new ImgBuilder(this)
                .setTitle("التفسير الميسّر - " + Quran.surahName(surah) + " " + ayah)
                .setMessage(tafsir)
                .setPositiveButton("إغلاق", null)
                .show();
    }

    private void noteDialog(final int ayah) {
        final EditText in = new EditText(this);
        in.setText(Quran.note(surah, ayah));
        in.setHint("ملاحظتك على هذه الآية");
        in.setTextDirection(View.TEXT_DIRECTION_RTL);
        new ImgBuilder(this).setTitle("ملاحظة شخصية").setView(in)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Quran.setNote(surah, ayah, in.getText().toString());
                        build();
                    }
                })
                .setNegativeButton("إلغاء", null).show();
    }

    private void similarDialog(int ayah) {
        List<Quran.Hit> sim = Quran.similar(surah, ayah, 12);
        if (sim.isEmpty()) {
            new ImgBuilder(this).setTitle("الآيات المتشابهة")
                    .setMessage("لا توجد آيات متشابهة واضحة.")
                    .setPositiveButton("إغلاق", null).show();
            return;
        }
        StringBuilder b = new StringBuilder();
        for (Quran.Hit h : sim) {
            b.append("• ").append(Quran.surahName(h.surah)).append(" ").append(h.ayah)
                    .append(": ").append(h.text).append("\n\n");
        }
        new ImgBuilder(this).setTitle("الآيات المتشابهة")
                .setMessage(b.toString().trim())
                .setPositiveButton("إغلاق", null).show();
    }

    private void relatedDialog(int ayah) {
        final List<String> pages = Quran.relatedPages(surah, ayah);
        if (pages.isEmpty()) {
            new ImgBuilder(this).setTitle("أوراد ذات صلة")
                    .setMessage("لا توجد أوراد مرتبطة واضحة في التطبيق.")
                    .setPositiveButton("إغلاق", null).show();
            return;
        }
        String[] labels = new String[pages.size()];
        for (int i = 0; i < pages.size(); i++) {
            labels[i] = Data.pageLabel(pages.get(i));
        }
        new ImgBuilder(this).setTitle("أوراد ذات صلة")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Intent i = new Intent(QuranClassicActivity.this, PageActivity.class);
                        i.putExtra("page", pages.get(which));
                        startActivity(i);
                        Theme.enter(QuranClassicActivity.this);
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    /** "I memorized up to here": adds a hifz range starting at the surah's first ayah
     *  or after the last memorized ayah of this surah. */
    private void hifzDialog(int ayah) {
        int start = 1;
        JSONArray ranges = Quran.hifzRanges();
        for (int i = 0; i < ranges.length(); i++) {
            JSONObject o = ranges.optJSONObject(i);
            if (o != null && o.optInt("s") == surah && o.optInt("a2") >= start) {
                start = o.optInt("a2") + 1;
            }
        }
        if (start > ayah) {
            Toast.makeText(this, "هذه الآية داخلة في محفوظك بالفعل", Toast.LENGTH_SHORT).show();
            return;
        }
        Quran.addHifz(surah, start, ayah);
        Toast.makeText(this, "أُضيفت آيات " + start + " - " + ayah + " من "
                + Quran.surahName(surah) + " إلى محفوظك", Toast.LENGTH_LONG).show();
    }
}
