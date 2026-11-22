package de.wichtelwuerfel.app;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;

/** Farbverlauf mit geschwungener Unterkante – für die Kopfbereiche der Seiten. */
public class WaveDrawable extends Drawable {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint bubble = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int c1, c2;
    private final float waveHeight;

    public WaveDrawable(int c1, int c2, float waveHeightPx) {
        this.c1 = c1;
        this.c2 = c2;
        this.waveHeight = waveHeightPx;
        bubble.setColor(0x1FFFFFFF);
    }

    @Override
    protected void onBoundsChange(Rect b) {
        super.onBoundsChange(b);
        paint.setShader(new LinearGradient(b.left, b.top, b.right, b.bottom, c1, c2, Shader.TileMode.CLAMP));
        float w = b.width(), h = b.height(), wh = Math.min(waveHeight, h * 0.4f);
        path.reset();
        path.moveTo(b.left, b.top);
        path.lineTo(b.right, b.top);
        path.lineTo(b.right, b.bottom - wh * 1.0f);
        path.cubicTo(b.left + w * 0.72f, b.bottom + wh * 0.15f,
                b.left + w * 0.45f, b.bottom - wh * 1.6f,
                b.left + w * 0.2f, b.bottom - wh * 0.45f);
        path.quadTo(b.left + w * 0.08f, b.bottom, b.left, b.bottom - wh * 0.2f);
        path.close();
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        c.drawPath(path, paint);
        c.save();
        c.clipPath(path);
        float w = b.width(), h = b.height();
        c.drawCircle(b.left + w * 0.9f, b.top + h * 0.1f, h * 0.45f, bubble);
        c.drawCircle(b.left + w * 0.06f, b.top + h * 0.75f, h * 0.22f, bubble);
        c.restore();
    }

    @Override
    public void setAlpha(int alpha) {
        paint.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        paint.setColorFilter(cf);
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
