package de.wichtelwuerfel.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.Locale;

/** App-Optionen: Anzeigedauer, Vorlesen, Überschrift-Schrift, Admin-Passwort. */
public class OptionsActivity extends Activity {

    private static final String[] FONT_KEYS = {Store.FONT_ARCHIVO, Store.FONT_COMIC, Store.FONT_ANTON};
    private static final String[] FONT_NAMES = {"Kräftig", "Verspielt", "Schmal"};

    private Store store;
    private Speaker speaker;
    private TextView timeValue, speedValue;
    private LinearLayout fontCards;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setup(this, R.layout.activity_options);
        store = Store.get(this);
        speaker = new Speaker(this);
        ((TextView) findViewById(R.id.topTitle)).setText("Optionen");
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        timeValue = (TextView) findViewById(R.id.timeValue);
        findViewById(R.id.timeMinus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setTime(store.resultSeconds() - 1);
            }
        });
        findViewById(R.id.timePlus).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setTime(store.resultSeconds() + 1);
            }
        });
        setTime(store.resultSeconds());

        Switch sw = (Switch) findViewById(R.id.speechSwitch);
        sw.setChecked(store.speechEnabled());
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                store.setSpeechEnabled(checked);
            }
        });

        // Geschwindigkeit 0,5x … 2,0x in 0,1er-Schritten
        speedValue = (TextView) findViewById(R.id.speedValue);
        SeekBar bar = (SeekBar) findViewById(R.id.speedBar);
        bar.setProgress(Math.round((store.speechRate() - 0.5f) * 10f));
        showSpeed(store.speechRate());
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                float r = 0.5f + progress / 10f;
                if (fromUser) store.setSpeechRate(r);
                showSpeed(r);
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });
        findViewById(R.id.btnTest).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!speaker.isReady()) {
                    Dialogs.toast(OptionsActivity.this,
                            "Die Sprachausgabe ist noch nicht bereit oder auf dem Gerät nicht installiert.");
                    return;
                }
                speaker.speak("Melanie würfelt die 3. Alle Geschenke nach rechts eins weiter! Danach ist Kirill am Zug.",
                        store.speechRate(), null);
            }
        });

        fontCards = (LinearLayout) findViewById(R.id.fontCards);
        buildFontCards();

        findViewById(R.id.btnPassword).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!store.hasAdminPassword()) {
                    Dialogs.setPassword(OptionsActivity.this, "Admin-Passwort festlegen",
                            "Das Passwort schützt das Bearbeiten von Spielen.", new Runnable() {
                                @Override
                                public void run() {
                                    updateAdmin();
                                }
                            });
                } else {
                    Dialogs.adminGate(OptionsActivity.this, new Runnable() {
                        @Override
                        public void run() {
                            Dialogs.setPassword(OptionsActivity.this, "Neues Admin-Passwort",
                                    "Bitte das neue Passwort eingeben.", null);
                        }
                    });
                }
            }
        });
        updateAdmin();

        ((TextView) findViewById(R.id.about)).setText(
                "Wichtel Würfel 1.0 · funktioniert komplett offline\nSchriften: Archivo Black, Comic Relief, Anton, Poppins (SIL Open Font License)");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        speaker.shutdown();
    }

    private void updateAdmin() {
        boolean has = store.hasAdminPassword();
        ((TextView) findViewById(R.id.adminInfo)).setText(has
                ? "Ein Passwort ist festgelegt."
                : "Noch kein Passwort festgelegt – wird beim ersten Bearbeiten abgefragt.");
        ((TextView) findViewById(R.id.btnPassword)).setText(has ? "Passwort ändern" : "Passwort festlegen");
    }

    private void setTime(int s) {
        s = Math.max(2, Math.min(60, s));
        store.setResultSeconds(s);
        timeValue.setText(s + " s");
    }

    private void showSpeed(float r) {
        speedValue.setText(String.format(Locale.GERMANY, "%.1fx", r));
    }

    private void buildFontCards() {
        fontCards.removeAllViews();
        String cur = store.displayFont();
        for (int i = 0; i < FONT_KEYS.length; i++) {
            final String key = FONT_KEYS[i];
            boolean sel = key.equals(cur);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackgroundResource(sel ? R.drawable.bg_btn_primary : R.drawable.bg_chip);
            card.setElevation(Ui.dp(this, sel ? 8 : 3));
            int p = Ui.dp(this, 10);
            card.setPadding(p, Ui.dp(this, 14), p, Ui.dp(this, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i > 0) lp.leftMargin = Ui.dp(this, 10);
            card.setLayoutParams(lp);

            TextView aa = new TextView(this);
            aa.setText("Aa");
            aa.setTextSize(30);
            aa.setTypeface(Ui.fontFor(this, key));
            aa.setTextColor(sel ? 0xFFFFFFFF : 0xFF2B2540);
            aa.setGravity(Gravity.CENTER);
            card.addView(aa);

            TextView sample = new TextView(this);
            sample.setText("Wichtel");
            sample.setTextSize(15);
            sample.setTypeface(Ui.fontFor(this, key));
            sample.setTextColor(sel ? 0xE6FFFFFF : 0xFF6E6787);
            sample.setGravity(Gravity.CENTER);
            card.addView(sample);

            TextView label = new TextView(this);
            label.setText(FONT_NAMES[i]);
            label.setTextSize(11);
            label.setTypeface(Ui.bodyBold(this));
            label.setTextColor(sel ? 0xCCFFFFFF : 0xFF6A4CFF);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Ui.dp(this, 4), 0, 0);
            card.addView(label);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setDisplayFont(key);
                    recreate();
                }
            });
            fontCards.addView(card);
        }
    }
}
