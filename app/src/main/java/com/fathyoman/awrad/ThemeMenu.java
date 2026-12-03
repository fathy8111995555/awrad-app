package com.fathyoman.awrad;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.RippleDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Side-menu look of the five designed themes (royal emerald, cosmic night, manuscript, marble,
 * zellige): pill rows with a number, header art, bottom buttons. Every size is in dp and the rows
 * keep a 48dp+ tap target, so it fits any screen and font scale. Does nothing in older looks.
 */
final class ThemeMenu {
    private ThemeMenu() {
    }

    static boolean on() {
        return Skin.rich() > 0;
    }

    static View header(Context c) {
        return new ThemeArt.Head(c, Skin.rich());
    }

    /** Extra side space so rows clear the frame drawn by the manuscript and zellige looks. */
    static int frameInset(Context c) {
        int l = Skin.rich();
        return (l == 3 || l == 5) ? Ui.dp(c, 12) : 0;
    }

    private static float dp(Context c, float v) {
        return Ui.dp(c, v);
    }

    private static GradientDrawable rr(Context c, int fill, float radiusDp, float strokeDp, int stroke) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(c, radiusDp));
        if (strokeDp > 0) {
            g.setStroke(Math.max(1, Math.round(dp(c, strokeDp))), stroke);
        }
        return g;
    }

    private static GradientDrawable grad(Context c, GradientDrawable.Orientation o, int a, int b, float radiusDp) {
        GradientDrawable g = new GradientDrawable(o, new int[]{a, b});
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    // ---------------------------------------------------------- drawables

    /** Hairline with a small diamond in the middle (manuscript rows). */
    static final class HairDrawable extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float u;

        HairDrawable(float unit) {
            u = unit;
        }

        @Override
        public void draw(Canvas cv) {
            RectF b = new RectF(getBounds());
            float y = b.bottom - u * 3f, cx = b.centerX();
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(Math.max(1f, u * 0.8f));
            p.setColor(0xFFC9A24B);
            cv.drawLine(b.left + u * 4, y, cx - u * 9, y, p);
            cv.drawLine(cx + u * 9, y, b.right - u * 4, y, p);
            android.graphics.Path d = new android.graphics.Path();
            d.moveTo(cx, y - u * 4.5f);
            d.lineTo(cx + u * 5.5f, y);
            d.lineTo(cx, y + u * 4.5f);
            d.lineTo(cx - u * 5.5f, y);
            d.close();
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFC9A24B);
            cv.drawPath(d, p);
            p.setColor(0xFFF1E4C4);
            cv.drawCircle(cx, y, u * 1.2f, p);
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Tiny emerald dot on the icon corner (marble rows). */
    static final class DotDrawable extends Drawable {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float u;

        DotDrawable(float unit) {
            u = unit;
        }

        @Override
        public void draw(Canvas cv) {
            RectF b = new RectF(getBounds());
            float x = b.right - u * 3f, y = b.bottom - u * 3f;
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFFFFF);
            cv.drawCircle(x, y, u * 4.2f, p);
            p.setColor(0xFF1E9B5A);
            cv.drawCircle(x, y, u * 3.2f, p);
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.TRANSLUCENT;
        }
    }

    /** Red wax seal (manuscript bottom corner). */
    static final class Seal extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        Seal(Context c) {
            super(c);
        }

        @Override
        protected void onDraw(Canvas cv) {
            float w = getWidth(), h = getHeight(), r = Math.min(w, h) / 2f - 1;
            float cx = w / 2f, cy = h / 2f;
            p.setStyle(Paint.Style.FILL);
            p.setShader(new RadialGradient(cx - r * 0.3f, cy - r * 0.3f, r * 1.3f, 0xFFD9503C, 0xFF7A1F18, Shader.TileMode.CLAMP));
            cv.drawCircle(cx, cy, r, p);
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(r * 0.07f);
            p.setColor(0x88F2A090);
            cv.drawCircle(cx, cy, r * 0.78f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x88F2A090);
            ThemeArt.star8(cv, cx, cy, r * 0.5f, p);
        }
    }

    // -------------------------------------------------------------- rows

    static void styleRow(Context c, LinearLayout row, int pos, float rs, int kind) {
        int look = Skin.rich();
        TextView t = (TextView) row.findViewWithTag("t");
        ImageView ic = (ImageView) row.findViewWithTag("i");
        View old = row.findViewWithTag("n");
        if (old != null) {
            row.removeView(old);
        }
        float u = dp(c, 1);
        Drawable bg;
        int rowH = 58;
        int labelColor = Skin.text(0xFFF5F0E1);
        int icTint = Skin.accent(0xFFD9B45A);
        Drawable icBg = null;
        int icPad = 7;
        boolean showIc = true;
        int gravityLabel = Gravity.CENTER_VERTICAL | Gravity.START;
        int nPos = 0; // child index of the number
        final TextView n = new TextView(c);
        n.setTag("n");
        n.setText(String.valueOf(pos + 1));
        n.setGravity(Gravity.CENTER);
        n.setTypeface(Typeface.DEFAULT_BOLD);
        int nSize = Math.round(30 * rs);
        int nTextColor;
        Drawable nBg = null;
        float nSp = 14f;
        switch (look) {
            case 1:
                bg = grad(c, GradientDrawable.Orientation.TOP_BOTTOM, 0xFF0A3025, 0xFF0D3B2D, 30);
                ((GradientDrawable) bg).setStroke(Math.round(dp(c, 1.5f)), 0xFFD9B45A);
                labelColor = 0xFFF6EBCB;
                icTint = 0xFFD9B45A;
                icBg = rr(c, 0x00000000, 10, 1f, 0xFFD9B45A);
                gravityLabel = Gravity.CENTER;
                nTextColor = 0xFFF6EBCB;
                nSp = 17f;
                nPos = 2;
                break;
            case 2:
                bg = rr(c, 0x1FFFFFFF, 14, 1f, 0x73FFDC96);
                rowH = 56;
                labelColor = 0xFFFFFFFF;
                icTint = 0xFFCDB06A;
                nTextColor = 0xFF2A1F08;
                nBg = rr(c, 0xFFD9B35A, 15, 0, 0);
                ((GradientDrawable) nBg).setShape(GradientDrawable.OVAL);
                break;
            case 3:
                bg = new HairDrawable(u);
                rowH = 56;
                labelColor = 0xFF2B1B10;
                showIc = false;
                gravityLabel = Gravity.CENTER;
                nTextColor = 0xFF2B1B10;
                nSp = 17f;
                break;
            case 4:
                bg = rr(c, 0xFFFFFDF8, 14, 0.7f, 0x44C9A456);
                labelColor = 0xFF1A1A1A;
                icTint = 0xFFB08A38;
                icBg = new DotDrawable(u);
                nTextColor = 0xFF5A4410;
                nBg = rr(c, 0x00000000, 15, 1.2f, 0xFFC9A456);
                ((GradientDrawable) nBg).setShape(GradientDrawable.OVAL);
                break;
            default:
                GradientDrawable outer = rr(c, 0xFFF3E4C2, 12, 2f, 0xFF8A5A35);
                GradientDrawable inner = grad(c, GradientDrawable.Orientation.TOP_BOTTOM, 0xFFD98F68, 0xFFBD6A45, 8);
                inner.setStroke(Math.round(dp(c, 1f)), 0xFFF2D9A6);
                LayerDrawable ld = new LayerDrawable(new Drawable[]{outer, inner});
                int ins = Math.round(dp(c, 5));
                ld.setLayerInset(1, ins, ins, ins, ins);
                bg = ld;
                rowH = 60;
                labelColor = 0xFF3A2414;
                icTint = 0xFF6B4226;
                icBg = rr(c, 0xFFF3E4C2, 8, 1f, 0xFF8A5A35);
                gravityLabel = Gravity.CENTER;
                nTextColor = 0xFF3A2414;
                nBg = grad(c, GradientDrawable.Orientation.TL_BR, 0xFFF3D77A, 0xFFC99A2E, 16);
                ((GradientDrawable) nBg).setShape(GradientDrawable.OVAL);
                ((GradientDrawable) nBg).setStroke(Math.round(dp(c, 1f)), 0xFF8A5A35);
                break;
        }
        n.setTextColor(nTextColor);
        n.setTextSize(nSp);
        if (nBg != null) {
            n.setBackground(nBg);
        }
        LinearLayout.LayoutParams nlp;
        if (look == 1 || look == 3) {
            nlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            nlp.setMargins(Math.round(dp(c, 6)), 0, Math.round(dp(c, 6)), 0);
            n.setMinWidth(Math.round(dp(c, 24)));
        } else {
            nlp = new LinearLayout.LayoutParams(Math.round(dp(c, look == 5 ? 34 : 30)), Math.round(dp(c, look == 5 ? 34 : 30)));
            nlp.setMargins(Math.round(dp(c, 2)), 0, Math.round(dp(c, 8)), 0);
        }
        row.addView(n, Math.min(nPos, row.getChildCount()), nlp);

        t.setTextColor(labelColor);
        if (kind != 2) {
            t.setTextSize(17f * rs);
            t.setGravity(gravityLabel);
        }
        t.setShadowLayer(0, 0, 0, 0);
        ic.setColorFilter(icTint);
        int pad = Math.round(dp(c, icPad));
        if (icBg != null) {
            ic.setBackground(icBg);
            ic.setPadding(pad, pad, pad, pad);
        } else {
            ic.setBackground(null);
            ic.setPadding(pad, pad, pad, pad);
        }
        ic.setVisibility(showIc ? View.VISIBLE : View.GONE);
        LinearLayout.LayoutParams ilp = (LinearLayout.LayoutParams) ic.getLayoutParams();
        ilp.width = Math.round(dp(c, 36 * rs));
        ilp.height = Math.round(dp(c, 36 * rs));
        ilp.setMargins(0, 0, 0, 0);
        ic.setLayoutParams(ilp);
        row.setPadding(Math.round(dp(c, 14)), 0, Math.round(dp(c, 12)), 0);
        int ripple = Skin.dark() ? 0x33FFFFFF : 0x22000000;
        row.setBackground(new RippleDrawable(ColorStateList.valueOf(ripple), bg, null));
        if (look == 4 && android.os.Build.VERSION.SDK_INT >= 21) {
            row.setElevation(dp(c, 2.5f));
        } else if (android.os.Build.VERSION.SDK_INT >= 21) {
            row.setElevation(0);
        }
        FrameLayout.LayoutParams rp = (FrameLayout.LayoutParams) row.getLayoutParams();
        rp.height = Math.round(dp(c, rowH * rs));
        row.setLayoutParams(rp);
        android.view.ViewParent cp = row.getParent();
        if (cp instanceof ViewGroup) {
            ((ViewGroup) cp).setClipChildren(false);
            ((ViewGroup) cp).setLayoutParams(new android.widget.AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, Math.round(dp(c, (rowH + 12) * rs))));
        }
    }

    // ------------------------------------------------------------ bottom

    private static void tintButton(LinearLayout b, int tint, int text) {
        for (int i = 0; i < b.getChildCount(); i++) {
            View v = b.getChildAt(i);
            if (v instanceof ImageView) {
                ((ImageView) v).setColorFilter(tint);
            } else if (v instanceof TextView) {
                ((TextView) v).setTextColor(text);
            }
        }
    }

    private static void button(Context c, LinearLayout b, Drawable bg, int tint, int text, boolean vertical, int heightDp, boolean noMargin) {
        b.setBackground(bg);
        tintButton(b, tint, text);
        b.setOrientation(vertical ? LinearLayout.VERTICAL : LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        for (int i = 0; i < b.getChildCount(); i++) {
            View v = b.getChildAt(i);
            ViewGroup.LayoutParams lp = v.getLayoutParams();
            if (lp instanceof LinearLayout.LayoutParams) {
                LinearLayout.LayoutParams l = (LinearLayout.LayoutParams) lp;
                if (v instanceof TextView) {
                    l.setMargins(vertical ? 0 : Math.round(dp(c, 8)), vertical ? Math.round(dp(c, 3)) : 0, 0, 0);
                }
                if (v instanceof ImageView) {
                    l.width = Math.round(dp(c, vertical ? 24 : 20));
                    l.height = Math.round(dp(c, vertical ? 24 : 20));
                }
                v.setLayoutParams(l);
            }
        }
        LinearLayout.LayoutParams bl = (LinearLayout.LayoutParams) b.getLayoutParams();
        bl.height = Math.round(dp(c, heightDp));
        if (noMargin) {
            bl.setMargins(0, 0, 0, 0);
        }
        b.setLayoutParams(bl);
    }

    private static void panel(Context c, LinearLayout personal, Drawable bg, int dividerColor) {
        personal.setBackground(bg);
        int p = Math.round(dp(c, 6));
        personal.setPadding(p, p / 2, p, p / 2);
        if (dividerColor != 0) {
            GradientDrawable d = new GradientDrawable();
            d.setColor(dividerColor);
            d.setSize(Math.max(1, Math.round(dp(c, 1))), Math.round(dp(c, 36)));
            personal.setDividerDrawable(d);
            personal.setShowDividers(LinearLayout.SHOW_DIVIDER_MIDDLE);
        }
    }

    static void styleBottom(Context c, LinearLayout personal, LinearLayout nb, LinearLayout srch, LinearLayout st,
                            LinearLayout dlAll, ImageView dlIc, TextView dlTx, View hair) {
        int look = Skin.rich();
        LinearLayout[] bs = {nb, srch, st};
        GradientDrawable.Orientation LR = GradientDrawable.Orientation.LEFT_RIGHT;
        switch (look) {
            case 1:
                hair.setBackgroundColor(0x88D9B45A);
                for (LinearLayout b : bs) {
                    button(c, b, rr(c, 0x00000000, 26, 1f, 0xFFD9B45A), 0xFFD9B45A, 0xFFD9B45A, false, 50, false);
                }
                dlAll.setBackground(grad(c, LR, 0xFF14756B, 0xFF0F5D56, 12));
                dlIc.setColorFilter(0xFFE6C877);
                dlTx.setTextColor(0xFFF6EBCB);
                break;
            case 2:
                hair.setBackgroundColor(0x00000000);
                panel(c, personal, rr(c, 0x1FFFFFFF, 14, 1f, 0x73FFDC96), 0x55FFDC96);
                for (LinearLayout b : bs) {
                    button(c, b, null, 0xFFD9B35A, 0xFFFFFFFF, true, 64, true);
                }
                dlAll.setBackground(grad(c, LR, 0xFFE9C776, 0xFFB88A3A, 28));
                dlIc.setColorFilter(0xFF3A2410);
                dlTx.setTextColor(0xFF3A2410);
                break;
            case 3:
                hair.setBackgroundColor(0x00000000);
                for (LinearLayout b : bs) {
                    button(c, b, null, 0xFF5A3A20, 0xFF3A2410, true, 62, true);
                }
                GradientDrawable g3 = grad(c, LR, 0xFFEBD07F, 0xFFC9A24B, 28);
                g3.setStroke(Math.round(dp(c, 1f)), 0xFF9A7418);
                dlAll.setBackground(g3);
                dlIc.setColorFilter(0xFF3A2410);
                dlTx.setTextColor(0xFF3A2410);
                break;
            case 4:
                hair.setBackgroundColor(0x00000000);
                panel(c, personal, rr(c, 0xB8FFFFFF, 14, 1f, 0x55C9A456), 0x44C9A456);
                for (LinearLayout b : bs) {
                    button(c, b, null, 0xFFB08A38, 0xFF1A1A1A, true, 64, true);
                }
                dlAll.setBackground(grad(c, LR, 0xFFC9A456, 0xFFA57D2F, 12));
                dlIc.setColorFilter(0xFFFFFFFF);
                dlTx.setTextColor(0xFFFFFFFF);
                break;
            default:
                hair.setBackgroundColor(0x00000000);
                panel(c, personal, rr(c, 0xFF14707C, 8, 1.5f, 0xFFE8C35E), 0);
                for (LinearLayout b : bs) {
                    button(c, b, null, 0xFFE8C35E, 0xFFE8C35E, false, 52, true);
                }
                GradientDrawable g5 = grad(c, LR, 0xFFF0D27A, 0xFFC99A2E, 26);
                g5.setStroke(Math.round(dp(c, 2f)), 0xFF8A5A35);
                dlAll.setBackground(g5);
                dlIc.setColorFilter(0xFF3A2414);
                dlTx.setTextColor(0xFF3A2414);
                break;
        }
    }
}
