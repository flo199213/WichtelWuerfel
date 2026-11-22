package de.wichtelwuerfel.app;

import org.json.JSONException;
import org.json.JSONObject;

/** Ein Spieler am Tisch. Die Farbe (colorId) ist geheim und wird im Spiel nie angezeigt. */
public final class Player {
    public String id;
    public String name;
    public int colorId;
    public long avatarSeed;

    public Player(String id, String name, int colorId, long avatarSeed) {
        this.id = id;
        this.name = name;
        this.colorId = colorId;
        this.avatarSeed = avatarSeed;
    }

    JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", name);
        o.put("color", colorId);
        o.put("avatar", avatarSeed);
        return o;
    }

    static Player fromJson(JSONObject o) {
        return new Player(o.optString("id"), o.optString("name"), o.optInt("color", 1), o.optLong("avatar", 0));
    }
}
