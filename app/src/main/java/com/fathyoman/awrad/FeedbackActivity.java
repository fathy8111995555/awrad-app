package com.fathyoman.awrad;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;

/** Admin inbox for bug reports and suggestions: text, time, app version, page; mark read, delete. */
public class FeedbackActivity extends Activity {
    private LinearLayout list;
    private TextView state;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Data.init(this);
        Theme.init(this);
        if (!Data.adminSessionActive()) {
            finish();
            return;
        }
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setBackgroundColor(0xFF131313);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setPadding(Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 10));
        TextView t = Ui.text(this, "بلاغات ومقترحات", 20f, Ui.TEXT_LIGHT);
        t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        bar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView refresh = Ui.chip(this, "تحديث", 0xFF2E6F5E);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                load();
            }
        });
        bar.addView(refresh);
        TextView close = Ui.chip(this, "رجوع", 0xFF3A3326);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        cl.setMargins(Ui.dp(this, 8), 0, 0, 0);
        bar.addView(close, cl);
        col.addView(bar);
        state = Ui.text(this, "", 16f, Ui.TEXT_DIM);
        state.setPadding(Ui.dp(this, 16), Ui.dp(this, 8), Ui.dp(this, 16), Ui.dp(this, 8));
        state.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.addView(state);
        ScrollView sv = new ScrollView(this);
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        list.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), Ui.dp(this, 24));
        sv.addView(list);
        col.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        FrameLayout f = new FrameLayout(this);
        f.addView(col, new FrameLayout.LayoutParams(-1, -1));
        setContentView(f);
        load();
    }

    private void load() {
        state.setText("جارٍ التحميل…");
        Feedback.admin(this, "list", null, false, new Feedback.Done() {
            @Override
            public void done(boolean ok, String err, JSONArray items) {
                if (isDestroyed()) {
                    return;
                }
                list.removeAllViews();
                if (!ok || items == null) {
                    state.setText(Feedback.errText(err));
                    return;
                }
                state.setText(items.length() == 0 ? "لا توجد بلاغات" : "عدد البلاغات: " + items.length());
                for (int i = 0; i < items.length(); i++) {
                    list.addView(card(items.optJSONObject(i)));
                }
            }
        });
    }

    private View card(final JSONObject o) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        boolean read = o.optInt("r") == 1;
        android.graphics.drawable.GradientDrawable g = new android.graphics.drawable.GradientDrawable();
        g.setColor(read ? 0xFF1B1C1E : 0xFF23302B);
        g.setCornerRadius(Ui.dp(this, 16));
        g.setStroke(Ui.dp(this, 1), read ? 0x33FFFFFF : 0x88C6A35C);
        c.setBackground(g);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        TextView msg = Ui.text(this, o.optString("t"), 17f, Ui.TEXT_LIGHT);
        msg.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        msg.setTextIsSelectable(true);
        c.addView(msg);
        String when = new java.text.SimpleDateFormat("yyyy/MM/dd HH:mm", java.util.Locale.US)
                .format(new java.util.Date(o.optLong("ts")));
        String meta = when + "  ·  الإصدار " + o.optString("v");
        if (o.optString("p").length() > 0) {
            meta += "  ·  الصفحة: " + o.optString("p");
        }
        TextView m = Ui.text(this, meta, 13f, Ui.TEXT_DIM);
        m.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        m.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        c.addView(m);
        LinearLayout row = new LinearLayout(this);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView mark = Ui.chip(this, read ? "غير مقروءة" : "مقروءة", 0xFF2E6F5E);
        final boolean toRead = !read;
        mark.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Feedback.admin(FeedbackActivity.this, "read", o.optString("id"), toRead, new Feedback.Done() {
                    @Override
                    public void done(boolean ok, String err, JSONArray items) {
                        if (ok) {
                            load();
                        } else {
                            Toast.makeText(FeedbackActivity.this, Feedback.errText(err), Toast.LENGTH_SHORT).show();
                        }
                    }
                });
            }
        });
        row.addView(mark);
        TextView del = Ui.chip(this, "حذف", 0xFF8A3030);
        del.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new ImgBuilder(FeedbackActivity.this).setTitle("حذف البلاغ")
                        .setMessage("حذف هذا البلاغ نهائيًا؟")
                        .setPositiveButton("حذف", new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface d, int w) {
                                Feedback.admin(FeedbackActivity.this, "del", o.optString("id"), false, new Feedback.Done() {
                                    @Override
                                    public void done(boolean ok, String err, JSONArray items) {
                                        if (ok) {
                                            load();
                                        } else {
                                            Toast.makeText(FeedbackActivity.this, Feedback.errText(err), Toast.LENGTH_SHORT).show();
                                        }
                                    }
                                });
                            }
                        }).setNegativeButton("إلغاء", null).show();
            }
        });
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        dl.setMargins(Ui.dp(this, 8), 0, 0, 0);
        row.addView(del, dl);
        c.addView(row);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        c.setLayoutParams(lp);
        return c;
    }
}
