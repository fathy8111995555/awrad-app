package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.widget.ImageView;

/** Image that zooms with a pinch, pans when zoomed, and double-taps between fit and 2.5x. */
public class ZoomImageView extends ImageView {
    private final Matrix m = new Matrix();
    private final float[] v = new float[9];
    private final ScaleGestureDetector sd;
    private final GestureDetector gd;
    private float base = 1f;
    private float lastX, lastY;
    private int pointers;
    private Runnable onSingleTap;
    private SwipeListener onSwipe;

    /** dir = 1 when the finger moved right, -1 when it moved left. */
    public interface SwipeListener {
        void swipe(int dir);
    }

    public void setOnSwipe(SwipeListener l) {
        onSwipe = l;
    }

    public ZoomImageView(Context c) {
        super(c);
        setScaleType(ScaleType.MATRIX);
        sd = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(ScaleGestureDetector d) {
                zoomBy(d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
            }
        });
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (cur() > base * 1.05f) {
                    fit();
                } else {
                    zoomBy(2.5f, e.getX(), e.getY());
                }
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float vx, float vy) {
                if (e1 == null || e2 == null || onSwipe == null || cur() > base * 1.05f
                        || sd.isInProgress()) {
                    return false;
                }
                float dx = e2.getX() - e1.getX();
                float dy = e2.getY() - e1.getY();
                if (Math.abs(dx) > 120 && Math.abs(dx) > Math.abs(dy) * 1.5f) {
                    onSwipe.swipe(dx > 0 ? 1 : -1);
                    return true;
                }
                return false;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (onSingleTap != null && cur() <= base * 1.05f) {
                    onSingleTap.run();
                }
                return true;
            }
        });
    }

    public void setOnSingleTap(Runnable r) {
        onSingleTap = r;
    }

    private float cur() {
        m.getValues(v);
        return v[Matrix.MSCALE_X];
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        fit();
    }

    @Override
    public void setImageBitmap(android.graphics.Bitmap b) {
        super.setImageBitmap(b);
        fit();
    }

    public void fit() {
        if (getDrawable() == null || getWidth() == 0) {
            return;
        }
        float dw = getDrawable().getIntrinsicWidth(), dh = getDrawable().getIntrinsicHeight();
        if (dw <= 0 || dh <= 0) {
            return;
        }
        float s = Math.min(getWidth() / dw, getHeight() / dh);
        base = s;
        m.reset();
        m.postScale(s, s);
        m.postTranslate((getWidth() - dw * s) / 2f, (getHeight() - dh * s) / 2f);
        setImageMatrix(m);
    }

    private void zoomBy(float f, float fx, float fy) {
        float c = cur();
        float t = Math.max(base, Math.min(base * 8f, c * f));
        f = t / c;
        m.postScale(f, f, fx, fy);
        clamp();
        setImageMatrix(m);
    }

    private void clamp() {
        if (getDrawable() == null) {
            return;
        }
        RectF r = new RectF(0, 0, getDrawable().getIntrinsicWidth(), getDrawable().getIntrinsicHeight());
        m.mapRect(r);
        float dx = 0, dy = 0;
        if (r.width() <= getWidth()) {
            dx = (getWidth() - r.width()) / 2f - r.left;
        } else if (r.left > 0) {
            dx = -r.left;
        } else if (r.right < getWidth()) {
            dx = getWidth() - r.right;
        }
        if (r.height() <= getHeight()) {
            dy = (getHeight() - r.height()) / 2f - r.top;
        } else if (r.top > 0) {
            dy = -r.top;
        } else if (r.bottom < getHeight()) {
            dy = getHeight() - r.bottom;
        }
        m.postTranslate(dx, dy);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        sd.onTouchEvent(e);
        gd.onTouchEvent(e);
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = e.getX();
                lastY = e.getY();
                pointers = 1;
                break;
            case MotionEvent.ACTION_POINTER_DOWN:
                pointers = e.getPointerCount();
                break;
            case MotionEvent.ACTION_POINTER_UP:
                pointers = e.getPointerCount() - 1;
                lastX = e.getX(e.getActionIndex() == 0 ? 1 : 0);
                lastY = e.getY(e.getActionIndex() == 0 ? 1 : 0);
                break;
            case MotionEvent.ACTION_MOVE:
                if (pointers == 1 && !sd.isInProgress() && cur() > base * 1.02f) {
                    m.postTranslate(e.getX() - lastX, e.getY() - lastY);
                    clamp();
                    setImageMatrix(m);
                }
                lastX = e.getX();
                lastY = e.getY();
                break;
            default:
                break;
        }
        return true;
    }
}
