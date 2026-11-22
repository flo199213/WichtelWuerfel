package de.wichtelwuerfel.app;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Spielregeln des Wichtel-Würfelspiels.
 *
 * Sitzordnung: Die Spielerliste entspricht der Reihenfolge am Tisch im Uhrzeigersinn.
 * Der nächste Spieler in der Liste ist damit jeweils der linke Nachbar.
 * "Nach links weitergeben" = jedes Geschenk wandert zum nächsten Spieler in der Liste,
 * "nach rechts weitergeben" = zum vorherigen Spieler.
 *
 * Start: Alle Geschenke liegen in der Mitte (Pool), alle Plätze sind "unbekannt" (leer).
 * Solange der Pool nicht leer ist, bedeutet eine 6: "Du darfst dir ein Geschenk aus dem Pool aussuchen"
 * (wer schon eins hat, darf es gegen eins aus dem Pool tauschen). Ausgepackt wird erst,
 * wenn alle Geschenke verteilt sind.
 */
public final class GameEngine {

    private static final Random RANDOM = new SecureRandom();

    /** Einstellbare Würfel-Regeln (aus den Optionen). */
    public static final class Rules {
        /** Steigende 6-Wahrscheinlichkeit aktiv? */
        public boolean boostOn = true;
        /** Ab dieser aktiven Spielzeit steigt die Chance (ms). */
        public long boostStartMs = 20 * 60_000L;
        /** Intervall für jede weitere Steigerung (ms). */
        public long boostIntervalMs = 5 * 60_000L;
        /** Steigerung je Intervall in Prozentpunkten. */
        public float boostStepPct = 3f;
        /** Obergrenze der 6-Wahrscheinlichkeit in Prozent. */
        public float boostMaxPct = 50f;
        /** Garantie-6: nach so vielen Würfen ohne 6 kommt beim nächsten möglichen Wurf eine 6 (0 = aus). */
        public int pityAfter = 10;
        /** Chance auf die 6 in der Verteilphase (Pool nicht leer), in Prozent. */
        public float poolSixPct = 35f;
        /** Bonus für Spieler, die noch nie ausgepackt haben. */
        public boolean newbieOn = true;
        public float newbieFactor = 1.10f;
        /** Aktive Spielzeit bis jetzt (ms). */
        public long elapsedMs = 0;
    }

    private GameEngine() {
    }

    /** Linker Nachbar = nächster Spieler in der Liste (Uhrzeigersinn). */
    public static int leftNeighbor(Game g, int seat) {
        return (seat + 1) % g.players.size();
    }

    /** Rechter Nachbar = vorheriger Spieler in der Liste. */
    public static int rightNeighbor(Game g, int seat) {
        int n = g.players.size();
        return (seat - 1 + n) % n;
    }

    /**
     * Ansagetext für eine Augenzahl.
     *
     * @param seat        Spieler, der würfelt (für die Nachbar-Namen bei 2 und 3)
     * @param poolPhase   Pool ist noch nicht leer (6 = aussuchen statt auspacken)
     * @param hasGift     Spieler hat schon ein Geschenk vor sich
     */
    public static String actionText(Game g, int seat, int roll, boolean poolPhase, boolean hasGift) {
        if (roll == 6 && poolPhase) {
            return hasGift ? "Du darfst dein Geschenk gegen eins aus dem Pool tauschen!"
                    : "Du darfst dir ein Geschenk aus dem Pool aussuchen!";
        }
        switch (roll) {
            case 1: return "Geschenk gegen ein beliebiges anderes tauschen!";
            case 2: return "Geschenk mit " + g.players.get(rightNeighbor(g, seat)).name + " tauschen!";
            case 3: return "Geschenk mit " + g.players.get(leftNeighbor(g, seat)).name + " tauschen!";
            case 4: return "Alle Geschenke nach links eins weiter!";
            case 5: return "Alle Geschenke nach rechts eins weiter!";
            case 6: return "Du darfst das Geschenk auspacken!";
            default: return "";
        }
    }

    // ------------------------------------------------------------- Start/Reset

