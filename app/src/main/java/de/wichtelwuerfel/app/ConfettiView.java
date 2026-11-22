package de.wichtelwuerfel.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/** Leichter Konfetti-Regen für das Spielende. */
public class ConfettiView extends View {

    private static final int N = 70;
    private static final int[] COLORS = {0xFFFF7657, 0xFF22BFAF, 0xFF6A4CFF, 0xFFFFC53D, 0xFFFF5FA2, 0xFF4DA3FF};
    private final float[] x = new float[N], y = new float[N], vy = new float[N], rot = new float[N], vr = new float[N], size = new float[N];
    private final int[] col = new int[N];
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private boolean init;
    private long last;

    public ConfettiView(Context c) {
        this(c, null);
    }

    public ConfettiView(Context c, AttributeSet a) {
        super(c, a);
    }

    private void spawn(int i, boolean anywhere) {
        float w = getWidth(), h = getHeight();
        x[i] = rnd.nextFloat() * w;
        y[i] = anywhere ? rnd.nextFloat() * h : -rnd.nextFloat() * h * 0.2f;
        vy[i] = h * (0.12f + rnd.nextFloat() * 0.18f);
        rot[i] = rnd.nextFloat() * 360;
        vr[i] = (rnd.nextFloat() - 0.5f) * 360;
        size[i] = Math.max(w, h) * (0.008f + rnd.nextFloat() * 0.01f);
        col[i] = COLORS[rnd.nextInt(COLORS.length)];
    }

    @Override
    protected void onDraw(Canvas c) {
        if (getWidth() == 0) return;
        long now = System.nanoTime();
        if (!init) {
            for (int i = 0; i < N; i++) spawn(i, true);
            init = true;
            last = now;
        }
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        for (int i = 0; i < N; i++) {
            y[i] += vy[i] * dt;
            rot[i] += vr[i] * dt;
            if (y[i] > getHeight() + size[i] * 2) spawn(i, false);
            p.setColor(col[i]);
            c.save();
            c.translate(x[i], y[i]);
            c.rotate(rot[i]);
            c.drawRect(-size[i], -size[i] * 0.5f, size[i], size[i] * 0.5f, p);
            c.restore();
        }
        postInvalidateOnAnimation();
    }
}
