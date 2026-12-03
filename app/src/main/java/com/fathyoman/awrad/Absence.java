package com.fathyoman.awrad;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;

/** Absence reminder (Fathy, 42698221 + 42701504 + 42702800 + 42705622): the 3-day and
 *  5-day gaps apply once in a lifetime, then the gap is 7 days forever. The stage is
 *  persisted permanently and NEVER resets on open: first absence notifies after 3 days,
 *  the second absence (after the user opened once) after 5 days, and every later absence
 *  after 7 days. While an absence continues, the notification repeats once every 7 days
 *  until the app is opened. Every interval counts from the last open (or last fire).
 *  Sound honors the reminder sound mode (default/silent/vibrate). */
public final class Absence {

    static final String ACTION = "com.fathyoman.awrad.ABSENCE_FIRE";
    private static final long DAY = 24L * 60 * 60 * 1000;
    private static final long[] GAPS = {3 * DAY, 5 * DAY, 7 * DAY};

    private Absence() {
    }

    /** Notification text: admin override first, otherwise the bundled verses asset. */
    public static String currentText(Context c) {
        Data.init(c);
        String t = Data.absenceText();
        if (t != null && t.trim().length() > 0) {
            return t.trim();
        }
        StringBuilder sb = new StringBuilder();
        try {
            InputStream in = c.getAssets().open("text/absence_notice.txt");
            BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(line);
            }
            br.close();
        } catch (Throwable e) {
            Data.log("absence text: " + e);
        }
        return sb.toString().trim();
    }

    /** Called on every activity resume: the count restarts from the last open, but the
     *  stage keeps its lifetime progress — the next absence uses the current stage's gap
     *  (Fathy 42705622). */
    public static void noteOpen(Context c) {
        try {
            Data.init(c);
            int stage = Math.min(Data.absenceStage(), GAPS.length - 1);
            arm(c, System.currentTimeMillis() + GAPS[stage]);
        } catch (Throwable e) {
            Data.log("absence noteOpen: " + e);
        }
    }

    /** Re-arm after reboot from the stored absolute fire time; fire at once if overdue. */
    public static void reschedule(Context c) {
        try {
            Data.init(c);
            long at = Data.absenceAt();
            if (at <= 0) {
                noteOpen(c);
                return;
            }
            if (at <= System.currentTimeMillis() + 60_000L) {
                fire(c);
            } else {
                arm(c, at);
            }
        } catch (Throwable e) {
            Data.log("absence reschedule: " + e);
        }
    }

    /** Arms the one-shot alarm at an absolute time; replaces any pending one. */
    static void arm(Context c, long at) {
        try {
            Data.init(c);
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            if (am == null) {
                return;
            }
            PendingIntent pi = pi(c);
            if (!Data.absenceOn()) {
                Data.setAbsenceAt(0L);
                am.cancel(pi);
                return;
            }
            Data.setAbsenceAt(at);
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else if (Build.VERSION.SDK_INT >= 23) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } else {
                am.setExact(AlarmManager.RTC_WAKEUP, at, pi);
            }
        } catch (Throwable e) {
            Data.log("absence arm: " + e);
        }
    }

    /** Alarm fired: post the notification, advance the stage once in a lifetime
     *  (capped at the last one), and re-arm on the steady 7-day repeat while the
     *  absence continues (Fathy 42705622). */
    static void fire(Context c) {
        try {
            Data.init(c);
            Extras.init(c);
            if (!Data.absenceOn()) {
                return;
            }
            int stage = Math.min(Data.absenceStage(), GAPS.length - 1);
            String text = currentText(c);
            if (text.length() == 0) {
                return;
            }
            final int sndMode = Reminders.sound(c);
            String channel = sndMode == 1 ? Reminders.CHANNEL_SILENT
                    : sndMode == 2 ? Reminders.CHANNEL_VIBRATE : ReminderReceiver.CHANNEL;

            NotificationManager nm =
                    (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                NotificationChannel def = new NotificationChannel(ReminderReceiver.CHANNEL,
                        "تذكير الأوراد", NotificationManager.IMPORTANCE_HIGH);
                nm.createNotificationChannel(def);
                NotificationChannel silent = new NotificationChannel(Reminders.CHANNEL_SILENT,
                        "تذكير الأوراد (صامت)", NotificationManager.IMPORTANCE_LOW);
                silent.setSound(null, null);
                nm.createNotificationChannel(silent);
                NotificationChannel vibrate = new NotificationChannel(Reminders.CHANNEL_VIBRATE,
                        "تذكير الأوراد (اهتزاز)", NotificationManager.IMPORTANCE_HIGH);
                vibrate.setSound(null, null);
                nm.createNotificationChannel(vibrate);
            }

            Intent open = new Intent(c, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getActivity(c, "absence".hashCode(), open, flags);

            Notification.Builder b;
            if (Build.VERSION.SDK_INT >= 26) {
                b = new Notification.Builder(c, channel);
            } else {
                b = new Notification.Builder(c);
            }
            b.setSmallIcon(R.drawable.ic_stat_awrad).setColor(0xFF0B7A5A)
                    .setContentTitle(c.getString(R.string.app_name))
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            if (sndMode == 2 || sndMode == 0) {
                b.setVibrate(new long[]{0, 200, 100, 200});
            }
            if (Build.VERSION.SDK_INT < 26 && sndMode == 0) {
                b.setPriority(Notification.PRIORITY_HIGH);
            }
            nm.notify("absence".hashCode(), b.build());
            Extras.audit("absence notification shown stage " + stage);

            Data.setAbsenceStage(Math.min(stage + 1, GAPS.length - 1));
            arm(c, System.currentTimeMillis() + GAPS[GAPS.length - 1]); // تكرار كل ٧ أيام
        } catch (Throwable e) {
            Data.log("absence fire: " + e);
        }
    }

    private static PendingIntent pi(Context c) {
        Intent i = new Intent(c, AbsenceReceiver.class);
        i.setAction(ACTION);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) {
            flags |= PendingIntent.FLAG_IMMUTABLE;
        }
        return PendingIntent.getBroadcast(c, "absence".hashCode(), i, flags);
    }
}
