package com.catchaos.game.engine;

import java.util.ArrayList;
import java.util.Random;

/** The whole simulation of one level. No Android dependencies, so it can be unit tested. */
public final class GameWorld {
    public static final int COUNTDOWN = 0, PLAYING = 1, WON = 2, CAUGHT = 3, TIME_UP = 4, PAUSED_END = 5;

    public static final float GRAVITY = 2500f, FRICTION = 950f, COMBO_WINDOW = 2.6f;

    public static final int ABIL_ZOOMIES = 0, ABIL_SWEEP = 1, ABIL_CUTE = 2;
    public static final float[] ABIL_COOLDOWN = {14f, 12f, 18f};

    /** Callbacks for sound, voice, effects. */
    public interface Events {
        void onBreak(Item it, Room.Surface on, float impact);
        void onLand(Item it, Room.Surface on, float impact);
        void onBounce(Item it, float impact);
        void onScore(float x, float y, int amount, int combo);
        void onSwat(Cat c);
        void onJump(Cat c);
        void onCatLand(Cat c);
        void onSay(Owner o, int group);
        void onAlert(Owner o);
        void onDoorbell();
        void onFootsteps();
        void onCaught();
        void onBonk(Owner o, Item it);
        void onMeow(boolean cute);
        void onSweep(Cat c);
        void onAlarm(Item it);
        void onSpotted(float amount);
        void onCountdown(int n);
        void onEnd(int phase);
        void onPeekWarn(Owner o);
        void onDogWake(Dog d);
        void onBark(Dog d);
        void onAnger(int level);
    }

    public final LevelSpec spec;
    public final Room room;
    public final ArrayList<Item> items = new ArrayList<>();
    public final Cat cat;
    public final ArrayList<Owner> owners = new ArrayList<>();
    public final Events events;
    private final Random rnd;

    public int phase = COUNTDOWN;
    public float countdown = 3.2f;
    private int lastCount = 4;
    public float timeLeft;
    public int damage;
    public final int target;
    public final int totalValue;
    public float suspicion, maxSuspicion;
    public int combo, maxCombo, broken;
    public float comboT = 99f;
    public boolean treasureBroken;
    public float targetReachedAt = -1;
    public final float[] cooldown = new float[3];
    public final boolean[] abilityUnlocked = new boolean[3];
    public float spottedFlash;
    public float playTime;
    private int messSinceWatch;
    private int pendingSurface = -1;
    private float pendingX;
    private Item pendingItem;
    public boolean revived;
    public float shake;
    /** How upset the owners are (0..1). Grows with every crash; makes them check more often and panic. */
    public float anger;
    public int angerLevel;
    public Dog dog;
    public Cctv cctv;
    public boolean cctvSees;
    private float meowT;

    public GameWorld(LevelSpec spec, Breed breed, int unlockedLevel, Events events) {
        this.spec = spec;
        this.events = events;
        this.rnd = new Random(spec.seed);
        room = RoomTemplates.build(spec.world, spec.layout, spec.mirror);
        timeLeft = spec.duration;
        placeItems();
        int tv = 0, top = 0;
        for (Item it : items) { tv += it.value(); top = Math.max(top, it.value()); }
        totalValue = tv;
        // the single priciest thing (treasure, wedding cake) is a bonus, not a requirement
        target = Math.max(50, Math.round((tv - top) * spec.targetFrac / 10f) * 10);
        // the cat starts on the floor, as far from the owners as possible
        float cx = room.spots.size() > 1 ? Room.W / 2 : (room.spots.get(0).cx() > Room.W / 2 ? room.floorWalkMin() + 40 : room.floorWalkMax() - 40);
        cat = new Cat(breed, cx, Room.FLOOR);
        cat.facing = cx < Room.W / 2 ? 1 : -1;
        Random orng = new Random(spec.seed * 31 + 7);
        for (int i = 0; i < room.spots.size(); i++) {
            Room.Spot s = room.spots.get(i);
            float first = (spec.number <= 2 ? 6.5f : spec.distractMax * 0.8f) + i * 2.3f;
            owners.add(new Owner(spec.ownerType, s, (int) ((spec.number + i * 3) % 4), spec, new Random(orng.nextLong()), first));
        }
        if (spec.dog) {
            boolean ownerRight = room.spots.get(0).cx() > Room.W / 2;
            float dx = room.spots.size() > 1 ? Room.W / 2 : (ownerRight ? room.floorWalkMax() - 110 : room.floorWalkMin() + 110);
            // closest free floor spot to the preferred one: not on a hiding spot, fireplace or tree, fully on screen
            float best = dx, bestD = 1e9f;
            for (float px = room.floorWalkMin() + 140; px <= room.floorWalkMax() - 140; px += 20) {
                boolean clash = false;
                for (Room.Hide h : room.hides) if (Math.abs(h.cx() - px) < 140) clash = true;
                for (Room.Furniture f : room.furniture) if ((f.kind == Room.MANTEL || f.kind == Room.TREE) && px > f.x - 120 && px < f.x + f.w + 120) clash = true;
                if (!clash && Math.abs(px - dx) < bestD) { bestD = Math.abs(px - dx); best = px; }
            }
            dx = best;
            dog = new Dog(dx, ownerRight ? -1 : 1, spec.difficulty, new Random(spec.seed + 99));
        }
        if (spec.cctv) {
            boolean ownerRight = room.spots.get(0).cx() > Room.W / 2;
            float mx = ownerRight ? Room.W - 70 : 70;
            float far = ownerRight ? 60 : Room.W - 60, mid = ownerRight ? Room.W * 0.55f : Room.W * 0.45f;
            cctv = new Cctv(mx, 250, far, Room.FLOOR - 40, mid, 480, 9f - 2f * spec.difficulty);
        }
        abilityUnlocked[ABIL_ZOOMIES] = unlockedLevel >= LevelSpec.ZOOMIES_LEVEL || spec.number >= LevelSpec.ZOOMIES_LEVEL;
        abilityUnlocked[ABIL_SWEEP] = unlockedLevel >= LevelSpec.SWEEP_LEVEL || spec.number >= LevelSpec.SWEEP_LEVEL;
        abilityUnlocked[ABIL_CUTE] = unlockedLevel >= LevelSpec.CUTE_LEVEL || spec.number >= LevelSpec.CUTE_LEVEL;
    }

