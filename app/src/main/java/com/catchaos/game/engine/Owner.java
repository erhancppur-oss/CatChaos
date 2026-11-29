package com.catchaos.game.engine;

import java.util.Random;

/** The human. Busy most of the time, but turns around to check on the cat. Red light, green light! */
public final class Owner {
    public static final int DISTRACTED = 0, ALERT = 1, WATCHING = 2, TURNING_BACK = 3, LEAVING = 4, AWAY = 5,
            RETURNING = 6, ANGRY = 7, CALL = 8, HAPPY = 9, PEEK_WARN = 10, PEEK = 11;

    // expressions
    public static final int EX_BUSY = 0, EX_SUSPICIOUS = 1, EX_ANGRY = 2, EX_SHOCKED = 3, EX_HAPPY = 4, EX_SLEEP = 5, EX_NEUTRAL = 6, EX_LAUGH = 7;

    // speech groups (string arrays in resources)
    public static final int SAY_CHATTER = 0, SAY_ALERT = 1, SAY_INNOCENT = 2, SAY_MESS = 3, SAY_CAUGHT = 4, SAY_OUCH = 5,
            SAY_CUTE = 6, SAY_DOORBELL = 7, SAY_BACK = 8, SAY_FAKE = 9, SAY_HEARD = 10, SAY_WAKE = 11, SAY_CALL = 12, SAY_WIN = 13, SAY_PANIC = 14, SAY_DOG = 15;

    public final int type;
    public final Room.Spot spot;
    public final int variant;
    private final LevelSpec spec;
    private final Random rnd;

    public int state = DISTRACTED;
    public float t, dur;
    public float face;          // 0 = busy / back turned, 1 = looking at the room
    public boolean fake;
    public float noise;         // sleepers wake up when this reaches 1
    public float away;          // 0 seated, 1 gone
    public int expr = EX_BUSY;
    public float anim;          // free-running animation clock
    public float chatterT;
    public int doorbellsLeft;
    public float exprT;
    public boolean watchedFresh; // just started watching
    public float laughT;
    /** owner's temper 0..1 (copied from the world every frame) */
    float anger;

    public Owner(int type, Room.Spot spot, int variant, LevelSpec spec, Random rnd, float firstDelay) {
        this.type = type;
        this.spot = spot;
        this.variant = variant;
        this.spec = spec;
        this.rnd = rnd;
        this.doorbellsLeft = spec.doorbells;
        dur = firstDelay;
        chatterT = 2f + rnd.nextFloat() * 3f;
        if (type == LevelSpec.OWNER_SLEEPER) expr = EX_SLEEP;
    }

    public boolean sleeper() { return type == LevelSpec.OWNER_SLEEPER; }

    /** True while the owner can see the room. */
    public boolean watching() { return state == PEEK || (state == WATCHING || state == ANGRY || state == HAPPY) && face > 0.65f; }

    /** Checking the room secretly (mirror, phone camera, webcam) without turning around. */
    public boolean peeking() { return state == PEEK; }

    public int peekDevice() { return spec.peekDevice; }

    public boolean present() { return away < 0.5f; }

    float rand(float a, float b) { return a + rnd.nextFloat() * (b - a); }

    private float distractTime() {
        float d = rand(spec.distractMin, spec.distractMax);
        if (sleeper()) d *= 1.6f;
        if (type == LevelSpec.OWNER_GUEST) d *= 1.35f; // two of them
        return d * (1f - 0.45f * anger);
    }

    void go(int s, float duration) {
        state = s;
        t = 0;
        dur = duration;
    }

