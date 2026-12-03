package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.MediaPlayer;
import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/** Quran recitation for the surah pages: five reciters, per-ayah files from everyayah.com.
 *  Nothing is bundled and nothing downloads unless the user taps download for a reciter and surah. */
final class Recite {
    static final String BASE = "https://everyayah.com/data/";
    static final String[] NAME = {"عبد الباسط عبد الصمد", "محمد صديق المنشاوي", "محمود خليل الحصري",
            "مصطفى إسماعيل", "محمود علي البنا"};
    static final String[] SHORT = {"عبد الباسط", "المنشاوي", "الحصري", "مصطفى إسماعيل", "علي البنا"};
    static final String[] FOLDER = {"Abdul_Basit_Murattal_64kbps", "Minshawy_Murattal_128kbps", "Husary_64kbps",
            "Mustafa_Ismail_48kbps", "mahmoud_ali_al_banna_32kbps"};
    static final int FALLBACK = 1;
    /** Reciters whose per-ayah set is incomplete on everyayah: one file per surah from mp3quran.net. */
    static final String[] WHOLE = {null, null, null, "https://cdn.mp3quran.net/audio/mustafa-ismail/r1/", null};

    static boolean whole(int r) {
        return WHOLE[r] != null;
    }

    static File wf(Context c, int r, int s) {
        return new File(dir(c, r), String.format(java.util.Locale.US, "%03d.mp3", s));
    }

    static String wurl(int r, int s) {
        return WHOLE[r] + String.format(java.util.Locale.US, "%03d.mp3", s);
    }

    interface Listener {
        void onAyah(int ayah);

        void onState(boolean playing);
    }