    // ---------------- level generation ----------------

    private static ItemType[] pool(int world) {
        switch (world) {
            case 0: return new ItemType[]{ItemType.MUG, ItemType.VASE, ItemType.PLANT_POT, ItemType.BOOK, ItemType.LAMP, ItemType.FRAME, ItemType.REMOTE, ItemType.CANDLE, ItemType.CLOCK, ItemType.GLASS, ItemType.TROPHY, ItemType.SNOW_GLOBE, ItemType.PIGGY, ItemType.PHONE};
            case 1: return new ItemType[]{ItemType.MUG, ItemType.PLATES, ItemType.GLASS, ItemType.EGGS, ItemType.MILK, ItemType.JAR, ItemType.TEAPOT, ItemType.BOTTLE, ItemType.PIE, ItemType.FLOUR, ItemType.POT, ItemType.WINE_GLASS};
            case 2: return new ItemType[]{ItemType.COFFEE, ItemType.MUG, ItemType.PENCILS, ItemType.STAPLER, ItemType.BOOK, ItemType.PLANT_POT, ItemType.PHONE, ItemType.TROPHY, ItemType.CLOCK, ItemType.GLOBE, ItemType.FRAME, ItemType.LAPTOP};
            case 3: return new ItemType[]{ItemType.PERFUME, ItemType.ALARM, ItemType.LAMP, ItemType.FRAME, ItemType.BOOK, ItemType.CANDLE, ItemType.PLANT_POT, ItemType.GLASS, ItemType.PHONE, ItemType.PIGGY, ItemType.SNOW_GLOBE};
            case 4: return new ItemType[]{ItemType.TEACUP, ItemType.TEAPOT, ItemType.VASE, ItemType.PLATES, ItemType.CLOCK, ItemType.FRAME, ItemType.CANDLE, ItemType.SNOW_GLOBE, ItemType.COOKIES, ItemType.BOOK};
            case 5: return new ItemType[]{ItemType.VASE, ItemType.CLOCK, ItemType.TEAPOT, ItemType.TROPHY, ItemType.GLOBE, ItemType.LAMP, ItemType.TEACUP, ItemType.FRAME, ItemType.STATUE, ItemType.ANTIQUE_VASE};
            case 6: return new ItemType[]{ItemType.CHAMPAGNE, ItemType.CHAMPAGNE, ItemType.BOTTLE, ItemType.GIFT, ItemType.VASE, ItemType.CANDLE, ItemType.PLATES, ItemType.WINE_GLASS, ItemType.PIE};
            default: return new ItemType[]{ItemType.ORNAMENT, ItemType.GIFT, ItemType.MUG, ItemType.CANDLE, ItemType.SNOW_GLOBE, ItemType.COOKIES, ItemType.FRAME, ItemType.MILK, ItemType.GLASS};
        }
    }

    public static ItemType treasureType(int world) {
        switch (world) {
            case 0: return ItemType.GOLD_VASE;
            case 1: return ItemType.TEAPOT;
            case 2: return ItemType.LAPTOP;
            case 3: return ItemType.JEWELRY;
            case 4: return ItemType.ANTIQUE_VASE;
            case 5: return ItemType.STATUE;
            case 6: return ItemType.CAKE;
            default: return ItemType.STAR;
        }
    }

    private boolean fits(Room.Surface s, ItemType t, float x) {
        float hw = t.w / 2f;
        if (x - hw < s.x1 + 6 || x + hw > s.x2 - 6) return false;
        // headroom: not under a shelf of the same furniture that is too close above
        for (Room.Surface o : room.surfaces) {
            if (o == s || o.y >= s.y) continue;
            if (x + hw > o.x1 && x - hw < o.x2 && s.y - o.y < t.h + 30 && s.furniture == o.furniture) return false;
        }
        for (Item it : items) {
            if (it.surface != room.surfaces.indexOf(s)) continue;
            if (Math.abs(it.x - x) < it.halfW() + hw + 14) return false;
        }
        return true;
    }

