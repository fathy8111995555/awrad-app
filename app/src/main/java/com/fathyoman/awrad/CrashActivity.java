package com.fathyoman.awrad;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Shows the last crash so it can be read out and sent back. */
public class CrashActivity extends Activity {

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Data.init(this);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFF101820);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 16);
        box.setPadding(pad, pad, pad, pad);

        TextView title = Ui.text(this, "تقرير العطل", 22f, 0xFFC9A227);
        title.setTypeface(Data.typeface());
        box.addView(title);

        TextView hint = Ui.text(this, "آخر خطأ سُجّل على الجهاز. انسخه وأرسله.", 13f, 0xFF9FB3C8);
        hint.setTypeface(Data.typeface());
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.setMargins(0, Ui.dp(this, 6), 0, Ui.dp(this, 12));
        box.addView(hint, hlp);

        ScrollView scroll = new ScrollView(this);
        TextView body = Ui.text(this, Data.readCrash(), 12f, 0xFFF5F0E1);
        body.setTextIsSelectable(true);
        body.setGravity(Gravity.LEFT);
        scroll.addView(body);
        box.addView(scroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView go = Ui.chip(this, "متابعة", 0xFF2E7D5B);
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new android.content.Intent(CrashActivity.this, MenuActivity.class));
                finish();
            }
        });
        actions.addView(go);

        TextView full = Ui.chip(this, "السجل الكامل", 0xFF122F52);
        full.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new android.content.Intent(CrashActivity.this, LogActivity.class));
            }
        });
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        flp.setMargins(Ui.dp(this, 10), 0, 0, 0);
        actions.addView(full, flp);

        TextView clear = Ui.chip(this, "حذف التقرير", 0xFF3A3F4B);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Data.clearCrash();
                startActivity(new android.content.Intent(CrashActivity.this, MenuActivity.class));
                finish();
            }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(Ui.dp(this, 10), 0, 0, 0);
        actions.addView(clear, clp);

        box.addView(actions, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(box, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        setContentView(root);
    }
}
