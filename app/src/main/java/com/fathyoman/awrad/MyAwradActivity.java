package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.List;

/** أورادي: the user's own awrad. List with add / edit / delete / reorder, and a
 *  reader with a tap counter. Everything is stored in user storage (MyAwrad). */
public class MyAwradActivity extends Activity {

    private LinearLayout box;
    private String openId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Extras.init(this);
            Theme.init(this);
            FrameLayout root = new FrameLayout(this);
            Theme.apply(root);
            ScrollView scroll = new ScrollView(this);
            box = new LinearLayout(this);
            box.setOrientation(LinearLayout.VERTICAL);
            box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            int pad = Ui.dp(this, 14);
            box.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 24));
            scroll.addView(box);
            root.addView(scroll, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
            setContentView(root);
        StarFab.attach(this, root);
            showList();
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح أورادي", 18f, Ui.GOLD));
        }
    }

    @Override
    public void onBackPressed() {
        if (openId != null) {
            showList();
        } else {
            super.onBackPressed();
        }
    }

    private LinearLayout.LayoutParams full(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, top), 0, Ui.dp(this, top));
        return lp;
    }

    private View iconBtn(int res, int rot, View.OnClickListener c) {
        ImageView v = Ui.icon(this, res, 22);
        v.setRotation(rot);
        v.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        v.setOnClickListener(c);
        return v;
    }

    private void showList() {
        openId = null;
        box.removeAllViews();
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView t = Ui.text(this, "أورادي", 22f, Theme.text());
        t.setTypeface(Data.typeface());
        bar.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView add = Ui.chip(this, "+ ورد", Theme.withAlpha(Theme.accent(), 0x35));
        add.setTextColor(Theme.text());
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editDialog(null);
            }
        });
        bar.addView(add);
        box.addView(bar);

        TextView sub = Ui.text(this, "أوراد تكتبها أنت لنفسك: وردك، أذكارك، ما تريد حفظه أو قراءته. تُحفظ على جهازك ولا يمسّها أي تحديث، وتدخل في النسخ الاحتياطي.",
                13f, Theme.textDim());
        sub.setGravity(Gravity.RIGHT);
        sub.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        box.addView(sub);

        List<JSONObject> list = MyAwrad.all();
        if (list.isEmpty()) {
            TextView e = Ui.text(this, "لا أوراد بعد. ابدأ بزر «+ ورد».", 15f, Theme.textDim());
            e.setGravity(Gravity.RIGHT);
            e.setPadding(0, Ui.dp(this, 14), 0, 0);
            box.addView(e);
        }
        for (int i = 0; i < list.size(); i++) {
            box.addView(card(list.get(i), i, list.size()));
        }
    }

    private View card(final JSONObject o, int idx, int n) {
        final String id = o.optString("id");
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(Ui.card(this));
        int pad = Ui.dp(this, 12);
        card.setPadding(pad, pad, Ui.dp(this, 4), pad);

        LinearLayout text = new LinearLayout(this);
        text.setOrientation(LinearLayout.VERTICAL);
        String title = o.optString("title");
        TextView t = Ui.text(this, title.length() == 0 ? "ورد بلا عنوان" : title, 17f, Theme.text());
        t.setTypeface(Data.typeface());
        t.setGravity(Gravity.RIGHT);
        text.addView(t);
        String body = o.optString("body");
        if (body.length() > 90) {
            body = body.substring(0, 90) + "…";
        }
        if (body.length() > 0) {
            TextView b = Ui.text(this, body, 13f, Theme.textDim());
            b.setGravity(Gravity.RIGHT);
            text.addView(b);
        }
        int target = o.optInt("target");
        if (target > 0 || o.optInt("count") > 0) {
            TextView c = Ui.text(this, "العدّاد: " + o.optInt("count") + (target > 0 ? " / " + target : ""),
                    12f, Ui.GOLD);
            c.setGravity(Gravity.RIGHT);
            text.addView(c);
        }
        card.addView(text, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout side = new LinearLayout(this);
        side.setOrientation(LinearLayout.VERTICAL);
        if (idx > 0) {
            side.addView(iconBtn(R.drawable.ic_chev_down, 180, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    MyAwrad.move(id, -1);
                    showList();
                }
            }));
        }
        if (idx < n - 1) {
            side.addView(iconBtn(R.drawable.ic_chev_down, 0, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    MyAwrad.move(id, 1);
                    showList();
                }
            }));
        }
        card.addView(side);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showReader(id);
            }
        });
        card.setLayoutParams(full(5));
        return card;
    }

    private void showReader(final String id) {
        final JSONObject o = MyAwrad.get(id);
        if (o == null) {
            showList();
            return;
        }
        openId = id;
        box.removeAllViews();
        TextView t = Ui.text(this, o.optString("title"), 22f, Theme.text());
        t.setTypeface(Data.typeface());
        t.setGravity(Gravity.CENTER);
        box.addView(t, full(8));
        LinearLayout body = new LinearLayout(this);
        body.setBackground(Ui.card(this));
        body.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        TextView b = Ui.text(this, o.optString("body"), 22f, Theme.text());
        b.setTypeface(Data.typeface());
        b.setGravity(Gravity.RIGHT);
        b.setLineSpacing(0f, 1.4f);
        body.addView(b);
        box.addView(body, full(8));

        final int target = o.optInt("target");
        final TextView counter = Ui.textImg(this, label(o.optInt("count"), target), 34f, Ui.GOLD);
        counter.setGravity(Gravity.CENTER);
        counter.setBackground(Ui.card(this));
        counter.setPadding(0, Ui.dp(this, 26), 0, Ui.dp(this, 26));
        counter.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                JSONObject cur = MyAwrad.get(id);
                int c = MyAwrad.setCount(id, (cur == null ? 0 : cur.optInt("count")) + 1);
                counter.setText(label(c, target));
            }
        });
        box.addView(counter, full(8));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView reset = Ui.chip(this, "تصفير", Theme.withAlpha(Theme.accent(), 0x35));
        reset.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                counter.setText(label(MyAwrad.setCount(id, 0), target));
            }
        });
        TextView edit = Ui.chip(this, "تعديل", Theme.withAlpha(Theme.accent(), 0x35));
        edit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editDialog(o);
            }
        });
        TextView del = Ui.chip(this, "حذف", 0x55B03030);
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new ImgBuilder(MyAwradActivity.this).setTitle("حذف هذا الورد؟")
                        .setNegativeButton("إلغاء", null)
                        .setPositiveButton("حذف", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                MyAwrad.delete(id);
                                showList();
                            }
                        }).show();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        row.addView(edit, lp);
        row.addView(reset, lp);
        row.addView(del, lp);
        box.addView(row, full(8));
    }

    private static String label(int c, int target) {
        return target > 0 ? c + " / " + target : String.valueOf(c);
    }

    private void editDialog(final JSONObject ex) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        form.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 16);
        form.setPadding(pad, pad, pad, 0);
        final EditText title = new EditText(this);
        title.setHint("عنوان الورد");
        title.setGravity(Gravity.RIGHT);
        final EditText body = new EditText(this);
        body.setHint("نص الورد");
        body.setGravity(Gravity.RIGHT | Gravity.TOP);
        body.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        body.setMinLines(10);
        body.setTextSize(18f);
        body.setLineSpacing(0f, 1.3f);
        title.setTextSize(18f);
        final EditText target = new EditText(this);
        target.setHint("عدد التكرار المطلوب (اختياري)");
        target.setInputType(InputType.TYPE_CLASS_NUMBER);
        target.setGravity(Gravity.RIGHT);
        if (ex != null) {
            title.setText(ex.optString("title"));
            body.setText(ex.optString("body"));
            if (ex.optInt("target") > 0) {
                target.setText(String.valueOf(ex.optInt("target")));
            }
        }
        form.addView(title);
        form.addView(body);
        form.addView(target);
        /* مرة واحدة أو كل يوم */
        final android.widget.CheckBox daily = new android.widget.CheckBox(this);
        daily.setText("يتجدد كل يوم (العدّاد يبدأ من صفر كل يوم)");
        daily.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        daily.setChecked(ex == null || ex.optBoolean("daily", false));
        form.addView(daily);
        /* تذكير بوقت (اختياري) عبر نظام التنبيهات الموجود */
        final int[] rt = new int[]{ex == null ? -1 : ex.optInt("remindH", -1), ex == null ? 0 : ex.optInt("remindM", 0)};
        final android.widget.CheckBox remind = new android.widget.CheckBox(this);
        remind.setText("ذكّرني بإشعار");
        remind.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        remind.setChecked(rt[0] >= 0);
        form.addView(remind);
        final android.widget.Button timeBtn = new android.widget.Button(this);
        if (rt[0] < 0) {
            rt[0] = 7;
            rt[1] = 0;
        }
        timeBtn.setText(String.format(java.util.Locale.US, "%02d:%02d", rt[0], rt[1]));
        timeBtn.setEnabled(remind.isChecked());
        remind.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean on) {
                timeBtn.setEnabled(on);
            }
        });
        timeBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new android.app.TimePickerDialog(MyAwradActivity.this, new android.app.TimePickerDialog.OnTimeSetListener() {
                    @Override
                    public void onTimeSet(android.widget.TimePicker tp, int h, int m) {
                        rt[0] = h;
                        rt[1] = m;
                        timeBtn.setText(String.format(java.util.Locale.US, "%02d:%02d", h, m));
                    }
                }, rt[0], rt[1], true).show();
            }
        });
        form.addView(timeBtn);
        new ImgBuilder(this).setTitle(ex == null ? "ورد جديد" : "تعديل الورد").setView(form)
                .setNegativeButton("إلغاء", null)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        int tg = 0;
                        try {
                            tg = Integer.parseInt(target.getText().toString().trim());
                        } catch (Exception ignored) {
                        }
                        String ti = title.getText().toString();
                        String bo = body.getText().toString();
                        if (ti.trim().length() == 0 && bo.trim().length() == 0) {
                            return;
                        }
                        int rh = remind.isChecked() ? rt[0] : -1;
                        if (ex == null) {
                            String nid = MyAwrad.create(ti, bo, tg);
                            MyAwrad.setSchedule(nid, daily.isChecked(), rh, rt[1]);
                            showList();
                        } else {
                            String id = ex.optString("id");
                            MyAwrad.update(id, ti, bo, tg);
                            MyAwrad.setSchedule(id, daily.isChecked(), rh, rt[1]);
                            showReader(id);
                        }
                    }
                }).show();
    }
}
