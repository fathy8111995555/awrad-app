package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

import java.util.Random;

/**
 * Drawn art of the five designed looks (royal emerald, cosmic night, manuscript, marble, zellige):
 * full-screen backgrounds and the side-menu header. All of it is code (no images), drawn once per
 * layout pass, no animation, so it costs no APK size and nothing while the screen is hidden.
 */
final class ThemeArt {
    private ThemeArt() {
    }

    static float dp(Context c, float v) {
        return Ui.dp(c, v);
    }

    // ------------------------------------------------------------ shapes

    /** Pointed (Moorish) arch: feet at (l,bottom) and (r,bottom), shoulder at shoulderY, apex at top. */
    static Path arch(float l, float r, float top, float shoulderY, float bottom) {
        float cx = (l + r) / 2f;
        Path a = new Path();
        a.moveTo(l, bottom);
        a.lineTo(l, shoulderY);
        a.cubicTo(l, shoulderY - (shoulderY - top) * 0.55f, cx - (cx - l) * 0.35f, top + (shoulderY - top) * 0.45f, cx, top);
        a.cubicTo(cx + (r - cx) * 0.35f, top + (shoulderY - top) * 0.45f, r, shoulderY - (shoulderY - top) * 0.55f, r, shoulderY);
        a.lineTo(r, bottom);
        return a;
    }

    static void star8(Canvas cv, float cx, float cy, float r, Paint p) {
        Path s = new Path();
        for (int i = 0; i < 16; i++) {
            double ang = Math.PI * i / 8.0 - Math.PI / 2;
            float rr = (i % 2 == 0) ? r : r * 0.62f;
            float x = cx + (float) Math.cos(ang) * rr;
            float y = cy + (float) Math.sin(ang) * rr;
            if (i == 0) {
                s.moveTo(x, y);
            } else {
                s.lineTo(x, y);
            }
        }
        s.close();
        cv.drawPath(s, p);
    }

    static Path crescent(float cx, float cy, float rad) {
        Path moon = new Path();
        moon.addCircle(cx, cy, rad, Path.Direction.CW);
        Path cut = new Path();
        cut.addCircle(cx + rad * 0.42f, cy - rad * 0.12f, rad * 0.86f, Path.Direction.CW);
        moon.op(cut, Path.Op.DIFFERENCE);
        return moon;
    }

    // --------------------------------------------------------- backgrounds

