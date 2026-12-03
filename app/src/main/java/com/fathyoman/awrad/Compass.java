package com.fathyoman.awrad;

import android.content.Context;
import android.hardware.GeomagneticField;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.webkit.ValueCallback;

/** Native heading source for the prayer page compass: rotation vector (or accelerometer + magnetometer), pushed into the page. */
public final class Compass implements SensorEventListener {
    private static Compass inst;
    private SensorManager sm;
    private boolean fusion;
    private float[] gr = new float[3], mg = new float[3];
    private boolean hg, hm;
    private final float[] r = new float[9], r2 = new float[9], o = new float[3];
    private long last;
    private int acc = 3;
    private float decl;

    private Compass() {
    }

    static synchronized boolean start(final Context c) {
        if (inst != null) {
            return true;
        }
        final Compass k = new Compass();
        k.sm = (SensorManager) c.getSystemService(Context.SENSOR_SERVICE);
        if (k.sm == null) {
            return false;
        }
        try {
            k.decl = new GeomagneticField((float) Extras.cityLat(), (float) Extras.cityLon(), 0f,
                    System.currentTimeMillis()).getDeclination();
        } catch (Throwable e) {
            k.decl = 0;
        }
        Sensor rv = k.sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        Sensor ac = k.sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        Sensor mf = k.sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
        if (rv == null && (ac == null || mf == null)) {
            return false;
        }
        k.fusion = rv != null;
        inst = k;
        new Handler(Looper.getMainLooper()).post(new Runnable() {
            @Override
            public void run() {
                if (k.fusion) {
                    k.sm.registerListener(k, k.sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR), SensorManager.SENSOR_DELAY_GAME);
                } else {
                    k.sm.registerListener(k, k.sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_GAME);
                    k.sm.registerListener(k, k.sm.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD), SensorManager.SENSOR_DELAY_GAME);
                }
            }
        });
        return true;
    }

    static synchronized void stop() {
        final Compass k = inst;
        inst = null;
        if (k != null) {
            new Handler(Looper.getMainLooper()).post(new Runnable() {
                @Override
                public void run() {
                    try {
                        k.sm.unregisterListener(k);
                    } catch (Throwable ignored) {
                    }
                }
            });
        }
    }

    @Override
    public void onAccuracyChanged(Sensor s, int a) {
        acc = a;
    }

    @Override
    public void onSensorChanged(SensorEvent e) {
        if (e.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            SensorManager.getRotationMatrixFromVector(r, e.values);
        } else if (e.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            gr = lp(gr, e.values, hg);
            hg = true;
            if (!hm) {
                return;
            }
            if (!SensorManager.getRotationMatrix(r, null, gr, mg)) {
                return;
            }
        } else if (e.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            mg = lp(mg, e.values, hm);
            hm = true;
            return;
        } else {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - last < 33) {
            return;
        }
        last = now;
        float[] m = r;
        if (Math.abs(r[8]) < 0.6f) { // phone held upright: look along the back camera
            SensorManager.remapCoordinateSystem(r, SensorManager.AXIS_X, SensorManager.AXIS_Z, r2);
            m = r2;
        }
        SensorManager.getOrientation(m, o);
        float h = (float) Math.toDegrees(o[0]) + decl;
        h = (h % 360f + 360f) % 360f;
        final String js = "window.awHd&&awHd(" + String.format(java.util.Locale.US, "%.1f", h) + "," + acc + ")";
        ToolsActivity.evalJs(js, new ValueCallback<String>() {
            @Override
            public void onReceiveValue(String v) {
            }
        });
    }

    private static float[] lp(float[] old, float[] nu, boolean has) {
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            out[i] = has ? old[i] + 0.15f * (nu[i] - old[i]) : nu[i];
        }
        return out;
    }
}
