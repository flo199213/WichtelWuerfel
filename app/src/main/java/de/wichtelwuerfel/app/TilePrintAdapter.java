package de.wichtelwuerfel.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.ParcelFileDescriptor;
import android.print.PageRange;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintDocumentInfo;
import android.print.pdf.PrintedPdfDocument;

import java.io.FileOutputStream;

/**
 * Erzeugt ein druckbares PDF mit 8 rechteckigen Farbkacheln pro Seite (2 Spalten x 4 Reihen).
 * Wird direkt an den Druckdialog des Geräts übergeben (dort auch "Als PDF speichern" möglich).
 */
public class TilePrintAdapter extends PrintDocumentAdapter {

    private static final int PER_PAGE = 8;

    private final Context context;
    private final int count;
    private PrintAttributes attributes;
    private int pages;

    public TilePrintAdapter(Context c, int count) {
        this.context = c.getApplicationContext();
        this.count = count;
    }

    @Override
    public void onLayout(PrintAttributes old, PrintAttributes now, CancellationSignal cancel,
                         LayoutResultCallback cb, Bundle extras) {
        if (cancel.isCanceled()) {
            cb.onLayoutCancelled();
            return;
        }
        attributes = now;
        pages = (count + PER_PAGE - 1) / PER_PAGE;
        PrintDocumentInfo info = new PrintDocumentInfo.Builder("Wichtel-Farbkacheln.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pages)
                .build();
        cb.onLayoutFinished(info, !now.equals(old));
    }

    @Override
    public void onWrite(PageRange[] ranges, ParcelFileDescriptor dest, CancellationSignal cancel,
                        WriteResultCallback cb) {
        PrintedPdfDocument pdf = new PrintedPdfDocument(context, attributes);
        try {
            for (int p = 0; p < pages; p++) {
                if (cancel.isCanceled()) {
                    cb.onWriteCancelled();
                    return;
                }
                if (!contains(ranges, p)) continue;
                PdfDocument.Page page = pdf.startPage(p);
                drawPage(page.getCanvas(), page.getInfo().getPageWidth(), page.getInfo().getPageHeight(), p);
                pdf.finishPage(page);
            }
            FileOutputStream out = new FileOutputStream(dest.getFileDescriptor());
            pdf.writeTo(out);
            out.flush();
            cb.onWriteFinished(new PageRange[]{PageRange.ALL_PAGES});
        } catch (Exception e) {
            cb.onWriteFailed(e.toString());
        } finally {
            pdf.close();
        }
    }

    private static boolean contains(PageRange[] ranges, int page) {
        for (PageRange r : ranges) {
            if (r.equals(PageRange.ALL_PAGES)) return true;
            if (page >= r.getStart() && page <= r.getEnd()) return true;
        }
        return false;
    }

    /** Zeichnet eine Seite (Einheit: 1/72 Zoll). */
    private void drawPage(Canvas c, int w, int h, int pageIndex) {
        float margin = 28f; // ca. 1 cm
        float gap = 14f;
        float footer = 18f;
        float cellW = (w - 2 * margin - gap) / 2f;
        float cellH = (h - 2 * margin - 3 * gap - footer) / 4f;

        Typeface display = Ui.fontFor(context, Store.FONT_ARCHIVO);
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        Paint cut = new Paint(Paint.ANTI_ALIAS_FLAG);
        cut.setStyle(Paint.Style.STROKE);
        cut.setStrokeWidth(0.8f);
        cut.setColor(0xFF9A93AE);
        cut.setPathEffect(new DashPathEffect(new float[]{4f, 3f}, 0));
        Paint num = new Paint(Paint.ANTI_ALIAS_FLAG);
        num.setTextAlign(Paint.Align.CENTER);
        num.setTypeface(display);
        Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
        label.setTextAlign(Paint.Align.CENTER);
        label.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG);
        RectF r = new RectF();

        for (int i = 0; i < PER_PAGE; i++) {
            int idx = pageIndex * PER_PAGE + i;
            if (idx >= count) break;
            GiftColors.GiftColor gc = GiftColors.at(idx);
            int col = i % 2, row = i / 2;
            float x = margin + col * (cellW + gap);
            float y = margin + row * (cellH + gap);
            r.set(x, y, x + cellW, y + cellH);

            fill.setColor(gc.argb);
            c.drawRect(r, fill);
            c.drawRect(r, cut); // Schnittlinie

            float cx = r.centerX(), cy = r.centerY() - cellH * 0.05f;
            float dr = Math.min(cellW, cellH) * 0.32f;
            disc.setColor(gc.textColor() == 0xFFFFFFFF ? 0x40FFFFFF : 0x70FFFFFF);
            c.drawCircle(cx, cy, dr, disc);

            num.setColor(gc.textColor());
            num.setTextSize(dr * 1.15f);
            Paint.FontMetrics fm = num.getFontMetrics();
            c.drawText(String.valueOf(gc.id), cx, cy - (fm.ascent + fm.descent) / 2f, num);

            label.setColor(gc.textColor());
            label.setTextSize(Math.min(cellW, cellH) * 0.1f);
            c.drawText(gc.name, cx, r.bottom - cellH * 0.08f, label);
        }

        Paint foot = new Paint(Paint.ANTI_ALIAS_FLAG);
        foot.setColor(0xFF6E6787);
        foot.setTextSize(8f);
        foot.setTextAlign(Paint.Align.CENTER);
        c.drawText("Wichtel Würfel · ausschneiden, umdrehen, mischen – jeder zieht verdeckt eine Kachel · Seite "
                + (pageIndex + 1) + " von " + pages, w / 2f, h - margin * 0.6f, foot);
    }
}
