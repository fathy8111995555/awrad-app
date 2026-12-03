package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.LruCache;

/** Shared cache for asset images (banners, photos). Reads through
 *  Data.readAssetBytes so applied content packs win over shipped assets. */
public final class Img {

    private static LruCache<String, Bitmap> cache;

    private Img() {
    }

    private static LruCache<String, Bitmap> cache() {
        if (cache == null) {
            cache = new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 8)) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount();
                }
            };
        }
        return cache;
    }

    public static Bitmap get(Context c, String path) {
        if (path == null || path.length() == 0) {
            return null;
        }
        Bitmap hit = cache().get(path);
        if (hit != null) {
            return hit;
        }
        try {
            byte[] raw = Data.readAssetBytes(path);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
            if (b != null) {
                cache().put(path, b);
            } else {
                Data.log("img decode failed: " + path + " bytes=" + (raw == null ? -1 : raw.length));
            }
            return b;
        } catch (Throwable e) {
            Data.log("img read failed: " + path + " " + e);
            return null;
        }
    }

    /** Decodes on a worker thread and hands the bitmap back on the UI thread. */
    public static void getAsync(final Context c, final String path, final android.os.Handler ui,
            final Callback cb) {
        Bitmap hit = cache().get(path);
        if (hit != null) {
            cb.on(hit);
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap b = get(c, path);
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.on(b);
                    }
                });
            }
        }, "img-decode").start();
    }

    /** فك مصغّر: يقرأ الأبعاد أولاً ويقلّل الصورة لقرب العرض المطلوب. */
    public static Bitmap getSized(Context c, String path, int maxW) {
        if (path == null || path.length() == 0) {
            return null;
        }
        String key = path + "@" + maxW;
        Bitmap hit = cache().get(key);
        if (hit != null) {
            return hit;
        }
        try {
            byte[] raw = Data.readAssetBytes(path);
            if (raw == null) {
                return null;
            }
            BitmapFactory.Options probe = new BitmapFactory.Options();
            probe.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(raw, 0, raw.length, probe);
            int sample = 1;
            int w = probe.outWidth;
            while (maxW > 0 && w / (sample * 2) >= maxW) {
                sample *= 2;
            }
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = sample;
            o.inPreferredConfig = Bitmap.Config.RGB_565;
            Bitmap b = BitmapFactory.decodeByteArray(raw, 0, raw.length, o);
            if (b != null) {
                cache().put(key, b);
            }
            return b;
        } catch (Throwable e) {
            Data.log("img sized read failed: " + path + " " + e);
            return null;
        }
    }

    public static void getSizedAsync(final Context c, final String path, final int maxW,
            final android.os.Handler ui, final Callback cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                final Bitmap b = getSized(c, path, maxW);
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.on(b);
                    }
                });
            }
        }, "img-decode").start();
    }

    public interface Callback {
        void on(Bitmap b);
    }

    public static int[] size(Context c, String path) {
        Bitmap b = get(c, path);
        return b == null ? null : new int[]{b.getWidth(), b.getHeight()};
    }
}
