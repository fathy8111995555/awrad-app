package com.fathyoman.awrad;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;

/** Read-aloud playback (foreground service so it keeps going with the screen off)
 *  plus the foreground "download all" job. State is static; the page UI listens. */
public class NarrService extends Service {

    public static final String A_UPDATE = "com.fathyoman.awrad.narr.UPDATE";
    public static final String A_TOGGLE = "com.fathyoman.awrad.narr.TOGGLE";
    public static final String A_NEXT = "com.fathyoman.awrad.narr.NEXT";
    public static final String A_PREV = "com.fathyoman.awrad.narr.PREV";
    public static final String A_STOP = "com.fathyoman.awrad.narr.STOP";
    public static final String A_DLALL = "com.fathyoman.awrad.narr.DLALL";
    public static final String A_DLCANCEL = "com.fathyoman.awrad.narr.DLCANCEL";

    private static final String CHANNEL = "awrad_narr";
    private static final int ID = 7103;

    public interface Listener {
        void onState();
    }

    static Listener listener;
    static final Handler H = new Handler(Looper.getMainLooper());
    static Context app;
    static NarrService inst;

    public static String pageId;
    public static String title = "";
    public static JSONObject man;
    public static JSONArray chunks;
    public static int cur = -1;
    public static boolean playing;
    public static float speed = 1f;
    static boolean speedLoaded;
    static MediaPlayer mp;
    private static boolean resumeAfterFocus;
    private static AudioManager am;
    private static AudioManager.OnAudioFocusChangeListener focusL;

    // ------------------------------------------------------------------ state API

    public static void setListener(Listener l) {
        listener = l;
    }

    public static boolean loaded(String id) {
        return id != null && id.equals(pageId) && man != null;
    }

    public static boolean load(Context c, String id, String ttl) {
        app = c.getApplicationContext();
        if (!speedLoaded) {
            speed = app.getSharedPreferences("narr", 0).getFloat("speed", 1f);
            speedLoaded = true;
        }
        if (loaded(id)) {
            if (ttl != null) {
                title = ttl;
            }
            return true;
        }
        try {
            File mf = new File(Narr.dir(app, id), "manifest.json");
            java.io.FileInputStream in = new java.io.FileInputStream(mf);
            byte[] b = new byte[(int) mf.length()];
            int off = 0;
            while (off < b.length) {
                int n = in.read(b, off, b.length - off);
                if (n <= 0) {
                    break;
                }
                off += n;
            }
            in.close();
            JSONObject m = new JSONObject(new String(b, "UTF-8"));
            releasePlayer();
            man = m;
            chunks = m.getJSONArray("chunks");
            pageId = id;
            title = ttl == null ? "" : ttl;
            cur = -1;
            playing = false;
            return true;
        } catch (Throwable e) {
            Data.log("narr load: " + e);
            man = null;
            chunks = null;
            pageId = null;
            return false;
        }
    }

    public static int count() {
        return chunks == null ? 0 : chunks.length();
    }

    public static JSONObject chunk(int i) {
        return chunks == null ? null : chunks.optJSONObject(i);
    }

    public static int savedPos(Context c, String id) {
        return c.getSharedPreferences("narr", 0).getInt("pos_" + id, 0);
    }

    public static long totalMs() {
        long s = 0;
        for (int i = 0; i < count(); i++) {
            s += chunks.optJSONObject(i).optLong("durMs", 0);
        }
        return s;
    }

    public static long elapsedMs() {
        long s = 0;
        for (int i = 0; i < cur && i < count(); i++) {
            s += chunks.optJSONObject(i).optLong("durMs", 0);
        }
        if (mp != null) {
            try {
                s += mp.getCurrentPosition();
            } catch (Throwable ignored) {
            }
        }
        return s;
    }

    private static void startService(Context c, String action) {
        Intent it = new Intent(c, NarrService.class);
        it.setAction(action);
        try {
            if (Build.VERSION.SDK_INT >= 26) {
                c.startForegroundService(it);
            } else {
                c.startService(it);
            }
        } catch (Throwable e) {
            Data.log("narr start: " + e);
        }
    }

