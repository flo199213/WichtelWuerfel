package de.wichtelwuerfel.app;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/**
 * Raster aus Geschenk-Kacheln, das die verfügbare Fläche immer bestmöglich ausfüllt:
 * Spaltenzahl und Kachelgröße werden je nach Anzahl und Platz dynamisch berechnet.
 */
public class TileGrid extends ViewGroup {

    public interface OnTileClick {
        void onTile(int colorId);
    }

    private final List<Integer> ids = new ArrayList<>();
    private OnTileClick listener;
    private int cols = 1, rows = 1;
    private final int gap;

    public TileGrid(Context c) {
        this(c, null);
    }

    public TileGrid(Context c, AttributeSet a) {
        super(c, a);
        gap = Ui.dp(c, 4);
    }

    public void setOnTileClick(OnTileClick l) {
        listener = l;
    }

    /** Setzt die Kacheln. {@code pool}: Geschenke mit "Pool"-Schild (oder null). */
    public void setItems(List<Integer> colorIds, Set<Integer> unwrapped, Collection<Integer> pool) {
        setItems(colorIds, unwrapped, pool, -1);
    }

    /** Wie oben; {@code glowId} wird gold leuchtend hervorgehoben (-1 = keine). */
    public void setItems(List<Integer> colorIds, Set<Integer> unwrapped, Collection<Integer> pool, int glowId) {
        ids.clear();
        ids.addAll(colorIds);
        while (getChildCount() > ids.size()) removeViewAt(getChildCount() - 1);
        while (getChildCount() < ids.size()) {
            final GiftTileView v = new GiftTileView(getContext());
            v.setOnClickListener(new OnClickListener() {
                @Override
                public void onClick(View view) {
                    if (listener != null) listener.onTile(v.getColorId());
                }
            });
            addView(v);
        }
        for (int i = 0; i < ids.size(); i++) {
            GiftTileView v = (GiftTileView) getChildAt(i);
            int id = ids.get(i);
            v.set(id, unwrapped != null && unwrapped.contains(id));
            v.setPool(pool != null && pool.contains(id));
            v.setGlow(id == glowId);
        }
        requestLayout();
    }

    /** Wählt die Spaltenzahl, bei der die (quadratisch gedachte) Kachel am größten wird. */
    private void computeGrid(int w, int h) {
        int n = Math.max(1, ids.size());
        float best = -1;
        cols = 1;
        for (int c = 1; c <= n; c++) {
            int r = (n + c - 1) / c;
            float cw = (w - gap * (c - 1)) / (float) c;
            float ch = (h - gap * (r - 1)) / (float) r;
            float s = Math.min(cw, ch);
            if (s > best + 0.5f) {
                best = s;
                cols = c;
            }
        }
        rows = (n + cols - 1) / cols;
    }

    @Override
    protected void onMeasure(int wSpec, int hSpec) {
        int w = MeasureSpec.getSize(wSpec), h = MeasureSpec.getSize(hSpec);
        setMeasuredDimension(w, h);
        int iw = w - getPaddingLeft() - getPaddingRight();
        int ih = h - getPaddingTop() - getPaddingBottom();
        computeGrid(iw, ih);
        int cw = Math.max(1, (iw - gap * (cols - 1)) / cols);
        int ch = Math.max(1, (ih - gap * (rows - 1)) / rows);
        // Kacheln nicht extrem lang ziehen: höchstens 1,35-mal so hoch wie breit und umgekehrt
        int tw = Math.min(cw, Math.round(ch * 1.35f));
        int th = Math.min(ch, Math.round(cw * 1.35f));
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(tw, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(th, MeasureSpec.EXACTLY));
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int n = getChildCount();
        if (n == 0) return;
        int iw = r - l - getPaddingLeft() - getPaddingRight();
        int ih = b - t - getPaddingTop() - getPaddingBottom();
        int cw = (iw - gap * (cols - 1)) / cols;
        int ch = (ih - gap * (rows - 1)) / rows;
        View first = getChildAt(0);
        int tw = first.getMeasuredWidth(), th = first.getMeasuredHeight();
        // Gesamtblock zentrieren
        int usedH = rows * ch + gap * (rows - 1);
        int offY = getPaddingTop() + (ih - usedH) / 2;
        for (int i = 0; i < n; i++) {
            int row = i / cols, col = i % cols;
            int inRow = Math.min(cols, n - row * cols);           // letzte Reihe ggf. kürzer -> mittig
            int rowW = inRow * cw + gap * (inRow - 1);
            int offX = getPaddingLeft() + (iw - rowW) / 2;
            int x = offX + col * (cw + gap) + (cw - tw) / 2;
            int y = offY + row * (ch + gap) + (ch - th) / 2;
            getChildAt(i).layout(x, y, x + tw, y + th);
        }
    }
}
