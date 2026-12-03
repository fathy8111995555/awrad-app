package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

/**
 * لوحة اليوم - the customizable home board (feature-list section 1).
 * Widgets: greeting + dates + occasions, daily wird, continue reading,
 * recent pages, favourites, daily progress, wisdom of the day, bookmarks,
 * quick cards, latest updates. Order and visibility are user-customizable;
 * everything is offline.
 */
/** The board content as an embeddable view: BoardActivity shows it full
 *  screen, and MenuActivity hosts it in the right-edge drawer (Fathy
 *  29044757). All widget logic lives here; the Activity is a thin shell. */
public class BoardView extends FrameLayout {

    private final Activity host;

    private static final String[] WIDGETS = {
            "wird", "continue", "progress", "wisdom", "recents", "favs", "bookmarks", "quick", "updates"};
    private static final String[] WIDGET_NAMES = {
            "الورد اليومي", "متابعة القراءة", "تقدم اليوم", "حكمة اليوم",
            "آخر الصفحات", "المفضلة", "العلامات المرجعية", "بطاقات سريعة", "آخر التحديثات"};

    private LinearLayout box;

    private SharedPreferences prefs() {
        return host.getSharedPreferences("awrad_board", Context.MODE_PRIVATE);
    }

    public BoardView(Activity a) {
        super(a);
        host = a;
        build();
        fill();
    }

    /** Rebuild the widgets (on drawer open / activity resume). */
    public void refresh() {
        if (box != null) {
            try {
                fill();
            } catch (Throwable e) {
                Data.saveCrash(e);
            }
        }
    }