    private boolean place(ItemType t, boolean treasure, int surfaceIdx) {
        Room.Surface s = room.surfaces.get(surfaceIdx);
        for (int tries = 0; tries < 24; tries++) {
            float x = s.x1 + t.w / 2 + 8 + rnd.nextFloat() * Math.max(1, (s.x2 - s.x1) - t.w - 16);
            if (fits(s, t, x)) {
                items.add(new Item(t, treasure, rnd.nextInt(4), x, s.y, surfaceIdx));
                return true;
            }
        }
        return false;
    }

    private boolean isTree(int surfaceIdx) {
        Room.Surface s = room.surfaces.get(surfaceIdx);
        return s.furniture >= 0 && room.furniture.get(s.furniture).kind == Room.TREE;
    }

    private boolean isKind(int surfaceIdx, int kind) {
        Room.Surface s = room.surfaces.get(surfaceIdx);
        return s.furniture >= 0 && room.furniture.get(s.furniture).kind == kind;
    }

    private void placeItems() {
        ArrayList<Integer> surf = new ArrayList<>();
        float totalW = 0;
        for (int i = 1; i < room.surfaces.size(); i++) {
            if (isKind(i, Room.CHANDELIER)) continue;
            surf.add(i);
            totalW += room.surfaces.get(i).x2 - room.surfaces.get(i).x1;
        }
        boolean wantTreasure = spec.goal == LevelSpec.GOAL_TREASURE || spec.boss || rnd.nextFloat() < 0.35f;
        ItemType tt = treasureType(spec.world);
        // special big items first
        if (spec.world == 6) {
            for (int i : surf) if (isKind(i, Room.CAKE_TABLE)) {
                Room.Surface s = room.surfaces.get(i);
                float x = s.x1 + (s.x2 - s.x1) * 0.62f;
                items.add(new Item(ItemType.CAKE, wantTreasure, 0, x, s.y, i));
                break;
            }
        }
        if (spec.world == 7) {
            // ornaments on the tree, the star on top
            int top = -1;
            for (int i : surf) if (isTree(i)) {
                if (top < 0 || room.surfaces.get(i).y < room.surfaces.get(top).y) top = i;
            }
            for (int i : surf) if (isTree(i)) {
                if (i == top) {
                    Room.Surface s = room.surfaces.get(i);
                    items.add(new Item(ItemType.STAR, wantTreasure, 0, (s.x1 + s.x2) / 2, s.y, i));
                } else {
                    for (int k = 0; k < 2; k++) place(ItemType.ORNAMENT, false, i);
                }
            }
        } else if (wantTreasure && spec.world != 6) {
            for (int tries = 0; tries < 30; tries++) {
                int i = surf.get(rnd.nextInt(surf.size()));
                Room.Surface s = room.surfaces.get(i);
                if (s.x2 - s.x1 < tt.w + 30) continue;
                if (place(tt, true, i)) break;
            }
        }
        ItemType[] pool = pool(spec.world);
        int want = spec.itemCount;
        int guard = 0;
        while (items.size() < want && guard++ < 400) {
            // pick a surface proportional to its width
            float r = rnd.nextFloat() * totalW;
            int idx = surf.get(surf.size() - 1);
            for (int i : surf) {
                float w = room.surfaces.get(i).x2 - room.surfaces.get(i).x1;
                if (r < w) { idx = i; break; }
                r -= w;
            }
            ItemType t = pool[rnd.nextInt(pool.length)];
            if (isTree(idx)) t = ItemType.ORNAMENT;
            if (t == ItemType.LAPTOP && (room.surfaces.get(idx).x2 - room.surfaces.get(idx).x1) < 180) t = ItemType.BOOK;
            if (t == tt && !(t == ItemType.TEAPOT)) t = pool[0];
            place(t, false, idx);
        }
    }

    // ---------------- input ----------------

    /** Player tapped the room at world coordinates. */
    public void tap(float wx, float wy) {
        if (phase != PLAYING) return;
        // tap on the cat: freeze
        if (Math.abs(wx - cat.x) < 70 * cat.size() && wy > cat.y - 120 * cat.size() && wy < cat.y + 30) {
            cat.freeze();
            return;
        }
        // item?
        Item best = null;
        float bestD = 1e9f;
        for (Item it : items) {
            if (it.state != Item.RESTING && it.state != Item.SLIDING) continue;
            if (it.surface <= 0) continue;
            if (it.contains(wx, wy, 34)) {
                float d = Math.abs(it.x - wx) + Math.abs(it.y - it.height() / 2 - wy);
                if (d < bestD) { bestD = d; best = it; }
            }
        }
        if (best != null) {
            goSwat(best);
            return;
        }
        // hiding spot?
        for (int i = 0; i < room.hides.size(); i++) {
            Room.Hide h = room.hides.get(i);
            if (wx > h.x1 - 10 && wx < h.x2 + 10 && wy > Room.FLOOR - 140 && wy < Room.FLOOR + 60) {
                goTo(h.surface, h.cx());
                return;
            }
        }
        // a surface: the closest one at or below the tap
        int si = -1;
        float sd = 1e9f;
        for (int i = 0; i < room.surfaces.size(); i++) {
            Room.Surface s = room.surfaces.get(i);
            if (wx < s.x1 - 20 || wx > s.x2 + 20) continue;
            float d = s.y - wy;
            if (d < -70) continue; // tapped well below this surface
            if (d < 0) d = -d * 2;
            if (d < sd) { sd = d; si = i; }
        }
        if (si < 0 || sd > 330) si = 0;
        goTo(si, wx);
    }