    /** Called every frame. Returns a speech group to say, or -1. */
    int update(float dt, GameWorld w) {
        anger = w.anger;
        anim += dt;
        t += dt;
        if (exprT > 0) exprT -= dt;
        if (laughT > 0) laughT -= dt;
        int say = -1;
        float targetFace = 0f;
        switch (state) {
            case DISTRACTED:
                if (exprT <= 0) expr = sleeper() ? EX_SLEEP : EX_BUSY;
                if (sleeper()) noise = Math.max(0, noise - dt * 0.07f);
                chatterT -= dt;
                if (chatterT <= 0) {
                    chatterT = rand(4.5f, 8f);
                    if (!sleeper()) {
                        say = SAY_CHATTER;
                        if (type == LevelSpec.OWNER_PHONE || type == LevelSpec.OWNER_GUEST) { laughT = 1.2f; expr = EX_LAUGH; exprT = 1.2f; }
                    }
                }
                if (sleeper() && noise >= 1f) {
                    noise = 0.3f;
                    fake = false;
                    go(ALERT, 0.45f);
                    expr = EX_SHOCKED;
                    say = SAY_WAKE;
                    break;
                }
                if (t >= dur) {
                    if (doorbellsLeft > 0 && w.timeLeft < spec.duration * 0.8f && w.timeLeft > 14f && rnd.nextFloat() < 0.6f) {
                        doorbellsLeft--;
                        go(LEAVING, 1.3f);
                        say = SAY_DOORBELL;
                        w.events.onDoorbell();
                        break;
                    }
                    if (rnd.nextFloat() < spec.peekChance + 0.2f * anger * (spec.peekChance > 0 ? 1 : 0)) {
                        go(PEEK_WARN, rand(0.5f, 0.7f) * (1f - 0.25f * anger));
                        w.events.onPeekWarn(this);
                        break;
                    }
                    fake = rnd.nextFloat() < spec.fakeChance;
                    go(ALERT, spec.warnTime * rand(0.85f, 1.15f) * (sleeper() ? 1.25f : 1f) * (1f - 0.3f * anger));
                    expr = EX_SUSPICIOUS;
                    if (rnd.nextFloat() < 0.55f) say = SAY_ALERT;
                    w.events.onAlert(this);
                }
                break;
            case ALERT:
                targetFace = 0.35f;
                if (t >= dur) {
                    if (fake) {
                        go(TURNING_BACK, 0.35f);
                        if (rnd.nextFloat() < 0.5f) say = SAY_FAKE;
                    } else {
                        boolean glance = rnd.nextFloat() < spec.glanceChance;
                        go(WATCHING, glance ? rand(0.7f, 1.0f) : rand(spec.watchMin, spec.watchMax));
                        watchedFresh = true;
                        expr = EX_NEUTRAL;
                    }
                }
                break;
            case PEEK_WARN:
                targetFace = 0f;
                if (t >= dur) {
                    go(PEEK, rand(0.9f, 1.4f) + anger * 0.6f);
                    watchedFresh = true;
                }
                break;
            case PEEK:
                targetFace = 0f;
                if (t >= dur) go(DISTRACTED, distractTime());
                break;
            case WATCHING:
                targetFace = 1f;
                if (anger > 0.6f && exprT <= 0) expr = EX_ANGRY;
                if (t >= dur) go(TURNING_BACK, 0.35f);
                break;
            case TURNING_BACK:
                targetFace = 0f;
                if (t >= dur) {
                    go(DISTRACTED, distractTime());
                    expr = sleeper() ? EX_SLEEP : EX_BUSY;
                }
                break;
            case LEAVING:
                away = Math.min(1f, t / dur);
                if (t >= dur) go(AWAY, rand(4.5f, 6.5f));
                break;
            case AWAY:
                away = 1f;
                if (t >= dur) {
                    go(RETURNING, 1.3f);
                    say = SAY_BACK;
                    w.events.onFootsteps();
                }
                break;
            case RETURNING:
                away = 1f - Math.min(1f, t / dur);
                targetFace = 1f;
                if (t >= dur) {
                    away = 0f;
                    go(WATCHING, spec.watchMax);
                    watchedFresh = true;
                    expr = EX_NEUTRAL;
                }
                break;
            case CALL:
                targetFace = 0f;
                expr = EX_BUSY;
                if (t >= dur) go(TURNING_BACK, 0.3f);
                break;
            case ANGRY:
                targetFace = 1f;
                expr = EX_ANGRY;
                break;
            case HAPPY:
                targetFace = 1f;
                expr = EX_HAPPY;
                break;
        }
        float k = Math.min(1f, dt * (state == WATCHING || state == ANGRY ? 9f : 7f));
        face += (targetFace - face) * k;
        return say;
    }

    /** A loud noise somewhere in the room. */
    int hear(float loud) {
        if (state != DISTRACTED) return -1;
        if (sleeper()) {
            noise += loud * 0.42f;
            return -1;
        }
        float chance = spec.hearing * loud * 0.55f * (1f + anger);
        if (type == LevelSpec.OWNER_GRANDMA) chance *= 1.3f;
        if (t > 1.2f && rnd.nextFloat() < chance) {
            fake = false;
            go(ALERT, spec.warnTime * 0.75f);
            expr = EX_SUSPICIOUS;
            return SAY_HEARD;
        }
        return -1;
    }

    /** The dog barked: everybody turns around fast. */
    int dogBark() {
        if (state != DISTRACTED && state != PEEK_WARN && state != PEEK && state != ALERT) return -1;
        fake = false;
        away = 0;
        go(ALERT, 0.4f);
        expr = EX_SUSPICIOUS;
        if (sleeper()) noise = 0.3f;
        return SAY_DOG;
    }

    /** Hit by a falling object. */
    void bonk() {
        away = 0;
        fake = false;
        // rubs the head and looks up a moment later
        go(ALERT, 0.75f);
        expr = EX_ANGRY;
        exprT = 2.6f;
    }

    /** Rewarded ad: the owner gets a phone call and looks away for a while. */
    public void phoneCall(float seconds) {
        away = 0;
        go(CALL, seconds);
        expr = EX_BUSY;
    }

    void caught() {
        away = 0;
        go(ANGRY, 999);
        expr = EX_ANGRY;
    }

    void happy() {
        if (state == AWAY || state == LEAVING) return;
        go(HAPPY, 999);
        expr = EX_HAPPY;
    }

    void calmDown(float delay) {
        go(TURNING_BACK, 0.3f);
        dur = 0.3f;
        // next turn comes a bit later than usual
        chatterT = delay;
    }
}
