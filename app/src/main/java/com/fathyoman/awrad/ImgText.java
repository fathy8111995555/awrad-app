package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Canvas;
import android.widget.TextView;

/** A TextView drawn as a cached picture of its label (see ImgDraw). Used for chips and buttons. */
public class ImgText extends TextView {
    private final ImgDraw.St st = new ImgDraw.St();

    public ImgText(Context c) {
        super(c);
        setTypeface(getTypeface(), android.graphics.Typeface.BOLD);
    }

    @Override
    public void setTextSize(int unit, float size) {
        float scaled = size * AwradApp.viewTextScale(getContext());
        super.setTextSize(unit, scaled);
        ImgDraw.setSize(this, st, unit, scaled);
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