    private static boolean focus() {
        if (am == null) {
            am = (AudioManager) app.getSystemService(Context.AUDIO_SERVICE);
        }
        if (focusL == null) {
            focusL = new AudioManager.OnAudioFocusChangeListener() {
                @Override
                public void onAudioFocusChange(int f) {
                    if (f == AudioManager.AUDIOFOCUS_LOSS) {
                        resumeAfterFocus = false;
                        pause();
                    } else if (f == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                        if (playing) {
                            resumeAfterFocus = true;
                            pause();
                        }
                    } else if (f == AudioManager.AUDIOFOCUS_GAIN && resumeAfterFocus) {
                        resumeAfterFocus = false;
                        resume();
                    }
                }
            };
        }
        return am.requestAudioFocus(focusL, AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    }

    private static void releasePlayer() {
        if (mp != null) {
            try {
                mp.release();
            } catch (Throwable ignored) {
            }
            mp = null;
        }
        playing = false;
    }

    private static void applySpeed() {
        if (mp != null && Build.VERSION.SDK_INT >= 23) {
            try {
                boolean was = mp.isPlaying();
                android.media.PlaybackParams pp = new android.media.PlaybackParams();
                pp.setSpeed(speed);
                mp.setPlaybackParams(pp);
                if (!was && mp.isPlaying()) {
                    mp.pause();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    public static void setSpeed(float s) {
        speed = s;
        if (app != null) {
            app.getSharedPreferences("narr", 0).edit().putFloat("speed", s).apply();
        }
        applySpeed();
        changed();
    }

    /** Start playing chunk i (after the pack is loaded). */
    public static void play(Context c, int i) {
        app = c.getApplicationContext();
        if (chunks == null || chunks.length() == 0) {
            return;
        }
        i = Math.max(0, Math.min(i, chunks.length() - 1));
        releasePlayer();
        try {
            JSONObject k = chunks.getJSONObject(i);
            File f = new File(Narr.dir(app, pageId), k.getString("file"));
            focus();
            MediaPlayer m = new MediaPlayer();
            m.setAudioStreamType(AudioManager.STREAM_MUSIC);
            m.setDataSource(f.getAbsolutePath());
            m.setWakeMode(app, android.os.PowerManager.PARTIAL_WAKE_LOCK);
            m.prepare();
            mp = m;
            cur = i;
            app.getSharedPreferences("narr", 0).edit().putInt("pos_" + pageId, i).apply();
            m.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                @Override
                public void onCompletion(MediaPlayer x) {
                    if (cur + 1 < count()) {
                        play(app, cur + 1);
                    } else {
                        app.getSharedPreferences("narr", 0).edit().putInt("pos_" + pageId, 0).apply();
                        releasePlayer();
                        cur = -1;
                        changed();
                    }
                }
            });
            m.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                @Override
                public boolean onError(MediaPlayer x, int what, int extra) {
                    releasePlayer();
                    changed();
                    return true;
                }
            });
            m.start();
            playing = true;
            applySpeed();
            startService(app, A_UPDATE);
        } catch (Throwable e) {
            Data.log("narr play: " + e);
            releasePlayer();
        }
        changed();
    }

    public static void pause() {
        if (mp != null && playing) {
            try {
                mp.pause();
            } catch (Throwable ignored) {
            }
            playing = false;
            changed();
        }
    }

    public static void resume() {
        if (mp != null && !playing) {
            focus();
            try {
                mp.start();
                applySpeed();
                playing = true;
            } catch (Throwable ignored) {
            }
            changed();
        }
    }

    public static void toggle(Context c) {
        if (mp == null) {
            int start = cur >= 0 ? cur : savedPos(c, pageId);
            play(c, start);
        } else if (playing) {
            pause();
        } else {
            resume();
        }
    }

    public static void next(Context c) {
        if (chunks != null && cur + 1 < count()) {
            play(c, cur + 1);
        }
    }

    public static void prev(Context c) {
        if (chunks == null) {
            return;
        }
        // restart the current chunk when it is well in; otherwise go one back
        if (mp != null && mp.getCurrentPosition() > 2500) {
            play(c, cur);
        } else {
            play(c, Math.max(0, cur - 1));
        }
    }

    public static void stopAll(Context c) {
        releasePlayer();
        cur = -1;
        changed();
    }

    static boolean dlWanted(Context c) {
        return c.getApplicationContext().getSharedPreferences("awrad_narr_dl", 0).getBoolean("want", false);
    }

    static void setDlWanted(Context c, boolean v) {
        c.getApplicationContext().getSharedPreferences("awrad_narr_dl", 0).edit().putBoolean("want", v).apply();
    }

    public static void startDownloadAll(Context c) {
        startDownloadIds(c, null);
    }

    /** تنزيل مجموعة محددة من الصفحات (أو الكل لو ids == null) — 42623131. */
    public static void startDownloadIds(Context c, java.util.List<String> ids) {
        if (Narr.dlRunning) {
            return;
        }
        setDlWanted(c, true);
        Narr.dlCancel = false;
        Narr.dlRunning = true;
        Narr.dlDone = 0;
        Narr.dlOnly = ids == null ? null : new java.util.HashSet<String>(ids);
        if (ids == null) {
            Narr.dlTotal = Narr.missingCount(c);
            Narr.dlBytesTotal = Narr.missingBytes(c);
        } else {
            Narr.dlTotal = Narr.missingCountIn(c, ids);
            Narr.dlBytesTotal = Narr.missingBytesIn(c, ids);
        }
        Narr.dlBytes = 0;
        Narr.dlError = "";
        app = c.getApplicationContext();
        startService(app, A_DLALL);
    }

    public static void cancelDownloadAll() {
        Narr.dlCancel = true;
        if (app != null) {
            setDlWanted(app, false);
        }
    }

    static void changed() {
        H.post(new Runnable() {
            @Override
            public void run() {
                if (listener != null) {
                    listener.onState();
                }
                if (inst != null) {
                    inst.refreshNotif();
                }
            }
        });
    }

    // ----------------------------------------------------------------- service

    private BroadcastReceiver noisy;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        inst = this;
        noisy = new BroadcastReceiver() {
            @Override
            public void onReceive(Context c, Intent i) {
                pause();
            }
        };
        try {
            registerReceiver(noisy, new IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY));
        } catch (Throwable ignored) {
        }
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        app = getApplicationContext();
        String a = intent == null ? A_UPDATE : intent.getAction();
        if (A_TOGGLE.equals(a)) {
            toggle(this);
        } else if (A_NEXT.equals(a)) {
            next(this);
        } else if (A_PREV.equals(a)) {
            prev(this);
        } else if (A_STOP.equals(a)) {
            stopAll(this);
        } else if (A_DLCANCEL.equals(a)) {
            cancelDownloadAll();
        } else if (A_DLALL.equals(a) || (intent == null && dlWanted(this) && !Narr.dlRunning)) {
            if (!Narr.dlRunning) {
                Narr.dlCancel = false;
                Narr.dlRunning = true;
                Narr.dlError = "";
                setDlWanted(this, true);
            }
            runDownload();
        }
        if (mp == null && !Narr.dlRunning) {
            try {
                startForeground(ID, buildNotif());
            } catch (Throwable ignored) {
            }
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            startForeground(ID, buildNotif());
        } catch (Throwable ignored) {
        }
        return Narr.dlRunning ? START_STICKY : START_NOT_STICKY;
    }

    private static boolean dlThread;
    private android.os.PowerManager.WakeLock wl;
    private android.net.wifi.WifiManager.WifiLock wfl;

    private void runDownload() {
        if (dlThread) {
            return;
        }
        dlThread = true;
        try {
            android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
            wl = pm.newWakeLock(android.os.PowerManager.PARTIAL_WAKE_LOCK, "awrad:narrdl");
            wl.acquire(6 * 60 * 60 * 1000L);
            android.net.wifi.WifiManager wm = (android.net.wifi.WifiManager)
                    getApplicationContext().getSystemService(WIFI_SERVICE);
            if (wm != null) {
                wfl = wm.createWifiLock(android.net.wifi.WifiManager.WIFI_MODE_FULL_HIGH_PERF, "awrad:narrdl");
                wfl.acquire();
            }
        } catch (Throwable ignored) {
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Narr.refreshIndexBlocking(NarrService.this);
                    if (DlAll.wantBooks(NarrService.this)) {
                        DlAll.runBooks(NarrService.this);
                    }
                    if (!Narr.dlCancel) {
                        Narr.downloadAll(NarrService.this);
                    }
                } catch (Throwable e) {
                    Narr.dlError = String.valueOf(e.getMessage());
                }
                if (!Narr.dlCancel && Narr.dlError.length() == 0 && DlAll.bkErr.length() == 0) {
                    setDlWanted(NarrService.this, false);
                    DlAll.setWantBooks(NarrService.this, false);
                }
                if (Narr.dlCancel) {
                    DlAll.setWantBooks(NarrService.this, false);
                }
                Narr.mobileOk = false;
                Narr.dlRunning = false;
                Narr.dlOnly = null;
                dlThread = false;
                try {
                    if (wl != null && wl.isHeld()) {
                        wl.release();
                    }
                    if (wfl != null && wfl.isHeld()) {
                        wfl.release();
                    }
                } catch (Throwable ignored) {
                }
                changed();
            }
        }).start();
    }

    void refreshNotif() {
        if (mp == null && !Narr.dlRunning) {
            stopForeground(true);
            stopSelf();
            return;
        }
        try {
            startForeground(ID, buildNotif());
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onDestroy() {
        inst = null;
        try {
            unregisterReceiver(noisy);
        } catch (Throwable ignored) {
        }
        super.onDestroy();
    }

    private PendingIntent act(String action, int req) {
        Intent i = new Intent(this, NarrService.class);
        i.setAction(action);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getService(this, req, i, fl);
    }

    private Notification buildNotif() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "قراءة الأوراد بالصوت",
                    NotificationManager.IMPORTANCE_LOW);
            NotificationManager nm = getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(ch);
            }
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setSmallIcon(R.drawable.ic_audio).setShowWhen(false);
        if (mp != null) {
            Intent open = new Intent(this, PageActivity.class);
            open.putExtra("page", pageId);
            open.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP | Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
            int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
            b.setContentTitle(title.length() > 0 ? title : "قراءة بالصوت")
                    .setContentText(playing ? "بيتقرا دلوقتي" : "متوقف مؤقتًا")
                    .setContentIntent(PendingIntent.getActivity(this, 5, open, fl))
                    .setOngoing(playing);
            b.addAction(new Notification.Action.Builder(null, "السابق", act(A_PREV, 1)).build());
            b.addAction(new Notification.Action.Builder(null, playing ? "إيقاف مؤقت" : "تشغيل", act(A_TOGGLE, 2)).build());
            b.addAction(new Notification.Action.Builder(null, "التالي", act(A_NEXT, 3)).build());
            b.addAction(new Notification.Action.Builder(null, "إنهاء", act(A_STOP, 4)).build());
        } else {
            int pct = Narr.dlBytesTotal > 0 ? (int) (Narr.dlBytes * 100 / Narr.dlBytesTotal) : 0;
            b.setContentTitle("تنزيل الأصوات")
                    .setContentText(Narr.dlDone + " من " + Narr.dlTotal + " ورد")
                    .setOngoing(true)
                    .setProgress(100, pct, false);
            b.addAction(new Notification.Action.Builder(null, "إيقاف", act(A_DLCANCEL, 6)).build());
        }
        return b.build();
    }

    @Override
    public void onTaskRemoved(Intent rootIntent) {
        stopAll(this);
        stopSelf();
        super.onTaskRemoved(rootIntent);
    }
}
