package com.fathyoman.awrad;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** إشعار دائم اختياري (الافتراضي مُطفأ): الصلاة القادمة ووقتها وعدّاد تنازلي حي، ويظهر على شاشة القفل. */
final class PrayerNotif {
    private PrayerNotif() {
    }

    static final int ID = 7210;
    static final String CH = "awrad_pn";

    static boolean on(Context c) {
        return c.getApplicationContext().getSharedPreferences("pralert", 0).getBoolean("lockNotif", true);
    }

    static void setOffQuiet(Context c) {
        c.getApplicationContext().getSharedPreferences("pralert", 0).edit().putBoolean("lockNotif", false).apply();
    }

    static void set(Context c, boolean v) {
        c.getApplicationContext().getSharedPreferences("pralert", 0).edit().putBoolean("lockNotif", v).apply();
        update(c);
    }

    /** Posts the notification through a foreground service (cannot be swiped away on old Android; re-posted at once on Android 14+). */
    static void update(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (!on(c)) {
                try { c.stopService(new Intent(c, PrayerNotifService.class)); } catch (Throwable ignored) { }
                nm.cancel(ID);
                return;
            }
            if (Build.VERSION.SDK_INT >= 33
                    && c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                return;
            }
            try {
                Intent si = new Intent(c, PrayerNotifService.class);
                if (Build.VERSION.SDK_INT >= 26) {
                    c.startForegroundService(si);
                } else {
                    c.startService(si);
                }
            } catch (Throwable blocked) {
                // background start not allowed right now: plain ongoing notification, the service takes over next time
                Notification n = build(c);
                if (n != null) {
                    nm.notify(ID, n);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    static Notification build(Context c) {
        try {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            AwWidgets.init(c);
            long now = System.currentTimeMillis();
            long[] t = AwDial.instants();
            int ni = 0;
            for (int i = 0; i < t.length; i++) {
                if (t[i] > now) {
                    ni = i;
                    break;
                }
            }
            int cur = ni % 5;
            int day = ni / 5;
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel ch = new NotificationChannel(CH, "الصلاة القادمة (دائم)", NotificationManager.IMPORTANCE_LOW);
                ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CH) : new Notification.Builder(c);
            StringBuilder sb = new StringBuilder();
            for (int k = 0; k < 5; k++) {
                sb.append(AwNext.NAMES[k]).append("  ").append(AwDial.fmt12(t[day * 5 + k]));
                if (k < 4) {
                    sb.append("\n");
                }
            }
            b.setSmallIcon(R.drawable.ic_stat_awrad).setColor(0xFF0B7A5A)
                    .setContentTitle("التالي  " + AwNext.NAMES[cur])
                    .setContentText(AwDial.fmt12(t[ni]))
                    .setStyle(new Notification.BigTextStyle().bigText(sb.toString()))
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setShowWhen(true)
                    .setWhen(t[ni])
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setCategory(Notification.CATEGORY_STATUS)
                    .setContentIntent(AwWidgets.openWeb(c, 52, "sidebarGo('plus');AWP.go('pray')"));
            if (Build.VERSION.SDK_INT >= 24) {
                b.setUsesChronometer(true);
                b.setChronometerCountDown(true);
                // card design (Fathy 48959663): mosque art, big time, gold countdown on a green-gold card
                String ttl = AwNext.NAMES[cur]; // cream card: name only, "الآن" is a static label
                String tm = AwDial.fmt12(t[ni]);
                long base = android.os.SystemClock.elapsedRealtime() + (t[ni] - now);
                android.widget.RemoteViews small = new android.widget.RemoteViews(c.getPackageName(), R.layout.notif_next);
                small.setTextViewText(R.id.t, ttl);
                small.setTextViewText(R.id.s, tm);
                small.setChronometerCountDown(R.id.ch, true);
                small.setChronometer(R.id.ch, base, null, true);
                android.widget.RemoteViews big = new android.widget.RemoteViews(c.getPackageName(), R.layout.notif_next_big);
                big.setTextViewText(R.id.t, ttl);
                big.setTextViewText(R.id.s, tm);
                big.setChronometerCountDown(R.id.ch, true);
                big.setChronometer(R.id.ch, base, null, true);
                int[] pid = {R.id.p0, R.id.p1, R.id.p2, R.id.p3, R.id.p4};
                for (int k = 0; k < 5; k++) {
                    big.setTextViewText(pid[k], AwNext.NAMES[k] + "\n" + AwDial.fmt12(t[day * 5 + k]));
                    big.setTextColor(pid[k], k == cur ? 0xFF1D1B16 : 0xFF5A5547);
                    big.setInt(pid[k], "setBackgroundResource", k == cur ? R.drawable.chip_cur : 0);
                }
                // fully custom (no decorated style): the card fills the whole notification width,
                // no icon gutter on either side (Fathy 49173734/49174381)
                // inflate locally first: a bad RemoteViews layout must never crash the app
                // (49405606 crash via parent: disallowed <View> in notif_next). On failure the
                // standard title/text/chronometer notification above is posted instead.
                boolean customOk = true;
                try {
                    small.apply(c, null);
                    big.apply(c, null);
                } catch (Throwable inflateFail) {
                    customOk = false;
                }
                if (customOk) {
                    b.setCustomContentView(small);
                    b.setCustomBigContentView(big);
                }
            }
            Intent st = new Intent(c, SettingsActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent sp = PendingIntent.getActivity(c, 53, st, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_gear), "الإعدادات", sp).build());
            Intent off = new Intent(c, PrayerNotifService.class).setAction(PrayerNotifService.ACT_OFF);
            Intent back = new Intent(c, PrayerNotifService.class).setAction(PrayerNotifService.ACT_REPOST);
            int pf = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
            PendingIntent offPi = Build.VERSION.SDK_INT >= 26 ? PendingIntent.getForegroundService(c, 54, off, pf) : PendingIntent.getService(c, 54, off, pf);
            PendingIntent backPi = Build.VERSION.SDK_INT >= 26 ? PendingIntent.getForegroundService(c, 55, back, pf) : PendingIntent.getService(c, 55, back, pf);
            b.addAction(new Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(c, R.drawable.ic_gear), "\u0625\u064A\u0642\u0627\u0641 \u0647\u0630\u0627 \u0627\u0644\u0625\u0634\u0639\u0627\u0631", offPi).build());
            b.setDeleteIntent(backPi);
            AwNext.arm(c, t[ni]);
            return b.build();
        } catch (Throwable ignored) {
            return null;
        }
    }
}
