package com.fathyoman.awrad;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Shows one Hijri occasion reminder as a system notification. */
public class HijriAlarmReceiver extends BroadcastReceiver {

    public static final String CHANNEL = "awrad-hijri";

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Data.init(context);
            String id = intent.getStringExtra("id");
            String title = Reminders.substituteName(intent.getStringExtra("title"));
            String text = Reminders.personalize(intent.getStringExtra("text"));
            if (id == null) {
                return;
            }
            NotificationManager nm =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) {
                return;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                nm.createNotificationChannel(new NotificationChannel(CHANNEL, "مناسبات هجرية",
                        NotificationManager.IMPORTANCE_HIGH));
            }
            Intent open = new Intent(context, MainActivity.class);
            open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= 23) {
                flags |= PendingIntent.FLAG_IMMUTABLE;
            }
            PendingIntent pi = PendingIntent.getActivity(context, id.hashCode(), open, flags);
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(context, CHANNEL) : new Notification.Builder(context);
            b.setSmallIcon(R.drawable.ic_stat_awrad).setColor(0xFF0B7A5A)
                    .setContentTitle(title == null || title.length() == 0 ? "مناسبة هجرية" : title)
                    .setContentText(text)
                    .setStyle(new Notification.BigTextStyle().bigText(text))
                    .setAutoCancel(true)
                    .setContentIntent(pi);
            if (Build.VERSION.SDK_INT < 26) {
                b.setPriority(Notification.PRIORITY_HIGH).setDefaults(Notification.DEFAULT_ALL);
            }
            nm.notify(("hj" + id).hashCode(), b.build());
        } catch (Throwable e) {
            Data.log("hijri alarm fire: " + e);
        }
    }
}
