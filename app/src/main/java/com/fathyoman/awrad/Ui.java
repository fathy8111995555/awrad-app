package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small view helpers shared by the screens. */
public final class Ui {

    public static int GOLD = 0xFFE0B84A;
    public static final int EMERALD = 0xFF2FBF8F;
    public static int BG = 0xFF050D18;
    public static int BG_DARK = Skin.c(0xFF03070D);
    public static int CARD = Skin.c(0xFF101E30);
    public static int TEXT_LIGHT = Skin.c(0xFFF5F0E1);
    public static int TEXT_DIM = Skin.c(0xFF8FA6BD);

    /** Re-maps the shared colours to the active look (called when it changes). */
    public static void refresh() {
        BG_DARK = Skin.c(0xFF03070D);
        CARD = Skin.c(0xFF101E30);
        TEXT_LIGHT = Skin.c(0xFFF5F0E1);
        TEXT_DIM = Skin.c(0xFF8FA6BD);
        GOLD = Skin.c(0xFFE0B84A);
        BG = Skin.c(0xFF050D18);
    }

    private Ui() {
    }

    public static int dp(Context c, float v) {
        return (int) (TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()) * AwradApp.viewChromeScale(c));
    }

    /** Raw dp with no chrome scale (spacing that must keep clearance, e.g. around the floating star). */
    public static int rdp(Context c, float v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics());
    }

    /** Glass card: deep translucent navy gradient, fine gold edge, soft corner glow. */
    public static GradientDrawable card(Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Skin.c(0xF2162B45), Skin.c(0xF20B1728)});
        d.setCornerRadius(Skin.classic() ? dp(c, 20) : Skin.radius(c));
        d.setStroke(Skin.classic() ? dp(c, 1) : Skin.strokeW(c), Skin.edge(Skin.c(0x45E0B84A)));
        return d;
    }

    /** Light readable card (live preview): paper tone, gold rim, dark text. */
    public static GradientDrawable paperCard(Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Skin.c(0xFFFAF5E6), Skin.c(0xFFF0E7CF)});
        d.setCornerRadius(dp(c, 20));
        d.setStroke(dp(c, 1), Skin.c(0x99E0B84A));
        return d;
    }

    public static GradientDrawable pill(Context c, int color) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, 24));
        return d;
    }

    public static GradientDrawable gradient() {
        return new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Skin.c(0xFF081628), Skin.c(0xFF050D18), Skin.c(0xFF04120E)});
    }

    public static TextView text(Context c, String s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp * AwradApp.viewTextScale(c));
        t.setTextColor(color);
        return t;
    }

    public static TextView textImg(Context c, String s, float sp, int color) {
        TextView t = new ImgText(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        return t;
    }

    public static TextView title(Context c, String s) {
        TextView t = text(c, s, 22f, TEXT_LIGHT);
        t.setTypeface(Data.typeface());
        t.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        return t;
    }

    public static ImageView icon(Context c, int res, int dpSize) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(c, dpSize), dp(c, dpSize));
        v.setLayoutParams(lp);
        return v;
    }

    /** A settings-style row: icon + label + optional chevron, on a rounded card. */
    public static LinearLayout row(Activity a, int iconRes, String label, View.OnClickListener click) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);
        box.setBackground(card(a));
        int pad = dp(a, 16);
        box.setPadding(pad, pad, pad, pad);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        box.addView(icon(a, iconRes, 24));
        TextView t = text(a, label, 17f, TEXT_LIGHT);
        t.setTypeface(Data.typeface());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(a, 14), 0, dp(a, 14), 0);
        box.addView(t, lp);

        TextView arrow = text(a, "‹", 22f, GOLD);
        box.addView(arrow);

        if (click != null) {
            box.setOnClickListener(click);
        }
        LinearLayout.LayoutParams outer = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        outer.setMargins(0, dp(a, 6), 0, dp(a, 6));
        box.setLayoutParams(outer);
        return box;
    }

    public static TextView chip(Activity a, String label, int color) {
        ImgText t = new ImgText(a);
        t.setText(label);
        t.setTextSize(15f);
        t.setTextColor(Color.WHITE);
        t.setContentDescription(label);
        t.setTypeface(Data.typeface());
        t.setGravity(Gravity.CENTER);
        t.setBackground(pill(a, color));
        t.setPadding(dp(a, 14), dp(a, 8), dp(a, 14), dp(a, 8));
        return t;
    }
}