    private void goTo(int surface, float x) {
        cat.target = null;
        if (cat.state == Cat.JUMP || cat.busy()) {
            pendingSurface = surface;
            pendingX = x;
            pendingItem = null;
            return;
        }
        if (cat.planTo(room, surface, x)) {
            if (cat.state == Cat.IDLE || cat.state == Cat.MEOW) cat.setState(Cat.WALK);
        }
    }

    private void goSwat(Item it) {
        if (cat.state == Cat.JUMP || cat.busy()) {
            pendingItem = it;
            pendingSurface = -1;
            return;
        }
        Room.Surface s = room.surfaces.get(it.surface);
        int dir;
        float toLeft = it.x - s.x1, toRight = s.x2 - it.x;
        dir = toRight < toLeft ? 1 : -1;
        // a cat standing next to it already? push away from the cat
        if (cat.surface == it.surface && Math.abs(cat.x - it.x) < it.halfW() + 90) dir = cat.x < it.x ? 1 : -1;
        float stand = it.x - dir * (it.halfW() + 42 * cat.size());
        if (cat.planTo(room, it.surface, stand)) {
            cat.target = it;
            cat.targetDir = dir;
            cat.swatDone = false;
            if (cat.state == Cat.IDLE || cat.state == Cat.MEOW) cat.setState(Cat.WALK);
        }
    }

    public boolean useAbility(int a) {
        if (phase != PLAYING || !abilityUnlocked[a] || cooldown[a] > 0) return false;
        switch (a) {
            case ABIL_ZOOMIES:
                cat.zoomT = 4.5f;
                break;
            case ABIL_SWEEP:
                if (cat.state == Cat.JUMP) return false;
                cat.path.clear();
                cat.target = null;
                cat.setState(Cat.SWEEP);
                cat.swatDone = false;
                events.onSweep(cat);
                break;
            case ABIL_CUTE: {
                if (cat.state == Cat.JUMP) return false;
                cat.freeze();
                cat.setState(Cat.MEOW);
                float drop = 0.38f * cat.breed.cute;
                suspicion = Math.max(0, suspicion - drop);
                events.onMeow(true);
                for (Owner o : owners) {
                    if (o.watching() || o.state == Owner.ALERT) {
                        o.expr = Owner.EX_HAPPY;
                        o.exprT = 1.6f;
                        events.onSay(o, Owner.SAY_CUTE);
                        // melts their heart: they look away again sooner
                        if (o.state == Owner.WATCHING) o.dur = Math.min(o.dur, o.t + 0.9f);
                        if (o.state == Owner.ALERT) o.fake = true;
                    }
                }
                break;
            }
        }
        cooldown[a] = ABIL_COOLDOWN[a];
        return true;
    }

    // ---------------- simulation ----------------

