package com.fathyoman.awrad;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Map;

/** Full-screen ornate search: stacked result cards, highlighted snippets, jump to the exact spot. */
final class SearchUi {
    private SearchUi() {
    }

    static final int GOLD = 0xFFE4C76B, GOLD2 = 0xFFC9A227;

    /** Search text with Arabic marks removed and letter variants merged; map[i] = index in the original. */
    static final class N {
        String s;
        int[] map;
    }

    static N norm(String src) {
        N n = new N();
        StringBuilder sb = new StringBuilder(src.length());
        int[] m = new int[src.length() + 1];
        for (int i = 0; i < src.length(); i++) {
            char c = src.charAt(i);
            if ((c >= '\u064B' && c <= '\u065F') || c == '\u0670' || c == '\u0640'
                    || (c >= '\u06D6' && c <= '\u06ED')) {
                continue;
            }
            if (c == '\u0623' || c == '\u0625' || c == '\u0622' || c == '\u0671') {
                c = '\u0627';
            } else if (c == '\u0649') {
                c = '\u064A';
            } else if (c == '\u0629') {
                c = '\u0647';
            } else {
                c = Character.toLowerCase(c);
            }
            m[sb.length()] = i;
            sb.append(c);
        }
        m[sb.length()] = src.length();
        n.s = sb.toString();
        n.map = m;
        return n;
    }

