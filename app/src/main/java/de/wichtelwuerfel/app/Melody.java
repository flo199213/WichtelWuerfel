package de.wichtelwuerfel.app;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.os.Looper;

/**
 * Kleine, selbst synthetisierte Melodien (keine Audiodateien, keine Bibliotheken).
 * Klang: weicher Glocken-/Marimba-Ton aus Sinus + Obertönen mit abklingender Hüllkurve.
 */
public final class Melody {

    private static final int RATE = 22050;
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static AudioTrack current;

    /** Eine Note: Startzeit (s), MIDI-Tonhöhe, Dauer (s), Lautstärke (0..1). */
    private static final class Note {
        final double t, dur, vol;
        final int midi;

        Note(double t, int midi, double dur, double vol) {
            this.t = t;
            this.midi = midi;
            this.dur = dur;
            this.vol = vol;
        }
    }

    private Melody() {
    }

    /** Freundliche Startmelodie: kurzes Aufwärts-Arpeggio mit Schlussakkord (ca. 1,6 s). */
    public static void playStart(Runnable onDone) {
        play(new Note[]{
                new Note(0.00, 72, 0.35, 0.8),  // C5
                new Note(0.13, 76, 0.35, 0.8),  // E5
                new Note(0.26, 79, 0.35, 0.8),  // G5
                new Note(0.39, 81, 0.30, 0.7),  // A5
                new Note(0.52, 79, 0.25, 0.7),  // G5
                new Note(0.70, 84, 0.90, 0.9),  // C6
                new Note(0.70, 76, 0.90, 0.45), // E5
                new Note(0.70, 79, 0.90, 0.45), // G5
        }, onDone);
    }

    /** Gewinner-Melodie: kleine Fanfare mit Triolen-Auftakt und großem Schlussakkord (ca. 2,8 s). */
    public static void playWin(Runnable onDone) {
        play(new Note[]{
                new Note(0.00, 67, 0.20, 0.7),  // G4
                new Note(0.11, 67, 0.20, 0.7),  // G4
                new Note(0.22, 67, 0.20, 0.7),  // G4
                new Note(0.36, 72, 0.45, 0.9),  // C5
                new Note(0.36, 64, 0.45, 0.4),  // E4
                new Note(0.80, 71, 0.20, 0.7),  // H4
                new Note(0.94, 72, 0.20, 0.7),  // C5
                new Note(1.08, 74, 0.20, 0.7),  // D5
                new Note(1.22, 76, 0.40, 0.85), // E5
                new Note(1.60, 74, 0.18, 0.7),  // D5
                new Note(1.74, 76, 0.18, 0.7),  // E5
                new Note(1.90, 79, 1.20, 1.0),  // G5
                new Note(1.90, 84, 1.20, 0.6),  // C6
                new Note(1.90, 72, 1.20, 0.5),  // C5
                new Note(1.90, 76, 1.20, 0.5),  // E5
                new Note(1.90, 60, 1.20, 0.45), // C4
        }, onDone);
    }

    public static void stop() {
        MAIN.removeCallbacksAndMessages(null);
        release();
    }

    private static synchronized void release() {
        if (current != null) {
            try {
                current.stop();
            } catch (Exception ignored) {
            }
            current.release();
            current = null;
        }
    }

    private static short[] render(Note[] notes) {
        double end = 0;
        for (Note n : notes) end = Math.max(end, n.t + n.dur + 0.4);
        int len = (int) (end * RATE);
        float[] mix = new float[len];
        for (Note n : notes) {
            double f = 440.0 * Math.pow(2, (n.midi - 69) / 12.0);
            int start = (int) (n.t * RATE);
            int ln = (int) ((n.dur + 0.4) * RATE);
            for (int i = 0; i < ln && start + i < len; i++) {
                double t = i / (double) RATE;
                double attack = Math.min(1.0, t / 0.008);               // weicher Einsatz
                double decay = Math.exp(-t * (2.2 / Math.max(0.15, n.dur))); // abklingen
                double release = t > n.dur ? Math.exp(-(t - n.dur) * 14) : 1.0;
                double w = 2 * Math.PI * f * t;
                double tone = Math.sin(w) + 0.30 * Math.sin(2 * w) * Math.exp(-t * 6)
                        + 0.12 * Math.sin(3 * w) * Math.exp(-t * 10);
                mix[start + i] += (float) (tone * attack * decay * release * n.vol);
            }
        }
        float peak = 0.0001f;
        for (float v : mix) peak = Math.max(peak, Math.abs(v));
        float gain = 0.55f / peak;
        short[] pcm = new short[len];
        for (int i = 0; i < len; i++) pcm[i] = (short) (mix[i] * gain * 32767);
        return pcm;
    }

    @SuppressWarnings("deprecation")
    private static void play(final Note[] notes, final Runnable onDone) {
        stop();
        new Thread(new Runnable() {
            @Override
            public void run() {
                long durMs = 0;
                try {
                    short[] pcm = render(notes);
                    durMs = pcm.length * 1000L / RATE;
                    AudioTrack t = new AudioTrack(AudioManager.STREAM_MUSIC, RATE, AudioFormat.CHANNEL_OUT_MONO,
                            AudioFormat.ENCODING_PCM_16BIT, pcm.length * 2, AudioTrack.MODE_STATIC);
                    t.write(pcm, 0, pcm.length);
                    synchronized (Melody.class) {
                        current = t;
                    }
                    t.play();
                } catch (Exception e) {
                    durMs = 0;
                }
                // etwas vor dem letzten Ausklingen weitermachen, damit es flüssig wirkt
                MAIN.postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        release();
                        if (onDone != null) onDone.run();
                    }
                }, Math.max(0, durMs - 250));
            }
        }, "Melody").start();
    }
}
