package com.fathyoman.awrad;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/**
 * قناة تحديث عامة بلا أي توكن على أجهزة المستخدمين: المشرف ينشر نسخة الـAPK المثبتة
 * على هاتفه (بعد أن يحدّثها) إلى إصدار «app-latest» في مستودع awrad-updates العام
 * — ملف awrad.apk + apk.json فيه رقم النسخة والبصمة والحجم. بقية الأجهزة تقرأ
 * apk.json بلا رمز، وتنزّل الـAPK من رابط عام، وتتحقق من SHA-256 قبل أي تثبيت.
 * مستودع الكود يبقى خاصًا؛ الذي يُنشر هنا هو ملف التثبيت الموقّع فقط.
 */
final class UpdatePub {

    private static final String API = "https://api.github.com/repos/" + Publish.DEFAULT_REPO;
    private static final String TAG = "app-latest";

    private UpdatePub() {
    }

    // ----------------------------------------------------------------- auto-publish switch

    /** مفتاح النشر التلقائي: ملف auto-publish.json في awrad-updates. غيابه = مفعّل. null عند تعذّر القراءة. */
    static Boolean autoEnabled() {
        try {
            Publish.Resp r = Publish.http("GET", Publish.rawUrl(Publish.DEFAULT_REPO, "auto-publish.json"), null, null);
            if (r.code == 404) {
                return Boolean.TRUE;
            }
            if (r.code != 200) {
                return null;
            }
            return Boolean.valueOf(new JSONObject(new String(r.body, "UTF-8")).optBoolean("enabled", true));
        } catch (Throwable t) {
            return null;
        }
    }

    /** يكتب المفتاح بتوكن الكتابة المخزّن في التطبيق. يرجع null عند النجاح أو نص الخطأ. */
    static String setAuto(Context c, boolean on) {
        try {
            String token = Publish.tokenFor(c, Publish.repo(c));
            if (token == null || token.length() == 0) {
                return "لا يوجد توكن كتابة في هذا الهاتف";
            }
            JSONObject o = new JSONObject();
            o.put("enabled", on);
            o.put("ts", System.currentTimeMillis());
            Publish.putFile(Publish.repo(c), token, "auto-publish.json", o.toString(2).getBytes("UTF-8"),
                    on ? "auto-publish on" : "auto-publish off");
            return null;
        } catch (Exception e) {
            return Publish.errorText(e);
        }
    }

    // ----------------------------------------------------------------- user side (no token)

    private static final String DL = "https://github.com/" + Publish.DEFAULT_REPO + "/releases/download/" + TAG + "/";

    /** آخر سبب فشل (لعرضه للمستخدم بدل رسالة عامة). */
    static volatile String lastErr = "";

    private static byte[] getSmall(String url) throws Exception {
        Exception last = null;
        for (int i = 0; i < 3; i++) {
            try {
                java.net.HttpURLConnection c = (java.net.HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(20000);
                c.setRequestProperty("User-Agent", "awrad-app");
                c.setRequestProperty("Cache-Control", "no-cache");
                int code = c.getResponseCode();
                if (code == 404) {
                    c.disconnect();
                    return null;
                }
                if (code != 200) {
                    c.disconnect();
                    throw new Exception("HTTP " + code);
                }
                InputStream in = c.getInputStream();
                ByteArrayOutputStream o = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    o.write(buf, 0, n);
                }
                in.close();
                c.disconnect();
                return o.toByteArray();
            } catch (Exception e) {
                last = e;
                Thread.sleep(1500L << i);
            }
        }
        throw last == null ? new Exception("net") : last;
    }

    /** يقرأ apk.json المنشور (رابط مباشر بلا API ولا حدّ طلبات)، أو null عند غيابه/انقطاع الشبكة. */
    static JSONObject fetchInfo(Context c) {
        lastErr = "";
        try {
            byte[] b = getSmall(DL + "apk.json");
            if (b == null) {
                lastErr = "لا توجد نسخة منشورة بعد";
                return null;
            }
            return new JSONObject(new String(b, "UTF-8"));
        } catch (Throwable t) {
            lastErr = "تعذر الاتصال بقناة التحديث (" + t.getClass().getSimpleName() + ")";
            return null;
        }
    }

    /** صحيح لو ملف الـAPK المحلي يطابق بصمة النسخة المنشورة (قراءة متدفقة بلا تحميل كامل في الذاكرة). */
    static boolean shaOk(File f, String sha) {
        try {
            if (!f.isFile() || sha.length() == 0) {
                return false;
            }
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            FileInputStream in = new FileInputStream(f);
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            in.close();
            StringBuilder sb = new StringBuilder();
            for (byte x : md.digest()) {
                sb.append(String.format("%02x", x));
            }
            return sb.toString().equalsIgnoreCase(sha);
        } catch (Throwable t) {
            return false;
        }
    }

