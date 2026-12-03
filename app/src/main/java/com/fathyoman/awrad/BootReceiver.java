package com.fathyoman.awrad;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** After a reboot the daily reminders are armed again. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Data.init(context);
            Extras.init(context);
            Extras.rescheduleAll();
            HijriAlarm.rescheduleAll(context);
            PrayerAlerts.schedule(context);
            PrayerNotif.update(context);
            AwNext.refreshAll(context);
            Absence.reschedule(context);
        } catch (Throwable ignored) {
        }
    }
}
