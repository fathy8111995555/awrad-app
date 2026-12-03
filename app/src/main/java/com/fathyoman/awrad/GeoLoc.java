package com.fathyoman.awrad;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;

/** Device location for the prayer page. Synchronous snapshot: permission state plus the best known fix.
 *  A permission is asked once, with a reason dialog; a one-shot update refreshes the cache for the next read. */
final class GeoLoc {
    private static boolean dlgOpen, asked;
    private static Location cached;

    private static boolean granted(Context c) {
        return Build.VERSION.SDK_INT < 23
                || c.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /** JSON: {"perm":"granted|asked|denied","lat":..,"lng":..,"src":"gps|none"} */
    static String snapshot(final Activity a) {
        try {
            Context app = a != null ? a.getApplicationContext() : Extras.app();
            if (!granted(app)) {
                if (dlgOpen) return "{\"perm\":\"asked\"}";
                if (asked || a == null) return "{\"perm\":\"denied\"}";
                dlgOpen = true;
                asked = true;
                a.runOnUiThread(new Runnable() {
                    public void run() {
                        try {
                            new ImgBuilder(a).setMessage("لحساب مواقيت الصلاة واتجاه القبلة لمكانك الحالي يحتاج التطبيق إلى موقع جهازك. لا يُرسل الموقع إلى أي جهة.")
                                    .setPositiveButton("السماح", new DialogInterface.OnClickListener() {
                                        public void onClick(DialogInterface d, int x) {
                                            dlgOpen = false;
                                            if (Build.VERSION.SDK_INT >= 23) {
                                                a.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,
                                                        Manifest.permission.ACCESS_FINE_LOCATION}, 88);
                                            }
                                        }
                                    }).setNegativeButton("لاحقًا", new DialogInterface.OnClickListener() {
                                        public void onClick(DialogInterface d, int x) { dlgOpen = false; }
                                    }).setOnCancelListener(new DialogInterface.OnCancelListener() {
                                        public void onCancel(DialogInterface d) { dlgOpen = false; }
                                    }).show();
                        } catch (Throwable e) { dlgOpen = false; }
                    }
                });
                return "{\"perm\":\"asked\"}";
            }
            LocationManager lm = (LocationManager) app.getSystemService(Context.LOCATION_SERVICE);
            Location best = cached;
            for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
                try {
                    Location l = lm.getLastKnownLocation(p);
                    if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
                } catch (Throwable ignored) { }
            }
            refresh(lm);
            if (best == null) return "{\"perm\":\"granted\",\"src\":\"none\"}";
            cached = best;
            return "{\"perm\":\"granted\",\"src\":\"gps\",\"lat\":" + best.getLatitude() + ",\"lng\":" + best.getLongitude() + "}";
        } catch (Throwable e) {
            return "{\"perm\":\"denied\"}";
        }
    }

    private static void refresh(LocationManager lm) {
        for (String p : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER}) {
            try {
                if (!lm.isProviderEnabled(p)) continue;
                lm.requestSingleUpdate(p, new LocationListener() {
                    public void onLocationChanged(Location l) { cached = l; }
                    public void onStatusChanged(String s, int i, Bundle b) { }
                    public void onProviderEnabled(String s) { }
                    public void onProviderDisabled(String s) { }
                }, Looper.getMainLooper());
                return;
            } catch (Throwable ignored) { }
        }
    }
}
