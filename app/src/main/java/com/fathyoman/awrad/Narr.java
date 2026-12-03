package com.fathyoman.awrad;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.util.Iterator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** Narration (read-aloud) packs: index, per-page download, download-all state.
 *  Overlay feature: nothing here touches the original pages or their assets. */
public class Narr {

    public static final String DEF_BASE =
            "https://github.com/fathyoman/awrad-audio/releases/download/audio-v1/";
    private static final Handler H = new Handler(Looper.getMainLooper());

    private static JSONObject index;
    private static long indexAt;

    // download-all state (polled by Settings, shown in the notification)
    public static volatile boolean dlRunning;
    public static volatile boolean dlCancel;
    public static volatile int dlDone;
    public static volatile int dlTotal;
    public static volatile long dlBytes;
    public static volatile long dlBytesTotal;
    public static volatile String dlError = "";
    public static volatile java.util.Set<String> dlOnly; // null = الكل (42623131)

    public static String base(Context c) {
        return c.getSharedPreferences("narr", 0).getString("base", DEF_BASE);
    }

    public static File root(Context c) {
        File f = new File(c.getFilesDir(), "narration");
        f.mkdirs();
        return f;
    }

    public static File dir(Context c, String id) {
        return new File(root(c), id);
    }

    private static String readFile(File f) throws Exception {
        InputStream in = new java.io.FileInputStream(f);
        try {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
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

    public static synchronized JSONObject index(Context c) {
        if (index == null) {
            try {
                File f = new File(root(c), "index.json");
                if (f.exists()) {
                    index = new JSONObject(readFile(f));
                }
            } catch (Throwable ignored) {
            }
        }
        return index;
    }

    /** Fetches index.json in the background (at most once an hour unless forced). */
    public static void refreshIndex(final Context c, final boolean force, final Runnable done) {
        final Context app = c.getApplicationContext();
        if (!force && index(app) != null && System.currentTimeMillis() - indexAt < 3600000L) {
            if (done != null) {
                H.post(done);
            }
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    File tmp = new File(root(app), "index.tmp");
                    fetch(base(app) + "index.json", tmp, null);
                    JSONObject j = new JSONObject(readFile(tmp));
                    if (j.optJSONObject("pages") != null) {
                        File f = new File(root(app), "index.json");
                        f.delete();
                        tmp.renameTo(f);
                        synchronized (Narr.class) {
                            index = j;
                            indexAt = System.currentTimeMillis();
                        }
                    }
                } catch (Throwable e) {
                    Data.log("narr index: " + e);
                }
                if (done != null) {
                    H.post(done);
                }
            }
        }).start();
    }

    /** Blocking index fetch (used by the download-all job). */
    public static void refreshIndexBlocking(Context c) {
        try {
            File tmp = new File(root(c), "index.tmp");
            fetch(base(c) + "index.json", tmp, null);
            JSONObject j = new JSONObject(readFile(tmp));
            if (j.optJSONObject("pages") != null) {
                File f = new File(root(c), "index.json");
                f.delete();
                tmp.renameTo(f);
                synchronized (Narr.class) {
                    index = j;
                    indexAt = System.currentTimeMillis();
                }
            }
        } catch (Throwable e) {
            Data.log("narr index: " + e);
        }
    }

    public static JSONObject entry(Context c, String id) {
        JSONObject ix = index(c);
        JSONObject p = ix == null ? null : ix.optJSONObject("pages");
        return p == null ? null : p.optJSONObject(id);
    }

    /** A page has narration when the index lists it or its pack is already on the phone. */
    public static boolean has(Context c, String id) {
        return entry(c, id) != null || downloaded(c, id);
    }

    public static boolean downloaded(Context c, String id) {
        File ok = new File(dir(c, id), ".ok");
        if (!ok.exists()) {
            return false;
        }
        JSONObject e = entry(c, id);
        if (e == null) {
            return true;
        }
        try {
            return readFile(ok).trim().equals(String.valueOf(e.optInt("v", 1)));
        } catch (Throwable t) {
            return false;
        }
    }

    public static long bytesOf(Context c, String id) {
        JSONObject e = entry(c, id);
        return e == null ? 0 : e.optLong("bytes", 0);
    }

    public static long missingBytes(Context c) {
        JSONObject ix = index(c);
        JSONObject p = ix == null ? null : ix.optJSONObject("pages");
        long sum = 0;
        if (p != null) {
            Iterator<String> it = p.keys();
            while (it.hasNext()) {
                String id = it.next();
                if (!downloaded(c, id)) {
                    sum += p.optJSONObject(id).optLong("bytes", 0);
                }
            }
        }
        return sum;
    }

    public static int missingCount(Context c) {
        JSONObject ix = index(c);
        JSONObject p = ix == null ? null : ix.optJSONObject("pages");
        int n = 0;
        if (p != null) {
            Iterator<String> it = p.keys();
            while (it.hasNext()) {
                if (!downloaded(c, it.next())) {
                    n++;
                }
            }
        }
        return n;
    }

    public static long downloadedBytes(Context c) {
        long s = 0;
        File[] fs = root(c).listFiles();
        if (fs != null) {
            for (File d : fs) {
                if (d.isDirectory()) {
                    File[] in = d.listFiles();
                    if (in != null) {
                        for (File f : in) {
                            s += f.length();
                        }
                    }
                }
            }
        }
        return s;
    }

    public static int downloadedCount(Context c) {
        int n = 0;
        File[] fs = root(c).listFiles();
        if (fs != null) {
            for (File d : fs) {
                if (d.isDirectory() && new File(d, ".ok").exists()) {
                    n++;
                }
            }
        }
        return n;
    }

    public static void deleteAll(Context c) {
        NarrService.stopAll(c);
        File[] fs = root(c).listFiles();
        if (fs != null) {
            for (File d : fs) {
                if (d.isDirectory()) {
                    File[] in = d.listFiles();
                    if (in != null) {
                        for (File f : in) {
                            f.delete();
                        }
                    }
                    d.delete();
                }
            }
        }
    }

    public static String size(long b) {
        if (b >= 1048576L * 100) {
            return Math.round(b / 1048576.0) + " ميجا";
        }
        if (b >= 1048576L) {
            return String.format(java.util.Locale.US, "%.1f ميجا", b / 1048576.0);
        }
        return Math.max(1, b / 1024) + " كيلو";
    }

    public interface Progress {
        void bytes(long n);
    }

    static void fetch(String url, File out, Progress p) throws Exception {
        HttpURLConnection con = null;
        for (int hop = 0; hop < 6; hop++) {
            con = (HttpURLConnection) new URL(url).openConnection();
            con.setInstanceFollowRedirects(false);
            con.setConnectTimeout(20000);
            con.setReadTimeout(90000); // lib-107: كتب حتى 62MB على شبكات ضعيفة
            con.setRequestProperty("User-Agent", "AwradApp");
            int code = con.getResponseCode();
            if (code >= 300 && code < 400) {
                String loc = con.getHeaderField("Location");
                con.disconnect();
                if (loc == null) {
                    throw new Exception("redirect");
                }
                url = new URL(new URL(url), loc).toString();
                continue;
            }
            if (code != 200) {
                con.disconnect();
                throw new Exception("HTTP " + code);
            }
            break;
        }
        InputStream in = con.getInputStream();
        OutputStream os = new FileOutputStream(out);
        try {
            byte[] b = new byte[16384];
            int n;
            long total = 0;
            while ((n = in.read(b)) > 0) {
                if (dlCancel && dlRunning) {
                    throw new Exception("cancelled");
                }
                os.write(b, 0, n);
                total += n;
                if (p != null) {
                    p.bytes(total);
                }
            }
        } finally {
            os.close();
            in.close();
            con.disconnect();
        }
    }

    private static String sha(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        InputStream in = new java.io.FileInputStream(f);
        byte[] b = new byte[16384];
        int n;
        while ((n = in.read(b)) > 0) {
            md.update(b, 0, n);
        }
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte x : md.digest()) {
            sb.append(String.format("%02x", x));
        }
        return sb.toString();
    }

    /** Downloads and verifies one page pack. Blocking: call off the main thread. */
    /** Set for one tap-to-download after the user confirmed the mobile-data dialog (Fathy 46281985). */
    public static volatile boolean mobileOk;

    public static void downloadPage(Context c, String id, Progress p) throws Exception {
        if (!mobileOk && Data.wifiOnlyAudio() && !Data.onWifi(c)) {
            throw new Exception("wifi-only");
        }
        File zip = new File(root(c), id + ".zip.tmp");
        File tmpDir = new File(root(c), id + ".tmp");
        deleteDir(tmpDir);
        fetch(base(c) + "pack-" + id + ".zip", zip, p);
        tmpDir.mkdirs();
        ZipInputStream zi = new ZipInputStream(new java.io.FileInputStream(zip));
        try {
            ZipEntry e;
            byte[] b = new byte[16384];
            while ((e = zi.getNextEntry()) != null) {
                String name = e.getName();
                if (e.isDirectory() || name.contains("/") || name.contains("..") || name.contains("\\")) {
                    continue;
                }
                OutputStream os = new FileOutputStream(new File(tmpDir, name));
                int n;
                while ((n = zi.read(b)) > 0) {
                    os.write(b, 0, n);
                }
                os.close();
            }
        } finally {
            zi.close();
        }
        zip.delete();
        JSONObject man = new JSONObject(readFile(new File(tmpDir, "manifest.json")));
        JSONArray ch = man.getJSONArray("chunks");
        for (int i = 0; i < ch.length(); i++) {
            JSONObject k = ch.getJSONObject(i);
            File f = new File(tmpDir, k.getString("file"));
            if (!f.exists() || !sha(f).equalsIgnoreCase(k.optString("sha256", sha(f)))) {
                deleteDir(tmpDir);
                throw new Exception("bad pack " + id);
            }
        }
        FileOutputStream ok = new FileOutputStream(new File(tmpDir, ".ok"));
        ok.write(String.valueOf(man.optInt("v", 1)).getBytes("UTF-8"));
        ok.close();
        File dst = dir(c, id);
        deleteDir(dst);
        if (!tmpDir.renameTo(dst)) {
            throw new Exception("rename");
        }
    }

    static void deleteDir(File d) {
        File[] in = d.listFiles();
        if (in != null) {
            for (File f : in) {
                f.delete();
            }
        }
        d.delete();
    }

    /** كل صفحات الصوت في الفهرس، بترتيب صفحات التطبيق (42623131). */
    public static java.util.List<String> audioPageIds(Context c) {
        java.util.ArrayList<String> out = new java.util.ArrayList<>();
        JSONObject ix = index(c);
        JSONObject pages = ix == null ? null : ix.optJSONObject("pages");
        if (pages == null) {
            return out;
        }
        try {
            JSONArray ids = Data.pageIds();
            for (int i = 0; i < ids.length(); i++) {
                String id = ids.optString(i);
                if (id.length() > 0 && pages.has(id) && !Data.isDeletedPage(id)) {
                    out.add(id);
                }
            }
        } catch (Throwable ignored) {
        }
        return out;
    }

    /** تصنيف اسم الصفحة: قصيدة/مدح أم ورد (42623131). */
    /** Poem ids, classified by reading each page's content (42637112): verse/nashid/madh/manzuma. */
    private static final java.util.HashSet<String> POEMS = new java.util.HashSet<>(java.util.Arrays.asList(
            "a3333","aba","aekodsya","alahdya","alahmfey","alkwsya","anwar","awlea2","bbbbbm","bbbm6","bbhg","bbnch10","bgff","bnb6","bvhf","cccc4","ccv","ekam","ff33","ffryu","fgh","gff","gg22","ggddy","ggfd","ggfddl","ggfdk","ggg6","gggg9","gguiu","gguj","ghjj","gtii","hfdd","hfdr","hfdyu","hgf46","hgff","hgffj","hgffk","hgffs","hhff","jvc","kadrya","kefbnada","kkk","mmmk","mor3","nabwya","nafhat","nnnnn","nsba","piuf","rfaeya","sale","shazolya","slma1","soaf","sss3","sss4","taba2","talken","tanm7","tmken","ttt9","uuuu","vbbff5","vbnf","vfddy","vgf6","vggf","vgjj","vguig","vgyh","vvbb7","vvcft","vvcg","vvhf","vvvv","vvvv55","vvvv66","wagh","wasel1","wasla3","wasla4","wast5","wast6","www9","xfs","yamn","yyre"));

    public static boolean isPoemId(String id) {
        return POEMS.contains(id);
    }

    public static boolean isPoemLabel(String label) {
        return label.contains("مدح") || label.contains("قصيد") || label.contains("منظومة")
                || label.contains("بردة") || label.contains("مزمر") || label.contains("ديوان");
    }

    public static int missingCountIn(Context c, java.util.List<String> ids) {
        int n = 0;
        for (String id : ids) {
            if (!downloaded(c, id)) {
                n++;
            }
        }
        return n;
    }

    public static long missingBytesIn(Context c, java.util.List<String> ids) {
        JSONObject ix = index(c);
        JSONObject p = ix == null ? null : ix.optJSONObject("pages");
        if (p == null) {
            return 0;
        }
        long b = 0;
        for (String id : ids) {
            if (!downloaded(c, id)) {
                JSONObject e = p.optJSONObject(id);
                b += e == null ? 0 : e.optLong("bytes", 0);
            }
        }
        return b;
    }

    /** Download every page still missing (or outdated). Resumable: finished packs are skipped. */
    public static void downloadAll(Context c) {
        JSONObject ix = index(c);
        JSONObject pages = ix == null ? null : ix.optJSONObject("pages");
        dlError = "";
        if (pages == null) {
            dlError = "الفهرس مش متاح، اتأكد من النت وجرب تاني";
            return;
        }
        java.util.ArrayList<String> todo = new java.util.ArrayList<>();
        long tb = 0;
        Iterator<String> it = pages.keys();
        while (it.hasNext()) {
            String id = it.next();
            if (dlOnly != null && !dlOnly.contains(id)) {
                continue;
            }
            if (!downloaded(c, id)) {
                todo.add(id);
                tb += pages.optJSONObject(id).optLong("bytes", 0);
            }
        }
        dlTotal = todo.size();
        dlDone = 0;
        dlBytes = 0;
        dlBytesTotal = tb;
        for (final String id : todo) {
            if (dlCancel) {
                break;
            }
            final long before = dlBytes;
            boolean okk = false;
            for (int attempt = 0; attempt < 3 && !okk && !dlCancel; attempt++) {
                try {
                    downloadPage(c, id, new Progress() {
                        @Override
                        public void bytes(long n) {
                            dlBytes = before + n;
                        }
                    });
                    okk = true;
                } catch (Throwable e) {
                    dlError = String.valueOf(e.getMessage());
                    try {
                        Thread.sleep(2500);
                    } catch (InterruptedException ignored) {
                    }
                }
            }
            if (!okk) {
                if (dlCancel) {
                    dlError = "";
                } else {
                    dlError = "النت قطع أو الملف مش متاح. اضغط تنزيل تاني وهيكمل من اللي وقف عنده";
                }
                break;
            }
            dlError = "";
            dlDone++;
            dlBytes = before + pages.optJSONObject(id).optLong("bytes", 0);
            NarrService.changed();
        }
    }
}
