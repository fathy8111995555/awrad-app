package com.fathyoman.awrad;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** Diagnostics: version, device, the app log and the last crash, with copy and share. */
public class LogActivity extends Activity {

    private String dump = "";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Data.init(this);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF101820);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 14);
        box.setPadding(pad, pad, pad, pad);

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        TextView title = Ui.text(this, "سجل الأخطاء", 22f, 0xFFC9A227);
        title.setTypeface(Data.typeface());
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView back = Ui.chip(this, "رجوع", 0xFF122F52);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        head.addView(back);
        box.addView(head);

        dump = report();

        ScrollView scroll = new ScrollView(this);
        TextView body = Ui.text(this, dump, 11f, 0xFFF5F0E1);
        body.setTextIsSelectable(true);
        body.setGravity(Gravity.LEFT);
        scroll.addView(body);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f);
        slp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        box.addView(scroll, slp);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView copy = Ui.chip(this, "نسخ", 0xFF2E7D5B);
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("awrad-log", dump));
                    Toast.makeText(LogActivity.this, "تم النسخ", Toast.LENGTH_SHORT).show();
                } catch (Throwable e) {
                    Data.saveCrash(e);
                }
            }
        });
        actions.addView(copy);

        TextView share = Ui.chip(this, "مشاركة", 0xFF122F52);
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    Intent i = new Intent(Intent.ACTION_SEND);
                    i.setType("text/plain");
                    i.putExtra(Intent.EXTRA_SUBJECT, "سجل الأوراد");
                    i.putExtra(Intent.EXTRA_TEXT, dump);
                    startActivity(Intent.createChooser(i, "مشاركة السجل"));
                } catch (Throwable e) {
                    Data.saveCrash(e);
                }
            }
        });
        LinearLayout.LayoutParams shlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        shlp.setMargins(Ui.dp(this, 8), 0, 0, 0);
        actions.addView(share, shlp);

        TextView clear = Ui.chip(this, "تفريغ", 0xFF3A3F4B);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Data.clearLog();
                Data.clearCrash();
                recreate();
            }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(Ui.dp(this, 8), 0, 0, 0);
        actions.addView(clear, clp);

        box.addView(actions);
        root.addView(box, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        FrameLayout frame = new FrameLayout(this);
        frame.addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        StarFab.attach(this, frame);
        setContentView(frame);
        Data.log("diagnostics opened");
    }

    private String report() {
        StringBuilder b = new StringBuilder();
        b.append("app: ").append(Data.appName()).append('\n');
        b.append("package: ").append(getPackageName()).append('\n');
        try {
            android.content.pm.PackageInfo pi = getPackageManager().getPackageInfo(getPackageName(), 0);
            b.append("versionName: ").append(pi.versionName).append('\n');
            b.append("versionCode: ").append(pi.versionCode).append('\n');
        } catch (Throwable e) {
            b.append("version: unknown\n");
        }
        b.append("android: ").append(Build.VERSION.RELEASE).append(" (api ").append(Build.VERSION.SDK_INT).append(")\n");
        b.append("device: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append('\n');
        b.append("abi: ").append(Build.SUPPORTED_ABIS.length > 0 ? Build.SUPPORTED_ABIS[0] : "?").append('\n');
        b.append("pages: ").append(Data.pageIds().length()).append('\n');
        b.append("content version: ").append(Data.appliedContentVersion()).append('\n');
        b.append("\n---- last crash ----\n");
        String crash = Data.readCrash();
        b.append(crash.length() > 0 ? crash : "(none)\n");
        b.append("\n---- log ----\n");
        b.append(Data.logTail());
        return b.toString();
    }
}
