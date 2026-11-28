package com.catchaos.game.audio;

import java.util.List;
import java.util.Random;

/** Synthesized sound effects (UI, impacts). Real cat / human / glass recordings live in {@link SoundBank}. */
public final class Sfx {
    public static final int CLICK = 0, BEEP = 1, GO = 2, SWAT = 3, JUMP = 4, LAND = 5, THUD = 6, BOING = 7,
            CERAMIC = 8, PORCELAIN = 9, CLANG = 10, SPLAT = 11, ZAP = 12, FLUTTER = 13, COINS = 14, POOF = 15,
            DING = 16, BLOOP = 17, DOORBELL = 18, STEP = 19, ALARM = 20, COMBO = 21, STAR = 22, WIN = 23, FAIL = 24,
            CASH = 25, WARN = 26, SWEEP = 27, TICK = 28, RUSTLE = 29, CLINK = 30, TAPE = 31, KEYS = 32, SIZZLE = 33;

    private static final int SR = AudioEngine.SR;
    private static final Random R = new Random(11);

    static void build(List<float[]> out) {
        out.add(tone(1900, 1300, 0.03f, 0.35f, 0));                   // CLICK
        out.add(tone(880, 880, 0.16f, 0.55f, 2));                     // BEEP
        out.add(arp(new int[]{76, 83, 88}, 0.07f, 0.55f, 2));          // GO
        out.add(whoosh(0.16f, 0.45f, 2400));                          // SWAT
        out.add(whoosh(0.12f, 0.25f, 1200));                          // JUMP
        out.add(thump(0.09f, 0.5f, 110));                             // LAND
        out.add(thump(0.22f, 0.95f, 70));                             // THUD
        out.add(boing());                                             // BOING
        out.add(shatter(0.5f, 0.9f, 2200, 5200, 14));                 // CERAMIC
        out.add(shatter(0.6f, 0.85f, 3200, 7800, 18));                // PORCELAIN
        out.add(clang());                                             // CLANG
        out.add(splat());                                             // SPLAT
        out.add(zap());                                               // ZAP
        out.add(flutter());                                           // FLUTTER
        out.add(coins());                                             // COINS
        out.add(noise(0.4f, 0.4f, 0.08f, 0.5f));                      // POOF
        out.add(bell(new float[]{2093, 2093 * 2.76f}, 0.9f, 0.5f));    // DING
        out.add(arp(new int[]{84, 91}, 0.06f, 0.35f, 0));              // BLOOP
        out.add(doorbell());                                          // DOORBELL
        out.add(thump(0.08f, 0.4f, 160));                             // STEP
        out.add(alarm());                                             // ALARM
        out.add(arp(new int[]{72, 76, 79, 84}, 0.05f, 0.4f, 1));       // COMBO
        out.add(arp(new int[]{88, 93, 100}, 0.06f, 0.4f, 0));          // STAR
        out.add(arp(new int[]{72, 76, 79, 84, 88, 91}, 0.09f, 0.45f, 1)); // WIN
        out.add(sadTrombone());                                       // FAIL
        out.add(cash());                                              // CASH
        out.add(arp(new int[]{91, 91}, 0.05f, 0.4f, 2));               // WARN
        out.add(whoosh(0.4f, 0.55f, 1800));                           // SWEEP
        out.add(tone(1400, 1400, 0.04f, 0.3f, 0));                    // TICK
        out.add(noise(0.35f, 0.18f, 0.3f, 0.15f));                    // RUSTLE
        out.add(bell(new float[]{2600, 2600 * 2.4f}, 0.35f, 0.3f));    // CLINK
        out.add(noise(0.5f, 0.2f, 0.9f, 0.05f));                      // TAPE
        out.add(keys());                                              // KEYS
        out.add(noise(1.0f, 0.12f, 0.95f, 0.3f));                     // SIZZLE
    }

