package de.wichtelwuerfel.app;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Adapter für Raster aus Geschenk-Kacheln. */
public class TileAdapter extends BaseAdapter {

    private final Context context;
    private final List<Integer> ids = new ArrayList<>();
    private Set<Integer> unwrapped;
    private java.util.Collection<Integer> pool;
    private int marked = -1;
    private boolean showNames = true;

    public TileAdapter(Context c) {
        context = c;
    }

    public void setItems(List<Integer> colorIds, Set<Integer> unwrapped) {
        ids.clear();
        ids.addAll(colorIds);
        this.unwrapped = unwrapped;
        notifyDataSetChanged();
    }

    /** Geschenke, die als "im Pool" markiert werden sollen (oder null). */
    public void setPool(java.util.Collection<Integer> pool) {
        this.pool = pool;
        notifyDataSetChanged();
    }

    public void setMarked(int colorId) {
        marked = colorId;
        notifyDataSetChanged();
    }

    public void setShowNames(boolean s) {
        showNames = s;
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return ids.size();
    }

    @Override
    public Integer getItem(int position) {
        return ids.get(position);
    }

    @Override
    public long getItemId(int position) {
        return ids.get(position);
    }

    @Override
    public View getView(int position, View convert, ViewGroup parent) {
        GiftTileView v = convert instanceof GiftTileView ? (GiftTileView) convert : new GiftTileView(context);
        int id = ids.get(position);
        v.set(id, unwrapped != null && unwrapped.contains(id));
        v.setShowName(showNames);
        v.setMarked(id == marked);
        v.setPool(pool != null && pool.contains(id));
        return v;
    }
}
