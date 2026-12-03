package com.fathyoman.awrad;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.Random;

/**
 * Five looks for the whole app (Fathy 36544766): the current one (classic, untouched and the
 * default) and four from the Muse designs: emerald and gold, midnight noor, parchment manuscript
 * and cosmic dhikr. Everything is code: colour tokens, card radius/stroke, and a drawn
 * background (lattice, stars and crescent, paper and frame, nebula). Screens keep their
 * hand-tuned classic colours in code; {@link #c(int)} maps each one to the active look, so one
 * switch restyles every screen. No religious text is touched, only colours and shapes.
 */
public final class Skin {
    private Skin() {
    }

    public static final String CLASSIC = "classic", EMERALD = "emerald", NOOR = "noor",
            PARCH = "parchment", COSMIC = "cosmic", SAND = "sand", ROSE = "rose", OASIS = "oasis",
            INK = "ink", SAHR = "sahr", SEA = "sea", AMETHYST = "amethyst", COPPER = "copper",
            OLIVE = "olive", MASHRABIYA = "mashrabiya", SILVER = "silver",
            AURORA = "aurora", DUSK = "dusk", LAPIS = "lapis", JADE = "jade", RUBY = "ruby",
            DAWN = "dawn", QAHWA = "qahwa", TURQ = "turq", SAFFRON = "saffron", BERRY = "berry",
            ROYAL = "royal", CNIGHT = "cnight", MANU = "manu", MARBLE = "marble", ZELLIGE = "zellige";
    public static final String[] KEYS = {CLASSIC, ROYAL, CNIGHT, MANU, MARBLE, ZELLIGE, EMERALD, NOOR, PARCH, COSMIC, SAND, ROSE, OASIS,
            INK, SAHR, SEA, AMETHYST, COPPER, OLIVE, MASHRABIYA, SILVER,
            AURORA, DUSK, LAPIS, JADE, RUBY, DAWN, QAHWA, TURQ, SAFFRON, BERRY};
    public static final String[] NAMES = {"الحالي", "الزمرد الملكي والذهب", "ليل كوني", "مخطوطة مزخرفة", "رخام أبيض وذهب", "زليج أندلسي", "الزمرد والذهب", "نور منتصف الليل", "مخطوطة على رق", "ذكر كوني",
            "رمال الصحراء", "وردة الشفق", "واحة النخيل", "مداد وورق", "سحر عنابي", "بحر الليل",
            "جمشت الليل", "نحاس وعاج", "ظل الزيتون", "مشربية", "فضة وسحاب",
            "شفق قطبي", "مرجان الغروب", "لازورد وذهب", "يشم الصباح", "ياقوت الليل",
            "سحاب الفجر", "قهوة عربية", "فيروز البحر", "عسل وزعفران", "توت الليل"};
    public static final String[] NOTES = {"الشكل المعتاد للتطبيق",
            "زمرد عميق وذهب ملكي وزخرفة هندسية", "ليل بنفسجي وسحب وهلال ذهبي وزجاج متوهج",
            "رق قديم وإطار مزخرف وختم شمع", "رخام أبيض وعروق ذهبية وبطاقات ناصعة",
            "زليج أندلسي وقوس خشب منقوش وفوانيس", "زمرد عميق وخطوط ذهبية، هادئ ومهيب",
            "ليل أزرق وتوهج فضي ذهبي ناعم", "ورق قديم وإطار مخطوطة", "فضاء ونجوم وزجاج متوهج",
            "رمال دافئة وطمأنينة الصباح", "وردي ناعم كأول الشفق", "خضرة الواحة وظلالها",
            "ورق أبيض ومداد صافٍ", "عنابي دافئ كوقت السحر", "أمواج هادئة في ليل البحر",
            "بنفسج عميق ولمعان الجمشت", "عاج أصيل ولمعة نحاس", "زيتون داكن وسكينة الحقل",
            "زخرفة نجوم على خشب عتيق", "ضباب فضي صافٍ",
            "أخضر وبنفسج يذوبان في ليل صافٍ", "مرجان دافئ على ماء الليل",
            "أزرق ملكي تحفّه خيوط الذهب", "نسيم أخضر فاتح وصفاء الصباح",
            "عنّابي عميق بلمعة وردية", "وردة الفجر وسحبها الهادئة",
            "بنّ محمّص ورغوة دافئة", "فيروزي عميق يتلألأ كالماء",
            "دفء العسل وتوهّج الزعفران", "بنفسج داكن ونبض قرمزي"};

    private static String cur = CLASSIC;
    private static int version = 0;
    private static Context app;

    public static void init(Context c) {
        if (c == null) {
            return;
        }
        app = c.getApplicationContext();
        String k = app.getSharedPreferences("awrad_theme", Context.MODE_PRIVATE).getString("skin", CLASSIC);
        cur = valid(k) ? k : CLASSIC;
        refreshStatics();
    }

    private static boolean valid(String k) {
        for (String s : KEYS) {
            if (s.equals(k)) {
                return true;
            }
        }
        return false;
    }

    public static String current() {
        return cur;
    }

    public static int version() {
        return version;
    }

    public static boolean classic() {
        return CLASSIC.equals(cur);
    }

    public static void set(String key) {
        if (!valid(key) || key.equals(cur)) {
            return;
        }
        cur = key;
        version++;
        if (app != null) {
            app.getSharedPreferences("awrad_theme", Context.MODE_PRIVATE).edit().putString("skin", key).apply();
        }
        refreshStatics();
    }

