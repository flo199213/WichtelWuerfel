package de.wichtelwuerfel.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Ein Wichtelspiel inklusive komplettem Spielzustand. */
public final class Game {

    public static final String PHASE_SETUP = "SETUP";       // noch nicht gestartet
    public static final String PHASE_TURN = "TURN";         // Spieler wählt Geschenk-Farbe zum Würfeln
    public static final String PHASE_SWAP = "SWAP";         // 1 gewürfelt: Tauschpartner wählen
    public static final String PHASE_RESULT = "RESULT";     // Ergebnis wird angezeigt
    public static final String PHASE_FINISHED = "FINISHED"; // Spiel beendet

    public String id;
    public String name;
    public long createdAt;
    public long updatedAt;

    /** Spieler in Sitzreihenfolge (im Uhrzeigersinn). */
    public final List<Player> players = new ArrayList<>();

    /** giftAt.get(i) = Farb-ID des Geschenks, das vor Spieler i liegt. */
    public final List<Integer> giftAt = new ArrayList<>();
    /** Farb-IDs der ausgepackten Geschenke. */
    public final Set<Integer> unwrapped = new HashSet<>();

    public String phase = PHASE_SETUP;
    /** Index des Spielers, der am Zug ist (bzw. in Phase RESULT: der als nächstes dran ist). */
    public int current = 0;
    /** Index des Spielers, der zuletzt gewürfelt hat. */
    public int lastPlayer = -1;
    public int lastRoll = 0;
    public String lastText = "";
    /** In Phase SWAP: Farbe des Geschenks, das getauscht wird. */
    public int swapGift = -1;
    public int turns = 0;

    public boolean isStarted() {
        return !PHASE_SETUP.equals(phase);
    }

    public boolean isFinished() {
        return PHASE_FINISHED.equals(phase);
    }

    public Player playerById(String pid) {
        for (Player p : players) if (p.id.equals(pid)) return p;
        return null;
    }

    public boolean isColorUsed(int colorId) {
        for (Player p : players) if (p.colorId == colorId) return true;
        return false;
    }

    /** Sitzplatz, vor dem das Geschenk mit dieser Farbe liegt, oder -1. */
    public int seatOfGift(int colorId) {
        return giftAt.indexOf(colorId);
    }

    /** Index des Spielers, dem das Geschenk dieser Farbe gehört, oder -1. */
    public int ownerOfGift(int colorId) {
        for (int i = 0; i < players.size(); i++) if (players.get(i).colorId == colorId) return i;
        return -1;
    }

    /** Farb-IDs aller Geschenke im Spiel, aufsteigend nach Nummer. */
    public List<Integer> giftIdsSorted() {
        List<Integer> ids = new ArrayList<>();
        for (Player p : players) ids.add(p.colorId);
        java.util.Collections.sort(ids);
        return ids;
    }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", name);
        o.put("createdAt", createdAt);
        o.put("updatedAt", updatedAt);
        JSONArray ps = new JSONArray();
        for (Player p : players) ps.put(p.toJson());
        o.put("players", ps);
        JSONArray ga = new JSONArray();
        for (Integer g : giftAt) ga.put(g.intValue());
        o.put("giftAt", ga);
        JSONArray uw = new JSONArray();
        for (Integer u : unwrapped) uw.put(u.intValue());
        o.put("unwrapped", uw);
        o.put("phase", phase);
        o.put("current", current);
        o.put("lastPlayer", lastPlayer);
        o.put("lastRoll", lastRoll);
        o.put("lastText", lastText);
        o.put("swapGift", swapGift);
        o.put("turns", turns);
        return o;
    }

    static Game fromJson(JSONObject o) {
        Game g = new Game();
        g.id = o.optString("id");
        g.name = o.optString("name", "Wichtelrunde");
        g.createdAt = o.optLong("createdAt");
        g.updatedAt = o.optLong("updatedAt");
        JSONArray ps = o.optJSONArray("players");
        if (ps != null) for (int i = 0; i < ps.length(); i++) {
            JSONObject po = ps.optJSONObject(i);
            if (po != null) g.players.add(Player.fromJson(po));
        }
        JSONArray ga = o.optJSONArray("giftAt");
        if (ga != null) for (int i = 0; i < ga.length(); i++) g.giftAt.add(ga.optInt(i));
        JSONArray uw = o.optJSONArray("unwrapped");
        if (uw != null) for (int i = 0; i < uw.length(); i++) g.unwrapped.add(uw.optInt(i));
        g.phase = o.optString("phase", PHASE_SETUP);
        g.current = o.optInt("current", 0);
        g.lastPlayer = o.optInt("lastPlayer", -1);
        g.lastRoll = o.optInt("lastRoll", 0);
        g.lastText = o.optString("lastText", "");
        g.swapGift = o.optInt("swapGift", -1);
        g.turns = o.optInt("turns", 0);
        g.repair();
        return g;
    }

    /** Stellt sicher, dass der gespeicherte Zustand konsistent ist (z. B. nach Bearbeitung). */
    void repair() {
        if (!isStarted()) return;
        boolean ok = giftAt.size() == players.size();
        if (ok) {
            Set<Integer> owners = new HashSet<>();
            for (Player p : players) owners.add(p.colorId);
            Set<Integer> placed = new HashSet<>(giftAt);
            ok = owners.equals(placed) && placed.size() == players.size();
        }
        if (!ok) {
            giftAt.clear();
            for (Player p : players) giftAt.add(p.colorId);
        }
        if (players.isEmpty()) {
            phase = PHASE_SETUP;
            current = 0;
        } else if (current < 0 || current >= players.size()) {
            current = 0;
        }
    }
}
