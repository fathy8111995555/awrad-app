package com.fathyoman.awrad;

import android.app.Activity;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

/** طبقة تحميل تُعرض فورًا بدل شاشة بيضاء، وتُخفى عند أول رسم فعلي للصفحة. */
final class Veil {

    private Veil() {
    }

    static FrameLayout make(Activity a, String title) {
        FrameLayout veil = new FrameLayout(a);
        veil.setBackgroundColor(Theme.bgTop());
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.addView(Ui.text(a, title, 20f, Theme.GOLD));
        box.addView(new ProgressBar(a));
        veil.addView(box, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER));
        return veil;
    }

    /** يخفي الطبقة عند أول حالة رسم فعلية للصفحة، وبعدها فقط. */
    static void hideOnDraw(final WebView w, final View veil) {
        if (veil == null || veil.getVisibility() != View.VISIBLE) {
            return;
        }
        try {
            if (Build.VERSION.SDK_INT >= 23) {
                w.postVisualStateCallback(1L, new WebView.VisualStateCallback() {
                    @Override
                    public void onComplete(long id) {
                        veil.setVisibility(View.GONE);
                    }
                });
            } else {
                w.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        veil.setVisibility(View.GONE);
                    }
                }, 400);
            }
        } catch (Throwable e) {
            veil.setVisibility(View.GONE);
        }
    }
}
