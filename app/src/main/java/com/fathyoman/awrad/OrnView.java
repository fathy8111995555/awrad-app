package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.animation.ValueAnimator;

/**
 * A light animated Islamic ornament (feature-list section 14: زخارف إسلامية
 * متحركة بخفة). Draws an eight-pointed star lattice in the accent colour at
 * low alpha and rotates it very slowly. Pure vector drawing, no bitmaps.
 */
public class OrnView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float angle;
    private ValueAnimator anim;

    public OrnView(Context c) {
        super(c);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2f);
        paint.setColor(Theme.withAlpha(Theme.GOLD, 0x30));
    }

    public void setColor(int color) {
        paint.setColor(color);
        invalidate();
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        anim = ValueAnimator.ofFloat(0f, 360f);
        anim.setDuration(60000);
        anim.setRepeatCount(ValueAnimator.INFINITE);
        anim.setInterpolator(new LinearInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                angle = (Float) a.getAnimatedValue();
                invalidate();
            }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        if (anim != null) {
            anim.cancel();
        }
        super.onDetachedFromWindow();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) / 2f - 4;
        if (r <= 0) {
            return;
        }
        canvas.save();
        canvas.translate(w / 2f, h / 2f);
        canvas.rotate(angle);
        // eight-pointed star: two overlapping squares
        for (int i = 0; i < 2; i++) {
            canvas.save();
            canvas.rotate(i * 45f);
            canvas.drawRect(-r * 0.7f, -r * 0.7f, r * 0.7f, r * 0.7f, paint);
            canvas.restore();
        }
        canvas.drawCircle(0, 0, r * 0.35f, paint);
        // small satellite diamonds on the axes
        for (int i = 0; i < 8; i++) {
            canvas.save();
            canvas.rotate(i * 45f);
            Path p = new Path();
            float y = -r * 0.92f;
            p.moveTo(0, y - r * 0.08f);
            p.lineTo(r * 0.08f, y);
            p.lineTo(0, y + r * 0.08f);
            p.lineTo(-r * 0.08f, y);
            p.close();
            canvas.drawPath(p, paint);
            canvas.restore();
        }
        canvas.restore();
    }
}
