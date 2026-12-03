package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.text.Layout;
import android.text.StaticLayout;
import android.text.TextPaint;
import android.view.View;

/**
 * A button label drawn as a picture (Fathy 45957422): the text is rendered once
 * to a bitmap from its string, at a size in dp that ignores the system font
 * scale, so the button looks the same on every phone and never clips. The
 * bitmap is cached and rebuilt when the text, colour or width changes.
 */
public final class LabelView extends View {
    private String text = "";
    private float sizeDp;
    private final int color;
    private final boolean bold;
    private final int maxLines;
    private float effSize;
    private Bitmap cache;
    private String cacheKey = "";
    private int cacheH;

    public LabelView(Context c, String text, float sizeDp, int color, boolean bold) {
        this(c, text, sizeDp, color, bold, 0);
    }

    /** maxLines > 0: the text shrinks (down to 11dp) until it fits that many lines. */
    public LabelView(Context c, String text, float sizeDp, int color, boolean bold, int maxLines) {
        super(c);
        this.text = text == null ? "" : text;
        this.sizeDp = sizeDp;
        this.color = color;
        this.bold = bold;
        this.maxLines = maxLines;
        this.effSize = sizeDp;
    }

    /** آخر حجم خط وصل إليه الانكماش التلقائي؛ 0 قبل أول قياس. */
    public float getEffSize() { return effSize; }

    /** فرض حجم موحّد (تساوي زرّي الرئيسية): يعيد الرسم بالحجم الجديد. */
    public void setSizeDp(float s) {
        if (s <= 0 || s == sizeDp) return;
        sizeDp = s;
        cacheKey = "";
        requestLayout();
        invalidate();
    }

    /** Admin renamed the label: re-render. */
    public void setLabel(String t) {
        text = t == null ? "" : t;
        cacheKey = "";
        requestLayout();
        invalidate();
    }

    public String getLabel() { return text; }

    private StaticLayout layoutFor(int width) {
        float sz = sizeDp;
        StaticLayout sl = build(width, sz);
        while (maxLines > 0 && sl.getLineCount() > maxLines && sz > 11f) {
            sz -= 0.5f;
            sl = build(width, sz);
        }
        effSize = sz;
        return sl;
    }

    private StaticLayout build(int width, float sz) {
        TextPaint p = new TextPaint(TextPaint.ANTI_ALIAS_FLAG);
        p.setTextSize(Ui.dp(getContext(), sz));
        p.setColor(color);
        Typeface tf = Data.typeface();
        p.setTypeface(bold ? Typeface.create(tf != null ? tf : Typeface.DEFAULT, Typeface.BOLD) : tf);
        p.setShadowLayer(6f, 0, 0, Skin.c(0x99000000));
        return new StaticLayout(text, p, Math.max(1, width), Layout.Alignment.ALIGN_CENTER, 1.15f, 0f, false);
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = View.MeasureSpec.getSize(wSpec);
        if (View.MeasureSpec.getMode(wSpec) == View.MeasureSpec.UNSPECIFIED) w = Ui.dp(getContext(), 160);
        int h = layoutFor(w).getHeight() + Ui.dp(getContext(), 4);
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onDraw(Canvas cv) {
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        String key = text + "|" + w + "|" + h + "|" + color + "|" + sizeDp;
        if (cache == null || !key.equals(cacheKey)) {
            if (cache != null) cache.recycle();
            cache = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas bc = new Canvas(cache);
            StaticLayout sl = layoutFor(w);
            bc.translate(0, (h - sl.getHeight()) / 2f);
            sl.draw(bc);
            cacheKey = key;
        }
        cv.drawBitmap(cache, 0, 0, null);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (cache != null) { cache.recycle(); cache = null; cacheKey = ""; }
    }
}
