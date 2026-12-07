package org.abueloos.os;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;
import android.util.Log;

import java.util.Locale;

/**
 * Speaks Spanish aloud with the warmest Spanish voice installed on the phone (Android TextToSpeech).
 */
public final class VoiceSpeaker {
    private static final String TAG = "AbueloVoice";
    private static TextToSpeech tts;
    private static boolean ttsReady = false;
    private static String pendingText = null;

    private VoiceSpeaker() {}

    public static synchronized void speak(Context c, String text) {
        if (text == null || text.trim().isEmpty()) return;
        Context app = c.getApplicationContext();
        if (tts == null) {
            pendingText = text;
            tts = new TextToSpeech(app, status -> {
                synchronized (VoiceSpeaker.class) {
                    if (status == TextToSpeech.SUCCESS && tts != null) {
                        Locale es = new Locale("es", "ES");
                        tts.setLanguage(es);
                        selectWarmestSpanishVoice(tts);
                        tts.setSpeechRate(0.91f);
                        tts.setPitch(0.98f);
                        ttsReady = true;
                        if (pendingText != null) {
                            tts.speak(pendingText, TextToSpeech.QUEUE_FLUSH, null, "abuelo_utt");
                            pendingText = null;
                        }
                    }
                }
            });
        } else if (ttsReady) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "abuelo_utt");
        } else {
            pendingText = text;
        }
    }

    public static synchronized void stop() {
        if (tts != null && ttsReady) {
            tts.stop();
        }
    }

    private static void selectWarmestSpanishVoice(TextToSpeech engine) {
        try {
            if (engine.getVoices() == null) return;
            Voice best = null;
            int bestScore = -1;
            for (Voice v : engine.getVoices()) {
                Locale loc = v.getLocale();
                if (loc != null && "es".equalsIgnoreCase(loc.getLanguage())) {
                    int score = v.getQuality();
                    if ("ES".equalsIgnoreCase(loc.getCountry())) score += 200;
                    if (v.getName().toLowerCase().contains("network")
                            || v.getName().toLowerCase().contains("wavenet")
                            || v.getName().toLowerCase().contains("neural")) {
                        score += 150;
                    }
                    if (score > bestScore) {
                        bestScore = score;
                        best = v;
                    }
                }
            }
            if (best != null) {
                engine.setVoice(best);
            }
        } catch (RuntimeException ignored) {}
    }
}