    public void update(float dt) {
        if (dt > 0.05f) dt = 0.05f;
        if (shake > 0) shake = Math.max(0, shake - dt * 3f);
        if (spottedFlash > 0) spottedFlash -= dt;
        if (phase == COUNTDOWN) {
            countdown -= dt;
            int n = (int) Math.ceil(countdown - 0.2f);
            if (n < lastCount && n >= 0) {
                lastCount = n;
                events.onCountdown(n);
            }
            idleCat(dt);
            for (Owner o : owners) o.anim += dt;
            if (countdown <= 0) phase = PLAYING;
            return;
        }
        if (phase != PLAYING) {
            updateItems(dt);
            if (cat.state == Cat.JUMP) updateCat(dt);
            else updateCatVisual(dt);
            for (Owner o : owners) o.update(dt, this);
            return;
        }
        playTime += dt;
        timeLeft -= dt;
        comboT += dt;
        if (comboT > COMBO_WINDOW) combo = 0;
        for (int i = 0; i < 3; i++) if (cooldown[i] > 0) cooldown[i] -= dt;
        if (cat.zoomT > 0) cat.zoomT -= dt;

        updateCat(dt);
        updateItems(dt);

        boolean anyWatching = false;
        anger = Math.max(0, anger - 0.008f * dt);
        if (dog != null && dog.update(dt, cat, events)) {
            events.onBark(dog);
            anger = Math.min(1f, anger + 0.06f);
            suspicion = Math.max(suspicion, Math.min(0.9f, suspicion + 0.15f));
            for (Owner o : owners) {
                int s = o.dogBark();
                if (s >= 0) events.onSay(o, s);
            }
        }
        if (cctv != null) cctv.update(dt);
        for (Owner o : owners) {
            int say = o.update(dt, this);
            if (say >= 0) events.onSay(o, say);
            if (o.watching()) {
                anyWatching = true;
                if (o.watchedFresh) {
                    o.watchedFresh = false;
                    if (messSinceWatch > 0) {
                        anger = Math.min(1f, anger + Math.min(0.25f, 0.05f * messSinceWatch));
                        float add = Math.min(0.28f, 0.06f * messSinceWatch);
                        if (suspicion + add > 0.85f) add = Math.max(0, 0.85f - suspicion);
                        suspicion += add;
                        o.expr = Owner.EX_SHOCKED;
                        o.exprT = 1.4f;
                        events.onSay(o, Owner.SAY_MESS);
                    } else if (!cat.acting() && rnd.nextFloat() < 0.35f) {
                        events.onSay(o, Owner.SAY_INNOCENT);
                    }
                }
            }
        }
        if (anyWatching) messSinceWatch = 0;

        // suspicion
        cctvSees = cctv != null && !cat.hidden && cctv.covers(cat.x, cat.y - 45 * cat.size());
        if (cctv != null) cctv.sees = cctvSees;
        boolean camCatch = cctvSees && cat.acting();
        if (anyWatching || camCatch) {
            float rate = 0f;
            if (anyWatching && cat.acting() && !cat.hidden) rate += 1.3f * cat.breed.stealth * (0.8f + 0.7f * spec.difficulty);
            if (camCatch) rate += 0.55f * cat.breed.stealth;
            for (Item it : items) {
                if ((it.state == Item.FALLING || it.state == Item.SLIDING) && it.age < 1.2f) { rate += 0.5f; break; }
            }
            if (rate > 0) {
                // the camera alone can make things tense, but only the owner's own eyes can catch the cat
                float cap = anyWatching ? 2f : 0.9f;
                if (suspicion < cap) suspicion = Math.min(cap, suspicion + rate * dt);
                anger = Math.min(1f, anger + rate * dt * 0.25f);
                spottedFlash = 0.25f;
                events.onSpotted(rate * dt);
            } else {
                suspicion = Math.max(0, suspicion - 0.10f * dt);
            }
        } else {
            suspicion = Math.max(0, suspicion - 0.035f * dt);
        }
        maxSuspicion = Math.max(maxSuspicion, suspicion);
        int lvl = anger >= 0.85f ? 3 : anger >= 0.6f ? 2 : anger >= 0.3f ? 1 : 0;
        if (lvl > angerLevel) {
            angerLevel = lvl;
            events.onAnger(lvl);
            for (Owner o : owners) if (o.present()) { events.onSay(o, Owner.SAY_PANIC); break; }
        } else if (lvl < angerLevel - 1) angerLevel = lvl + 1;
        if (suspicion >= 1f) {
            suspicion = 1f;
            phase = CAUGHT;
            cat.path.clear();
            cat.target = null;
            if (cat.state != Cat.JUMP) cat.setState(Cat.CAUGHT);
            for (Owner o : owners) o.caught();
            events.onSay(owners.get(0), Owner.SAY_CAUGHT);
            events.onCaught();
            events.onEnd(phase);
            return;
        }

        if (damage >= target && targetReachedAt < 0) targetReachedAt = timeLeft;

        boolean anyLeft = false;
        for (Item it : items) if (it.alive() && !(it.scored && it.surface == 0)) { anyLeft = true; break; }
        if (timeLeft <= 0 || !anyLeft) {
            timeLeft = Math.max(0, timeLeft);
            boolean settled = true;
            for (Item it : items) if (it.state == Item.FALLING) settled = false;
            if (timeLeft <= 0 || settled) finish();
        }
    }

    private void finish() {
        phase = damage >= target ? WON : TIME_UP;
        cat.path.clear();
        cat.target = null;
        if (cat.state != Cat.JUMP) cat.setState(phase == WON ? Cat.HAPPY : Cat.IDLE);
        if (phase == WON) for (Owner o : owners) { if (o.state != Owner.WATCHING) o.state = Owner.DISTRACTED; }
        events.onEnd(phase);
    }

    /** Rewarded continue after being caught. */
    public void revive() {
        revived = true;
        suspicion = 0.2f;
        phase = PLAYING;
        cat.setState(Cat.IDLE);
        for (Owner o : owners) {
            o.phoneCall(6f);
            events.onSay(o, Owner.SAY_CALL);
        }
    }

    /** Rewarded: more time after running out. */
    public void extraTime(float s) {
        timeLeft += s;
        phase = PLAYING;
        cat.setState(Cat.IDLE);
    }

    private void idleCat(float dt) { updateCatVisual(dt); }

    private void updateCatVisual(float dt) {
        cat.stateT += dt;
        cat.tailPhase += dt * (cat.acting() ? 6f : 2.2f);
        cat.blinkT -= dt;
        if (cat.blinkT < -0.14f) cat.blinkT = 2f + rnd.nextFloat() * 3f;
        if (cat.landSquash > 0) cat.landSquash = Math.max(0, cat.landSquash - dt * 5f);
        if (cat.state == Cat.IDLE) {
            cat.idleT += dt;
            if (cat.idleT > 2.5f + (cat.idleAnim * 0.7f)) {
                cat.idleT = 0;
                cat.idleAnim = rnd.nextInt(5);
            }
        }
    }

