package com.fathyoman.awrad;

import android.app.DownloadManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.util.Log;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * تنزيل حزمة التحديث: أساسًا عبر DownloadManager (يكمل في الخلفية ويستأنف تلقائيًا)،
 * وعند تعذّر بدئه (مزوّد التنزيلات معطّل، وجهة مرفوضة، إلخ) يتحوّل تلقائيًا إلى
 * تنزيل داخلي مباشر عبر HttpURLConnection — batch-fix (Fathy 53238647).
 */
final class UpdateDl {
    private UpdateDl() {
    }

    private static final String DL_URL = "https://github.com/" + Publish.DEFAULT_REPO
            + "/releases/download/app-latest/awrad.apk";

    private static final String TAG = "AwradUpd";

    /** معرّف رمزي يعني أن التنزيل الداخلي (بديل DownloadManager) هو الجاري. */
    static final long LEGACY_ID = -2L;

    static File dlFile(Context c) {
        return new File(c.getCacheDir(), "awrad-update.dl");
    }

    static File apkFile(Context c) {
        return new File(c.getCacheDir(), "awrad-update.apk");
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("awrad", Context.MODE_PRIVATE);
    }

    /** 1.389: خيط التنزيل الداخلي الحي — موت العملية يعني موت التنزيل، فيعاد البدء. */
    private static volatile Thread legacyThread;

    /** حالة متحقق التقدّم: يكشف التوقف الطويل بلا بايتات جديدة. */
    static final class PollState {
        long lastBytes = -1;
        long lastChange = 0;
    }

    /** يعيد معرّف تنزيل جارٍ (DownloadManager أو LEGACY_ID)، أو -1 عند تعذر البدء كليًا. */
    static synchronized long enqueue(Context c, JSONObject info) {
        SharedPreferences p = prefs(c);
        long existing = p.getLong("dm_dl_id", -1);
        if (existing == LEGACY_ID) {
            if ("run".equals(p.getString("legacy_state", ""))
                    && legacyThread != null && legacyThread.isAlive()) {
                return LEGACY_ID;
            }
            // محاولة داخلية سابقة انتهت (نجاحًا أو خطأ) — نبدأ من جديد
            p.edit().remove("dm_dl_id").apply();
        } else if (existing != -1) {
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            Integer st = dm == null ? null : statusOf(dm, existing);
            if (st != null && (st == DownloadManager.STATUS_RUNNING
                    || st == DownloadManager.STATUS_PAUSED
                    || st == DownloadManager.STATUS_PENDING)) {
                return existing;
            }
            p.edit().remove("dm_dl_id").apply();
        }
        long id = tryDownloadManager(c, info);
        if (id != -1) {
            return id;
        }
        return startLegacy(c, info) ? LEGACY_ID : -1;
    }