    interface Done {
        void run(long value);
    }

    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newFixedThreadPool(3);
    private static MediaPlayer mp;
    private static int curSurah, curAyah, lastAyah, curReciter;
    private static boolean playing, paused;
    private static Listener listener;
    private static final AtomicBoolean cancel = new AtomicBoolean(false);

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("recite", Context.MODE_PRIVATE);
    }

    static int picked(Context c) {
        int r = sp(c).getInt("r", FALLBACK);
        return r < 0 || r >= NAME.length ? FALLBACK : r;
    }

    static void pick(Context c, int r) {
        sp(c).edit().putInt("r", r).apply();
    }

    static String file(int s, int a) {
        return String.format(java.util.Locale.US, "%03d%03d.mp3", s, a);
    }

    static File dir(Context c, int r) {
        File d = new File(new File(c.getApplicationContext().getFilesDir(), "recite"), FOLDER[r]);
        d.mkdirs();
        return d;
    }

    static boolean downloaded(Context c, int r, int s, int n) {
        if (whole(r)) {
            return wf(c, r, s).length() > 0;
        }
        File d = dir(c, r);
        for (int a = 1; a <= n; a++) {
            File f = new File(d, file(s, a));
            if (!f.exists() || f.length() == 0) {
                return false;
            }
        }
        return n > 0;
    }

    static long bytesOnDisk(Context c, int r, int s, int n) {
        long t = 0;
        if (whole(r)) {
            return wf(c, r, s).length();
        }
        File d = dir(c, r);
        for (int a = 1; a <= n; a++) {
            t += new File(d, file(s, a)).length();
        }
        return t;
    }

    static void delete(Context c, int r, int s, int n) {
        if (whole(r)) {
            wf(c, r, s).delete();
            return;
        }
        File d = dir(c, r);
        for (int a = 1; a <= n; a++) {
            new File(d, file(s, a)).delete();
        }
    }

    static String size(long b) {
        if (b < 1024 * 1024) {
            return Math.max(1, b / 1024) + " ك.ب";
        }
        return String.format(java.util.Locale.US, "%.1f", b / 1048576.0) + " م.ب";
    }

    /** Size of a whole surah for this reciter (HEAD requests only). -1 = not available on the server. */
    static void sizeOf(final Context c, final int r, final int s, final int n, final Done done) {
        final String key = "sz_" + r + "_" + s;
        long known = sp(c).getLong(key, 0);
        if (known != 0) {
            done.run(known);
            return;
        }
        IO.execute(new Runnable() {
            public void run() {
                long total = 0;
                try {
                    if (whole(r)) {
                        HttpURLConnection h = (HttpURLConnection) new URL(wurl(r, s)).openConnection();
                        h.setRequestMethod("HEAD");
                        h.setConnectTimeout(8000);
                        h.setReadTimeout(8000);
                        total = h.getResponseCode() == 200 ? Math.max(0, h.getContentLengthLong()) : -1;
                        h.disconnect();
                    } else for (int a = 1; a <= n; a++) {
                        HttpURLConnection h = (HttpURLConnection) new URL(BASE + FOLDER[r] + "/" + file(s, a)).openConnection();
                        h.setRequestMethod("HEAD");
                        h.setConnectTimeout(8000);
                        h.setReadTimeout(8000);
                        if (h.getResponseCode() != 200) {
                            total = -1;
                            break;
                        }
                        total += Math.max(0, h.getContentLengthLong());
                        h.disconnect();
                    }
                } catch (Throwable e) {
                    total = 0; // offline: unknown, ask again later
                }
                final long t = total;
                if (t != 0) {
                    sp(c).edit().putLong(key, t).apply();
                }
                UI.post(new Runnable() {
                    public void run() {
                        done.run(t);
                    }
                });
            }
        });
    }

    interface Progress {
        void at(int done, int total);

        void end(boolean ok);
    }

    static void download(final Context c, final int r, final int s, final int n, final Progress p) {
        cancel.set(false);
        IO.execute(new Runnable() {
            public void run() {
                boolean ok = true;
                File d = dir(c, r);
                if (whole(r)) {
                    File f = wf(c, r, s);
                    File tmp = new File(d, f.getName() + ".part");
                    try {
                        HttpURLConnection h = (HttpURLConnection) new URL(wurl(r, s)).openConnection();
                        h.setConnectTimeout(10000);
                        h.setReadTimeout(15000);
                        if (h.getResponseCode() != 200) {
                            ok = false;
                        } else {
                            long len = Math.max(1, h.getContentLengthLong());
                            InputStream in = h.getInputStream();
                            FileOutputStream out = new FileOutputStream(tmp);
                            byte[] buf = new byte[16384];
                            long got = 0;
                            int k, last = -1;
                            while (ok && (k = in.read(buf)) > 0) {
                                if (cancel.get()) {
                                    ok = false;
                                    break;
                                }
                                out.write(buf, 0, k);
                                got += k;
                                int pc = (int) (got * 100 / len);
                                if (pc != last) {
                                    last = pc;
                                    post(p, pc, 100);
                                }
                            }
                            out.close();
                            in.close();
                            if (ok && !tmp.renameTo(f)) {
                                ok = false;
                            }
                        }
                    } catch (Throwable e) {
                        ok = false;
                    }
                    if (!ok) {
                        tmp.delete();
                    }
                    final boolean res0 = ok;
                    UI.post(new Runnable() {
                        public void run() {
                            p.end(res0);
                        }
                    });
                    return;
                }
                for (int a = 1; a <= n && ok; a++) {
                    if (cancel.get()) {
                        ok = false;
                        break;
                    }
                    File f = new File(d, file(s, a));
                    if (f.exists() && f.length() > 0) {
                        post(p, a, n);
                        continue;
                    }
                    File tmp = new File(d, file(s, a) + ".part");
                    try {
                        HttpURLConnection h = (HttpURLConnection) new URL(BASE + FOLDER[r] + "/" + file(s, a)).openConnection();
                        h.setConnectTimeout(10000);
                        h.setReadTimeout(15000);
                        if (h.getResponseCode() != 200) {
                            ok = false;
                            break;
                        }
                        InputStream in = h.getInputStream();
                        FileOutputStream out = new FileOutputStream(tmp);
                        byte[] buf = new byte[16384];
                        int k;
                        while ((k = in.read(buf)) > 0) {
                            out.write(buf, 0, k);
                        }
                        out.close();
                        in.close();
                        if (!tmp.renameTo(f)) {
                            ok = false;
                        }
                    } catch (Throwable e) {
                        ok = false;
                        tmp.delete();
                    }
                    post(p, a, n);
                }
                final boolean res = ok;
                UI.post(new Runnable() {
                    public void run() {
                        p.end(res);
                    }
                });
            }
        });
    }

    private static void post(final Progress p, final int a, final int n) {
        UI.post(new Runnable() {
            public void run() {
                p.at(a, n);
            }
        });
    }

    static void cancelDownload() {
        cancel.set(true);
    }

    // ---------------- playback

    /** The reciter that will actually play: the picked one if downloaded, else المنشاوي, else -1. */
    static int playable(Context c, int s, int n) {
        int r = picked(c);
        if (downloaded(c, r, s, n)) {
            return r;
        }
        if (downloaded(c, FALLBACK, s, n)) {
            return FALLBACK;
        }
        return -1;
    }

    static boolean isPlaying() {
        return playing;
    }

    static boolean isActive(int s) {
        return (playing || paused) && curSurah == s;
    }

    static void start(Context c, int s, int from, int n, int r, Listener l) {
        stop();
        listener = l;
        curSurah = s;
        curAyah = Math.max(1, from);
        lastAyah = n;
        curReciter = r;
        if (whole(r)) {
            playWhole(c.getApplicationContext(), from);
            return;
        }
        playAyah(c.getApplicationContext());
    }

    private static final Runnable TICK = new Runnable() {
        public void run() {
            try {
                if (mp != null && playing && wCum != null) {
                    int pos = mp.getCurrentPosition(), dur = Math.max(1, mp.getDuration());
                    double f = pos / (double) dur * wCum[wCum.length - 1];
                    int a = 1;
                    while (a < wCum.length - 1 && wCum[a] <= f) {
                        a++;
                    }
                    if (a != curAyah) {
                        curAyah = a;
                        if (listener != null) {
                            listener.onAyah(a);
                        }
                    }
                }
            } catch (Throwable ignored) { }
            if (playing) {
                UI.postDelayed(this, 300);
            }
        }
    };
    private static double[] wCum;

    /** Whole-surah file: the current ayah is estimated from the share of text played so far. */
    private static void playWhole(final Context c, int from) {
        try {
            Quran.init(c);
            wCum = new double[lastAyah + 1];
            for (int a = 1; a <= lastAyah; a++) {
                wCum[a] = wCum[a - 1] + Quran.ayah(curSurah, a).length() + 6;
            }
            mp = new MediaPlayer();
            mp.setDataSource(wf(c, curReciter, curSurah).getAbsolutePath());
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer m) {
                    stop();
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer m, int w, int e) {
                    stop();
                    return true;
                }
            });
            mp.prepare();
            if (from > 1 && from <= lastAyah) {
                mp.seekTo((int) (mp.getDuration() * (wCum[from - 1] / wCum[lastAyah])));
            }
            mp.start();
            playing = true;
            paused = false;
            if (listener != null) {
                listener.onAyah(curAyah);
                listener.onState(true);
            }
            UI.postDelayed(TICK, 300);
        } catch (Throwable e) {
            stop();
        }
    }

    private static void playAyah(final Context c) {
        try {
            if (curAyah > lastAyah) {
                stop();
                return;
            }
            File f = new File(dir(c, curReciter), file(curSurah, curAyah));
            if (mp == null) {
                mp = new MediaPlayer();
            }
            mp.reset();
            mp.setDataSource(f.getAbsolutePath());
            mp.setOnCompletionListener(new MediaPlayer.OnCompletionListener() {
                public void onCompletion(MediaPlayer m) {
                    curAyah++;
                    playAyah(c);
                }
            });
            mp.setOnErrorListener(new MediaPlayer.OnErrorListener() {
                public boolean onError(MediaPlayer m, int w, int e) {
                    stop();
                    return true;
                }
            });
            mp.prepare();
            mp.start();
            playing = true;
            paused = false;
            if (listener != null) {
                listener.onAyah(curAyah);
                listener.onState(true);
            }
        } catch (Throwable e) {
            stop();
        }
    }

    static void pause() {
        try {
            if (mp != null && playing) {
                mp.pause();
                playing = false;
                paused = true;
                if (listener != null) {
                    listener.onState(false);
                }
            }
        } catch (Throwable ignored) { }
    }

    static void resume() {
        try {
            if (mp != null && paused) {
                mp.start();
                playing = true;
                paused = false;
                if (whole(curReciter)) {
                    UI.postDelayed(TICK, 300);
                }
                if (listener != null) {
                    listener.onState(true);
                    listener.onAyah(curAyah);
                }
            }
        } catch (Throwable ignored) { }
    }

    static void stop() {
        try {
            if (mp != null) {
                mp.release();
            }
        } catch (Throwable ignored) { }
        mp = null;
        boolean was = playing || paused;
        playing = false;
        paused = false;
        Listener l = listener;
        listener = null;
        if (l != null && was) {
            l.onState(false);
        }
    }
}
