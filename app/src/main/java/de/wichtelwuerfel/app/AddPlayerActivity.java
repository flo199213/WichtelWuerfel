package de.wichtelwuerfel.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.TextView;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Add a player: name + secret gift colour.
 * Privacy: ALL colours are always shown – never hide already chosen ones, otherwise the
 * next player could deduce the colours of the players added before. Players draw their
 * printed colour tile blindly (shuffled, face down) and enter the colour they drew here.
 */
public class AddPlayerActivity extends Activity {

    private final SecureRandom rnd = new SecureRandom();
    private Store store;
    private Game game;
    private TileAdapter adapter;
    private AvatarView avatar;
    private EditText name;
    private long seed;
    private int chosen = -1;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setup(this, R.layout.activity_add_player);
        store = Store.get(this);
        game = store.currentGame();

        ((TextView) findViewById(R.id.topTitle)).setText("Neuer Spieler");
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        seed = b != null ? b.getLong("seed", rnd.nextLong()) : rnd.nextLong();
        chosen = b != null ? b.getInt("chosen", -1) : -1;
        avatar = (AvatarView) findViewById(R.id.avatar);
        avatar.setSeed(seed);
        avatar.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                seed = rnd.nextLong();
                avatar.setSeed(seed);
            }
        });
        name = (EditText) findViewById(R.id.name);

        // Always all colours, sorted by number – reveals nothing about other players
        List<Integer> all = new ArrayList<>();
        for (int i = 1; i <= GiftColors.COUNT; i++) all.add(i);
        adapter = new TileAdapter(this);
        adapter.setItems(all, null);
        adapter.setMarked(chosen);
        GridView grid = (GridView) findViewById(R.id.grid);
        grid.setAdapter(adapter);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                chosen = adapter.getItem(position);
                adapter.setMarked(chosen);
            }
        });

        findViewById(R.id.btnSave).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                save();
            }
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong("seed", seed);
        out.putInt("chosen", chosen);
    }

    private void save() {
        String n = name.getText().toString().trim();
        if (n.isEmpty()) {
            name.setError("Bitte einen Namen eingeben");
            name.requestFocus();
            return;
        }
        if (chosen < 0) {
            Dialogs.toast(this, "Bitte die Farbe deines Geschenks wählen.");
            return;
        }
        if (game.isStarted()) {
            Dialogs.toast(this, "Das Spiel läuft bereits.");
            finish();
            return;
        }
        if (game.isColorUsed(chosen)) {
            // Only happens on a mistake (each printed tile exists once). Do not say who has it.
            Dialogs.info(this, "Diese Nummer ist schon vergeben",
                    "Bitte prüfe die Nummer auf deiner gezogenen Kachel und tippe die richtige Farbe an. "
                            + "Falls doppelt gedruckt wurde: neue Kachel ziehen.");
            chosen = -1;
            adapter.setMarked(-1);
            return;
        }
        game.players.add(new Player(UUID.randomUUID().toString(), n, chosen, seed));
        game.log("Spieler hinzugefügt: " + n + " (Platz " + game.players.size() + ")");
        store.touchAndSave(game);
        Dialogs.toast(this, n + " ist dabei! Farbe bleibt geheim.");
        finish();
    }
}