    /** محاولة البدء عبر DownloadManager؛ عند أي فشل يسجّل السبب ويعيد -1 ليحل البديل الداخلي. */
    private static long tryDownloadManager(Context c, JSONObject info) {
        SharedPreferences p = prefs(c);
        try {
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                p.edit().putString("dm_err", "no DownloadManager service").apply();
                return -1;
            }
            File dir = c.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
            if (dir == null) {
                p.edit().putString("dm_err", "no external files dir").apply();
                return -1;
            }
            File dst = new File(dir, "awrad-update.dl");
            //noinspection ResultOfMethodCallIgnored
            dst.delete();
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(DL_URL));
            r.setTitle("تنزيل تحديث أوراد");
            r.setDescription("النسخة " + info.optInt("versionCode") + " — يكمل في الخلفية ويستأنف تلقائيًا");
            r.setMimeType("application/vnd.android.package-archive");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setAllowedOverMetered(true);
            r.setAllowedOverRoaming(true);
            r.setDestinationUri(Uri.fromFile(dst));
            long id = dm.enqueue(r);
            Log.i(TAG, "dm enqueued id=" + id);
            p.edit()
                    .putLong("dm_dl_id", id)
                    .putString("dm_path", dst.getAbsolutePath())
                    .putString("dm_sha", info.optString("sha256"))
                    .putLong("dm_size", info.optLong("size"))
                    .putInt("dm_vc", info.optInt("versionCode"))
                    .remove("dm_err")
                    .apply();
            return id;
        } catch (Throwable t) {
            String why = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage());
            p.edit().putString("dm_err", why).apply();
            Log.w(TAG, "dm enqueue failed: " + why);
            try {
                Update.recordCheck(c, "تعذّر بدء مدير التنزيل (" + t.getClass().getSimpleName()
                        + ") — تحوّل تلقائي للتنزيل الداخلي");
            } catch (Throwable ignored) {
            }
            return -1;
        }
    }

    /** البديل الداخلي: تنزيل مباشر بخيط خلفي إلى كاش التطبيق مع تحقق البصمة ثم إشعار الجاهزية. */
    private static synchronized boolean startLegacy(final Context c, JSONObject info) {
        try {
            final SharedPreferences p = prefs(c);
            if ("run".equals(p.getString("legacy_state", ""))
                    && p.getLong("dm_dl_id", -1) == LEGACY_ID
                    && legacyThread != null && legacyThread.isAlive()) {
                return true;
            }
            p.edit()
                    .putLong("dm_dl_id", LEGACY_ID)
                    .putString("dm_sha", info.optString("sha256"))
                    .putLong("dm_size", info.optLong("size"))
                    .putInt("dm_vc", info.optInt("versionCode"))
                    .putString("legacy_state", "run")
                    .remove("legacy_err")
                    .apply();
            final File dl = dlFile(c);
            //noinspection ResultOfMethodCallIgnored
            dl.delete();
            Log.i(TAG, "legacy download started");
            Thread t = new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        HttpURLConnection cn = (HttpURLConnection) new URL(DL_URL).openConnection();
                        cn.setInstanceFollowRedirects(true);
                        cn.setConnectTimeout(20000);
                        cn.setReadTimeout(30000);
                        cn.setRequestProperty("User-Agent", "awrad-updater");
                        int code = cn.getResponseCode();
                        if (code / 100 != 2) {
                            throw new java.io.IOException("HTTP " + code);
                        }
                        InputStream in = cn.getInputStream();
                        FileOutputStream out = new FileOutputStream(dl);
                        byte[] buf = new byte[65536];
                        int n;
                        long done = 0;
                        long nextLog = 8L * 1048576L;
                        while ((n = in.read(buf)) != -1) {
                            out.write(buf, 0, n);
                            done += n;
                            if (done >= nextLog) {
                                Log.i(TAG, "legacy progress " + (done / 1048576L) + "MB");
                                nextLog = done + 8L * 1048576L;
                            }
                        }
                        out.flush();
                        out.close();
                        in.close();
                        cn.disconnect();
                        if (!UpdatePub.shaOk(dl, p.getString("dm_sha", ""))) {
                            //noinspection ResultOfMethodCallIgnored
                            dl.delete();
                            throw new java.io.IOException("fingerprint mismatch");
                        }
                        File out_ = apkFile(c);
                        if (out_.exists()) {
                            //noinspection ResultOfMethodCallIgnored
                            out_.delete();
                        }
                        if (!dl.renameTo(out_)) {
                            throw new java.io.IOException("rename failed");
                        }
                        p.edit().putString("legacy_state", "done").remove("dm_dl_id").apply();
                        Log.i(TAG, "legacy done, install-ready");
                        UpdateJob.notifyText(c, "اكتمل تنزيل النسخة الجديدة — اضغط هنا لتثبيتها الآن", true);
                    } catch (Throwable e) {
                        Log.e(TAG, "legacy failed: " + e);
                        p.edit()
                                .putString("legacy_state", "err")
                                .putString("legacy_err", e.getClass().getSimpleName())
                                .apply();
                    }
                }
            }, "awrad-upd-legacy");
            t.setDaemon(true);
            legacyThread = t;
            t.start();
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** 1.390: النسخة المثبتة غطّت ملف التحديث — امسح حالة التنزيل القديمة والملفات الجزئية. */
    static synchronized void clearIfInstalled(Context c) {
        try {
            SharedPreferences p = prefs(c);
            int vc = Update.currentVersionCode(c);
            int dvc = p.getInt("dm_vc", 0);
            if (dvc > 0 && dvc <= vc) {
                File dl = dlFile(c);
                if (dl.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    dl.delete();
                }
                File apk = apkFile(c);
                if (apk.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    apk.delete();
                }
                String dmPath = p.getString("dm_path", "");
                if (dmPath.length() > 0) {
                    try {
                        //noinspection ResultOfMethodCallIgnored
                        new File(dmPath).delete();
                    } catch (Throwable ignored) {
                    }
                }
                p.edit().remove("dm_dl_id").remove("dm_path").remove("dm_sha")
                        .remove("dm_size").remove("dm_vc").remove("legacy_state")
                        .remove("legacy_err").apply();
                Log.i(TAG, "cleared stale download state for installed vc " + vc);
            }
        } catch (Throwable ignored) {
        }
    }

    /** 1.389: بدء التنزيل الداخلي من البيانات المحفوظة — بعد فشل أو توقف مدير التنزيلات. */
    static boolean startLegacyStored(Context c) {
        SharedPreferences p = prefs(c);
        String sha = p.getString("dm_sha", "");
        if (sha.length() == 0) {
            return false;
        }
        try {
            JSONObject info = new JSONObject();
            info.put("sha256", sha);
            info.put("size", p.getLong("dm_size", 0));
            info.put("versionCode", p.getInt("dm_vc", 0));
            return startLegacy(c, info);
        } catch (Throwable t) {
            return false;
        }
    }

    /** 1.388: شريط تقدم الرئيسية — ‎-2 فشل، ‎-1 لا تنزيل نشط، 0..1 تقدم، 1 اكتمل وجاهز. */
    static float fraction(Context c) {
        try {
            android.content.SharedPreferences p = prefs(c);
            long id = p.getLong("dm_dl_id", -1);
            if (UpdatePub.shaOk(apkFile(c), p.getString("dm_sha", ""))) {
                return 1f;
            }
            if (id == -1) {
                return -1f;
            }
            if (id == LEGACY_ID) {
                if ("err".equals(p.getString("legacy_state", ""))) {
                    return -2f;
                }
                long total = p.getLong("dm_size", 0);
                return total > 0 ? Math.min(1f, dlFile(c).length() / (float) total) : 0f;
            }
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) {
                return -1f;
            }
            android.database.Cursor q = null;
            try {
                q = dm.query(new DownloadManager.Query().setFilterById(id));
                if (q == null || !q.moveToFirst()) {
                    return -1f;
                }
                int status = q.getInt(q.getColumnIndex(DownloadManager.COLUMN_STATUS));
                if (status == DownloadManager.STATUS_FAILED) {
                    return -2f;
                }
                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    return 1f;
                }
                long soFar = q.getLong(q.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
                long total = q.getLong(q.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
                return total > 0 ? Math.min(1f, soFar / (float) total) : 0f;
            } finally {
                if (q != null) {
                    q.close();
                }
            }
        } catch (Throwable t) {
            return -1f;
        }
    }

    private static Integer statusOf(DownloadManager dm, long id) {
        Cursor q = null;
        try {
            q = dm.query(new DownloadManager.Query().setFilterById(id));
            if (q != null && q.moveToFirst()) {
                return q.getInt(q.getColumnIndex(DownloadManager.COLUMN_STATUS));
            }
        } catch (Throwable ignored) {
        } finally {
            if (q != null) {
                q.close();
            }
        }
        return null;
    }

    /**
     * سطر حالة مباشر للواجهة: نسبة وميغابايت منزّلة ومتبقية، أو انتظار الشبكة،
     * أو خطأ واضح مع طريقة إعادة المحاولة. يعيد null حين لا يوجد تنزيل جارٍ
     * (اكتمل أو أُزيل) — عندها يتحقق المُتصل من الملف الجاهز.
     */
    static String statusLine(Context c, PollState st) {
        SharedPreferences p = prefs(c);
        long id = p.getLong("dm_dl_id", -1);
        if (id == -1) {
            return null;
        }
        if (UpdatePub.shaOk(apkFile(c), p.getString("dm_sha", ""))) {
            return null;
        }
        if (id == LEGACY_ID) {
            return legacyLine(c, p, st);
        }
        DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
        if (dm == null) {
            return "تعذر الوصول لمدير التنزيل — أعد المحاولة";
        }
        Cursor q = null;
        try {
            q = dm.query(new DownloadManager.Query().setFilterById(id));
            if (q == null || !q.moveToFirst()) {
                p.edit().remove("dm_dl_id").apply();
                return "توقف التنزيل — اضغط تحديث التطبيق لإعادة المحاولة";
            }
            int status = q.getInt(q.getColumnIndex(DownloadManager.COLUMN_STATUS));
            long soFar = q.getLong(q.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR));
            long total = q.getLong(q.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES));
            if ((status == DownloadManager.STATUS_PENDING || status == DownloadManager.STATUS_RUNNING
                    || status == DownloadManager.STATUS_PAUSED) && st != null) {
                long now = System.currentTimeMillis();
                if (soFar != st.lastBytes) {
                    st.lastBytes = soFar;
                    st.lastChange = now;
                } else if (st.lastChange > 0 && now - st.lastChange > 45000L) {
                    // 1.389: قبل الطلب لكنه لا ينقل بايتات — تحوّل فوري للتنزيل الداخلي
                    try {
                        dm.remove(id);
                    } catch (Throwable ignored) {
                    }
                    p.edit().remove("dm_dl_id").apply();
                    Log.w(TAG, "dm stalled without progress; switching to legacy download");
                    if (startLegacyStored(c)) {
                        return "توقف مدير التنزيلات — التطبيق يكمل التنزيل داخليًا الآن…";
                    }
                    return "توقف التنزيل — اضغط تحديث التطبيق لإعادة المحاولة";
                }
            }
            switch (status) {
                case DownloadManager.STATUS_SUCCESSFUL:
                    return null;
                case DownloadManager.STATUS_FAILED: {
                    int reason = q.getInt(q.getColumnIndex(DownloadManager.COLUMN_REASON));
                    p.edit().remove("dm_dl_id").apply();
                    return "تعذر التنزيل (" + reasonText(reason) + ") — اضغط تحديث التطبيق لإعادة المحاولة";
                }
                case DownloadManager.STATUS_PAUSED:
                    return "التنزيل متوقف مؤقتًا — بانتظار الشبكة، وسيستأنف تلقائيًا ("
                            + (soFar / 1048576L) + " م.ب حتى الآن)";
                default:
                    return progressLine(soFar, total, st);
            }
        } catch (Throwable t) {
            return "جارٍ التنزيل…";
        } finally {
            if (q != null) {
                q.close();
            }
        }
    }

    private static String legacyLine(Context c, SharedPreferences p, PollState st) {
        String state = p.getString("legacy_state", "");
        if ("err".equals(state)) {
            p.edit().remove("dm_dl_id").apply();
            return "تعذر التنزيل الداخلي (" + p.getString("legacy_err", "شبكة")
                    + ") — اضغط تحديث التطبيق لإعادة المحاولة";
        }
        long soFar = dlFile(c).length();
        long total = p.getLong("dm_size", 0);
        return progressLine(soFar, total, st);
    }

    private static String progressLine(long soFar, long total, PollState st) {
        String line;
        if (total > 0) {
            int pct = (int) (soFar * 100 / total);
            line = "جارٍ التنزيل " + pct + "% (" + (soFar / 1048576L) + " من "
                    + (total / 1048576L) + " م.ب)";
        } else {
            line = "جارٍ التنزيل… (" + (soFar / 1048576L) + " م.ب حتى الآن)";
        }
        if (st != null) {
            long now = System.currentTimeMillis();
            if (soFar != st.lastBytes) {
                st.lastBytes = soFar;
                st.lastChange = now;
            } else if (st.lastChange > 0 && now - st.lastChange > 90000L) {
                return line + " — لا تقدّم منذ فترة؛ تحقق من الشبكة";
            }
        }
        return line;
    }

    static String reasonText(int reason) {
        switch (reason) {
            case DownloadManager.ERROR_INSUFFICIENT_SPACE:
                return "مساحة التخزين غير كافية";
            case DownloadManager.ERROR_DEVICE_NOT_FOUND:
                return "التخزين غير متاح";
            case DownloadManager.ERROR_CANNOT_RESUME:
                return "تعذر الاستئناف";
            case DownloadManager.ERROR_TOO_MANY_REDIRECTS:
                return "مشكلة في الخادم";
            case DownloadManager.ERROR_HTTP_DATA_ERROR:
            case DownloadManager.ERROR_UNHANDLED_HTTP_CODE:
                return "مشكلة في الشبكة";
            default:
                return "رمز " + reason;
        }
    }
}
