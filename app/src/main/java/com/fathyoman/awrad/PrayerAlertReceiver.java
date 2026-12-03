package com.fathyoman.awrad;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Alarm fired: hand over to the foreground service, then arm the next alerts. */
public class PrayerAlertReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        try {
            Data.init(c);
            Extras.init(c);
            if (PrayerAlerts.ACTION.equals(in.getAction()) && PrayerAlerts.on(c)) {
                Intent s = new Intent(c, PrayerAlertService.class);
                s.putExtra("k", in.getIntExtra("k", 0));
                s.putExtra("pre", in.getBooleanExtra("pre", true));
                s.putExtra("post", in.getBooleanExtra("post", false));
                s.putExtra("hr", in.getBooleanExtra("hr", false));
                if (Build.VERSION.SDK_INT >= 26) {
                    c.startForegroundService(s);
                } else {
                    c.startService(s);
                }
            }
            PrayerAlerts.schedule(c);
        } catch (Throwable e) {
            Data.log("prayer alert recv: " + e);
        }
    }
}
