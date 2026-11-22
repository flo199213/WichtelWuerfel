package de.wichtelwuerfel.app;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;

/**
 * Zeigt den Bericht des letzten Absturzes. Bewusst ganz schlicht aufgebaut
 * (keine eigenen Layouts, Schriften oder Zeichnungen), damit diese Seite selbst nicht abstürzen kann.
 */
public class CrashActivity extends Activity {

    static boolean hasReport(Context c) {
        return new File(c.getFilesDir(), App.CRASH_FILE).exists();
    }

    static String readReport(Context c) {
        try {
            FileInputStream in = new FileInputStream(new File(c.getFilesDir(), App.CRASH_FILE));
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            return new String(bos.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return "Bericht konnte nicht gelesen werden: " + e;
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        final String report = readReport(this);
        int p = (int) (16 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(0xFFFFFFFF);
        root.setPadding(p, p * 3, p, p * 2);
        root.setFitsSystemWindows(true);

        TextView title = new TextView(this);
        title.setText("Die App ist beim letzten Mal abgestürzt");
        title.setTextSize(20);
        title.setTextColor(0xFF2B2540);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView hint = new TextView(this);
        hint.setText("Bitte den Bericht kopieren oder teilen und an den Entwickler schicken.");
        hint.setTextColor(0xFF6E6787);
        hint.setPadding(0, p / 2, 0, p / 2);
        root.addView(hint);

        ScrollView sv = new ScrollView(this);
        TextView text = new TextView(this);
        text.setText(report);
        text.setTextSize(11);
        text.setTypeface(Typeface.MONOSPACE);
        text.setTextColor(0xFF2B2540);
        text.setTextIsSelectable(true);
        sv.addView(text);
        root.addView(sv, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        Button copy = new Button(this);
        copy.setText("Kopieren");
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("Absturzbericht", report));
                Toast.makeText(CrashActivity.this, "Bericht kopiert", Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(copy);

        Button share = new Button(this);
        share.setText("Teilen");
        share.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("text/plain");
                i.putExtra(Intent.EXTRA_SUBJECT, "Wichtel Würfel – Absturzbericht");
                i.putExtra(Intent.EXTRA_TEXT, report);
                startActivity(Intent.createChooser(i, "Bericht teilen"));
            }
        });
        root.addView(share);

        Button go = new Button(this);
        go.setText("Bericht löschen und App starten");
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new File(getFilesDir(), App.CRASH_FILE).delete();
                startActivity(new Intent(CrashActivity.this, MainActivity.class));
                finish();
            }
        });
        root.addView(go);

        setContentView(root);
    }
}