    /** ينزّل الـAPK المنشور بالاستئناف (يكمل من حيث وقف) ويتحقق من الحجم والبصمة قبل أن يعتمده. */
    static boolean download(Context c, JSONObject info, File out) {
        lastErr = "";
        File dl = new File(out.getParentFile(), "awrad-update.dl");
        try {
            String sha = info.optString("sha256");
            long size = info.optLong("size");
            if (sha.length() == 0) {
                lastErr = "بيانات النسخة ناقصة";
                return false;
            }
            Update.downloadResumable(c, DL + "awrad.apk", dl, 12);
            if (size > 0 && dl.length() != size) {
                //noinspection ResultOfMethodCallIgnored
                dl.delete();
                lastErr = "حجم الملف المنزَّل غير مطابق، أعد المحاولة";
                return false;
            }
            if (!shaOk(dl, sha)) {
                //noinspection ResultOfMethodCallIgnored
                dl.delete();
                lastErr = "بصمة الملف غير مطابقة، لم يُثبَّت شيء";
                return false;
            }
            if (out.exists() && !out.delete()) {
                lastErr = "تعذر استبدال الملف القديم";
                return false;
            }
            if (!dl.renameTo(out)) {
                lastErr = "تعذر حفظ الملف";
                return false;
            }
            return true;
        } catch (Throwable t) {
            lastErr = Update.friendly(t instanceof Exception ? (Exception) t : new Exception(t));
            return false;
        }
    }

    /** مشاركة رابط التحميل العام لآخر نسخة عبر مشاركة أندرويد (بلا توكنات ولا بيانات شخصية). */
    static void shareLink(android.app.Activity a) {
        try {
            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(android.content.Intent.EXTRA_TEXT, "تطبيق الأوراد الإخلاصية\n" + DL + "awrad.apk");
            a.startActivity(android.content.Intent.createChooser(i, "مشاركة"));
        } catch (Throwable e) {
            android.widget.Toast.makeText(a, "تعذّرت المشاركة", android.widget.Toast.LENGTH_LONG).show();
        }
    }

