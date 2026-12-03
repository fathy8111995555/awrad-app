package com.fathyoman.awrad;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.ParcelFileDescriptor;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * المكتبة العلمية والروحانية (feature-list section 7): a structured,
 * offline library. Ships EMPTY by design - Fathy imports his own books
 * (PDF or TXT) through the importer; no content is invented or bundled.
 *
 * Covers: the 12 shelves (كتب الطريقة الإخلاصية، التصوف والسلوك، الحكم
 * والمواعظ، الشروح والتفسيرات، السيرة، الشمائل، تراجم المشايخ، المصطلحات،
 * المقامات والأحوال، آداب الطريق، آداب الذكر، آداب الصحبة)، فهرس المؤلفات
 * والمراجع (index by author)، البحث داخل الكتب (full text search inside
 * imported TXT books; PDF pages are images to Android so search there is
 * limited to title/author/notes - stated honestly in the reader)، علامات
 * مرجعية (bookmarks)، ملاحظات على الصفحات (page notes)، تصنيف حسب المؤلف،
 * بيانات المصدر والطبعة، وقارئ PDF داخلي (BookReaderActivity via
 * android.graphics.pdf.PdfRenderer, minSdk 21).
 *
 * Books are copied into filesDir/library/; the index lives in
 * SharedPreferences "awrad_library".
 */
public final class Library {

    public static final class Cat {
        public final String key;
        public final String label;

        Cat(String k, String l) {
            key = k;
            label = l;
        }
    }

    public static final Cat[] CATS = {
            new Cat("ikhlasiya", "كتب الطريقة الإخلاصية"),
            // lib-107 (Fathy 53271142): رفوف الفهرس الجديد
            new Cat("salat", "الصلاة على النبي ﷺ ودلائل الخيرات"),
            new Cat("karamat", "كرامات الأولياء ومناقبهم"),
            new Cat("ahlbayt", "آل البيت"),
            new Cat("tasawwuf", "كتب التصوف والسلوك"),
            new Cat("hikam", "الحكم والمواعظ"),
            new Cat("shuruh", "الشروح والتفسيرات"),
            new Cat("sira", "السيرة النبوية"),
            new Cat("shamail", "الشمائل المحمدية"),
            new Cat("tarajim", "تراجم المشايخ"),
            new Cat("mustalahat", "المصطلحات الصوفية"),
            new Cat("maqamat", "المقامات والأحوال"),
            new Cat("adab_tariq", "آداب الطريق"),
            new Cat("adab_dhikr", "آداب الذكر"),
            new Cat("adab_suhba", "آداب الصحبة"),
    };

    public static final String TYPE_PDF = "pdf";
    public static final String TYPE_TXT = "txt";

    private Library() {
    }

    private static SharedPreferences prefs() {
        return Extras.app().getSharedPreferences("awrad_library", Context.MODE_PRIVATE);
    }

    static File dir() {
        File d = new File(Extras.app().getFilesDir(), "library");
        if (!d.isDirectory()) {
            d.mkdirs();
        }
        return d;
    }

    public static String catLabel(String key) {
        for (Cat c : cats()) {
            if (c.key.equals(key)) {
                return c.label;
            }
        }
        return CATS[0].label;
    }

