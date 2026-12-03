package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** «تنزيل الملحقات»: كل الصوتيات وكل الكتب بنقرة واحدة. الصوت يمر بـ Narr.downloadAll والكتب هنا، داخل NarrService. */
final class DlAll {
    private DlAll() {
    }

    static volatile long bkTotal;
    static volatile long bkDone;
    static volatile int bkN;
    static volatile int bkI;
    static volatile String bkErr = "";

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences("awrad_narr_dl", 0);
    }

    static boolean wantBooks(Context c) {
        return sp(c).getBoolean("books", false);
    }

    static void setWantBooks(Context c, boolean v) {
        sp(c).edit().putBoolean("books", v).apply();
    }

    /** الكتب غير المنزّلة (blocking: خارج الخيط الرئيسي). lib-107: من الأصل المضمّن،
     *  وكتب الإصدار القديم فقط (بلا url مطلق) — كتب archive.org الجديدة (نحو 2.9GB) تُنزَّل فرديًا من الرف. */
    static List<JSONObject> missingBooks(Context c) throws Exception {
        JSONObject j = BookCatalog.loadIndex(c);
        JSONArray arr = j.optJSONArray("books");
        List<JSONObject> out = new ArrayList<JSONObject>();
        for (int i = 0; arr != null && i < arr.length(); i++) {
            JSONObject b = arr.optJSONObject(i);
            if (b != null && b.optString("id").length() > 0 && b.optString("file").length() > 0
                    && b.optString("url").length() == 0
                    && (!"dev".equals(b.optString("vis")) || Data.adminSessionActive())
                    && !BookCatalog.installed(b.optString("id"))) {
                out.add(b);
            }
        }
        return out;
    }

    static long bytes(List<JSONObject> l) {
        long s = 0;
        for (JSONObject b : l) {
            s += b.optLong("size", 0);
        }
        return s;
    }

    static void runBooks(Context c) {
        bkErr = "";
        List<JSONObject> list;
        try {
            list = missingBooks(c);
        } catch (Throwable e) {
            bkErr = "تعذر جلب قائمة الكتب";
            return;
        }
        bkN = list.size();
        bkI = 0;
        bkTotal = bytes(list);
        bkDone = 0;
        for (final JSONObject b : list) {
            if (Narr.dlCancel) {
                return;
            }
            if (!Narr.mobileOk && Data.wifiOnlyAudio() && !Data.onWifi(c)) {
                bkErr = "التنزيل مقصور على الواي فاي";
                return;
            }
            final long before = bkDone;
            boolean ok = false;
            for (int t = 0; t < 3 && !ok && !Narr.dlCancel; t++) {
                try {
                    BookCatalog.one(c, b, new Narr.Progress() {
                        @Override
                        public void bytes(long n) {
                            bkDone = before + n;
                        }
                    });
                    ok = true;
                } catch (Throwable e) {
                    Data.log("dlall book " + b.optString("id") + ": " + e);
                    try {
                        Thread.sleep(2500);
                    } catch (InterruptedException ignored) {
                    }
                }
            }
            if (!ok) {
                if (!Narr.dlCancel) {
                    bkErr = "النت قطع. اضغط تنزيل الملحقات تاني وهيكمل من اللي وقف عنده";
                }
                return;
            }
            bkDone = before + b.optLong("size", 0);
            bkI++;
        }
    }
}
