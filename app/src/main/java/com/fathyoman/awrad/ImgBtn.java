package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Canvas;
import android.widget.Button;

/** A Button drawn as a cached picture of its label (see ImgDraw). */
public class ImgBtn extends Button {
    private final ImgDraw.St st = new ImgDraw.St();

    public ImgBtn(Context c) {
        super(c);
        setAllCaps(false);
        setStateListAnimator(null);
    }

    @Override
    public void setTextSize(int unit, float size) {
        super.setTextSize(unit, size);
        ImgDraw.setSize(this, st, unit, size);
    }

    @Override
    protected void onMeasure(int w, int h) {
        int[] d = ImgDraw.measure(this, st, w, h);
        setMeasuredDimension(d[0], d[1]);
    }

    @Override
    protected void onDraw(Canvas cv) {
        ImgDraw.draw(this, st, cv);
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        ImgDraw.release(st);
    }
}
