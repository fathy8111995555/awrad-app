package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * شاشة النسخ الاحتياطي والحماية: نسخ يدوي وتلقائي (يومي، آخر 7 نسخ)،
 * تصدير واستيراد عبر SAF مع تشفير اختياري AES-256-GCM بكلمة سر، تصدير
 * التعديلات فقط، استعادة صفحة بعينها أو التطبيق كاملًا، فحص سلامة
 * الملفات واكتشاف التالف منها مقابل بصمات البناء، سجل عمليات المشرف،
 * وقفل الإجراءات الخطرة بكلمة سر المشرف.
 */
public class BackupActivity extends Activity {

    private static final int REQ_IMPORT = 92;

    private LinearLayout box;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Extras.init(this);
            Theme.init(this);
            build();
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح النسخ الاحتياطي", 18f, Ui.GOLD));
        }
    }

    private void build() {
        FrameLayout root = new FrameLayout(this);
        Theme.apply(root);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(column, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(this, 14);
        bar.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 6));
        TextView t = Ui.text(this, "النسخ الاحتياطي والحماية", 22f, Theme.text());
        t.setTypeface(Data.typeface());
        bar.addView(t);
        column.addView(bar);

        ScrollView scroll = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        box.setPadding(pad, Ui.dp(this, 4), pad, Ui.dp(this, 24));
        scroll.addView(box);
        column.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        showHome();
    }

    private void showHome() {
        box.removeAllViews();

        box.addView(Ui.row(this, R.drawable.ic_restore, "استيراد نسخة احتياطية (ملف)",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("*/*");
                        startActivityForResult(i, REQ_IMPORT);
                    }
                }));

        box.addView(Ui.row(this, R.drawable.ic_restore, "استعادة التطبيق كاملًا من آخر نسخة محلية",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        restoreFromLocal();
                    }
                }));

        box.addView(Ui.row(this, R.drawable.ic_restore, "استعادة صفحة بعينها إلى أصلها",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        restorePagesDialog();
                    }
                }));

        box.addView(Ui.row(this, R.drawable.ic_shield, "فحص سلامة الملفات",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        integrityDialog();
                    }
                }));

        box.addView(Ui.row(this, R.drawable.ic_lock,
                Backup.isDangerLocked()
                        ? "قفل الإجراءات الخطرة: مفعّل" : "قفل الإجراءات الخطرة: غير مفعّل",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Backup.setDangerLocked(!Backup.isDangerLocked());
                        Backup.adminLog(Backup.isDangerLocked()
                                ? "تفعيل قفل الإجراءات الخطرة" : "إيقاف قفل الإجراءات الخطرة");
                        build();
                    }
                }));

        box.addView(Ui.row(this, R.drawable.ic_history, "سجل عمليات المشرف",
                new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        logDialog();
                    }
                }));

        TextView head = Ui.text(this, "نسخ أمان داخلية (تبقى على الجهاز فقط، آخر 7 نسخ)",
                14f, Theme.textDim());
        head.setGravity(Gravity.RIGHT);
        head.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 4));
        box.addView(head);

        List<File> local = Backup.localBackups();
        if (local.isEmpty()) {
            TextView none = Ui.text(this, "لا نسخ محلية بعد.", 14f, Theme.textDim());
            none.setGravity(Gravity.RIGHT);
            box.addView(none);
        }
        for (final File f : local) {
            box.addView(Ui.row(this, R.drawable.ic_save,
                    Backup.stamp(f.lastModified()) + " · " + (f.length() / 1024) + " ك.ب",
                    new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            confirmRestoreFile(f);
                        }
                    }));
        }
    }

    // ------------------------------------------------------------------ restore

    private void restoreFromLocal() {
        List<File> local = Backup.localBackups();
        if (local.isEmpty()) {
            Toast.makeText(this, "لا نسخ محلية بعد", Toast.LENGTH_SHORT).show();
            return;
        }
        confirmRestoreFile(local.get(0));
    }

    private void confirmRestoreFile(final File f) {
        new ImgBuilder(this)
                .setTitle("استعادة نسخة")
                .setMessage("استعادة النسخة المحفوظة " + Backup.stamp(f.lastModified())
                        + "؟ تُستبدل الإعدادات والتعديلات الحالية.")
                .setPositiveButton("استعادة", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        restoreText(readFile(f));
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private String readFile(File f) {
        try {
            InputStream in = new FileInputStream(f);
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] tmp = new byte[8192];
            int n;
            while ((n = in.read(tmp)) > 0) {
                buf.write(tmp, 0, n);
            }
            in.close();
            return new String(buf.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    private void restoreText(final String text) {
        if (text == null) {
            Toast.makeText(this, "تعذر قراءة الملف", Toast.LENGTH_SHORT).show();
            return;
        }
        if (Backup.isEncrypted(text)) {
            final EditText e = new EditText(this);
            e.setHint("كلمة سر النسخة");
            e.setHintTextColor(Theme.textDim());
            e.setTextColor(Theme.text());
            e.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            new ImgBuilder(this)
                    .setTitle("نسخة مشفّرة")
                    .setView(e)
                    .setPositiveButton("فك التشفير والاستعادة",
                            new DialogInterface.OnClickListener() {
                                @Override
                                public void onClick(DialogInterface d, int w) {
                                    try {
                                        restoreText(Backup.decrypt(text,
                                                e.getText().toString()));
                                    } catch (Exception ex) {
                                        Toast.makeText(BackupActivity.this,
                                                "كلمة السر غير صحيحة أو الملف تالف",
                                                Toast.LENGTH_LONG).show();
                                    }
                                }
                            })
                    .setNegativeButton("إلغاء", null)
                    .show();
            return;
        }
        try {
            boolean ok = Backup.restore(new JSONObject(text));
            Toast.makeText(this,
                    ok ? "تمت الاستعادة. أعد فتح التطبيق." : "الملف ليس نسخة صالحة",
                    Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(this, "الملف ليس نسخة صالحة", Toast.LENGTH_LONG).show();
        }
    }

    private void restorePagesDialog() {
        final List<String> edited = Data.editedPageIds();
        if (edited.isEmpty()) {
            Toast.makeText(this, "لا صفحات معدّلة", Toast.LENGTH_SHORT).show();
            return;
        }
        String[] labels = new String[edited.size()];
        for (int i = 0; i < edited.size(); i++) {
            JSONObject node = Data.menuNode(edited.get(i));
            labels[i] = Data.entryTitle(node, i);
        }
        new ImgBuilder(this)
                .setTitle("استعادة صفحة إلى أصلها")
                .setItems(labels, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Data.restorePage(edited.get(which));
                        Backup.adminLog("استعادة صفحة: " + edited.get(which));
                        Toast.makeText(BackupActivity.this, "استُعيدت الصفحة",
                                Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    // ------------------------------------------------------------------ integrity + log

    private void integrityDialog() {
        List<String> bad = Backup.checkIntegrity(this);
        String msg;
        if (bad.isEmpty()) {
            msg = "كل الملفات الأصلية سليمة؛ البصمات تطابق بصمات البناء.";
        } else if (bad.size() == 1 && bad.get(0).startsWith("(")) {
            msg = "ملف البصمات نفسه غير موجود أو تالف؛ أعد تثبيت التطبيق.";
        } else {
            msg = "ملفات تالفة (" + bad.size() + "):\n";
            for (int i = 0; i < bad.size() && i < 12; i++) {
                msg += "• " + bad.get(i) + "\n";
            }
            msg += "\nأعد تثبيت التطبيق أو استعد نسخة سليمة.";
        }
        new ImgBuilder(this)
                .setTitle("فحص سلامة الملفات")
                .setMessage(msg)
                .setPositiveButton("حسنًا", null)
                .show();
    }

    private void logDialog() {
        JSONArray a = Backup.adminLogEntries();
        String msg = "";
        for (int i = a.length() - 1; i >= 0 && i >= a.length() - 30; i--) {
            JSONObject e = a.optJSONObject(i);
            if (e != null) {
                msg += Backup.stamp(e.optLong("ts")) + " — " + e.optString("action") + "\n";
            }
        }
        if (msg.isEmpty()) {
            msg = "لا عمليات مسجلة بعد.";
        }
        new ImgBuilder(this)
                .setTitle("سجل عمليات المشرف")
                .setMessage(msg)
                .setPositiveButton("إغلاق", null)
                .show();
    }

    // ------------------------------------------------------------------ results

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (result != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        try {
            if (request == REQ_IMPORT) {
                InputStream in = getContentResolver().openInputStream(uri);
                ByteArrayOutputStream buf = new ByteArrayOutputStream();
                byte[] tmp = new byte[8192];
                int n;
                while ((n = in.read(tmp)) > 0) {
                    buf.write(tmp, 0, n);
                }
                in.close();
                restoreText(new String(buf.toByteArray(), "UTF-8"));
            }
        } catch (Exception e) {
            Toast.makeText(this, "تعذرت العملية", Toast.LENGTH_SHORT).show();
        }
    }
}
