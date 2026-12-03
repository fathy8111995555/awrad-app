package com.fathyoman.awrad;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/** Foreground service that owns the next-prayer notification (Fathy 48973579): the card stays until he turns it off. */
public class PrayerNotifService extends Service {
    static final String ACT_OFF = "com.fathyoman.awrad.PN_OFF";
    static final String ACT_REPOST = "com.fathyoman.awrad.PN_REPOST";

    @Override
    public IBinder onBind(Intent i) {
        return null;
    }

    @Override
    public int onStartCommand(Intent i, int flags, int startId) {
        if (i != null && ACT_OFF.equals(i.getAction())) {
            // explicit user action: turn the setting off, then remove the notification
            PrayerNotif.setOffQuiet(this);
            try { startForeground(PrayerNotif.ID, new Notification.Builder(this).setSmallIcon(R.drawable.ic_stat_awrad).build()); } catch (Throwable ignored) { }
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (!PrayerNotif.on(this)) {
            try { startForeground(PrayerNotif.ID, new Notification.Builder(this).setSmallIcon(R.drawable.ic_stat_awrad).build()); } catch (Throwable ignored) { }
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        Notification n = PrayerNotif.build(this);
        if (n == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            startForeground(PrayerNotif.ID, n);
        } catch (Throwable e) {
            try { ((android.app.NotificationManager) getSystemService(NOTIFICATION_SERVICE)).notify(PrayerNotif.ID, n); } catch (Throwable ignored) { }
        }
        PrayerNotifWatch.schedule(this, 30 * 60000L);
        return START_STICKY;
    }

    /** Swiped out of recents or killed by the vendor: come back within seconds. */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        PrayerNotifWatch.schedule(this, 3000L);
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        if (PrayerNotif.on(this)) {
            PrayerNotifWatch.schedule(this, 5000L);
        }
        super.onDestroy();
    }
}
