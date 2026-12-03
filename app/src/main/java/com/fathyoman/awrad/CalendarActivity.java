package com.fathyoman.awrad;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;
import java.util.GregorianCalendar;

/**
 * التقويم والمناسبات (feature-list section 9): Hijri month grid with the
 * Gregorian date under every day, religious occasions, the white days,
 * fasting tracking (Mondays/Thursdays, white days, nawafil), a daily worship
 * log, countdowns to the coming occasions, and Ramadan khatma tie-in.
 */
public class CalendarActivity extends Activity {

    private LinearLayout box;
    private int showYear;   // hijri year shown
    private int showMonth;  // hijri month shown
    private TextView title;

    private static final String[] FAST_TYPES = {
            "تطوع", "الاثنين/الخميس", "الأيام البيض", "عاشوراء", "عرفة", "شوال", "قضاء"};

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            Data.init(this);
            Extras.init(this);
            Theme.init(this);
            int[] today = Hijri.today();
            showYear = today[2];
            showMonth = today[1];
            build();
        } catch (Throwable e) {
            Data.saveCrash(e);
            setContentView(Ui.text(this, "تعذر فتح التقويم", 18f, Ui.GOLD));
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

        column.addView(header());

        ScrollView scroll = new ScrollView(this);
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        int pad = Ui.dp(this, 14);
        box.setPadding(pad, Ui.dp(this, 4), pad, Ui.dp(this, 24));
        scroll.addView(box);
        column.addView(scroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        StarFab.attach(this, root);
        showMonth();
    }

    private View header() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        int pad = Ui.dp(this, 14);
        bar.setPadding(pad, Ui.dp(this, 12), pad, Ui.dp(this, 6));

        TextView t = Ui.text(this, "التقويم", 22f, Theme.text());
        t.setTypeface(Data.typeface());
        bar.addView(t, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView todayBtn = Ui.chip(this, Hijri.todayLine(), Theme.withAlpha(Theme.accent(), 0x22));
        todayBtn.setTextColor(Theme.text());
        todayBtn.setTextSize(12f);
        todayBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int[] td = Hijri.today();
                showYear = td[2];
                showMonth = td[1];
                build();
            }
        });
        bar.addView(todayBtn);
        return bar;
    }

    // ------------------------------------------------------------- month grid

    /** Gregorian date whose Hijri date is the 1st of (showYear, showMonth). */
    private GregorianCalendar firstOfMonth() {
        int[] today = Hijri.today();
        GregorianCalendar g = new GregorianCalendar();
        // walk to today's hijri 1st
        g.add(Calendar.DAY_OF_MONTH, -(today[0] - 1));
        int[] h = Hijri.of(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1,
                g.get(Calendar.DAY_OF_MONTH));
        // then walk month by month toward the target
        while (h[2] > showYear || (h[2] == showYear && h[1] > showMonth)) {
            g.add(Calendar.DAY_OF_MONTH, -29);
            h = Hijri.of(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1,
                    g.get(Calendar.DAY_OF_MONTH));
            g.add(Calendar.DAY_OF_MONTH, -(h[0] - 1));
            h = Hijri.of(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1,
                    g.get(Calendar.DAY_OF_MONTH));
        }
        while (h[2] < showYear || (h[2] == showYear && h[1] < showMonth)) {
            g.add(Calendar.DAY_OF_MONTH, 30);
            h = Hijri.of(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1,
                    g.get(Calendar.DAY_OF_MONTH));
            if (h[0] != 1) {
                g.add(Calendar.DAY_OF_MONTH, -(h[0] - 1));
            }
            h = Hijri.of(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1,
                    g.get(Calendar.DAY_OF_MONTH));
        }
        return g;
    }

    private void showMonth() {
        box.removeAllViews();

        // month title + nav
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setGravity(Gravity.CENTER);
        nav.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        TextView next = Ui.textImg(this, "‹", 30f, Theme.accent());
        next.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMonth++;
                if (showMonth > 12) {
                    showMonth = 1;
                    showYear++;
                }
                showMonth();
            }
        });
        nav.addView(next);

        title = Ui.text(this, Hijri.MONTHS[showMonth - 1] + " " + showYear + " هـ",
                20f, Theme.text());
        title.setTypeface(Data.typeface());
        title.setGravity(Gravity.CENTER);
        nav.addView(title, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        TextView prev = Ui.textImg(this, "›", 30f, Theme.accent());
        prev.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 16), 0);
        prev.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMonth--;
                if (showMonth < 1) {
                    showMonth = 12;
                    showYear--;
                }
                showMonth();
            }
        });
        nav.addView(prev);
        box.addView(nav);

        // weekday header (Sunday first, as in Hijri.WEEKDAYS)
        LinearLayout week = new LinearLayout(this);
        week.setOrientation(LinearLayout.HORIZONTAL);
        week.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        for (String d : Hijri.WEEKDAYS) {
            TextView w = Ui.text(this, d.substring(0, 3), 11f, Theme.textDim());
            w.setGravity(Gravity.CENTER);
            week.addView(w, new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        }
        box.addView(week);

        // grid
        GregorianCalendar g = firstOfMonth();
        int[] todayH = Hijri.today();
        int firstWeekday = (g.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7; // 0=Sunday

        LinearLayout row = null;
        for (int i = 0; i < firstWeekday + 31; i++) {
            if (i % 7 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                box.addView(row);
            }
            if (i < firstWeekday) {
                TextView empty = Ui.text(this, "", 14f, Theme.text());
                row.addView(empty, new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1f));
                continue;
            }
            int[] h = Hijri.of(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1,
                    g.get(Calendar.DAY_OF_MONTH));
            if (h[2] > showYear || (h[2] == showYear && h[1] > showMonth)) {
                TextView empty = Ui.text(this, "", 14f, Theme.text());
                row.addView(empty, new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1f));
                g.add(Calendar.DAY_OF_MONTH, 1);
                continue;
            }
            final int gy = g.get(Calendar.YEAR);
            final int gm = g.get(Calendar.MONTH) + 1;
            final int gd = g.get(Calendar.DAY_OF_MONTH);
            row.addView(dayCell(h, gy, gm, gd, todayH));
            g.add(Calendar.DAY_OF_MONTH, 1);
        }
        if (row != null) {
            while (row.getChildCount() < 7) {
                TextView pad = Ui.text(this, "", 14f, Theme.text());
                row.addView(pad, new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1f));
            }
        }
        addTools();
        showCountdowns();
    }

    /** Converter and occasion reminders, merged into the calendar page. */
    private void addTools() {
        LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        line.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        line.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        TextView conv = Ui.chip(this, "تحويل تاريخ ميلادي", Theme.withAlpha(Theme.accent(), 0x35));
        conv.setTextColor(Theme.text());
        conv.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final GregorianCalendar now = new GregorianCalendar();
                new android.app.DatePickerDialog(CalendarActivity.this,
                        new android.app.DatePickerDialog.OnDateSetListener() {
                            @Override
                            public void onDateSet(android.widget.DatePicker p, int y, int m, int d) {
                                int[] h = Hijri.of(y, m + 1, d);
                                new ImgBuilder(CalendarActivity.this)
                                        .setTitle(Hijri.format(h))
                                        .setMessage(d + "/" + (m + 1) + "/" + y + " م")
                                        .setPositiveButton("حسنًا", null).show();
                            }
                        }, now.get(Calendar.YEAR), now.get(Calendar.MONTH),
                        now.get(Calendar.DAY_OF_MONTH)).show();
            }
        });
        line.addView(conv);
        TextView rem = Ui.chip(this, "تنبيهات المناسبات", Theme.withAlpha(Theme.accent(), 0x35));
        rem.setTextColor(Theme.text());
        rem.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                PairBar.openWeb(CalendarActivity.this, "awOpenTool('awShowHijriCal')");
            }
        });
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        rp.setMargins(Ui.dp(this, 10), 0, 0, 0);
        line.addView(rem, rp);
        box.addView(line);
    }

    private View dayCell(final int[] h, final int gy, final int gm, final int gd, int[] todayH) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));

        boolean isToday = h[0] == todayH[0] && h[1] == todayH[1] && h[2] == todayH[2];
        String occasion = Hijri.occasionName(h[1], h[0]);
        boolean white = h[0] >= 13 && h[0] <= 15;
        String iso = iso(gy, gm, gd);
        boolean fasted = fastLog().has(iso);

        TextView hd = Ui.text(this, String.valueOf(h[0]), 15f,
                isToday ? Theme.accent() : Theme.text());
        hd.setGravity(Gravity.CENTER);
        if (isToday) {
            hd.setTypeface(Data.typeface());
        }
        cell.addView(hd);

        TextView gd2 = Ui.text(this, String.valueOf(gd), 9f, Theme.textDim());
        gd2.setGravity(Gravity.CENTER);
        cell.addView(gd2);

        if (occasion.length() > 0 || white || fasted) {
            TextView dot = Ui.text(this, occasion.length() > 0 ? "●" : (fasted ? "◆" : "○"),
                    8f, occasion.length() > 0 ? Theme.accent()
                    : (fasted ? 0xFF7BC47F : Theme.textDim()));
            dot.setGravity(Gravity.CENTER);
            cell.addView(dot);
        }

        if (isToday || occasion.length() > 0) {
            cell.setBackground(Theme.card(this));
        }

        cell.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dayDialog(h, gy, gm, gd);
            }
        });
        Theme.press(cell);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 52), 1f);
        cell.setLayoutParams(lp);
        return cell;
    }

    // ------------------------------------------------------------- day dialog

    private void dayDialog(final int[] h, final int gy, final int gm, final int gd) {
        final String iso = iso(gy, gm, gd);
        String occasion = Hijri.occasionName(h[1], h[0]);
        int weekday = new GregorianCalendar(gy, gm - 1, gd).get(Calendar.DAY_OF_WEEK);
        String week = Hijri.WEEKDAYS[(weekday - Calendar.SUNDAY + 7) % 7];

        StringBuilder info = new StringBuilder();
        info.append(week).append("، ").append(Hijri.format(h)).append("\n");
        info.append(gd).append("/").append(gm).append("/").append(gy).append(" م");
        if (occasion.length() > 0) {
            info.append("\n").append(occasion);
        }
        if (h[0] >= 13 && h[0] <= 15) {
            info.append("\nمن الأيام البيض");
        }
        if (weekday == Calendar.MONDAY || weekday == Calendar.THURSDAY) {
            info.append("\nيستحب صيامه");
        }
        String fast = fastLog().optString(iso, "");
        if (fast.length() > 0) {
            info.append("\nسجلتَ صيامه: ").append(fast);
        }

        String[] items = {
                fast.length() > 0 ? "إزالة الصيام من السجل" : "تسجيل صيام هذا اليوم",
                "سجل العبادات اليومية",
        };
        new ImgBuilder(this).setTitle(Hijri.format(h))
                .setMessage(info.toString())
                .setItems(items, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) {
                            if (fastLog().has(iso)) {
                                JSONObject log = fastLog();
                                log.remove(iso);
                                saveFastLog(log);
                                showMonth();
                            } else {
                                fastTypeDialog(iso);
                            }
                        } else {
                            worshipDialog(iso);
                        }
                    }
                })
                .setNegativeButton("إغلاق", null)
                .show();
    }

    private void fastTypeDialog(final String iso) {
        new ImgBuilder(this).setTitle("نوع الصيام")
                .setItems(FAST_TYPES, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        try {
                            JSONObject log = fastLog();
                            log.put(iso, FAST_TYPES[which]);
                            saveFastLog(log);
                        } catch (Exception ignored) {
                        }
                        showMonth();
                    }
                }).show();
    }

    /** Daily worship log: salah, quran wird, qiyam, sadaqa, adhkar. */
    private void worshipDialog(final String iso) {
        final String[] names = {"الصلوات الخمس", "الورد القرآني", "قيام الليل", "صدقة", "أذكار الصباح والمساء"};
        final String[] keys = {"salah", "quran", "qiyam", "sadaqa", "adhkar"};
        JSONObject all = worshipLog();
        JSONObject day = all.optJSONObject(iso);
        final boolean[] checked = new boolean[names.length];
        for (int i = 0; i < keys.length; i++) {
            checked[i] = day != null && day.optBoolean(keys[i]);
        }
        new ImgBuilder(this).setTitle("عبادات " + iso)
                .setMultiChoiceItems(names, checked, new DialogInterface.OnMultiChoiceClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which, boolean isChecked) {
                        checked[which] = isChecked;
                    }
                })
                .setPositiveButton("حفظ", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int w) {
                        try {
                            JSONObject all = worshipLog();
                            JSONObject day = new JSONObject();
                            for (int i = 0; i < keys.length; i++) {
                                day.put(keys[i], checked[i]);
                            }
                            all.put(iso, day);
                            Extras.writeObj("worship_log", all);
                        } catch (Exception ignored) {
                        }
                    }
                })
                .setNegativeButton("إلغاء", null).show();
    }

    // ------------------------------------------------------------- countdowns

    private void showCountdowns() {
        TextView head = Ui.text(this, "المناسبات القادمة", 18f, Theme.text());
        head.setTypeface(Data.typeface());
        head.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hlp.setMargins(0, Ui.dp(this, 18), 0, Ui.dp(this, 6));
        box.addView(head, hlp);

        GregorianCalendar g = new GregorianCalendar();
        int found = 0;
        for (int i = 1; i <= 200 && found < 6; i++) {
            g.add(Calendar.DAY_OF_MONTH, 1);
            int[] h = Hijri.of(g.get(Calendar.YEAR), g.get(Calendar.MONTH) + 1,
                    g.get(Calendar.DAY_OF_MONTH));
            String name = Hijri.occasionName(h[1], h[0]);
            final int days = i;
            if (name.length() > 0) {
                found++;
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL | Gravity.RIGHT);
                row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                row.setBackground(Theme.card(this));
                int pad = Ui.dp(this, 14);
                row.setPadding(pad, Ui.dp(this, 8), pad, Ui.dp(this, 8));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                lp.setMargins(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
                row.setLayoutParams(lp);

                TextView nm = Ui.text(this, name, 15f, Theme.text());
                nm.setTypeface(Data.typeface());
                nm.setGravity(Gravity.RIGHT);
                row.addView(nm, new LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                TextView dd = Ui.text(this, "بعد " + days + (days == 1 ? " يوم" : " يومًا"),
                        13f, Theme.accent());
                row.addView(dd);
                box.addView(row);
            }
        }

        // fasting stats this hijri month
        JSONObject log = fastLog();
        int fasts = 0;
        JSONArray keys = log.names();
        if (keys != null) {
            for (int i = 0; i < keys.length(); i++) {
                String iso = keys.optString(i);
                int[] p = parseIso(iso);
                if (p != null) {
                    int[] h = Hijri.of(p[0], p[1], p[2]);
                    if (h[1] == showMonth && h[2] == showYear) {
                        fasts++;
                    }
                }
            }
        }
        TextView stat = Ui.text(this, "صيام هذا الشهر: " + fasts + " يوم", 13f, Theme.textDim());
        stat.setGravity(Gravity.RIGHT);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, Ui.dp(this, 10), 0, 0);
        box.addView(stat, slp);

        // khatma tie-in for ramadan
        if (showMonth == 9) {
            JSONObject plan = Quran.khatmaPlan();
            int daily = Quran.khatmaDaily();
            TextView kh = Ui.textImg(this, plan.optInt("days") >= 1
                    ? "خطة الختم: " + daily + " آية يوميًا للإتمام في المدة"
                    : "لم تقم بخطة ختم بعد - أقمها من تبويب «خطتي» في المصحف", 13f, Theme.textDim());
            kh.setGravity(Gravity.RIGHT);
            box.addView(kh, slp);
            kh.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(CalendarActivity.this, QuranActivity.class);
                    i.putExtra("tab", 3);
                    startActivity(i);
                    Theme.enter(CalendarActivity.this);
                }
            });
        }
    }

    // ------------------------------------------------------------- stores

    private JSONObject fastLog() {
        return Extras.readObj("fast_log");
    }

    private void saveFastLog(JSONObject log) {
        Extras.writeObj("fast_log", log);
    }

    private JSONObject worshipLog() {
        return Extras.readObj("worship_log");
    }

    private static String iso(int y, int m, int d) {
        return String.format(java.util.Locale.US, "%04d-%02d-%02d", y, m, d);
    }

    private static int[] parseIso(String iso) {
        try {
            String[] p = iso.split("-");
            return new int[]{Integer.parseInt(p[0]), Integer.parseInt(p[1]), Integer.parseInt(p[2])};
        } catch (Exception e) {
            return null;
        }
    }
}