    private void updateCat(float dt) {
        updateCatVisual(dt);
        Cat c = cat;
        if (meowT > 0) meowT -= dt;
        switch (c.state) {
            case Cat.MEOW:
                if (c.stateT > 0.8f) c.setState(Cat.IDLE);
                break;
            case Cat.SWAT:
                if (!c.swatDone && c.stateT > 0.13f) {
                    c.swatDone = true;
                    Item it = c.target;
                    if (it != null && it.alive() && it.surface == c.surface && Math.abs(it.x - c.x) < it.halfW() + 80 * c.size()) {
                        push(it, c.targetDir * (720f * c.breed.power) / (float) Math.sqrt(it.type.mass));
                    }
                    events.onSwat(c);
                }
                if (c.stateT > 0.34f) {
                    c.target = null;
                    c.setState(Cat.IDLE);
                    afterBusy();
                }
                break;
            case Cat.SWEEP:
                if (!c.swatDone && c.stateT > 0.18f) {
                    c.swatDone = true;
                    for (Item it : items) {
                        if (!it.alive() || it.surface != c.surface || it.state == Item.FALLING) continue;
                        float d = it.x - c.x;
                        if (Math.abs(d) < 190 * c.size() + it.halfW()) {
                            push(it, Math.signum(d == 0 ? c.facing : d) * 640f * c.breed.power / (float) Math.sqrt(it.type.mass));
                        }
                    }
                }
                if (c.stateT > 0.55f) {
                    c.setState(Cat.IDLE);
                    afterBusy();
                }
                break;
            case Cat.JUMP: {
                float k = Math.min(1f, c.stateT / c.jDur);
                c.x = c.jx0 + (c.jx1 - c.jx0) * k;
                float base = c.jy0 + (c.jy1 - c.jy0) * k;
                c.y = base - c.jApex * 4f * k * (1 - k);
                if (k >= 1f) {
                    c.x = c.jx1;
                    c.y = c.jy1;
                    c.surface = c.jSurface;
                    c.landSquash = 1f;
                    events.onCatLand(c);
                    c.setState(c.path.isEmpty() ? Cat.IDLE : Cat.WALK);
                    afterBusy();
                }
                break;
            }
            case Cat.CROUCH:
                if (c.stateT > 0.09f) startJump();
                break;
            case Cat.WALK:
            case Cat.IDLE:
            case Cat.HAPPY:
                if (!c.path.isEmpty()) {
                    if (c.state != Cat.WALK) c.setState(Cat.WALK);
                    Cat.Step st = c.path.peek();
                    if (st.jump) {
                        c.setState(Cat.CROUCH);
                        break;
                    }
                    float d = st.x - c.x;
                    if (Math.abs(d) > 1) c.facing = d > 0 ? 1 : -1;
                    float mv = c.speed() * dt;
                    c.walkCycle += dt * c.speed() / 60f;
                    if (Math.abs(d) <= mv) {
                        c.x = st.x;
                        c.path.poll();
                    } else c.x += Math.signum(d) * mv;
                } else if (c.state == Cat.WALK) {
                    if (c.target != null) {
                        Item it = c.target;
                        if (it.alive() && it.surface == c.surface && it.state != Item.FALLING && Math.abs(it.x - c.x) < it.halfW() + 95 * c.size()) {
                            c.facing = it.x > c.x ? 1 : -1;
                            c.targetDir = c.facing;
                            c.setState(Cat.SWAT);
                        } else if (it.alive() && it.surface > 0 && it.state != Item.FALLING) {
                            goSwat(it); // it moved: try again
                            if (c.path.isEmpty()) { c.target = null; c.setState(Cat.IDLE); }
                        } else {
                            c.target = null;
                            c.setState(Cat.IDLE);
                        }
                    } else c.setState(Cat.IDLE);
                }
                break;
        }
        // hidden?
        c.hidden = false;
        c.hideIndex = -1;
        if (c.state != Cat.JUMP) {
            for (int i = 0; i < room.hides.size(); i++) {
                Room.Hide h = room.hides.get(i);
                if (h.surface == c.surface && c.x > h.x1 + 8 && c.x < h.x2 - 8) {
                    c.hidden = true;
                    c.hideIndex = i;
                }
            }
        }
    }

    private void startJump() {
        Cat c = cat;
        Cat.Step st = c.path.poll();
        if (st == null) { c.setState(Cat.IDLE); return; }
        c.jx0 = c.x;
        c.jy0 = c.y;
        c.jx1 = st.x;
        c.jy1 = st.y;
        c.jSurface = st.surface;
        float dx = c.jx1 - c.jx0, dy = c.jy1 - c.jy0;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        c.jDur = (0.30f + dist / 2300f) / (c.zoomT > 0 ? 1.3f : 1f);
        c.jApex = 50f + Math.max(0, -dy) * 0.25f + Math.abs(dx) * 0.12f;
        if (Math.abs(dx) > 2) c.facing = dx > 0 ? 1 : -1;
        c.setState(Cat.JUMP);
        events.onJump(c);
    }

