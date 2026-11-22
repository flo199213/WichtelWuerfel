package de.wichtelwuerfel.app;

import android.graphics.Color;

/**
 * Interne Liste "netter" Geschenkfarben. Die Farben sind so gewählt, dass sie
 * sich deutlich unterscheiden; zusätzlich trägt jede Farbe eine feste Nummer,
 * die in der Mitte jeder Kachel angezeigt bzw. gedruckt wird.
 * Die Reihenfolge ist so sortiert, dass kleine Runden die eindeutigsten Farben bekommen.
 */
public final class GiftColors {

    public static final class GiftColor {
        public final int id;        // = Nummer auf der Kachel (1..N)
        public final String name;
        public final int argb;

        GiftColor(int id, String name, int argb) {
            this.id = id;
            this.name = name;
            this.argb = argb;
        }

        /** Gut lesbare Textfarbe (Schwarz oder Weiß) für diese Kachelfarbe. */
        public int textColor() {
            return isLight(argb) ? 0xFF1E1A2B : 0xFFFFFFFF;
        }
    }

    private static final GiftColor[] ALL = {
            new GiftColor(1, "Rot", 0xFFE53935),
            new GiftColor(2, "Königsblau", 0xFF1E4FD8),
            new GiftColor(3, "Gelb", 0xFFFDD835),
            new GiftColor(4, "Dunkelgrün", 0xFF2E7D32),
            new GiftColor(5, "Orange", 0xFFFB8C00),
            new GiftColor(6, "Lila", 0xFF8E24AA),
            new GiftColor(7, "Türkis", 0xFF00B8C8),
            new GiftColor(8, "Pink", 0xFFFF4FA3),
            new GiftColor(9, "Braun", 0xFF7B5137),
            new GiftColor(10, "Schwarz", 0xFF212121),
            new GiftColor(11, "Weiß", 0xFFFAFAFA),
            new GiftColor(12, "Hellgrün", 0xFF9BD65B),
            new GiftColor(13, "Himmelblau", 0xFF8FCBFF),
            new GiftColor(14, "Grau", 0xFF9E9E9E),
            new GiftColor(15, "Bordeaux", 0xFF8A1538),
            new GiftColor(16, "Rosa", 0xFFF9C6DA),
            new GiftColor(17, "Oliv", 0xFF7E7A16),
            new GiftColor(18, "Lavendel", 0xFFBBA6EE),
            new GiftColor(19, "Apricot", 0xFFFFB48A),
            new GiftColor(20, "Navy", 0xFF14215A),
            new GiftColor(21, "Mint", 0xFFB4F0D7),
            new GiftColor(22, "Petrol", 0xFF0B6A6E),
            new GiftColor(23, "Ocker", 0xFFC9971C),
            new GiftColor(24, "Beige", 0xFFE6D5B8),
    };

    public static final int COUNT = ALL.length;

    private GiftColors() {
    }

    public static GiftColor byId(int id) {
        for (GiftColor c : ALL) {
            if (c.id == id) return c;
        }
        return ALL[0];
    }

    /** Farbe an Position index (0-basiert) in der Standardreihenfolge. */
    public static GiftColor at(int index) {
        return ALL[index];
    }

    /** Vereinfachte Helligkeit 0..1. */
    public static float luminance(int argb) {
        double r = Color.red(argb) / 255.0, g = Color.green(argb) / 255.0, b = Color.blue(argb) / 255.0;
        return (float) (0.2126 * r + 0.7152 * g + 0.0722 * b);
    }

    public static boolean isLight(int argb) {
        return luminance(argb) > 0.6f;
    }

    public static int darken(int color, float f) {
        int a = color >>> 24;
        int rr = (int) (((color >> 16) & 0xFF) * f);
        int gg = (int) (((color >> 8) & 0xFF) * f);
        int bb = (int) ((color & 0xFF) * f);
        return (a << 24) | (rr << 16) | (gg << 8) | bb;
    }
}
