package de.wichtelwuerfel.app;

import android.app.Activity;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.ScrollView;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Zeigt das Protokoll eines Spiels (ohne Admin-Rechte, enthält keine geheimen Besitzer-Infos). */
public class LogActivity extends Activity {

    public static final String EXTRA_GAME = "game";

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setup(this, R.layout.activity_log);
        Game game = Store.get(this).byId(getIntent().getStringExtra(EXTRA_GAME));
        if (game == null) {
            finish();
            return;
        }
        ((TextView) findViewById(R.id.topTitle)).setText("Log");
        ((TextView) findViewById(R.id.subtitle)).setText(game.name + " · " + game.log.size() + " Einträge");
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        SimpleDateFormat day = new SimpleDateFormat("dd.MM.yyyy", Locale.GERMANY);
        SimpleDateFormat time = new SimpleDateFormat("HH:mm:ss", Locale.GERMANY);
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String lastDay = null;
        for (Game.LogEntry e : game.log) {
            Date d = new Date(e.time);
            String dd = day.format(d);
            if (!dd.equals(lastDay)) {
                if (sb.length() > 0) sb.append('\n');
                int s = sb.length();
                sb.append("— ").append(dd).append(" —\n");
                sb.setSpan(new StyleSpan(Typeface.BOLD), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sb.setSpan(new ForegroundColorSpan(0xFF6A4CFF), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                lastDay = dd;
            }
            int s = sb.length();
            sb.append(time.format(d));
            sb.setSpan(new ForegroundColorSpan(0xFF6E6787), s, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            sb.append("  ").append(e.text).append('\n');
        }
        if (game.log.isEmpty()) sb.append("Noch keine Einträge.");

        final TextView tv = (TextView) findViewById(R.id.logText);
        tv.setText(sb);
        final ScrollView sv = (ScrollView) findViewById(R.id.logScroll);
        sv.post(new Runnable() {
            @Override
            public void run() {
                sv.fullScroll(View.FOCUS_DOWN);
            }
        });
    }
}