    /** Startet das Spiel: Alle Geschenke liegen im Pool, niemand hat schon eins vor sich. */
    public static void start(Game g) {
        clearState(g);
        g.phase = Game.PHASE_TURN;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < g.players.size(); i++) {
            if (i > 0) sb.append(", ");
            sb.append(i + 1).append(". ").append(g.players.get(i).name);
        }
        g.log("Spiel gestartet mit " + g.players.size() + " Spielern (Sitzreihenfolge im Uhrzeigersinn): " + sb
                + ". Alle Geschenke liegen im Pool.");
    }

    /** Setzt das Spiel auf "nicht gestartet" zurück (Spieler bleiben erhalten). */
    public static void reset(Game g) {
        clearState(g);
        g.phase = Game.PHASE_SETUP;
        g.log("Spiel zurückgesetzt (Admin).");
    }

    private static void clearState(Game g) {
        g.giftAt.clear();
        for (int i = 0; i < g.players.size(); i++) g.giftAt.add(Game.NONE);
        g.unwrapped.clear();
        g.unwrappedBy.clear();
        g.current = 0;
        g.lastPlayer = -1;
        g.lastRoll = 0;
        g.lastText = "";
        g.lastShort = "";
        g.swapGift = -1;
        g.turns = 0;
        g.playMillis = 0;
        g.rollsWithoutSix = 0;
    }

    // --------------------------------------------------------------- Abfragen

    /** Hat der Spieler am Zug (laut App) noch kein Geschenk vor sich? */
    public static boolean hasNoGift(Game g) {
        return g.giftAt.get(g.current) == Game.NONE;
    }

    /** Liegen noch Geschenke im Pool? */
    public static boolean poolPhase(Game g) {
        return !g.poolGifts().isEmpty();
    }

    /**
     * Kacheln, die der Spieler am Zug antippen kann: alle Geschenke auf dem Tisch und –
     * solange der Pool nicht leer ist – die Kachel "Kein Geschenk" ({@link GiftTileView#NO_GIFT}).
     */
    public static List<Integer> turnChoices(Game g) {
        List<Integer> ids = new ArrayList<>();
        if (poolPhase(g)) ids.add(GiftTileView.NO_GIFT);
        ids.addAll(g.tableGifts());
        return ids;
    }

    /** Mögliche Tauschpartner nach einer 1: alle anderen Geschenke auf dem Tisch. */
    public static List<Integer> swapTargets(Game g) {
        List<Integer> ids = new ArrayList<>(g.tableGifts());
        ids.remove(Integer.valueOf(g.swapGift));
        return ids;
    }

    /** Darf mit diesem Geschenk eine 6 gewürfelt werden? */
    public static boolean sixAllowed(Game g, int seat, int giftColor) {
        boolean own = g.players.get(seat).colorId == giftColor;
        boolean alreadyOpen = g.unwrapped.contains(giftColor);
        return !own && !alreadyOpen;
    }

    public static boolean allUnwrapped(Game g) {
        return !g.players.isEmpty() && g.unwrapped.size() >= g.players.size();
    }

    /** Spielende: alle Geschenke ausgepackt und niemand hat sein eigenes Geschenk vor sich. */
    public static boolean isOver(Game g) {
        if (!allUnwrapped(g)) return false;
        for (int i = 0; i < g.players.size(); i++) {
            int gi = g.giftAt.get(i);
            if (gi == Game.NONE || gi == g.players.get(i).colorId) return false;
        }
        return true;
    }

    /** Wahrscheinlichkeit für eine 6 (0..1), falls sie für diesen Spieler erlaubt ist. */
    public static double sixProbability(Game g, int seat, Rules r) {
        double p = 1.0 / 6.0;
        if (r.boostOn && r.boostIntervalMs > 0 && r.elapsedMs >= r.boostStartMs) {
            long steps = 1 + (r.elapsedMs - r.boostStartMs) / r.boostIntervalMs;
            p += steps * r.boostStepPct / 100.0;
            p = Math.min(p, Math.max(1.0 / 6.0, r.boostMaxPct / 100.0));
        }
        if (r.newbieOn && !g.unwrappedBy.contains(g.players.get(seat).id)) {
            p *= Math.max(1.0, r.newbieFactor);
        }
        return Math.min(p, 0.9);
    }

    // ---------------------------------------------------------------- Würfeln

    /**
     * Der Spieler am Zug hat ein Geschenk angetippt (aus dem Pool genommen bzw. das vor ihm liegende):
     * würfeln und das Ergebnis anwenden.
     *
     * @return gewürfelte Zahl
     */
    public static int roll(Game g, int tappedGift, Rules rules) {
        int p = g.current;
        String name = g.players.get(p).name;
        if (tappedGift == GiftTileView.NO_GIFT) tappedGift = Game.NONE;
        takeOrSync(g, p, tappedGift);
        boolean pool = poolPhase(g);
        boolean hasGift = tappedGift != Game.NONE;

        boolean steered = !pool && allUnwrapped(g) && !isOver(g);
        double[] pr = probabilities(g, p, tappedGift, rules);
        boolean pity = pr[6] >= 1.0 && pityDue(g, rules);
        int roll = sample(pr);
        if (roll == 6) g.rollsWithoutSix = 0;
        else g.rollsWithoutSix++;

        g.lastPlayer = p;
        g.lastRoll = roll;
        g.turns++;
        String head = name + " würfelt die " + roll + ". " + actionText(g, p, roll, pool, hasGift);
        String logHead = "Zug " + g.turns + ": " + name + " würfelt die " + roll
                + (hasGift ? " mit " + Game.giftLabel(tappedGift) : " (ohne Geschenk)")
                + (steered ? " (Endspiel: Würfel gesteuert für das schnellste Spielende)" : "")
                + (pity ? " (Garantie-6 nach " + rules.pityAfter + " Würfen ohne 6)" : "");

        g.lastShort = name + ": " + roll + " – " + shortAction(g, p, roll, pool, tappedGift);
        if (roll == 6 && pool) {
            g.phase = Game.PHASE_PICK;
            g.lastText = head;
            g.log(logHead + " → darf " + (hasGift ? "gegen ein Geschenk aus dem Pool tauschen." : "sich ein Geschenk aus dem Pool aussuchen."));
            return roll;
        }

        switch (roll) {
            case 1:
                g.swapGift = tappedGift; // Game.NONE, wenn ohne Geschenk
                g.phase = Game.PHASE_SWAP;
                g.lastText = head;
                g.log(logHead + " → darf tauschen.");
                return roll;
            case 2:
            case 3: {
                int q = roll == 2 ? rightNeighbor(g, p) : leftNeighbor(g, p);
                Collections.swap(g.giftAt, p, q);
                g.log(logHead + " → tauscht mit " + (roll == 2 ? "dem rechten" : "dem linken") + " Nachbarn "
                        + g.players.get(q).name + ". Verteilung: " + g.distribution());
                break;
            }
            case 4:
                rotateLeft(g);
                g.log(logHead + " → alle Geschenke nach links. Verteilung: " + g.distribution());
                break;
            case 5:
                rotateRight(g);
                g.log(logHead + " → alle Geschenke nach rechts. Verteilung: " + g.distribution());
                break;
            case 6:
                g.unwrapped.add(tappedGift);
                g.unwrappedBy.add(g.players.get(p).id);
                g.log(logHead + " → packt " + Game.giftLabel(tappedGift) + " aus ("
                        + g.unwrapped.size() + " von " + g.players.size() + " ausgepackt).");
                if (allUnwrapped(g) && !isOver(g)) {
                    head += " Das war das letzte Geschenk! Aber noch hat nicht jeder ein fremdes Geschenk vor sich "
                            + "– das Spiel geht weiter!";
                    g.log("Alle Geschenke sind ausgepackt – es wird weitergespielt, bis jeder ein fremdes Geschenk hat.");
                }
                break;
            default:
                break;
        }
        finishTurn(g, head);
        return roll;
    }

    /**
     * Gleicht den gespeicherten Stand an den Tisch an, falls der Spieler etwas anderes antippt,
     * als die App erwartet ({@code gift} = {@link Game#NONE}: "kein Geschenk vor mir").
     */
    private static void takeOrSync(Game g, int seat, int gift) {
        String name = g.players.get(seat).name;
        int before = g.giftAt.get(seat);
        if (before == gift) return;
        if (gift == Game.NONE) {
            g.giftAt.set(seat, Game.NONE); // bisheriges Geschenk gilt wieder als im Pool
            g.unwrapped.remove(before);
        } else {
            int q = g.seatOfGift(gift);
            if (q >= 0) Collections.swap(g.giftAt, seat, q);
            else g.giftAt.set(seat, gift);
        }
        g.log("Korrektur: Vor " + name + " liegt " + (gift == Game.NONE ? "kein Geschenk" : Game.giftLabel(gift))
                + " (laut App vorher " + (before == Game.NONE ? "keins" : Game.giftLabel(before)) + "). Verteilung: "
                + g.distribution());
    }

    /**
     * Abschluss nach einer 6 in der Verteilphase: Geschenk aus dem Pool gewählt.
     *
     * @param poolGift gewähltes Pool-Geschenk oder -1 ("behalten", nur wenn man schon eins hat)
     */
    public static void pick(Game g, int poolGift) {
        int p = g.lastPlayer >= 0 ? g.lastPlayer : g.current;
        String name = g.players.get(p).name;
        int mine = g.giftAt.get(p);
        String head;
        GiftColors.GiftColor c = GiftColors.byId(poolGift);
        if (poolGift > 0 && g.seatOfGift(poolGift) < 0) {
            g.giftAt.set(p, poolGift); // ein evtl. vorhandenes Geschenk geht zurück in den Pool
            if (mine == Game.NONE) {
                head = name + " hat sich Geschenk " + c.id + " (" + c.name + ") aus dem Pool genommen.";
                g.lastShort = name + ": 6 – Geschenk " + c.id + " (" + c.name + ") aus dem Pool genommen";
                g.log(name + " nimmt " + Game.giftLabel(poolGift) + " aus dem Pool. Verteilung: " + g.distribution());
            } else {
                head = name + " hat das Geschenk gegen Geschenk " + c.id + " (" + c.name + ") aus dem Pool getauscht.";
                g.lastShort = name + ": 6 – gegen Geschenk " + c.id + " (" + c.name + ") aus dem Pool getauscht";
                g.log(name + " legt " + Game.giftLabel(mine) + " in den Pool und nimmt " + Game.giftLabel(poolGift)
                        + ". Verteilung: " + g.distribution());
            }
            if (g.poolGifts().isEmpty()) {
                head += " Damit sind alle Geschenke verteilt – ab jetzt heißt die 6: auspacken!";
                g.log("Alle Geschenke sind verteilt – ab jetzt wird bei einer 6 ausgepackt.");
            }
        } else {
            head = name + " behält das Geschenk.";
            g.lastShort = name + ": 6 – Geschenk behalten";
            g.log(name + " behält " + (mine == Game.NONE ? "nichts" : Game.giftLabel(mine)) + ".");
        }
        finishTurn(g, head);
    }

    /**
     * Abschluss des Tauschs nach einer 1.
     *
     * @param otherGift Farbe des Geschenks, gegen das getauscht wurde, oder -1 für "nicht getauscht"
     */
    public static void swap(Game g, int otherGift) {
        int p = g.lastPlayer >= 0 ? g.lastPlayer : g.current;
        String name = g.players.get(p).name;
        int mine = g.giftAt.get(p);
        String head;
        int q = otherGift > 0 ? g.seatOfGift(otherGift) : -1;
        if (q >= 0 && q != p) {
            Collections.swap(g.giftAt, p, q);
            GiftColors.GiftColor c = GiftColors.byId(otherGift);
            if (mine == Game.NONE) {
                g.log(name + " nimmt " + Game.giftLabel(otherGift) + " von " + g.players.get(q).name
                        + " (hatte selbst keins). Verteilung: " + g.distribution());
                head = name + " hat sich Geschenk " + c.id + " (" + c.name + ") genommen.";
                g.lastShort = name + ": 1 – Geschenk " + c.id + " (" + c.name + ") genommen";
            } else {
                g.log(name + " tauscht " + Game.giftLabel(mine) + " mit " + g.players.get(q).name + " gegen "
                        + Game.giftLabel(otherGift) + ". Verteilung: " + g.distribution());
                head = name + " hat gegen Geschenk " + c.id + " (" + c.name + ") getauscht.";
                g.lastShort = name + ": 1 – Tausch gegen Geschenk " + c.id + " (" + c.name + ")";
            }
        } else {
            head = mine == Game.NONE ? name + " tauscht nicht." : name + " behält das Geschenk.";
            g.lastShort = name + ": 1 – kein Tausch";
            g.log(name + " tauscht nicht.");
        }
        g.swapGift = -1;
        finishTurn(g, head);
    }

    private static void finishTurn(Game g, String head) {
        int n = g.players.size();
        int next = (g.lastPlayer + 1) % n;
        if (isOver(g)) {
            g.phase = Game.PHASE_FINISHED;
            // Nur der Aktionsteil – die Abschluss-Ansage (Game.END_TEXT) folgt nach Pause und Melodie,
            // damit die Geschenke zuerst noch weitergegeben werden können.
            g.lastText = head;
            g.log("Spiel beendet nach " + g.turns + " Zügen. Verteilung: " + g.distribution());
        } else {
            g.current = next;
            g.phase = Game.PHASE_RESULT;
            g.lastText = head + " Danach ist " + g.players.get(next).name + " am Zug…";
        }
    }

    /** Kurzform der auszuführenden Aktion, z. B. "alle Geschenke nach links". */
    private static String shortAction(Game g, int seat, int roll, boolean pool, int gift) {
        switch (roll) {
            case 1: return "Tausch gegen ein beliebiges Geschenk";
            case 2: return "Tausch mit " + g.players.get(rightNeighbor(g, seat)).name;
            case 3: return "Tausch mit " + g.players.get(leftNeighbor(g, seat)).name;
            case 4: return "alle Geschenke nach links";
            case 5: return "alle Geschenke nach rechts";
            default:
                if (pool) return "Geschenk aus dem Pool aussuchen";
                return "Geschenk " + GiftColors.byId(gift).id + " auspacken";
        }
    }

    /** Ergebnis wurde angezeigt -> nächster Spieler ist dran. */
    public static void continueAfterResult(Game g) {
        if (Game.PHASE_RESULT.equals(g.phase)) g.phase = Game.PHASE_TURN;
    }

    // ------------------------------------------------------------ Bewegungen

    /** Jedes Geschenk wandert zum linken Nachbarn (nächster Spieler in der Liste). */
    static void rotateLeft(Game g) {
        if (g.giftAt.size() > 1) Collections.rotate(g.giftAt, 1);
    }

    /** Jedes Geschenk wandert zum rechten Nachbarn (vorheriger Spieler in der Liste). */
    static void rotateRight(Game g) {
        if (g.giftAt.size() > 1) Collections.rotate(g.giftAt, -1);
    }

    // -------------------------------------------------------- Endspiel-Steuerung

    private static final int A_LEFT = 0, A_RIGHT = 1, A_SWAP = 2, A_SWAP_RN = 3, A_SWAP_LN = 4;

    /**
     * Sucht das Würfelergebnis, mit dem theoretisch am schnellsten jeder ein fremdes Geschenk hat
     * (Tiefensuche über die nächsten Züge; bei einer 1 wird ein optimaler Tausch angenommen).
     */
    /**
     * Wahrscheinlichkeiten für den nächsten Wurf (Index 1..6) – exakt so, wie {@link #roll} würfelt.
     *
     * @param gift Geschenk vor dem Spieler oder {@link Game#NONE}
     */
    public static double[] probabilities(Game g, int seat, int gift, Rules rules) {
        double[] pr = new double[7];
        if (poolPhase(g)) {
            // Verteilphase: die 6 bedeutet "aus dem Pool aussuchen". Erhöhte, einstellbare Chance
            // nur für Spieler, die noch kein Geschenk haben – alle anderen würfeln normal (1 zu 6).
            double p6 = gift == Game.NONE
                    ? Math.max(1.0 / 6.0, Math.min(0.9, rules.poolSixPct / 100.0))
                    : 1.0 / 6.0;
            fill(pr, pityDue(g, rules) ? 1.0 : p6);
        } else if (allUnwrapped(g) && !isOver(g)) {
            // Endspiel: Würfel liefert das Ergebnis, das am schnellsten zum Spielende führt.
            int a = steeredAction(g);
            if (a == A_LEFT) pr[4] = 1.0;
            else if (a == A_RIGHT) pr[5] = 1.0;
            else if (a == A_SWAP_RN) pr[2] = 1.0;
            else if (a == A_SWAP_LN) pr[3] = 1.0;
            else pr[1] = 1.0;
        } else if (gift != Game.NONE && sixAllowed(g, seat, gift)) {
            fill(pr, pityDue(g, rules) ? 1.0 : sixProbability(g, seat, rules));
        } else {
            fill(pr, 0);
        }
        return pr;
    }

    /** Garantie-6 fällig? (zu viele Würfe in Folge ohne 6) – greift nur, wo eine 6 nach den Regeln möglich ist. */
    public static boolean pityDue(Game g, Rules rules) {
        return rules.pityAfter > 0 && g.rollsWithoutSix >= rules.pityAfter;
    }

    private static void fill(double[] pr, double p6) {
        for (int i = 1; i <= 5; i++) pr[i] = (1 - p6) / 5.0;
        pr[6] = p6;
    }

    private static int sample(double[] pr) {
        double x = RANDOM.nextDouble(), acc = 0;
        for (int i = 1; i <= 6; i++) {
            acc += pr[i];
            if (x < acc) return i;
        }
        for (int i = 6; i >= 1; i--) if (pr[i] > 0) return i;
        return 1;
    }

    /** Wahrscheinlichkeiten kompakt als Text, z. B. "1–5: 13 % · 6: 35 %". */
    public static String probabilityText(double[] pr) {
        StringBuilder sb = new StringBuilder();
        int i = 1;
        while (i <= 6) {
            if (pr[i] <= 0) {
                i++;
                continue;
            }
            int j = i;
            while (j + 1 <= 6 && Math.abs(pr[j + 1] - pr[i]) < 1e-9) j++;
            if (sb.length() > 0) sb.append(" · ");
            sb.append(i);
            if (j > i) sb.append(j == i + 1 ? "," : "–").append(j);
            sb.append(": ").append(Math.round(pr[i] * 1000) / 10.0).append(" %");
            i = j + 1;
        }
        return sb.toString().replace('.', ',');
    }

    static int steeredRoll(Game g) {
        return rollFor(steeredAction(g));
    }

    static int steeredAction(Game g) {
        int n = g.players.size();
        int[] perm = new int[n];
        int[] own = new int[n];
        for (int i = 0; i < n; i++) {
            perm[i] = g.giftAt.get(i);
            own[i] = g.players.get(i).colorId;
        }
        int cur = g.current;
        int maxDepth = n <= 8 ? 5 : n <= 14 ? 4 : 3;
        int rn = (cur - 1 + n) % n, ln = (cur + 1) % n;
        for (int d = 1; d <= maxDepth; d++) {
            // feste Ergebnisse zuerst (2–5), der freie Tausch (1) zuletzt
            if (solvable(rot(perm, 1), own, (cur + 1) % n, d - 1)) return A_LEFT;
            if (solvable(rot(perm, -1), own, (cur + 1) % n, d - 1)) return A_RIGHT;
            if (solvable(swapped(perm, cur, rn), own, (cur + 1) % n, d - 1)) return A_SWAP_RN;
            if (solvable(swapped(perm, cur, ln), own, (cur + 1) % n, d - 1)) return A_SWAP_LN;
            for (int q = 0; q < n; q++) {
                if (q == cur) continue;
                if (solvable(swapped(perm, cur, q), own, (cur + 1) % n, d - 1)) return A_SWAP;
            }
        }
        // Rückfall: Aktion, die die meisten Spieler mit eigenem Geschenk "erlöst"
        int fl = fixedPoints(rot(perm, 1), own), fr = fixedPoints(rot(perm, -1), own);
        int fs = Integer.MAX_VALUE;
        for (int q = 0; q < n; q++) if (q != cur) fs = Math.min(fs, fixedPoints(swapped(perm, cur, q), own));
        if (fs < fl && fs < fr) return A_SWAP;
        return fl <= fr ? A_LEFT : A_RIGHT;
    }

    private static int rollFor(int action) {
        switch (action) {
            case A_LEFT: return 4;
            case A_RIGHT: return 5;
            case A_SWAP_RN: return 2;
            case A_SWAP_LN: return 3;
            default: return 1;
        }
    }

    private static boolean solvable(int[] perm, int[] own, int cur, int depth) {
        if (fixedPoints(perm, own) == 0) return true;
        if (depth == 0) return false;
        int n = perm.length, next = (cur + 1) % n;
        if (solvable(rot(perm, 1), own, next, depth - 1)) return true;
        if (solvable(rot(perm, -1), own, next, depth - 1)) return true;
        if (solvable(perm, own, next, depth - 1)) return true; // 1 gewürfelt, nicht getauscht
        for (int q = 0; q < n; q++) {
            if (q != cur && solvable(swapped(perm, cur, q), own, next, depth - 1)) return true;
        }
        return false;
    }

    private static int fixedPoints(int[] perm, int[] own) {
        int c = 0;
        for (int i = 0; i < perm.length; i++) if (perm[i] == own[i]) c++;
        return c;
    }

    private static int[] rot(int[] perm, int dir) {
        int n = perm.length;
        int[] r = new int[n];
        for (int i = 0; i < n; i++) r[((i + dir) % n + n) % n] = perm[i];
        return r;
    }

    private static int[] swapped(int[] perm, int a, int b) {
        int[] r = perm.clone();
        int t = r[a];
        r[a] = r[b];
        r[b] = t;
        return r;
    }
}
