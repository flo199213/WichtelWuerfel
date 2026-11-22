package de.wichtelwuerfel.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;

/** Einstellungen: Liste aller Spiele (umbenennen, laden, bearbeiten, löschen). */
public class SettingsActivity extends Activity {

    private Store store;
    private LinearLayout list;
    /** Namen beim Öffnen – Umbenennungen werden beim Verlassen ins Log geschrieben. */
    private final java.util.Map<Game, String> namesBefore = new java.util.HashMap<>();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setup(this, R.layout.activity_settings);
        store = Store.get(this);
        ((TextView) findViewById(R.id.topTitle)).setText("Einstellungen");
        list = (LinearLayout) findViewById(R.id.gameList);

        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnOptions).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SettingsActivity.this, OptionsActivity.class));
            }
        });
        findViewById(R.id.btnNewGame).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                store.newGame();
                Dialogs.toast(SettingsActivity.this, "Neues Spiel angelegt und geladen.");
                finish();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    @Override
    protected void onPause() {
        super.onPause();
        logRenames();
    }

    private void logRenames() {
        boolean changed = false;
        for (java.util.Map.Entry<Game, String> e : namesBefore.entrySet()) {
            Game g = e.getKey();
            if (!g.name.equals(e.getValue())) {
                g.log("Spiel umbenannt: „" + e.getValue() + "“ → „" + g.name + "“");
                e.setValue(g.name);
                changed = true;
            }
        }
        if (changed) store.save();
    }

    private void render() {
        logRenames();
        namesBefore.clear();
        list.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);
        String currentId = store.currentGameId();
        DateFormat df = DateFormat.getDateInstance(DateFormat.MEDIUM);
        for (final Game g : store.games()) {
            View row = inf.inflate(R.layout.item_game, list, false);
            Ui.applyFonts(row);
            final EditText name = (EditText) row.findViewById(R.id.name);
            name.setText(g.name);
            namesBefore.put(g, g.name);
            name.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int a, int c, int d) {
                }

                @Override
                public void onTextChanged(CharSequence s, int a, int c, int d) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    String n = s.toString().trim();
                    if (n.length() > 0) {
                        g.name = n;
                        store.save();
                    }
                }
            });
            String state = g.isFinished() ? "beendet" : g.isStarted() ? "läuft" : "nicht gestartet";
            ((TextView) row.findViewById(R.id.info)).setText(
                    g.players.size() + " Spieler · " + state + "\n" + df.format(new Date(g.createdAt)));
            row.findViewById(R.id.currentChip).setVisibility(g.id.equals(currentId) ? View.VISIBLE : View.GONE);

            row.findViewById(R.id.btnLog).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Intent i = new Intent(SettingsActivity.this, LogActivity.class);
                    i.putExtra(LogActivity.EXTRA_GAME, g.id);
                    startActivity(i);
                }
            });
            // Tippen auf die Karte (außer Namensfeld und Icons) lädt das Spiel
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    store.setCurrentGameId(g.id);
                    g.log("Spiel geladen.");
                    store.save();
                    Dialogs.toast(SettingsActivity.this, "„" + g.name + "“ geladen.");
                    finish();
                }
            });
            row.findViewById(R.id.btnEdit).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Dialogs.adminGate(SettingsActivity.this, new Runnable() {
                        @Override
                        public void run() {
                            Intent i = new Intent(SettingsActivity.this, AdminEditActivity.class);
                            i.putExtra(AdminEditActivity.EXTRA_GAME, g.id);
                            startActivity(i);
                        }
                    });
                }
            });
            row.findViewById(R.id.btnDelete).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Dialogs.confirm(SettingsActivity.this, "Spiel löschen?",
                            "„" + g.name + "“ wird endgültig gelöscht.", "Löschen", new Runnable() {
                                @Override
                                public void run() {
                                    store.deleteGame(g);
                                    render();
                                }
                            });
                }
            });
            list.addView(row);
        }
    }
}
