package de.wichtelwuerfel.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Ein Wichtelspiel inklusive komplettem Spielzustand und Protokoll. */
public final class Game {

    public static final String PHASE_SETUP = "SETUP";       // noch nicht gestartet
    public static final String PHASE_TURN = "TURN";         // Spieler wählt Geschenk (Pool oder vor sich) zum Würfeln
    public static final String PHASE_SWAP = "SWAP";         // 1 gewürfelt: Tauschpartner wählen
    public static final String PHASE_PICK = "PICK";         // 6 gewürfelt, Pool nicht leer: Geschenk aus dem Pool wählen
    public static final String PHASE_RESULT = "RESULT";     // Ergebnis wird angezeigt
    public static final String PHASE_FINISHED = "FINISHED"; // Spiel beendet

    /** Markierung für "vor diesem Spieler liegt (noch) kein Geschenk" – Status "Unbekannt". */
    public static final int NONE = -1;

    private static final int MAX_LOG = 20000;

    /** Ein Protokolleintrag. */
    public static final class LogEntry {
        public final long time;
        public final String text;

        LogEntry(long time, String text) {
            this.time = time;
            this.text = text;
        }
    }

    public String id;
    public String name;
    public long createdAt;
    public long updatedAt;

    /** Spieler in Sitzreihenfolge (im Uhrzeigersinn). */
    public final List<Player> players = new ArrayList<>();

    /** giftAt.get(i) = Farb-ID des Geschenks vor Spieler i, oder {@link #NONE} (noch keins genommen). */
    public final List<Integer> giftAt = new ArrayList<>();
    /** Farb-IDs der ausgepackten Geschenke. */
    public final Set<Integer> unwrapped = new HashSet<>();
    /** IDs der Spieler, die schon mindestens einmal ausgepackt haben. */
    public final Set<String> unwrappedBy = new HashSet<>();
    /** Protokoll aller Vorgänge – bleibt bis zum Löschen des Spiels erhalten. */
    public final List<LogEntry> log = new ArrayList<>();

    public String phase = PHASE_SETUP;
    /** Index des Spielers, der am Zug ist (bzw. in Phase RESULT: der als nächstes dran ist). */
    public int current = 0;
    /** Index des Spielers, der zuletzt gewürfelt hat. */
    public int lastPlayer = -1;
    public int lastRoll = 0;
    public String lastText = "";
    /** Kurzform des letzten Ergebnisses für die Anzeige unter den Kacheln, z. B. "Anna: 4 – alle nach links". */
    public String lastShort = "";

    /** Abschluss-Ansage am Spielende (kommt nach Pause und Gewinner-Melodie). */
    public static final String END_TEXT =
            "Alle Geschenke sind ausgepackt und jeder hat ein Geschenk – das Spiel ist beendet! Viel Freude mit euren Geschenken!";
    /** In Phase SWAP: Farbe des Geschenks, das getauscht wird. */
    public int swapGift = -1;
    public int turns = 0;
    /** Aktive Spielzeit in Millisekunden (nur während der Spielbildschirm offen ist). */
    public long playMillis = 0;
    /** Würfe in Folge ohne 6 (für die Garantie-6). */
    public int rollsWithoutSix = 0;

    public boolean isStarted() {
        return !PHASE_SETUP.equals(phase);
    }

    public boolean isFinished() {
        return PHASE_FINISHED.equals(phase);
    }

    public void log(String text) {
        log.add(new LogEntry(System.currentTimeMillis(), text));
        if (log.size() > MAX_LOG) log.subList(0, log.size() - MAX_LOG).clear();
    }

    public boolean isColorUsed(int colorId) {
        for (Player p : players) if (p.colorId == colorId) return true;
        return false;
    }

    /** Sitzplatz, vor dem das Geschenk mit dieser Farbe liegt, oder -1 (im Pool / unbekannt). */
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

    /** Geschenke, die noch im Pool liegen (keinem Spieler zugeteilt), sortiert. */
    public List<Integer> poolGifts() {
        List<Integer> ids = giftIdsSorted();
        ids.removeAll(giftAt);
        return ids;
    }

