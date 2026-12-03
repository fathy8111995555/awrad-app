package com.fathyoman.awrad;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RemoteViews;
import android.widget.ScrollView;

/** Internal check screen (not exported): draws every home-screen widget the way a launcher would, so sizes can be checked on a device. */
public class WidgetPreviewActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sv = new ScrollView(this);
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setBackgroundColor(0xFF777777);
        sv.addView(col);
        try {
            AwWidgets.init(this);
        } catch (Throwable ignored) {
        }
        for (Class<?> k : AwGems.GEMS) {
            try {
                AwGems.Gem g = (AwGems.Gem) k.newInstance();
                add(col, g.build(this), 328, 128);
            } catch (Throwable ignored) {
            }
        }
        try { add(col, AwNext.build(this, false), 328, 128); } catch (Throwable ignored) { }
        try { add(col, AwNext.build(this, true), 160, 160); } catch (Throwable ignored) { }
        try { add(col, AwAdvice.build(this), 328, 128); } catch (Throwable ignored) { }
        setContentView(sv);
    }

    private void add(LinearLayout col, RemoteViews rv, int w, int h) {
        View v = rv.apply(this, col);
        FrameLayout f = new FrameLayout(this);
        f.addView(v, new FrameLayout.LayoutParams(-1, -1));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(this, w), Ui.dp(this, h));
        lp.setMargins(Ui.dp(this, 8), Ui.dp(this, 6), 0, 0);
        col.addView(f, lp);
    }
}
