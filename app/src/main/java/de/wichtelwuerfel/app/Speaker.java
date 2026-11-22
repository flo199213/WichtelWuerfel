package de.wichtelwuerfel.app;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Vorlesen über die Offline-Sprachausgabe des Geräts (Android TextToSpeech).
 * Stimmen-Varianten: natürlich weiblich, natürlich männlich, "Cute" und "Micky Maus"
 * (letztere über Tonhöhe und Tempo einer Gerätestimme).
 */
public final class Speaker {

    private final Handler main = new Handler(Looper.getMainLooper());
    private final Store store;
    private TextToSpeech tts;
    private boolean ready;
    private Runnable pendingDone;
    private Runnable onReady;
    private int counter;
    private String currentId;

    public Speaker(Context c) {
        store = Store.get(c);
        tts = new TextToSpeech(c.getApplicationContext(), new TextToSpeech.OnInitListener() {
            @Override
            public void onInit(int status) {
                if (status != TextToSpeech.SUCCESS || tts == null) return;
                int r = tts.setLanguage(Locale.GERMANY);
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    r = tts.setLanguage(Locale.GERMAN);
                }
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts.setLanguage(Locale.getDefault());
                }
                tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                    @Override
                    public void onStart(String id) {
                    }

                    @Override
                    public void onDone(String id) {
                        finish(id);
                    }

                    @Override
                    @SuppressWarnings("deprecation")
                    public void onError(String id) {
                        finish(id);
                    }

                    @Override
                    public void onError(String id, int code) {
                        finish(id);
                    }

                    @Override
                    public void onStop(String id, boolean interrupted) {
                        finish(id);
                    }
                });
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        ready = true;
                        if (onReady != null) onReady.run();
                    }
                });
            }
        });
    }

    /** Wird aufgerufen, sobald die Sprachausgabe bereit ist (z. B. um Stimmen aufzulisten). */
    public void setOnReady(Runnable r) {
        onReady = r;
        if (ready && r != null) r.run();
    }

    private void finish(final String id) {
        main.post(new Runnable() {
            @Override
            public void run() {
                if (id != null && !id.equals(currentId)) return;
                Runnable r = pendingDone;
                pendingDone = null;
                if (r != null) r.run();
            }
        });
    }

    // ------------------------------------------------------------- Stimmen

    /** Offline verfügbare deutsche Stimmen (ohne Internet), sortiert nach Name. */
    public List<Voice> germanVoices() {
        List<Voice> out = new ArrayList<>();
        if (!ready || tts == null) return out;
        Set<Voice> all;
        try {
            all = tts.getVoices();
        } catch (Exception e) {
            return out;
        }
        if (all == null) return out;
        for (Voice v : all) {
            if (v == null || v.getLocale() == null) continue;
            if (!"de".equals(v.getLocale().getLanguage())) continue;
            if (v.isNetworkConnectionRequired()) continue;
            Set<String> f = v.getFeatures();
            if (f != null && f.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
            out.add(v);
        }
        Collections.sort(out, new Comparator<Voice>() {
            @Override
            public int compare(Voice a, Voice b) {
                return a.getName().compareTo(b.getName());
            }
        });
        return out;
    }

    /** Schätzt anhand des Stimmen-Namens, ob die Stimme weiblich (true), männlich (false) oder unbekannt (null) ist. */
    public static Boolean guessFemale(Voice v) {
        String n = v.getName().toLowerCase(Locale.ROOT);
        if (n.contains("female")) return Boolean.TRUE;
        if (n.contains("male")) return Boolean.FALSE;
        if (n.contains("smtf")) return Boolean.TRUE;   // Samsung
        if (n.contains("smtm")) return Boolean.FALSE;
        // Google-Stimmen "de-de-x-deX-local": a/c/f = weiblich, b/d/e/g = männlich
        int i = n.indexOf("-x-de");
        if (i >= 0 && n.length() > i + 5) {
            char c = n.charAt(i + 5);
            if (c == 'a' || c == 'c' || c == 'f') return Boolean.TRUE;
            if (c == 'b' || c == 'd' || c == 'e' || c == 'g') return Boolean.FALSE;
        }
        if (n.contains("-x-nfh")) return Boolean.TRUE;
        return null;
    }

    /** Anzeigename einer Gerätestimme. */
    public static String label(Voice v) {
        Boolean f = guessFemale(v);
        String g = f == null ? "" : f ? " · weiblich" : " · männlich";
        return v.getName() + g;
    }

    private Voice pickVoice(boolean female) {
        List<Voice> list = germanVoices();
        if (list.isEmpty()) return null;
        String wanted = store.voiceName(female);
        if (wanted != null && wanted.length() > 0) {
            for (Voice v : list) if (v.getName().equals(wanted)) return v;
        }
        Voice best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Voice v : list) {
            Boolean f = guessFemale(v);
            int score = (f != null && f == female) ? 100 : (f == null ? 10 : 0);
            score += v.getQuality() / 100;   // höhere Qualität bevorzugen
            score -= v.getLatency() / 100;
            if (score > bestScore) {
                bestScore = score;
                best = v;
            }
        }
        return best;
    }

    /** Setzt Stimme und Tonhöhe gemäß Einstellung; liefert den Tempo-Faktor der Variante. */
    private float applyVoicePreset() {
        String preset = store.voicePreset();
        boolean female = !Store.VOICE_MALE.equals(preset) && !Store.VOICE_MICKEY.equals(preset);
        Voice v = pickVoice(female);
        if (v == null && Store.VOICE_MICKEY.equals(preset)) v = pickVoice(true);
        try {
            if (v != null) tts.setVoice(v);
        } catch (Exception ignored) {
        }
        float pitch = 1.0f, rate = 1.0f;
        if (Store.VOICE_CUTE.equals(preset)) {
            pitch = 1.55f;
            rate = 1.05f;
        } else if (Store.VOICE_MICKEY.equals(preset)) {
            pitch = 2.0f;
            rate = 1.15f;
        }
        tts.setPitch(pitch);
        return rate;
    }

    // ------------------------------------------------------------ Sprechen

    /**
     * Liest den Text vor. {@code onDone} wird nach dem Vorlesen aufgerufen – oder sofort,
     * falls keine Sprachausgabe verfügbar ist.
     */
    public void speak(String text, float rate, Runnable onDone) {
        if (!ready || tts == null) {
            if (onDone != null) main.post(onDone);
            return;
        }
        pendingDone = onDone;
        float factor = applyVoicePreset();
        tts.setSpeechRate(rate * factor);
        String id = "w" + (++counter);
        currentId = id;
        int res = tts.speak(text, TextToSpeech.QUEUE_FLUSH, new Bundle(), id);
        if (res != TextToSpeech.SUCCESS) finish(id);
    }

    public boolean isReady() {
        return ready;
    }

    public void stop() {
        pendingDone = null;
        if (tts != null) tts.stop();
    }

    public void shutdown() {
        pendingDone = null;
        onReady = null;
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        ready = false;
    }
}
