package de.wichtelwuerfel.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.Collections;

/** Startseite: aktuelles Spiel, Spielerliste, Start/Fortsetzen. */
public class MainActivity extends Activity {

    private Store store;
    private Game game;
    private EditText title;
    private TextView status;
    private TextView count;
    private LinearLayout list;
    private View empty;
    private Button start;
    private boolean binding;
    private String nameAtResume;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        // Gab es beim letzten Mal einen Absturz? Dann zuerst den Bericht zeigen.
        if (CrashActivity.hasReport(this)) {
            startActivity(new android.content.Intent(this, CrashActivity.class));
            finish();
            return;
        }
        Ui.setup(this, R.layout.activity_main);
        store = Store.get(this);

        View header = findViewById(R.id.header);
        header.setBackground(new WaveDrawable(0xFF6A4CFF, 0xFFFF7657, Ui.dp(this, 34)));

        title = (EditText) findViewById(R.id.gameTitle);
        status = (TextView) findViewById(R.id.gameStatus);
        count = (TextView) findViewById(R.id.playerCount);
        list = (LinearLayout) findViewById(R.id.playerList);
        empty = findViewById(R.id.emptyPlayers);
        start = (Button) findViewById(R.id.btnStart);

        title.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int c, int d) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (binding || game == null) return;
                String n = s.toString().trim();
                if (n.length() > 0) {
                    game.name = n;
                    store.touchAndSave(game);
                }
            }
        });
        title.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int id, KeyEvent e) {
                if (id == EditorInfo.IME_ACTION_DONE) {
                    lockTitle();
                    return true;
                }
                return false;
            }
        });

        // Nur der Stift schaltet die Bearbeitung des Spielnamens frei
        findViewById(R.id.btnEditTitle).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (title.isFocused()) lockTitle();
                else unlockTitle();
            }
        });
        title.setOnFocusChangeListener(new View.OnFocusChangeListener() {
            @Override
            public void onFocusChange(View v, boolean hasFocus) {
                if (!hasFocus) lockTitle();
            }
        });

        findViewById(R.id.btnPrint).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, PrintActivity.class));
            }
        });
        findViewById(R.id.btnSettings).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });
        findViewById(R.id.btnAddPlayer).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                addPlayer();
            }
        });
        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startOrContinue();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (title == null) return; // Activity wurde wegen Absturzbericht direkt beendet
        game = store.currentGame();
        nameAtResume = game.name;
        bind();
        // Optional update check (background, silent without internet)
        UpdateChecker.resumePendingInstall(this);
        UpdateChecker.checkOnStart(this);
    }

    private void unlockTitle() {
        title.setFocusable(true);
        title.setFocusableInTouchMode(true);
        title.setCursorVisible(true);
        title.requestFocus();
        title.setSelection(title.getText().length());
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.showSoftInput(title, InputMethodManager.SHOW_IMPLICIT);
    }

    private boolean locking;

    private void lockTitle() {
        if (locking) return;
        locking = true;
        hideKeyboard(title);
        title.setCursorVisible(false);
        title.setFocusable(false);
        title.setFocusableInTouchMode(false);
        if (title.getText().toString().trim().isEmpty() && game != null) {
            binding = true;
            title.setText(game.name);
            binding = false;
        }
        locking = false;
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (title == null) return;
        if (title.isFocused()) lockTitle();
        title.clearFocus();
        if (game != null && nameAtResume != null && !nameAtResume.equals(game.name)) {
            game.log("Spiel umbenannt: „" + nameAtResume + "“ → „" + game.name + "“");
            nameAtResume = game.name;
            store.save();
        }
    }

    private void bind() {
        binding = true;
        if (!title.getText().toString().equals(game.name)) title.setText(game.name);
        binding = false;

        int n = game.players.size();
        count.setText(String.valueOf(n));
        String st;
        if (game.isFinished()) st = "Spiel beendet";
        else if (game.isStarted()) st = "Spiel läuft · Zug " + (game.turns + 1);
        else st = "Noch nicht gestartet";
        status.setText(n + " Spieler · " + st);

        View add = findViewById(R.id.btnAddPlayer);
        add.setAlpha(game.isStarted() ? 0.55f : 1f);

        if (game.isFinished()) start.setText("Ergebnis ansehen");
        else if (game.isStarted()) start.setText("Spiel fortsetzen");
        else start.setText("Spiel starten");

        renderPlayers();
    }

    private void renderPlayers() {
        list.removeAllViews();
        empty.setVisibility(game.players.isEmpty() ? View.VISIBLE : View.GONE);
        LayoutInflater inf = LayoutInflater.from(this);
        final boolean editable = !game.isStarted();
        for (int i = 0; i < game.players.size(); i++) {
            final Player p = game.players.get(i);
            final int index = i;
            View row = inf.inflate(R.layout.item_player, list, false);
            Ui.applyFonts(row);
            ((TextView) row.findViewById(R.id.seat)).setText(String.valueOf(i + 1));
            ((AvatarView) row.findViewById(R.id.avatar)).setSeed(p.avatarSeed);
            ((TextView) row.findViewById(R.id.name)).setText(p.name);
            View up = row.findViewById(R.id.btnUp);
            View del = row.findViewById(R.id.btnDelete);
            up.setVisibility(editable && i > 0 ? View.VISIBLE : View.INVISIBLE);
            del.setVisibility(editable ? View.VISIBLE : View.GONE);
            up.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Collections.swap(game.players, index, index - 1);
                    game.log("Sitzreihenfolge geändert: " + p.name + " sitzt jetzt vor "
                            + game.players.get(index).name + ".");
                    store.touchAndSave(game);
                    bind();
                }
            });
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Dialogs.confirm(MainActivity.this, "Spieler entfernen?",
                            p.name + " wird aus dem Spiel entfernt.", "Entfernen", new Runnable() {
                                @Override
                                public void run() {
                                    game.players.remove(p);
                                    game.log("Spieler entfernt: " + p.name);
                                    store.touchAndSave(game);
                                    bind();
                                }
                            });
                }
            });
            row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Dialogs.input(MainActivity.this, "Name ändern", "Name", p.name, new Dialogs.TextResult() {
                        @Override
                        public void onText(String text) {
                            if (!text.equals(p.name)) game.log("Spieler umbenannt: " + p.name + " → " + text);
                            p.name = text;
                            store.touchAndSave(game);
                            bind();
                        }
                    });
                }
            });
            list.addView(row);
        }
    }

    private void addPlayer() {
        if (game.isStarted()) {
            Dialogs.info(this, "Spiel läuft bereits",
                    "Während eines laufenden Spiels können keine Spieler hinzugefügt werden. "
                            + "Lege in den Einstellungen ein neues Spiel an oder setze das Spiel im Admin-Bereich zurück.");
            return;
        }
        if (game.players.size() >= GiftColors.COUNT) {
            Dialogs.info(this, "Alle Farben vergeben",
                    "Es gibt " + GiftColors.COUNT + " Geschenkfarben – mehr Spieler sind nicht möglich.");
            return;
        }
        startActivity(new Intent(this, AddPlayerActivity.class));
    }

    private void startOrContinue() {
        if (!game.isStarted()) {
            if (game.players.size() < 2) {
                Dialogs.info(this, "Zu wenige Spieler", "Für ein Wichtelspiel werden mindestens 2 Spieler benötigt.");
                return;
            }
            Dialogs.confirm(this, "Spiel starten?",
                    "Alle Geschenke kommen in die Mitte (Pool). Wer dran ist, nimmt sich eins und würfelt. "
                            + "Nach dem Start können keine Spieler mehr hinzugefügt werden.",
                    "Los geht's", new Runnable() {
                        @Override
                        public void run() {
                            GameEngine.start(game);
                            store.touchAndSave(game);
                            Intent i = new Intent(MainActivity.this, GameActivity.class);
                            i.putExtra(GameActivity.EXTRA_FRESH, true);
                            startActivity(i);
                        }
                    });
            return;
        }
        startActivity(new Intent(this, GameActivity.class));
    }

    private void hideKeyboard(View v) {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(v.getWindowToken(), 0);
        v.clearFocus();
    }
}
