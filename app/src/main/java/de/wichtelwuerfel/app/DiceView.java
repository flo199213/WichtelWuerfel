package de.wichtelwuerfel.app;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.Random;

/** Gezeichneter Würfel mit kurzer Roll-Animation. */
public class DiceView extends View {

    private final Paint body = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pip = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Random rnd = new Random();
    private int face = 6;
    private ValueAnimator anim;

    public DiceView(Context c) {
        this(c, null);
    }

    public DiceView(Context c, AttributeSet a) {
        super(c, a);
        body.setColor(0xFFFFFFFF);
        pip.setColor(0xFF6A4CFF);
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    public void setFace(int f) {
        face = f;
        invalidate();
    }

    public void setPipColor(int color) {
        pip.setColor(color);
        invalidate();
    }

    /** Rollt sichtbar und landet auf {@code result}. */
    public void roll(final int result, final Runnable onDone) {
        if (anim != null) anim.cancel();
        anim = ValueAnimator.ofFloat(0f, 1f);
        anim.setDuration(1100);
        anim.setInterpolator(new DecelerateInterpolator(1.6f));
        anim.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            int lastStep = -1;

            @Override
            public void onAnimationUpdate(ValueAnimator a) {
                float t = (Float) a.getAnimatedValue();
                setRotation((1 - t) * 720f);
                float sc = 0.75f + 0.25f * t + (float) Math.sin(t * Math.PI) * 0.15f;
                setScaleX(sc);
                setScaleY(sc);
                int step = (int) (t * 12);
                if (step != lastStep) {
                    lastStep = step;
                    if (step >= 9) {
                        // letzte Phase: das Ergebnis steht fest und wechselt nicht mehr
                        setFace(result);
                    } else {
                        int f;
                        do {
                            f = 1 + rnd.nextInt(6);
                        } while (f == face || f == result && step >= 7);
                        setFace(f);
                    }
                }
            }
        });
        anim.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator a) {
                setRotation(0);
                setScaleX(1);
                setScaleY(1);
                if (face != result) setFace(result);
                if (onDone != null) onDone.run();
            }
        });
        anim.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (anim != null) {
            anim.removeAllListeners();
            anim.cancel();
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        float s = Math.min(getWidth(), getHeight());
        float ox = (getWidth() - s) / 2f, oy = (getHeight() - s) / 2f;
        float pad = s * 0.1f;
        rect.set(ox + pad, oy + pad, ox + s - pad, oy + s - pad);
        body.setShadowLayer(s * 0.06f, 0, s * 0.03f, 0x40000000);
        c.drawRoundRect(rect, s * 0.18f, s * 0.18f, body);
        body.clearShadowLayer();

        float w = rect.width();
        float pr = w * 0.09f;
        float l = rect.left + w * 0.25f, m = rect.centerX(), r = rect.left + w * 0.75f;
        float t = rect.top + w * 0.25f, mid = rect.centerY(), b = rect.top + w * 0.75f;
        switch (face) {
            case 1:
                c.drawCircle(m, mid, pr * 1.2f, pip);
                break;
            case 2:
                c.drawCircle(l, t, pr, pip);
                c.drawCircle(r, b, pr, pip);
                break;
            case 3:
                c.drawCircle(l, t, pr, pip);
                c.drawCircle(m, mid, pr, pip);
                c.drawCircle(r, b, pr, pip);
                break;
            case 4:
                c.drawCircle(l, t, pr, pip);
                c.drawCircle(r, t, pr, pip);
                c.drawCircle(l, b, pr, pip);
                c.drawCircle(r, b, pr, pip);
                break;
            case 5:
                c.drawCircle(l, t, pr, pip);
                c.drawCircle(r, t, pr, pip);
                c.drawCircle(m, mid, pr, pip);
                c.drawCircle(l, b, pr, pip);
                c.drawCircle(r, b, pr, pip);
                break;
            default:
                c.drawCircle(l, t, pr, pip);
                c.drawCircle(r, t, pr, pip);
                c.drawCircle(l, mid, pr, pip);
                c.drawCircle(r, mid, pr, pip);
                c.drawCircle(l, b, pr, pip);
                c.drawCircle(r, b, pr, pip);
                break;
        }
    }
}