    /** يشارك آخر APK منشور في القناة العامة (لا نسخة الجهاز). بلا اتصال: يشارك الرابط العام. */
    static void shareApk(final android.app.Activity a) {
        android.widget.Toast.makeText(a, "جارٍ تجهيز آخر نسخة للمشاركة...", android.widget.Toast.LENGTH_SHORT).show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                try {
                    JSONObject pub = fetchInfo(a);
                    if (pub != null) {
                        File dst = new File(a.getCacheDir(), "Awrad.apk");
                        ok = shaOk(dst, pub.optString("sha256")) || download(a, pub, dst);
                    }
                } catch (Throwable e) {
                    ok = false;
                }
                final boolean fok = ok;
                a.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (!fok) {
                            android.widget.Toast.makeText(a, "تعذّر تنزيل آخر نسخة الآن، سأشارك رابط التحميل", android.widget.Toast.LENGTH_LONG).show();
                            shareLink(a);
                            return;
                        }
                        try {
                            android.content.Intent i = new android.content.Intent(android.content.Intent.ACTION_SEND);
                            i.setType("application/vnd.android.package-archive");
                            i.putExtra(android.content.Intent.EXTRA_STREAM, android.net.Uri.parse("content://" + ApkProvider.AUTHORITY + "/Awrad.apk"));
                            i.putExtra(android.content.Intent.EXTRA_TEXT, "تطبيق الأوراد الإخلاصية");
                            i.addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION);
                            a.startActivity(android.content.Intent.createChooser(i, "مشاركة"));
                        } catch (Throwable e) {
                            android.widget.Toast.makeText(a, "تعذّرت المشاركة", android.widget.Toast.LENGTH_LONG).show();
                        }
                    }
                });
            }
        }).start();
    }

    // ----------------------------------------------------------------- admin side (token)

    /** ينشر الـAPK المثبت حاليًا على هذا الهاتف. null عند النجاح، وإلا رسالة عربية. */
    static String publishApk(Context c, Publish.Progress prog) {
        try {
            String token = Publish.tokenFor(c, Publish.repo(c));
            if (token.length() == 0) {
                return "ألصق رمز الكتابة أولًا في شاشة النشر";
            }
            String src = c.getPackageManager().getApplicationInfo(c.getPackageName(), 0).publicSourceDir;
            File apk = new File(src);
            if (!apk.isFile()) {
                return "تعذر قراءة ملف التطبيق المثبت";
            }
            say(prog, "أقرأ ملف التطبيق…");
            byte[] data = readAll(apk);
            String sha = Publish.sha256(data);
            int vc = Update.currentVersionCode(c);

            say(prog, "أجهّز إصدار التحديثات…");
            JSONObject rel = findRelease(token);
            if (rel == null) {
                rel = createRelease(token);
            }
            long relId = rel.getLong("id");
            String upload = rel.optString("upload_url");
            int cut = upload.indexOf('{');
            if (cut > 0) {
                upload = upload.substring(0, cut);
            }

            say(prog, "أرفع نسخة التطبيق (" + (data.length / 1048576) + " ميجا)…");
            replaceAsset(token, relId, upload, "awrad.apk", data, "application/vnd.android.package-archive");

            JSONObject info = new JSONObject();
            info.put("versionCode", vc);
            info.put("sha256", sha);
            info.put("size", data.length);
            info.put("ts", System.currentTimeMillis());
            say(prog, "أنشر بطاقة النسخة…");
            replaceAsset(token, relId, upload, "apk.json", info.toString(2).getBytes("UTF-8"),
                    "application/json");
            return null;
        } catch (Exception e) {
            return Publish.errorText(e);
        }
    }

    // ----------------------------------------------------------------- github helpers

    private static JSONObject findRelease(String token) throws Exception {
        Publish.Resp r = Publish.http("GET", API + "/releases/tags/" + TAG, token, null);
        if (r.code == 404) {
            return null;
        }
        if (r.code != 200) {
            throw new Exception("HTTP " + r.code);
        }
        return new JSONObject(new String(r.body, "UTF-8"));
    }

    private static JSONObject createRelease(String token) throws Exception {
        JSONObject req = new JSONObject();
        req.put("tag_name", TAG);
        req.put("name", "آخر نسخة من التطبيق");
        req.put("body", "ينشرها المشرف من داخل التطبيق. apk.json تحمل رقم النسخة والبصمة.");
        Publish.Resp r = Publish.http("POST", API + "/releases", token, req.toString().getBytes("UTF-8"));
        if (r.code != 201) {
            throw new Exception("HTTP " + r.code);
        }
        return new JSONObject(new String(r.body, "UTF-8"));
    }

    private static String assetUrl(JSONObject rel, String name) {
        JSONArray assets = rel.optJSONArray("assets");
        if (assets == null) {
            return null;
        }
        for (int i = 0; i < assets.length(); i++) {
            JSONObject as = assets.optJSONObject(i);
            if (as != null && name.equals(as.optString("name"))) {
                return as.optString("browser_download_url");
            }
        }
        return null;
    }

    private static JSONArray listAssets(String token, long relId) throws Exception {
        Publish.Resp r = Publish.http("GET", API + "/releases/" + relId + "/assets?per_page=100",
                token, null);
        if (r.code != 200) {
            throw new Exception("HTTP " + r.code);
        }
        return new JSONArray(new String(r.body, "UTF-8"));
    }

    private static void replaceAsset(String token, long relId, String uploadBase, String name,
            byte[] data, String contentType) throws Exception {
        JSONArray assets = listAssets(token, relId);
        for (int i = 0; i < assets.length(); i++) {
            JSONObject as = assets.optJSONObject(i);
            if (as != null && name.equals(as.optString("name"))) {
                Publish.Resp d = Publish.http("DELETE", API + "/releases/assets/" + as.getLong("id"),
                        token, null);
                if (d.code != 204) {
                    throw new Exception("HTTP " + d.code);
                }
            }
        }
        String url = uploadBase + "assets?name=" + URLEncoder.encode(name, "UTF-8");
        for (int round = 0; round < 2; round++) {
            Publish.Resp r = httpBin(url, token, data, contentType);
            if (r.code == 201) {
                return;
            }
            if (r.code != 422 || round == 1) {
                throw new Exception("HTTP " + r.code);
            }
        }
    }

    private static Publish.Resp httpBin(String url, String token, byte[] body, String contentType)
            throws Exception {
        Exception last = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(20000);
                c.setReadTimeout(300000);
                c.setRequestMethod("POST");
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "awrad-app");
                c.setRequestProperty("Authorization", "Bearer " + token);
                c.setDoOutput(true);
                c.setRequestProperty("Content-Type", contentType);
                OutputStream os = c.getOutputStream();
                os.write(body);
                os.close();
                Publish.Resp r = new Publish.Resp();
                r.code = c.getResponseCode();
                InputStream in = r.code >= 400 ? c.getErrorStream() : c.getInputStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                if (in != null) {
                    byte[] buf = new byte[16384];
                    int n;
                    while ((n = in.read(buf)) > 0) {
                        out.write(buf, 0, n);
                    }
                    in.close();
                }
                r.body = out.toByteArray();
                if (r.code >= 500 && attempt < 2) {
                    Thread.sleep(3000L << attempt);
                    continue;
                }
                return r;
            } catch (java.io.IOException e) {
                last = e;
                Thread.sleep(3000L << attempt);
            }
        }
        throw new Exception("NET " + (last == null ? "" : last.getMessage()));
    }

    private static Publish.Resp httpBig(String url) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(300000);
        c.setRequestProperty("User-Agent", "awrad-app");
        Publish.Resp r = new Publish.Resp();
        r.code = c.getResponseCode();
        InputStream in = r.code >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[65536];
            int n;
            while ((n = in.read(buf)) > 0) {
                out.write(buf, 0, n);
            }
            in.close();
        }
        r.body = out.toByteArray();
        return r;
    }

    private static byte[] readAll(File f) throws Exception {
        FileInputStream in = new FileInputStream(f);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[16384];
        int n;
        while ((n = in.read(buf)) > 0) {
            out.write(buf, 0, n);
        }
        in.close();
        return out.toByteArray();
    }

    private static void say(Publish.Progress p, String s) {
        if (p != null) {
            p.say(s);
        }
    }
}
