package com.fathyoman.awrad;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * شاشة المشرف: حالة محتوى الصفحات المنزّل، وفحص القناة الآن، والرجوع للأصول.
 * كل ما تعرضه مقروء من الملفات نفسها (أي ملف يُحمّل فعلًا وبصمته).
 */
public class ContentAdminActivity extends Activity {

    private TextView body;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        ScrollView sc = new ScrollView(this);
        sc.setBackgroundColor(0xFF121315);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        int p = Ui.dp(this, 18);
        box.setPadding(p, p, p, p);
        sc.addView(box, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        TextView t = new TextView(this);
        t.setText("محتوى الصفحات");
        t.setTextColor(0xFFF2F2F2);
        t.setTextSize(20);
        box.addView(t);

        body = new TextView(this);
        body.setTextColor(0xFFB9BCC2);
        body.setTextSize(13);
        body.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        body.setTextIsSelectable(true);
        box.addView(body);

        Button check = new Button(this);
        check.setText("افحص القناة الآن");
        check.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Toast.makeText(ContentAdminActivity.this, "جاري الفحص…", Toast.LENGTH_SHORT).show();
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            ContentUpdater.check(ContentAdminActivity.this, true);
                        } catch (Throwable ignored) {
                        }
                        new Handler(Looper.getMainLooper()).post(new Runnable() {
                            @Override
                            public void run() {
                                refresh();
                            }
                        });
                    }
                }).start();
            }
        });
        box.addView(check);

        Button wipe = new Button(this);
        wipe.setText("امسح المحتوى وارجع للأصول");
        wipe.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ContentChannel.wipe(getFilesDir());
                Data.setAppliedContentVersion(0);
                refresh();
                Toast.makeText(ContentAdminActivity.this, "رجع للأصول داخل الـAPK", Toast.LENGTH_SHORT).show();
            }
        });
        box.addView(wipe);

        setContentView(sc);
        refresh();
    }

    private void refresh() {
        StringBuilder s = new StringBuilder();
        File dir = getFilesDir();
        File base = ContentChannel.base(dir);
        File prev = ContentChannel.prev(base);
        s.append("نسخة المحتوى المثبتة: ").append(ContentChannel.version(base)).append('\n');
        s.append("contentVersion في الإعدادات: ").append(Data.appliedContentVersion()).append('\n');
        s.append("نسخة الـAPK عند التثبيت: ").append(Data.contentBase())
                .append("   نسخة الـAPK الآن: ").append(Update.currentVersionCode(this)).append('\n');
        s.append("المسار الذي يُحمّل الآن: ").append(ContentChannel.indexUrl(base)).append('\n');
        s.append("بصمة tools/index.html في المحتوى: ")
                .append(shortSha(ContentChannel.sha256(ContentChannel.indexFile(base)))).append('\n');
        s.append("نسخة احتياطية سابقة (content.prev): ")
                .append(prev.isDirectory() ? shortSha(ContentChannel.sha256(ContentChannel.indexFile(prev))) : "لا توجد")
                .append('\n');
        s.append("مجلد المحتوى: ").append(base.isDirectory() ? base.getAbsolutePath() : "غير موجود").append('\n');
        s.append("صالح للاستخدام: ").append(ContentChannel.usable(base) ? "نعم" : "لا (أصول)").append('\n');
        s.append("آخر فحص للقناة: ").append(ContentUpdater.lastCheckLabel(ContentAdminActivity.this)).append('\n');
        body.setText(s.toString());
    }

    private static String shortSha(String h) {
        if (h == null || h.length() == 0) {
            return "missing";
        }
        return h.length() > 16 ? h.substring(0, 16) + "…" : h;
    }
}
