package com.fathyoman.awrad;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

/**
 * "ختام الصلاة": tappable counter cards shown after a prayer. Order and texts come from
 * res/raw/postsalah.txt (cut from the app's own adhkar data); Qur'an cards are read from
 * the app's Qur'an text by surah:ayah reference. A card disappears when its count is done,
 * then a closing card follows. All drawing is code (gradients, strokes), no images.
 */
public class PostPrayerActivity extends Activity {
    private static int BG1 = 0xFF04201B, BG2 = 0xFF062A24, EM1 = 0xFF0F5132, EM2 = 0xFF0B3D2E;
    private static int GOLD = 0xFFE0B84A, CREAM = 0xFFF5F0E1, ONGOLD = 0xFF0B3D2E;

    private LinearLayout col;
    private final List<View> cards = new ArrayList<View>();
    private int remaining;
    private final List<String> closing = new ArrayList<String>();

    private int dp(float v) {
        return Ui.dp(this, v);
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        BG1 = Skin.c(0xFF04201B); BG2 = Skin.c(0xFF062A24); EM1 = Skin.c(0xFF0F5132); EM2 = Skin.c(0xFF0B3D2E);
        GOLD = Skin.c(0xFFE0B84A); CREAM = Skin.c(0xFFF5F0E1); ONGOLD = Skin.c(0xFF14100A);
        try {
            Data.init(this);
            Quran.init(getApplicationContext());
        } catch (Throwable ignored) {
        }
        Window w = getWindow();
        w.setStatusBarColor(BG1);
        w.setNavigationBarColor(BG1);
        ScrollView sv = new ScrollView(this);
        android.graphics.drawable.Drawable skBg = Skin.bg(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{BG2, BG1});
        sv.setBackground(skBg != null ? skBg : bg);
        sv.setFillViewport(true);
        col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setPadding(dp(16), dp(28), dp(16), dp(32));
        sv.addView(col, new ViewGroup.LayoutParams(-1, -2));
        setContentView(sv);

        int k = getIntent().getIntExtra("k", -1);
        String name = k >= 0 && k < 5 ? PrayerAlerts.NAMES[k] : "";
        TextView t = label("ختام الصلاة", 26, GOLD, true);
        col.addView(t, lp(0, 4));
        if (name.length() > 0) {
            col.addView(label("بعد صلاة " + name, 15, CREAM, false), lp(0, 4));
        }
        View rule = new View(this);
        GradientDrawable rg = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                new int[]{0x00E0B84A, GOLD, 0x00E0B84A});
        rule.setBackground(rg);
        LinearLayout.LayoutParams rl = new LinearLayout.LayoutParams(-1, dp(1));
        rl.setMargins(dp(40), dp(10), dp(40), dp(16));
        col.addView(rule, rl);

        loadCards();
        remaining = cards.size();
        if (remaining == 0) {
            showClosing();
        }
    }

    private LinearLayout.LayoutParams lp(int top, int bottom) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.setMargins(0, dp(top), 0, dp(bottom));
        return p;
    }

    private TextView label(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.35f);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }


    private TextView labelBtn(String s, float sp, int color, boolean bold) {
        TextView t = new ImgText(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER);
        t.setLineSpacing(0, 1.35f);
        if (bold) {
            t.setTypeface(Typeface.DEFAULT_BOLD);
        }
        return t;
    }

    private GradientDrawable cardBg() {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{EM1, EM2});
        d.setCornerRadius(dp(22));
        d.setStroke(dp(1), 0x99E0B84A);
        return d;
    }

    private void loadCards() {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(
                    getResources().openRawResource(R.raw.postsalah), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\\|", 3);
                if (p.length < 3) {
                    continue;
                }
                if (p[0].equals("Z")) {
                    closing.add(p[2]);
                    continue;
                }
                String text = p[2];
                if (p[0].equals("Q")) {
                    text = quranText(p[2]);
                }
                if (text.length() == 0) {
                    continue;
                }
                addCard(text, p[0].equals("Q"), Math.max(1, Integer.parseInt(p[1])));
            }
            r.close();
        } catch (Throwable e) {
            Data.log("postsalah load: " + e);
        }
    }

    /** "s:a" or "s:a-b" read from the app's Qur'an text. */
    private String quranText(String ref) {
        try {
            String[] sa = ref.split(":");
            int s = Integer.parseInt(sa[0]);
            String[] ab = sa[1].split("-");
            int a = Integer.parseInt(ab[0]);
            int z = ab.length > 1 ? Integer.parseInt(ab[1]) : a;
            StringBuilder sb = new StringBuilder();
            for (int i = a; i <= z; i++) {
                String t = Quran.ayah(s, i);
                if (t.length() == 0) {
                    return "";
                }
                if (sb.length() > 0) {
                    sb.append(' ');
                }
                sb.append(t);
            }
            return "﴿" + sb + "﴾";
        } catch (Throwable e) {
            return "";
        }
    }

    private void addCard(String text, boolean quran, final int target) {
        final LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(cardBg());
        card.setPadding(dp(18), dp(18), dp(18), dp(14));
        card.setElevation(dp(4));
        TextView t = label(text, quran ? 20 : 24, CREAM, false);
        t.setTypeface(Data.typeface());
        card.addView(t, lp(0, 10));
        final TextView badge = label(badgeText(0, target), 16, ONGOLD, true);
        GradientDrawable bd = new GradientDrawable();
        bd.setColor(GOLD);
        bd.setCornerRadius(dp(20));
        badge.setBackground(bd);
        badge.setPadding(dp(18), dp(6), dp(18), dp(6));
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(badge, bl);
        final int[] n = {0};
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                n[0]++;
                badge.setText(badgeText(n[0], target));
                if (n[0] >= target) {
                    card.setOnClickListener(null);
                    card.animate().alpha(0f).scaleY(0.6f).setDuration(260).withEndAction(new Runnable() {
                        @Override
                        public void run() {
                            col.removeView(card);
                            remaining--;
                            if (remaining <= 0) {
                                showClosing();
                            }
                        }
                    }).start();
                }
            }
        });
        col.addView(card, lp(0, 12));
        cards.add(card);
    }

    private String badgeText(int n, int target) {
        return target == 1 ? "اضغط عند الانتهاء"
                : AwWidgets.ar2(String.valueOf(n)) + " / " + AwWidgets.ar2(String.valueOf(target));
    }

    private void showClosing() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Skin.c(0xFF14634A), EM2});
        d.setCornerRadius(dp(22));
        d.setStroke(dp(2), GOLD);
        card.setBackground(d);
        card.setPadding(dp(18), dp(20), dp(18), dp(18));
        for (String s : closing) {
            TextView t = label(s, 22, CREAM, false);
            t.setTypeface(Data.typeface());
            card.addView(t, lp(0, 12));
        }
        card.addView(label("ادعُ الآن فإنه وقت إجابة", 20, GOLD, true), lp(6, 14));
        TextView done = labelBtn("تم", 18, ONGOLD, true);
        GradientDrawable bd = new GradientDrawable();
        bd.setColor(GOLD);
        bd.setCornerRadius(dp(24));
        done.setBackground(bd);
        done.setPadding(dp(30), dp(10), dp(30), dp(10));
        done.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(-2, -2);
        bl.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(done, bl);
        card.setAlpha(0f);
        col.addView(card, lp(0, 12));
        card.animate().alpha(1f).setDuration(350).start();
    }
}
