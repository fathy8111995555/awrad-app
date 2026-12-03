package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.os.Bundle;
import android.os.Vibrator;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * التسبيح والعدادات (feature-list section 4). Two screens in one activity:
 * the counter list (with stats and sessions) and the counting screen - a big
 * animated ring you tap anywhere on, with vibrate/tone feedback, up or down
 * counting, auto-repeat rounds, a full-screen misbaha mode, and saved state.
 */
public class TasbeehActivity extends Activity {

    private LinearLayout box;
    private String openId;

    // counting screen state
    private RingView ring;
    private TextView big;
    private TextView meta;
    private JSONObject counter;
    private long sessionStart;
    private int sessionTaps;
    private boolean fullscreen;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Extras.init(this);
            Theme.init(this);
            Tasbeeh.init(this);
            openId = getIntent().getStringExtra("counter");
            build();
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح التسبيح", 18f, Ui.GOLD));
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
        if (openId != null) {
            showCounter(openId);
        } else {
            showList();
        }
    }

    private View header() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(this, 14);
        bar.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 8));

        TextView title = Ui.text(this, "التسبيح والعدادات", 22f, Theme.text());
        title.setTypeface(Data.typeface());
        bar.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        ImageView stats = Ui.icon(this, R.drawable.ic_board, 22);
        stats.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                statsDialog();
            }
        });
        bar.addView(stats);
        return bar;
    }

    // ---------------------------------------------------------------- the list

    private void showList() {
        box.removeAllViews();

        TextView today = Ui.text(this, "تسبيحات اليوم: " + Tasbeeh.today()
                + "  ·  آخر ٧ أيام: " + Tasbeeh.lastDays(7), 14f, Theme.textDim());
        today.setGravity(Gravity.RIGHT);
        box.addView(today);

        for (final String id : Tasbeeh.ids()) {
            final JSONObject c = Tasbeeh.find(id);
            if (c == null) {
                continue;
            }
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
            card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            card.setBackground(Theme.card(this));
            int pad = Ui.dp(this, 16);
            card.setPadding(pad, pad, pad, pad);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
            card.setLayoutParams(lp);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            TextView name = Ui.text(this, c.optString("name"), 17f, Theme.text());
            name.setTypeface(Data.typeface());
            name.setGravity(Gravity.RIGHT);
            col.addView(name);
            TextView meta2 = Ui.text(this,
                    c.optInt("count") + " / " + c.optInt("target")
                            + "  ·  جولات: " + c.optInt("rounds")
                            + (c.optBoolean("down") ? "  ·  تنازلي" : ""),
                    13f, Theme.textDim());
            meta2.setGravity(Gravity.RIGHT);
            col.addView(meta2);
            card.addView(col, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            TextView go = Ui.chip(this, "ابدأ", Theme.withAlpha(Theme.accent(), 0x30));
            go.setTextColor(Theme.text());
            card.addView(go);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showCounter(id);
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    counterOptions(id, c);
                    return true;
                }
            });
            Theme.press(card);
            box.addView(card);
        }

        TextView add = Ui.chip(this, "+ عداد جديد", Theme.withAlpha(Theme.accent(), 0x35));
        add.setTextColor(Theme.text());
        LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        alp.setMargins(0, Ui.dp(this, 14), 0, 0);
        box.addView(add, alp);
        add.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                createDialog();
            }
        });

        TextView sessions = Ui.chip(this, "سجل الجلسات والإحصائيات", Theme.withAlpha(Theme.accent(), 0x25));
        sessions.setTextColor(Theme.text());
        box.addView(sessions, alp);
        sessions.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                statsDialog();
            }
        });

        // أذكاري: the adhkar cards of the web manager, merged into this page
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        head.setPadding(0, Ui.dp(this, 22), 0, Ui.dp(this, 4));
        TextView ht = Ui.text(this, "أذكاري", 20f, Theme.text());
        ht.setTypeface(Data.typeface(), android.graphics.Typeface.BOLD);
        head.addView(ht, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView mng = Ui.chip(this, "إدارة الأذكار", Theme.withAlpha(Theme.accent(), 0x35));
        mng.setTextColor(Theme.text());
        mng.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PairBar.openWeb(TasbeehActivity.this, "sidebarGo('dhikr')");
            }
        });
        head.addView(mng);
        box.addView(head);
        webBox = new LinearLayout(this);
        webBox.setOrientation(LinearLayout.VERTICAL);
        webBox.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.addView(webBox);
        loadWebCards(0);
    }

    private LinearLayout webBox;

    @Override
    protected void onResume() {
        super.onResume();
        if (webBox != null && openId == null) {
            loadWebCards(0);
        }
    }

    private void loadWebCards(final int attempt) {
        final LinearLayout target = webBox;
        if (target == null) {
            return;
        }
        try {
            ToolsActivity.warm(getApplicationContext());
        } catch (Throwable ignored) {
        }
        String js = "(function(){try{return JSON.stringify(awAllCards().slice(0,60).map(function(x){return {t:String(x.card.text||'').slice(0,120),s:String(x.sectionName||''),i:String(x.sectionId),c:+x.card.count||0,g:+x.card.target||0}}))}catch(e){return '[]'}})()";
        ToolsActivity.evalJs(js, new android.webkit.ValueCallback<String>() {
            @Override
            public void onReceiveValue(String r) {
                try {
                    if (webBox != target) {
                        return;
                    }
                    if (r == null) {
                        if (attempt < 4) {
                            target.postDelayed(new Runnable() {
                                @Override
                                public void run() {
                                    loadWebCards(attempt + 1);
                                }
                            }, 1500);
                        } else if (target.getChildCount() == 0) {
                            target.addView(Ui.text(TasbeehActivity.this, "تعذر تحميل الأذكار الآن", 13f, Theme.textDim()));
                        }
                        return;
                    }
                    JSONArray arr = new JSONArray(String.valueOf(new org.json.JSONTokener(r).nextValue()));
                    target.removeAllViews();
                    if (arr.length() == 0) {
                        target.addView(Ui.text(TasbeehActivity.this, "لا أذكار بعد. اضغط «إدارة الأذكار» للإضافة.", 13f, Theme.textDim()));
                        return;
                    }
                    for (int k = 0; k < arr.length(); k++) {
                        final JSONObject o = arr.optJSONObject(k);
                        LinearLayout card = new LinearLayout(TasbeehActivity.this);
                        card.setOrientation(LinearLayout.VERTICAL);
                        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                        card.setBackground(Theme.card(TasbeehActivity.this));
                        int pd = Ui.dp(TasbeehActivity.this, 14);
                        card.setPadding(pd, pd, pd, pd);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                        lp.setMargins(0, Ui.dp(TasbeehActivity.this, 5), 0, Ui.dp(TasbeehActivity.this, 5));
                        TextView tx = Ui.text(TasbeehActivity.this, o.optString("t"), 15f, Theme.text());
                        tx.setTypeface(Data.typeface());
                        tx.setMaxLines(2);
                        tx.setEllipsize(android.text.TextUtils.TruncateAt.END);
                        tx.setGravity(Gravity.RIGHT);
                        card.addView(tx);
                        TextView mt = Ui.text(TasbeehActivity.this, o.optString("s") + "  \u00b7  "
                                + o.optInt("c") + " / " + o.optInt("g"), 12.5f, Theme.textDim());
                        mt.setGravity(Gravity.RIGHT);
                        card.addView(mt);
                        card.setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                PairBar.openWeb(TasbeehActivity.this, "try{awOpenFoundSection("
                                        + JSONObject.quote(o.optString("i")) + ")}catch(e){}");
                            }
                        });
                        Theme.press(card);
                        target.addView(card, lp);
                    }
                } catch (Throwable ignored) {
                }
            }
        });
    }

    private void counterOptions(final String id, final JSONObject c) {
        String[] items = {"إعادة التصفير", "تغيير الهدف", "إعادة التسمية",
                c.optBoolean("down") ? "تحويله تصاعديًا" : "تحويله تنازليًا", "حذف العداد"};
        new ImgBuilder(this).setTitle(c.optString("name"))
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        switch (which) {
                            case 0:
                                Tasbeeh.reset(id);
                                break;
                            case 1:
                                numberDialog("الهدف الجديد", c.optInt("target"), new NumPick() {
                                    @Override
                                    public void onPick(int n) {
                                        Tasbeeh.setTarget(id, n);
                                    }
                                });
                                break;
                            case 2:
                                renameDialog(id, c.optString("name"));
                                break;
                            case 3:
                                Tasbeeh.setDown(id, !c.optBoolean("down"));
                                break;
                            case 4:
                                Tasbeeh.remove(id);
                                break;
                            default:
                                break;
                        }
                        showList();
                    }
                }).show();
    }

    private interface NumPick {
        void onPick(int n);
    }

    private void numberDialog(String title, int current, final NumPick cb) {
        final EditText in = new EditText(this);
        in.setInputType(InputType.TYPE_CLASS_NUMBER);
        in.setText(String.valueOf(current));
        in.setGravity(Gravity.CENTER);
        new ImgBuilder(this).setTitle(title).setView(in)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        try {
                            cb.onPick(Integer.parseInt(in.getText().toString().trim()));
                        } catch (Exception ignored) {
                        }
                    }
                })
                .setNegativeButton("إلغاء", null).show();
    }

    private void renameDialog(final String id, String current) {
        final EditText in = new EditText(this);
        in.setText(current);
        in.setTextDirection(View.TEXT_DIRECTION_RTL);
        new ImgBuilder(this).setTitle("إعادة التسمية").setView(in)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Tasbeeh.rename(id, in.getText().toString().trim());
                        showList();
                    }
                })
                .setNegativeButton("إلغاء", null).show();
    }

    private void createDialog() {
        final EditText name = new EditText(this);
        name.setHint("الذكر (مثل: سبحان الله وبحمده)");
        name.setTextDirection(View.TEXT_DIRECTION_RTL);
        final EditText target = new EditText(this);
        target.setHint("الهدف (مثل: 100)");
        target.setInputType(InputType.TYPE_CLASS_NUMBER);
        target.setGravity(Gravity.CENTER);
        LinearLayout box2 = new LinearLayout(this);
        box2.setOrientation(LinearLayout.VERTICAL);
        box2.addView(name);
        box2.addView(target);
        new ImgBuilder(this).setTitle("عداد جديد").setView(box2)
                .setPositiveButton("إنشاء", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        String n = name.getText().toString().trim();
                        if (n.length() == 0) {
                            return;
                        }
                        int t = 100;
                        try {
                            t = Integer.parseInt(target.getText().toString().trim());
                        } catch (Exception ignored) {
                        }
                        Tasbeeh.create(n, t);
                        showList();
                    }
                })
                .setNegativeButton("إلغاء", null).show();
    }

    // ------------------------------------------------------------- the counter

    private void showCounter(final String id) {
        openId = id;
        counter = Tasbeeh.find(id);
        if (counter == null) {
            showList();
            return;
        }
        sessionStart = System.currentTimeMillis();
        sessionTaps = 0;
        box.removeAllViews();

        TextView name = Ui.text(this, counter.optString("name"), 24f, Theme.text());
        name.setTypeface(Data.typeface());
        name.setGravity(Gravity.CENTER);
        name.setPadding(0, Ui.dp(this, 12), 0, 0);
        box.addView(name);

        // the tap area: ring + the big number in its center
        FrameLayout ringFrame = new FrameLayout(this);
        ring = new RingView(this);
        ring.setAccent(Theme.accent());
        ring.setStyle(Tasbeeh.style());
        int size = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 60);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(size, size);
        rlp.gravity = Gravity.CENTER_HORIZONTAL;
        ringFrame.addView(ring, rlp);

        LinearLayout center = new LinearLayout(this);
        center.setOrientation(LinearLayout.VERTICAL);
        center.setGravity(Gravity.CENTER);
        big = Ui.text(this, "0", 64f, Theme.accent());
        big.setTypeface(Data.typeface());
        big.setGravity(Gravity.CENTER);
        center.addView(big);
        meta = Ui.text(this, "", 15f, Theme.textDim());
        meta.setGravity(Gravity.CENTER);
        center.addView(meta);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        center.setLayoutParams(clp);
        ringFrame.addView(center);

        LinearLayout.LayoutParams rflp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, size);
        rflp.setMargins(0, Ui.dp(this, 14), 0, 0);
        box.addView(ringFrame, rflp);

        View.OnClickListener tap = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                tap(id);
            }
        };
        ringFrame.setOnClickListener(tap);
        center.setOnClickListener(tap);

        refreshCounter();

        // controls row: back, reset, style, feedback, fullscreen
        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setGravity(Gravity.CENTER);
        controls.setPadding(0, Ui.dp(this, 16), 0, 0);
        controls.addView(ctl("رجوع", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeCounter(id);
            }
        }));
        controls.addView(ctl("تصفير", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Tasbeeh.reset(id);
                counter = Tasbeeh.find(id);
                refreshCounter();
            }
        }));
        controls.addView(ctl("الشكل", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Tasbeeh.setStyle((Tasbeeh.style() + 1) % 3);
                ring.setStyle(Tasbeeh.style());
                refreshCounter();
            }
        }));
        controls.addView(ctl(feedbackLabel(), new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                feedbackDialog(id);
            }
        }));
        controls.addView(ctl("ملء الشاشة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fullscreen(id);
            }
        }));
        box.addView(controls);
    }

    private TextView ctl(String label, View.OnClickListener click) {
        TextView c = Ui.chip(this, label, Theme.withAlpha(Theme.accent(), 0x22));
        c.setTextColor(Theme.text());
        c.setTextSize(13f);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        c.setLayoutParams(lp);
        c.setOnClickListener(click);
        Theme.press(c);
        return c;
    }

    private String feedbackLabel() {
        if (Tasbeeh.vibrate() && Tasbeeh.sound()) {
            return "اهتزاز وصوت";
        }
        if (Tasbeeh.vibrate()) {
            return "اهتزاز";
        }
        if (Tasbeeh.sound()) {
            return "صوت";
        }
        return "صامت";
    }

    private void feedbackDialog(final String id) {
        String[] items = {"اهتزاز فقط", "صوت فقط", "اهتزاز وصوت", "بدون اهتزاز أو صوت"};
        new ImgBuilder(this).setTitle("تنبيه العد")
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Tasbeeh.setVibrate(which == 0 || which == 2);
                        Tasbeeh.setSound(which == 1 || which == 2);
                        showCounter(id);
                    }
                }).show();
    }

    private void tap(String id) {
        boolean[] done = {false};
        counter = Tasbeeh.tap(id, done);
        sessionTaps++;
        if (Tasbeeh.vibrate()) {
            try {
                Vibrator vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                if (vib != null) {
                    vib.vibrate(done[0] ? 120 : 25);
                }
            } catch (Throwable ignored) {
            }
        }
        if (Tasbeeh.sound()) {
            try {
                ToneGenerator tg = new ToneGenerator(AudioManager.STREAM_MUSIC, 40);
                tg.startTone(done[0] ? ToneGenerator.TONE_PROP_ACK : ToneGenerator.TONE_PROP_BEEP2, 60);
            } catch (Throwable ignored) {
            }
        }
        if (done[0]) {
            Toast.makeText(this, "أتممت الجولة " + counter.optInt("rounds"), Toast.LENGTH_SHORT).show();
        }
        refreshCounter();
    }

    private void refreshCounter() {
        if (counter == null) {
            return;
        }
        int count = counter.optInt("count");
        int target = Math.max(1, counter.optInt("target", 33));
        boolean down = counter.optBoolean("down");
        big.setText(String.valueOf(down ? count : count));
        float frac = down ? (float) (target - count) / target : (float) count / target;
        ring.setProgress(frac);
        meta.setText("الهدف " + target + "  ·  جولات " + counter.optInt("rounds")
                + (down ? "  ·  تنازلي" : ""));
    }

    private void fullscreen(final String id) {
        fullscreen = true;
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        FrameLayout root = new FrameLayout(this);
        Theme.apply(root);
        final JSONObject c = Tasbeeh.find(id);
        TextView name = Ui.text(this, c == null ? "" : c.optString("name"), 30f, Theme.accent());
        name.setTypeface(Data.typeface());
        name.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams nlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        nlp.gravity = Gravity.TOP;
        nlp.setMargins(0, Ui.dp(this, 80), 0, 0);
        root.addView(name, nlp);

        final TextView count = Ui.text(this, String.valueOf(c == null ? 0 : c.optInt("count")),
                120f, Theme.text());
        count.setTypeface(Data.typeface());
        count.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT);
        root.addView(count, clp);

        TextView hint = Ui.text(this, "المس الشاشة للعد  ·  اضغط مطولًا للخروج", 15f, Theme.textDim());
        hint.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams hlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        hlp.gravity = Gravity.BOTTOM;
        hlp.setMargins(0, 0, 0, Ui.dp(this, 60));
        root.addView(hint, hlp);

        root.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean[] done = {false};
                JSONObject after = Tasbeeh.tap(id, done);
                sessionTaps++;
                count.setText(String.valueOf(after == null ? 0 : after.optInt("count")));
                if (Tasbeeh.vibrate()) {
                    try {
                        Vibrator vib = (Vibrator) getSystemService(VIBRATOR_SERVICE);
                        if (vib != null) {
                            vib.vibrate(done[0] ? 120 : 25);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
        root.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                fullscreen = false;
                getWindow().getDecorView().setSystemUiVisibility(0);
                build();
                showCounter(id);
                return true;
            }
        });
        setContentView(root);
        StarFab.attach(this, root);
    }

    private void closeCounter(String id) {
        if (sessionTaps > 0) {
            JSONObject c = Tasbeeh.find(id);
            Tasbeeh.logSession(c == null ? "" : c.optString("name"), sessionTaps,
                    System.currentTimeMillis() - sessionStart);
        }
        openId = null;
        showList();
    }

    @Override
    public void onBackPressed() {
        if (fullscreen) {
            return; // long-press exits the fullscreen misbaha
        }
        if (openId != null) {
            closeCounter(openId);
            return;
        }
        super.onBackPressed();
    }

    // ------------------------------------------------------------- stats

    private void statsDialog() {
        StringBuilder b = new StringBuilder();
        b.append("اليوم: ").append(Tasbeeh.today()).append("\n");
        b.append("آخر ٧ أيام: ").append(Tasbeeh.lastDays(7)).append("\n");
        b.append("آخر ٣٠ يومًا: ").append(Tasbeeh.lastDays(30)).append("\n");
        b.append("الإجمالي: ").append(Tasbeeh.grandTotal()).append("\n\nالجلسات الأخيرة:\n");
        JSONArray sessions = Tasbeeh.sessions();
        SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm", Locale.US);
        for (int i = sessions.length() - 1; i >= 0 && i >= sessions.length() - 10; i--) {
            JSONObject s = sessions.optJSONObject(i);
            if (s == null) {
                continue;
            }
            b.append("• ").append(s.optString("name")).append(": ").append(s.optInt("taps"))
                    .append("  (").append(fmt.format(new Date(s.optLong("at")))).append(")\n");
        }
        new ImgBuilder(this).setTitle("إحصائيات التسبيح")
                .setMessage(b.toString())
                .setPositiveButton("تصدير", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        Intent send = new Intent(Intent.ACTION_SEND);
                        send.setType("text/plain");
                        send.putExtra(Intent.EXTRA_TEXT, Tasbeeh.exportStats());
                        startActivity(Intent.createChooser(send, "تصدير إحصائيات التسبيح"));
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }
}
