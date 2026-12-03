package com.fathyoman.awrad;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * ينشر كتب مكتبة هذا الجهاز إلى إصدار «books-v1» العام في مستودع awrad-books:
 * ملفات الكتب الجديدة تُرفع كأصول (assets) للإصدار ويُعاد بناء index.json.
 * الصوتيات لا تدخل أبدًا، وبقية الأجهزة ترى الكتب في «تنزيل الكتب» فقط
 * (تنزيل عند الطلب، لا يُفرض شيء على أجهزتهم ولا يُمسّ شيء من بياناتهم).
 * التراجع عن كتاب منشور = حذف سطره من الفهرس يدويًا أو بإعادة نشر فهرس بلا سطره.
 */
final class PublishBooks {

    private static final String API = "https://api.github.com/repos/fathyoman/awrad-books";
    private static final String TAG = "books-v1";

    private PublishBooks() {
    }

    /** عدد الكتب المحلية غير المنشورة (للعرض فقط؛ قد يخطئ بدون شبكة). */
    static String publish(Context c, Publish.Progress prog) {
        try {
            String token = Publish.tokenFor(c, "fathyoman/awrad-books");
            if (token.length() == 0) {
                return "ألصق رمز الكتابة أولًا، وتأكد أنه يشمل مستودع الكتب awrad-books";
            }

            // المرشحون محليًا: كتب نصية/PDF موجودة الملفات — لا صوتيات إطلاقًا.
            List<JSONObject> local = new ArrayList<JSONObject>();
            for (JSONObject b : Library.books()) {
                String type = b.optString("type");
                if (!Library.TYPE_PDF.equals(type) && !Library.TYPE_TXT.equals(type)) {
                    continue;
                }
                if (Library.bookFile(b).isFile()) {
                    local.add(b);
                }
            }

            JSONObject rel = findRelease(token);
            JSONArray remote = new JSONArray();
            if (rel != null) {
                remote = fetchRemoteIndex(rel);
            }

            HashSet<String> ids = new HashSet<String>();
            HashSet<String> shas = new HashSet<String>();
            for (int i = 0; i < remote.length(); i++) {
                JSONObject r = remote.optJSONObject(i);
                if (r == null) {
                    continue;
                }
                ids.add(r.optString("id"));
                shas.add(r.optString("sha256"));
            }

            List<JSONObject> todo = new ArrayList<JSONObject>();
            List<String> todoSha = new ArrayList<String>();
            for (JSONObject b : local) {
                String cid = b.optString("cid");
                if ((cid.length() > 0 && ids.contains(cid)) || ids.contains(b.optString("id"))) {
                    continue; // منشور سابقًا
                }
                String sh = Publish.sha256(readAll(Library.bookFile(b)));
                if (shas.contains(sh)) {
                    continue; // نفس المحتوى منشور برقم آخر
                }
                todo.add(b);
                todoSha.add(sh);
            }
            if (todo.isEmpty()) {
                return "لا توجد كتب جديدة للنشر؛ كل مكتبتك متاحة للمستخدمين";
            }

            if (rel == null) {
                say(prog, "أنشئ إصدار الكتب…");
                rel = createRelease(token);
            }
            long relId = rel.getLong("id");
            String upload = rel.optString("upload_url");
            int cut = upload.indexOf('{');
            if (cut > 0) {
                upload = upload.substring(0, cut);
            }

            int n = 0;
            for (int i = 0; i < todo.size(); i++) {
                JSONObject b = todo.get(i);
                n++;
                say(prog, "أرفع الكتب (" + n + "/" + todo.size() + "): " + b.optString("title"));
                File f = Library.bookFile(b);
                byte[] data = readAll(f);
                uploadAsset(upload, token, relId, f.getName(), data, "application/octet-stream");
                JSONObject e = new JSONObject();
                e.put("id", b.optString("id"));
                e.put("title", b.optString("title"));
                e.put("author", b.optString("author"));
                e.put("cat", b.optString("cat"));
                e.put("source", b.optString("source"));
                e.put("edition", b.optString("edition"));
                e.put("file", f.getName());
                e.put("size", data.length);
                e.put("sha256", todoSha.get(i));
                remote.put(e);
            }

            say(prog, "أحدّث فهرس الكتب…");
            JSONObject idx = new JSONObject().put("books", remote);
            replaceAsset(token, relId, upload, "index.json",
                    idx.toString(2).getBytes("UTF-8"), "application/json");
            return null;
        } catch (Exception e) {
            return Publish.errorText(e);
        }
    }

