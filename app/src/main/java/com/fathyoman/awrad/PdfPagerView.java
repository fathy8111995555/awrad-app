package com.fathyoman.awrad;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.pdf.PdfRenderer;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.VelocityTracker;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.HashMap;
import java.util.HashSet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * PDF page viewer: horizontal page turn, pinch / double-tap zoom, pan while zoomed.
 * Keeps decoded bitmaps for the current page and its two neighbours; all decoding
 * runs on one background thread (PdfRenderer allows one open page at a time).
 * The first page is decoded synchronously by the caller via {@link #primeFirst}.
 */
public class PdfPagerView extends View {

    public interface Host {
        void onPageChanged(int page);
        void onMenu();
    }

    private static final float MAX_ZOOM = 4f;
    private static final float RENDER_SCALE = 1.3f;

    private final PdfRenderer renderer;
    private final int pages;
    private final Host host;
    private final ExecutorService exec = Executors.newSingleThreadExecutor();
    private final Object lock = new Object();
    private final float[] aspect; // height / width per page, 0 = unknown
    private final HashMap<Integer, Bitmap> cache = new HashMap<Integer, Bitmap>();
    private final HashSet<Integer> inflight = new HashSet<Integer>();
    private Bitmap hi;
    private int hiPage = -1;
    private float hiZoom = 0f;
    private boolean hiBusy;
    private boolean closed;

    private int page;
    private float zoom = 1f, tx, ty, dragX;
    private int renderW = 0;

    private final Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint blank = new Paint();
    private final Paint chip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint chipTx = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF dst = new RectF();
    private final RectF resetR = new RectF();

    private final ScaleGestureDetector sgd;
    private final GestureDetector gd;
    private VelocityTracker vt;
    private ValueAnimator anim;
    private boolean scaling, turning;
    private long t0 = android.os.SystemClock.elapsedRealtime();
    private boolean timed;
    private String why = "open";

    public PdfPagerView(Context c, PdfRenderer r, int pageCount, int startPage, Host h) {
        super(c);
        renderer = r;
        pages = pageCount;
        host = h;
        page = Math.max(0, Math.min(startPage, pages - 1));
        aspect = new float[pages];
        blank.setColor(0xFFFFFFFF);
        chip.setColor(0xCC222222);
        chipTx.setColor(0xFFFFFFFF);
        chipTx.setTextAlign(Paint.Align.CENTER);
        chipTx.setTextSize(13f * c.getResources().getDisplayMetrics().density);
        setBackgroundColor(0xFF121212);
        sgd = new ScaleGestureDetector(c, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector d) {
                cancelAnim();
                scaling = true;
                return true;
            }

            @Override
            public boolean onScale(ScaleGestureDetector d) {
                zoomAbout(zoom * d.getScaleFactor(), d.getFocusX(), d.getFocusY());
                return true;
            }

            @Override
            public void onScaleEnd(ScaleGestureDetector d) {
                scaling = false;
                if (zoom < 1.02f) {
                    zoom = 1f;
                    tx = 0;
                    ty = 0;
                }
                wantHi();
                invalidate();
            }
        });
        gd = new GestureDetector(c, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (zoom > 1.05f) {
                    animateTo(1f, 0, 0);
                } else {
                    float z = 2.5f;
                    float px = e.getX() - getWidth() / 2f, py = e.getY() - getHeight() / 2f;
                    animateTo(z, px - px * z, py - py * z);
                }
                return true;
            }

            @Override
            public void onLongPress(MotionEvent e) {
                if (!scaling && !turning && host != null) {
                    host.onMenu();
                }
            }

            @Override
            public boolean onSingleTapUp(MotionEvent e) {
                if (zoom > 1.05f && resetR.contains(e.getX(), e.getY())) {
                    animateTo(1f, 0, 0);
                    return true;
                }
                return false;
            }

            @Override
            public boolean onScroll(MotionEvent a, MotionEvent b, float dx, float dy) {
                if (scaling) {
                    return true;
                }
                cancelAnim();
                float mx = maxTx(), my = maxTy();
                float ntx = tx - dx, nty = ty - dy;
                float ctx = Math.max(-mx, Math.min(mx, ntx));
                float cty = Math.max(-my, Math.min(my, nty));
                float over = ntx - ctx; // part of the horizontal drag the zoomed page cannot take
                tx = ctx;
                ty = cty;
                if (zoom <= 1.02f) {
                    over = -dx;
                    tx = 0;
                }
                dragX += over;
                if (dragX != 0) {
                    turning = true;
                }
                invalidate();
                return true;
            }
        });
        gd.setIsLongpressEnabled(true);
    }

    /** Decode the first page on the calling thread so the screen opens with content. */
    public void primeFirst(int widthPx) {
        renderW = Math.round(widthPx * RENDER_SCALE);
        Bitmap b = decode(page, renderW);
        if (b != null) {
            synchronized (lock) {
                cache.put(page, b);
            }
        }
    }

    public int getPage() {
        return page;
    }

    public void setPage(int p) {
        p = Math.max(0, Math.min(p, pages - 1));
        if (p == page) {
            return;
        }
        page = p;
        resetState();
        why = "goto";
        timed = false;
        t0 = android.os.SystemClock.elapsedRealtime();
        afterPageChange();
    }

    public void close() {
        closed = true;
        cancelAnim();
        exec.shutdownNow();
        try {
            exec.awaitTermination(500, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (InterruptedException ignored) {
        }
        synchronized (lock) {
            cache.clear();
            hi = null;
        }
    }

    // ---- decode ----

    private Bitmap decode(int idx, int wpx) {
        synchronized (renderer) {
            PdfRenderer.Page pg = null;
            try {
                pg = renderer.openPage(idx);
                int pw = pg.getWidth(), ph = pg.getHeight();
                if (pw <= 0 || ph <= 0) {
                    return null;
                }
                aspect[idx] = ph / (float) pw;
                int w = Math.max(200, Math.min(wpx, 3000));
                int h = Math.round(w * aspect[idx]);
                Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
                bmp.eraseColor(0xFFFFFFFF);
                pg.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                return bmp;
            } catch (Throwable t) {
                return null;
            } finally {
                if (pg != null) {
                    try {
                        pg.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
    }

    private void want(final int idx) {
        if (idx < 0 || idx >= pages || closed || renderW <= 0) {
            return;
        }
        synchronized (lock) {
            if (cache.containsKey(idx) || inflight.contains(idx)) {
                return;
            }
            inflight.add(idx);
        }
        try {
            exec.execute(new Runnable() {
                @Override
                public void run() {
                    final Bitmap b = closed ? null : decode(idx, renderW);
                    post(new Runnable() {
                        @Override
                        public void run() {
                            synchronized (lock) {
                                inflight.remove(idx);
                                if (b != null && !closed && Math.abs(idx - page) <= 1) {
                                    cache.put(idx, b);
                                }
                            }
                            invalidate();
                        }
                    });
                }
            });
        } catch (Throwable ignored) {
        }
    }

    private void afterPageChange() {
        synchronized (lock) {
            java.util.Iterator<Integer> it = cache.keySet().iterator();
            while (it.hasNext()) {
                if (Math.abs(it.next() - page) > 1) {
                    it.remove();
                }
            }
            hi = null;
            hiPage = -1;
        }
        want(page);
        want(page + 1);
        want(page - 1);
        if (host != null) {
            host.onPageChanged(page);
        }
        invalidate();
    }

    private void wantHi() {
        if (zoom < 1.4f || hiBusy || closed || renderW <= 0) {
            return;
        }
        final float z = Math.min(zoom, 2.5f);
        if (hiPage == page && hiZoom >= z - 0.01f) {
            return;
        }
        final int idx = page;
        final int w = Math.round(getWidth() * z * 1.2f);
        hiBusy = true;
        try {
            exec.execute(new Runnable() {
                @Override
                public void run() {
                    final Bitmap b = closed ? null : decode(idx, w);
                    post(new Runnable() {
                        @Override
                        public void run() {
                            hiBusy = false;
                            if (b != null && idx == page && !closed) {
                                hi = b;
                                hiPage = idx;
                                hiZoom = z;
                            }
                            invalidate();
                        }
                    });
                }
            });
        } catch (Throwable ignored) {
            hiBusy = false;
        }
    }

    // ---- geometry ----

    private float asp(int idx) {
        float a = idx >= 0 && idx < pages ? aspect[idx] : 0f;
        return a > 0 ? a : 1.4142f;
    }

    private float fitW(int idx) {
        float w = getWidth(), h = getHeight();
        float a = asp(idx);
        return Math.min(w, h / a);
    }

    private float maxTx() {
        return Math.max(0f, (fitW(page) * zoom - getWidth()) / 2f);
    }

    private float maxTy() {
        return Math.max(0f, (fitW(page) * asp(page) * zoom - getHeight()) / 2f);
    }

    private void zoomAbout(float z, float fx, float fy) {
        z = Math.max(1f, Math.min(MAX_ZOOM, z));
        float px = fx - getWidth() / 2f, py = fy - getHeight() / 2f;
        float k = z / zoom;
        tx = px - (px - tx) * k;
        ty = py - (py - ty) * k;
        zoom = z;
        clampPan();
        invalidate();
    }

    private void clampPan() {
        float mx = maxTx(), my = maxTy();
        tx = Math.max(-mx, Math.min(mx, tx));
        ty = Math.max(-my, Math.min(my, ty));
    }

    private void resetState() {
        cancelAnim();
        zoom = 1f;
        tx = 0;
        ty = 0;
        dragX = 0;
    }

    private void cancelAnim() {
        if (anim != null) {
            anim.cancel();
            anim = null;
        }
    }

    private void animateTo(final float z1, final float tx1, final float ty1) {
        cancelAnim();
        final float z0 = zoom, x0 = tx, y0 = ty;
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(180);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                float f = (Float) a.getAnimatedValue();
                zoom = z0 + (z1 - z0) * f;
                tx = x0 + (tx1 - x0) * f;
                ty = y0 + (ty1 - y0) * f;
                clampPan();
                if (f >= 1f) {
                    wantHi();
                }
                invalidate();
            }
        });
        anim.start();
    }

    private void settleTurn(float vx) {
        int w = getWidth();
        int dir = 0; // +1 next (page to the left, RTL), -1 previous
        if (dragX > w * 0.22f || (dragX > w * 0.06f && vx > 900)) {
            dir = 1;
        } else if (dragX < -w * 0.22f || (dragX < -w * 0.06f && vx < -900)) {
            dir = -1;
        }
        int target = page + dir;
        if (target < 0 || target >= pages) {
            dir = 0;
        }
        final int d = dir;
        final float from = dragX;
        final float to = d == 0 ? 0 : d * w;
        cancelAnim();
        anim = ValueAnimator.ofFloat(from, to);
        anim.setDuration(d == 0 ? 160 : 140);
        anim.setInterpolator(new DecelerateInterpolator());
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                dragX = (Float) a.getAnimatedValue();
                if (a.getAnimatedFraction() >= 1f) {
                    turning = false;
                    if (d != 0) {
                        page = page + d;
                        resetState();
                        why = "turn";
                        timed = false;
                        t0 = android.os.SystemClock.elapsedRealtime();
                        afterPageChange();
                    } else {
                        dragX = 0;
                    }
                }
                invalidate();
            }
        });
        anim.start();
    }

    // ---- input ----

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (vt == null) {
            vt = VelocityTracker.obtain();
        }
        vt.addMovement(ev);
        sgd.onTouchEvent(ev);
        if (!scaling) {
            gd.onTouchEvent(ev);
        }
        int a = ev.getActionMasked();
        if (a == MotionEvent.ACTION_DOWN) {
            getParent().requestDisallowInterceptTouchEvent(true);
            if (turning) {
                cancelAnim();
            }
        }
        if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
            vt.computeCurrentVelocity(1000);
            float vx = vt.getXVelocity();
            vt.recycle();
            vt = null;
            if (dragX != 0 && !scaling) {
                settleTurn(vx);
            } else if (zoom > 1.05f) {
                wantHi();
            }
        }
        return true;
    }

    // ---- draw ----

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        if (renderW <= 0) {
            renderW = Math.round(w * RENDER_SCALE);
        }
        want(page);
        want(page + 1);
        want(page - 1);
    }

    private void drawPage(Canvas c, int idx, float offX, float z, float ttx, float tty, Bitmap b) {
        float w = getWidth(), h = getHeight();
        float dw = fitW(idx) * z, dh = dw * asp(idx);
        float l = (w - dw) / 2f + ttx + offX, t = (h - dh) / 2f + tty;
        dst.set(l, t, l + dw, t + dh);
        if (dst.right < 0 || dst.left > w) {
            return;
        }
        if (b == null) {
            c.drawRect(dst, blank);
        } else {
            c.drawBitmap(b, null, dst, paint);
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth();
        Bitmap cur;
        synchronized (lock) {
            cur = (hi != null && hiPage == page && zoom > 1.3f) ? hi : cache.get(page);
        }
        drawPage(c, page, dragX, zoom, tx, ty, cur);
        if (!timed && cur != null && dragX == 0) {
            timed = true;
            android.util.Log.i("PDFPAGE", why + " page=" + page + " ms=" + (android.os.SystemClock.elapsedRealtime() - t0));
        }
        if (dragX != 0) {
            Bitmap nb, pb;
            synchronized (lock) {
                nb = cache.get(page + 1);
                pb = cache.get(page - 1);
            }
            if (dragX > 0 && page + 1 < pages) {
                drawPage(c, page + 1, dragX - w, 1f, 0, 0, nb);
            } else if (dragX < 0 && page > 0) {
                drawPage(c, page - 1, dragX + w, 1f, 0, 0, pb);
            }
        }
        if (zoom > 1.05f) {
            float d = getResources().getDisplayMetrics().density;
            float rw = 56 * d, rh = 32 * d;
            resetR.set(w - rw - 10 * d, getHeight() - rh - 10 * d, w - 10 * d, getHeight() - 10 * d);
            c.drawRoundRect(resetR, 16 * d, 16 * d, chip);
            c.drawText("1\u00d7", resetR.centerX(), resetR.centerY() + 5 * d, chipTx);
        }
    }
}