    private static float wave(int w, double ph) {
        switch (w) {
            case 1: return (float) (1 - 4 * Math.abs((ph % 1) - 0.5));
            case 2: return (ph % 1) < 0.5 ? 0.6f : -0.6f;
            default: return (float) Math.sin(ph * 2 * Math.PI);
        }
    }

    private static float[] tone(float f0, float f1, float dur, float vol, int w) {
        int n = (int) (dur * SR);
        float[] d = new float[n];
        double ph = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            ph += (f0 + (f1 - f0) * t) / SR;
            float env = Math.min(1f, i / 40f) * (1 - t);
            d[i] = wave(w, ph) * env * vol;
        }
        return d;
    }

    private static float[] arp(int[] notes, float step, float vol, int w) {
        int per = (int) (step * SR);
        int n = per * notes.length + (int) (0.25f * SR);
        float[] d = new float[n];
        for (int k = 0; k < notes.length; k++) {
            double f = 440.0 * Math.pow(2, (notes[k] - 69) / 12.0);
            double ph = 0;
            int start = k * per;
            int len = (int) (0.28f * SR);
            for (int i = 0; i < len && start + i < n; i++) {
                ph += f / SR;
                float env = Math.min(1f, i / 30f) * (float) Math.exp(-i / (0.09 * SR));
                d[start + i] += wave(w, ph) * env * vol;
            }
        }
        return d;
    }

    private static float[] whoosh(float dur, float vol, float cutoff) {
        int n = (int) (dur * SR);
        float[] d = new float[n];
        float lp = 0, bp = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            float env = (float) Math.sin(Math.PI * t);
            float c = (cutoff * (0.4f + t)) / SR;
            float x = R.nextFloat() * 2 - 1;
            lp += c * (x - lp);
            bp += c * (lp - bp);
            d[i] = (lp - bp) * env * vol * 3f;
        }
        return d;
    }

    private static float[] thump(float dur, float vol, float f) {
        int n = (int) (dur * SR);
        float[] d = new float[n];
        double ph = 0;
        float lp = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            ph += f * (1.4f - 0.6f * t) / SR;
            float x = R.nextFloat() * 2 - 1;
            lp += 0.12f * (x - lp);
            float env = (float) Math.exp(-t * 6);
            d[i] = ((float) Math.sin(ph * 2 * Math.PI) * 0.8f + lp * 0.6f * (float) Math.exp(-t * 18)) * env * vol;
        }
        return d;
    }

    private static float[] boing() {
        int n = (int) (0.35f * SR);
        float[] d = new float[n];
        double ph = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            float f = 220 + 160 * (float) Math.sin(t * 40) * (1 - t);
            ph += f / SR;
            d[i] = (float) Math.sin(ph * 2 * Math.PI) * (float) Math.exp(-t * 5) * 0.5f;
        }
        return d;
    }

    /** Breaking ceramic: an impact crack followed by many tiny ringing shards. */
    private static float[] shatter(float dur, float vol, float fLo, float fHi, int shards) {
        int n = (int) (dur * SR);
        float[] d = new float[n];
        // crack
        float hp = 0, prev = 0;
        for (int i = 0; i < (int) (0.06f * SR); i++) {
            float x = R.nextFloat() * 2 - 1;
            hp = 0.7f * (hp + x - prev);
            prev = x;
            d[i] += hp * vol * (1 - i / (0.06f * SR));
        }
        // body thump
        double ph = 0;
        for (int i = 0; i < (int) (0.08f * SR); i++) {
            ph += 180.0 / SR;
            d[i] += (float) Math.sin(ph * 2 * Math.PI) * 0.5f * vol * (1 - i / (0.08f * SR));
        }
        // shards
        for (int s = 0; s < shards; s++) {
            int start = (int) (R.nextFloat() * R.nextFloat() * (n * 0.7f));
            float f = fLo + R.nextFloat() * (fHi - fLo);
            float a = (0.2f + R.nextFloat() * 0.5f) * vol * (1f - start / (float) n);
            int len = (int) ((0.03f + R.nextFloat() * 0.09f) * SR);
            double p = R.nextFloat();
            for (int i = 0; i < len && start + i < n; i++) {
                p += f / SR;
                float env = (float) Math.exp(-i / (len * 0.25f));
                d[start + i] += ((float) Math.sin(p * 2 * Math.PI) * 0.7f + (float) Math.sin(p * 2 * Math.PI * 2.3) * 0.3f) * env * a;
            }
            // tiny tick
            for (int i = 0; i < 40 && start + i < n; i++) d[start + i] += (R.nextFloat() * 2 - 1) * a * 0.6f * (1 - i / 40f);
        }
        return d;
    }

    private static float[] clang() {
        int n = (int) (1.0f * SR);
        float[] d = new float[n];
        float[] fr = {420, 1130, 1780, 2600, 3410};
        for (int k = 0; k < fr.length; k++) {
            double ph = 0;
            float decay = 0.25f + 0.15f * (fr.length - k) / fr.length;
            for (int i = 0; i < n; i++) {
                ph += fr[k] * (1 + 0.002 * Math.sin(i / 300.0)) / SR;
                d[i] += (float) Math.sin(ph * 2 * Math.PI) * (float) Math.exp(-i / (decay * SR)) * 0.16f;
            }
        }
        for (int i = 0; i < 300; i++) d[i] += (R.nextFloat() * 2 - 1) * 0.5f * (1 - i / 300f);
        return d;
    }

    private static float[] splat() {
        int n = (int) (0.35f * SR);
        float[] d = new float[n];
        float lp = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            float x = R.nextFloat() * 2 - 1;
            lp += (0.25f - 0.2f * t) * (x - lp);
            d[i] = lp * (float) Math.exp(-t * 7) * 1.6f;
        }
        // wet bubbles
        for (int b = 0; b < 6; b++) {
            int st = (int) (R.nextFloat() * n * 0.6f);
            double ph = 0;
            float f = 300 + R.nextFloat() * 500;
            for (int i = 0; i < 800 && st + i < n; i++) {
                ph += (f + i * 0.8f) / SR;
                d[st + i] += (float) Math.sin(ph * 2 * Math.PI) * 0.15f * (1 - i / 800f);
            }
        }
        return d;
    }

    private static float[] zap() {
        int n = (int) (0.45f * SR);
        float[] d = new float[n];
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            float buzz = ((i / 70) % 2 == 0 ? 0.5f : -0.5f);
            float crackle = R.nextFloat() < 0.08f ? (R.nextFloat() * 2 - 1) : 0;
            d[i] = (buzz * 0.35f + crackle) * (float) Math.exp(-t * 4) * 0.6f;
        }
        return d;
    }

    private static float[] flutter() {
        int n = (int) (0.4f * SR);
        float[] d = new float[n];
        float lp = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            float x = R.nextFloat() * 2 - 1;
            lp += 0.3f * (x - lp);
            float am = 0.5f + 0.5f * (float) Math.sin(t * 90);
            d[i] = lp * am * (1 - t) * 0.5f;
        }
        return d;
    }

    private static float[] coins() {
        int n = (int) (0.8f * SR);
        float[] d = new float[n];
        for (int c = 0; c < 9; c++) {
            int st = (int) (R.nextFloat() * n * 0.6f);
            float f = 3500 + R.nextFloat() * 2500;
            double ph = 0;
            for (int i = 0; i < 2500 && st + i < n; i++) {
                ph += f / SR;
                d[st + i] += (float) Math.sin(ph * 2 * Math.PI) * 0.18f * (float) Math.exp(-i / 500.0);
            }
        }
        return d;
    }

    private static float[] noise(float dur, float vol, float bright, float attack) {
        int n = (int) (dur * SR);
        float[] d = new float[n];
        float lp = 0;
        for (int i = 0; i < n; i++) {
            float t = (float) i / n;
            float x = R.nextFloat() * 2 - 1;
            lp += bright * (x - lp);
            float env = t < attack ? t / attack : (1 - t) / (1 - attack);
            d[i] = lp * env * vol * 2f;
        }
        return d;
    }

    private static float[] bell(float[] fr, float dur, float vol) {
        int n = (int) (dur * SR);
        float[] d = new float[n];
        for (int k = 0; k < fr.length; k++) {
            double ph = 0;
            for (int i = 0; i < n; i++) {
                ph += fr[k] / SR;
                d[i] += (float) Math.sin(ph * 2 * Math.PI) * (float) Math.exp(-i / (0.18 * SR * (k == 0 ? 1.5 : 0.6))) * vol / (k + 1);
            }
        }
        return d;
    }

    private static float[] doorbell() {
        int n = (int) (1.3f * SR);
        float[] d = new float[n];
        float[][] notes = {{659.25f, 0f}, {523.25f, 0.45f}};
        for (float[] no : notes) {
            int st = (int) (no[1] * SR);
            double ph = 0;
            for (int i = 0; st + i < n; i++) {
                ph += no[0] / SR;
                float env = (float) Math.exp(-i / (0.35 * SR));
                d[st + i] += ((float) Math.sin(ph * 2 * Math.PI) + 0.3f * (float) Math.sin(ph * 4 * Math.PI)) * env * 0.4f;
            }
        }
        return d;
    }

    private static float[] alarm() {
        int n = (int) (0.4f * SR);
        float[] d = new float[n];
        double ph = 0;
        for (int i = 0; i < n; i++) {
            ph += 2600.0 / SR;
            boolean on = (i / (SR / 16)) % 2 == 0;
            d[i] = on ? ((ph % 1) < 0.5 ? 0.25f : -0.25f) : 0;
        }
        return d;
    }

    private static float[] sadTrombone() {
        int n = (int) (1.6f * SR);
        float[] d = new float[n];
        float[] notes = {311.1f, 293.7f, 277.2f, 261.6f};
        float[] lens = {0.3f, 0.3f, 0.3f, 0.7f};
        int pos = 0;
        for (int k = 0; k < 4; k++) {
            int len = (int) (lens[k] * SR);
            double ph = 0;
            for (int i = 0; i < len && pos + i < n; i++) {
                float vib = k == 3 ? (float) Math.sin(i / (float) SR * 2 * Math.PI * 6) * 6 : 0;
                ph += (notes[k] + vib) / SR;
                float x = (float) (2 * (ph % 1) - 1);
                float env = Math.min(1f, i / 300f) * (1 - (float) i / len * 0.6f);
                d[pos + i] += x * env * 0.22f;
            }
            pos += len;
        }
        // soften
        float lp = 0;
        for (int i = 0; i < n; i++) { lp += 0.25f * (d[i] - lp); d[i] = lp; }
        return d;
    }

    private static float[] cash() {
        int n = (int) (0.7f * SR);
        float[] d = new float[n];
        float[] c = coins();
        for (int i = 0; i < Math.min(n, c.length); i++) d[i] += c[i] * 0.6f;
        float[] b = bell(new float[]{2637, 3951}, 0.6f, 0.4f);
        int st = (int) (0.12f * SR);
        for (int i = 0; i < b.length && st + i < n; i++) d[st + i] += b[i];
        return d;
    }

    private static float[] keys() {
        int n = (int) (0.6f * SR);
        float[] d = new float[n];
        for (int k = 0; k < 7; k++) {
            int st = (int) (k * 0.08f * SR + R.nextFloat() * 400);
            for (int i = 0; i < 500 && st + i < n; i++) d[st + i] += (R.nextFloat() * 2 - 1) * 0.3f * (float) Math.exp(-i / 90.0);
        }
        return d;
    }

    private Sfx() {}
}
