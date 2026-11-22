package de.wichtelwuerfel.app;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.print.PrintAttributes;
import android.print.PrintManager;
import android.view.View;
import android.widget.GridView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Abfrage der Spielerzahl und Druck der Farbkacheln (8 pro Seite). */
public class PrintActivity extends Activity {

    private int count;
    private TextView countView, pagesInfo;
    private TileAdapter adapter;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setup(this, R.layout.activity_print);
        ((TextView) findViewById(R.id.topTitle)).setText("Farbkacheln drucken");
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        Game g = Store.get(this).currentGame();
        int def = g.players.size() >= 2 ? g.players.size() : 8;
        count = b != null ? b.getInt("count", def) : def;

        countView = (TextView) findViewById(R.id.count);
        pagesInfo = (TextView) findViewById(R.id.pagesInfo);
        adapter = new TileAdapter(this);
        adapter.setShowNames(false);
        ((GridView) findViewById(R.id.grid)).setAdapter(adapter);

        findViewById(R.id.btnMinus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setCount(count - 1);
            }
        });
        findViewById(R.id.btnPlus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setCount(count + 1);
            }
        });
        findViewById(R.id.btnPrint).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                print();
            }
        });
        setCount(count);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("count", count);
    }

    private void setCount(int c) {
        count = Math.max(1, Math.min(GiftColors.COUNT, c));
        countView.setText(String.valueOf(count));
        int pages = (count + 7) / 8;
        pagesInfo.setText(count + (count == 1 ? " Farbkachel" : " Farbkacheln") + " · "
                + pages + (pages == 1 ? " Seite" : " Seiten") + " (8 pro Seite)");
        List<Integer> ids = new ArrayList<>();
        for (int i = 0; i < count; i++) ids.add(GiftColors.at(i).id);
        adapter.setItems(ids, null);
    }

    private void print() {
        PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
        if (pm == null) {
            Dialogs.toast(this, "Drucken wird auf diesem Gerät nicht unterstützt.");
            return;
        }
        PrintAttributes attrs = new PrintAttributes.Builder()
                .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
                .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build();
        pm.print("Wichtel-Farbkacheln", new TilePrintAdapter(this, count), attrs);
    }
}