    public static String currentName() {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(cur)) {
                return NAMES[i];
            }
        }
        return NAMES[0];
    }

    private static void refreshStatics() {
        try {
            Ui.refresh();
        } catch (Throwable ignored) {
        }
    }

    // ----------------------------------------------------------------- tokens

    /** One look: surfaces (page, card, raised), text, accent, shapes. */
    static final class T {
        int s0, s1, s2, text, dim, accent, edge, glow;
        boolean dark;
        int radius, stroke;
        int bgTop, bgBottom;
        int bar0, bar1, line;
        int deco; // زخرفة الخلفية المرسومة (42616942)
        int rich; // 0 = no rich menu; 1..5 = the five designed looks (ThemeMenu)
    }

    static final int DECO_NONE = 0, DECO_DUNES = 1, DECO_PETALS = 2, DECO_LATTICE = 3,
            DECO_FRAME = 4, DECO_BAND = 5, DECO_WAVES = 6, DECO_NEBULA = 7, DECO_LEAF = 8,
            DECO_STAR8 = 9, DECO_GRID = 10;

    static T tok(String key) {
        T t = new T();
        t.dark = true;
        t.radius = 20;
        t.stroke = 1;
        if (ROYAL.equals(key)) {
            t.s0 = 0xFF082A21; t.s1 = 0xFF0B3629; t.s2 = 0xFF0F4535;
            t.text = 0xFFF6EBCB; t.dim = 0xFFC3D3BC; t.accent = 0xFFD9B45A; t.edge = 0xFFD9B45A; t.glow = 0x00000000;
            t.bar0 = 0xFF0B3629; t.bar1 = 0xFF082A21; t.line = 0xFFD9B45A;
            t.radius = 18; t.stroke = 2; t.bgTop = 0xFF0C3B2E; t.bgBottom = 0xFF082A21; t.rich = 1;
        } else if (CNIGHT.equals(key)) {
            t.s0 = 0xFF0A0B2A; t.s1 = 0xE0191A48; t.s2 = 0xE0282466;
            t.text = 0xFFFFFFFF; t.dim = 0xFFC9C4EA; t.accent = 0xFFD9B35A; t.edge = 0x73FFDC96; t.glow = 0x336A4BD0;
            t.bar0 = 0xFF1C1A52; t.bar1 = 0xFF0A0B2A; t.line = 0xFFD9B35A;
            t.radius = 14; t.stroke = 1; t.bgTop = 0xFF0E0F38; t.bgBottom = 0xFF070820; t.rich = 2;
        } else if (MANU.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFE6D4A8; t.s1 = 0xFFF6EBD0; t.s2 = 0xFFDCC692;
            t.text = 0xFF2B1B10; t.dim = 0xFF7A6240; t.accent = 0xFF9A7418; t.edge = 0xCCC9A24B; t.glow = 0x00000000;
            t.bar0 = 0xFF1F6F73; t.bar1 = 0xFF17575B; t.line = 0xFFC9A24B;
            t.radius = 8; t.stroke = 1; t.bgTop = 0xFFF1E4C4; t.bgBottom = 0xFFE6D3A4; t.rich = 3;
        } else if (MARBLE.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFECE6D8; t.s1 = 0xFFFFFDF8; t.s2 = 0xFFF1EADB;
            t.text = 0xFF1A1A1A; t.dim = 0xFF6E6558; t.accent = 0xFFB08A38; t.edge = 0xAAC9A456; t.glow = 0x00000000;
            t.bar0 = 0xFFC9A456; t.bar1 = 0xFFA57D2F; t.line = 0xFFE9D18A;
            t.radius = 14; t.stroke = 1; t.bgTop = 0xFFF7F3EC; t.bgBottom = 0xFFEAE4D6; t.rich = 4;
        } else if (ZELLIGE.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFE9DAB4; t.s1 = 0xFFF6EBD2; t.s2 = 0xFFE8CBA0;
            t.text = 0xFF3A2414; t.dim = 0xFF7A5A3A; t.accent = 0xFF9A5A2E; t.edge = 0xCC8A5A35; t.glow = 0x00000000;
            t.bar0 = 0xFF14707C; t.bar1 = 0xFF0E5560; t.line = 0xFFE8C35E;
            t.radius = 10; t.stroke = 2; t.bgTop = 0xFFF4E9D0; t.bgBottom = 0xFFEADCB8; t.rich = 5;
        } else if (EMERALD.equals(key)) {
            t.s0 = 0xFF06382C; t.s1 = 0xFF0C5640; t.s2 = 0xFF147155;
            t.text = 0xFFFBF4DF; t.dim = 0xFFB9D6C4; t.accent = 0xFFEBCB78; t.edge = 0xCCE6C46A; t.glow = 0x00000000;
            t.bar0 = 0xFF0E6B4F; t.bar1 = 0xFF074A37; t.line = 0xFFEBCB78;
            t.radius = 14; t.stroke = 2; t.bgTop = 0xFF0A4A39; t.bgBottom = 0xFF042B21;
        } else if (NOOR.equals(key)) {
            t.s0 = 0xFF070D24; t.s1 = 0xE0141E44; t.s2 = 0xE0222E5E;
            t.text = 0xFFEEF0FC; t.dim = 0xFFA9B4DA; t.accent = 0xFFE9D9A6; t.edge = 0x80C9D3F0; t.glow = 0x33AFC3FF;
            t.bar0 = 0xFF1B2862; t.bar1 = 0xFF0C1438; t.line = 0xFFC9D3F0;
            t.radius = 26; t.stroke = 1; t.bgTop = 0xFF0C1538; t.bgBottom = 0xFF050A1E;
        } else if (PARCH.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFEBDCB6; t.s1 = 0xFFF8EFD7; t.s2 = 0xFFDDC995;
            t.text = 0xFF2E2315; t.dim = 0xFF7B6643; t.accent = 0xFF8C6416; t.edge = 0xCC9A7424; t.glow = 0x00000000;
            t.bar0 = 0xFF176146; t.bar1 = 0xFF0F4A34; t.line = 0xFFD9B55A;
            t.radius = 8; t.stroke = 2; t.bgTop = 0xFFF1E4C1; t.bgBottom = 0xFFE3D0A0;
        } else if (COSMIC.equals(key)) {
            t.s0 = 0xFF060919; t.s1 = 0xC4121C3A; t.s2 = 0xC41C2C58;
            t.text = 0xFFF2F6FF; t.dim = 0xFFA8BCE0; t.accent = 0xFFFFD27A; t.edge = 0x9945E6D2; t.glow = 0x4400E5C8;
            t.bar0 = 0xFF16235A; t.bar1 = 0xFF0A1232; t.line = 0xFF45E6D2;
            t.radius = 18; t.stroke = 1; t.bgTop = 0xFF0A1030; t.bgBottom = 0xFF03050F;
        } else if (SAND.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFEADFC2; t.s1 = 0xFFF6EDD8; t.s2 = 0xFFE0D0A8;
            t.text = 0xFF4A3A1E; t.dim = 0xFF8A7648; t.accent = 0xFFB8862E; t.edge = 0xCCB8862E; t.glow = 0x00000000;
            t.bar0 = 0xFF6B4A1A; t.bar1 = 0xFF4A3210; t.line = 0xFFE8C87A;
            t.radius = 16; t.stroke = 1; t.bgTop = 0xFFF6EDD8; t.bgBottom = 0xFFE8D9B4;
            t.deco = DECO_DUNES;
        } else if (ROSE.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFF3DEE2; t.s1 = 0xFFFBF0F2; t.s2 = 0xFFE9C9D2;
            t.text = 0xFF5C2A38; t.dim = 0xFFA06A7A; t.accent = 0xFFB64A6E; t.edge = 0xCCB64A6E; t.glow = 0x00000000;
            t.bar0 = 0xFF7E2F4C; t.bar1 = 0xFF5E2038; t.line = 0xFFF0C4D4;
            t.radius = 18; t.stroke = 1; t.bgTop = 0xFFFBF0F2; t.bgBottom = 0xFFF2D8DE;
            t.deco = DECO_PETALS;
        } else if (OASIS.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFE2EAD8; t.s1 = 0xFFF0F5E8; t.s2 = 0xFFCBDDBB;
            t.text = 0xFF2A4020; t.dim = 0xFF6A8560; t.accent = 0xFF4E7A3A; t.edge = 0xCC4E7A3A; t.glow = 0x00000000;
            t.bar0 = 0xFF33542A; t.bar1 = 0xFF223A1C; t.line = 0xFFC8DCA0;
            t.radius = 16; t.stroke = 1; t.bgTop = 0xFFF0F5E8; t.bgBottom = 0xFFDDE8CE;
            t.deco = DECO_LATTICE;
        } else if (INK.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFF2F3F5; t.s1 = 0xFFFFFFFF; t.s2 = 0xFFE4E7EC;
            t.text = 0xFF1E2630; t.dim = 0xFF6B7684; t.accent = 0xFF2E4A6B; t.edge = 0xCC2E4A6B; t.glow = 0x00000000;
            t.bar0 = 0xFF24384E; t.bar1 = 0xFF16222F; t.line = 0xFF9FB6CC;
            t.radius = 12; t.stroke = 1; t.bgTop = 0xFFFFFFFF; t.bgBottom = 0xFFEDEFF3;
            t.deco = DECO_FRAME;
        } else if (SAHR.equals(key)) {
            t.s0 = 0xFF241014; t.s1 = 0xFF3A1C22; t.s2 = 0xFF502830;
            t.text = 0xFFFBEAE4; t.dim = 0xFFD9A898; t.accent = 0xFFF0A868; t.edge = 0xCCF0A868; t.glow = 0x33F0A868;
            t.bar0 = 0xFF5E2830; t.bar1 = 0xFF38161C; t.line = 0xFFF0C090;
            t.radius = 20; t.stroke = 1; t.bgTop = 0xFF2E1418; t.bgBottom = 0xFF180A0E;
            t.deco = DECO_BAND;
        } else if (SEA.equals(key)) {
            t.s0 = 0xFF062028; t.s1 = 0xFF0C3642; t.s2 = 0xFF145060;
            t.text = 0xFFEAF6F8; t.dim = 0xFF9FC6CE; t.accent = 0xFF6FE0D0; t.edge = 0x996FE0D0; t.glow = 0x336FE0D0;
            t.bar0 = 0xFF12505E; t.bar1 = 0xFF083038; t.line = 0xFF6FE0D0;
            t.radius = 20; t.stroke = 1; t.bgTop = 0xFF0A303C; t.bgBottom = 0xFF041820;
            t.deco = DECO_WAVES;
        } else if (AMETHYST.equals(key)) {
            t.s0 = 0xFF160E28; t.s1 = 0xFF241640; t.s2 = 0xFF34225C;
            t.text = 0xFFF2ECFC; t.dim = 0xFFB9A8E0; t.accent = 0xFFC9A0F0; t.edge = 0x99C9A0F0; t.glow = 0x44C9A0F0;
            t.bar0 = 0xFF38246A; t.bar1 = 0xFF1E1240; t.line = 0xFFC9A0F0;
            t.radius = 22; t.stroke = 1; t.bgTop = 0xFF1E1238; t.bgBottom = 0xFF0C0718;
            t.deco = DECO_NEBULA;
        } else if (COPPER.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFF3E9D8; t.s1 = 0xFFFBF5E8; t.s2 = 0xFFE8D8BC;
            t.text = 0xFF3E2E18; t.dim = 0xFF8A6F4C; t.accent = 0xFFB0652A; t.edge = 0xCCB0652A; t.glow = 0x00000000;
            t.bar0 = 0xFF8A4E20; t.bar1 = 0xFF5E3412; t.line = 0xFFE8C090;
            t.radius = 14; t.stroke = 1; t.bgTop = 0xFFFBF5E8; t.bgBottom = 0xFFEFE2C8;
            t.deco = DECO_LATTICE;
        } else if (OLIVE.equals(key)) {
            t.s0 = 0xFF141A10; t.s1 = 0xFF202A18; t.s2 = 0xFF2E3C22;
            t.text = 0xFFF0F4E0; t.dim = 0xFFACBC94; t.accent = 0xFFC4D878; t.edge = 0x99C4D878; t.glow = 0x00000000;
            t.bar0 = 0xFF2E3E20; t.bar1 = 0xFF1A2412; t.line = 0xFFC4D878;
            t.radius = 18; t.stroke = 1; t.bgTop = 0xFF1A2212; t.bgBottom = 0xFF0C1008;
            t.deco = DECO_LEAF;
        } else if (MASHRABIYA.equals(key)) {
            t.s0 = 0xFF1E140C; t.s1 = 0xFF2E2014; t.s2 = 0xFF40301E;
            t.text = 0xFFFBF0DC; t.dim = 0xFFC9AE84; t.accent = 0xFFE8B85A; t.edge = 0xCCE8B85A; t.glow = 0x00000000;
            t.bar0 = 0xFF4A3418; t.bar1 = 0xFF2A1C0C; t.line = 0xFFE8B85A;
            t.radius = 12; t.stroke = 2; t.bgTop = 0xFF2A1C10; t.bgBottom = 0xFF120A04;
            t.deco = DECO_STAR8;
        } else if (SILVER.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFE8ECEF; t.s1 = 0xFFF5F7F9; t.s2 = 0xFFD8DFE5;
            t.text = 0xFF2B3440; t.dim = 0xFF6E7A88; t.accent = 0xFF5A7A9A; t.edge = 0xCC5A7A9A; t.glow = 0x00000000;
            t.bar0 = 0xFF46586A; t.bar1 = 0xFF2C3947; t.line = 0xFFCCD8E2;
            t.radius = 18; t.stroke = 1; t.bgTop = 0xFFF5F7F9; t.bgBottom = 0xFFE2E8EE;
            t.deco = DECO_GRID;
        } else if (AURORA.equals(key)) {
            t.s0 = 0xFF071018; t.s1 = 0xFF0D1E26; t.s2 = 0xFF14303C;
            t.text = 0xFFEAF6F0; t.dim = 0xFF9FC4BC; t.accent = 0xFF7DF0C8; t.edge = 0xCC7DF0C8; t.glow = 0x337DF0C8;
            t.bar0 = 0xFF173043; t.bar1 = 0xFF0A1A26; t.line = 0xFFB79CFF;
            t.radius = 20; t.stroke = 1; t.bgTop = 0xFF0C2030; t.bgBottom = 0xFF050C14;
            t.deco = DECO_NEBULA;
        } else if (DUSK.equals(key)) {
            t.s0 = 0xFF1A0E14; t.s1 = 0xFF2A1620; t.s2 = 0xFF3A1F2C;
            t.text = 0xFFFDEEE6; t.dim = 0xFFD8A8A0; t.accent = 0xFFFF9E64; t.edge = 0xCCFF9E64; t.glow = 0x00000000;
            t.bar0 = 0xFF4A2430; t.bar1 = 0xFF2A141E; t.line = 0xFFFFB37A;
            t.radius = 20; t.stroke = 1; t.bgTop = 0xFF241222; t.bgBottom = 0xFF100810;
            t.deco = DECO_WAVES;
        } else if (LAPIS.equals(key)) {
            t.s0 = 0xFF0A1230; t.s1 = 0xFF14204A; t.s2 = 0xFF1E2E66;
            t.text = 0xFFF4F1DE; t.dim = 0xFFA9B4DA; t.accent = 0xFFF0C75E; t.edge = 0xCCF0C75E; t.glow = 0x00000000;
            t.bar0 = 0xFF22336E; t.bar1 = 0xFF101A40; t.line = 0xFFF0C75E;
            t.radius = 14; t.stroke = 2; t.bgTop = 0xFF101C48; t.bgBottom = 0xFF060A20;
            t.deco = DECO_LATTICE;
        } else if (JADE.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFDFF0E8; t.s1 = 0xFFF2FAF5; t.s2 = 0xFFC8E6D6;
            t.text = 0xFF173A2C; t.dim = 0xFF4E7A66; t.accent = 0xFF1F7A5C; t.edge = 0xCC1F7A5C; t.glow = 0x00000000;
            t.bar0 = 0xFF2E6B52; t.bar1 = 0xFF1C4A38; t.line = 0xFFBFE3D2;
            t.radius = 18; t.stroke = 1; t.bgTop = 0xFFF4FBF7; t.bgBottom = 0xFFDCEFE4;
            t.deco = DECO_LEAF;
        } else if (RUBY.equals(key)) {
            t.s0 = 0xFF20060F; t.s1 = 0xFF340A18; t.s2 = 0xFF4A1022;
            t.text = 0xFFFBE9EC; t.dim = 0xFFD89AAA; t.accent = 0xFFF58FA0; t.edge = 0xCCF58FA0; t.glow = 0x00000000;
            t.bar0 = 0xFF551A2E; t.bar1 = 0xFF300A18; t.line = 0xFFF5B8A0;
            t.radius = 18; t.stroke = 1; t.bgTop = 0xFF2E0A16; t.bgBottom = 0xFF14040A;
            t.deco = DECO_STAR8;
        } else if (DAWN.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFF3E4E8; t.s1 = 0xFFFDF6F3; t.s2 = 0xFFEBD2DC;
            t.text = 0xFF4A2438; t.dim = 0xFF8A5E72; t.accent = 0xFFC25A7E; t.edge = 0xCCC25A7E; t.glow = 0x00000000;
            t.bar0 = 0xFFB06A86; t.bar1 = 0xFF7E4258; t.line = 0xFFF0D8E2;
            t.radius = 20; t.stroke = 1; t.bgTop = 0xFFFDF8F4; t.bgBottom = 0xFFF0DEE6;
            t.deco = DECO_PETALS;
        } else if (QAHWA.equals(key)) {
            t.s0 = 0xFF170D07; t.s1 = 0xFF241509; t.s2 = 0xFF331E0E;
            t.text = 0xFFF6E9D4; t.dim = 0xFFC2A077; t.accent = 0xFFE0A44E; t.edge = 0xCCE0A44E; t.glow = 0x00000000;
            t.bar0 = 0xFF3A2410; t.bar1 = 0xFF201206; t.line = 0xFFE0A44E;
            t.radius = 12; t.stroke = 2; t.bgTop = 0xFF201207; t.bgBottom = 0xFF0E0702;
            t.deco = DECO_FRAME;
        } else if (TURQ.equals(key)) {
            t.s0 = 0xFF042022; t.s1 = 0xFF073436; t.s2 = 0xFF0B4A4C;
            t.text = 0xFFE6FAF6; t.dim = 0xFF8EC9C2; t.accent = 0xFF3FE0C8; t.edge = 0xCC3FE0C8; t.glow = 0x333FE0C8;
            t.bar0 = 0xFF0E5A5C; t.bar1 = 0xFF063236; t.line = 0xFF7CEBDA;
            t.radius = 20; t.stroke = 1; t.bgTop = 0xFF073A3E; t.bgBottom = 0xFF021416;
            t.deco = DECO_BAND;
        } else if (SAFFRON.equals(key)) {
            t.dark = false;
            t.s0 = 0xFFF5E6C4; t.s1 = 0xFFFDF6DF; t.s2 = 0xFFEDD9AE;
            t.text = 0xFF4A3208; t.dim = 0xFF8A6E3A; t.accent = 0xFFC88A12; t.edge = 0xCCC88A12; t.glow = 0x00000000;
            t.bar0 = 0xFFD9A62E; t.bar1 = 0xFFA87808; t.line = 0xFFEAC978;
            t.radius = 16; t.stroke = 1; t.bgTop = 0xFFFDF8E6; t.bgBottom = 0xFFF2E2B8;
            t.deco = DECO_DUNES;
        } else if (BERRY.equals(key)) {
            t.s0 = 0xFF160818; t.s1 = 0xFF240E28; t.s2 = 0xFF341438;
            t.text = 0xFFF8EAF6; t.dim = 0xFFC09AC4; t.accent = 0xFFE86AB0; t.edge = 0xCCE86AB0; t.glow = 0x00000000;
            t.bar0 = 0xFF421C4A; t.bar1 = 0xFF220E28; t.line = 0xFFF09AC8;
            t.radius = 22; t.stroke = 1; t.bgTop = 0xFF200A24; t.bgBottom = 0xFF0E0410;
            t.deco = DECO_GRID;
        } else {
            return null;
        }
        return t;
    }

    private static T t() {
        return classic() ? null : tok(cur);
    }

    // ------------------------------------------------------------ colour map

    private static int lerp(int a, int b, float f) {
        int al = (int) (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * f);
        int r = (int) (Color.red(a) + (Color.red(b) - Color.red(a)) * f);
        int g = (int) (Color.green(a) + (Color.green(b) - Color.green(a)) * f);
        int bl = (int) (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f);
        return Color.argb(al, r, g, bl);
    }

    /** Maps one of the app's hand-tuned classic colours to the active look. */
    public static int c(int col) {
        if (classic()) {
            return col;
        }
        T t = tok(cur);
        if (t == null) {
            return col;
        }
        int alpha = Color.alpha(col);
        if (alpha == 0) {
            return col;
        }
        float[] hsv = new float[3];
        Color.colorToHSV(col, hsv);
        float h = hsv[0], s = hsv[1], v = hsv[2];
        int out;
        if (s > 0.35f && h >= 28 && h <= 62 && v < 0.3f) {
            // very dark gold/brown: text drawn on a gold button
            out = t.dark ? 0xFF14100A : 0xFFFFF6DC;
        } else if (s > 0.35f && h >= 28 && h <= 62) {
            // gold family: the accent, scaled by how bright the classic gold was
            float f = Math.min(1f, v / 0.9f);
            out = lerp(t.dark ? 0xFF000000 : 0xFF000000, t.accent, t.dark ? 0.25f + 0.75f * f : 0.5f + 0.5f * f);
            if (!t.dark) {
                out = lerp(t.accent, lerp(t.accent, 0xFFF2DFA2, 0.55f), 1f - f);
            }
        } else if (s < 0.05f && v < 0.03f) {
            return col; // pure black scrim or shadow
        } else if (v >= 0.5f && s < 0.3f && v > 0.8f) {
            out = t.text;
        } else if (v >= 0.5f && s < 0.55f && (h >= 130 && h <= 260)) {
            out = t.dim;
        } else if (v < 0.5f && !(s > 0.45f && (h < 20 || h > 330))) {
            // surface ramp: page, card, raised
            float f;
            int base;
            if (v <= 0.12f) {
                out = t.s0;
            } else if (v <= 0.23f) {
                out = lerp(t.s0, t.s1, (v - 0.12f) / 0.11f);
            } else if (v <= 0.40f) {
                out = lerp(t.s1, t.s2, (v - 0.23f) / 0.17f);
            } else {
                out = t.s2;
            }
        } else {
            return col;
        }
        int a = Color.alpha(out);
        int na = alpha >= 0xF0 ? a : Math.min(alpha, a);
        return Color.argb(na, Color.red(out), Color.green(out), Color.blue(out));
    }

    // ----------------------------------------------------------- shape tokens

    public static int radius(Context c) {
        T t = t();
        return Ui.dp(c, t == null ? 20 : t.radius);
    }

    public static int strokeW(Context c) {
        T t = t();
        return Ui.dp(c, t == null ? 1 : t.stroke);
    }

    public static int edge(int classic) {
        T t = t();
        return t == null ? classic : t.edge;
    }

    /** 0 for the older looks; 1..5 for the five designed looks that restyle the side menu (ThemeMenu). */
    public static int rich() {
        T t = t();
        return t == null ? 0 : t.rich;
    }

    public static boolean dark() {
        T t = t();
        return t == null || t.dark;
    }

    public static int text(int classic) {
        T t = t();
        return t == null ? classic : t.text;
    }

    public static int dim(int classic) {
        T t = t();
        return t == null ? classic : t.dim;
    }

    public static int accent(int classic) {
        T t = t();
        return t == null ? classic : t.accent;
    }

    public static int bgTop(int classic) {
        T t = t();
        return t == null ? classic : t.bgTop;
    }

    public static int bgBottom(int classic) {
        T t = t();
        return t == null ? classic : t.bgBottom;
    }

    public static int cardTop(int classic) {
        T t = t();
        return t == null ? classic : t.s1;
    }

    public static int cardBottom(int classic) {
        T t = t();
        return t == null ? classic : lerp(t.s1, t.s0, 0.45f);
    }

    /** The ornamental header drawables (h_*): the app's own xml for classic, code in the other looks. */
    public static Drawable res(Context c, int id) {
        T t = t();
        if (t == null) {
            return c.getResources().getDrawable(id, null);
        }
        GradientDrawable g;
        if (id == R.drawable.h_tbar || id == R.drawable.h_bar) {
            g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{t.bar0, t.bar1});
            android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(
                    new Drawable[]{g, new ColorDrawable(t.line)});
            ld.setLayerGravity(1, Gravity.BOTTOM);
            ld.setLayerHeight(1, Ui.dp(c, 2));
            return ld;
        } else if (id == R.drawable.h_pill) {
            g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{t.bar0, t.bar1});
            g.setCornerRadius(Ui.dp(c, 34));
            g.setStroke(Ui.dp(c, 2), t.line);
            return g;
        } else if (id == R.drawable.h_ring) {
            g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{t.bar0, t.bar1});
            g.setShape(GradientDrawable.OVAL);
            g.setStroke(Ui.dp(c, 2), t.line);
            return g;
        }
        return c.getResources().getDrawable(id, null);
    }

    /** Screen background in the active look (drawn, no image). Null for classic. */
    public static Drawable bg(Context c) {
        return classic() ? null : new BgDrawable(c, cur);
    }

    // ----------------------------------------------------------- background

    static final class BgDrawable extends Drawable {
        private final Context ctx;
        private final String key;
        private final T t;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

        BgDrawable(Context c, String key) {
            this.ctx = c;
            this.key = key;
            this.t = tok(key);
        }

        private float dp(float v) {
            return Ui.dp(ctx, v);
        }

        @Override
        public void draw(Canvas cv) {
            int w = getBounds().width(), h = getBounds().height();
            if (w <= 0 || h <= 0 || t == null) {
                return;
            }
            p.setShader(new LinearGradient(0, 0, 0, h, t.bgTop, t.bgBottom, Shader.TileMode.CLAMP));
            p.setStyle(Paint.Style.FILL);
            cv.drawRect(0, 0, w, h, p);
            p.setShader(null);
            Random r = new Random(7);
            if (EMERALD.equals(key)) {
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(dp(0.7f));
                p.setColor(0x16E6C46A);
                float s = dp(46);
                for (float y = -s; y < h + s; y += s) {
                    for (float x = -s; x < w + s; x += s) {
                        Path d = new Path();
                        d.moveTo(x, y - s / 2);
                        d.lineTo(x + s / 2, y);
                        d.lineTo(x, y + s / 2);
                        d.lineTo(x - s / 2, y);
                        d.close();
                        cv.drawPath(d, p);
                        cv.drawCircle(x, y, s / 6, p);
                    }
                }
                p.setColor(0x55E6C46A);
                p.setStrokeWidth(dp(1));
                cv.drawLine(0, dp(1), w, dp(1), p);
            } else if (NOOR.equals(key)) {
                p.setStyle(Paint.Style.FILL);
                p.setShader(new RadialGradient(w * 0.85f, h * 0.08f, w * 0.7f, 0x44B4C6FF, 0x00B4C6FF, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, p);
                p.setShader(null);
                for (int i = 0; i < 90; i++) {
                    p.setColor(Color.argb(40 + r.nextInt(150), 255, 248, 225));
                    cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h, dp(0.5f + r.nextFloat() * 1.1f), p);
                }
                // crescent
                float cx = w * 0.12f, cy = h * 0.93f, rad = dp(15);
                Path moon = new Path();
                moon.addCircle(cx, cy, rad, Path.Direction.CW);
                Path cut = new Path();
                cut.addCircle(cx + rad * 0.45f, cy - rad * 0.2f, rad * 0.9f, Path.Direction.CW);
                moon.op(cut, Path.Op.DIFFERENCE);
                p.setColor(0x88EBDDAE);
                cv.drawPath(moon, p);
            } else if (PARCH.equals(key)) {
                p.setStyle(Paint.Style.FILL);
                for (int i = 0; i < 16; i++) {
                    float cx = r.nextFloat() * w, cy = r.nextFloat() * h, rad = dp(60 + r.nextFloat() * 120);
                    p.setShader(new RadialGradient(cx, cy, rad, 0x1A7A5A20, 0x007A5A20, Shader.TileMode.CLAMP));
                    cv.drawCircle(cx, cy, rad, p);
                }
                p.setShader(new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.75f, 0x00000000, 0x33503510, Shader.TileMode.CLAMP));
                cv.drawRect(0, 0, w, h, p);
                p.setShader(null);
                // double manuscript frame with corner flourishes
                p.setStyle(Paint.Style.STROKE);
                p.setColor(0xAA8C6416);
                p.setStrokeWidth(dp(1.6f));
                float m = dp(7);
                cv.drawRect(m, m, w - m, h - m, p);
                p.setStrokeWidth(dp(0.8f));
                float m2 = dp(12);
                cv.drawRect(m2, m2, w - m2, h - m2, p);
                p.setStrokeWidth(dp(1.4f));
                float q = dp(22);
                float[][] cs = {{m, m, 1, 1}, {w - m, m, -1, 1}, {m, h - m, 1, -1}, {w - m, h - m, -1, -1}};
                for (float[] c : cs) {
                    RectF o = new RectF(c[0] + (c[2] > 0 ? 0 : -q), c[1] + (c[3] > 0 ? 0 : -q),
                            c[0] + (c[2] > 0 ? q : 0), c[1] + (c[3] > 0 ? q : 0));
                    float st = c[2] > 0 ? (c[3] > 0 ? 180 : 90) : (c[3] > 0 ? 270 : 0);
                    cv.drawArc(o, st, 90, false, p);
                }
            } else if (COSMIC.equals(key)) {
                p.setStyle(Paint.Style.FILL);
                int[][] neb = {{0x3300E5C8, 20, 22}, {0x3A7A4CFF, 78, 40}, {0x30FFB347, 30, 78}, {0x2E2D7BFF, 85, 88}};
                for (int[] n : neb) {
                    float cx = w * n[1] / 100f, cy = h * n[2] / 100f, rad = Math.max(w, h) * 0.45f;
                    p.setShader(new RadialGradient(cx, cy, rad, n[0], n[0] & 0x00FFFFFF, Shader.TileMode.CLAMP));
                    cv.drawCircle(cx, cy, rad, p);
                }
                p.setShader(null);
                for (int i = 0; i < 160; i++) {
                    p.setColor(Color.argb(50 + r.nextInt(190), 235 + r.nextInt(20), 240 + r.nextInt(15), 255));
                    cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h, dp(0.4f + r.nextFloat() * 1.2f), p);
                }
                for (int i = 0; i < 7; i++) {
                    float cx = r.nextFloat() * w, cy = h * (0.16f + 0.8f * r.nextFloat());
                    p.setShader(new RadialGradient(cx, cy, dp(9), 0x99FFF3C4, 0x00FFF3C4, Shader.TileMode.CLAMP));
                    cv.drawCircle(cx, cy, dp(9), p);
                    p.setShader(null);
                    p.setColor(0xFFFFF8E0);
                    cv.drawCircle(cx, cy, dp(1.4f), p);
                }
            } else if (t.rich > 0) {
                ThemeArt.drawBg(cv, p, ctx, key, w, h);
            } else {
                drawDeco(cv, w, h, r);
            }
        }

        /** الزخارف المرسومة للمظاهر الإضافية (42616942)، كلها بلون accent الشفاف. */
        private void drawDeco(Canvas cv, int w, int h, Random r) {
            int ac = t.accent;
            int a12 = (ac & 0x00FFFFFF) | 0x12000000;
            int a20 = (ac & 0x00FFFFFF) | 0x20000000;
            int a30 = (ac & 0x00FFFFFF) | 0x30000000;
            switch (t.deco) {
                case DECO_DUNES: {
                    p.setStyle(Paint.Style.FILL);
                    float[] ys = {0.72f, 0.84f, 0.94f};
                    int[] al = {0x10, 0x16, 0x1E};
                    for (int i = 0; i < ys.length; i++) {
                        p.setColor((ac & 0x00FFFFFF) | (al[i] << 24));
                        float cy = h * ys[i];
                        cv.drawOval(new RectF(-w * 0.3f, cy, w * 1.3f, cy + h * 0.5f), p);
                    }
                    break;
                }
                case DECO_PETALS: {
                    for (int i = 0; i < 12; i++) {
                        float cx = r.nextFloat() * w, cy = r.nextFloat() * h, rad = dp(14 + r.nextFloat() * 30);
                        p.setStyle(Paint.Style.FILL);
                        p.setColor(a12);
                        cv.drawCircle(cx, cy, rad, p);
                        p.setStyle(Paint.Style.STROKE);
                        p.setStrokeWidth(dp(0.8f));
                        p.setColor(a30);
                        cv.drawCircle(cx, cy, rad, p);
                    }
                    break;
                }
                case DECO_LATTICE: {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(0.7f));
                    p.setColor(a20);
                    float s = dp(46);
                    for (float y = -s; y < h + s; y += s) {
                        for (float x = -s; x < w + s; x += s) {
                            Path d = new Path();
                            d.moveTo(x, y - s / 2);
                            d.lineTo(x + s / 2, y);
                            d.lineTo(x, y + s / 2);
                            d.lineTo(x - s / 2, y);
                            d.close();
                            cv.drawPath(d, p);
                        }
                    }
                    break;
                }
                case DECO_FRAME: {
                    p.setStyle(Paint.Style.STROKE);
                    p.setColor(a30);
                    p.setStrokeWidth(dp(1.2f));
                    float m = dp(8);
                    cv.drawRect(m, m, w - m, h - m, p);
                    p.setStrokeWidth(dp(2));
                    float q = dp(16);
                    cv.drawLine(m, m, m + q, m, p);
                    cv.drawLine(m, m, m, m + q, p);
                    cv.drawLine(w - m, m, w - m - q, m, p);
                    cv.drawLine(w - m, m, w - m, m + q, p);
                    cv.drawLine(m, h - m, m + q, h - m, p);
                    cv.drawLine(m, h - m, m, h - m - q, p);
                    cv.drawLine(w - m, h - m, w - m - q, h - m, p);
                    cv.drawLine(w - m, h - m, w - m, h - m - q, p);
                    break;
                }
                case DECO_BAND: {
                    p.setStyle(Paint.Style.FILL);
                    p.setShader(new RadialGradient(w * 0.5f, 0, w * 0.9f, a30, 0, Shader.TileMode.CLAMP));
                    cv.drawRect(0, 0, w, h * 0.3f, p);
                    p.setShader(null);
                    for (int i = 0; i < 40; i++) {
                        p.setColor(Color.argb(40 + r.nextInt(120), Color.red(ac), Color.green(ac), Color.blue(ac)));
                        cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h * 0.5f, dp(0.5f + r.nextFloat()), p);
                    }
                    break;
                }
                case DECO_WAVES: {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1f));
                    p.setColor(a20);
                    for (int li = 0; li < 4; li++) {
                        float base = h * 0.55f + li * dp(30);
                        Path wv = new Path();
                        wv.moveTo(0, base);
                        for (float x = 0; x <= w; x += dp(8)) {
                            wv.lineTo(x, base + (float) Math.sin(x / dp(40)) * dp(6));
                        }
                        cv.drawPath(wv, p);
                    }
                    break;
                }
                case DECO_NEBULA: {
                    p.setStyle(Paint.Style.FILL);
                    int[][] neb = {{a30, 22, 20}, {a20, 80, 46}, {a20, 30, 80}, {a12, 85, 90}};
                    for (int[] n : neb) {
                        float cx = w * n[1] / 100f, cy = h * n[2] / 100f, rad = Math.max(w, h) * 0.45f;
                        p.setShader(new RadialGradient(cx, cy, rad, n[0], n[0] & 0x00FFFFFF, Shader.TileMode.CLAMP));
                        cv.drawCircle(cx, cy, rad, p);
                    }
                    p.setShader(null);
                    for (int i = 0; i < 110; i++) {
                        p.setColor(Color.argb(50 + r.nextInt(150), 240, 235, 255));
                        cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h, dp(0.4f + r.nextFloat() * 1.1f), p);
                    }
                    break;
                }
                case DECO_LEAF: {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(1.2f));
                    p.setStrokeCap(Paint.Cap.ROUND);
                    p.setColor(a12);
                    float sp = dp(36);
                    for (float x = -h; x < w + h; x += sp) {
                        cv.drawLine(x, h, x + h * 0.5f, h * 0.5f, p);
                    }
                    break;
                }
                case DECO_STAR8: {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(0.8f));
                    p.setColor(a20);
                    float cell = dp(56);
                    for (float y = cell / 2; y < h + cell; y += cell) {
                        for (float x = cell / 2; x < w + cell; x += cell) {
                            float q = cell * 0.34f;
                            cv.drawRect(x - q, y - q, x + q, y + q, p);
                            Path d = new Path();
                            d.moveTo(x, y - q);
                            d.lineTo(x + q, y);
                            d.lineTo(x, y + q);
                            d.lineTo(x - q, y);
                            d.close();
                            cv.drawPath(d, p);
                        }
                    }
                    break;
                }
                case DECO_GRID: {
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(0.6f));
                    p.setColor(a12);
                    float g = dp(42);
                    for (float x = 0; x < w; x += g) {
                        cv.drawLine(x, 0, x, h, p);
                    }
                    for (float y = 0; y < h; y += g) {
                        cv.drawLine(0, y, w, y, p);
                    }
                    break;
                }
                default:
                    break;
            }
        }

        @Override
        public void setAlpha(int a) {
        }

        @Override
        public void setColorFilter(ColorFilter f) {
        }

        @Override
        public int getOpacity() {
            return PixelFormat.OPAQUE;
        }
    }

    // ---------------------------------------------------------------- tools web page

    private static String rgba(int c) {
        return "rgba(" + Color.red(c) + "," + Color.green(c) + "," + Color.blue(c) + "," + (Color.alpha(c) / 255f) + ")";
    }

    private static String hex(int c) {
        return String.format("#%06x", c & 0xFFFFFF);
    }

    private static String arr(int c) {
        return "[" + Color.red(c) + "," + Color.green(c) + "," + Color.blue(c) + "," + Color.alpha(c) + "]";
    }

    /** Script that restyles the bundled tools page for the active look (maps every stylesheet colour). */
    public static String webJs() {
        T t = t();
        String js = "";
        try {
            java.io.InputStream in = app.getResources().openRawResource(R.raw.skinweb);
            java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) {
                bo.write(buf, 0, n);
            }
            js = bo.toString("UTF-8");
        } catch (Throwable e) {
            return "";
        }
        String conf;
        if (t == null) {
            conf = "{off:true}";
        } else {
            conf = "{off:false,dark:" + t.dark + ",s0:" + arr(t.s0) + ",s1:" + arr(t.s1) + ",s2:" + arr(t.s2)
                    + ",text:" + arr(t.text) + ",dim:" + arr(t.dim) + ",accent:" + arr(t.accent)
                    + ",dk:" + arr(0xFF14100A) + ",lt:" + arr(0xFFFFF6DC) + ",bg:'" + hex(t.bgBottom) + "'}";
        }
        return "try{" + js + "(" + conf + ");}catch(e){}";
    }

    /** Applies the active look to the tools page (safe to call any time). */
    public static void applyWeb(android.webkit.WebView w) {
        try {
            if (w != null) {
                w.evaluateJavascript(webJs(), null);
            }
        } catch (Throwable ignored) {
        }
    }

    // --------------------------------------------------------------- chooser

    /** A themed mini preview of one look: its background, a card, a title and an accent chip. */
    static View preview(Context c, String key, boolean selected) {
        T t = tok(key);
        boolean classic = t == null;
        if (classic) {
            t = new T();
            t.dark = true; t.radius = 20; t.stroke = 1;
            t.s0 = 0xFF04201B; t.s1 = 0xFF0B3B33; t.s2 = 0xFF0F4A3F;
            t.text = 0xFFF5F0E1; t.dim = 0xFF8FB3A5; t.accent = 0xFFD8B45A; t.edge = 0x66D8B45A;
            t.bgTop = 0xFF04201B; t.bgBottom = 0xFF04201B;
        }
        FrameLayout f = new FrameLayout(c);
        Drawable bg = classic ? new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, new int[]{t.bgTop, t.bgBottom})
                : new BgDrawable(c, key);
        f.setBackground(bg);
        f.setClipToOutline(true);
        GradientDrawable clip = new GradientDrawable();
        clip.setCornerRadius(Ui.dp(c, 16));
        clip.setColor(0xFF000000);
        f.setOutlineProvider(new android.view.ViewOutlineProvider() {
            @Override
            public void getOutline(View v, android.graphics.Outline o) {
                o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), Ui.dp(v.getContext(), 16));
            }
        });
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setPadding(Ui.dp(c, 14), Ui.dp(c, 12), Ui.dp(c, 14), Ui.dp(c, 12));
        f.addView(col, new FrameLayout.LayoutParams(-1, -1));
        TextView name = new TextView(c);
        name.setText(NAMES[indexOf(key)]);
        name.setTextColor(t.text);
        name.setTextSize(16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(name);
        TextView note = new TextView(c);
        note.setText(NOTES[indexOf(key)]);
        note.setTextColor(t.dim);
        note.setTextSize(11);
        col.addView(note);
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.HORIZONTAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setGravity(Gravity.CENTER_VERTICAL);
        card.setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8));
        GradientDrawable cd = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{t.s1, lerp(t.s1, t.s0, 0.45f)});
        cd.setCornerRadius(Ui.dp(c, t.radius * 0.7f));
        cd.setStroke(Ui.dp(c, t.stroke), t.edge);
        card.setBackground(cd);
        TextView ct = new TextView(c);
        ct.setText("الأوراد");
        ct.setTextColor(t.text);
        ct.setTextSize(14);
        card.addView(ct, new LinearLayout.LayoutParams(0, -2, 1));
        TextView chip = new TextView(c);
        chip.setText("٣٣");
        chip.setTextSize(12);
        chip.setTypeface(Typeface.DEFAULT_BOLD);
        chip.setTextColor(t.dark ? 0xFF0B2A20 : 0xFFFFF6DC);
        chip.setPadding(Ui.dp(c, 12), Ui.dp(c, 3), Ui.dp(c, 12), Ui.dp(c, 3));
        GradientDrawable chd = new GradientDrawable();
        chd.setColor(t.accent);
        chd.setCornerRadius(Ui.dp(c, 14));
        chip.setBackground(chd);
        card.addView(chip);
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.topMargin = Ui.dp(c, 10);
        col.addView(card, cl);
        FrameLayout wrap = new FrameLayout(c);
        wrap.addView(f, new FrameLayout.LayoutParams(-1, Ui.dp(c, 118)));
        GradientDrawable ring = new GradientDrawable();
        ring.setCornerRadius(Ui.dp(c, 16));
        ring.setColor(0);
        ring.setStroke(Ui.dp(c, selected ? 3 : 1), selected ? 0xFFE0B84A : 0x55FFFFFF);
        View rv = new View(c);
        rv.setBackground(ring);
        wrap.addView(rv, new FrameLayout.LayoutParams(-1, Ui.dp(c, 118)));
        return wrap;
    }

    static int indexOf(String key) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i].equals(key)) {
                return i;
            }
        }
        return 0;
    }

    /** The picker: one preview card per look; a tap applies it live (the screen is recreated). */
    public static void chooser(final Activity a) {
        final Dialog d = new Dialog(a);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        ScrollView sv = new ScrollView(a);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setPadding(Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 16), Ui.dp(a, 12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF0B1A17);
        bg.setCornerRadius(Ui.dp(a, 22));
        sv.setBackground(bg);
        TextView title = new TextView(a);
        title.setText("اختر مظهر التطبيق");
        title.setTextColor(0xFFF1D98F);
        title.setTextSize(19);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        col.addView(title, new LinearLayout.LayoutParams(-1, -2));
        for (int i = 0; i < KEYS.length; i++) {
            final String k = KEYS[i];
            View pv = preview(a, k, k.equals(cur));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = Ui.dp(a, 12);
            pv.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    d.dismiss();
                    set(k);
                    a.recreate();
                }
            });
            col.addView(pv, lp);
        }
        sv.addView(col);
        d.setContentView(sv);
        if (d.getWindow() != null) {
            d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(0));
            d.getWindow().setLayout((int) (a.getResources().getDisplayMetrics().widthPixels * 0.92f),
                    (int) (a.getResources().getDisplayMetrics().heightPixels * 0.86f));
        }
        d.show();
    }
}
