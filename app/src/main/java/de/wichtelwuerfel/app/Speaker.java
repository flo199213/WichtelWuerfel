package de.wichtelwuerfel.app;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;

import java.util.Locale;

/** Vorlesen über die Offline-Sprachausgabe des Geräts (Android TextToSpeech). */
public final class Speaker {

    private final Handler main = new Handler(Looper.getMainLooper());
    private TextToSpeech tts;
    private boolean ready;
    private Runnable pendingDone;
    private int counter;
    private String currentId;

    public Speaker(Context c) {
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
                ready = true;
            }
        });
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
        tts.setSpeechRate(rate);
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
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        ready = false;
    }
}
