package com.fathyoman.awrad;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;

import java.io.File;

/** يستقبل اكتمال تنزيل التحديث الخلفي: يتحقق من البصمة ثم يجهّز التثبيت ويُشعر المستخدم. */
public final class UpdateDownloadReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        try {
            if (i == null || !DownloadManager.ACTION_DOWNLOAD_COMPLETE.equals(i.getAction())) {
                return;
            }
            long id = i.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
            SharedPreferences p = c.getSharedPreferences("awrad", Context.MODE_PRIVATE);
            if (id == -1 || id != p.getLong("dm_dl_id", -1)) {
                return;
            }
            DownloadManager dm = (DownloadManager) c.getSystemService(Context.DOWNLOAD_SERVICE);
            int status = DownloadManager.STATUS_FAILED;
            int reason = 0;
            if (dm != null) {
                Cursor q = null;
                try {
                    q = dm.query(new DownloadManager.Query().setFilterById(id));
                    if (q != null && q.moveToFirst()) {
                        status = q.getInt(q.getColumnIndex(DownloadManager.COLUMN_STATUS));
                        reason = q.getInt(q.getColumnIndex(DownloadManager.COLUMN_REASON));
                    }
                } catch (Throwable ignored) {
                } finally {
                    if (q != null) {
                        q.close();
                    }
                }
            }
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                String path = p.getString("dm_path", "");
                File dl = path.length() > 0 ? new File(path) : new File(c.getCacheDir(), "awrad-update.dl");
                File out = new File(c.getCacheDir(), "awrad-update.apk");
                String sha = p.getString("dm_sha", "");
                long size = p.getLong("dm_size", 0);
                int vc = p.getInt("dm_vc", 0);
                boolean ok = dl.isFile() && (size <= 0 || dl.length() == size) && UpdatePub.shaOk(dl, sha);
                if (ok) {
                    if (out.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        out.delete();
                    }
                    ok = dl.renameTo(out);
                }
                p.edit().remove("dm_dl_id").apply();
                if (ok) {
                    Update.recordCheck(c, "القناة العامة: اكتمل تنزيل النسخة " + vc);
                    UpdateJob.notifyText(c, "اكتمل تنزيل النسخة الجديدة — اضغط هنا لتثبيتها الآن", true);
                } else {
                    if (dl.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        dl.delete();
                    }
                    // 1.389: الملف المنزّل غير سليم — إعادة التنزيل داخليًا بدل الاكتفاء بالخطأ
                    if (UpdateDl.startLegacyStored(c)) {
                        UpdateJob.notifyText(c, "ملف مدير التنزيلات غير سليم — التطبيق يعيد التنزيل داخليًا");
                    } else {
                        UpdateJob.notifyText(c, "تعذر التحقق من ملف التحديث — افتح التطبيق وأعد المحاولة");
                    }
                }
            } else {
                p.edit().remove("dm_dl_id").apply();
                // 1.389: أي فشل في مدير التنزيلات يتحوّل فورًا للتنزيل الداخلي المباشر
                if (UpdateDl.startLegacyStored(c)) {
                    UpdateJob.notifyText(c, "تعذر مدير التنزيلات (" + UpdateDl.reasonText(reason)
                            + ") — التطبيق يكمل التنزيل داخليًا في الخلفية");
                } else {
                    UpdateJob.notifyText(c,
                            "تعذر تنزيل التحديث (" + UpdateDl.reasonText(reason) + ") — افتح التطبيق وأعد المحاولة");
                }
            }
        } catch (Throwable ignored) {
        }
    }
}
