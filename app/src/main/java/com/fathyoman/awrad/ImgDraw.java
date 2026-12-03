package com.fathyoman.awrad;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.TextView;

/**
 * Shared drawing for ImgText and ImgBtn (Fathy 46259739, 46261797): the label of every button
 * is rendered once to a cached bitmap at a size in dp that ignores the system font scale and
 * the layout wraps inside the button, so a button looks the same on every phone and never
 * clips. Callers keep using the normal TextView API (setText, setTextColor, setTextSize).
 */
final class ImgDraw {
    private ImgDraw() {
    }

    /** Per-view state. */
    static final class St {
        float sizePx = -1;
        Bitmap cache;
        String key = "";
        StaticLayout layout;
        int layoutW = -1;
    }

    static void setSize(TextView v, St s, int unit, float size) {
        float d = v.getResources().getDisplayMetrics().density;
        if (unit == TypedValue.COMPLEX_UNIT_SP || unit == TypedValue.COMPLEX_UNIT_DIP) {
            s.sizePx = size * d;
        } else {
            s.sizePx = TypedValue.applyDimension(unit, size, v.getResources().getDisplayMetrics());
        }
        s.key = "";
        s.layout = null;
    }

    private static StaticLayout layout(TextView v, St s, int width) {
        if (s.layout != null && s.layoutW == width) {
            return s.layout;
        }
        float px = s.sizePx > 0 ? s.sizePx : v.getTextSize()
                / Math.max(1f, v.getResources().getConfiguration().fontScale);
        TextPaint p = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        p.setTextSize(px);
        p.setColor(v.getCurrentTextColor());
        Typeface tf = v.getTypeface();
        if (tf == null) {
            tf = Data.typeface();
        }
        p.setTypeface(tf != null ? tf : Typeface.DEFAULT);
        p.setFakeBoldText(tf != null && tf.isBold());
        int g = v.getGravity() & Gravity.HORIZONTAL_GRAVITY_MASK;
        Layout.Alignment al = (g == Gravity.CENTER_HORIZONTAL) ? Layout.Alignment.ALIGN_CENTER
                : Layout.Alignment.ALIGN_NORMAL;
        CharSequence t = v.getText() == null ? "" : v.getText();
        s.layout = new StaticLayout(t, p, Math.max(1, width), al, 1.15f, 0f, false);
        s.layoutW = width;
        return s.layout;
    }

    static int[] measure(TextView v, St s, int wSpec, int hSpec) {
        int padH = v.getPaddingLeft() + v.getPaddingRight();
        int padV = v.getPaddingTop() + v.getPaddingBottom();
        int wMode = View.MeasureSpec.getMode(wSpec);
        int wSize = View.MeasureSpec.getSize(wSpec);
        int avail = wMode == View.MeasureSpec.UNSPECIFIED ? 4096 : Math.max(1, wSize - padH);
        // natural width first, so WRAP_CONTENT hugs the text and wraps only when needed
        float px = s.sizePx > 0 ? s.sizePx : v.getTextSize();
        TextPaint tp = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        tp.setTextSize(px);
        Typeface tf = v.getTypeface() != null ? v.getTypeface() : Data.typeface();
        tp.setTypeface(tf != null ? tf : Typeface.DEFAULT);
        tp.setFakeBoldText(tf != null && tf.isBold());
        CharSequence t = v.getText() == null ? "" : v.getText();
        int nat = 0;
        String[] lines = t.toString().split("\n", -1);
        for (String ln : lines) {
            nat = Math.max(nat, (int) Math.ceil(tp.measureText(ln)));
        }
        int w;
        if (wMode == View.MeasureSpec.EXACTLY) {
            w = wSize;
        } else {
            w = Math.min(nat + 2, avail) + padH;
            w = Math.max(w, v.getMinimumWidth());
            if (wMode == View.MeasureSpec.AT_MOST) {
                w = Math.min(w, wSize);
            }
        }
        int cw = Math.max(1, w - padH);
        s.layout = null;
        StaticLayout sl = layout(v, s, cw);
        int h = sl.getHeight() + padV;
        h = Math.max(h, v.getMinimumHeight());
        int hMode = View.MeasureSpec.getMode(hSpec);
        int hSize = View.MeasureSpec.getSize(hSpec);
        if (hMode == View.MeasureSpec.EXACTLY) {
            h = hSize;
        } else if (hMode == View.MeasureSpec.AT_MOST) {
            h = Math.min(h, hSize);
        }
        return new int[]{w, h};
    }

    static void draw(TextView v, St s, Canvas cv) {
        int cw = v.getWidth() - v.getPaddingLeft() - v.getPaddingRight();
        int ch = v.getHeight() - v.getPaddingTop() - v.getPaddingBottom();
        if (cw <= 0 || ch <= 0) {
            return;
        }
        StaticLayout sl = layout(v, s, cw);
        CharSequence t = v.getText() == null ? "" : v.getText();
        String key = t + "|" + cw + "|" + ch + "|" + v.getCurrentTextColor() + "|" + s.sizePx
                + "|" + v.getGravity();
        if (s.cache == null || !key.equals(s.key)) {
            if (s.cache != null) {
                s.cache.recycle();
            }
            s.cache = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888);
            Canvas bc = new Canvas(s.cache);
            int vg = v.getGravity() & Gravity.VERTICAL_GRAVITY_MASK;
            float y = vg == Gravity.TOP ? 0 : (ch - sl.getHeight()) / 2f;
            bc.translate(0, Math.max(0, y));
            sl.draw(bc);
            s.key = key;
        }
        cv.drawBitmap(s.cache, v.getPaddingLeft(), v.getPaddingTop(), null);
    }

    static void release(St s) {
        if (s.cache != null) {
            s.cache.recycle();
            s.cache = null;
            s.key = "";
        }
    }
}
