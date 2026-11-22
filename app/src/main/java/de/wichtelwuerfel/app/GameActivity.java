package de.wichtelwuerfel.app;

import android.app.Activity;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.View;
import android.view.WindowManager;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.util.List;

/**
 * Laufendes Spiel: zeigt, wer am Zug ist, die Geschenk-Kacheln zum Würfeln,
 * das (vorgelesene) Ergebnis und schließlich das Spielende.
 * Der Bildschirm bleibt währenddessen wach; der Zustand wird nach jeder Aktion gespeichert.
 */
public class GameActivity extends Activity {

    private final Handler handler = new Handler(Looper.getMainLooper());

    private Store store;
    private Game game;
    private Speaker speaker;

    private View panelTurn, panelSwap, panelResult, panelEnd;
    private TileGrid gridTurn, gridSwap;
    private TextView swapQuestion, playTime, lastResult;
    /** Ablauf am Spielende (Pause → Melodie → Abschluss-Ansage). */
    private Runnable endStep;
    private android.widget.Button btnNoSwap;
    private TextView turnInfo, whoLabel, whoName, resultText, swapText, endText, skipHint, turnTitle, turnHint;
    private AvatarView avatar;
    private DiceView dice, swapDice;
    private ProgressBar countdown;
    private View btnSpeak;

    public static final String EXTRA_FRESH = "fresh";

    /** Beim Öffnen: Start-/Fortsetzungs-Ansage mit Melodie ausstehend. */
    private boolean introPending, introFresh;

