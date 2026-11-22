package de.wichtelwuerfel.app;

import java.security.SecureRandom;
import java.util.Collections;
import java.util.Random;

/**
 * Spielregeln des Wichtel-Würfelspiels.
 *
 * Sitzordnung: Die Spielerliste entspricht der Reihenfolge am Tisch im Uhrzeigersinn.
 * Der nächste Spieler in der Liste ist damit jeweils der linke Nachbar.
 * "Nach links weitergeben" = jedes Geschenk wandert zum nächsten Spieler in der Liste,
 * "nach rechts weitergeben" = zum vorherigen Spieler.
 */
public final class GameEngine {

    private static final Random RANDOM = new SecureRandom();

    private GameEngine() {
    }

    public static String actionText(int roll) {
        switch (roll) {
            case 1: return "Geschenk gegen ein beliebiges anderes tauschen!";
            case 2:
            case 4: return "Alle Geschenke nach links eins weiter!";
            case 3:
            case 5: return "Alle Geschenke nach rechts eins weiter!";
            case 6: return "Du darfst das Geschenk auspacken!";
            default: return "";
        }
    }

    /** Startet das Spiel: Jeder hat zu Beginn sein eigenes Geschenk vor sich liegen. */
    public static void start(Game g) {
        g.giftAt.clear();
        for (Player p : g.players) g.giftAt.add(p.colorId);
        g.unwrapped.clear();
        g.current = 0;
        g.lastPlayer = -1;
        g.lastRoll = 0;
        g.lastText = "";
        g.swapGift = -1;
        g.turns = 0;
        g.phase = Game.PHASE_TURN;
    }

    /** Setzt das Spiel auf "nicht gestartet" zurück (Spieler bleiben erhalten). */
    public static void reset(Game g) {
        start(g);
        g.phase = Game.PHASE_SETUP;
    }

    /** Darf mit diesem Geschenk eine 6 gewürfelt werden? */
    public static boolean sixAllowed(Game g, int seat, int giftColor) {
        boolean own = g.players.get(seat).colorId == giftColor;
        boolean alreadyOpen = g.unwrapped.contains(giftColor);
        return !own && !alreadyOpen;
    }

    /**
     * Der Spieler am Zug hat die Farbe des Geschenks vor sich angetippt: würfeln und anwenden.
     * Weicht die angetippte Farbe vom gespeicherten Zustand ab, wird der Zustand an die
     * Realität am Tisch angepasst (Tausch der beiden Geschenke).
     *
     * @return gewürfelte Zahl
     */
    public static int roll(Game g, int tappedGift) {
        int p = g.current;
        syncGiftInFront(g, p, tappedGift);

        int roll = sixAllowed(g, p, tappedGift) ? 1 + RANDOM.nextInt(6) : 1 + RANDOM.nextInt(5);
        String name = g.players.get(p).name;
        g.lastPlayer = p;
        g.lastRoll = roll;
        g.turns++;
        String head = name + " würfelt die " + roll + ". " + actionText(roll);

        switch (roll) {
            case 1:
                g.swapGift = tappedGift;
                g.phase = Game.PHASE_SWAP;
                g.lastText = head;
                return roll;
            case 2:
            case 4:
                rotateLeft(g);
                break;
            case 3:
            case 5:
                rotateRight(g);
                break;
            case 6:
                g.unwrapped.add(tappedGift);
                break;
            default:
                break;
        }
        finishTurn(g, head);
        return roll;
    }

    /**
     * Abschluss des Tauschs nach einer 1.
     *
     * @param otherGift Farbe des Geschenks, gegen das getauscht wurde, oder -1 für "nicht getauscht"
     */
    public static void swap(Game g, int otherGift) {
        int p = g.lastPlayer >= 0 ? g.lastPlayer : g.current;
        String name = g.players.get(p).name;
        String head;
        if (otherGift >= 0 && otherGift != g.giftAt.get(p)) {
            int q = g.seatOfGift(otherGift);
            if (q >= 0) {
                Collections.swap(g.giftAt, p, q);
            }
            head = name + " würfelt die 1 und hat getauscht.";
        } else {
            head = name + " würfelt die 1 und behält das Geschenk.";
        }
        g.swapGift = -1;
        finishTurn(g, head);
    }

    private static void finishTurn(Game g, String head) {
        int n = g.players.size();
        int next = (g.lastPlayer + 1) % n;
        if (isOver(g)) {
            g.phase = Game.PHASE_FINISHED;
            g.lastText = head + " Das war das letzte Geschenk – das Spiel ist beendet! Viel Freude mit euren Geschenken!";
        } else {
            g.current = next;
            g.phase = Game.PHASE_RESULT;
            String extra = "";
            if (g.unwrapped.size() == n) {
                extra = " Alle Geschenke sind ausgepackt, aber noch hat nicht jeder ein fremdes Geschenk – es geht weiter!";
            }
            g.lastText = head + extra + " Danach ist " + g.players.get(next).name + " am Zug…";
        }
    }

    /** Ergebnis wurde angezeigt -> nächster Spieler wählt sein Geschenk. */
    public static void continueAfterResult(Game g) {
        if (Game.PHASE_RESULT.equals(g.phase)) g.phase = Game.PHASE_TURN;
    }

    /** Spielende: alle Geschenke ausgepackt und niemand hat sein eigenes Geschenk vor sich. */
    public static boolean isOver(Game g) {
        if (g.players.isEmpty()) return false;
        if (g.unwrapped.size() < g.players.size()) return false;
        for (int i = 0; i < g.players.size(); i++) {
            if (g.giftAt.get(i) == g.players.get(i).colorId) return false;
        }
        return true;
    }

    /** Jedes Geschenk wandert zum linken Nachbarn (nächster Spieler in der Liste). */
    static void rotateLeft(Game g) {
        if (g.giftAt.size() > 1) Collections.rotate(g.giftAt, 1);
    }

    /** Jedes Geschenk wandert zum rechten Nachbarn (vorheriger Spieler in der Liste). */
    static void rotateRight(Game g) {
        if (g.giftAt.size() > 1) Collections.rotate(g.giftAt, -1);
    }

    private static void syncGiftInFront(Game g, int seat, int gift) {
        if (g.giftAt.get(seat) == gift) return;
        int q = g.seatOfGift(gift);
        if (q >= 0) Collections.swap(g.giftAt, seat, q);
    }
}
