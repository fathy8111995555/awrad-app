package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/**
 * «إرشاد» — a practical path for the new murid (Fathy 42694639), built from
 * the diwan and awrad pages already in the app. Ordered stages; each shows its
 * verbatim quotes with the source page named (and a button opening that page),
 * and practical daily tasks with «تم» checkmarks or counters with day
 * tracking. Completing a stage's tasks unlocks the next stage for regular
 * users; everything after the current stage stays fully locked. The admin can
 * jump manually and edit stage titles, quote texts and task targets; edits
 * are overrides layered on the bundled content.
 */
public class IrshadActivity extends Activity {

    private LinearLayout box;
    private boolean inStage;
    private int stage;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Extras.init(this);
            Theme.init(this);
            build();
            int which = getIntent().getIntExtra("stage", -1);
            if (getIntent().getBooleanExtra("list", false)) {
                showList();
            } else if (which >= 0 && which < IrshadContent.count(this)) {
                showStage(which);
            } else {
                // يُستأنف من المرحلة الحالية لا من الأولى
                showStage(Irshad.current(this));
            }
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح إرشاد", 18f, Ui.GOLD));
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
        ScrollView scroll = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 14);
        box.setPadding(pad, Ui.dp(this, 6), pad, Ui.dp(this, 30));
        scroll.addView(box);
        column.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);
        StarFab.attach(this, root);
    }

    private View header() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(this, 14);
        bar.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 8));

        TextView title = Ui.text(this, "إرشاد", 24f, Theme.text());
        title.setTypeface(Data.typeface());
        bar.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView list = Ui.icon(this, R.drawable.ic_board, 22);
        list.setContentDescription("المراحل");
        list.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showList();
            }
        });
        bar.addView(list);
        return bar;
    }

    @Override
    public void onBackPressed() {
        if (inStage) {
            showList();
            return;
        }
        super.onBackPressed();
    }

    // ---------------------------------------------------------------- stages list

    private void showList() {
        inStage = false;
        box.removeAllViews();

        int cur = Irshad.current(this);
        for (int i = 0; i < IrshadContent.count(this); i++) {
            final int idx = i;
            boolean open = Irshad.unlocked(this, i);
            boolean done = Irshad.stageDone(this, i);

            LinearLayout card = card();
            if (idx == cur && !done) {
                card.setBackground(Theme.goldFrame(this));
            }
            card.setOrientation(LinearLayout.VERTICAL);

            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

            TextView name = Ui.text(this, Irshad.title(this, i), 20f,
                    open ? Theme.text() : Theme.textDim());
            name.setTypeface(Data.typeface(), Typeface.BOLD);
            top.addView(name, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView state = Ui.text(this, done ? "✓" : (open ? "" : "مقفولة 🔒"), 16f,
                    done ? Theme.accent() : Theme.textDim());
            top.addView(state);
            card.addView(top);

            if (open) {
                IrshadContent.Task[] tasks = IrshadContent.stage(this, i).tasks;
                int finished = 0;
                for (int t = 0; t < tasks.length; t++) {
                    if (Irshad.taskDone(this, i, t)) {
                        finished++;
                    }
                }
                TextView prog = Ui.text(this, "المهام " + finished + " / " + tasks.length,
                        15f, Theme.textDim());
                prog.setPadding(0, Ui.dp(this, 6), 0, 0);
                card.addView(prog);
                card.addView(bar(tasks.length == 0 ? 0 : finished / (float) tasks.length),
                        new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 8)));
            } else {
                TextView lock = Ui.text(this, "تُفتح بعد إتمام مهام المرحلة السابقة", 15f, Theme.textDim());
                lock.setPadding(0, Ui.dp(this, 4), 0, 0);
                card.addView(lock);
            }

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (Irshad.unlocked(IrshadActivity.this, idx)) {
                        showStage(idx);
                    } else {
                        Toast.makeText(IrshadActivity.this, "أكمل المرحلة السابقة أولًا",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            });
            Theme.press(card);
            box.addView(card, cardLp());
        }
    }

    // ---------------------------------------------------------------- one stage

    private void showStage(final int i) {
        inStage = true;
        stage = i;
        box.removeAllViews();

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        head.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 8));

        ImageView back = Ui.icon(this, R.drawable.ic_back, 22);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showList();
            }
        });
        head.addView(back);

        TextView nm = Ui.text(this, Irshad.title(this, i), 22f, Theme.text());
        nm.setTypeface(Data.typeface(), Typeface.BOLD);
        nm.setPadding(Ui.dp(this, 10), 0, 0, 0);
        head.addView(nm, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        if (Data.adminSessionActive()) {
            ImageView jump = Ui.icon(this, R.drawable.ic_dropdown, 22);
            jump.setContentDescription("انتقال يدوي (مشرف)");
            jump.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    jumpDialog();
                }
            });
            LinearLayout.LayoutParams jlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            jlp.setMarginStart(Ui.dp(this, 10));
            head.addView(jump, jlp);

            ImageView edit = Ui.icon(this, R.drawable.ic_edit, 22);
            edit.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    editDialog(i);
                }
            });
            head.addView(edit);
        }
        box.addView(head);

        // النصوص: اقتباسات حرفية مع اسم صفحة المصدر وزر فتحها
        IrshadContent.Quote[] quotes = IrshadContent.stage(this, i).quotes;
        for (int k = 0; k < quotes.length; k++) {
            box.addView(quoteCard(i, k), cardLp());
        }

        // روابط الصفحات المرتبطة بالمرحلة
        IrshadContent.Link[] links = IrshadContent.stage(this, i).links;
        if (links.length > 0) {
            LinearLayout card = card();
            TextView lbl = Ui.text(this, "صفحات المرحلة", 15f, Theme.textDim());
            card.addView(lbl);
            for (final IrshadContent.Link l : links) {
                LinearLayout r = new LinearLayout(this);
                r.setOrientation(LinearLayout.HORIZONTAL);
                r.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(0, Ui.dp(this, 8), 0, 0);
                TextView t = Ui.text(this, l.title, 18f, Theme.accent());
                t.setTypeface(Data.typeface(), Typeface.BOLD);
                r.addView(t, new LinearLayout.LayoutParams(0,
                        ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                TextView arrow = Ui.text(this, "◂", 18f, Theme.accent());
                r.addView(arrow);
                r.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        if (l.jihad) {
                            startActivity(new Intent(IrshadActivity.this, JihadActivity.class));
                        } else if (l.page != null) {
                            Intent it = new Intent(IrshadActivity.this, PageActivity.class);
                            it.putExtra("page", l.page);
                            startActivity(it);
                        }
                    }
                });
                Theme.press(r);
                card.addView(r);
            }
            box.addView(card, cardLp());
        }

        // مهام المرحلة العملية
        IrshadContent.Task[] tasks = IrshadContent.stage(this, i).tasks;
        for (int t = 0; t < tasks.length; t++) {
            box.addView(taskCard(i, t), cardLp());
        }
    }

    private LinearLayout quoteCard(final int s, final int k) {
        IrshadContent.Quote q = IrshadContent.stage(this, s).quotes[k];
        final LinearLayout card = card();
        final LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        final TextView arrow = Ui.text(this, k == 0 ? "▾" : "◂", 18f, Theme.accent());
        head.addView(arrow);
        TextView t = Ui.text(this, "من صفحة: " + q.pageTitle, 17f, Theme.accent());
        t.setTypeface(Data.typeface(), Typeface.BOLD);
        t.setPadding(Ui.dp(this, 8), 0, 0, 0);
        head.addView(t, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView open = Ui.textImg(this, "فتح الصفحة", 15f, Theme.textDim());
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String page = IrshadContent.stage(IrshadActivity.this, s).quotes[k].page;
                if (page.length() > 0) {
                    Intent it = new Intent(IrshadActivity.this, PageActivity.class);
                    it.putExtra("page", page);
                    startActivity(it);
                }
            }
        });
        head.addView(open);
        card.addView(head);

        final TextView b = Ui.text(this, Irshad.quoteText(this, s, k), 20f, Theme.text());
        b.setTypeface(Data.typeface(), Typeface.BOLD);
        b.setLineSpacing(0, 1.45f);
        b.setPadding(0, Ui.dp(this, 8), 0, 0);
        b.setVisibility(k == 0 ? View.VISIBLE : View.GONE);
        card.addView(b);

        head.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean show = b.getVisibility() != View.VISIBLE;
                b.setVisibility(show ? View.VISIBLE : View.GONE);
                arrow.setText(show ? "▾" : "◂");
            }
        });
        return card;
    }

    private LinearLayout taskCard(final int s, final int t) {
        final IrshadContent.Task task = IrshadContent.stage(this, s).tasks[t];
        final LinearLayout card = card();
        if (Irshad.taskDone(this, s, t)) {
            card.setBackground(Theme.goldFrame(this));
        }

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView name = Ui.text(this, task.label, 19f, Theme.text());
        name.setTypeface(Data.typeface(), Typeface.BOLD);
        top.addView(name, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        if (Irshad.taskDone(this, s, t)) {
            TextView ok = Ui.text(this, "✓", 15f, Theme.accent());
            top.addView(ok);
        }
        card.addView(top);

        int need = Irshad.taskDays(this, s, t);
        int have = Irshad.taskHave(this, s, t);
        TextView prog = Ui.text(this, "الأيام " + have + " / " + need, 15.5f, Theme.textDim());
        prog.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 6));
        card.addView(prog);
        card.addView(bar(need <= 0 ? 0 : Math.min(1f, have / (float) need)),
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 8)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 10), 0, 0);

        if (task.count) {
            final int target = Math.max(1, Irshad.taskTarget(this, s, t));
            final EditText in = new EditText(this);
            in.setInputType(InputType.TYPE_CLASS_NUMBER);
            in.setHint("اليوم: " + Irshad.todayCount(this, s, t) + " / " + target);
            in.setHintTextColor(Theme.textDim());
            in.setTextColor(Theme.text());
            in.setGravity(Gravity.CENTER);
            in.setTextSize(17f);
            in.setBackground(fieldBg());
            row.addView(in, new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f));

            TextView add = actionButton("تسجيل");
            add.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    int n = Jihad.parseCount(in.getText().toString());
                    if (n <= 0) {
                        Toast.makeText(IrshadActivity.this, "اكتب عددًا صحيحًا",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean was = Irshad.taskDone(IrshadActivity.this, s, t);
                    Irshad.addCount(IrshadActivity.this, s, t, n);
                    afterProgress(s, was);
                }
            });
            row.addView(add);
        } else {
            final boolean already = Irshad.doneToday(this, s, t);
            TextView day = Ui.text(this, already ? "تم اليوم ✓" : "لم يتم اليوم بعد",
                    16.5f, already ? Theme.accent() : Theme.textDim());
            row.addView(day, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView add = actionButton(already ? "تراجع" : "تم");
            add.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean was = Irshad.taskDone(IrshadActivity.this, s, t);
                    if (Irshad.doneToday(IrshadActivity.this, s, t)) {
                        Irshad.unmarkToday(IrshadActivity.this, s, t);
                        showStage(s);
                    } else {
                        Irshad.markDone(IrshadActivity.this, s, t);
                        afterProgress(s, was);
                    }
                }
            });
            row.addView(add);
        }
        card.addView(row);
        return card;
    }

    /** Re-render, or celebrate when the stage just completed. */
    private void afterProgress(final int s, boolean wasDone) {
        if (!wasDone && Irshad.stageDone(this, s)) {
            stageCompleted(s);
        } else {
            showStage(s);
        }
    }

    private void stageCompleted(final int s) {
        final boolean last = s + 1 >= IrshadContent.count(this);
        new ImgBuilder(this)
                .setMessage(last ? "أتممت مهام كل المراحل — تقبل الله"
                        : "أتممت مهام هذه المرحلة — فُتحت لك المرحلة التالية")
                .setPositiveButton(last ? "تم" : "فتح المرحلة التالية", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        if (last) {
                            Irshad.clearCurrent(IrshadActivity.this);
                            showList();
                        } else {
                            Irshad.setCurrent(IrshadActivity.this, s + 1);
                            showStage(s + 1);
                        }
                    }
                })
                .setCancelable(false)
                .show();
    }

    /** Admin-only manual jump between stages. Never touches the logs. */
    private void jumpDialog() {
        int n = IrshadContent.count(this);
        final String[] items = new String[n];
        for (int i = 0; i < n; i++) {
            String st = Irshad.stageDone(this, i) ? " ✓" : (i == Irshad.current(this) ? " (الحالية)" : "");
            items[i] = Irshad.title(this, i) + st;
        }
        new ImgBuilder(this)
                .setTitle("انتقال يدوي (مشرف)")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Irshad.setCurrent(IrshadActivity.this, which);
                        showStage(which);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ---------------------------------------------------------------- admin edit

    private void editDialog(final int s) {
        final LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = Ui.dp(this, 14);
        col.setPadding(p, p, p, Ui.dp(this, 4));

        final EditText title = field("عنوان المرحلة", Irshad.override(this, "title_" + s),
                Irshad.title(this, s), false);
        col.addView(wrap("عنوان المرحلة (فارغ = الافتراضي)", title));

        IrshadContent.Task[] tasks = IrshadContent.stage(this, s).tasks;
        final EditText[] days = new EditText[tasks.length];
        final EditText[] targets = new EditText[tasks.length];
        for (int t = 0; t < tasks.length; t++) {
            days[t] = field("الأيام", String.valueOf(Irshad.taskDays(this, s, t)),
                    String.valueOf(tasks[t].days), true);
            col.addView(wrap("مهمة: " + tasks[t].label + " — الأيام المطلوبة", days[t]));
            if (tasks[t].count) {
                targets[t] = field("الهدف اليومي", String.valueOf(Irshad.taskTarget(this, s, t)),
                        String.valueOf(tasks[t].target), true);
                col.addView(wrap("مهمة: " + tasks[t].label + " — الهدف اليومي", targets[t]));
            }
        }

        IrshadContent.Quote[] quotes = IrshadContent.stage(this, s).quotes;
        final EditText[] qs = new EditText[quotes.length];
        for (int k = 0; k < quotes.length; k++) {
            qs[k] = field("النص", Irshad.override(this, "q_" + s + "_" + k), "", false);
            col.addView(wrap("نص الاقتباس " + (k + 1) + " — " + quotes[k].pageTitle
                    + " (فارغ = نص الصفحة)", qs[k]));
        }

        ScrollView sv = new ScrollView(this);
        sv.addView(col);

        new ImgBuilder(this)
                .setTitle("تعديل المرحلة (مشرف)")
                .setView(sv)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Irshad.put(IrshadActivity.this, "title_" + s, title.getText().toString().trim());
                        IrshadContent.Task[] ts = IrshadContent.stage(IrshadActivity.this, s).tasks;
                        for (int t = 0; t < ts.length; t++) {
                            int dy = Jihad.parseCount(days[t].getText().toString());
                            if (dy > 0) {
                                Irshad.putInt(IrshadActivity.this, "tdays_" + s + "_" + t, dy);
                            }
                            if (targets[t] != null) {
                                int tg = Jihad.parseCount(targets[t].getText().toString());
                                if (tg > 0) {
                                    Irshad.putInt(IrshadActivity.this, "ttarget_" + s + "_" + t, tg);
                                }
                            }
                        }
                        for (int k = 0; k < qs.length; k++) {
                            Irshad.put(IrshadActivity.this, "q_" + s + "_" + k,
                                    qs[k].getText().toString().trim());
                        }
                        showStage(s);
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    // ---------------------------------------------------------------- chrome

    private TextView actionButton(String label) {
        TextView b = new ImgText(this);
        b.setText(label);
        b.setTextSize(17f);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setTextColor(Skin.c(0xFF2B1C02));
        b.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Theme.accent());
        bg.setCornerRadius(Ui.dp(this, 23));
        b.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, 96), Ui.dp(this, 46));
        lp.setMarginStart(Ui.dp(this, 10));
        b.setLayoutParams(lp);
        Theme.press(b);
        return b;
    }

    private LinearLayout wrap(String label, View f) {
        LinearLayout w = new LinearLayout(this);
        w.setOrientation(LinearLayout.VERTICAL);
        TextView t = Ui.text(this, label, 13f, Theme.textDim());
        t.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 4));
        w.addView(t);
        w.addView(f, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return w;
    }

    private EditText field(String label, String value, String hint, boolean number) {
        EditText e = new EditText(this);
        e.setInputType(number ? InputType.TYPE_CLASS_NUMBER
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        e.setText(value);
        if (hint.length() > 0) {
            e.setHint(hint);
        }
        e.setHintTextColor(Theme.textDim());
        e.setTextColor(Theme.text());
        e.setBackground(fieldBg());
        e.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        return e;
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(Theme.card(this));
        int pad = Ui.dp(this, 14);
        card.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 12));
        return card;
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, 0, 0, Ui.dp(this, 10));
        return lp;
    }

    private GradientDrawable fieldBg() {
        GradientDrawable g = new GradientDrawable();
        g.setColor(Theme.withAlpha(Theme.text(), 0x0C));
        g.setCornerRadius(Ui.dp(this, 12));
        g.setStroke(Ui.dp(this, 1), Theme.withAlpha(Theme.accent(), 0x55));
        return g;
    }

    /** A rounded progress track with an accent fill; width set after layout. */
    private View bar(final float frac) {
        final FrameLayout track = new FrameLayout(this);
        GradientDrawable tbg = new GradientDrawable();
        tbg.setColor(Theme.withAlpha(Theme.text(), 0x14));
        tbg.setCornerRadius(Ui.dp(this, 4));
        track.setBackground(tbg);

        final View fill = new View(this);
        GradientDrawable fbg = new GradientDrawable();
        fbg.setColor(Theme.accent());
        fbg.setCornerRadius(Ui.dp(this, 4));
        fill.setBackground(fbg);
        track.addView(fill);

        track.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                track.getViewTreeObserver().removeOnPreDrawListener(this);
                int w = track.getWidth();
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) fill.getLayoutParams();
                lp.width = Math.max(frac > 0 ? Ui.dp(IrshadActivity.this, 8) : 0, (int) (w * frac));
                lp.height = FrameLayout.LayoutParams.MATCH_PARENT;
                fill.setLayoutParams(lp);
                return true;
            }
        });
        return track;
    }
}