    /** Geschenke, die vor einem Spieler liegen, sortiert. */
    public List<Integer> tableGifts() {
        List<Integer> ids = giftIdsSorted();
        ids.retainAll(giftAt);
        return ids;
    }

    /** Kurzbezeichnung eines Geschenks, z. B. "Geschenk 5 (Orange)". */
    public static String giftLabel(int colorId) {
        GiftColors.GiftColor c = GiftColors.byId(colorId);
        return "Geschenk " + c.id + " (" + c.name + ")";
    }

    /** Öffentlich sichtbare Verteilung, z. B. "Anna: 5 · Ben: ? · Carl: 3*" (* = ausgepackt). */
    public String distribution() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < players.size(); i++) {
            if (i > 0) sb.append(" · ");
            sb.append(players.get(i).name).append(": ");
            int g = i < giftAt.size() ? giftAt.get(i) : NONE;
            if (g == NONE) sb.append('?');
            else {
                sb.append(g);
                if (unwrapped.contains(g)) sb.append('*');
            }
        }
        return sb.toString();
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
        JSONArray ub = new JSONArray();
        for (String s : unwrappedBy) ub.put(s);
        o.put("unwrappedBy", ub);
        o.put("phase", phase);
        o.put("current", current);
        o.put("lastPlayer", lastPlayer);
        o.put("lastRoll", lastRoll);
        o.put("lastText", lastText);
        o.put("lastShort", lastShort);
        o.put("swapGift", swapGift);
        o.put("turns", turns);
        o.put("playMillis", playMillis);
        o.put("noSix", rollsWithoutSix);
        JSONArray lg = new JSONArray();
        for (LogEntry e : log) {
            JSONObject le = new JSONObject();
            le.put("t", e.time);
            le.put("m", e.text);
            lg.put(le);
        }
        o.put("log", lg);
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
        if (ga != null) for (int i = 0; i < ga.length(); i++) g.giftAt.add(ga.optInt(i, NONE));
        JSONArray uw = o.optJSONArray("unwrapped");
        if (uw != null) for (int i = 0; i < uw.length(); i++) g.unwrapped.add(uw.optInt(i));
        JSONArray ub = o.optJSONArray("unwrappedBy");
        if (ub != null) for (int i = 0; i < ub.length(); i++) g.unwrappedBy.add(ub.optString(i));
        g.phase = o.optString("phase", PHASE_SETUP);
        g.current = o.optInt("current", 0);
        g.lastPlayer = o.optInt("lastPlayer", -1);
        g.lastRoll = o.optInt("lastRoll", 0);
        g.lastText = o.optString("lastText", "");
        g.lastShort = o.optString("lastShort", "");
        g.swapGift = o.optInt("swapGift", -1);
        g.turns = o.optInt("turns", 0);
        g.playMillis = o.optLong("playMillis", 0);
        g.rollsWithoutSix = o.optInt("noSix", 0);
        JSONArray lg = o.optJSONArray("log");
        if (lg != null) for (int i = 0; i < lg.length(); i++) {
            JSONObject le = lg.optJSONObject(i);
            if (le != null) g.log.add(new LogEntry(le.optLong("t"), le.optString("m")));
        }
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
            Set<Integer> seen = new HashSet<>();
            for (Integer gi : giftAt) {
                if (gi == NONE) continue;
                if (!owners.contains(gi) || !seen.add(gi)) {
                    ok = false;
                    break;
                }
            }
        }
        if (!ok) {
            // Unklarer Zustand: alles zurück in den Pool
            giftAt.clear();
            for (int i = 0; i < players.size(); i++) giftAt.add(NONE);
            unwrapped.clear();
        }
        unwrapped.retainAll(giftAt); // ausgepackt kann nur sein, was vor jemandem liegt
        if (players.isEmpty()) {
            phase = PHASE_SETUP;
            current = 0;
        } else if (current < 0 || current >= players.size()) {
            current = 0;
        }
    }
}