    private void afterBusy() {
        if (pendingItem != null) {
            Item it = pendingItem;
            pendingItem = null;
            if (it.alive() && it.surface > 0 && it.state != Item.FALLING) goSwat(it);
        } else if (pendingSurface >= 0) {
            int s = pendingSurface;
            pendingSurface = -1;
            goTo(s, pendingX);
        }
    }

    private void push(Item it, float v) {
        it.vx = v;
        it.state = Item.SLIDING;
        it.age = 0;
        it.wobble = 1f;
    }

    private int surfaceUnder(float x, float yFrom, float yTo) {
        int best = -1;
        float by = 1e9f;
        for (int i = 0; i < room.surfaces.size(); i++) {
            Room.Surface s = room.surfaces.get(i);
            if (x < s.x1 || x > s.x2) continue;
            if (s.y >= yFrom - 0.5f && s.y <= yTo && s.y < by) {
                by = s.y;
                best = i;
            }
        }
        return best;
    }

    private void updateItems(float dt) {
        for (int idx = 0; idx < items.size(); idx++) {
            Item it = items.get(idx);
            if (!it.alive()) continue;
            it.age += dt;
            if (it.wobble > 0) it.wobble = Math.max(0, it.wobble - dt * 2.5f);
            if (it.ringing) {
                it.ringT -= dt;
                if (((int) (it.ringT * 2.5f)) != ((int) ((it.ringT + dt) * 2.5f))) {
                    events.onAlarm(it);
                    for (Owner o : owners) { int s = o.hear(0.7f); if (s >= 0) events.onSay(o, s); }
                }
                if (it.ringT <= 0) it.ringing = false;
            }
            if (it.state == Item.SLIDING) {
                Room.Surface s = room.surfaces.get(it.surface);
                float sign = Math.signum(it.vx);
                it.x += it.vx * dt;
                float dec = FRICTION * dt;
                if (Math.abs(it.vx) <= dec) it.vx = 0;
                else it.vx -= sign * dec;
                // knock into neighbours
                for (Item o : items) {
                    if (o == it || !o.alive() || o.surface != it.surface || o.state == Item.FALLING) continue;
                    float d = o.x - it.x;
                    float min = o.halfW() + it.halfW();
                    if (Math.abs(d) < min && Math.signum(d) == sign && Math.abs(it.vx) > 30) {
                        o.vx = it.vx * 0.85f / (float) Math.sqrt(o.type.mass / it.type.mass);
                        o.state = Item.SLIDING;
                        o.age = 0;
                        o.wobble = 1f;
                        it.vx *= 0.25f;
                        it.x = o.x - sign * min;
                    }
                }
                boolean offEdge = s.floor ? false : (it.x > s.x2 || it.x < s.x1);
                if (s.floor) {
                    if (it.x < it.halfW()) { it.x = it.halfW(); it.vx = -it.vx * 0.4f; }
                    if (it.x > Room.W - it.halfW()) { it.x = Room.W - it.halfW(); it.vx = -it.vx * 0.4f; }
                }
                if (offEdge) {
                    it.state = Item.FALLING;
                    it.surface = -1;
                    it.vy = -30f;
                    it.fallFromY = it.y;
                    it.av = sign * (3.5f + rnd.nextFloat() * 4f);
                } else if (it.vx == 0) {
                    it.state = Item.RESTING;
                    // teetering on the edge
                    if (!s.floor && (it.x + it.halfW() * 0.6f > s.x2 || it.x - it.halfW() * 0.6f < s.x1)) it.wobble = 1f;
                }
            } else if (it.state == Item.FALLING) {
                float y0 = it.y;
                it.vy += GRAVITY * dt;
                it.x += it.vx * dt;
                it.y += it.vy * dt;
                it.angle += it.av * dt;
                if (it.x < it.halfW()) { it.x = it.halfW(); it.vx = Math.abs(it.vx) * 0.4f; }
                if (it.x > Room.W - it.halfW()) { it.x = Room.W - it.halfW(); it.vx = -Math.abs(it.vx) * 0.4f; }
                // owner's head?
                for (Owner o : owners) {
                    if (!o.present()) continue;
                    float headY = ownerHeadY(o);
                    if (y0 < headY && it.y >= headY && it.x > o.spot.x1 + 40 && it.x < o.spot.x2 - 40 && it.vy > 0) {
                        it.vy = -it.vy * 0.3f;
                        it.vx = o.spot.lookDir * 160f;
                        o.bonk();
                        it.age = 99f;
                        suspicion = Math.max(suspicion, Math.min(0.85f, suspicion + 0.12f));
                        events.onBonk(o, it);
                        events.onSay(o, Owner.SAY_OUCH);
                    }
                }
                if (it.vy > 0) {
                    int si = surfaceUnder(it.x, y0, it.y);
                    if (si >= 0) land(it, si);
                }
            }
        }
    }

