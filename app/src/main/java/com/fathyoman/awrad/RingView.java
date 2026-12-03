package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/**
 * The animated circular counter ring (feature-list section 4: عداد دائري
 * متحرك). Draws a track, a progress arc that eases toward its target, and a
 * bead that rides the arc (the misbaha bead). Three visual styles.
 */
public class RingView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private float progress;      // 0..1 shown
    private float targetProgress;
    private int accent = Theme.GOLD;
    private int style;

    public RingView(Context c) {
        super(c);
    }

    public void setAccent(int color) {
        accent = color;
        invalidate();
    }

    public void setStyle(int s) {
        style = s;
        invalidate();
    }

    /** Sets the target fill (0..1); the arc eases toward it on the next frames. */
    public void setProgress(float p) {
        targetProgress = Math.max(0f, Math.min(1f, p));
        animateTo();
    }

    private void animateTo() {
        removeCallbacks(stepper);
        post(stepper);
    }

    private final Runnable stepper = new Runnable() {
        @Override
        public void run() {
            float diff = targetProgress - progress;
            if (Math.abs(diff) < 0.002f) {
                progress = targetProgress;
                invalidate();
                return;
            }
            progress += diff * 0.35f;
            invalidate();
            postDelayed(this, 16);
        }
    };

    /** Snap without animation (screen open). */
    public void snap(float p) {
        progress = targetProgress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        float r = Math.min(w, h) / 2f - Ui.dp(getContext(), 14);
        if (r <= 0) {
            return;
        }
        float cx = w / 2f;
        float cy = h / 2f;
        oval.set(cx - r, cy - r, cx + r, cy + r);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);

        if (style == 0) {
            // classic: dim track, glowing accent arc
            paint.setStrokeWidth(Ui.dp(getContext(), 10));
            paint.setColor(Theme.withAlpha(accent, 0x28));
            canvas.drawArc(oval, 0, 360, false, paint);
            paint.setColor(accent);
            canvas.drawArc(oval, -90, progress * 360f, false, paint);
        } else if (style == 1) {
            // beads: 33 dots around the ring, lit up to the progress point
            paint.setStrokeWidth(Ui.dp(getContext(), 7));
            paint.setStrokeCap(Paint.Cap.ROUND);
            int beads = 33;
            for (int i = 0; i < beads; i++) {
                double a = Math.toRadians(-90 + i * (360.0 / beads));
                boolean lit = i < progress * beads;
                paint.setColor(lit ? accent : Theme.withAlpha(accent, 0x25));
                float bx = cx + (float) (r * Math.cos(a));
                float by = cy + (float) (r * Math.sin(a));
                canvas.drawPoint(bx, by, paint);
            }
        } else {
            // double ring: thin outer track, thick inner arc with a gold head bead
            paint.setStrokeWidth(Ui.dp(getContext(), 3));
            paint.setColor(Theme.withAlpha(accent, 0x35));
            canvas.drawArc(oval, 0, 360, false, paint);
            paint.setStrokeWidth(Ui.dp(getContext(), 13));
            paint.setColor(Theme.withAlpha(accent, 0x55));
            canvas.drawArc(oval, -90, progress * 360f, false, paint);
            paint.setStrokeWidth(Ui.dp(getContext(), 6));
            paint.setColor(accent);
            canvas.drawArc(oval, -90, progress * 360f, false, paint);
        }

        // the bead riding the arc
        if (style != 1) {
            double a = Math.toRadians(-90 + progress * 360f);
            float bx = cx + (float) (r * Math.cos(a));
            float by = cy + (float) (r * Math.sin(a));
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(accent);
            canvas.drawCircle(bx, by, Ui.dp(getContext(), 9), paint);
            paint.setColor(0xFFFFFFFF);
            canvas.drawCircle(bx, by, Ui.dp(getContext(), 3.5f), paint);
        }
    }
}
