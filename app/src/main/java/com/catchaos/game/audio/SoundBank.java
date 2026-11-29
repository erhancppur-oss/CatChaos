package com.catchaos.game.audio;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.SoundPool;

import java.util.Random;

/**
 * Real recordings (cats, people, breaking glass) played with SoundPool.
 * Files are in assets/sfx; their authors and licences are listed in the Credits screen.
 */
public final class SoundBank {
    public static final int MEOW = 0, MEOW_CUTE = 1, MEOW_LONG = 2, HISS = 3, PURR = 4, SNORE = 5, SCREAM = 6, SCREAM2 = 7,
            AHHH = 8, LAUGH = 9, LAUGH_MAN = 10, GIGGLE = 11, GLASS = 12, ANGRY_CAT = 13, BARK = 14;

    private static final String[][] FILES = {
            {"meow1.wav", "meow2.wav", "meow3.wav", "meow4.wav", "meow5.wav"}, // MEOW
            {"meow_cute1.wav", "meow_cute2.wav"},                                // MEOW_CUTE
            {"meow_long.wav"},                                                   // MEOW_LONG
            {"hiss.wav"},                                                        // HISS
            {"purr.wav"},                                                        // PURR
            {"snore1.wav", "snore2.wav"},                                        // SNORE
            {"scream.wav"},                                                      // SCREAM
            {"scream2.wav"},                                                     // SCREAM2
            {"ahhh.mp3", "ahhh.wav"},                                                        // AHHH
            {"laugh_girl.wav"},                                                  // LAUGH
            {"laugh_man.wav"},                                                   // LAUGH_MAN
            {"giggle.wav"},                                                      // GIGGLE
            {"glass1.wav", "glass2.wav", "glass3.wav", "glass4.wav"},            // GLASS
            {"angry1.wav", "angry2.wav"},                                        // ANGRY_CAT
            {"bark1.wav", "bark2.wav", "bark3.wav"},                             // BARK
    };

    private static SoundBank instance;

    public static synchronized SoundBank get(Context c) {
        if (instance == null) instance = new SoundBank(c.getApplicationContext());
        return instance;
    }

    private final SoundPool pool;
    private final int[][] ids = new int[FILES.length][];
    private final Random rnd = new Random();
    private volatile boolean catOn = true, humanOn = true, sfxOn = true;
    private int purrStream;

    private SoundBank(Context c) {
        pool = new SoundPool.Builder()
                .setMaxStreams(10)
                .setAudioAttributes(new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build())
                .build();
        for (int g = 0; g < FILES.length; g++) {
            java.util.ArrayList<Integer> ok = new java.util.ArrayList<>();
            for (int k = 0; k < FILES[g].length; k++) {
                try (AssetFileDescriptor fd = c.getAssets().openFd("sfx/" + FILES[g][k])) {
                    ok.add(pool.load(fd, 1));
                } catch (Exception e) {
                    // file not bundled
                }
            }
            ids[g] = new int[ok.size()];
            for (int k = 0; k < ok.size(); k++) ids[g][k] = ok.get(k);
        }
    }

    public void setSfxOn(boolean on) { sfxOn = on; }

    private boolean allowed(int g) {
        if (!sfxOn) return false;
        return true;
    }

    public static boolean isCat(int g) {
        return g == MEOW || g == MEOW_CUTE || g == MEOW_LONG || g == HISS || g == PURR || g == ANGRY_CAT;
    }

    public void play(int group, float vol) { play(group, vol, 0.92f + rnd.nextFloat() * 0.16f); }

    public void play(int group, float vol, float rate) {
        if (!allowed(group) || group < 0 || group >= ids.length) return;
        int[] g = ids[group];
        if (g.length == 0) return;
        int id = g[rnd.nextInt(g.length)];
        if (id == 0) return;
        float v = Math.max(0f, Math.min(1f, vol));
        pool.play(id, v, v, 1, 0, Math.max(0.5f, Math.min(2f, rate)));
    }

    public void startPurr() {
        if (!sfxOn || ids[PURR].length == 0 || ids[PURR][0] == 0) return;
        stopPurr();
        purrStream = pool.play(ids[PURR][0], 0.6f, 0.6f, 1, -1, 1f);
    }

    public void stopPurr() {
        if (purrStream != 0) {
            pool.stop(purrStream);
            purrStream = 0;
        }
    }

    public void pauseAll() { pool.autoPause(); }

    public void resumeAll() { pool.autoResume(); }
}
