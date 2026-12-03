package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

/**
 * Downloadable books: a public release (index.json + one file per book), same pattern as the
 * narration packs. The catalog may be empty or unreachable; the app then just says so.
 * A downloaded book is copied into the normal library (offline afterwards) and opens in the
 * normal reader. Nothing is bundled: books come only from the index the owner publishes.
 * Download-all always asks first with the total size, checks free storage, and warns when the
 * phone is not on Wi-Fi, so a multi-GB pull never starts silently on mobile data.
 */
final class BookCatalog {
    private BookCatalog() {
    }

    /** Public release that will hold index.json and the book files (created only when the owner confirms). */
    static final String BASE = "https://github.com/fathyoman/awrad-books/releases/download/books-v1/";

    private static final Handler H = new Handler(Looper.getMainLooper());

    interface IndexCb {
        void on(List<JSONObject> items, String err);
    }

    /** الفهرس المضمّن مع التطبيق (lib-107): يعمل دون إنترنت؛ 107 كتب أرشيفية + كتب الإصدار القديمة. */
    static JSONObject loadIndex(android.content.Context c) throws Exception {
        InputStream in = Data.assetOpen(c, "books_catalog.json");
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            return new JSONObject(bo.toString("UTF-8"));
        } finally {
            in.close();
        }
    }

    /** يقرأ الفهرس من الأصل المضمّن ويعيد العناصر المرئية (dev للمشرف فقط). */
    static void fetchIndex(final Activity a, final IndexCb cb) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String err = null;
                final List<JSONObject> items = new ArrayList<JSONObject>();
                try {
                    JSONObject j = loadIndex(a);
                    JSONArray arr = j.optJSONArray("books");
                    for (int i = 0; arr != null && i < arr.length(); i++) {
                        JSONObject b = arr.optJSONObject(i);
                        if (b != null && b.optString("id").length() > 0 && b.optString("file").length() > 0
                                && (!"dev".equals(b.optString("vis")) || Data.adminSessionActive())) {
                            items.add(b);
                        }
                    }
                } catch (Throwable e) {
                    err = "تعذر الاتصال بقائمة الكتب. تأكد من الإنترنت وحاول لاحقًا.";
                }
                final String fe = err;
                H.post(new Runnable() {
                    @Override
                    public void run() {
                        cb.on(items, fe);
                    }
                });
            }
        }).start();
    }

    /** ينزّل كتابًا واحدًا من الفهرس إلى المكتبة في الخلفية، ثم ينفّذ done على الواجهة. */
    static void downloadBook(final Activity a, final JSONObject b, final Runnable done) {
        downloadBook(a, b, null, done);
    }

    /** batch-e4 (Fathy): نفس التنزيل مع تقدّم بالبايتات لعرضه أثناء الفتح المباشر من الرف. */
    static void downloadBook(final Activity a, final JSONObject b, final Narr.Progress pr, final Runnable done) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                boolean ok = false;
                String why = null;
                try {
                    one((android.content.Context) a, b, pr);
                    ok = true;
                } catch (Throwable e) {
                    why = e.getMessage();
                    Data.log("book dl " + b.optString("id") + ": " + e);
                }
                final boolean fOk = ok;
                final String fWhy = why;
                H.post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(a, fOk ? "تم تنزيل الكتاب وأصبح في مكتبتك"
                                        : "تعذر تنزيل الكتاب" + (fWhy != null && fWhy.length() > 0
                                        ? " — " + fWhy : ". حاول لاحقًا."),
                                Toast.LENGTH_LONG).show();
                        if (done != null) {
                            done.run();
                        }
                    }
                });
            }
        }).start();
    }

    static void show(final Activity a, final Runnable onChange) {
        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int p = Ui.dp(a, 14);
        box.setPadding(p, p, p, p);
        final ScrollView sv = new ScrollView(a);
        sv.addView(box);
        final AlertDialog dlg = new ImgBuilder(a)
                .setTitle("تنزيل الكتب")
                .setView(sv)
                .setNegativeButton("إغلاق", null)
                .create();
        dlg.show();
        say(a, box, "جاري تحميل القائمة...");
        fetchIndex(a, new IndexCb() {
            @Override
            public void on(List<JSONObject> items, String err) {
                render(a, dlg, box, items, err, onChange);
            }
        });
    }

    private static void say(Activity a, LinearLayout box, String s) {
        box.removeAllViews();
        TextView t = Ui.text(a, s, 15f, Theme.textDim());
        t.setGravity(Gravity.RIGHT);
        box.addView(t);
    }

    static boolean installed(String cid) {
        for (JSONObject b : Library.books()) {
            if (cid.equals(b.optString("cid"))) {
                return true;
            }
        }
        return false;
    }

    private static void render(final Activity a, final AlertDialog dlg, final LinearLayout box,
                               final List<JSONObject> items, String err, final Runnable onChange) {
        if (!dlg.isShowing()) {
            return;
        }
        if (err != null) {
            say(a, box, err);
            return;
        }
        final List<JSONObject> todo = new ArrayList<JSONObject>();
        for (JSONObject b : items) {
            if (!installed(b.optString("id"))) {
                todo.add(b);
            }
        }
        if (items.isEmpty()) {
            say(a, box, "لا كتب متاحة للتنزيل بعد. ستظهر هنا عند إضافتها.");
            return;
        }
        box.removeAllViews();
        if (todo.isEmpty()) {
            say(a, box, "كل الكتب المتاحة منزّلة عندك.");
            return;
        }
        // lib-107: لا «تنزيل الكل» — الفهرس الكامل نحو 2.9GB؛ كل كتاب يُنزَّل منفردًا
        for (final Library.Cat c : Library.CATS) {
            boolean head = false;
            for (final JSONObject b : todo) {
                if (!c.key.equals(b.optString("cat"))) {
                    continue;
                }
                if (!head) {
                    TextView h = Ui.text(a, c.label, 16f, Theme.text());
                    h.setPadding(0, Ui.dp(a, 12), 0, Ui.dp(a, 4));
                    box.addView(h);
                    head = true;
                }
                String sub = b.optString("author");
                long sz = b.optLong("size");
                if (sz > 0) {
                    sub = (sub.length() > 0 ? sub + " \u00b7 " : "") + (sz / 1024 / 1024 > 0
                            ? (sz / 1024 / 1024) + " MB" : (sz / 1024) + " KB");
                }
                if (b.optString("desc").length() > 0) {
                    sub = sub + (sub.length() > 0 ? "\n" : "") + b.optString("desc");
                } else if (b.optString("attr").length() > 0) {
                    sub = sub + (sub.length() > 0 ? "\n" : "") + b.optString("attr");
                }
                box.addView(Ui.row(a, R.drawable.ic_book, b.optString("title")
                        + (sub.length() > 0 ? "\n" + sub : ""), new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        // lib-107: تحذير واي-فاي فوق 30MB وفحص المساحة قبل التنزيل
                        long sz = b.optLong("size");
                        if (sz > 0 && a.getFilesDir().getUsableSpace() < sz + 10L * 1048576L) {
                            Toast.makeText(a, "مساحة التخزين غير كافية لهذا الكتاب", Toast.LENGTH_LONG).show();
                            return;
                        }
                        if (sz > 30L * 1048576L && !UpdateJob.onWifi(a)) {
                            new ImgBuilder(a)
                                    .setMessage("حجم الكتاب " + (sz / 1048576L) + " م.ب وأنت لست على واي-فاي. متابعة التنزيل بالبيانات؟")
                                    .setPositiveButton("تنزيل", new android.content.DialogInterface.OnClickListener() {
                                        @Override
                                        public void onClick(android.content.DialogInterface d, int w) {
                                            List<JSONObject> one = new ArrayList<JSONObject>();
                                            one.add(b);
                                            downloadAll(a, dlg, one, onChange);
                                        }
                                    })
                                    .setNegativeButton("إلغاء", null)
                                    .show();
                            return;
                        }
                        List<JSONObject> one = new ArrayList<JSONObject>();
                        one.add(b);
                        downloadAll(a, dlg, one, onChange);
                    }
                }));
            }
        }
    }

    private static void downloadAll(final Activity a, final AlertDialog dlg, final List<JSONObject> list,
                                    final Runnable onChange) {
        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        final TextView msg = Ui.text(a, "جاري التنزيل...", 15f, Theme.text());
        msg.setGravity(Gravity.RIGHT);
        int p = Ui.dp(a, 16);
        box.setPadding(p, p, p, p);
        box.addView(msg);
        final AlertDialog pd = new ImgBuilder(a).setTitle("تنزيل الكتب").setView(box)
                .setCancelable(false).create();
        pd.show();
        dlg.dismiss();
        new Thread(new Runnable() {
            @Override
            public void run() {
                int ok = 0;
                int fail = 0;
                for (int i = 0; i < list.size(); i++) {
                    final JSONObject b = list.get(i);
                    final int n = i + 1;
                    H.post(new Runnable() {
                        @Override
                        public void run() {
                            msg.setText("(" + n + "/" + list.size() + ")  " + b.optString("title"));
                        }
                    });
                    try {
                        one(a, b);
                        ok++;
                    } catch (Throwable e) {
                        fail++;
                        Data.log("book dl " + b.optString("id") + ": " + e);
                    }
                }
                final int fo = ok;
                final int ff = fail;
                H.post(new Runnable() {
                    @Override
                    public void run() {
                        pd.dismiss();
                        Toast.makeText(a, "تم تنزيل " + fo + (ff > 0 ? "، وتعذر " + ff : ""), Toast.LENGTH_LONG).show();
                        if (onChange != null) {
                            onChange.run();
                        }
                    }
                });
            }
        }).start();
    }

    private static void one(Activity a, JSONObject b) throws Exception {
        one((android.content.Context) a, b, null);
    }

    static void one(android.content.Context a, JSONObject b, Narr.Progress pr) throws Exception {
        String file = b.optString("file");
        // lib-107: رابط مباشر (archive.org) عند وجوده، وإلا ملف الإصدار القديم
        String url = b.optString("url");
        if (url.length() == 0) {
            url = BASE + Uri.encode(file);
        }
        long need = b.optLong("size");
        if (need > 0 && a.getFilesDir().getUsableSpace() < need + 10L * 1048576L) {
            throw new Exception("مساحة التخزين غير كافية لهذا الكتاب");
        }
        File tmp = new File(a.getCacheDir(), file.replaceAll("[^A-Za-z0-9._-]", "_"));
        Narr.fetch(url, tmp, pr);
        try {
            String want = b.optString("sha256");
            if (want.length() > 0 && !want.equalsIgnoreCase(sha256(tmp))) {
                throw new Exception("checksum");
            }
            String id = Library.importBook(a, Uri.fromFile(tmp), file, b.optString("cat"));
            if (id == null) {
                throw new Exception("import");
            }
            JSONObject bk = Library.book(id);
            bk.put("cid", b.optString("id"));
            bk.put("vis", "dev".equals(b.optString("vis")) ? "dev" : "pub");
            if (b.optString("title").length() > 0) {
                bk.put("title", b.optString("title"));
            }
            bk.put("author", b.optString("author"));
            bk.put("source", b.optString("source"));
            if (b.optString("attr").length() > 0) {
                bk.put("attr", b.optString("attr"));
            }
            bk.put("edition", b.optString("edition"));
            bk.put("cover", b.optString("cover"));
            bk.put("desc", b.optString("desc"));
            Library.saveBook(bk);
        } finally {
            tmp.delete();
        }
    }

    private static String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        InputStream in = new FileInputStream(f);
        try {
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
        } finally {
            in.close();
        }
        StringBuilder s = new StringBuilder();
        for (byte x : md.digest()) {
            s.append(String.format("%02x", x));
        }
        return s.toString();
    }

    static String read(File f) throws Exception {
        InputStream in = new FileInputStream(f);
        try {
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] b = new byte[8192];
            int n;
            while ((n = in.read(b)) > 0) {
                bo.write(b, 0, n);
            }
            return bo.toString("UTF-8");
        } finally {
            in.close();
        }
    }
}
