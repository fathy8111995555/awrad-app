package com.fathyoman.awrad;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/** ميزان الأسماء والأعداد: توافق عددي بين اسم المستخدم وأسماء الله الحسنى.
 *  توافق عددي فقط، بلا دلالة روحية. */
public class NameScaleActivity extends Activity {

    private static final int PAGE = 20;

    private LinearLayout box;
    private LinearLayout results;
    private TextView status;
    private ProgressBar bar;
    private Switch stripSwitch;
    private String rawName = "";
    private boolean keep = false;
    private NameScale.Prepared prepared;
    private NameScale.Result result;
    private String exportText = "";
    private int job;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Theme.init(this);
            Data.init(this);
            rawName = Data.username();
            build();
            compute();
            if (getIntent().getBooleanExtra("selftest", false)) {
                runSelfTest();
            }
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح الميزان", 18f, Ui.GOLD));
        }
    }

    /** الاختبارات الخمسة داخل التطبيق نفسه، تُكتب في السجل. */
    private void runSelfTest() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                int ok = 0;
                ok += check("فتحي", false, 498);
                ok += check("محمد", false, 92);
                ok += check("أحمد", false, 53);
                ok += check("الرحمن", false, 298);
                ok += check("الرحمن", true, 329);
                ok += checkName("الشافعي", 492);
                Data.log("nstest done ok=" + ok + "/6 names=" + NameScale.NAMES.length);
            }
        }, "name-scale-test").start();
    }

    private int checkName(String n, int want) {
        int got = NameScale.prepareName(n).total;
        Data.log("nstest name " + n + " got=" + got + " want=" + want + (got == want ? " OK" : " FAIL"));
        return got == want ? 1 : 0;
    }

    private int check(String n, boolean keepOn, int want) {
        int got = NameScale.prepare(n, keepOn).total;
        Data.log("nstest " + n + " keep=" + keepOn + " got=" + got + " want=" + want
                + (got == want ? " OK" : " FAIL"));
        return got == want ? 1 : 0;
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        Theme.apply(root);
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(column, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        column.addView(bar());

        ScrollView scroll = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 14);
        box.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 28));
        scroll.addView(box);
        column.addView(scroll, new LinearLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        // الاسم وقيمته
        LinearLayout nameCard = card();
        TextView nm = Ui.text(this, rawName.length() > 0 ? rawName : "لا يوجد اسم", 20f, Theme.GOLD);
        nm.setTypeface(Typeface.DEFAULT_BOLD);
        nm.setGravity(Gravity.CENTER);
        nameCard.addView(nm);
        status = Ui.text(this, "", 15f, Theme.text());
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        nameCard.addView(status);
        bar = new ProgressBar(this);
        bar.setVisibility(View.GONE);
        nameCard.addView(bar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ((LinearLayout.LayoutParams) bar.getLayoutParams()).gravity = Gravity.CENTER;

        // حذف «ال» أو احتسابها
        LinearLayout toggle = card();
        stripSwitch = new Switch(this);
        stripSwitch.setText("حذف «ال» من أسماء الله الحسنى");
        stripSwitch.setTextColor(Theme.text());
        stripSwitch.setTextSize(15f);
        stripSwitch.setChecked(true);
        stripSwitch.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                keep = !on;
                compute();
            }
        });
        toggle.addView(stripSwitch);

        // أزرار النسخ والتصدير
        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        Button copy = smallButton("نسخ");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyAll();
            }
        });
        Button share = smallButton("تصدير");
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exportAll();
            }
        });
        actions.addView(copy, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        actions.addView(share, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // سطر ثابت
        TextView note = Ui.text(this, "توافق عددي فقط، بلا دلالة روحية.", 13f, Theme.textDim());
        note.setGravity(Gravity.CENTER);
        note.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        box.addView(note);

        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(results);

        setContentView(root);
    }

    private View bar() {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackgroundColor(Theme.cardTop());
        b.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        TextView title = Ui.text(this, "ميزان الأسماء والأعداد", 17f, Theme.GOLD);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        TextView back = Ui.text(this, "رجوع", 15f, Theme.accent());
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        b.addView(back, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        b.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        return b;
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackgroundColor(Theme.cardTop());
        int p = Ui.dp(this, 12);
        c.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(this, 10));
        c.setLayoutParams(lp);
        box.addView(c);
        return c;
    }

    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(14f);
        b.setTextColor(Theme.text());
        return b;
    }

    /** البحث خارج الـUI thread، ثم العرض على الخيط الرئيسي. */
    private void compute() {
        if (rawName.length() == 0) {
            status.setText("حدّد اسم المستخدم في الإعدادات أولًا");
            results.removeAllViews();
            return;
        }
        final int myJob = ++job;
        final boolean useKeep = keep;
        bar.setVisibility(View.VISIBLE);
        status.setText("جارٍ الحساب…");
        results.removeAllViews();
        final String name = rawName;
        new Thread(new Runnable() {
            @Override
            public void run() {
                final NameScale.Prepared p = NameScale.prepareName(name);
                final NameScale.Result r = NameScale.search(p.total, useKeep, 5);
                final StringBuilder text = new StringBuilder();
                text.append("ميزان الأسماء والأعداد — ").append(p.used).append('\n');
                text.append("القيمة: ").append(p.total).append('\n');
                for (int i = 0; i < p.letters.size(); i++) {
                    NameScale.Letter l = p.letters.get(i);
                    text.append(l.ch).append(" = ").append(l.value).append(i + 1 < p.letters.size() ? " · " : "\n");
                }
                text.append("توافق عددي فقط، بلا دلالة روحية.\n");
                for (int k = 1; k <= 5; k++) {
                    ArrayList2 arr = new ArrayList2(r.of(k));
                    if (arr.size() == 0) {
                        continue;
                    }
                    text.append('\n').append(labelOf(k)).append(" (").append(arr.size()).append("):\n");
                    for (int[] c : r.of(k)) {
                        text.append(comboText(r, c)).append('\n');
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (myJob != job || isFinishing() || isDestroyed()) {
                            return;
                        }
                        prepared = p;
                        result = r;
                        exportText = text.toString();
                        bar.setVisibility(View.GONE);
                        render();
                    }
                });
            }
        }, "name-scale").start();
    }

    /** غلاف صغير لتفادي تكرار النوع. */
    private static final class ArrayList2 {
        final java.util.List<int[]> l;

        ArrayList2(java.util.List<int[]> l) {
            this.l = l;
        }

        int size() {
            return l == null ? 0 : l.size();
        }
    }

    private static String labelOf(int k) {
        switch (k) {
            case 1:
                return "اسم واحد";
            case 2:
                return "اسمان";
            case 3:
                return "ثلاثة أسماء";
            case 4:
                return "أربعة أسماء";
            default:
                return "خمسة أسماء";
        }
    }

    private static String comboText(NameScale.Result r, int[] combo) {
        StringBuilder b = new StringBuilder();
        int sum = 0;
        for (int i = 0; i < combo.length; i++) {
            NameScale.GodName g = r.names[combo[i]];
            if (i > 0) {
                b.append(" + ");
            }
            b.append(g.original).append(" (").append(g.value).append(')');
            sum += g.value;
        }
        b.append(" = ").append(sum);
        return b.toString();
    }

    private void render() {
        results.removeAllViews();
        status.setText("القيمة: " + prepared.total
                + (prepared.unknown.length() > 0 ? "  (حروف غير محسوبة: " + prepared.unknown + ")" : ""));
        LinearLayout lettersCard = card();
        lettersCard.addView(Ui.text(this, "الاسم المحسوب: " + prepared.used, 15f, Theme.text()));
        StringBuilder lb = new StringBuilder();
        for (int i = 0; i < prepared.letters.size(); i++) {
            NameScale.Letter l = prepared.letters.get(i);
            lb.append(l.ch).append(" (").append(l.value).append(')');
            if (i + 1 < prepared.letters.size()) {
                lb.append("  ·  ");
            }
        }
        TextView lv = Ui.text(this, lb.toString(), 15f, Theme.textDim());
        lv.setPadding(0, Ui.dp(this, 6), 0, 0);
        lettersCard.addView(lv);

        int shown = 0;
        for (int k = 1; k <= 5; k++) {
            final java.util.List<int[]> list = result.of(k);
            if (list == null || list.isEmpty()) {
                continue;
            }
            shown += list.size();
            results.addView(sectionHeader(labelOf(k) + " — " + list.size() + " نتيجة"));
            final LinearLayout holder = new LinearLayout(this);
            holder.setOrientation(LinearLayout.VERTICAL);
            results.addView(holder);
            addPage(holder, list, 0);
        }
        if (shown == 0) {
            LinearLayout none = card();
            TextView t = Ui.text(this, "مفيش نتائج", 17f, Theme.text());
            t.setGravity(Gravity.CENTER);
            none.addView(t);
            none.addView(Ui.text(this, "مفيش تركيبة من 1 إلى 5 أسماء تساوي " + prepared.total
                    + ". جرّب احتساب «ال» أو اسمًا آخر.", 14f, Theme.textDim()));
        }
    }

    private void addPage(final LinearLayout holder, final java.util.List<int[]> list, int from) {
        int to = Math.min(from + PAGE, list.size());
        for (int i = from; i < to; i++) {
            TextView row = Ui.text(this, comboText(result, list.get(i)), 15f, Theme.text());
            row.setPadding(Ui.dp(this, 8), Ui.dp(this, 5), Ui.dp(this, 8), Ui.dp(this, 5));
            row.setTextDirection(View.TEXT_DIRECTION_RTL);
            holder.addView(row);
        }
        if (to < list.size()) {
            final int next = to;
            Button more = smallButton("المزيد (" + (list.size() - to) + ")");
            more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    holder.removeView(v);
                    addPage(holder, list, next);
                }
            });
            holder.addView(more);
        }
    }

    private View sectionHeader(String text) {
        TextView t = Ui.text(this, text, 16f, Theme.GOLD);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 6));
        return t;
    }

    private void copyAll() {
        if (exportText.length() == 0) {
            Toast.makeText(this, "لا يوجد شيء لنسخه بعد", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("ميزان الأسماء", exportText));
        Toast.makeText(this, "تم النسخ", Toast.LENGTH_SHORT).show();
    }

    private void exportAll() {
        if (exportText.length() == 0) {
            Toast.makeText(this, "لا يوجد شيء لتصديره بعد", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_SUBJECT, "ميزان الأسماء والأعداد");
            i.putExtra(Intent.EXTRA_TEXT, exportText);
            startActivity(Intent.createChooser(i, "تصدير النتائج"));
        } catch (Throwable e) {
            Data.log("name scale export failed: " + e);
            Toast.makeText(this, "تعذر التصدير", Toast.LENGTH_SHORT).show();
        }
    }
}
