package com.fathyoman.awrad;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Offline prayer times. Egyptian General Authority of Survey convention:
 * Fajr 19.5 degrees, Isha 17.5 degrees, standard (Shafi'i) Asr, Maghrib at sunset.
 * No network: the sun position is computed from the date, the coordinates and the
 * device time zone. Times are minute-accurate within a minute or two of the tables.
 */
public final class PrayerTimes {

    /** Egyptian cities: name, latitude, longitude. */
    public static final String[] CITIES = {
            "طنطا", "القاهرة", "الجيزة", "الإسكندرية", "المنصورة", "الزقازيق", "دمنهور",
            "كفر الشيخ", "بنها", "شبرا الخيمة", "بورسعيد", "دمياط", "الإسماعيلية", "السويس",
            "الفيوم", "بني سويف", "المنيا", "أسيوط", "سوهاج", "قنا", "الأقصر", "أسوان",
            "الغردقة", "شرم الشيخ", "مرسى مطروح", "العريش", "الطور", "الخارجة", "مرسى علم",
            "إدفو", "ملوي", "بلبيس", "أخميم", "دسوق", "المحلة الكبرى", "كفر الدوار"
    };

    public static final double[][] COORDS = {
            {30.7885, 31.0019}, {30.0444, 31.2357}, {30.0131, 31.2089}, {31.2001, 29.9187},
            {31.0409, 31.3785}, {30.5877, 31.5020}, {31.0341, 30.4682}, {31.1107, 30.9388},
            {30.4667, 31.1833}, {30.1286, 31.2422}, {31.2653, 32.3019}, {31.4165, 31.8133},
            {30.5965, 32.2715}, {29.9668, 32.5498}, {29.3084, 30.8428}, {29.0661, 31.0994},
            {28.1099, 30.7503}, {27.1809, 31.1837}, {26.5591, 31.6957}, {26.1551, 32.7160},
            {25.6872, 32.6396}, {24.0889, 32.8998}, {27.2579, 33.8116}, {27.9158, 34.3299},
            {31.3543, 27.2373}, {31.1316, 33.7984}, {28.2410, 33.6222}, {25.4514, 30.5464},
            {25.0700, 34.9000}, {24.9800, 32.8700}, {28.5200, 30.8400}, {30.4200, 31.5700},
            {26.5600, 31.7500}, {31.1300, 30.6400}, {31.1700, 30.5200}, {31.1300, 30.1300}
    };

    private PrayerTimes() {
    }

    public static int cityIndex(String name) {
        for (int i = 0; i < CITIES.length; i++) {
            if (CITIES[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    private static double dtr(double d) {
        return d * Math.PI / 180.0;
    }

    private static double rtd(double r) {
        return r * 180.0 / Math.PI;
    }

    private static double fixAngle(double a) {
        a = a - 360.0 * Math.floor(a / 360.0);
        return a < 0 ? a + 360.0 : a;
    }

    private static double fixHour(double a) {
        a = a - 24.0 * Math.floor(a / 24.0);
        return a < 0 ? a + 24.0 : a;
    }

    private static double sin(double d) {
        return Math.sin(dtr(d));
    }

    private static double cos(double d) {
        return Math.cos(dtr(d));
    }

    private static double tan(double d) {
        return Math.tan(dtr(d));
    }

    private static double arcsin(double x) {
        return rtd(Math.asin(Math.max(-1, Math.min(1, x))));
    }

    private static double arccos(double x) {
        return rtd(Math.acos(Math.max(-1, Math.min(1, x))));
    }

    private static double arccot(double x) {
        return rtd(Math.atan(1.0 / x));
    }

    private static double arctan2(double y, double x) {
        return rtd(Math.atan2(y, x));
    }

    private static double julian(int year, int month, int day) {
        if (month <= 2) {
            year -= 1;
            month += 12;
        }
        double a = Math.floor(year / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (year + 4716)) + Math.floor(30.6001 * (month + 1))
                + day + b - 1524.5;
    }

    private static double[] sunPosition(double jd) {
        double d = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * d);
        double q = fixAngle(280.459 + 0.98564736 * d);
        double l = fixAngle(q + 1.915 * sin(g) + 0.020 * sin(2 * g));
        double e = 23.439 - 0.00000036 * d;
        double ra = fixHour(arctan2(cos(e) * sin(l), cos(l)) / 15.0);
        double eqt = q / 15.0 - ra;
        double decl = arcsin(sin(e) * sin(l));
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd, double t) {
        double eqt = sunPosition(jd + t)[1];
        return fixHour(12.0 - eqt);
    }

    private static double sunAngleTime(double angle, double jd, double t, double lat,
                                       boolean beforeNoon) {
        double decl = sunPosition(jd + t)[0];
        double noon = midDay(jd, t);
        double cosH = (-sin(angle) - sin(decl) * sin(lat)) / (cos(decl) * cos(lat));
        if (cosH > 1 || cosH < -1) {
            return Double.NaN;
        }
        double h = arccos(cosH) / 15.0;
        return noon + (beforeNoon ? -h : h);
    }

    private static double asrTime(double factor, double jd, double t, double lat) {
        double decl = sunPosition(jd + t)[0];
        double angle = -arccot(factor + tan(Math.abs(lat - decl)));
        return sunAngleTime(angle, jd, t, lat, false);
    }

    /**
     * Times for one day, in local hours: fajr, sunrise, dhuhr, asr, maghrib, isha.
     * NaN when the sun never reaches the angle (not an issue inside Egypt).
     */
    public static double[] times(int year, int month, int day, double lat, double lon,
                                 double tzHours) {
        double jd = julian(year, month, day) - lon / (15.0 * 24.0);
        double[] out = new double[6];
        double t = 1.0 / 24.0;
        out[2] = midDay(jd, 0.5);
        out[0] = sunAngleTime(19.5, jd, t, lat, true);
        out[1] = sunAngleTime(0.833, jd, t, lat, true);
        out[3] = asrTime(1.0, jd, t, lat);
        out[4] = sunAngleTime(0.833, jd, t, lat, false);
        out[5] = sunAngleTime(17.5, jd, t, lat, false);
        for (int i = 0; i < out.length; i++) {
            out[i] = fixHour(out[i] + tzHours - lon / 15.0 + 0.5 / 60.0);
        }
        return out;
    }

    /** Same as times() for a Calendar day in the device time zone. */
    public static double[] times(Calendar day, double lat, double lon) {
        TimeZone tz = TimeZone.getDefault();
        Calendar noon = (Calendar) day.clone();
        noon.set(Calendar.HOUR_OF_DAY, 12);
        double offsetHours = tz.getOffset(noon.getTimeInMillis()) / 3600000.0;
        return times(day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1,
                day.get(Calendar.DAY_OF_MONTH), lat, lon, offsetHours);
    }

    /** "fajr" / "dhuhr" / "asr" / "maghrib" / "isha" to hours of the given day. */
    public static double hour(Calendar day, double lat, double lon, String key) {
        double[] t = times(day, lat, lon);
        if ("fajr".equals(key)) {
            return t[0];
        }
        if ("dhuhr".equals(key)) {
            return t[2];
        }
        if ("asr".equals(key)) {
            return t[3];
        }
        if ("maghrib".equals(key)) {
            return t[4];
        }
        if ("isha".equals(key)) {
            return t[5];
        }
        if ("sunrise".equals(key)) {
            return t[1];
        }
        return t[2];
    }

    public static String hhmm(double hours) {
        if (Double.isNaN(hours)) {
            return "--:--";
        }
        int total = (int) Math.round(hours * 60.0);
        total = ((total % 1440) + 1440) % 1440;
        int h = total / 60;
        int m = total % 60;
        return (h < 10 ? "0" + h : String.valueOf(h)) + ":" + (m < 10 ? "0" + m : String.valueOf(m));
    }
}
