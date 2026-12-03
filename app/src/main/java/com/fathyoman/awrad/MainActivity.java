package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** Launcher: no start picture, opens the home list at once. */
public class MainActivity extends Activity {

    private static final long SPLASH_MS = 2000L;
    private final Handler handler = new Handler();

    private boolean went;

    // The welcome picture is gone (Fathy 45913747): launch goes straight to the home list.
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Theme.init(this);
            final android.content.Context ac = getApplicationContext();
            new Handler().postDelayed(new Runnable() {
                @Override
                public void run() {
                    try {
                        if (!ac.getSharedPreferences("awrad", MODE_PRIVATE).getBoolean("safe", false)) {
                            ToolsActivity.warm(ac);
                        }
                    } catch (Throwable ignored) {
                    }
                }
            }, 350);
        } catch (Throwable e) {
            Data.saveCrash(e);
        }
        go();
    }

    private void go() {
        if (went) return;
        went = true;
        handler.removeCallbacksAndMessages(null);
        Data.log("splash done");
        try {
            // show the crash report once per crash (not on every launch, and never
            // after an update): the home screen always opens next
            if (Data.hasCrash()) {
                java.io.File cf = new java.io.File(getFilesDir(), "last-crash.txt");
                long stamp = cf.lastModified();
                android.content.SharedPreferences sp = getSharedPreferences("awrad", MODE_PRIVATE);
                if (stamp != sp.getLong("crashSeen", 0)) {
                    sp.edit().putLong("crashSeen", stamp).apply();
                    startActivity(new Intent(this, CrashActivity.class));
                    finish();
                    return;
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            // launch guard: if the last start never reached "home is up", the next one
            // runs in safe mode (no tools pre-warm), until the next app version
            android.content.SharedPreferences lp = getSharedPreferences("awrad", MODE_PRIVATE);
            if (lp.getBoolean("launching", false)) {
                lp.edit().putBoolean("safe", true).apply();
            }
            lp.edit().putBoolean("launching", true).apply();
        } catch (Throwable ignored) {
        }
        try {
            // Always open on the main home with all drawers closed (Fathy
            // 29075959); the board is a drawer, never the launch screen.
            startActivity(new Intent(this, MenuActivity.class));
        } catch (Throwable e) {
            Data.saveCrash(e);
        }
        finish();
    }
}
