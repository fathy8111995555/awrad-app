package com.fathyoman.awrad;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Date card background of the right drawer, drawn in code: green gradient, gold hairline, circle/line geometry in the corner. */
public final class DrawerArt extends Drawable {
    private final float r;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    DrawerArt(float radiusPx) {
        r = radiusPx;
    }

    @Override
    public void draw(Canvas cv) {
        RectF b = new RectF(getBounds());
        float w = b.width(), h = b.height();
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom,
                new int[]{Skin.c(0xFF1F7B5B), Skin.c(0xFF135340), Skin.c(0xFF0A3327)}, new float[]{0, 0.5f, 1}, Shader.TileMode.CLAMP));
        cv.drawRoundRect(b, r, r, p);
        p.setShader(null);
        cv.save();
        android.graphics.Path clip = new android.graphics.Path();
        clip.addRoundRect(b, r, r, android.graphics.Path.Direction.CW);
        cv.clipPath(clip);
        p.setStyle(Paint.Style.STROKE);
        p.setColor(Skin.c(0x30E9CE86));
        p.setStrokeWidth(w / 360f * 1.2f);
        float cx = b.left + w * 0.17f, cy = b.top + h * 0.28f;
        for (int i = 1; i <= 4; i++) {
            cv.drawCircle(cx, cy, h * 0.17f * i, p);
        }
        cv.drawLine(cx - h * 0.8f, cy, cx + h * 0.8f, cy, p);
        cv.drawLine(cx, cy - h * 0.8f, cx, cy + h * 0.8f, p);
        cv.save();
        cv.rotate(45, cx, cy);
        cv.drawRect(cx - h * 0.34f, cy - h * 0.34f, cx + h * 0.34f, cy + h * 0.34f, p);
        cv.restore();
        // soft top sheen
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, b.top, 0, b.top + h * 0.5f, Skin.c(0x22FFFFFF), Skin.c(0x00FFFFFF), Shader.TileMode.CLAMP));
        cv.drawRect(b.left, b.top, b.right, b.top + h * 0.5f, p);
        p.setShader(null);
        cv.restore();
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(w / 360f * 1.4f);
        p.setColor(Skin.c(0x80E9CE86));
        RectF in = new RectF(b);
        in.inset(0.7f, 0.7f);
        cv.drawRoundRect(in, r, r, p);
    }

    @Override
    public void setAlpha(int a) {
    }

    @Override
    public void setColorFilter(ColorFilter f) {
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
