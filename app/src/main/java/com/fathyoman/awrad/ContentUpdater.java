package com.fathyoman.awrad;

import android.content.Context;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * فحص قناة المحتوى العامة (بدون توكن) وتنزيل تحديث الصفحات.
 *
 * content.json في إصدار content-latest من مستودع القناة:
 *   { "version": 3, "url": "https://.../tools.zip", "sha256": "...", "size": 1234567, "minVersionCode": 1408 }
 *
 * كل شيء هنا صامت: أي فشل (شبكة، حجم، بصمة، zip ناقص) لا يغيّر شيئًا ولا يُظهر رسالة.
 * التثبيت يسري من التشغيل التالي للصفحة، ولا يُعاد تحميل الصفحة أثناء الاستخدام.
 */
final class ContentUpdater {

    private static final String MANIFEST =
            "https://github.com/fathyoman/awrad-updates/releases/download/content-latest/content.json";
    private static final long MAX_ZIP = 40L * 1024 * 1024;
    private static final long MAX_MANIFEST = 64L * 1024;

    private ContentUpdater() {
    }

    /** يبدأ الفحص في الخلفية مرة واحدة لكل تشغيل. لا يرمي أي استثناء. */
    static void checkAsync(final Context c) {
        if (c == null) {
            return;
        }
        try {
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        check(c.getApplicationContext());
                    } catch (Throwable ignored) {
                    }
                }
            }, "aw-content");
            t.setDaemon(true);
            t.start();
        } catch (Throwable ignored) {
        }
    }

    static void check(Context c) {
        try {
            if (!Data.onWifi(c)) {
                // تحديث صغير، لكن لا نستهلك بيانات المستخدم بلا سبب
                return;
            }
            byte[] mb = get(MANIFEST, MAX_MANIFEST);
            if (mb == null) {
                return;
            }
            JSONObject m = new JSONObject(new String(mb, "UTF-8"));
            int version = m.optInt("version", 0);
            String url = m.optString("url", "");
            String sha = m.optString("sha256", "");
            long size = m.optLong("size", 0);
            int minVc = m.optInt("minVersionCode", 0);
            if (version <= 0 || url.length() == 0 || sha.length() == 0) {
                return;
            }
            if (minVc > 0 && Update.currentVersionCode(c) < minVc) {
                return; // المحتوى يحتاج APK أحدث
            }
            File base = ContentChannel.base(c.getFilesDir());
            if (version <= ContentChannel.version(base) || version <= Data.appliedContentVersion()) {
                return;
            }
            if (size > MAX_ZIP) {
                return;
            }
            File zip = new File(c.getFilesDir(), "content.zip");
            if (!download(url, zip, MAX_ZIP)) {
                //noinspection ResultOfMethodCallIgnored
                zip.delete();
                return;
            }
            String err = ContentChannel.install(base, zip, sha, version);
            //noinspection ResultOfMethodCallIgnored
            zip.delete();
            if (err == null) {
                Data.setAppliedContentVersion(version);
                Data.setContentBase(Update.currentVersionCode(c));
            }
        } catch (Throwable ignored) {
        }
    }

    private static boolean download(String url, File out, long max) {
        InputStream in = null;
        FileOutputStream os = null;
        try {
            HttpURLConnection cn = open(url);
            if (cn == null) {
                return false;
            }
            long len = cn.getContentLength();
            if (len > max) {
                cn.disconnect();
                return false;
            }
            in = cn.getInputStream();
            os = new FileOutputStream(out);
            byte[] buf = new byte[65536];
            long total = 0;
            int n;
            while ((n = in.read(buf)) > 0) {
                total += n;
                if (total > max) {
                    cn.disconnect();
                    return false;
                }
                os.write(buf, 0, n);
            }
            os.close();
            os = null;
            in.close();
            in = null;
            cn.disconnect();
            return total > 0;
        } catch (Throwable t) {
            return false;
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable ignored) {
            }
            try {
                if (os != null) {
                    os.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static byte[] get(String url, long max) {
        InputStream in = null;
        try {
            HttpURLConnection cn = open(url);
            if (cn == null) {
                return null;
            }
            in = cn.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
                if (out.size() > max) {
                    cn.disconnect();
                    return null;
                }
            }
            in.close();
            in = null;
            cn.disconnect();
            return out.toByteArray();
        } catch (Throwable t) {
            return null;
        } finally {
            try {
                if (in != null) {
                    in.close();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static HttpURLConnection open(String url) {
        try {
            HttpURLConnection cn = (HttpURLConnection) new URL(url).openConnection();
            cn.setConnectTimeout(15000);
            cn.setReadTimeout(30000);
            cn.setInstanceFollowRedirects(true);
            cn.setRequestProperty("User-Agent", "awrad-android");
            int code = cn.getResponseCode();
            if (code < 200 || code >= 300) {
                cn.disconnect();
                return null;
            }
            return cn;
        } catch (Throwable t) {
            return null;
        }
    }
}
