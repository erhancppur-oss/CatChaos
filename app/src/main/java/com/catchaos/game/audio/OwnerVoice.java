package com.catchaos.game.audio;

import android.content.Context;
import android.speech.tts.TextToSpeech;
import android.speech.tts.Voice;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;

/**
 * The owners' spoken lines, using the phone's text-to-speech in the game language.
 * Lively by default (higher pitch, quicker, small random variation per line) and gets
 * more and more panicky as the owner's anger grows. The voice itself can be picked in Settings.
 */
public final class OwnerVoice {
    public interface ReadyListener { void onReady(OwnerVoice v); }

    /** style presets: lively (default), natural, calm */
    private static final float[] STYLE_PITCH = {1.14f, 1.0f, 0.86f};
    private static final float[] STYLE_RATE = {1.12f, 1.0f, 0.92f};

    private TextToSpeech tts;
    private volatile boolean ready;
    private final Locale locale;
    private final String chosen;
    private final int style;
    private Voice male, female, picked;
    private long lastSpeak;
    private final Random rnd = new Random();

    public OwnerVoice(Context ctx, Locale locale, String voiceName, int style) {
        this(ctx, locale, voiceName, style, null);
    }

    public OwnerVoice(Context ctx, Locale locale, String voiceName, int style, ReadyListener l) {
        this.locale = locale;
        this.chosen = voiceName == null ? "" : voiceName;
        this.style = Math.max(0, Math.min(2, style));
        try {
            tts = new TextToSpeech(ctx.getApplicationContext(), status -> {
                if (status == TextToSpeech.SUCCESS && tts != null) {
                    int r = tts.setLanguage(locale);
                    if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts.setLanguage(new Locale(locale.getLanguage()));
                    }
                    pickVoices();
                    ready = true;
                    if (l != null) l.onReady(this);
                }
            });
        } catch (Exception e) {
            tts = null;
        }
    }

    /** Installed (offline) voices for the game language, best quality first. */
    public List<Voice> voices() {
        ArrayList<Voice> out = new ArrayList<>();
        if (tts == null) return out;
        try {
            Set<Voice> vs = tts.getVoices();
            if (vs == null) return out;
            for (Voice v : vs) {
                if (v.getLocale() == null || !v.getLocale().getLanguage().equals(locale.getLanguage())) continue;
                if (v.getFeatures() != null && v.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)) continue;
                if (v.isNetworkConnectionRequired()) continue;
                out.add(v);
            }
        } catch (Exception ignored) {}
        Collections.sort(out, (a, b) -> {
            int q = b.getQuality() - a.getQuality();
            if (q != 0) return q;
            // the phone's own country first (e.g. en-US before en-IN)
            boolean ac = a.getLocale().getCountry().equalsIgnoreCase(locale.getCountry());
            boolean bc = b.getLocale().getCountry().equalsIgnoreCase(locale.getCountry());
            if (ac != bc) return ac ? -1 : 1;
            return a.getName().compareTo(b.getName());
        });
        return out;
    }

    /** Rough gender guess from engine voice names (Google, Samsung). null = unknown. */
    public static Boolean isFemale(Voice v) {
        String n = v.getName().toLowerCase(Locale.ROOT);
        if (n.contains("female") || n.contains("#female")) return true;
        if (n.contains("male")) return false;
        String[] fem = {"-x-iob", "-x-sfg", "-x-tpc", "-x-tpf", "-x-iog", "-x-ifg", "-x-ama", "-x-cfs", "-x-mfo"};
        String[] mal = {"-x-iom", "-x-iol", "-x-tmd", "-x-rjs", "-x-tpd", "-x-iod", "-x-ama", "-x-cmh", "-x-mma"};
        for (String f : fem) if (n.contains(f)) return true;
        for (String m : mal) if (n.contains(m)) return false;
        return null;
    }

    private void pickVoices() {
        List<Voice> vs = voices();
        for (Voice v : vs) {
            if (!chosen.isEmpty() && v.getName().equals(chosen)) picked = v;
            Boolean f = isFemale(v);
            if (f == null) continue;
            if (f && female == null) female = v;
            if (!f && male == null) male = v;
        }
        // fall back to the best voice for both
        if (!vs.isEmpty()) {
            if (female == null) female = vs.get(0);
            if (male == null) male = vs.get(0);
        }
    }

    public boolean isReady() { return ready; }

    /**
     * @param femaleVoice owner looks like a woman
     * @param pitch       character pitch (1 = normal)
     * @param urgent      interrupt whatever is being said
     * @param panic       0 calm .. 1 total panic (anger meter)
     */
    public void say(String text, boolean femaleVoice, float pitch, float rate, boolean urgent, float panic) {
        if (!ready || tts == null || text == null) return;
        long now = System.currentTimeMillis();
        if (!urgent && tts.isSpeaking() && now - lastSpeak < 2500) return;
        lastSpeak = now;
        String clean = text.replaceAll("[^\\p{L}\\p{N}\\s,.!?'’¡¿-]", "").trim();
        if (clean.isEmpty()) return;
        Voice v = picked != null ? picked : (femaleVoice ? female : male);
        try {
            if (v != null) tts.setVoice(v);
            else tts.setLanguage(locale);
        } catch (Exception ignored) {}
        float p = pitch * STYLE_PITCH[style];
        // one shared voice for everybody: shift it towards the character
        if (picked != null || v == null || (femaleVoice ? female == male : female == male)) p *= femaleVoice ? 1.12f : 0.9f;
        boolean exclaim = clean.endsWith("!") || clean.endsWith("?!");
        p *= 1f + panic * 0.35f + (exclaim ? 0.06f : 0f) + (rnd.nextFloat() - 0.5f) * 0.08f;
        float r = rate * STYLE_RATE[style] * (1f + panic * 0.3f + (exclaim ? 0.05f : 0f));
        tts.setPitch(Math.max(0.5f, Math.min(2.0f, p)));
        tts.setSpeechRate(Math.max(0.6f, Math.min(2.0f, r)));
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
