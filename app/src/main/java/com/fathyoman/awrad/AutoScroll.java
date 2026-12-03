package com.fathyoman.awrad;

import android.app.Activity;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AbsListView;
import android.widget.Toast;

/** Slow steady auto-scroll for whatever scrollable view is on screen (any activity). */
final class AutoScroll {
    private AutoScroll() {
    }

    private static final float[] DP_PER_SEC = {18f, 34f, 60f};
    private static final String[] NAMES = {"بطيء", "متوسط", "سريع"};
    private static final Handler H = new Handler(Looper.getMainLooper());
    private static Activity act;
    private static boolean on;
    private static int speed = 0;
    private static float acc;
    private static long last;
    private static View target;
    static Runnable onStop;
    private static long stoppedAt;
    // 49506073 (via parent): scrolling stops ONLY from the arrow button;
    // screen taps must not stop it, a manual drag just repositions.

    static boolean running() {
        return on;
    }

    static void toggle(Activity a) {
        if (on) {
            stop();
            Toast.makeText(a, "توقف التمرير", Toast.LENGTH_SHORT).show();
            return;
        }
        View t = find(a.getWindow().getDecorView());
        if (t == null) {
            Toast.makeText(a, "لا يوجد ما يُمرَّر هنا", Toast.LENGTH_SHORT).show();
            return;
        }
        act = a;
        target = t;
        on = true;
        acc = 0;
        last = android.os.SystemClock.uptimeMillis();
        Toast.makeText(a, "تمرير " + NAMES[speed] + " - اضغط السهم للإيقاف", Toast.LENGTH_SHORT).show();
        H.postDelayed(TICK, 33);
    }

    static void cycle(Activity a) {
        speed = (speed + 1) % DP_PER_SEC.length;
        Toast.makeText(a, "سرعة التمرير: " + NAMES[speed], Toast.LENGTH_SHORT).show();
    }

    static void stop() {
        on = false;
        H.removeCallbacks(TICK);
        act = null;
        target = null;
        stoppedAt = android.os.SystemClock.uptimeMillis();
        Runnable r = onStop;
        onStop = null;
        if (r != null) {
            r.run();
        }
    }

    private static final Runnable TICK = new Runnable() {
        @Override
        public void run() {
            if (!on || act == null) {
                return;
            }
            if (act.isFinishing() || target == null || !target.isShown()) {
                View t = act == null || act.isFinishing() ? null : find(act.getWindow().getDecorView());
                if (t == null) {
                    stop();
                    return;
                }
                target = t;
            }
            long now = android.os.SystemClock.uptimeMillis();
            float dt = Math.min(200, now - last) / 1000f;
            last = now;
            acc += DP_PER_SEC[speed] * act.getResources().getDisplayMetrics().density * dt;
            int px = (int) acc;
            if (px >= 1) {
                acc -= px;
                if (!target.canScrollVertically(1)) {
                    stop();
                    return;
                }
                if (target instanceof AbsListView) {
                    ((AbsListView) target).scrollListBy(px);
                } else {
                    target.scrollBy(0, px);
                }
            }
            H.postDelayed(this, 33);
        }
    };

    /** Biggest visible vertically scrollable view. */
    static boolean justStopped() {
        return android.os.SystemClock.uptimeMillis() - stoppedAt < 600;
    }

    private static View find(View root) {
        View[] best = new View[1];
        long[] area = new long[1];
        walk(root, best, area);
        return best[0];
    }

    private static void walk(View v, View[] best, long[] area) {
        if (v.getVisibility() != View.VISIBLE) {
            return;
        }
        boolean cand = v instanceof android.widget.ScrollView || v instanceof AbsListView
                || v instanceof android.webkit.WebView || v.getClass().getName().contains("Scroll");
        if (cand && v.canScrollVertically(1)) {
            Rect r = new Rect();
            if (v.getGlobalVisibleRect(r)) {
                long ar = (long) r.width() * r.height();
                if (ar > area[0]) {
                    area[0] = ar;
                    best[0] = v;
                }
            }
        }
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                walk(g.getChildAt(i), best, area);
            }
        }
    }
}
