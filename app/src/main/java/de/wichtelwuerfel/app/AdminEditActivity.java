package de.wichtelwuerfel.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Admin-Bereich (passwortgeschützt): zuletzt gespeicherten Zustand der Geschenke ansehen und korrigieren.
 * - vor welchem Spieler liegt welches Geschenk
 * - ein- oder ausgepackt
 * - wem gehört das Geschenk (verdeckt, erst nach Antippen sichtbar)
 * Änderungen tauschen automatisch, damit jeder Spieler immer genau ein Geschenk hat.
 */
public class AdminEditActivity extends Activity {

    public static final String EXTRA_GAME = "game";

    private Store store;
    private Game game;
    private final List<Integer> gifts = new ArrayList<>();
    private int[] seat;      // seat[k]  = Spielerindex, vor dem Geschenk k liegt (n = Unbekannt/Pool)
    private int[] owner;     // owner[k] = Spielerindex, dem Geschenk k gehört
    private boolean[] open;  // open[k]  = ausgepackt
    private final List<Spinner> seatSpinners = new ArrayList<>();
    private final List<Spinner> ownerSpinners = new ArrayList<>();
    private boolean updating;
    private Spinner currentSpinner;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setup(this, R.layout.activity_admin_edit);
        // Geheime Informationen: keine Bildschirmfotos / keine Vorschau in "Zuletzt verwendet"
        getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE);
        store = Store.get(this);
        game = store.byId(getIntent().getStringExtra(EXTRA_GAME));
        if (game == null) {
            finish();
            return;
        }
        ((TextView) findViewById(R.id.topTitle)).setText("Spiel bearbeiten");
        ((TextView) findViewById(R.id.subtitle)).setText(game.name + " · "
                + (game.isFinished() ? "beendet" : game.isStarted() ? "läuft" : "nicht gestartet"));
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        List<String> names = new ArrayList<>();
        for (int i = 0; i < game.players.size(); i++) names.add((i + 1) + ". " + game.players.get(i).name);

        currentSpinner = (Spinner) findViewById(R.id.currentSpinner);
        currentSpinner.setAdapter(adapter(names));
        if (!names.isEmpty()) currentSpinner.setSelection(Math.min(game.current, names.size() - 1));
        currentSpinner.setEnabled(game.isStarted() && !names.isEmpty());

        if (!game.isStarted()) {
            ((TextView) findViewById(R.id.note)).setText(
                    "Das Spiel ist noch nicht gestartet – zu Beginn liegen alle Geschenke im Pool. "
                            + "Hier kann nur die Zuordnung der Geschenke korrigiert werden.");
        }

        gifts.addAll(game.giftIdsSorted());
        int n = gifts.size();
        seat = new int[n];
        owner = new int[n];
        open = new boolean[n];
        for (int k = 0; k < n; k++) {
            int g = gifts.get(k);
            owner[k] = game.ownerOfGift(g);
            int s = game.isStarted() ? game.seatOfGift(g) : -1;
            seat[k] = s >= 0 ? s : n; // n = "Unbekannt (Pool)"
            open[k] = game.isStarted() && game.unwrapped.contains(g);
        }
        List<String> seatNames = new ArrayList<>(names);
        seatNames.add("Unbekannt (Pool)");
        buildRows(names, seatNames);

        findViewById(R.id.btnSave).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
        findViewById(R.id.btnReset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Dialogs.confirm(AdminEditActivity.this, "Spiel zurücksetzen?",
                        "Alle Geschenke gehen zurück zu ihren Besitzern, alle sind wieder eingepackt und "
                                + "das Spiel gilt als nicht gestartet. Spieler bleiben erhalten.",
                        "Zurücksetzen", new Runnable() {
                            @Override
                            public void run() {
                                GameEngine.reset(game);
                                store.touchAndSave(game);
                                Dialogs.toast(AdminEditActivity.this, "Spiel zurückgesetzt.");
                                finish();
                            }
                        });
            }
        });
    }

    private ArrayAdapter<String> adapter(List<String> names) {
        ArrayAdapter<String> a = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, names);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    private void buildRows(List<String> names, List<String> seatNames) {
        LinearLayout list = (LinearLayout) findViewById(R.id.giftList);
        LayoutInflater inf = LayoutInflater.from(this);
        boolean started = game.isStarted();
        for (int k = 0; k < gifts.size(); k++) {
            final int idx = k;
            View row = inf.inflate(R.layout.item_admin_gift, list, false);
            Ui.applyFonts(row);
            ((GiftTileView) row.findViewById(R.id.tile)).set(gifts.get(k), open[k]);
            final GiftTileView tile = (GiftTileView) row.findViewById(R.id.tile);

            Spinner seatSp = (Spinner) row.findViewById(R.id.seatSpinner);
            seatSp.setAdapter(adapter(seatNames));
            seatSp.setSelection(seat[k], false);
            seatSp.setEnabled(started);
            seatSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (updating || position == seat[idx]) return;
                    if (position >= game.players.size()) {
                        seat[idx] = position; // in den Pool: kein Tausch nötig
                    } else {
                        reassign(seat, seatSpinners, idx, position);
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
            seatSpinners.add(seatSp);

            Switch sw = (Switch) row.findViewById(R.id.unwrapSwitch);
            sw.setChecked(open[k]);
            sw.setEnabled(started);
            sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton button, boolean checked) {
                    open[idx] = checked;
                    tile.set(gifts.get(idx), checked);
                }
            });

            final Spinner ownerSp = (Spinner) row.findViewById(R.id.ownerSpinner);
            ownerSp.setAdapter(adapter(names));
            ownerSp.setSelection(owner[k], false);
            ownerSp.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (updating || position == owner[idx]) return;
                    reassign(owner, ownerSpinners, idx, position);
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {
                }
            });
            ownerSpinners.add(ownerSp);

            final View hidden = row.findViewById(R.id.ownerHidden);
            hidden.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    hidden.setVisibility(View.GONE);
                    ownerSp.setVisibility(View.VISIBLE);
                }
            });
            list.addView(row);
        }
    }

    /**
     * Setzt map[k] = player und gibt dem Geschenk, das bisher diesem Spieler zugeordnet war,
     * den alten Platz von k (Tausch) – so bleibt die Zuordnung immer eindeutig.
     */
    private void reassign(int[] map, List<Spinner> spinners, int k, int player) {
        int old = map[k];
        for (int j = 0; j < map.length; j++) {
            if (j != k && map[j] == player) {
                map[j] = old;
                updating = true;
                spinners.get(j).setSelection(old, false);
                updating = false;
                break;
            }
        }
        map[k] = player;
    }

    private void save() {
        int n = gifts.size();
        String distBefore = game.distribution();
        int curBefore = game.current;
        boolean ownersChanged = false;
        for (int k = 0; k < n; k++) {
            Player pl = game.players.get(owner[k]);
            if (pl.colorId != gifts.get(k)) ownersChanged = true;
            pl.colorId = gifts.get(k);
        }
        if (game.isStarted()) {
            game.giftAt.clear();
            for (int i = 0; i < n; i++) game.giftAt.add(Game.NONE);
            for (int k = 0; k < n; k++) if (seat[k] < n) game.giftAt.set(seat[k], gifts.get(k));
            game.unwrapped.clear();
            // Nur Geschenke, die vor jemandem liegen, können ausgepackt sein
            for (int k = 0; k < n; k++) if (open[k] && seat[k] < n) game.unwrapped.add(gifts.get(k));
            game.current = currentSpinner.getSelectedItemPosition() >= 0 ? currentSpinner.getSelectedItemPosition() : 0;
            game.swapGift = -1;
            if (GameEngine.isOver(game)) {
                game.phase = Game.PHASE_FINISHED;
                game.lastText = "Alle Geschenke sind ausgepackt und jeder hat ein fremdes Geschenk vor sich.";
            } else {
                game.phase = Game.PHASE_TURN;
            }
        }
        StringBuilder msg = new StringBuilder("Admin hat den Spielstand bearbeitet.");
        if (game.isStarted()) {
            String distAfter = game.distribution();
            if (!distAfter.equals(distBefore)) msg.append(" Verteilung vorher: ").append(distBefore)
                    .append(" | nachher: ").append(distAfter).append('.');
            if (curBefore != game.current) msg.append(" Am Zug jetzt: ").append(game.players.get(game.current).name).append('.');
        }
        if (ownersChanged) msg.append(" Zuordnung der Besitzer wurde geändert.");
        game.log(msg.toString());
        store.touchAndSave(game);
        Dialogs.toast(this, "Änderungen gespeichert.");
        finish();
    }
}
