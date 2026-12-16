package de.wichtelwuerfel.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.speech.tts.Voice;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.Spinner;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** App-Optionen: Anzeigedauer, Vorlesen, Überschrift-Schrift, Admin-Passwort. */
public class OptionsActivity extends Activity {

    private static final String[] FONT_KEYS = {Store.FONT_ARCHIVO, Store.FONT_COMIC, Store.FONT_ANTON};
    private static final String[] FONT_NAMES = {"Kräftig", "Verspielt", "Schmal"};

    private Store store;
    private Speaker speaker;
    private TextView timeValue, speedValue;
    private LinearLayout fontCards;
    private LinearLayout voiceCards;

    private static final String[] VOICE_KEYS = {Store.VOICE_FEMALE, Store.VOICE_MALE, Store.VOICE_CUTE, Store.VOICE_MICKEY};
    private static final String[] VOICE_TITLES = {"Natürlich", "Natürlich", "Cute", "Micky Maus"};
    private static final String[] VOICE_SUBS = {"weiblich", "männlich", "hoch & süß", "quietschig"};
    private static final String SAMPLE = "Melanie würfelt die 5. Alle Geschenke nach rechts eins weiter! Danach ist Kirill am Zug.";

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
                speaker.speak(SAMPLE, store.speechRate(), null);
            }
        });

        Switch mel = (Switch) findViewById(R.id.melodySwitch);
        mel.setChecked(store.melodyOn());
        mel.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                store.setMelodyOn(checked);
            }
        });
        findViewById(R.id.btnMelodyTest).setOnClickListener(new View.OnClickListener() {
            private boolean win;

            @Override
            public void onClick(View v) {
                // abwechselnd Start- und Gewinner-Melodie
                if (win) Melody.playWin(null);
                else Melody.playStart(null);
                win = !win;
            }
        });

        fontCards = (LinearLayout) findViewById(R.id.fontCards);
        buildFontCards();

        voiceCards = (LinearLayout) findViewById(R.id.voiceCards);
        buildVoiceCards();
        speaker.setOnReady(new Runnable() {
            @Override
            public void run() {
                setupVoicePickers();
            }
        });

        buildSixOptions((LinearLayout) findViewById(R.id.sixBox));

        findViewById(R.id.btnPassword).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!store.hasAdminPassword()) {
                    Dialogs.setPassword(OptionsActivity.this, "Admin-Passwort festlegen",
                            "Das Passwort schützt das Bearbeiten von Spielen.", new Runnable() {
                                @Override
                                public void run() {
                                    updateAdmin();

        final Switch dbg = (Switch) findViewById(R.id.debugSwitch);
        dbg.setChecked(store.debugOn());
        dbg.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, final boolean checked) {
                if (checked == store.debugOn()) return;
                // Zurückschalten, bis das Passwort bestätigt ist
                dbg.setChecked(!checked);
                Dialogs.adminGate(OptionsActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        store.setDebugOn(checked);
                        dbg.setChecked(checked);
                        Dialogs.toast(OptionsActivity.this, checked ? "Debug-Anzeige an" : "Debug-Anzeige aus");
                    }
                });
            }
        });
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

        final Switch dbg = (Switch) findViewById(R.id.debugSwitch);
        dbg.setChecked(store.debugOn());
        dbg.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, final boolean checked) {
                if (checked == store.debugOn()) return;
                // Zurückschalten, bis das Passwort bestätigt ist
                dbg.setChecked(!checked);
                Dialogs.adminGate(OptionsActivity.this, new Runnable() {
                    @Override
                    public void run() {
                        store.setDebugOn(checked);
                        dbg.setChecked(checked);
                        Dialogs.toast(OptionsActivity.this, checked ? "Debug-Anzeige an" : "Debug-Anzeige aus");
                    }
                });
            }
        });

        final String version = UpdateChecker.installedVersion(this);
        ((TextView) findViewById(R.id.updateInfo)).setText(
                "Installiert: " + version + " · beim Start auf GitHub nach neuen Versionen suchen (nur mit Internet)");
        Switch upd = (Switch) findViewById(R.id.updateSwitch);
        upd.setChecked(store.updateCheckOn());
        upd.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                store.setUpdateCheckOn(checked);
            }
        });
        findViewById(R.id.btnUpdateNow).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.toast(OptionsActivity.this, "Suche nach Updates …");
                UpdateChecker.checkNow(OptionsActivity.this);
            }
        });

        ((TextView) findViewById(R.id.about)).setText(
                "Wichtel Würfel " + version + " · das Spiel funktioniert komplett offline\nSchriften: Archivo Black, Comic Relief, Anton, Poppins (SIL Open Font License)");
    }

    @Override
    protected void onResume() {
        super.onResume();
        UpdateChecker.resumePendingInstall(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        speaker.shutdown();
        Melody.stop();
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

    // ------------------------------------------------------------- Stimme

    private void buildVoiceCards() {
        voiceCards.removeAllViews();
        String cur = store.voicePreset();
        LinearLayout row = null;
        for (int i = 0; i < VOICE_KEYS.length; i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
                if (i > 0) rp.topMargin = Ui.dp(this, 10);
                row.setLayoutParams(rp);
                voiceCards.addView(row);
            }
            final String key = VOICE_KEYS[i];
            boolean sel = key.equals(cur);
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.CENTER);
            card.setBackgroundResource(sel ? R.drawable.bg_btn_primary : R.drawable.bg_card_alt);
            int p = Ui.dp(this, 10);
            card.setPadding(p, Ui.dp(this, 12), p, Ui.dp(this, 12));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
            if (i % 2 == 1) lp.leftMargin = Ui.dp(this, 10);
            card.setLayoutParams(lp);

            TextView t = new TextView(this);
            t.setText(VOICE_TITLES[i]);
            t.setTextSize(17);
            t.setTypeface(Ui.display(this));
            t.setTextColor(sel ? 0xFFFFFFFF : 0xFF2B2540);
            t.setGravity(Gravity.CENTER);
            card.addView(t);
            TextView sub = new TextView(this);
            sub.setText(VOICE_SUBS[i]);
            sub.setTextSize(12);
            sub.setTypeface(Ui.bodyBold(this));
            sub.setTextColor(sel ? 0xD9FFFFFF : 0xFF6A4CFF);
            sub.setGravity(Gravity.CENTER);
            card.addView(sub);

            card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setVoicePreset(key);
                    buildVoiceCards();
                    if (speaker.isReady()) speaker.speak(SAMPLE, store.speechRate(), null);
                }
            });
            row.addView(card);
        }
    }

    private void setupVoicePickers() {
        List<Voice> voices = speaker.germanVoices();
        TextView info = (TextView) findViewById(R.id.voiceInfo);
        if (voices.isEmpty()) {
            info.setText("Keine deutschen Offline-Stimmen gefunden. Installiere sie in den Android-Einstellungen unter "
                    + "„Sprachausgabe“ (z. B. Sprachdienste von Google → Sprachdaten installieren → Deutsch).");
            return;
        }
        info.setText(voices.size() + " deutsche Offline-Stimmen gefunden. Wie eine Stimme klingt, hängt vom Gerät ab – "
                + "„Automatisch“ wählt eine passende, sonst einfach ausprobieren.");
        findViewById(R.id.voicePickers).setVisibility(View.VISIBLE);
        bindVoiceSpinner((Spinner) findViewById(R.id.voiceFemale), voices, true);
        bindVoiceSpinner((Spinner) findViewById(R.id.voiceMale), voices, false);
    }

    private void bindVoiceSpinner(Spinner sp, final List<Voice> voices, final boolean female) {
        List<String> labels = new ArrayList<>();
        labels.add("Automatisch");
        int sel = 0;
        String cur = store.voiceName(female);
        for (int i = 0; i < voices.size(); i++) {
            labels.add(Speaker.label(voices.get(i)));
            if (voices.get(i).getName().equals(cur)) sel = i + 1;
        }
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sp.setAdapter(a);
        sp.setSelection(sel, false);
        sp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                String name = position == 0 ? "" : voices.get(position - 1).getName();
                if (name.equals(store.voiceName(female))) return;
                store.setVoiceName(female, name);
                speaker.speak(SAMPLE, store.speechRate(), null);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    // ------------------------------------------------------- Würfelglück 6

    private interface IntGetter {
        int get();
    }

    private interface IntSetter {
        void set(int v);
    }

    private void buildSixOptions(LinearLayout box) {
        addStepper(box, "Garantie-6: nach so vielen Würfen ohne 6 kommt beim nächsten möglichen Wurf eine 6 (0 = aus)",
                " Würfe", 1, 0, 50, new IntGetter() {
                    public int get() { return store.pityAfter(); }
                }, new IntSetter() {
                    public void set(int v) { store.setPityAfter(v); }
                });
        addStepper(box, "Chance auf die 6, solange noch Geschenke im Pool liegen", " %", 5, 15, 80, new IntGetter() {
            public int get() { return store.poolSixPct(); }
        }, new IntSetter() {
            public void set(int v) { store.setPoolSixPct(v); }
        });
        addSwitch(box, "Chance auf die 6 steigt mit der Zeit", store.boostOn(), new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean c) {
                store.setBoostOn(c);
            }
        });
        addStepper(box, "Start nach", " min", 1, 0, 240, new IntGetter() {
            public int get() { return store.boostStartMin(); }
        }, new IntSetter() {
            public void set(int v) { store.setBoostStartMin(v); }
        });
        addStepper(box, "Steigerung alle", " min", 1, 1, 60, new IntGetter() {
            public int get() { return store.boostIntervalMin(); }
        }, new IntSetter() {
            public void set(int v) { store.setBoostIntervalMin(v); }
        });
        addStepper(box, "um jeweils", " %", 1, 1, 20, new IntGetter() {
            public int get() { return store.boostStepPct(); }
        }, new IntSetter() {
            public void set(int v) { store.setBoostStepPct(v); }
        });
        addSwitch(box, "Bonus für Spieler, die noch nie ausgepackt haben", store.newbieOn(),
                new CompoundButton.OnCheckedChangeListener() {
                    @Override
                    public void onCheckedChanged(CompoundButton b, boolean c) {
                        store.setNewbieOn(c);
                    }
                });
        addStepper(box, "Bonus-Faktor", " %", 5, 5, 100, new IntGetter() {
            public int get() { return Math.round((store.newbieFactor() - 1f) * 100f); }
        }, new IntSetter() {
            public void set(int v) { store.setNewbieFactor(1f + v / 100f); }
        });
    }

    private void addSwitch(LinearLayout box, String label, boolean checked, CompoundButton.OnCheckedChangeListener l) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 12), 0, 0);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(14);
        t.setTypeface(Ui.bodyBold(this));
        t.setTextColor(0xFF2B2540);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        Switch sw = new Switch(this);
        sw.setChecked(checked);
        sw.setOnCheckedChangeListener(l);
        row.addView(sw);
        box.addView(row);
    }

    private void addStepper(LinearLayout box, String label, final String unit, final int step, final int min, final int max,
                            final IntGetter getter, final IntSetter setter) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), 0, 0);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(13);
        t.setTypeface(Ui.body(this));
        t.setTextColor(0xFF6E6787);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView value = new TextView(this);
        value.setTextSize(16);
        value.setTypeface(Ui.display(this));
        value.setTextColor(0xFF6A4CFF);
        value.setGravity(Gravity.CENTER);
        value.setText(getter.get() + unit);

        Button minus = smallButton("−");
        Button plus = smallButton("+");
        minus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setter.set(Math.max(min, getter.get() - step));
                value.setText(getter.get() + unit);
            }
        });
        plus.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                setter.set(Math.min(max, getter.get() + step));
                value.setText(getter.get() + unit);
            }
        });
        int s = Ui.dp(this, 38);
        row.addView(minus, new LinearLayout.LayoutParams(s, s));
        row.addView(value, new LinearLayout.LayoutParams(Ui.dp(this, 70), LinearLayout.LayoutParams.WRAP_CONTENT));
        row.addView(plus, new LinearLayout.LayoutParams(s, s));
        box.addView(row);
    }

    private Button smallButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(18);
        b.setPadding(0, 0, 0, 0);
        b.setTypeface(Ui.display(this));
        b.setTextColor(0xFF4B30D9);
        b.setBackgroundResource(R.drawable.bg_btn_soft);
        b.setStateListAnimator(null);
        return b;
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
