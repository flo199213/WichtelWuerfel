package de.wichtelwuerfel.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

import java.util.Random;

/**
 * Zeichnet aus einem Zufalls-Seed ein lustiges, einzigartiges Monster-Gesicht.
 * Komplett prozedural – keine Bilddateien nötig.
 */
public class AvatarView extends View {

    private static final int[] BG = {0xFFFFE3D6, 0xFFE3F7F3, 0xFFEDE7FF, 0xFFFFF2C7, 0xFFE0F0FF, 0xFFFFE0EE};
    private static final int[] BODY = {0xFFFF7657, 0xFF22BFAF, 0xFF6A4CFF, 0xFFFFC53D, 0xFF4DA3FF, 0xFFFF5FA2,
            0xFF8BD450, 0xFFB57CFF, 0xFFFF9F43, 0xFF2EC4D6};

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();
    private long seed = 1;

    public AvatarView(Context c) {
        this(c, null);
    }

    public AvatarView(Context c, AttributeSet a) {
        super(c, a);
    }

    public void setSeed(long seed) {
        this.seed = seed;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        c.save();
        c.translate((getWidth() - s) / 2f, (getHeight() - s) / 2f);
        draw(c, s, seed, p, path, r);
        c.restore();
    }

    /** Statisch, damit das Gesicht auch in anderen Views gezeichnet werden kann. */
    static void draw(Canvas c, float s, long seed, Paint p, Path path, RectF r) {
        Random rnd = new Random(seed * 31 + 7);
        int bg = BG[rnd.nextInt(BG.length)];
        int body = BODY[rnd.nextInt(BODY.length)];
        int shape = rnd.nextInt(3);
        int eyes = 1 + rnd.nextInt(3);
        int mouth = rnd.nextInt(4);
        int extra = rnd.nextInt(4);
        boolean cheeks = rnd.nextBoolean();

        p.setStyle(Paint.Style.FILL);
        p.setColor(bg);
        c.drawCircle(s / 2, s / 2, s / 2, p);

        float cx = s / 2, cy = s * 0.56f, bw = s * 0.34f, bh = s * 0.33f;

        // Extras hinter dem Körper
        p.setColor(darken(body, 0.85f));
        if (extra == 0) { // Hörnchen
            path.reset();
            path.moveTo(cx - bw * 0.8f, cy - bh * 0.5f);
            path.lineTo(cx - bw * 0.95f, cy - bh * 1.35f);
            path.lineTo(cx - bw * 0.35f, cy - bh * 0.8f);
            path.close();
            path.moveTo(cx + bw * 0.8f, cy - bh * 0.5f);
            path.lineTo(cx + bw * 0.95f, cy - bh * 1.35f);
            path.lineTo(cx + bw * 0.35f, cy - bh * 0.8f);
            path.close();
            c.drawPath(path, p);
        } else if (extra == 1) { // Antenne
            p.setStrokeWidth(s * 0.035f);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(cx, cy - bh * 0.8f, cx + bw * 0.2f, cy - bh * 1.45f, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0xFFFFC53D);
            c.drawCircle(cx + bw * 0.2f, cy - bh * 1.45f, s * 0.05f, p);
        } else if (extra == 2) { // runde Ohren
            c.drawCircle(cx - bw * 0.85f, cy - bh * 0.75f, s * 0.11f, p);
            c.drawCircle(cx + bw * 0.85f, cy - bh * 0.75f, s * 0.11f, p);
        } else { // Haarbüschel
            path.reset();
            for (int i = -2; i <= 2; i++) {
                float x = cx + i * bw * 0.25f;
                path.moveTo(x - bw * 0.14f, cy - bh * 0.8f);
                path.lineTo(x + i * bw * 0.06f, cy - bh * (1.25f + (i == 0 ? 0.15f : 0)));
                path.lineTo(x + bw * 0.14f, cy - bh * 0.8f);
                path.close();
            }
            c.drawPath(path, p);
        }

        // Körper
        p.setStyle(Paint.Style.FILL);
        p.setColor(body);
        if (shape == 0) {
            c.drawCircle(cx, cy, bw * 1.02f, p);
        } else if (shape == 1) {
            r.set(cx - bw, cy - bh, cx + bw, cy + bh * 1.05f);
            c.drawRoundRect(r, bw * 0.55f, bw * 0.55f, p);
        } else {
            path.reset();
            path.moveTo(cx - bw, cy + bh);
            path.quadTo(cx - bw * 1.15f, cy - bh * 1.15f, cx, cy - bh * 1.05f);
            path.quadTo(cx + bw * 1.15f, cy - bh * 1.15f, cx + bw, cy + bh);
            path.close();
            c.drawPath(path, p);
        }
        // Bauch-Highlight
        p.setColor(0x33FFFFFF);
        c.drawCircle(cx - bw * 0.35f, cy - bh * 0.45f, bw * 0.28f, p);

        // Augen
        float eyeY = cy - bh * 0.18f;
        float er = s * (eyes == 1 ? 0.12f : 0.085f);
        float[] xs;
        if (eyes == 1) xs = new float[]{cx};
        else if (eyes == 2) xs = new float[]{cx - bw * 0.42f, cx + bw * 0.42f};
        else xs = new float[]{cx - bw * 0.55f, cx, cx + bw * 0.55f};
        float look = (rnd.nextFloat() - 0.5f) * er * 0.6f;
        for (int i = 0; i < xs.length; i++) {
            float ey = eyeY - (eyes == 3 && i == 1 ? bh * 0.2f : 0);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(xs[i], ey, er, p);
            p.setColor(0xFF2B2540);
            c.drawCircle(xs[i] + look, ey + er * 0.1f, er * 0.5f, p);
            p.setColor(0xFFFFFFFF);
            c.drawCircle(xs[i] + look + er * 0.18f, ey - er * 0.12f, er * 0.16f, p);
        }

        // Mund
        float my = cy + bh * 0.45f;
        p.setColor(0xFF2B2540);
        if (mouth == 0) { // breites Grinsen
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.03f);
            p.setStrokeCap(Paint.Cap.ROUND);
            r.set(cx - bw * 0.4f, my - bh * 0.35f, cx + bw * 0.4f, my + bh * 0.2f);
            c.drawArc(r, 20, 140, false, p);
            p.setStyle(Paint.Style.FILL);
        } else if (mouth == 1) { // offener Mund mit Zunge
            r.set(cx - bw * 0.3f, my - bh * 0.15f, cx + bw * 0.3f, my + bh * 0.35f);
            c.drawArc(r, 0, 180, true, p);
            p.setColor(0xFFFF8FA3);
            r.set(cx - bw * 0.15f, my + bh * 0.08f, cx + bw * 0.15f, my + bh * 0.34f);
            c.drawOval(r, p);
        } else if (mouth == 2) { // Zähnchen
            r.set(cx - bw * 0.38f, my - bh * 0.12f, cx + bw * 0.38f, my + bh * 0.25f);
            c.drawRoundRect(r, bh * 0.15f, bh * 0.15f, p);
            p.setColor(0xFFFFFFFF);
            c.drawRect(cx - bw * 0.25f, my - bh * 0.12f, cx - bw * 0.05f, my + bh * 0.02f, p);
            c.drawRect(cx + bw * 0.05f, my - bh * 0.12f, cx + bw * 0.25f, my + bh * 0.02f, p);
        } else { // "o"-Mund
            c.drawCircle(cx, my + bh * 0.05f, bw * 0.13f, p);
        }

        if (cheeks) {
            p.setColor(0x55FF5F7E);
            c.drawCircle(cx - bw * 0.68f, my - bh * 0.1f, s * 0.045f, p);
            c.drawCircle(cx + bw * 0.68f, my - bh * 0.1f, s * 0.045f, p);
        }
    }

    private static int darken(int color, float f) {
        int a = color >>> 24;
        int rr = (int) (((color >> 16) & 0xFF) * f);
        int gg = (int) (((color >> 8) & 0xFF) * f);
        int bb = (int) ((color & 0xFF) * f);
        return (a << 24) | (rr << 16) | (gg << 8) | bb;
    }
}
