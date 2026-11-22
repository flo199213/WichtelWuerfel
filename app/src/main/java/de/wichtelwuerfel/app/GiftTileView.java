package de.wichtelwuerfel.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Geschenk-Kachel: Farbfläche mit großer Nummer in der Mitte.
 * Passt sich an jede Größe an (quadratisch oder rechteckig).
 * Sonderfall {@link #NO_GIFT}: Kachel "Kein Geschenk" zum Würfeln ohne Geschenk.
 */
public class GiftTileView extends View {

    /** Pseudo-ID der Kachel "Kein Geschenk vor mir". */
    public static final int NO_GIFT = 0;

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final RectF pill = new RectF();
    private final Path path = new Path();

    private int colorId = 1;
    private boolean unwrapped;
    private boolean showName = true;
    private boolean selected;
    private boolean pool;
    private boolean glow;

    public GiftTileView(Context c) {
        this(c, null);
    }

    public GiftTileView(Context c, AttributeSet a) {
        super(c, a);
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Ui.display(c));
        small.setTextAlign(Paint.Align.CENTER);
        small.setTypeface(Ui.bodyBold(c));
        setLayerType(LAYER_TYPE_SOFTWARE, null); // für weiche Schatten (setShadowLayer)
    }

    public void set(int colorId, boolean unwrapped) {
        this.colorId = colorId;
        this.unwrapped = unwrapped;
        setContentDescription(colorId == NO_GIFT ? "Kein Geschenk vor mir"
                : "Geschenk Nummer " + colorId + (unwrapped ? ", ausgepackt" : ""));
        invalidate();
    }

    public int getColorId() {
        return colorId;
    }

    public void setShowName(boolean show) {
        showName = show;
        invalidate();
    }

    /** Markiert die Kachel als "liegt noch im Pool". */
    public void setPool(boolean p) {
        pool = p;
        invalidate();
    }

    /** Gold leuchtende Hervorhebung (Geschenk, das laut Spielverlauf vor dem Spieler liegt). */
    public void setGlow(boolean g) {
        glow = g;
        invalidate();
    }

    public void setMarked(boolean m) {
        selected = m;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        if (MeasureSpec.getMode(h) == MeasureSpec.EXACTLY) {
            setMeasuredDimension(width, MeasureSpec.getSize(h));
        } else {
            setMeasuredDimension(width, width); // z. B. im GridView: quadratisch
        }
    }

    private static void centerText(Canvas c, String s, float cx, float cy, Paint p) {
        Paint.FontMetrics fm = p.getFontMetrics();
        c.drawText(s, cx, cy - (fm.ascent + fm.descent) / 2f, p);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        float m = Math.min(w, h);
        float pad = m * 0.06f;
        float r = m * 0.18f;
        rect.set(pad, pad, w - pad, h - pad);
        float cx = w / 2f;

        if (glow) drawGlow(c, m, r);

        if (colorId == NO_GIFT) {
            drawNoGift(c, m, r, cx, h);
            return;
        }

        GiftColors.GiftColor gc = GiftColors.byId(colorId);
        float lum = GiftColors.luminance(gc.argb);

        fill.setColor(gc.argb);
        fill.setShadowLayer(m * 0.05f, 0, m * 0.025f, 0x33000000);
        c.drawRoundRect(rect, r, r, fill);
        fill.clearShadowLayer();

        // weicher Glanz oben
        c.save();
        path.reset();
        path.addRoundRect(rect, r, r, Path.Direction.CW);
        c.clipPath(path);
        fill.setColor(0x22FFFFFF);
        c.drawCircle(rect.left + rect.width() * 0.25f, rect.top, Math.max(rect.width(), rect.height()) * 0.45f, fill);
        c.restore();

        if (lum > 0.8f) {
            // sehr helle Farben: dezenter Rand im eigenen, abgedunkelten Farbton
            stroke.setStrokeWidth(Math.max(2f, m * 0.018f));
            stroke.setColor(GiftColors.darken(gc.argb, 0.82f));
            stroke.setPathEffect(null);
            c.drawRoundRect(rect, r, r, stroke);
        }

        // Nummer in einem Kreis in der Mitte
        boolean nameFits = showName && h > m * 0.75f;
        float cy = nameFits ? h / 2f - m * 0.06f : h / 2f;
        float dr = m * 0.24f;
        disc.setColor(gc.textColor() == 0xFFFFFFFF ? 0x33FFFFFF : 0x55FFFFFF);
        c.drawCircle(cx, cy, dr, disc);
        text.setColor(gc.textColor());
        text.setTextSize(m * 0.28f);
        centerText(c, String.valueOf(gc.id), cx, cy, text);

        if (nameFits) {
            small.setColor(gc.textColor());
            small.setTextSize(m * 0.105f);
            c.drawText(gc.name, cx, rect.bottom - m * 0.07f, small);
        }

        if (pool) {
            // "Pool"-Schild oben mittig, mit Abstand zum Rand
            small.setTextSize(m * 0.085f);
            float tw = small.measureText("Pool");
            float bh = m * 0.13f, bw = tw + m * 0.12f;
            float top = rect.top + m * 0.07f;
            pill.set(cx - bw / 2f, top, cx + bw / 2f, top + bh);
            badge.setColor(0xF2FFFFFF);
            c.drawRoundRect(pill, bh / 2f, bh / 2f, badge);
            small.setColor(0xFF4B30D9);
            centerText(c, "Pool", pill.centerX(), pill.centerY(), small);
        }

        if (unwrapped) {
            // Häkchen-Badge oben rechts (innerhalb der Kachel)
            float br = m * 0.12f;
            float bx = rect.right - br - m * 0.05f, by = rect.top + br + m * 0.05f;
            badge.setColor(0xFFFFFFFF);
            badge.setShadowLayer(m * 0.03f, 0, m * 0.01f, 0x44000000);
            c.drawCircle(bx, by, br, badge);
            badge.clearShadowLayer();
            stroke.setColor(0xFF22BFAF);
            stroke.setStrokeWidth(m * 0.035f);
            stroke.setPathEffect(null);
            path.reset();
            path.moveTo(bx - br * 0.45f, by + br * 0.02f);
            path.lineTo(bx - br * 0.1f, by + br * 0.38f);
            path.lineTo(bx + br * 0.5f, by - br * 0.35f);
            c.drawPath(path, stroke);
        }

        if (glow) {
            // innerer Goldrand, damit die Hervorhebung auch auf gelben Kacheln sichtbar ist
            stroke.setColor(0xFFFFE07A);
            stroke.setStrokeWidth(m * 0.02f);
            stroke.setPathEffect(null);
            RectF in = new RectF(rect);
            in.inset(m * 0.015f, m * 0.015f);
            c.drawRoundRect(in, r * 0.92f, r * 0.92f, stroke);
        }

        if (selected) drawSelection(c, m, r, pad);
    }

    /** Leuchtender Goldrand mit weichem Schein um die Kachel. */
    private void drawGlow(Canvas c, float m, float r) {
        badge.setColor(0xFFFFC53D);
        badge.setShadowLayer(m * 0.09f, 0, 0, 0xEEFFB300);
        float o = m * 0.035f;
        RectF g = new RectF(rect.left - o, rect.top - o, rect.right + o, rect.bottom + o);
        c.drawRoundRect(g, r + o, r + o, badge);
        badge.clearShadowLayer();
    }

    private void drawSelection(Canvas c, float m, float r, float pad) {
        stroke.setColor(0xFF6A4CFF);
        stroke.setStrokeWidth(m * 0.045f);
        stroke.setPathEffect(null);
        rect.inset(-pad * 0.45f, -pad * 0.45f);
        c.drawRoundRect(rect, r * 1.15f, r * 1.15f, stroke);
    }

    /** Kachel "Kein Geschenk": gestrichelter Rahmen, Fragezeichen. */
    private void drawNoGift(Canvas c, float m, float r, float cx, float h) {
        fill.setColor(0xFFF3EEFF);
        c.drawRoundRect(rect, r, r, fill);
        stroke.setColor(0xFF6A4CFF);
        stroke.setStrokeWidth(Math.max(3f, m * 0.025f));
        stroke.setPathEffect(new DashPathEffect(new float[]{m * 0.06f, m * 0.045f}, 0));
        c.drawRoundRect(rect, r, r, stroke);
        stroke.setPathEffect(null);
        if (glow) {
            stroke.setColor(0xFFFFB300);
            stroke.setStrokeWidth(m * 0.02f);
            c.drawRoundRect(rect, r, r, stroke);
        }

        boolean label = h > m * 0.75f || h >= getWidth();
        float cy = label ? h / 2f - m * 0.07f : h / 2f;
        text.setColor(0xFF6A4CFF);
        text.setTextSize(m * 0.34f);
        centerText(c, "?", cx, cy, text);
        if (label) {
            small.setColor(0xFF4B30D9);
            small.setTextSize(m * 0.095f);
            c.drawText("Kein Geschenk", cx, rect.bottom - m * 0.08f, small);
        }
    }
}
