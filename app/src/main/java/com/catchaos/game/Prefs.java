package com.catchaos.game;

import android.content.Context;
import android.content.SharedPreferences;

import com.catchaos.game.engine.LevelSpec;

/** Settings and progress, stored on the device only. */
public final class Prefs {
    private static SharedPreferences sp;

    public static void init(Context c) {
        if (sp == null) sp = c.getApplicationContext().getSharedPreferences("catchaos", Context.MODE_PRIVATE);
    }

    // ---- settings ----
    public static boolean music() { return sp.getBoolean("music", true); }
    public static void setMusic(boolean v) { sp.edit().putBoolean("music", v).apply(); }

    public static boolean sfx() { return sp.getBoolean("sfx", true); }
    public static void setSfx(boolean v) { sp.edit().putBoolean("sfx", v).apply(); }

    public static boolean voice() { return sp.getBoolean("voice", true); }
    public static void setVoice(boolean v) { sp.edit().putBoolean("voice", v).apply(); }

    /** TTS voice name for the owners; "" = automatic (best male / female voice). */
    public static String ownerVoice() { return sp.getString("owner_voice", ""); }
    public static void setOwnerVoice(String v) { sp.edit().putString("owner_voice", v).apply(); }

    /** 0 lively (default), 1 natural, 2 calm */
    public static int voiceStyle() { return sp.getInt("voice_style", 0); }
    public static void setVoiceStyle(int v) { sp.edit().putInt("voice_style", v).apply(); }

    public static boolean bubbles() { return sp.getBoolean("bubbles", true); }
    public static void setBubbles(boolean v) { sp.edit().putBoolean("bubbles", v).apply(); }

    public static boolean vibration() { return sp.getBoolean("vibe", true); }
    public static void setVibration(boolean v) { sp.edit().putBoolean("vibe", v).apply(); }

    // ---- progress ----
    public static int unlocked() { return sp.getInt("unlocked", 1); }

    public static int stars(int level) { return sp.getInt("stars_" + level, 0); }

    public static int best(int level) { return sp.getInt("best_" + level, 0); }

    /** @return true if this was the first time the level was beaten */
    public static boolean completeLevel(int level, int stars, int damage) {
        SharedPreferences.Editor e = sp.edit();
        boolean first = stars(level) == 0;
        if (stars > stars(level)) e.putInt("stars_" + level, stars);
        if (damage > best(level)) e.putInt("best_" + level, damage);
        if (level + 1 > unlocked()) e.putInt("unlocked", Math.min(LevelSpec.COUNT, level + 1));
        e.apply();
        return first;
    }

    public static int totalStars() {
        int t = 0;
        for (int i = 1; i <= LevelSpec.COUNT; i++) t += stars(i);
        return t;
    }

    public static int worldStars(int world) {
        int t = 0;
        for (int i = 1; i <= LevelSpec.PER_WORLD; i++) t += stars(world * LevelSpec.PER_WORLD + i);
        return t;
    }

    // ---- fish (currency) ----
    public static int fish() { return sp.getInt("fish", 0); }
    public static void addFish(int n) { sp.edit().putInt("fish", Math.max(0, fish() + n)).apply(); }

    public static boolean spend(int n) {
        if (fish() < n) return false;
        sp.edit().putInt("fish", fish() - n).apply();
        return true;
    }

    // ---- collection ----
    public static boolean ownsCat(int i) { return i == 0 || (sp.getInt("cats", 1) & (1 << i)) != 0; }
    public static void buyCat(int i) { sp.edit().putInt("cats", sp.getInt("cats", 1) | (1 << i)).apply(); }
    public static int cat() { return sp.getInt("cat", 0); }
    public static void setCat(int i) { sp.edit().putInt("cat", i).apply(); }

    public static boolean ownsHat(int i) { return i == 0 || (sp.getInt("hats", 1) & (1 << i)) != 0; }
    public static void buyHat(int i) { sp.edit().putInt("hats", sp.getInt("hats", 1) | (1 << i)).apply(); }
    public static int hat() { return sp.getInt("hat", 0); }
    public static void setHat(int i) { sp.edit().putInt("hat", i).apply(); }

    public static long lastFreeFish() { return sp.getLong("free_fish", 0); }
    public static void setLastFreeFish(long t) { sp.edit().putLong("free_fish", t).apply(); }

    public static boolean seen(String key) { return sp.getBoolean("seen_" + key, false); }
    public static void setSeen(String key) { sp.edit().putBoolean("seen_" + key, true).apply(); }

    private Prefs() {}
}
