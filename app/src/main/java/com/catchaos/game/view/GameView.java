package com.catchaos.game.view;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import com.catchaos.game.Prefs;
import com.catchaos.game.audio.AudioEngine;
import com.catchaos.game.audio.OwnerVoice;
import com.catchaos.game.audio.Sfx;
import com.catchaos.game.audio.SoundBank;
import com.catchaos.game.engine.Cat;
import com.catchaos.game.engine.GameWorld;
import com.catchaos.game.engine.Hat;
import com.catchaos.game.engine.Item;
import com.catchaos.game.engine.ItemType;
import com.catchaos.game.engine.LevelSpec;
import com.catchaos.game.engine.Mat;
import com.catchaos.game.engine.Owner;
import com.catchaos.game.engine.Room;

import java.util.Locale;
import java.util.Random;

/** Game loop, rendering and input. */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable, GameWorld.Events {

    public interface Listener {
        void onGameEnd(int phase);
        void onPauseRequested();
    }

    /** Localised texts the view needs. */
    public static final class Texts {
        public String go, combo, spotted, freeze, hidden, newSkill;
        public String[] abilities = new String[3];
        public String[][] say = new String[16][];
        public String[] chatter;
        public String goal;
        public String tipTap, tipFreeze, tipHide, tipPeek, tipDog, tipCam;
    }

    private final SurfaceHolder holder;
    private Thread thread;
    private volatile boolean running;
    private volatile boolean paused;
    private GameWorld world;
    private Listener listener;
    private Texts tx;
    private OwnerVoice voice;
    private SoundBank bank;
    private Hat hat = Hat.NONE;
    private final RoomPainter roomPainter = new RoomPainter();
    private final ItemPainter itemPainter = new ItemPainter();
    private final CatPainter catPainter = new CatPainter();
    private final OwnerPainter ownerPainter = new OwnerPainter();
    private final DogPainter dogPainter = new DogPainter();
    private Fx fx;
    private Bitmap bg;
    private int bgW, bgH;
    private float scale, offX, offY, density;
    private float time;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint s = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint t = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rf = new RectF();
    private final Random rnd = new Random();
    private final String[] bubbleText = new String[2];
    private final float[] bubbleT = new float[2];
    private float countPulse;
    private String countText;
    private float comboShow;
    private int comboShown;
    private float snoreT = 2f, lastSpottedSound;
    private float tipT;
    private String tip;
    private boolean freezeTipShown, hideTipShown;
    private float insetTop, insetBottom;
    private boolean ended;
    private float catMeowCooldown;
    private final Vibrator vibrator;

    // buttons (screen px)
    private final RectF pauseBtn = new RectF();
    private final RectF freezeBtn = new RectF();
    private final RectF[] abilBtn = {new RectF(), new RectF(), new RectF()};

    public GameView(Context c) {
        super(c);
        holder = getHolder();
        holder.addCallback(this);
        density = c.getResources().getDisplayMetrics().density;
        t.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        s.setStyle(Paint.Style.STROKE);
        s.setStrokeCap(Paint.Cap.ROUND);
        vibrator = (Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE);
        bank = SoundBank.get(c);
        setFocusable(true);
    }

    public void setup(GameWorld w, Texts texts, OwnerVoice v, Hat hat, Listener l) {
        this.world = w;
        this.tx = texts;
        this.voice = v;
        this.hat = hat;
        this.listener = l;
        fx = new Fx(w.room.surfaces);
        bg = null;
        ended = false;
        tip = w.spec.number == 1 ? texts.tipTap : null;
        tipT = tip != null ? 6f : 0;
        if (tip == null && w.dog != null && !Prefs.seen("tip_dog")) { Prefs.setSeen("tip_dog"); tip = texts.tipDog; tipT = 6f; }
        else if (tip == null && w.cctv != null && !Prefs.seen("tip_cam")) { Prefs.setSeen("tip_cam"); tip = texts.tipCam; tipT = 6f; }
    }

    // ---- demo mode (animated menu background) ----
    private boolean demo;
    private float demoT, demoAge;
    private com.catchaos.game.engine.Breed demoBreed = com.catchaos.game.engine.Breed.GINGER;

    public void setDemo(com.catchaos.game.engine.Breed breed, Hat h) {
        demo = true;
        demoBreed = breed;
        hat = h;
        newDemoWorld();
    }

    private void newDemoWorld() {
        int maxWorld = Math.max(0, (Prefs.unlocked() - 1) / LevelSpec.PER_WORLD);
        int lvl = rnd.nextInt(maxWorld + 1) * LevelSpec.PER_WORLD + 1 + rnd.nextInt(3);
        GameWorld w = new GameWorld(new LevelSpec(lvl), demoBreed, 99, this);
        w.countdown = 0.01f;
        world = w;
        fx = new Fx(w.room.surfaces);
        bg = null;
        ended = false;
        demoT = 1.2f;
        demoAge = 0;
    }

    /** Debug: the game plays itself (for store screenshots). */
    public boolean bot;

    private void demoStep(float dt) {
        demoAge += dt;
        if (bot && world.phase != GameWorld.PLAYING) return;
        if (!bot && (world.phase != GameWorld.PLAYING && world.phase != GameWorld.COUNTDOWN || demoAge > 40f)) {
            demoT -= dt;
            if (demoT < -2.5f) newDemoWorld();
            return;
        }
        if (!bot) world.suspicion = Math.min(world.suspicion, 0.5f);
        boolean danger = false;
        for (Owner o : world.owners) if (o.state == Owner.ALERT || o.state == Owner.PEEK_WARN || o.watching()) danger = true;
        if (world.dog != null && world.dog.state != com.catchaos.game.engine.Dog.SLEEP) danger = true;
        if (danger) { world.cat.freeze(); return; }
        demoT -= dt;
        if (demoT <= 0 && !world.cat.busy()) {
            demoT = 1.4f + rnd.nextFloat() * 1.2f;
            java.util.ArrayList<Item> cand = new java.util.ArrayList<>();
            for (Item it : world.items) if (it.alive() && it.surface > 0 && it.state == Item.RESTING) cand.add(it);
            if (!cand.isEmpty()) {
                Item it = cand.get(rnd.nextInt(cand.size()));
                world.tap(it.x, it.y - it.height() / 2);
            }
        }
    }

    private void snd(int id, float vol) { if (!demo) AudioEngine.get().play(id, vol); }

    private void smp(int g, float vol) { if (!demo) bank.play(g, vol); }

    private void smp(int g, float vol, float rate) { if (!demo) bank.play(g, vol, rate); }

    public void setInsets(int top, int bottom) {
        insetTop = top;
        insetBottom = bottom;
    }

    public GameWorld world() { return world; }

    public void setPaused(boolean p) { paused = p; }

    public boolean isPausedGame() { return paused; }

    public void resumeAfterRevive() { ended = false; }

    @Override public void surfaceCreated(SurfaceHolder h) { start(); }

    @Override public void surfaceChanged(SurfaceHolder h, int f, int w, int hh) { layout(w, hh); }

    @Override public void surfaceDestroyed(SurfaceHolder h) { stop(); }

    private void start() {
        if (running) return;
        running = true;
        thread = new Thread(this, "game");
        thread.start();
    }

    private void stop() {
        running = false;
        if (thread != null) {
            try { thread.join(500); } catch (InterruptedException ignored) {}
        }
    }

    private void layout(int w, int h) {
        scale = Math.min(w / Room.W, h / Room.H);
        offX = (w - Room.W * scale) / 2f;
        offY = h - Room.H * scale;
        float r = Math.min(32 * density, w / 12.5f);
        float by = h - insetBottom - 16 * density - r;
        freezeBtn.set(w - 12 * density - r * 3.7f, by - r, w - 12 * density, by + r);
        for (int i = 0; i < 3; i++) {
            float cx = 12 * density + r + i * (r * 2 + 10 * density);
            abilBtn[i].set(cx - r, by - r, cx + r, by + r);
        }
        float pr = 22 * density;
        pauseBtn.set(w - 14 * density - pr * 2, insetTop + 12 * density, w - 14 * density, insetTop + 12 * density + pr * 2);
        synchronized (this) { bg = null; }
    }

    private void buildBackground(int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(Color.BLACK);
        c.save();
        c.translate(offX, offY);
        c.scale(scale, scale);
        float top = -offY / scale;
        // walls extend past the sides on wide screens
        c.clipRect(-offX / scale, top, Room.W + offX / scale, Room.H);
        roomPainter.paint(c, world.room, top);
        for (Room.Spot sp : world.room.spots) ownerPainter.drawBack(c, world.spec.ownerType, sp);
        c.restore();
        bg = b;
        bgW = w;
        bgH = h;
    }

    // ---------------- loop ----------------

    @Override
    public void run() {
        long last = SystemClock.elapsedRealtimeNanos();
        while (running) {
            long now = SystemClock.elapsedRealtimeNanos();
            float dt = (now - last) / 1e9f;
            last = now;
            if (dt > 0.05f) dt = 0.05f;
            if (!paused && world != null) step(dt);
            Canvas c = null;
            try {
                c = Build.VERSION.SDK_INT >= 26 ? holder.lockHardwareCanvas() : holder.lockCanvas();
                if (c != null) {
                    synchronized (this) { render(c); }
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) {
                    try { holder.unlockCanvasAndPost(c); } catch (Exception ignored) {}
                }
            }
            long spent = (SystemClock.elapsedRealtimeNanos() - now) / 1_000_000;
            if (spent < 15) {
                try { Thread.sleep(15 - spent); } catch (InterruptedException ignored) {}
            }
        }
    }

    private void step(float dt) {
        time += dt;
        synchronized (this) {
            if (demo || bot) demoStep(dt);
            world.update(dt);
            fx.update(dt);
        }
        for (int i = 0; i < 2; i++) if (bubbleT[i] > 0) bubbleT[i] -= dt;
        if (countPulse > 0) countPulse -= dt;
        if (comboShow > 0) comboShow -= dt;
        if (tipT > 0) tipT -= dt;
        if (catMeowCooldown > 0) catMeowCooldown -= dt;
        lastSpottedSound -= dt;
        // tension for the music
        float tension = 0;
        for (Owner o : world.owners) if (o.state == Owner.ALERT || o.state == Owner.PEEK_WARN || o.watching()) tension = 1;
        if (world.timeLeft < 10 && world.phase == GameWorld.PLAYING) tension = Math.max(tension, 0.7f);
        if (!demo) AudioEngine.get().setTension(tension);
        // snoring
        if (world.phase == GameWorld.PLAYING || world.phase == GameWorld.COUNTDOWN) {
            for (Owner o : world.owners) {
                if (o.sleeper() && o.state == Owner.DISTRACTED) {
                    snoreT -= dt;
                    if (snoreT <= 0) {
                        snoreT = 3.2f + rnd.nextFloat() * 1.5f;
                        smp(SoundBank.SNORE, 0.55f);
                    }
                }
            }
        }
        if (world.phase == GameWorld.PLAYING && world.timeLeft < 5.5f && ((int) (world.timeLeft + dt)) != ((int) world.timeLeft)) {
            snd(Sfx.TICK, 0.9f);
        }
        if (!ended && (world.phase == GameWorld.WON || world.phase == GameWorld.TIME_UP || world.phase == GameWorld.CAUGHT)) {
            // handled by onEnd
        }
    }

    // ---------------- events from the world ----------------

    private void vibrate(int ms, int amp) {
        if (demo || !Prefs.vibration() || vibrator == null) return;
        try {
            if (Build.VERSION.SDK_INT >= 26) vibrator.vibrate(VibrationEffect.createOneShot(ms, Math.max(1, Math.min(255, amp))));
            else vibrator.vibrate(ms);
        } catch (Exception ignored) {}
    }

    @Override
    public void onBreak(Item it, Room.Surface on, float impact) {
        fx.smash(it, on, impact);
        Mat m = it.type.mat;
        float vol = Math.min(1f, 0.55f + impact / 2500f);
        switch (m) {
            case GLASS:
                smp(SoundBank.GLASS, vol);
                snd(Sfx.CLINK, 0.5f);
                break;
            case PORCELAIN:
                snd(Sfx.PORCELAIN, vol);
                smp(SoundBank.GLASS, vol * 0.4f, 1.3f);
                break;
            case ELECTRONIC:
                snd(Sfx.ZAP, vol);
                snd(Sfx.THUD, 0.7f);
                break;
            case FOOD:
            case EGG:
            case LIQUID:
                snd(Sfx.SPLAT, vol);
                break;
            case FLOUR:
                snd(Sfx.POOF, vol);
                snd(Sfx.THUD, 0.5f);
                break;
            case COINS:
                snd(Sfx.CERAMIC, vol);
                snd(Sfx.COINS, 0.8f);
                break;
            case WOOD:
                snd(Sfx.THUD, vol);
                if (it.type == ItemType.JEWELRY) snd(Sfx.COINS, 0.7f);
                break;
            default:
                snd(Sfx.CERAMIC, vol);
        }
        vibrate(it.treasure ? 120 : 35, it.treasure ? 255 : 120);
        if (it.treasure) {
            fx.confettiBurst(it.x, on.y - 60);
            snd(Sfx.CASH, 1f);
            for (Owner o : world.owners) if (o.present()) smp(SoundBank.SCREAM2, 0.8f);
        }
        smugMeow();
    }

    private void smugMeow() {
        if (catMeowCooldown <= 0 && rnd.nextFloat() < 0.28f) {
            catMeowCooldown = 4f;
            smp(SoundBank.MEOW, 0.7f, 1.0f + rnd.nextFloat() * 0.25f);
        }
    }

    @Override
    public void onLand(Item it, Room.Surface on, float impact) {
        if (impact < 200) return;
        switch (it.type.mat) {
            case METAL: snd(Sfx.CLANG, Math.min(1f, impact / 1200f)); break;
            case PAPER: snd(Sfx.FLUTTER, 0.7f); snd(Sfx.THUD, 0.4f); if (it.type == ItemType.BOOK) fx.pages(it.x, on.y); break;
            case PLASTIC: snd(Sfx.BOING, 0.7f); break;
            case SOFT: snd(Sfx.THUD, 0.4f); break;
            default: snd(Sfx.THUD, Math.min(1f, impact / 1500f));
        }
        fx.landPuff(it.x, on.y, 0x55FFFFFF);
    }

    @Override
    public void onBounce(Item it, float impact) {
        if (it.type.mat == Mat.METAL || it.type.mat == Mat.ALARM) snd(Sfx.CLANG, Math.min(1f, impact / 1400f));
        else if (it.type.mat == Mat.PLASTIC) snd(Sfx.BOING, 0.7f);
        else snd(Sfx.THUD, 0.6f);
    }

    @Override
    public void onScore(float x, float y, int amount, int combo) {
        String txt = "$" + String.format(Locale.US, "%,d", amount);
        fx.popup(x, y - 10, txt, combo >= 2 ? 0xFFFFD54F : 0xFF76FF03, 44 + Math.min(4, combo) * 6);
        if (combo >= 2) {
            comboShow = 1.4f;
            comboShown = combo;
            snd(Sfx.COMBO, 0.7f);
        }
    }

    @Override public void onSwat(Cat c) { snd(Sfx.SWAT, 0.7f); }

    @Override public void onJump(Cat c) { snd(Sfx.JUMP, 0.45f); }

    @Override
    public void onCatLand(Cat c) {
        snd(Sfx.LAND, 0.5f);
        fx.landPuff(c.x, c.y, 0x44FFFFFF);
    }

    @Override
    public void onSay(Owner o, int group) {
        if (tx == null || demo) return;
        String[] arr = group == Owner.SAY_CHATTER ? tx.chatter : tx.say[group];
        if (arr == null || arr.length == 0) return;
        String line = arr[rnd.nextInt(arr.length)];
        int idx = Math.max(0, world.owners.indexOf(o));
        if (idx > 1) idx = 1;
        if (Prefs.bubbles()) {
            bubbleText[idx] = line;
            bubbleT[idx] = group == Owner.SAY_CHATTER ? 1.8f : 2.2f;
        }
        boolean urgent = group == Owner.SAY_CAUGHT || group == Owner.SAY_OUCH || group == Owner.SAY_MESS || group == Owner.SAY_HEARD
                || group == Owner.SAY_WAKE || group == Owner.SAY_PANIC || group == Owner.SAY_DOG;
        if (group == Owner.SAY_PANIC && world.angerLevel >= 3) smp(rnd.nextBoolean() ? SoundBank.SCREAM2 : SoundBank.AHHH, 0.9f);
        boolean speak = group != Owner.SAY_CHATTER || rnd.nextFloat() < 0.5f;
        if (group == Owner.SAY_CHATTER && (o.type == LevelSpec.OWNER_PHONE || o.type == LevelSpec.OWNER_GUEST) && o.laughT > 0) {
            boolean female = OwnerPainter.look(o.type, o.variant, idx == 1).female;
            smp(female ? (rnd.nextBoolean() ? SoundBank.LAUGH : SoundBank.GIGGLE) : SoundBank.LAUGH_MAN, 0.6f);
            speak = false;
        }
        if (group == Owner.SAY_OUCH) smp(rnd.nextBoolean() ? SoundBank.SCREAM : SoundBank.AHHH, 0.9f);
        if (group == Owner.SAY_CAUGHT) smp(SoundBank.AHHH, 0.8f, 1.1f);
        if (speak && voice != null && Prefs.voice()) {
            OwnerPainter.Look lk = OwnerPainter.look(o.type, o.variant, idx == 1);
            float pitch = o.type == LevelSpec.OWNER_GRANDMA ? 1.2f : (o.type == LevelSpec.OWNER_SHOPKEEPER ? 0.8f : (lk.female ? 1.08f : 0.92f));
            float rate = o.type == LevelSpec.OWNER_GRANDMA || o.type == LevelSpec.OWNER_SHOPKEEPER ? 0.9f : (urgent ? 1.15f : 1.02f);
            voice.say(line, lk.female, pitch, rate, urgent, world.anger);
        }
    }

    @Override
    public void onPeekWarn(Owner o) {
        if (demo || tx == null) return;
        snd(Sfx.CLINK, 0.9f);
        snd(Sfx.WARN, 0.5f);
        if (!Prefs.seen("tip_peek") && tx.tipPeek != null) {
            Prefs.setSeen("tip_peek");
            tip = tx.tipPeek;
            tipT = 4f;
        }
    }

    @Override
    public void onDogWake(com.catchaos.game.engine.Dog d) {
        snd(Sfx.BOING, 0.25f);
    }

    @Override
    public void onBark(com.catchaos.game.engine.Dog d) {
        smp(SoundBank.BARK, 1f);
        if (!demo) {
            postDelayed(() -> smp(SoundBank.BARK, 0.95f), 260);
            postDelayed(() -> smp(SoundBank.BARK, 0.9f), 560);
        }
        vibrate(120, 200);
        world.shake = Math.min(1f, world.shake + 0.3f);
    }

    @Override
    public void onAnger(int level) {
        snd(Sfx.WARN, 0.8f);
        vibrate(60 + level * 40, 150 + level * 30);
    }

    @Override
    public void onAlert(Owner o) {
        if (demo || tx == null) return;
        switch (o.type) {
            case LevelSpec.OWNER_CHEF: snd(Sfx.DING, 0.9f); break;
            case LevelSpec.OWNER_PHONE: snd(Sfx.BLOOP, 0.6f); break;
            case LevelSpec.OWNER_SHOPKEEPER: snd(Sfx.RUSTLE, 0.8f); break;
            case LevelSpec.OWNER_WORKER: snd(Sfx.KEYS, 0.6f); break;
            case LevelSpec.OWNER_PARENT: snd(Sfx.TAPE, 0.6f); break;
            case LevelSpec.OWNER_GUEST: snd(Sfx.CLINK, 0.7f); break;
            default: break;
        }
        snd(Sfx.WARN, 0.6f);
        if (!freezeTipShown && world.spec.number <= 2 && tx.tipFreeze != null) {
            freezeTipShown = true;
            tip = tx.tipFreeze;
            tipT = 3.5f;
        } else if (!hideTipShown && !world.room.hides.isEmpty() && world.spec.number == 3 && tx.tipHide != null) {
            hideTipShown = true;
            tip = tx.tipHide;
            tipT = 3.5f;
        }
    }

    @Override public void onDoorbell() { snd(Sfx.DOORBELL, 1f); }

    @Override public void onFootsteps() { for (int i = 0; i < 3; i++) snd(Sfx.STEP, 0.6f); }

    @Override
    public void onCaught() {
        smp(SoundBank.HISS, 0.8f);
        vibrate(300, 255);
        snd(Sfx.FAIL, 0.9f);
    }

    @Override
    public void onBonk(Owner o, Item it) {
        vibrate(80, 200);
        fx.sparkles(it.x, GameWorld.ownerHeadY(o));
    }

    @Override
    public void onMeow(boolean cute) {
        smp(cute ? SoundBank.MEOW_CUTE : SoundBank.MEOW, 0.9f, 1.15f);
        fx.hearts(world.cat.x, world.cat.y - 150);
    }

    @Override
    public void onSweep(Cat c) {
        snd(Sfx.SWEEP, 0.9f);
        if (rnd.nextBoolean()) smp(SoundBank.ANGRY_CAT, 0.5f, 1.2f);
    }

    @Override public void onAlarm(Item it) { snd(Sfx.ALARM, 0.8f); }

    @Override
    public void onSpotted(float amount) {
        if (lastSpottedSound <= 0) {
            lastSpottedSound = 0.6f;
            snd(Sfx.WARN, 0.5f);
            vibrate(25, 80);
        }
    }

    @Override
    public void onCountdown(int n) {
        if (demo) return;
        countPulse = 0.9f;
        countText = n > 0 ? String.valueOf(n) : tx.go;
        snd(n > 0 ? Sfx.BEEP : Sfx.GO, 1f);
        if (n == 0) smp(SoundBank.MEOW, 0.8f, 1.1f);
    }

    @Override
    public void onEnd(int phase) {
        if (ended) return;
        if (demo) { ended = true; demoT = 0; return; }
        ended = true;
        if (phase == GameWorld.WON) {
            snd(Sfx.WIN, 1f);
            smp(SoundBank.MEOW_LONG, 0.8f);
            smp(SoundBank.PURR, 0.6f, 1f);
            fx.confettiBurst(Room.W / 2, 400);
        } else if (phase == GameWorld.TIME_UP) {
            snd(Sfx.FAIL, 0.8f);
        }
        if (listener != null) post(() -> listener.onGameEnd(phase));
    }

    // ---------------- input ----------------

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (world == null || demo) return false;
        if (e.getActionMasked() != MotionEvent.ACTION_DOWN && e.getActionMasked() != MotionEvent.ACTION_POINTER_DOWN) return true;
        int pi = e.getActionIndex();
        float x = e.getX(pi), y = e.getY(pi);
        if (pauseBtn.contains(x, y) || (x > pauseBtn.left - 30 && y < pauseBtn.bottom + 30)) {
            if (listener != null && world.phase == GameWorld.PLAYING) post(() -> listener.onPauseRequested());
            return true;
        }
        if (paused) return true;
        if (inside(freezeBtn, x, y, 14)) {
            synchronized (this) { world.cat.freeze(); }
            snd(Sfx.CLICK, 0.6f);
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (world.abilityUnlocked[i] && inside(abilBtn[i], x, y, 10)) {
                boolean ok;
                synchronized (this) { ok = world.useAbility(i); }
                if (ok && i == GameWorld.ABIL_ZOOMIES) { snd(Sfx.SWEEP, 0.6f); smp(SoundBank.MEOW, 0.7f, 1.4f); }
                if (!ok) snd(Sfx.CLICK, 0.3f);
                return true;
            }
        }
        float wx = (x - offX) / scale, wy = (y - offY) / scale;
        synchronized (this) { world.tap(wx, wy); }
        return true;
    }

    private static boolean inside(RectF r, float x, float y, float pad) {
        return x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad;
    }

    // ---------------- rendering ----------------

    private void render(Canvas c) {
        if (world == null) return;
        int w = c.getWidth(), h = c.getHeight();
        if (scale == 0) layout(w, h);
        if (bg == null || bgW != w || bgH != h) buildBackground(w, h);
        float sh = world.shake > 0 ? world.shake * 9 * density : 0;
        float sx = sh > 0 ? (rnd.nextFloat() - 0.5f) * sh : 0, sy = sh > 0 ? (rnd.nextFloat() - 0.5f) * sh : 0;
        c.save();
        c.translate(sx, sy);
        c.drawBitmap(bg, 0, 0, null);
        c.translate(offX, offY);
        c.scale(scale, scale);
        drawWorld(c);
        c.restore();
        drawHud(c, w, h);
    }

    private void drawWorld(Canvas c) {
        GameWorld g = world;
        fx.drawDecals(c);
        // resting items + shadows
        for (Item it : g.items) {
            if (!it.alive() || it.state == Item.FALLING) continue;
            itemPainter.shadow(c, it);
            itemPainter.draw(c, it, time);
        }
        // owners
        for (int i = 0; i < g.owners.size(); i++) {
            Owner o = g.owners.get(i);
            ownerPainter.drawPerson(c, o, time, i == 1);
            ownerPainter.drawFront(c, o);
        }
        if (g.dog != null) dogPainter.draw(c, g.dog, time);
        // cat
        drawCat(c);
        if (g.cctv != null) dogPainter.drawCctv(c, g.cctv, time);
        // falling items on top
        for (Item it : g.items) if (it.alive() && it.state == Item.FALLING) itemPainter.draw(c, it, time);
        fx.draw(c);
        // owner indicators and bubbles
        for (int i = 0; i < g.owners.size(); i++) drawOwnerHud(c, g.owners.get(i), i);
        fx.drawPopups(c);
    }

    private void drawCat(Canvas c) {
        Cat k = world.cat;
        int pose;
        switch (k.state) {
            case Cat.WALK: pose = CatPainter.WALK; break;
            case Cat.JUMP: pose = CatPainter.JUMP; break;
            case Cat.CROUCH: pose = CatPainter.CROUCH; break;
            case Cat.SWAT: pose = CatPainter.SWAT; break;
            case Cat.SWEEP: pose = CatPainter.SWEEP; break;
            case Cat.MEOW: pose = CatPainter.MEOW; break;
            case Cat.CAUGHT: pose = CatPainter.CAUGHT; break;
            case Cat.HAPPY: pose = CatPainter.HAPPY; break;
            default: {
                boolean watched = false;
                for (Owner o : world.owners) if (o.watching() || o.state == Owner.ALERT) watched = true;
                if (world.phase == GameWorld.CAUGHT) pose = CatPainter.CAUGHT;
                else if (watched) pose = CatPainter.STARE;
                else {
                    switch (k.idleAnim) {
                        case 1: pose = CatPainter.LICK; break;
                        case 3: pose = CatPainter.LOAF; break;
                        case 4: pose = CatPainter.STARE; break;
                        default: pose = CatPainter.SIT; break;
                    }
                }
            }
        }
        catPainter.walk = k.walkCycle;
        catPainter.tail = k.tailPhase;
        catPainter.t = k.stateT;
        catPainter.squash = k.landSquash;
        catPainter.blink = k.blinkT < 0;
        catPainter.jumpK = k.state == Cat.JUMP ? Math.min(1f, k.stateT / Math.max(0.01f, k.jDur)) : 0;
        float sc = 0.82f * k.size();
        if (k.zoomT > 0) {
            // speed lines
            s.setColor(0x66FFFFFF);
            s.setStrokeWidth(4);
            for (int i = 0; i < 4; i++) {
                float yy = k.y - 30 - i * 22;
                c.drawLine(k.x - k.facing * (70 + i * 10), yy, k.x - k.facing * (140 + i * 18), yy, s);
            }
        }
        if (k.hidden && k.hideIndex >= 0) {
            Room.Hide hd = world.room.hides.get(k.hideIndex);
            if (hd.kind == Room.HIDE_CLOTH) {
                roomPainter.hideFront(c, hd, time);
                // two eyes peeking out under the cloth
                p.setColor(0xFFFFFF8D);
                Gfx.oval(c, p, k.x - 10, Room.FLOOR - 26, 6, 5);
                Gfx.oval(c, p, k.x + 12, Room.FLOOR - 26, 6, 5);
            } else {
                c.save();
                c.clipRect(hd.x1 - 60, -2000, hd.x2 + 60, Room.FLOOR - 70);
                catPainter.draw(c, hd.cx(), Room.FLOOR - 40, sc, k.facing, CatPainter.PEEK, k.breed, hat);
                c.restore();
            }
        } else {
            catPainter.draw(c, k.x, k.y, sc, k.facing, pose, k.breed, hat);
        }
        for (int i = 0; i < world.room.hides.size(); i++) {
            Room.Hide hd = world.room.hides.get(i);
            if (hd.kind != Room.HIDE_CLOTH) roomPainter.hideFront(c, hd, time);
        }
        // tap target hint: a little paw where the cat is headed
        if (!k.path.isEmpty()) {
            Cat.Step last = null;
            for (Cat.Step st : k.path) last = st;
            if (last != null) {
                p.setColor(0x66FFFFFF);
                paw(c, last.x, last.y - 6, 9);
            }
        }
    }

    private void paw(Canvas c, float x, float y, float r) {
        Gfx.oval(c, p, x, y, r, r * 0.8f);
        c.drawCircle(x - r, y - r * 1.1f, r * 0.4f, p);
        c.drawCircle(x - r * 0.35f, y - r * 1.5f, r * 0.4f, p);
        c.drawCircle(x + r * 0.35f, y - r * 1.5f, r * 0.4f, p);
        c.drawCircle(x + r, y - r * 1.1f, r * 0.4f, p);
    }

    private void drawOwnerHud(Canvas c, Owner o, int idx) {
        if (!o.present()) return;
        float hx = o.spot.cx() + (OwnerPainter.standing(o.type) ? 0 : 0);
        if (o.type == LevelSpec.OWNER_CHEF) hx = o.spot.lookDir < 0 ? o.spot.x2 - 260 : o.spot.x1 + 260;
        if (o.type == LevelSpec.OWNER_GUEST) hx = o.spot.lookDir < 0 ? o.spot.x2 - 170 : o.spot.x1 + 170;
        if (o.type == LevelSpec.OWNER_WORKER) hx = o.spot.lookDir < 0 ? o.spot.x1 + 80 : o.spot.x2 - 80;
        float hy = GameWorld.ownerHeadY(o) - 90;
        if (o.sleeper()) hy -= o.face * 140;
        hx = Math.max(90, Math.min(Room.W - 90, hx));
        // status icon
        if (o.state == Owner.PEEK_WARN || o.state == Owner.PEEK) {
            dogPainter.drawDevice(c, o.peekDevice(), hx, hy, time, o.state == Owner.PEEK);
        } else if (o.state == Owner.ALERT && !o.fake || o.state == Owner.ALERT) {
            float k = 1f + (float) Math.sin(time * 18) * 0.12f;
            p.setColor(0xFFFFD600);
            c.drawCircle(hx, hy, 34 * k, p);
            p.setColor(0xFF3E2723);
            t.setTextAlign(Paint.Align.CENTER);
            t.setTextSize(52 * k);
            t.setColor(0xFF3E2723);
            c.drawText("!", hx, hy + 18 * k, t);
        } else if (o.watching() && world.phase == GameWorld.PLAYING) {
            eye(c, hx, hy, world.spottedFlash > 0);
        } else if (o.sleeper() && o.state == Owner.DISTRACTED) {
            t.setTextAlign(Paint.Align.CENTER);
            for (int i = 0; i < 3; i++) {
                float ph = (time * 0.7f + i * 0.33f) % 1f;
                t.setTextSize(28 + ph * 26);
                t.setColor(Gfx.alpha(0xFFFFFFFF, (int) (255 * (1 - ph))));
                c.drawText("z", hx + 30 + ph * 50, hy + 40 - ph * 90, t);
            }
            // noise meter
            float nw = 120;
            p.setColor(0x66000000);
            Gfx.rrect(c, p, hx - nw / 2, hy + 70, hx + nw / 2, hy + 84, 7);
            p.setColor(o.noise > 0.7f ? 0xFFFF5252 : 0xFFFFD740);
            Gfx.rrect(c, p, hx - nw / 2, hy + 70, hx - nw / 2 + nw * Math.min(1, o.noise), hy + 84, 7);
        }
        // speech bubble
        if (idx < 2 && bubbleT[idx] > 0 && bubbleText[idx] != null) bubble(c, hx, hy - 60, bubbleText[idx], Math.min(1f, bubbleT[idx] * 4), o.spot.lookDir);
    }

    private void eye(Canvas c, float x, float y, boolean red) {
        float k = 1f + (red ? (float) Math.sin(time * 25) * 0.08f : 0);
        p.setColor(red ? 0xFFFF1744 : 0xFFFFFFFF);
        Path e = new Path();
        e.moveTo(x - 44 * k, y);
        e.quadTo(x, y - 36 * k, x + 44 * k, y);
        e.quadTo(x, y + 36 * k, x - 44 * k, y);
        c.drawPath(e, p);
        s.setColor(0xFF3E2723);
        s.setStrokeWidth(5);
        c.drawPath(e, s);
        p.setColor(red ? 0xFFFFFFFF : 0xFF1565C0);
        c.drawCircle(x, y, 15 * k, p);
        p.setColor(0xFF111111);
        c.drawCircle(x, y, 7 * k, p);
    }

    private void bubble(Canvas c, float x, float y, String text, float a, int dir) {
        t.setTextSize(36);
        t.setTextAlign(Paint.Align.CENTER);
        float tw = Math.min(560, t.measureText(text));
        // wrap to two lines if needed
        String l1 = text, l2 = null;
        if (t.measureText(text) > 560) {
            int cut = text.lastIndexOf(' ', text.length() / 2 + 6);
            if (cut > 0) { l1 = text.substring(0, cut); l2 = text.substring(cut + 1); }
            tw = Math.max(t.measureText(l1), l2 == null ? 0 : t.measureText(l2));
        }
        float bh = l2 == null ? 64 : 104;
        float bw = tw + 44;
        float bx = Math.max(bw / 2 + 10, Math.min(Room.W - bw / 2 - 10, x + dir * 40));
        float top = Math.max(-offY / scale + 300 / scale * density, y - bh);
        int alpha = (int) (255 * a);
        p.setColor(Gfx.alpha(0x33000000, (int) (60 * a)));
        Gfx.rrect(c, p, bx - bw / 2 + 5, top + 6, bx + bw / 2 + 5, top + bh + 6, 30);
        p.setColor(Gfx.alpha(0xFFFFFFFF, alpha));
        Gfx.rrect(c, p, bx - bw / 2, top, bx + bw / 2, top + bh, 30);
        c.drawPath(Gfx.poly(x - 14, top + bh - 2, x + 14, top + bh - 2, x - dir * 4, top + bh + 24), p);
        t.setColor(Gfx.alpha(0xFF3E2723, alpha));
        c.drawText(l1, bx, top + 44, t);
        if (l2 != null) c.drawText(l2, bx, top + 86, t);
    }

    // ---------------- HUD ----------------

    private float dp(float v) { return v * density; }

    private void pill(Canvas c, float l, float tp, float r, float b, int color) {
        p.setColor(0x55000000);
        rf.set(l + dp(2), tp + dp(3), r + dp(2), b + dp(3));
        c.drawRoundRect(rf, (b - tp) / 2, (b - tp) / 2, p);
        p.setColor(color);
        rf.set(l, tp, r, b);
        c.drawRoundRect(rf, (b - tp) / 2, (b - tp) / 2, p);
    }

    private void text(Canvas c, String s0, float x, float y, float size, int color, Paint.Align al, boolean outline) {
        t.setTextSize(size);
        t.setTextAlign(al);
        if (outline && size > dp(60)) {
            // big text: chunky drop shadow instead of a stroke
            t.setColor(Gfx.alpha(0xFF3E2723, Color.alpha(color)));
            c.drawText(s0, x + size * 0.03f, y + size * 0.05f, t);
        } else if (outline) {
            t.setStyle(Paint.Style.STROKE);
            t.setStrokeWidth(size * 0.16f);
            t.setColor(0xFF3E2723);
            c.drawText(s0, x, y, t);
            t.setStyle(Paint.Style.FILL);
        }
        t.setColor(color);
        c.drawText(s0, x, y, t);
    }

    private void drawHud(Canvas c, int w, int h) {
        GameWorld g = world;
        if (demo) return;
        float top = insetTop + dp(12);
        // timer
        int secs = (int) Math.ceil(Math.max(0, g.timeLeft));
        boolean low = secs <= 10 && g.phase == GameWorld.PLAYING;
        float tW = dp(96);
        pill(c, dp(12), top, dp(12) + tW, top + dp(44), low ? (((int) (time * 4)) % 2 == 0 ? 0xFFE53935 : 0xFFB71C1C) : 0xEE3E2723);
        p.setColor(0xFFFFFFFF);
        c.drawCircle(dp(36), top + dp(22), dp(12), p);
        s.setColor(0xFF3E2723);
        s.setStrokeWidth(dp(2.5f));
        c.drawLine(dp(36), top + dp(22), dp(36), top + dp(14), s);
        c.drawLine(dp(36), top + dp(22), dp(42), top + dp(24), s);
        text(c, secs / 60 + ":" + String.format(Locale.US, "%02d", secs % 60), dp(84), top + dp(30), dp(21), 0xFFFFFFFF, Paint.Align.CENTER, false);

        // damage bar with star markers
        float bl = dp(12) + tW + dp(10), br = pauseBtn.left - dp(10);
        pill(c, bl, top, br, top + dp(44), 0xEE3E2723);
        float barL = bl + dp(10), barR = br - dp(10), barT = top + dp(28), barB = top + dp(38);
        p.setColor(0x55FFFFFF);
        rf.set(barL, barT, barR, barB);
        c.drawRoundRect(rf, dp(5), dp(5), p);
        float full = g.target * 2f;
        float k = Math.min(1f, g.damage / full);
        if (k > 0) {
            p.setColor(0xFF000000);
            p.setShader(new LinearGradient(barL, 0, barR, 0, 0xFF76FF03, 0xFFFFD600, Shader.TileMode.CLAMP));
            rf.set(barL, barT, barL + (barR - barL) * k, barB);
            c.drawRoundRect(rf, dp(5), dp(5), p);
            p.setShader(null);
        }
        float[] marks = {0.5f, 0.75f};
        for (int i = 0; i < 2; i++) {
            float mx = barL + (barR - barL) * marks[i];
            boolean got = k >= marks[i];
            p.setColor(got ? 0xFFFFD600 : 0xFF9E9E9E);
            Gfx.star(c, p, mx, (barT + barB) / 2, dp(9), 5, 0.45f);
        }
        String dmg = "$" + String.format(Locale.US, "%,d", g.damage) + "  /  $" + String.format(Locale.US, "%,d", g.target);
        text(c, dmg, (bl + br) / 2, top + dp(22), dp(16), g.damage >= g.target ? 0xFFFFD600 : 0xFFFFFFFF, Paint.Align.CENTER, false);

        // pause
        p.setColor(0x55000000);
        c.drawCircle(pauseBtn.centerX() + dp(2), pauseBtn.centerY() + dp(3), pauseBtn.width() / 2, p);
        p.setColor(0xEE3E2723);
        c.drawCircle(pauseBtn.centerX(), pauseBtn.centerY(), pauseBtn.width() / 2, p);
        p.setColor(0xFFFFFFFF);
        c.drawRect(pauseBtn.centerX() - dp(7), pauseBtn.centerY() - dp(8), pauseBtn.centerX() - dp(2), pauseBtn.centerY() + dp(8), p);
        c.drawRect(pauseBtn.centerX() + dp(2), pauseBtn.centerY() - dp(8), pauseBtn.centerX() + dp(7), pauseBtn.centerY() + dp(8), p);

        // suspicion meter
        float sTop = top + dp(54);
        float sL = dp(12), sR = w * 0.42f;
        pill(c, sL, sTop, sR, sTop + dp(34), 0xEE3E2723);
        float ex = sL + dp(22), ey = sTop + dp(17);
        p.setColor(g.spottedFlash > 0 ? 0xFFFF1744 : 0xFFFFFFFF);
        Path e = new Path();
        e.moveTo(ex - dp(13), ey);
        e.quadTo(ex, ey - dp(11), ex + dp(13), ey);
        e.quadTo(ex, ey + dp(11), ex - dp(13), ey);
        c.drawPath(e, p);
        p.setColor(0xFF111111);
        c.drawCircle(ex, ey, dp(4.5f), p);
        float mL = ex + dp(20), mR = sR - dp(12);
        p.setColor(0x55FFFFFF);
        rf.set(mL, ey - dp(6), mR, ey + dp(6));
        c.drawRoundRect(rf, dp(6), dp(6), p);
        float sus = g.suspicion;
        if (sus > 0.005f) {
            int col = Gfx.mix(0xFF69F0AE, 0xFFFF1744, Math.min(1, sus * 1.2f));
            p.setColor(col);
            rf.set(mL, ey - dp(6), mL + (mR - mL) * sus, ey + dp(6));
            c.drawRoundRect(rf, dp(6), dp(6), p);
        }
        // anger meter: the owner's mood, from calm to total panic
        float aTop = sTop + dp(40);
        pill(c, sL, aTop, sR, aTop + dp(30), 0xEE3E2723);
        float fx0 = sL + dp(22), fy0 = aTop + dp(15), fr = dp(11);
        float an = g.anger;
        p.setColor(Gfx.mix(0xFFFFE082, 0xFFFF1744, an));
        c.drawCircle(fx0, fy0, fr, p);
        p.setColor(0xFF3E2723);
        s.setColor(0xFF3E2723);
        s.setStrokeWidth(dp(1.8f));
        c.drawCircle(fx0 - fr * 0.35f, fy0 - fr * 0.1f, dp(1.6f), p);
        c.drawCircle(fx0 + fr * 0.35f, fy0 - fr * 0.1f, dp(1.6f), p);
        c.drawLine(fx0 - fr * 0.6f, fy0 - fr * 0.42f - an * fr * 0.2f, fx0 - fr * 0.15f, fy0 - fr * 0.42f + an * fr * 0.25f, s);
        c.drawLine(fx0 + fr * 0.6f, fy0 - fr * 0.42f - an * fr * 0.2f, fx0 + fr * 0.15f, fy0 - fr * 0.42f + an * fr * 0.25f, s);
        rf.set(fx0 - fr * 0.4f, fy0 + fr * 0.25f, fx0 + fr * 0.4f, fy0 + fr * 0.65f);
        c.drawArc(rf, an > 0.5f ? 200 : 20, 140, false, s);
        float aL = fx0 + dp(20), aR = sR - dp(12);
        p.setColor(0x55FFFFFF);
        rf.set(aL, fy0 - dp(5), aR, fy0 + dp(5));
        c.drawRoundRect(rf, dp(5), dp(5), p);
        if (an > 0.005f) {
            p.setColor(Gfx.mix(0xFFFFB300, 0xFFD50000, an));
            float shakeX = g.angerLevel >= 3 ? (float) Math.sin(time * 40) * dp(1.5f) : 0;
            rf.set(aL + shakeX, fy0 - dp(5), aL + shakeX + (aR - aL) * an, fy0 + dp(5));
            c.drawRoundRect(rf, dp(5), dp(5), p);
        }
        for (float mk : new float[]{0.3f, 0.6f, 0.85f}) {
            p.setColor(0x88FFFFFF);
            c.drawRect(aL + (aR - aL) * mk - dp(1), fy0 - dp(5), aL + (aR - aL) * mk + dp(1), fy0 + dp(5), p);
        }

        // goal chip
        if (tx.goal != null) {
            boolean done = g.goalDone(), failed = g.goalFailed();
            String gt = (done ? "✔ " : (failed ? "✖ " : "★ ")) + tx.goal;
            float gl = sR + dp(8), maxW = w - dp(12) - gl - dp(24);
            float gsz = dp(13);
            t.setTextSize(gsz);
            while (t.measureText(gt) > maxW && gsz > dp(9)) { gsz -= dp(0.5f); t.setTextSize(gsz); }
            float gw = t.measureText(gt) + dp(24);
            float gr = Math.min(w - dp(12), gl + gw);
            pill(c, gl, sTop, gr, sTop + dp(34), done ? 0xEE2E7D32 : (failed ? 0xEE6D4C41 : 0xEE3E2723));
            c.save();
            c.clipRect(gl, sTop, gr - dp(8), sTop + dp(34));
            text(c, gt, gl + dp(12), sTop + dp(17) + gsz * 0.36f, gsz, 0xFFFFFFFF, Paint.Align.LEFT, false);
            c.restore();
        }

        // combo
        if (comboShow > 0 && comboShown >= 2) {
            float sc = 1f + Math.max(0, comboShow - 1.1f) * 2f;
            text(c, tx.combo + " x" + comboShown, w / 2f, sTop + dp(112), dp(34) * sc, 0xFFFFD600, Paint.Align.CENTER, true);
        }

        // spotted vignette
        if (g.spottedFlash > 0 && g.phase == GameWorld.PLAYING) {
            p.setColor(0xFF000000);
            p.setShader(new RadialGradient(w / 2f, h / 2f, Math.max(w, h) * 0.7f, 0x00FF0000, 0x88FF1744, Shader.TileMode.CLAMP));
            c.drawRect(0, 0, w, h, p);
            p.setShader(null);
            text(c, tx.spotted, w / 2f, h * 0.42f, dp(30), 0xFFFF5252, Paint.Align.CENTER, true);
        }

        // bottom buttons
        if (g.phase == GameWorld.PLAYING || g.phase == GameWorld.COUNTDOWN) {
            for (int i = 0; i < 3; i++) if (g.abilityUnlocked[i]) abilityButton(c, i);
            // freeze button
            boolean warn = false;
            for (Owner o : g.owners) if (o.state == Owner.ALERT || o.state == Owner.PEEK_WARN || o.watching()) warn = true;
            if (g.dog != null && g.dog.state != com.catchaos.game.engine.Dog.SLEEP) warn = true;
            if (g.cctvSees) warn = true;
            float pulse = warn ? 1f + (float) Math.sin(time * 16) * 0.06f : 1f;
            RectF fb = freezeBtn;
            float cx = fb.centerX(), cy = fb.centerY(), hw = fb.width() / 2 * pulse, hh = fb.height() / 2 * pulse;
            pill(c, cx - hw, cy - hh, cx + hw, cy + hh, warn ? 0xFFFF7043 : 0xEE5D4037);
            p.setColor(0xFFFFFFFF);
            paw(c, cx - hw + dp(28), cy + dp(6), dp(8));
            text(c, tx.freeze, cx + dp(18), cy + dp(7), dp(19), 0xFFFFFFFF, Paint.Align.CENTER, false);
            if (g.cat.hidden) text(c, tx.hidden, w / 2f, fb.top - dp(40), dp(16), 0xFFB9F6CA, Paint.Align.CENTER, true);
        }

        // tip banner
        if (tipT > 0 && tip != null) {
            float a = Math.min(1f, tipT * 2);
            t.setTextSize(dp(17));
            float tw = Math.min(w - dp(40), t.measureText(tip) + dp(36));
            float ty = h * 0.3f;
            p.setColor(Gfx.alpha(0xEE1E88E5, (int) (238 * a)));
            rf.set(w / 2f - tw / 2, ty - dp(26), w / 2f + tw / 2, ty + dp(16));
            c.drawRoundRect(rf, dp(20), dp(20), p);
            text(c, tip, w / 2f, ty, dp(17), Gfx.alpha(0xFFFFFFFF, (int) (255 * a)), Paint.Align.CENTER, false);
        }

        // countdown
        if (g.phase == GameWorld.COUNTDOWN || (countPulse > 0 && tx.go.equals(countText))) {
            if (countText != null && countPulse > 0) {
                float kk = countPulse / 0.9f;
                float size = dp(150) * (1.4f - 0.4f * kk) * (0.7f + 0.3f * Math.min(1, (1 - kk) * 6));
                int col = tx.go.equals(countText) ? 0xFF76FF03 : 0xFFFFD600;
                p.setColor(Gfx.alpha(0x66000000, (int) (120 * kk)));
                c.drawCircle(w / 2f, h * 0.45f, dp(110), p);
                text(c, countText, w / 2f, h * 0.45f + size * 0.35f, size, Gfx.alpha(col, (int) (255 * Math.min(1, kk * 2))), Paint.Align.CENTER, true);
            }
        }
    }

    private void abilityButton(Canvas c, int i) {
        GameWorld g = world;
        RectF r = abilBtn[i];
        float cx = r.centerX(), cy = r.centerY(), rad = r.width() / 2;
        int[] cols = {0xFF29B6F6, 0xFFAB47BC, 0xFFFF4081};
        boolean ready = g.cooldown[i] <= 0;
        p.setColor(0x55000000);
        c.drawCircle(cx + dp(2), cy + dp(3), rad, p);
        p.setColor(ready ? cols[i] : 0xFF6D6D6D);
        c.drawCircle(cx, cy, rad, p);
        p.setColor(0x33FFFFFF);
        c.drawCircle(cx, cy - rad * 0.25f, rad * 0.7f, p);
        // icon
        p.setColor(0xFFFFFFFF);
        s.setColor(0xFFFFFFFF);
        s.setStrokeWidth(dp(4));
        if (i == 0) { // zoomies: lightning
            c.drawPath(Gfx.poly(cx + dp(4), cy - dp(18), cx - dp(10), cy + dp(2), cx - dp(1), cy + dp(2), cx - dp(5), cy + dp(18), cx + dp(10), cy - dp(4), cx + dp(1), cy - dp(4)), p);
        } else if (i == 1) { // sweep: tail swirl
            Path tp = new Path();
            tp.moveTo(cx - dp(14), cy + dp(10));
            tp.quadTo(cx - dp(16), cy - dp(14), cx + dp(4), cy - dp(12));
            tp.quadTo(cx + dp(18), cy - dp(8), cx + dp(10), cy + dp(4));
            c.drawPath(tp, s);
        } else { // cute: heart
            float hr = dp(8);
            c.drawCircle(cx - hr * 0.55f, cy - dp(3), hr * 0.65f, p);
            c.drawCircle(cx + hr * 0.55f, cy - dp(3), hr * 0.65f, p);
            c.drawPath(Gfx.poly(cx - hr * 1.15f, cy - dp(1), cx + hr * 1.15f, cy - dp(1), cx, cy + hr * 1.3f), p);
        }
        if (!ready) {
            float k = g.cooldown[i] / GameWorld.ABIL_COOLDOWN[i];
            p.setColor(0x88000000);
            rf.set(cx - rad, cy - rad, cx + rad, cy + rad);
            c.drawArc(rf, -90, 360 * k, true, p);
            text(c, String.valueOf((int) Math.ceil(g.cooldown[i])), cx, cy + dp(7), dp(20), 0xFFFFFFFF, Paint.Align.CENTER, true);
        }
        text(c, tx.abilities[i], cx, r.top - dp(6), dp(11), 0xFFFFFFFF, Paint.Align.CENTER, true);
    }

    public void release() {
        stop();
        if (bg != null) bg.recycle();
        bg = null;
    }
}
