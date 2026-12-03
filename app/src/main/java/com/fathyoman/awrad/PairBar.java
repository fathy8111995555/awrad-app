package com.fathyoman.awrad;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * One merged entry per pair of overlapping sections: a luxe two-chip switcher on top of the
 * screen. The active half is gold, the other half opens in place of it.
 */
final class PairBar {
    private PairBar() {
    }

    /** Opens a web tool in the tools screen. */
    static void openWeb(Activity a, String js) {
        Intent i = new Intent(a, ToolsActivity.class);
        i.putExtra(ToolsActivity.EXTRA_JS, js);
        a.startActivity(i);
    }

    /** Wraps content with the switcher. labels[sel] is the current half; go runs for the other. */
    static View wrap(Activity a, View content, String[] labels, int sel, final Runnable go) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setBackgroundColor(Skin.c(0xFF04140E));

        LinearLayout bar = new LinearLayout(a);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(a, 22));
        bg.setColor(Skin.c(0xFF0A2622));
        bg.setStroke(Ui.dp(a, 1), Skin.c(0x66E0B84A));
        bar.setBackground(bg);
        int p = Ui.dp(a, 3);
        bar.setPadding(p, p, p, p);
        for (int k = 0; k < labels.length; k++) {
            TextView t = Ui.textImg(a, labels[k], 14.5f, k == sel ? Skin.c(0xFF1A1405) : Skin.c(0xFFF3DC9A));
            t.setTypeface(Data.typeface(), android.graphics.Typeface.BOLD);
            t.setGravity(Gravity.CENTER);
            t.setPadding(Ui.dp(a, 10), Ui.dp(a, 9), Ui.dp(a, 10), Ui.dp(a, 9));
            if (k == sel) {
                GradientDrawable on = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{Skin.c(0xFFC99A2E), Skin.c(0xFFEBCB6B)});
                on.setCornerRadius(Ui.dp(a, 19));
                t.setBackground(on);
            } else {
                t.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        go.run();
                    }
                });
            }
            bar.addView(t, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(a, 14), Ui.dp(a, 8), Ui.dp(a, 14), Ui.dp(a, 4));
        col.addView(bar, lp);
        if (content.getParent() instanceof ViewGroup) {
            ((ViewGroup) content.getParent()).removeView(content);
        }
        col.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        return col;
    }

    static Runnable web(final Activity a, final String js) {
        return new Runnable() {
            @Override
            public void run() {
                openWeb(a, js);
            }
        };
    }

    static Runnable library(final Activity a, final boolean index) {
        return new Runnable() {
            @Override
            public void run() {
                Intent i = new Intent(a, LibraryActivity.class);
                i.putExtra("index", index);
                a.startActivity(i);
                a.finish();
                a.overridePendingTransition(0, 0);
            }
        };
    }

    /** One slim gold link under the page, for the extra tools that belong to this section. */
    static View footer(Activity a, View content, String label, final Runnable go) {
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setBackgroundColor(Skin.c(0xFF04140E));
        if (content.getParent() instanceof ViewGroup) {
            ((ViewGroup) content.getParent()).removeView(content);
        }
        col.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        TextView t = Ui.textImg(a, label + "  \u203A", 14f, Skin.c(0xFFF3DC9A));
        t.setTypeface(Data.typeface(), android.graphics.Typeface.BOLD);
        t.setGravity(Gravity.CENTER);
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(Ui.dp(a, 16));
        bg.setColor(Skin.c(0xFF0A2622));
        bg.setStroke(Ui.dp(a, 1), Skin.c(0x66E0B84A));
        t.setBackground(bg);
        t.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        t.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                go.run();
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(Ui.dp(a, 14), Ui.dp(a, 4), Ui.dp(a, 14), Ui.dp(a, 8));
        col.addView(t, lp);
        return col;
    }
}
