package com.catchaos.game.audio;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import java.util.Locale;
import java.util.Set;

/** The owner's spoken lines, using the phone's text-to-speech in the game language. */
public final class OwnerVoice {
    private TextToSpeech tts;
    private volatile boolean ready;
    private final Locale locale;
    private Voice male, female;
    private long lastSpeak;

    public OwnerVoice(Context ctx, Locale locale) {
        this.locale = locale;
        try {
            tts = new TextToSpeech(ctx.getApplicationContext(), status -> {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int r = tts.setLanguage(locale);
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(new Locale(locale.getLanguage()));
                    }
                    pickVoices();
                    ready = true;
                }
            });
        } catch (Exception e) {
            tts = null;
        }
    }

    /** Try to find a male and a female voice for the language (engines name them differently). */
    private void pickVoices() {
        try {
            Set<Voice> vs = tts.getVoices();
            if (vs == null) return;
            for (Voice v : vs) {
                if (v.getLocale() == null || !v.getLocale().getLanguage().equals(locale.getLanguage())) continue;
                if (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                if (v.isNetworkConnectionRequired()) continue;
                String n = v.getName().toLowerCase(Locale.ROOT);
                if (male == null && (n.contains("male") && !n.contains("female") || n.contains("#male") || n.endsWith("-x-iom-local") || n.endsWith("-x-iol-local") || n.contains("-x-tmd") || n.contains("-x-rjs"))) male = v;
                else if (female == null && (n.contains("female") || n.endsWith("-x-iob-local") || n.endsWith("-x-sfg-local") || n.contains("-x-tpc"))) female = v;
            }
        } catch (Exception ignored) {}
    }

    public boolean isReady() { return ready; }

    /**
     * @param femaleVoice owner looks like a woman
     * @param pitch       1 = normal, higher = younger / excited
     * @param urgent      interrupt whatever is being said
     */
    public void say(String text, boolean femaleVoice, float pitch, float rate, boolean urgent) {
        if (!ready || tts == null || text == null) return;
        long now = System.currentTimeMillis();
        if (!urgent && tts.isSpeaking() && now - lastSpeak < 2500) return;
        lastSpeak = now;
        String clean = text.replaceAll("[^\\p{L}\\p{N}\\s,.!?'’¡¿-]", "").trim();
        if (clean.isEmpty()) return;
        try {
            Voice v = femaleVoice ? female : male;
            if (v != null) tts.setVoice(v);
            else tts.setLanguage(locale);
        } catch (Exception ignored) {}
        // without a matching voice, fake it with pitch
        float p = pitch * ((femaleVoice ? female : male) == null ? (femaleVoice ? 1.25f : 0.82f) : 1f);
        tts.setPitch(p);
        tts.setSpeechRate(rate);
        tts.speak(clean, TextToSpeech.QUEUE_FLUSH, null, "owner");
    }

    public void stop() { if (tts != null) tts.stop(); }

    public void shutdown() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
    }
}
