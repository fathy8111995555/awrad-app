package com.fathyoman.awrad;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;

import org.json.JSONObject;

/**
 * Keeps playback alive with a small control notification (feature-list
 * section 5: تشغيل في الخلفية مع إشعار تحكم): play/pause, next, previous,
 * and stop, plus a tap that opens the audio library.
 */
public class AudioService extends Service {

    public static final String ACTION_UPDATE = "com.fathyoman.awrad.audio.UPDATE";
    public static final String ACTION_TOGGLE = "com.fathyoman.awrad.audio.TOGGLE";
    public static final String ACTION_NEXT = "com.fathyoman.awrad.audio.NEXT";
    public static final String ACTION_PREV = "com.fathyoman.awrad.audio.PREV";
    public static final String ACTION_STOP = "com.fathyoman.awrad.audio.STOP";

    private static final String CHANNEL = "awrad_audio";
    private static final int ID = 7101;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? ACTION_UPDATE : intent.getAction();
        if (ACTION_TOGGLE.equals(action)) {
            Player.toggle(this);
        } else if (ACTION_NEXT.equals(action)) {
            Player.next(this);
        } else if (ACTION_PREV.equals(action)) {
            Player.prev(this);
        } else if (ACTION_STOP.equals(action)) {
            Player.stop(this);
            stopSelf();
            return START_NOT_STICKY;
        }
        if (Player.current() == null) {
            stopSelf();
            return START_NOT_STICKY;
        }
        Notification n = buildNotification();
        try {
            startForeground(ID, n);
        } catch (Throwable ignored) {
        }
        return START_STICKY;
    }

    private Notification buildNotification() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "تشغيل الصوتيات",
                    NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(ch);
            }
        }

        JSONObject item = Player.current();
        String title = item == null ? "الصوتيات" : item.optString("label", "الصوتيات");
        boolean playing = Player.playing();

        Intent open = new Intent(this, AudioLibraryActivity.class);
        PendingIntent openPi = PendingIntent.getActivity(this, 0, open, mut(0));

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL)
                : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_audio)
                .setContentTitle(title)
                .setContentText(playing ? "يُشغَّل الآن" : "متوقف مؤقتًا")
                .setContentIntent(openPi)
                .setOngoing(playing)
                .setShowWhen(false);

        b.addAction(new Notification.Action.Builder(null, "السابق",
                serviceIntent(ACTION_PREV, 1)).build());
        b.addAction(new Notification.Action.Builder(null, playing ? "إيقاف مؤقت" : "تشغيل",
                serviceIntent(ACTION_TOGGLE, 2)).build());
        b.addAction(new Notification.Action.Builder(null, "التالي",
                serviceIntent(ACTION_NEXT, 3)).build());
        b.addAction(new Notification.Action.Builder(null, "إنهاء",
                serviceIntent(ACTION_STOP, 4)).build());
        return b.build();
    }

    private PendingIntent serviceIntent(String action, int req) {
        Intent i = new Intent(this, AudioService.class);
        i.setAction(action);
        return PendingIntent.getService(this, req, i, mut(PendingIntent.FLAG_UPDATE_CURRENT));
    }

    private int mut(int base) {
        return Build.VERSION.SDK_INT >= 23 ? base | PendingIntent.FLAG_IMMUTABLE : base;
    }

    /** Re-posts the notification after a toggle so the actions stay truthful. */
    @Override
    public void onTaskRemoved(Intent rootIntent) {
        Player.stop(this);
        stopSelf();
        super.onTaskRemoved(rootIntent);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
    }
}