    /** بصمة قائمة الكتب المنشورة (لتنبيه الأجهزة الأخرى عند تغيّرها). */
    static String remoteFingerprint(Context c) {
        try {
            JSONObject rel = findRelease(null);
            if (rel == null) {
                return "";
            }
            JSONArray arr = fetchRemoteIndex(rel);
            List<String> ids = new ArrayList<String>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject b = arr.optJSONObject(i);
                if (b != null && b.optString("id").length() > 0) {
                    ids.add(b.optString("id"));
            }
            }
            java.util.Collections.sort(ids);
            StringBuilder sb = new StringBuilder();
            for (String id : ids) {
                sb.append(id).append('\n');
            }
            return Publish.sha256(sb.toString().getBytes("UTF-8"));
        } catch (Throwable t) {
            return "";
        }
    }

    // ------------------------------------------------------------------ github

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
        req.put("name", "كتب المكتبة");
        req.put("body", "كتب ينشرها المشرف من التطبيق؛ الفهرس في index.json.");
        Publish.Resp r = Publish.http("POST", API + "/releases", token, req.toString().getBytes("UTF-8"));
        if (r.code != 201) {
            throw new Exception("HTTP " + r.code);
        }
        return new JSONObject(new String(r.body, "UTF-8"));
    }

    private static JSONArray fetchRemoteIndex(JSONObject rel) throws Exception {
        JSONArray assets = rel.optJSONArray("assets");
        if (assets == null) {
            return new JSONArray();
        }
        for (int i = 0; i < assets.length(); i++) {
            JSONObject as = assets.optJSONObject(i);
            if (as != null && "index.json".equals(as.optString("name"))) {
                Publish.Resp g = Publish.http("GET", as.optString("browser_download_url")
                        + "?t=" + System.currentTimeMillis(), null, null);
                if (g.code != 200) {
                    throw new Exception("HTTP " + g.code);
                }
                return new JSONObject(new String(g.body, "UTF-8")).optJSONArray("books");
            }
        }
        return new JSONArray();
    }

    private static JSONArray listAssets(String token, long relId) throws Exception {
        Publish.Resp r = Publish.http("GET", API + "/releases/" + relId + "/assets?per_page=100", token, null);
        if (r.code != 200) {
            throw new Exception("HTTP " + r.code);
        }
        return new JSONArray(new String(r.body, "UTF-8"));
    }

    private static void deleteAsset(String token, long assetId) throws Exception {
        Publish.Resp r = Publish.http("DELETE", API + "/releases/assets/" + assetId, token, null);
        if (r.code != 204) {
            throw new Exception("HTTP " + r.code);
        }
    }

    private static void uploadAsset(String uploadBase, String token, long relId, String name,
            byte[] data, String contentType) throws Exception {
        for (int round = 0; round < 2; round++) {
            Publish.Resp r = httpBin("POST", uploadBase + "assets?name=" + URLEncoder.encode(name, "UTF-8"),
                    token, data, contentType);
            if (r.code == 201) {
                return;
            }
            if (r.code == 422 && round == 0) {
                // اسم موجود بمحتوى مختلف: احذف القديم وأعد الرفع
                JSONArray assets = listAssets(token, relId);
                for (int i = 0; i < assets.length(); i++) {
                    JSONObject as = assets.optJSONObject(i);
                    if (as != null && name.equals(as.optString("name"))) {
                        deleteAsset(token, as.getLong("id"));
                    }
                }
                continue;
            }
            throw new Exception("HTTP " + r.code);
        }
    }

    /** يستبدل أصلًا بالاسم نفسه (index.json): يحذفه ثم يرفع الجديد. */
    private static void replaceAsset(String token, long relId, String uploadBase, String name,
            byte[] data, String contentType) throws Exception {
        JSONArray assets = listAssets(token, relId);
        for (int i = 0; i < assets.length(); i++) {
            JSONObject as = assets.optJSONObject(i);
            if (as != null && name.equals(as.optString("name"))) {
                deleteAsset(token, as.getLong("id"));
            }
        }
        uploadAsset(uploadBase, token, relId, name, data, contentType);
    }

    /** مثل Publish.http لكن بنوع محتوى حر (الأصول تُرفع ثنائية لا JSON). */
    private static Publish.Resp httpBin(String method, String url, String token, byte[] body,
            String contentType) throws Exception {
        Exception last = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                c.setConnectTimeout(20000);
                c.setReadTimeout(120000);
                c.setRequestMethod(method);
                c.setRequestProperty("Accept", "application/vnd.github+json");
                c.setRequestProperty("User-Agent", "awrad-app");
                if (token != null && token.length() > 0) {
                    c.setRequestProperty("Authorization", "Bearer " + token);
                }
                if (body != null) {
                    c.setDoOutput(true);
                    c.setRequestProperty("Content-Type", contentType);
                    OutputStream os = c.getOutputStream();
                    os.write(body);
                    os.close();
                }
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
                if (r.code >= 500 && attempt < 3) {
                    Thread.sleep(2000L << attempt);
                    continue;
                }
                return r;
            } catch (java.io.IOException e) {
                last = e;
                Thread.sleep(2000L << attempt);
            }
        }
        throw new Exception("NET " + (last == null ? "" : last.getMessage()));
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
