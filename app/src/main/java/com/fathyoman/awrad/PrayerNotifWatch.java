package com.fathyoman.awrad;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Watchdog for the next-prayer notification: re-posts it and re-arms itself (Fathy 48986006). */
public class PrayerNotifWatch extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        PrayerNotif.update(c);
        schedule(c, 30 * 60000L);
    }

    static void schedule(Context c, long delayMs) {
        try {
            if (!PrayerNotif.on(c)) {
                return;
            }
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            PendingIntent pi = PendingIntent.getBroadcast(c, 56, new Intent(c, PrayerNotifWatch.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            long at = System.currentTimeMillis() + delayMs;
            if (Build.VERSION.SDK_INT >= 23) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.set(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Throwable ignored) {
        }
    }
}