    private void build() {
        Data.init(host);
        Extras.init(host);
        Theme.init(host);

        FrameLayout root = new FrameLayout(host);
        Theme.apply(root);

        LinearLayout column = new LinearLayout(host);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.addView(column, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        column.addView(header());

        ScrollView scroll = new ScrollView(host);
        box = new LinearLayout(host);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(host, 14);
        box.setPadding(pad, Ui.dp(host, 6), pad, Ui.dp(host, 30));
        scroll.addView(box);
        column.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        addView(root, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    // ------------------------------------------------------------------ header

    private View header() {
        FrameLayout wrap = new FrameLayout(host);

        OrnView orn = new OrnView(host);
        orn.setColor(Theme.withAlpha(Theme.accent(), 0x18));
        FrameLayout.LayoutParams olp = new FrameLayout.LayoutParams(
                Ui.dp(host, 84), Ui.dp(host, 84));
        olp.gravity = Gravity.LEFT | Gravity.TOP;
        olp.setMargins(Ui.dp(host, 18), Ui.dp(host, 56), 0, 0);
        wrap.addView(orn, olp);

        LinearLayout col = new LinearLayout(host);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.RIGHT);
        int pad = Ui.dp(host, 18);
        col.setPadding(pad, Ui.dp(host, 22), pad, Ui.dp(host, 16));

        TextView greet = Ui.text(host, greeting(), 24f, Theme.text());
        greet.setTypeface(Data.typeface());
        greet.setGravity(Gravity.RIGHT);
        col.addView(greet);

        TextView hijri = Ui.text(host, Hijri.todayLine() + "  (تقريبي)", 15f, Theme.accent());
        hijri.setTypeface(Data.typeface());
        hijri.setGravity(Gravity.RIGHT);
        col.addView(hijri);

        TextView greg = Ui.text(host, Hijri.gregorianLine(), 13f, Theme.textDim());
        greg.setGravity(Gravity.RIGHT);
        col.addView(greg);

        String occ = Hijri.occasionToday();
        if (occ.length() == 0) {
            occ = Hijri.nextOccasion();
            if (occ.length() > 0) {
                occ = "المناسبة القادمة: " + occ;
            }
        } else {
            occ = "اليوم: " + occ;
        }
        if (occ.length() > 0) {
            TextView o = Ui.text(host, occ, 14f, Theme.accent());
            o.setTypeface(Data.typeface());
            o.setGravity(Gravity.RIGHT);
            o.setPadding(0, Ui.dp(host, 4), 0, 0);
            col.addView(o);
        }

        wrap.addView(col);

        // top-left action row: labeled gold chips, clear at a glance
        LinearLayout actions = new LinearLayout(host);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        if (!(host instanceof MenuActivity)) {
            actions.addView(actionChip("الرئيسية", R.drawable.ic_home, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.startActivity(new Intent(host, MenuActivity.class));
                    Theme.enter(host);
                }
            }));
        }
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, Ui.dp(host, 32));
        tlp.setMargins(Ui.dp(host, 10), 0, 0, 0);
        LinearLayout tune = actionChip("تخصيص", R.drawable.ic_sort, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                customize();
            }
        });
        actions.addView(tune, tlp);
        FrameLayout.LayoutParams alp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        alp.gravity = Gravity.TOP | Gravity.LEFT;
        alp.setMargins(Ui.dp(host, 14), Ui.dp(host, 14), 0, 0);
        wrap.addView(actions, alp);

        return wrap;
    }

    private static String greeting() {
        int h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        if (h < 5) {
            return "طابت ليلتك";
        }
        if (h < 12) {
            return "صباح الخير";
        }
        if (h < 17) {
            return "طاب يومك";
        }
        return "مساء الخير";
    }

    // ------------------------------------------------------------------ widgets

    private void fill() {
        box.removeAllViews();
        box.addView(quickLinks());
        for (String id : widgetOrder()) {
            if (isHidden(id)) {
                continue;
            }
            View v = widget(id);
            if (v != null) {
                box.addView(v);
            }
        }
    }

    /** Compact colored rows (same palette as the topics drawer, small size). */
    private View quickLinks() {
        final Object[][] defs = {
                {"الإعدادات", R.drawable.ic_gear, SettingsActivity.class},
                {"السجل", R.drawable.ic_history, LogActivity.class},
                {"التسبيح", R.drawable.ic_tasbeeh, TasbeehActivity.class},
                {"الصوتيات", R.drawable.ic_audio, AudioLibraryActivity.class},
                {"التقويم", R.drawable.ic_calendar, CalendarActivity.class},
                {"المكتبة", R.drawable.ic_book, LibraryActivity.class},
                {"القرآن", R.drawable.ic_star, QuranActivity.class},
                {"المجموعات", R.drawable.ic_bookmark, CollectionsActivity.class},
                {"الدفتر", R.drawable.ic_edit, NotebookActivity.class}};
        LinearLayout grid = new LinearLayout(host);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        grid.setPadding(0, Ui.dp(host, 4), 0, Ui.dp(host, 6));
        LinearLayout line = null;
        for (int i = 0; i < defs.length; i++) {
            if (i % 2 == 0) {
                line = new LinearLayout(host);
                line.setOrientation(LinearLayout.HORIZONTAL);
                line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                grid.addView(line, new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 42)));
            }
            final Class<?> target = (Class<?>) defs[i][2];
            LinearLayout cell = new LinearLayout(host);
            cell.setOrientation(LinearLayout.HORIZONTAL);
            cell.setGravity(Gravity.CENTER_VERTICAL);
            cell.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
            cell.setPadding(Ui.dp(host, 10), 0, Ui.dp(host, 8), 0);
            android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(Ui.dp(host, 12));
            bg.setColor(MenuActivity.ROW_TINTS[(i + 2) % MenuActivity.ROW_TINTS.length]);
            cell.setBackground(bg);
            ImageView ic = new ImageView(host);
            ic.setImageResource((Integer) defs[i][1]);
            ic.setColorFilter(MenuActivity.ROW_ACCENTS[(i + 2) % MenuActivity.ROW_ACCENTS.length]);
            cell.addView(ic, new LinearLayout.LayoutParams(Ui.dp(host, 18), Ui.dp(host, 18)));
            TextView t = Ui.text(host, (String) defs[i][0], 13f, 0xFFF1F3F5);
            t.setTypeface(Data.typeface());
            t.setSingleLine(true);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            tlp.setMargins(0, 0, Ui.dp(host, 8), 0);
            cell.addView(t, tlp);
            cell.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.startActivity(new android.content.Intent(host, target));
                }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            clp.setMargins(Ui.dp(host, 3), Ui.dp(host, 2), Ui.dp(host, 3), Ui.dp(host, 2));
            line.addView(cell, clp);
        }
        return grid;
    }

    private List<String> widgetOrder() {
        String saved = prefs().getString("order", "");
        List<String> out = new ArrayList<>();
        if (saved.length() > 0) {
            for (String s : saved.split(",")) {
                out.add(s);
            }
        }
        for (String w : WIDGETS) {
            if (!out.contains(w)) {
                out.add(w);
            }
        }
        return out;
    }

    private boolean isHidden(String id) {
        return ("," + prefs().getString("hidden", "") + ",").contains("," + id + ",");
    }

    private View widget(String id) {
        switch (id) {
            case "wird": return wirdCard();
            case "continue": return continueCard();
            case "progress": return progressCard();
            case "wisdom": return wisdomCard();
            case "recents": return recentsCard();
            case "favs": return favsCard();
            case "bookmarks": return bookmarksCard();
            case "quick": return quickCard();
            case "updates": return updatesCard();
            default: return null;
        }
    }

    private LinearLayout cardShell(int iconRes, String title) {
        LinearLayout card = new LinearLayout(host);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setBackground(Theme.card(host));
        int pad = Ui.dp(host, 16);
        card.setPadding(pad, Ui.dp(host, 12), pad, Ui.dp(host, 14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, Ui.dp(host, 7), 0, Ui.dp(host, 7));
        card.setLayoutParams(lp);

        LinearLayout head = new LinearLayout(host);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
        head.addView(Ui.icon(host, iconRes, 20));
        TextView t = Ui.text(host, title, 17f, Theme.accent());
        t.setTypeface(Data.typeface());
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        tlp.setMargins(Ui.dp(host, 10), 0, 0, 0);
        head.addView(t, tlp);
        card.addView(head);
        return card;
    }

    private TextView body(String s, float sp) {
        TextView t = Ui.text(host, s, sp, Theme.text());
        t.setGravity(Gravity.RIGHT);
        t.setPadding(0, Ui.dp(host, 8), 0, 0);
        return t;
    }


    private TextView bodyBtn(String s, float sp) {
        TextView t = Ui.textImg(host, s, sp, Theme.text());
        t.setGravity(Gravity.RIGHT);
        t.setPadding(0, Ui.dp(host, 8), 0, 0);
        return t;
    }

    private void openPage(String pageId) {
        Intent i = new Intent(host, PageActivity.class);
        i.putExtra("page", pageId);
        host.startActivity(i);
        Theme.enter(host);
    }

    // ---------------------------------------------------------------- individual

    private View wirdCard() {
        LinearLayout card = cardShell(R.drawable.ic_book, "الورد اليومي");
        final String pid = Data.dailyWirdPage();
        if (pid.length() == 0) {
            TextView t = body("اختر صفحة الورد اليومي لتظهر هنا كل يوم.", 15f);
            card.addView(t);
            TextView pick = Ui.chip(host, "اختيار الصفحة", Theme.withAlpha(Theme.accent(), 0x30));
            pick.setTextColor(Theme.text());
            pick.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pickWirdPage();
                }
            });
            card.addView(pick);
        } else {
            TextView t = body(Data.pageTitle(pid), 18f);
            t.setTypeface(Data.typeface());
            card.addView(t);
            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openPage(pid);
                }
            });
            card.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    pickWirdPage();
                    return true;
                }
            });
        }
        Theme.press(card);
        return card;
    }

    private void pickWirdPage() {
        final JSONArray ids = Data.pageIds();
        final String[] names = new String[ids.length()];
        for (int i = 0; i < ids.length(); i++) {
            names[i] = Data.pageTitle(ids.optString(i));
        }
        new ImgBuilder(host)
                .setTitle("اختر صفحة الورد اليومي")
                .setItems(names, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Data.setDailyWirdPage(ids.optString(which));
                        fill();
                    }
                })
                .show();
    }

    private View continueCard() {
        final String pid = Extras2.lastPage();
        if (pid.length() == 0) {
            return null;
        }
        LinearLayout card = cardShell(R.drawable.ic_book, "متابعة القراءة");
        int pos = Extras2.position(pid);
        String where = pos > 0 ? "من حيث توقفت" : "من البداية";
        card.addView(body(Data.pageTitle(pid) + "  ·  " + where, 16f));
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPage(pid);
            }
        });
        Theme.press(card);
        return card;
    }

    private View progressCard() {
        LinearLayout card = cardShell(R.drawable.ic_board, "تقدم اليوم");
        int done = Extras2.opensToday();
        int goal = Data.dailyGoal();
        if (goal > 0 && done >= goal) {
            card.addView(body("ما شاء الله، أتممت هدف اليوم - قرأت " + done + " صفحة", 15f));
        } else {
            card.addView(body("قرأت " + done + " من " + goal + " صفحات اليوم", 15f));
        }

        FrameLayout bar = new FrameLayout(host);
        GradientDrawable track = new GradientDrawable();
        track.setColor(Theme.withAlpha(Theme.textDim(), 0x30));
        track.setCornerRadius(Ui.dp(host, 6));
        bar.setBackground(track);
        View fillv = new View(host);
        GradientDrawable filld = new GradientDrawable();
        filld.setColor(Theme.accent());
        filld.setCornerRadius(Ui.dp(host, 6));
        fillv.setBackground(filld);
        float frac = Math.min(1f, goal == 0 ? 0f : (float) done / (float) goal);
        int full = getResources().getDisplayMetrics().widthPixels - Ui.dp(host, 60);
        FrameLayout.LayoutParams flp = new FrameLayout.LayoutParams(
                Math.max(Ui.dp(host, 8), (int) (full * frac)), Ui.dp(host, 10));
        flp.gravity = Gravity.RIGHT | Gravity.CENTER_VERTICAL;
        bar.addView(fillv, flp);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Ui.dp(host, 10));
        blp.setMargins(0, Ui.dp(host, 10), 0, 0);
        card.addView(bar, blp);

        card.setOnLongClickListener(new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                goalDialog();
                return true;
            }
        });
        return card;
    }

    private void goalDialog() {
        final android.widget.EditText in = new android.widget.EditText(host);
        in.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        in.setText(String.valueOf(Data.dailyGoal()));
        in.setGravity(Gravity.CENTER);
        new ImgBuilder(host)
                .setTitle("هدف القراءة اليومي (صفحات)")
                .setView(in)
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        try {
                            Data.setDailyGoal(Integer.parseInt(in.getText().toString().trim()));
                        } catch (Exception ignored) {
                        }
                        fill();
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private View wisdomCard() {
        final Wisdom.Pick pick = Wisdom.today();
        if (pick.text.length() == 0) {
            return null;
        }
        LinearLayout card = cardShell(R.drawable.ic_bulb, "حكمة اليوم");
        TextView t = body(pick.text, 16f);
        t.setTypeface(Data.typeface());
        card.addView(t);
        TextView src = body("من: " + pick.label, 13f);
        src.setTextColor(Theme.textDim());
        card.addView(src);
        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (pick.pageId.length() > 0) {
                    openPage(pick.pageId);
                }
            }
        });
        Theme.press(card);
        return card;
    }

    private View recentsCard() {
        List<String> recents = Extras2.recents();
        if (recents.isEmpty()) {
            return null;
        }
        LinearLayout card = cardShell(R.drawable.ic_history, "آخر الصفحات");
        LinearLayout chips = new LinearLayout(host);
        chips.setOrientation(LinearLayout.VERTICAL);
        int shown = 0;
        for (final String pid : recents) {
            if (shown >= 4) {
                break;
            }
            String label = Data.pageTitle(pid);
            if (label.length() == 0) {
                continue;
            }
            TextView row = bodyBtn("‹ " + label, 16f);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openPage(pid);
                }
            });
            chips.addView(row);
            shown++;
        }
        card.addView(chips);
        return card;
    }

    private View favsCard() {
        JSONArray favs = Extras.favs();
        if (favs.length() == 0) {
            return null;
        }
        LinearLayout card = cardShell(R.drawable.ic_star, "المفضلة");
        LinearLayout grid = new LinearLayout(host);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        grid.setGravity(Gravity.RIGHT);
        int shown = 0;
        for (int i = favs.length() - 1; i >= 0 && shown < 4; i--, shown++) {
            final String pid = favs.optString(i);
            String label = Data.pageTitle(pid);
            if (label.length() == 0) {
                continue;
            }
            TextView chip = Ui.chip(host, label, Theme.withAlpha(Theme.accent(), 0x25));
            chip.setTextColor(Theme.text());
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(Ui.dp(host, 6), Ui.dp(host, 8), 0, 0);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openPage(pid);
                }
            });
            grid.addView(chip, clp);
        }
        card.addView(grid);
        return card;
    }

    private View bookmarksCard() {
        JSONArray marks = Extras2.bookmarks();
        if (marks.length() == 0) {
            return null;
        }
        LinearLayout card = cardShell(R.drawable.ic_bookmark, "العلامات المرجعية");
        int shown = 0;
        for (int i = marks.length() - 1; i >= 0 && shown < 4; i--, shown++) {
            final String pid = marks.optString(i);
            String label = Data.pageTitle(pid);
            if (label.length() == 0) {
                continue;
            }
            TextView row = bodyBtn("‹ " + label, 16f);
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openPage(pid);
                }
            });
            card.addView(row);
        }
        return card;
    }

    private View quickCard() {
        LinearLayout card = cardShell(R.drawable.ic_board, "بطاقات سريعة");
        LinearLayout grid = new LinearLayout(host);
        grid.setOrientation(LinearLayout.HORIZONTAL);
        grid.setGravity(Gravity.CENTER);
        grid.setPadding(0, Ui.dp(host, 10), 0, 0);

        grid.addView(quick(R.drawable.ic_search, "بحث", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                StarFab.globalSearch(host);
            }
        }));
        grid.addView(quick(R.drawable.ic_audio, "الإشعارات", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, NotificationActivity.class));
                Theme.enter(host);
            }
        }));
        grid.addView(quick(R.drawable.ic_theme, "الثيم", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                themeDialog();
            }
        }));
        grid.addView(quick(R.drawable.ic_gear, "الإعدادات", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, SettingsActivity.class));
                Theme.enter(host);
            }
        }));
        card.addView(grid);

        LinearLayout grid2 = new LinearLayout(host);
        grid2.setOrientation(LinearLayout.HORIZONTAL);
        grid2.setGravity(Gravity.CENTER);
        grid2.setPadding(0, Ui.dp(host, 10), 0, 0);
        grid2.addView(quick(R.drawable.ic_plus, "التسبيح", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, TasbeehActivity.class));
                Theme.enter(host);
            }
        }));
        grid2.addView(quick(R.drawable.ic_book, "المجموعات", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, CollectionsActivity.class));
                Theme.enter(host);
            }
        }));
        grid2.addView(quick(R.drawable.ic_play, "الصوتيات", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, AudioLibraryActivity.class));
                Theme.enter(host);
            }
        }));
        card.addView(grid2);

        LinearLayout grid3 = new LinearLayout(host);
        grid3.setOrientation(LinearLayout.HORIZONTAL);
        grid3.setGravity(Gravity.CENTER);
        grid3.setPadding(0, Ui.dp(host, 10), 0, 0);
        grid3.addView(quick(R.drawable.ic_book, "المصحف", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, QuranActivity.class));
                Theme.enter(host);
            }
        }));
        grid3.addView(quick(R.drawable.ic_calendar, "التقويم", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, CalendarActivity.class));
                Theme.enter(host);
            }
        }));
        grid3.addView(quick(R.drawable.ic_audio, "التذكيرات", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, NotificationActivity.class));
                Theme.enter(host);
            }
        }));
        card.addView(grid3);

        LinearLayout grid4 = new LinearLayout(host);
        grid4.setOrientation(LinearLayout.HORIZONTAL);
        grid4.setGravity(Gravity.CENTER);
        grid4.setPadding(0, Ui.dp(host, 10), 0, 0);
        grid4.addView(quick(R.drawable.ic_book, "المكتبة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, LibraryActivity.class));
                Theme.enter(host);
            }
        }));
        grid4.addView(quick(R.drawable.ic_edit, "المفكرة", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                host.startActivity(new Intent(host, NotebookActivity.class));
                Theme.enter(host);
            }
        }));
        grid4.addView(quick(R.drawable.ic_search, "فهرس الكتب", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(host, LibraryActivity.class);
                i.putExtra("index", true);
                host.startActivity(i);
                Theme.enter(host);
            }
        }));
        card.addView(grid4);
        return card;
    }

    private View quick(int icon, String label, View.OnClickListener click) {
        LinearLayout q = new LinearLayout(host);
        q.setOrientation(LinearLayout.VERTICAL);
        q.setGravity(Gravity.CENTER);
        GradientDrawable d = new GradientDrawable();
        d.setColor(Theme.withAlpha(Theme.accent(), 0x18));
        d.setCornerRadius(Ui.dp(host, 16));
        q.setBackground(d);
        ImageView iv = Ui.icon(host, icon, 26);
        q.addView(iv);
        TextView t = Ui.text(host, label, 13f, Theme.text());
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(host, 6), 0, 0);
        q.addView(t);
        q.setOnClickListener(click);
        Theme.press(q);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(host, 86), 1f);
        lp.setMargins(Ui.dp(host, 5), 0, Ui.dp(host, 5), 0);
        q.setLayoutParams(lp);
        return q;
    }

    private View updatesCard() {
        String log = "";
        try {
            log = Data.readAsset("changelog.txt");
        } catch (Throwable ignored) {
        }
        if (log.trim().length() == 0) {
            return null;
        }
        String[] lines = log.trim().split("\\n");
        StringBuilder latest = new StringBuilder();
        int take = Math.min(4, lines.length);
        for (int i = 0; i < take; i++) {
            latest.append(lines[i].trim()).append("\n");
        }
        LinearLayout card = cardShell(R.drawable.ic_info, "آخر التحديثات");
        TextView t = body(latest.toString().trim(), 14f);
        card.addView(t);
        return card;
    }

    /** Small labeled gold-outline chip used for the board header actions. */
    private LinearLayout actionChip(String label, int icon, View.OnClickListener click) {
        LinearLayout chip = new LinearLayout(host);
        chip.setOrientation(LinearLayout.HORIZONTAL);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable();
        bg.setCornerRadius(Ui.dp(host, 16));
        bg.setColor(Theme.withAlpha(Theme.accent(), 0x22));
        bg.setStroke(Ui.dp(host, 1), Theme.withAlpha(Theme.accent(), 0x88));
        chip.setBackground(bg);
        chip.setPadding(Ui.dp(host, 10), 0, Ui.dp(host, 10), 0);
        ImageView ic = new ImageView(host);
        ic.setImageResource(icon);
        ic.setColorFilter(Theme.accent());
        chip.addView(ic, new LinearLayout.LayoutParams(Ui.dp(host, 16), Ui.dp(host, 16)));
        TextView t = Ui.text(host, label, 12.5f, Theme.accent());
        t.setTypeface(Data.typeface());
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        tlp.setMargins(Ui.dp(host, 6), 0, 0, 0);
        chip.addView(t, tlp);
        chip.setOnClickListener(click);
        return chip;
    }

    // ------------------------------------------------------------------ customize

    private void customize() {
        final List<String> order = widgetOrder();
        final String[] labels = new String[order.size()];
        final boolean[] checked = new boolean[order.size()];
        for (int i = 0; i < order.size(); i++) {
            labels[i] = widgetName(order.get(i));
            checked[i] = !isHidden(order.get(i));
        }
        final int[] selected = {-1};
        new ImgBuilder(host)
                .setTitle("ترتيب وإظهار عناصر اللوحة")
                .setMultiChoiceItems(labels, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which, boolean isChecked) {
                        checked[which] = isChecked;
                        selected[0] = which;
                    }
                })
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        StringBuilder hidden = new StringBuilder();
                        for (int i = 0; i < order.size(); i++) {
                            if (!checked[i]) {
                                if (hidden.length() > 0) {
                                    hidden.append(",");
                                }
                                hidden.append(order.get(i));
                            }
                        }
                        prefs().edit().putString("hidden", hidden.toString()).apply();
                        fill();
                    }
                })
                .setNeutralButton("تقديم المحدد", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        if (selected[0] > 0) {
                            String tmp = order.get(selected[0] - 1);
                            order.set(selected[0] - 1, order.get(selected[0]));
                            order.set(selected[0], tmp);
                            StringBuilder sb = new StringBuilder();
                            for (String s : order) {
                                if (sb.length() > 0) {
                                    sb.append(",");
                                }
                                sb.append(s);
                            }
                            prefs().edit().putString("order", sb.toString()).apply();
                            Toast.makeText(host, "تم التقديم", Toast.LENGTH_SHORT).show();
                            fill();
                        }
                    }
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private static String widgetName(String id) {
        for (int i = 0; i < WIDGETS.length; i++) {
            if (WIDGETS[i].equals(id)) {
                return WIDGET_NAMES[i];
            }
        }
        return id;
    }

    private void themeDialog() {
        Skin.chooser(host);
    }
}