    public static float ownerHeadY(Owner o) {
        if (o.sleeper()) return Room.FLOOR - 230;
        boolean standing = o.type == LevelSpec.OWNER_CHEF || o.type == LevelSpec.OWNER_SHOPKEEPER || o.type == LevelSpec.OWNER_GUEST;
        return standing ? Room.FLOOR - 440 : Room.FLOOR - 330;
    }

    private void land(Item it, int si) {
        Room.Surface s = room.surfaces.get(si);
        float impact = it.vy;
        it.y = s.y;
        float drop = s.y - it.fallFromY;
        if (it.type.mat.breaks && impact > 600f) {
            it.state = Item.BROKEN;
            it.surface = si;
            broken++;
            if (it.treasure) treasureBroken = true;
            messSinceWatch++;
            if (!it.scored) score(it, it.value());
            it.scored = true;
            shake = Math.min(1f, shake + 0.25f + it.type.mass * 0.12f);
            boolean someoneAwake = false;
            for (Owner o : owners) if (o.present() && !(o.sleeper() && o.state == Owner.DISTRACTED)) someoneAwake = true;
            if (someoneAwake) anger = Math.min(1f, anger + 0.035f + Math.min(0.08f, it.value() / 6000f));
            events.onBreak(it, s, impact);
            noise(it.type.mat.noise * Math.min(1.3f, impact / 1200f + 0.4f));
            return;
        }
        if (impact > 420f) {
            it.vy = -impact * 0.32f;
            it.av *= 0.55f;
            it.vx *= 0.7f;
            events.onBounce(it, impact);
            if (!it.scored && drop > 60) {
                it.scored = true;
                score(it, it.value());
                messSinceWatch++;
                noise(it.type.mat.noise * 0.8f);
                if (it.type.mat == Mat.ALARM) { it.ringing = true; it.ringT = 4f; }
            }
            it.fallFromY = it.y;
            return;
        }
        // settle
        float a = (float) Math.atan2(Math.sin(it.angle), Math.cos(it.angle));
        float abs = Math.abs(a);
        if (abs > Math.PI * 0.28 && abs < Math.PI * 0.72) {
            it.lying = true;
            it.angle = (float) (Math.signum(a) * Math.PI / 2);
        } else {
            it.lying = false;
            it.angle = abs >= Math.PI * 0.72 ? (float) Math.PI : 0f;
        }
        it.av = 0;
        it.vy = 0;
        it.surface = si;
        it.vx *= 0.4f;
        it.state = Math.abs(it.vx) > 20 ? Item.SLIDING : Item.RESTING;
        if (!s.floor && (it.x - it.halfW() * 0.2f < s.x1 || it.x + it.halfW() * 0.2f > s.x2)) {
            it.x = Math.max(s.x1 + it.halfW() * 0.3f, Math.min(s.x2 - it.halfW() * 0.3f, it.x));
        }
        events.onLand(it, s, impact);
        if (!it.scored && drop > 60 && (!it.type.mat.breaks || s.floor)) {
            it.scored = true;
            score(it, it.value());
            messSinceWatch++;
            noise(it.type.mat.noise * 0.6f);
            if (it.type.mat == Mat.ALARM) { it.ringing = true; it.ringT = 4f; }
        }
    }

    private void noise(float loud) {
        for (Owner o : owners) {
            int s = o.hear(loud);
            if (s >= 0) events.onSay(o, s);
        }
    }

    private void score(Item it, int base) {
        if (comboT < COMBO_WINDOW) combo++;
        else combo = 1;
        comboT = 0;
        maxCombo = Math.max(maxCombo, combo);
        float mult = Math.min(3f, 1f + 0.25f * (combo - 1));
        int amount = Math.round(base * mult);
        damage += amount;
        events.onScore(it.x, it.y - it.height(), amount, combo);
    }

    // ---------------- results ----------------

    public boolean goalDone() {
        switch (spec.goal) {
            case LevelSpec.GOAL_TREASURE: return treasureBroken;
            case LevelSpec.GOAL_COMBO: return maxCombo >= spec.goalN;
            case LevelSpec.GOAL_BREAK: return broken >= spec.goalN;
            case LevelSpec.GOAL_STEALTH: return maxSuspicion * 100 < spec.goalN && damage >= target;
            case LevelSpec.GOAL_SPEED: return targetReachedAt >= spec.goalN;
        }
        return false;
    }

    /** True if the bonus goal can no longer be completed this round. */
    public boolean goalFailed() {
        if (spec.goal == LevelSpec.GOAL_STEALTH) return maxSuspicion * 100 >= spec.goalN;
        if (spec.goal == LevelSpec.GOAL_SPEED) return targetReachedAt < 0 && timeLeft < spec.goalN;
        if (spec.goal == LevelSpec.GOAL_TREASURE) {
            for (Item it : items) if (it.treasure) return false;
            return !treasureBroken;
        }
        return false;
    }

    public int stars() {
        if (damage < target) return 0;
        int s = 1;
        if (damage >= target * 1.5f) s++;
        if (goalDone()) s++;
        return s;
    }

    public int fishEarned() {
        if (phase != WON) return Math.max(0, damage / 60);
        return Math.round((15 + damage / 30f + stars() * 10) * cat.breed.fish);
    }

    public Random random() { return rnd; }
}