    /** Würfel-Animation läuft – keine Eingaben annehmen. */
    private boolean busy;
    /** Ergebnisanzeige: Zeit abgelaufen bzw. Vorlesen beendet. */
    private boolean timeUp, speechDone, resultActive;
    private long resultStart, resultDuration;
    /** Zeitpunkt, ab dem die aktive Spielzeit gezählt wird (0 = gerade nicht aktiv). */
    private long activeSince;

    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            if (!resultActive) return;
            long elapsed = SystemClock.uptimeMillis() - resultStart;
            float f = Math.min(1f, elapsed / (float) resultDuration);
            countdown.setProgress((int) (1000 * (1f - f)));
            if (f >= 1f) {
                timeUp = true;
                maybeAdvance();
            } else {
                handler.postDelayed(this, 40);
            }
        }
    };

    /** Aktualisiert jede Sekunde die Anzeige der aktiven Spielzeit. */
    private final Runnable clock = new Runnable() {
        @Override
        public void run() {
            if (game == null) return;
            long sec = elapsedPlay() / 1000;
            long h = sec / 3600, m = (sec / 60) % 60, s = sec % 60;
            playTime.setText(h > 0
                    ? String.format(java.util.Locale.GERMANY, "%d:%02d:%02d", h, m, s)
                    : String.format(java.util.Locale.GERMANY, "%d:%02d", m, s));
            // Spielzeit läuft nur, solange das Spiel nicht beendet ist
            if (!game.isFinished()) handler.postDelayed(this, 1000 - (elapsedPlay() % 1000));
        }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.setup(this, R.layout.activity_game);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        store = Store.get(this);
        speaker = new Speaker(this);
        introPending = b == null;
        introFresh = getIntent().getBooleanExtra(EXTRA_FRESH, false);

        findViewById(R.id.header).setBackground(new WaveDrawable(0xFF6A4CFF, 0xFF22BFAF, Ui.dp(this, 34)));

        panelTurn = findViewById(R.id.panelTurn);
        panelSwap = findViewById(R.id.panelSwap);
        panelResult = findViewById(R.id.panelResult);
        panelEnd = findViewById(R.id.panelEnd);
        gridTurn = (TileGrid) findViewById(R.id.gridTurn);
        gridSwap = (TileGrid) findViewById(R.id.gridSwap);
        swapQuestion = (TextView) findViewById(R.id.swapQuestion);
        playTime = (TextView) findViewById(R.id.playTime);
        lastResult = (TextView) findViewById(R.id.lastResult);
        btnNoSwap = (android.widget.Button) findViewById(R.id.btnNoSwap);
        turnInfo = (TextView) findViewById(R.id.turnInfo);
        whoLabel = (TextView) findViewById(R.id.whoLabel);
        whoName = (TextView) findViewById(R.id.whoName);
        resultText = (TextView) findViewById(R.id.resultText);
        swapText = (TextView) findViewById(R.id.swapText);
        endText = (TextView) findViewById(R.id.endText);
        skipHint = (TextView) findViewById(R.id.skipHint);
        turnTitle = (TextView) findViewById(R.id.turnTitle);
        turnHint = (TextView) findViewById(R.id.turnHint);
        avatar = (AvatarView) findViewById(R.id.avatar);
        dice = (DiceView) findViewById(R.id.dice);
        swapDice = (DiceView) findViewById(R.id.swapDice);
        swapDice.setFace(1);
        countdown = (ProgressBar) findViewById(R.id.countdown);
        btnSpeak = findViewById(R.id.btnSpeak);

        gridTurn.setOnTileClick(new TileGrid.OnTileClick() {
            @Override
            public void onTile(int colorId) {
                onGiftTapped(colorId);
            }
        });
        gridSwap.setOnTileClick(new TileGrid.OnTileClick() {
            @Override
            public void onTile(int colorId) {
                onSecondChoice(colorId);
            }
        });
        btnNoSwap.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSecondChoice(-1);
            }
        });
        panelResult.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (resultActive) {
                    speaker.stop();
                    timeUp = true;
                    speechDone = true;
                    maybeAdvance();
                }
            }
        });
        findViewById(R.id.btnBack).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        findViewById(R.id.btnHome).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        btnSpeak.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                boolean on = !store.speechEnabled();
                store.setSpeechEnabled(on);
                if (!on) {
                    speaker.stop();
                    speechDone = true;
                    maybeAdvance();
                }
                updateSpeakButton();
                Dialogs.toast(GameActivity.this, on ? "Vorlesen an" : "Vorlesen aus");
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        game = store.currentGame();
        if (!game.isStarted() || game.players.size() < 2) {
            finish();
            return;
        }
        busy = false;
        activeSince = game.isFinished() ? 0 : SystemClock.elapsedRealtime();
        handler.removeCallbacks(clock);
        handler.post(clock);
        updateSpeakButton();
        if (introPending && !game.isFinished()) {
            introPending = false;
            // Ein nicht zu Ende gezeigtes Ergebnis wurde schon angewendet – direkt weiter zum nächsten Zug.
            if (Game.PHASE_RESULT.equals(game.phase)) {
                GameEngine.continueAfterResult(game);
                store.touchAndSave(game);
            }
            render(false);
            playIntro();
        } else {
            introPending = false;
            render(true);
        }
    }

    /** Startmelodie + Ansage "Spiel beginnt" bzw. "Spiel geht weiter". */
    private void playIntro() {
        boolean turn = Game.PHASE_TURN.equals(game.phase);
        int who = turn ? game.current : (game.lastPlayer >= 0 ? game.lastPlayer : game.current);
        String name = game.players.get(who).name;
        String text;
        if (introFresh) {
            text = "Los geht's! Das Wichtelspiel beginnt. Als Erstes ist " + name + " am Zug.";
        } else {
            text = "Willkommen zurück! Das Spiel geht weiter. " + name + " ist am Zug.";
            game.log("Spiel fortgesetzt.");
            store.save();
        }
        if (!turn) text += " " + game.lastText; // offene Tausch-/Pool-Auswahl erneut ansagen
        final String say = text;
        if (store.melodyOn()) {
            Melody.playStart(new Runnable() {
                @Override
                public void run() {
                    if (!isFinishing()) speak(say, null);
                }
            });
        } else {
            speak(say, null);
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopResult();
        speaker.stop();
        Melody.stop();
        handler.removeCallbacks(clock);
        if (endStep != null) handler.removeCallbacks(endStep);
        if (game != null && activeSince > 0) {
            game.playMillis += SystemClock.elapsedRealtime() - activeSince;
            activeSince = 0;
            store.touchAndSave(game);
        }
    }

    /** Aktive Spielzeit inkl. der laufenden Sitzung. */
    private long elapsedPlay() {
        long t = game.playMillis;
        if (activeSince > 0) t += SystemClock.elapsedRealtime() - activeSince;
        return t;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacksAndMessages(null);
        speaker.shutdown();
    }

    // ------------------------------------------------------------------ Anzeige

    private void updateSpeakButton() {
        btnSpeak.setAlpha(store.speechEnabled() ? 1f : 0.4f);
    }

    private void show(View panel) {
        panelTurn.setVisibility(panel == panelTurn ? View.VISIBLE : View.GONE);
        panelSwap.setVisibility(panel == panelSwap ? View.VISIBLE : View.GONE);
        panelResult.setVisibility(panel == panelResult ? View.VISIBLE : View.GONE);
        panelEnd.setVisibility(panel == panelEnd ? View.VISIBLE : View.GONE);
    }

    private void setHeader(int playerIndex, String label) {
        if (playerIndex < 0 || playerIndex >= game.players.size()) playerIndex = 0;
        Player p = game.players.get(playerIndex);
        whoLabel.setText(label);
        whoName.setText(p.name);
        avatar.setSeed(p.avatarSeed);
        int n = game.players.size();
        int pool = game.poolGifts().size();
        String info = "Zug " + Math.max(1, game.turns + (Game.PHASE_TURN.equals(game.phase) ? 1 : 0))
                + (pool > 0 ? "  ·  " + pool + " im Pool" : "")
                + "  ·  " + game.unwrapped.size() + " von " + n + " ausgepackt";
        if (store.debugOn() && Game.PHASE_TURN.equals(game.phase)) {
            // Debug: Wahrscheinlichkeiten des nächsten Wurfs (für das Geschenk laut Spielverlauf)
            double[] pr = GameEngine.probabilities(game, game.current, game.giftAt.get(game.current),
                    store.rules(elapsedPlay()));
            info += "\n" + GameEngine.probabilityText(pr);
        }
        turnInfo.setText(info);
    }

    /** Zeigt den gespeicherten Zustand an. {@code resumed}: Ergebnis erneut (statisch) anzeigen. */
    private void render(boolean resumed) {
        String ph = game.phase;
        if (Game.PHASE_TURN.equals(ph)) {
            setHeader(game.current, "Am Zug");
            boolean none = GameEngine.hasNoGift(game);
            turnTitle.setText(none ? "Noch kein Geschenk vor dir?" : "Welches Geschenk liegt vor dir?");
            turnHint.setText(none ? "Tippe auf „Kein Geschenk“ – dann wird gewürfelt. Mit einer 6 darfst du dir eins aus dem Pool nehmen."
                    : "Tippe auf die Farbe – dann wird gewürfelt.");
            int tracked = game.giftAt.get(game.current);
            gridTurn.setItems(GameEngine.turnChoices(game), game.unwrapped, null,
                    tracked == Game.NONE ? GiftTileView.NO_GIFT : tracked);
            // letztes Ergebnis in Kurzform stehen lassen – falls jemand es verpasst hat
            if (game.lastShort != null && game.lastShort.length() > 0) {
                lastResult.setText("Zuletzt: " + game.lastShort);
                lastResult.setVisibility(View.VISIBLE);
            } else {
                lastResult.setVisibility(View.GONE);
            }
            show(panelTurn);
        } else if (Game.PHASE_SWAP.equals(ph)) {
            showSwap(resumed);
        } else if (Game.PHASE_PICK.equals(ph)) {
            showPick(resumed);
        } else if (Game.PHASE_RESULT.equals(ph)) {
            setHeader(game.lastPlayer, "Hat gewürfelt");
            dice.setFace(game.lastRoll > 0 ? game.lastRoll : 1);
            showResult(game.lastText);
        } else if (Game.PHASE_FINISHED.equals(ph)) {
            showEnd(!resumed);
        }
    }

    private void showSwap(boolean speak) {
        setHeader(game.lastPlayer, "Tauscht");
        swapDice.setFace(1);
        swapText.setText(game.lastText);
        List<Integer> ids = GameEngine.swapTargets(game);
        swapQuestion.setText(ids.isEmpty() ? "Auf dem Tisch liegt noch nichts zum Tauschen."
                : "Gegen welches Geschenk wurde getauscht?");
        gridSwap.setItems(ids, game.unwrapped, null);
        btnNoSwap.setText("Nicht getauscht");
        btnNoSwap.setVisibility(View.VISIBLE);
        show(panelSwap);
        if (speak) speak(game.lastText, null);
    }

    /** 6 in der Verteilphase: Geschenk aus dem Pool aussuchen. */
    private void showPick(boolean speak) {
        setHeader(game.lastPlayer, "Sucht aus");
        swapDice.setFace(6);
        swapText.setText(game.lastText);
        boolean hasGift = game.lastPlayer >= 0 && game.giftAt.get(game.lastPlayer) != Game.NONE;
        List<Integer> pool = game.poolGifts();
        swapQuestion.setText("Welches Geschenk aus dem Pool wurde genommen?");
        gridSwap.setItems(pool, game.unwrapped, pool);
        btnNoSwap.setText("Eigenes behalten");
        btnNoSwap.setVisibility(hasGift ? View.VISIBLE : View.GONE);
        show(panelSwap);
        if (speak) speak(game.lastText, null);
    }

    private void showEnd(boolean speak) {
        // Spielzeit endet mit dem Spiel
        if (activeSince > 0) {
            game.playMillis += SystemClock.elapsedRealtime() - activeSince;
            activeSince = 0;
            store.touchAndSave(game);
        }
        int last = game.lastPlayer >= 0 ? game.lastPlayer : game.current;
        setHeader(last, "Zuletzt gewürfelt");
        endText.setText(game.lastText.length() > 0 ? game.lastText + "\n\n" + Game.END_TEXT : Game.END_TEXT);
        show(panelEnd);
        if (speak) {
            // 1) Aktion ansagen (Geschenke müssen evtl. noch weitergegeben werden)
            // 2) 2 Sekunden Pause  3) Gewinner-Melodie  4) Abschluss-Ansage
            final Runnable finale = new Runnable() {
                @Override
                public void run() {
                    if (isFinishing()) return;
                    if (store.melodyOn()) {
                        Melody.playWin(new Runnable() {
                            @Override
                            public void run() {
                                if (!isFinishing()) speak(Game.END_TEXT, null);
                            }
                        });
                    } else {
                        speak(Game.END_TEXT, null);
                    }
                }
            };
            endStep = finale;
            if (game.lastText.length() > 0) {
                speak(game.lastText, new Runnable() {
                    @Override
                    public void run() {
                        handler.postDelayed(finale, 2000);
                    }
                });
            } else {
                handler.post(finale);
            }
        }
    }

    // ---------------------------------------------------------------- Aktionen

    private void onGiftTapped(final int colorId) {
        if (busy || !Game.PHASE_TURN.equals(game.phase)) return;
        int expected = game.giftAt.get(game.current);
        int tapped = colorId == GiftTileView.NO_GIFT ? Game.NONE : colorId;
        if (tapped != expected) {
            String exp = expected == Game.NONE ? "kein Geschenk" : Game.giftLabel(expected);
            String tap = tapped == Game.NONE ? "kein Geschenk" : Game.giftLabel(tapped);
            Dialogs.confirm(this, "Wirklich sicher?",
                    "Laut Spielverlauf liegt vor " + game.players.get(game.current).name + " " + exp + ".\n\n"
                            + "Ausgewählt wurde " + tap + ". Stimmt das wirklich?",
                    "Ja, würfeln", new Runnable() {
                        @Override
                        public void run() {
                            doRoll(colorId);
                        }
                    });
            return;
        }
        doRoll(colorId);
    }

    private void doRoll(int colorId) {
        if (busy || !Game.PHASE_TURN.equals(game.phase)) return;
        busy = true;
        final int roll = GameEngine.roll(game, colorId, store.rules(elapsedPlay()));
        store.touchAndSave(game); // Ergebnis sofort sichern

        setHeader(game.lastPlayer, "Würfelt …");
        resultText.setText("");
        countdown.setVisibility(View.INVISIBLE);
        skipHint.setVisibility(View.INVISIBLE);
        show(panelResult);
        dice.roll(roll, new Runnable() {
            @Override
            public void run() {
                if (isFinishing()) return;
                Runnable next = new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        if (!isFinishing()) afterRoll();
                    }
                };
                // Soundeffekt bei einer 6: Klingeln in der Verteilrunde, Ringglocke beim Auspacken
                if (roll == 6 && store.melodyOn()) {
                    if (Game.PHASE_PICK.equals(game.phase)) Melody.playChime(next);
                    else Melody.playBell(next);
                } else {
                    next.run();
                }
            }
        });
    }

    /** Anzeige nach dem Würfeln (und ggf. Soundeffekt). */
    private void afterRoll() {
        if (Game.PHASE_SWAP.equals(game.phase)) {
            showSwap(true);
        } else if (Game.PHASE_PICK.equals(game.phase)) {
            showPick(true);
        } else if (Game.PHASE_FINISHED.equals(game.phase)) {
            showEnd(true);
        } else {
            setHeader(game.lastPlayer, "Hat gewürfelt");
            showResult(game.lastText);
        }
    }

    /** Auswahl im Tausch- bzw. Pool-Panel ({@code -1} = nicht getauscht / behalten). */
    private void onSecondChoice(int gift) {
        if (busy) return;
        boolean isPick = Game.PHASE_PICK.equals(game.phase);
        if (isPick) {
            GameEngine.pick(game, gift);
        } else if (Game.PHASE_SWAP.equals(game.phase)) {
            GameEngine.swap(game, gift);
        } else {
            return;
        }
        store.touchAndSave(game);
        if (Game.PHASE_FINISHED.equals(game.phase)) {
            showEnd(true);
        } else {
            setHeader(game.lastPlayer, isPick ? "Hat ausgesucht" : "Hat getauscht");
            dice.setFace(isPick ? 6 : 1);
            showResult(game.lastText);
        }
    }

    /** Ergebnis anzeigen, vorlesen und nach der eingestellten Zeit weiter zum nächsten Spieler. */
    private void showResult(String text) {
        stopResult();
        resultText.setText(text);
        countdown.setVisibility(View.VISIBLE);
        skipHint.setVisibility(View.VISIBLE);
        countdown.setProgress(1000);
        show(panelResult);

        resultActive = true;
        timeUp = false;
        speechDone = false;
        resultStart = SystemClock.uptimeMillis();
        resultDuration = Math.max(1, store.resultSeconds()) * 1000L;
        handler.post(tick);
        speak(text, new Runnable() {
            @Override
            public void run() {
                speechDone = true;
                maybeAdvance();
            }
        });
    }

    private void speak(String text, Runnable done) {
        if (store.speechEnabled() && text != null && text.length() > 0) {
            speaker.speak(text, store.speechRate(), done);
        } else if (done != null) {
            handler.post(done);
        }
    }

    private void stopResult() {
        resultActive = false;
        handler.removeCallbacks(tick);
    }

    /** Weiter erst, wenn die Anzeigezeit abgelaufen UND das Vorlesen fertig ist. */
    private void maybeAdvance() {
        if (!resultActive || !timeUp || !speechDone) return;
        stopResult();
        GameEngine.continueAfterResult(game);
        store.touchAndSave(game);
        render(false);
    }
}
