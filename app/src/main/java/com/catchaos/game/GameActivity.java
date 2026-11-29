package com.catchaos.game;

import android.content.Intent;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.catchaos.game.audio.AudioEngine;
import com.catchaos.game.audio.MusicStyle;
import com.catchaos.game.audio.OwnerVoice;
import com.catchaos.game.audio.Sfx;
import com.catchaos.game.engine.Breed;
import com.catchaos.game.engine.GameWorld;
import com.catchaos.game.engine.Hat;
import com.catchaos.game.engine.LevelSpec;
import com.catchaos.game.engine.Owner;
import com.catchaos.game.view.GameView;

public class GameActivity extends AppCompatActivity implements GameView.Listener {
    public static final String EXTRA_LEVEL = "level";

    private GameView view;
    private FrameLayout overlay;
    private GameWorld world;
    private LevelSpec spec;
    private OwnerVoice voice;
    private boolean reviveUsed, timeUsed, doubleUsed;
    private int lastFish;
    private boolean started;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Prefs.init(this);
        int level = getIntent().getIntExtra(EXTRA_LEVEL, 1);
        spec = new LevelSpec(level);
        FrameLayout root = new FrameLayout(this);
        view = new GameView(this);
        root.addView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        overlay = new FrameLayout(this);
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            androidx.core.graphics.Insets i = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setInsets(i.top, i.bottom);
            overlay.setPadding(i.left, i.top, i.right, i.bottom);
            return insets;
        });
        voice = new OwnerVoice(this, getResources().getConfiguration().getLocales().get(0), Prefs.ownerVoice(), Prefs.voiceStyle());
        if (!AdManager.ready()) AdManager.gatherConsent(this);
        newWorld();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (world.phase == GameWorld.PLAYING && started && !view.isPausedGame()) onPauseRequested();
                else finish();
            }
        });
    }

    private void newWorld() {
        view.setPaused(true);
        GameView.Texts tx = texts();
        synchronized (view) {
            world = new GameWorld(spec, Breed.of(Prefs.cat()), Prefs.unlocked(), view);
            view.setup(world, tx, voice, Hat.of(Prefs.hat()), this);
        }
        reviveUsed = timeUsed = doubleUsed = false;
        started = false;
        AudioEngine.get().playMusic(MusicStyle.forWorld(spec.world));
        if (BuildConfig.DEBUG) view.bot = getIntent().getBooleanExtra("bot", false);
        if (BuildConfig.DEBUG && getIntent().getBooleanExtra("autostart", false)) {
            started = true;
            view.setPaused(false);
            return;
        }
        showIntro();
    }

    private String goalText() {
        switch (spec.goal) {
            case LevelSpec.GOAL_TREASURE: return getString(R.string.goal_treasure);
            case LevelSpec.GOAL_COMBO: return getString(R.string.goal_combo, spec.goalN);
            case LevelSpec.GOAL_BREAK: return getString(R.string.goal_break, spec.goalN);
            case LevelSpec.GOAL_STEALTH: return getString(R.string.goal_stealth);
            default: return getString(R.string.goal_speed, spec.goalN);
        }
    }

    private GameView.Texts texts() {
        Resources r = getResources();
        GameView.Texts t = new GameView.Texts();
        t.go = getString(R.string.go);
        t.combo = getString(R.string.combo);
        t.spotted = getString(R.string.spotted);
        t.freeze = getString(R.string.freeze);
        t.hidden = getString(R.string.hidden);
        t.abilities[0] = getString(R.string.abil_zoomies);
        t.abilities[1] = getString(R.string.abil_sweep);
        t.abilities[2] = getString(R.string.abil_cute);
        int[] ids = {0, R.array.say_alert, R.array.say_innocent, R.array.say_mess, R.array.say_caught, R.array.say_ouch, R.array.say_cute,
                R.array.say_doorbell, R.array.say_back, R.array.say_fake, R.array.say_heard, R.array.say_wake, R.array.say_call, R.array.say_win,
                R.array.say_panic, R.array.say_dog};
        for (int i = 1; i < ids.length; i++) t.say[i] = r.getStringArray(ids[i]);
        int[] chatter = {R.array.chatter_phone, R.array.chatter_chef, R.array.chatter_worker, R.array.chatter_sleeper,
                R.array.chatter_grandma, R.array.chatter_shop, R.array.chatter_guest, R.array.chatter_parent};
        t.chatter = r.getStringArray(chatter[spec.ownerType]);
        t.goal = goalText();
        t.tipTap = getString(R.string.tip_tap);
        t.tipFreeze = getString(R.string.tip_freeze);
        t.tipHide = getString(R.string.tip_hide);
        t.tipPeek = getString(R.string.tip_peek);
        t.tipDog = getString(R.string.tip_dog);
        t.tipCam = getString(R.string.tip_cam);
        return t;
    }

    // ---------------- overlays ----------------

    private LinearLayout showPanel() {
        overlay.removeAllViews();
        overlay.setBackgroundColor(0x88000000);
        overlay.setClickable(true);
        LinearLayout panel = Ui.panel(this);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER);
        int m = Ui.dp(this, 22);
        lp.setMargins(m, m, m, m);
        android.widget.ScrollView sc = new android.widget.ScrollView(this);
        sc.addView(panel);
        overlay.addView(sc, lp);
        panel.setScaleX(0.85f);
        panel.setScaleY(0.85f);
        panel.setAlpha(0f);
        panel.animate().scaleX(1f).scaleY(1f).alpha(1f).setDuration(220).start();
        return panel;
    }

    private void hideOverlay() {
        overlay.removeAllViews();
        overlay.setBackgroundColor(Color.TRANSPARENT);
        overlay.setClickable(false);
    }

    private TextView line(String s, float sp, int color) {
        TextView t = Ui.ink(this, s, sp);
        t.setTextColor(color);
        t.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 4));
        return t;
    }

    private void showIntro() {
        LinearLayout p = showPanel();
        p.addView(line(getString(R.string.level_n, spec.number), 30, Ui.INK));
        p.addView(line(Ui.worldName(this, spec.world), 18, 0xFF8D6E63));
        String[] hints = getResources().getStringArray(R.array.owner_hints);
        TextView hint = line(hints[spec.ownerType], 16, 0xFF6D4C41);
        hint.setTypeface(null, android.graphics.Typeface.ITALIC);
        p.addView(hint);
        p.addView(divider());
        p.addView(line("⭐  " + getString(R.string.goal_target, Ui.money(world.target)), 18, Ui.INK));
        p.addView(line("⭐⭐  " + Ui.money(Math.round(world.target * 1.5f)), 18, Ui.INK));
        p.addView(line("⭐⭐⭐  " + goalText(), 18, Ui.INK));
        if (spec.doorbells > 0) p.addView(line(getString(R.string.hint_doorbell), 15, 0xFF00897B));
        if (spec.peekChance > 0) p.addView(line(getString(R.string.hint_peek), 15, 0xFFC62828));
        if (spec.dog) p.addView(line(getString(R.string.hint_dog), 15, 0xFFC62828));
        if (spec.cctv) p.addView(line(getString(R.string.hint_cam), 15, 0xFFC62828));
        String skill = null;
        if (spec.number == LevelSpec.ZOOMIES_LEVEL) skill = getString(R.string.abil_zoomies) + ": " + getString(R.string.skill_zoomies);
        if (spec.number == LevelSpec.SWEEP_LEVEL) skill = getString(R.string.abil_sweep) + ": " + getString(R.string.skill_sweep);
        if (spec.number == LevelSpec.CUTE_LEVEL) skill = getString(R.string.abil_cute) + ": " + getString(R.string.skill_cute);
        if (skill != null) {
            p.addView(divider());
            p.addView(line(getString(R.string.new_skill), 18, 0xFF8E24AA));
            p.addView(line(skill, 15, 0xFF6A1B9A));
        }
        p.addView(Ui.button(this, getString(R.string.start), v -> {
            hideOverlay();
            started = true;
            view.setPaused(false);
        }));
        p.addView(Ui.button(this, getString(R.string.back), R.drawable.btn_alt, v -> finish()));
    }

    private View divider() {
        View d = new View(this);
        d.setBackgroundColor(0x335D2E0C);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 2));
        lp.setMargins(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
        d.setLayoutParams(lp);
        return d;
    }

    @Override
    public void onPauseRequested() {
        if (!started || world.phase != GameWorld.PLAYING) return;
        view.setPaused(true);
        voice.stop();
        LinearLayout p = showPanel();
        p.addView(line(getString(R.string.paused), 30, Ui.INK));
        p.addView(Ui.button(this, getString(R.string.resume), v -> { hideOverlay(); view.setPaused(false); }));
        p.addView(Ui.button(this, getString(R.string.restart), R.drawable.btn_alt, v -> newWorld()));
        p.addView(Ui.button(this, getString(R.string.levels), R.drawable.btn_alt, v -> finish()));
    }

    @Override
    public void onGameEnd(int phase) {
        if (isFinishing()) return;
        overlay.postDelayed(() -> {
            if (!isFinishing()) showResults(phase);
        }, phase == GameWorld.CAUGHT ? 1500 : 1200);
    }

    private void showResults(int phase) {
        view.setPaused(true);
        LinearLayout p = showPanel();
        if (phase == GameWorld.WON) {
            int stars = world.stars();
            int fish = world.fishEarned();
            boolean first = Prefs.completeLevel(spec.number, stars, world.damage);
            if (first) fish += 20;
            lastFish = fish;
            Prefs.addFish(fish);
            p.addView(line(getString(R.string.win_title), 30, 0xFF2E7D32));
            p.addView(starRow(stars));
            p.addView(line(getString(R.string.damage) + ": " + Ui.money(world.damage), 20, Ui.INK));
            if (world.goalDone()) p.addView(line("✔ " + goalText(), 15, 0xFF2E7D32));
            else p.addView(line("✖ " + goalText(), 15, 0xFF9E9E9E));
            TextView fishView = line(getString(R.string.fish_earned, fish), 22, 0xFF00897B);
            p.addView(fishView);
            if (spec.number < LevelSpec.COUNT) {
                p.addView(Ui.button(this, getString(R.string.next), v -> leave(() -> {
                    spec = new LevelSpec(spec.number + 1);
                    newWorld();
                })));
            }
            if (!doubleUsed) {
                p.addView(Ui.button(this, getString(R.string.ad_double, fish), R.drawable.btn_ad, v -> {
                    if (!AdManager.rewardedReady()) { toast(R.string.ad_not_ready); return; }
                    AdManager.showRewarded(this, () -> {
                        doubleUsed = true;
                        Prefs.addFish(lastFish);
                        fishView.setText(getString(R.string.fish_earned, lastFish * 2));
                        v.setVisibility(View.GONE);
                        AudioEngine.get().play(Sfx.CASH, 1f);
                    }, () -> {});
                }));
            }
            p.addView(Ui.button(this, getString(R.string.retry), R.drawable.btn_alt, v -> leave(this::newWorld)));
            p.addView(Ui.button(this, getString(R.string.levels), R.drawable.btn_alt, v -> leave(this::finish)));
        } else {
            int fish = world.fishEarned();
            if (fish > 0) Prefs.addFish(fish);
            boolean caught = phase == GameWorld.CAUGHT;
            p.addView(line(getString(caught ? R.string.lose_caught : R.string.lose_time), 28, 0xFFC62828));
            p.addView(line(getString(R.string.damage) + ": " + Ui.money(world.damage) + "  /  " + Ui.money(world.target), 18, Ui.INK));
            if (fish > 0) p.addView(line(getString(R.string.fish_earned, fish), 18, 0xFF00897B));
            if (caught && !reviveUsed) {
                p.addView(Ui.button(this, getString(R.string.ad_revive), R.drawable.btn_ad, v -> {
                    if (!AdManager.rewardedReady()) { toast(R.string.ad_not_ready); return; }
                    AdManager.showRewarded(this, () -> {
                        reviveUsed = true;
                        view.resumeAfterRevive();
                        synchronized (view) { world.revive(); }
                        hideOverlay();
                        view.setPaused(false);
                    }, () -> {});
                }));
            }
            if (!caught && !timeUsed) {
                p.addView(Ui.button(this, getString(R.string.ad_time), R.drawable.btn_ad, v -> {
                    if (!AdManager.rewardedReady()) { toast(R.string.ad_not_ready); return; }
                    AdManager.showRewarded(this, () -> {
                        timeUsed = true;
                        view.resumeAfterRevive();
                        synchronized (view) { world.extraTime(10f); }
                        hideOverlay();
                        view.setPaused(false);
                    }, () -> {});
                }));
            }
            p.addView(Ui.button(this, getString(R.string.retry), v -> leave(this::newWorld)));
            p.addView(Ui.button(this, getString(R.string.levels), R.drawable.btn_alt, v -> leave(this::finish)));
        }
    }

    private void leave(Runnable after) {
        voice.stop();
        AdManager.onLevelEnd(this, spec.number, after);
    }

    private View starRow(int stars) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        for (int i = 0; i < 3; i++) {
            TextView s = new TextView(this);
            s.setText(i < stars ? "★" : "☆");
            s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 54);
            s.setTextColor(i < stars ? 0xFFFFB300 : 0xFFBDBDBD);
            s.setShadowLayer(6, 0, 3, 0x88000000);
            s.setScaleX(0f);
            s.setScaleY(0f);
            final int idx = i;
            s.animate().scaleX(1f).scaleY(1f).setStartDelay(250 + i * 280L).setDuration(260)
                    .withStartAction(() -> { if (idx < stars) AudioEngine.get().play(Sfx.STAR, 1f); }).start();
            row.addView(s);
        }
        return row;
    }

    private void toast(int res) { Toast.makeText(this, res, Toast.LENGTH_SHORT).show(); }

    @Override
    protected void onPause() {
        super.onPause();
        if (started && world.phase == GameWorld.PLAYING && !view.isPausedGame()) onPauseRequested();
        voice.stop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        view.release();
        voice.shutdown();
        for (Owner o : world.owners) o.anim = 0;
    }

    public static void start(AppCompatActivity a, int level) {
        a.startActivity(new Intent(a, GameActivity.class).putExtra(EXTRA_LEVEL, level));
    }
}
