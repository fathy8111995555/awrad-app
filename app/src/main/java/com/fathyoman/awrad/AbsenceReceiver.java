package com.fathyoman.awrad;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires the absence reminder 3 days after the last app open (Fathy, 42698221). */
public class AbsenceReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Data.init(context);
            Absence.fire(context);
        } catch (Throwable e) {
            try {
                Data.log("absence receiver: " + e);
            } catch (Throwable ignored) {
            }
        }
    }
}
