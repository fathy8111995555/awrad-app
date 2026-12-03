package com.fathyoman.awrad;

import android.app.Activity;
import android.app.Dialog;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * A dialog whose buttons are pictures of their labels (LabelView, Fathy 46259739): the buttons
 * look the same at any system font size. The message is plain text sized in dp so the
 * system font scale cannot overflow the window; long messages scroll.
 */
final class ImgDialog {
    private ImgDialog() {
    }

    static void confirm(final Activity a, String title, String msg, String okLabel,
                        String cancelLabel, final Runnable ok) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1E1F21);
        bg.setCornerRadius(Ui.dp(a, 20));
        bg.setStroke(Ui.dp(a, 1), 0x66C6A35C);
        box.setBackground(bg);
        box.setPadding(Ui.dp(a, 18), Ui.dp(a, 16), Ui.dp(a, 18), Ui.dp(a, 14));
        if (title != null && title.length() > 0) {
            LabelView t = new LabelView(a, title, 20f, 0xFFE4C76B, true);
            t.setContentDescription(title);
            box.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        TextView m = new TextView(a);
        m.setText(msg);
        m.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        m.setTextColor(0xFFF5F0E1);
        m.setTypeface(Data.typeface());
        m.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        m.setTextDirection(View.TEXT_DIRECTION_RTL);
        m.setLineSpacing(0, 1.3f);
        m.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 14));
        ScrollView sv = new ScrollView(a);
        sv.addView(m);
        box.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.addView(button(a, okLabel, 0xFF2E6F5E, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
                if (ok != null) {
                    ok.run();
                }
            }
        }), cell(a));
        row.addView(button(a, cancelLabel, 0xFF3A3326, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        }), cell(a));
        box.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int sw = a.getResources().getDisplayMetrics().widthPixels;
            int sh = a.getResources().getDisplayMetrics().heightPixels;
            w.setLayout(Math.min(sw - Ui.dp(a, 24), Ui.dp(a, 420)),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            w.getAttributes().height = Math.min(ViewGroup.LayoutParams.WRAP_CONTENT, sh);
        }
        d.show();
    }

    private static LinearLayout.LayoutParams cell(Activity a) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(Ui.dp(a, 5), 0, Ui.dp(a, 5), 0);
        return lp;
    }

    private static View button(Activity a, String label, int fill, View.OnClickListener l) {
        LinearLayout b = new LinearLayout(a);
        b.setGravity(Gravity.CENTER);
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(Ui.dp(a, 14));
        g.setStroke(Ui.dp(a, 1), 0x88C6A35C);
        b.setBackground(g);
        b.setMinimumHeight(Ui.dp(a, 56));
        b.setPadding(Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8));
        LabelView t = new LabelView(a, label, 17f, 0xFFF5F0E1, true);
        t.setContentDescription(label);
        b.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        b.setContentDescription(label);
        b.setClickable(true);
        b.setOnClickListener(l);
        return b;
    }
}
