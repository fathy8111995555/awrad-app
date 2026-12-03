package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.CornerPathEffect;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** The rail's primary button (Fathy 54880629): a gold-edged cut-corner octagon with a soft glow.
 *  Colours come from the active skin tokens; the supervisor variant is red but has the same size and shape. */
final class StarBtn extends Drawable {
    static final int SIZE_DP = 70;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), ring = new Paint(Paint.ANTI_ALIAS_FLAG),
            glow = new Paint(Paint.ANTI_ALIAS_FLAG), inner = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path(), path2 = new Path();
    private final int fillTop, fillBot, edge, glowCol;
    private final float d;
    private boolean laidOut;

    StarBtn(Context c, boolean admin) {
        d = c.getResources().getDisplayMetrics().density;
        int ac = 0xFFE8CF93, f = 0xEE0B3D3A, gl = 0x55E8CF93;
        try {
            Skin.T t = Skin.tok(Skin.current());
            if (t != null && t.rich > 0) {
                ac = t.accent | 0xFF000000;
                f = t.dark ? (t.s1 | 0xEE000000) & 0xFFFFFFFF : dark(ac, .30f);
                if (t.dark) f = (f & 0x00FFFFFF) | 0xEE000000;
                if (!t.dark) ac = lighten(ac, .55f);
                gl = (ac & 0x00FFFFFF) | 0x66000000;
            }
        } catch (Throwable ignored) { }
        if (admin) { f = 0xEE6B3034; gl = 0x66E86B6B; }
        edge = ac;
        glowCol = gl;
        fillTop = lighten(f | 0xFF000000, .12f) & 0x00FFFFFF | (f & 0xFF000000);
        fillBot = f;
    }

    static int dark(int c, float k) {
        return 0xFF000000 | (Math.round(((c >> 16) & 255) * k) << 16) | (Math.round(((c >> 8) & 255) * k) << 8) | Math.round((c & 255) * k);
    }

    static int lighten(int c, float k) {
        int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
        return 0xFF000000 | (Math.round(r + (255 - r) * k) << 16) | (Math.round(g + (255 - g) * k) << 8) | Math.round(b + (255 - b) * k);
    }

    private static void octagon(Path p, float l, float t, float r, float b, float cut) {
        p.reset();
        p.moveTo(l + cut, t); p.lineTo(r - cut, t); p.lineTo(r, t + cut); p.lineTo(r, b - cut);
        p.lineTo(r - cut, b); p.lineTo(l + cut, b); p.lineTo(l, b - cut); p.lineTo(l, t + cut); p.close();
    }

    @Override public void draw(Canvas c) {
        Rect b = getBounds();
        float pad = 5 * d, l = b.left + pad, t = b.top + pad, r = b.right - pad, bt = b.bottom - pad;
        float cut = (r - l) * .27f;
        octagon(path, l, t, r, bt, cut);
        glow.setStyle(Paint.Style.STROKE); glow.setColor(glowCol);
        glow.setPathEffect(new CornerPathEffect(7 * d));
        for (int i = 3; i >= 1; i--) {
            glow.setStrokeWidth((2.5f + i * 2.2f) * d);
            glow.setAlpha(Math.max(10, (glowCol >>> 24) / (i + 1)));
            c.drawPath(path, glow);
        }
        fill.setStyle(Paint.Style.FILL);
        fill.setPathEffect(new CornerPathEffect(7 * d));
        fill.setShader(new LinearGradient(0, t, 0, bt, fillTop, fillBot, Shader.TileMode.CLAMP));
        c.drawPath(path, fill);
        ring.setStyle(Paint.Style.STROKE); ring.setColor(edge); ring.setStrokeWidth(2.6f * d);
        ring.setPathEffect(new CornerPathEffect(7 * d));
        c.drawPath(path, ring);
        octagon(path2, l + 5 * d, t + 5 * d, r - 5 * d, bt - 5 * d, cut * .8f);
        inner.setStyle(Paint.Style.STROKE); inner.setColor((edge & 0x00FFFFFF) | 0x77000000); inner.setStrokeWidth(.9f * d);
        inner.setPathEffect(new CornerPathEffect(5 * d));
        c.drawPath(path2, inner);
    }

    /** Star/lock icon colour that reads on this button. */
    int iconColor() { return edge; }

    @Override public void setAlpha(int a) { }
    @Override public void setColorFilter(ColorFilter f) { }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
}
