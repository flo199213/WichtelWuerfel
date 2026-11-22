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
 * Neuen Spieler anlegen: Name + geheime Geschenkfarbe.
 * Bereits vergebene Farben werden ausgeblendet; wer welche Farbe hat, wird nie angezeigt.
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

        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < GiftColors.COUNT; i++) {
            int id = GiftColors.at(i).id;
            if (!game.isColorUsed(id)) free.add(id);
        }
        adapter = new TileAdapter(this);
        adapter.setItems(free, null);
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
        if (game.isStarted() || game.isColorUsed(chosen)) {
            Dialogs.toast(this, "Diese Farbe ist nicht mehr verfügbar.");
            finish();
            return;
        }
        game.players.add(new Player(UUID.randomUUID().toString(), n, chosen, seed));
        game.log("Spieler hinzugefügt: " + n + " (Platz " + game.players.size() + ")");
        store.touchAndSave(game);
        Dialogs.toast(this, n + " ist dabei! Farbe bleibt geheim.");
        finish();
    }
}