    static CharSequence hl(String text, String q) {
        SpannableString s = new SpannableString(text);
        if (q != null && q.length() > 0) {
            N n = norm(text);
            String nq = norm(q).s;
            if (nq.length() > 0) {
                int at = n.s.indexOf(nq);
                while (at >= 0) {
                    int from = n.map[at];
                    int to = n.map[at + nq.length() - 1] + 1;
                    s.setSpan(new BackgroundColorSpan(0xFFE4C76B), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    s.setSpan(new ForegroundColorSpan(0xFF06182B), from, to, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    at = n.s.indexOf(nq, at + nq.length());
                }
            }
        }
        return s;
    }

    static View diamondLine(Activity a) {
        LinearLayout row = new LinearLayout(a);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View l = new View(a);
        l.setBackground(new GradientDrawable(GradientDrawable.Orientation.RIGHT_LEFT, new int[]{0x00C9A227, 0xFFC9A227}));
        View r = new View(a);
        r.setBackground(new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{0x00C9A227, 0xFFC9A227}));
        View d = new View(a);
        d.setBackgroundColor(GOLD);
        d.setRotation(45);
        row.addView(l, new LinearLayout.LayoutParams(0, Ui.dp(a, 1), 1));
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(Ui.dp(a, 9), Ui.dp(a, 9));
        dp.setMargins(Ui.dp(a, 10), 0, Ui.dp(a, 10), 0);
        row.addView(d, dp);
        row.addView(r, new LinearLayout.LayoutParams(0, Ui.dp(a, 1), 1));
        return row;
    }

    static void open(final Activity a) {
        final Dialog dlg = new Dialog(a, android.R.style.Theme_DeviceDefault_Dialog_NoActionBar);
        Window w = dlg.getWindow();
        w.setBackgroundDrawable(new ColorDrawable(0x00000000));
        w.setDimAmount(0.6f);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);

        final LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        GradientDrawable panelBg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Skin.c(0xFF0B3A2D), Skin.c(0xFF072A20), Skin.c(0xFF04170F)});
        panelBg.setCornerRadius(Ui.dp(a, 24));
        panelBg.setStroke(Ui.dp(a, 3), GOLD2);
        GradientDrawable inner = new GradientDrawable();
        inner.setCornerRadius(Ui.dp(a, 17));
        inner.setColor(0x00000000);
        inner.setStroke(Ui.dp(a, 1), GOLD);
        android.graphics.drawable.LayerDrawable frame = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{panelBg, inner});
        frame.setLayerInset(1, Ui.dp(a, 7), Ui.dp(a, 7), Ui.dp(a, 7), Ui.dp(a, 7));
        root.setBackground(frame);
        root.setPadding(Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 20), Ui.dp(a, 14));

        LinearLayout head = new LinearLayout(a);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(a);
        title.setText("البحث في الأوراد");
        title.setTextColor(GOLD);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        head.addView(new View(a), new LinearLayout.LayoutParams(Ui.dp(a, 40), 1));
        head.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        ImageView x = new ImageView(a);
        x.setImageResource(R.drawable.ic_close);
        x.setColorFilter(GOLD);
        x.setPadding(Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8), Ui.dp(a, 8));
        GradientDrawable xb = new GradientDrawable();
        xb.setShape(GradientDrawable.OVAL);
        xb.setColor(0x22FFFFFF);
        xb.setStroke(Ui.dp(a, 1), 0x88C9A227);
        x.setBackground(xb);
        x.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dlg.dismiss();
            }
        });
        head.addView(x, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
        root.addView(head);
        LinearLayout.LayoutParams dl = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 12));
        dl.setMargins(0, Ui.dp(a, 8), 0, Ui.dp(a, 10));
        root.addView(diamondLine(a), dl);

        LinearLayout field = new LinearLayout(a);
        field.setOrientation(LinearLayout.HORIZONTAL);
        field.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable fb = new GradientDrawable();
        fb.setCornerRadius(Ui.dp(a, 26));
        fb.setColor(0x26FFFFFF);
        fb.setStroke(Ui.dp(a, 1), 0xCCC9A227);
        field.setBackground(fb);
        field.setPadding(Ui.dp(a, 16), 0, Ui.dp(a, 6), 0);
        final EditText input = new EditText(a);
        input.setHint("اكتب كلمة للبحث في كل الأوراد");
        input.setHintTextColor(0x88F5F0E1);
        input.setTextColor(0xFFF5F0E1);
        input.setTextSize(17);
        input.setBackground(null);
        input.setSingleLine(true);
        input.setTextDirection(View.TEXT_DIRECTION_RTL);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        field.addView(input, new LinearLayout.LayoutParams(0, Ui.dp(a, 50), 1));
        final ImageView go = new ImageView(a);
        go.setImageResource(R.drawable.ic_search);
        go.setColorFilter(0xFF06182B);
        go.setPadding(Ui.dp(a, 9), Ui.dp(a, 9), Ui.dp(a, 9), Ui.dp(a, 9));
        GradientDrawable gb = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{GOLD, GOLD2});
        gb.setShape(GradientDrawable.OVAL);
        go.setBackground(gb);
        field.addView(go, new LinearLayout.LayoutParams(Ui.dp(a, 38), Ui.dp(a, 38)));
        root.addView(field, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final ScrollView sv = new ScrollView(a);
        sv.setVerticalScrollBarEnabled(false);
        final LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, Ui.dp(a, 10), 0, Ui.dp(a, 24));
        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1));
        dlg.setContentView(root);

        final int[] seq = new int[]{0};
        final Runnable run = new Runnable() {
            @Override
            public void run() {
                final String q = input.getText().toString().trim();
                list.removeAllViews();
                final int my = ++seq[0];
                if (q.length() < 2) {
                    note(a, list, "اكتب حرفين على الأقل");
                    return;
                }
                int n = pages(a, dlg, list, q);
                if (n == 0) {
                    note(a, list, "لا نتائج في صفحات الأوراد");
                }
                final String q2 = norm(q).s;
                String js = "(function(){try{var n=function(s){return String(s||'').replace(/[\\u064B-\\u065F\\u0670\\u0640]/g,'').replace(/[\\u0623\\u0625\\u0622\\u0671]/g,'\\u0627').replace(/\\u0649/g,'\\u064A').replace(/\\u0629/g,'\\u0647').toLowerCase()};var q=" + JSONObject.quote(q2)
                        + ";return JSON.stringify(awAllCards().filter(function(x){return n(x.card.text).indexOf(q)>=0||n(x.sectionName).indexOf(q)>=0}).slice(0,60).map(function(x){return {t:String(x.card.text||'').slice(0,160),s:String(x.sectionName||''),i:String(x.sectionId),c:x.card.count||0,g:x.card.target||0}}))}catch(e){return '[]'}})()";
                ToolsActivity.evalJs(js, new android.webkit.ValueCallback<String>() {
                    @Override
                    public void onReceiveValue(String r) {
                        try {
                            if (r == null || my != seq[0]) {
                                return;
                            }
                            Object v = new org.json.JSONTokener(r).nextValue();
                            JSONArray arr = new JSONArray(String.valueOf(v));
                            if (arr.length() == 0) {
                                return;
                            }
                            header(a, list, "من أذكاري (" + AwWidgets.ar(arr.length()) + ")");
                            for (int k = 0; k < arr.length(); k++) {
                                final JSONObject o = arr.optJSONObject(k);
                                card(a, list, o.optString("s") + " \u00b7 " + AwWidgets.ar(o.optInt("c")) + "/" + AwWidgets.ar(o.optInt("g")),
                                        o.optString("t"), q, k, new View.OnClickListener() {
                                            @Override
                                            public void onClick(View vv) {
                                                PairBar.openWeb(a, "try{awOpenFoundSection(" + JSONObject.quote(o.optString("i")) + ")}catch(e){}");
                                                dlg.dismiss();
                                            }
                                        });
                            }
                        } catch (Throwable ignored) {
                        }
                    }
                });
            }
        };
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent e) {
                run.run();
                return true;
            }
        });
        final android.os.Handler hnd = new android.os.Handler();
        input.addTextChangedListener(new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence c, int x, int y, int z) { }
            public void onTextChanged(CharSequence c, int x, int y, int z) { }
            public void afterTextChanged(android.text.Editable e) {
                hnd.removeCallbacks(run);
                if (e.toString().trim().length() >= 2) {
                    hnd.postDelayed(run, 400);
                }
            }
        });
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                run.run();
            }
        });
        try {
            ToolsActivity.warm(a.getApplicationContext());
        } catch (Throwable ignored) {
        }
        root.setAlpha(0f);
        root.setTranslationY(Ui.dp(a, 18));
        android.util.DisplayMetrics dm = a.getResources().getDisplayMetrics();
        dlg.show();
        WindowManager.LayoutParams wl = w.getAttributes();
        wl.width = (int) (dm.widthPixels * 0.92f);
        wl.height = (int) (dm.heightPixels * 0.70f);
        wl.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        wl.y = Ui.dp(a, 56);
        w.setAttributes(wl);
        root.animate().alpha(1f).translationY(0).setDuration(220).start();
        input.requestFocus();
    }

    static void note(Activity a, LinearLayout list, String t) {
        TextView n = new TextView(a);
        n.setText(t);
        n.setTextColor(0xAAF5F0E1);
        n.setTextSize(15);
        n.setGravity(Gravity.CENTER);
        n.setPadding(0, Ui.dp(a, 30), 0, 0);
        list.addView(n);
    }

    static void header(Activity a, LinearLayout list, String t) {
        TextView h = new TextView(a);
        h.setText(t);
        h.setTextColor(GOLD);
        h.setTextSize(14);
        h.setTypeface(Typeface.DEFAULT_BOLD);
        h.setPadding(Ui.dp(a, 4), Ui.dp(a, 12), 0, Ui.dp(a, 6));
        list.addView(h);
        list.addView(diamondLine(a), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(a, 8)));
    }

    static void card(Activity a, LinearLayout list, String head, String snippet, String q, int idx, View.OnClickListener click) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{Skin.c(0xFF0F4A39), Skin.c(0xFF08291F)});
        bg.setCornerRadius(Ui.dp(a, 18));
        bg.setStroke(Ui.dp(a, 1), 0x77C9A227);
        c.setBackground(bg);
        c.setPadding(Ui.dp(a, 16), Ui.dp(a, 12), Ui.dp(a, 16), Ui.dp(a, 14));
        TextView t = new TextView(a);
        t.setText(head);
        t.setTextColor(GOLD);
        t.setTextSize(14);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        c.addView(t);
        TextView s = new TextView(a);
        s.setText(hl(snippet, q));
        s.setTextColor(0xFFF5F0E1);
        s.setTextSize(17);
        s.setLineSpacing(0, 1.35f);
        s.setPadding(0, Ui.dp(a, 6), 0, 0);
        s.setMaxLines(4);
        s.setEllipsize(android.text.TextUtils.TruncateAt.END);
        c.addView(s);
        c.setOnClickListener(click);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(a, 6), 0, Ui.dp(a, 6));
        list.addView(c, lp);
        if (idx < 10) {
            c.setAlpha(0f);
            c.setTranslationY(Ui.dp(a, 14));
            c.animate().alpha(1f).translationY(0).setStartDelay(idx * 35L).setDuration(240).start();
        }
    }

    /** Native pages. Returns number of result cards. */
    static int pages(final Activity a, final Dialog dlg, LinearLayout list, final String q) {
        Map<String, String> titles = StarFab.menuTitles();
        JSONArray ids = Data.pageIds();
        final String nq = norm(q).s;
        int shown = 0;
        for (int i = 0; i < ids.length() && shown < 300; i++) {
            final String pid = ids.optString(i);
            JSONObject pg = Data.page(pid);
            if (pg == null) {
                continue;
            }
            String name = pg.optString("name", "");
            String shownTitle = name.length() > 0 ? name : Data.pageTitle(pid);
            if (Data.looksLikePath(shownTitle)) {
                shownTitle = "صفحة";
            }
            boolean titleHit = norm(shownTitle).s.indexOf(nq) >= 0;
            JSONArray texts = pg.optJSONArray("texts");
            int tn = texts == null ? 0 : texts.length();
            int hits = 0;
            String snippet = "";
            String first = "";
            for (int t = 0; t < tn; t++) {
                String body;
                try {
                    body = Data.text(pid, t);
                } catch (Throwable e) {
                    body = "";
                }
                if (body == null) {
                    continue;
                }
                if (first.length() == 0 && body.trim().length() > 0) {
                    String bt = body.trim();
                    first = bt.substring(0, Math.min(bt.length(), 140)).replace('\n', ' ');
                }
                N nb = norm(body);
                int at = nb.s.indexOf(nq);
                while (at >= 0) {
                    hits++;
                    if (snippet.length() == 0) {
                        int from = nb.map[Math.max(0, at - 60)];
                        int to = nb.map[Math.min(nb.s.length(), at + nq.length() + 80)];
                        snippet = (from > 0 ? "\u2026" : "") + body.substring(from, to).replace('\n', ' ')
                                + (to < body.length() ? "\u2026" : "");
                    }
                    at = nb.s.indexOf(nq, at + nq.length());
                }
            }
            if (hits > 0 || titleHit) {
                if (shown == 0) {
                    header(a, list, "في الأوراد");
                }
                if (snippet.length() == 0) {
                    snippet = first;
                }
                final String banner = titles.get(pid) == null ? "" : titles.get(pid);
                card(a, list, shownTitle + (hits > 0 ? " \u00b7 " + AwWidgets.ar(hits) : ""), snippet, q, shown, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        Intent it = new Intent(a, PageActivity.class);
                        it.putExtra("page", pid);
                        it.putExtra("banner", banner);
                        it.putExtra("find", q);
                        a.startActivity(it);
                        dlg.dismiss();
                    }
                });
                shown++;
            }
        }
        return shown;
    }
}
