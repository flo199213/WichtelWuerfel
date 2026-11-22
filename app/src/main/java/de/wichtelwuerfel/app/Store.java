package de.wichtelwuerfel.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.AtomicFile;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Lokale Speicherung aller Spiele (JSON-Datei, atomar geschrieben) und der Einstellungen.
 * Nach jeder Aktion wird gespeichert, damit das Spiel jederzeit fortgesetzt werden kann.
 */
public final class Store {

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final String FILE = "games.json";
    private static final String PREFS = "wichtel_prefs";

    public static final String FONT_ARCHIVO = "archivo";
    public static final String FONT_COMIC = "comic";
    public static final String FONT_ANTON = "anton";

    private static Store instance;

    private final Context app;
    private final SharedPreferences prefs;
    private final List<Game> games = new ArrayList<>();

    public static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c.getApplicationContext());
        return instance;
    }

    private Store(Context app) {
        this.app = app;
        this.prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        load();
    }

    // ------------------------------------------------------------------ Spiele

    private void load() {
        games.clear();
        AtomicFile f = new AtomicFile(new File(app.getFilesDir(), FILE));
        try {
            InputStream in = f.openRead();
            try {
                ByteArrayOutputStream bos = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
                JSONObject root = new JSONObject(new String(bos.toByteArray(), UTF8));
                JSONArray arr = root.optJSONArray("games");
                if (arr != null) for (int i = 0; i < arr.length(); i++) {
                    JSONObject o = arr.optJSONObject(i);
                    if (o != null) games.add(Game.fromJson(o));
                }
            } finally {
                in.close();
            }
        } catch (Exception ignored) {
            // Noch keine Datei vorhanden oder unlesbar -> leer starten.
        }
    }

    /** Speichert alle Spiele sofort und atomar. */
    public synchronized void save() {
        AtomicFile f = new AtomicFile(new File(app.getFilesDir(), FILE));
        FileOutputStream out = null;
        try {
            JSONArray arr = new JSONArray();
            for (Game g : games) arr.put(g.toJson());
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("games", arr);
            out = f.startWrite();
            out.write(root.toString().getBytes(UTF8));
            f.finishWrite(out);
        } catch (Exception e) {
            if (out != null) f.failWrite(out);
        }
    }

    public void touchAndSave(Game g) {
        g.updatedAt = System.currentTimeMillis();
        save();
    }

    /** Alle Spiele, neueste zuerst. */
    public List<Game> games() {
        List<Game> copy = new ArrayList<>(games);
        Collections.sort(copy, new Comparator<Game>() {
            @Override
            public int compare(Game a, Game b) {
                return Long.compare(b.createdAt, a.createdAt);
            }
        });
        return copy;
    }

    public Game byId(String id) {
        if (id == null) return null;
        for (Game g : games) if (g.id.equals(id)) return g;
        return null;
    }

    public Game newGame() {
        Game g = new Game();
        g.id = UUID.randomUUID().toString();
        g.createdAt = System.currentTimeMillis();
        g.updatedAt = g.createdAt;
        g.name = "Wichtelrunde " + (games.size() + 1);
        games.add(g);
        setCurrentGameId(g.id);
        save();
        return g;
    }

    public void deleteGame(Game g) {
        games.remove(g);
        if (g.id.equals(prefs.getString("currentGame", null))) {
            prefs.edit().remove("currentGame").apply();
        }
        save();
    }

    /** Das aktuell geladene / zuletzt geladene Spiel. Legt bei Bedarf ein neues an. */
    public Game currentGame() {
        Game g = byId(prefs.getString("currentGame", null));
        if (g == null) {
            List<Game> all = games();
            if (!all.isEmpty()) {
                g = all.get(0);
                setCurrentGameId(g.id);
            } else {
                g = newGame();
            }
        }
        return g;
    }

    public String currentGameId() {
        return prefs.getString("currentGame", null);
    }

    public void setCurrentGameId(String id) {
        prefs.edit().putString("currentGame", id).apply();
    }

    // ------------------------------------------------------------ Einstellungen

    /** Anzeigedauer des Würfelergebnisses in Sekunden. */
    public int resultSeconds() {
        return prefs.getInt("resultSeconds", 7);
    }

    public void setResultSeconds(int s) {
        prefs.edit().putInt("resultSeconds", s).apply();
    }

    /** Vorlesegeschwindigkeit (1.0 = normal). */
    public float speechRate() {
        return prefs.getFloat("speechRate", 1.0f);
    }

    public void setSpeechRate(float r) {
        prefs.edit().putFloat("speechRate", r).apply();
    }

    public boolean speechEnabled() {
        return prefs.getBoolean("speechOn", true);
    }

    public void setSpeechEnabled(boolean on) {
        prefs.edit().putBoolean("speechOn", on).apply();
    }

    public String displayFont() {
        return prefs.getString("font", FONT_ARCHIVO);
    }

    public void setDisplayFont(String f) {
        prefs.edit().putString("font", f).apply();
        Ui.resetFonts();
    }

    // ----------------------------------------------------------- Admin-Passwort

    public boolean hasAdminPassword() {
        return prefs.contains("adminHash");
    }

    public void setAdminPassword(String pw) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        String s = Base64.encodeToString(salt, Base64.NO_WRAP);
        prefs.edit().putString("adminSalt", s).putString("adminHash", hash(s, pw)).apply();
    }

    public boolean checkAdminPassword(String pw) {
        String s = prefs.getString("adminSalt", "");
        String h = prefs.getString("adminHash", null);
        return h != null && h.equals(hash(s, pw));
    }

    private static String hash(String salt, String pw) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest((salt + ":" + pw).getBytes(UTF8));
            for (int i = 0; i < 5000; i++) d = md.digest(d);
            return Base64.encodeToString(d, Base64.NO_WRAP);
        } catch (Exception e) {
            return pw;
        }
    }
}
