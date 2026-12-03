package com.fathyoman.awrad;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Decorative vector header: a gold pointed-arch outline over a dark mosque
 *  skyline silhouette. Pure code drawing - no bitmap assets. */
public class ArchHeaderView extends View {

    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG);

    public ArchHeaderView(Context c) {
        super(c);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeWidth(Ui.dp(c, 2));
        stroke.setColor(Ui.GOLD);
        glow.setStyle(Paint.Style.STROKE);
        glow.setStrokeWidth(Ui.dp(c, 5));
        glow.setColor(0x33E0B84A);
        fill.setStyle(Paint.Style.FILL);
        fill.setColor(0xE60A2E3B);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        if (w == 0 || h == 0) {
            return;
        }
        float base = h * 0.92f;

        // Skyline silhouette along the bottom.
        Path sky = new Path();
        sky.moveTo(0, base);
        float x = 0;
        float u = w / 20f; // one skyline unit
        // small dome, minaret, big dome, minaret, small dome (symmetric-ish)
        x = dome(sky, x, base, u * 1.6f, u * 0.9f);
        x = minaret(sky, x, base, u * 0.45f, u * 3.2f);
        x = dome(sky, x, base, u * 2.6f, u * 1.7f);
        x = minaret(sky, x, base, u * 0.45f, u * 4.2f);
        x = dome(sky, x, base, u * 3.4f, u * 2.3f);
        x = minaret(sky, x, base, u * 0.45f, u * 4.2f);
        x = dome(sky, x, base, u * 2.6f, u * 1.7f);
        x = minaret(sky, x, base, u * 0.45f, u * 3.2f);
        dome(sky, x, base, u * 1.6f, u * 0.9f);
        sky.lineTo(w, base);
        sky.lineTo(w, h);
        sky.lineTo(0, h);
        sky.close();
        canvas.drawPath(sky, fill);

        // Pointed arch: two mirrored curves meeting at the apex.
        float apexY = h * 0.06f;
        float spring = h * 0.55f; // where the curve leaves the vertical
        Path arch = new Path();
        arch.moveTo(w * 0.06f, h);
        arch.lineTo(w * 0.06f, spring);
        arch.quadTo(w * 0.10f, apexY + (spring - apexY) * 0.30f, w * 0.5f, apexY);
        arch.quadTo(w * 0.90f, apexY + (spring - apexY) * 0.30f, w * 0.94f, spring);
        arch.lineTo(w * 0.94f, h);
        canvas.drawPath(arch, glow);
        canvas.drawPath(arch, stroke);
    }

    private float dome(Path p, float x, float base, float width, float height) {
        RectF r = new RectF(x, base - height, x + width, base + height);
        p.addArc(r, 180, 180);
        return x + width;
    }

    private float minaret(Path p, float x, float base, float width, float height) {
        p.addRect(x, base - height, x + width, base, Path.Direction.CW);
        RectF cap = new RectF(x - width * 0.25f, base - height - width * 0.8f,
                x + width * 1.25f, base - height + width * 0.8f);
        p.addArc(cap, 180, 180);
        return x + width;
    }
}
