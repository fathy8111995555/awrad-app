package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/**
 * App-wide visual identity (feature-list section 14). Four shipped themes -
 * navy-gold (the original look), green-gold, black-gold and classic white -
 * plus an admin-set custom accent colour. Every new screen reads its palette
 * from here; older screens keep their hand-tuned colours but share the accent.
 */
public final class Theme {

    public static final String NAVY = "navy";
    public static final String GREEN = "green";
    public static final String BLACK = "black";
    public static final String WHITE = "white";

    public static final String[] KEYS = {NAVY, GREEN, BLACK, WHITE};
    public static final String[] NAMES = {"كحلي وذهبي", "أخضر وذهبي", "أسود وذهبي", "أبيض كلاسيكي"};

    private static Context ctx;

    private Theme() {
    }

    public static void init(Context c) {
        if (c != null) {
            ctx = c.getApplicationContext();
            Skin.init(c);
        }
    }

    private static SharedPreferences prefs() {
        return ctx.getSharedPreferences("awrad_theme", Context.MODE_PRIVATE);
    }

    public static String current() {
        return NAVY; // the old four colour themes are retired; looks live in Skin
    }

    public static void set(String key) {
        prefs().edit().putString("theme", key).apply();
    }

    public static String currentName() {
        String cur = current();
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(cur)) {
                return NAMES[i];
            }
        }
        return NAMES[0];
    }

    // ------------------------------------------------------------- palette

    public static boolean dark() {
        if (!Skin.classic()) {
            return Skin.dark();
        }
        return !WHITE.equals(current());
    }

    /** Screen background, top colour. */
    public static int bgTop() {
        if (!Skin.classic()) {
            return Skin.bgTop(0);
        }
        switch (current()) {
            case GREEN:  return 0xFF04180F;
            case BLACK:  return 0xFF070707;
            case WHITE:  return 0xFFF7F2E4;
            default:     return 0xFF081628;
        }
    }

    public static int bgBottom() {
        if (!Skin.classic()) {
            return Skin.bgBottom(0);
        }
        switch (current()) {
            case GREEN:  return 0xFF02100A;
            case BLACK:  return 0xFF000000;
            case WHITE:  return 0xFFEDE4CC;
            default:     return 0xFF04120E;
        }
    }

    public static int cardTop() {
        if (!Skin.classic()) {
            return Skin.cardTop(0);
        }
        switch (current()) {
            case GREEN:  return 0xF2103A24;
            case BLACK:  return 0xF2191919;
            case WHITE:  return 0xF2FFFDF6;
            default:     return 0xF2162B45;
        }
    }

    public static int cardBottom() {
        if (!Skin.classic()) {
            return Skin.cardBottom(0);
        }
        switch (current()) {
            case GREEN:  return 0xF2072415;
            case BLACK:  return 0xF20E0E0E;
            case WHITE:  return 0xF2F4ECD8;
            default:     return 0xF20B1728;
        }
    }

    public static int text() {
        if (!Skin.classic()) {
            return Skin.text(0);
        }
        return WHITE.equals(current()) ? 0xFF2A2118 : 0xFFF5F0E1;
    }

    public static int textDim() {
        if (!Skin.classic()) {
            return Skin.dim(0);
        }
        return WHITE.equals(current()) ? 0xFF7A6A52 : 0xFF8FA6BD;
    }

    /** The accent: admin custom colour first, theme gold otherwise. */
    public static int accent() {
        if (!Skin.classic()) {
            return Skin.accent(0);
        }
        int custom = prefs().getInt("accent", 0);
        if (custom != 0) {
            return custom;
        }
        return GOLD;
    }

    public static final int GOLD = 0xFFE0B84A;

    public static boolean hasCustomAccent() {
        return prefs().getInt("accent", 0) != 0;
    }

    public static void setCustomAccent(int argb) {
        prefs().edit().putInt("accent", argb).apply();
    }

    public static void clearCustomAccent() {
        prefs().edit().remove("accent").apply();
    }

    // ------------------------------------------------------------- helpers

    /** Screen background gradient in the current theme. */
    public static GradientDrawable background() {
        if (!Skin.classic() && ctx != null) {
            return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{bgTop(), bgBottom()});
        }
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{bgTop(), bgBottom()});
    }

    /** Glass card in the current theme, with the accent edge. */
    public static GradientDrawable card(Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{cardTop(), cardBottom()});
        d.setCornerRadius(Skin.classic() ? Ui.dp(c, 20) : Skin.radius(c));
        d.setStroke(Skin.classic() ? Ui.dp(c, 1) : Skin.strokeW(c), Skin.classic() ? withAlpha(accent(), 0x45) : Skin.edge(0));
        return d;
    }

    /** Gold-framed card (stronger accent rim) for highlighted widgets. */
    public static GradientDrawable goldFrame(Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{cardTop(), cardBottom()});
        d.setCornerRadius(Skin.classic() ? Ui.dp(c, 18) : Skin.radius(c));
        d.setStroke(Ui.dp(c, 2), withAlpha(accent(), 0xB0));
        return d;
    }

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    /** Applies the themed background to a screen root. */
    public static void apply(View root) {
        android.graphics.drawable.Drawable sk = Skin.bg(root.getContext());
        root.setBackground(sk != null ? sk : background());
    }

    /** Press feedback: quick shrink and release (section 14, press effects). */
    public static void press(View v) {
        if (v == null) {
            return;
        }
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, android.view.MotionEvent e) {
                switch (e.getAction()) {
                    case android.view.MotionEvent.ACTION_DOWN:
                        view.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
                        view.setAlpha(0.85f);
                        break;
                    case android.view.MotionEvent.ACTION_UP:
                    case android.view.MotionEvent.ACTION_CANCEL:
                        view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                        view.setAlpha(1f);
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }

    /** Soft fade/slide transition when opening a screen. */
    public static void enter(Activity a) {
        try {
            a.overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        } catch (Throwable ignored) {
        }
    }

    public static void enterSlide(Activity a) {
        try {
            a.overridePendingTransition(R.anim.slide_in, R.anim.slide_out);
        } catch (Throwable ignored) {
        }
    }
}
