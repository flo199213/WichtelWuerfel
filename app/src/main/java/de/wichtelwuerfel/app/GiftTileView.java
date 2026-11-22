package de.wichtelwuerfel.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * Quadratische Geschenk-Kachel: Farbfläche mit großer Nummer in der Mitte.
 * Optional mit "ausgepackt"-Markierung und Farbname.
 */
public class GiftTileView extends View {

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint small = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint badge = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Path path = new Path();

    private int colorId = 1;
    private boolean unwrapped;
    private boolean showName = true;
    private boolean selected;
    private boolean pool;

    public GiftTileView(Context c) {
        this(c, null);
    }

    public GiftTileView(Context c, AttributeSet a) {
        super(c, a);
        stroke.setStyle(Paint.Style.STROKE);
        text.setTextAlign(Paint.Align.CENTER);
        text.setTypeface(Ui.display(c));
        small.setTextAlign(Paint.Align.CENTER);
        small.setTypeface(Ui.bodyBold(c));
        setLayerType(LAYER_TYPE_SOFTWARE, null); // für weiche Schatten (setShadowLayer)
    }

    public void set(int colorId, boolean unwrapped) {
        this.colorId = colorId;
        this.unwrapped = unwrapped;
        setContentDescription("Geschenk Nummer " + colorId + (unwrapped ? ", ausgepackt" : ""));
        invalidate();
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

    public void setMarked(boolean m) {
        selected = m;
        invalidate();
    }

    @Override
    protected void onMeasure(int w, int h) {
        int width = MeasureSpec.getSize(w);
        setMeasuredDimension(width, width);
    }

    @Override
    protected void onDraw(Canvas c) {
        GiftColors.GiftColor gc = GiftColors.byId(colorId);
        float w = getWidth(), h = getHeight();
        float pad = w * 0.07f;
        float r = w * 0.2f;
        rect.set(pad, pad, w - pad, h - pad);

        fill.setColor(gc.argb);
        fill.setShadowLayer(w * 0.05f, 0, w * 0.025f, 0x33000000);
        c.drawRoundRect(rect, r, r, fill);
        fill.clearShadowLayer();

        // weicher Glanz oben
        fill.setColor(0x22FFFFFF);
        path.reset();
        path.moveTo(rect.left, rect.top + r);
        path.quadTo(rect.left, rect.top, rect.left + r, rect.top);
        path.lineTo(rect.right - r, rect.top);
        path.quadTo(rect.right, rect.top, rect.right, rect.top + r);
        path.lineTo(rect.right, rect.top + rect.height() * 0.34f);
        path.quadTo(rect.centerX(), rect.top + rect.height() * 0.5f, rect.left, rect.top + rect.height() * 0.34f);
        path.close();
        c.drawPath(path, fill);

        if (GiftColors.isLight(gc.argb)) {
            stroke.setStrokeWidth(Math.max(2f, w * 0.015f));
            stroke.setColor(0x33000000);
            c.drawRoundRect(rect, r, r, stroke);
        }

        // Nummer in einem Kreis in der Mitte
        float cx = w / 2f, cy = showName ? h * 0.45f : h / 2f;
        float dr = w * 0.24f;
        disc.setColor(gc.textColor() == 0xFFFFFFFF ? 0x33FFFFFF : 0x55FFFFFF);
        c.drawCircle(cx, cy, dr, disc);
        text.setColor(gc.textColor());
        text.setTextSize(w * 0.28f);
        Paint.FontMetrics fm = text.getFontMetrics();
        c.drawText(String.valueOf(gc.id), cx, cy - (fm.ascent + fm.descent) / 2f, text);

        if (showName) {
            small.setColor(gc.textColor());
            small.setTextSize(w * 0.105f);
            c.drawText(gc.name, cx, h - pad - w * 0.08f, small);
        }

        if (unwrapped) {
            // Schleifen-Badge oben rechts: "offen"
            float br = w * 0.13f;
            float bx = rect.right - br * 0.55f, by = rect.top + br * 0.55f;
            badge.setColor(0xFFFFFFFF);
            badge.setShadowLayer(w * 0.03f, 0, w * 0.01f, 0x44000000);
            c.drawCircle(bx, by, br, badge);
            badge.clearShadowLayer();
            stroke.setColor(0xFF22BFAF);
            stroke.setStrokeWidth(w * 0.035f);
            stroke.setStrokeCap(Paint.Cap.ROUND);
            path.reset();
            path.moveTo(bx - br * 0.45f, by + br * 0.02f);
            path.lineTo(bx - br * 0.1f, by + br * 0.38f);
            path.lineTo(bx + br * 0.5f, by - br * 0.35f);
            c.drawPath(path, stroke);
        }

        if (pool) {
            // kleines "Pool"-Schild oben links
            small.setTextSize(w * 0.085f);
            float tw = small.measureText("Pool");
            float bh = w * 0.13f, bw = tw + w * 0.1f;
            float bx = rect.left + w * 0.04f, by = rect.top + w * 0.04f;
            RectF r2 = new RectF(bx, by, bx + bw, by + bh);
            badge.setColor(0xF2FFFFFF);
            c.drawRoundRect(r2, bh / 2f, bh / 2f, badge);
            small.setColor(0xFF4B30D9);
            Paint.FontMetrics fm2 = small.getFontMetrics();
            c.drawText("Pool", r2.centerX(), r2.centerY() - (fm2.ascent + fm2.descent) / 2f, small);
        }

        if (selected) {
            stroke.setColor(0xFF6A4CFF);
            stroke.setStrokeWidth(w * 0.045f);
            rect.inset(-pad * 0.45f, -pad * 0.45f);
            c.drawRoundRect(rect, r * 1.15f, r * 1.15f, stroke);
        }
    }
}