    // Fathy 42907129: shelves created inside the app (admin «كتاب جديد»).
    public static List<Cat> cats() {
        List<Cat> out = new ArrayList<Cat>(java.util.Arrays.asList(CATS));
        try {
            org.json.JSONObject o = new org.json.JSONObject(prefs().getString("custom_cats", "{}"));
            org.json.JSONArray names = o.names();
            if (names != null) {
                for (int i = 0; i < names.length(); i++) {
                    String k = names.optString(i);
                    out.add(new Cat(k, o.optString(k)));
                }
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static String addCat(String label) {
        String key = "custom_" + System.currentTimeMillis();
        try {
            org.json.JSONObject o = new org.json.JSONObject(prefs().getString("custom_cats", "{}"));
            o.put(key, label);
            prefs().edit().putString("custom_cats", o.toString()).apply();
        } catch (Exception ignored) {
        }
        return key;
    }

    /** A book typed inside the app: stored as txt, opens in the same reader and shelf. */
    public static String createBook(String title, String author, String cat, String text) {
        try {
            String id = "b" + System.currentTimeMillis();
            java.io.File out = new java.io.File(dir(), id + "." + TYPE_TXT);
            java.io.FileOutputStream fos = new java.io.FileOutputStream(out);
            fos.write(text.getBytes("UTF-8"));
            fos.close();
            int pages = Math.max(1, (int) Math.ceil(text.length()
                    / (double) BookReaderActivity.TXT_CHARS_PER_PAGE));
            JSONObject b = new JSONObject();
            b.put("id", id);
            b.put("title", title == null || title.trim().isEmpty() ? "كتابي" : title.trim());
            b.put("author", author == null ? "" : author.trim());
            b.put("cat", cat == null ? CATS[0].key : cat);
            b.put("source", "");
            b.put("edition", "");
            b.put("file", out.getName());
            b.put("type", TYPE_TXT);
            b.put("pages", pages);
            b.put("added", System.currentTimeMillis());
            saveBook(b);
            return id;
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ index

    private static JSONObject index() {
        try {
            return new JSONObject(prefs().getString("index", "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    private static void putIndex(JSONObject o) {
        prefs().edit().putString("index", o.toString()).apply();
    }

    /** All books, newest first. */
    public static List<JSONObject> books() {
        List<JSONObject> out = new ArrayList<JSONObject>();
        JSONObject idx = index();
        JSONArray names = idx.names();
        if (names == null) {
            return out;
        }
        for (int i = 0; i < names.length(); i++) {
            JSONObject b = idx.optJSONObject(names.optString(i));
            // lib-107: بعد استرجاع نسخة احتياطية على هاتف جديد قد يبقى القيد بلا ملفه
            // (مجلد المكتبة مستثنى من النسخ) — أخفِه ليعيد المستخدم تنزيله من الفهرس
            if (b != null && bookFile(b).isFile()
                    && (!"dev".equals(b.optString("vis")) || Data.adminSessionActive())) {
                out.add(b);
            }
        }
        java.util.Collections.sort(out, new java.util.Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject a, JSONObject b) {
                return Long.compare(b.optLong("added"), a.optLong("added"));
            }
        });
        return out;
    }

    public static List<JSONObject> booksIn(String cat) {
        List<JSONObject> out = new ArrayList<JSONObject>();
        for (JSONObject b : books()) {
            if (cat.equals(b.optString("cat"))) {
                out.add(b);
            }
        }
        return out;
    }

    public static JSONObject book(String id) {
        return index().optJSONObject(id);
    }

    public static int count(String cat) {
        return booksIn(cat).size();
    }

    public static int total() {
        return books().size();
    }

    /** فهرس المؤلفات والمراجع: books grouped by author (blank = غير محدد). */
    public static Map<String, List<JSONObject>> byAuthor() {
        Map<String, List<JSONObject>> out = new LinkedHashMap<String, List<JSONObject>>();
        List<JSONObject> all = books();
        java.util.Collections.sort(all, new java.util.Comparator<JSONObject>() {
            @Override
            public int compare(JSONObject a, JSONObject b) {
                return a.optString("author", "غير محدد")
                        .compareTo(b.optString("author", "غير محدد"));
            }
        });
        for (JSONObject b : all) {
            String author = b.optString("author").trim();
            if (author.isEmpty()) {
                author = "غير محدد";
            }
            List<JSONObject> list = out.get(author);
            if (list == null) {
                list = new ArrayList<JSONObject>();
                out.put(author, list);
            }
            list.add(b);
        }
        return out;
    }

    public static void saveBook(JSONObject b) {
        try {
            Publish.booksChanged();
        } catch (Throwable ignored) {
        }
        JSONObject idx = index();
        try {
            idx.put(b.getString("id"), b);
        } catch (Exception ignored) {
        }
        putIndex(idx);
    }

    public static void deleteBook(String id) {
        try {
            Publish.booksChanged();
        } catch (Throwable ignored) {
        }
        JSONObject b = book(id);
        if (b != null) {
            File f = new File(dir(), b.optString("file"));
            if (f.isFile()) {
                f.delete();
            }
        }
        JSONObject idx = index();
        idx.remove(id);
        putIndex(idx);
        prefs().edit().remove("marks_" + id).remove("notes_" + id)
                .remove("pos_" + id).apply();
    }

    // ------------------------------------------------------------------ import

    /**
     * Copies a picked PDF/TXT into filesDir/library/ and indexes it.
     * Returns the new book id, or null on failure.
     */
    public static String importBook(Context c, Uri uri, String displayName, String cat) {
        try {
            String name = displayName != null ? displayName : "book";
            String lower = name.toLowerCase(java.util.Locale.US);
            String type;
            if (lower.endsWith(".pdf")) {
                type = TYPE_PDF;
            } else if (lower.endsWith(".txt")) {
                type = TYPE_TXT;
            } else {
                String mime = c.getContentResolver().getType(uri);
                type = (mime != null && mime.contains("pdf")) ? TYPE_PDF : TYPE_TXT;
                if (type == TYPE_TXT && mime != null && !mime.startsWith("text")) {
                    return null;
                }
            }
            String id = "b" + System.currentTimeMillis();
            File out = new File(dir(), id + "." + type);
            InputStream in = c.getContentResolver().openInputStream(uri);
            if (in == null) {
                return null;
            }
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) {
                fos.write(buf, 0, n);
            }
            in.close();
            fos.close();

            int pages = 0;
            if (TYPE_PDF.equals(type)) {
                try {
                    ParcelFileDescriptor pfd = ParcelFileDescriptor.open(out,
                            ParcelFileDescriptor.MODE_READ_ONLY);
                    PdfRenderer r = new PdfRenderer(pfd);
                    pages = r.getPageCount();
                    r.close();
                    pfd.close();
                } catch (Exception e) {
                    out.delete();
                    return null;
                }
            } else {
                BufferedReader br = new BufferedReader(
                        new InputStreamReader(new java.io.FileInputStream(out), "UTF-8"));
                long chars = 0;
                String ln;
                while ((ln = br.readLine()) != null) {
                    chars += ln.length() + 1;
                }
                br.close();
                pages = Math.max(1, (int) Math.ceil(chars / (double) BookReaderActivity.TXT_CHARS_PER_PAGE));
            }

            String title = name.replaceFirst("\\.[^.]+$", "").replace('_', ' ').trim();
            JSONObject b = new JSONObject();
            b.put("id", id);
            b.put("title", title.isEmpty() ? "كتاب" : title);
            b.put("author", "");
            b.put("cat", cat == null ? CATS[0].key : cat);
            b.put("source", "");
            b.put("edition", "");
            b.put("file", out.getName());
            b.put("type", type);
            b.put("pages", pages);
            b.put("added", System.currentTimeMillis());
            saveBook(b);
            return id;
        } catch (Exception e) {
            return null;
        }
    }

    public static File bookFile(JSONObject b) {
        return new File(dir(), b.optString("file"));
    }

    // ------------------------------------------------------------------ position

    public static int position(String bookId) {
        return prefs().getInt("pos_" + bookId, 0);
    }

    public static void setPosition(String bookId, int page) {
        prefs().edit().putInt("pos_" + bookId, page).apply();
    }

    // ------------------------------------------------------------------ bookmarks

    public static JSONArray marks(String bookId) {
        try {
            return new JSONArray(prefs().getString("marks_" + bookId, "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static boolean isMarked(String bookId, int page) {
        JSONArray a = marks(bookId);
        for (int i = 0; i < a.length(); i++) {
            if (a.optJSONObject(i) != null && a.optJSONObject(i).optInt("page") == page) {
                return true;
            }
        }
        return false;
    }

    public static boolean toggleMark(String bookId, int page) {
        JSONArray a = marks(bookId);
        JSONArray out = new JSONArray();
        boolean found = false;
        for (int i = 0; i < a.length(); i++) {
            JSONObject m = a.optJSONObject(i);
            if (m != null && m.optInt("page") == page) {
                found = true;
            } else if (m != null) {
                out.put(m);
            }
        }
        if (!found) {
            try {
                JSONObject m = new JSONObject();
                m.put("page", page);
                m.put("ts", System.currentTimeMillis());
                out.put(m);
            } catch (Exception ignored) {
            }
        }
        prefs().edit().putString("marks_" + bookId, out.toString()).apply();
        return !found;
    }

    // ------------------------------------------------------------------ page notes

    /** قائمة قراءة صفحة الوراق (JSON لمعرفات الكتب) — 42609878. */
    public static String readingList() {
        return prefs().getString("reading_list", "[]");
    }

    public static void setReadingList(String json) {
        prefs().edit().putString("reading_list", json == null || json.length() == 0 ? "[]" : json).apply();
    }

    public static int notesCount(String bookId) {
        return notesObj(bookId).length();
    }

    private static JSONObject notesObj(String bookId) {
        try {
            return new JSONObject(prefs().getString("notes_" + bookId, "{}"));
        } catch (Exception e) {
            return new JSONObject();
        }
    }

    public static String pageNote(String bookId, int page) {
        return notesObj(bookId).optString(String.valueOf(page), "");
    }

    public static void setPageNote(String bookId, int page, String note) {
        JSONObject o = notesObj(bookId);
        try {
            if (note == null || note.trim().isEmpty()) {
                o.remove(String.valueOf(page));
            } else {
                o.put(String.valueOf(page), note.trim());
            }
        } catch (Exception ignored) {
        }
        prefs().edit().putString("notes_" + bookId, o.toString()).apply();
    }

    public static int noteCount(String bookId) {
        return notesObj(bookId).length();
    }

    // ------------------------------------------------------------------ search

    public static final class Hit {
        public String bookId;
        public String bookTitle;
        public int page; // 1-based; line-based page for TXT books
        public String excerpt;

        public Hit(String id, String title, int p, String ex) {
            bookId = id;
            bookTitle = title;
            page = p;
            excerpt = ex;
        }
    }

    /** Search titles, authors and page notes across the library. */
    public static List<Hit> searchLibrary(String query) {
        List<Hit> out = new ArrayList<Hit>();
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            return out;
        }
        for (JSONObject b : books()) {
            if (b.optString("title").contains(q) || b.optString("author").contains(q)) {
                out.add(new Hit(b.optString("id"), b.optString("title"), 0,
                        catLabel(b.optString("cat"))));
            }
            JSONObject notes = notesObj(b.optString("id"));
            JSONArray keys = notes.names();
            if (keys != null) {
                for (int i = 0; i < keys.length(); i++) {
                    String note = notes.optString(keys.optString(i));
                    if (note.contains(q)) {
                        out.add(new Hit(b.optString("id"), b.optString("title"),
                                Integer.parseInt(keys.optString(i)) + 1, note));
                    }
                }
            }
        }
        return out;
    }

    /**
     * Full-text search inside an imported TXT book. Returns up to 50 hits.
     * PDF books render as page images on Android, so in-book search is
     * limited to TXT imports (and page notes for PDFs).
     */
    public static List<Hit> searchInBook(JSONObject b, String query) {
        List<Hit> out = new ArrayList<Hit>();
        String q = query == null ? "" : query.trim();
        if (b == null || q.isEmpty()) {
            return out;
        }
        if (TYPE_PDF.equals(b.optString("type"))) {
            return out;
        }
        try {
            BufferedReader br = new BufferedReader(new InputStreamReader(
                    new java.io.FileInputStream(bookFile(b)), "UTF-8"));
            String line;
            int lineNo = 0;
            while ((line = br.readLine()) != null && out.size() < 50) {
                lineNo++;
                if (line.contains(q)) {
                    int page = (lineNo - 1) / BookReaderActivity.TXT_LINES_PER_PAGE;
                    String ex = line.trim();
                    if (ex.length() > 90) {
                        int at = Math.max(0, ex.indexOf(q) - 35);
                        ex = "…" + ex.substring(at, Math.min(ex.length(), at + 90)) + "…";
                    }
                    out.add(new Hit(b.optString("id"), b.optString("title"), page, ex));
                }
            }
            br.close();
        } catch (Exception ignored) {
        }
        return out;
    }
}