    static void drawBg(Canvas cv, Paint p, Context c, String key, int w, int h) {
        Random r = new Random(11);
        p.setShader(null);
        if (Skin.ROYAL.equals(key)) {
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(c, 0.8f));
            p.setShader(new LinearGradient(0, 0, 0, h, 0x38D9B45A, 0x08D9B45A, Shader.TileMode.CLAMP));
            float s = dp(c, 44);
            for (float y = -s; y < h + s; y += s) {
                for (float x = -s; x < w + s; x += s) {
                    Path d = new Path();
                    d.moveTo(x, y - s / 2);
                    d.lineTo(x + s / 2, y);
                    d.lineTo(x, y + s / 2);
                    d.lineTo(x - s / 2, y);
                    d.close();
                    cv.drawPath(d, p);
                    cv.drawCircle(x + s / 2, y + s / 2, s / 7, p);
                }
            }
            p.setShader(null);
            p.setColor(0x66D9B45A);
            p.setStrokeWidth(dp(c, 1));
            cv.drawLine(0, dp(c, 1), w, dp(c, 1), p);
        } else if (Skin.CNIGHT.equals(key)) {
            p.setStyle(Paint.Style.FILL);
            int[][] neb = {{0x593B2A7A, 18, 20}, {0x596A4BD0, 82, 34}, {0x473B2A7A, 25, 70}, {0x406A4BD0, 80, 88}};
            for (int[] n : neb) {
                float cx = w * n[1] / 100f, cy = h * n[2] / 100f, rad = Math.max(w, h) * 0.5f;
                p.setShader(new RadialGradient(cx, cy, rad, n[0], n[0] & 0x00FFFFFF, Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, rad, p);
            }
            p.setShader(null);
            for (int i = 0; i < 110; i++) {
                p.setColor(Color.argb(60 + r.nextInt(160), 245, 215, 130));
                cv.drawCircle(r.nextFloat() * w, r.nextFloat() * h, dp(c, 0.4f + r.nextFloat() * 1.0f), p);
            }
        } else if (Skin.MANU.equals(key)) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 18; i++) {
                float cx = r.nextFloat() * w, cy = r.nextFloat() * h, rad = dp(c, 50 + r.nextFloat() * 110);
                p.setShader(new RadialGradient(cx, cy, rad, 0x207A5A20, 0x007A5A20, Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, rad, p);
            }
            p.setShader(new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.78f, 0x00000000, 0x48503510, Shader.TileMode.CLAMP));
            cv.drawRect(0, 0, w, h, p);
            p.setShader(null);
            manuFrame(cv, p, c, w, h);
        } else if (Skin.MARBLE.equals(key)) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < 9; i++) {
                float cx = r.nextFloat() * w, cy = r.nextFloat() * h, rad = dp(c, 90 + r.nextFloat() * 140);
                int col = (i % 2 == 0) ? 0x30FFFFFF : 0x18B8AE9A;
                p.setShader(new RadialGradient(cx, cy, rad, col, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
                cv.drawCircle(cx, cy, rad, p);
            }
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            for (int v = 0; v < 7; v++) {
                float x = r.nextFloat() * w, y = -dp(c, 10);
                Path vein = new Path();
                vein.moveTo(x, y);
                float ang = 0.0f;
                int steps = 9;
                for (int k = 0; k < steps; k++) {
                    ang += (r.nextFloat() - 0.5f) * 1.2f;
                    float nx = x + (float) Math.sin(ang) * h / steps * 1.2f;
                    float ny = y + h / steps * 1.1f;
                    vein.quadTo(x + (nx - x) * 0.2f + (r.nextFloat() - 0.5f) * dp(c, 30), (y + ny) / 2f, nx, ny);
                    if (k % 3 == 1) {
                        Path br = new Path();
                        br.moveTo(nx, ny);
                        br.quadTo(nx + (r.nextFloat() - 0.5f) * dp(c, 90), ny + dp(c, 30), nx + (r.nextFloat() - 0.5f) * dp(c, 130), ny + dp(c, 70));
                        p.setStrokeWidth(dp(c, 0.5f));
                        p.setColor(0x44C9A456);
                        cv.drawPath(br, p);
                    }
                    x = nx;
                    y = ny;
                }
                p.setStrokeWidth(dp(c, 0.9f));
                p.setColor(0x66C9A456);
                cv.drawPath(vein, p);
            }
            p.setStrokeCap(Paint.Cap.BUTT);
        } else if (Skin.ZELLIGE.equals(key)) {
            zelligeFrame(cv, p, c, w, h);
        }
    }

    private static void manuFrame(Canvas cv, Paint p, Context c, int w, int h) {
        p.setStyle(Paint.Style.STROKE);
        float m = dp(c, 5);
        p.setColor(0xFF1F6F73);
        p.setStrokeWidth(dp(c, 5));
        cv.drawRect(m + dp(c, 2), m + dp(c, 2), w - m - dp(c, 2), h - m - dp(c, 2), p);
        p.setColor(0xFFC9A24B);
        p.setStrokeWidth(dp(c, 1.4f));
        cv.drawRect(m + dp(c, 6), m + dp(c, 6), w - m - dp(c, 6), h - m - dp(c, 6), p);
        p.setColor(0xFF8A3A2A);
        p.setStrokeWidth(dp(c, 0.8f));
        cv.drawRect(m - dp(c, 1.5f), m - dp(c, 1.5f), w - m + dp(c, 1.5f), h - m + dp(c, 1.5f), p);
        // floral dots along the teal band
        p.setStyle(Paint.Style.FILL);
        float step = dp(c, 22);
        for (float x = m + step; x < w - m; x += step) {
            p.setColor(0xFFC9A24B);
            cv.drawCircle(x, m + dp(c, 2), dp(c, 1.4f), p);
            cv.drawCircle(x, h - m - dp(c, 2), dp(c, 1.4f), p);
        }
        for (float y = m + step; y < h - m; y += step) {
            p.setColor(0xFFC9A24B);
            cv.drawCircle(m + dp(c, 2), y, dp(c, 1.4f), p);
            cv.drawCircle(w - m - dp(c, 2), y, dp(c, 1.4f), p);
        }
        // corner flowers
        float[][] cs = {{m + dp(c, 9), m + dp(c, 9)}, {w - m - dp(c, 9), m + dp(c, 9)}, {m + dp(c, 9), h - m - dp(c, 9)}, {w - m - dp(c, 9), h - m - dp(c, 9)}};
        for (float[] q : cs) {
            p.setColor(0xFFB5402F);
            cv.drawCircle(q[0], q[1], dp(c, 5), p);
            p.setColor(0xFF2F5F9A);
            for (int i = 0; i < 6; i++) {
                double a = Math.PI * i / 3;
                cv.drawCircle(q[0] + (float) Math.cos(a) * dp(c, 7), q[1] + (float) Math.sin(a) * dp(c, 7), dp(c, 2.4f), p);
            }
            p.setColor(0xFFE8C35E);
            cv.drawCircle(q[0], q[1], dp(c, 2), p);
        }
    }

    private static void zelligeFrame(Canvas cv, Paint p, Context c, int w, int h) {
        float band = dp(c, 14);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF1B4B80);
        cv.drawRect(0, 0, w, band, p);
        cv.drawRect(0, h - band, w, h, p);
        cv.drawRect(0, 0, band, h, p);
        cv.drawRect(w - band, 0, w, h, p);
        int[] cols = {0xFF15808A, 0xFFD59A2E, 0xFF2F6FB0, 0xFFF1E3C0};
        int i = 0;
        for (float x = 0; x < w; x += band, i++) {
            tile(cv, p, x + band / 2, band / 2, band, cols[i % 4]);
            tile(cv, p, x + band / 2, h - band / 2, band, cols[(i + 1) % 4]);
        }
        i = 0;
        for (float y = band; y < h - band; y += band, i++) {
            tile(cv, p, band / 2, y + band / 2, band, cols[(i + 2) % 4]);
            tile(cv, p, w - band / 2, y + band / 2, band, cols[i % 4]);
        }
        p.setStyle(Paint.Style.STROKE);
        p.setColor(0xFF5A3A20);
        p.setStrokeWidth(dp(c, 1.2f));
        cv.drawRect(band, band, w - band, h - band, p);
        p.setColor(0x88D59A2E);
        p.setStrokeWidth(dp(c, 0.8f));
        cv.drawRect(band + dp(c, 3), band + dp(c, 3), w - band - dp(c, 3), h - band - dp(c, 3), p);
    }

    private static void tile(Canvas cv, Paint p, float cx, float cy, float s, int col) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(col);
        Path d = new Path();
        d.moveTo(cx, cy - s * 0.42f);
        d.lineTo(cx + s * 0.42f, cy);
        d.lineTo(cx, cy + s * 0.42f);
        d.lineTo(cx - s * 0.42f, cy);
        d.close();
        cv.drawPath(d, p);
        p.setColor(0xFF0F2F55);
        cv.drawCircle(cx, cy, s * 0.1f, p);
    }

    // -------------------------------------------------------------- header

    static final class Head extends View {
        private final int look;
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String title;

        Head(Context c, int look) {
            super(c);
            this.look = look;
            this.title = look == 1 ? "أهلاً بك" : "الجواهر";
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }

        static int heightDp(int look) {
            switch (look) {
                case 1: return 176;
                case 2: return 196;
                case 3: return 196;
                case 4: return 168;
                default: return 204;
            }
        }

        @Override
        protected void onMeasure(int wSpec, int hSpec) {
            setMeasuredDimension(MeasureSpec.getSize(wSpec), Ui.dp(getContext(), heightDp(look)));
        }

        private void titleText(Canvas cv, float cx, float baseline, float maxW, float size, int c0, int c1, int shadow) {
            Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
            tp.setTypeface(Data.typeface());
            tp.setFakeBoldText(true);
            tp.setTextAlign(Paint.Align.CENTER);
            tp.setTextSize(size);
            float tw = tp.measureText(title);
            if (tw > maxW) {
                tp.setTextSize(size * maxW / tw);
            }
            tp.setShader(new LinearGradient(0, baseline - size, 0, baseline + size * 0.2f, c0, c1, Shader.TileMode.CLAMP));
            if (shadow != 0) {
                tp.setShadowLayer(dp(getContext(), 7), 0, dp(getContext(), 1.5f), shadow);
            }
            cv.drawText(title, cx, baseline, tp);
        }

        private void divider(Canvas cv, float cx, float y, float half, int col, boolean starsAtEnds) {
            Context c = getContext();
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(dp(c, 1f));
            p.setColor(col);
            float gap = dp(c, 14);
            if (starsAtEnds) {
                cv.drawLine(cx - half + dp(c, 16), y, cx + half - dp(c, 16), y, p);
                p.setStrokeWidth(dp(c, 1f));
                star8(cv, cx - half + dp(c, 8), y, dp(c, 8), p);
                star8(cv, cx + half - dp(c, 8), y, dp(c, 8), p);
            } else {
                cv.drawLine(cx - half, y, cx - gap, y, p);
                cv.drawLine(cx + gap, y, cx + half, y, p);
                star8(cv, cx, y, dp(c, 8), p);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, y, dp(c, 1.6f), p);
            }
        }

        @Override
        protected void onDraw(Canvas cv) {
            Context c = getContext();
            float w = getWidth(), h = getHeight();
            float cx = w / 2f;
            p.setShader(null);
            p.setStyle(Paint.Style.STROKE);
            switch (look) {
                case 1: {
                    // gold-lined arched cartouche with lattice fill, flourish, glowing title, divider
                    float top = dp(c, 4), shoulder = h * 0.42f, bandB = h * 0.5f;
                    Path hole = arch(w * 0.2f, w * 0.8f, top + dp(c, 10), shoulder, bandB + dp(c, 6));
                    Path band = new Path();
                    band.addRect(dp(c, 4), top, w - dp(c, 4), bandB, Path.Direction.CW);
                    band.op(hole, Path.Op.DIFFERENCE);
                    cv.save();
                    cv.clipPath(band);
                    p.setColor(0x88D9B45A);
                    p.setStrokeWidth(dp(c, 0.8f));
                    float s = dp(c, 16);
                    for (float y = top; y < bandB + s; y += s) {
                        for (float x = dp(c, 4); x < w; x += s) {
                            Path d = new Path();
                            d.moveTo(x, y - s / 2);
                            d.lineTo(x + s / 2, y);
                            d.lineTo(x, y + s / 2);
                            d.lineTo(x - s / 2, y);
                            d.close();
                            cv.drawPath(d, p);
                        }
                    }
                    cv.restore();
                    p.setColor(0xFFD9B45A);
                    p.setStrokeWidth(dp(c, 1.6f));
                    cv.drawPath(hole, p);
                    cv.drawRect(dp(c, 4), top, w - dp(c, 4), bandB, p);
                    p.setStrokeWidth(dp(c, 0.8f));
                    Path hole2 = arch(w * 0.2f - dp(c, 5), w * 0.8f + dp(c, 5), top + dp(c, 5), shoulder, bandB + dp(c, 6));
                    cv.drawPath(hole2, p);
                    // flourish above the title
                    p.setColor(0xFFE6C877);
                    p.setStrokeWidth(dp(c, 1.4f));
                    float fy = h * 0.31f;
                    cv.drawArc(new RectF(cx - dp(c, 28), fy - dp(c, 6), cx - dp(c, 2), fy + dp(c, 12)), 180, 180, false, p);
                    cv.drawArc(new RectF(cx + dp(c, 2), fy - dp(c, 6), cx + dp(c, 28), fy + dp(c, 12)), 180, 180, false, p);
                    p.setStyle(Paint.Style.FILL);
                    cv.drawCircle(cx, fy - dp(c, 4), dp(c, 3), p);
                    titleText(cv, cx, h * 0.76f, w * 0.6f, dp(c, 54), 0xFFFFE9A8, 0xFFD9A93C, 0xAAE6C46A);
                    divider(cv, cx, h * 0.9f, w * 0.38f, 0xFFD9B45A, false);
                    break;
                }
                case 2: {
                    // glowing crescent, ornate gold title
                    float mr = dp(c, 30), my = h * 0.2f;
                    p.setStyle(Paint.Style.FILL);
                    p.setShader(new RadialGradient(cx, my, mr * 2.6f, 0x55FFE7A8, 0x00FFE7A8, Shader.TileMode.CLAMP));
                    cv.drawCircle(cx, my, mr * 2.6f, p);
                    p.setShader(new LinearGradient(cx - mr, my - mr, cx + mr, my + mr, 0xFFFFF3C8, 0xFFE0B964, Shader.TileMode.CLAMP));
                    cv.drawPath(crescent(cx, my, mr), p);
                    p.setShader(null);
                    titleText(cv, cx, h * 0.68f, w * 0.7f, dp(c, 56), 0xFFFFE9A8, 0xFFC9962E, 0xCCFFD27A);
                    // swirl accents
                    p.setStyle(Paint.Style.STROKE);
                    p.setColor(0x99E6C46A);
                    p.setStrokeWidth(dp(c, 1f));
                    float sy = h * 0.74f;
                    cv.drawArc(new RectF(cx - w * 0.36f, sy - dp(c, 8), cx - w * 0.1f, sy + dp(c, 8)), 0, 180, false, p);
                    cv.drawArc(new RectF(cx + w * 0.1f, sy - dp(c, 8), cx + w * 0.36f, sy + dp(c, 8)), 0, 180, false, p);
                    Paint cap = new Paint(Paint.ANTI_ALIAS_FLAG);
                    cap.setTextAlign(Paint.Align.CENTER);
                    cap.setTypeface(Data.typeface());
                    cap.setTextSize(dp(c, 13));
                    cap.setColor(0xFFBBB5DD);
                    cv.drawText("القائمة الجانبية", cx, h * 0.92f, cap);
                    break;
                }
                case 3: {
                    // gold medallion with arabesque, ink title
                    float rad = Math.min(w * 0.3f, dp(c, 72)), my = h * 0.46f;
                    p.setStyle(Paint.Style.FILL);
                    p.setShader(new RadialGradient(cx - rad * 0.3f, my - rad * 0.3f, rad * 1.3f, 0xFFF0D27A, 0xFFB98A28, Shader.TileMode.CLAMP));
                    cv.drawCircle(cx, my, rad, p);
                    p.setShader(null);
                    p.setStyle(Paint.Style.STROKE);
                    p.setColor(0xFF6A4A12);
                    p.setStrokeWidth(dp(c, 1.4f));
                    cv.drawCircle(cx, my, rad - dp(c, 3), p);
                    p.setStrokeWidth(dp(c, 0.8f));
                    cv.drawCircle(cx, my, rad - dp(c, 9), p);
                    p.setColor(0x886A4A12);
                    for (int i = 0; i < 12; i++) {
                        double a = Math.PI * i / 6;
                        float x1 = cx + (float) Math.cos(a) * (rad - dp(c, 9)), y1 = my + (float) Math.sin(a) * (rad - dp(c, 9));
                        float x2 = cx + (float) Math.cos(a + Math.PI / 12) * (rad - dp(c, 3)), y2 = my + (float) Math.sin(a + Math.PI / 12) * (rad - dp(c, 3));
                        cv.drawLine(x1, y1, x2, y2, p);
                    }
                    // teal and blue petals around the medallion
                    p.setStyle(Paint.Style.FILL);
                    for (int i = 0; i < 8; i++) {
                        double a = Math.PI * i / 4;
                        p.setColor(i % 2 == 0 ? 0xFF1F6F73 : 0xFF2F5F9A);
                        cv.drawCircle(cx + (float) Math.cos(a) * (rad + dp(c, 6)), my + (float) Math.sin(a) * (rad + dp(c, 6)), dp(c, 4), p);
                    }
                    titleText(cv, cx, my + dp(c, 12), rad * 1.45f, dp(c, 40), 0xFF3A2410, 0xFF2B1B10, 0);
                    divider(cv, cx, h * 0.93f, w * 0.38f, 0xFFA67C1E, false);
                    break;
                }
                case 4: {
                    // thin gold pointed arch, gold-foil title, divider with octagrams
                    Path a1 = arch(w * 0.06f, w * 0.94f, dp(c, 6), h * 0.5f, h * 0.84f);
                    p.setColor(0xFFC9A456);
                    p.setStrokeWidth(dp(c, 1.6f));
                    cv.drawPath(a1, p);
                    Path a2 = arch(w * 0.06f + dp(c, 5), w * 0.94f - dp(c, 5), dp(c, 12), h * 0.5f, h * 0.84f);
                    p.setStrokeWidth(dp(c, 0.7f));
                    p.setColor(0x99C9A456);
                    cv.drawPath(a2, p);
                    titleText(cv, cx, h * 0.62f, w * 0.62f, dp(c, 52), 0xFFE9CF7F, 0xFFA57D2F, 0x55A57D2F);
                    divider(cv, cx, h * 0.92f, w * 0.44f, 0xFFC9A456, true);
                    break;
                }
                default: {
                    // carved wooden arch, two brass lanterns, embossed gold title
                    Path a = arch(w * 0.12f, w * 0.88f, dp(c, 8), h * 0.52f, h * 0.9f);
                    p.setStyle(Paint.Style.STROKE);
                    p.setStrokeWidth(dp(c, 12));
                    p.setShader(new LinearGradient(0, 0, 0, h, 0xFF9A6A40, 0xFF6B4226, Shader.TileMode.CLAMP));
                    cv.drawPath(a, p);
                    p.setShader(null);
                    p.setStrokeWidth(dp(c, 1));
                    p.setColor(0xAAF1E1BC);
                    Path a3 = arch(w * 0.12f, w * 0.88f, dp(c, 8), h * 0.52f, h * 0.9f);
                    cv.drawPath(a3, p);
                    // carved lace: little holes along the arch
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(0x88F1E1BC);
                    android.graphics.PathMeasure pm = new android.graphics.PathMeasure(a, false);
                    float[] pos = new float[2];
                    for (float d = dp(c, 8); d < pm.getLength(); d += dp(c, 11)) {
                        pm.getPosTan(d, pos, null);
                        cv.drawCircle(pos[0], pos[1], dp(c, 1.6f), p);
                    }
                    // lanterns
                    float[] lx = {w * 0.07f, w * 0.93f};
                    for (float x : lx) {
                        p.setColor(0xFFB08A3C);
                        cv.drawRect(x - dp(c, 0.6f), 0, x + dp(c, 0.6f), h * 0.26f, p);
                        Path body = new Path();
                        float ty = h * 0.26f;
                        body.moveTo(x - dp(c, 4), ty);
                        body.lineTo(x + dp(c, 4), ty);
                        body.lineTo(x + dp(c, 9), ty + dp(c, 12));
                        body.lineTo(x + dp(c, 6), ty + dp(c, 30));
                        body.lineTo(x - dp(c, 6), ty + dp(c, 30));
                        body.lineTo(x - dp(c, 9), ty + dp(c, 12));
                        body.close();
                        p.setShader(new LinearGradient(x - dp(c, 9), 0, x + dp(c, 9), 0, 0xFF8A6420, 0xFFE8C35E, Shader.TileMode.CLAMP));
                        cv.drawPath(body, p);
                        p.setShader(new RadialGradient(x, ty + dp(c, 16), dp(c, 12), 0xFFFFF1B8, 0x00FFD98A, Shader.TileMode.CLAMP));
                        cv.drawCircle(x, ty + dp(c, 16), dp(c, 12), p);
                        p.setShader(null);
                    }
                    titleText(cv, cx, h * 0.7f, w * 0.5f, dp(c, 46), 0xFFFFE08A, 0xFFB5862A, 0xAA4A2A10);
                    p.setStyle(Paint.Style.FILL);
                    Paint cap = new Paint(Paint.ANTI_ALIAS_FLAG);
                    cap.setTextAlign(Paint.Align.CENTER);
                    cap.setTypeface(Data.typeface());
                    cap.setTextSize(dp(c, 13));
                    cap.setColor(0xFF5A3A20);
                    cv.drawText("القائمة الجانبية", cx, h * 0.97f, cap);
                    break;
                }
            }
        }
    }
}
